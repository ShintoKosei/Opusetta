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
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PreLaunchGuardConfig
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

enum class AuditLevel { PASS, WARN, FAIL }

data class AuditCheckItem(
    val id: String,
    val title: String,
    val level: AuditLevel,
    val summary: String,
    val detail: String,
)

data class IpAuditReport(
    val overall: AuditLevel,
    val riskScore: Int?,
    val checks: List<AuditCheckItem>,
    val checkedAtMs: Long,
)

data class ExternalCheckerLink(
    val titleZh: String,
    val titleEn: String,
    val descZh: String,
    val descEn: String,
    val url: String,
) {
    fun title(isEn: Boolean) = if (isEn) titleEn else titleZh
    fun desc(isEn: Boolean) = if (isEn) descEn else descZh
}

object IpAuditEvaluator {
    fun isDomesticChineseDns(ip: String): Boolean =
        io.github.shintokosei.opusetta.model.Identifiers.isDomesticChineseDnsLiteral(ip)

    fun buildReport(
        claudeAiTrace: IpGeo.Result?,
        claudeComTrace: IpGeo.Result?,
        ipv4Trace: IpGeo.Result?,
        ipv6Trace: IpGeo.Result?,
        ipPure: IpGeo.Result?,
        ipInfo: IpGeo.Result?,
        ipApi: IpGeo.Result?,
        vpnActive: Boolean?,
        systemDns: List<String>,
        hookActive: Boolean,
        claudeScoped: Boolean,
        duetScoped: Boolean,
        config: ModuleConfig,
        isEn: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        ipApiIs: IpGeo.Result? = null,
        ipWho: IpGeo.Result? = null,
        cached: IpGeo.Result? = null,
    ): IpAuditReport {
        fun t(zh: String, en: String) = if (isEn) en else zh

        val checks = mutableListOf<AuditCheckItem>()
        val restricted = config.guard.normalizedBlockedCountries + PreLaunchGuardConfig.DEFAULT_BLOCKED_COUNTRIES
        val spoofRegion = config.findRegion(config.activeRegionId)
        val spoofIso = spoofRegion.iso.trim().uppercase(Locale.ROOT)

        // 1. Claude direct edge trace (claude.ai & claude.com)
        val aiCc = claudeAiTrace?.country?.uppercase(Locale.ROOT).orEmpty()
        val comCc = claudeComTrace?.country?.uppercase(Locale.ROOT).orEmpty()
        val claudeLevel = when {
            claudeAiTrace == null && claudeComTrace == null -> AuditLevel.FAIL
            aiCc in restricted || comCc in restricted -> AuditLevel.FAIL
            aiCc.isNotBlank() && comCc.isNotBlank() && aiCc != comCc -> AuditLevel.WARN
            aiCc.isNotBlank() && aiCc != spoofIso -> AuditLevel.WARN
            else -> AuditLevel.PASS
        }
        val claudeSummary = when (claudeLevel) {
            AuditLevel.FAIL -> if (aiCc in restricted || comCc in restricted) {
                t("目标出口命中受限地区，严禁访问！", "Target edge exit is in a restricted region!")
            } else {
                t("无法连接 claude.ai / claude.com 节点", "Cannot reach claude.ai / claude.com")
            }
            AuditLevel.WARN -> if (aiCc.isNotBlank() && aiCc != spoofIso) {
                t(
                    "出口可用，但地区 ${Identifiers.countryLabel(aiCc, isEn)} 与伪装 ${Identifiers.countryLabel(spoofIso, isEn)} 不一致",
                    "Reachable, but exit ${Identifiers.countryLabel(aiCc, isEn)} != spoof ${Identifiers.countryLabel(spoofIso, isEn)}",
                )
            } else {
                t("claude.ai 与 claude.com 出口地区存在分流差异", "claude.ai and claude.com routed to different countries")
            }
            AuditLevel.PASS -> t(
                "双域名出口正常 · ${Identifiers.countryLabel(aiCc.ifBlank { comCc }, isEn)}",
                "Both target domains exit cleanly via ${Identifiers.countryLabel(aiCc.ifBlank { comCc }, isEn)}",
            )
        }
        val claudeDetail = buildString {
            append("claude.ai: ")
            append(claudeAiTrace?.let { "${it.ip} (${it.country} · ${it.colo})" } ?: t("不可达", "Unreachable"))
            append("\nclaude.com: ")
            append(claudeComTrace?.let { "${it.ip} (${it.country} · ${it.colo})" } ?: t("不可达", "Unreachable"))
        }
        checks += AuditCheckItem(
            id = "claude_edges",
            title = t("目标服务出口校验", "Endpoint Exit Check"),
            level = claudeLevel,
            summary = claudeSummary,
            detail = claudeDetail,
        )

        // 2. Dual-stack IPv4 vs IPv6 bypass leak check
        val effectiveV6 = ipv6Trace
            ?: listOfNotNull(claudeAiTrace, claudeComTrace, ipPure).firstOrNull { it.ip.contains(':') }
        val v4Cc = ipv4Trace?.country?.uppercase(Locale.ROOT).orEmpty()
        val v6Cc = effectiveV6?.country?.uppercase(Locale.ROOT).orEmpty()
        val dualStackLevel = when {
            v4Cc in restricted || v6Cc in restricted -> AuditLevel.FAIL
            v4Cc.isNotBlank() && v6Cc.isNotBlank() && v4Cc != v6Cc -> AuditLevel.FAIL
            effectiveV6 != null -> AuditLevel.WARN
            ipv4Trace == null -> AuditLevel.WARN
            else -> AuditLevel.PASS
        }
        val dualStackSummary = when {
            v6Cc in restricted -> t(
                "高危：IPv6 出口位于 ${Identifiers.countryLabel(v6Cc, isEn)}，可能绕过代理直连！",
                "CRITICAL: IPv6 exits via ${Identifiers.countryLabel(v6Cc, isEn)} — possible proxy bypass!",
            )
            v4Cc in restricted -> t(
                "高危：IPv4 出口位于 ${Identifiers.countryLabel(v4Cc, isEn)}",
                "CRITICAL: IPv4 exits via ${Identifiers.countryLabel(v4Cc, isEn)}",
            )
            v4Cc.isNotBlank() && v6Cc.isNotBlank() && v4Cc != v6Cc -> t(
                "高危：IPv4 ($v4Cc) 与 IPv6 ($v6Cc) 归属国不一致",
                "CRITICAL: IPv4 ($v4Cc) and IPv6 ($v6Cc) country mismatch",
            )
            effectiveV6 != null -> t(
                "双栈同区 (${Identifiers.countryLabel(v6Cc, isEn)})；参考教程建议在代理关闭 IPv6 防绕过",
                "Dual-stack matches (${Identifiers.countryLabel(v6Cc, isEn)}); disabling IPv6 in proxy is recommended",
            )
            ipv4Trace != null -> t(
                "IPv6 未暴露，仅安全 IPv4 出口 (${Identifiers.countryLabel(v4Cc, isEn)})",
                "IPv6 disabled/not exposed; clean IPv4 exit (${Identifiers.countryLabel(v4Cc, isEn)})",
            )
            else -> t("无法探测纯 IPv4 出口", "Could not probe IPv4 exit")
        }
        val dualStackDetail = buildString {
            append("IPv4: ")
            append(ipv4Trace?.let { "${it.ip} (${it.country} · ${it.colo})" } ?: t("未获取到", "Unavailable"))
            append("\nIPv6: ")
            append(effectiveV6?.let { "${it.ip} (${it.country})" } ?: t("已关闭 / 不可达（推荐）", "Disabled / Unreachable (Recommended)"))
        }
        checks += AuditCheckItem(
            id = "dual_stack",
            title = t("IPv4 / IPv6 双栈防绕过", "IPv4 / IPv6 Leak Check"),
            level = dualStackLevel,
            summary = dualStackSummary,
            detail = dualStackDetail,
        )

        // 3. IP Purity, ASN, Datacenter/Proxy & Multi-DB Geolocation Consistency
        val liveIp = listOfNotNull(
            ipPure?.ip, ipInfo?.ip, ipApiIs?.ip, ipWho?.ip,
            claudeAiTrace?.ip, claudeComTrace?.ip, ipv4Trace?.ip,
        ).firstOrNull { it.isNotBlank() }.orEmpty()
        val effectiveCached = cached?.takeIf { c ->
            liveIp.isBlank() || c.ip.isBlank() || c.ip.equals(liveIp, ignoreCase = true)
        }

        val dbCountries = linkedMapOf<String, String>()
        if (aiCc.isNotBlank()) dbCountries["Cloudflare"] = aiCc
        ipPure?.country?.takeIf { it.isNotBlank() }?.let { dbCountries["IPPure"] = it.uppercase(Locale.ROOT) }
        ipInfo?.country?.takeIf { it.isNotBlank() }?.let { dbCountries["IPInfo"] = it.uppercase(Locale.ROOT) }
        ipApi?.country?.takeIf { it.isNotBlank() }?.let { dbCountries["ip-api"] = it.uppercase(Locale.ROOT) }
        ipApiIs?.country?.takeIf { it.isNotBlank() }?.let { dbCountries["ipapi.is"] = it.uppercase(Locale.ROOT) }
        ipWho?.country?.takeIf { it.isNotBlank() }?.let { dbCountries["ipwho.is"] = it.uppercase(Locale.ROOT) }
        effectiveCached?.country?.takeIf { it.isNotBlank() }?.let { cc ->
            val key = effectiveCached.source.ifBlank { "cache" }
            if (key !in dbCountries) dbCountries[key] = cc.uppercase(Locale.ROOT)
        }

        val uniqueDbCcs = dbCountries.values.distinct()
        val multiDbConflict = uniqueDbCcs.size > 1
        val anyRestrictedDb = uniqueDbCcs.any { it in restricted }
        val org = listOf(ipPure?.isp, ipInfo?.isp, ipApiIs?.isp, ipWho?.isp, ipApi?.isp, effectiveCached?.isp)
            .firstOrNull { !it.isNullOrBlank() }.orEmpty()
        val asn = listOf(ipPure?.asn, ipInfo?.asn, ipApiIs?.asn, ipWho?.asn, ipApi?.asn, effectiveCached?.asn)
            .firstOrNull { !it.isNullOrBlank() }.orEmpty()
        val hostname = listOf(ipInfo?.hostname, ipPure?.hostname, ipApiIs?.hostname, ipWho?.hostname, effectiveCached?.hostname)
            .firstOrNull { !it.isNullOrBlank() }.orEmpty()
        val cls = IpGeo.classify(org, asn, hostname)
        val sources = listOfNotNull(ipPure, ipInfo, ipApi, ipApiIs, ipWho, effectiveCached)

        // FlClash-aligned type merge priority: hosting > mobile > business/residential > unknown
        val isHosting = sources.any { it.hosting || it.isResidential == false } || cls.hosting
        val isTor = sources.any { it.tor }
        val isAbuser = sources.any { it.abuser }
        val isBroadcast = ipPure?.isBroadcast == true || effectiveCached?.isBroadcast == true

        // Multi-source flag consensus tally (inspired by FlClash IpQualityExt.tallyOf)
        val vpnReporters = sources.count { it.reportsVpnProxyTor || it.vpn }
        val vpnHits = sources.count { it.vpn }
        val isVpn = vpnHits > 0
        val proxyReporters = sources.count { it.reportsVpnProxyTor || it.proxy || it.source == "ip-api.com" } +
            if (cls.proxy) 1 else 0
        val proxyHits = sources.count { it.proxy } + if (cls.proxy) 1 else 0
        val isProxy = proxyHits > 0

        val isMobile = !isHosting && !isProxy && !isVpn && (sources.any { it.mobile } || cls.mobile)
        val isBusiness = !isHosting && !isProxy && !isVpn && !isMobile && sources.any { it.isBusiness }
        val isResidential = !isHosting && !isProxy && !isVpn && !isMobile && !isBusiness &&
            (sources.any { it.isResidential == true } || cls.residential)
        val city = listOf(ipPure?.city, ipInfo?.city, ipApiIs?.city, ipWho?.city, effectiveCached?.city)
            .firstOrNull { !it.isNullOrBlank() }.orEmpty()
        val exitTz = listOf(ipPure?.timezone, ipInfo?.timezone, ipApiIs?.timezone, ipWho?.timezone, effectiveCached?.timezone)
            .firstOrNull { !it.isNullOrBlank() }.orEmpty()
        val sourcesUnreachable = org.isBlank() && asn.isBlank()

        // Classification floor + FlClash additive factor penalties (vpn +15, proxy +20, abuser +55, tor +70).
        // A low/missing third-party fraud score never hides an obvious IDC / proxy / VPN / abuser exit.
        val floorRisk = when {
            isHosting -> 58
            isBusiness -> 18
            isMobile -> 10
            isResidential -> 8
            else -> 30
        }
        val vpnPenalty = if (vpnHits > 0 && vpnReporters > 0) Math.round(15.0 * vpnHits / vpnReporters).toInt() else 0
        val proxyPenalty = if (proxyHits > 0 && proxyReporters > 0) Math.round(20.0 * proxyHits / proxyReporters).toInt() else 0
        val torPenalty = if (isTor) 70 else 0
        val abuserPenalty = if (isAbuser) 55 else 0
        var heuristicRisk = floorRisk + vpnPenalty + proxyPenalty + torPenalty + abuserPenalty
        if (isTor) heuristicRisk = maxOf(heuristicRisk, 90)
        if (isAbuser) heuristicRisk = maxOf(heuristicRisk, 75)
        if (isProxy && isHosting) heuristicRisk = maxOf(heuristicRisk, 78)
        else if (isProxy) heuristicRisk = maxOf(heuristicRisk, 72)
        else if (isVpn && isHosting) heuristicRisk = maxOf(heuristicRisk, 73)
        else if (isVpn) heuristicRisk = maxOf(heuristicRisk, 65)
        if (isBroadcast) heuristicRisk = maxOf(heuristicRisk, 62)
        if (multiDbConflict) heuristicRisk += 25
        heuristicRisk = heuristicRisk.coerceIn(0, 95)

        val thirdPartyScore = listOfNotNull(ipPure?.fraudScore, ipApiIs?.fraudScore, effectiveCached?.fraudScore).maxOrNull()
        val computedRisk = when {
            anyRestrictedDb -> 95
            thirdPartyScore != null -> maxOf(thirdPartyScore, heuristicRisk)
            else -> heuristicRisk
        }.coerceIn(0, 100)
        val purityLevel = when {
            anyRestrictedDb || isTor || isAbuser || isProxy || computedRisk >= 60 -> AuditLevel.FAIL
            multiDbConflict || isHosting || isVpn || isBroadcast || computedRisk >= 30 -> AuditLevel.WARN
            else -> AuditLevel.PASS
        }
        val kindZh = when {
            isTor -> "Tor 出口节点"
            (isProxy || isVpn) && isHosting -> "代理 / VPN（机房段）"
            isProxy || isVpn -> "代理 / VPN"
            isAbuser && isHosting -> "高风险 / 滥用机房 IP"
            isAbuser -> "高风险 / 滥用 IP"
            isHosting -> "机房 / 托管 IP"
            isBroadcast -> "广播 / 异常段"
            isMobile -> "移动网络"
            isBusiness -> "商业 / 政企宽带"
            isResidential -> "住宅 / 宽带"
            else -> if (sourcesUnreachable) "未知类型（数据源不可达，建议重试）" else "未知类型（运营商未归类）"
        }
        val kindEn = when {
            isTor -> "Tor exit node"
            (isProxy || isVpn) && isHosting -> "Proxy/VPN (datacenter)"
            isProxy || isVpn -> "Proxy / VPN"
            isAbuser && isHosting -> "High-risk / abuser datacenter IP"
            isAbuser -> "High-risk / abuser IP"
            isHosting -> "Datacenter / Hosting IP"
            isBroadcast -> "Broadcast / abnormal range"
            isMobile -> "Mobile network"
            isBusiness -> "Business / Enterprise ISP"
            isResidential -> "Residential / ISP"
            else -> if (sourcesUnreachable) "Unknown (data sources unreachable — retry)" else "Unknown (unclassified ISP)"
        }
        val puritySummary = when {
            anyRestrictedDb -> t("多库定位包含受限国家，风控极高", "Geolocation DBs include restricted country")
            multiDbConflict -> t("多库归属国家不一致（疑似广播/脏 IP）", "Multi-DB country conflict (possible broadcast/dirty IP)")
            isTor || isAbuser || isProxy || isVpn -> t("识别为${kindZh} · 评估风险分 $computedRisk", "Flagged as $kindEn · Risk score $computedRisk")
            isHosting -> t(
                "${kindZh} · 评估风险分 $computedRisk（独享干净 VPS 可用，忌机场万人骑）",
                "$kindEn · Risk score $computedRisk (dedicated VPS ok; avoid shared airports)",
            )
            isMobile -> t("移动网络出口 · 评估风险分 $computedRisk", "Mobile exit · Risk score $computedRisk")
            isBusiness -> t("商业宽带出口 · 评估风险分 $computedRisk", "Business ISP exit · Risk score $computedRisk")
            isResidential -> t("住宅/宽带出口 · 评估风险分 $computedRisk（低风险）", "Residential/ISP exit · Risk score $computedRisk (Low risk)")
            sourcesUnreachable -> t(
                "${kindZh} · 评估风险分 $computedRisk",
                "$kindEn · Risk score $computedRisk",
            )
            else -> t(
                "${kindZh} · 评估风险分 $computedRisk（未能归类，建议核对运营商/ASN）",
                "$kindEn · Risk score $computedRisk (unclassified — check org/ASN)",
            )
        }
        val signals = buildList {
            if (ipApiIs?.hosting == true) add("ipapi.is:datacenter")
            if (ipApiIs?.vpn == true) add("ipapi.is:vpn")
            if (ipApiIs?.proxy == true) add("ipapi.is:proxy")
            if (ipApiIs?.tor == true) add("ipapi.is:tor")
            if (ipApiIs?.abuser == true) add("ipapi.is:abuser")
            if (ipPure?.isResidential == false) add("IPPure:non-residential")
            if (ipPure?.isBroadcast == true) add("IPPure:broadcast")
            if (cls.reason.isNotBlank() && (cls.hosting || cls.proxy)) add(cls.reason)
            if (multiDbConflict) add("multi-DB")
        }.distinct()
        val purityDetail = buildString {
            val displayOrg = if (isEn) org else IpGeo.translateChineseCarrier(org, asn)
            if (asn.isNotBlank() || displayOrg.isNotBlank()) {
                append(listOf(asn, displayOrg).filter { it.isNotBlank() }.joinToString(" · "))
            } else {
                append(t("数据源不可达（可重试）", "Sources unreachable (retry)"))
            }
            append("\n")
            append(t("判定: $kindZh", "Class: $kindEn"))
            if (signals.isNotEmpty()) {
                append("\n")
                append(t("命中依据: ", "Signals: "))
                append(signals.joinToString(" · "))
            }
            if (city.isNotBlank() || exitTz.isNotBlank()) {
                append("\n")
                append(listOf(city, exitTz).filter { it.isNotBlank() }.joinToString(" · "))
                if (exitTz.isNotBlank() && exitTz != spoofRegion.timezone) {
                    append(t("（伪装时区：${spoofRegion.timezone}）", " (Spoof TZ: ${spoofRegion.timezone})"))
                }
            }
            if (hostname.isNotBlank()) {
                append("\nrDNS: $hostname")
            }
            if (dbCountries.isNotEmpty()) {
                append("\n")
                append(t("多库对比: ", "Multi-DB: "))
                append(dbCountries.entries.joinToString(" · ") { "${it.key}=${it.value}" })
            }
        }
        checks += AuditCheckItem(
            id = "ip_purity",
            title = t("IP 纯净度与多库一致性", "IP Purity & Multi-DB Geo"),
            level = purityLevel,
            summary = puritySummary,
            detail = purityDetail,
        )

        // 4. VPN / TUN + System DNS leak check
        val cnDnsHits = systemDns.filter(::isDomesticChineseDns)
        val dnsLevel = when {
            cnDnsHits.isNotEmpty() -> AuditLevel.FAIL
            vpnActive == false -> AuditLevel.WARN
            else -> AuditLevel.PASS
        }
        val dnsSummary = when {
            cnDnsHits.isNotEmpty() -> t(
                "检测到国内 DNS (${cnDnsHits.joinToString(", ")})，存在 DNS 泄露风险！",
                "Domestic CN DNS detected (${cnDnsHits.joinToString(", ")}) — DNS leak risk!",
            )
            vpnActive == false -> t(
                "未检测到系统 VPN/TUN 虚拟网卡（请确认已开启 FlClash/Clash TUN 模式）",
                "No active Android VPN/TUN interface detected (enable TUN mode in proxy client)",
            )
            else -> t(
                "已开启 VPN/TUN 接管，未发现国内明文 DNS",
                "VPN/TUN active; no domestic CN DNS servers detected",
            )
        }
        val dnsDetail = buildString {
            append(t("VPN / TUN: ", "VPN / TUN: "))
            append(
                when (vpnActive) {
                    true -> t("已激活", "Active")
                    false -> t("未开启", "Inactive")
                    null -> t("未知", "Unknown")
                },
            )
            append("\nDNS: ")
            append(if (systemDns.isEmpty()) t("由代理接管 / 空", "Managed by proxy / empty") else systemDns.joinToString(", "))
        }
        checks += AuditCheckItem(
            id = "vpn_dns",
            title = t("TUN 虚拟网卡与 DNS 初筛", "VPN/TUN & System DNS"),
            level = dnsLevel,
            summary = dnsSummary,
            detail = dnsDetail,
        )

        // 5. Opusetta module & guard readiness
        val guardLevel = when {
            !hookActive || !config.masterEnabled -> AuditLevel.FAIL
            !config.guard.enabled || !config.guard.checkExitIp || (!claudeScoped && !duetScoped) -> AuditLevel.WARN
            else -> AuditLevel.PASS
        }
        val guardSummary = when {
            !hookActive -> t("LSPosed 模块未激活，伪装与断网熔断均未生效", "LSPosed module inactive — spoofing & guard not running")
            !config.masterEnabled -> t("全局伪装总开关已关闭", "Master spoofing switch is OFF")
            !claudeScoped && !duetScoped -> t("推荐目标应用均未加入 LSPosed 作用域", "Recommended target apps are not in LSPosed scope")
            !config.guard.enabled || !config.guard.checkExitIp -> t("建议开启启动前防泄漏守卫与出口 IP 强校验", "Enable startup shield and outbound IP verification")
            else -> t("模块、作用域与启动前熔断守卫全部就绪", "Module, scope, and startup shield are ready")
        }
        val guardDetail = t(
            "作用域: 主应用=${if (claudeScoped) "已勾选" else "未勾选"} · Duet=${if (duetScoped) "已勾选" else "未勾选"}\n伪装地区: ${Identifiers.countryLabel(spoofIso, false)} · 熔断守卫: ${if (config.guard.enabled) "已开启" else "已关闭"}",
            "Scope: Primary=${if (claudeScoped) "Yes" else "No"} · Duet=${if (duetScoped) "Yes" else "No"}\nSpoof: ${Identifiers.countryLabel(spoofIso, true)} · Guard: ${if (config.guard.enabled) "ON" else "OFF"}",
        )
        checks += AuditCheckItem(
            id = "module_guard",
            title = t("Opusetta 防封就绪度", "Opusetta Guard Readiness"),
            level = guardLevel,
            summary = guardSummary,
            detail = guardDetail,
        )

        val overall = when {
            checks.any { it.level == AuditLevel.FAIL } -> AuditLevel.FAIL
            checks.any { it.level == AuditLevel.WARN } -> AuditLevel.WARN
            else -> AuditLevel.PASS
        }

        return IpAuditReport(
            overall = overall,
            riskScore = computedRisk,
            checks = checks,
            checkedAtMs = nowMs,
        )
    }
}

object IpAudit {
    internal const val AUDIT_POOL_SIZE = 8
    internal const val AUDIT_TOTAL_BUDGET_MS = 7500L
    internal const val AUDIT_SOURCE_TIMEOUT_MS = 4000
    internal const val AUDIT_V6_TIMEOUT_MS = 3500

    @Volatile
    var lastReport: IpAuditReport? = null
        private set

    @Volatile
    var lastExitCountryIso: String = ""
        private set

    @Volatile
    var lastAuditIp: String = ""
        private set

    val EXTERNAL_CHECKERS: List<ExternalCheckerLink> = listOf(
        ExternalCheckerLink(
            titleZh = "目标服务连通性检测",
            titleEn = "Endpoint Connectivity Check",
            descZh = "检测 claude.com / claude.ai 出口、WebRTC、DNS 与中文环境遥测风险",
            descEn = "Checks claude.com / claude.ai exit, WebRTC, DNS & CN telemetry risk",
            url = "https://ip.net.coffee/claude/",
        ),
        ExternalCheckerLink(
            titleZh = "IPPure 纯净度体检",
            titleEn = "IPPure Purity & Fraud Score",
            descZh = "查看 IPPure 风险系数、原生/机房属性、人机流量比与 6 大数据库定位",
            descEn = "IPPure risk score, native/hosting type, human-bot ratio & 6-DB geo",
            url = "https://ippure.com/",
        ),
        ExternalCheckerLink(
            titleZh = "DNS 泄露专项检测",
            titleEn = "DNS Leak Detection",
            descZh = "排查解析出口是否暴露国内三大运营商 DNS",
            descEn = "Verify all DNS resolvers are overseas with zero domestic ISP leak",
            url = "https://ippure.com/DNS-Leak-Detect",
        ),
        ExternalCheckerLink(
            titleZh = "WebRTC 泄露专项检测",
            titleEn = "WebRTC Leak Detection",
            descZh = "通过国内外 STUN 节点测试浏览器是否暴露真实宽带/局域网 IP",
            descEn = "Tests domestic & global STUN servers for real IP / LAN leak",
            url = "https://ippure.com/Browser-WebRTC-Leak-Detect",
        ),
    )

    fun run(
        context: Context,
        config: ModuleConfig,
        hookState: HookState,
        isEn: Boolean,
    ): IpAuditReport {
        val (vpnActive, dnsServers) = inspectAndroidNetwork(context)
        val cached = IpGeo.last?.takeIf { System.currentTimeMillis() - IpGeo.lastAt < 120_000L }
        val pool = Executors.newFixedThreadPool(AUDIT_POOL_SIZE) { r ->
            Thread(r, "Opusetta-ip-audit").apply { isDaemon = true }
        }
        val deadlineMs = System.currentTimeMillis() + AUDIT_TOTAL_BUDGET_MS
        return try {
            val fAi = pool.submit(Callable { IpGeo.fetchCloudflareTrace("https://claude.ai/cdn-cgi/trace", AUDIT_SOURCE_TIMEOUT_MS) })
            val fCom = pool.submit(Callable { IpGeo.fetchCloudflareTrace("https://claude.com/cdn-cgi/trace", AUDIT_SOURCE_TIMEOUT_MS) })
            val fV4 = pool.submit(Callable { IpGeo.fetchCloudflareTrace("https://1.1.1.1/cdn-cgi/trace", AUDIT_SOURCE_TIMEOUT_MS) })
            val fV6 = pool.submit(Callable { IpGeo.fetchCloudflareTrace("https://[2606:4700:4700::1111]/cdn-cgi/trace", AUDIT_V6_TIMEOUT_MS) })
            val fPure = pool.submit(Callable { IpGeo.fetchIpPureInfo(AUDIT_SOURCE_TIMEOUT_MS) })
            val fInfo = pool.submit(Callable { IpGeo.fetchIpInfo(AUDIT_SOURCE_TIMEOUT_MS) })
            val fApiIs = pool.submit(Callable { IpGeo.fetchIpApiIs(AUDIT_SOURCE_TIMEOUT_MS) })
            val fWhois = pool.submit(Callable { IpGeo.fetchIpWhoIs(null, AUDIT_SOURCE_TIMEOUT_MS) })

            fun <T> await(f: java.util.concurrent.Future<T>, maxMs: Long = 5000L): T? {
                if (f.isDone) return try { f.get() } catch (_: Throwable) { null }
                val rem = minOf(maxMs, (deadlineMs - System.currentTimeMillis()).coerceAtLeast(0L))
                if (rem <= 0L) {
                    return if (f.isDone) try { f.get() } catch (_: Throwable) { null } else null
                }
                return try { f.get(rem, TimeUnit.MILLISECONDS) } catch (_: Throwable) { null }
            }

            val ai = await(fAi, 5000L)
            val com = await(fCom, 5000L)
            val v4 = await(fV4, 5000L)
            val v6 = await(fV6, 4000L)
            val pure = await(fPure, 5000L)
            val info = await(fInfo, 5000L)
            val apiIs = await(fApiIs, 5000L)
            val whois = await(fWhois, 5000L)

            val report = IpAuditEvaluator.buildReport(
                claudeAiTrace = ai,
                claudeComTrace = com,
                ipv4Trace = v4,
                ipv6Trace = v6,
                ipPure = pure,
                ipInfo = info,
                ipApi = null,
                vpnActive = vpnActive,
                systemDns = dnsServers,
                hookActive = hookState.isActive,
                claudeScoped = hookState.claudeInScope,
                duetScoped = hookState.duetInScope,
                config = config,
                isEn = isEn,
                ipApiIs = apiIs,
                ipWho = whois,
                cached = cached,
            )
            val exitIso = listOfNotNull(ai?.country, com?.country, pure?.country, info?.country, apiIs?.country, whois?.country, v4?.country)
                .map { it.trim().uppercase(Locale.ROOT) }
                .firstOrNull { it.length == 2 && it[0] in 'A'..'Z' && it[1] in 'A'..'Z' }
                .orEmpty()
            val auditIp = listOfNotNull(pure?.ip, info?.ip, apiIs?.ip, whois?.ip, ai?.ip, com?.ip, v4?.ip)
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
            lastExitCountryIso = exitIso
            lastAuditIp = auditIp
            lastReport = report
            report
        } finally {
            pool.shutdownNow()
        }
    }

    private fun inspectAndroidNetwork(context: Context): Pair<Boolean?, List<String>> = try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null to emptyList()
        val active = cm.activeNetwork ?: return false to emptyList()
        val caps = cm.getNetworkCapabilities(active)
        val vpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ?: false
        val lp = cm.getLinkProperties(active)
        val dns = lp?.dnsServers?.mapNotNull { it.hostAddress }?.distinct().orEmpty()
        vpn to dns
    } catch (_: Throwable) {
        null to emptyList()
    }
}
