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

import io.github.shintokosei.opusetta.SCNC_BYTECODE_NOTICE
import io.github.shintokosei.opusetta.ScncLicenseGuard
import io.github.shintokosei.opusetta.model.AppOverride
import io.github.shintokosei.opusetta.model.BuildFingerprint
import io.github.shintokosei.opusetta.model.HookFeatures
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PreLaunchGuardConfig
import io.github.shintokosei.opusetta.model.PredictiveBackStyle
import io.github.shintokosei.opusetta.model.RegionPreset
import io.github.shintokosei.opusetta.model.RegionValidator
import io.github.shintokosei.opusetta.model.ThemeMode
import io.github.shintokosei.opusetta.model.UiEngine
import io.github.shintokosei.opusetta.model.UiLanguage
import org.json.JSONArray
import org.json.JSONObject

@ScncLicenseGuard(SCNC_BYTECODE_NOTICE)
object ConfigCodec {
    fun encode(config: ModuleConfig, pretty: Boolean = false): String {
        val root = JSONObject().apply {
            put("schemaVersion", config.schemaVersion)
            put("masterEnabled", config.masterEnabled)
            put("activeRegionId", config.activeRegionId)
            put("ipAutoLink", config.ipAutoLink)
            put("activeDeviceId", config.activeDeviceId)
            put("customAndroidIdSeed", config.customAndroidIdSeed)
            put("wifiSeed", config.wifiSeed)
            put("features", encodeFeatures(config.features))
            put("guard", encodeGuard(config.guard))
            put("customRegions", JSONArray().apply {
                config.customRegions.forEach { put(encodeRegion(it)) }
            })
            put("regionOverrides", JSONObject().apply {
                config.regionOverrides.forEach { (id, preset) -> put(id, encodeRegion(preset)) }
            })
            if (config.spotCoords.isNotEmpty()) {
                put("spotCoords", JSONObject().apply {
                    config.spotCoords.forEach { (id, coord) ->
                        put(id, JSONArray().apply {
                            put(coord.first)
                            put(coord.second)
                        })
                    }
                })
            }
            put("pinnedRegionIds", JSONArray().apply {
                config.pinnedRegionIds.forEach { put(it) }
            })
            put("customDevices", JSONArray().apply {
                config.customDevices.forEach { put(encodeDevice(it)) }
            })
            put("appOverrides", JSONObject().apply {
                config.appOverrides.forEach { (pkg, ov) -> put(pkg, encodeOverride(ov)) }
            })
            put("uiEngine", config.uiEngine.name)
            put("liquidGlassEnabled", config.liquidGlassEnabled)
            put("glassBlurEnabled", config.glassBlurEnabled)
            put("showNavBadge", config.showNavBadge)
            put("monetEnabled", config.monetEnabled)
            put("seedColorIndex", config.seedColorIndex)
            put("paletteStyleIndex", config.paletteStyleIndex)
            put("colorSpecIndex", config.colorSpecIndex)
            put("predictiveBackStyle", config.predictiveBackStyle.name)
            put("enableFileLogging", config.enableFileLogging)
            put("usageDiagnosticsEnabled", config.usageDiagnosticsEnabled)
            put("autoCheckUpdates", config.autoCheckUpdates)
            put("preferredUpdateMirrorId", config.preferredUpdateMirrorId)
            put("themeMode", config.themeMode.name)
            put("language", config.language.name)
            put("languageTag", config.languageTag)
        }
        return if (pretty) root.toString(2) else root.toString()
    }

    data class DecodeOutcome(
        val config: ModuleConfig?,
        val errors: List<String>,
    )

    fun validateRegion(preset: RegionPreset, isEn: Boolean = false): String? =
        RegionValidator.validate(preset, isEn = isEn)

    fun decode(raw: String?): ModuleConfig? = decodeDetailed(raw, isEn = true).config

    fun decodeDetailed(raw: String?, isEn: Boolean = false): DecodeOutcome {
        if (raw.isNullOrBlank()) {
            return DecodeOutcome(
                config = null,
                errors = listOf(if (isEn) "Empty configuration JSON" else "配置 JSON 为空"),
            )
        }
        val errors = mutableListOf<String>()
        val cfg = runCatching {
            val root = JSONObject(raw.trim())
            val schema = root.optInt("schemaVersion", -1)
            if (schema !in 1..10) {
                errors += if (isEn) "Unsupported schemaVersion: $schema" else "不支持的配置版本 schemaVersion: $schema"
                return@runCatching null
            }

            val customRegions = mutableListOf<RegionPreset>()
            root.optJSONArray("customRegions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i)
                    if (obj == null) {
                        errors += "customRegions[$i]: ${if (isEn) "not a JSON object" else "格式错误"}"
                        continue
                    }
                    val (preset, err) = decodeRegionWithError(obj, custom = true, isEn = isEn)
                    if (preset != null) {
                        customRegions.add(preset)
                    } else if (err != null) {
                        val rid = obj.optString("id", "").trim().ifBlank { "#$i" }
                        errors += "customRegions[$rid]: $err"
                    }
                }
            }

            val regionOverrides = linkedMapOf<String, RegionPreset>()
            root.optJSONObject("regionOverrides")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val rObj = obj.optJSONObject(id)
                    if (rObj == null) {
                        errors += "regionOverrides[$id]: ${if (isEn) "not a JSON object" else "格式错误"}"
                        continue
                    }
                    val (preset, err) = decodeRegionWithError(rObj, custom = false, isEn = isEn, forcedId = id)
                    if (preset != null) {
                        regionOverrides[id] = preset.copy(id = id, custom = false)
                    } else if (err != null) {
                        errors += "regionOverrides[$id]: $err"
                    }
                }
            }

            val spotCoords = linkedMapOf<String, Pair<Double, Double>>()
            root.optJSONObject("spotCoords")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val id = keys.next().trim()
                    val arr = obj.optJSONArray(id)
                    if (id.isNotEmpty() && arr != null && arr.length() >= 2) {
                        val lat = arr.optDouble(0, Double.NaN)
                        val lon = arr.optDouble(1, Double.NaN)
                        if (!lat.isNaN() && !lon.isNaN() && lat in -90.0..90.0 && lon in -180.0..180.0) {
                            spotCoords[id] = lat to lon
                        }
                    }
                }
            }

            val pinnedRegionIds = mutableListOf<String>()
            root.optJSONArray("pinnedRegionIds")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "").trim()
                    if (id.isNotEmpty() && id !in pinnedRegionIds) pinnedRegionIds.add(id)
                }
            }

            val customDevices = mutableListOf<BuildFingerprint>()
            root.optJSONArray("customDevices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { decodeDevice(it)?.let(customDevices::add) }
                }
            }

            val overrides = linkedMapOf<String, AppOverride>()
            root.optJSONObject("appOverrides")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    obj.optJSONObject(pkg)?.let { ovObj ->
                        decodeOverride(pkg, ovObj)?.let { overrides[pkg] = it }
                    }
                }
            }

            val parsedUiEngine = when (root.optString("uiEngine", "OPUIX").trim().uppercase()) {
                "MIUIX" -> UiEngine.MIUIX
                "OPUIX", "M3E", "MATERIAL3" -> UiEngine.OPUIX
                else -> UiEngine.OPUIX
            }
            ModuleConfig(
                schemaVersion = ModuleConfig.CURRENT_SCHEMA_VERSION,
                masterEnabled = root.optBoolean("masterEnabled", true),
                activeRegionId = root.optString("activeRegionId", ModuleConfig().activeRegionId)
                    .ifBlank { ModuleConfig().activeRegionId },
                ipAutoLink = root.optBoolean("ipAutoLink", false),
                activeDeviceId = root.optString("activeDeviceId", ""),
                customAndroidIdSeed = root.optString("customAndroidIdSeed", ""),
                wifiSeed = root.optString("wifiSeed", ""),
                features = root.optJSONObject("features")?.let(::decodeFeatures) ?: HookFeatures(),
                guard = root.optJSONObject("guard")?.let(::decodeGuard) ?: PreLaunchGuardConfig(),
                customRegions = customRegions,
                regionOverrides = regionOverrides,
                spotCoords = spotCoords,
                pinnedRegionIds = pinnedRegionIds,
                customDevices = customDevices,
                appOverrides = overrides,
                uiEngine = parsedUiEngine,
                liquidGlassEnabled = root.optBoolean("liquidGlassEnabled", true),
                glassBlurEnabled = root.optBoolean("glassBlurEnabled", true),
                showNavBadge = root.optBoolean("showNavBadge", true),
                monetEnabled = if (root.has("monetEnabled")) {
                    root.optBoolean("monetEnabled", false)
                } else {
                    parsedUiEngine != UiEngine.OPUIX
                },
                seedColorIndex = root.optInt("seedColorIndex", 0).coerceIn(0, 6),
                paletteStyleIndex = root.optInt("paletteStyleIndex", 0).coerceIn(0, 9),
                colorSpecIndex = root.optInt("colorSpecIndex", 1).coerceIn(0, 1),
                predictiveBackStyle = runCatching {
                    PredictiveBackStyle.valueOf(root.optString("predictiveBackStyle", "AOSP"))
                }.getOrDefault(PredictiveBackStyle.AOSP),
                enableFileLogging = root.optBoolean("enableFileLogging", false),
                usageDiagnosticsEnabled = root.optBoolean("usageDiagnosticsEnabled", true),
                autoCheckUpdates = root.optBoolean("autoCheckUpdates", true),
                preferredUpdateMirrorId = root.optString("preferredUpdateMirrorId", "auto")
                    .ifBlank { "auto" },
                themeMode = runCatching { ThemeMode.valueOf(root.optString("themeMode", "SYSTEM")) }
                    .getOrDefault(ThemeMode.SYSTEM),
                language = runCatching { UiLanguage.valueOf(root.optString("language", "ZH")) }
                    .getOrDefault(UiLanguage.ZH),
                languageTag = root.optString("languageTag", "").trim(),
            )
        }.onFailure { t ->
            errors += t.message ?: (if (isEn) "Invalid JSON syntax" else "JSON 语法无效")
        }.getOrNull()
        return DecodeOutcome(config = cfg, errors = errors)
    }

    private fun encodeFeatures(f: HookFeatures): JSONObject = JSONObject().apply {
        put("telephony", f.telephony)
        put("timezone", f.timezone)
        put("locale", f.locale)
        put("localeTimezone", f.timezone && f.locale)
        put("location", f.location)
        put("gpsDrift", f.gpsDrift)
        put("gpsDriftSeconds", f.gpsDriftSeconds.coerceIn(1, 30))
        put("gpsDriftMeters", f.gpsDriftMeters.coerceIn(1, 50))
        put("deviceBuild", f.deviceBuild)
        put("androidId", f.androidId)
        put("wifiSanitize", f.wifiSanitize)
        put("fakeNearbyWifi", f.fakeNearbyWifi)
        put("nearbyWifiCount", f.nearbyWifiCount.coerceIn(3, 12))
        put("unmeteredNetwork", f.unmeteredNetwork)
    }

    private fun decodeFeatures(o: JSONObject): HookFeatures {
        val legacyCombined = o.optBoolean("localeTimezone", true)
        return HookFeatures(
            telephony = o.optBoolean("telephony", true),
            timezone = if (o.has("timezone")) o.optBoolean("timezone", true) else legacyCombined,
            locale = if (o.has("locale")) o.optBoolean("locale", true) else legacyCombined,
            location = o.optBoolean("location", true),
            gpsDrift = o.optBoolean("gpsDrift", true),
            gpsDriftSeconds = o.optInt("gpsDriftSeconds", 3).coerceIn(1, 30),
            gpsDriftMeters = o.optInt("gpsDriftMeters", 5).coerceIn(1, 50),
            deviceBuild = o.optBoolean("deviceBuild", true),
            androidId = o.optBoolean("androidId", true),
            wifiSanitize = o.optBoolean("wifiSanitize", true),
            fakeNearbyWifi = o.optBoolean("fakeNearbyWifi", false),
            nearbyWifiCount = o.optInt("nearbyWifiCount", 6).coerceIn(3, 12),
            unmeteredNetwork = o.optBoolean("unmeteredNetwork", true),
        )
    }

    private fun encodeGuard(g: PreLaunchGuardConfig): JSONObject = JSONObject().apply {
        put("enabled", g.enabled)
        put("checkSystemSignals", g.checkSystemSignals)
        put("strictRawSystem", g.strictRawSystem)
        put("checkExitIp", g.checkExitIp)
        put("blockRiskyIp", g.blockRiskyIp)
        put("blockMismatchIp", g.blockMismatchIp)
        put("blockNonTunHttpProxy", g.blockNonTunHttpProxy)
        put("blockedCountries", JSONArray().apply {
            g.blockedCountries.forEach { put(it.trim().uppercase()) }
        })
    }

    private fun decodeGuard(o: JSONObject): PreLaunchGuardConfig {
        val countries = mutableListOf<String>()
        val arr = o.optJSONArray("blockedCountries")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val cc = arr.optString(i, "").trim().uppercase()
                if (cc.length == 2 && cc !in countries) countries.add(cc)
            }
        }
        return PreLaunchGuardConfig(
            enabled = o.optBoolean("enabled", true),
            checkSystemSignals = o.optBoolean("checkSystemSignals", true),
            strictRawSystem = o.optBoolean("strictRawSystem", false),
            checkExitIp = o.optBoolean("checkExitIp", true),
            blockRiskyIp = o.optBoolean("blockRiskyIp", false),
            blockMismatchIp = o.optBoolean("blockMismatchIp", true),
            blockNonTunHttpProxy = o.optBoolean("blockNonTunHttpProxy", true),
            blockedCountries = if (arr != null) countries else PreLaunchGuardConfig.DEFAULT_BLOCKED_COUNTRIES,
        )
    }

    private fun encodeRegion(r: RegionPreset): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("labelZh", r.labelZh)
        put("labelEn", r.labelEn)
        put("iso", r.iso)
        put("locale", r.locale)
        put("timezone", r.timezone)
        put("carrier", r.carrier)
        put("mccMnc", r.mccMnc)
        put("city", r.city)
        put("lat", r.lat)
        put("lon", r.lon)
    }

    internal fun decodeRegion(o: JSONObject, custom: Boolean = true): RegionPreset? =
        decodeRegionWithError(o, custom = custom, isEn = true).first

    private fun decodeRegionWithError(
        o: JSONObject,
        custom: Boolean = true,
        isEn: Boolean = true,
        forcedId: String? = null,
    ): Pair<RegionPreset?, String?> {
        val id = (forcedId ?: o.optString("id", "")).trim()
        val iso = o.optString("iso", "").trim().lowercase()
        val locale = o.optString("locale", "").trim()
        val timezone = o.optString("timezone", "").trim()
        val mccMnc = o.optString("mccMnc", "").trim()
        val lat = o.optDouble("lat", Double.NaN)
        val lon = o.optDouble("lon", Double.NaN)
        val err = RegionValidator.validate(
            id = id,
            iso = iso,
            locale = locale,
            timezone = timezone,
            mccMnc = mccMnc,
            lat = lat,
            lon = lon,
            isEn = isEn,
        )
        if (err != null) return null to err
        val preset = RegionPreset(
            id = id,
            labelZh = o.optString("labelZh", id),
            labelEn = o.optString("labelEn", o.optString("labelZh", id)),
            iso = iso,
            locale = locale,
            timezone = timezone,
            carrier = o.optString("carrier", "").trim(),
            mccMnc = mccMnc,
            city = o.optString("city", "").trim(),
            lat = lat,
            lon = lon,
            custom = custom,
        )
        return preset to null
    }

    private fun encodeDevice(d: BuildFingerprint): JSONObject = JSONObject().apply {
        put("id", d.id)
        put("displayName", d.displayName)
        put("brand", d.brand)
        put("manufacturer", d.manufacturer)
        put("model", d.model)
        put("device", d.device)
        put("product", d.product)
        if (d.androidRelease.isNotBlank()) put("androidRelease", d.androidRelease)
        if (d.securityPatch.isNotBlank()) put("securityPatch", d.securityPatch)
        if (d.baseband.isNotBlank()) put("baseband", d.baseband)
        if (d.bootloader.isNotBlank()) put("bootloader", d.bootloader)
        if (d.tac.isNotBlank()) put("tac", d.tac)
        if (d.fingerprint.isNotBlank()) put("fingerprint", d.fingerprint)
    }

    private fun decodeDevice(o: JSONObject): BuildFingerprint? {
        val id = o.optString("id", "").trim()
        val model = o.optString("model", "").trim()
        if (id.isEmpty() || model.isEmpty()) return null
        val brand = o.optString("brand", "google").ifBlank { "google" }
        return BuildFingerprint(
            id = id,
            displayName = o.optString("displayName", "$brand $model").ifBlank { "$brand $model" },
            brand = brand,
            manufacturer = o.optString("manufacturer", brand).ifBlank { brand },
            model = model,
            device = o.optString("device", "generic").ifBlank { "generic" },
            product = o.optString("product", "generic").ifBlank { "generic" },
            custom = true,
            androidRelease = o.optString("androidRelease", "").trim(),
            securityPatch = o.optString("securityPatch", "").trim(),
            baseband = o.optString("baseband", "").trim(),
            bootloader = o.optString("bootloader", "").trim(),
            tac = o.optString("tac", "").trim(),
            fingerprint = o.optString("fingerprint", "").trim(),
        )
    }

    private fun encodeOverride(ov: AppOverride): JSONObject = JSONObject().apply {
        put("enabled", ov.enabled)
        put("inheritGlobal", ov.inheritGlobal)
        if (ov.regionId != null) put("regionId", ov.regionId)
        if (ov.deviceId != null) put("deviceId", ov.deviceId)
        if (ov.customAndroidIdSeed != null) put("customAndroidIdSeed", ov.customAndroidIdSeed)
        if (ov.features != null) put("features", encodeFeatures(ov.features))
        if (ov.guard != null) put("guard", encodeGuard(ov.guard))
    }

    private fun decodeOverride(pkg: String, o: JSONObject): AppOverride? {
        if (pkg.isBlank()) return null
        return AppOverride(
            packageName = pkg,
            enabled = o.optBoolean("enabled", true),
            inheritGlobal = o.optBoolean("inheritGlobal", true),
            regionId = if (o.has("regionId") && !o.isNull("regionId")) o.optString("regionId") else null,
            deviceId = if (o.has("deviceId") && !o.isNull("deviceId")) o.optString("deviceId") else null,
            customAndroidIdSeed = if (o.has("customAndroidIdSeed") && !o.isNull("customAndroidIdSeed")) {
                o.optString("customAndroidIdSeed")
            } else {
                null
            },
            features = o.optJSONObject("features")?.let(::decodeFeatures),
            guard = o.optJSONObject("guard")?.let(::decodeGuard),
        )
    }
}
