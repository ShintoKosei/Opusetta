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

import android.util.Log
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
    private const val UA = "Opusetta/1.0"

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
    ) {
        val risky: Boolean get() = hosting || proxy || (fraudScore != null && fraudScore >= 50)

        fun kindLabel(isEn: Boolean): String = when {
            mobile -> if (isEn) "Mobile" else "移动网络"
            hosting || isResidential == false -> if (isEn) "Datacenter IP" else "机房 IP"
            proxy -> if (isEn) "Proxy / VPN" else "代理 / VPN"
            isResidential == true -> if (isEn) "Residential IP" else "住宅 IP"
            else -> if (isEn) "ISP / Unknown" else "普通宽带 / 未知"
        }

        fun displayIsp(isEn: Boolean): String = if (isEn) isp else translateChineseCarrier(isp, asn)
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

    fun query(includeReputation: Boolean = true, onBasic: ((Result) -> Unit)? = null): Result? {
        val base = fetchBasicRace()
        if (base == null) {
            lastError = "Network unreachable"
            Log.w(TAG, "IpGeo: basic race failed")
            return null
        }
        last = base
        onBasic?.invoke(base)

        if (!includeReputation) {
            lastAt = System.currentTimeMillis()
            lastError = null
            Log.i(TAG, "IpGeo (fast): ${base.ip} ${base.country} ${base.colo}")
            return base
        }

        val rep = fetchIpPureInfo()
            ?: fetchIpInfo()
            ?: fetchIpWhoIs(base.ip)
        val merged = if (rep != null) {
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
                source = rep.source.ifBlank { base.source },
            )
        } else {
            base
        }

        last = merged
        lastAt = System.currentTimeMillis()
        lastError = null
        Log.i(TAG, "IpGeo: ${merged.ip} ${merged.country} ${merged.colo} ${merged.kindLabel(true)} ${merged.isp}")
        return merged
    }

    private fun fetchBasicRace(): Result? {
        val pool = Executors.newFixedThreadPool(3) { r ->
            Thread(r, "Opusetta-ip-probe").apply { isDaemon = true }
        }
        return try {
            val tasks = listOf(
                Callable {
                    fetchCloudflareTrace("https://www.cloudflare.com/cdn-cgi/trace")
                        ?: throw IllegalStateException("cf")
                },
                Callable {
                    fetchCloudflareTrace("https://1.1.1.1/cdn-cgi/trace")
                        ?: throw IllegalStateException("cf-alt")
                },
                Callable {
                    fetchIpWhoIs(null) ?: throw IllegalStateException("ipwho")
                },
            )
            pool.invokeAny(tasks, 6000L, TimeUnit.MILLISECONDS)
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
        val looksHosting = isRes == false || looksLikeHosting(org, "")
        Result(
            ip = ip,
            country = cc,
            isp = org,
            asn = asn,
            city = city,
            timezone = tz,
            fraudScore = fraudScore,
            isResidential = isRes,
            isBroadcast = isBroadcast,
            hosting = looksHosting,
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
        val looksHosting = looksLikeHosting(isp, hostname)
        Result(
            ip = ip,
            country = cc,
            isp = isp,
            asn = asn,
            city = city,
            timezone = tz,
            hostname = hostname,
            hosting = looksHosting,
            source = "IPInfo",
        )
    }.getOrNull()

    internal fun looksLikeHosting(isp: String, hostname: String): Boolean {
        val combined = "${isp.lowercase(Locale.ROOT)} ${hostname.lowercase(Locale.ROOT)}"
        return HOSTING_HINTS.any { combined.contains(it) }
    }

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

    private fun fetchIpWhoIs(ip: String?): Result? {
        val url = if (ip.isNullOrBlank()) "https://ipwho.is/" else "https://ipwho.is/$ip"
        val body = httpGet(url, 4500) ?: return null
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
        val ispLower = isp.lowercase(Locale.ROOT)
        val looksHosting = HOSTING_HINTS.any { ispLower.contains(it) }
        Result(
            ip = ip,
            country = cc,
            isp = isp,
            asn = asn,
            hosting = looksHosting,
            source = "ipwho.is",
        )
    }.getOrNull()


    internal fun parseIpApiReputation(ip: String, body: String): Result? = runCatching {
        val obj = JSONObject(body)
        if (obj.optString("status") != "success") return null
        Result(
            ip = ip,
            country = obj.optString("countryCode", "").uppercase(Locale.ROOT),
            isp = obj.optString("isp", "").ifBlank { obj.optString("org", "") },
            asn = obj.optString("as", ""),
            hosting = obj.optBoolean("hosting", false),
            proxy = obj.optBoolean("proxy", false),
            mobile = obj.optBoolean("mobile", false),
            source = "ip-api.com",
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

    private val HOSTING_HINTS = listOf(
        "amazon", "aws", "google cloud", "digitalocean", "linode", "akamai",
        "vultr", "hetzner", "ovh", "oracle", "azure", "microsoft", "cloudflare",
        "datacamp", "m247", "choopa", "leaseweb", "alibaba", "tencent", "bandwagon",
        "hostdzire", "hosted.", "vps", "datacenter", "contabo", "racknerd", "buyvm",
        "dmit", "psychz", "zenlayer", "gcore", "fastly", "equinix", "quadranet",
        "sharktech", "xtom", "dedi", "colo",
    )
}
