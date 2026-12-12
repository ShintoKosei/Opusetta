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

package io.github.shintokosei.opusetta.model

import android.graphics.Paint
import android.os.SystemClock
import java.security.SecureRandom
import java.util.Locale
import java.util.Random
import java.util.concurrent.ConcurrentHashMap

data class FakeWifiAp(
    val ssid: String,
    val bssid: String,
    val frequency: Int,
    val level: Int,
    val capabilities: String,
)

object Identifiers {
    private const val HEX = "0123456789abcdef"
    private val secureRng = SecureRandom()
    private val flagGlyphCache = ConcurrentHashMap<String, Boolean>()

    fun generateRandomSeed(prefix: String = "rnd"): String {
        val bytes = ByteArray(6)
        secureRng.nextBytes(bytes)
        val hex = buildString(12) {
            for (b in bytes) {
                val v = b.toInt() and 0xFF
                append(HEX[v ushr 4])
                append(HEX[v and 0x0F])
            }
        }
        return "${prefix}_$hex"
    }

    private val GLOBAL_ROUTER_OUIS = listOf(
        "bc:a5:11", // Netgear
        "f4:f5:d8", // Google Nest WiFi
        "dc:a6:32", // Ubiquiti / RPi
        "3c:28:6d", // Google WiFi
        "a4:77:33", // Google Home
        "60:38:e0", // Belkin / Linksys
        "c0:56:27", // Linksys
        "48:d6:d5", // Google
        "b0:be:76", // TP-Link Global
        "04:d9:f5", // ASUS
        "74:da:88", // Ubiquiti
        "84:d8:1b", // TP-Link Global
    )

    private val CN_ROUTER_OUIS = listOf(
        "d8:c8:e9", "24:69:68", "9c:9d:7e", "50:d2:f5", "0c:9d:92", "88:25:93",
    )

    private val FREQUENCIES = intArrayOf(2412, 2437, 2462, 5180, 5220, 5260, 5745, 5785, 5825)

    fun generateNearbyWifi(
        iso: String,
        city: String,
        seed: String,
        count: Int = 6,
    ): List<FakeWifiAp> {
        val cc = iso.trim().uppercase(Locale.ROOT)
        val effectiveSeed = "${cc}_${city.trim()}_${seed.trim()}"
        val rng = Random(effectiveSeed.hashCode().toLong() * 6364136223846793005L + 1442695040888963407L)
        val templates = when (cc) {
            "US" -> listOf("Xfinity-%X4", "ATT-Fiber-%D4", "SpectrumSetup-%X2", "Verizon_%X4-5G", "NETGEAR%D2-5G", "GoogleWiFi-%X3", "ASUS_%X2_5G", "MyCharterWiFi%X2")
            "CA" -> listOf("BELL%D3", "ROGERS-%X4", "TELUS%D4", "Shaw-%X4", "NETGEAR%D2-5G", "ASUS_%X2_5G")
            "GB", "IE" -> listOf("BT-Hub6-%X4", "SKY%X5", "VM%D6", "TalkTalk-%X4", "EE-BrightBox-%X4", "Vodafone-%X4")
            "DE", "AT", "CH" -> listOf("FRITZ!Box 7590 %X2", "WLAN-%D6", "Vodafone-%X4", "o2-WLAN%D2", "Swisscom-%X4", "UPC%D6")
            "FR", "BE", "LU" -> listOf("Livebox-%X4", "Freebox-%X4", "Bbox-%X6", "SFR_%X4", "Proximus-%X4", "NETGEAR%D2")
            "NL" -> listOf("KPN-%X4", "Ziggo%D5", "Odido-%X4", "FRITZ!Box 7530 %X2", "ASUS_%X2_5G", "TP-Link_%X4")
            "JP" -> listOf("aterm-%x6-a", "Buffalo-A-%X4", "Buffalo-G-%X4", "SoftBank-%X4", "docomo-WiFi-%X3", "elecom5g-%x6")
            "KR" -> listOf("KT_GiGA_5G_%X4", "SK_WiFiGIGA%X4", "U+Net%X4_5G", "iptime5G_%X3", "ASUS_%X2_5G", "KT_WiFi_%X4")
            "SG", "MY" -> listOf("SINGTEL-%X4", "StarHub_%X4", "MyRepublic-%X4", "TIME-5G-%X4", "unifi_%X4", "ASUS_%X2_5G")
            "TW" -> listOf("CHT-%X4-5G", "HiNet-%X4", "TWM-5G-%X4", "TP-Link_%X4_5G", "ASUS_%X2_5G", "D-Link_%X4")
            "AU", "NZ" -> listOf("Telstra%X6", "OPTUS_%X5", "TPG-%X4", "Spark-%X4", "NETGEAR%D2-5G", "ASUS_%X2_5G")
            "CN" -> listOf("CMCC-%X4", "ChinaNet-%X4", "ChinaUnicom-%X4", "Xiaomi_%X4_5G", "HUAWEI-%X4", "TP-LINK_%X4")
            "HK", "MO" -> listOf("NETVIGATOR_%X4", "HKBN-%X4-5G", "CMHK-%X4", "CTM-WiFi-%X4", "ASUS_%X2_5G", "Linksys%D4")
            else -> listOf("Fiber-%X4-5G", "HomeWiFi-%X4", "NETGEAR%D2-5G", "ASUS_%X2_5G", "TP-Link_%X4_5G", "Linksys%D5")
        }
        val ouis = if (cc == "CN") CN_ROUTER_OUIS else GLOBAL_ROUTER_OUIS
        val actualCount = count.coerceIn(1, 12)
        val usedSsids = HashSet<String>()
        return List(actualCount) { idx ->
            var ssid = formatWifiTemplate(templates[(idx + rng.nextInt(templates.size)) % templates.size], rng)
            if (!usedSsids.add(ssid)) {
                ssid = "${ssid}_${idx + 1}"
            }
            val oui = ouis[rng.nextInt(ouis.size)]
            val bssid = "$oui:${randByteHex(rng)}:${randByteHex(rng)}:${randByteHex(rng)}"
            val freq = FREQUENCIES[rng.nextInt(FREQUENCIES.size)]
            val level = -(46 + idx * 5 + rng.nextInt(7)).coerceAtMost(86)
            val caps = if (rng.nextInt(3) == 0) {
                "[WPA2-PSK-CCMP][RSN-PSK+SAE-CCMP][ESS]"
            } else {
                "[WPA2-PSK-CCMP][RSN-PSK-CCMP][ESS]"
            }
            FakeWifiAp(ssid = ssid, bssid = bssid, frequency = freq, level = level, capabilities = caps)
        }
    }

    private fun randByteHex(rng: Random): String {
        val v = rng.nextInt(256)
        return "${HEX[v ushr 4]}${HEX[v and 0x0F]}"
    }

    private fun formatWifiTemplate(tpl: String, rng: Random): String {
        val sb = StringBuilder(tpl.length + 4)
        var i = 0
        while (i < tpl.length) {
            if (tpl[i] == '%' && i + 2 < tpl.length) {
                val kind = tpl[i + 1]
                val n = tpl[i + 2] - '0'
                if (n in 1..8) {
                    when (kind) {
                        'X' -> repeat(n) { sb.append(HEX[rng.nextInt(16)].uppercaseChar()) }
                        'x' -> repeat(n) { sb.append(HEX[rng.nextInt(16)]) }
                        'D' -> repeat(n) { sb.append(rng.nextInt(10)) }
                        else -> sb.append(tpl.substring(i, i + 3))
                    }
                    i += 3
                    continue
                }
            }
            sb.append(tpl[i])
            i++
        }
        return sb.toString()
    }

    fun normalizeLocaleTag(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return "en-US"
        return trimmed.replace('_', '-')
    }

    fun deriveAndroidId(seed: String): String {
        val rng = Random(seed.hashCode().toLong() * 2654435769L)
        return buildString(16) {
            repeat(16) { append(HEX[rng.nextInt(16)]) }
        }
    }

    fun deriveImsi(mccMnc: String): String {
        val clean = mccMnc.filter { it.isDigit() }.ifEmpty { "310260" }
        val mcc = clean.take(3)
        val mnc = clean.drop(3)
        val rng = Random(mccMnc.hashCode().toLong())
        val tail = buildString(9) {
            repeat(9) { append(rng.nextInt(10)) }
        }
        return mcc + mnc + tail
    }

    fun deriveIccid(mccMnc: String): String {
        val clean = mccMnc.filter { it.isDigit() }.ifEmpty { "310260" }
        val mcc = clean.take(3)
        val mnc = clean.drop(3)
        val rng = Random(mccMnc.hashCode().toLong() * 31L + 7L)
        val padLen = (16 - mcc.length - mnc.length).coerceAtLeast(1)
        val tail = buildString(padLen) {
            repeat(padLen) { append(rng.nextInt(10)) }
        }
        val body = "89$mcc$mnc$tail"
        return body + luhnDigit(body)
    }

    fun deriveImei(mccMnc: String): String {
        val rng = Random(mccMnc.hashCode().toLong() * 7L + 3L)
        val tail = buildString(12) {
            repeat(12) { append(rng.nextInt(10)) }
        }
        val body = "35$tail"
        return body + luhnDigit(body)
    }

    /**
     * Maps common spoofed MCC+MNC / carrier pairs to authentic AOSP TelephonyManager carrier IDs
     * so getSimCarrierId() / getSimSpecificCarrierId() never leak the physical SIM's carrier ID.
     */
    fun deriveCarrierId(mccMnc: String, carrier: String = ""): Int {
        val clean = mccMnc.filter { it.isDigit() }
        val byMccMnc = when (clean) {
            "310260", "310240" -> 1      // T-Mobile US
            "310410", "310150" -> 1187   // AT&T US
            "311480", "310012" -> 1839   // Verizon US
            "302220" -> 1404             // Telus CA
            "302610" -> 1403             // Bell CA
            "302720" -> 1402             // Rogers CA
            "23430", "23433" -> 1492     // EE UK
            "23415" -> 28                // Vodafone UK
            "23410" -> 1493              // O2 UK
            "26201" -> 1425              // Telekom DE
            "26202" -> 1426              // Vodafone DE
            "20801" -> 1433              // Orange FR
            "20408" -> 1485              // KPN NL
            "20404" -> 1486              // Vodafone NL
            "22801" -> 1498              // Swisscom CH
            "44010" -> 1389              // NTT DOCOMO JP
            "44050", "44051" -> 1390     // KDDI au JP
            "44020" -> 1391              // SoftBank JP
            "45005" -> 1394              // SK Telecom KR
            "45008" -> 1395              // KT KR
            "45006" -> 1396              // LG U+ KR
            "52501" -> 1788              // Singtel SG
            "52505" -> 1789              // StarHub SG
            "46692" -> 1793              // Chunghwa Telecom TW
            "50501" -> 1386              // Telstra AU
            "50502" -> 1387              // Optus AU
            else -> null
        }
        if (byMccMnc != null) return byMccMnc
        val c = carrier.lowercase(Locale.ROOT)
        return when {
            "t-mobile" in c -> 1
            "at&t" in c -> 1187
            "verizon" in c -> 1839
            "docomo" in c -> 1389
            "softbank" in c -> 1391
            "vodafone" in c -> 28
            else -> -1 // TelephonyManager.UNKNOWN_CARRIER_ID
        }
    }

    /**
     * Synthesizes a Build.FINGERPRINT consistent with the spoofed BuildFingerprint model
     * while preserving the host Android release/build tokens so runtime checks stay coherent.
     */
    fun deriveBuildFingerprint(
        fp: BuildFingerprint,
        release: String,
        buildId: String,
        incremental: String,
    ): String {
        fun cleanToken(raw: String, fallback: String): String =
            raw.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { fallback }
        val brand = cleanToken(fp.brand, "google")
        val product = cleanToken(fp.product, "panther")
        val device = cleanToken(fp.device, product)
        val rel = cleanToken(release, "15")
        val id = cleanToken(buildId, "AP2A.240905.003")
        val inc = cleanToken(incremental, "12231197")
        return "$brand/$product/$device:$rel/$id/$inc:user/release-keys"
    }

    fun luhnDigit(digits: String): Int {
        var sum = 0
        var dbl = true
        for (i in digits.length - 1 downTo 0) {
            var d = digits[i] - '0'
            if (d !in 0..9) continue
            if (dbl) {
                d *= 2
                if (d > 9) d -= 9
            }
            dbl = !dbl
            sum += d
        }
        return (10 - (sum % 10)) % 10
    }

    fun flagEmoji(iso: String): String {
        val code = iso.trim()
        if (code.length != 2 || !code[0].isLetter() || !code[1].isLetter()) return "\uD83C\uDF10"
        val first = Character.toChars(code[0].uppercaseChar().code + 127397)
        val second = Character.toChars(code[1].uppercaseChar().code + 127397)
        return String(first) + String(second)
    }

    /**
     * Checks at runtime whether the device emoji font actually contains a glyph for this flag
     * (many China ROMs strip the TW flag from NotoColorEmoji.ttf).
     */
    fun hasFlagGlyph(iso: String): Boolean {
        val upper = iso.trim().uppercase(Locale.ROOT)
        if (upper.length != 2 || !upper[0].isLetter() || !upper[1].isLetter()) return false
        return flagGlyphCache.getOrPut(upper) {
            try {
                Paint().hasGlyph(flagEmoji(upper))
            } catch (_: Throwable) {
                true
            }
        }
    }

    fun safeFlagPrefix(iso: String): String {
        val upper = iso.trim().uppercase(Locale.ROOT)
        if (upper.length != 2) return "\uD83C\uDF10"
        return if (hasFlagGlyph(upper)) flagEmoji(upper) else "[$upper]"
    }

    fun countryName(iso: String, isEn: Boolean): String {
        val upper = iso.trim().uppercase(Locale.ROOT)
        if (upper.length != 2) return upper
        if (isEn) {
            return when (upper) {
                "US" -> "United States"
                "GB" -> "United Kingdom"
                "DE" -> "Germany"
                "FR" -> "France"
                "NL" -> "Netherlands"
                "IE" -> "Ireland"
                "CH" -> "Switzerland"
                "SE" -> "Sweden"
                "FI" -> "Finland"
                "NO" -> "Norway"
                "DK" -> "Denmark"
                "IS" -> "Iceland"
                "LU" -> "Luxembourg"
                "ES" -> "Spain"
                "PT" -> "Portugal"
                "IT" -> "Italy"
                "AT" -> "Austria"
                "BE" -> "Belgium"
                "PL" -> "Poland"
                "CZ" -> "Czechia"
                "EE" -> "Estonia"
                "CA" -> "Canada"
                "BR" -> "Brazil"
                "CL" -> "Chile"
                "MX" -> "Mexico"
                "AU" -> "Australia"
                "NZ" -> "New Zealand"
                "SG" -> "Singapore"
                "JP" -> "Japan"
                "KR" -> "South Korea"
                "TW" -> "Taiwan"
                "MY" -> "Malaysia"
                "TH" -> "Thailand"
                "IL" -> "Israel"
                "AE" -> "UAE"
                "CN" -> "China"
                "HK" -> "Hong Kong"
                "MO" -> "Macau"
                "RU" -> "Russia"
                "BY" -> "Belarus"
                "KP" -> "North Korea"
                "IR" -> "Iran"
                "CU" -> "Cuba"
                "SY" -> "Syria"
                else -> runCatching {
                    Locale.Builder().setRegion(upper).build().getDisplayCountry(Locale.ENGLISH)
                }.getOrDefault(upper).ifBlank { upper }
            }
        }
        return when (upper) {
            "US" -> "美国"
            "GB" -> "英国"
            "DE" -> "德国"
            "FR" -> "法国"
            "NL" -> "荷兰"
            "IE" -> "爱尔兰"
            "CH" -> "瑞士"
            "SE" -> "瑞典"
            "FI" -> "芬兰"
            "NO" -> "挪威"
            "DK" -> "丹麦"
            "IS" -> "冰岛"
            "LU" -> "卢森堡"
            "ES" -> "西班牙"
            "PT" -> "葡萄牙"
            "IT" -> "意大利"
            "AT" -> "奥地利"
            "BE" -> "比利时"
            "PL" -> "波兰"
            "CZ" -> "捷克"
            "EE" -> "爱沙尼亚"
            "CA" -> "加拿大"
            "BR" -> "巴西"
            "CL" -> "智利"
            "MX" -> "墨西哥"
            "AU" -> "澳大利亚"
            "NZ" -> "新西兰"
            "SG" -> "新加坡"
            "JP" -> "日本"
            "KR" -> "韩国"
            "TW" -> "中国台湾"
            "MY" -> "马来西亚"
            "TH" -> "泰国"
            "IL" -> "以色列"
            "AE" -> "阿联酋"
            "CN" -> "中国大陆"
            "HK" -> "中国香港"
            "MO" -> "中国澳门"
            "RU" -> "俄罗斯"
            "BY" -> "白俄罗斯"
            "KP" -> "朝鲜"
            "IR" -> "伊朗"
            "CU" -> "古巴"
            "SY" -> "叙利亚"
            else -> runCatching {
                Locale.Builder().setRegion(upper).build().getDisplayCountry(Locale.SIMPLIFIED_CHINESE)
            }.getOrDefault(upper).ifBlank { upper }
        }
    }

    fun countryLabel(iso: String, isEn: Boolean): String {
        val upper = iso.trim().uppercase(Locale.ROOT)
        if (upper.length != 2) return upper
        val name = countryName(upper, isEn)
        return if (name.equals(upper, ignoreCase = true)) upper else "$name ($upper)"
    }

    fun formatCountryList(codes: Collection<String>, isEn: Boolean): String {
        val sep = if (isEn) ", " else "、"
        return codes
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.length == 2 }
            .distinct()
            .joinToString(sep) { countryLabel(it, isEn) }
    }
}

class GpsDrift(
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val rnd: Random = Random(),
) {
    private var lastTick: Long = 0L
    private var latOff: Double = 0.0
    private var lonOff: Double = 0.0

    @Synchronized
    fun offsetMeters(
        tickMs: Long = TICK_MS,
        maxMeters: Double = MAX_METERS,
    ): Pair<Double, Double> {
        val interval = tickMs.coerceAtLeast(500L)
        val clampedMax = maxMeters.coerceIn(0.5, 50.0)
        val step = (clampedMax * 0.5).coerceAtLeast(0.5)
        val now = clockMs()
        if (lastTick == 0L || now - lastTick >= interval) {
            lastTick = now
            latOff = (latOff + (rnd.nextDouble() * 2.0 - 1.0) * step).coerceIn(-clampedMax, clampedMax)
            lonOff = (lonOff + (rnd.nextDouble() * 2.0 - 1.0) * step).coerceIn(-clampedMax, clampedMax)
        }
        return latOff to lonOff
    }

    companion object {
        const val TICK_MS = 3000L
        const val STEP_METERS = 2.5
        const val MAX_METERS = 5.0
        const val METERS_PER_DEGREE = 111320.0
    }
}
