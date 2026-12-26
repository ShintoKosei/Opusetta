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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nl8526.opuix.components.ChromeTopBar
import com.nl8526.opuix.components.ConnectedIconButtonAction
import com.nl8526.opuix.components.DropdownMenu as OpuixDropdownMenu
import com.nl8526.opuix.components.DropdownOption
import com.nl8526.opuix.components.NavigationBar as OpuixNavigationBar
import com.nl8526.opuix.components.NavigationBarItem as OpuixNavigationBarItem
import com.nl8526.opuix.components.NavigationBarStyle
import com.nl8526.opuix.components.OpuixAospNavHost
import com.nl8526.opuix.components.OpuixAospTransitionStyle
import com.nl8526.opuix.components.OpuixCircularProgress
import com.nl8526.opuix.components.OpuixNavigationRail
import com.nl8526.opuix.components.RaisedSheetScaffold
import com.nl8526.opuix.components.SnackbarHost as OpuixSnackbarHost
import com.nl8526.opuix.components.rememberCollapsingHeaderState
import com.nl8526.opuix.components.rememberSnackbarController
import com.nl8526.opuix.icons.OpuixIcons
import com.nl8526.opuix.theme.OpuixTheme
import kotlinx.coroutines.launch
import io.github.shintokosei.opusetta.data.HookState
import io.github.shintokosei.opusetta.data.HookStatus
import io.github.shintokosei.opusetta.data.MapPingState
import io.github.shintokosei.opusetta.data.MapProvider
import io.github.shintokosei.opusetta.data.MapTileLoader
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PredictiveBackStyle
import io.github.shintokosei.opusetta.model.ThemeMode
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults as MiuixTopAppBarDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.utils.springAnimateToPage

@Composable
fun MainShell(
    config: ModuleConfig,
    hookState: HookState,
    controller: AppController,
    isDark: Boolean,
    snackMessage: String?,
    forceUpdateLocked: Boolean = false,
    onClearSnack: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onExportLogsClick: () -> Unit,
    onExitApp: () -> Unit = {},
) {
    val context = LocalContext.current
    val s = remember(context, config.language, config.languageTag) {
        Strings.of(context, config)
    }
    val backStack = remember { mutableStateListOf<NavKey>(AppRoute.Home) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val pushRoute: (AppRoute) -> Unit = { r -> if (backStack.lastOrNull() != r) backStack.add(r) }
    val popRoute: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    val navCornerRadius = rememberDeviceCornerRadius(defaultRadius = 32.dp)
    val roundAllCorners = config.predictiveBackStyle == PredictiveBackStyle.AOSP ||
        config.predictiveBackStyle == PredictiveBackStyle.SCALE ||
        config.predictiveBackStyle == PredictiveBackStyle.CLASSIC
    val navBackdropColor = if (config.uiEngine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.surface
    } else {
        OpuixTheme.colors.bg
    }
    val navEffects = remember(navCornerRadius, roundAllCorners, navBackdropColor) {
        NavDisplayEffects(
            enableCornerClip = true,
            cornerClipRadius = if (roundAllCorners && navCornerRadius <= 0.dp) 32.dp else navCornerRadius,
            cornerClipMode = if (roundAllCorners) NavCornerClipMode.All else NavCornerClipMode.Leading,
            dimAmount = 0f,
            backdropColor = navBackdropColor,
            blockInputDuringTransition = false,
        )
    }
    val activeTransition = remember(config.predictiveBackStyle) {
        appNavTransition(config.predictiveBackStyle)
    }
    val swipeDir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        NavSwipeDirection.RightToLeft
    } else {
        NavSwipeDirection.LeftToRight
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(navBackdropColor),
    ) {
        val isWide = maxWidth >= 840.dp || (maxWidth >= 600.dp && (maxHeight / maxWidth) < 1.2f)

        val rootChrome = GlassChromeConfig(
            backdrop = null,
            liquidGlass = config.liquidGlassEnabled,
            gaussianBlur = config.glassBlurEnabled,
            isDark = isDark,
        )
        CompositionLocalProvider(LocalGlassChrome provides rootChrome) {
            androidx.activity.compose.BackHandler(enabled = forceUpdateLocked) {}
            val navAndModals: @Composable () -> Unit = {
                if (forceUpdateLocked) {
                    Box(modifier = Modifier.fillMaxSize())
                } else {
                    if (config.uiEngine == UiEngine.MIUIX) {
                        NavDisplay(
                            backStack = backStack,
                            modifier = Modifier.fillMaxSize(),
                            transition = activeTransition,
                            effects = navEffects,
                            onBack = popRoute,
                        ) {
                            entry<AppRoute.Home> {
                                HomeTabsStage(
                                    config = config,
                                    hookState = hookState,
                                    controller = controller,
                                    isDark = isDark,
                                    isWide = isWide,
                                    selectedTab = selectedTab,
                                    onSelectTab = { selectedTab = it },
                                    s = s,
                                    snackMessage = snackMessage,
                                    onClearSnack = onClearSnack,
                                    onExportClick = onExportClick,
                                    onImportClick = onImportClick,
                                    onPushRoute = pushRoute,
                                )
                            }
                            entry<AppRoute.AppConfig>(swipeDismiss = swipeDir) { route ->
                                AppConfigPage(
                                    packageName = route.packageName,
                                    config = config,
                                    hookState = hookState,
                                    controller = controller,
                                    isDark = isDark,
                                    s = s,
                                    onBack = popRoute,
                                )
                            }
                            entry<AppRoute.Guard>(swipeDismiss = swipeDir) {
                                SettingsGuardPage(config, controller, isDark, s, popRoute)
                            }
                            entry<AppRoute.Hooks>(swipeDismiss = swipeDir) {
                                SettingsHooksPage(config, controller, isDark, s, popRoute)
                            }
                            entry<AppRoute.Identity>(swipeDismiss = swipeDir) {
                                SettingsIdentityPage(config, controller, isDark, s, popRoute)
                            }
                            entry<AppRoute.Theme>(swipeDismiss = swipeDir) {
                                SettingsThemePage(config, controller, isDark, s, popRoute)
                            }
                            entry<AppRoute.About>(swipeDismiss = swipeDir) {
                                SettingsAboutPage(
                                    config = config,
                                    controller = controller,
                                    isDark = isDark,
                                    isWide = isWide,
                                    s = s,
                                    onBack = popRoute,
                                    onOpenLicenses = { pushRoute(AppRoute.Licenses) },
                                    onExportLogsClick = onExportLogsClick,
                                )
                            }
                            entry<AppRoute.Licenses>(swipeDismiss = swipeDir) {
                                OpenSourceLicensesPage(config, controller, isDark, s, popRoute)
                            }
                        }
                    } else {
                        val opuixTransitionStyle = when (config.predictiveBackStyle) {
                            PredictiveBackStyle.AOSP -> OpuixAospTransitionStyle.SharedAxisSlide
                            PredictiveBackStyle.MIUIX -> OpuixAospTransitionStyle.SharedAxisSlide
                            PredictiveBackStyle.SCALE -> OpuixAospTransitionStyle.SharedAxisZ
                            PredictiveBackStyle.CLASSIC -> OpuixAospTransitionStyle.CrossActivity
                            PredictiveBackStyle.NONE -> OpuixAospTransitionStyle.SharedAxisSlide
                        }
                        OpuixAospNavHost(
                            backStack = backStack.toList(),
                            onPop = popRoute,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(navBackdropColor),
                            enabled = backStack.size > 1,
                            aospEffectsEnabled = config.predictiveBackStyle != PredictiveBackStyle.NONE,
                            transitionStyle = opuixTransitionStyle,
                            enableCornerClip = true,
                            enableBackdropDim = false,
                        ) { route ->
                            when (route) {
                                is AppRoute.Home -> HomeTabsStage(
                                    config = config,
                                    hookState = hookState,
                                    controller = controller,
                                    isDark = isDark,
                                    isWide = isWide,
                                    selectedTab = selectedTab,
                                    onSelectTab = { selectedTab = it },
                                    s = s,
                                    snackMessage = snackMessage,
                                    onClearSnack = onClearSnack,
                                    onExportClick = onExportClick,
                                    onImportClick = onImportClick,
                                    onPushRoute = pushRoute,
                                )
                                is AppRoute.AppConfig -> AppConfigPage(
                                    packageName = route.packageName,
                                    config = config,
                                    hookState = hookState,
                                    controller = controller,
                                    isDark = isDark,
                                    s = s,
                                    onBack = popRoute,
                                )
                                is AppRoute.Guard -> SettingsGuardPage(config, controller, isDark, s, popRoute)
                                is AppRoute.Hooks -> SettingsHooksPage(config, controller, isDark, s, popRoute)
                                is AppRoute.Identity -> SettingsIdentityPage(config, controller, isDark, s, popRoute)
                                is AppRoute.Theme -> SettingsThemePage(config, controller, isDark, s, popRoute)
                                is AppRoute.About -> SettingsAboutPage(
                                    config = config,
                                    controller = controller,
                                    isDark = isDark,
                                    isWide = isWide,
                                    s = s,
                                    onBack = popRoute,
                                    onOpenLicenses = { pushRoute(AppRoute.Licenses) },
                                    onExportLogsClick = onExportLogsClick,
                                )
                                is AppRoute.Licenses -> OpenSourceLicensesPage(config, controller, isDark, s, popRoute)
                            }
                        }
                    }

                    // Modals hosted inside root Miuix Scaffold so MiuixPopupHost renders them across all routes
                    RegionPickerSheet(config = config, controller = controller, s = s)
                    IpAuditSheet(config = config, hookState = hookState, controller = controller, s = s)
                    AllModuleDialogs(config = config, controller = controller, s = s)
                    ScopeAndLocationSearchOverlays(
                        config = config,
                        hookState = hookState,
                        controller = controller,
                        s = s,
                        onOpenAppConfig = { pkg -> backStack.add(AppRoute.AppConfig(pkg)) },
                    )
                }

                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                androidx.compose.runtime.DisposableEffect(lifecycleOwner, controller) {
                    val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            controller.onHostResume()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(obs)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
                }

                CompactUpdatePromptDialog(
                    engine = config.uiEngine,
                    show = controller.showCompactUpdatePrompt && !forceUpdateLocked && !controller.showUpdateSheet,
                    result = controller.updateResult,
                    preferredMirrorId = config.preferredUpdateMirrorId,
                    mirrorPings = controller.updateMirrorPings,
                    downloadState = controller.updateDownloadState,
                    s = s,
                    onDismissLater = { tag ->
                        controller.dismissedAutoUpdateTag = tag
                        controller.showCompactUpdatePrompt = false
                    },
                    onDownloadOrInstall = controller::downloadOrInstallUpdate,
                    onOpenFullSheet = {
                        controller.showCompactUpdatePrompt = false
                        controller.showUpdateSheet = true
                    },
                )

                AboutUpdateDialog(
                    engine = config.uiEngine,
                    liquidGlass = config.liquidGlassEnabled,
                    show = controller.showUpdateSheet || forceUpdateLocked,
                    checking = controller.updateChecking,
                    result = controller.updateResult,
                    preferredMirrorId = config.preferredUpdateMirrorId,
                    mirrorPings = controller.updateMirrorPings,
                    mirrorPinging = controller.updateMirrorPinging,
                    downloadState = controller.updateDownloadState,
                    forceUpdate = forceUpdateLocked,
                    s = s,
                    onDismiss = {
                        if (!forceUpdateLocked) controller.showUpdateSheet = false
                    },
                    onRecheck = {
                        controller.probeUpdateMirrors()
                        controller.checkForUpdates(force = true)
                    },
                    onProbeMirrors = controller::probeUpdateMirrors,
                    onSelectMirror = controller::setPreferredUpdateMirror,
                    onDownloadOrInstall = controller::downloadOrInstallUpdate,
                    onOpenUrl = controller::openUrl,
                    onExitApp = onExitApp,
                )
            }

            if (config.uiEngine == UiEngine.MIUIX) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = navBackdropColor,
                    contentWindowInsets = WindowInsets(0),
                ) { _ ->
                    navAndModals()
                }
            } else {
                navAndModals()
            }
        }
    }
}

@Composable
private fun HomeTabsStage(
    config: ModuleConfig,
    hookState: HookState,
    controller: AppController,
    isDark: Boolean,
    isWide: Boolean,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    s: Strings,
    snackMessage: String?,
    onClearSnack: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onPushRoute: (AppRoute) -> Unit,
) {
    var pendingTab by remember { mutableStateOf<Int?>(null) }
    val pagerState = rememberPagerState(initialPage = selectedTab, pageCount = { 4 })
    val scope = rememberCoroutineScope()

    var showMapProviderMenu by remember { mutableStateOf(false) }
    var showScopeMoreMenu by remember { mutableStateOf(false) }
    var refreshSpinTarget by remember { mutableFloatStateOf(0f) }
    val refreshSpinDeg by animateFloatAsState(
        targetValue = refreshSpinTarget,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "topBarRefreshSpin",
    )

    LaunchedEffect(pagerState.settledPage) {
        if (pendingTab == null || pagerState.settledPage == pendingTab) {
            onSelectTab(pagerState.settledPage)
            pendingTab = null
        }
    }

    fun selectTab(index: Int) {
        showMapProviderMenu = false
        showScopeMoreMenu = false
        if (index == selectedTab && pagerState.currentPage == index) return
        onSelectTab(index)
        pendingTab = index
        scope.launch {
            try {
                if (config.uiEngine == UiEngine.MIUIX) {
                    pagerState.springAnimateToPage(index)
                } else {
                    pagerState.animateScrollToPage(
                        page = index,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                    )
                }
            } finally {
                if (pendingTab == index) pendingTab = null
            }
        }
    }

    LaunchedEffect(controller.requestedTabIndex) {
        val target = controller.requestedTabIndex
        if (target != null) {
            controller.requestedTabIndex = null
            selectTab(target.coerceIn(0, 3))
        }
    }

    val tabTitles = listOf(s.tabOverview, s.tabLocation, s.tabTargets, s.tabSettings)
    val pageTitles = listOf(s.appName, s.tabLocation, s.tabTargets, s.tabSettings)
    val currentTitle = pageTitles.getOrElse(selectedTab) { s.appName }
    val miuixNavIcons = listOf(
        MiuixCompatIcons.Home,
        MiuixCompatIcons.LocationOn,
        MiuixCompatIcons.GridView,
        MiuixCompatIcons.Settings,
    )
    val opuixNavIcons = listOf(
        OpuixIcons.Projects,
        OpuixIcons.Pin,
        OpuixIcons.Apps,
        OpuixTabSettingsIcon,
    )
    val opuixNavSelectedIcons = listOf(
        OpuixIcons.ProjectsFilled,
        OpuixIcons.PinFilled,
        OpuixIcons.AppsFilled,
        OpuixTabSettingsFilledIcon,
    )
    val scopeBadgeCount = if (config.showNavBadge) hookState.scope.size else 0
    val hasUpdateBadge = controller.updateResult is io.github.shintokosei.opusetta.data.UpdateCheckResult.Available

    val mapProviderEntries = listOf(
        MapProvider.AMAP to s.mapProviderAmap,
        MapProvider.BAIDU to s.mapProviderBaidu,
        MapProvider.GOOGLE to s.mapProviderGoogle,
        MapProvider.OSM to s.mapProviderOsm,
    )

    // Probe real-time ping across all 4 map APIs every time the API switcher opens.
    LaunchedEffect(showMapProviderMenu) {
        if (showMapProviderMenu) {
            controller.probeMapApis(applyFastest = false, showToast = false)
        }
    }

    if (config.uiEngine == UiEngine.MIUIX) {
        val miuixSnackbar = remember { SnackbarHostState() }
        LaunchedEffect(snackMessage) {
            if (snackMessage != null) {
                miuixSnackbar.showSnackbar(snackMessage)
                onClearSnack()
            }
        }

        val anyGlassEffect = config.liquidGlassEnabled || config.glassBlurEnabled
        val contentBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
        val menuBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
        val effectiveContentBackdrop: Backdrop? = if (anyGlassEffect) contentBackdrop else null
        val effectiveMenuBackdrop: Backdrop? = if (anyGlassEffect) menuBackdrop else null

        val glassChrome = GlassChromeConfig(
            backdrop = effectiveContentBackdrop,
            liquidGlass = config.liquidGlassEnabled,
            gaussianBlur = config.glassBlurEnabled,
            isDark = isDark,
        )
        val glassStyle = glassChrome.resolveGlassStyle()
        val popupVisuals = GlassPopupDefaults.visuals(
            style = glassStyle,
            material = when {
                config.liquidGlassEnabled && config.glassBlurEnabled -> GlassPopupDefaults.material().copy(blurRadius = 12.dp)
                config.liquidGlassEnabled -> GlassPopupDefaults.material().copy(blurRadius = 0.dp)
                config.glassBlurEnabled -> GlassPopupDefaults.material()
                else -> null
            },
        )

        val mapMenuAnchor = rememberGlassPopupAnchor()
        val scopeMenuAnchor = rememberGlassPopupAnchor()
        val scrollBehaviorOverview = MiuixScrollBehavior()
        val scrollBehaviorTargets = MiuixScrollBehavior()
        val scrollBehaviorSettings = MiuixScrollBehavior()
        val activeScrollBehavior = when (selectedTab) {
            2 -> scrollBehaviorTargets
            3 -> scrollBehaviorSettings
            else -> scrollBehaviorOverview
        }
        val isContentScrolled by remember(activeScrollBehavior) {
            derivedStateOf { activeScrollBehavior.state.contentOffset < 0f }
        }
        val layoutDirection = LocalLayoutDirection.current
        val pagerFling = PagerDefaults.flingBehavior(
            state = pagerState,
            snapAnimationSpec = PagerNavigationSpringSpec,
        )

        val scopeDropdownEntries = remember(controller.targetsShowSystem, s.showSystemApps) {
            listOf(
                DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = s.showSystemApps,
                            selected = controller.targetsShowSystem,
                            onClick = { controller.targetsShowSystem = !controller.targetsShowSystem },
                        ),
                    ),
                ),
            )
        }

        CompositionLocalProvider(
            LocalGlassBackdrop provides effectiveContentBackdrop,
            LocalGlassChrome provides glassChrome,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.surface)
                        .then(if (anyGlassEffect) Modifier.layerBackdrop(menuBackdrop) else Modifier),
                ) {
                    if (isWide) {
                        NavigationRail {
                            tabTitles.forEachIndexed { idx, label ->
                                NavigationRailItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectTab(idx) },
                                    icon = miuixNavIcons[idx],
                                    label = label,
                                    badge = when {
                                        idx == 2 && scopeBadgeCount > 0 -> {
                                            {
                                                Badge(
                                                    containerColor = MiuixTheme.colorScheme.primaryContainer,
                                                    contentColor = MiuixTheme.colorScheme.onPrimaryContainer,
                                                ) {
                                                    Text(scopeBadgeCount.toString())
                                                }
                                            }
                                        }
                                        idx == 3 && hasUpdateBadge -> {
                                            { Badge() }
                                        }
                                        else -> null
                                    },
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        topBar = {
                            val useTopProgressiveBlur = config.glassBlurEnabled && selectedTab != 1
                            ProgressiveGlassAppBarHost(
                                backdrop = if (useTopProgressiveBlur) contentBackdrop else null,
                            ) { topBarButtonBackdrop ->
                                GlassTopAppBar(
                                    title = currentTitle,
                                    expandable = !isWide && selectedTab != 1,
                                    progressiveBlur = useTopProgressiveBlur && topBarButtonBackdrop == null,
                                    titleBlurRadius = if (useTopProgressiveBlur) 8.dp else 0.dp,
                                    style = glassStyle,
                                    backdrop = if (selectedTab == 1) null else effectiveContentBackdrop,
                                    backgroundAlpha = if (topBarButtonBackdrop != null) ({ 0f }) else ({ 1f }),
                                    scrollBehavior = if (selectedTab == 1) null else activeScrollBehavior,
                                    actions = {
                                        AnimatedContent(
                                            targetState = selectedTab,
                                            contentAlignment = Alignment.CenterEnd,
                                            transitionSpec = {
                                                (fadeIn(tween(180)) + scaleIn(initialScale = 0.88f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
                                                    .togetherWith(fadeOut(tween(130)) + scaleOut(targetScale = 0.88f))
                                                    .using(SizeTransform(clip = false))
                                            },
                                            label = "topBarActionsTransition",
                                        ) { tab ->
                                            when (tab) {
                                                0 -> {
                                                    GlassIconButton(
                                                        onClick = {
                                                            refreshSpinTarget += 360f
                                                            HookStatus.refreshScopeAndTargets()
                                                            controller.refreshIp()
                                                        },
                                                        inheritTopBarMaterial = topBarButtonBackdrop == null,
                                                        backdrop = topBarButtonBackdrop,
                                                    ) {
                                                        Icon(
                                                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Refresh),
                                                            contentDescription = s.refresh,
                                                            tint = MiuixTheme.colorScheme.onBackground,
                                                            modifier = Modifier
                                                                .size(24.dp)
                                                                .graphicsLayer { rotationZ = refreshSpinDeg },
                                                        )
                                                    }
                                                }
                                                1 -> {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        GlassIconButton(
                                                            onClick = { controller.showLocationSearch = true },
                                                            inheritTopBarMaterial = false,
                                                            backdrop = effectiveContentBackdrop,
                                                        ) {
                                                            Icon(
                                                                painter = rememberSymbolPainter(MiuixIcons.Symbol.Search),
                                                                contentDescription = s.mapSearchHint,
                                                                tint = MiuixTheme.colorScheme.onBackground,
                                                                modifier = Modifier.size(22.dp),
                                                            )
                                                        }
                                                        GlassIconButton(
                                                            onClick = { showMapProviderMenu = !showMapProviderMenu },
                                                            inheritTopBarMaterial = false,
                                                            backdrop = effectiveContentBackdrop,
                                                            modifier = Modifier.glassPopupAnchor(
                                                                anchor = mapMenuAnchor,
                                                                cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                                                floating = false,
                                                            ),
                                                        ) {
                                                            Icon(
                                                                painter = rememberSymbolPainter(MiuixIcons.Symbol.More),
                                                                contentDescription = s.mapSwitchProvider,
                                                                tint = MiuixTheme.colorScheme.onBackground,
                                                                modifier = Modifier
                                                                    .size(24.dp)
                                                                    .glassPopupAnchorContent(mapMenuAnchor),
                                                            )
                                                        }
                                                    }
                                                }
                                                2 -> {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        GlassIconButton(
                                                            onClick = { controller.showScopeSearch = true },
                                                            inheritTopBarMaterial = topBarButtonBackdrop == null,
                                                            backdrop = topBarButtonBackdrop,
                                                        ) {
                                                            Icon(
                                                                painter = rememberSymbolPainter(MiuixIcons.Symbol.Search),
                                                                contentDescription = s.searchAppsHint,
                                                                tint = MiuixTheme.colorScheme.onBackground,
                                                                modifier = Modifier.size(22.dp),
                                                            )
                                                        }
                                                        GlassIconButton(
                                                            onClick = {
                                                                refreshSpinTarget += 360f
                                                                HookStatus.refreshScopeAndTargets()
                                                                controller.loadInstalledApps(force = true)
                                                            },
                                                            inheritTopBarMaterial = topBarButtonBackdrop == null,
                                                            backdrop = topBarButtonBackdrop,
                                                        ) {
                                                            Icon(
                                                                painter = rememberSymbolPainter(MiuixIcons.Symbol.Refresh),
                                                                contentDescription = s.refresh,
                                                                tint = MiuixTheme.colorScheme.onBackground,
                                                                modifier = Modifier
                                                                    .size(24.dp)
                                                                    .graphicsLayer { rotationZ = refreshSpinDeg },
                                                            )
                                                        }
                                                        GlassIconButton(
                                                            onClick = { showScopeMoreMenu = !showScopeMoreMenu },
                                                            inheritTopBarMaterial = topBarButtonBackdrop == null,
                                                            backdrop = topBarButtonBackdrop,
                                                            modifier = Modifier.glassPopupAnchor(
                                                                anchor = scopeMenuAnchor,
                                                                cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                                                floating = isContentScrolled,
                                                            ),
                                                        ) {
                                                            Icon(
                                                                painter = rememberSymbolPainter(MiuixIcons.Symbol.More),
                                                                contentDescription = s.moreOptions,
                                                                tint = MiuixTheme.colorScheme.onBackground,
                                                                modifier = Modifier
                                                                    .size(24.dp)
                                                                    .glassPopupAnchorContent(scopeMenuAnchor),
                                                            )
                                                        }
                                                    }
                                                }
                                                else -> {
                                                    Box(modifier = Modifier.size(width = 0.dp, height = GlassTopAppBarDefaults.ButtonSize))
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                        },
                        bottomBar = {
                            if (!isWide) {
                                val horizontalSafeInsets = WindowInsets.safeDrawing
                                    .only(WindowInsetsSides.Horizontal)
                                    .asPaddingValues()
                                val navInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                val bottomMargin = if (navInsetBottom != 0.dp) navInsetBottom + 8.dp else 24.dp
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    FloatingLiquidBottomBar(
                                        selectedIndex = selectedTab,
                                        onSelected = ::selectTab,
                                        backdrop = effectiveContentBackdrop,
                                        tabsCount = tabTitles.size,
                                        isDark = isDark,
                                        liquidGlassEnabled = config.liquidGlassEnabled,
                                        blurEnabled = config.glassBlurEnabled,
                                        modifier = Modifier
                                            .pointerInput(Unit) { detectTapGestures {} }
                                            .padding(horizontalSafeInsets)
                                            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomMargin),
                                    ) { activateTab ->
                                        tabTitles.forEachIndexed { idx, label ->
                                            FloatingLiquidBottomBarItem(
                                                selected = selectedTab == idx,
                                                onClick = { activateTab(idx) },
                                                modifier = Modifier.defaultMinSize(minWidth = 74.dp),
                                            ) {
                                                val iconContent: @Composable () -> Unit = {
                                                    Icon(
                                                        imageVector = miuixNavIcons[idx],
                                                        contentDescription = label,
                                                        modifier = Modifier.size(24.dp),
                                                    )
                                                }
                                                BadgedBox(
                                                    badge = {
                                                        when {
                                                            idx == 2 && scopeBadgeCount > 0 -> {
                                                                Badge(
                                                                    containerColor = MiuixTheme.colorScheme.primaryContainer,
                                                                    contentColor = MiuixTheme.colorScheme.onPrimaryContainer,
                                                                ) {
                                                                    Text(scopeBadgeCount.toString())
                                                                }
                                                            }
                                                            idx == 3 && hasUpdateBadge -> {
                                                                Badge()
                                                            }
                                                        }
                                                    },
                                                ) { iconContent() }
                                                Text(
                                                    text = label,
                                                    fontSize = 11.sp,
                                                    lineHeight = 14.sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Visible,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        snackbarHost = { SnackbarHost(miuixSnackbar) },
                    ) { innerPadding ->
                        val contentPadding = PaddingValues(
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            end = innerPadding.calculateEndPadding(layoutDirection),
                            bottom = innerPadding.calculateBottomPadding() + 20.dp,
                        )

                        fun listModifierFor(sb: top.yukonga.miuix.kmp.basic.ScrollBehavior) = Modifier
                            .scrollEndHaptic()
                            .overScrollVertical(onOffsetChanged = { sb.state.overscrollOffset = it })
                            .nestedScroll(sb.nestedScrollConnection)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (anyGlassEffect) Modifier.layerBackdrop(contentBackdrop) else Modifier),
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                flingBehavior = pagerFling,
                                overscrollEffect = null,
                                modifier = Modifier.fillMaxSize(),
                            ) { page ->
                                when (page) {
                                    0 -> OverviewTab(
                                        config = config,
                                        hookState = hookState,
                                        controller = controller,
                                        s = s,
                                        contentPadding = contentPadding,
                                        modifier = listModifierFor(scrollBehaviorOverview),
                                    )
                                    1 -> LocationTab(
                                        config = config,
                                        controller = controller,
                                        s = s,
                                        contentPadding = contentPadding,
                                        modifier = Modifier,
                                    )
                                    2 -> TargetsTab(
                                        config = config,
                                        hookState = hookState,
                                        controller = controller,
                                        s = s,
                                        contentPadding = contentPadding,
                                        onOpenAppConfig = { pkg -> onPushRoute(AppRoute.AppConfig(pkg)) },
                                        modifier = listModifierFor(scrollBehaviorTargets),
                                    )
                                    else -> SettingsTab(
                                        config = config,
                                        controller = controller,
                                        s = s,
                                        contentPadding = contentPadding,
                                        onExportClick = onExportClick,
                                        onImportClick = onImportClick,
                                        onPushRoute = onPushRoute,
                                        modifier = listModifierFor(scrollBehaviorSettings),
                                    )
                                }
                            }
                        }
                    }
                }

                GlassTransformPopup(
                    show = showMapProviderMenu,
                    onDismissRequest = { showMapProviderMenu = false },
                    anchor = mapMenuAnchor,
                    backdrop = effectiveMenuBackdrop,
                    anchorContent = {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.More),
                            contentDescription = s.mapSwitchProvider,
                            modifier = Modifier.size(24.dp),
                            tint = MiuixTheme.colorScheme.onBackground,
                        )
                    },
                    sizing = GlassPopupSizing(minWidth = 264.dp, maxWidth = 320.dp),
                    visuals = popupVisuals,
                ) {
                    val statusColors = LocalStatusColors.current
                    val fastestProvider = controller.fastestMapProvider()
                    val fastestMs = fastestProvider?.let { (controller.mapPings[it] as? MapPingState.Ready)?.latencyMs }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                controller.enableAutoPreferredMap(showToast = true)
                                showMapProviderMenu = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = MiuixCompatIcons.Bolt,
                            contentDescription = null,
                            tint = if (controller.mapAutoPreferred) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.mapAutoPreferTitle,
                                style = MiuixTheme.textStyles.body1,
                                fontWeight = if (controller.mapAutoPreferred) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (controller.mapAutoPreferred) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = when {
                                controller.mapPinging && fastestProvider == null -> s.mapPingTesting
                                fastestProvider != null && fastestMs != null -> "${s.mapProviderLabel(fastestProvider)} · ${fastestMs}ms"
                                else -> s.mapAutoPreferBadge
                            }
                            Text(
                                text = sub,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (controller.mapAutoPreferred) {
                            Icon(
                                imageVector = MiuixCompatIcons.Check,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                            .height(0.5.dp)
                            .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    )
                    mapProviderEntries.forEach { (p, label) ->
                        val sel = controller.mapProvider == p
                        val ping = controller.mapPings[p] ?: MapPingState.Idle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    controller.selectMapProvider(p)
                                    showMapProviderMenu = false
                                }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    style = MiuixTheme.textStyles.body1,
                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (sel) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = p.crsTag(),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                )
                            }
                            MapPingTrailingIndicator(
                                ping = ping,
                                selected = sel,
                                statusColors = statusColors,
                                accentColor = MiuixTheme.colorScheme.primary,
                                mutedColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                s = s,
                            )
                        }
                    }
                }

                GlassIconDropdownMenu(
                    show = showScopeMoreMenu,
                    onDismissRequest = { showScopeMoreMenu = false },
                    anchor = scopeMenuAnchor,
                    anchorContent = {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.More),
                            contentDescription = s.moreOptions,
                            modifier = Modifier.size(24.dp),
                            tint = MiuixTheme.colorScheme.onBackground,
                        )
                    },
                    entries = scopeDropdownEntries,
                    backdrop = effectiveMenuBackdrop,
                    sizing = GlassPopupSizing(minWidth = 196.dp, maxWidth = 260.dp),
                    visuals = popupVisuals,
                    collapseOnSelection = true,
                )
            }
        }
    } else {
        val (opuixSnackbarState, showOpuixSnack) = rememberSnackbarController()
        LaunchedEffect(snackMessage) {
            if (snackMessage != null) {
                showOpuixSnack(snackMessage, null, null)
                onClearSnack()
            }
        }

        val revealController = LocalThemeRevealController.current
        val (rawCollapseProgress, headerNestedScroll) = rememberCollapsingHeaderState()
        val useLargeHeader = !isWide && selectedTab != 1
        val effectiveCollapse = if (useLargeHeader) rawCollapseProgress else 0f
        val layoutDirection = LocalLayoutDirection.current

        val opuixNavItems = remember(tabTitles, opuixNavIcons, opuixNavSelectedIcons, scopeBadgeCount, hasUpdateBadge) {
            tabTitles.mapIndexed { idx, label ->
                OpuixNavigationBarItem(
                    label = label,
                    icon = opuixNavIcons[idx],
                    selectedIcon = opuixNavSelectedIcons[idx],
                    showDot = (idx == 2 && scopeBadgeCount > 0) || (idx == 3 && hasUpdateBadge),
                )
            }
        }

        // Persistent 4-slot action list with stable keys so Opuix's ConnectedIconButtonGroup runs its
        // built-in horizontal expand/shrink & spring corner-radius morphing across 1/2/3-button tabs.
        val topBarActions = listOf(
            ConnectedIconButtonAction(
                icon = OpuixIcons.Search,
                contentDescription = if (selectedTab == 1) s.mapSearchHint else s.searchAppsHint,
                key = "top_search",
                visible = selectedTab == 1 || selectedTab == 2,
                onClick = {
                    if (selectedTab == 1) {
                        controller.showLocationSearch = true
                    } else if (selectedTab == 2) {
                        controller.showScopeSearch = true
                    }
                },
            ),
            ConnectedIconButtonAction(
                icon = OpuixIcons.RefreshCw,
                contentDescription = s.refresh,
                key = "top_refresh",
                visible = selectedTab == 0 || selectedTab == 2,
                iconRotationDeg = refreshSpinDeg,
                onClick = {
                    refreshSpinTarget += 360f
                    HookStatus.refreshScopeAndTargets()
                    if (selectedTab == 2) {
                        controller.loadInstalledApps(force = true)
                    } else {
                        controller.refreshIp()
                    }
                },
            ),
            ConnectedIconButtonAction(
                icon = OpuixIcons.MoreVertical,
                contentDescription = if (selectedTab == 1) s.mapSwitchProvider else s.moreOptions,
                key = "top_more",
                visible = selectedTab == 1 || selectedTab == 2,
                active = if (selectedTab == 1) showMapProviderMenu else showScopeMoreMenu,
                onClick = {
                    if (selectedTab == 1) {
                        showMapProviderMenu = !showMapProviderMenu
                    } else if (selectedTab == 2) {
                        showScopeMoreMenu = !showScopeMoreMenu
                    }
                },
            ),
            ConnectedIconButtonAction(
                icon = if (isDark) OpuixIcons.Sun else OpuixIcons.Moon,
                contentDescription = s.themeModeTitle,
                key = "top_theme",
                visible = selectedTab == 0 || selectedTab == 3,
                onClickWithOrigin = { origin ->
                    revealController.requestOrigin(origin)
                    controller.setThemeMode(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                },
                onClick = {
                    revealController.requestOrigin(null)
                    controller.setThemeMode(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                },
            ),
        )

        val fastestProvider = controller.fastestMapProvider()
        val fastestMs = fastestProvider?.let { (controller.mapPings[it] as? MapPingState.Ready)?.latencyMs }
        val autoSubtitle = when {
            controller.mapPinging && fastestProvider == null -> s.mapPingTesting
            fastestProvider != null && fastestMs != null -> "${s.mapProviderLabel(fastestProvider)} · ${fastestMs}ms"
            else -> s.mapAutoPreferBadge
        }
        val mapDropdownOptions = buildList {
            add(
                DropdownOption(
                    label = s.mapAutoPreferTitle,
                    subtitle = autoSubtitle,
                    icon = OpuixIcons.Sparkles,
                    selected = controller.mapAutoPreferred,
                ),
            )
            mapProviderEntries.forEachIndexed { idx, (provider, label) ->
                val ping = controller.mapPings[provider] ?: MapPingState.Idle
                val pingLabel = when (ping) {
                    MapPingState.Testing -> s.mapPingTesting
                    is MapPingState.Ready -> "${ping.latencyMs}ms"
                    MapPingState.Failed -> s.mapPingTimeout
                    MapPingState.Idle -> "--"
                }
                add(
                    DropdownOption(
                        label = label,
                        subtitle = "${provider.crsTag()} · $pingLabel",
                        dividerBefore = idx == 0,
                        selected = !controller.mapAutoPreferred && controller.mapProvider == provider,
                    ),
                )
            }
        }
        val mapSelectedIdx = if (controller.mapAutoPreferred) {
            0
        } else {
            val idx = mapProviderEntries.indexOfFirst { it.first == controller.mapProvider }
            if (idx >= 0) idx + 1 else -1
        }

        val scopeDropdownOptions = listOf(
            DropdownOption(
                label = s.showSystemApps,
                selected = controller.targetsShowSystem,
            ),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(OpuixTheme.colors.bg),
        ) {
            if (isWide) {
                OpuixNavigationRail(
                    items = opuixNavItems,
                    selectedIndex = selectedTab,
                    onSelect = ::selectTab,
                    onPrimaryActionClick = {
                        when (selectedTab) {
                            1 -> controller.showLocationSearch = true
                            2 -> {
                                refreshSpinTarget += 360f
                                HookStatus.refreshScopeAndTargets()
                                controller.loadInstalledApps(force = true)
                            }
                            else -> {
                                refreshSpinTarget += 360f
                                HookStatus.refreshScopeAndTargets()
                                controller.refreshIp()
                            }
                        }
                    },
                    primaryActionIcon = if (selectedTab == 1) OpuixIcons.Search else OpuixIcons.RefreshCw,
                    primaryActionDescription = if (selectedTab == 1) s.mapSearchHint else s.refresh,
                    showSearchAction = selectedTab == 2,
                    onSearchClick = { controller.showScopeSearch = true },
                    searchDescription = s.searchAppsHint,
                    onSettingsClick = null,
                )
            }

            RaisedSheetScaffold(
                modifier = Modifier.weight(1f),
                collapseProgress = effectiveCollapse,
                allCornersRounded = isWide,
                sheetEndMargin = if (isWide) 12.dp else 0.dp,
                sheetVerticalMargin = if (isWide) 10.dp else 0.dp,
                topBar = {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        ChromeTopBar(
                            title = currentTitle,
                            largeTitle = useLargeHeader,
                            navigationIcon = null,
                            onNavigationClick = null,
                            actions = topBarActions,
                            collapseProgress = effectiveCollapse,
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(top = 52.dp, end = 14.dp),
                        ) {
                            OpuixDropdownMenu(
                                expanded = showMapProviderMenu,
                                onDismissRequest = { showMapProviderMenu = false },
                                options = mapDropdownOptions,
                                selectedIndex = mapSelectedIdx,
                                onOptionSelected = { idx ->
                                    if (idx == 0) {
                                        controller.enableAutoPreferredMap(showToast = true)
                                    } else {
                                        mapProviderEntries.getOrNull(idx - 1)?.first?.let {
                                            controller.selectMapProvider(it)
                                        }
                                    }
                                    showMapProviderMenu = false
                                },
                                anchorBelowEnd = true,
                                offsetDp = DpOffset(0.dp, 0.dp),
                                transformOrigin = TransformOrigin(1f, 0f),
                                minWidth = 248.dp,
                                maxWidth = 310.dp,
                            )
                            OpuixDropdownMenu(
                                expanded = showScopeMoreMenu,
                                onDismissRequest = { showScopeMoreMenu = false },
                                options = scopeDropdownOptions,
                                selectedIndex = if (controller.targetsShowSystem) 0 else -1,
                                onOptionSelected = {
                                    controller.targetsShowSystem = !controller.targetsShowSystem
                                    showScopeMoreMenu = false
                                },
                                anchorBelowEnd = true,
                                offsetDp = DpOffset(0.dp, 0.dp),
                                transformOrigin = TransformOrigin(1f, 0f),
                                minWidth = 196.dp,
                                maxWidth = 260.dp,
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!isWide) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OpuixNavigationBar(
                                items = opuixNavItems,
                                selectedIndex = selectedTab,
                                onSelect = ::selectTab,
                                style = NavigationBarStyle.Minimal,
                            )
                            // Semantics-only accessibility overlay (no pointerInput/clickable so raw touch & scrub pass straight through)
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(top = 12.dp, bottom = 18.dp)
                                    .width(290.dp)
                                    .height(48.dp),
                            ) {
                                tabTitles.forEachIndexed { idx, label ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .semantics {
                                                role = Role.Tab
                                                selected = (selectedTab == idx)
                                                contentDescription = label
                                                onClick(label = label) {
                                                    selectTab(idx)
                                                    true
                                                }
                                            },
                                    )
                                }
                            }
                        }
                    }
                },
                snackbarHost = { OpuixSnackbarHost(opuixSnackbarState) },
            ) { innerPadding ->
                val listContentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = 12.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = innerPadding.calculateBottomPadding() + 20.dp,
                )
                val mapContentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = 0.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = innerPadding.calculateBottomPadding(),
                )
                val listNestedModifier = if (useLargeHeader) {
                    Modifier.nestedScroll(headerNestedScroll)
                } else {
                    Modifier
                }

                CompositionLocalProvider(LocalOnRaisedSheet provides true) {
                    HorizontalPager(
                        state = pagerState,
                        overscrollEffect = null,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        when (page) {
                            0 -> OverviewTab(
                                config = config,
                                hookState = hookState,
                                controller = controller,
                                s = s,
                                contentPadding = listContentPadding,
                                modifier = listNestedModifier,
                            )
                            1 -> LocationTab(
                                config = config,
                                controller = controller,
                                s = s,
                                contentPadding = mapContentPadding,
                            )
                            2 -> TargetsTab(
                                config = config,
                                hookState = hookState,
                                controller = controller,
                                s = s,
                                contentPadding = listContentPadding,
                                onOpenAppConfig = { pkg -> onPushRoute(AppRoute.AppConfig(pkg)) },
                                modifier = listNestedModifier,
                            )
                            else -> SettingsTab(
                                config = config,
                                controller = controller,
                                s = s,
                                contentPadding = listContentPadding,
                                onExportClick = onExportClick,
                                onImportClick = onImportClick,
                                onPushRoute = onPushRoute,
                                modifier = listNestedModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact right-side live ping + active checkmark indicator for Map API menus.
 */
@Composable
private fun MapPingTrailingIndicator(
    ping: MapPingState,
    selected: Boolean,
    statusColors: SemanticStatusColors,
    accentColor: Color,
    mutedColor: Color,
    s: Strings,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (ping) {
            MapPingState.Testing -> {
                OpuixCircularProgress(
                    size = 13.dp,
                    strokeWidth = 1.8.dp,
                    color = accentColor,
                )
            }
            is MapPingState.Ready -> {
                val pingColor = when {
                    ping.latencyMs < 150L -> statusColors.ok
                    ping.latencyMs < 400L -> Color(0xFFD98A1F)
                    else -> statusColors.warn
                }
                Text(
                    text = "${ping.latencyMs}ms",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    color = pingColor,
                )
            }
            MapPingState.Failed -> {
                Text(
                    text = s.mapPingTimeout,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = statusColors.warn,
                )
            }
            MapPingState.Idle -> {
                Text(
                    text = "--",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = mutedColor,
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = MiuixCompatIcons.Check,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Flush-height progressive top blur surface: avoids blurring stationary first cards while still
 * giving crisp frosted blur as scrolled content passes underneath.
 */
@Composable
private fun ProgressiveGlassAppBarHost(
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
    content: @Composable (topBarButtonBackdrop: LayerBackdrop?) -> Unit,
) {
    val renderedBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val topInset = WindowInsets.statusBars.getTop(density)
    val blurColors = BlurColors(
        blendColors = listOf(BlendColorEntry(MiuixTheme.colorScheme.surface.copy(alpha = 0.35f))),
    )
    Box(modifier = modifier) {
        if (backdrop != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val bandHeight = (topInset + MiuixTopAppBarDefaults.CollapsedHeight.toPx() + 4.dp.toPx()).toInt()
                        val placeable = measurable.measure(
                            constraints.copy(minHeight = bandHeight, maxHeight = bandHeight),
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.placeRelative(0, 0) }
                    }
                    .layerBackdrop(renderedBackdrop)
                    .progressiveTextureBlur(
                        backdrop = backdrop,
                        shape = RectangleShape,
                        gradient = ProgressiveBlur.Top.copy(curve = 0.5f),
                        blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                        colors = blurColors,
                    ),
            )
        }
        content(renderedBackdrop.takeIf { backdrop != null })
    }
}
