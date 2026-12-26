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

package io.github.shintokosei.opusetta.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import io.github.libxposed.service.HotReloadResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.shintokosei.opusetta.BuildConfig
import io.github.shintokosei.opusetta.data.AppLogger
import io.github.shintokosei.opusetta.data.ConfigRepository
import io.github.shintokosei.opusetta.data.HookState
import io.github.shintokosei.opusetta.data.HookStatus
import io.github.shintokosei.opusetta.data.InstalledAppItem
import io.github.shintokosei.opusetta.data.InstalledAppsLoader
import io.github.shintokosei.opusetta.data.IpAudit
import io.github.shintokosei.opusetta.data.IpAuditReport
import io.github.shintokosei.opusetta.data.IpGeo
import io.github.shintokosei.opusetta.data.MapCoords
import io.github.shintokosei.opusetta.data.MapPingState
import io.github.shintokosei.opusetta.data.MapProvider
import io.github.shintokosei.opusetta.data.MapTileLoader
import io.github.shintokosei.opusetta.data.MirrorPingState
import io.github.shintokosei.opusetta.data.RunningTargetInfo
import io.github.shintokosei.opusetta.data.UpdateCheckResult
import io.github.shintokosei.opusetta.data.UpdateChecker
import io.github.shintokosei.opusetta.data.UpdateDownloadState
import io.github.shintokosei.opusetta.data.UpdateMirror
import io.github.shintokosei.opusetta.model.AppOverride
import io.github.shintokosei.opusetta.model.BuildFingerprint
import io.github.shintokosei.opusetta.model.HookFeatures
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PreLaunchGuardConfig
import io.github.shintokosei.opusetta.model.PredictiveBackStyle
import io.github.shintokosei.opusetta.model.RegionPreset
import io.github.shintokosei.opusetta.model.ThemeMode
import io.github.shintokosei.opusetta.model.UiEngine
import io.github.shintokosei.opusetta.model.UiLanguage

enum class SettingsPage { MAIN, GUARD, HOOKS, IDENTITY, THEME, ABOUT }

@Stable
class AppController(
    private val context: Context,
    private val scope: CoroutineScope,
    val onToast: (String) -> Unit,
) {
    var ipResult by mutableStateOf(IpGeo.last)
        private set
    var ipBusy by mutableStateOf(false)
        private set
    var ipError by mutableStateOf<String?>(null)
        private set

    var ipAuditReport by mutableStateOf<IpAuditReport?>(null)
        private set
    var ipAuditBusy by mutableStateOf(false)
        private set

    var installedApps by mutableStateOf<List<InstalledAppItem>>(emptyList())
        private set
    var appsLoading by mutableStateOf(false)
        private set

    var updateChecking by mutableStateOf(false)
        private set
    var updateResult by mutableStateOf<UpdateCheckResult?>(null)
        private set
    var updateMirrorPings by mutableStateOf<Map<UpdateMirror, MirrorPingState>>(emptyMap())
        private set
    var updateMirrorPinging by mutableStateOf(false)
        private set
    private var updateMirrorGen = 0
    var updateDownloadState by mutableStateOf<UpdateDownloadState>(UpdateDownloadState.Idle)
        private set
    var forceUpdateRequired by mutableStateOf(false)
        private set

    // Active modal states
    var showRegionPickerSheet by mutableStateOf(false)
    var showIpAuditSheet by mutableStateOf(false)
    var editingRegion by mutableStateOf<RegionPreset?>(null)
    var showRegionDialog by mutableStateOf(false)

    var editingDevice by mutableStateOf<BuildFingerprint?>(null)
    var showDeviceDialog by mutableStateOf(false)

    var showSeedDialog by mutableStateOf(false)
    var showWifiPreviewDialog by mutableStateOf(false)
    var showGuardCountriesDialog by mutableStateOf(false)
    var showResetConfirm by mutableStateOf(false)
    var showDisableMasterConfirm by mutableStateOf(false)
    var showLicensesDialog by mutableStateOf(false)
    var showUpdateSheet by mutableStateOf(false)
    var showCompactUpdatePrompt by mutableStateOf(false)
    var waitingInstallPermission by mutableStateOf(false)
    var dismissedAutoUpdateTag by mutableStateOf<String?>(null)
    private var lastAutoUpdateCheckAtMs: Long = 0L
    var showLocationSearch by mutableStateOf(false)
    var showScopeSearch by mutableStateOf(false)
    var pendingMapPick by mutableStateOf<Triple<Double, Double, String>?>(null)
    var requestedTabIndex by mutableStateOf<Int?>(null)
    var mapProvider by mutableStateOf(MapProvider.AMAP)
    var mapAutoPreferred by mutableStateOf(true)
    var mapPings by mutableStateOf<Map<MapProvider, MapPingState>>(emptyMap())
        private set
    var mapPinging by mutableStateOf(false)
        private set
    private var mapPingGeneration = 0
    var targetsShowSystem by mutableStateOf(false)
    private var autoScopeRequested = false
    var launcherIconHidden by mutableStateOf(isLauncherAliasDisabled(context))
        private set

    private fun strings(cfg: ModuleConfig = ConfigRepository.config.value): Strings =
        Strings.of(context, cfg)

    private fun isLauncherAliasDisabled(ctx: Context): Boolean = runCatching {
        val cn = ComponentName(ctx, "io.github.shintokosei.opusetta.MainActivityLauncher")
        ctx.packageManager.getComponentEnabledSetting(cn) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }.getOrDefault(false)

    fun toggleLauncherIconHidden(hide: Boolean) {
        val s = strings()
        val ok = runCatching {
            val cn = ComponentName(context, "io.github.shintokosei.opusetta.MainActivityLauncher")
            val newState = if (hide) {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }
            context.packageManager.setComponentEnabledSetting(cn, newState, PackageManager.DONT_KILL_APP)
            true
        }.getOrDefault(false)
        if (ok) {
            launcherIconHidden = hide
            onToast(if (hide) s.hideLauncherEnabledMsg else s.hideLauncherDisabledMsg)
        }
    }

    private fun isCurrentRegionOutsideChina(): Boolean {
        val cfg = ConfigRepository.config.value
        val active = cfg.findRegion(cfg.activeRegionId)
        return MapCoords.isOutOfChina(active.lat, active.lon)
    }

    fun fastestMapProvider(): MapProvider? =
        MapTileLoader.selectFastestProvider(mapPings, preferGlobal = isCurrentRegionOutsideChina())

    fun selectMapProvider(provider: MapProvider) {
        mapAutoPreferred = false
        mapProvider = provider
    }

    fun enableAutoPreferredMap(showToast: Boolean = true) {
        mapAutoPreferred = true
        val preferGlobal = isCurrentRegionOutsideChina()
        val existingFastest = MapTileLoader.selectFastestProvider(mapPings, preferGlobal = preferGlobal)
        if (existingFastest != null) {
            mapProvider = existingFastest
        }
        probeMapApis(applyFastest = true, showToast = showToast)
    }

    fun probeMapApis(applyFastest: Boolean = false, showToast: Boolean = false) {
        val gen = ++mapPingGeneration
        val preferGlobal = isCurrentRegionOutsideChina()
        mapPinging = true
        mapPings = MapProvider.entries.associateWith { MapPingState.Testing }
        scope.launch {
            var appliedFirst = false
            val jobs = MapProvider.entries.map { provider ->
                async(Dispatchers.IO) {
                    val ms = MapTileLoader.probeProviderPing(provider)
                    val state: MapPingState = if (ms != null) MapPingState.Ready(ms) else MapPingState.Failed
                    withContext(Dispatchers.Main) {
                        if (gen != mapPingGeneration) return@withContext
                        mapPings = mapPings + (provider to state)
                        val isGlobalProvider = provider == MapProvider.GOOGLE || provider == MapProvider.OSM
                        if (applyFastest && mapAutoPreferred && !appliedFirst && state is MapPingState.Ready && (!preferGlobal || isGlobalProvider)) {
                            appliedFirst = true
                            mapProvider = provider
                        }
                    }
                    provider to state
                }
            }
            val allResults = jobs.awaitAll().toMap()
            if (gen != mapPingGeneration) return@launch
            mapPings = allResults
            mapPinging = false
            if (applyFastest && mapAutoPreferred) {
                val best = MapTileLoader.selectFastestProvider(allResults, preferGlobal = preferGlobal)
                val s = strings()
                if (best != null) {
                    mapProvider = best
                    val ms = (allResults[best] as? MapPingState.Ready)?.latencyMs ?: 0L
                    if (showToast) {
                        onToast(s.mapAutoPreferSelectedMsg(s.mapProviderLabel(best), ms))
                    }
                } else if (showToast) {
                    onToast(s.mapAutoPreferFailedMsg)
                }
            }
        }
    }

    fun probeUpdateMirrors() {
        val gen = ++updateMirrorGen
        updateMirrorPinging = true
        updateMirrorPings = UpdateMirror.concreteEntries.associateWith { MirrorPingState.Testing }
        scope.launch {
            val results = UpdateMirror.concreteEntries.map { mirror ->
                async(Dispatchers.IO) {
                    val state = UpdateChecker.probeMirror(mirror)
                    withContext(Dispatchers.Main) {
                        if (gen == updateMirrorGen) {
                            updateMirrorPings = updateMirrorPings + (mirror to state)
                        }
                    }
                    mirror to state
                }
            }.awaitAll().toMap()
            if (gen == updateMirrorGen) {
                updateMirrorPings = results
                updateMirrorPinging = false
            }
        }
    }

    fun onHostResume() {
        if (waitingInstallPermission) {
            val granted = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O ||
                context.packageManager.canRequestPackageInstalls()
            if (granted) {
                waitingInstallPermission = false
                val cur = updateDownloadState
                if (cur is UpdateDownloadState.ReadyToInstall && cur.file.exists()) {
                    launchInstallerWithToast(cur.file, strings())
                }
            }
        }
        val cfg = ConfigRepository.config.value
        val now = System.currentTimeMillis()
        if (cfg.autoCheckUpdates && !forceUpdateRequired && !updateChecking &&
            now - lastAutoUpdateCheckAtMs >= 30L * 60L * 1000L
        ) {
            lastAutoUpdateCheckAtMs = now
            checkForUpdates(force = true, openDialogOnAvailable = false, autoPrompt = true)
        }
        if (installedApps.isNotEmpty()) {
            refreshAdaptedAppVersions()
        }
    }

    private fun refreshAdaptedAppVersions() {
        val current = installedApps
        if (current.isEmpty()) return
        scope.launch {
            val freshMap = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                buildMap {
                    for (pkg in ModuleConfig.ADAPTED_TARGET_VERSIONS.keys) {
                        val ver = runCatching { pm.getPackageInfo(pkg, 0).versionName.orEmpty().trim() }
                            .getOrDefault("")
                        put(pkg, ver)
                    }
                }
            }
            var changed = false
            val updated = current.map { item ->
                val fresh = freshMap[item.packageName]
                if (fresh != null && fresh != item.versionName) {
                    changed = true
                    item.copy(versionName = fresh)
                } else {
                    item
                }
            }
            if (changed) {
                installedApps = updated
            }
        }
    }

    fun checkForUpdates(
        force: Boolean = true,
        openDialogOnAvailable: Boolean = false,
        autoPrompt: Boolean = false,
    ) {
        if (updateChecking || (!force && updateResult != null)) return
        updateChecking = true
        if (updateMirrorPings.isEmpty()) {
            probeUpdateMirrors()
        }
        val preferredId = ConfigRepository.config.value.preferredUpdateMirrorId
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                UpdateChecker.check(
                    currentVersion = BuildConfig.VERSION_NAME,
                    preferredMirrorId = preferredId,
                    pings = updateMirrorPings,
                )
            }
            updateResult = res
            updateChecking = false
            val updateLogStatus = when (res) {
                is UpdateCheckResult.Available -> "available:${res.latestTag}"
                is UpdateCheckResult.UpToDate -> "up_to_date"
                is UpdateCheckResult.Error -> "error"
            }
            AppLogger.append(context, ConfigRepository.config.value.enableFileLogging, "Update", "Check result=$updateLogStatus")
            if (res !is UpdateCheckResult.Available) {
                updateDownloadState = UpdateDownloadState.Idle
            } else if (res.forceUpdate) {
                forceUpdateRequired = true
                showCompactUpdatePrompt = false
                showUpdateSheet = true
            } else if (autoPrompt && res.latestTag != dismissedAutoUpdateTag && !showUpdateSheet) {
                showCompactUpdatePrompt = true
            }
            if (openDialogOnAvailable && res is UpdateCheckResult.Available) {
                showCompactUpdatePrompt = false
                showUpdateSheet = true
            }
        }
    }

    fun requireForceUpdate() {
        forceUpdateRequired = true
        showUpdateSheet = true
        checkForUpdates(force = true, openDialogOnAvailable = true)
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        updateConfig { it.copy(autoCheckUpdates = enabled) }
    }

    fun setPreferredUpdateMirror(mirror: UpdateMirror) {
        updateConfig { it.copy(preferredUpdateMirrorId = mirror.id) }
        if (updateDownloadState is UpdateDownloadState.Failed) {
            updateDownloadState = UpdateDownloadState.Idle
        }
    }

    fun downloadOrInstallUpdate() {
        val cur = updateDownloadState
        if (cur is UpdateDownloadState.Downloading || cur is UpdateDownloadState.Verifying) return
        val cfg = ConfigRepository.config.value
        val s = strings(cfg)
        if (cur is UpdateDownloadState.ReadyToInstall && cur.file.exists()) {
            launchInstallerWithToast(cur.file, s)
            return
        }
        val avail = updateResult as? UpdateCheckResult.Available ?: return
        val candidates = UpdateChecker.buildCandidateMirrors(
            preferred = UpdateMirror.fromId(cfg.preferredUpdateMirrorId),
            pings = updateMirrorPings,
        )
        scope.launch {
            val finalState = withContext(Dispatchers.IO) {
                UpdateChecker.downloadAndVerifyApkWithFailover(
                    cacheDir = context.cacheDir,
                    available = avail,
                    candidates = candidates,
                    context = context,
                ) { progressState ->
                    scope.launch(Dispatchers.Main) {
                        updateDownloadState = progressState
                    }
                }
            }
            updateDownloadState = finalState
            when (finalState) {
                is UpdateDownloadState.ReadyToInstall -> launchInstallerWithToast(finalState.file, s)
                is UpdateDownloadState.Failed -> {
                    val msg = when (finalState.message) {
                        "SHA256_MISMATCH", "SIGNATURE_MISMATCH" -> s.updateShaMismatch
                        else -> finalState.message
                    }
                    onToast(msg)
                }
                else -> Unit
            }
        }
    }

    private fun launchInstallerWithToast(file: java.io.File, s: Strings) {
        when (UpdateChecker.installApk(context, file)) {
            UpdateChecker.InstallLaunchOutcome.REQUESTED_PERMISSION -> {
                waitingInstallPermission = true
                onToast(s.updateGrantInstallPerm)
            }
            UpdateChecker.InstallLaunchOutcome.SIGNATURE_MISMATCH -> {
                waitingInstallPermission = false
                onToast(s.updateShaMismatch)
            }
            UpdateChecker.InstallLaunchOutcome.FAILED -> {
                waitingInstallPermission = false
                onToast(s.updateOpenInstallerFail)
            }
            UpdateChecker.InstallLaunchOutcome.LAUNCHED_INSTALLER -> {
                waitingInstallPermission = false
            }
        }
    }

    fun regenerateWifiSeed() {
        val nextSeed = Identifiers.generateRandomSeed("wifi")
        updateConfig { it.copy(wifiSeed = nextSeed) }
        val cfg = ConfigRepository.config.value
        val region = cfg.findRegion(cfg.activeRegionId)
        val firstSsid = Identifiers.generateNearbyWifi(region.iso, region.city, nextSeed, 1).firstOrNull()?.ssid ?: "Wi-Fi"
        val s = strings(cfg)
        onToast(s.wifiRegeneratedMsg(firstSsid))
    }

    fun applyPickedLocation(wgsLat: Double, wgsLon: Double, cityLabel: String? = null) {
        val cfg = ConfigRepository.config.value
        val base = cfg.baseRegion(cfg.activeRegionId)
        val cleanCity = cityLabel?.takeIf { it.isNotBlank() } ?: base.city
        if (base.custom || cleanCity != base.city) {
            val updated = base.copy(lat = wgsLat, lon = wgsLon, city = cleanCity)
            saveRegionPreset(updated)
            updateConfig { cur -> cur.copy(spotCoords = cur.spotCoords + (base.id to (wgsLat to wgsLon))) }
        } else {
            updateConfig { cur -> cur.copy(spotCoords = cur.spotCoords + (base.id to (wgsLat to wgsLon))) }
        }
        val safeId = if (cfg.isBuiltInRegion(cfg.activeRegionId)) cfg.activeRegionId else "custom"
        AppLogger.append(
            context,
            cfg.enableFileLogging,
            "Location",
            "Applied manual coordinates (preset=$safeId, custom_coords=true)",
        )
        val s = strings(cfg)
        onToast(s.mapAppliedMsg(wgsLat, wgsLon))
    }

    fun refreshIpIfStale() {
        val fresh = IpGeo.last != null && (System.currentTimeMillis() - IpGeo.lastAt) < 60_000L
        if (fresh) {
            ipResult = IpGeo.last
        } else {
            refreshIp()
        }
    }

    fun refreshIp() {
        if (ipBusy) return
        ipBusy = true
        ipError = null
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                IpGeo.query { partial ->
                    scope.launch(Dispatchers.Main) { ipResult = partial }
                }
            }
            ipResult = res
            ipBusy = false
            if (res == null) {
                ipError = IpGeo.lastError ?: "Unknown error"
            } else {
                val cfg = ConfigRepository.config.value
                if (cfg.ipAutoLink) {
                    val matched = cfg.findRegionByIso(res.country)
                    if (matched != null && matched.id != cfg.activeRegionId) {
                        selectRegion(matched.id)
                    }
                }
            }
        }
    }

    fun loadInstalledApps(force: Boolean = false) {
        if (appsLoading || (!force && installedApps.isNotEmpty())) return
        appsLoading = true
        scope.launch {
            val list = withContext(Dispatchers.IO) { InstalledAppsLoader.load(context) }
            installedApps = list
            appsLoading = false
        }
    }

    fun updateConfig(transform: (ModuleConfig) -> ModuleConfig) {
        ConfigRepository.update(context, transform)
    }

    fun selectRegion(regionId: String) {
        updateConfig { cfg ->
            val base = cfg.baseRegion(regionId)
            val spot = io.github.shintokosei.opusetta.model.RegionSpotRandomizer.rollSpot(
                basePreset = base,
                previous = cfg.spotCoords[base.id],
                useSafeZone = !base.custom && !cfg.hasCustomCoordOverride(base.id),
            )
            cfg.copy(
                activeRegionId = base.id,
                spotCoords = cfg.spotCoords + (base.id to spot),
            )
        }
        val cfg = ConfigRepository.config.value
        val region = cfg.findRegion(regionId)
        val safeId = if (cfg.isBuiltInRegion(region.id)) region.id else "custom"
        AppLogger.append(context, cfg.enableFileLogging, "Region", "Selected preset=$safeId iso=${region.iso}")
    }

    fun saveRegionPreset(preset: RegionPreset) {
        val s = strings()
        val err = io.github.shintokosei.opusetta.model.RegionValidator.validate(preset, isEn = s.isEn)
        if (err != null) {
            onToast(err)
            return
        }
        updateConfig { cfg ->
            if (cfg.isBuiltInRegion(preset.id)) {
                val nextOverrides = cfg.regionOverrides.toMutableMap()
                val def = cfg.builtInDefault(preset.id)
                val clean = preset.copy(custom = false)
                if (def != null && clean == def) {
                    nextOverrides.remove(preset.id)
                } else {
                    nextOverrides[preset.id] = clean
                }
                cfg.copy(regionOverrides = nextOverrides)
            } else {
                val filtered = cfg.customRegions.filterNot { it.id == preset.id }
                cfg.copy(
                    customRegions = filtered + preset.copy(custom = true),
                    activeRegionId = preset.id,
                )
            }
        }
        onToast(s.syncedMsg)
    }

    fun restoreBuiltInRegion(id: String) {
        updateConfig { cfg ->
            val nextOverrides = cfg.regionOverrides - id
            val temp = cfg.copy(regionOverrides = nextOverrides)
            val base = temp.baseRegion(id)
            val spot = io.github.shintokosei.opusetta.model.RegionSpotRandomizer.rollSpot(
                basePreset = base,
                previous = cfg.spotCoords[base.id],
                useSafeZone = !base.custom,
            )
            temp.copy(spotCoords = cfg.spotCoords + (base.id to spot))
        }
        val s = strings()
        onToast(s.restoredPresetMsg)
    }

    fun togglePinRegion(id: String) {
        updateConfig { cfg ->
            val next = if (id in cfg.pinnedRegionIds) {
                cfg.pinnedRegionIds - id
            } else {
                listOf(id) + cfg.pinnedRegionIds
            }
            cfg.copy(pinnedRegionIds = next)
        }
    }

    fun deleteCustomRegion(id: String) {
        updateConfig { cfg ->
            val nextCustom = cfg.customRegions.filterNot { it.id == id }
            val nextPinned = cfg.pinnedRegionIds.filterNot { it == id }
            val nextActive = if (cfg.activeRegionId == id) ModuleConfig().activeRegionId else cfg.activeRegionId
            cfg.copy(customRegions = nextCustom, pinnedRegionIds = nextPinned, activeRegionId = nextActive)
        }
    }

    fun saveCustomDevice(device: BuildFingerprint) {
        updateConfig { cfg ->
            val filtered = cfg.customDevices.filterNot { it.id == device.id }
            cfg.copy(
                customDevices = filtered + device.copy(custom = true),
                activeDeviceId = device.id,
            )
        }
        val s = strings()
        onToast(s.syncedMsg)
    }

    fun deleteCustomDevice(id: String) {
        updateConfig { cfg ->
            val nextCustom = cfg.customDevices.filterNot { it.id == id }
            val nextActive = if (cfg.activeDeviceId == id) "" else cfg.activeDeviceId
            cfg.copy(customDevices = nextCustom, activeDeviceId = nextActive)
        }
    }

    fun saveAppOverride(pkg: String, override: AppOverride?, notify: Boolean = true) {
        if (pkg.isBlank()) return
        updateConfig { cfg ->
            val map = cfg.appOverrides.toMutableMap()
            val prevRegionId = cfg.appOverrides[pkg]?.regionId
            if (override == null) map.remove(pkg) else map[pkg] = override
            var nextSpots = cfg.spotCoords
            val targetRegionId = override?.takeIf { !it.inheritGlobal }?.regionId?.takeIf { it.isNotBlank() }
            if (targetRegionId != null && (targetRegionId != prevRegionId || targetRegionId !in nextSpots)) {
                val base = cfg.baseRegion(targetRegionId)
                val spot = io.github.shintokosei.opusetta.model.RegionSpotRandomizer.rollSpot(
                    basePreset = base,
                    previous = nextSpots[base.id],
                    useSafeZone = !base.custom && !cfg.hasCustomCoordOverride(base.id),
                )
                nextSpots = nextSpots + (base.id to spot)
            }
            cfg.copy(appOverrides = map, spotCoords = nextSpots)
        }
        if (notify) {
            val s = strings()
            onToast(s.syncedMsg)
        }
    }

    fun setMasterEnabled(enabled: Boolean) {
        updateConfig { it.copy(masterEnabled = enabled) }
        AppLogger.append(
            context,
            ConfigRepository.config.value.enableFileLogging,
            "Module",
            "Master switch=${if (enabled) "ON" else "OFF"}",
        )
    }
    fun requestMasterToggle(enabled: Boolean) {
        if (enabled) {
            setMasterEnabled(true)
        } else {
            showDisableMasterConfirm = true
        }
    }
    fun setIpAutoLink(enabled: Boolean) {
        updateConfig { it.copy(ipAutoLink = enabled) }
        if (enabled) refreshIp()
    }

    fun updateFeatures(transform: (HookFeatures) -> HookFeatures) =
        updateConfig { it.copy(features = transform(it.features)) }

    fun updateGuard(transform: (PreLaunchGuardConfig) -> PreLaunchGuardConfig) =
        updateConfig { it.copy(guard = transform(it.guard)) }

    fun setActiveDevice(deviceId: String) = updateConfig { it.copy(activeDeviceId = deviceId) }
    fun setCustomAndroidIdSeed(seed: String) = updateConfig { it.copy(customAndroidIdSeed = seed.trim()) }
    fun setUiEngine(engine: UiEngine) = updateConfig { cur ->
        if (engine == UiEngine.OPUIX) {
            cur.copy(uiEngine = engine, monetEnabled = false)
        } else {
            cur.copy(uiEngine = engine)
        }
    }
    fun setLiquidGlassEnabled(enabled: Boolean) = updateConfig { it.copy(liquidGlassEnabled = enabled) }
    fun setGlassBlurEnabled(enabled: Boolean) = updateConfig { it.copy(glassBlurEnabled = enabled) }
    fun setShowNavBadge(enabled: Boolean) = updateConfig { it.copy(showNavBadge = enabled) }
    fun setThemeMode(mode: ThemeMode) = updateConfig { it.copy(themeMode = mode) }
    fun setMonetEnabled(enabled: Boolean) = updateConfig { it.copy(monetEnabled = enabled) }
    fun setSeedColorIndex(idx: Int) = updateConfig { it.copy(seedColorIndex = idx) }
    fun setPaletteStyleIndex(idx: Int) = updateConfig { it.copy(paletteStyleIndex = idx) }
    fun setColorSpecIndex(idx: Int) = updateConfig { it.copy(colorSpecIndex = idx) }
    fun setPredictiveBackStyle(style: PredictiveBackStyle) = updateConfig { it.copy(predictiveBackStyle = style) }
    fun setEnableFileLogging(enabled: Boolean) {
        updateConfig { it.copy(enableFileLogging = enabled) }
        if (enabled) {
            AppLogger.append(context, true, "Settings", "File logging enabled")
        } else {
            AppLogger.clear(context)
        }
    }
    fun setUsageDiagnosticsEnabled(enabled: Boolean) = updateConfig { it.copy(usageDiagnosticsEnabled = enabled) }
    fun setLanguage(lang: UiLanguage) = updateConfig {
        it.copy(language = lang, languageTag = if (lang == UiLanguage.EN) AppLocales.EN_TAG else AppLocales.ZH_HANS_TAG)
    }

    fun setLanguageTag(tag: String) = updateConfig { cur ->
        val clean = tag.trim()
        cur.copy(
            languageTag = clean,
            language = AppLocales.toLegacyUiLanguage(clean, cur.language),
        )
    }

    fun hotReloadTarget(info: RunningTargetInfo) {
        val s = strings()
        HookStatus.hotReloadTarget(info) { status, msg ->
            scope.launch(Dispatchers.Main) {
                onToast(
                    if (status == HotReloadResult.Status.SUCCEEDED) {
                        s.hotReloadSuccessMsg
                    } else {
                        s.hotReloadFailMsg(msg ?: status.name)
                    },
                )
            }
        }
    }

    fun hotReloadPackage(targets: List<RunningTargetInfo>) {
        if (targets.isEmpty()) return
        if (targets.size == 1) {
            hotReloadTarget(targets.first())
            return
        }
        val s = strings()
        val ok = java.util.concurrent.atomic.AtomicInteger(0)
        val fail = java.util.concurrent.atomic.AtomicInteger(0)
        val remaining = java.util.concurrent.atomic.AtomicInteger(targets.size)
        var lastMsg: String? = null
        targets.forEach { info ->
            HookStatus.hotReloadTarget(info) { status, msg ->
                if (status == HotReloadResult.Status.SUCCEEDED) {
                    ok.incrementAndGet()
                } else {
                    fail.incrementAndGet()
                    lastMsg = msg ?: status.name
                }
                if (remaining.decrementAndGet() == 0) {
                    scope.launch(Dispatchers.Main) {
                        val o = ok.get()
                        val f = fail.get()
                        onToast(if (f > 0 && o == 0) s.hotReloadFailMsg(lastMsg) else s.hotReloadSummaryMsg(o, f))
                    }
                }
            }
        }
    }

    fun hotReloadAll() {
        val s = strings()
        HookStatus.hotReloadAllTargets { ok, fail, lastMsg ->
            scope.launch(Dispatchers.Main) {
                if (ok == 0 && fail == 0) {
                    onToast(s.statusScopeCount(HookStatus.state.value.scope.size, 0))
                } else if (fail > 0 && ok == 0) {
                    onToast(s.hotReloadFailMsg(lastMsg))
                } else {
                    onToast(s.hotReloadSummaryMsg(ok, fail))
                }
            }
        }
    }

    fun launchApp(packageName: String) {
        val s = strings()
        val ok = runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return@runCatching false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!ok) onToast(s.launchAppFailedMsg)
    }

    fun runIpAudit(config: ModuleConfig, hookState: HookState) {
        if (ipAuditBusy) return
        ipAuditBusy = true
        val isEn = strings(config).isEn
        scope.launch {
            val report = withContext(Dispatchers.IO) {
                IpAudit.run(context, config, hookState, isEn)
            }
            ipAuditReport = report
            ipAuditBusy = false
            val exitIso = IpAudit.lastExitCountryIso.ifBlank { "NONE" }
            AppLogger.append(
                context,
                ConfigRepository.config.value.enableFileLogging,
                "IpAudit",
                "Completed verdict=${report.overall.name} exit_iso=$exitIso",
            )
        }
    }

    fun openUrl(url: String) {
        val s = strings()
        val ok = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!ok) onToast(s.ipAuditOpenBrowserFail)
    }

    fun ensureTargetFamilyScoped(hookState: HookState) {
        if (autoScopeRequested || !hookState.isActive || !hookState.settled) return
        val missing = ModuleConfig.RECOMMENDED_PACKAGES.filter { pkg ->
            pkg !in hookState.scope && runCatching {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
        }
        autoScopeRequested = true
        if (missing.isEmpty()) return
        val s = strings()
        HookStatus.requestScopeList(missing) { ok, _ ->
            if (ok) {
                scope.launch(Dispatchers.Main) { onToast(s.autoScopeClaudeMsg) }
            }
        }
    }

    fun requestScopeIfNeeded(packageName: String, currentlyScoped: Boolean) {
        if (currentlyScoped) return
        toggleScope(packageName, currentlyScoped = false)
    }

    fun toggleScope(packageName: String, currentlyScoped: Boolean) {
        val s = strings()
        if (!HookStatus.state.value.serviceBound) {
            onToast(s.scopeRequiresLsp)
            return
        }
        if (currentlyScoped) {
            HookStatus.removeScope(packageName) { ok, err ->
                scope.launch(Dispatchers.Main) {
                    onToast(if (ok) s.scopeApprovedMsg else (err ?: "Failed"))
                }
            }
        } else {
            HookStatus.requestScope(packageName) { ok, err ->
                scope.launch(Dispatchers.Main) {
                    onToast(if (ok) s.scopeApprovedMsg else (err ?: "Failed"))
                }
            }
        }
    }

    fun importConfig(raw: String) {
        val s = strings()
        val res = ConfigRepository.importJson(context, raw, isEn = s.isEn)
        val loggingNow = ConfigRepository.config.value.enableFileLogging
        if (!loggingNow) {
            AppLogger.clear(context)
        } else {
            AppLogger.append(context, true, "Config", "Import ${if (res.isSuccess) "succeeded" else "failed"}")
        }
        if (res.isSuccess) {
            onToast(s.importedMsg)
        } else {
            val detail = res.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
            onToast(if (detail != null) "${s.importFailedMsg}: $detail" else s.importFailedMsg)
        }
    }

    fun resetConfig() {
        val s = strings()
        ConfigRepository.reset(context)
        onToast(s.resetDoneMsg)
    }
}

@Composable
fun rememberAppController(onToast: (String) -> Unit): AppController {
    val ctx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    return remember(ctx) { AppController(ctx, scope, onToast) }
}
