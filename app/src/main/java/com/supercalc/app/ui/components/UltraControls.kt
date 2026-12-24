package com.supercalc.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.supercalc.app.core.feedback.LocalUiFeedback
import com.supercalc.app.ui.theme.LocalGlassSpec
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.UltraMotion

/**
 * Custom iOS-inspired spring toggle switch with full 48dp touch target.
 */
@Composable
fun UltraSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalUltraColors.current
    val motion = LocalMotionConfig.current
    val feedback = LocalUiFeedback.current

    val trackColor by animateColorAsState(
        targetValue = when {
            checked -> colors.positive
            colors.isDark -> Color(0xFF39393D)
            else -> Color(0xFFE0E0E6)
        },
        animationSpec = tween(if (motion.effectiveEnabled) 200 else 0),
        label = "sw_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = if (motion.effectiveEnabled) {
            androidx.compose.animation.core.spring(dampingRatio = 0.74f, stiffness = 520f)
        } else tween(0),
        label = "sw_thumb",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    feedback.tap()
                    onCheckedChange(!checked)
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(if (enabled) trackColor else trackColor.copy(alpha = 0.5f)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(26.dp)
                    .shadow(3.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f))
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

/**
 * Custom iOS-inspired tactile slider with elevated thumb and accent track fill.
 */
@Composable
fun UltraSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val motion = LocalMotionConfig.current
    var dragging by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging && motion.effectiveEnabled) 1.18f else 1f,
        animationSpec = UltraMotion.KeyPressSpring,
        label = "sl_scale",
    )

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    BoxWithConstraints(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + frac * span)
                    },
                )
            },
    ) {
        val trackW = maxWidth
        val thumbSize = 24.dp
        val maxOffset = (trackW - thumbSize).coerceAtLeast(0.dp)

        // Background track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(if (colors.isDark) Color(0xFF3A3A40) else Color(0xFFD6D6DE)),
        )
        // Active accent fill
        Box(
            modifier = Modifier
                .width((trackW * fraction).coerceAtLeast(5.dp))
                .height(5.dp)
                .clip(CircleShape)
                .background(colors.operatorKey),
        )
        // Elevated thumb
        Box(
            modifier = Modifier
                .offset(x = maxOffset * fraction)
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.28f))
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/**
 * Refined iOS pill chip replacing generic Material FilterChip.
 */
@Composable
fun UltraChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    fontFamily: FontFamily? = null,
) {
    val colors = LocalUltraColors.current
    val glass = LocalGlassSpec.current
    val motion = LocalMotionConfig.current
    val feedback = LocalUiFeedback.current

    val bg by animateColorAsState(
        targetValue = when {
            selected -> colors.operatorKey.copy(alpha = if (glass.enabled) 0.90f else 1f)
            glass.enabled -> colors.surfaceElevated.copy(alpha = glass.tier1Alpha)
            else -> colors.surfaceElevated
        },
        animationSpec = tween(if (motion.effectiveEnabled) 180 else 0),
        label = "chip_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.operatorKeyContent else colors.textPrimary,
        animationSpec = tween(if (motion.effectiveEnabled) 180 else 0),
        label = "chip_fg",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .then(
                if (glass.enabled || selected) {
                    Modifier.border(
                        width = 0.75.dp,
                        color = if (selected) {
                            Color.White.copy(alpha = if (glass.enabled) 0.34f else 0.14f)
                        } else {
                            glass.specularTop
                        },
                        shape = RoundedCornerShape(50),
                    )
                } else Modifier
            )
            .clickable(onClick = {
                feedback.tap()
                onClick()
            })
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = fontFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

/**
 * Refined iOS-styled rounded text field with subtle focus ring & glass fill.
 */
@Composable
fun UltraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    suffix: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    fontFamily: FontFamily? = null,
    testTag: String? = null,
) {
    val colors = LocalUltraColors.current
    val glass = LocalGlassSpec.current
    val motion = LocalMotionConfig.current
    var focused by remember { mutableStateOf(false) }

    val borderCol by animateColorAsState(
        targetValue = if (focused) colors.operatorKey.copy(alpha = 0.85f) else glass.specularTop,
        animationSpec = tween(if (motion.effectiveEnabled) 180 else 0),
        label = "tf_border",
    )

    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        glass.enabled && colors.isDark -> Color.Black.copy(alpha = 0.28f)
        glass.enabled -> Color.White.copy(alpha = 0.56f)
        colors.isDark -> colors.surface
        else -> colors.surfaceHighlight
    }

    Column(modifier = modifier) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (focused) colors.operatorKey else colors.textSecondary,
                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
            )
        }
        Row(
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(shape)
                .background(bg)
                .then(
                    if (focused || glass.enabled) {
                        Modifier.border(width = if (focused) 1.25.dp else 0.75.dp, color = borderCol, shape = shape)
                    } else Modifier
                )
                .padding(horizontal = 16.dp, vertical = if (singleLine) 12.dp else 14.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = if (focused) colors.operatorKey else colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && !placeholder.isNullOrBlank()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    visualTransformation = visualTransformation,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.textPrimary,
                        fontFamily = fontFamily ?: MaterialTheme.typography.bodyMedium.fontFamily,
                    ),
                    cursorBrush = SolidColor(colors.operatorKey),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                        .let { if (testTag != null) it.testTag(testTag) else it },
                )
            }
            if (!suffix.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    suffix,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(4.dp))
                trailing()
            }
        }
    }
}

/**
 * Colorful iOS Settings rounded-square icon badge.
 */
@Composable
fun UltraIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(17.dp),
        )
    }
}

/**
 * Authentic iOS Inset Grouped section header + rounded glass/surface container.
 */
@Composable
fun UltraGroupedSection(
    title: String? = null,
    footer: String? = null,
    borderColor: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalUltraColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 18.dp, bottom = 8.dp, top = 6.dp),
            )
        }
        GlassCard(padding = 0.dp, borderColor = borderColor) {
            content()
        }
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp),
            )
        }
    }
}

@Composable
fun UltraRowDivider(insetStart: Boolean = true) {
    val colors = LocalUltraColors.current
    HorizontalDivider(
        color = colors.divider,
        thickness = 0.65.dp,
        modifier = Modifier.padding(start = if (insetStart) 62.dp else 18.dp),
    )
}

@Composable
fun UltraSettingsRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconBg: Color = LocalUltraColors.current.operatorKey,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = LocalUltraColors.current
    val feedback = LocalUiFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = {
                feedback.tap()
                onClick()
            }) else Modifier)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        if (icon != null) {
            UltraIconBadge(icon = icon, tint = iconBg)
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/**
 * Refined iOS / Liquid Glass modal dialog replacing generic Material AlertDialog.
 */
@Composable
fun UltraDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String? = null,
    isDestructive: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalUltraColors.current
    val shape = RoundedCornerShape(26.dp)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .ultraSurface(shape = shape, tier = GlassTier.TIER_2, shadowElevation = 24.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(12.dp))
                content()
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (dismissLabel != null) {
                        Surface(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceHighlight,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(dismissLabel, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            }
                        }
                    }
                    Surface(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDestructive) colors.negative else colors.operatorKey,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                confirmLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDestructive) Color.White else colors.operatorKeyContent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UltraEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 24.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.operatorKey.copy(alpha = 0.12f)),
        ) {
            Icon(icon, contentDescription = null, tint = colors.operatorKey, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(18.dp))
            PrimaryActionButton(text = actionLabel, onClick = onAction)
        }
    }
}
