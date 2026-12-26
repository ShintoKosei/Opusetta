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

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.view.ViewTreeObserver
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat
import com.nl8526.opuix.components.OpuixCircularRevealHost
import com.nl8526.opuix.platform.OpuixSystemBarsEffect
import com.nl8526.opuix.platform.rememberPlatformWallpaperSeedColor
import com.nl8526.opuix.theme.OpuixColorSpec
import com.nl8526.opuix.theme.OpuixPaletteStyle
import com.nl8526.opuix.theme.OpuixTheme
import com.nl8526.opuix.theme.opuixDarkColors
import com.nl8526.opuix.theme.opuixLightColors
import com.nl8526.opuix.theme.opuixMonetColors
import com.nl8526.opuix.theme.opuixTypography
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.ThemeMode
import io.github.shintokosei.opusetta.model.UiEngine
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.material.GlassBlur
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassRefract
import top.yukonga.miuix.kmp.material.GlassStyle
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

val WarmTerracotta = Color(0xFFD97757)
val DefaultOceanBlue = Color(0xFF3482FF)
private val SystemOpuixTypography = opuixTypography()

val SeedPaletteColors: List<Color?> = listOf(
    null,                // 0: System Wallpaper (fallback OceanBlue/WarmTerracotta)
    WarmTerracotta,      // 1: Warm Terracotta
    DefaultOceanBlue,    // 2: Ocean Blue
    Color(0xFF2E7D5B),   // 3: Forest Green
    Color(0xFF6B5CE7),   // 4: Royal Violet
    Color(0xFFD98A1F),   // 5: Amber Gold
    Color(0xFF8F4A4C),   // 6: Dusty Rose (AwaCast Pink)
)

@Immutable
data class SemanticStatusColors(
    val ok: Color,
    val okContainer: Color,
    val warn: Color,
    val warnContainer: Color,
)

val LocalStatusColors = staticCompositionLocalOf {
    SemanticStatusColors(
        ok = Color(0xFF2E7D5B),
        okContainer = Color(0x1F2E7D5B),
        warn = Color(0xFFB4451F),
        warnContainer = Color(0x1FB4451F),
    )
}

@Immutable
data class ThemeRevealController(
    val requestOrigin: (Offset?) -> Unit = {},
)

val LocalThemeRevealController = staticCompositionLocalOf { ThemeRevealController() }

/** True when rendered inside Opuix's RaisedSheetScaffold so grouped cards pick surfaceAlt in light mode. */
val LocalOnRaisedSheet = staticCompositionLocalOf { false }

val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }

@Immutable
data class GlassChromeConfig(
    val backdrop: Backdrop? = null,
    val liquidGlass: Boolean = true,
    val gaussianBlur: Boolean = true,
    val isDark: Boolean = false,
) {
    fun resolveGlassStyle(): GlassStyle {
        val base = GlassDefaults.style(isDark)
        return when {
            liquidGlass && gaussianBlur -> base.copy(
                blur = GlassBlur(small = 14f, big = 500f),
            )
            liquidGlass -> base.copy(
                blur = GlassBlur(small = 0f, big = 0f),
            )
            gaussianBlur -> base.copy(
                refract = GlassRefract(ior = 1.0f),
                blur = GlassBlur(small = 30f, big = 500f),
            )
            else -> base
        }
    }
}

val LocalGlassChrome = staticCompositionLocalOf { GlassChromeConfig() }

fun resolveWallpaperSeed(context: Context): Color {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        runCatching {
            val wp = WallpaperManager.getInstance(context)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            val primary = wp?.primaryColor?.toArgb()
            if (primary != null && primary != 0) return Color(primary)
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching {
            val accent = context.getColor(android.R.color.system_accent1_500)
            if (accent != 0) return Color(accent)
        }
    }
    return DefaultOceanBlue
}

fun resolveEffectiveSeed(context: Context, monetEnabled: Boolean, seedIndex: Int): Color {
    if (!monetEnabled) {
        return SeedPaletteColors.getOrNull(seedIndex) ?: WarmTerracotta
    }
    val chosen = SeedPaletteColors.getOrNull(seedIndex)
    return chosen ?: resolveWallpaperSeed(context)
}

fun resolvePaletteStyle(index: Int): ThemePaletteStyle =
    ThemePaletteStyle.entries.getOrElse(index) { ThemePaletteStyle.TonalSpot }

fun resolveColorSpec(index: Int): ThemeColorSpec =
    if (index == 0) ThemeColorSpec.Spec2021 else ThemeColorSpec.Spec2025

fun resolveOpuixPaletteStyle(index: Int): OpuixPaletteStyle = when (index) {
    0 -> OpuixPaletteStyle.TonalSpot
    1 -> OpuixPaletteStyle.Neutral
    2 -> OpuixPaletteStyle.Vibrant
    3 -> OpuixPaletteStyle.Expressive
    4 -> OpuixPaletteStyle.Rainbow
    5 -> OpuixPaletteStyle.FruitSalad
    6 -> OpuixPaletteStyle.Monochrome
    7 -> OpuixPaletteStyle.Fidelity
    8 -> OpuixPaletteStyle.Content
    else -> OpuixPaletteStyle.TonalSpot
}

fun resolveOpuixColorSpec(index: Int): OpuixColorSpec =
    if (index == 0) OpuixColorSpec.Spec2021 else OpuixColorSpec.Spec2025

private val ThemeColorAnimSpec = tween<Color>(durationMillis = 320, easing = FastOutSlowInEasing)

@Composable
private fun animColor(target: Color): Color {
    val c by animateColorAsState(
        targetValue = target,
        animationSpec = ThemeColorAnimSpec,
        label = "themeColor",
    )
    return c
}

@Composable
private fun animateMiuixColors(target: Colors): Colors = target.copy(
    primary = animColor(target.primary),
    onPrimary = animColor(target.onPrimary),
    primaryVariant = animColor(target.primaryVariant),
    onPrimaryVariant = animColor(target.onPrimaryVariant),
    primaryContainer = animColor(target.primaryContainer),
    onPrimaryContainer = animColor(target.onPrimaryContainer),
    secondary = animColor(target.secondary),
    onSecondary = animColor(target.onSecondary),
    secondaryVariant = animColor(target.secondaryVariant),
    onSecondaryVariant = animColor(target.onSecondaryVariant),
    secondaryContainer = animColor(target.secondaryContainer),
    onSecondaryContainer = animColor(target.onSecondaryContainer),
    tertiaryContainer = animColor(target.tertiaryContainer),
    onTertiaryContainer = animColor(target.onTertiaryContainer),
    background = animColor(target.background),
    onBackground = animColor(target.onBackground),
    onBackgroundVariant = animColor(target.onBackgroundVariant),
    surface = animColor(target.surface),
    onSurface = animColor(target.onSurface),
    surfaceVariant = animColor(target.surfaceVariant),
    onSurfaceSecondary = animColor(target.onSurfaceSecondary),
    onSurfaceVariantSummary = animColor(target.onSurfaceVariantSummary),
    onSurfaceVariantActions = animColor(target.onSurfaceVariantActions),
    surfaceContainer = animColor(target.surfaceContainer),
    onSurfaceContainer = animColor(target.onSurfaceContainer),
    onSurfaceContainerVariant = animColor(target.onSurfaceContainerVariant),
    surfaceContainerHigh = animColor(target.surfaceContainerHigh),
    onSurfaceContainerHigh = animColor(target.onSurfaceContainerHigh),
    surfaceContainerHighest = animColor(target.surfaceContainerHighest),
    onSurfaceContainerHighest = animColor(target.onSurfaceContainerHighest),
    outline = animColor(target.outline),
    dividerLine = animColor(target.dividerLine),
)

@Composable
fun OpusettaDualTheme(
    config: ModuleConfig,
    onResolvedDarkChange: (Boolean) -> Unit,
    content: @Composable (isDark: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (config.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var pendingRevealOrigin by remember { mutableStateOf<Offset?>(null) }
    val revealController = remember {
        ThemeRevealController(requestOrigin = { origin -> pendingRevealOrigin = origin })
    }
    val currentContent by rememberUpdatedState(content)
    val sharedContent = remember {
        movableContentOf<Boolean> { activeDark ->
            currentContent(activeDark)
        }
    }

    if (config.uiEngine != UiEngine.OPUIX || pendingRevealOrigin == null) {
        onResolvedDarkChange(isDark)
    }
    if (config.uiEngine != UiEngine.OPUIX) {
        if (!view.isInEditMode) {
            SideEffect {
                val window = (context as? Activity)?.window ?: return@SideEffect
                WindowInsetsControllerCompat(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    val useTinted = config.monetEnabled
    val effectiveSeed = remember(context, config.monetEnabled, config.seedColorIndex) {
        resolveEffectiveSeed(context, config.monetEnabled, config.seedColorIndex)
    }
    val platformSeed = rememberPlatformWallpaperSeedColor()
    val opuixSeed = remember(config.monetEnabled, config.seedColorIndex, platformSeed, effectiveSeed) {
        if (config.monetEnabled && config.seedColorIndex == 0) {
            platformSeed ?: effectiveSeed
        } else {
            effectiveSeed
        }
    }
    val effectivePaletteStyle = remember(useTinted, config.paletteStyleIndex) {
        if (useTinted) resolvePaletteStyle(config.paletteStyleIndex) else ThemePaletteStyle.TonalSpot
    }
    val effectiveColorSpec = remember(useTinted, config.colorSpecIndex) {
        if (useTinted) resolveColorSpec(config.colorSpecIndex) else ThemeColorSpec.Spec2025
    }
    val opuixPaletteStyle = remember(useTinted, config.paletteStyleIndex) {
        if (useTinted) resolveOpuixPaletteStyle(config.paletteStyleIndex) else OpuixPaletteStyle.TonalSpot
    }
    val opuixColorSpec = remember(useTinted, config.colorSpecIndex) {
        if (useTinted) resolveOpuixColorSpec(config.colorSpecIndex) else OpuixColorSpec.Spec2025
    }

    @Composable
    fun RenderThemedTree(activeDark: Boolean) {
        val opuixColors = remember(useTinted, opuixSeed, activeDark, opuixPaletteStyle, opuixColorSpec) {
            if (useTinted) {
                opuixMonetColors(
                    seedColor = opuixSeed,
                    darkTheme = activeDark,
                    paletteStyle = opuixPaletteStyle,
                    colorSpec = opuixColorSpec,
                )
            } else {
                val base = if (activeDark) opuixDarkColors() else opuixLightColors()
                base.copy(
                    interactive = base.accent,
                    interactiveText = if (activeDark) base.accentSoft else base.terracottaDeep,
                    interactiveContainer = base.accent.copy(alpha = if (activeDark) 0.22f else 0.14f),
                    focusRing = base.accent,
                    selectionHandle = base.accent,
                    selection = base.accent.copy(alpha = 0.24f),
                )
            }
        }

        val statusColors = remember(config.uiEngine, activeDark, opuixColors) {
            if (config.uiEngine == UiEngine.OPUIX) {
                SemanticStatusColors(
                    ok = opuixColors.success,
                    okContainer = opuixColors.successContainer,
                    warn = if (activeDark) opuixColors.accent else opuixColors.terracottaDeep,
                    warnContainer = opuixColors.accentContainer,
                )
            } else if (activeDark) {
                SemanticStatusColors(
                    ok = Color(0xFF56C490),
                    okContainer = Color(0x2956C490),
                    warn = Color(0xFFE87E56),
                    warnContainer = Color(0x29E87E56),
                )
            } else {
                SemanticStatusColors(
                    ok = Color(0xFF2E7D5B),
                    okContainer = Color(0x1F2E7D5B),
                    warn = Color(0xFFB4451F),
                    warnContainer = Color(0x1FB4451F),
                )
            }
        }

        val miuixController = remember(useTinted, effectiveSeed, activeDark, effectivePaletteStyle, effectiveColorSpec) {
            ThemeController(
                colorSchemeMode = if (useTinted) {
                    if (activeDark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight
                } else {
                    if (activeDark) ColorSchemeMode.Dark else ColorSchemeMode.Light
                },
                lightColors = miuixLightColorScheme(),
                darkColors = miuixDarkColorScheme(),
                keyColor = if (useTinted) effectiveSeed else null,
                colorSpec = effectiveColorSpec,
                paletteStyle = effectivePaletteStyle,
                isDark = activeDark,
            )
        }
        val miuixAnimated = animateMiuixColors(miuixController.currentColors())

        if (!view.isInEditMode && pendingRevealOrigin == null) {
            val activeBgArgb = (if (config.uiEngine == UiEngine.OPUIX) opuixColors.bg else miuixAnimated.surface).toArgb()
            SideEffect {
                (context as? Activity)?.window?.decorView?.setBackgroundColor(activeBgArgb)
            }
        }

        CompositionLocalProvider(
            LocalStatusColors provides statusColors,
            LocalThemeRevealController provides revealController,
        ) {
            MiuixTheme(colors = miuixAnimated) {
                OpuixTheme(
                    darkTheme = activeDark,
                    animateColors = pendingRevealOrigin == null,
                    colors = opuixColors,
                    typography = SystemOpuixTypography,
                ) {
                    if (config.uiEngine == UiEngine.OPUIX) {
                        OpuixSystemBarsEffect(darkTheme = activeDark)
                        if (!view.isInEditMode) {
                            DisposableEffect(view, activeDark) {
                                fun applySystemBarAppearance() {
                                    val window = (context as? Activity)?.window ?: return
                                    WindowInsetsControllerCompat(window, view).apply {
                                        isAppearanceLightStatusBars = !activeDark
                                        isAppearanceLightNavigationBars = !activeDark
                                    }
                                }
                                applySystemBarAppearance()
                                val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                                    if (hasFocus) applySystemBarAppearance()
                                }
                                view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
                                onDispose {
                                    if (view.viewTreeObserver.isAlive) {
                                        view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
                                    }
                                }
                            }
                        }
                    }
                    sharedContent(activeDark)
                }
            }
        }
    }

    if (config.uiEngine == UiEngine.OPUIX) {
        OpuixCircularRevealHost(
            isDark = isDark,
            revealOrigin = pendingRevealOrigin,
            onRevealFinished = { pendingRevealOrigin = null },
            onStatusBarWaveCrossed = { waveDark -> onResolvedDarkChange(waveDark) },
        ) { waveDark ->
            RenderThemedTree(activeDark = waveDark)
        }
    } else {
        RenderThemedTree(activeDark = isDark)
    }
}
