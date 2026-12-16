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

import io.github.shintokosei.opusetta.data.AuditLevel
import io.github.shintokosei.opusetta.data.IpAudit
import io.github.shintokosei.opusetta.data.IpAuditEvaluator
import io.github.shintokosei.opusetta.data.IpGeo
import io.github.shintokosei.opusetta.model.ModuleConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IpAuditTest {
    @Test
    fun parseIpPureAndIpInfoDetectsDatacenterAndAsn() {
        val pureJson = """
            {"ip":"2605:fe80:2b:111:1c00:1aff:fe00:a8b","asn":7203,"asOrganization":"Leaseweb USA, Inc.","countryCode":"US","city":"San Jose","timezone":"America/Los_Angeles"}
        """.trimIndent()
        val pure = IpGeo.parseIpPureInfo(pureJson)
        assertNotNull(pure)
        assertEquals("US", pure!!.country)
        assertEquals("AS7203", pure.asn)
        assertTrue(pure.hosting)

        val infoJson = """
            {"ip":"108.62.161.208","hostname":"208.161.62.108.hosted.by.hostdzire.com","city":"San Jose","country":"US","org":"AS7203 Leaseweb USA, Inc.","timezone":"America/Los_Angeles"}
        """.trimIndent()
        val info = IpGeo.parseIpInfo(infoJson)
        assertNotNull(info)
        assertEquals("AS7203", info!!.asn)
        assertTrue(info.hosting)
    }

    @Test
    fun cleanResidentialIpv4OnlyWithTunAndGuardPassesAllChecks() {
        val usTrace = IpGeo.Result("47.159.63.138", "US", colo = "LAX")
        val resPure = IpGeo.Result("47.159.63.138", "US", isp = "Frontier Communications", asn = "AS5650", city = "Los Angeles", timezone = "America/Los_Angeles", fraudScore = 10, isResidential = true)
        val report = IpAuditEvaluator.buildReport(
            claudeAiTrace = usTrace,
            claudeComTrace = usTrace,
            ipv4Trace = usTrace,
            ipv6Trace = null,
            ipPure = resPure,
            ipInfo = resPure,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1", "8.8.8.8"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "us_la"),
            isEn = false,
        )
        assertEquals(AuditLevel.PASS, report.overall)
        assertEquals(10, report.riskScore)
        assertTrue(report.checks.all { it.level == AuditLevel.PASS })
    }

    @Test
    fun ipv6CnLeakAndDomesticDnsTriggerFail() {
        val usV4 = IpGeo.Result("47.159.63.138", "US", colo = "LAX")
        val cnV6 = IpGeo.Result("2409:8a00::1", "CN", colo = "SHA")
        val report = IpAuditEvaluator.buildReport(
            claudeAiTrace = usV4,
            claudeComTrace = usV4,
            ipv4Trace = usV4,
            ipv6Trace = cnV6,
            ipPure = usV4,
            ipInfo = usV4,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("223.5.5.5", "114.114.114.114"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "us_la"),
            isEn = true,
        )
        assertEquals(AuditLevel.FAIL, report.overall)
        assertEquals(AuditLevel.FAIL, report.checks.first { it.id == "dual_stack" }.level)
        assertEquals(AuditLevel.FAIL, report.checks.first { it.id == "vpn_dns" }.level)
    }

    @Test
    fun multiDbConflictRaisesWarningOrFail() {
        val usEdge = IpGeo.Result("1.2.3.4", "US", colo = "SJC")
        val jpDb = IpGeo.Result("1.2.3.4", "JP", isp = "Some ISP", asn = "AS1234")
        val report = IpAuditEvaluator.buildReport(
            claudeAiTrace = usEdge,
            claudeComTrace = usEdge,
            ipv4Trace = usEdge,
            ipv6Trace = null,
            ipPure = jpDb,
            ipInfo = usEdge,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "us_ny"),
            isEn = false,
        )
        assertEquals(AuditLevel.WARN, report.checks.first { it.id == "ip_purity" }.level)
        assertEquals(55, report.riskScore)
    }

    @Test
    fun lowThirdPartyScoreDoesNotHideDatacenterOrg() {
        val trace = IpGeo.Result("103.151.173.91", "US", colo = "LAX")
        val dc = IpGeo.Result(
            "103.151.173.91", "US", isp = "KIDC LIMITED", asn = "AS9597",
            city = "Los Angeles", timezone = "America/Los_Angeles", fraudScore = 12, isResidential = null,
        )
        val report = IpAuditEvaluator.buildReport(
            claudeAiTrace = trace,
            claudeComTrace = trace,
            ipv4Trace = trace,
            ipv6Trace = null,
            ipPure = dc,
            ipInfo = dc,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "us_la"),
            isEn = false,
        )
        val purity = report.checks.first { it.id == "ip_purity" }
        assertEquals(AuditLevel.WARN, purity.level)
        assertEquals(58, report.riskScore)
        assertTrue(purity.summary.contains("机房"))
        assertTrue(purity.detail.contains("AS9597"))
    }

    @Test
    fun auditPoolSizeMatchesSubmittedTasksAndFlClashFlagsEscalateRisk() {
        assertEquals(8, IpAudit.AUDIT_POOL_SIZE)
        assertTrue(IpAudit.AUDIT_TOTAL_BUDGET_MS >= 7500L)

        val usTrace = IpGeo.Result("103.151.173.91", "US", colo = "LAX")
        val lowPure = IpGeo.Result(
            "103.151.173.91", "US", isp = "Frontier Communications", asn = "AS5650",
            fraudScore = 12, isResidential = true,
        )
        // Abuser flag from ipapi.is must override low IPPure fraudScore=12 (FlClash +55 penalty -> FAIL)
        val abuserApiIs = IpGeo.Result(
            "103.151.173.91", "US", isp = "Frontier Communications", asn = "AS5650",
            abuser = true, reportsVpnProxyTor = true, fraudScore = 55, source = "ipapi.is",
        )
        val abuserReport = IpAuditEvaluator.buildReport(
            claudeAiTrace = usTrace,
            claudeComTrace = usTrace,
            ipv4Trace = usTrace,
            ipv6Trace = null,
            ipPure = lowPure,
            ipInfo = lowPure,
            ipApi = null,
            ipApiIs = abuserApiIs,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "us_la"),
            isEn = true,
        )
        val abuserPurity = abuserReport.checks.first { it.id == "ip_purity" }
        assertEquals(AuditLevel.FAIL, abuserPurity.level)
        assertTrue(abuserReport.riskScore!! >= 75)
        assertTrue(abuserPurity.detail.contains("ipapi.is:abuser"))

        // Datacenter + VPN from ipapi.is -> 58 + 15 = 73 -> FAIL
        val dcVpnApiIs = IpGeo.Result(
            "103.151.173.91", "US", isp = "KIDC LIMITED", asn = "AS9597",
            hosting = true, vpn = true, reportsVpnProxyTor = true, fraudScore = 40, source = "ipapi.is",
        )
        val dcVpnReport = IpAuditEvaluator.buildReport(
            claudeAiTrace = usTrace,
            claudeComTrace = usTrace,
            ipv4Trace = usTrace,
            ipv6Trace = null,
            ipPure = null,
            ipInfo = null,
            ipApi = null,
            ipApiIs = dcVpnApiIs,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "us_la"),
            isEn = false,
        )
        assertEquals(AuditLevel.FAIL, dcVpnReport.checks.first { it.id == "ip_purity" }.level)
        assertEquals(73, dcVpnReport.riskScore)
    }

    @Test
    fun auditUsesIpWhoIsAndCachedFallbackAndDistinguishesUnreachableVsUnclassified() {
        val jpTrace = IpGeo.Result("103.151.173.91", "JP", colo = "NRT")
        val whoIkuu = IpGeo.Result(
            ip = "103.151.173.91",
            country = "JP",
            isp = "IKUU NETWORK LTD",
            asn = "AS134972",
            source = "ipwho.is",
        )
        // 1. Only ipwho.is succeeded (IPPure/IPInfo/ipapi.is all null) -> still catches AS134972 datacenter 58 WARN
        val whoReport = IpAuditEvaluator.buildReport(
            claudeAiTrace = jpTrace,
            claudeComTrace = jpTrace,
            ipv4Trace = jpTrace,
            ipv6Trace = null,
            ipPure = null,
            ipInfo = null,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "jp_tyo"),
            isEn = false,
            ipApiIs = null,
            ipWho = whoIkuu,
        )
        val whoPurity = whoReport.checks.first { it.id == "ip_purity" }
        assertEquals(58, whoReport.riskScore)
        assertEquals(AuditLevel.WARN, whoPurity.level)
        assertTrue(whoPurity.summary.contains("机房"))
        assertTrue(whoPurity.detail.contains("AS134972"))
        assertTrue(whoPurity.detail.contains("IKUU NETWORK LTD"))
        assertTrue(whoPurity.detail.contains("ipwho.is=JP"))

        // 2. All reputation sources null (including ipWho & cached) -> unreachable copy (score 30)
        val unreachableZh = IpAuditEvaluator.buildReport(
            claudeAiTrace = jpTrace,
            claudeComTrace = jpTrace,
            ipv4Trace = jpTrace,
            ipv6Trace = null,
            ipPure = null,
            ipInfo = null,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "jp_tyo"),
            isEn = false,
        )
        val unreachPurityZh = unreachableZh.checks.first { it.id == "ip_purity" }
        assertEquals(30, unreachableZh.riskScore)
        assertTrue(unreachPurityZh.summary.contains("数据源不可达"))
        assertTrue(unreachPurityZh.detail.contains("数据源不可达（可重试）"))

        val unreachableEn = IpAuditEvaluator.buildReport(
            claudeAiTrace = jpTrace,
            claudeComTrace = jpTrace,
            ipv4Trace = jpTrace,
            ipv6Trace = null,
            ipPure = null,
            ipInfo = null,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "jp_tyo"),
            isEn = true,
        )
        assertTrue(unreachableEn.checks.first { it.id == "ip_purity" }.detail.contains("Sources unreachable (retry)"))

        // 3. Unclassified ISP with org/asn present -> unclassified copy (not unreachable!)
        val unclassWho = IpGeo.Result("198.51.100.99", "JP", isp = "Example Hostingless Ltd", asn = "AS64500", source = "ipwho.is")
        val unclassReport = IpAuditEvaluator.buildReport(
            claudeAiTrace = IpGeo.Result("198.51.100.99", "JP", colo = "NRT"),
            claudeComTrace = IpGeo.Result("198.51.100.99", "JP", colo = "NRT"),
            ipv4Trace = IpGeo.Result("198.51.100.99", "JP", colo = "NRT"),
            ipv6Trace = null,
            ipPure = null,
            ipInfo = null,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "jp_tyo"),
            isEn = false,
            ipWho = unclassWho,
        )
        val unclassPurity = unclassReport.checks.first { it.id == "ip_purity" }
        assertEquals(30, unclassReport.riskScore)
        assertTrue(unclassPurity.summary.contains("运营商未归类"))
        assertTrue(unclassPurity.detail.contains("AS64500"))

        // 4. Cached same-IP fallback recovers IKUU when live sources fail; mismatched-IP cache is ignored
        val cachedSame = IpAuditEvaluator.buildReport(
            claudeAiTrace = jpTrace,
            claudeComTrace = jpTrace,
            ipv4Trace = jpTrace,
            ipv6Trace = null,
            ipPure = null,
            ipInfo = null,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "jp_tyo"),
            isEn = false,
            cached = whoIkuu,
        )
        assertEquals(58, cachedSame.riskScore)
        assertTrue(cachedSame.checks.first { it.id == "ip_purity" }.detail.contains("AS134972"))

        val cachedOtherIp = IpAuditEvaluator.buildReport(
            claudeAiTrace = IpGeo.Result("198.51.100.77", "JP", colo = "NRT"),
            claudeComTrace = IpGeo.Result("198.51.100.77", "JP", colo = "NRT"),
            ipv4Trace = IpGeo.Result("198.51.100.77", "JP", colo = "NRT"),
            ipv6Trace = null,
            ipPure = null,
            ipInfo = null,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            claudeScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "jp_tyo"),
            isEn = false,
            cached = whoIkuu,
        )
        assertEquals(30, cachedOtherIp.riskScore)
        assertTrue(cachedOtherIp.checks.first { it.id == "ip_purity" }.detail.contains("数据源不可达"))
    }
}
