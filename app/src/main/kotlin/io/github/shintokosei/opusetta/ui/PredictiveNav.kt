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

// Adapted from AwaCast & InstallerX-Revived predictive back transitions built on miuix-nav.
package io.github.shintokosei.opusetta.ui

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.zIndex
import io.github.shintokosei.opusetta.model.PredictiveBackStyle
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.runtime.NavProgrammaticEasing
import top.yukonga.miuix.kmp.nav.transition.NavGesture
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavRole
import top.yukonga.miuix.kmp.nav.transition.NavSettle
import top.yukonga.miuix.kmp.nav.transition.NavSettlePhase
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavSwipeEdge
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.nav.transition.navDirectionalTransition
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

sealed interface AppRoute : NavKey {
    data object Home : AppRoute
    data class AppConfig(val packageName: String) : AppRoute
    data object Guard : AppRoute
    data object Hooks : AppRoute
    data object Identity : AppRoute
    data object Theme : AppRoute
    data object About : AppRoute
    data object Licenses : AppRoute
}

@Composable
fun rememberDeviceCornerRadius(defaultRadius: Dp = 32.dp): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    return remember(view, density, defaultRadius) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val insets = view.rootWindowInsets
            val px = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius
                ?: insets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius
                ?: 0
            if (px > 0) with(density) { px.toDp() } else defaultRadius
        } else {
            defaultRadius
        }
    }
}

fun appNavTransition(style: PredictiveBackStyle): NavTransition = when (style) {
    PredictiveBackStyle.NONE -> NoPredictiveBackTransition
    PredictiveBackStyle.AOSP -> AospNavTransition
    PredictiveBackStyle.MIUIX -> NavTransitions.MiuixDefault
    PredictiveBackStyle.SCALE -> ScaleNavTransition
    PredictiveBackStyle.CLASSIC -> ClassicNavTransition
}

private val FastOutExtraSlowIn: Easing = run {
    val knotX = 0.166666f
    val knotY = 0.4f
    val first = CubicBezierEasing(0.05f / knotX, 0f, 0.133333f / knotX, 0.06f / knotY)
    val second = CubicBezierEasing(
        (0.208333f - knotX) / (1f - knotX),
        (0.82f - knotY) / (1f - knotY),
        (0.25f - knotX) / (1f - knotX),
        (1f - knotY) / (1f - knotY),
    )
    Easing { fraction ->
        if (fraction < knotX) knotY * first.transform(fraction / knotX)
        else knotY + (1f - knotY) * second.transform((fraction - knotX) / (1f - knotX))
    }
}

private val BackGestureEasing: Easing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private fun topProgress(depth: Float): Float = (1f + depth).coerceIn(0f, 1f)
private fun coverProgress(depth: Float): Float = depth.coerceIn(0f, 1f)
private fun snapScale(scale: Float, extent: Float): Float =
    if (extent > 0f) (scale * extent).roundToInt() / extent else scale

private fun snapTx(translation: Float, scale: Float, extent: Float, pivotFraction: Float = 0.5f): Float {
    if (extent <= 0f) return translation
    val scaledEdgeOffset = extent * pivotFraction * (1f - scale)
    return (translation + scaledEdgeOffset).roundToInt() - scaledEdgeOffset
}

private fun shapedTopProgress(progress: Float, gesture: NavGesture?): Float =
    if (gesture == null) progress else 1f - BackGestureEasing.transform((1f - progress).coerceIn(0f, 1f))

private const val BOUNCE_STIFFNESS = 200f
private const val BOUNCE_DAMPING = 0.75f
private const val BOUNCE_MAX_KICK = 1000f
private const val BOUNCE_MIN_KICK = 120f
private const val CROSS_ACTIVITY_MIN_SCALE = 0.9f
private val CrossActivityDrift = 96.dp
private val CrossActivityEdgeMargin = 8.dp

private val ClassicActivityMotion = NavMotion(
    programmatic = NavSettleSpec.Tween(durationMillis = 450, easing = FastOutExtraSlowIn),
)

private val ClassicActivityOpen: NavTransition = navGraphicsTransition(
    motion = ClassicActivityMotion,
    scrim = { 0f },
) { scope ->
    val depth = scope.relativeDepth
    val driftPx = with(scope.density) { CrossActivityDrift.toPx() }
    if (depth <= 0f) {
        val progress = topProgress(depth)
        translationX = (1f - progress) * driftPx
        alpha = if (scope.role == NavRole.Incoming) {
            val settle = scope.settle
            if (settle != null) ((settle.elapsedMillis - 50f) / 83f).coerceIn(0f, 1f)
            else ((progress - 0.12f) / 0.71f).coerceIn(0f, 1f)
        } else 1f
    } else {
        translationX = -coverProgress(depth) * driftPx
    }
}

private val ClassicActivityClose: NavTransition = navGraphicsTransition(
    motion = ClassicActivityMotion,
    scrim = { 0f },
) { scope ->
    val depth = scope.relativeDepth
    val driftPx = with(scope.density) { CrossActivityDrift.toPx() }
    if (depth <= 0f) {
        val progress = topProgress(depth)
        translationX = (1f - progress) * driftPx
        alpha = if (scope.role == NavRole.Outgoing) {
            val settle = scope.settle
            if (settle != null) (1f - (settle.elapsedMillis - 35f) / 83f).coerceIn(0f, 1f)
            else ((progress - 0.21f) / 0.74f).coerceIn(0f, 1f)
        } else 1f
    } else {
        translationX = -coverProgress(depth) * driftPx
    }
}

private val CrossActivityPredictive: NavTransition = navGraphicsTransition(
    opaqueDepth = 1f,
    motion = NavMotion(
        commit = NavSettleSpec.Tween(durationMillis = 450, easing = FastOutExtraSlowIn),
        cancel = NavSettleSpec.Spring(stiffness = 1500f),
    ),
    scrim = { scope ->
        val settle = scope.settle
        val gesture = scope.gesture
        when {
            settle?.phase == NavSettlePhase.Commit -> (1f - settle.elapsedMillis / 450f).coerceIn(0f, 1f)
            gesture != null -> (scope.relativeDepth.coerceIn(0f, 1f) / (1f - gesture.progress).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            else -> scope.relativeDepth.coerceIn(0f, 1f)
        }
    },
) { scope ->
    val depth = scope.relativeDepth
    val gesture = scope.gesture
    val settle = scope.settle
    val committing = settle?.phase == NavSettlePhase.Commit
    val widthPx = scope.layoutSize.width.toFloat()
    val heightPx = scope.layoutSize.height.toFloat()
    val driftPx = with(scope.density) { CrossActivityDrift.toPx() }
    val bounce = bounceScale(settle, gesture)
    val hugMax = (widthPx * (1f - CROSS_ACTIVITY_MIN_SCALE) / 2f - with(scope.density) { CrossActivityEdgeMargin.toPx() }).coerceAtLeast(0f)
    val hugs = gesture?.swipeEdge != NavSwipeEdge.Right
    if (depth <= 0f) {
        val progress = topProgress(depth)
        if (scope.role == NavRole.Outgoing && committing && gesture != null) {
            val releaseProgress = (1f - gesture.progress).coerceAtLeast(0.01f)
            val post = (1f - progress / releaseProgress).coerceIn(0f, 1f)
            val releaseEased = shapedTopProgress(releaseProgress, gesture)
            val committedScale = CROSS_ACTIVITY_MIN_SCALE + (1f - CROSS_ACTIVITY_MIN_SCALE) * releaseEased
            scaleX = snapScale((committedScale + (1f - committedScale) * post) * bounce, widthPx)
            scaleY = scaleX
            val tx = (if (hugs) (1f - releaseEased) * hugMax else 0f) + post * driftPx
            alpha = (1f - 5f * (settle.elapsedMillis / 450f)).coerceAtLeast(0f)
            translationX = snapTx(tx, scaleX, widthPx)
            translationY = snapTx(crossActivityYShift(gesture, heightPx, scaleX, scope.density), scaleY, heightPx)
        } else {
            val eased = shapedTopProgress(progress, gesture)
            scaleX = snapScale((CROSS_ACTIVITY_MIN_SCALE + (1f - CROSS_ACTIVITY_MIN_SCALE) * eased) * bounce, widthPx)
            scaleY = scaleX
            translationX = snapTx(if (hugs) (1f - eased) * hugMax else 0f, scaleX, widthPx)
            alpha = when {
                scope.role == NavRole.Outgoing && gesture != null -> {
                    val releaseProgress = (1f - gesture.progress).coerceAtLeast(0.01f)
                    (1f - (1f - progress / releaseProgress).coerceIn(0f, 1f) * 3.5f).coerceAtLeast(0f)
                }
                gesture != null -> 1f
                else -> (progress / 0.2f).coerceIn(0f, 1f)
            }
            translationY = snapTx(crossActivityYShift(gesture, heightPx, scaleX, scope.density), scaleX, heightPx)
        }
    } else {
        val cover = coverProgress(depth)
        val post = if (gesture != null) {
            val rp = gesture.progress
            if (rp >= 1f) 1f else (((1f - cover) - rp) / (1f - rp)).coerceIn(0f, 1f)
        } else 1f - cover
        val rawTx = -(1f - post) * driftPx
        if (gesture != null) {
            val travel = if (committing) gesture.progress else (1f - cover)
            val eased = BackGestureEasing.transform(travel.coerceIn(0f, 1f))
            val liveScale = CROSS_ACTIVITY_MIN_SCALE + (1f - CROSS_ACTIVITY_MIN_SCALE) * (1f - eased)
            scaleX = snapScale((liveScale + (1f - liveScale) * post) * bounce, widthPx)
            scaleY = scaleX
        }
        translationX = snapTx(rawTx, scaleX, widthPx)
        translationY = snapTx(crossActivityYShift(gesture, heightPx, scaleX, scope.density), scaleX, heightPx)
    }
}

private val AospNavTransition: NavTransition = navDirectionalTransition(
    push = ClassicActivityOpen,
    pop = ClassicActivityClose,
    predictivePop = CrossActivityPredictive,
)

private fun bounceScale(settle: NavSettle?, gesture: NavGesture?): Float {
    if (settle == null || settle.phase != NavSettlePhase.Commit || gesture == null) return 1f
    val factor = if (gesture.swipeEdge != NavSwipeEdge.None) 2f else 1f
    val floorKick = if (gesture.progress < 0.1f) BOUNCE_MIN_KICK else 0f
    val kick = (abs(settle.releaseVelocity) * 100f * (1f - CROSS_ACTIVITY_MIN_SCALE) * factor).coerceIn(floorKick, BOUNCE_MAX_KICK)
    if (kick <= 0f) return 1f
    val omega = sqrt(BOUNCE_STIFFNESS)
    val omegaD = omega * sqrt(1f - BOUNCE_DAMPING * BOUNCE_DAMPING)
    val t = settle.elapsedMillis / 1000f
    val overlay = -(kick / omegaD) * exp(-BOUNCE_DAMPING * omega * t) * sin(omegaD * t)
    return ((100f + overlay) / 100f).coerceAtMost(1f)
}

private fun crossActivityYShift(gesture: NavGesture?, height: Float, scale: Float, density: Density): Float {
    if (gesture == null || height <= 0f) return 0f
    val rawDelta = gesture.touchY - gesture.initialTouchY
    val half = height / 2f
    val ratio = min(half, abs(rawDelta)) / half
    val damped = 1f - (1f - ratio) * (1f - ratio)
    val marginPx = with(density) { CrossActivityEdgeMargin.toPx() }
    val maxShift = ((height - height * scale) / 2f - marginPx).coerceAtLeast(0f)
    return maxShift * damped * (if (rawDelta < 0f) -1f else 1f)
}

private val ScalePopTransition: NavTransition = navGraphicsTransition(
    opaqueDepth = 1f,
    motion = NavMotion(
        commit = NavSettleSpec.Tween(durationMillis = 200, easing = FastOutSlowInEasing),
        cancel = NavSettleSpec.Spring(stiffness = 1500f),
        programmatic = NavSettleSpec.Tween(durationMillis = 200, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
    ),
    scrim = { scope ->
        when {
            scope.settle?.phase == NavSettlePhase.Commit -> (1f - (scope.settle?.elapsedMillis ?: 0f) / 200f).coerceIn(0f, 1f)
            scope.gesture != null -> 1f
            else -> coverProgress(scope.relativeDepth)
        }
    },
) { scope ->
    val depth = scope.relativeDepth
    val widthPx = scope.layoutSize.width.toFloat()
    val heightPx = scope.layoutSize.height.toFloat()
    val gesture = scope.gesture
    val sign = if (gesture?.swipeEdge == NavSwipeEdge.Left) 1f else -1f
    val committing = scope.settle?.phase == NavSettlePhase.Commit
    val outgoingCommit = scope.role == NavRole.Outgoing && committing && gesture != null
    if (depth <= 0f) {
        val progress = topProgress(depth)
        val pageScale = if (outgoingCommit) {
            val rp = (1f - gesture.progress).coerceAtLeast(0.01f)
            val post = (1f - progress / rp).coerceIn(0f, 1f)
            val cs = 0.85f + 0.15f * shapedTopProgress(rp, gesture)
            cs + (0.85f - cs) * post
        } else 0.85f + 0.15f * shapedTopProgress(progress, gesture)
        val pivotX = if (gesture?.swipeEdge == NavSwipeEdge.Left) 0.8f else 0.2f
        val pivotY = if (gesture != null && heightPx > 0f) (gesture.touchY / heightPx).coerceIn(0.1f, 0.9f) else 0.5f
        scaleX = snapScale(pageScale, widthPx); scaleY = scaleX
        transformOrigin = TransformOrigin(pivotX, pivotY)
        val rawTx = if (gesture != null && scope.settle == null) 0f
        else if (outgoingCommit) sign * (1f - progress / (1f - gesture.progress).coerceAtLeast(0.01f)).coerceIn(0f, 1f) * widthPx
        else sign * (1f - progress) * widthPx
        translationX = snapTx(rawTx, scaleX, widthPx, pivotX)
        translationY = snapTx(0f, scaleY, heightPx, pivotY)
    }
}

private val ScaleNavTransition: NavTransition = navDirectionalTransition(
    push = NavTransitions.MiuixDefault,
    pop = ScalePopTransition,
    predictivePop = ScalePopTransition,
)

private val ClassicScalePop: NavTransition = object : NavTransition {
    override val opaqueDepth: Float = 1f
    override val motion: NavMotion = NavMotion(
        commit = NavSettleSpec.Tween(durationMillis = 200, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
        cancel = NavSettleSpec.Spring(stiffness = 1500f),
        programmatic = NavSettleSpec.Tween(durationMillis = 200, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
    )
    override fun scrimFraction(scope: NavTransitionScope): Float = coverProgress(scope.relativeDepth)
    override fun Modifier.transformEntry(scope: NavTransitionScope): Modifier {
        val z = if (scope.relativeDepth > 0f) 1f else 0f
        return graphicsLayer {
            val depth = scope.relativeDepth
            val widthPx = scope.layoutSize.width.toFloat()
            val heightPx = scope.layoutSize.height.toFloat()
            if (depth <= 0f) {
                val p = topProgress(depth)
                scaleX = snapScale(0.9f + 0.1f * p, widthPx); scaleY = scaleX
                translationX = snapTx(0f, scaleX, widthPx); translationY = snapTx(0f, scaleY, heightPx)
                alpha = p
            } else {
                translationX = snapTx(-coverProgress(depth) * widthPx, 1f, widthPx)
            }
        }.zIndex(z)
    }
}

private val ClassicNavTransition: NavTransition = navDirectionalTransition(
    push = NavTransitions.MiuixDefault,
    pop = ClassicScalePop,
    predictivePop = ClassicScalePop,
)

private val NoPredictivePop: NavTransition = navGraphicsTransition(
    opaqueDepth = 1f,
    motion = NavMotion(
        commit = NavSettleSpec.Tween(durationMillis = 450, easing = NavProgrammaticEasing),
        cancel = NavSettleSpec.Tween(durationMillis = 450, easing = NavProgrammaticEasing),
    ),
    scrim = { scope -> 1f - noPredictiveProgress(scope) },
) { scope ->
    val p = noPredictiveProgress(scope)
    val w = scope.layoutSize.width.toFloat()
    val dir = if (scope.layoutDirection == LayoutDirection.Rtl) -1f else 1f
    val lower = scope.role == NavRole.Covered || (scope.role == NavRole.Top && scope.settle?.phase == NavSettlePhase.Commit)
    if (lower) {
        translationX = -dir * (1f - p) * w * 0.25f
        alpha = 0.9f + 0.1f * p
    } else {
        translationX = (dir * p * w).fastRoundToInt().toFloat()
    }
}

private val NoPredictiveBackTransition: NavTransition = navDirectionalTransition(
    push = NavTransitions.MiuixDefault,
    pop = NavTransitions.MiuixDefault,
    predictivePop = NoPredictivePop,
)

private fun noPredictiveProgress(scope: NavTransitionScope): Float {
    val gesture = scope.gesture ?: return 0f
    val topDepth = when {
        scope.role == NavRole.Covered -> scope.relativeDepth - 1f
        scope.role == NavRole.Top && scope.settle?.phase == NavSettlePhase.Commit -> scope.relativeDepth - 1f
        else -> scope.relativeDepth
    }
    val total = -topDepth
    val settle = scope.settle
    return when (settle?.phase) {
        null -> (total - gesture.progress).coerceIn(0f, 1f)
        NavSettlePhase.Commit -> {
            val sp = NavProgrammaticEasing.transform((settle.elapsedMillis / 450f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
            val rem = 1f - sp
            if (rem <= 0.001f) 1f else {
                val anchor = ((total - sp) / rem - gesture.progress).coerceIn(0f, 1f)
                anchor + (1f - anchor) * sp
            }
        }
        NavSettlePhase.Cancel -> {
            val sp = NavProgrammaticEasing.transform((settle.elapsedMillis / 450f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
            val rem = 1f - sp
            if (rem <= 0.001f) 0f else ((total / rem - gesture.progress).coerceIn(0f, 1f)) * rem
        }
        NavSettlePhase.Programmatic -> (total - gesture.progress).coerceIn(0f, 1f)
    }
}
