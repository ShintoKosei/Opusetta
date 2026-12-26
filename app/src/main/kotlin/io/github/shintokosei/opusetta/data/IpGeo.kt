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

import android.util.Log
import io.github.shintokosei.opusetta.BuildConfig
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object IpGeo {
    private const val TAG = "Opusetta"
    private val UA = "Opusetta/${BuildConfig.VERSION_NAME}"

    data class Result(
        val ip: String,
        val country: String,
        val colo: String = "",
        val isp: String = "",
        val asn: String = "",
        val city: String = "",
        val timezone: String = "",
        val hostname: String = "",
        val fraudScore: Int? = null,
        val isResidential: Boolean? = null,
        val isBroadcast: Boolean? = null,
        val hosting: Boolean = false,
        val proxy: Boolean = false,
        val mobile: Boolean = false,
        val source: String = "",
        val vpn: Boolean = false,
        val tor: Boolean = false,
        val abuser: Boolean = false,
        val isBusiness: Boolean = false,
        val reportsVpnProxyTor: Boolean = false,
        val matchReason: String = "",
    ) {
        fun isHostingEffective(): Boolean =
            hosting || isResidential == false || classify(isp, asn, hostname).hosting

        fun isProxyEffective(): Boolean =
            proxy || vpn || tor || classify(isp, asn, hostname).proxy

        val risky: Boolean
            get() {
                val cls = classify(isp, asn, hostname)
                return hosting || proxy || vpn || tor || abuser ||
                    isResidential == false || cls.hosting || cls.proxy ||
                    (fraudScore != null && fraudScore >= 50)
            }

        /**
         * Unified FlClash-inspired risk score (0 = cleanest, 100 = riskiest) combining network
         * type floor, additive VPN/Proxy/Tor/Abuser penalties, and third-party fraud scores so a
         * low third-party score never hides an obvious datacenter/proxy/abuser exit on Home UI.
         */
        fun effectiveRiskScore(): Int {
            val cls = classify(isp, asn, hostname)
            val effHosting = hosting || cls.hosting || isResidential == false
            val effProxy = proxy || cls.proxy
            val effMobile = !effHosting && !effProxy && !vpn && (mobile || cls.mobile)
            val effRes = !effHosting && !effProxy && !vpn && !effMobile && !isBusiness &&
                (isResidential == true || cls.residential)
            val base = when {
                effHosting -> 58
                isBusiness -> 18
                effMobile -> 10
                effRes -> 8
                else -> 30
            }
            var heuristic = base
            if (vpn) heuristic = maxOf(heuristic + 15, if (effHosting) 73 else 65)
            if (effProxy) heuristic = maxOf(heuristic + 20, if (effHosting) 78 else 72)
            if (abuser) heuristic = maxOf(heuristic + 55, 75)
            if (tor) heuristic = maxOf(heuristic + 70, 90)
            if (isBroadcast == true) heuristic = maxOf(heuristic, 62)
            heuristic = heuristic.coerceIn(0, 95)
            return maxOf(fraudScore ?: 0, heuristic).coerceIn(0, 100)
        }

        fun kindLabel(isEn: Boolean): String {
            val cls = classify(isp, asn, hostname)
            val effHosting = hosting || isResidential == false || cls.hosting
            val effProxy = proxy || cls.proxy
            val effMobile = !effHosting && !effProxy && !vpn && (mobile || cls.mobile)
            val effRes = !effHosting && !effProxy && !vpn && !effMobile && !isBusiness &&
                (isResidential == true || cls.residential)
            return when {
                tor -> if (isEn) "Tor Exit" else "Tor 出口"
                effProxy || vpn -> if (isEn) "Proxy / VPN" else "代理 / VPN"
                abuser -> if (isEn) "High-Risk / Abuser" else "高风险 / 滥用 IP"
                effHosting -> if (isEn) "Datacenter IP" else "机房 IP"
                isBroadcast == true -> if (isEn) "Broadcast IP" else "广播 IP"
                effMobile -> if (isEn) "Mobile" else "移动网络"
                isBusiness -> if (isEn) "Business ISP" else "商业宽带"
                effRes -> if (isEn) "Residential IP" else "住宅 IP"
                else -> if (isEn) "ISP / Unknown" else "普通宽带 / 未知"
            }
        }

        fun displayIsp(isEn: Boolean): String = if (isEn) isp else translateChineseCarrier(isp, asn)
    }

    /**
     * Local ASN / org / hostname heuristic with explicit match provenance so a missing IPPure
     * response (or low third-party fraud score) never downgrades an obvious IDC / proxy exit.
     */
    data class Classification(
        val hosting: Boolean,
        val proxy: Boolean,
        val mobile: Boolean,
        val residential: Boolean,
        val score: Int,
        val tag: String,
        val reason: String = "",
    )

    fun classify(isp: String, asn: String = "", hostname: String = ""): Classification {
        val text = "${isp.lowercase(Locale.ROOT)} ${hostname.lowercase(Locale.ROOT)} ${asn.lowercase(Locale.ROOT)}"
        val asnCode = asn.trim().uppercase(Locale.ROOT).substringBefore(' ')
        val hostingAsnHit = asnCode.takeIf { it in HOSTING_ASNS }
        val hostingTokenHit = HOSTING_HINTS.firstOrNull { containsToken(text, it) }
        val hosting = hostingAsnHit != null || hostingTokenHit != null
        val proxyTokenHit = PROXY_HINTS.firstOrNull { containsToken(text, it) }
        val proxy = proxyTokenHit != null
        val mobileTokenHit = if (!hosting && !proxy) MOBILE_HINTS.firstOrNull { containsToken(text, it) } else null
        val mobile = mobileTokenHit != null
        val resTokenHit = if (!hosting && !proxy && !mobile) RESIDENTIAL_HINTS.firstOrNull { containsToken(text, it) } else null
        val residential = resTokenHit != null
        val score = when {
            hosting && proxy -> 78
            proxy -> 72
            hosting -> 58
            mobile -> 10
            residential -> 8
            else -> 30
        }
        val tag = when {
            proxy -> "proxy"
            hosting -> "hosting"
            mobile -> "mobile"
            residential -> "residential"
            else -> "unknown"
        }
        val reason = when {
            proxyTokenHit != null && hostingAsnHit != null -> "proxy:$proxyTokenHit,$hostingAsnHit"
            proxyTokenHit != null && hostingTokenHit != null -> "proxy:$proxyTokenHit,hosting:$hostingTokenHit"
            proxyTokenHit != null -> "proxy:$proxyTokenHit"
            hostingAsnHit != null -> hostingAsnHit
            hostingTokenHit != null -> "hosting:$hostingTokenHit"
            mobileTokenHit != null -> "mobile:$mobileTokenHit"
            resTokenHit != null -> "isp:$resTokenHit"
            else -> ""
        }
        return Classification(hosting, proxy, mobile, residential, score, tag, reason)
    }

    private fun containsToken(text: String, token: String): Boolean {
        if (token.isEmpty()) return false
        val needLeftBoundary = token.first().isLetterOrDigit()
        val needRightBoundary = token.last().isLetterOrDigit()
        var from = 0
        while (true) {
            val idx = text.indexOf(token, from)
            if (idx < 0) return false
            val end = idx + token.length
            val leftOk = !needLeftBoundary || idx == 0 || !text[idx - 1].isLetterOrDigit()
            val rightOk = !needRightBoundary || end >= text.length || !text[end].isLetterOrDigit()
            if (leftOk && rightOk) return true
            from = idx + 1
        }
    }

    fun translateChineseCarrier(isp: String, asn: String = ""): String {
        val raw = isp.trim()
        val lower = raw.lowercase(Locale.ROOT)
        val asnCode = asn.trim().uppercase(Locale.ROOT).substringBefore(' ')
        val translated = when {
            asnCode == "AS4809" || lower.contains("cn2") -> "中国电信 CN2"
            asnCode in setOf("AS4134", "AS4812", "AS4816", "AS4813", "AS134774", "AS23724", "AS140061") ||
                lower.contains("chinanet") || lower.contains("china telecom") || lower.contains("chinatelecom") ||
                lower.contains("ct-hangzhou") || lower.contains("chinatelecom-") -> "中国电信"
            asnCode == "AS9929" -> "中国联通 9929"
            asnCode in setOf("AS4837", "AS17621", "AS17622", "AS17623", "AS17816", "AS10099", "AS4808") ||
                lower.contains("china169") || lower.contains("china unicom") || lower.contains("chinaunicom") ||
                lower.contains("cncgroup") || lower.contains("cucc") || lower.contains("unicom") -> "中国联通"
            asnCode in setOf("AS9808", "AS56040", "AS56041", "AS56042", "AS56044", "AS56046", "AS56047", "AS56048", "AS24400", "AS58453") ||
                lower.contains("china mobile") || lower.contains("chinamobile") || lower.contains("cmnet") ||
                lower.contains("cmcc") || lower.contains("cmi ") -> "中国移动"
            asnCode in setOf("AS7641", "AS134768", "AS138949") ||
                lower.contains("china broadcasting") || lower.contains("china broadcast") || lower.contains("cbn") -> "中国广电"
            asnCode == "AS4538" || lower.contains("cernet") || lower.contains("china education") -> "中国教育网"
            asnCode == "AS7497" || lower.contains("cstnet") -> "中国科技网"
            asnCode in setOf("AS17964", "AS9394") || lower.contains("dr.peng") || lower.contains("great wall") || lower.contains("chinatie") || lower.contains("crcc") -> "中国铁通 / 鹏博士"
            asnCode in setOf("AS37963", "AS45102") || lower.contains("alibaba") || lower.contains("aliyun") -> "阿里云"
            asnCode in setOf("AS45090", "AS132203") || lower.contains("tencent") -> "腾讯云"
            asnCode == "AS136907" || lower.contains("huawei cloud") -> "华为云"
            asnCode == "AS4760" || lower.contains("pccw") || lower.contains("hkt") -> "香港电讯 (HKT)"
            asnCode == "AS9269" || lower.contains("hkbn") -> "香港宽频 (HKBN)"
            asnCode == "AS4609" || lower.contains("macau telecom") || lower.contains("ctm") -> "澳门电讯 (CTM)"
            asnCode == "AS3462" || lower.contains("chunghwa") || lower.contains("hinet") -> "中华电信 (HiNet)"
            else -> null
        }
        return translated ?: raw
    }

    @Volatile var last: Result? = null
        private set
    @Volatile var lastAt: Long = 0L
        private set
    @Volatile var lastError: String? = null
        private set

    private const val CF_TRACE_HOST_URL = "https://www.cloudflare.com/cdn-cgi/trace"

    fun query(includeReputation: Boolean = true, onBasic: ((Result) -> Unit)? = null): Result? =
        queryWithBudget(
            includeReputation = includeReputation,
            raceTimeoutMs = 6000L,
            repTimeoutMs = 4500,
            onBasic = onBasic,
        )

    fun queryWithBudget(
        includeReputation: Boolean = true,
        raceTimeoutMs: Long = 6000L,
        repTimeoutMs: Int = 4500,
        onBasic: ((Result) -> Unit)? = null,
    ): Result? {
        val base = fetchBasicRace(raceTimeoutMs)
        if (base == null) {
            lastError = "Network unreachable"
            Log.w(TAG, "IpGeo: basic race failed")
            return null
        }
        last = base
        onBasic?.invoke(base)

        if (!includeReputation || Thread.currentThread().isInterrupted) {
            lastAt = System.currentTimeMillis()
            lastError = null
            Log.i(TAG, "IpGeo (fast): ${base.ip} ${base.country} ${base.colo}")
            return base
        }

        val merged = fetchReputationChain(base, repTimeoutMs)
        last = merged
        lastAt = System.currentTimeMillis()
        lastError = null
        Log.i(TAG, "IpGeo: ${merged.ip} ${merged.country} ${merged.colo} ${merged.kindLabel(true)} ${merged.isp}")
        return merged
    }

    /**
     * Tier-0 stealth exit-IP probe: sends a single request to CF_TRACE_HOST_URL first.
     * Short-circuits immediately on mismatch/block or when reputation isn't required so
     * secondary GeoIP domains are never contacted unnecessarily.
     */
    fun queryStealthTier0(
        includeReputation: Boolean,
        shouldShortCircuit: (Result) -> Boolean,
        tier0TimeoutMs: Int = 2_400,
        fallbackRaceTimeoutMs: Long = 2_800L,
        repTimeoutMs: Int = 2_000,
        tier0Fetcher: (Int) -> Result? = { timeoutMs -> fetchCloudflareTrace(CF_TRACE_HOST_URL, timeoutMs) },
        fallbackRaceFetcher: (Long) -> Result? = { timeoutMs -> fetchBasicRace(timeoutMs) },
        reputationFetcher: (Result, Int) -> Result = { b, timeoutMs -> fetchReputationChain(b, timeoutMs) },
    ): Result? {
        val t0 = tier0Fetcher(tier0TimeoutMs)
        val base = if (t0 != null) {
            t0
        } else {
            if (Thread.currentThread().isInterrupted) return null
            fallbackRaceFetcher(fallbackRaceTimeoutMs)
        }
        if (base == null) {
            lastError = "Network unreachable"
            return null
        }
        last = base
        if (!includeReputation || shouldShortCircuit(base) || Thread.currentThread().isInterrupted) {
            lastAt = System.currentTimeMillis()
            lastError = null
            return base
        }
        val merged = reputationFetcher(base, repTimeoutMs)
        last = merged
        lastAt = System.currentTimeMillis()
        lastError = null
        return merged
    }

    private fun fetchReputationChain(base: Result, repTimeoutMs: Int): Result {
        val rt = repTimeoutMs.coerceIn(1000, 4500)
        val rep = fetchIpPureInfo(rt)
            ?: (if (Thread.currentThread().isInterrupted) null else fetchIpInfo(rt))
            ?: (if (Thread.currentThread().isInterrupted) null else fetchIpWhoIs(base.ip, rt))
            ?: (if (Thread.currentThread().isInterrupted) null else fetchIpApiIs(rt))
        return if (rep != null) {
            base.copy(
                country = rep.country.ifBlank { base.country },
                isp = rep.isp.ifBlank { base.isp },
                asn = rep.asn.ifBlank { base.asn },
                city = rep.city.ifBlank { base.city },
                timezone = rep.timezone.ifBlank { base.timezone },
                hostname = rep.hostname.ifBlank { base.hostname },
                fraudScore = rep.fraudScore ?: base.fraudScore,
                isResidential = rep.isResidential ?: base.isResidential,
                isBroadcast = rep.isBroadcast ?: base.isBroadcast,
                hosting = rep.hosting || base.hosting,
                proxy = rep.proxy || base.proxy,
                mobile = rep.mobile || base.mobile,
                vpn = rep.vpn || base.vpn,
                tor = rep.tor || base.tor,
                abuser = rep.abuser || base.abuser,
                isBusiness = rep.isBusiness || base.isBusiness,
                reportsVpnProxyTor = rep.reportsVpnProxyTor || base.reportsVpnProxyTor,
                matchReason = rep.matchReason.ifBlank { base.matchReason },
                source = rep.source.ifBlank { base.source },
            )
        } else {
            base
        }
    }

    private fun fetchBasicRace(raceTimeoutMs: Long = 6000L): Result? {
        val reqTimeout = raceTimeoutMs.toInt().coerceIn(1200, 4500)
        val pool = Executors.newFixedThreadPool(3) { r ->
            Thread(r, "Opusetta-ip-probe").apply { isDaemon = true }
        }
        return try {
            val tasks = listOf(
                Callable {
                    // Pure-IP DNS-free endpoint: avoids slow VPN/FlClash DNS warmup stalls
                    fetchCloudflareTrace("https://1.1.1.1/cdn-cgi/trace", reqTimeout)
                        ?: throw IllegalStateException()
                },
                Callable {
                    fetchCloudflareTrace(CF_TRACE_HOST_URL, reqTimeout)
                        ?: throw IllegalStateException()
                },
                Callable {
                    fetchIpWhoIs(null, reqTimeout) ?: throw IllegalStateException()
                },
            )
            pool.invokeAny(tasks, raceTimeoutMs.coerceAtLeast(1000L), TimeUnit.MILLISECONDS)
        } catch (_: Throwable) {
            null
        } finally {
            pool.shutdownNow()
        }
    }

    internal fun fetchCloudflareTrace(urlStr: String, timeoutMs: Int = 4500): Result? {
        val body = httpGet(urlStr, timeoutMs) ?: return null
        return parseCloudflareTrace(body)
    }

    internal fun fetchIpPureInfo(timeoutMs: Int = 4500): Result? {
        val body = httpGet("https://my.ippure.com/v1/info", timeoutMs) ?: return null
        return parseIpPureInfo(body)
    }

    internal fun parseIpPureInfo(body: String): Result? = runCatching {
        val obj = JSONObject(body)
        val ip = obj.optString("ip", "").takeIf { it.isNotBlank() } ?: return null
        val cc = obj.optString("countryCode", "").uppercase(Locale.ROOT)
        val org = obj.optString("asOrganization", "")
        val asnInt = obj.optInt("asn", 0)
        val asn = if (asnInt > 0) "AS$asnInt" else ""
        val city = obj.optString("city", "")
        val tz = obj.optString("timezone", "")
        val fraudScore = if (obj.has("fraudScore") && !obj.isNull("fraudScore")) obj.optInt("fraudScore") else null
        val isRes = if (obj.has("isResidential") && !obj.isNull("isResidential")) obj.optBoolean("isResidential") else null
        val isBroadcast = if (obj.has("isBroadcast") && !obj.isNull("isBroadcast")) obj.optBoolean("isBroadcast") else null
        val cls = classify(org, asn, "")
        val looksHosting = isRes == false || cls.hosting
        Result(
            ip = ip,
            country = cc,
            isp = org,
            asn = asn,
            city = city,
            timezone = tz,
            fraudScore = fraudScore,
            isResidential = isRes ?: if (cls.residential) true else null,
            isBroadcast = isBroadcast,
            hosting = looksHosting,
            proxy = cls.proxy,
            mobile = cls.mobile,
            matchReason = cls.reason,
            source = "IPPure",
        )
    }.getOrNull()

    internal fun fetchIpInfo(timeoutMs: Int = 4500): Result? {
        val body = httpGet("https://ipinfo.io/json", timeoutMs) ?: return null
        return parseIpInfo(body)
    }

    internal fun parseIpInfo(body: String): Result? = runCatching {
        val obj = JSONObject(body)
        val ip = obj.optString("ip", "").takeIf { it.isNotBlank() } ?: return null
        val cc = obj.optString("country", "").uppercase(Locale.ROOT)
        val orgRaw = obj.optString("org", "")
        val asn = if (orgRaw.startsWith("AS")) orgRaw.substringBefore(' ') else ""
        val isp = if (orgRaw.startsWith("AS")) orgRaw.substringAfter(' ', orgRaw) else orgRaw
        val hostname = obj.optString("hostname", "")
        val city = obj.optString("city", "")
        val tz = obj.optString("timezone", "")
        val cls = classify(isp, asn, hostname)
        val looksHosting = cls.hosting
        Result(
            ip = ip,
            country = cc,
            isp = isp,
            asn = asn,
            city = city,
            timezone = tz,
            hostname = hostname,
            isResidential = if (cls.residential) true else if (cls.hosting) false else null,
            hosting = looksHosting,
            proxy = cls.proxy,
            mobile = cls.mobile,
            matchReason = cls.reason,
            source = "IPInfo",
        )
    }.getOrNull()

    internal fun looksLikeHosting(isp: String, hostname: String): Boolean =
        classify(isp, "", hostname).hosting

    internal fun parseCloudflareTrace(body: String): Result? {
        val map = HashMap<String, String>()
        body.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }
        val ip = map["ip"]?.takeIf { it.isNotBlank() } ?: return null
        val loc = map["loc"].orEmpty().uppercase(Locale.ROOT)
        val colo = map["colo"].orEmpty()
        return Result(ip = ip, country = loc, colo = colo, source = "Cloudflare")
    }

    internal fun fetchIpWhoIs(ip: String?, timeoutMs: Int = 4500): Result? {
        val url = if (ip.isNullOrBlank()) "https://ipwho.is/" else "https://ipwho.is/$ip"
        val body = httpGet(url, timeoutMs) ?: return null
        return parseIpWhoIs(body)
    }

    internal fun parseIpWhoIs(body: String): Result? = runCatching {
        val obj = JSONObject(body)
        if (!obj.optBoolean("success", true)) return null
        val ip = obj.optString("ip", "").takeIf { it.isNotBlank() } ?: return null
        val cc = obj.optString("country_code", "").uppercase(Locale.ROOT)
        if (cc.isBlank()) return null
        val conn = obj.optJSONObject("connection")
        val isp = conn?.optString("isp", "").orEmpty().ifBlank { conn?.optString("org", "").orEmpty() }
        val asn = conn?.optInt("asn", 0)?.takeIf { it > 0 }?.let { "AS$it" }.orEmpty()
        val cls = classify(isp, asn, "")
        Result(
            ip = ip,
            country = cc,
            isp = isp,
            asn = asn,
            isResidential = if (cls.residential) true else if (cls.hosting) false else null,
            hosting = cls.hosting,
            proxy = cls.proxy,
            mobile = cls.mobile,
            matchReason = cls.reason,
            source = "ipwho.is",
        )
    }.getOrNull()


    internal fun parseIpApiReputation(ip: String, body: String): Result? = runCatching {
        val obj = JSONObject(body)
        if (obj.optString("status") != "success") return null
        val isp = obj.optString("isp", "").ifBlank { obj.optString("org", "") }
        val asn = obj.optString("as", "")
        val cls = classify(isp, asn, "")
        Result(
            ip = ip,
            country = obj.optString("countryCode", "").uppercase(Locale.ROOT),
            isp = isp,
            asn = asn,
            hosting = obj.optBoolean("hosting", false) || cls.hosting,
            proxy = obj.optBoolean("proxy", false) || cls.proxy,
            mobile = obj.optBoolean("mobile", false) || cls.mobile,
            matchReason = cls.reason,
            source = "ip-api.com",
        )
    }.getOrNull()

    internal fun fetchIpApiIs(timeoutMs: Int = 4500, ip: String? = null): Result? {
        val url = if (ip.isNullOrBlank()) "https://api.ipapi.is/" else "https://api.ipapi.is/?q=$ip"
        val body = httpGet(url, timeoutMs) ?: return null
        return parseIpApiIs(body)
    }

    private fun parseAbuserRatio(raw: String?): Double? {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return null
        return s.substringBefore(' ').toDoubleOrNull()?.takeIf { it in 0.0..1.0 }
    }

    internal fun parseIpApiIs(body: String): Result? = runCatching {
        val obj = JSONObject(body)
        val ip = obj.optString("ip", "").takeIf { it.isNotBlank() } ?: return null
        val loc = obj.optJSONObject("location")
        val cc = loc?.optString("country_code", "").orEmpty().uppercase(Locale.ROOT)
        val asnObj = obj.optJSONObject("asn")
        val companyObj = obj.optJSONObject("company")
        val asnInt = asnObj?.optInt("asn", 0) ?: 0
        val asn = if (asnInt > 0) "AS$asnInt" else ""
        val isp = companyObj?.optString("name", "").orEmpty()
            .ifBlank { asnObj?.optString("org", "").orEmpty() }
        val declaredType = companyObj?.optString("type", "").orEmpty()
            .ifBlank { asnObj?.optString("type", "").orEmpty() }
            .lowercase(Locale.ROOT)
        val cls = classify(isp, asn, "")
        val datacenter = obj.optBoolean("is_datacenter", false) || declaredType == "hosting"
        val isMobileApi = obj.optBoolean("is_mobile", false)
        val isVpnApi = obj.optBoolean("is_vpn", false)
        val isProxyApi = obj.optBoolean("is_proxy", false)
        val isTorApi = obj.optBoolean("is_tor", false)
        val isAbuserApi = obj.optBoolean("is_abuser", false)
        val isBusinessApi = !datacenter && !isMobileApi && declaredType in BUSINESS_ORG_TYPES
        val isResApi = !datacenter && !isMobileApi && !isBusinessApi && declaredType == "isp"
        val reportsFlags = obj.has("is_vpn") && obj.has("is_proxy") && obj.has("is_tor")

        // FlClash-aligned risk score from structured ipapi.is flags + optional abuser_score ratio
        var flRisk = when {
            datacenter -> 25
            isBusinessApi -> 10
            else -> 0
        }
        if (isVpnApi) flRisk += 15
        if (isProxyApi) flRisk += 20
        if (isTorApi) flRisk += 70
        if (isAbuserApi) flRisk += 55
        val abuserRatio = listOfNotNull(
            parseAbuserRatio(companyObj?.optString("abuser_score", "")),
            parseAbuserRatio(asnObj?.optString("abuser_score", "")),
        ).maxOrNull()
        if (!isAbuserApi && abuserRatio != null && abuserRatio >= 0.05) {
            flRisk += (abuserRatio * 60.0).toInt().coerceAtMost(35)
        }
        val derivedFraudScore = if (reportsFlags || flRisk > 0) flRisk.coerceIn(0, 100) else null

        val effectiveHosting = datacenter || cls.hosting
        val effectiveProxy = isProxyApi || cls.proxy
        Result(
            ip = ip,
            country = cc,
            isp = isp,
            asn = asn,
            city = loc?.optString("city", "").orEmpty(),
            timezone = loc?.optString("timezone", "").orEmpty(),
            fraudScore = derivedFraudScore,
            isResidential = when {
                effectiveHosting -> false
                isResApi && !effectiveProxy && !isVpnApi && !isTorApi -> true
                cls.residential && !effectiveProxy && !isVpnApi && !isTorApi && !isBusinessApi -> true
                else -> null
            },
            hosting = effectiveHosting,
            proxy = effectiveProxy,
            mobile = !effectiveHosting && (isMobileApi || cls.mobile),
            vpn = isVpnApi,
            tor = isTorApi,
            abuser = isAbuserApi,
            isBusiness = isBusinessApi,
            reportsVpnProxyTor = reportsFlags,
            matchReason = cls.reason,
            source = "ipapi.is",
        )
    }.getOrNull()

    private fun httpGet(urlStr: String, timeoutMs: Int): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", UA)
            }
            if (conn.responseCode !in 200..299) return null
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8), 8192).use { it.readText() }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private val BUSINESS_ORG_TYPES = setOf("business", "education", "government", "banking")

    private val HOSTING_HINTS = listOf(
        // Hyperscale cloud
        "amazon technologies", "amazon data services", "amazon.com", "aws",
        "google cloud", "microsoft azure", "microsoft corporation", "azure",
        "oracle cloud", "alibaba", "aliyun", "tencent cloud", "huawei cloud",
        "ibm cloud", "cloudflare", "akamai", "fastly", "gcore",
        // VPS / dedicated / colo brands
        "digitalocean", "linode", "vultr", "hetzner", "ovh", "ovhcloud", "contabo", "leaseweb",
        "m247", "choopa", "datacamp", "racknerd", "buyvm", "frantech", "dmit", "psychz",
        "zenlayer", "equinix", "equinix metal", "quadranet", "sharktech", "xtom",
        "bandwagon", "it7 networks", "hostdzire", "hostwinds", "scaleway", "netcup", "ionos",
        "kamatera", "upcloud", "hostdare", "cloudcone", "colocrossing", "worldstream",
        "serverius", "nforce", "koddos", "misaka",
        // Asia-Pacific & generic unambiguous IDC / hosting
        "idc", "kidc", "ikuu", "ikuuu", "sakura internet", "conoha", "kagoya", "ablenet", "idc frontier",
        "gmo internet", "ntt pc communications", "xserver",
        "web hosting", "cloud hosting", "internet hosting", "vpn hosting", "hosting provider",
        "hosting", "datacenter", "data center", "dedicated server", "virtual server",
        "cloud server", "vps", "colo", "colocation", "hosted.", "hosted by",
    )

    private val HOSTING_ASNS = setOf(
        "AS16509", "AS14618", // Amazon AWS
        "AS15169", "AS396982", "AS19527", // Google Cloud
        "AS8075", "AS8068", // Microsoft Azure
        "AS31898", "AS20473", // Oracle / Vultr
        "AS14061", "AS202018", // DigitalOcean
        "AS63949", "AS20940", "AS16625", // Akamai / Linode
        "AS24940", "AS213230", // Hetzner
        "AS16276", // OVH
        "AS13335", // Cloudflare
        "AS45102", "AS37963", // Alibaba
        "AS132203", "AS45090", // Tencent
        "AS136907", // Huawei Cloud
        "AS7203", "AS25820", "AS36352", "AS53667", // Leaseweb USA / IT7 (Bandwagon) / ColoCrossing / BuyVM
        "AS906", // DMIT Cloud Services (VPS/Cloud hosting)
        "AS3214", // xTom GmbH (V.PS / global hosting)
        "AS57695", // Misaka Network, Inc. (legacy VPS/hosting)
        "AS134972", // IKUUU / IKUU NETWORK LTD (shared proxy/hosting)
        "AS9009", "AS51167", "AS60781", "AS49981", "AS60068", "AS212238", "AS202425",
        "AS40676", "AS21859", "AS9370", "AS9371", "AS7506", "AS9597", // M247 / Contabo / Sakura / GMO / KIDC
    )

    private val PROXY_HINTS = listOf(
        "vpn", "proxy", "tor exit", "tor-exit", "tor_node", "exit node", "exitnode",
        "shadowsocks", "v2ray", "xray", "wireguard", "openvpn",
        "mullvad", "nordvpn", "expressvpn", "surfshark", "protonvpn", "private internet access",
        "oxylabs", "brightdata", "luminati", "smartproxy", "iproyal", "residential proxy",
        "socks5", "http proxy", "anonymous proxy", "anonymizer", "hide my ass", "cyberghost",
    )

    private val MOBILE_HINTS = listOf(
        "mobile", "cellular", "wireless", "lte", "5g", "4g",
        "t-mobile", "ntt docomo", "verizon wireless", "at&t mobility",
        "telstra mobile", "vodafone mobile", "softbank mobile", "kddi mobile",
        "china mobile", "chinamobile",
    )

    private val RESIDENTIAL_HINTS = listOf(
        "telecom", "telecommunication", "broadband", "fiber", "fibre", "ftth", "cable",
        "dsl", "internet service", "communications", "hinet", "chunghwa", "comcast", "xfinity",
        "spectrum", "cox", "frontier", "centurylink", "verizon", "at&t", "ntt", "kddi",
        "softbank", "vodafone", "bt group", "sky broadband", "virgin media", "telstra", "optus",
        "rogers", "bell canada", "telus", "deutsche telekom", "free sas", "sfr", "orange",
        "telefonica", "movistar", "kpn", "ziggo", "swisscom", "telia", "elisa", "charter",
    )
}
