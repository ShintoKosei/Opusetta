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

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeCmf
import com.materialkolor.scheme.SchemeContent
import com.materialkolor.scheme.SchemeExpressive
import com.materialkolor.scheme.SchemeFidelity
import com.materialkolor.scheme.SchemeFruitSalad
import com.materialkolor.scheme.SchemeMonochrome
import com.materialkolor.scheme.SchemeNeutral
import com.materialkolor.scheme.SchemeRainbow
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.scheme.SchemeVibrant
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.ThemeMode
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

val WarmTerracotta = Color(0xFFC96442)
val DefaultOceanBlue = Color(0xFF3482FF)

val SeedPaletteColors: List<Color?> = listOf(
    null,                // 0: System Wallpaper (fallback OceanBlue/WarmTerracotta)
    WarmTerracotta,      // 1: Warm Terracotta
    DefaultOceanBlue,    // 2: Ocean Blue
    Color(0xFF2E7D5B),   // 3: Forest Green
    Color(0xFF6B5CE7),   // 4: Royal Violet
    Color(0xFFD98A1F),   // 5: Amber Gold
    Color(0xFF8F4A4C),   // 6: Dusty Rose (AwaCast Pink)
)

private val M3eShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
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

val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }

@Immutable
data class GlassChromeConfig(
    val backdrop: Backdrop? = null,
    val liquidGlass: Boolean = true,
    val gaussianBlur: Boolean = true,
    val isDark: Boolean = false,
) {
    fun resolveGlassStyle(): GlassStyle {
        // Match LSPosed / InstallerX-Revived official GlassDefaults.style(isDark) (ior=3.0f, edge=60/4/80/600)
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
        return SeedPaletteColors.getOrNull(seedIndex) ?: DefaultOceanBlue
    }
    val chosen = SeedPaletteColors.getOrNull(seedIndex)
    return chosen ?: resolveWallpaperSeed(context)
}

// Match AwaCast authentic HCT tonal spot / palette styles & Spec2021/2025/2026 so M3E & Miuix match seamlessly.
fun resolvePaletteStyle(index: Int): ThemePaletteStyle =
    ThemePaletteStyle.entries.getOrElse(index) { ThemePaletteStyle.TonalSpot }

fun resolveColorSpec(index: Int): ThemeColorSpec =
    if (index == 0) ThemeColorSpec.Spec2021 else ThemeColorSpec.Spec2025

fun buildMaterial3SchemeFromSeed(
    seed: Color,
    isDark: Boolean,
    paletteStyle: ThemePaletteStyle = ThemePaletteStyle.TonalSpot,
    colorSpec: ThemeColorSpec = ThemeColorSpec.Spec2025,
): ColorScheme {
    val hct = Hct.fromInt(seed.toArgb())
    val supports2025 = paletteStyle == ThemePaletteStyle.TonalSpot ||
        paletteStyle == ThemePaletteStyle.Neutral ||
        paletteStyle == ThemePaletteStyle.Vibrant ||
        paletteStyle == ThemePaletteStyle.Expressive
    val specVersion = when {
        paletteStyle == ThemePaletteStyle.Cmf -> ColorSpec.SpecVersion.SPEC_2026
        colorSpec == ThemeColorSpec.Spec2025 && supports2025 -> ColorSpec.SpecVersion.SPEC_2025
        else -> ColorSpec.SpecVersion.SPEC_2021
    }
    val scheme: DynamicScheme = when (paletteStyle) {
        ThemePaletteStyle.TonalSpot -> SchemeTonalSpot(hct, isDark, 0.0, specVersion)
        ThemePaletteStyle.Neutral -> SchemeNeutral(hct, isDark, 0.0, specVersion)
        ThemePaletteStyle.Vibrant -> SchemeVibrant(hct, isDark, 0.0, specVersion)
        ThemePaletteStyle.Expressive -> SchemeExpressive(hct, isDark, 0.0, specVersion)
        ThemePaletteStyle.Rainbow -> SchemeRainbow(hct, isDark, 0.0, specVersion)
        ThemePaletteStyle.FruitSalad -> SchemeFruitSalad(hct, isDark, 0.0, specVersion)
        ThemePaletteStyle.Monochrome -> SchemeMonochrome(hct, isDark, 0.0, specVersion)
        ThemePaletteStyle.Fidelity -> SchemeFidelity(hct, isDark, 0.0, specVersion)
        ThemePaletteStyle.Content -> SchemeContent(hct, isDark, 0.0, specVersion)
        ThemePaletteStyle.Cmf -> SchemeCmf(hct, isDark, 0.0, specVersion)
    }
    return ColorScheme(
        primary = Color(scheme.primary),
        onPrimary = Color(scheme.onPrimary),
        primaryContainer = Color(scheme.primaryContainer),
        onPrimaryContainer = Color(scheme.onPrimaryContainer),
        inversePrimary = Color(scheme.inversePrimary),
        secondary = Color(scheme.secondary),
        onSecondary = Color(scheme.onSecondary),
        secondaryContainer = Color(scheme.secondaryContainer),
        onSecondaryContainer = Color(scheme.onSecondaryContainer),
        tertiary = Color(scheme.tertiary),
        onTertiary = Color(scheme.onTertiary),
        tertiaryContainer = Color(scheme.tertiaryContainer),
        onTertiaryContainer = Color(scheme.onTertiaryContainer),
        background = Color(scheme.background),
        onBackground = Color(scheme.onBackground),
        surface = Color(scheme.surface),
        onSurface = Color(scheme.onSurface),
        surfaceVariant = Color(scheme.surfaceVariant),
        onSurfaceVariant = Color(scheme.onSurfaceVariant),
        surfaceTint = Color(scheme.surfaceTint),
        inverseSurface = Color(scheme.inverseSurface),
        inverseOnSurface = Color(scheme.inverseOnSurface),
        error = Color(scheme.error),
        onError = Color(scheme.onError),
        errorContainer = Color(scheme.errorContainer),
        onErrorContainer = Color(scheme.onErrorContainer),
        outline = Color(scheme.outline),
        outlineVariant = Color(scheme.outlineVariant),
        scrim = Color(scheme.scrim),
        surfaceBright = Color(scheme.surfaceBright),
        surfaceDim = Color(scheme.surfaceDim),
        surfaceContainer = Color(scheme.surfaceContainer),
        surfaceContainerHigh = Color(scheme.surfaceContainerHigh),
        surfaceContainerHighest = Color(scheme.surfaceContainerHighest),
        surfaceContainerLow = Color(scheme.surfaceContainerLow),
        surfaceContainerLowest = Color(scheme.surfaceContainerLowest),
        primaryFixed = Color(scheme.primaryFixed),
        primaryFixedDim = Color(scheme.primaryFixedDim),
        onPrimaryFixed = Color(scheme.onPrimaryFixed),
        onPrimaryFixedVariant = Color(scheme.onPrimaryFixedVariant),
        secondaryFixed = Color(scheme.secondaryFixed),
        secondaryFixedDim = Color(scheme.secondaryFixedDim),
        onSecondaryFixed = Color(scheme.onSecondaryFixed),
        onSecondaryFixedVariant = Color(scheme.onSecondaryFixedVariant),
        tertiaryFixed = Color(scheme.tertiaryFixed),
        tertiaryFixedDim = Color(scheme.tertiaryFixedDim),
        onTertiaryFixed = Color(scheme.onTertiaryFixed),
        onTertiaryFixedVariant = Color(scheme.onTertiaryFixedVariant),
    )
}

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
private fun animateMaterial3ColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = animColor(target.primary),
    onPrimary = animColor(target.onPrimary),
    primaryContainer = animColor(target.primaryContainer),
    onPrimaryContainer = animColor(target.onPrimaryContainer),
    inversePrimary = animColor(target.inversePrimary),
    secondary = animColor(target.secondary),
    onSecondary = animColor(target.onSecondary),
    secondaryContainer = animColor(target.secondaryContainer),
    onSecondaryContainer = animColor(target.onSecondaryContainer),
    tertiary = animColor(target.tertiary),
    onTertiary = animColor(target.onTertiary),
    tertiaryContainer = animColor(target.tertiaryContainer),
    onTertiaryContainer = animColor(target.onTertiaryContainer),
    background = animColor(target.background),
    onBackground = animColor(target.onBackground),
    surface = animColor(target.surface),
    onSurface = animColor(target.onSurface),
    surfaceVariant = animColor(target.surfaceVariant),
    onSurfaceVariant = animColor(target.onSurfaceVariant),
    surfaceTint = animColor(target.surfaceTint),
    inverseSurface = animColor(target.inverseSurface),
    inverseOnSurface = animColor(target.inverseOnSurface),
    error = animColor(target.error),
    onError = animColor(target.onError),
    errorContainer = animColor(target.errorContainer),
    onErrorContainer = animColor(target.onErrorContainer),
    outline = animColor(target.outline),
    outlineVariant = animColor(target.outlineVariant),
    surfaceBright = animColor(target.surfaceBright),
    surfaceDim = animColor(target.surfaceDim),
    surfaceContainer = animColor(target.surfaceContainer),
    surfaceContainerHigh = animColor(target.surfaceContainerHigh),
    surfaceContainerHighest = animColor(target.surfaceContainerHighest),
    surfaceContainerLow = animColor(target.surfaceContainerLow),
    surfaceContainerLowest = animColor(target.surfaceContainerLowest),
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
    onResolvedDarkChange(isDark)

    if (!view.isInEditMode) {
        SideEffect {
            val window = (context as? Activity)?.window ?: return@SideEffect
            WindowInsetsControllerCompat(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val useTinted = config.monetEnabled || config.seedColorIndex != 0
    val effectiveSeed = remember(context, config.monetEnabled, config.seedColorIndex) {
        resolveEffectiveSeed(context, config.monetEnabled, config.seedColorIndex)
    }
    val effectivePaletteStyle = remember(useTinted, config.paletteStyleIndex) {
        if (useTinted) resolvePaletteStyle(config.paletteStyleIndex) else ThemePaletteStyle.TonalSpot
    }
    val effectiveColorSpec = remember(useTinted, config.colorSpecIndex) {
        if (useTinted) resolveColorSpec(config.colorSpecIndex) else ThemeColorSpec.Spec2025
    }

    val statusColors = remember(isDark) {
        if (isDark) {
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

    val m3Animated = animateMaterial3ColorScheme(
        remember(effectiveSeed, isDark, effectivePaletteStyle, effectiveColorSpec) {
            buildMaterial3SchemeFromSeed(
                seed = effectiveSeed,
                isDark = isDark,
                paletteStyle = effectivePaletteStyle,
                colorSpec = effectiveColorSpec,
            )
        },
    )

    val miuixController = remember(useTinted, effectiveSeed, isDark, effectivePaletteStyle, effectiveColorSpec) {
        ThemeController(
            colorSchemeMode = if (useTinted) {
                if (isDark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight
            } else {
                if (isDark) ColorSchemeMode.Dark else ColorSchemeMode.Light
            },
            lightColors = miuixLightColorScheme(),
            darkColors = miuixDarkColorScheme(),
            keyColor = if (useTinted) effectiveSeed else null,
            colorSpec = effectiveColorSpec,
            paletteStyle = effectivePaletteStyle,
            isDark = isDark,
        )
    }
    val miuixAnimated = animateMiuixColors(miuixController.currentColors())

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MiuixTheme(colors = miuixAnimated) {
            MaterialTheme(
                colorScheme = m3Animated,
                shapes = M3eShapes,
            ) {
                content(isDark)
            }
        }
    }
}
