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

package io.github.shintokosei.opusetta.model

import java.security.SecureRandom
import java.time.ZoneId
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

data class RegionPreset(
    val id: String,
    val labelZh: String,
    val labelEn: String,
    val iso: String,
    val locale: String,
    val timezone: String,
    val carrier: String,
    val mccMnc: String,
    val city: String,
    val lat: Double,
    val lon: Double,
    val custom: Boolean = false,
) {
    fun displayLabel(isEn: Boolean): String = if (isEn) labelEn.ifBlank { labelZh } else labelZh.ifBlank { labelEn }
}

data class BuildFingerprint(
    val id: String,
    val displayName: String,
    val brand: String,
    val manufacturer: String,
    val model: String,
    val device: String,
    val product: String,
    val custom: Boolean = false,
    val androidRelease: String = "",
    val securityPatch: String = "",
    val baseband: String = "",
    val bootloader: String = "",
    val tac: String = "",
    val fingerprint: String = "",
)

data class HookFeatures(
    val telephony: Boolean = true,
    val timezone: Boolean = true,
    val locale: Boolean = true,
    val location: Boolean = true,
    val gpsDrift: Boolean = true,
    val gpsDriftSeconds: Int = 3,
    val gpsDriftMeters: Int = 5,
    val deviceBuild: Boolean = true,
    val androidId: Boolean = true,
    val wifiSanitize: Boolean = true,
    val fakeNearbyWifi: Boolean = false,
    val nearbyWifiCount: Int = 6,
    val unmeteredNetwork: Boolean = true,
) {
    fun activeGroupCount(): Int = listOf(
        telephony,
        timezone,
        locale,
        location,
        deviceBuild,
        androidId,
        wifiSanitize,
        unmeteredNetwork,
    ).count { it }

    companion object {
        const val TOTAL_GROUPS = 8
    }
}

data class PreLaunchGuardConfig(
    val enabled: Boolean = true,
    val checkSystemSignals: Boolean = true,
    val strictRawSystem: Boolean = false,
    val checkExitIp: Boolean = true,
    val blockRiskyIp: Boolean = false,
    val blockMismatchIp: Boolean = true,
    val blockNonTunHttpProxy: Boolean = true,
    val blockedCountries: List<String> = DEFAULT_BLOCKED_COUNTRIES,
) {
    val normalizedBlockedCountries: Set<String>
        get() = blockedCountries
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.length == 2 }
            .toSet()

    override fun toString(): String = "g"

    companion object {
        val DEFAULT_BLOCKED_COUNTRIES = listOf("CN", "HK", "MO")
    }
}

data class AppOverride(
    val packageName: String,
    val enabled: Boolean = true,
    val inheritGlobal: Boolean = true,
    val regionId: String? = null,
    val deviceId: String? = null,
    val customAndroidIdSeed: String? = null,
    val features: HookFeatures? = null,
    val guard: PreLaunchGuardConfig? = null,
)

enum class UiEngine { MIUIX, OPUIX }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class UiLanguage { ZH, EN }
enum class PredictiveBackStyle { NONE, AOSP, MIUIX, SCALE, CLASSIC }

data class ModuleConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val masterEnabled: Boolean = true,
    val activeRegionId: String = BuiltInPresets.DEFAULT_ID,
    val ipAutoLink: Boolean = false,
    val activeDeviceId: String = "",
    val customAndroidIdSeed: String = "",
    val wifiSeed: String = "",
    val features: HookFeatures = HookFeatures(),
    val guard: PreLaunchGuardConfig = PreLaunchGuardConfig(),
    val customRegions: List<RegionPreset> = emptyList(),
    val regionOverrides: Map<String, RegionPreset> = emptyMap(),
    val spotCoords: Map<String, Pair<Double, Double>> = emptyMap(),
    val pinnedRegionIds: List<String> = emptyList(),
    val customDevices: List<BuildFingerprint> = emptyList(),
    val appOverrides: Map<String, AppOverride> = emptyMap(),
    val uiEngine: UiEngine = UiEngine.OPUIX,
    val liquidGlassEnabled: Boolean = true,
    val glassBlurEnabled: Boolean = true,
    val showNavBadge: Boolean = true,
    val monetEnabled: Boolean = false,
    val seedColorIndex: Int = 0,
    val paletteStyleIndex: Int = 0,
    val colorSpecIndex: Int = 1,
    val predictiveBackStyle: PredictiveBackStyle = PredictiveBackStyle.AOSP,
    val enableFileLogging: Boolean = false,
    val usageDiagnosticsEnabled: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val preferredUpdateMirrorId: String = "auto",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: UiLanguage = UiLanguage.ZH,
    val languageTag: String = "",
) {
    val allRegions: List<RegionPreset>
        get() = BuiltInPresets.REGIONS.map { base ->
            regionOverrides[base.id]?.copy(id = base.id, custom = false) ?: base
        } + customRegions

    val sortedRegions: List<RegionPreset>
        get() {
            val all = allRegions
            val byId = all.associateBy { it.id }
            val pinned = pinnedRegionIds.mapNotNull { byId[it] }
            val pinnedSet = pinned.mapTo(HashSet()) { it.id }
            return pinned + all.filterNot { it.id in pinnedSet }
        }

    fun isRegionPinned(id: String): Boolean = id in pinnedRegionIds
    fun isBuiltInRegion(id: String): Boolean = BuiltInPresets.byId(id) != null
    fun isRegionModified(id: String): Boolean = id in regionOverrides
    fun builtInDefault(id: String): RegionPreset? = BuiltInPresets.byId(id)

    val allDevices: List<BuildFingerprint>
        get() = BuiltInDevices.DEVICES + customDevices

    fun baseRegion(id: String?): RegionPreset {
        if (!id.isNullOrBlank()) {
            allRegions.firstOrNull { it.id == id }?.let { return it }
        }
        return allRegions.firstOrNull { it.id == activeRegionId } ?: BuiltInPresets.REGIONS.first()
    }

    fun hasCustomCoordOverride(id: String): Boolean {
        val ov = regionOverrides[id] ?: return false
        val def = builtInDefault(id) ?: return false
        return ov.lat != def.lat || ov.lon != def.lon
    }

    fun findRegion(id: String?): RegionPreset {
        val base = baseRegion(id)
        val spot = spotCoords[base.id]
        return if (spot != null) base.copy(lat = spot.first, lon = spot.second) else base
    }

    fun findRegionByIso(iso: String?): RegionPreset? {
        if (iso.isNullOrBlank()) return null
        return allRegions.firstOrNull { it.iso.equals(iso.trim(), ignoreCase = true) }
    }

    fun resolveDevice(deviceId: String?, iso: String): BuildFingerprint {
        if (!deviceId.isNullOrBlank()) {
            allDevices.firstOrNull { it.id == deviceId }?.let { return it }
        }
        if (activeDeviceId.isNotBlank()) {
            allDevices.firstOrNull { it.id == activeDeviceId }?.let { return it }
        }
        return BuiltInDevices.forIso(iso)
    }

    fun effectiveFor(packageName: String): EffectivePackageConfig {
        val ov = appOverrides[packageName]
        val isEnabled = if (ov == null) {
            masterEnabled
        } else if (ov.inheritGlobal) {
            masterEnabled && ov.enabled
        } else {
            ov.enabled
        }

        val region = if (ov != null && !ov.inheritGlobal && !ov.regionId.isNullOrBlank()) {
            findRegion(ov.regionId)
        } else {
            findRegion(activeRegionId)
        }

        val device = if (ov != null && !ov.inheritGlobal && ov.deviceId != null) {
            resolveDevice(ov.deviceId, region.iso)
        } else {
            resolveDevice(activeDeviceId, region.iso)
        }

        val effectiveFeatures = if (ov != null && !ov.inheritGlobal && ov.features != null) {
            ov.features
        } else {
            features
        }

        val effectiveGuard = if (ov != null && !ov.inheritGlobal && ov.guard != null) {
            ov.guard
        } else {
            guard
        }

        val seedRaw = if (ov != null && !ov.inheritGlobal && !ov.customAndroidIdSeed.isNullOrBlank()) {
            ov.customAndroidIdSeed
        } else {
            customAndroidIdSeed
        }
        val androidIdSeed = seedRaw.ifBlank { "${region.iso.lowercase(Locale.ROOT)}_${region.locale}" }
        val resolvedWifiSeed = wifiSeed.ifBlank { "${region.id}_${region.city}" }

        return EffectivePackageConfig(
            packageName = packageName,
            enabled = isEnabled,
            region = region,
            device = device,
            androidIdSeed = androidIdSeed,
            wifiSeed = resolvedWifiSeed,
            features = effectiveFeatures,
            guard = effectiveGuard,
        )
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val RECOMMENDED_PACKAGE = "com.anthropic.claude"
        const val RECOMMENDED_DUET_PACKAGE = "com.anthropic.aibo"
        val RECOMMENDED_PACKAGES: Set<String> = setOf(RECOMMENDED_PACKAGE, RECOMMENDED_DUET_PACKAGE)
        const val ADAPTED_CLAUDE_VERSION = "1.261225.19"
        const val ADAPTED_DUET_VERSION = "1.261225.17"
        val ADAPTED_TARGET_VERSIONS: Map<String, String> = mapOf(
            RECOMMENDED_PACKAGE to ADAPTED_CLAUDE_VERSION,
            RECOMMENDED_DUET_PACKAGE to ADAPTED_DUET_VERSION,
        )
        const val PREFS_NAME = "opusetta_prefs"
        const val CONFIG_KEY = "config_json_v1"
        const val REMOTE_FILE_NAME = "config_v1.json"

        fun adaptedVersionFor(packageName: String): String? = ADAPTED_TARGET_VERSIONS[packageName]

        fun isVersionNewerThanAdapted(packageName: String, installedVersionName: String?): Boolean {
            val adapted = adaptedVersionFor(packageName) ?: return false
            val installed = installedVersionName?.trim().orEmpty()
            if (installed.isEmpty() || installed.none { it.isDigit() }) return false
            return io.github.shintokosei.opusetta.data.UpdateChecker.isNewerVersion(installed, adapted)
        }
    }
}

data class EffectivePackageConfig(
    val packageName: String,
    val enabled: Boolean,
    val region: RegionPreset,
    val device: BuildFingerprint,
    val androidIdSeed: String,
    val wifiSeed: String = "",
    val features: HookFeatures,
    val guard: PreLaunchGuardConfig = PreLaunchGuardConfig(),
)

object RegionValidator {
    private val ISO_REGEX = Regex("^[a-z]{2}$")
    private val MCC_MNC_REGEX = Regex("^\\d{3}\\d{2,3}$")
    private val RESERVED_ISOS = setOf("zz", "xx", "aq", "xa", "xb", "xc", "xz")

    // Compact ISO 3166-1 alpha-2 -> allowed E.212 3-digit MCC sets covering all BuiltInPresets + common countries.
    private val ISO_TO_MCCS: Map<String, Set<String>> = mapOf(
        "us" to setOf("310", "311", "312", "313", "314", "315", "316"),
        "ca" to setOf("302"),
        "mx" to setOf("334"),
        "br" to setOf("724"),
        "cl" to setOf("730"),
        "ar" to setOf("722"),
        "co" to setOf("732"),
        "pe" to setOf("716"),
        "uy" to setOf("748"),
        "ec" to setOf("740"),
        "cr" to setOf("712"),
        "pa" to setOf("714"),
        "gb" to setOf("234", "235"),
        "ie" to setOf("272"),
        "de" to setOf("262"),
        "fr" to setOf("208"),
        "nl" to setOf("204"),
        "be" to setOf("206"),
        "lu" to setOf("270"),
        "ch" to setOf("228"),
        "at" to setOf("232"),
        "dk" to setOf("238"),
        "se" to setOf("240"),
        "fi" to setOf("244"),
        "no" to setOf("242"),
        "is" to setOf("274"),
        "es" to setOf("214"),
        "pt" to setOf("268"),
        "it" to setOf("222"),
        "pl" to setOf("260"),
        "cz" to setOf("230"),
        "ee" to setOf("248"),
        "gr" to setOf("202"),
        "hu" to setOf("216"),
        "ro" to setOf("226"),
        "bg" to setOf("284"),
        "hr" to setOf("219"),
        "sk" to setOf("231"),
        "si" to setOf("293"),
        "lt" to setOf("246"),
        "lv" to setOf("247"),
        "ua" to setOf("255"),
        "ru" to setOf("250"),
        "by" to setOf("257"),
        "cy" to setOf("280"),
        "mt" to setOf("278"),
        "tr" to setOf("286"),
        "jp" to setOf("440", "441"),
        "kr" to setOf("450"),
        "sg" to setOf("525"),
        "tw" to setOf("466"),
        "my" to setOf("502"),
        "th" to setOf("520"),
        "au" to setOf("505"),
        "nz" to setOf("530"),
        "in" to setOf("404", "405"),
        "id" to setOf("510"),
        "ph" to setOf("515"),
        "vn" to setOf("452"),
        "pk" to setOf("410"),
        "bd" to setOf("470"),
        "lk" to setOf("413"),
        "kz" to setOf("401"),
        "ae" to setOf("424", "430", "431"),
        "il" to setOf("425"),
        "sa" to setOf("420"),
        "qa" to setOf("427"),
        "kw" to setOf("419"),
        "bh" to setOf("426"),
        "om" to setOf("422"),
        "jo" to setOf("416"),
        "za" to setOf("655"),
        "eg" to setOf("602"),
        "ng" to setOf("621"),
        "ma" to setOf("604"),
        "ke" to setOf("639"),
        "cn" to setOf("460", "461", "454", "455"),
        "hk" to setOf("454"),
        "mo" to setOf("455"),
    )

    fun allowedMccsFor(iso: String): Set<String>? = ISO_TO_MCCS[iso.trim().lowercase(Locale.ROOT)]

    fun validate(preset: RegionPreset, isEn: Boolean = false): String? = validate(
        id = preset.id,
        iso = preset.iso,
        locale = preset.locale,
        timezone = preset.timezone,
        mccMnc = preset.mccMnc,
        lat = preset.lat,
        lon = preset.lon,
        isEn = isEn,
    )

    fun validate(
        id: String,
        iso: String,
        locale: String,
        timezone: String,
        mccMnc: String,
        lat: Double,
        lon: Double,
        isEn: Boolean = false,
    ): String? {
        fun msg(zh: String, en: String) = if (isEn) en else zh

        if (id.trim().isEmpty()) {
            return msg("地区 ID 不能为空", "Region id must not be blank")
        }

        val isoNorm = iso.trim().lowercase(Locale.ROOT)
        if (!ISO_REGEX.matches(isoNorm) || isoNorm in RESERVED_ISOS) {
            return msg("国家码 ISO 无效：$iso", "Invalid country ISO: $iso")
        }
        val allowedMccs = ISO_TO_MCCS[isoNorm]
            ?: return msg("不支持或未知的国家码 ISO：$iso", "Unknown or unsupported country ISO: $iso")

        val mccNorm = mccMnc.trim()
        if (!MCC_MNC_REGEX.matches(mccNorm)) {
            return msg("MCC/MNC 格式需为 5–6 位数字：$mccMnc", "MCC/MNC must be 5–6 digits: $mccMnc")
        }
        val mcc = mccNorm.substring(0, 3)
        if (mcc !in allowedMccs) {
            return msg(
                "MCC $mcc 与国家码 ${isoNorm.uppercase(Locale.ROOT)} 不匹配（允许：${allowedMccs.sorted().joinToString("/")}）",
                "MCC $mcc does not belong to ${isoNorm.uppercase(Locale.ROOT)} (expected: ${allowedMccs.sorted().joinToString("/")})",
            )
        }

        val tzNorm = timezone.trim()
        val tzInvalid = tzNorm.isEmpty() ||
            tzNorm.equals("GMT", ignoreCase = true) ||
            tzNorm.equals("UTC", ignoreCase = true) ||
            tzNorm.equals("Z", ignoreCase = true) ||
            tzNorm.startsWith("GMT", ignoreCase = true) ||
            tzNorm.startsWith("UTC", ignoreCase = true) ||
            tzNorm.startsWith("UT", ignoreCase = true) ||
            tzNorm.startsWith("Etc/", ignoreCase = true) ||
            tzNorm.startsWith("+") ||
            tzNorm.startsWith("-") ||
            !tzNorm.contains('/') ||
            runCatching { ZoneId.of(tzNorm) }.isFailure
        if (tzInvalid) {
            return msg("时区必须是有效 IANA 地区时区：$timezone", "Timezone must be a valid IANA region id: $timezone")
        }

        val locRaw = locale.trim()
        val locTag = locRaw.replace('_', '-')
        val parsedLocale = if (locTag.isEmpty()) null else {
            runCatching { Locale.Builder().setLanguageTag(locTag).build() }.getOrNull()
        }
        if (parsedLocale == null || parsedLocale.language.isBlank() || parsedLocale.language.equals("und", ignoreCase = true)) {
            return msg("语言标签 Locale 无效：$locale", "Invalid BCP-47 locale tag: $locale")
        }

        if (lat.isNaN() || lon.isNaN() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
            return msg("经纬度超出有效范围", "Latitude/longitude out of valid range")
        }
        return null
    }
}

object BuiltInPresets {
    const val DEFAULT_ID = "us_ny"

    val REGIONS: List<RegionPreset> = listOf(
        // Americas — mix of main hubs & less-abused regional cities/carriers
        RegionPreset("us_ny", "美国 · 纽约", "US · New York", "us", "en_US", "America/New_York", "T-Mobile", "310260", "New York", 40.7128, -74.0060),
        RegionPreset("us_la", "美国 · 洛杉矶", "US · Los Angeles", "us", "en_US", "America/Los_Angeles", "AT&T", "310410", "Los Angeles", 34.0522, -118.2437),
        RegionPreset("us_sj", "美国 · 圣何塞", "US · San Jose", "us", "en_US", "America/Los_Angeles", "Verizon", "311480", "San Jose", 37.3382, -121.8863),
        RegionPreset("us_sea", "美国 · 西雅图", "US · Seattle", "us", "en_US", "America/Los_Angeles", "T-Mobile", "310260", "Seattle", 47.6062, -122.3321),
        RegionPreset("us_chi", "美国 · 芝加哥", "US · Chicago", "us", "en_US", "America/Chicago", "AT&T", "310410", "Chicago", 41.8781, -87.6298),
        RegionPreset("us_aus", "美国 · 奥斯汀", "US · Austin", "us", "en_US", "America/Chicago", "Mint Mobile", "310240", "Austin", 30.2672, -97.7431),
        RegionPreset("us_den", "美国 · 丹佛", "US · Denver", "us", "en_US", "America/Denver", "UScellular", "311580", "Denver", 39.7392, -104.9903),
        RegionPreset("us_bos", "美国 · 波士顿", "US · Boston", "us", "en_US", "America/New_York", "Verizon", "311480", "Boston", 42.3601, -71.0589),
        RegionPreset("ca_tor", "加拿大 · 多伦多", "Canada · Toronto", "ca", "en_CA", "America/Toronto", "Rogers", "302720", "Toronto", 43.6532, -79.3832),
        RegionPreset("ca_van", "加拿大 · 温哥华", "Canada · Vancouver", "ca", "en_CA", "America/Vancouver", "TELUS", "302220", "Vancouver", 49.2827, -123.1207),
        RegionPreset("ca_mtl", "加拿大 · 蒙特利尔", "Canada · Montreal", "ca", "fr_CA", "America/Toronto", "Bell Mobility", "302610", "Montreal", 45.5017, -73.5673),
        RegionPreset("mx_mex", "墨西哥 · 墨西哥城", "Mexico · Mexico City", "mx", "es_MX", "America/Mexico_City", "Telcel", "334020", "Mexico City", 19.4326, -99.1332),
        RegionPreset("br_sao", "巴西 · 圣保罗", "Brazil · São Paulo", "br", "pt_BR", "America/Sao_Paulo", "Vivo", "72410", "São Paulo", -23.5505, -46.6333),
        RegionPreset("cl_scl", "智利 · 圣地亚哥", "Chile · Santiago", "cl", "es_CL", "America/Santiago", "Entel", "73001", "Santiago", -33.4489, -70.6693),

        // Europe — strong coverage including clean, less-abused Western/Northern/Central EU countries & local carriers
        RegionPreset("gb_lon", "英国 · 伦敦", "UK · London", "gb", "en_GB", "Europe/London", "EE", "23430", "London", 51.5074, -0.1278),
        RegionPreset("gb_man", "英国 · 曼彻斯特", "UK · Manchester", "gb", "en_GB", "Europe/London", "O2 UK", "23410", "Manchester", 53.4808, -2.2426),
        RegionPreset("gb_edi", "英国 · 爱丁堡", "UK · Edinburgh", "gb", "en_GB", "Europe/London", "Vodafone UK", "23415", "Edinburgh", 55.9533, -3.1883),
        RegionPreset("ie_dub", "爱尔兰 · 都柏林", "Ireland · Dublin", "ie", "en_IE", "Europe/Dublin", "Vodafone IE", "27201", "Dublin", 53.3498, -6.2603),
        RegionPreset("ie_cor", "爱尔兰 · 科克", "Ireland · Cork", "ie", "en_IE", "Europe/Dublin", "Three IE", "27205", "Cork", 51.8985, -8.4756),
        RegionPreset("de_fra", "德国 · 法兰克福", "Germany · Frankfurt", "de", "de_DE", "Europe/Berlin", "Vodafone DE", "26202", "Frankfurt", 50.1109, 8.6821),
        RegionPreset("de_ber", "德国 · 柏林", "Germany · Berlin", "de", "de_DE", "Europe/Berlin", "Telekom", "26201", "Berlin", 52.5200, 13.4050),
        RegionPreset("de_muc", "德国 · 慕尼黑", "Germany · Munich", "de", "de_DE", "Europe/Berlin", "o2-de", "26203", "Munich", 48.1351, 11.5820),
        RegionPreset("fr_par", "法国 · 巴黎", "France · Paris", "fr", "fr_FR", "Europe/Paris", "Orange", "20801", "Paris", 48.8566, 2.3522),
        RegionPreset("fr_lyo", "法国 · 里昂", "France · Lyon", "fr", "fr_FR", "Europe/Paris", "Bouygues Telecom", "20820", "Lyon", 45.7640, 4.8357),
        RegionPreset("nl_ams", "荷兰 · 阿姆斯特丹", "Netherlands · Amsterdam", "nl", "nl_NL", "Europe/Amsterdam", "KPN", "20408", "Amsterdam", 52.3676, 4.9041),
        RegionPreset("nl_rtm", "荷兰 · 鹿特丹", "Netherlands · Rotterdam", "nl", "nl_NL", "Europe/Amsterdam", "Odido", "20416", "Rotterdam", 51.9244, 4.4777),
        RegionPreset("be_bru", "比利时 · 布鲁塞尔", "Belgium · Brussels", "be", "nl_BE", "Europe/Brussels", "Proximus", "20601", "Brussels", 50.8503, 4.3517),
        RegionPreset("lu_lux", "卢森堡", "Luxembourg", "lu", "fr_LU", "Europe/Luxembourg", "POST Telecom", "27001", "Luxembourg", 49.6116, 6.1319),
        RegionPreset("ch_zrh", "瑞士 · 苏黎世", "Switzerland · Zurich", "ch", "de_CH", "Europe/Zurich", "Swisscom", "22801", "Zurich", 47.3769, 8.5417),
        RegionPreset("ch_gva", "瑞士 · 日内瓦", "Switzerland · Geneva", "ch", "fr_CH", "Europe/Zurich", "Sunrise", "22802", "Geneva", 46.2044, 6.1432),
        RegionPreset("at_vie", "奥地利 · 维也纳", "Austria · Vienna", "at", "de_AT", "Europe/Vienna", "A1 Austria", "23201", "Vienna", 48.2082, 16.3738),
        RegionPreset("dk_cph", "丹麦 · 哥本哈根", "Denmark · Copenhagen", "dk", "da_DK", "Europe/Copenhagen", "TDC", "23801", "Copenhagen", 55.6761, 12.5683),
        RegionPreset("se_sto", "瑞典 · 斯德哥尔摩", "Sweden · Stockholm", "se", "sv_SE", "Europe/Stockholm", "Telia", "24001", "Stockholm", 59.3293, 18.0686),
        RegionPreset("se_got", "瑞典 · 哥德堡", "Sweden · Gothenburg", "se", "sv_SE", "Europe/Stockholm", "Tele2 SE", "24007", "Gothenburg", 57.7089, 11.9746),
        RegionPreset("fi_hel", "芬兰 · 赫尔辛基", "Finland · Helsinki", "fi", "fi_FI", "Europe/Helsinki", "Elisa", "24405", "Helsinki", 60.1699, 24.9384),
        RegionPreset("no_osl", "挪威 · 奥斯陆", "Norway · Oslo", "no", "nb_NO", "Europe/Oslo", "Telenor", "24201", "Oslo", 59.9139, 10.7522),
        RegionPreset("is_rek", "冰岛 · 雷克雅未克", "Iceland · Reykjavik", "is", "is_IS", "Atlantic/Reykjavik", "Siminn", "27401", "Reykjavik", 64.1466, -21.9426),
        RegionPreset("es_mad", "西班牙 · 马德里", "Spain · Madrid", "es", "es_ES", "Europe/Madrid", "Movistar", "21407", "Madrid", 40.4168, -3.7038),
        RegionPreset("pt_lis", "葡萄牙 · 里斯本", "Portugal · Lisbon", "pt", "pt_PT", "Europe/Lisbon", "MEO", "26806", "Lisbon", 38.7223, -9.1393),
        RegionPreset("it_mil", "意大利 · 米兰", "Italy · Milan", "it", "it_IT", "Europe/Rome", "TIM", "22201", "Milan", 45.4642, 9.1900),
        RegionPreset("pl_waw", "波兰 · 华沙", "Poland · Warsaw", "pl", "pl_PL", "Europe/Warsaw", "Play", "26006", "Warsaw", 52.2297, 21.0122),
        RegionPreset("cz_prg", "捷克 · 布拉格", "Czechia · Prague", "cz", "cs_CZ", "Europe/Prague", "T-Mobile CZ", "23001", "Prague", 50.0755, 14.4378),
        RegionPreset("ee_tll", "爱沙尼亚 · 塔林", "Estonia · Tallinn", "ee", "et_EE", "Europe/Tallinn", "Telia EE", "24801", "Tallinn", 59.4370, 24.7536),

        // Asia-Pacific & Middle East
        RegionPreset("jp_tyo", "日本 · 东京", "Japan · Tokyo", "jp", "ja_JP", "Asia/Tokyo", "NTT docomo", "44010", "Tokyo", 35.6762, 139.6503),
        RegionPreset("jp_osa", "日本 · 大阪", "Japan · Osaka", "jp", "ja_JP", "Asia/Tokyo", "SoftBank", "44020", "Osaka", 34.6937, 135.5023),
        RegionPreset("jp_fuk", "日本 · 福冈", "Japan · Fukuoka", "jp", "ja_JP", "Asia/Tokyo", "au (KDDI)", "44051", "Fukuoka", 33.5902, 130.4017),
        RegionPreset("kr_sel", "韩国 · 首尔", "Korea · Seoul", "kr", "ko_KR", "Asia/Seoul", "SK Telecom", "45005", "Seoul", 37.5665, 126.9780),
        RegionPreset("kr_pus", "韩国 · 釜山", "Korea · Busan", "kr", "ko_KR", "Asia/Seoul", "KT", "45008", "Busan", 35.1796, 129.0756),
        RegionPreset("sg_sg", "新加坡 · Singtel", "Singapore · Singtel", "sg", "en_SG", "Asia/Singapore", "Singtel", "52501", "Singapore", 1.3521, 103.8198),
        RegionPreset("sg_st", "新加坡 · StarHub", "Singapore · StarHub", "sg", "en_SG", "Asia/Singapore", "StarHub", "52505", "Singapore", 1.2903, 103.8520),
        RegionPreset("tw_tpe", "中国台湾 · 台北", "Taiwan · Taipei", "tw", "zh_TW", "Asia/Taipei", "Chunghwa", "46692", "Taipei", 25.0330, 121.5654),
        RegionPreset("tw_khh", "中国台湾 · 高雄", "Taiwan · Kaohsiung", "tw", "zh_TW", "Asia/Taipei", "Taiwan Mobile", "46697", "Kaohsiung", 22.6273, 120.3014),
        RegionPreset("my_kul", "马来西亚 · 吉隆坡", "Malaysia · Kuala Lumpur", "my", "ms_MY", "Asia/Kuala_Lumpur", "Maxis", "50212", "Kuala Lumpur", 3.1390, 101.6869),
        RegionPreset("th_bkk", "泰国 · 曼谷", "Thailand · Bangkok", "th", "th_TH", "Asia/Bangkok", "AIS", "52003", "Bangkok", 13.7563, 100.5018),
        RegionPreset("au_syd", "澳大利亚 · 悉尼", "Australia · Sydney", "au", "en_AU", "Australia/Sydney", "Telstra", "50501", "Sydney", -33.8688, 151.2093),
        RegionPreset("au_mel", "澳大利亚 · 墨尔本", "Australia · Melbourne", "au", "en_AU", "Australia/Melbourne", "Optus", "50502", "Melbourne", -37.8136, 144.9631),
        RegionPreset("nz_akl", "新西兰 · 奥克兰", "New Zealand · Auckland", "nz", "en_NZ", "Pacific/Auckland", "Spark NZ", "53005", "Auckland", -36.8509, 174.7645),
        RegionPreset("ae_dxb", "阿联酋 · 迪拜", "UAE · Dubai", "ae", "en_AE", "Asia/Dubai", "etisalat by e&", "42402", "Dubai", 25.2048, 55.2708),
        RegionPreset("il_tlv", "以色列 · 特拉维夫", "Israel · Tel Aviv", "il", "he_IL", "Asia/Jerusalem", "Cellcom", "42502", "Tel Aviv", 32.0853, 34.7818),

        // China Regions (for non-Claude apps; Claude & Claude Duet fail-closed guard still blocks CN/HK/MO!)
        RegionPreset("cn_bj", "中国大陆 · 北京", "China · Beijing", "cn", "zh_CN", "Asia/Shanghai", "中国移动", "46000", "Beijing", 39.9042, 116.4074),
        RegionPreset("cn_sh", "中国大陆 · 上海", "China · Shanghai", "cn", "zh_CN", "Asia/Shanghai", "中国联通", "46001", "Shanghai", 31.2304, 121.4737),
        RegionPreset("cn_gz", "中国大陆 · 广州", "China · Guangzhou", "cn", "zh_CN", "Asia/Shanghai", "中国电信", "46003", "Guangzhou", 23.1291, 113.2644),
        RegionPreset("cn_sz", "中国大陆 · 深圳", "China · Shenzhen", "cn", "zh_CN", "Asia/Shanghai", "中国移动", "46002", "Shenzhen", 22.5431, 114.0579),
        RegionPreset("cn_cd", "中国大陆 · 成都", "China · Chengdu", "cn", "zh_CN", "Asia/Shanghai", "中国广电", "46015", "Chengdu", 30.5728, 104.0668),
        RegionPreset("hk_csl", "中国香港 · CSL", "Hong Kong · CSL", "hk", "zh_HK", "Asia/Hong_Kong", "CSL", "45400", "Hong Kong", 22.3193, 114.1694),
        RegionPreset("hk_3hk", "中国香港 · 3HK", "Hong Kong · 3HK", "hk", "zh_HK", "Asia/Hong_Kong", "3 HK", "45403", "Hong Kong", 22.3027, 114.1772),
        RegionPreset("mo_ctm", "中国澳门 · CTM", "Macau · CTM", "mo", "zh_MO", "Asia/Macau", "CTM", "45501", "Macau", 22.1987, 113.5439),
    )

    private val BY_ID: Map<String, RegionPreset> = REGIONS.associateBy { it.id }

    init {
        for (preset in REGIONS) {
            RegionValidator.validate(preset, isEn = true)?.let { err ->
                error("Invalid built-in RegionPreset '${preset.id}': $err")
            }
        }
    }

    fun byId(id: String): RegionPreset? = BY_ID[id]

    enum class Area { ALL, AMERICAS, EUROPE, APAC, MEA_LATAM, GUARDED }

    fun areaOf(iso: String): Area = when (iso.trim().lowercase(Locale.ROOT)) {
        "us", "ca" -> Area.AMERICAS
        "mx", "br", "cl", "ae", "il" -> Area.MEA_LATAM
        "gb", "ie", "de", "fr", "nl", "be", "lu", "ch", "at", "dk", "se", "fi", "no", "is", "es", "pt", "it", "pl", "cz", "ee" -> Area.EUROPE
        "jp", "kr", "sg", "tw", "my", "th", "au", "nz" -> Area.APAC
        "cn", "hk", "mo" -> Area.GUARDED
        else -> Area.ALL
    }
}

/**
 * Picks a fresh, realistic urban dry-land coordinate inside a region whenever a region is selected
 * or initialized, preventing every device from clustering on a single static city-hall landmark.
 */
object RegionSpotRandomizer {
    private const val METERS_PER_LAT_DEG = 111_320.0
    private val rng = SecureRandom()

    private data class UrbanZone(
        val lat: Double,
        val lon: Double,
        val radiusMeters: Double,
    )

    // Verified dry-land inland urban anchors & radii for coastal/harbor/peninsula built-in presets.
    private val LAND_SAFE_ZONES: Map<String, UrbanZone> = mapOf(
        "us_ny" to UrbanZone(40.7540, -73.9840, 850.0),
        "us_la" to UrbanZone(34.0580, -118.2900, 1800.0),
        "us_sj" to UrbanZone(37.3350, -121.9050, 1600.0),
        "us_sea" to UrbanZone(47.6205, -122.3210, 850.0),
        "us_chi" to UrbanZone(41.8810, -87.6480, 1100.0),
        "us_bos" to UrbanZone(42.3495, -71.0810, 700.0),
        "ca_tor" to UrbanZone(43.6660, -79.3950, 1300.0),
        "ca_van" to UrbanZone(49.2635, -123.1010, 1000.0),
        "ca_mtl" to UrbanZone(45.5220, -73.5820, 1100.0),
        "gb_lon" to UrbanZone(51.5180, -0.1350, 1400.0),
        "gb_edi" to UrbanZone(55.9480, -3.1950, 900.0),
        "ie_dub" to UrbanZone(53.3360, -6.2590, 1000.0),
        "ie_cor" to UrbanZone(51.8960, -8.4820, 750.0),
        "nl_ams" to UrbanZone(52.3580, 4.8780, 1000.0),
        "nl_rtm" to UrbanZone(51.9220, 4.4680, 900.0),
        "ch_gva" to UrbanZone(46.1970, 6.1420, 650.0),
        "dk_cph" to UrbanZone(55.6710, 12.5510, 700.0),
        "se_sto" to UrbanZone(59.3420, 18.0520, 800.0),
        "se_got" to UrbanZone(57.6940, 11.9780, 850.0),
        "fi_hel" to UrbanZone(60.1750, 24.9260, 650.0),
        "no_osl" to UrbanZone(59.9240, 10.7560, 950.0),
        "is_rek" to UrbanZone(64.1360, -21.9150, 800.0),
        "pt_lis" to UrbanZone(38.7360, -9.1460, 1000.0),
        "ee_tll" to UrbanZone(59.4270, 24.7380, 850.0),
        "jp_tyo" to UrbanZone(35.6760, 139.6990, 2000.0),
        "jp_osa" to UrbanZone(34.6820, 135.5020, 1400.0),
        "jp_fuk" to UrbanZone(33.5860, 130.4080, 1000.0),
        "kr_sel" to UrbanZone(37.5550, 126.9880, 1600.0),
        "kr_pus" to UrbanZone(35.1578, 129.0600, 1200.0),
        "sg_sg" to UrbanZone(1.3400, 103.8450, 1600.0),
        "sg_st" to UrbanZone(1.3060, 103.8280, 1000.0),
        "tw_tpe" to UrbanZone(25.0280, 121.5430, 1300.0),
        "tw_khh" to UrbanZone(22.6280, 120.3120, 1000.0),
        "au_syd" to UrbanZone(-33.8860, 151.2090, 850.0),
        "au_mel" to UrbanZone(-37.8060, 144.9660, 1100.0),
        "nz_akl" to UrbanZone(-36.8680, 174.7640, 1000.0),
        "ae_dxb" to UrbanZone(25.1950, 55.2780, 1300.0),
        "il_tlv" to UrbanZone(32.0730, 34.7860, 800.0),
        "cn_sh" to UrbanZone(31.2270, 121.4520, 1500.0),
        "cn_sz" to UrbanZone(22.5430, 114.0580, 1200.0),
        "hk_csl" to UrbanZone(22.3193, 114.1710, 700.0),
        "hk_3hk" to UrbanZone(22.3070, 114.1725, 420.0),
        "mo_ctm" to UrbanZone(22.1995, 113.5460, 400.0),
    )

    private fun resolveZone(basePreset: RegionPreset, useSafeZone: Boolean): UrbanZone {
        if (useSafeZone) {
            LAND_SAFE_ZONES[basePreset.id]?.let { return it }
            return UrbanZone(basePreset.lat, basePreset.lon, 1400.0)
        }
        return UrbanZone(basePreset.lat, basePreset.lon, 1200.0)
    }

    internal fun approxMetersBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = (lat2 - lat1) * METERS_PER_LAT_DEG
        val cosMid = cos(Math.toRadians((lat1 + lat2) * 0.5)).coerceAtLeast(0.05)
        val dLon = (lon2 - lon1) * METERS_PER_LAT_DEG * cosMid
        return sqrt(dLat * dLat + dLon * dLon)
    }

    internal fun zoneAnchorFor(basePreset: RegionPreset, useSafeZone: Boolean = !basePreset.custom): Triple<Double, Double, Double> {
        val z = resolveZone(basePreset, useSafeZone)
        return Triple(z.lat, z.lon, z.radiusMeters)
    }

    private fun round5(v: Double): Double = (v * 100_000.0).roundToLong() / 100_000.0

    fun rollSpot(
        basePreset: RegionPreset,
        previous: Pair<Double, Double>? = null,
        useSafeZone: Boolean = !basePreset.custom,
    ): Pair<Double, Double> {
        val zone = resolveZone(basePreset, useSafeZone)
        val maxR = zone.radiusMeters.coerceAtLeast(150.0)
        val minR = minOf(90.0, maxR * 0.25)
        val cosLat = cos(Math.toRadians(zone.lat)).coerceAtLeast(0.05)
        var best: Pair<Double, Double>? = null
        var bestDist = -1.0
        for (attempt in 0 until 8) {
            val u = rng.nextDouble()
            val theta = rng.nextDouble() * 2.0 * PI
            val r = sqrt(minR * minR + u * (maxR * maxR - minR * minR))
            val candLat = round5((zone.lat + (r * cos(theta)) / METERS_PER_LAT_DEG).coerceIn(-89.99999, 89.99999))
            val candLon = round5((zone.lon + (r * sin(theta)) / (METERS_PER_LAT_DEG * cosLat)).coerceIn(-179.99999, 179.99999))
            val distFromBase = approxMetersBetween(candLat, candLon, basePreset.lat, basePreset.lon)
            if (distFromBase < 25.0) continue
            val distFromPrev = previous?.let { approxMetersBetween(candLat, candLon, it.first, it.second) } ?: Double.MAX_VALUE
            if (distFromPrev >= 60.0) {
                return candLat to candLon
            }
            if (distFromPrev > bestDist) {
                bestDist = distFromPrev
                best = candLat to candLon
            }
        }
        return best ?: (round5(zone.lat + minR / METERS_PER_LAT_DEG) to round5(zone.lon))
    }

    fun ensureActiveSpots(config: ModuleConfig): ModuleConfig {
        val neededIds = linkedSetOf(config.activeRegionId)
        config.appOverrides.values.forEach { ov ->
            if (!ov.inheritGlobal && !ov.regionId.isNullOrBlank()) {
                neededIds += ov.regionId
            }
        }
        var nextSpots: MutableMap<String, Pair<Double, Double>>? = null
        for (id in neededIds) {
            val base = config.baseRegion(id)
            val existing = config.spotCoords[base.id]
            val def = config.builtInDefault(base.id)
            val isStaticBuiltIn = existing == null || (def != null && existing.first == def.lat && existing.second == def.lon)
            if (isStaticBuiltIn) {
                if (nextSpots == null) nextSpots = config.spotCoords.toMutableMap()
                nextSpots[base.id] = rollSpot(
                    basePreset = base,
                    previous = existing,
                    useSafeZone = !base.custom && !config.hasCustomCoordOverride(base.id),
                )
            }
        }
        return if (nextSpots != null) config.copy(spotCoords = nextSpots) else config
    }
}

object BuiltInDevices {
    // Google Pixel
    val PIXEL_7 = BuildFingerprint("pixel7", "Google Pixel 7", "google", "Google", "Pixel 7", "panther", "panther")
    val PIXEL_7_PRO = BuildFingerprint("pixel7pro", "Google Pixel 7 Pro", "google", "Google", "Pixel 7 Pro", "cheetah", "cheetah")
    val PIXEL_8 = BuildFingerprint("pixel8", "Google Pixel 8", "google", "Google", "Pixel 8", "shiba", "shiba")
    val PIXEL_8A = BuildFingerprint("pixel8a", "Google Pixel 8a", "google", "Google", "Pixel 8a", "akita", "akita")
    val PIXEL_8_PRO = BuildFingerprint("pixel8pro", "Google Pixel 8 Pro", "google", "Google", "Pixel 8 Pro", "husky", "husky")
    val PIXEL_9 = BuildFingerprint("pixel9", "Google Pixel 9", "google", "Google", "Pixel 9", "tokay", "tokay")
    val PIXEL_9A = BuildFingerprint("pixel9a", "Google Pixel 9a", "google", "Google", "Pixel 9a", "tegu", "tegu")
    val PIXEL_9_PRO = BuildFingerprint("pixel9pro", "Google Pixel 9 Pro", "google", "Google", "Pixel 9 Pro", "caiman", "caiman")
    val PIXEL_9_PRO_XL = BuildFingerprint("pixel9proxl", "Google Pixel 9 Pro XL", "google", "Google", "Pixel 9 Pro XL", "komodo", "komodo")
    val PIXEL_9_PRO_FOLD = BuildFingerprint("pixel9fold", "Google Pixel 9 Pro Fold", "google", "Google", "Pixel 9 Pro Fold", "comet", "comet")
    val PIXEL_10 = BuildFingerprint("pixel10", "Google Pixel 10", "google", "Google", "Pixel 10", "frankel", "frankel")
    val PIXEL_10_PRO = BuildFingerprint("pixel10pro", "Google Pixel 10 Pro", "google", "Google", "Pixel 10 Pro", "blazer", "blazer")
    val PIXEL_10_PRO_XL = BuildFingerprint("pixel10proxl", "Google Pixel 10 Pro XL", "google", "Google", "Pixel 10 Pro XL", "mustang", "mustang")
    val PIXEL_11 = BuildFingerprint("pixel11", "Google Pixel 11", "google", "Google", "Pixel 11", "cubs", "cubs")
    val PIXEL_11_PRO = BuildFingerprint("pixel11pro", "Google Pixel 11 Pro", "google", "Google", "Pixel 11 Pro", "grizzly", "grizzly")
    val PIXEL_11_PRO_XL = BuildFingerprint("pixel11proxl", "Google Pixel 11 Pro XL", "google", "Google", "Pixel 11 Pro XL", "kodiak", "kodiak")
    val PIXEL_11_PRO_FOLD = BuildFingerprint("pixel11fold", "Google Pixel 11 Pro Fold", "google", "Google", "Pixel 11 Pro Fold", "yogi", "yogi")

    // Samsung Galaxy
    val GALAXY_S23 = BuildFingerprint("s23", "Samsung Galaxy S23", "samsung", "samsung", "SM-S911B", "dm1q", "dm1qxx")
    val GALAXY_S23_ULTRA = BuildFingerprint("s23u", "Samsung Galaxy S23 Ultra", "samsung", "samsung", "SM-S918B", "dm3q", "dm3qxx")
    val GALAXY_S24 = BuildFingerprint("s24", "Samsung Galaxy S24", "samsung", "samsung", "SM-S921B", "e1q", "e1qxx")
    val GALAXY_S24_PLUS = BuildFingerprint("s24p", "Samsung Galaxy S24+", "samsung", "samsung", "SM-S926B", "e2q", "e2qxx")
    val GALAXY_S24_ULTRA = BuildFingerprint("s24u", "Samsung Galaxy S24 Ultra", "samsung", "samsung", "SM-S928B", "e3q", "e3qxx")
    val GALAXY_S25 = BuildFingerprint("s25", "Samsung Galaxy S25", "samsung", "samsung", "SM-S931B", "pa1q", "pa1qxx")
    val GALAXY_S25_PLUS = BuildFingerprint("s25p", "Samsung Galaxy S25+", "samsung", "samsung", "SM-S936B", "pa2q", "pa2qxx")
    val GALAXY_S25_ULTRA = BuildFingerprint("s25u", "Samsung Galaxy S25 Ultra", "samsung", "samsung", "SM-S938B", "pa3q", "pa3qxx")
    val GALAXY_S26 = BuildFingerprint("s26", "Samsung Galaxy S26", "samsung", "samsung", "SM-S942B", "m1q", "m1qxx")
    val GALAXY_S26_PLUS = BuildFingerprint("s26p", "Samsung Galaxy S26+", "samsung", "samsung", "SM-S947B", "m2q", "m2qxx")
    val GALAXY_S26_ULTRA = BuildFingerprint("s26u", "Samsung Galaxy S26 Ultra", "samsung", "samsung", "SM-S948B", "m3q", "m3qxx")
    val GALAXY_Z_FOLD7 = BuildFingerprint("zfold7", "Samsung Galaxy Z Fold7", "samsung", "samsung", "SM-F966B", "q7q", "q7qxx")
    val GALAXY_Z_FLIP7 = BuildFingerprint("zflip7", "Samsung Galaxy Z Flip7", "samsung", "samsung", "SM-F766B", "b7q", "b7qxx")
    val GALAXY_Z_FOLD6 = BuildFingerprint("zfold6", "Samsung Galaxy Z Fold6", "samsung", "samsung", "SM-F956B", "q6q", "q6qxx")
    val GALAXY_Z_FLIP6 = BuildFingerprint("zflip6", "Samsung Galaxy Z Flip6", "samsung", "samsung", "SM-F741B", "b6q", "b6qxx")
    val GALAXY_A55 = BuildFingerprint("a55", "Samsung Galaxy A55 5G", "samsung", "samsung", "SM-A556B", "a55x", "a55xnsxx")
    val GALAXY_A56 = BuildFingerprint("a56", "Samsung Galaxy A56 5G", "samsung", "samsung", "SM-A566B", "a56x", "a56xnsxx")

    // OnePlus (Global / EEA)
    val ONEPLUS_12 = BuildFingerprint("op12", "OnePlus 12 (Global)", "OnePlus", "OnePlus", "CPH2581", "OP594DL1", "CPH2581EEA")
    val ONEPLUS_13 = BuildFingerprint("op13", "OnePlus 13 (Global)", "OnePlus", "OnePlus", "CPH2653", "OP5CF9L1", "CPH2653EEA")
    val ONEPLUS_13R = BuildFingerprint("op13r", "OnePlus 13R (Global)", "OnePlus", "OnePlus", "CPH2645", "OP5D2BL1", "CPH2645EEA")
    val ONEPLUS_15 = BuildFingerprint("op15", "OnePlus 15 (Global)", "OnePlus", "OnePlus", "CPH2747", "OP60A1L1", "CPH2747EEA")
    val ONEPLUS_15_CN = BuildFingerprint("op15cn", "OnePlus 15 (CN)", "OnePlus", "OnePlus", "PLK110", "OP60FFL1", "PLK110")
    val ONEPLUS_16_CN = BuildFingerprint("op16cn", "OnePlus 16 (CN)", "OnePlus", "OnePlus", "PMA210", "OP61A1L1", "PMA210")
    val ONEPLUS_OPEN = BuildFingerprint("opopen", "OnePlus Open (Global)", "OnePlus", "OnePlus", "CPH2551", "OP5961L1", "CPH2551EEA")

    // Nothing, Sony, Motorola, ASUS, Xiaomi Global, Sharp, Fairphone
    val NOTHING_PHONE_2 = BuildFingerprint("np2", "Nothing Phone (2)", "Nothing", "Nothing", "A065", "Pong", "PongEEA")
    val NOTHING_PHONE_2A = BuildFingerprint("np2a", "Nothing Phone (2a)", "Nothing", "Nothing", "A142", "Pacman", "PacmanEEA")
    val NOTHING_PHONE_3 = BuildFingerprint("np3", "Nothing Phone (3)", "Nothing", "Nothing", "A024", "Metroid", "MetroidEEA")
    val XPERIA_1_VI = BuildFingerprint("xperia1vi", "Sony Xperia 1 VI (Global)", "Sony", "Sony", "XQ-EC54", "pdx245", "XQ-EC54_EEA")
    val XPERIA_1_VII = BuildFingerprint("xperia1vii", "Sony Xperia 1 VII (Global)", "Sony", "Sony", "XQ-FS54", "pdx256", "XQ-FS54_EEA")
    val XPERIA_5_V = BuildFingerprint("xperia5v", "Sony Xperia 5 V (Global)", "Sony", "Sony", "XQ-DE54", "pdx237", "XQ-DE54_EEA")
    val MOTO_EDGE_50_PRO = BuildFingerprint("edge50pro", "Motorola Edge 50 Pro", "motorola", "motorola", "XT2403-2", "eqe", "eqe_g")
    val MOTO_RAZR_50_ULTRA = BuildFingerprint("razr50u", "Motorola Razr 50 Ultra", "motorola", "motorola", "XT2451-1", "arcfox", "arcfox_g")
    val ASUS_ZENFONE_11U = BuildFingerprint("zf11u", "ASUS Zenfone 11 Ultra", "asus", "asus", "ASUS_AI2401_H", "ASUS_AI2401_H", "WW_AI2401")
    val ASUS_ROG_9 = BuildFingerprint("rog9", "ASUS ROG Phone 9 (Global)", "asus", "asus", "ASUS_AI2501", "ASUS_AI2501", "WW_AI2501")
    val XIAOMI_15_GLOBAL = BuildFingerprint("mi15g", "Xiaomi 15 (Global)", "Xiaomi", "Xiaomi", "24129PN74G", "dada", "dada_global")
    val XIAOMI_14T_PRO = BuildFingerprint("mi14tp", "Xiaomi 14T Pro (Global)", "Xiaomi", "Xiaomi", "2407FPN8EG", "rothko", "rothko_global")
    val XIAOMI_18_PRO_CN = BuildFingerprint("mi18pcn", "Xiaomi 18 Pro (CN)", "Xiaomi", "Xiaomi", "2609BPN61C", "hongkong", "hongkong")
    val XIAOMI_17_ULTRA_CN = BuildFingerprint("mi17ucn", "Xiaomi 17 Ultra (CN)", "Xiaomi", "Xiaomi", "2512BPNDAC", "nezha", "nezha")
    val VIVO_X300_ULTRA_CN = BuildFingerprint("vivox300u", "vivo X300 Ultra (CN)", "vivo", "vivo", "V2547A", "PD2547", "PD2547")
    val VIVO_X300_PRO_CN = BuildFingerprint("vivox300p", "vivo X300 Pro (CN)", "vivo", "vivo", "V2536A", "PD2536", "PD2536")
    val OPPO_FIND_X9_ULTRA_CN = BuildFingerprint("oppox9u", "OPPO Find X9 Ultra (CN)", "OPPO", "OPPO", "PMA110", "lighthouse", "PMA110")
    val OPPO_FIND_X9_PRO_CN = BuildFingerprint("oppox9p", "OPPO Find X9 Pro (CN)", "OPPO", "OPPO", "PKZ110", "OP5F11L1", "PKZ110")
    val SHARP_AQUOS_R9 = BuildFingerprint("aquosr9", "SHARP AQUOS R9 (JP)", "SHARP", "SHARP", "SH-51E", "Leitz3", "SH-51E")
    val FAIRPHONE_5 = BuildFingerprint("fp5", "Fairphone 5 (EU)", "Fairphone", "Fairphone", "FP5", "FP5", "FP5")

    val DEVICES: List<BuildFingerprint> = listOf(
        // Google Pixel (2026 -> 2022)
        PIXEL_11_PRO_XL, PIXEL_11_PRO, PIXEL_11, PIXEL_11_PRO_FOLD,
        PIXEL_10_PRO_XL, PIXEL_10_PRO, PIXEL_10,
        PIXEL_9_PRO_XL, PIXEL_9_PRO, PIXEL_9, PIXEL_9A, PIXEL_9_PRO_FOLD,
        PIXEL_8_PRO, PIXEL_8, PIXEL_8A,
        PIXEL_7_PRO, PIXEL_7,
        // Samsung Galaxy (2026 -> 2023)
        GALAXY_S26_ULTRA, GALAXY_S26_PLUS, GALAXY_S26,
        GALAXY_Z_FOLD7, GALAXY_Z_FLIP7,
        GALAXY_S25_ULTRA, GALAXY_S25_PLUS, GALAXY_S25,
        GALAXY_S24_ULTRA, GALAXY_S24_PLUS, GALAXY_S24,
        GALAXY_Z_FOLD6, GALAXY_Z_FLIP6,
        GALAXY_A56, GALAXY_A55,
        GALAXY_S23_ULTRA, GALAXY_S23,
        // OnePlus
        ONEPLUS_16_CN, ONEPLUS_15_CN, ONEPLUS_15,
        ONEPLUS_13, ONEPLUS_13R, ONEPLUS_12, ONEPLUS_OPEN,
        // Xiaomi
        XIAOMI_18_PRO_CN, XIAOMI_17_ULTRA_CN, XIAOMI_15_GLOBAL, XIAOMI_14T_PRO,
        // vivo & OPPO (CN Flagships)
        VIVO_X300_ULTRA_CN, VIVO_X300_PRO_CN,
        OPPO_FIND_X9_ULTRA_CN, OPPO_FIND_X9_PRO_CN,
        // Nothing, Sony, Motorola, ASUS, Sharp, Fairphone
        NOTHING_PHONE_3, NOTHING_PHONE_2, NOTHING_PHONE_2A,
        XPERIA_1_VII, XPERIA_1_VI, XPERIA_5_V,
        MOTO_RAZR_50_ULTRA, MOTO_EDGE_50_PRO,
        ASUS_ZENFONE_11U, ASUS_ROG_9,
        SHARP_AQUOS_R9, FAIRPHONE_5,
    )

    fun forIso(iso: String): BuildFingerprint = when (iso.lowercase(Locale.ROOT)) {
        "us" -> PIXEL_9_PRO
        "ca", "mx" -> PIXEL_9
        "jp" -> PIXEL_8A
        "kr" -> GALAXY_S25
        "sg", "tw", "my", "th" -> PIXEL_9
        "gb", "ie" -> GALAXY_S24
        "de", "fr", "nl", "be", "lu", "ch", "at", "dk", "se", "fi", "no", "is", "es", "pt", "it", "pl", "cz", "ee" -> GALAXY_S24_ULTRA
        "au", "nz" -> PIXEL_8_PRO
        "br", "cl", "ae", "il" -> GALAXY_S24
        "cn", "hk", "mo" -> ONEPLUS_13
        else -> PIXEL_9_PRO
    }
}
