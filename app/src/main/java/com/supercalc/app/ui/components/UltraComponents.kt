package com.supercalc.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supercalc.app.core.feedback.LocalUiFeedback
import com.supercalc.app.core.model.AnimationIntensity
import com.supercalc.app.core.model.ButtonShapeStyle
import com.supercalc.app.ui.theme.LocalGlassSpec
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.UltraMotion

enum class GlassTier { TIER_1, TIER_2, TIER_3 }

fun buttonShapeFor(style: ButtonShapeStyle): Shape = when (style) {
    ButtonShapeStyle.CIRCLE -> CircleShape
    ButtonShapeStyle.SQUIRCLE -> RoundedCornerShape(24.dp)
    ButtonShapeStyle.ROUNDED -> RoundedCornerShape(16.dp)
}

/**
 * Multi-tier optical surface modifier supporting both default crisp iOS elevation
 * and translucent Liquid Glass mode (layered transparency, directional specular rim,
 * subtle inner reflection gradient, and soft elevation shadow).
 */
@Composable
fun Modifier.ultraSurface(
    shape: Shape,
    tier: GlassTier = GlassTier.TIER_1,
    tintOverride: Color? = null,
    borderOverride: Color? = null,
    shadowElevation: Dp = if (tier == GlassTier.TIER_2) 12.dp else 0.dp,
): Modifier {
    val colors = LocalUltraColors.current
    val glass = LocalGlassSpec.current

    val alpha = when (tier) {
        GlassTier.TIER_1 -> glass.tier1Alpha
        GlassTier.TIER_2 -> glass.tier2Alpha
        GlassTier.TIER_3 -> glass.tier3Alpha
    }
    val baseFill = tintOverride ?: when (tier) {
        GlassTier.TIER_1 -> colors.surfaceElevated
        GlassTier.TIER_2 -> if (colors.isDark) Color(0xFF1A1A20) else Color(0xFFFFFFFF)
        GlassTier.TIER_3 -> colors.surfaceHighlight
    }

    val effectiveShadow = when {
        shadowElevation > 0.dp -> shadowElevation
        !colors.isDark && tier == GlassTier.TIER_1 -> 2.dp
        glass.enabled && tier == GlassTier.TIER_2 -> 14.dp
        else -> 0.dp
    }

    val fillBrush = if (glass.enabled) {
        Brush.verticalGradient(
            colors = listOf(
                baseFill.copy(alpha = (alpha + 0.08f).coerceAtMost(0.96f)),
                baseFill.copy(alpha = alpha),
                baseFill.copy(alpha = (alpha - 0.04f).coerceAtLeast(0.28f)),
            ),
        )
    } else {
        Brush.verticalGradient(colors = listOf(baseFill, baseFill))
    }

    val borderBrush = if (borderOverride != null) {
        Brush.verticalGradient(listOf(borderOverride, borderOverride.copy(alpha = borderOverride.alpha * 0.6f)))
    } else {
        Brush.verticalGradient(
            colors = listOf(glass.specularTop, glass.specularBottom),
        )
    }

    val borderWidth = when {
        borderOverride != null -> 1.dp
        glass.enabled -> 0.85.dp
        else -> 0.dp
    }

    return this
        .then(
            if (effectiveShadow > 0.dp && (glass.enabled || tier == GlassTier.TIER_2)) {
                Modifier.shadow(
                    elevation = effectiveShadow,
                    shape = shape,
                    ambientColor = if (colors.isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.10f),
                    spotColor = if (colors.isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.12f),
                )
            } else Modifier
        )
        .clip(shape)
        .background(fillBrush)
        .then(
            if (glass.enabled) {
                Modifier.drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to glass.innerHighlight,
                            0.32f to Color.Transparent,
                        ),
                    )
                }
            } else Modifier
        )
        .then(
            if (borderWidth > 0.dp) {
                Modifier.border(width = borderWidth, brush = borderBrush, shape = shape)
            } else Modifier
        )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorKey(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color,
    shapeStyle: ButtonShapeStyle = ButtonShapeStyle.CIRCLE,
    animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    fontSize: TextUnit = 30.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    isActive: Boolean = false,
    leftAlignedNumeral: Boolean = false,
    testTag: String? = null,
    contentDescription: String = label,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = LocalUltraColors.current
    val glass = LocalGlassSpec.current
    val motion = LocalMotionConfig.current

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val animEnabled = animationIntensity != AnimationIntensity.OFF && motion.effectiveEnabled
    val targetScale = when {
        !animEnabled -> 1f
        pressed -> if (animationIntensity == AnimationIntensity.REDUCED || !motion.effectiveFull) 0.96f else 0.92f
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = UltraMotion.KeyPressSpring,
        label = "key_scale",
    )

    val targetBg = if (isActive) contentColor else containerColor
    val targetFg = if (isActive) containerColor else contentColor
    val bgColor by animateColorAsState(targetBg, tween(if (animEnabled) 150 else 0), label = "key_bg")
    val fgColor by animateColorAsState(targetFg, tween(if (animEnabled) 150 else 0), label = "key_fg")
    val shape = buttonShapeFor(shapeStyle)

    val isOperator = containerColor == colors.operatorKey
    val glassFillAlpha = when {
        !glass.enabled -> 1f
        isActive -> 0.96f
        isOperator -> 0.88f
        else -> glass.tier3Alpha
    }
    val keyBg = if (pressed) {
        bgColor.copy(alpha = (glassFillAlpha * 0.82f).coerceIn(0.45f, 0.92f))
    } else {
        bgColor.copy(alpha = glassFillAlpha)
    }

    val specularAlpha = when {
        glass.enabled -> glass.keySpecularAlpha
        isOperator && colors.isDark -> 0.16f
        colors.isDark -> 0.08f
        else -> 0.0f
    }

    Box(
        contentAlignment = if (leftAlignedNumeral) Alignment.CenterStart else Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (!colors.isDark && !glass.enabled && containerColor == colors.digitKey) {
                    Modifier.shadow(
                        elevation = 2.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.10f),
                    )
                } else if (glass.enabled && isOperator) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = colors.operatorKey.copy(alpha = 0.35f),
                        spotColor = colors.operatorKey.copy(alpha = 0.45f),
                    )
                } else Modifier
            )
            .clip(shape)
            .background(keyBg)
            .drawBehind {
                if (specularAlpha > 0.01f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.White.copy(alpha = specularAlpha),
                            0.48f to Color.Transparent,
                        ),
                    )
                }
                if (pressed && animEnabled) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = if (colors.isDark) 0.24f else 0.38f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = size.maxDimension * 0.65f,
                        ),
                    )
                }
            }
            .then(
                if (glass.enabled) {
                    Modifier.border(
                        width = 0.85.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isOperator) 0.45f else glass.specularTop.alpha),
                                Color.White.copy(alpha = if (colors.isDark) 0.06f else 0.18f),
                            ),
                        ),
                        shape = shape,
                    )
                } else Modifier
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = fgColor.copy(alpha = 0.18f)),
                onClickLabel = contentDescription,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Text(
            text = label,
            color = fgColor,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1,
            modifier = if (leftAlignedNumeral) Modifier.padding(start = 30.dp) else Modifier,
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: Dp = 20.dp,
    borderColor: Color? = null,
    tier: GlassTier = GlassTier.TIER_1,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .ultraSurface(
                shape = shape,
                tier = tier,
                borderOverride = borderColor,
                shadowElevation = 0.dp,
            ),
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = LocalUltraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    icon: ImageVector? = null,
) {
    val glass = LocalGlassSpec.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = if (glass.enabled) 0.22f else 0.14f))
            .border(
                width = 0.75.dp,
                color = color.copy(alpha = if (glass.enabled) 0.42f else 0.22f),
                shape = RoundedCornerShape(50),
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

/**
 * iOS-style sliding segmented control with continuous animated thumb pill.
 */
@Composable
fun PillSegmentRow(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val glass = LocalGlassSpec.current
    val motion = LocalMotionConfig.current
    val feedback = LocalUiFeedback.current
    val count = items.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    val trackShape = RoundedCornerShape(16.dp)
    val thumbShape = RoundedCornerShape(12.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .ultraSurface(
                shape = trackShape,
                tier = GlassTier.TIER_1,
                tintOverride = if (colors.isDark) colors.surfaceElevated else Color(0xFFE8E8EF),
            )
            .padding(4.dp),
    ) {
        val segWidth = maxWidth / count
        val thumbOffset by animateDpAsState(
            targetValue = segWidth * safeIndex,
            animationSpec = if (motion.effectiveEnabled) {
                androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 460f)
            } else tween(0),
            label = "seg_thumb",
        )

        // Sliding elevated thumb
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = if (colors.isDark) 4.dp else 2.dp,
                    shape = thumbShape,
                    ambientColor = Color.Black.copy(alpha = 0.16f),
                    spotColor = Color.Black.copy(alpha = 0.18f),
                )
                .clip(thumbShape)
                .background(
                    when {
                        glass.enabled && colors.isDark -> colors.operatorKey.copy(alpha = 0.88f)
                        glass.enabled -> Color.White.copy(alpha = 0.90f)
                        colors.isDark -> colors.surfaceHighlight
                        else -> Color.White
                    },
                )
                .then(
                    if (glass.enabled) {
                        Modifier.border(
                            0.75.dp,
                            Color.White.copy(alpha = if (colors.isDark) 0.35f else 0.90f),
                            thumbShape,
                        )
                    } else Modifier,
                ),
        )

        // Segment buttons
        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            items.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = when {
                        selected && glass.enabled && colors.isDark -> colors.operatorKeyContent
                        selected -> colors.textPrimary
                        else -> colors.textSecondary
                    },
                    animationSpec = tween(if (motion.effectiveEnabled) 180 else 0),
                    label = "seg_txt_$idx",
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(thumbShape)
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = {
                                feedback.tap()
                                onSelect(idx)
                            },
                        )
                        .padding(horizontal = 4.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = textColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = LocalUltraColors.current
    val glass = LocalGlassSpec.current
    val motion = LocalMotionConfig.current
    val feedback = LocalUiFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && motion.effectiveEnabled) 0.96f else 1f,
        animationSpec = UltraMotion.KeyPressSpring,
        label = "btn_scale",
    )

    val shape = RoundedCornerShape(16.dp)
    Button(
        onClick = {
            feedback.tap()
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (glass.enabled && enabled) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = colors.operatorKey.copy(alpha = 0.30f),
                        spotColor = colors.operatorKey.copy(alpha = 0.42f),
                    )
                } else Modifier,
            ),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (glass.enabled) colors.operatorKey.copy(alpha = 0.92f) else colors.operatorKey,
            contentColor = colors.operatorKeyContent,
            disabledContainerColor = colors.surfaceHighlight,
            disabledContentColor = colors.textTertiary,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    val colors = LocalUltraColors.current
    val glass = LocalGlassSpec.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                when {
                    highlight -> colors.operatorKey.copy(alpha = if (glass.enabled) 0.20f else 0.12f)
                    glass.enabled -> colors.surfaceHighlight.copy(alpha = glass.tier3Alpha * 0.78f)
                    else -> colors.surfaceHighlight.copy(alpha = if (colors.isDark) 0.72f else 0.90f)
                },
            )
            .then(
                if (glass.enabled) {
                    Modifier.border(
                        width = 0.75.dp,
                        color = if (highlight) colors.operatorKey.copy(alpha = 0.45f) else glass.specularTop.copy(alpha = glass.specularTop.alpha * 0.55f),
                        shape = shape,
                    )
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) colors.operatorKey.copy(alpha = 0.92f) else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            value,
            style = if (highlight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            color = if (highlight) colors.operatorKey else colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
