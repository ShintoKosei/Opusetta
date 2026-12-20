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

import io.github.shintokosei.opusetta.data.CompanionRoutingRules
import io.github.shintokosei.opusetta.data.RoutingFormat
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionRoutingRulesTest {

    private val sampleDomains = listOf("example.com", "api.example.org")

    @Test
    fun clashYamlHasAllDomainSuffixRules() {
        val yaml = CompanionRoutingRules.generate(RoutingFormat.CLASH_MIHOMO, domains = sampleDomains)
        assertTrue(yaml.startsWith("rules:\n"))
        for (domain in sampleDomains) {
            assertTrue("Missing $domain", yaml.contains("  - DOMAIN-SUFFIX,$domain,PROXY"))
        }
    }

    @Test
    fun singBoxJsonMatchesRouteRulesSchema() {
        val json = CompanionRoutingRules.generate(RoutingFormat.SING_BOX, domains = sampleDomains)
        val root = JSONObject(json)
        val rules = root.getJSONObject("route").getJSONArray("rules")
        assertEquals(1, rules.length())
        val rule = rules.getJSONObject(0)
        assertEquals("proxy", rule.getString("outbound"))
        val suffixes = rule.getJSONArray("domain_suffix")
        assertEquals(sampleDomains.size, suffixes.length())
        assertEquals("example.com", suffixes.getString(0))
        assertEquals("api.example.org", suffixes.getString(1))
    }

    @Test
    fun v2rayNgJsonMatchesNativeRulesetItemSchema() {
        val json = CompanionRoutingRules.generate(
            RoutingFormat.V2RAYNG_NEKOBOX,
            preferNekoBox = false,
            domains = sampleDomains,
        )
        val arr = JSONArray(json)
        assertEquals(1, arr.length())
        val item = arr.getJSONObject(0)
        assertEquals("Opusetta Companion Routing", item.getString("remarks"))
        assertEquals("proxy", item.getString("outboundTag"))
        assertTrue(item.getBoolean("enabled"))
        val domains = item.getJSONArray("domain")
        assertEquals(sampleDomains.size, domains.length())
        assertEquals("domain:example.com", domains.getString(0))
    }

    @Test
    fun nekoBoxLinesFormat() {
        val text = CompanionRoutingRules.generate(
            RoutingFormat.V2RAYNG_NEKOBOX,
            preferNekoBox = true,
            domains = sampleDomains,
        )
        val lines = text.lines()
        assertEquals(sampleDomains.size, lines.size)
        assertTrue(lines.all { it.startsWith("domain:") })
    }
}
