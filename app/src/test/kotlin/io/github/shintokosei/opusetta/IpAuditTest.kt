package io.github.shintokosei.opusetta

import io.github.shintokosei.opusetta.data.AuditLevel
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
            targetAppAiTrace = usTrace,
            targetAppComTrace = usTrace,
            ipv4Trace = usTrace,
            ipv6Trace = null,
            ipPure = resPure,
            ipInfo = resPure,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1", "8.8.8.8"),
            hookActive = true,
            targetAppScoped = true,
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
            targetAppAiTrace = usV4,
            targetAppComTrace = usV4,
            ipv4Trace = usV4,
            ipv6Trace = cnV6,
            ipPure = usV4,
            ipInfo = usV4,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("223.5.5.5", "114.114.114.114"),
            hookActive = true,
            targetAppScoped = true,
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
            targetAppAiTrace = usEdge,
            targetAppComTrace = usEdge,
            ipv4Trace = usEdge,
            ipv6Trace = null,
            ipPure = jpDb,
            ipInfo = usEdge,
            ipApi = null,
            vpnActive = true,
            systemDns = listOf("1.1.1.1"),
            hookActive = true,
            targetAppScoped = true,
            duetScoped = true,
            config = ModuleConfig(activeRegionId = "us_ny"),
            isEn = false,
        )
        assertEquals(AuditLevel.WARN, report.checks.first { it.id == "ip_purity" }.level)
    }
}
