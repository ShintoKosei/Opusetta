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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nl8526.opuix.components.ChromeTopBar
import com.nl8526.opuix.components.CircularIconButton
import com.nl8526.opuix.components.ColorModeSelector
import com.nl8526.opuix.components.Icon as OpuixIcon
import com.nl8526.opuix.components.OpuixCircularProgress
import com.nl8526.opuix.components.OpuixLinearProgress
import com.nl8526.opuix.components.Scaffold as OpuixScaffold
import com.nl8526.opuix.components.SuperBottomSheet
import com.nl8526.opuix.components.Text as OpuixText
import com.nl8526.opuix.icons.OpuixIcons
import com.nl8526.opuix.theme.OpuixTheme
import kotlinx.coroutines.delay
import io.github.shintokosei.opusetta.BuildConfig
import io.github.shintokosei.opusetta.R
import io.github.shintokosei.opusetta.data.MirrorPingState
import io.github.shintokosei.opusetta.data.UpdateCheckResult
import io.github.shintokosei.opusetta.data.UpdateChecker
import io.github.shintokosei.opusetta.data.UpdateDownloadState
import io.github.shintokosei.opusetta.data.UpdateMirror
import io.github.shintokosei.opusetta.model.BuildFingerprint
import io.github.shintokosei.opusetta.model.Identifiers
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PredictiveBackStyle
import io.github.shintokosei.opusetta.model.ThemeMode
import io.github.shintokosei.opusetta.model.UiEngine
import io.github.shintokosei.opusetta.model.UiLanguage
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults as MiuixTopAppBarDefaults
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.layout.DialogMotion
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.window.WindowDialog
import kotlin.math.abs

@Composable
fun SettingsTab(
    config: ModuleConfig,
    controller: AppController,
    s: Strings,
    contentPadding: PaddingValues,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onPushRoute: (AppRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val engine = config.uiEngine
    val g = config.guard
    val features = config.features

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        // 1. Rules & Modules (Subpage entries)
        item(key = "sec_rules_subpages") {
            Spacer(Modifier.height(10.dp))
            DualSectionTitle(engine = engine, text = s.sectionPreLaunchGuard)
            DualGroupCard(engine = engine) {
                DualArrowRow(
                    engine = engine,
                    title = s.sectionPreLaunchGuard,
                    summary = if (g.enabled) {
                        "${s.enabledLabel} · ${Identifiers.formatCountryList(g.normalizedBlockedCountries, s.isEn)}"
                    } else {
                        s.settingsRulesSummary
                    },
                    onClick = { onPushRoute(AppRoute.Guard) },
                )
                DualArrowRow(
                    engine = engine,
                    title = s.sectionHookGroups,
                    summary = "${features.activeGroupCount()} / ${io.github.shintokosei.opusetta.model.HookFeatures.TOTAL_GROUPS} · ${s.settingsHooksSummary}",
                    onClick = { onPushRoute(AppRoute.Hooks) },
                )
                DualArrowRow(
                    engine = engine,
                    title = s.sectionIdentity,
                    summary = s.settingsIdentitySummary,
                    onClick = { onPushRoute(AppRoute.Identity) },
                )
            }
        }

        // 2. Appearance (Level 1: Theme Settings, Hide Launcher Icon)
        item(key = "sec_appearance") {
            DualSectionTitle(engine = engine, text = s.sectionAppearance)
            DualGroupCard(engine = engine) {
                DualArrowRow(
                    engine = engine,
                    title = s.themeSettingsTitle,
                    summary = s.themeSettingsSummary,
                    onClick = { onPushRoute(AppRoute.Theme) },
                )
                DualSwitchRow(
                    engine = engine,
                    title = s.hideLauncherTitle,
                    summary = s.hideLauncherSummary,
                    checked = controller.launcherIconHidden,
                    onCheckedChange = controller::toggleLauncherIconHidden,
                )
            }
        }

        // 3. Configuration Backup / Import / Reset
        item(key = "sec_backup") {
            DualSectionTitle(engine = engine, text = s.sectionBackup)
            DualGroupCard(engine = engine) {
                DualArrowRow(
                    engine = engine,
                    title = s.exportJsonTitle,
                    summary = s.exportJsonSummary,
                    onClick = onExportClick,
                )
                DualArrowRow(
                    engine = engine,
                    title = s.importJsonTitle,
                    summary = s.importJsonSummary,
                    onClick = onImportClick,
                )
                DualArrowRow(
                    engine = engine,
                    title = s.resetConfigTitle,
                    summary = s.resetConfigSummary,
                    onClick = { controller.showResetConfirm = true },
                )
            }
        }

        // 4. Other (About Opusetta)
        item(key = "sec_other") {
            DualSectionTitle(engine = engine, text = s.sectionOther)
            DualGroupCard(engine = engine) {
                val upd = controller.updateResult
                val verSummary = if (upd is UpdateCheckResult.Available) {
                    "v${BuildConfig.VERSION_NAME} · ${s.updateAvailableSummary(upd.latestTag)}"
                } else {
                    "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                }
                DualArrowRow(
                    engine = engine,
                    title = s.aboutTitle,
                    summary = verSummary,
                    showDotBadge = upd is UpdateCheckResult.Available,
                    onClick = { onPushRoute(AppRoute.About) },
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SubpageScaffold(
    title: String,
    config: ModuleConfig,
    isDark: Boolean,
    s: Strings,
    onBack: () -> Unit,
    content: @Composable (PaddingValues, Modifier) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    if (config.uiEngine == UiEngine.MIUIX) {
        val anyGlass = config.liquidGlassEnabled || config.glassBlurEnabled
        val backdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
        val effectiveBackdrop = if (anyGlass) backdrop else null
        val chrome = GlassChromeConfig(
            backdrop = effectiveBackdrop,
            liquidGlass = config.liquidGlassEnabled,
            gaussianBlur = config.glassBlurEnabled,
            isDark = isDark,
        )
        val glassStyle = chrome.resolveGlassStyle()
        val scrollBehavior = MiuixScrollBehavior()
        val density = LocalDensity.current
        val topInset = WindowInsets.statusBars.getTop(density)

        CompositionLocalProvider(
            LocalGlassBackdrop provides effectiveBackdrop,
            LocalGlassChrome provides chrome,
        ) {
            Scaffold(
                containerColor = MiuixTheme.colorScheme.surface,
                topBar = {
                    val btnBackdrop = rememberLayerBackdrop()
                    Box {
                        if (config.glassBlurEnabled) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .layout { measurable, constraints ->
                                        // Flush collapsed height + 4.dp so stationary first cards never blur!
                                        val h = (topInset + MiuixTopAppBarDefaults.CollapsedHeight.toPx() + 4.dp.toPx()).toInt()
                                        val p = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                                        layout(constraints.maxWidth, constraints.maxHeight) { p.placeRelative(0, 0) }
                                    }
                                    .layerBackdrop(btnBackdrop)
                                    .progressiveTextureBlur(
                                        backdrop = backdrop,
                                        shape = RectangleShape,
                                        gradient = ProgressiveBlur.Top.copy(curve = 0.5f),
                                        blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                                        colors = BlurColors(
                                            blendColors = listOf(
                                                top.yukonga.miuix.kmp.blur.BlendColorEntry(
                                                    MiuixTheme.colorScheme.surface.copy(alpha = 0.35f),
                                                ),
                                            ),
                                        ),
                                    ),
                            )
                        }
                        GlassTopAppBar(
                            title = title,
                            expandable = false,
                            progressiveBlur = false,
                            titleBlurRadius = 0.dp,
                            style = glassStyle,
                            backdrop = if (config.glassBlurEnabled) effectiveBackdrop else null,
                            backgroundAlpha = if (config.glassBlurEnabled) ({ 0f }) else ({ 1f }),
                            scrollBehavior = scrollBehavior,
                            navigationIcon = {
                                GlassIconButton(
                                    onClick = onBack,
                                    inheritTopBarMaterial = !config.glassBlurEnabled,
                                    backdrop = if (config.glassBlurEnabled) btnBackdrop else effectiveBackdrop,
                                ) {
                                    Icon(
                                        painter = rememberSymbolPainter(MiuixIcons.Symbol.Back),
                                        contentDescription = s.close,
                                        tint = MiuixTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            },
                        )
                    }
                },
            ) { innerPadding ->
                val listModifier = Modifier
                    .fillMaxSize()
                    .then(if (anyGlass) Modifier.layerBackdrop(backdrop) else Modifier)
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val cp = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding() + 10.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = innerPadding.calculateBottomPadding() + navBottom + 20.dp,
                )
                content(cp, listModifier)
            }
        }
    } else {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        CompositionLocalProvider(LocalOnRaisedSheet provides false) {
            OpuixScaffold(
                modifier = Modifier.fillMaxSize(),
                backgroundColor = OpuixTheme.colors.bg,
                contentHorizontalPadding = 0.dp,
                clipContentTopCorners = false,
                initialTopGap = 0.dp,
                topBar = {
                    ChromeTopBar(
                        title = title,
                        navigationIcon = OpuixIcons.ArrowBack,
                        navigationDescription = s.close,
                        onNavigationClick = onBack,
                    )
                },
            ) { innerPadding ->
                val cp = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = 8.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = innerPadding.calculateBottomPadding() + navBottom + 20.dp,
                )
                content(cp, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
fun SettingsGuardPage(
    config: ModuleConfig,
    controller: AppController,
    isDark: Boolean,
    s: Strings,
    onBack: () -> Unit,
) {
    val engine = config.uiEngine
    val g = config.guard
    SubpageScaffold(s.sectionPreLaunchGuard, config, isDark, s, onBack) { cp, listModifier ->
        LazyColumn(modifier = listModifier, contentPadding = cp) {
            item(key = "guard_list") {
                DualGroupCard(engine = engine) {
                    DualSwitchRow(
                        engine = engine,
                        title = s.guardEnabledTitle,
                        summary = s.guardEnabledSummary,
                        checked = g.enabled,
                        onCheckedChange = { v -> controller.updateGuard { it.copy(enabled = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.guardSystemTitle,
                        summary = s.guardSystemSummary,
                        checked = g.checkSystemSignals,
                        enabled = g.enabled,
                        onCheckedChange = { v -> controller.updateGuard { it.copy(checkSystemSignals = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.guardStrictRawTitle,
                        summary = s.guardStrictRawSummary,
                        checked = g.strictRawSystem,
                        enabled = g.enabled,
                        onCheckedChange = { v -> controller.updateGuard { it.copy(strictRawSystem = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.guardExitIpTitle,
                        summary = s.guardExitIpSummary,
                        checked = g.checkExitIp,
                        enabled = g.enabled,
                        onCheckedChange = { v -> controller.updateGuard { it.copy(checkExitIp = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.guardRiskyIpTitle,
                        summary = s.guardRiskyIpSummary,
                        checked = g.blockRiskyIp,
                        enabled = g.enabled && g.checkExitIp,
                        onCheckedChange = { v -> controller.updateGuard { it.copy(blockRiskyIp = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.guardMismatchIpTitle,
                        summary = s.guardMismatchIpSummary,
                        checked = g.blockMismatchIp,
                        enabled = g.enabled && g.checkExitIp,
                        onCheckedChange = { v -> controller.updateGuard { it.copy(blockMismatchIp = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.guardNonTunProxyTitle,
                        summary = s.guardNonTunProxySummary,
                        checked = g.blockNonTunHttpProxy,
                        enabled = g.enabled,
                        onCheckedChange = { v -> controller.updateGuard { it.copy(blockNonTunHttpProxy = v) } },
                    )
                    DualArrowRow(
                        engine = engine,
                        title = s.guardCountriesTitle,
                        summary = Identifiers.formatCountryList(g.normalizedBlockedCountries, s.isEn).ifBlank { s.disabledLabel },
                        onClick = { controller.showGuardCountriesDialog = true },
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsHooksPage(
    config: ModuleConfig,
    controller: AppController,
    isDark: Boolean,
    s: Strings,
    onBack: () -> Unit,
) {
    val engine = config.uiEngine
    val features = config.features
    val driftSecOptions = listOf(1, 2, 3, 5, 10, 15, 30)
    val driftMeterOptions = listOf(2, 5, 10, 15, 25, 50)
    val wifiCountOptions = (3..12).toList()

    SubpageScaffold(s.sectionHookGroups, config, isDark, s, onBack) { cp, listModifier ->
        LazyColumn(modifier = listModifier, contentPadding = cp) {
            item(key = "hooks_list") {
                DualGroupCard(engine = engine) {
                    DualSwitchRow(
                        engine = engine,
                        title = s.hookTelephonyTitle,
                        summary = s.hookTelephonySummary,
                        checked = features.telephony,
                        enabled = config.masterEnabled,
                        onCheckedChange = { v -> controller.updateFeatures { it.copy(telephony = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.hookTimezoneTitle,
                        summary = s.hookTimezoneSummary,
                        checked = features.timezone,
                        enabled = config.masterEnabled,
                        onCheckedChange = { v -> controller.updateFeatures { it.copy(timezone = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.hookLocaleTitle,
                        summary = s.hookLocaleSummary,
                        checked = features.locale,
                        enabled = config.masterEnabled,
                        onCheckedChange = { v -> controller.updateFeatures { it.copy(locale = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.hookLocationTitle,
                        summary = s.hookLocationSummary,
                        checked = features.location,
                        enabled = config.masterEnabled,
                        onCheckedChange = { v -> controller.updateFeatures { it.copy(location = v) } },
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.hookDriftTitle,
                        summary = s.hookDriftSummary,
                        checked = features.gpsDrift,
                        enabled = config.masterEnabled && features.location,
                        onCheckedChange = { v -> controller.updateFeatures { it.copy(gpsDrift = v) } },
                    )
                    AnimatedVisibility(
                        visible = features.location && features.gpsDrift,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                    ) {
                        Column {
                            DualSegmentedSliderRow(
                                engine = engine,
                                title = s.hookDriftIntervalTitle,
                                options = driftSecOptions.map { "${it}s" },
                                selectedIndex = nearestOptionIndex(driftSecOptions, features.gpsDriftSeconds),
                                enabled = config.masterEnabled,
                                onSelectedIndexChange = { idx ->
                                    controller.updateFeatures { it.copy(gpsDriftSeconds = driftSecOptions[idx]) }
                                },
                            )
                            DualSegmentedSliderRow(
                                engine = engine,
                                title = s.hookDriftRadiusTitle,
                                options = driftMeterOptions.map { "±${it}m" },
                                selectedIndex = nearestOptionIndex(driftMeterOptions, features.gpsDriftMeters),
                                enabled = config.masterEnabled,
                                onSelectedIndexChange = { idx ->
                                    controller.updateFeatures { it.copy(gpsDriftMeters = driftMeterOptions[idx]) }
                                },
                            )
                        }
                    }
                    DualSwitchRow(
                        engine = engine,
                        title = s.hookWifiTitle,
                        summary = s.hookWifiSummary,
                        checked = features.wifiSanitize,
                        enabled = config.masterEnabled,
                        onCheckedChange = { v -> controller.updateFeatures { it.copy(wifiSanitize = v) } },
                    )
                    AnimatedVisibility(
                        visible = features.wifiSanitize,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                    ) {
                        Column {
                            DualSwitchRow(
                                engine = engine,
                                title = s.hookFakeWifiTitle,
                                summary = s.hookFakeWifiSummary,
                                checked = features.fakeNearbyWifi,
                                enabled = config.masterEnabled,
                                onCheckedChange = { v -> controller.updateFeatures { it.copy(fakeNearbyWifi = v) } },
                            )
                            AnimatedVisibility(
                                visible = features.fakeNearbyWifi,
                                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                                exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                            ) {
                                Column {
                                    DualSegmentedSliderRow(
                                        engine = engine,
                                        title = s.nearbyWifiCountTitle,
                                        options = wifiCountOptions.map { "$it APs" },
                                        selectedIndex = nearestOptionIndex(wifiCountOptions, features.nearbyWifiCount),
                                        enabled = config.masterEnabled,
                                        onSelectedIndexChange = { idx ->
                                            controller.updateFeatures { it.copy(nearbyWifiCount = wifiCountOptions[idx]) }
                                        },
                                    )
                                    val eff = config.effectiveFor(ModuleConfig.RECOMMENDED_PACKAGE)
                                    val firstSsid = Identifiers.generateNearbyWifi(
                                        eff.region.iso,
                                        eff.region.city,
                                        eff.wifiSeed,
                                        1,
                                    ).firstOrNull()?.ssid.orEmpty()
                                    DualArrowRow(
                                        engine = engine,
                                        title = s.wifiViewRowTitle,
                                        summary = if (firstSsid.isNotBlank()) "$firstSsid · ${features.nearbyWifiCount} APs" else "${features.nearbyWifiCount} APs",
                                        onClick = { controller.showWifiPreviewDialog = true },
                                    )
                                }
                            }
                        }
                    }
                    DualSwitchRow(
                        engine = engine,
                        title = s.hookUnmeteredTitle,
                        summary = s.hookUnmeteredSummary,
                        checked = features.unmeteredNetwork,
                        enabled = config.masterEnabled,
                        onCheckedChange = { v -> controller.updateFeatures { it.copy(unmeteredNetwork = v) } },
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsIdentityPage(
    config: ModuleConfig,
    controller: AppController,
    isDark: Boolean,
    s: Strings,
    onBack: () -> Unit,
) {
    val engine = config.uiEngine
    val features = config.features
    val allDevices = config.allDevices
    val deviceLabels = listOf(s.deviceAutoMatch) + allDevices.map { d ->
        if (d.custom) "${d.displayName} (${s.customTag})" else d.displayName
    }
    val selectedDeviceIdx = if (config.activeDeviceId.isBlank()) {
        0
    } else {
        (allDevices.indexOfFirst { it.id == config.activeDeviceId } + 1).coerceAtLeast(0)
    }
    val effective = config.effectiveFor(ModuleConfig.RECOMMENDED_PACKAGE)

    SubpageScaffold(s.sectionIdentity, config, isDark, s, onBack) { cp, listModifier ->
        LazyColumn(modifier = listModifier, contentPadding = cp) {
            item(key = "identity_build") {
                DualGroupCard(engine = engine) {
                    DualSwitchRow(
                        engine = engine,
                        title = s.hookBuildTitle,
                        summary = s.hookBuildSummary,
                        checked = features.deviceBuild,
                        enabled = config.masterEnabled,
                        onCheckedChange = { v -> controller.updateFeatures { it.copy(deviceBuild = v) } },
                    )
                    AnimatedVisibility(
                        visible = features.deviceBuild,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                    ) {
                        Column {
                            DualDropdownRow(
                                engine = engine,
                                title = s.deviceModelTitle,
                                items = deviceLabels,
                                selectedIndex = selectedDeviceIdx,
                                wide = true,
                                onSelectedIndexChange = { idx ->
                                    val nextId = if (idx <= 0) "" else allDevices[idx - 1].id
                                    controller.setActiveDevice(nextId)
                                },
                            )
                            DeviceModelPreviewPanel(
                                engine = engine,
                                device = effective.device,
                                isAutoMatched = config.activeDeviceId.isBlank(),
                                activeRegionLabel = effective.region.displayLabel(s.isEn),
                                s = s,
                                installSalt = config.customAndroidIdSeed,
                            )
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
                    }
                }
            }
            item(key = "identity_android_id") {
                DualGroupCard(engine = engine) {
                    DualSwitchRow(
                        engine = engine,
                        title = s.hookAndroidIdTitle,
                        summary = s.hookAndroidIdSummary,
                        checked = features.androidId,
                        enabled = config.masterEnabled,
                        onCheckedChange = { v -> controller.updateFeatures { it.copy(androidId = v) } },
                    )
                    AnimatedVisibility(
                        visible = features.androidId,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                    ) {
                        val seedLabel = config.customAndroidIdSeed.ifBlank { s.androidIdSeedAuto }
                        val derivedId = Identifiers.deriveAndroidId(effective.androidIdSeed)
                        DualArrowRow(
                            engine = engine,
                            title = s.androidIdSeedTitle,
                            summary = "$seedLabel · $derivedId",
                            onClick = { controller.showSeedDialog = true },
                        )
                    }
                }
            }
        }
    }
}

private fun nearestOptionIndex(options: List<Int>, value: Int): Int {
    if (options.isEmpty()) return 0
    val exact = options.indexOf(value)
    if (exact >= 0) return exact
    return options.indices.minByOrNull { abs(options[it] - value) } ?: 0
}

@Composable
private fun DeviceModelPreviewPanel(
    engine: UiEngine,
    device: BuildFingerprint,
    isAutoMatched: Boolean,
    activeRegionLabel: String,
    s: Strings,
    installSalt: String = "",
) {
    val containerBg = if (engine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.surfaceContainerHigh
    } else {
        OpuixTheme.colors.surfaceControl
    }
    val primaryColor = if (engine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.primary
    } else {
        OpuixTheme.colors.accent
    }
    val secondaryColor = if (engine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.onSurfaceVariantSummary
    } else {
        OpuixTheme.colors.textSecondary
    }
    val primaryTextColor = if (engine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.onBackground
    } else {
        OpuixTheme.colors.textPrimary
    }
    val badgeBg = if (engine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.primaryContainer
    } else {
        OpuixTheme.colors.accentContainer
    }
    val badgeFg = if (engine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.onPrimaryContainer
    } else {
        OpuixTheme.colors.accent
    }

    val modeTag = when {
        isAutoMatched -> "${s.deviceAutoMatch} · $activeRegionLabel"
        device.custom -> s.customTag
        else -> device.displayName
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (engine == UiEngine.MIUIX) {
                Text(
                    text = s.devicePreviewTitle,
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryColor,
                )
            } else {
                OpuixText(
                    text = s.devicePreviewTitle,
                    style = OpuixTheme.typography.caption,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryColor,
                )
            }
            DualBadge(
                engine = engine,
                text = modeTag,
                containerColor = badgeBg,
                contentColor = badgeFg,
            )
        }

        if (isAutoMatched || device.custom) {
            if (engine == UiEngine.MIUIX) {
                Text(
                    text = device.displayName,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryTextColor,
                )
            } else {
                OpuixText(
                    text = device.displayName,
                    style = OpuixTheme.typography.bodyMediumEmphasized,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryTextColor,
                )
            }
        }

        DeviceSpecGridContent(
            engine = engine,
            device = device,
            s = s,
            secondaryColor = secondaryColor,
            primaryTextColor = primaryTextColor,
            showMediaDrm = false,
            context = LocalContext.current,
            installSalt = installSalt,
        )
    }
}

@Composable
private fun DeviceParamCell(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        OpuixText(
            text = label,
            fontSize = 11.sp,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        OpuixText(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            style = OpuixTheme.typography.code.copy(fontSize = 13.sp),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ThemeModeCardSelector(
    engine: UiEngine,
    isDark: Boolean,
    monetEnabled: Boolean,
    lightLabel: String,
    darkLabel: String,
    onSelectLight: () -> Unit,
    onSelectDark: () -> Unit,
) {
    val primary = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else OpuixTheme.colors.accent
    val primaryContainer = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primaryContainer else OpuixTheme.colors.accentContainer
    val onSurface = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else OpuixTheme.colors.textPrimary

    @Composable
    fun PreviewCard(
        darkCard: Boolean,
        selected: Boolean,
        label: String,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val cardBrush = if (monetEnabled) {
            val c = if (darkCard) Color(0xFF141011) else Color(0xFFFFF9F9)
            Brush.verticalGradient(listOf(c, c))
        } else {
            Brush.verticalGradient(
                if (darkCard) listOf(Color(0xFF3876F6), Color(0xFF4FB0F9))
                else listOf(Color(0xFF3E7BFA), Color(0xFF56B7FF)),
            )
        }
        val pillTopBg = if (monetEnabled) {
            if (darkCard) primary.copy(alpha = 0.28f) else primaryContainer
        } else {
            if (darkCard) Color(0xFF1F4E8C).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.28f)
        }
        val pillBottomBg = if (monetEnabled) {
            if (darkCard) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
        } else {
            if (darkCard) Color(0xFF1F4E8C).copy(alpha = 0.48f) else Color.White.copy(alpha = 0.22f)
        }
        val linePrimary = if (monetEnabled) {
            if (darkCard) Color.White.copy(alpha = 0.80f) else Color(0xFF3E2C30)
        } else {
            Color.White.copy(alpha = if (darkCard) 0.72f else 0.86f)
        }
        val lineSecondary = linePrimary.copy(alpha = 0.55f)

        val innerPad by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (selected) 4.dp else 0.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "themeCardInnerPad",
        )
        val borderAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = androidx.compose.animation.core.tween(220),
            label = "themeCardBorderAlpha",
        )
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.5.dp, primary.copy(alpha = borderAlpha), RoundedCornerShape(24.dp))
                    .padding(innerPad)
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBrush)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(pillTopBg)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(Modifier.fillMaxWidth(0.86f).height(4.5.dp).clip(CircleShape).background(linePrimary))
                        Box(Modifier.fillMaxWidth(0.58f).height(4.5.dp).clip(CircleShape).background(lineSecondary))
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(pillBottomBg)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(Modifier.fillMaxWidth(0.86f).height(4.5.dp).clip(CircleShape).background(linePrimary))
                        Box(Modifier.fillMaxWidth(0.58f).height(4.5.dp).clip(CircleShape).background(lineSecondary))
                    }
                }
            }
            if (engine == UiEngine.MIUIX) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) primary else onSurface,
                )
            } else {
                OpuixText(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) primary else onSurface,
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (engine == UiEngine.MIUIX) 12.dp else 16.dp)
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PreviewCard(
            darkCard = false,
            selected = !isDark,
            label = lightLabel,
            onClick = onSelectLight,
            modifier = Modifier.weight(1f),
        )
        PreviewCard(
            darkCard = true,
            selected = isDark,
            label = darkLabel,
            onClick = onSelectDark,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun SettingsThemePage(
    config: ModuleConfig,
    controller: AppController,
    isDark: Boolean,
    s: Strings,
    onBack: () -> Unit,
) {
    val engine = config.uiEngine
    val revealController = LocalThemeRevealController.current
    SubpageScaffold(s.themeSettingsTitle, config, isDark, s, onBack) { cp, listModifier ->
        LazyColumn(modifier = listModifier, contentPadding = cp) {
            if (engine == UiEngine.MIUIX) {
                item(key = "theme_mode_cards") {
                    ThemeModeCardSelector(
                        engine = engine,
                        isDark = isDark,
                        monetEnabled = config.monetEnabled,
                        lightLabel = s.themeLight,
                        darkLabel = s.themeDark,
                        onSelectLight = { controller.setThemeMode(ThemeMode.LIGHT) },
                        onSelectDark = { controller.setThemeMode(ThemeMode.DARK) },
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
            item(key = "theme_list") {
                DualGroupCard(engine = engine) {
                    if (engine == UiEngine.MIUIX) {
                        DualSwitchRow(
                            engine = engine,
                            title = s.themeSystem,
                            checked = config.themeMode == ThemeMode.SYSTEM,
                            onCheckedChange = { follow ->
                                controller.setThemeMode(
                                    if (follow) ThemeMode.SYSTEM
                                    else if (isDark) ThemeMode.DARK else ThemeMode.LIGHT,
                                )
                            },
                        )
                    } else {
                        val colorModeIdx = when (config.themeMode) {
                            ThemeMode.LIGHT -> 0
                            ThemeMode.DARK -> 1
                            ThemeMode.SYSTEM -> 2
                        }
                        ColorModeSelector(
                            selectedMode = colorModeIdx,
                            onModeSelected = { idx ->
                                revealController.requestOrigin(null)
                                controller.setThemeMode(
                                    when (idx) {
                                        0 -> ThemeMode.LIGHT
                                        1 -> ThemeMode.DARK
                                        else -> ThemeMode.SYSTEM
                                    },
                                )
                            },
                            title = s.themeModeTitle,
                            position = null,
                            onModeSelectedWithOrigin = { idx, origin ->
                                revealController.requestOrigin(origin)
                                controller.setThemeMode(
                                    when (idx) {
                                        0 -> ThemeMode.LIGHT
                                        1 -> ThemeMode.DARK
                                        else -> ThemeMode.SYSTEM
                                    },
                                )
                            },
                        )
                    }
                    // Dynamic Weblate language selector (Follow System + packaged locales)
                    val localeOptions = remember(s.languageFollowSystem) {
                        AppLocales.buildOptions(s.languageFollowSystem)
                    }
                    val activeLocaleTag = AppLocales.effectiveTag(config.languageTag, config.language)
                    val selectedLocaleIdx = localeOptions
                        .indexOfFirst { it.tag.equals(activeLocaleTag, ignoreCase = true) }
                        .let { if (it >= 0) it else 0 }
                    DualDropdownRow(
                        engine = engine,
                        title = s.languageTitle,
                        items = localeOptions.map { it.label },
                        selectedIndex = selectedLocaleIdx,
                        onSelectedIndexChange = { idx ->
                            localeOptions.getOrNull(idx)?.let { controller.setLanguageTag(it.tag) }
                        },
                    )
                    DualDropdownRow(
                        engine = engine,
                        title = s.uiEngineTitle,
                        items = listOf(s.uiEngineMiuix, s.uiEngineOpuix),
                        selectedIndex = if (config.uiEngine == UiEngine.MIUIX) 0 else 1,
                        onSelectedIndexChange = { idx ->
                            controller.setUiEngine(if (idx == 0) UiEngine.MIUIX else UiEngine.OPUIX)
                        },
                    )
                    if (config.uiEngine == UiEngine.MIUIX) {
                        DualSwitchRow(
                            engine = engine,
                            title = s.liquidGlassTitle,
                            summary = s.liquidGlassSummary,
                            checked = config.liquidGlassEnabled,
                            onCheckedChange = controller::setLiquidGlassEnabled,
                        )
                        DualSwitchRow(
                            engine = engine,
                            title = s.glassBlurTitle,
                            summary = s.glassBlurSummary,
                            checked = config.glassBlurEnabled,
                            onCheckedChange = controller::setGlassBlurEnabled,
                        )
                    }
                    DualSwitchRow(
                        engine = engine,
                        title = s.showNavBadgeTitle,
                        summary = s.showNavBadgeSummary,
                        checked = config.showNavBadge,
                        onCheckedChange = controller::setShowNavBadge,
                    )
                    DualSwitchRow(
                        engine = engine,
                        title = s.monetTitle,
                        summary = s.monetSummary,
                        checked = config.monetEnabled,
                        onCheckedChange = controller::setMonetEnabled,
                    )
                    AnimatedVisibility(
                        visible = config.monetEnabled,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
                    ) {
                        Column {
                            DualDropdownRow(
                                engine = engine,
                                title = s.seedColorTitle,
                                items = s.seedNames,
                                selectedIndex = config.seedColorIndex,
                                onSelectedIndexChange = controller::setSeedColorIndex,
                            )
                            DualDropdownRow(
                                engine = engine,
                                title = s.paletteStyleTitle,
                                items = s.paletteStyleNames,
                                selectedIndex = config.paletteStyleIndex,
                                onSelectedIndexChange = controller::setPaletteStyleIndex,
                            )
                            DualDropdownRow(
                                engine = engine,
                                title = s.colorSpecTitle,
                                summary = s.colorSpecSummary,
                                items = listOf("Spec 2021", "Spec 2025"),
                                selectedIndex = config.colorSpecIndex,
                                onSelectedIndexChange = controller::setColorSpecIndex,
                            )
                        }
                    }
                    val pbIdx = PredictiveBackStyle.entries.indexOf(config.predictiveBackStyle).coerceAtLeast(1)
                    DualDropdownRow(
                        engine = engine,
                        title = s.predictiveBackTitle,
                        summary = s.predictiveBackSummary,
                        items = s.pbNames,
                        selectedIndex = pbIdx,
                        onSelectedIndexChange = { idx ->
                            controller.setPredictiveBackStyle(PredictiveBackStyle.entries[idx])
                        },
                    )
                }
            }
        }
    }
}

/**
 * Strictly aligned to InstallerX Revived's MiuixAboutPage:
 * - Animated AGSL BgEffectBackground (API 33+)
 * - Backgroundless SVG icon colored via dynamic theme / textureBlur mask
 * - Scrolling header fade/scale & compact glass top bar
 * - About Card (Source Code, Open Source Licenses, Get Updates modal sheet with GitHub & Telegram t.me/NL8525)
 * - Debug Card (Save Log File toggle & animated Export Logs item)
 */
@OptIn(ExperimentalScrollBarApi::class)
@Composable
fun SettingsAboutPage(
    config: ModuleConfig,
    controller: AppController,
    isDark: Boolean,
    isWide: Boolean,
    s: Strings,
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
    onExportLogsClick: () -> Unit,
) {
    val engine = config.uiEngine
    val layoutDirection = LocalLayoutDirection.current
    val lazyListState = rememberLazyListState()
    var logoHeightPx by remember { mutableIntStateOf(0) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var prevFileLogging by remember { mutableStateOf(config.enableFileLogging) }
    LaunchedEffect(config.enableFileLogging) {
        if (config.enableFileLogging && !prevFileLogging) {
            delay(120L)
            lazyListState.animateScrollToItem(index = 1, scrollOffset = Int.MAX_VALUE / 4)
        }
        prevFileLogging = config.enableFileLogging
    }
    val scrollProgress by remember {
        derivedStateOf {
            if (logoHeightPx <= 0) 0f
            else if (lazyListState.firstVisibleItemIndex > 0) 1f
            else (lazyListState.firstVisibleItemScrollOffset.toFloat() / logoHeightPx).coerceIn(0f, 1f)
        }
    }

    val blurSupported = engine == UiEngine.MIUIX && config.glassBlurEnabled && isRuntimeShaderSupported()
    val backdrop = if (blurSupported) rememberLayerBackdrop() else null
    val topBarBackdrop = if (blurSupported) rememberLayerBackdrop() else null
    val surface = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.surface else OpuixTheme.colors.bg
    val primary = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else OpuixTheme.colors.accent
    val onSurface = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else OpuixTheme.colors.textPrimary
    val onSurfaceSub = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurfaceVariantSummary else OpuixTheme.colors.textSecondary
    val logoBlend = remember(isDark) { AboutBlendTokens.logoBlend(isDark) }
    val cardBlend = remember(isDark) {
        if (isDark) AboutBlendTokens.OverlayExtraThinDark else AboutBlendTokens.PuredRegularLight
    }

    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    var logoHeightDp by remember { mutableStateOf(300.dp) }
    var versionHeightDp by remember { mutableStateOf(24.dp) }
    val overlayHandle = rememberAboutOverlayHandle()

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = surface,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surface.copy(alpha = (scrollProgress * 1.25f).coerceIn(0f, 1f)))
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
                        .height(MiuixTopAppBarDefaults.CollapsedHeight),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(MiuixTopAppBarDefaults.SmallTopAppBarCenterHeight),
                    ) {
                        if (engine == UiEngine.MIUIX) {
                            GlassIconButton(
                                onClick = onBack,
                                backdrop = topBarBackdrop,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = MiuixTopAppBarDefaults.NavigationIconPadding),
                            ) {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Back),
                                    contentDescription = s.close,
                                    tint = onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = s.aboutShortTitle,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = MiuixTopAppBarDefaults.NavigationIconPadding * 2 + GlassTopAppBarDefaults.ButtonSize)
                                    .graphicsLayer { alpha = scrollProgress },
                                color = onSurface,
                                fontSize = MiuixTheme.textStyles.title3.fontSize,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            CircularIconButton(
                                icon = OpuixIcons.ArrowBack,
                                onClick = onBack,
                                contentDescription = s.close,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 12.dp),
                            )
                            OpuixText(
                                text = s.aboutShortTitle,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 72.dp)
                                    .graphicsLayer { alpha = scrollProgress },
                                color = onSurface,
                                style = OpuixTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(onSurface.copy(alpha = 0.08f * scrollProgress)),
                )
            }
        },
    ) { innerPadding ->
        val listContentPadding = PaddingValues(
            start = horizontalSafe.calculateStartPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            end = horizontalSafe.calculateEndPadding(layoutDirection),
            bottom = innerPadding.calculateBottomPadding() + navBottom,
        )
        val minCardsHeightDp = (
            with(density) { viewportHeightPx.toDp() } -
                listContentPadding.calculateTopPadding() -
                listContentPadding.calculateBottomPadding()
            ).coerceAtLeast(0.dp)
        val logoPaddingTop = innerPadding.calculateTopPadding() + 40.dp

        Box(modifier = Modifier.fillMaxSize().then(topBarBackdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier)) {
            BgEffectBackground(
                isDark = isDark,
                isWide = isWide,
                dynamicBackground = true,
                paletteOverride = overlayHandle.paletteOverride(isDark),
                modifier = Modifier.fillMaxSize(),
                bgModifier = backdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier,
                alpha = { 1f - scrollProgress },
            ) {
                // Sticky animated SVG logo + title + version header (InstallerX-Revived MiuixAboutPage layout)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = logoPaddingTop + 52.dp,
                            start = listContentPadding.calculateStartPadding(layoutDirection),
                            end = listContentPadding.calculateEndPadding(layoutDirection),
                        )
                        .onSizeChanged { size -> with(density) { logoHeightDp = size.height.toDp() } },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(88.dp)
                            .graphicsLayer {
                                val p = ((scrollProgress - 0.35f) / 0.15f).coerceIn(0f, 1f)
                                alpha = 1f - p
                                scaleX = 1f - p * 0.05f
                                scaleY = 1f - p * 0.05f
                            },
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = s.appName,
                            colorFilter = ColorFilter.tint(primary),
                            modifier = Modifier
                                .requiredSize(160.dp)
                                .then(
                                    if (backdrop != null) {
                                        Modifier.textureBlur(
                                            backdrop = backdrop,
                                            shape = RoundedCornerShape(16.dp),
                                            blurRadius = 200f,
                                            noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                            colors = BlurColors(blendColors = logoBlend),
                                            contentBlendMode = BlendMode.DstIn,
                                            enabled = true,
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                    if (engine == UiEngine.MIUIX) {
                        Text(
                            modifier = Modifier
                                .padding(top = 12.dp, bottom = 5.dp)
                                .graphicsLayer {
                                    val p = ((scrollProgress - 0.20f) / 0.15f).coerceIn(0f, 1f)
                                    alpha = 1f - p
                                    scaleX = 1f - p * 0.05f
                                    scaleY = 1f - p * 0.05f
                                }
                                .then(
                                    if (backdrop != null) {
                                        Modifier.textureBlur(
                                            backdrop = backdrop,
                                            shape = RoundedCornerShape(16.dp),
                                            blurRadius = 150f,
                                            noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                            colors = BlurColors(blendColors = logoBlend),
                                            contentBlendMode = BlendMode.DstIn,
                                            enabled = true,
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                            text = s.appName,
                            color = primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 35.sp,
                        )
                        Text(
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .onSizeChanged { size -> with(density) { versionHeightDp = size.height.toDp() } }
                                .graphicsLayer {
                                    val p = ((scrollProgress - 0.05f) / 0.15f).coerceIn(0f, 1f)
                                    alpha = 1f - p
                                    scaleX = 1f - p * 0.05f
                                    scaleY = 1f - p * 0.05f
                                },
                            color = onSurfaceSub,
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        OpuixText(
                            modifier = Modifier
                                .padding(top = 12.dp, bottom = 5.dp)
                                .graphicsLayer {
                                    val p = ((scrollProgress - 0.20f) / 0.15f).coerceIn(0f, 1f)
                                    alpha = 1f - p
                                    scaleX = 1f - p * 0.05f
                                    scaleY = 1f - p * 0.05f
                                },
                            text = s.appName,
                            style = OpuixTheme.typography.displaySerif.copy(fontSize = 36.sp, lineHeight = 42.sp),
                            color = primary,
                        )
                        OpuixText(
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .onSizeChanged { size -> with(density) { versionHeightDp = size.height.toDp() } }
                                .graphicsLayer {
                                    val p = ((scrollProgress - 0.05f) / 0.15f).coerceIn(0f, 1f)
                                    alpha = 1f - p
                                    scaleX = 1f - p * 0.05f
                                    scaleY = 1f - p * 0.05f
                                },
                            color = onSurfaceSub,
                            style = OpuixTheme.typography.code.copy(fontSize = 13.sp),
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Scrollable About + Debug cards (no unbound MiuixScrollBehavior consuming upward drags)
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewportHeightPx = it.height }
                        .scrollEndHaptic()
                        .overScrollVertical(),
                    contentPadding = listContentPadding,
                    overscrollEffect = null,
                ) {
                    item(key = "logo_spacer") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(logoHeightDp + 52.dp + (logoPaddingTop - listContentPadding.calculateTopPadding()) + 126.dp)
                                .onSizeChanged { logoHeightPx = it.height },
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 80.dp)
                                    .size(112.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        overlayHandle.onPrimaryTap()
                                    },
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = (84.dp + logoHeightDp - versionHeightDp).coerceAtLeast(194.dp))
                                    .width(220.dp)
                                    .height(versionHeightDp + 16.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        overlayHandle.onSecondaryTap()
                                    },
                            )
                        }
                    }
                    item(key = "about_cards") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = minCardsHeightDp)
                                .padding(bottom = 20.dp),
                        ) {
                            val updateSummary = when {
                                controller.updateChecking -> s.updateChecking
                                controller.updateResult is UpdateCheckResult.Available ->
                                    s.updateAvailableSummary((controller.updateResult as UpdateCheckResult.Available).latestTag)
                                controller.updateResult is UpdateCheckResult.UpToDate ->
                                    s.updateUpToDate((controller.updateResult as UpdateCheckResult.UpToDate).latestTag)
                                controller.updateResult is UpdateCheckResult.Error ->
                                    s.updateFailed((controller.updateResult as UpdateCheckResult.Error).message)
                                else -> s.aboutReleasesSummary
                            }
                            if (engine == UiEngine.MIUIX) {
                                SmallTitle(s.aboutHeaderSection)
                                val cardModifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp)
                                    .then(
                                        if (backdrop != null) {
                                            Modifier.textureBlur(
                                                backdrop = backdrop,
                                                shape = RoundedCornerShape(16.dp),
                                                blurRadius = 60f,
                                                noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                                colors = BlurColors(blendColors = cardBlend),
                                                enabled = true,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                val cardColors = CardDefaults.defaultColors(
                                    if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer,
                                    Color.Transparent,
                                )
                                Card(modifier = cardModifier, cornerRadius = 16.dp, colors = cardColors) {
                                    DualArrowRow(
                                        engine = UiEngine.MIUIX,
                                        title = s.aboutSourceTitle,
                                        summary = s.aboutSourceSummary,
                                        onClick = { controller.openUrl("https://github.com/ShintoKosei/Opusetta") },
                                    )
                                    DualArrowRow(
                                        engine = UiEngine.MIUIX,
                                        title = s.aboutTranslateTitle,
                                        summary = s.aboutTranslateSummary,
                                        onClick = { controller.openUrl(AppLocales.WEBLATE_ENGAGE_URL) },
                                    )
                                    DualArrowRow(
                                        engine = UiEngine.MIUIX,
                                        title = s.aboutLicensesTitle,
                                        summary = s.aboutLicensesSummary,
                                        onClick = onOpenLicenses,
                                    )
                                    DualSwitchRow(
                                        engine = UiEngine.MIUIX,
                                        title = s.autoCheckUpdatesTitle,
                                        summary = s.autoCheckUpdatesSummary,
                                        checked = config.autoCheckUpdates,
                                        onCheckedChange = controller::setAutoCheckUpdates,
                                    )
                                    DualArrowRow(
                                        engine = UiEngine.MIUIX,
                                        title = s.aboutReleasesTitle,
                                        summary = updateSummary,
                                        showDotBadge = controller.updateResult is UpdateCheckResult.Available,
                                        onClick = {
                                            controller.showUpdateSheet = true
                                            controller.probeUpdateMirrors()
                                            controller.checkForUpdates(force = true)
                                        },
                                    )
                                }

                                SmallTitle(s.sectionDebug)
                                Card(modifier = cardModifier, cornerRadius = 16.dp, colors = cardColors) {
                                    DualSwitchRow(
                                        engine = UiEngine.MIUIX,
                                        title = s.usageDiagnosticsTitle,
                                        summary = s.usageDiagnosticsSummary,
                                        checked = config.usageDiagnosticsEnabled,
                                        onCheckedChange = controller::setUsageDiagnosticsEnabled,
                                    )
                                    DualSwitchRow(
                                        engine = UiEngine.MIUIX,
                                        title = s.saveLogsTitle,
                                        summary = s.saveLogsSummary,
                                        checked = config.enableFileLogging,
                                        onCheckedChange = controller::setEnableFileLogging,
                                    )
                                    AnimatedVisibility(
                                        visible = config.enableFileLogging,
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut() + shrinkVertically(),
                                    ) {
                                        DualArrowRow(
                                            engine = UiEngine.MIUIX,
                                            title = s.exportLogsTitle,
                                            summary = s.exportLogsSummary,
                                            onClick = onExportLogsClick,
                                        )
                                    }
                                }
                            } else {
                                CompositionLocalProvider(LocalOnRaisedSheet provides false) {
                                    DualSectionTitle(engine = engine, text = s.aboutHeaderSection)
                                    DualGroupCard(engine = engine) {
                                        DualArrowRow(
                                            engine = engine,
                                            title = s.aboutSourceTitle,
                                            summary = s.aboutSourceSummary,
                                            onClick = { controller.openUrl("https://github.com/ShintoKosei/Opusetta") },
                                        )
                                        DualArrowRow(
                                            engine = engine,
                                            title = s.aboutTranslateTitle,
                                            summary = s.aboutTranslateSummary,
                                            onClick = { controller.openUrl(AppLocales.WEBLATE_ENGAGE_URL) },
                                        )
                                        DualArrowRow(
                                            engine = engine,
                                            title = s.aboutLicensesTitle,
                                            summary = s.aboutLicensesSummary,
                                            onClick = onOpenLicenses,
                                        )
                                        DualSwitchRow(
                                            engine = engine,
                                            title = s.autoCheckUpdatesTitle,
                                            summary = s.autoCheckUpdatesSummary,
                                            checked = config.autoCheckUpdates,
                                            onCheckedChange = controller::setAutoCheckUpdates,
                                        )
                                        DualArrowRow(
                                            engine = engine,
                                            title = s.aboutReleasesTitle,
                                            summary = updateSummary,
                                            showDotBadge = controller.updateResult is UpdateCheckResult.Available,
                                            onClick = {
                                                controller.showUpdateSheet = true
                                                controller.probeUpdateMirrors()
                                                controller.checkForUpdates(force = true)
                                            },
                                        )
                                    }

                                    DualSectionTitle(engine = engine, text = s.sectionDebug)
                                    DualGroupCard(engine = engine) {
                                        DualSwitchRow(
                                            engine = engine,
                                            title = s.usageDiagnosticsTitle,
                                            summary = s.usageDiagnosticsSummary,
                                            checked = config.usageDiagnosticsEnabled,
                                            onCheckedChange = controller::setUsageDiagnosticsEnabled,
                                        )
                                        DualSwitchRow(
                                            engine = engine,
                                            title = s.saveLogsTitle,
                                            summary = s.saveLogsSummary,
                                            checked = config.enableFileLogging,
                                            onCheckedChange = controller::setEnableFileLogging,
                                        )
                                        AnimatedVisibility(
                                            visible = config.enableFileLogging,
                                            enter = fadeIn() + expandVertically(),
                                            exit = fadeOut() + shrinkVertically(),
                                        ) {
                                            DualArrowRow(
                                                engine = engine,
                                                title = s.exportLogsTitle,
                                                summary = s.exportLogsSummary,
                                                onClick = onExportLogsClick,
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                if (engine == UiEngine.MIUIX) {
                    VerticalScrollBar(
                        adapter = rememberScrollBarAdapter(lazyListState),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight(),
                        trackPadding = listContentPadding,
                    )
                }
            }
        }
    }

        with(overlayHandle) {
            Render(
                isDark = isDark,
                s = s,
                controller = controller,
            )
        }
    }
}

@Composable
internal fun AboutUpdateDialog(
    engine: UiEngine,
    liquidGlass: Boolean,
    show: Boolean,
    checking: Boolean,
    result: UpdateCheckResult?,
    preferredMirrorId: String,
    mirrorPings: Map<UpdateMirror, MirrorPingState>,
    mirrorPinging: Boolean,
    downloadState: UpdateDownloadState,
    forceUpdate: Boolean = false,
    s: Strings,
    onDismiss: () -> Unit,
    onRecheck: () -> Unit,
    onProbeMirrors: () -> Unit,
    onSelectMirror: (UpdateMirror) -> Unit,
    onDownloadOrInstall: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onExitApp: () -> Unit = {},
) {
    LaunchedEffect(show) {
        if (show) {
            if (mirrorPings.isEmpty()) onProbeMirrors()
            if (!checking && result == null) onRecheck()
        }
    }
    val statusColors = LocalStatusColors.current
    val githubUrl = (result as? UpdateCheckResult.Available)?.releaseUrl
        ?: "https://github.com/ShintoKosei/Opusetta/releases"
    val avail = result as? UpdateCheckResult.Available
    val apkDownloadUrl = avail?.apkUrl
    val selectedMirror = UpdateMirror.fromId(preferredMirrorId)
    val effectiveMirror = UpdateChecker.resolveEffectiveMirror(selectedMirror, mirrorPings)
    val isDownloadingOrVerifying =
        downloadState is UpdateDownloadState.Downloading || downloadState is UpdateDownloadState.Verifying

    fun mirrorDisplayName(m: UpdateMirror): String = when (m) {
        UpdateMirror.AUTO -> s.updateMirrorAuto
        UpdateMirror.GITHUB -> s.updateMirrorGithub
        else -> m.displayHost
    }

    @Composable
    fun UpdateStatusSection() {
        if (forceUpdate) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(statusColors.warnContainer)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                if (engine == UiEngine.MIUIX) {
                    Text(
                        text = s.updateForceBanner,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusColors.warn,
                    )
                } else {
                    OpuixText(
                        text = s.updateForceBanner,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusColors.warn,
                    )
                }
            }
        }
        val statusBg = when {
            checking -> if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.secondaryVariant else OpuixTheme.colors.surfaceControl
            result is UpdateCheckResult.Available -> statusColors.okContainer
            result is UpdateCheckResult.UpToDate -> if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.secondaryVariant else OpuixTheme.colors.surfaceControl
            result is UpdateCheckResult.Error -> statusColors.warnContainer
            else -> if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.secondaryVariant else OpuixTheme.colors.surfaceControl
        }
        val statusFg = when {
            checking -> if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else OpuixTheme.colors.textPrimary
            result is UpdateCheckResult.Available -> statusColors.ok
            result is UpdateCheckResult.Error -> statusColors.warn
            else -> if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else OpuixTheme.colors.textPrimary
        }
        val primaryTint = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else OpuixTheme.colors.accent
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(statusBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (checking) {
                    OpuixCircularProgress(
                        size = 16.dp,
                        strokeWidth = 2.dp,
                        color = primaryTint,
                        trackColor = primaryTint.copy(alpha = 0.20f),
                    )
                }
                val headline = when {
                    checking -> s.updateChecking
                    result is UpdateCheckResult.Available -> {
                        val datePart = if (result.publishedDate.isNotBlank()) " · ${result.publishedDate}" else ""
                        "${s.updateAvailableSummary(result.latestTag)} (v${result.currentVersion} → ${result.latestTag}$datePart)"
                    }
                    result is UpdateCheckResult.UpToDate -> s.updateUpToDate(result.latestTag)
                    result is UpdateCheckResult.Error -> s.updateFailed(result.message)
                    else -> "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                }
                if (engine == UiEngine.MIUIX) {
                    Text(
                        text = headline,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusFg,
                    )
                } else {
                    OpuixText(
                        text = headline,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusFg,
                    )
                }
            }
            if (!checking && result is UpdateCheckResult.Available && result.notes.isNotBlank()) {
                val notesScroll = rememberScrollState()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 100.dp)
                        .verticalScroll(notesScroll),
                ) {
                    if (engine == UiEngine.MIUIX) {
                        Text(
                            text = result.notes,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    } else {
                        OpuixText(
                            text = result.notes,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = OpuixTheme.colors.textSecondary,
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun MirrorSelectorSection() {
        val labelInk = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurfaceVariantSummary else OpuixTheme.colors.textSecondary
        val primaryInk = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else OpuixTheme.colors.accent
        val rowBg = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.secondaryVariant else OpuixTheme.colors.surfaceControl
        val onInk = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else OpuixTheme.colors.textPrimary

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(rowBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (engine == UiEngine.MIUIX) {
                    Text(
                        text = "${s.updateMirrorsTitle} · ${mirrorDisplayName(effectiveMirror)}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = labelInk,
                    )
                } else {
                    OpuixText(
                        text = "${s.updateMirrorsTitle} · ${mirrorDisplayName(effectiveMirror)}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = labelInk,
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !mirrorPinging, onClick = onProbeMirrors)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (engine == UiEngine.MIUIX) {
                        Icon(
                            imageVector = MiuixCompatIcons.Refresh,
                            contentDescription = s.updateMirrorRetest,
                            tint = primaryInk,
                            modifier = Modifier.size(14.dp),
                        )
                    } else {
                        OpuixIcon(
                            imageVector = OpuixIcons.RefreshCw,
                            contentDescription = s.updateMirrorRetest,
                            tint = primaryInk,
                            size = 14.dp,
                        )
                    }
                    if (engine == UiEngine.MIUIX) {
                        Text(
                            text = s.updateMirrorRetest,
                            fontSize = 12.sp,
                            color = primaryInk,
                        )
                    } else {
                        OpuixText(
                            text = s.updateMirrorRetest,
                            fontSize = 12.sp,
                            color = primaryInk,
                        )
                    }
                }
            }
            UpdateMirror.entries.forEach { mirror ->
                val isSelected = selectedMirror == mirror
                val pingText = when (mirror) {
                    UpdateMirror.AUTO -> {
                        val ms = (mirrorPings[effectiveMirror] as? MirrorPingState.Ready)?.latencyMs
                        if (ms != null) "${effectiveMirror.displayHost} · ${ms}ms" else mirror.displayHost
                    }
                    else -> when (val p = mirrorPings[mirror]) {
                        is MirrorPingState.Ready -> "${p.latencyMs}ms"
                        MirrorPingState.Testing -> s.updateMirrorTesting
                        MirrorPingState.Failed -> s.updateMirrorFailed
                        null -> "--"
                    }
                }
                val pingColor = when (val p = if (mirror == UpdateMirror.AUTO) mirrorPings[effectiveMirror] else mirrorPings[mirror]) {
                    is MirrorPingState.Ready -> statusColors.ok
                    MirrorPingState.Failed -> statusColors.warn
                    else -> labelInk
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) primaryInk.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable(enabled = !isDownloadingOrVerifying) { onSelectMirror(mirror) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isSelected) {
                            if (engine == UiEngine.MIUIX) {
                                Icon(
                                    imageVector = MiuixCompatIcons.Check,
                                    contentDescription = null,
                                    tint = primaryInk,
                                    modifier = Modifier.size(15.dp),
                                )
                            } else {
                                OpuixIcon(
                                    imageVector = OpuixIcons.Check,
                                    contentDescription = null,
                                    tint = primaryInk,
                                    size = 15.dp,
                                )
                            }
                        }
                        if (engine == UiEngine.MIUIX) {
                            Text(
                                text = mirrorDisplayName(mirror),
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) primaryInk else onInk,
                            )
                        } else {
                            OpuixText(
                                text = mirrorDisplayName(mirror),
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) primaryInk else onInk,
                            )
                        }
                    }
                    if (engine == UiEngine.MIUIX) {
                        Text(
                            text = pingText,
                            fontSize = 11.5.sp,
                            color = pingColor,
                        )
                    } else {
                        OpuixText(
                            text = pingText,
                            fontSize = 11.5.sp,
                            tabularNums = true,
                            color = pingColor,
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun DownloadProgressSection() {
        val primaryInk = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else OpuixTheme.colors.accent
        val trackInk = primaryInk.copy(alpha = 0.18f)
        val labelInk = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else OpuixTheme.colors.textPrimary
        when (downloadState) {
            UpdateDownloadState.Idle -> Unit
            is UpdateDownloadState.Downloading -> {
                val pct = downloadState.progress?.let { "${(it * 100).toInt()}%" } ?: "…"
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (engine == UiEngine.MIUIX) {
                        Text(
                            text = "${s.updateDownloading} ($pct · ${mirrorDisplayName(downloadState.mirror)})",
                            fontSize = 12.sp,
                            color = labelInk,
                        )
                        if (downloadState.progress != null) {
                            MiuixLinearProgressIndicator(
                                progress = { downloadState.progress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            MiuixLinearProgressIndicator(
                                progress = null,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        OpuixText(
                            text = "${s.updateDownloading} ($pct · ${mirrorDisplayName(downloadState.mirror)})",
                            fontSize = 12.sp,
                            tabularNums = true,
                            color = labelInk,
                        )
                        OpuixLinearProgress(
                            progress = downloadState.progress,
                            modifier = Modifier.fillMaxWidth(),
                            color = primaryInk,
                            trackColor = trackInk,
                        )
                    }
                }
            }
            is UpdateDownloadState.Verifying -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (engine == UiEngine.MIUIX) {
                        Text(text = s.updateVerifyingSha, fontSize = 12.sp, color = labelInk)
                        MiuixLinearProgressIndicator(
                            progress = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OpuixText(text = s.updateVerifyingSha, fontSize = 12.sp, color = labelInk)
                        OpuixLinearProgress(
                            progress = null,
                            modifier = Modifier.fillMaxWidth(),
                            color = primaryInk,
                            trackColor = trackInk,
                        )
                    }
                }
            }
            is UpdateDownloadState.ReadyToInstall -> {
                val readyMsg = if (downloadState.sha256Verified) s.updateReadyInstallVerified else s.updateReadyInstall
                if (engine == UiEngine.MIUIX) {
                    Text(
                        text = readyMsg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusColors.ok,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                } else {
                    OpuixText(
                        text = readyMsg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusColors.ok,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
            is UpdateDownloadState.Failed -> {
                val msg = if (downloadState.message == "SHA256_MISMATCH") s.updateShaMismatch else s.updateFailed(downloadState.message)
                if (engine == UiEngine.MIUIX) {
                    Text(
                        text = msg,
                        fontSize = 12.5.sp,
                        color = statusColors.warn,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                } else {
                    OpuixText(
                        text = msg,
                        fontSize = 12.5.sp,
                        color = statusColors.warn,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
        }
    }

    val dialogTitle = if (forceUpdate) s.updateForceTitle else s.aboutReleasesTitle
    val downloadBtnText = if (downloadState is UpdateDownloadState.ReadyToInstall) s.updateInstallApk else s.updateDownloadAction

    @Composable
    fun RecheckCircleButton() {
        val btnBg = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.secondaryVariant else OpuixTheme.colors.surfaceControl
        val btnTint = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.primary else OpuixTheme.colors.accent
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(btnBg)
                .clickable(enabled = !checking && !isDownloadingOrVerifying, onClick = onRecheck),
            contentAlignment = Alignment.Center,
        ) {
            if (checking) {
                OpuixCircularProgress(
                    size = 16.dp,
                    strokeWidth = 2.dp,
                    color = btnTint,
                    trackColor = btnTint.copy(alpha = 0.20f),
                )
            } else if (engine == UiEngine.MIUIX) {
                Icon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Refresh),
                    contentDescription = s.updateRecheck,
                    tint = btnTint,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                OpuixIcon(
                    imageVector = OpuixIcons.RefreshCw,
                    contentDescription = s.updateRecheck,
                    tint = btnTint,
                    size = 17.dp,
                )
            }
        }
    }

    @Composable
    fun CloseCircleButton(onClick: () -> Unit) {
        val btnBg = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.secondaryVariant else OpuixTheme.colors.surfaceControl
        val btnTint = if (engine == UiEngine.MIUIX) MiuixTheme.colorScheme.onSurface else OpuixTheme.colors.textPrimary
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(btnBg)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (engine == UiEngine.MIUIX) {
                Icon(
                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Close1),
                    contentDescription = s.close,
                    tint = btnTint,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                OpuixIcon(
                    imageVector = OpuixIcons.Close,
                    contentDescription = s.close,
                    tint = btnTint,
                    size = 17.dp,
                )
            }
        }
    }

    if (show && forceUpdate) {
        BackHandler(enabled = true) {}
    }

    if (engine == UiEngine.MIUIX) {
        WindowDialog(
            show = show,
            onDismissRequest = { if (!forceUpdate) onDismiss() },
            title = null,
            motion = if (liquidGlass) DialogMotion.Glass else DialogMotion.Default,
        ) {
            val dismiss = LocalDismissState.current
            Column(modifier = Modifier.heightIn(max = 560.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = dialogTitle,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RecheckCircleButton()
                        if (!forceUpdate) {
                            CloseCircleButton(onClick = { dismiss?.invoke() ?: onDismiss() })
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                ) {
                    UpdateStatusSection()
                    MirrorSelectorSection()
                    DownloadProgressSection()
                    Card(
                        modifier = Modifier.padding(bottom = if (apkDownloadUrl != null || forceUpdate) 12.dp else 0.dp),
                        colors = CardColors(
                            color = MiuixTheme.colorScheme.secondaryVariant,
                            contentColor = MiuixTheme.colorScheme.onSurface,
                        ),
                    ) {
                        BasicComponent(
                            title = "GitHub",
                            onClick = {
                                onOpenUrl(githubUrl)
                                if (!forceUpdate) dismiss?.invoke() ?: onDismiss()
                            },
                            endActions = {
                                Icon(
                                    imageVector = MiuixCompatIcons.Link,
                                    contentDescription = "GitHub",
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        BasicComponent(
                            title = "Telegram",
                            onClick = {
                                onOpenUrl("https://t.me/NL8525")
                                if (!forceUpdate) dismiss?.invoke() ?: onDismiss()
                            },
                            endActions = {
                                Icon(
                                    imageVector = MiuixCompatIcons.Link,
                                    contentDescription = "Telegram",
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                    }
                }
                if (apkDownloadUrl != null || forceUpdate) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (apkDownloadUrl != null) {
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isDownloadingOrVerifying,
                                onClick = onDownloadOrInstall,
                                text = downloadBtnText,
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                        if (forceUpdate) {
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onExitApp,
                                text = s.updateExitApp,
                                colors = if (apkDownloadUrl != null) ButtonDefaults.textButtonColors() else ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                    }
                }
            }
        }
    } else {
        SuperBottomSheet(
            visible = show,
            onDismissRequest = { if (!forceUpdate) onDismiss() },
            title = null,
            dismissOnBackPress = !forceUpdate,
            dismissOnClickOutside = !forceUpdate,
            showDragHandle = !forceUpdate,
            maxHeightFraction = 0.90f,
            scrollableContent = false,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OpuixText(
                        text = dialogTitle,
                        style = OpuixTheme.typography.headline,
                        color = OpuixTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RecheckCircleButton()
                        if (!forceUpdate) {
                            CloseCircleButton(onClick = onDismiss)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UpdateStatusSection()
                    MirrorSelectorSection()
                    DownloadProgressSection()
                    val linkShape = RoundedCornerShape(16.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(linkShape)
                            .background(OpuixTheme.colors.surfaceControl, linkShape)
                            .border(1.dp, OpuixTheme.colors.border, linkShape),
                    ) {
                        UpdateLinkRow(
                            title = "GitHub",
                            onClick = {
                                onOpenUrl(githubUrl)
                                if (!forceUpdate) onDismiss()
                            },
                        )
                        UpdateLinkRow(
                            title = "Telegram",
                            onClick = {
                                onOpenUrl("https://t.me/NL8525")
                                if (!forceUpdate) onDismiss()
                            },
                        )
                    }
                }
                if (apkDownloadUrl != null || forceUpdate) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (apkDownloadUrl != null) {
                            DualActionButton(
                                engine = engine,
                                text = downloadBtnText,
                                primary = true,
                                enabled = !isDownloadingOrVerifying,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onDownloadOrInstall,
                            )
                        }
                        if (forceUpdate) {
                            DualActionButton(
                                engine = engine,
                                text = s.updateExitApp,
                                primary = apkDownloadUrl == null,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onExitApp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateLinkRow(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OpuixText(
            text = title,
            style = OpuixTheme.typography.bodyLargeEmphasized,
            fontWeight = FontWeight.Medium,
            color = OpuixTheme.colors.textPrimary,
        )
        OpuixIcon(
            imageVector = OpuixIcons.ExternalLink,
            contentDescription = title,
            tint = OpuixTheme.colors.textSecondary,
            size = 18.dp,
        )
    }
}

private const val SCNC_1_0_SUMMARY_TEXT = """Strong Copyleft + No Claude License (SCNC-1.0)
Version 1.0 (SPDX-License-Identifier: LicenseRef-SCNC-1.0)
Copyright (c) 2026 ShintoKosei (NL8526)

Opusetta is licensed under the Strong Copyleft + No Claude License, Version 1.0 (SCNC-1.0) with Appendix A (Open-Core & Trademark Reservations).

- Mandatory Downstream Copyleft: Permitted derivatives distributed to third parties must remain free and disclose complete Corresponding Source under SCNC-1.0.
- Complete Exclusion of Anthropic & Prohibition of Claude Processing (Sections 2.1-2.6): Zero rights are granted to Anthropic, PBC or any Claude model/agent/tool, with no personal-tool/IDE exception and no verbal author waiver (with only the narrow undisclosed-routing safe harbor of Section 2.6 upon immediate cessation).
- Appendix A: Reserves a personal Open-Core linking exception for ShintoKosei's proprietary core-private runtime (libopst_rt.so) and reserves official Opusetta / ShintoKosei / NL8526 trademarks and namespaces.

Full specification & license text:
https://github.com/ShintoKosei/scnc
https://github.com/ShintoKosei/Opusetta/blob/main/LICENSE"""

private const val APACHE_2_0_FULL_TEXT = """Apache License
Version 2.0, January 2004
http://www.apache.org/licenses/

TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

1. Definitions.

"License" shall mean the terms and conditions for use, reproduction, and distribution as defined by Sections 1 through 9 of this document.

"Licensor" shall mean the copyright owner or entity authorized by the copyright owner that is granting the License.

"Legal Entity" shall mean the union of the acting entity and all other entities that control, are controlled by, or are under common control with that entity. For the purposes of this definition, "control" means (i) the power, direct or indirect, to cause the direction or management of such entity, whether by contract or otherwise, or (ii) ownership of fifty percent (50%) or more of the outstanding shares, or (iii) beneficial ownership of such entity.

"You" (or "Your") shall mean an individual or Legal Entity exercising permissions granted by this License.

"Source" form shall mean the preferred form for making modifications, including but not limited to software source code, documentation source, and configuration files.

"Object" form shall mean any form resulting from mechanical transformation or translation of a Source form, including but not limited to compiled object code, generated documentation, and conversions to other media types.

"Work" shall mean the work of authorship, whether in Source or Object form, made available under the License, as indicated by a copyright notice that is included in or attached to the work (an example is provided in the Appendix below).

"Derivative Works" shall mean any work, whether in Source or Object form, that is based on (or derived from) the Work and for which the editorial revisions, annotations, elaborations, or other modifications represent, as a whole, an original work of authorship. For the purposes of this License, Derivative Works shall not include works that remain separable from, or merely link (or bind by name) to the interfaces of, the Work and Derivative Works thereof.

"Contribution" shall mean any work of authorship, including the original version of the Work and any modifications or additions to that Work or Derivative Works thereof, that is intentionally submitted to Licensor for inclusion in the Work by the copyright owner or by an individual or Legal Entity authorized to submit on behalf of the copyright owner. For the purposes of this definition, "submitted" means any form of electronic, verbal, or written communication sent to the Licensor or its representatives, including but not limited to communication on electronic mailing lists, source code control systems, and issue tracking systems that are managed by, or on behalf of, the Licensor for the purpose of discussing and improving the Work, but excluding communication that is conspicuously marked or otherwise designated in writing by the copyright owner as "Not a Contribution."

"Contributor" shall mean Licensor and any individual or Legal Entity on behalf of whom a Contribution has been received by Licensor and subsequently incorporated into the Work.

2. Grant of Copyright License. Subject to the terms and conditions of this License, each Contributor hereby grants to You a perpetual, worldwide, non-exclusive, no-charge, royalty-free, irrevocable copyright license to reproduce, prepare Derivative Works of, publicly display, publicly perform, sublicense, and distribute the Work and such Derivative Works in Source or Object form.

3. Grant of Patent License. Subject to the terms and conditions of this License, each Contributor hereby grants to You a perpetual, worldwide, non-exclusive, no-charge, royalty-free, irrevocable (except as stated in this section) patent license to make, have made, use, offer to sell, sell, import, and otherwise transfer the Work, where such license applies only to those patent claims licensable by such Contributor that are necessarily infringed by their Contribution(s) alone or by combination of their Contribution(s) with the Work to which such Contribution(s) was submitted. If You institute patent litigation against any entity (including a cross-claim or counterclaim in a lawsuit) alleging that the Work or a Contribution incorporated within the Work constitutes direct or contributory patent infringement, then any patent licenses granted to You under this License for that Work shall terminate as of the date such litigation is filed.

4. Redistribution. You may reproduce and distribute copies of the Work or Derivative Works thereof in any medium, with or without modifications, and in Source or Object form, provided that You meet the following conditions:

(a) You must give any other recipients of the Work or Derivative Works a copy of this License; and

(b) You must cause any modified files to carry prominent notices stating that You changed the files; and

(c) You must retain, in the Source form of any Derivative Works that You distribute, all copyright, patent, trademark, and attribution notices from the Source form of the Work, excluding those notices that do not pertain to any part of the Derivative Works; and

(d) If the Work includes a "NOTICE" text file as part of its distribution, then any Derivative Works that You distribute must include a readable copy of the attribution notices contained within such NOTICE file, excluding those notices that do not pertain to any part of the Derivative Works, in at least one of the following places: within a NOTICE text file distributed as part of the Derivative Works; within the Source form or documentation, if provided along with the Derivative Works; or, within a display generated by the Derivative Works, if and wherever such third-party notices normally appear. The contents of the NOTICE file are for informational purposes only and do not modify the License. You may add Your own attribution notices within Derivative Works that You distribute, alongside or as an addendum to the NOTICE text from the Work, provided that such additional attribution notices cannot be construed as modifying the License.

You may add Your own copyright statement to Your modifications and may provide additional or different license terms and conditions for use, reproduction, or distribution of Your modifications, or for any such Derivative Works as a whole, provided Your use, reproduction, and distribution of the Work otherwise complies with the conditions stated in this License.

5. Submission of Contributions. Unless You explicitly state otherwise, any Contribution intentionally submitted for inclusion in the Work by You to the Licensor shall be under the terms and conditions of this License, without any additional terms or conditions. Notwithstanding the above, nothing herein shall supersede or modify the terms of any separate license agreement you may have executed with Licensor regarding such Contributions.

6. Trademarks. This License does not grant permission to use the trade names, trademarks, service marks, or product names of the Licensor, except as required for reasonable and customary use in describing the origin of the Work and reproducing the content of the NOTICE file.

7. Disclaimer of Warranty. Unless required by applicable law or agreed to in writing, Licensor provides the Work (and each Contributor provides its Contributions) on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied, including, without limitation, any warranties or conditions of TITLE, NON-INFRINGEMENT, MERCHANTABILITY, or FITNESS FOR A PARTICULAR PURPOSE. You are solely responsible for determining the appropriateness of using the Work and assume any risks associated with Your exercise of permissions under this License.

8. Limitation of Liability. In no event and under no legal theory, whether in tort (including negligence), contract, or otherwise, unless required by applicable law (such as deliberate and grossly negligent acts) or agreed to in writing, shall any Contributor be liable to You for damages, including any direct, indirect, special, incidental, or consequential damages of any character arising as a result of this License or out of the use or inability to use the Work (including but not limited to damages for loss of goodwill, work stoppage, computer failure or malfunction, or any and all other commercial damages or losses), even if such Contributor has been advised of the possibility of such damages.

9. Accepting Warranty or Additional Liability. While redistributing the Work or Derivative Works thereof, You may choose to offer, and charge a fee for, acceptance of support, warranty, indemnity, or other liability obligations and/or rights consistent with this License. However, in accepting such obligations, You may act only on Your own behalf and on Your sole responsibility, not on behalf of any other Contributor, and only if You agree to indemnify, defend, and hold each Contributor harmless for any liability incurred by, or claims asserted against, such Contributor by reason of your accepting any such warranty or additional liability.

END OF TERMS AND CONDITIONS"""

private const val MIT_FULL_TEXT = """MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE."""

private const val CC_BY_4_0_FULL_TEXT = """Creative Commons Attribution 4.0 International (CC BY 4.0)
https://creativecommons.org/licenses/by/4.0/legalcode

You are free to:
- Share — copy and redistribute the material in any medium or format for any purpose, even commercially.
- Adapt — remix, transform, and build upon the material for any purpose, even commercially.

Under the following terms:
- Attribution — You must give appropriate credit, provide a link to the license, and indicate if changes were made. You may do so in any reasonable manner, but not in any way that suggests the licensor endorses you or your use.
- No additional restrictions — You may not apply legal terms or technological measures that legally restrict others from doing anything the license permits.

Notices:
Twemoji vector artwork is licensed under CC-BY 4.0 by Twitter, Inc. and contributors. Twemoji COLR/CPAL font build scripts and packaging by Mozilla are licensed under Apache License 2.0.

Unless otherwise separately undertaken by the Licensor, to the extent possible, the Licensor offers the Licensed Material as-is and as-available, and makes no representations or warranties of any kind concerning the Licensed Material, whether express, implied, statutory, or other."""

private data class OssLibraryItem(
    val name: String,
    val version: String,
    val author: String,
    val licenseName: String,
    val licenseUrl: String,
    val homepage: String,
    val licenseText: String,
)

private val OSS_LIBRARIES = listOf(
    OssLibraryItem(
        name = "Opusetta (Public Shell)",
        version = BuildConfig.VERSION_NAME,
        author = "ShintoKosei (NL8526)",
        licenseName = "SCNC-1.0 (Strong Copyleft)",
        licenseUrl = "https://github.com/ShintoKosei/scnc",
        homepage = "https://github.com/ShintoKosei/Opusetta",
        licenseText = SCNC_1_0_SUMMARY_TEXT,
    ),
    OssLibraryItem(
        name = "libxposed API & Service",
        version = "102.0.0",
        author = "libxposed contributors",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
        homepage = "https://github.com/libxposed/api",
        licenseText = APACHE_2_0_FULL_TEXT,
    ),
    OssLibraryItem(
        name = "Miuix KMP (UI, Blur, Glass & Nav)",
        version = "0.9.5-rc04",
        author = "yukonga & compose-miuix-ui",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
        homepage = "https://github.com/compose-miuix-ui/miuix",
        licenseText = APACHE_2_0_FULL_TEXT,
    ),
    OssLibraryItem(
        name = "Opuix (Warm-Paper Editorial UI)",
        version = "0.1.0",
        author = "ShintoKosei (NL8526)",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
        homepage = "https://github.com/ShintoKosei/Opuix",
        licenseText = APACHE_2_0_FULL_TEXT,
    ),
    OssLibraryItem(
        name = "AndroidX Jetpack Compose",
        version = "2026.02.01",
        author = "The Android Open Source Project",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
        homepage = "https://developer.android.com/jetpack/compose",
        licenseText = APACHE_2_0_FULL_TEXT,
    ),
    OssLibraryItem(
        name = "Kotlinx Coroutines",
        version = "1.11.0",
        author = "JetBrains s.r.o.",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
        homepage = "https://github.com/Kotlin/kotlinx.coroutines",
        licenseText = APACHE_2_0_FULL_TEXT,
    ),
    OssLibraryItem(
        name = "Twemoji Mozilla Flag Font",
        version = "0.7.0",
        author = "Mozilla & Twitter",
        licenseName = "CC-BY 4.0 / Apache 2.0",
        licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
        homepage = "https://github.com/mozilla/twemoji-colr",
        licenseText = CC_BY_4_0_FULL_TEXT,
    ),
)

@Composable
fun OpenSourceLicensesPage(
    config: ModuleConfig,
    controller: AppController,
    isDark: Boolean,
    s: Strings,
    onBack: () -> Unit,
) {
    val engine = config.uiEngine
    var selectedLib by remember { mutableStateOf<OssLibraryItem?>(null) }
    var showLicenseDialog by remember { mutableStateOf(false) }

    SubpageScaffold(s.aboutLicensesTitle, config, isDark, s, onBack) { cp, listModifier ->
        LazyColumn(
            modifier = listModifier,
            contentPadding = cp,
            overscrollEffect = null,
        ) {
            items(OSS_LIBRARIES, key = { it.name }) { lib ->
                OssLibraryCard(
                    engine = engine,
                    lib = lib,
                    onClick = {
                        selectedLib = lib
                        showLicenseDialog = true
                    },
                )
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }

    selectedLib?.let { lib ->
        if (engine == UiEngine.MIUIX) {
            WindowDialog(
                show = showLicenseDialog,
                title = lib.name,
                summary = "${s.licenseLabel}${lib.licenseName}",
                onDismissRequest = { showLicenseDialog = false },
                onDismissFinished = { selectedLib = null },
                motion = if (config.liquidGlassEnabled) DialogMotion.Glass else DialogMotion.Default,
            ) {
                val dismissState = LocalDismissState.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .scrollEndHaptic()
                            .overScrollVertical(),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        overscrollEffect = null,
                    ) {
                        item(key = "license_card") {
                            CompositionLocalProvider(LocalSquircleEnabled provides false) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.defaultColors(
                                        color = MiuixTheme.colorScheme.surfaceContainerHighest,
                                    ),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = lib.licenseName,
                                            style = MiuixTheme.textStyles.title4,
                                            color = MiuixTheme.colorScheme.primary,
                                            modifier = Modifier.clickable { controller.openUrl(lib.licenseUrl) },
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = lib.licenseText,
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurfaceContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextButton(
                            modifier = Modifier.weight(1f),
                            onClick = { controller.openUrl(lib.homepage) },
                            text = s.visitHomepage,
                        )
                        TextButton(
                            modifier = Modifier.weight(1f),
                            onClick = { dismissState?.invoke() ?: run { showLicenseDialog = false } },
                            text = s.close,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }
            }
        } else {
            SuperBottomSheet(
                visible = showLicenseDialog,
                onDismissRequest = { showLicenseDialog = false },
                onExitComplete = { selectedLib = null },
                title = lib.name,
                description = "${s.licenseLabel}${lib.licenseName}",
                primaryActionText = s.close,
                onPrimaryAction = { showLicenseDialog = false },
                secondaryActionText = s.visitHomepage,
                onSecondaryAction = { controller.openUrl(lib.homepage) },
                maxHeightFraction = 0.85f,
                scrollableContent = false,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(OpuixTheme.colors.surfaceControl)
                        .border(1.dp, OpuixTheme.colors.border, RoundedCornerShape(16.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OpuixText(
                            text = lib.licenseName,
                            style = OpuixTheme.typography.bodyLargeEmphasized,
                            fontWeight = FontWeight.SemiBold,
                            color = OpuixTheme.colors.accent,
                            modifier = Modifier.clickable { controller.openUrl(lib.licenseUrl) },
                        )
                        OpuixText(
                            text = lib.licenseText,
                            style = OpuixTheme.typography.bodySmall,
                            color = OpuixTheme.colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OssLibraryCard(
    engine: UiEngine,
    lib: OssLibraryItem,
    onClick: () -> Unit,
) {
    if (engine == UiEngine.MIUIX) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp),
            onClick = onClick,
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = lib.name,
                        style = MiuixTheme.textStyles.title2,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    Text(
                        text = lib.version,
                        style = MiuixTheme.textStyles.headline1,
                        color = MiuixTheme.colorScheme.secondary,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = lib.author,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.defaultColors(
                        color = MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                        contentColor = MiuixTheme.colorScheme.onSurface,
                    ),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(
                            text = lib.licenseName,
                            color = MiuixTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    } else {
        val cardShape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
                .clip(cardShape)
                .background(opuixCardSurfaceColor(), cardShape)
                .border(1.dp, OpuixTheme.colors.border, cardShape)
                .clickable(onClick = onClick)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OpuixText(
                    text = lib.name,
                    style = OpuixTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = OpuixTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                OpuixText(
                    text = lib.version,
                    style = OpuixTheme.typography.code.copy(fontSize = 12.sp),
                    color = OpuixTheme.colors.textSecondary,
                )
            }
            Spacer(Modifier.height(6.dp))
            OpuixText(
                text = lib.author,
                style = OpuixTheme.typography.bodyMedium,
                color = OpuixTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            DualBadge(
                engine = engine,
                text = lib.licenseName,
                containerColor = OpuixTheme.colors.accentContainer,
                contentColor = OpuixTheme.colors.accent,
            )
        }
    }
}
