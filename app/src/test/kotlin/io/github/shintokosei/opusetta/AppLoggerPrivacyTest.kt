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

import io.github.shintokosei.opusetta.data.AppLogger
import io.github.shintokosei.opusetta.data.AuditCheckItem
import io.github.shintokosei.opusetta.data.AuditLevel
import io.github.shintokosei.opusetta.data.HookState
import io.github.shintokosei.opusetta.data.IpAuditReport
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.RegionPreset
import io.github.shintokosei.opusetta.model.UiEngine
import io.github.shintokosei.opusetta.model.UiLanguage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLoggerPrivacyTest {

    @Test
    fun exportedSnapshotContainsDiagnosticsAndRedactsAllPii() {
        val secretAndroidSeed = "SECRET_ANDROID_SEED_99887766"
        val secretWifiSeed = "SECRET_WIFI_SEED_AABBCCDD"
        val secretIpv4 = "203.0.113.42"
        val secretIpv6 = "2001:db8:85a3:0:0:8a2e:370:7334"
        val secretCustomLat = 37.42199
        val secretCustomLon = -122.08405
        val secretCustomLabel = "My Home 123 Secret Street"

        val customPreset = RegionPreset(
            id = "custom_home_secret",
            labelZh = secretCustomLabel,
            labelEn = secretCustomLabel,
            iso = "US",
            mccMnc = "310260",
            carrier = "T-Mobile",
            locale = "en-US",
            timezone = "America/Los_Angeles",
            lat = secretCustomLat,
            lon = secretCustomLon,
            city = "Mountain View",
            custom = true,
        )
        val config = ModuleConfig(
            masterEnabled = true,
            activeRegionId = customPreset.id,
            customRegions = listOf(customPreset),
            customAndroidIdSeed = secretAndroidSeed,
            wifiSeed = secretWifiSeed,
            uiEngine = UiEngine.MIUIX,
            language = UiLanguage.ZH,
            languageTag = "zh-Hans",
        )
        val hookState = HookState(
            serviceBound = true,
            settled = true,
            frameworkName = "LSPosed",
            apiVersion = 102,
            scope = setOf(
                ModuleConfig.RECOMMENDED_PACKAGE,
                "com.banking.secret.app",
                "com.private.messenger",
            ),
        )
        val auditReport = IpAuditReport(
            overall = AuditLevel.PASS,
            riskScore = 10,
            checks = listOf(
                AuditCheckItem(
                    id = "claude_edges",
                    title = "Endpoint",
                    level = AuditLevel.PASS,
                    summary = "OK",
                    detail = "ipv4=$secretIpv4 ipv6=$secretIpv6 street=1600 Amphitheatre Pkwy",
                ),
            ),
            checkedAtMs = 1_797_150_000_000L,
        )

        val snap = AppLogger.buildDiagnosticSnapshot(
            config = config,
            hookState = hookState,
            auditReport = auditReport,
            auditExitIso = "JP",
            hookFailureMask = 0x05,
            capturedAt = "2026-12-13 12:00:00.000",
        )
        val exported = AppLogger.exportContent(
            snapshot = snap,
            logBody = "2026-12-13 12:00:00.000 [Module] Master switch=ON",
        )

        // Allowed non-PII diagnostic fields must be present
        assertTrue(exported.contains("UI: MIUIX"))
        assertTrue(exported.contains("LSPosed: bound=true, api=102"))
        assertTrue(exported.contains("Scope: total=3, primary_target=true, duet_target=false"))
        assertTrue(exported.contains("Region: preset=custom, iso=US, custom_coords=true"))
        assertTrue(exported.contains("HookFailureMask: 0x05"))
        assertTrue(exported.contains("IpAudit: verdict=PASS, exit_iso=JP"))

        // Strictly prohibited PII & secrets must NEVER appear
        assertFalse("Public IPv4 leaked", exported.contains(secretIpv4))
        assertFalse("Public IPv6 leaked", exported.contains("2001:db8"))
        assertFalse("Exact custom lat leaked", exported.contains("37.42199"))
        assertFalse("Exact custom lon leaked", exported.contains("-122.08405"))
        assertFalse("Custom address label leaked", exported.contains(secretCustomLabel))
        assertFalse("Installed/scoped package leaked", exported.contains("com.banking.secret.app"))
        assertFalse("Installed/scoped package leaked", exported.contains("com.private.messenger"))
        assertFalse("Target package name leaked", exported.contains(ModuleConfig.RECOMMENDED_PACKAGE))
        assertFalse("Android ID seed leaked", exported.contains(secretAndroidSeed))
        assertFalse("Wi-Fi seed leaked", exported.contains(secretWifiSeed))
        assertFalse("Street address leaked", exported.contains("Amphitheatre"))
    }

    @Test
    fun sanitizeMessageRedactsAccidentalIpsAndNewlines() {
        val clean = AppLogger.sanitizeMessage("at 12:34:56 exit=203.0.113.42 alt=2001:db8::1 full=2001:db8:85a3:0:0:8a2e:370:7334\ninjected")
        assertTrue(clean.contains("12:34:56"))
        assertFalse(clean.contains("203.0.113.42"))
        assertFalse(clean.contains("2001:db8"))
        assertFalse(clean.contains('\n'))
        assertTrue(clean.contains("<redacted>"))
    }
}
