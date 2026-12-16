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
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.security.MessageDigest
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

data class DerivedDeviceHardware(
    val board: String,
    val hardware: String,
    val bootloader: String,
    val radioVersion: String,
    val sku: String,
    val odmSku: String,
    val socManufacturer: String,
    val socModel: String,
    val chipname: String,
    val strongboxManufacturer: String,
    val strongboxModel: String,
    val tac8: String,
    val mmsUserAgent: String,
    val supportsEsim: Boolean,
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

    fun deriveImei(mccMnc: String, tac8Override: String? = null): String {
        val cleanTac = tac8Override?.filter { it.isDigit() }?.takeIf { it.length == 8 }
        val rng = Random((mccMnc + (cleanTac ?: "")).hashCode().toLong() * 7L + 3L)
        val body = if (cleanTac != null) {
            val serial = buildString(6) { repeat(6) { append(rng.nextInt(10)) } }
            cleanTac + serial
        } else {
            val tail = buildString(12) { repeat(12) { append(rng.nextInt(10)) } }
            "35$tail"
        }
        return body + luhnDigit(body)
    }

    /**
     * Maps spoofed MCC+MNC / carrier pairs to authentic Android AOSP carrier_list MNO IDs
     * so getSimCarrierId() / getSimSpecificCarrierId() never emit -1 or MVNO anomalies.
     */
    fun deriveCarrierId(mccMnc: String, carrier: String = ""): Int {
        val clean = mccMnc.filter { it.isDigit() }
        val byMccMnc = when (clean) {
            "310260", "310240" -> 1      // T-Mobile US
            "310410", "310150" -> 1187   // AT&T US
            "311480", "310012" -> 1839   // Verizon US
            "311580" -> 1957             // UScellular
            "302720" -> 1435             // Rogers CA
            "302220" -> 1436             // TELUS CA
            "302610" -> 1434             // Bell CA
            "23430", "23433" -> 1345     // EE UK
            "23415" -> 28                // Vodafone UK
            "23410" -> 1437              // O2 UK
            "26201" -> 1952              // Telekom DE
            "26202" -> 29                // Vodafone DE
            "26203" -> 30                // O2 DE
            "20801" -> 32                // Orange FR
            "20820" -> 1490              // Bouygues FR
            "20408" -> 1485              // KPN NL
            "20404" -> 1486              // Vodafone NL
            "22801" -> 1498              // Swisscom CH
            "44010" -> 2402              // NTT docomo JP
            "44020" -> 1790              // SoftBank JP
            "44050", "44051" -> 2120     // KDDI au JP
            "45005" -> 1890              // SK Telecom KR
            "45008" -> 1891              // KT KR
            "45006" -> 1892              // LG U+ KR
            "52501" -> 1492              // Singtel SG
            "52505" -> 1493              // StarHub SG
            "46692" -> 1499              // Chunghwa Telecom TW
            "46697" -> 1500              // Taiwan Mobile TW
            "50501" -> 1346              // Telstra AU
            "50502" -> 1347              // Optus AU
            else -> null
        }
        if (byMccMnc != null) return byMccMnc
        val c = carrier.lowercase(Locale.ROOT)
        return when {
            "t-mobile" in c -> 1
            "at&t" in c -> 1187
            "verizon" in c -> 1839
            "rogers" in c -> 1435
            "docomo" in c -> 2402
            "softbank" in c -> 1790
            "kddi" in c || "au " in c -> 2120
            "sk telecom" in c || "skt" in c -> 1890
            "singtel" in c -> 1492
            "chunghwa" in c -> 1499
            "telstra" in c -> 1346
            "telekom" in c -> 1952
            "orange" in c -> 32
            "vodafone" in c -> 28
            else -> -1 // TelephonyManager.UNKNOWN_CARRIER_ID
        }
    }

    fun randomHex(len: Int): String {
        val bytes = ByteArray((len + 1) / 2)
        secureRng.nextBytes(bytes)
        val sb = StringBuilder(len)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            if (sb.length < len) sb.append(HEX[v ushr 4])
            if (sb.length < len) sb.append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    /**
     * Synthesizes coherent firmware, baseband, SoC, StrongBox, GSMA 8-digit TAC, MMS UA,
     * and eSIM capability metadata matching the selected overseas BuildFingerprint.
     */
    fun deriveDeviceHardware(
        fp: BuildFingerprint,
        release: String = "15",
        installSalt: String = "",
    ): DerivedDeviceHardware {
        val base = deriveDeviceHardwareBase(fp, resolveAlignedAndroidRelease(release, fp.androidRelease))
        val salt = installSalt.trim()
        val saltedBootloader = if (fp.bootloader.isNotBlank()) {
            fp.bootloader.trim()
        } else if (salt.isNotEmpty()) {
            val h = sha256Hex("$salt|bl|${fp.id}")
            val num = (h.take(8).toLongOrNull(16) ?: 12345678L) % 89999999L + 10000000L
            base.bootloader.replace(Regex("\\d{7,8}$"), num.toString()).let {
                if (it == base.bootloader) "${base.bootloader}-${h.take(4).uppercase(Locale.ROOT)}" else it
            }
        } else {
            base.bootloader
        }
        val saltedRadio = if (fp.baseband.isNotBlank()) {
            fp.baseband.trim()
        } else if (salt.isNotEmpty()) {
            val h = sha256Hex("$salt|bb|${fp.id}")
            val num = (h.take(8).toLongOrNull(16) ?: 12345678L) % 89999999L + 10000000L
            base.radioVersion.replace(Regex("\\d{7,8}$"), num.toString()).let {
                if (it == base.radioVersion) "${base.radioVersion}.${h.take(3).uppercase(Locale.ROOT)}" else it
            }
        } else {
            base.radioVersion
        }
        val saltedTac = if (fp.tac.isNotBlank()) {
            fp.tac.trim()
        } else if (salt.isNotEmpty() && base.tac8.length == 8) {
            val h = sha256Hex("$salt|tac|${fp.id}")
            val d2 = ((h.take(4).toIntOrNull(16) ?: 42) % 100).toString().padStart(2, '0')
            base.tac8.take(6) + d2
        } else {
            base.tac8
        }
        return base.copy(
            bootloader = saltedBootloader,
            radioVersion = saltedRadio,
            tac8 = saltedTac,
        )
    }

    private fun deriveDeviceHardwareBase(fp: BuildFingerprint, release: String): DerivedDeviceHardware {
        val brandLow = fp.brand.trim().lowercase(Locale.ROOT)
        val modelLow = fp.model.trim().lowercase(Locale.ROOT)
        val devClean = fp.device.trim().ifBlank { "caiman" }
        val relNum = release.trim().takeWhile { it.isDigit() }.ifBlank { "15" }

        return when {
            brandLow == "google" || modelLow.startsWith("pixel") -> {
                val (socModel, chip, baseband, sku, tac) = when {
                    "10 pro xl" in modelLow -> arrayOf("Tensor G5", "laguna", "g5500q-148210-250812-B-13842109", "G45RY", "35982148")
                    "10 pro" in modelLow -> arrayOf("Tensor G5", "laguna", "g5500q-148210-250812-B-13842109", "G3K2W", "35982140")
                    "10" in modelLow -> arrayOf("Tensor G5", "laguna", "g5500q-148210-250812-B-13842109", "G2YBB", "35982104")
                    "9 pro xl" in modelLow -> arrayOf("Tensor G4", "zumapro", "g5400q-134292-240919-B-12389234", "GGX8B", "35910299")
                    "9 pro fold" in modelLow -> arrayOf("Tensor G4", "zumapro", "g5400q-134292-240919-B-12389234", "GGH2X", "35910312")
                    "9 pro" in modelLow -> arrayOf("Tensor G4", "zumapro", "g5400q-134292-240919-B-12389234", "GEC77", "35910265")
                    "9a" in modelLow -> arrayOf("Tensor G4", "zumapro", "g5300q-134292-250210-B-13041920", "G3Y12", "35894120")
                    "9" in modelLow -> arrayOf("Tensor G4", "zumapro", "g5400q-134292-240919-B-12389234", "G2YBB", "35842911")
                    "8 pro" in modelLow -> arrayOf("Tensor G3", "zuma", "g5300q-126119-240418-B-11743519", "GC3VE", "35361547")
                    "8a" in modelLow -> arrayOf("Tensor G3", "zuma", "g5300q-126119-240418-B-11743519", "GKV4X", "35412093")
                    "8" in modelLow -> arrayOf("Tensor G3", "zuma", "g5300q-126119-240418-B-11743519", "GKWS6", "35284910")
                    "7 pro" in modelLow -> arrayOf("Tensor G2", "gs201", "g5300q-118012-231108-B-11068104", "GE2AE", "35147829")
                    else -> arrayOf("Tensor G2", "gs201", "g5300q-118012-231108-B-11068104", "GVU6C", "35147801")
                }
                DerivedDeviceHardware(
                    board = devClean,
                    hardware = devClean,
                    bootloader = "$devClean-$relNum.2-12389234",
                    radioVersion = baseband,
                    sku = sku,
                    odmSku = sku,
                    socManufacturer = "Google",
                    socModel = socModel,
                    chipname = chip,
                    strongboxManufacturer = "Google",
                    strongboxModel = "Titan M2",
                    tac8 = tac,
                    mmsUserAgent = "${fp.model}/Android$relNum",
                    supportsEsim = true,
                )
            }
            brandLow == "samsung" -> {
                val (board, socModel, chip, tac, codePrefix) = when {
                    "s948" in modelLow -> arrayOf("canoe", "SM8850", "SM8850", "35584190", "S948B")
                    "s941" in modelLow -> arrayOf("canoe", "SM8850", "SM8850", "35584112", "S941B")
                    "s938" in modelLow -> arrayOf("sun", "SM8750", "SM8750", "35461290", "S938B")
                    "s936" in modelLow -> arrayOf("sun", "SM8750", "SM8750", "35461254", "S936B")
                    "s931" in modelLow -> arrayOf("sun", "SM8750", "SM8750", "35461211", "S931B")
                    "s928" in modelLow -> arrayOf("pineapple", "SM8650", "SM8650", "35094271", "S928B")
                    "s926" in modelLow -> arrayOf("pineapple", "SM8650", "SM8650", "35094240", "S926B")
                    "s921" in modelLow -> arrayOf("pineapple", "SM8650", "SM8650", "35094218", "S921B")
                    "f956" in modelLow -> arrayOf("pineapple", "SM8650", "SM8650", "35382144", "F956B")
                    "f741" in modelLow -> arrayOf("pineapple", "SM8650", "SM8650", "35382109", "F741B")
                    "a566" in modelLow || "a556" in modelLow -> arrayOf("s5e8845", "Exynos 1480", "s5e8845", "35291084", fp.model.removePrefix("SM-"))
                    else -> arrayOf("kalama", "SM8550", "SM8550", "35021849", fp.model.removePrefix("SM-"))
                }
                val fw = "${codePrefix}XXU4BYC2"
                DerivedDeviceHardware(
                    board = board,
                    hardware = if (socModel.startsWith("Exynos")) "s5e8845" else "qcom",
                    bootloader = fw,
                    radioVersion = "$fw,$fw",
                    sku = fp.model,
                    odmSku = fp.model,
                    socManufacturer = if (socModel.startsWith("Exynos")) "Samsung" else "Qualcomm",
                    socModel = socModel,
                    chipname = chip,
                    strongboxManufacturer = "Samsung",
                    strongboxModel = "S3K250AF",
                    tac8 = tac,
                    mmsUserAgent = "${fp.model}/Android$relNum",
                    supportsEsim = true,
                )
            }
            brandLow == "oneplus" -> {
                val (board, soc, tac) = when {
                    "2747" in modelLow -> arrayOf("canoe", "SM8850", "86984210")
                    "2653" in modelLow -> arrayOf("sun", "SM8750", "86942107")
                    "2645" in modelLow -> arrayOf("pineapple", "SM8650", "86910422")
                    else -> arrayOf("pineapple", "SM8650", "86421906")
                }
                DerivedDeviceHardware(
                    board = board,
                    hardware = "qcom",
                    bootloader = "${fp.model}_$relNum.0.0.405",
                    radioVersion = "Q_V1_P14,Q_V1_P14",
                    sku = fp.model,
                    odmSku = fp.model,
                    socManufacturer = "Qualcomm",
                    socModel = soc,
                    chipname = soc,
                    strongboxManufacturer = "Qualcomm",
                    strongboxModel = "SPU",
                    tac8 = tac,
                    mmsUserAgent = "${fp.model}/Android$relNum",
                    supportsEsim = true,
                )
            }
            else -> {
                val tac = when (brandLow) {
                    "sony" -> "35891402"
                    "nothing" -> "35621804"
                    "motorola" -> "35742918"
                    "asus" -> "35684021"
                    "xiaomi" -> "86741209"
                    "vivo" -> "86812405"
                    "oppo" -> "86793102"
                    "sharp" -> "35498210"
                    "fairphone" -> "35284196"
                    else -> deriveImei(fp.model).take(8)
                }
                val supportsEsim = brandLow in setOf("sony", "motorola", "xiaomi", "sharp", "fairphone")
                DerivedDeviceHardware(
                    board = devClean,
                    hardware = "qcom",
                    bootloader = "${fp.model}-$relNum.0-rel",
                    radioVersion = "Q_V1_P14",
                    sku = fp.model,
                    odmSku = fp.model,
                    socManufacturer = "Qualcomm",
                    socModel = "SM8650",
                    chipname = "SM8650",
                    strongboxManufacturer = "Qualcomm",
                    strongboxModel = "SPU",
                    tac8 = tac,
                    mmsUserAgent = "${fp.model}/Android$relNum",
                    supportsEsim = supportsEsim,
                )
            }
        }
    }

    /**
     * Derives a deterministic RFC 4122 UUIDv4 bound to (seed, firstInstallTime, scope) via SHA-256.
     * Remains stable across app updates and rotates automatically on reinstall or seed randomization.
     */
    fun deriveScopedUuidV4(seed: String, firstInstallTime: Long, scope: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest("opusetta:uuid:$scope:$seed:$firstInstallTime".toByteArray(Charsets.UTF_8))
        val b = digest.copyOf(16)
        b[6] = ((b[6].toInt() and 0x0F) or 0x40).toByte() // Version 4
        b[8] = ((b[8].toInt() and 0x3F) or 0x80).toByte() // RFC 4122 variant 1
        val sb = StringBuilder(36)
        for (i in 0 until 16) {
            if (i == 4 || i == 6 || i == 8 || i == 10) sb.append('-')
            val v = b[i].toInt() and 0xFF
            sb.append(HEX[v ushr 4])
            sb.append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    fun deriveMediaDrmDeviceUniqueId(seed: String, firstInstallTime: Long): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest("opusetta:drm:$seed:$firstInstallTime".toByteArray(Charsets.UTF_8))
    }

    /**
     * Cleans dual-SIM comma-separated baseband properties (e.g. ",cn", "46000,", "us,cn")
     * into a single clean SIM target value with zero trailing/leading commas.
     */
    fun sanitizeSingleSimPropValue(targetValue: String): String =
        targetValue.split(',').firstOrNull { it.isNotBlank() }?.trim().orEmpty()

    private fun lowAscii(c: Char): Char = if (c in 'A'..'Z') (c.code + 32).toChar() else c

    private fun startsWithAscii(s: String, pfx: CharArray): Boolean {
        if (s.length < pfx.size) return false
        for (i in pfx.indices) {
            if (lowAscii(s[i]) != pfx[i]) return false
        }
        return true
    }

    /** Returns true for virtual tunnel interface names (zero plaintext interface strings in DEX). */
    fun isVirtualInterfaceName(name: String?): Boolean {
        val s = name?.trim().orEmpty()
        if (s.length < 2) return false
        return startsWithAscii(s, charArrayOf('t', 'u', 'n')) ||
            startsWithAscii(s, charArrayOf('u', 't', 'u', 'n')) ||
            startsWithAscii(s, charArrayOf('p', 'p', 'p')) ||
            startsWithAscii(s, charArrayOf('w', 'g')) ||
            startsWithAscii(s, charArrayOf('t', 'a', 'i', 'l', 's', 'c', 'a', 'l', 'e')) ||
            startsWithAscii(s, charArrayOf('i', 'p', 's', 'e', 'c')) ||
            startsWithAscii(s, charArrayOf('p', 'p', 't', 'p')) ||
            startsWithAscii(s, charArrayOf('l', '2', 't', 'p')) ||
            startsWithAscii(s, charArrayOf('t', 'a', 'p'))
    }

    private fun isLeakyLocalIpv4(b0: Int, b1: Int): Boolean {
        if (b0 == 198 && (b1 == 18 || b1 == 19)) return true // 198.18.0.0/15 TUN Fake-IP
        if (b0 == 172 && (b1 == 18 || b1 == 19)) return true // 172.18/19 tunnel DNS/VIPs
        if (b0 == 100 && (b1 and 0xC0) == 0x40) return true  // 100.64.0.0/10 RFC 6598 CGNAT
        val isRfc1918 = (b0 == 10) ||
            (b0 == 192 && b1 == 168) ||
            (b0 == 172 && b1 in 16..31)
        val isLocalSpecial = (b0 == 127) || (b0 == 169 && b1 == 254) || (b0 == 0)
        if (isRfc1918 || isLocalSpecial) return false
        return true // Public unicast IPv4 (e.g. cellular rmnet public IP)
    }

    private fun isIpv4MappedIpv6(raw: ByteArray): Boolean {
        if (raw.size != 16) return false
        for (i in 0 until 10) {
            if (raw[i].toInt() != 0) return false
        }
        return (raw[10].toInt() and 0xFF) == 0xFF && (raw[11].toInt() and 0xFF) == 0xFF
    }

    /**
     * Returns true if [addr] is an ISP public Global Unicast IPv6 (2000::/3), ULA IPv6 (fc00::/7),
     * IPv4-mapped IPv6 (::ffff:a.b.c.d) wrapping a leaky IPv4, TUN Fake-IPv4 (198.18.0.0/15, 172.18-19.0.0/16),
     * RFC 6598 CGNAT (100.64.0.0/10), or any public unicast IPv4 outside RFC 1918 / loopback / link-local / unspecified.
     * Preserves clean LAN IPv4 (192.168/16, 10/8, 172.16/12 excl. 172.18-19), 127/8, 169.254/16, 0/8, ::1, and fe80::.
     */
    fun isLeakyLocalAddress(addr: InetAddress?): Boolean {
        if (addr == null) return false
        val raw = addr.address ?: return false
        if (addr is Inet6Address || raw.size == 16) {
            if (raw.size != 16) return false
            if (isIpv4MappedIpv6(raw)) {
                return isLeakyLocalIpv4(raw[12].toInt() and 0xFF, raw[13].toInt() and 0xFF)
            }
            val b0 = raw[0].toInt() and 0xFF
            val isGlobalUnicast = (b0 and 0xE0) == 0x20 // 2000::/3 (includes 2408/2409/240e ISP ranges)
            val isUla = (b0 and 0xFE) == 0xFC           // fc00::/7
            return isGlobalUnicast || isUla
        }
        if (addr is Inet4Address || raw.size == 4) {
            if (raw.size != 4) return false
            return isLeakyLocalIpv4(raw[0].toInt() and 0xFF, raw[1].toInt() and 0xFF)
        }
        return false
    }

    /**
     * Parses standard and non-standard POSIX inet_aton IPv4 literals (1-, 2-, 3-, 4-part
     * decimal, octal with leading 0, or hex with 0x prefix) into an unsigned 32-bit value.
     */
    fun parsePosixIpv4Uint32(raw: String?): Long? {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty() || s.length > 64) return null
        val parts = s.split('.')
        if (parts.isEmpty() || parts.size > 4) return null
        val nums = LongArray(parts.size)
        for (i in parts.indices) {
            val part = parts[i]
            if (part.isEmpty()) return null
            val v = parsePosixIntPart(part) ?: return null
            if (v < 0L) return null
            nums[i] = v
        }
        return when (nums.size) {
            1 -> if (nums[0] <= 0xFFFF_FFFFL) nums[0] else null
            2 -> if (nums[0] <= 0xFFL && nums[1] <= 0xFF_FFFFL) (nums[0] shl 24) or nums[1] else null
            3 -> if (nums[0] <= 0xFFL && nums[1] <= 0xFFL && nums[2] <= 0xFFFFL) {
                (nums[0] shl 24) or (nums[1] shl 16) or nums[2]
            } else {
                null
            }
            4 -> if (nums[0] <= 0xFFL && nums[1] <= 0xFFL && nums[2] <= 0xFFL && nums[3] <= 0xFFL) {
                (nums[0] shl 24) or (nums[1] shl 16) or (nums[2] shl 8) or nums[3]
            } else {
                null
            }
            else -> null
        }
    }

    private fun parsePosixIntPart(part: String): Long? {
        val radix: Int
        val digits: String
        when {
            part.length >= 2 && (part.startsWith("0x") || part.startsWith("0X")) -> {
                radix = 16
                digits = part.substring(2)
            }
            part.length >= 2 && part[0] == '0' -> {
                radix = 8
                digits = part.substring(1)
            }
            else -> {
                radix = 10
                digits = part
            }
        }
        if (digits.isEmpty()) return null
        var acc = 0L
        for (ch in digits) {
            val d = when (ch) {
                in '0'..'9' -> ch - '0'
                in 'a'..'f' -> ch - 'a' + 10
                in 'A'..'F' -> ch - 'A' + 10
                else -> return null
            }
            if (d >= radix) return null
            acc = acc * radix + d
            if (acc > 0xFFFF_FFFFL) return null
        }
        return acc
    }

    private fun parseIpv6Groups(raw: String): IntArray? {
        var s = raw.trim()
        if (s.startsWith("[") && s.endsWith("]") && s.length >= 2) {
            s = s.substring(1, s.length - 1)
        }
        val zoneIdx = s.indexOf('%')
        if (zoneIdx >= 0) s = s.substring(0, zoneIdx)
        if (s.isEmpty() || !s.contains(':')) return null

        val doubleColon = s.indexOf("::")
        if (doubleColon >= 0 && s.indexOf("::", doubleColon + 2) >= 0) return null

        fun parseHalf(segment: String, allowEmbeddedIpv4: Boolean): List<Int>? {
            if (segment.isEmpty()) return emptyList()
            val tokens = segment.split(':')
            val out = ArrayList<Int>(8)
            for (i in tokens.indices) {
                val tok = tokens[i]
                if (tok.isEmpty()) return null
                if (tok.contains('.')) {
                    if (!allowEmbeddedIpv4 || i != tokens.lastIndex) return null
                    val ip4 = parsePosixIpv4Uint32(tok) ?: return null
                    out.add(((ip4 ushr 16) and 0xFFFFL).toInt())
                    out.add((ip4 and 0xFFFFL).toInt())
                } else {
                    if (tok.length > 4) return null
                    var v = 0
                    for (ch in tok) {
                        val d = when (ch) {
                            in '0'..'9' -> ch - '0'
                            in 'a'..'f' -> ch - 'a' + 10
                            in 'A'..'F' -> ch - 'A' + 10
                            else -> return null
                        }
                        v = (v shl 4) or d
                    }
                    out.add(v)
                }
            }
            return out
        }

        val groups = IntArray(8)
        if (doubleColon >= 0) {
            val left = parseHalf(s.substring(0, doubleColon), allowEmbeddedIpv4 = false) ?: return null
            val right = parseHalf(s.substring(doubleColon + 2), allowEmbeddedIpv4 = true) ?: return null
            val zeroFill = 8 - left.size - right.size
            if (zeroFill < 1) return null
            for (i in left.indices) groups[i] = left[i]
            val rStart = left.size + zeroFill
            for (i in right.indices) groups[rStart + i] = right[i]
        } else {
            val all = parseHalf(s, allowEmbeddedIpv4 = true) ?: return null
            if (all.size != 8) return null
            for (i in 0 until 8) groups[i] = all[i]
        }
        return groups
    }

    private fun isLocalhostLabel(s: String): Boolean {
        val word = charArrayOf('l', 'o', 'c', 'a', 'l', 'h', 'o', 's', 't')
        val n = s.length
        if (n == 9) {
            for (i in 0 until 9) if (s[i] != word[i]) return false
            return true
        }
        if (n == 10 && s[9] == '.') {
            for (i in 0 until 9) if (s[i] != word[i]) return false
            return true
        }
        if (n > 10 && s[n - 10] == '.') {
            for (i in 0 until 9) if (s[n - 9 + i] != word[i]) return false
            return true
        }
        return false
    }

    /**
     * Returns true if [host] represents any loopback hostname or literal, including localhost,
     * POSIX IPv4 127.0.0.0/8 forms (127.1, 127.0.1, 0x7f000001, 0177.0.0.1, 2130706433),
     * IPv6 ::1, and IPv4-mapped IPv6 ::ffff:127.0.0.0/8 (dotted or hex).
     */
    fun isLoopbackHostLiteral(host: String?): Boolean {
        val raw = host?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (raw.isEmpty()) return false
        val stripped = if (raw.startsWith("[") && raw.endsWith("]") && raw.length >= 2) {
            raw.substring(1, raw.length - 1)
        } else {
            raw
        }
        if (isLocalhostLabel(stripped)) return true

        val ip4 = parsePosixIpv4Uint32(stripped)
        if (ip4 != null) {
            return (ip4 ushr 24) == 0x7FL
        }

        val v6 = parseIpv6Groups(raw)
        if (v6 != null) {
            val isV6Loopback = v6[0] == 0 && v6[1] == 0 && v6[2] == 0 && v6[3] == 0 &&
                v6[4] == 0 && v6[5] == 0 && v6[6] == 0 && v6[7] == 1
            if (isV6Loopback) return true
            val isMapped = v6[0] == 0 && v6[1] == 0 && v6[2] == 0 && v6[3] == 0 &&
                v6[4] == 0 && v6[5] == 0xFFFF
            if (isMapped && (v6[6] ushr 8) == 0x7F) return true
        }
        return false
    }

    /** Returns true if [addr] is IPv4 127/8, IPv6 ::1, or IPv4-mapped IPv6 ::ffff:127/8. */
    fun isLoopbackAddress(addr: InetAddress?): Boolean {
        if (addr == null) return false
        if (addr.isLoopbackAddress) return true
        val raw = addr.address ?: return false
        if (raw.size == 4) return (raw[0].toInt() and 0xFF) == 127
        if (raw.size == 16 && isIpv4MappedIpv6(raw)) return (raw[12].toInt() and 0xFF) == 127
        return false
    }

    /** Filters leaky local/ISP addresses out of a Java 8+ Stream<InetAddress>. */
    fun filterLocalAddressStream(stream: java.util.stream.Stream<*>): java.util.stream.Stream<*> =
        stream.filter { item ->
            val addr = item as? InetAddress ?: return@filter true
            !isLeakyLocalAddress(addr)
        }

    /** Returns true if a DNS server IP is a tunnel Fake-IP, CGNAT, loopback, ULA/Global/link-local IPv6, or CN DNS. */
    fun isTunnelOrLeakyDns(addr: InetAddress?, targetIso: String): Boolean {
        if (addr == null) return true
        if (addr.isLoopbackAddress || addr.isAnyLocalAddress || addr.isLinkLocalAddress) return true
        val raw = addr.address ?: return true
        if (addr is Inet6Address || raw.size == 16) {
            if (isLeakyLocalAddress(addr)) return true
        } else if (addr is Inet4Address || raw.size == 4) {
            if (raw.size != 4) return true
            val b0 = raw[0].toInt() and 0xFF
            val b1 = raw[1].toInt() and 0xFF
            val isFakeIp = (b0 == 198) && (b1 == 18 || b1 == 19)
            val isTunPrivate = (b0 == 172) && (b1 == 18 || b1 == 19)
            val isCgnat = (b0 == 100) && ((b1 and 0xC0) == 0x40)
            if (isFakeIp || isTunPrivate || isCgnat) return true
        }
        if (!targetIso.equals("cn", ignoreCase = true) && raw.size == 4) {
            val v4 = packIpv4(
                raw[0].toInt() and 0xFF,
                raw[1].toInt() and 0xFF,
                raw[2].toInt() and 0xFF,
                raw[3].toInt() and 0xFF,
            )
            for (ip in DOMESTIC_CN_DNS_V4) {
                if (ip == v4) return true
            }
        }
        return false
    }

    fun isDomesticChineseDnsLiteral(ip: String?): Boolean {
        val raw = ip?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val v4 = parsePosixIpv4Uint32(raw) ?: return false
        val packed = v4.toInt()
        for (entry in DOMESTIC_CN_DNS_V4) {
            if (entry == packed) return true
        }
        return false
    }

    private fun packIpv4(a: Int, b: Int, c: Int, d: Int): Int =
        (a shl 24) or (b shl 16) or (c shl 8) or d

    private val DOMESTIC_CN_DNS_V4 = intArrayOf(
        packIpv4(223, 5, 5, 5), packIpv4(223, 6, 6, 6),
        packIpv4(114, 114, 114, 114), packIpv4(114, 114, 115, 115),
        packIpv4(119, 29, 29, 29), packIpv4(119, 28, 28, 28),
        packIpv4(180, 76, 76, 76), packIpv4(1, 2, 4, 8), packIpv4(210, 2, 4, 8),
        packIpv4(180, 184, 1, 1), packIpv4(180, 184, 2, 2),
        packIpv4(101, 226, 4, 6), packIpv4(218, 30, 118, 6),
    )

    fun regionalPublicDns(iso: String): List<InetAddress> {
        val rawIps: Array<ByteArray> = when (iso.trim().lowercase(Locale.ROOT)) {
            "cn" -> arrayOf(
                byteArrayOf(223.toByte(), 5, 5, 5),
                byteArrayOf(119, 29, 29, 29),
            )
            "eu", "de", "fr", "nl", "ch", "gb" -> arrayOf(
                byteArrayOf(1, 1, 1, 1),
                byteArrayOf(9, 9, 9, 9),
            )
            else -> arrayOf(
                byteArrayOf(8, 8, 8, 8),
                byteArrayOf(1, 1, 1, 1),
            )
        }
        return rawIps.mapNotNull { runCatching { InetAddress.getByAddress(it) }.getOrNull() }
    }

    /** Case-insensitive matcher covering dotted & dotless Java/Android proxy system properties. */
    fun isProxySystemPropertyKey(key: String?): Boolean {
        val k = key?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (k.isEmpty()) return false
        return k in PROXY_SYS_PROP_KEYS
    }

    private val PROXY_SYS_PROP_KEYS = setOf(
        "http.proxyhost", "http.proxyport", "http.proxyuser", "http.proxypassword", "http.nonproxyhosts",
        "https.proxyhost", "https.proxyport", "https.proxyuser", "https.proxypassword", "https.nonproxyhosts",
        "socksproxyhost", "socksproxyport", "socks.proxyhost", "socks.proxyport", "socksproxyversion",
        "ftp.proxyhost", "ftp.proxyport", "ftp.nonproxyhosts",
        "httpproxyhost", "httpproxyport", "httpsproxyhost", "httpsproxyport",
        "ftpproxyhost", "ftpproxyport", "proxyhost", "proxyport", "proxyset",
    )

    private val SETTINGS_PROXY_KEYS = setOf(
        "http_proxy", "socks_proxy",
        "global_http_proxy_host", "global_http_proxy_port",
        "global_http_proxy_exclusion_list", "global_proxy_pac_url",
    )

    fun isProxySettingsKey(key: String?): Boolean =
        key?.trim()?.lowercase(Locale.ROOT) in SETTINGS_PROXY_KEYS

    fun deriveWifiRadioMetrics(seed: String): Triple<Int, Int, Int> {
        val h = seed.hashCode()
        val freqs = intArrayOf(5180, 5220, 5260, 5745, 5785)
        val freq = freqs[((h and 0x7FFFFFFF) % freqs.size)]
        val rssi = -(48 + ((h ushr 8) and 0x7FFFFFFF) % 18) // -48 .. -65 dBm
        val speedMbps = 866
        return Triple(freq, rssi, speedMbps)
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
        installSalt: String = "",
    ): String {
        if (fp.fingerprint.isNotBlank()) return fp.fingerprint.trim()
        fun cleanToken(raw: String, fallback: String): String =
            raw.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { fallback }
        val brand = cleanToken(fp.brand, "google")
        val product = cleanToken(fp.product, "panther")
        val device = cleanToken(fp.device, product)
        val rel = cleanToken(resolveAlignedAndroidRelease(release, fp.androidRelease), "15")
        val id = cleanToken(buildId, "AP2A.240905.003")
        val salt = installSalt.trim()
        val inc = if (salt.isNotEmpty()) {
            val h = sha256Hex("$salt|fp|${fp.id}")
            ((h.take(8).toLongOrNull(16) ?: 12231197L) % 89999999L + 10000000L).toString()
        } else {
            cleanToken(incremental, "12231197")
        }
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

    private val ANDROID_RELEASE_NUM_REGEX = Regex("^\\d+(?:\\.\\d+)*$")

    /**
     * Prefers host Build.VERSION.RELEASE so derived Build.FINGERPRINT never contradicts the live
     * runtime SDK/release; falls back to preset androidRelease only when host release is blank.
     */
    fun resolveAlignedAndroidRelease(
        hostRelease: String,
        presetRelease: String,
        fallback: String = "15",
    ): String = hostRelease.trim().ifBlank { presetRelease.trim() }.ifBlank { fallback }

    /**
     * Blank androidRelease means "follow host"; non-blank values must match the host major release
     * (e.g., host "16" allows "16" or "16.1" and rejects "15" or non-numeric input).
     */
    fun isAndroidReleaseCompatibleWithHost(input: String, hostRelease: String): Boolean {
        val clean = input.trim()
        if (clean.isEmpty()) return true
        val host = hostRelease.trim()
        if (host.isEmpty()) return true
        if (!ANDROID_RELEASE_NUM_REGEX.matches(clean)) return false
        val hostMajor = host.substringBefore('.').toIntOrNull()
        val inputMajor = clean.substringBefore('.').toIntOrNull()
        return if (hostMajor != null && inputMajor != null) {
            inputMajor == hostMajor
        } else {
            clean.equals(host, ignoreCase = true)
        }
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
