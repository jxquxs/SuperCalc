package com.supercalc.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.supercalc.app.ui.theme.LocalGlassSpec
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed atmospheric backdrop rendering a subtle, slowly breathing ambient mesh glow
 * behind frosted Liquid Glass surfaces. In default iOS mode, renders pure OLED black or
 * crisp alabaster light with zero unnecessary overdraw.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalUltraColors.current
    val glass = LocalGlassSpec.current
    val motion = LocalMotionConfig.current

    val phase = if (glass.enabled && glass.meshAlpha > 0.01f && motion.ambientAnimationEnabled) {
        val transition = rememberInfiniteTransition(label = "mesh_glow")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "mesh_phase",
        )
        p
    } else {
        0.7f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        if (glass.meshAlpha > 0.01f) {
            val accent = colors.operatorKey
            val secondary = if (colors.isDark) Color(0xFF3A5BFF) else Color(0xFF6BB5FF)
            val tertiary = if (colors.isDark) Color(0xFF8A3FFC) else Color(0xFFD0A9FF)
            val coolBase = if (colors.isDark) Color(0xFF0A4A6E) else Color(0xFF9BE7FF)
            val strength = glass.meshAlpha

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val maxDim = maxOf(w, h)

                val p1 = Offset(
                    x = w * (0.20f + 0.09f * cos(phase)),
                    y = h * (0.14f + 0.06f * sin(phase * 0.9f)),
                )
                val p2 = Offset(
                    x = w * (0.85f + 0.07f * sin(phase * 0.8f)),
                    y = h * (0.30f + 0.08f * cos(phase * 1.1f)),
                )
                val p3 = Offset(
                    x = w * (0.24f + 0.10f * sin(phase * 0.7f)),
                    y = h * (0.82f + 0.06f * cos(phase)),
                )
                val p4 = Offset(
                    x = w * (0.82f + 0.08f * cos(phase * 1.2f)),
                    y = h * (0.76f + 0.07f * sin(phase * 0.6f)),
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = strength * 0.68f), Color.Transparent),
                        center = p1,
                        radius = maxDim * 0.56f,
                    ),
                    radius = maxDim * 0.56f,
                    center = p1,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondary.copy(alpha = strength * 0.55f), Color.Transparent),
                        center = p2,
                        radius = maxDim * 0.52f,
                    ),
                    radius = maxDim * 0.52f,
                    center = p2,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tertiary.copy(alpha = strength * 0.42f), Color.Transparent),
                        center = p3,
                        radius = maxDim * 0.50f,
                    ),
                    radius = maxDim * 0.50f,
                    center = p3,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(coolBase.copy(alpha = strength * 0.44f), Color.Transparent),
                        center = p4,
                        radius = maxDim * 0.46f,
                    ),
                    radius = maxDim * 0.46f,
                    center = p4,
                )
            }
        }
        content()
    }
}
