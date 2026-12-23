package com.supercalc.app.ui.theme

import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * Shared iOS-inspired spring physics, easing curves, and adaptive blur helpers.
 * Automatically degrades gracefully on API < 31 and when reduced motion is active.
 */
object UltraMotion {
    val StandardEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EmphasizedEasing = CubicBezierEasing(0.20f, 0f, 0f, 1f)

    val KeyPressSpring = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = Spring.StiffnessHigh,
    )

    val PillSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 460f,
    )

    val ToggleSpring = spring<Float>(
        dampingRatio = 0.74f,
        stiffness = 520f,
    )

    val SheetSpring = spring<Float>(
        dampingRatio = 0.84f,
        stiffness = 380f,
    )

    val IntOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.86f,
        stiffness = 420f,
    )

    fun screenFadeTween(enabled: Boolean) = tween<Float>(
        durationMillis = if (enabled) 240 else 0,
        easing = StandardEasing,
    )

    fun drawerDuration(enabled: Boolean): Int = if (enabled) 280 else 0
}

/**
 * Applies hardware-accelerated RenderEffect blur only on Android 12+ (API 31+)
 * when explicitly enabled, keeping older devices crisp and fast.
 */
fun Modifier.adaptiveBlur(radius: Dp, enabled: Boolean): Modifier =
    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.dp) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        this
    }
