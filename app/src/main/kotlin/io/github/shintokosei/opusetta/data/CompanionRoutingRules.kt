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

package io.github.shintokosei.opusetta.data

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject

enum class RoutingFormat {
    CLASH_MIHOMO,
    SING_BOX,
    V2RAYNG_NEKOBOX,
}

data class DetectedRoutingClient(
    val packageName: String,
    val displayName: String,
)

/**
 * Pure-offline companion domain routing snippet generator.
 * Never declares any VPN service, subscription URL, or third-party download link.
 */
object CompanionRoutingRules {
    val DOMAINS: List<String>
        get() = CompanionRoutingDomains.DOMAINS

    private val CLASH_CLIENTS = listOf(
        "com.follow.clash" to "FlClash",
        "com.github.metacubex.clash.meta" to "CMFA",
        "com.nebula.clashmi" to "ClashMi",
        "com.github.kr328.clash" to "Clash",
    )

    private val SINGBOX_CLIENTS = listOf(
        "io.nekohasekai.sfa" to "sing-box",
    )

    private val V2RAY_CLIENTS = listOf(
        "com.v2ray.ang" to "v2rayNG",
        "moe.nb4a" to "NekoBox",
    )

    fun detectClient(context: Context, format: RoutingFormat): DetectedRoutingClient? {
        val pm = context.packageManager ?: return null
        val candidates = when (format) {
            RoutingFormat.CLASH_MIHOMO -> CLASH_CLIENTS
            RoutingFormat.SING_BOX -> SINGBOX_CLIENTS
            RoutingFormat.V2RAYNG_NEKOBOX -> V2RAY_CLIENTS
        }
        for ((pkg, name) in candidates) {
            val intent = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
            if (intent != null) {
                return DetectedRoutingClient(pkg, name)
            }
        }
        return null
    }

    fun launchClient(context: Context, packageName: String): Boolean {
        val intent = runCatching { context.packageManager?.getLaunchIntentForPackage(packageName) }.getOrNull()
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun generate(
        format: RoutingFormat,
        preferNekoBox: Boolean = false,
        domains: List<String> = DOMAINS,
    ): String = when (format) {
        RoutingFormat.CLASH_MIHOMO -> generateClashYaml(domains)
        RoutingFormat.SING_BOX -> generateSingBoxJson(domains)
        RoutingFormat.V2RAYNG_NEKOBOX -> if (preferNekoBox) generateNekoBoxLines(domains) else generateV2rayNgJson(domains)
    }

    fun generateClashYaml(domains: List<String> = DOMAINS): String = buildString {
        appendLine("rules:")
        for (d in domains) {
            append("  - DOMAIN-SUFFIX,").append(d).appendLine(",PROXY")
        }
    }.trimEnd()

    fun generateSingBoxJson(domains: List<String> = DOMAINS): String {
        val rule = JSONObject().apply {
            put("domain_suffix", JSONArray(domains))
            put("outbound", "proxy")
        }
        val root = JSONObject().apply {
            put("route", JSONObject().put("rules", JSONArray().put(rule)))
        }
        return root.toString(2)
    }

    fun generateV2rayNgJson(domains: List<String> = DOMAINS): String {
        val item = JSONObject().apply {
            put("remarks", "Opusetta Companion Routing")
            put("domain", JSONArray(domains.map { "domain:$it" }))
            put("outboundTag", "proxy")
            put("enabled", true)
        }
        return JSONArray().put(item).toString(2)
    }

    fun generateNekoBoxLines(domains: List<String> = DOMAINS): String = domains.joinToString("\n") { "domain:$it" }
}
