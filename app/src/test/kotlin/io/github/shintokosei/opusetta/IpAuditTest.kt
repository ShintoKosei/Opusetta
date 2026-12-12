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
    }
}
