package com.supercalc.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supercalc.app.core.engine.IntBitWidth
import com.supercalc.app.core.engine.NumberBase
import com.supercalc.app.core.engine.ProgrammerEngine
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.ui.ProgrammerSessionState
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.UltraChip
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily

@Composable
fun ProgrammerScreen(
    sessionState: ProgrammerSessionState,
    onUpdateSession: ((ProgrammerSessionState) -> ProgrammerSessionState) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current

    val activeBase = when (sessionState.inputBase) {
        2 -> NumberBase.BIN
        8 -> NumberBase.OCT
        16 -> NumberBase.HEX
        else -> NumberBase.DEC
    }
    val width = when (sessionState.bitWidth) {
        16 -> IntBitWidth.WORD
        32 -> IntBitWidth.DWORD
        64 -> IntBitWidth.QWORD
        else -> IntBitWidth.BYTE
    }
    val signed = sessionState.signed
    val value = ProgrammerEngine.parseInBase(sessionState.input, activeBase, width) ?: 0L
    val operandBStr = sessionState.operandBStr

    fun updateValue(newVal: Long, base: NumberBase = activeBase, bitWidth: IntBitWidth = width) {
        val masked = ProgrammerEngine.applyMask(newVal, bitWidth)
        val formatted = ProgrammerEngine.formatInBase(masked, base, bitWidth, signed).replace(" ", "")
        onUpdateSession {
            it.copy(
                input = formatted,
                inputBase = base.radix,
                bitWidth = bitWidth.bits,
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Multi-base high-precision live stack
        GlassCard(padding = 14.dp) {
            NumberBase.entries.forEach { base ->
                val formatted = ProgrammerEngine.formatInBase(value, base, width, signed)
                val selected = activeBase == base
                val rowBg by animateColorAsState(
                    targetValue = if (selected) colors.operatorKey.copy(alpha = 0.16f) else colors.surfaceHighlight.copy(alpha = 0.35f),
                    animationSpec = tween(if (motion.effectiveEnabled) 180 else 0),
                    label = "base_bg",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(rowBg)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) colors.operatorKey.copy(alpha = 0.45f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            updateValue(value, base = base)
                            onCopy(formatted)
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        base.label,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) colors.operatorKey else colors.textSecondary,
                        modifier = Modifier.width(48.dp),
                    )
                    Text(
                        formatted,
                        fontFamily = MonoFontFamily,
                        fontSize = if (base == NumberBase.BIN) 13.sp else 18.sp,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Width & Signed controls
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IntBitWidth.entries.forEach { w ->
                UltraChip(
                    selected = width == w,
                    label = w.label,
                    fontFamily = MonoFontFamily,
                    onClick = { updateValue(value, bitWidth = w) },
                )
            }
            UltraChip(
                selected = signed,
                label = if (signed) strings.signed else strings.unsigned,
                onClick = { onUpdateSession { it.copy(signed = !it.signed) } },
            )
        }

        // Direct input + Dimensional Bitwise Keypad
        GlassCard {
            UltraTextField(
                value = sessionState.input,
                onValueChange = { txt ->
                    onUpdateSession { it.copy(input = txt) }
                },
                label = "A (${activeBase.label})",
                fontFamily = MonoFontFamily,
            )
            Spacer(Modifier.height(10.dp))
            UltraTextField(
                value = operandBStr,
                onValueChange = { txt -> onUpdateSession { it.copy(operandBStr = txt) } },
                label = "B (${activeBase.label})",
                fontFamily = MonoFontFamily,
            )
            Spacer(Modifier.height(14.dp))
            val bVal = ProgrammerEngine.parseInBase(operandBStr, activeBase, width) ?: 0L
            listOf(
                listOf("AND", "OR", "XOR", "NOT"),
                listOf("SHL", "SHR", "ADD", "SUB"),
            ).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { op ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceHighlight)
                                .clickable { updateValue(ProgrammerEngine.bitwiseOp(value, bVal, op, width)) },
                        ) {
                            Text(op, fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold, color = colors.operatorKey)
                        }
                    }
                }
            }
        }

        // Luminous Interactive Bit Toggle Matrix
        GlassCard {
            Text(strings.bitToggleHint, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Spacer(Modifier.height(12.dp))
            val shownBits = width.bits.coerceAtMost(32)
            val rows = (shownBits / 8).coerceAtLeast(1)
            for (r in rows - 1 downTo 0) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 7 downTo 0) {
                        val bitIdx = r * 8 + c
                        val isOne = ((value ushr bitIdx) and 1L) == 1L
                        val bitBg by animateColorAsState(
                            targetValue = if (isOne) colors.operatorKey else colors.surfaceHighlight,
                            animationSpec = tween(if (motion.effectiveEnabled) 140 else 0),
                            label = "bit_$bitIdx",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bitBg)
                                .clickable { updateValue(ProgrammerEngine.toggleBit(value, bitIdx, width)) },
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    if (isOne) "1" else "0",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOne) colors.operatorKeyContent else colors.textPrimary,
                                )
                                Text(
                                    "$bitIdx",
                                    fontSize = 9.sp,
                                    color = if (isOne) colors.operatorKeyContent.copy(alpha = 0.78f) else colors.textTertiary,
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
