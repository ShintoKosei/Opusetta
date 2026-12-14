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

// Adapted from compose-miuix-ui & InstallerX-Revived BgEffectBackground (Apache 2.0).
@file:androidx.annotation.RequiresApi(android.os.Build.VERSION_CODES.TIRAMISU)

package io.github.shintokosei.opusetta.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.material.RuntimeShader
import top.yukonga.miuix.kmp.material.asBrush
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

object AboutBlendTokens {
    val OverlayExtraThinLight = listOf(BlendColorEntry(Color(0x0F7A7A7A), BlurBlendMode.Luminosity))
    val OverlayExtraThinDark = listOf(BlendColorEntry(Color(0x757A7A75), BlurBlendMode.Luminosity))
    val PuredRegularLight = listOf(
        BlendColorEntry(Color(0x340034F9), BlurBlendMode.Overlay),
        BlendColorEntry(Color(0xB3FFFFFF), BlurBlendMode.HardLight),
    )

    fun logoBlend(isDark: Boolean): List<BlendColorEntry> = if (isDark) {
        listOf(
            BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
            BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
            BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab),
        )
    } else {
        listOf(
            BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
            BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
            BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab),
        )
    }
}

private enum class BgDeviceType { PHONE, PAD }

internal class BgEffectPaletteConfig(
    val points: FloatArray,
    val colors1: FloatArray,
    val colors2: FloatArray,
    val colors3: FloatArray,
    val colorInterpPeriod: Float,
    val lightOffset: Float,
    val saturateOffset: Float,
    val pointOffset: Float,
    val fallbackLight: List<Color>? = null,
    val fallbackDark: List<Color>? = null,
)

private object BgEffectPresets {

    private val PHONE_LIGHT = BgEffectPaletteConfig(
        points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
        colors1 = floatArrayOf(1.0f, 0.9f, 0.94f, 1.0f, 1.0f, 0.84f, 0.89f, 1.0f, 0.97f, 0.73f, 0.82f, 1.0f, 0.64f, 0.65f, 0.98f, 1.0f),
        colors2 = floatArrayOf(0.58f, 0.74f, 1.0f, 1.0f, 1.0f, 0.9f, 0.93f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.97f, 0.77f, 0.84f, 1.0f),
        colors3 = floatArrayOf(0.98f, 0.86f, 0.9f, 1.0f, 0.6f, 0.73f, 0.98f, 1.0f, 0.92f, 0.93f, 1.0f, 1.0f, 0.56f, 0.69f, 1.0f, 1.0f),
        colorInterpPeriod = 5.0f,
        lightOffset = 0.1f,
        saturateOffset = 0.2f,
        pointOffset = 0.2f,
    )

    private val PHONE_DARK = BgEffectPaletteConfig(
        points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
        colors1 = floatArrayOf(0.2f, 0.06f, 0.88f, 0.4f, 0.3f, 0.14f, 0.55f, 0.5f, 0.0f, 0.64f, 0.96f, 0.5f, 0.11f, 0.16f, 0.83f, 0.4f),
        colors2 = floatArrayOf(0.07f, 0.15f, 0.79f, 0.5f, 0.62f, 0.21f, 0.67f, 0.5f, 0.06f, 0.25f, 0.84f, 0.5f, 0.0f, 0.2f, 0.78f, 0.5f),
        colors3 = floatArrayOf(0.58f, 0.3f, 0.74f, 0.4f, 0.27f, 0.18f, 0.6f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f, 0.12f, 0.16f, 0.7f, 0.6f),
        colorInterpPeriod = 8.0f,
        lightOffset = 0.0f,
        saturateOffset = 0.17f,
        pointOffset = 0.4f,
    )

    private val PAD_LIGHT = BgEffectPaletteConfig(
        points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
        colors1 = floatArrayOf(0.99f, 0.77f, 0.86f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.72f, 0.74f, 1.0f, 1.0f, 0.98f, 0.76f, 0.8f, 1.0f),
        colors2 = floatArrayOf(0.66f, 0.75f, 1.0f, 1.0f, 1.0f, 0.86f, 0.91f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.97f, 0.77f, 0.84f, 1.0f),
        colors3 = floatArrayOf(0.97f, 0.79f, 0.85f, 1.0f, 0.65f, 0.68f, 0.98f, 1.0f, 0.66f, 0.77f, 1.0f, 1.0f, 0.72f, 0.73f, 0.98f, 1.0f),
        colorInterpPeriod = 7.0f,
        lightOffset = 0.1f,
        saturateOffset = 0.2f,
        pointOffset = 0.2f,
    )

    private val PAD_DARK = BgEffectPaletteConfig(
        points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
        colors1 = floatArrayOf(0.66f, 0.26f, 0.62f, 0.4f, 0.06f, 0.25f, 0.84f, 0.5f, 0.0f, 0.64f, 0.96f, 0.5f, 0.14f, 0.18f, 0.55f, 0.5f),
        colors2 = floatArrayOf(0.07f, 0.15f, 0.79f, 0.5f, 0.11f, 0.16f, 0.83f, 0.5f, 0.06f, 0.25f, 0.84f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f),
        colors3 = floatArrayOf(0.58f, 0.3f, 0.74f, 0.5f, 0.11f, 0.16f, 0.83f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f, 0.27f, 0.18f, 0.6f, 0.6f),
        colorInterpPeriod = 7.0f,
        lightOffset = 0.0f,
        saturateOffset = 0.0f,
        pointOffset = 0.2f,
    )

    fun get(deviceType: BgDeviceType, isDark: Boolean): BgEffectPaletteConfig = when (deviceType) {
        BgDeviceType.PAD -> if (isDark) PAD_DARK else PAD_LIGHT
        BgDeviceType.PHONE -> if (isDark) PHONE_DARK else PHONE_LIGHT
    }
}

private class BgEffectPainter {
    val runtimeShader by lazy {
        RuntimeShader(OS3_BG_FRAG).apply {
            setFloatUniform("uTranslateY", 0f)
            setFloatUniform("uNoiseScale", 1.5f)
            setFloatUniform("uPointRadiusMulti", 1f)
            setFloatUniform("uAlphaMulti", 1f)
        }
    }

    val brush: Brush get() = runtimeShader.asBrush()

    private val resolution = FloatArray(2)
    private val bound = FloatArray(4)
    private val colorsBuffer = FloatArray(16)
    private val pointsAnimBuffer = FloatArray(8)
    private var animTime = Float.NaN
    private var cachedUniformPreset: BgEffectPaletteConfig? = null
    private var cachedLogoH = Float.NaN
    private var cachedTotalH = Float.NaN
    private var cachedTotalW = Float.NaN
    private var cachedColorStage = Float.NaN
    private var cachedColorsPreset: BgEffectPaletteConfig? = null
    private var cachedPointsTime = Float.NaN
    private var cachedPointsPreset: BgEffectPaletteConfig? = null

    fun updateResolution(w: Float, h: Float) {
        if (resolution[0] == w && resolution[1] == h) return
        resolution[0] = w
        resolution[1] = h
        runtimeShader.setFloatUniform("uResolution", resolution)
    }

    fun updateAnimTime(time: Float) {
        if (animTime == time) return
        animTime = time
        runtimeShader.setFloatUniform("uAnimTime", time)
    }

    fun updatePointsAnim(time: Float, preset: BgEffectPaletteConfig) {
        if (cachedPointsTime == time && cachedPointsPreset === preset) return
        val offset = preset.pointOffset
        for (i in 0 until 4) {
            val sx = preset.points[i * 3]
            val sy = preset.points[i * 3 + 1]
            val ax = sx + sin(time + sy) * offset
            val ay = sy + cos(time + ax) * offset
            pointsAnimBuffer[i * 2] = ax
            pointsAnimBuffer[i * 2 + 1] = ay
        }
        runtimeShader.setFloatUniform("uPointsAnim", pointsAnimBuffer)
        cachedPointsTime = time
        cachedPointsPreset = preset
    }

    fun updateColors(preset: BgEffectPaletteConfig, stage: Float) {
        if (cachedColorsPreset === preset && cachedColorStage == stage) return
        val base = stage.toInt()
        val frac = stage - base
        fun pick(idx: Int) = when (idx.mod(4)) {
            1 -> preset.colors1
            3 -> preset.colors3
            else -> preset.colors2
        }
        val start = pick(base)
        val end = pick(base + 1)
        for (i in 0 until 16) colorsBuffer[i] = start[i] + (end[i] - start[i]) * frac
        runtimeShader.setFloatUniform("uColors", colorsBuffer)
        cachedColorsPreset = preset
        cachedColorStage = stage
    }

    fun updateBoundIfNeeded(logoH: Float, totalH: Float, totalW: Float) {
        if (cachedLogoH == logoH && cachedTotalH == totalH && cachedTotalW == totalW) return
        val heightRatio = if (totalH > 0f) logoH / totalH else 0.5f
        if (totalW <= totalH) {
            bound[0] = 0f; bound[1] = 1f - heightRatio; bound[2] = 1f; bound[3] = heightRatio
        } else {
            val ar = totalW / totalH
            val cy = 1f - heightRatio / 2f
            bound[0] = 0f; bound[1] = cy - ar / 2f; bound[2] = 1f; bound[3] = ar
        }
        runtimeShader.setFloatUniform("uBound", bound)
        cachedLogoH = logoH; cachedTotalH = totalH; cachedTotalW = totalW
    }

    fun updatePresetIfNeeded(preset: BgEffectPaletteConfig) {
        if (cachedUniformPreset === preset) return
        runtimeShader.setFloatUniform("uPoints", preset.points)
        runtimeShader.setFloatUniform("uLightOffset", preset.lightOffset)
        runtimeShader.setFloatUniform("uSaturateOffset", preset.saturateOffset)
        cachedUniformPreset = preset
    }
}

@Composable
internal fun BgEffectBackground(
    isDark: Boolean,
    isWide: Boolean,
    dynamicBackground: Boolean,
    paletteOverride: BgEffectPaletteConfig? = null,
    modifier: Modifier = Modifier,
    bgModifier: Modifier = Modifier,
    alpha: () -> Float = { 1f },
    content: @Composable BoxScope.() -> Unit,
) {
    val shaderSupported = remember { isRuntimeShaderSupported() }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !shaderSupported) {
        val fallbackColors = if (isDark) paletteOverride?.fallbackDark else paletteOverride?.fallbackLight
        if (fallbackColors != null) {
            Box(modifier = modifier) {
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(bgModifier)
                        .background(Brush.verticalGradient(fallbackColors)),
                )
                content()
            }
        } else {
            Box(modifier = modifier, content = content)
        }
        return
    }
    Box(modifier = modifier) {
        val surface = MiuixTheme.colorScheme.surface
        val deviceType = if (isWide) BgDeviceType.PAD else BgDeviceType.PHONE
        val painter = remember { BgEffectPainter() }
        val targetPreset = remember(deviceType, isDark, paletteOverride) {
            paletteOverride ?: BgEffectPresets.get(deviceType, isDark)
        }
        var fromPreset by remember { mutableStateOf(targetPreset) }
        val blendAnim = remember { Animatable(1f) }
        LaunchedEffect(targetPreset) {
            if (targetPreset !== fromPreset) {
                blendAnim.snapTo(0f)
                blendAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                )
                fromPreset = targetPreset
            }
        }
        val preset = if (blendAnim.value >= 1f || fromPreset === targetPreset) {
            targetPreset
        } else {
            lerpBgPreset(fromPreset, targetPreset, blendAnim.value)
        }
        val colorStage = remember { Animatable(0f) }

        LaunchedEffect(dynamicBackground, targetPreset) {
            if (!dynamicBackground) return@LaunchedEffect
            var targetStage = floor(colorStage.value) + 1f
            while (isActive) {
                delay((targetPreset.colorInterpPeriod * 500).toLong())
                colorStage.animateTo(
                    targetValue = targetStage,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
                )
                targetStage += 1f
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .then(bgModifier)
                .then(BgEffectElement(painter, preset, surface, dynamicBackground, { colorStage.value }, alpha)),
        )
        content()
    }
}

private data class BgEffectElement(
    val painter: BgEffectPainter,
    val preset: BgEffectPaletteConfig,
    val surface: Color,
    val playing: Boolean,
    val colorStage: () -> Float,
    val alpha: () -> Float,
) : ModifierNodeElement<BgEffectNode>() {
    override fun create() = BgEffectNode(painter, preset, surface, playing, colorStage, alpha)
    override fun update(node: BgEffectNode) = node.update(painter, preset, surface, playing, colorStage, alpha)
}

private class BgEffectNode(
    private var painter: BgEffectPainter,
    private var preset: BgEffectPaletteConfig,
    private var surface: Color,
    private var playing: Boolean,
    private var colorStage: () -> Float,
    private var alpha: () -> Float,
) : Modifier.Node(), DrawModifierNode {
    private var animJob: Job? = null
    private var animTime = 0f
    private var startOffset = 0f

    override fun onAttach() { if (playing) startAnim() }
    override fun onDetach() { animJob?.cancel(); animJob = null }

    fun update(
        painter: BgEffectPainter,
        preset: BgEffectPaletteConfig,
        surface: Color,
        playing: Boolean,
        colorStage: () -> Float,
        alpha: () -> Float,
    ) {
        this.painter = painter; this.preset = preset; this.surface = surface
        this.colorStage = colorStage; this.alpha = alpha
        if (this.playing != playing) {
            this.playing = playing
            if (playing) startAnim() else { animJob?.cancel(); animJob = null }
        }
        invalidateDraw()
    }

    private fun startAnim() {
        animJob?.cancel()
        startOffset = animTime
        animJob = coroutineScope.launch {
            val minDelta = 1_000_000_000L / 60L
            val origin = withFrameNanos { it }
            var last = origin
            while (isActive) {
                val now = withFrameNanos { it }
                if (now - last < minDelta) continue
                last = now
                animTime = startOffset + (now - origin) / 1_000_000_000f
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawRect(surface)
        val a = alpha()
        if (a > 0f) {
            painter.updateResolution(size.width, size.height)
            painter.updateBoundIfNeeded(size.height * 0.5f, size.height, size.width)
            painter.updatePresetIfNeeded(preset)
            painter.updateColors(preset, colorStage())
            painter.updateAnimTime(animTime)
            painter.updatePointsAnim(animTime, preset)
            drawRect(painter.brush, alpha = a)
        }
        drawContent()
    }
}

private const val OS3_BG_FRAG = """
    uniform vec2 uResolution;
    uniform float uAnimTime;
    uniform vec4 uBound;
    uniform float uTranslateY;
    uniform vec3 uPoints[4];
    uniform vec2 uPointsAnim[4];
    uniform vec4 uColors[4];
    uniform float uAlphaMulti;
    uniform float uNoiseScale;
    uniform float uPointRadiusMulti;
    uniform float uSaturateOffset;
    uniform float uLightOffset;

    vec3 rgb2hsv(vec3 c) {
        vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
        vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
        vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
        float d = q.x - min(q.w, q.y);
        float e = 1.0e-10;
        return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
    }

    vec3 hsv2rgb(vec3 c) {
        vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
        vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
        return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
    }

    float hash(vec2 p) {
        vec3 p3 = fract(vec3(p.xyx) * 0.13);
        p3 += dot(p3, p3.yzx + 3.333);
        return fract((p3.x + p3.y) * p3.z);
    }

    float perlin(vec2 x) {
        vec2 i = floor(x); vec2 f = fract(x);
        float a = hash(i); float b = hash(i + vec2(1.0, 0.0));
        float c = hash(i + vec2(0.0, 1.0)); float d = hash(i + vec2(1.0, 1.0));
        vec2 u = f * f * (3.0 - 2.0 * f);
        return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
    }

    float gradientNoise(in vec2 uv) {
        return fract(52.9829189 * fract(dot(uv, vec2(0.06711056, 0.00583715))));
    }

    vec4 main(vec2 fragCoord) {
        vec2 vUv = fragCoord / uResolution;
        vUv.y = 1.0 - vUv.y;
        vec2 uv = vUv - vec2(0., uTranslateY);
        uv.xy -= uBound.xy;
        uv.xy /= uBound.zw;

        vec4 color = vec4(0.0);
        float noiseValue = perlin(vUv * uNoiseScale + vec2(-uAnimTime, -uAnimTime));

        for (int i = 0; i < 4; i++) {
            vec4 pointColor = uColors[i];
            pointColor.rgb *= pointColor.a;
            vec2 point = uPointsAnim[i];
            float rad = uPoints[i].z * uPointRadiusMulti;
            float d = distance(uv, point);
            float pct = smoothstep(rad, 0., d);
            color.rgb = mix(color.rgb, pointColor.rgb, pct);
            color.a = mix(color.a, pointColor.a, pct);
        }

        float oppositeNoise = smoothstep(0., 1., noiseValue);
        color.rgb /= color.a;
        vec3 hsv = rgb2hsv(color.rgb);
        hsv.y = mix(hsv.y, 0.0, oppositeNoise * uSaturateOffset);
        color.rgb = hsv2rgb(hsv);
        color.rgb += oppositeNoise * uLightOffset;

        color.a = clamp(color.a, 0., 1.) * uAlphaMulti;
        color += (10.0 / 255.0) * gradientNoise(fragCoord.xy) - (5.0 / 255.0);
        return vec4(color.rgb * color.a, color.a);
    }
"""

private fun lerpFloatArray(a: FloatArray, b: FloatArray, t: Float): FloatArray {
    val n = minOf(a.size, b.size)
    return FloatArray(n) { i -> a[i] + (b[i] - a[i]) * t }
}

private fun lerpBgPreset(
    a: BgEffectPaletteConfig,
    b: BgEffectPaletteConfig,
    t: Float,
): BgEffectPaletteConfig = BgEffectPaletteConfig(
    points = lerpFloatArray(a.points, b.points, t),
    colors1 = lerpFloatArray(a.colors1, b.colors1, t),
    colors2 = lerpFloatArray(a.colors2, b.colors2, t),
    colors3 = lerpFloatArray(a.colors3, b.colors3, t),
    colorInterpPeriod = a.colorInterpPeriod + (b.colorInterpPeriod - a.colorInterpPeriod) * t,
    lightOffset = a.lightOffset + (b.lightOffset - a.lightOffset) * t,
    saturateOffset = a.saturateOffset + (b.saturateOffset - a.saturateOffset) * t,
    pointOffset = a.pointOffset + (b.pointOffset - a.pointOffset) * t,
    fallbackLight = b.fallbackLight,
    fallbackDark = b.fallbackDark,
)
