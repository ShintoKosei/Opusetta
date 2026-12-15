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

package io.github.shintokosei.opusetta.data

import android.content.Context
import android.os.Build
import io.github.shintokosei.opusetta.BuildConfig
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.ui.AppLocales
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiagnosticSnapshot(
    val appVersionName: String,
    val appVersionCode: Int,
    val hasPrivateCore: Boolean,
    val uiEngine: String,
    val languageTag: String,
    val androidRelease: String,
    val androidSdk: Int,
    val deviceBrand: String,
    val deviceModel: String,
    val lsposedBound: Boolean,
    val lsposedApiVersion: Int,
    val scopeTotalCount: Int,
    val primaryTargetScoped: Boolean,
    val duetTargetScoped: Boolean,
    val masterEnabled: Boolean,
    val activeRegionId: String,
    val activeRegionIso: String,
    val customCoords: Boolean,
    val hookTelephony: Boolean,
    val hookTimezone: Boolean,
    val hookLocale: Boolean,
    val hookLocation: Boolean,
    val hookDeviceBuild: Boolean,
    val hookAndroidId: Boolean,
    val hookWifiSanitize: Boolean,
    val hookUnmeteredNetwork: Boolean,
    val preLaunchGuardEnabled: Boolean,
    val hookFailureMask: Int,
    val ipAuditVerdict: String,
    val ipAuditExitIso: String,
    val capturedAt: String,
)

object AppLogger {
    private const val MAX_LOG_BYTES = 512 * 1024L
    private const val MAX_LINE_CHARS = 240
    private val IPV4_REGEX = Regex("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b")
    private val IPV6_REGEX = Regex(
        "(?i)(?<![0-9a-f:])(?:(?:[0-9a-f]{1,4}:){3,7}[0-9a-f]{1,4}|(?:[0-9a-f]{1,4}:){1,7}:(?:[0-9a-f]{1,4}(?::[0-9a-f]{1,4})*)?|::(?:[0-9a-f]{1,4}:){0,6}[0-9a-f]{1,4})(?![0-9a-f:])",
    )
    private val lock = Any()

    fun logFile(context: Context): File = File(File(context.filesDir, "logs"), "opusetta.log")

    fun append(context: Context, enabled: Boolean, tag: String, message: String) {
        if (!enabled) return
        val cleanTag = tag.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(24).ifBlank { "App" }
        val cleanMsg = sanitizeMessage(message)
        synchronized(lock) {
            try {
                val file = logFile(context)
                file.parentFile?.mkdirs()
                if (file.exists() && file.length() > MAX_LOG_BYTES) {
                    file.writeText("--- Log rotated at ${timestamp()} ---\n")
                }
                file.appendText("${timestamp()} [$cleanTag] $cleanMsg\n")
            } catch (_: Throwable) {
            }
        }
    }

    fun clear(context: Context) {
        synchronized(lock) {
            try {
                val file = logFile(context)
                if (file.exists()) {
                    file.delete()
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun buildDiagnosticSnapshot(
        config: ModuleConfig = ConfigRepository.config.value,
        hookState: HookState = HookStatus.state.value,
        auditReport: IpAuditReport? = IpAudit.lastReport,
        auditExitIso: String = IpAudit.lastExitCountryIso,
        hookFailureMask: Int = 0,
        capturedAt: String = timestamp(),
    ): DiagnosticSnapshot {
        val region = config.findRegion(config.activeRegionId)
        val isCustomCoords = config.isRegionModified(region.id) || !config.isBuiltInRegion(region.id)
        val safeRegionId = sanitizePresetId(region.id, isBuiltIn = config.isBuiltInRegion(region.id))
        val f = config.features
        return DiagnosticSnapshot(
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            hasPrivateCore = BuildConfig.HAS_PRIVATE_CORE,
            uiEngine = config.uiEngine.name,
            languageTag = AppLocales.effectiveTag(config.languageTag, config.language),
            androidRelease = Build.VERSION.RELEASE ?: "?",
            androidSdk = Build.VERSION.SDK_INT,
            deviceBrand = Build.BRAND.orEmpty().ifBlank { Build.MANUFACTURER.orEmpty() }.ifBlank { "unknown" },
            deviceModel = Build.MODEL.orEmpty().ifBlank { "unknown" },
            lsposedBound = hookState.serviceBound,
            lsposedApiVersion = hookState.apiVersion,
            scopeTotalCount = hookState.scope.size,
            primaryTargetScoped = hookState.claudeInScope,
            duetTargetScoped = hookState.duetInScope,
            masterEnabled = config.masterEnabled,
            activeRegionId = safeRegionId,
            activeRegionIso = sanitizeIso(region.iso),
            customCoords = isCustomCoords,
            hookTelephony = f.telephony,
            hookTimezone = f.timezone,
            hookLocale = f.locale,
            hookLocation = f.location,
            hookDeviceBuild = f.deviceBuild,
            hookAndroidId = f.androidId,
            hookWifiSanitize = f.wifiSanitize,
            hookUnmeteredNetwork = f.unmeteredNetwork,
            preLaunchGuardEnabled = config.guard.enabled,
            hookFailureMask = hookFailureMask and 0xFF,
            ipAuditVerdict = auditReport?.overall?.name ?: "NONE",
            ipAuditExitIso = sanitizeIso(auditExitIso, fallback = "NONE"),
            capturedAt = capturedAt,
        )
    }

    fun formatDiagnosticSnapshot(snap: DiagnosticSnapshot): String = buildString {
        appendLine("=== Opusetta Diagnostic Snapshot (Zero-PII) ===")
        appendLine("Version: ${snap.appVersionName} (${snap.appVersionCode}) · Core: ${if (snap.hasPrivateCore) "Private" else "Public"}")
        appendLine("UI: ${snap.uiEngine} · Language: ${snap.languageTag}")
        appendLine("Device: Android ${snap.androidRelease} (API ${snap.androidSdk}) · ${snap.deviceBrand} ${snap.deviceModel}")
        appendLine("LSPosed: bound=${snap.lsposedBound}, api=${snap.lsposedApiVersion}")
        appendLine("Scope: total=${snap.scopeTotalCount}, primary_target=${snap.primaryTargetScoped}, duet_target=${snap.duetTargetScoped}")
        appendLine(
            "Region: preset=${snap.activeRegionId}, iso=${sanitizeIso(snap.activeRegionIso)}" +
                if (snap.customCoords) ", custom_coords=true" else ", custom_coords=false",
        )
        appendLine(
            "Hooks: master=${snap.masterEnabled}, telephony=${snap.hookTelephony}, timezone=${snap.hookTimezone}, locale=${snap.hookLocale}, " +
                "location=${snap.hookLocation}, device_build=${snap.hookDeviceBuild}, android_id=${snap.hookAndroidId}, " +
                "wifi=${snap.hookWifiSanitize}, net=${snap.hookUnmeteredNetwork}, guard=${snap.preLaunchGuardEnabled}",
        )
        appendLine(String.format(Locale.ROOT, "HookFailureMask: 0x%02X", snap.hookFailureMask and 0xFF))
        appendLine("IpAudit: verdict=${snap.ipAuditVerdict}, exit_iso=${sanitizeIso(snap.ipAuditExitIso, fallback = "NONE")}")
        appendLine("Captured: ${snap.capturedAt}")
        appendLine("--------------------------------------------------")
    }

    internal fun exportContent(snapshot: DiagnosticSnapshot, logBody: String): String = buildString {
        append(formatDiagnosticSnapshot(snapshot))
        val cleanBody = logBody.trim()
        if (cleanBody.isEmpty()) {
            appendLine("(No runtime log lines recorded yet)")
        } else {
            appendLine(cleanBody)
        }
    }

    fun exportContent(context: Context): String {
        val body = synchronized(lock) {
            val file = logFile(context)
            if (file.exists()) {
                try { file.readText() } catch (_: Throwable) { "" }
            } else {
                ""
            }
        }
        return exportContent(buildDiagnosticSnapshot(), body)
    }

    internal fun sanitizeMessage(raw: String): String {
        val singleLine = raw.replace('\r', ' ').replace('\n', ' ').trim()
        val noV4 = IPV4_REGEX.replace(singleLine, "<redacted>")
        val noV6 = IPV6_REGEX.replace(noV4, "<redacted>")
        return noV6.take(MAX_LINE_CHARS)
    }

    private fun sanitizeIso(raw: String, fallback: String = "UNKNOWN"): String {
        val clean = raw.trim().uppercase(Locale.ROOT)
        return if (clean.length == 2 && clean[0] in 'A'..'Z' && clean[1] in 'A'..'Z') clean else fallback
    }

    private fun sanitizePresetId(raw: String, isBuiltIn: Boolean): String {
        if (!isBuiltIn) return "custom"
        val clean = raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(32)
        return clean.ifBlank { "default" }
    }

    private fun timestamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT).format(Date())
}
