/*
 * Opusetta - An Xposed/LSPosed module for Android region & device integrity.
 * Copyright (C) 2026 ShintoKosei
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Additional permission under GNU GPL version 3 section 7:
 * If you modify this Program, or any covered work, by linking or combining it
 * with the proprietary \core-private\ module (and its native libraries) maintained
 * by ShintoKosei, containing parts covered by separate terms, the licensors of
 * this Program grant you additional permission to convey the resulting work.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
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
}
