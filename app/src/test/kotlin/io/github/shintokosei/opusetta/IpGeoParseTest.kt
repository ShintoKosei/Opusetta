/*
 * SPDX-License-Identifier: LicenseRef-SCNC-1.0
 *
 * Copyright (c) 2026 ShintoKosei (NL8526)
 *
 * Licensed under the Strong Copyleft + No Claude License, Version 1.0 (SCNC-1.0).
 * Derivatives must disclose Corresponding Source under SCNC-1.0.
 * Zero rights granted to Anthropic, PBC or Claude models/tools (Sections 2.1-2.6;
 * no personal-tool/IDE exception, and verbal author waivers are void; see LICENSE).
 */

package io.github.shintokosei.opusetta

import io.github.shintokosei.opusetta.data.IpGeo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IpGeoParseTest {
    @Test
    fun parsesCloudflareTrace() {
        val raw = """
            fl=21f100
            h=www.cloudflare.com
            ip=203.0.113.42
            colo=NRT
            loc=JP
        """.trimIndent()
        val res = IpGeo.parseCloudflareTrace(raw)
        assertNotNull(res)
        assertEquals("203.0.113.42", res!!.ip)
        assertEquals("JP", res.country)
        assertEquals("NRT", res.colo)
    }

    @Test
    fun parsesIpApiReputation() {
        val json = """
            {"status":"success","countryCode":"US","isp":"DigitalOcean, LLC","org":"DigitalOcean","as":"AS14061","hosting":true,"proxy":false,"mobile":false}
        """.trimIndent()
        val res = IpGeo.parseIpApiReputation("198.51.100.5", json)
        assertNotNull(res)
        assertEquals("US", res!!.country)
        assertTrue(res.hosting)
        assertTrue(res.risky)
        assertFalse(res.mobile)
    }

    @Test
    fun parsesIpWhoIsFallback() {
        val json = """
            {"ip":"198.51.100.8","success":true,"country_code":"GB","connection":{"asn":5089,"org":"Virgin Media","isp":"Virgin Media Limited"}}
        """.trimIndent()
        val res = IpGeo.parseIpWhoIs(json)
        assertNotNull(res)
        assertEquals("GB", res!!.country)
        assertEquals("AS5089", res.asn)
        assertFalse(res.hosting)

        assertNull(IpGeo.parseIpWhoIs("""{"success":false}"""))
    }

    @Test
    fun classifiesKidcAndIpapiIsAsDatacenter() {
        val infoJson = """
            {"ip":"103.151.173.91","city":"Tokyo","country":"JP","org":"AS9597 KIDC LIMITED","timezone":"Asia/Tokyo"}
        """.trimIndent()
        val info = IpGeo.parseIpInfo(infoJson)
        assertNotNull(info)
        assertTrue(info!!.hosting)
        assertTrue(info.risky)
        assertEquals("机房 IP", info.kindLabel(false))

        val apiIsJson = """
            {"ip":"103.151.173.91","is_datacenter":true,"is_proxy":false,"is_vpn":false,"is_tor":false,
             "asn":{"asn":9597,"org":"KIDC LIMITED","type":"hosting"},
             "location":{"country_code":"JP","city":"Tokyo","timezone":"Asia/Tokyo"}}
        """.trimIndent()
        val apiIs = IpGeo.parseIpApiIs(apiIsJson)
        assertNotNull(apiIs)
        assertEquals("JP", apiIs!!.country)
        assertEquals("AS9597", apiIs.asn)
        assertTrue(apiIs.hosting)

        assertTrue(IpGeo.classify("KIDC LIMITED", "AS9597").hosting)
        assertEquals("AS9597", IpGeo.classify("KIDC LIMITED", "AS9597").reason)
        assertTrue(IpGeo.classify("Mullvad VPN", "AS20473").proxy)
        assertFalse(IpGeo.classify("Frontier Communications", "AS5650").hosting)
        assertTrue(IpGeo.classify("Frontier Communications", "AS5650").residential)

        // Home-card unified effectiveRiskScore never lets low third-party score=12 hide KIDC hosting
        val kidcLowScore = IpGeo.Result(
            ip = "103.151.173.91", country = "JP", isp = "KIDC LIMITED", asn = "AS9597",
            fraudScore = 12, hosting = true,
        )
        assertEquals(58, kidcLowScore.effectiveRiskScore())
        assertTrue(kidcLowScore.risky)
    }

    @Test
    fun keywordAndAsnHeuristicsAvoidResidentialFalsePositives() {
        // Fixed broadband / transit ISPs must NOT be misclassified as mobile or hosting
        val ntt = IpGeo.classify("NTT Communications", "AS2914")
        assertTrue(ntt.residential)
        assertFalse(ntt.mobile)
        assertFalse(ntt.hosting)

        val kddi = IpGeo.classify("KDDI CORPORATION", "AS2516")
        assertTrue(kddi.residential)
        assertFalse(kddi.mobile)

        val softbank = IpGeo.classify("SoftBank BB Corp.", "AS17676")
        assertTrue(softbank.residential)
        assertFalse(softbank.mobile)

        val cogent = IpGeo.classify("Cogent Communications", "AS174")
        assertFalse("AS174 Cogent backbone must not be flagged as hosting", cogent.hosting)
        assertTrue(cogent.residential)

        // T-Mobile is clean mobile (low risk, not hosting/proxy)
        val tmo = IpGeo.classify("T-Mobile USA, Inc.", "AS21928")
        assertTrue(tmo.mobile)
        assertFalse(tmo.hosting)
        assertFalse(tmo.proxy)
        assertEquals(10, tmo.score)

        // Word-boundary safety & broad word removal
        assertTrue(IpGeo.classify("Cox", "AS22773").residential)
        assertEquals("unknown", IpGeo.classify("Coxswain Regional Net", "AS65001").tag)
        assertEquals(30, IpGeo.classify("Coxswain Regional Net", "AS65001").score)
        assertFalse(IpGeo.classify("Narita Airport Free WiFi", "AS65002").proxy)
        assertFalse(IpGeo.classify("Regional Server Co", "AS65003").hosting)
        assertFalse(IpGeo.classify("AT&T Dedicated Internet", "AS7018").hosting)
        assertFalse(IpGeo.classify("Tokyo Medical Center", "AS65004").hosting)

        // Unambiguous IDC/VPS brands remain caught with explainable reason
        val tokyoIdc = IpGeo.classify("Tokyo IDC Co., Ltd.", "")
        assertTrue(tokyoIdc.hosting)
        assertEquals("hosting:idc", tokyoIdc.reason)
        assertTrue(IpGeo.classify("IT7 Networks Inc", "AS25820").hosting)
        assertTrue(IpGeo.classify("HostDzire", "", "1.2.3.4.hosted.by.hostdzire.com").hosting)

        // IKUUU / AS134972 & verified VPS/IDC ASNs + single-source-of-truth Result methods
        val ikuu = IpGeo.classify("IKUU NETWORK LTD", "AS134972", "")
        assertTrue(ikuu.hosting)
        assertFalse(ikuu.proxy)
        assertEquals(58, ikuu.score)
        assertEquals("hosting", ikuu.tag)
        assertTrue(ikuu.reason.contains("AS134972"))

        val ikuuRawResult = IpGeo.Result(
            ip = "103.151.173.91",
            country = "JP",
            isp = "IKUU NETWORK LTD",
            asn = "AS134972",
        )
        assertEquals(58, ikuuRawResult.effectiveRiskScore())
        assertTrue(ikuuRawResult.kindLabel(false).contains("机房"))
        assertTrue(ikuuRawResult.kindLabel(true).contains("Datacenter"))
        assertTrue(ikuuRawResult.risky)
        assertTrue(ikuuRawResult.isHostingEffective())

        assertTrue(IpGeo.classify("DMIT Cloud Services", "AS906").hosting)
        assertTrue(IpGeo.classify("xTom GmbH", "AS3214").hosting)
        assertTrue(IpGeo.classify("Misaka Network, Inc.", "AS57695").hosting)
        assertTrue(IpGeo.classify("IKUUU Edge", "").hosting)

        // Reverse regressions: NTT AS4713 residential & completely unknown AS64500 stays unknown 30
        val ntt4713 = IpGeo.classify("NTT Communications", "AS4713", "")
        assertTrue(ntt4713.residential)
        assertFalse(ntt4713.hosting)
        assertFalse(ntt4713.mobile)

        val unknownOrg = IpGeo.classify("Example Hostingless Ltd", "AS64500", "")
        assertEquals("unknown", unknownOrg.tag)
        assertEquals(30, unknownOrg.score)
        assertFalse(unknownOrg.hosting)
        assertFalse(unknownOrg.proxy)
    }

    @Test
    fun parseIpApiIsHandlesFlClashFlagsAbuserScoreAndMalformedInputs() {
        // Malformed / rate-limited payloads return null safely
        assertNull(IpGeo.parseIpApiIs(""))
        assertNull(IpGeo.parseIpApiIs("not-json"))
        assertNull(IpGeo.parseIpApiIs("""{"error":"rate limit exceeded"}"""))
        assertNull(IpGeo.parseIpApiIs("""{}"""))

        // Structured FlClash flags: datacenter + vpn + abuser + abuser_score
        val highRiskJson = """
            {
              "ip":"103.151.173.91",
              "is_datacenter":true,"is_proxy":false,"is_vpn":true,"is_tor":false,"is_mobile":false,"is_abuser":true,
              "company":{"name":"KIDC LIMITED","type":"hosting","abuser_score":"0.4883 (Very High)"},
              "asn":{"asn":9597,"org":"KIDC LIMITED","type":"hosting","abuser_score":"0.25 (High)"},
              "location":{"country_code":"JP","city":"Tokyo","timezone":"Asia/Tokyo"}
            }
        """.trimIndent()
        val high = IpGeo.parseIpApiIs(highRiskJson)
        assertNotNull(high)
        assertTrue(high!!.hosting)
        assertTrue(high.vpn)
        assertTrue(high.abuser)
        assertTrue(high.reportsVpnProxyTor)
        assertTrue(high.risky)
        assertTrue(high.fraudScore!! >= 90)
        assertTrue(high.effectiveRiskScore() >= 90)

        // Business ISP (non-datacenter)
        val bizJson = """
            {
              "ip":"198.51.100.20",
              "is_datacenter":false,"is_proxy":false,"is_vpn":false,"is_tor":false,"is_mobile":false,"is_abuser":false,
              "company":{"name":"Acme Corp","type":"business","abuser_score":"0 (Very Low)"},
              "asn":{"asn":64512,"org":"Acme Corp","type":"business"},
              "location":{"country_code":"US","city":"New York","timezone":"America/New_York"}
            }
        """.trimIndent()
        val biz = IpGeo.parseIpApiIs(bizJson)
        assertNotNull(biz)
        assertTrue(biz!!.isBusiness)
        assertFalse(biz.hosting)
        assertFalse(biz.risky)
        assertEquals(18, biz.effectiveRiskScore())
    }

    @Test
    fun queryStealthTier0ShortCircuitsAndFallsBackCleanly() {
        val us = IpGeo.Result("198.51.100.1", "US", colo = "LAX")
        val jp = IpGeo.Result("203.0.113.2", "JP", colo = "NRT")
        val usRep = us.copy(isp = "Frontier", asn = "AS5650", isResidential = true, source = "IPPure")

        // 1. Mismatch short-circuit skips BOTH fallback race and reputation chain
        var fbCalls = 0
        var repCalls = 0
        val r1 = IpGeo.queryStealthTier0(
            includeReputation = true,
            shouldShortCircuit = { it.country != "US" },
            tier0Fetcher = { jp },
            fallbackRaceFetcher = { fbCalls++; us },
            reputationFetcher = { _, _ -> repCalls++; usRep },
        )
        assertEquals("JP", r1?.country)
        assertEquals(0, fbCalls)
        assertEquals(0, repCalls)

        // 2. includeReputation=false skips reputation chain even on region match
        fbCalls = 0; repCalls = 0
        val r2 = IpGeo.queryStealthTier0(
            includeReputation = false,
            shouldShortCircuit = { it.country != "US" },
            tier0Fetcher = { us },
            fallbackRaceFetcher = { fbCalls++; jp },
            reputationFetcher = { _, _ -> repCalls++; usRep },
        )
        assertEquals("US", r2?.country)
        assertEquals(0, fbCalls)
        assertEquals(0, repCalls)

        // 3. Matched + includeReputation=true escalates to reputation without fallback race
        fbCalls = 0; repCalls = 0
        val r3 = IpGeo.queryStealthTier0(
            includeReputation = true,
            shouldShortCircuit = { it.country != "US" },
            tier0Fetcher = { us },
            fallbackRaceFetcher = { fbCalls++; jp },
            reputationFetcher = { _, _ -> repCalls++; usRep },
        )
        assertEquals("IPPure", r3?.source)
        assertEquals(0, fbCalls)
        assertEquals(1, repCalls)

        // 4. Tier-0 failure triggers fallback race and respects short-circuit
        fbCalls = 0; repCalls = 0
        val r4 = IpGeo.queryStealthTier0(
            includeReputation = true,
            shouldShortCircuit = { it.country != "US" },
            tier0Fetcher = { null },
            fallbackRaceFetcher = { fbCalls++; jp },
            reputationFetcher = { _, _ -> repCalls++; usRep },
        )
        assertEquals("JP", r4?.country)
        assertEquals(1, fbCalls)
        assertEquals(0, repCalls)
    }
}
