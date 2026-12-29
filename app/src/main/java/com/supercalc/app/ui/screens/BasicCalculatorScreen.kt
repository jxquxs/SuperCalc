package com.supercalc.app.ui.screens

import androidx.compose.foundation.verticalScroll
import com.supercalc.app.ui.components.MathText
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.core.model.AppPreferences
import com.supercalc.app.core.model.VaultTriggerType
import com.supercalc.app.ui.CalculatorUiState
import com.supercalc.app.ui.components.CalculatorKey
import com.supercalc.app.ui.components.GlassTier
import com.supercalc.app.ui.components.ultraSurface
import com.supercalc.app.ui.theme.DisplayFontFamily
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily
import com.supercalc.app.ui.theme.UltraMotion

@Composable
fun BasicCalculatorScreen(
    state: CalculatorUiState,
    prefs: AppPreferences,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onToggleSign: () -> Unit,
    onEquals: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySub: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryClear: () -> Unit,
    onCopy: (String) -> Unit,
    onPaste: () -> Unit,
    onPinWorkspace: (String, String) -> Unit,
    onToggleFraction: () -> Unit,
    onVaultLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current
    val hasMemory = prefs.memoryRegister != "0" && prefs.memoryRegister.isNotBlank()

    var showExtras by remember { mutableStateOf(false) }

    val shownMain = when {
        state.errorText != null -> state.errorText
        state.showFraction && state.fractionText != null -> state.fractionText
        state.expression.isNotEmpty() && !state.justEvaluated -> state.expression
        else -> state.displayResult
    }
    val mainFontSize = when {
        shownMain.length > 16 -> 34.sp
        shownMain.length > 12 -> 44.sp
        shownMain.length > 9 -> 54.sp
        shownMain.length > 6 -> 64.sp
        else -> 76.sp
    }

    val activeOperator = remember(state.expression, state.justEvaluated) {
        if (state.justEvaluated || state.expression.isEmpty()) null
        else {
            val last = state.expression.trimEnd().lastOrNull()?.toString()
            if (last in listOf("÷", "×", "−", "+")) last else null
        }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (showExtras) 180f else 0f,
        animationSpec = UltraMotion.PillSpring,
        label = "extras_chev",
    )

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val screenSpace = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .padding(bottom = 14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Bottom,
        ) {
            // Spacious Ultra-Clean iOS Display Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.End,
            ) {
                AnimatedVisibility(
                    visible = state.justEvaluated && state.expression.isNotEmpty(),
                    enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                    exit = fadeOut(tween(120)),
                ) {
                    MathText(
                        text = state.expression,
                        fontFamily = MonoFontFamily,
                        fontSize = 19.sp,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    )
                }

                // Crisp Tabular Rolling Result Readout
                AnimatedContent(
                    targetState = shownMain,
                    transitionSpec = {
                        if (!motion.effectiveEnabled) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            (fadeIn(tween(140, easing = UltraMotion.StandardEasing)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(180, easing = UltraMotion.StandardEasing)) +
                                slideInVertically(tween(180, easing = UltraMotion.StandardEasing)) { it / 5 }) togetherWith
                                fadeOut(tween(100))
                        }
                    },
                    label = "calc_display",
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState(), reverseScrolling = true),
                ) { text ->
                    MathText(
                        text = text,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = mainFontSize,
                        lineHeight = mainFontSize * 1.08f,
                        letterSpacing = (-2.0).sp,
                        color = if (state.errorText != null) colors.negative else colors.textPrimary,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calculator_display"),
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Subtle live preview + fraction indicator
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasMemory) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.operatorKey.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text("M", style = MaterialTheme.typography.labelSmall, color = colors.operatorKey, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (state.justEvaluated && state.fractionText != null) {
                            Surface(
                                onClick = onToggleFraction,
                                shape = CircleShape,
                                color = if (state.showFraction) colors.operatorKey.copy(alpha = 0.22f) else colors.surfaceHighlight,
                                modifier = Modifier.heightIn(min = 34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                                    Text(
                                        text = if (state.showFraction) strings.decimalMode else strings.fractionMode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (state.showFraction) colors.operatorKey else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = state.livePreview.isNotEmpty() && !state.justEvaluated && state.errorText == null,
                        enter = fadeIn(tween(150)) + slideInVertically { it / 3 },
                        exit = fadeOut(tween(100)),
                    ) {
                        Text(
                            text = "= ${state.livePreview}",
                            fontFamily = DisplayFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("calculator_preview"),
                        )
                    }
                }
            }

            // Minimal Pill Handle Row: Backspace (always effortless) + Collapsible Extras Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .ultraSurface(shape = CircleShape, tier = GlassTier.TIER_1)
                        .clickable { showExtras = !showExtras }
                        .padding(horizontal = 14.dp)
                        .testTag("calc_extras_toggle"),
                ) {
                    Text(
                        text = if (showExtras) strings.hideControls else strings.moreControls,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showExtras) colors.operatorKey else colors.textSecondary,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (showExtras) colors.operatorKey else colors.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .ultraSurface(shape = CircleShape, tier = GlassTier.TIER_1)
                        .clickable(onClick = onBackspace)
                        .testTag("calc_backspace"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = strings.delete,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            // Collapsible Glass Extras Drawer (Memory, Quick Symbols, Copy/Paste/Pin)
            AnimatedVisibility(
                visible = showExtras,
                enter = fadeIn(tween(180)) + expandVertically(tween(UltraMotion.drawerDuration(motion.effectiveEnabled))),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(UltraMotion.drawerDuration(motion.effectiveEnabled))),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .ultraSurface(shape = RoundedCornerShape(22.dp), tier = GlassTier.TIER_1)
                        .padding(10.dp),
                ) {
                    // Memory row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "MC" to onMemoryClear,
                            "MR" to onMemoryRecall,
                            "M−" to onMemorySub,
                            "M+" to onMemoryAdd,
                        ).forEach { (label, action) ->
                            val active = label == "MR" && hasMemory
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) colors.operatorKey.copy(alpha = 0.22f) else colors.surfaceHighlight.copy(alpha = 0.65f))
                                    .clickable(onClick = action)
                                    .testTag("calc_mem_${label.lowercase()}"),
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) colors.operatorKey else colors.textPrimary,
                                )
                            }
                        }
                    }

                    // Parentheses / Constants + Utility Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("(" to "(", ")" to ")", "π" to "π", "√" to "sqrt(").forEach { (lbl, tok) ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceHighlight.copy(alpha = 0.48f))
                                    .clickable { onKey(tok) },
                            ) {
                                Text(lbl, fontFamily = MonoFontFamily, fontSize = 16.sp, color = colors.textPrimary)
                            }
                        }
                        IconButton(
                            onClick = { onCopy(if (state.justEvaluated) state.displayResult else state.expression.ifEmpty { state.displayResult }) },
                            modifier = Modifier.testTag("calc_copy_btn"),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = strings.copy, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = onPaste,
                            modifier = Modifier.testTag("calc_paste_btn"),
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = strings.paste, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (state.expression.isNotBlank()) {
                                    onPinWorkspace(state.expression, state.livePreview.ifEmpty { state.displayResult })
                                }
                            },
                            modifier = Modifier.testTag("calc_pin_workspace_btn"),
                        ) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = strings.workspace, tint = colors.operatorKey, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Iconic 5x4 Premium iOS Sculpted Keypad
            val gap = 10.dp
            val keySize = ((screenSpace.value - 270f - 40f) / 5f).coerceIn(58f, 82f)
            val rows = listOf(
                listOf("AC", "+/−", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "=", ""),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = (keySize * 4).dp + gap * 3),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                rows.forEachIndexed { rIdx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        if (rIdx == 4) {
                            // Double-width left-aligned 0 key (authentic flagship iPhone silhouette)
                            CalculatorKey(
                                label = "0",
                                modifier = Modifier
                                    .weight(2f)
                                    .aspectRatio(2.12f)
                                    .heightIn(min = 60.dp, max = 82.dp),
                                containerColor = colors.digitKey,
                                contentColor = colors.textPrimary,
                                shapeStyle = prefs.buttonShape,
                                animationIntensity = prefs.animationIntensity,
                                fontSize = 32.sp,
                                leftAlignedNumeral = true,
                                testTag = "calc_key_0",
                                onLongClick = if (prefs.safeSpaceEnabled && prefs.vaultTrigger == VaultTriggerType.LONG_PRESS_ZERO) onVaultLongPress else null,
                                onClick = { onKey("0") },
                            )
                            CalculatorKey(
                                label = ".",
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .heightIn(min = 60.dp, max = 82.dp),
                                containerColor = colors.digitKey,
                                contentColor = colors.textPrimary,
                                shapeStyle = prefs.buttonShape,
                                animationIntensity = prefs.animationIntensity,
                                fontSize = 32.sp,
                                testTag = "calc_key_dot",
                                onClick = { onKey(".") },
                            )
                            CalculatorKey(
                                label = "=",
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .heightIn(min = 60.dp, max = 82.dp),
                                containerColor = colors.operatorKey,
                                contentColor = colors.operatorKeyContent,
                                shapeStyle = prefs.buttonShape,
                                animationIntensity = prefs.animationIntensity,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Medium,
                                testTag = "calc_key_equals",
                                onLongClick = if (prefs.safeSpaceEnabled && prefs.vaultTrigger == VaultTriggerType.LONG_PRESS_EQUALS) onVaultLongPress else null,
                                onClick = onEquals,
                            )
                        } else {
                            row.forEach { key ->
                                val isOp = key in listOf("÷", "×", "−", "+")
                                val isFn = key in listOf("AC", "+/−", "%")
                                val bg = when {
                                    isOp -> colors.operatorKey
                                    isFn -> colors.functionKey
                                    else -> colors.digitKey
                                }
                                val fg = when {
                                    isOp -> colors.operatorKeyContent
                                    isFn -> colors.functionKeyContent
                                    else -> colors.textPrimary
                                }
                                CalculatorKey(
                                    label = key,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .heightIn(min = 58.dp, max = 82.dp),
                                    containerColor = bg,
                                    contentColor = fg,
                                    shapeStyle = prefs.buttonShape,
                                    animationIntensity = prefs.animationIntensity,
                                    fontSize = if (isOp) 34.sp else if (isFn) 22.sp else 32.sp,
                                    fontWeight = if (isFn) FontWeight.SemiBold else FontWeight.Normal,
                                    isActive = isOp && activeOperator == key,
                                    testTag = "calc_key_$key",
                                    onLongClick = if (key == "1" && prefs.safeSpaceEnabled && prefs.vaultTrigger == VaultTriggerType.LONG_PRESS_ONE) onVaultLongPress else null,
                                    onClick = {
                                        when (key) {
                                            "AC" -> onClear()
                                            "+/−" -> onToggleSign()
                                            "%" -> onKey("%")
                                            else -> onKey(key)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
