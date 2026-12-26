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

import io.github.shintokosei.opusetta.data.ConfigCodec
import io.github.shintokosei.opusetta.model.BuiltInPresets
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.RegionSpotRandomizer
import io.github.shintokosei.opusetta.model.RegionValidator
import io.github.shintokosei.opusetta.ui.containsTwemojiFlag
import io.github.shintokosei.opusetta.ui.findTwemojiFlagRanges
import io.github.shintokosei.opusetta.ui.splitLeadingTwemojiFlag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegionSpotRandomizerTest {
    @Test
    fun allBuiltInRegionsRollWithinSafeUrbanRadius() {
        for (preset in BuiltInPresets.REGIONS) {
            val (anchorLat, anchorLon, maxRadius) = RegionSpotRandomizer.zoneAnchorFor(preset, useSafeZone = true)
            val (lat, lon) = RegionSpotRandomizer.rollSpot(preset, previous = null, useSafeZone = true)
            assertNull("Rolled coord invalid for ${preset.id}", RegionValidator.validate(preset.copy(lat = lat, lon = lon), isEn = true))
            val dist = RegionSpotRandomizer.approxMetersBetween(lat, lon, anchorLat, anchorLon)
            assertTrue(
                "${preset.id} rolled dist=$dist outside [50, ${maxRadius + 20}]",
                dist in 50.0..(maxRadius + 20.0),
            )
            assertFalse(
                "${preset.id} should not stay on static default landmark",
                lat == preset.lat && lon == preset.lon,
            )
        }
    }

    @Test
    fun consecutiveRollsProduceDistinctSpotsInRegion() {
        val sampleIds = listOf("us_ny", "jp_tyo", "sg_sg", "hk_3hk", "mo_ctm")
        for (id in sampleIds) {
            val preset = BuiltInPresets.byId(id)!!
            var prev: Pair<Double, Double>? = null
            val seen = linkedSetOf<Pair<Double, Double>>()
            repeat(20) {
                val next = RegionSpotRandomizer.rollSpot(preset, previous = prev, useSafeZone = true)
                assertFalse("Hit static landmark on $id", next.first == preset.lat && next.second == preset.lon)
                if (prev != null) {
                    val delta = RegionSpotRandomizer.approxMetersBetween(next.first, next.second, prev.first, prev.second)
                    assertTrue("Consecutive roll too close on $id: $delta m", delta >= 50.0)
                }
                seen += next
                prev = next
            }
            assertTrue("Expected >= 15 unique spots in 20 rolls for $id, got ${seen.size}", seen.size >= 15)
        }
    }

    @Test
    fun spotCoordsRoundTripAndFeedEffectivePackageConfigWithoutModifiedFlag() {
        val initial = RegionSpotRandomizer.ensureActiveSpots(ModuleConfig(activeRegionId = "us_ny"))
        assertFalse(initial.isRegionModified("us_ny"))
        val spot = initial.spotCoords["us_ny"]
        assertNotNull(spot)
        val eff = initial.effectiveFor(ModuleConfig.RECOMMENDED_PACKAGE)
        assertEquals(spot!!.first, eff.region.lat, 1e-6)
        assertEquals(spot.second, eff.region.lon, 1e-6)
        val staticNy = BuiltInPresets.byId("us_ny")!!
        assertNotEquals(staticNy.lat, eff.region.lat, 1e-6)

        val encoded = ConfigCodec.encode(initial)
        val decoded = ConfigCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(spot, decoded!!.spotCoords["us_ny"])
        assertEquals(spot.first, decoded.effectiveFor(ModuleConfig.RECOMMENDED_PACKAGE).region.lat, 1e-6)
        assertFalse(decoded.isRegionModified("us_ny"))
    }

    @Test
    fun twemojiCodePointScannerMatchesRegionalFlagsAndGlobe() {
        val twFlag = Identifiers.flagEmoji("TW")
        val usFlag = Identifiers.flagEmoji("US")
        val jpFlag = Identifiers.flagEmoji("JP")
        val globe = Identifiers.flagEmoji("")

        assertTrue(containsTwemojiFlag(twFlag))
        assertTrue(containsTwemojiFlag(usFlag))
        assertTrue(containsTwemojiFlag(jpFlag))
        assertTrue(containsTwemojiFlag(globe))
        assertFalse(containsTwemojiFlag("TW Taipei"))

        assertEquals(twFlag to "台北", splitLeadingTwemojiFlag("$twFlag 台北"))
        assertEquals(usFlag to "美国 · 纽约", splitLeadingTwemojiFlag("$usFlag 美国 · 纽约"))
        assertEquals(globe to "Global", splitLeadingTwemojiFlag("$globe Global"))
        assertNull(splitLeadingTwemojiFlag("Plain text"))

        val ranges = findTwemojiFlagRanges("$usFlag US / $twFlag TW / $globe")
        assertEquals(3, ranges.size)
        assertEquals(usFlag, "$usFlag US / $twFlag TW / $globe".substring(ranges[0]))
        assertEquals(twFlag, "$usFlag US / $twFlag TW / $globe".substring(ranges[1]))
        assertEquals(globe, "$usFlag US / $twFlag TW / $globe".substring(ranges[2]))
    }
}
