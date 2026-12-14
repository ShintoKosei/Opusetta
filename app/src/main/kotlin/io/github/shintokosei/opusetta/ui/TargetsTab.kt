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

package io.github.shintokosei.opusetta.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shintokosei.opusetta.data.AppIconCache
import io.github.shintokosei.opusetta.data.HookState
import io.github.shintokosei.opusetta.data.InstalledAppItem
import io.github.shintokosei.opusetta.model.AppOverride
import io.github.shintokosei.opusetta.model.BuiltInPresets
import io.github.shintokosei.opusetta.model.HookFeatures
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PreLaunchGuardConfig
import io.github.shintokosei.opusetta.model.UiEngine
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun TargetsTab(
    config: ModuleConfig,
    hookState: HookState,
    controller: AppController,
    s: Strings,
    contentPadding: PaddingValues,
    onOpenAppConfig: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val engine = config.uiEngine
    val statusColors = LocalStatusColors.current
    val context = LocalContext.current
    val showSystem = controller.targetsShowSystem
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString().trim()

    val installedByPkg = remember(controller.installedApps) {
        controller.installedApps.associateBy { it.packageName }
    }
    val filtered = remember(controller.installedApps, showSystem, query, hookState.scope, config.appOverrides) {
        val scoped = hookState.scope
        val overrides = config.appOverrides.keys
        controller.installedApps
            .filter { app ->
                val isPriority = app.packageName in scoped ||
                    app.packageName in overrides ||
                    app.packageName in ModuleConfig.RECOMMENDED_PACKAGES
                (showSystem || !app.isSystem || isPriority) &&
                    (query.isEmpty() ||
                        app.label.contains(query, ignoreCase = true) ||
                        app.packageName.contains(query, ignoreCase = true))
            }
            .sortedWith(
                compareByDescending<InstalledAppItem> { it.packageName in scoped }
                    .thenByDescending { it.packageName in overrides }
                    .thenByDescending { it.packageName in ModuleConfig.RECOMMENDED_PACKAGES }
                    .thenBy { it.label.lowercase() },
            )
    }

    val gmsRiskActive = "com.google.android.gms" in hookState.scope ||
        config.appOverrides["com.google.android.gms"]?.enabled == true

    val listState = rememberLazyListState()
    var visibleCount by remember(query, showSystem, hookState.scope) { mutableIntStateOf(30) }
    val pagedApps = remember(filtered, visibleCount) { filtered.take(visibleCount) }

    LaunchedEffect(listState, filtered.size) {
        androidx.compose.runtime.snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        }.collect { lastIdx ->
            if (visibleCount < filtered.size && lastIdx >= pagedApps.size - 8) {
                visibleCount = (visibleCount + 30).coerceAtMost(filtered.size)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        if (gmsRiskActive) {
            item(key = "gms_scope_warn") {
                Spacer(Modifier.height(6.dp))
                DualBannerNote(
                    engine = engine,
                    text = s.gmsRiskWarningBanner,
                    accentColor = statusColors.warn,
                    containerColor = statusColors.warnContainer,
                )
            }
        }
        // Full-screen LSPosed search overlay is hosted in MainShell (ScopeAndLocationSearchOverlays)

        // Live Hot-Reload card (migrated from Overview tab into Scope tab)
        if (hookState.isActive && hookState.runningTargets.isNotEmpty()) {
            item(key = "scope_hot_reload_banner") {
                val targetNames = remember(hookState.runningTargets, installedByPkg) {
                    val pm = context.packageManager
                    hookState.runningTargets.joinToString(" · ") { t ->
                        val known = installedByPkg[t.packageName]?.label?.takeIf { it.isNotBlank() }
                            ?: runCatching {
                                pm.getApplicationLabel(pm.getApplicationInfo(t.packageName, 0)).toString().trim()
                            }.getOrNull()
                        "${resolveTargetDisplayName(t.packageName, known)} (${t.pid})"
                    }
                }
                val bannerBg = if (hookState.hasStaleTargets) {
                    statusColors.warnContainer
                } else {
                    activeHeroSurfaceColor(engine)
                }
                val titleColor = if (hookState.hasStaleTargets) {
                    statusColors.warn
                } else if (engine == UiEngine.MIUIX) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                val anyReloading = hookState.reloadingPids.isNotEmpty()
                val shape = RoundedCornerShape(if (engine == UiEngine.MIUIX) 20.dp else 22.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (engine == UiEngine.MIUIX) 12.dp else 16.dp)
                        .padding(bottom = 12.dp)
                        .clip(shape)
                        .background(bannerBg)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val headline = if (hookState.hasStaleTargets) {
                            "${s.staleBadge} · ${s.hotReloadAction}"
                        } else {
                            "${s.runningBadge} · ${s.hotReloadAction}"
                        }
                        if (engine == UiEngine.MIUIX) {
                            Text(
                                text = headline,
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            M3Text(
                                text = headline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        DualBodyText(engine = engine, text = targetNames, secondary = true)
                    }
                    DualActionButton(
                        engine = engine,
                        text = if (anyReloading) s.hotReloadingBadge else s.hotReloadAction,
                        primary = hookState.hasStaleTargets,
                        enabled = !anyReloading,
                        onClick = { controller.hotReloadAll() },
                    )
                }
            }
        }

        items(pagedApps, key = { it.packageName }) { app ->
            val inScope = app.packageName in hookState.scope
            val runningInfos = hookState.targetsFor(app.packageName)
            val isRunning = runningInfos.isNotEmpty()
            val isStale = runningInfos.any { it.isStale }
            val isReloading = runningInfos.any { it.pid in hookState.reloadingPids }
            val override = config.appOverrides[app.packageName]

            val badgeSpec: Triple<String, androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color>? = when {
                isReloading -> Triple(s.hotReloadingBadge, statusColors.warnContainer, statusColors.warn)
                isStale -> Triple(s.staleBadge, statusColors.warnContainer, statusColors.warn)
                isRunning -> Triple(s.runningBadge, statusColors.okContainer, statusColors.ok)
                inScope && override != null && !override.enabled -> Triple(s.pausedBadge, statusColors.warnContainer, statusColors.warn)
                inScope && override != null && !override.inheritGlobal -> Triple(s.overrideBadge, statusColors.okContainer, statusColors.ok)
                inScope -> Triple(
                    s.scopedBadge,
                    activeHeroSurfaceColor(engine),
                    if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.primary,
                )
                override != null -> Triple(
                    s.overrideBadge,
                    if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerHigh,
                    if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurfaceVariantSummary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> null
            }

            ScopeAppListRowCard(
                engine = engine,
                app = app,
                badge = badgeSpec,
                onClick = { onOpenAppConfig(app.packageName) },
            )
        }
    }
}

@Composable
internal fun ScopeAppListRowCard(
    engine: UiEngine,
    app: InstalledAppItem,
    badge: Triple<String, androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color>?,
    onClick: () -> Unit,
) {
    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppRealIcon(
                packageName = app.packageName,
                contentDescription = app.label,
                engine = engine,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (engine == UiEngine.MIUIX) {
                    Text(
                        text = app.label,
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    M3Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    M3Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (app.packageName == "com.google.android.gms") {
                val warnColors = LocalStatusColors.current
                DualBadge(
                    engine = engine,
                    text = LocalContext.current.getString(io.github.shintokosei.opusetta.R.string.gms_not_recommended_badge),
                    containerColor = warnColors.warnContainer,
                    contentColor = warnColors.warn,
                )
            }

            if (badge != null) {
                DualBadge(
                    engine = engine,
                    text = badge.first,
                    containerColor = badge.second,
                    contentColor = badge.third,
                )
            }

            if (engine == UiEngine.MIUIX) {
                Icon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronForward),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                M3Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    if (engine == UiEngine.MIUIX) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 10.dp),
            cornerRadius = 20.dp,
            colors = CardDefaults.defaultColors(),
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            onClick = onClick,
        ) {
            rowContent()
        }
    } else {
        M3Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                rowContent()
            }
        }
    }
}

@Composable
fun AppConfigPage(
    packageName: String,
    config: ModuleConfig,
    hookState: HookState,
    controller: AppController,
    isDark: Boolean,
    s: Strings,
    onBack: () -> Unit,
) {
    val engine = config.uiEngine
    val statusColors = LocalStatusColors.current
    val context = LocalContext.current

    val appLabel = remember(packageName, controller.installedApps) {
        controller.installedApps.firstOrNull { it.packageName == packageName }?.label?.takeIf { it.isNotBlank() }
            ?: runCatching {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString().trim()
            }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: resolveTargetDisplayName(packageName)
    }

    val inScope = packageName in hookState.scope
    val runningInfos = hookState.targetsFor(packageName)
    val primaryTarget = runningInfos.firstOrNull()
    val isRunning = primaryTarget != null
    val isStale = runningInfos.any { it.isStale }
    val isReloading = runningInfos.any { it.pid in hookState.reloadingPids }

    val existing = config.appOverrides[packageName]
    val enabled = existing?.enabled ?: true
    val inheritGlobal = existing?.inheritGlobal ?: true
    val regionId = existing?.regionId ?: config.activeRegionId
    val deviceId = existing?.deviceId ?: ""
    val features = existing?.features ?: config.features
    val guard = existing?.guard ?: config.guard

    var guardCountriesRaw by remember(packageName, guard.blockedCountries) {
        mutableStateOf(guard.blockedCountries.joinToString(", "))
    }
    val parsedGuardCountries = guardCountriesRaw.split(',', ' ', ';', '\n')
        .map { it.trim().uppercase(Locale.ROOT) }
        .filter { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }
        .distinct()
    val isClaudeFamily = packageName in ModuleConfig.RECOMMENDED_PACKAGES

    val regions = config.allRegions
    val devices = config.allDevices
    val regionIdx = regions.indexOfFirst { it.id == regionId }.coerceAtLeast(0)
    val deviceIdx = if (deviceId.isBlank()) 0 else (devices.indexOfFirst { it.id == deviceId } + 1).coerceAtLeast(0)

    fun persist(
        nextEnabled: Boolean = enabled,
        nextInherit: Boolean = inheritGlobal,
        nextRegionId: String = regionId,
        nextDeviceId: String = deviceId,
        nextFeatures: HookFeatures = features,
        nextGuard: PreLaunchGuardConfig = guard,
        notify: Boolean = false,
    ) {
        val next = if (nextEnabled && nextInherit) {
            null
        } else {
            AppOverride(
                packageName = packageName,
                enabled = nextEnabled,
                inheritGlobal = nextInherit,
                regionId = if (nextInherit) null else nextRegionId,
                deviceId = if (nextInherit) null else nextDeviceId,
                features = if (nextInherit) null else nextFeatures,
                guard = if (nextInherit) null else nextGuard,
            )
        }
        controller.saveAppOverride(packageName, next, notify = notify)
    }

    SubpageScaffold(
        title = appLabel,
        config = config,
        isDark = isDark,
        s = s,
        onBack = onBack,
    ) { cp, listModifier ->
        LazyColumn(modifier = listModifier, contentPadding = cp) {
            if (packageName == "com.google.android.gms" && (inScope || enabled)) {
                item(key = "gms_detail_warn") {
                    DualBannerNote(
                        engine = engine,
                        text = s.gmsRiskWarningBanner,
                        accentColor = statusColors.warn,
                        containerColor = statusColors.warnContainer,
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
            // 1. App Header + Hot Reload / Launch Actions
            item(key = "app_header_card") {
                DualGroupCard(
                    engine = engine,
                    insideMargin = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppRealIcon(
                            packageName = packageName,
                            contentDescription = appLabel,
                            engine = engine,
                            size = 48.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            DualHeadlineText(engine = engine, text = appLabel)
                            DualBodyText(engine = engine, text = packageName, secondary = true)
                        }
                        when {
                            isReloading -> DualBadge(engine, s.hotReloadingBadge, statusColors.warnContainer, statusColors.warn)
                            isStale && primaryTarget != null -> DualBadge(
                                engine,
                                "${s.staleBadge} · ${primaryTarget.pid}",
                                statusColors.warnContainer,
                                statusColors.warn,
                            )
                            primaryTarget != null -> DualBadge(
                                engine,
                                "${s.runningBadge} · ${primaryTarget.pid}",
                                statusColors.okContainer,
                                statusColors.ok,
                            )
                            inScope -> DualBadge(
                                engine,
                                s.scopedBadge,
                                activeHeroSurfaceColor(engine),
                                if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DualActionButton(
                            engine = engine,
                            text = if (isReloading) s.hotReloadingBadge else s.hotReloadAction,
                            primary = isStale,
                            enabled = isRunning && !isReloading,
                            modifier = Modifier.weight(1f),
                            onClick = { controller.hotReloadPackage(runningInfos) },
                        )
                        DualActionButton(
                            engine = engine,
                            text = s.launchAppAction,
                            primary = false,
                            modifier = Modifier.weight(1f),
                            onClick = { controller.launchApp(packageName) },
                        )
                    }
                    if (!isRunning && inScope) {
                        Spacer(Modifier.height(8.dp))
                        DualBodyText(engine = engine, text = s.appConfigNotRunningHint, secondary = true)
                    }
                }
            }

            // 2. Scope & Profile Switches
            item(key = "app_core_switches") {
                DualGroupCard(engine = engine) {
                    DualSwitchRow(
                        engine = engine,
                        title = s.appConfigScopeTitle,
                        summary = s.appConfigScopeSummary,
                        checked = inScope,
                        onCheckedChange = { controller.toggleScope(packageName, inScope) },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.appConfigEnableSpoofingTitle,
                        checked = enabled,
                        onCheckedChange = { persist(nextEnabled = it) },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.appConfigInheritGlobalTitle,
                        summary = s.appConfigInheritGlobalSummary,
                        checked = inheritGlobal,
                        enabled = enabled,
                        onCheckedChange = { persist(nextInherit = it) },
                    )
                }
            }

            item(key = "app_custom_sections") {
                androidx.compose.animation.AnimatedVisibility(
                    visible = enabled && !inheritGlobal,
                    enter = androidx.compose.animation.expandVertically(
                        animationSpec = androidx.compose.animation.core.spring(
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                        ),
                    ) + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically(
                        animationSpec = androidx.compose.animation.core.spring(
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                        ),
                    ) + androidx.compose.animation.fadeOut(),
                ) {
                    val selectedDevice = if (deviceIdx <= 0) {
                        config.effectiveFor(packageName).device
                    } else {
                        devices.getOrElse(deviceIdx - 1) { devices.first() }
                    }
                    val secondaryColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurfaceVariantSummary else MaterialTheme.colorScheme.onSurfaceVariant
                    val primaryTextColor = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
                    Column {
                        // 3. Custom Region & Device
                        DualSectionTitle(engine = engine, text = s.sectionRegions)
                        DualGroupCard(engine = engine) {
                            DualDropdownRow(
                                engine = engine,
                                title = s.sectionRegions,
                                items = regions.map { "${Identifiers.flagEmoji(it.iso)} ${it.displayLabel(s.isEn)}" },
                                selectedIndex = regionIdx,
                                wide = true,
                                onSelectedIndexChange = { idx -> persist(nextRegionId = regions[idx].id) },
                            )
                            DualDropdownRow(
                                engine = engine,
                                title = s.envDeviceModel,
                                items = listOf(s.deviceAutoMatch) + devices.map { it.displayName },
                                selectedIndex = deviceIdx,
                                wide = true,
                                onSelectedIndexChange = { idx -> persist(nextDeviceId = if (idx <= 0) "" else devices[idx - 1].id) },
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                DeviceSpecGridContent(
                                    engine = engine,
                                    device = selectedDevice,
                                    s = s,
                                    secondaryColor = secondaryColor,
                                    primaryTextColor = primaryTextColor,
                                    showMediaDrm = false,
                                    context = androidx.compose.ui.platform.LocalContext.current,
                                    installSalt = config.customAndroidIdSeed,
                                )
                            }
                            DualArrowRow(
                                engine = engine,
                                title = s.customDeviceAdd,
                                summary = "${config.customDevices.size} ${s.customTag}",
                                onClick = {
                                    controller.editingDevice = null
                                    controller.showDeviceDialog = true
                                },
                            )
                        }

                        // 4. Hook Signal Groups
                        DualSectionTitle(engine = engine, text = s.sectionHookGroups)
                        DualGroupCard(engine = engine) {
                            DualSwitchRow(engine, s.hookTelephonyTitle, checked = features.telephony, onCheckedChange = { persist(nextFeatures = features.copy(telephony = it)) })
                            DualSwitchRow(engine, s.hookLocaleTitle, checked = features.localeTimezone, onCheckedChange = { persist(nextFeatures = features.copy(localeTimezone = it)) })
                            DualSwitchRow(engine, s.hookLocationTitle, checked = features.location, onCheckedChange = { persist(nextFeatures = features.copy(location = it)) })
                            DualSwitchRow(engine, s.hookDriftTitle, checked = features.gpsDrift, enabled = features.location, onCheckedChange = { persist(nextFeatures = features.copy(gpsDrift = it)) })
                            DualSwitchRow(engine, s.hookBuildTitle, checked = features.deviceBuild, onCheckedChange = { persist(nextFeatures = features.copy(deviceBuild = it)) })
                            DualSwitchRow(engine, s.hookAndroidIdTitle, checked = features.androidId, onCheckedChange = { persist(nextFeatures = features.copy(androidId = it)) })
                            DualSwitchRow(engine, s.hookWifiTitle, checked = features.wifiSanitize, onCheckedChange = { persist(nextFeatures = features.copy(wifiSanitize = it)) })
                            DualSwitchRow(engine, s.hookFakeWifiTitle, checked = features.fakeNearbyWifi, onCheckedChange = { persist(nextFeatures = features.copy(fakeNearbyWifi = it)) })
                            DualSwitchRow(engine, s.hookUnmeteredTitle, checked = features.unmeteredNetwork, onCheckedChange = { persist(nextFeatures = features.copy(unmeteredNetwork = it)) })
                        }

                        // 5. Pre-Launch Guard
                        DualSectionTitle(engine = engine, text = s.sectionPreLaunchGuard)
                        DualGroupCard(engine = engine) {
                            DualSwitchRow(engine, s.guardEnabledTitle, checked = guard.enabled, onCheckedChange = { persist(nextGuard = guard.copy(enabled = it)) })
                            DualSwitchRow(engine, s.guardSystemTitle, checked = guard.checkSystemSignals, enabled = guard.enabled, onCheckedChange = { persist(nextGuard = guard.copy(checkSystemSignals = it)) })
                            DualSwitchRow(engine, s.guardStrictRawTitle, checked = guard.strictRawSystem, enabled = guard.enabled, onCheckedChange = { persist(nextGuard = guard.copy(strictRawSystem = it)) })
                            DualSwitchRow(engine, s.guardExitIpTitle, checked = guard.checkExitIp, enabled = guard.enabled, onCheckedChange = { persist(nextGuard = guard.copy(checkExitIp = it)) })
                            DualSwitchRow(engine, s.guardRiskyIpTitle, checked = guard.blockRiskyIp, enabled = guard.enabled && guard.checkExitIp, onCheckedChange = { persist(nextGuard = guard.copy(blockRiskyIp = it)) })
                            DualSwitchRow(engine, s.guardMismatchIpTitle, checked = guard.blockMismatchIp, enabled = guard.enabled && guard.checkExitIp, onCheckedChange = { persist(nextGuard = guard.copy(blockMismatchIp = it)) })
                            DualSwitchRow(engine, s.guardNonTunProxyTitle, checked = guard.blockNonTunHttpProxy, enabled = guard.enabled, onCheckedChange = { persist(nextGuard = guard.copy(blockNonTunHttpProxy = it)) })
                        if (guard.enabled) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DualFormInput(
                                    engine = engine,
                                    label = s.guardCountriesTitle,
                                    value = guardCountriesRaw,
                                    onValueChange = { guardCountriesRaw = it },
                                )
                                DualBodyText(
                                    engine = engine,
                                    text = if (parsedGuardCountries.isEmpty()) {
                                        s.disabledLabel
                                    } else {
                                        Identifiers.formatCountryList(parsedGuardCountries, s.isEn)
                                    },
                                    secondary = true,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    DualActionButton(
                                        engine = engine,
                                        text = s.guardPresetCn3,
                                        primary = false,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            guardCountriesRaw = "CN, HK, MO"
                                            persist(nextGuard = guard.copy(blockedCountries = listOf("CN", "HK", "MO")), notify = true)
                                        },
                                    )
                                    DualActionButton(
                                        engine = engine,
                                        text = s.guardPresetUsJp,
                                        primary = false,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            guardCountriesRaw = "US, JP, GB"
                                            persist(nextGuard = guard.copy(blockedCountries = listOf("US", "JP", "GB")), notify = true)
                                        },
                                    )
                                    DualActionButton(
                                        engine = engine,
                                        text = s.guardPresetClear,
                                        primary = false,
                                        modifier = Modifier.weight(0.75f),
                                        onClick = {
                                            guardCountriesRaw = ""
                                            persist(nextGuard = guard.copy(blockedCountries = emptyList()), notify = true)
                                        },
                                    )
                                }
                                if (parsedGuardCountries != guard.blockedCountries) {
                                    DualActionButton(
                                        engine = engine,
                                        text = s.appConfigApplyCountries,
                                        primary = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { persist(nextGuard = guard.copy(blockedCountries = parsedGuardCountries), notify = true) },
                                    )
                                }
                                if (isClaudeFamily) {
                                    DualBodyText(engine = engine, text = s.claudeGuardFixedNote, secondary = true)
                                }
                            }
                        }
                    }
                    }
                }
            }

            if (existing != null) {
                item(key = "app_reset_override") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (engine == UiEngine.MIUIX) 12.dp else 16.dp)
                            .padding(top = 4.dp, bottom = 16.dp),
                    ) {
                        DualActionButton(
                            engine = engine,
                            text = s.appConfigResetOverride,
                            primary = false,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { controller.saveAppOverride(packageName, null, notify = true) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRealIcon(
    packageName: String,
    contentDescription: String,
    engine: UiEngine,
    size: Dp = 42.dp,
) {
    val context = LocalContext.current
    val iconPx = with(LocalDensity.current) { size.roundToPx().coerceIn(72, 192) }
    val iconBitmap by produceState(
        initialValue = AppIconCache.get(packageName),
        key1 = packageName,
        key2 = iconPx,
    ) {
        if (value == null) {
            value = AppIconCache.load(context, packageName, iconPx)
        }
    }

    val shape = RoundedCornerShape(10.dp)
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap!!,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .clip(shape),
        )
    } else {
        val placeholderBg = if (engine == UiEngine.MIUIX) {
            MiuixTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val placeholderTint = if (engine == UiEngine.MIUIX) {
            MiuixTheme.colorScheme.onSurfaceVariantSummary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(placeholderBg),
            contentAlignment = Alignment.Center,
        ) {
            M3Icon(
                imageVector = Icons.Rounded.Android,
                contentDescription = contentDescription,
                tint = placeholderTint,
                modifier = Modifier.size(size * 0.56f),
            )
        }
    }
}
