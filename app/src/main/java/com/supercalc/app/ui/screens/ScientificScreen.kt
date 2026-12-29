package com.supercalc.app.ui.screens

import androidx.compose.foundation.verticalScroll
import com.supercalc.app.ui.components.MathText
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supercalc.app.core.engine.BuiltInConstants
import com.supercalc.app.core.engine.FormulaLibrary
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.core.model.AngleMode
import com.supercalc.app.core.model.AppLanguage
import com.supercalc.app.core.model.AppPreferences
import com.supercalc.app.core.model.ButtonShapeStyle
import com.supercalc.app.core.model.ToolDestination
import com.supercalc.app.data.local.CustomConstantEntity
import com.supercalc.app.data.local.CustomFunctionEntity
import com.supercalc.app.ui.CalculatorUiState
import com.supercalc.app.ui.components.CalculatorKey
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.GlassTier
import com.supercalc.app.ui.components.PillSegmentRow
import com.supercalc.app.ui.components.PrimaryActionButton
import com.supercalc.app.ui.components.UltraChip
import com.supercalc.app.ui.components.UltraDialog
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.components.ultraSurface
import com.supercalc.app.ui.theme.DisplayFontFamily
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily
import com.supercalc.app.ui.theme.UltraMotion

@Composable
fun ScientificScreen(
    state: CalculatorUiState,
    prefs: AppPreferences,
    sessionState: com.supercalc.app.ui.ScientificSessionState,
    onUpdateSession: ((com.supercalc.app.ui.ScientificSessionState) -> com.supercalc.app.ui.ScientificSessionState) -> Unit,
    customConstants: List<CustomConstantEntity>,
    customFunctions: List<CustomFunctionEntity>,
    onAngleModeChange: (AngleMode) -> Unit,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEquals: () -> Unit,
    onAddConstant: (String, String, Double, String) -> Unit,
    onDeleteConstant: (CustomConstantEntity) -> Unit,
    onAddFunction: (String, String, String) -> Unit,
    onDeleteFunction: (CustomFunctionEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current
    val isEs = strings.language == AppLanguage.ES

    val tabIndex = sessionState.tab
    val secondMode = sessionState.isSecond
    val hypMode = sessionState.isHyp
    var showAddConstDialog by remember { mutableStateOf(false) }
    var showAddFuncDialog by remember { mutableStateOf(false) }
    var formulaSearch by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        PillSegmentRow(
            items = listOf(strings.toolName(ToolDestination.SCIENTIFIC), strings.constants, strings.formulaLibrary),
            selectedIndex = tabIndex,
            onSelect = { idx -> onUpdateSession { it.copy(tab = idx) } },
            modifier = Modifier.padding(vertical = 12.dp),
        )

        AnimatedContent(
            targetState = tabIndex,
            transitionSpec = {
                if (!motion.effectiveEnabled) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else fadeIn(tween(200, easing = UltraMotion.StandardEasing)) togetherWith fadeOut(tween(140))
            },
            label = "sci_tab",
            modifier = Modifier.weight(1f),
        ) { tab ->
            when (tab) {
                0 -> {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Bottom) {
                        // Glass Display Well
                        GlassCard(padding = 14.dp, modifier = Modifier.padding(bottom = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AngleMode.entries.forEach { mode ->
                                        val selected = prefs.angleMode == mode
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) colors.operatorKey else colors.surfaceHighlight)
                                                .clickable { onAngleModeChange(mode) }
                                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                mode.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) colors.operatorKeyContent else colors.textSecondary,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                                if (state.livePreview.isNotEmpty() && !state.justEvaluated) {
                                    MathText(
                                        "= ${state.livePreview}",
                                        color = colors.textSecondary,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            AnimatedContent(
                                targetState = state.errorText ?: if (state.justEvaluated) state.displayResult else state.expression.ifEmpty { state.displayResult },
                                transitionSpec = {
                                    if (!motion.effectiveEnabled) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                    else (fadeIn(tween(140)) + slideInVertically { it / 4 }) togetherWith fadeOut(tween(100))
                                },
                                label = "sci_disp_anim",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState(), reverseScrolling = true),
                            ) { text ->
                                MathText(
                                    text = text,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Light,
                                    fontSize = if (text.length > 14) 30.sp else 44.sp,
                                    letterSpacing = (-1.2).sp,
                                    color = if (state.errorText != null) colors.negative else colors.textPrimary,
                                    maxLines = 2,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sci_display"),
                                )
                            }
                        }

                        // 2nd / hyp / custom functions & constants bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            UltraChip(
                                selected = secondMode,
                                label = "2nd",
                                onClick = { onUpdateSession { it.copy(isSecond = !it.isSecond) } },
                            )
                            UltraChip(
                                selected = hypMode,
                                label = "hyp",
                                onClick = { onUpdateSession { it.copy(isHyp = !it.isHyp) } },
                            )
                            customFunctions.forEach { fn ->
                                UltraChip(
                                    selected = false,
                                    label = "${fn.name}(x)",
                                    fontFamily = MonoFontFamily,
                                    onClick = { onKey("${fn.name}(") },
                                )
                            }
                            customConstants.forEach { c ->
                                UltraChip(
                                    selected = false,
                                    label = c.symbol,
                                    fontFamily = MonoFontFamily,
                                    onClick = { onKey(c.symbol) },
                                )
                            }
                        }

                        // Scientific Keypad Matrix
                        val sinLbl = when { hypMode && secondMode -> "asinh"; hypMode -> "sinh"; secondMode -> "asin"; else -> "sin" }
                        val cosLbl = when { hypMode && secondMode -> "acosh"; hypMode -> "cosh"; secondMode -> "acos"; else -> "cos" }
                        val tanLbl = when { hypMode && secondMode -> "atanh"; hypMode -> "tanh"; secondMode -> "atan"; else -> "tan" }

                        val sciRows = listOf(
                            listOf(sinLbl to "$sinLbl(", cosLbl to "$cosLbl(", tanLbl to "$tanLbl(", "ln" to "ln(", "log" to "log("),
                            listOf("√" to "sqrt(", "∛" to "cbrt(", "xʸ" to "^", "eˣ" to "exp(", "10ˣ" to "10^("),
                            listOf("(" to "(", ")" to ")", "n!" to "!", "|x|" to "abs(", "mod" to "mod("),
                            listOf("π" to "π", "e" to "e", "φ" to "φ", "nCr" to "nCr(", "nPr" to "nPr("),
                            listOf("7" to "7", "8" to "8", "9" to "9", "AC" to "__AC__", "⌫" to "__BS__"),
                            listOf("4" to "4", "5" to "5", "6" to "6", "×" to "×", "÷" to "÷"),
                            listOf("1" to "1", "2" to "2", "3" to "3", "+" to "+", "−" to "−"),
                            listOf("0" to "0", "." to ".", ";" to ";", "E" to "E", "=" to "__EQ__"),
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.padding(bottom = 10.dp),
                        ) {
                            sciRows.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    row.forEach { (label, token) ->
                                        val isEq = token == "__EQ__"
                                        val isOp = label in listOf("÷", "×", "−", "+")
                                        val isNum = label in listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", ".")
                                        val bg = when {
                                            isEq || isOp -> colors.operatorKey
                                            isNum -> colors.digitKey
                                            label == "AC" || label == "⌫" -> colors.functionKey
                                            else -> colors.surfaceElevated
                                        }
                                        val fg = when {
                                            isEq || isOp -> colors.operatorKeyContent
                                            label == "AC" || label == "⌫" -> colors.functionKeyContent
                                            else -> colors.textPrimary
                                        }
                                        if (token == "__BS__") {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .ultraSurface(
                                                        shape = RoundedCornerShape(16.dp),
                                                        tier = GlassTier.TIER_3,
                                                        tintOverride = bg,
                                                    )
                                                    .clickable { onBackspace() },
                                            ) {
                                                Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = strings.delete, tint = fg, modifier = Modifier.size(18.dp))
                                            }
                                        } else {
                                            CalculatorKey(
                                                label = label,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp),
                                                containerColor = bg,
                                                contentColor = fg,
                                                shapeStyle = ButtonShapeStyle.ROUNDED,
                                                animationIntensity = prefs.animationIntensity,
                                                fontSize = if (isNum || isOp || isEq) 19.sp else 13.sp,
                                                fontWeight = if (isEq || isOp) FontWeight.SemiBold else FontWeight.Medium,
                                                onClick = {
                                                    when (token) {
                                                        "__AC__" -> onClear()
                                                        "__EQ__" -> onEquals()
                                                        else -> onKey(token)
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

                1 -> {
                    // Constants & Custom Functions
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                PrimaryActionButton(strings.addConstant, Modifier.weight(1f), Icons.Outlined.Add) { showAddConstDialog = true }
                                PrimaryActionButton(strings.addFunction, Modifier.weight(1f), Icons.Outlined.Add) { showAddFuncDialog = true }
                            }
                        }
                        if (customFunctions.isNotEmpty()) {
                            item { Text(strings.customFunctions, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.padding(top = 4.dp)) }
                            items(customFunctions, key = { "fn_${it.id}" }) { fn ->
                                GlassCard(padding = 14.dp) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    onKey("${fn.name}(")
                                                    onUpdateSession { it.copy(tab = 0) }
                                                },
                                        ) {
                                            Text("${fn.name}(x) = ${fn.expression}", fontFamily = MonoFontFamily, color = colors.operatorKey, style = MaterialTheme.typography.titleSmall)
                                            if (fn.description.isNotBlank()) Text(fn.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                        IconButton(onClick = { onDeleteFunction(fn) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = colors.negative)
                                        }
                                    }
                                }
                            }
                        }
                        if (customConstants.isNotEmpty()) {
                            item { Text(strings.customConstants, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.padding(top = 4.dp)) }
                            items(customConstants, key = { "cc_${it.id}" }) { c ->
                                GlassCard(padding = 14.dp) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    onKey(c.symbol)
                                                    onUpdateSession { it.copy(tab = 0) }
                                                },
                                        ) {
                                            Text("${c.symbol} · ${c.name}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            Text("${c.value} ${c.unit}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                        IconButton(onClick = { onDeleteConstant(c) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = colors.negative)
                                        }
                                    }
                                }
                            }
                        }
                        item { Text(strings.constants, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.padding(top = 4.dp)) }
                        items(BuiltInConstants.all) { c ->
                            GlassCard(
                                padding = 12.dp,
                                modifier = Modifier.clickable {
                                    onKey(c.symbol)
                                    onUpdateSession { it.copy(tab = 0) }
                                },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(colors.operatorKey.copy(alpha = 0.16f)),
                                    ) {
                                        Text(c.symbol, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = colors.operatorKey, fontSize = 18.sp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(if (isEs) c.nameEs else c.nameEn, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        Text("${strings.formatNumber(c.value, 6, false)} ${c.unit}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }

                2 -> {
                    // Formula Library
                    val filtered = remember(formulaSearch, isEs) {
                        FormulaLibrary.all.filter {
                            val q = formulaSearch.trim().lowercase()
                            q.isEmpty() ||
                                it.nameEn.lowercase().contains(q) ||
                                it.nameEs.lowercase().contains(q) ||
                                it.categoryEn.lowercase().contains(q) ||
                                it.categoryEs.lowercase().contains(q) ||
                                it.formula.lowercase().contains(q)
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        UltraTextField(
                            value = formulaSearch,
                            onValueChange = { formulaSearch = it },
                            placeholder = strings.searchFormulas,
                            leadingIcon = Icons.Outlined.Search,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filtered, key = { it.id }) { f ->
                                GlassCard(
                                    padding = 14.dp,
                                    modifier = Modifier.clickable(enabled = f.sampleExpr.isNotEmpty()) {
                                        onClear()
                                        onKey(f.sampleExpr)
                                        onUpdateSession { it.copy(tab = 0) }
                                    },
                                ) {
                                    Text(if (isEs) f.categoryEs else f.categoryEn, style = MaterialTheme.typography.labelSmall, color = colors.operatorKey)
                                    Spacer(Modifier.height(2.dp))
                                    Text(if (isEs) f.nameEs else f.nameEn, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surfaceHighlight.copy(alpha = 0.6f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(f.formula, fontFamily = MonoFontFamily, fontSize = 15.sp, color = colors.textPrimary)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(if (isEs) f.notesEs else f.notesEn, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                            item { Spacer(Modifier.height(16.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showAddConstDialog) {
        var name by remember { mutableStateOf("") }
        var symbol by remember { mutableStateOf("") }
        var valStr by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("") }
        UltraDialog(
            title = strings.addConstant,
            onDismiss = { showAddConstDialog = false },
            dismissLabel = strings.cancel,
            confirmLabel = strings.save,
            onConfirm = {
                val v = valStr.toDoubleOrNull()
                if (v != null && name.isNotBlank() && symbol.isNotBlank()) {
                    onAddConstant(name, symbol, v, unit)
                    showAddConstDialog = false
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UltraTextField(name, { name = it }, label = strings.name)
                UltraTextField(symbol, { symbol = it }, label = strings.symbol, fontFamily = MonoFontFamily)
                UltraTextField(valStr, { valStr = it }, label = strings.value, fontFamily = MonoFontFamily)
                UltraTextField(unit, { unit = it }, label = strings.unit)
            }
        }
    }

    if (showAddFuncDialog) {
        var name by remember { mutableStateOf("f") }
        var expr by remember { mutableStateOf("x^2 + 1") }
        var desc by remember { mutableStateOf("") }
        UltraDialog(
            title = strings.addFunction,
            onDismiss = { showAddFuncDialog = false },
            dismissLabel = strings.cancel,
            confirmLabel = strings.save,
            onConfirm = {
                if (name.isNotBlank() && expr.isNotBlank()) {
                    onAddFunction(name, expr, desc)
                    showAddFuncDialog = false
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UltraTextField(name, { name = it }, label = strings.name, fontFamily = MonoFontFamily)
                UltraTextField(expr, { expr = it }, label = "f(x) = ...", fontFamily = MonoFontFamily)
                UltraTextField(desc, { desc = it }, label = "Note")
            }
        }
    }
}
