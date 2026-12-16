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

import io.github.shintokosei.opusetta.model.GpsDrift
import io.github.shintokosei.opusetta.model.Identifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class IdentifiersTest {
    @Test
    fun androidIdIsDeterministic16Hex() {
        val id1 = Identifiers.deriveAndroidId("us_en_US")
        val id2 = Identifiers.deriveAndroidId("us_en_US")
        assertEquals(id1, id2)
        assertEquals(16, id1.length)
        assertTrue(id1.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun imeiAndIccidPassLuhnValidation() {
        val imei = Identifiers.deriveImei("310260")
        assertEquals(15, imei.length)
        assertTrue(imei.startsWith("35"))
        assertEquals(imei.last() - '0', Identifiers.luhnDigit(imei.dropLast(1)))

        val iccid = Identifiers.deriveIccid("310260")
        assertEquals(19, iccid.length)
        assertTrue(iccid.startsWith("89310260"))
        assertEquals(iccid.last() - '0', Identifiers.luhnDigit(iccid.dropLast(1)))
    }

    @Test
    fun imsiHasExpectedPrefixAndLength() {
        val imsi = Identifiers.deriveImsi("44010")
        assertTrue(imsi.startsWith("44010"))
        assertEquals(14, imsi.length)
    }

    @Test
    fun normalizeLocaleAndFlagEmoji() {
        assertEquals("en-US", Identifiers.normalizeLocaleTag("en_US"))
        assertEquals("en-US", Identifiers.normalizeLocaleTag("   "))
        assertEquals("\uD83C\uDDFA\uD83C\uDDF8", Identifiers.flagEmoji("us"))
        assertEquals("\uD83C\uDF10", Identifiers.flagEmoji("invalid"))
    }

    @Test
    fun countryLabelAndListFormatIncludeNameAndIso() {
        assertEquals("中国大陆 (CN)", Identifiers.countryLabel("cn", isEn = false))
        assertEquals("United States (US)", Identifiers.countryLabel("us", isEn = true))
        assertEquals(
            "中国大陆 (CN)、中国香港 (HK)、中国澳门 (MO)",
            Identifiers.formatCountryList(listOf("cn", "HK", "mo", "CN"), isEn = false),
        )
        assertEquals(
            "China (CN), Hong Kong (HK), Macau (MO)",
            Identifiers.formatCountryList(listOf("CN", "HK", "MO"), isEn = true),
        )
    }

    @Test
    fun gpsDriftRespectsTickAndBounds() {
        var clock = 1000L
        val drift = GpsDrift(clockMs = { clock }, rnd = Random(42L))
        val first = drift.offsetMeters()
        clock = 2000L
        assertEquals(first, drift.offsetMeters())

        repeat(200) {
            clock += 3500L
            val (latOff, lonOff) = drift.offsetMeters()
            assertTrue(latOff in -5.0..5.0)
            assertTrue(lonOff in -5.0..5.0)
        }
    }

    @Test
    fun carrierIdAndBuildFingerprintAreConsistent() {
        assertEquals(1, Identifiers.deriveCarrierId("310260", "T-Mobile"))
        assertEquals(2402, Identifiers.deriveCarrierId("44010", "NTT DOCOMO"))
        assertEquals(1187, Identifiers.deriveCarrierId("99999", "AT&T Wireless"))
        assertEquals(-1, Identifiers.deriveCarrierId("99999", "Unknown"))

        val fp = Identifiers.deriveBuildFingerprint(
            fp = io.github.shintokosei.opusetta.model.BuiltInDevices.PIXEL_9_PRO,
            release = "16",
            buildId = "BP2A.250605.031",
            incremental = "13492810",
        )
        assertEquals("google/caiman/caiman:16/BP2A.250605.031/13492810:user/release-keys", fp)

        // Host Build.VERSION.RELEASE takes precedence over stale preset androidRelease
        val stalePreset = io.github.shintokosei.opusetta.model.BuiltInDevices.PIXEL_9_PRO.copy(androidRelease = "15")
        val alignedFp = Identifiers.deriveBuildFingerprint(
            fp = stalePreset,
            release = "16",
            buildId = "BP2A.250605.031",
            incremental = "13492810",
        )
        assertEquals("google/caiman/caiman:16/BP2A.250605.031/13492810:user/release-keys", alignedFp)
        val fallbackFp = Identifiers.deriveBuildFingerprint(
            fp = stalePreset,
            release = "",
            buildId = "BP2A.250605.031",
            incremental = "13492810",
        )
        assertEquals("google/caiman/caiman:15/BP2A.250605.031/13492810:user/release-keys", fallbackFp)

        // UI Android release validator matches host major SDK and rejects mismatched versions
        assertTrue(Identifiers.isAndroidReleaseCompatibleWithHost("", "16"))
        assertTrue(Identifiers.isAndroidReleaseCompatibleWithHost("16", "16"))
        assertTrue(Identifiers.isAndroidReleaseCompatibleWithHost("16.1", "16"))
        org.junit.Assert.assertFalse(Identifiers.isAndroidReleaseCompatibleWithHost("15", "16"))
        org.junit.Assert.assertFalse(Identifiers.isAndroidReleaseCompatibleWithHost("14", "16"))
        org.junit.Assert.assertFalse(Identifiers.isAndroidReleaseCompatibleWithHost("16beta", "16"))
    }
}
