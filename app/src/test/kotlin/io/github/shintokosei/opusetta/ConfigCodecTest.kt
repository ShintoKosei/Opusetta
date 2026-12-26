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
import io.github.shintokosei.opusetta.model.AppOverride
import io.github.shintokosei.opusetta.model.BuildFingerprint
import io.github.shintokosei.opusetta.model.BuiltInPresets
import io.github.shintokosei.opusetta.model.HookFeatures
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PreLaunchGuardConfig
import io.github.shintokosei.opusetta.model.RegionPreset
import io.github.shintokosei.opusetta.model.RegionValidator
import io.github.shintokosei.opusetta.model.ThemeMode
import io.github.shintokosei.opusetta.model.UiEngine
import io.github.shintokosei.opusetta.model.UiLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigCodecTest {
    @Test
    fun roundTripPreservesCustomRegionsDevicesAndPerAppOverrides() {
        val customRegion = RegionPreset(
            id = "custom_ch",
            labelZh = "瑞士 · 苏黎世",
            labelEn = "Switzerland · Zurich",
            iso = "ch",
            locale = "de_CH",
            timezone = "Europe/Zurich",
            carrier = "Swisscom",
            mccMnc = "22801",
            city = "Zurich",
            lat = 47.3769,
            lon = 8.5417,
            custom = true,
        )
        val customDevice = BuildFingerprint(
            id = "dev_p9",
            displayName = "Pixel 9",
            brand = "google",
            manufacturer = "Google",
            model = "Pixel 9",
            device = "tokay",
            product = "tokay",
            custom = true,
        )
        val cfg = ModuleConfig(
            masterEnabled = true,
            activeRegionId = "jp_tyo",
            ipAutoLink = true,
            activeDeviceId = customDevice.id,
            customAndroidIdSeed = "seed-123",
            features = HookFeatures(wifiSanitize = false, gpsDrift = true),
            guard = PreLaunchGuardConfig(
                enabled = true,
                checkSystemSignals = true,
                strictRawSystem = true,
                checkExitIp = true,
                blockRiskyIp = true,
                blockMismatchIp = true,
                blockedCountries = listOf("CN", "HK", "MO", "RU"),
            ),
            customRegions = listOf(customRegion),
            regionOverrides = mapOf(
                "us_ny" to RegionPreset(
                    id = "us_ny",
                    labelZh = "美国 · 纽约自定义",
                    labelEn = "US · NY Custom",
                    iso = "us",
                    locale = "en_US",
                    timezone = "America/New_York",
                    carrier = "Verizon",
                    mccMnc = "311480",
                    city = "New York",
                    lat = 40.75,
                    lon = -73.99,
                    custom = false,
                ),
            ),
            pinnedRegionIds = listOf("jp_tyo", "us_ny"),
            customDevices = listOf(customDevice),
            appOverrides = mapOf(
                "com.anthropic.claude" to AppOverride(
                    packageName = "com.anthropic.claude",
                    enabled = true,
                    inheritGlobal = false,
                    regionId = customRegion.id,
                    deviceId = "pixel8",
                    features = HookFeatures(telephony = true, location = false),
                    guard = PreLaunchGuardConfig(enabled = true, strictRawSystem = false, checkExitIp = true, blockedCountries = listOf("CN")),
                ),
                "com.anthropic.aibo" to AppOverride(
                    packageName = "com.anthropic.aibo",
                    enabled = true,
                    inheritGlobal = true,
                ),
                "com.example.paused" to AppOverride(
                    packageName = "com.example.paused",
                    enabled = false,
                    inheritGlobal = true,
                ),
            ),
            uiEngine = UiEngine.OPUIX,
            glassBlurEnabled = false,
            monetEnabled = false,
            seedColorIndex = 1,
            usageDiagnosticsEnabled = false,
            themeMode = ThemeMode.DARK,
            language = UiLanguage.EN,
        )

        val encoded = ConfigCodec.encode(cfg, pretty = true)
        val decoded = ConfigCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(cfg, decoded)
        assertFalse(decoded!!.usageDiagnosticsEnabled)

        val claudeEff = decoded!!.effectiveFor("com.anthropic.claude")
        assertTrue(claudeEff.enabled)
        assertEquals("ch", claudeEff.region.iso)
        assertEquals("Pixel 8", claudeEff.device.model)
        assertFalse(claudeEff.features.location)
        assertEquals(setOf("CN"), claudeEff.guard.normalizedBlockedCountries)
        assertFalse(claudeEff.guard.strictRawSystem)

        val duetEff = decoded.effectiveFor("com.anthropic.aibo")
        assertTrue(duetEff.enabled)
        assertEquals("jp", duetEff.region.iso)
        assertTrue(duetEff.guard.strictRawSystem)
        assertEquals(setOf("CN", "HK", "MO", "RU"), duetEff.guard.normalizedBlockedCountries)

        val pausedEff = decoded.effectiveFor("com.example.paused")
        assertFalse(pausedEff.enabled)

        val otherEff = decoded.effectiveFor("com.other.app")
        assertTrue(otherEff.enabled)
        assertEquals("jp", otherEff.region.iso)
        assertEquals("Pixel 9", otherEff.device.model)
        assertFalse(otherEff.features.wifiSanitize)

        // Verify pinned sorting and built-in preset override
        assertEquals("jp_tyo", decoded.sortedRegions[0].id)
        assertEquals("us_ny", decoded.sortedRegions[1].id)
        assertTrue(decoded.isRegionModified("us_ny"))
        assertEquals("Verizon", decoded.findRegion("us_ny").carrier)
        assertFalse(decoded.glassBlurEnabled)
    }

    @Test
    fun legacyV1JsonWithoutGuardFallsBackToDefaults() {
        val legacyJson = """{"schemaVersion":1,"masterEnabled":true,"activeRegionId":"us_ny"}"""
        val decoded = ConfigCodec.decode(legacyJson)
        assertNotNull(decoded)
        assertTrue(decoded!!.guard.enabled)
        assertTrue(decoded.guard.checkSystemSignals)
        assertFalse(decoded.guard.strictRawSystem)
        assertTrue(decoded.guard.checkExitIp)
        assertTrue(decoded.guard.blockMismatchIp)
        assertTrue(decoded.usageDiagnosticsEnabled)
        assertEquals(setOf("CN", "HK", "MO"), decoded.guard.normalizedBlockedCountries)

        val explicitFalseJson = """{"schemaVersion":1,"guard":{"blockMismatchIp":false}}"""
        val decodedExplicitFalse = ConfigCodec.decode(explicitFalseJson)
        assertNotNull(decodedExplicitFalse)
        assertFalse(decodedExplicitFalse!!.guard.blockMismatchIp)

        val legacyM3eJson = """{"schemaVersion":1,"uiEngine":"M3E"}"""
        val decodedM3e = ConfigCodec.decode(legacyM3eJson)
        assertNotNull(decodedM3e)
        assertEquals(UiEngine.OPUIX, decodedM3e!!.uiEngine)
        assertFalse(decodedM3e.monetEnabled)

        val defaultCfg = ModuleConfig()
        assertEquals(UiEngine.OPUIX, defaultCfg.uiEngine)
        assertFalse(defaultCfg.monetEnabled)

        val manualOpuixMonet = ModuleConfig(uiEngine = UiEngine.OPUIX, monetEnabled = true)
        val decodedManualOpuixMonet = ConfigCodec.decode(ConfigCodec.encode(manualOpuixMonet))
        assertNotNull(decodedManualOpuixMonet)
        assertEquals(UiEngine.OPUIX, decodedManualOpuixMonet!!.uiEngine)
        assertTrue(decodedManualOpuixMonet.monetEnabled)
    }

    @Test
    fun legacyLocaleTimezoneMigratesToSplitTimezoneAndLocale() {
        val legacyFalse = """{"schemaVersion":3,"features":{"localeTimezone":false}}"""
        val decodedFalse = ConfigCodec.decode(legacyFalse)
        assertNotNull(decodedFalse)
        assertFalse(decodedFalse!!.features.timezone)
        assertFalse(decodedFalse.features.locale)

        val legacyTrue = """{"schemaVersion":3,"features":{"localeTimezone":true}}"""
        val decodedTrue = ConfigCodec.decode(legacyTrue)
        assertNotNull(decodedTrue)
        assertTrue(decodedTrue!!.features.timezone)
        assertTrue(decodedTrue.features.locale)

        val splitCfg = ModuleConfig(
            features = HookFeatures(timezone = true, locale = false),
            appOverrides = mapOf(
                "com.example.split" to AppOverride(
                    packageName = "com.example.split",
                    inheritGlobal = false,
                    features = HookFeatures(timezone = false, locale = true),
                ),
            ),
        )
        val roundTripped = ConfigCodec.decode(ConfigCodec.encode(splitCfg))
        assertNotNull(roundTripped)
        assertTrue(roundTripped!!.features.timezone)
        assertFalse(roundTripped.features.locale)
        val appEff = roundTripped.effectiveFor("com.example.split")
        assertFalse(appEff.features.timezone)
        assertTrue(appEff.features.locale)
    }

    @Test
    fun invalidJsonReturnsNull() {
        assertNull(ConfigCodec.decode(null))
        assertNull(ConfigCodec.decode("not json"))
        assertNull(ConfigCodec.decode("""{"schemaVersion": 999}"""))
    }

    @Test
    fun crossFieldRegionValidationRejectsInvalidEntriesAndAcceptsValidOnes() {
        fun sample(
            iso: String = "us",
            locale: String = "en_US",
            timezone: String = "America/New_York",
            mccMnc: String = "310260",
        ) = RegionPreset(
            id = "test_r",
            labelZh = "Test",
            labelEn = "Test",
            iso = iso,
            locale = locale,
            timezone = timezone,
            carrier = "T-Mobile",
            mccMnc = mccMnc,
            city = "New York",
            lat = 40.7128,
            lon = -74.006,
            custom = true,
        )

        // Valid baseline
        assertNull(ConfigCodec.validateRegion(sample()))
        // All built-in presets pass self-check
        assertTrue(BuiltInPresets.REGIONS.all { RegionValidator.validate(it) == null })

        // Invalid timezones (unknown IANA & GMT/UTC offsets)
        assertNotNull(RegionValidator.validate(sample(timezone = "Mars/Phobos")))
        assertNotNull(RegionValidator.validate(sample(timezone = "GMT+99")))
        assertNotNull(RegionValidator.validate(sample(timezone = "GMT")))
        assertNotNull(RegionValidator.validate(sample(timezone = "UTC")))

        // Invalid locale tags
        assertNotNull(RegionValidator.validate(sample(locale = "not_a_locale!!")))
        assertNotNull(RegionValidator.validate(sample(locale = "und")))
        assertNotNull(RegionValidator.validate(sample(locale = "")))

        // Cross-country ISO + MCC mismatch & bad MCC/MNC length & reserved ISO
        assertNotNull(RegionValidator.validate(sample(iso = "us", mccMnc = "46000")))
        assertNotNull(RegionValidator.validate(sample(iso = "us", mccMnc = "3102")))
        assertNotNull(RegionValidator.validate(sample(iso = "zz", mccMnc = "310260")))

        // Import detailed diagnostics surfaces invalid entries instead of silently falling back
        val badImportJson = """
            {
              "schemaVersion": 1,
              "customRegions": [
                {
                  "id": "bad_tz",
                  "iso": "us",
                  "locale": "en_US",
                  "timezone": "Mars/Phobos",
                  "mccMnc": "310260",
                  "lat": 40.7,
                  "lon": -74.0
                },
                {
                  "id": "bad_mcc",
                  "iso": "us",
                  "locale": "en_US",
                  "timezone": "America/New_York",
                  "mccMnc": "46000",
                  "lat": 40.7,
                  "lon": -74.0
                },
                {
                  "id": "good_us",
                  "iso": "us",
                  "locale": "en_US",
                  "timezone": "America/New_York",
                  "mccMnc": "310260",
                  "lat": 40.7128,
                  "lon": -74.006
                }
              ]
            }
        """.trimIndent()
        val outcome = ConfigCodec.decodeDetailed(badImportJson, isEn = true)
        assertEquals(2, outcome.errors.size)
        assertTrue(outcome.errors.any { it.contains("bad_tz") })
        assertTrue(outcome.errors.any { it.contains("bad_mcc") })
        assertEquals(1, outcome.config!!.customRegions.size)
        assertEquals("good_us", outcome.config!!.customRegions[0].id)
    }
}
