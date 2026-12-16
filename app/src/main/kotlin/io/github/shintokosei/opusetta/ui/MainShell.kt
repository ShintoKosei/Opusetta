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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge as M3Badge
import androidx.compose.material3.BadgedBox as M3BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider as M3Divider
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar as M3NavigationBar
import androidx.compose.material3.NavigationBarItem as M3NavigationBarItem
import androidx.compose.material3.NavigationRail as M3NavigationRail
import androidx.compose.material3.NavigationRailItem as M3NavigationRailItem
import androidx.compose.material3.Scaffold as M3Scaffold
import androidx.compose.material3.SnackbarHost as M3SnackbarHost
import androidx.compose.material3.SnackbarHostState as M3SnackbarHostState
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.TopAppBar as M3TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import io.github.shintokosei.opusetta.data.HookState
import io.github.shintokosei.opusetta.data.HookStatus
import io.github.shintokosei.opusetta.data.MapPingState
import io.github.shintokosei.opusetta.data.MapProvider
import io.github.shintokosei.opusetta.data.MapTileLoader
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.PredictiveBackStyle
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

@OptIn(ExperimentalMaterial3Api::class)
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
    val pushRoute: (AppRoute) -> Unit = { r -> if (backStack.lastOrNull() != r) backStack.add(r) }
    val popRoute: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    val navCornerRadius = rememberDeviceCornerRadius(defaultRadius = 32.dp)
    val roundAllCorners = config.predictiveBackStyle == PredictiveBackStyle.AOSP ||
        config.predictiveBackStyle == PredictiveBackStyle.SCALE ||
        config.predictiveBackStyle == PredictiveBackStyle.CLASSIC
    val navBackdropColor = if (config.uiEngine == UiEngine.MIUIX) {
        MiuixTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val navEffects = remember(navCornerRadius, roundAllCorners, navBackdropColor) {
        NavDisplayEffects(
            enableCornerClip = true,
            cornerClipRadius = if (roundAllCorners && navCornerRadius <= 0.dp) 32.dp else navCornerRadius,
            cornerClipMode = if (roundAllCorners) NavCornerClipMode.All else NavCornerClipMode.Leading,
            dimAmount = 0.5f,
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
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
                    containerColor = Color.Transparent,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTabsStage(
    config: ModuleConfig,
    hookState: HookState,
    controller: AppController,
    isDark: Boolean,
    isWide: Boolean,
    s: Strings,
    snackMessage: String?,
    onClearSnack: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onPushRoute: (AppRoute) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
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
            selectedTab = pagerState.settledPage
            pendingTab = null
        }
    }

    fun selectTab(index: Int) {
        showMapProviderMenu = false
        showScopeMoreMenu = false
        if (index == selectedTab && pagerState.currentPage == index) return
        selectedTab = index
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
    val navIcons = listOf(Icons.Rounded.Home, Icons.Rounded.LocationOn, Icons.Rounded.GridView, Icons.Rounded.Settings)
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
        val scrollBehavior = MiuixScrollBehavior()
        val isContentScrolled by remember(scrollBehavior) {
            derivedStateOf { scrollBehavior.state.contentOffset < 0f }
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
                                    icon = navIcons[idx],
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
                                    scrollBehavior = if (selectedTab == 1) null else scrollBehavior,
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
                                                        imageVector = navIcons[idx],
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

                        val listModifier = Modifier
                            .scrollEndHaptic()
                            .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                            .nestedScroll(scrollBehavior.nestedScrollConnection)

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
                                        modifier = listModifier,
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
                                        modifier = listModifier,
                                    )
                                    else -> SettingsTab(
                                        config = config,
                                        controller = controller,
                                        s = s,
                                        contentPadding = contentPadding,
                                        onExportClick = onExportClick,
                                        onImportClick = onImportClick,
                                        onPushRoute = onPushRoute,
                                        modifier = listModifier,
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
                        M3Icon(
                            imageVector = Icons.Rounded.Bolt,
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
                            M3Icon(
                                imageVector = Icons.Rounded.Check,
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
        val m3Snackbar = remember { M3SnackbarHostState() }
        LaunchedEffect(snackMessage) {
            if (snackMessage != null) {
                m3Snackbar.showSnackbar(snackMessage)
                onClearSnack()
            }
        }

        val scrollBehavior = if (isWide || selectedTab == 1) {
            TopAppBarDefaults.pinnedScrollBehavior()
        } else {
            TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        }
        val layoutDirection = LocalLayoutDirection.current

        val m3Actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            AnimatedContent(
                targetState = selectedTab,
                contentAlignment = Alignment.CenterEnd,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.88f))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.88f))
                        .using(SizeTransform(clip = false))
                },
                label = "m3TopBarActions",
            ) { tab ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (tab) {
                        0 -> {
                            M3IconButton(
                                onClick = {
                                    refreshSpinTarget += 360f
                                    HookStatus.refreshScopeAndTargets()
                                    controller.refreshIp()
                                },
                            ) {
                                M3Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = s.refresh,
                                    modifier = Modifier.graphicsLayer { rotationZ = refreshSpinDeg },
                                )
                            }
                        }
                        1 -> {
                            Box {
                                M3IconButton(onClick = { showMapProviderMenu = true }) {
                                    M3Icon(Icons.Rounded.MoreVert, contentDescription = s.mapSwitchProvider)
                                }
                                DropdownMenu(
                                    expanded = showMapProviderMenu,
                                    onDismissRequest = { showMapProviderMenu = false },
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    val statusColors = LocalStatusColors.current
                                    val fastestProvider = controller.fastestMapProvider()
                                    val fastestMs = fastestProvider?.let { (controller.mapPings[it] as? MapPingState.Ready)?.latencyMs }
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            M3Icon(
                                                Icons.Rounded.Bolt,
                                                contentDescription = null,
                                                tint = if (controller.mapAutoPreferred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        text = {
                                            Column {
                                                M3Text(
                                                    text = s.mapAutoPreferTitle,
                                                    fontWeight = if (controller.mapAutoPreferred) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (controller.mapAutoPreferred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                )
                                                val sub = when {
                                                    controller.mapPinging && fastestProvider == null -> s.mapPingTesting
                                                    fastestProvider != null && fastestMs != null -> "${s.mapProviderLabel(fastestProvider)} · ${fastestMs}ms"
                                                    else -> s.mapAutoPreferBadge
                                                }
                                                M3Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        trailingIcon = if (controller.mapAutoPreferred) {
                                            {
                                                M3Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            controller.enableAutoPreferredMap(showToast = true)
                                            showMapProviderMenu = false
                                        },
                                    )
                                    M3Divider(modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp))
                                    mapProviderEntries.forEach { (p, label) ->
                                        val sel = controller.mapProvider == p
                                        val ping = controller.mapPings[p] ?: MapPingState.Idle
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    M3Text(
                                                        text = label,
                                                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    M3Text(
                                                        text = p.crsTag(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            },
                                            trailingIcon = {
                                                MapPingTrailingIndicator(
                                                    ping = ping,
                                                    selected = sel,
                                                    statusColors = statusColors,
                                                    accentColor = MaterialTheme.colorScheme.primary,
                                                    mutedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    s = s,
                                                )
                                            },
                                            onClick = {
                                                controller.selectMapProvider(p)
                                                showMapProviderMenu = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        2 -> {
                            M3IconButton(
                                onClick = {
                                    refreshSpinTarget += 360f
                                    HookStatus.refreshScopeAndTargets()
                                    controller.loadInstalledApps(force = true)
                                },
                            ) {
                                M3Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = s.refresh,
                                    modifier = Modifier.graphicsLayer { rotationZ = refreshSpinDeg },
                                )
                            }
                            Box {
                                M3IconButton(onClick = { showScopeMoreMenu = true }) {
                                    M3Icon(Icons.Rounded.MoreVert, contentDescription = s.moreOptions)
                                }
                                DropdownMenu(
                                    expanded = showScopeMoreMenu,
                                    onDismissRequest = { showScopeMoreMenu = false },
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            M3Text(
                                                text = s.showSystemApps,
                                                fontWeight = if (controller.targetsShowSystem) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (controller.targetsShowSystem) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            )
                                        },
                                        trailingIcon = if (controller.targetsShowSystem) {
                                            {
                                                M3Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            controller.targetsShowSystem = !controller.targetsShowSystem
                                            showScopeMoreMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            if (isWide) {
                M3NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    tabTitles.forEachIndexed { idx, label ->
                        M3NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = { selectTab(idx) },
                            icon = {
                                if (idx == 2 && scopeBadgeCount > 0) {
                                    M3BadgedBox(
                                        badge = {
                                            M3Badge(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            ) {
                                                M3Text(scopeBadgeCount.toString())
                                            }
                                        },
                                    ) {
                                        M3Icon(navIcons[idx], contentDescription = label)
                                    }
                                } else if (idx == 3 && hasUpdateBadge) {
                                    M3BadgedBox(
                                        badge = { M3Badge(containerColor = Color(0xFFE53935)) },
                                    ) {
                                        M3Icon(navIcons[idx], contentDescription = label)
                                    }
                                } else {
                                    M3Icon(navIcons[idx], contentDescription = label)
                                }
                            },
                            label = { M3Text(label) },
                        )
                    }
                }
            }

            M3Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .then(if (selectedTab != 1) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    if (isWide || selectedTab == 1) {
                        M3TopAppBar(
                            title = { M3Text(currentTitle) },
                            scrollBehavior = scrollBehavior,
                            actions = m3Actions,
                        )
                    } else {
                        LargeTopAppBar(
                            title = { M3Text(currentTitle) },
                            scrollBehavior = scrollBehavior,
                            actions = m3Actions,
                        )
                    }
                },
                bottomBar = {
                    if (!isWide) {
                        M3NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            tabTitles.forEachIndexed { idx, label ->
                                M3NavigationBarItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectTab(idx) },
                                    icon = {
                                        if (idx == 2 && scopeBadgeCount > 0) {
                                            M3BadgedBox(
                                                badge = {
                                                    M3Badge(
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    ) {
                                                        M3Text(scopeBadgeCount.toString())
                                                    }
                                                },
                                            ) {
                                                M3Icon(navIcons[idx], contentDescription = label)
                                            }
                                        } else if (idx == 3 && hasUpdateBadge) {
                                            M3BadgedBox(
                                                badge = { M3Badge(containerColor = Color(0xFFE53935)) },
                                            ) {
                                                M3Icon(navIcons[idx], contentDescription = label)
                                            }
                                        } else {
                                            M3Icon(navIcons[idx], contentDescription = label)
                                        }
                                    },
                                    label = { M3Text(label) },
                                )
                            }
                        }
                    }
                },
                snackbarHost = { M3SnackbarHost(m3Snackbar) },
            ) { innerPadding ->
                val contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = innerPadding.calculateBottomPadding() + 20.dp,
                )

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
                            contentPadding = contentPadding,
                        )
                        1 -> LocationTab(
                            config = config,
                            controller = controller,
                            s = s,
                            contentPadding = contentPadding,
                        )
                        2 -> TargetsTab(
                            config = config,
                            hookState = hookState,
                            controller = controller,
                            s = s,
                            contentPadding = contentPadding,
                            onOpenAppConfig = { pkg -> onPushRoute(AppRoute.AppConfig(pkg)) },
                        )
                        else -> SettingsTab(
                            config = config,
                            controller = controller,
                            s = s,
                            contentPadding = contentPadding,
                            onExportClick = onExportClick,
                            onImportClick = onImportClick,
                            onPushRoute = onPushRoute,
                        )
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
                CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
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
                M3Text(
                    text = "${ping.latencyMs}ms",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    color = pingColor,
                )
            }
            MapPingState.Failed -> {
                M3Text(
                    text = s.mapPingTimeout,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = statusColors.warn,
                )
            }
            MapPingState.Idle -> {
                M3Text(
                    text = "--",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = mutedColor,
                )
            }
        }
        if (selected) {
            M3Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(17.dp),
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
