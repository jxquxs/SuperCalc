package com.supercalc.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.supercalc.app.core.engine.SpecializedToolsEngine
import com.supercalc.app.core.engine.UnitConverterEngine
import com.supercalc.app.core.engine.UnitDef
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.core.model.AppLanguage
import com.supercalc.app.data.local.CustomUnitEntity
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.MetricTile
import com.supercalc.app.ui.components.PillSegmentRow
import com.supercalc.app.ui.components.PrimaryActionButton
import com.supercalc.app.ui.components.UltraChip
import com.supercalc.app.ui.components.UltraDialog
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily
import com.supercalc.app.ui.theme.UltraMotion

@Composable
fun ConvertersScreen(
    customUnits: List<CustomUnitEntity>,
    sessionState: com.supercalc.app.ui.ConverterSessionState,
    onUpdateSession: ((com.supercalc.app.ui.ConverterSessionState) -> com.supercalc.app.ui.ConverterSessionState) -> Unit,
    onAddCustomUnit: (String, String, String, Double) -> Unit,
    onDeleteCustomUnit: (CustomUnitEntity) -> Unit,
    onPinWorkspace: (String, String, String, String) -> Unit,
    onSaveHistory: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current
    val isEs = strings.language == AppLanguage.ES

    val tab = sessionState.tab
    val catIndex = sessionState.catIndex.coerceIn(0, UnitConverterEngine.categories.lastIndex)
    val fromId = sessionState.fromId
    val toId = sessionState.toId
    val inputStr = sessionState.inputStr
    var showAddUnit by remember { mutableStateOf(false) }
    var swapAngle by remember { mutableFloatStateOf(0f) }

    val animSwapRotation by animateFloatAsState(
        targetValue = swapAngle,
        animationSpec = UltraMotion.PillSpring,
        label = "swap_rot",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        PillSegmentRow(
            items = listOf(strings.unitConverter, strings.specializedTools),
            selectedIndex = tab,
            onSelect = { idx -> onUpdateSession { it.copy(tab = idx) } },
        )

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (!motion.effectiveEnabled) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else fadeIn(tween(200)) togetherWith fadeOut(tween(140))
            },
            label = "conv_tab",
        ) { currentTab ->
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                if (currentTab == 0) {
                    val category = UnitConverterEngine.categories[catIndex]
                    val mergedUnits = remember(category, customUnits) {
                        val extras = customUnits.filter { it.categoryId == category.id }.map {
                            UnitDef("cu_${it.id}", it.name, it.name, it.symbol, it.factorToBase)
                        }
                        category.units + extras
                    }
                    val fromDef = mergedUnits.firstOrNull { it.id == fromId } ?: mergedUnits.first()
                    val toDef = mergedUnits.firstOrNull { it.id == toId } ?: mergedUnits.getOrElse(1) { mergedUnits.first() }
                    val cleanNumeric = inputStr.replace(",", "").trim()
                    val parsedInput = cleanNumeric.toDoubleOrNull()
                    val isInvalidInput = cleanNumeric.isNotEmpty() && parsedInput == null
                    val (converted, formula) = if (parsedInput != null) {
                        UnitConverterEngine.convert(parsedInput, fromDef, toDef, category.id)
                    } else {
                        Double.NaN to ""
                    }
                    val convertedStr = when {
                        cleanNumeric.isEmpty() -> "—"
                        parsedInput == null -> "—"
                        !converted.isFinite() -> strings.undefinedOp
                        else -> strings.formatNumber(converted, 6, true)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UnitConverterEngine.categories.forEachIndexed { idx, cat ->
                            UltraChip(
                                selected = catIndex == idx,
                                label = if (isEs) cat.nameEs else cat.nameEn,
                                onClick = {
                                    onUpdateSession {
                                        it.copy(
                                            catIndex = idx,
                                            fromId = cat.units.first().id,
                                            toId = cat.units.getOrElse(1) { cat.units.first() }.id,
                                        )
                                    }
                                },
                            )
                        }
                    }

                    // Stacked From -> Swap -> To Hero Card
                    GlassCard {
                        UltraTextField(
                            value = inputStr,
                            onValueChange = { v -> onUpdateSession { it.copy(inputStr = v) } },
                            label = "${strings.fromLabel} (${if (isEs) fromDef.nameEs else fromDef.nameEn})",
                            suffix = fromDef.symbol,
                            fontFamily = MonoFontFamily,
                            testTag = "converter_input",
                        )
                        if (isInvalidInput) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                strings.invalidExpression,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.negative,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            mergedUnits.forEach { u ->
                                UltraChip(
                                    selected = u.id == fromDef.id,
                                    label = u.symbol,
                                    fontFamily = MonoFontFamily,
                                    onClick = { onUpdateSession { it.copy(fromId = u.id) } },
                                )
                            }
                        }

                        // Floating circular swap button (rotates 180°)
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(0.75.dp).background(colors.divider))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .shadow(6.dp, CircleShape, ambientColor = colors.operatorKey.copy(alpha = 0.25f))
                                    .clip(CircleShape)
                                    .background(colors.operatorKey)
                                    .clickable {
                                        swapAngle += 180f
                                        onUpdateSession { it.copy(fromId = toDef.id, toId = fromDef.id) }
                                    }
                                    .testTag("converter_swap_btn"),
                            ) {
                                Icon(
                                    Icons.Outlined.SwapVert,
                                    contentDescription = strings.swap,
                                    tint = colors.operatorKeyContent,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer { rotationZ = animSwapRotation },
                                )
                            }
                        }

                        MetricTile(
                            label = "${strings.toLabel} · ${if (isEs) toDef.nameEs else toDef.nameEn}",
                            value = if (convertedStr == "—" || convertedStr == strings.undefinedOp) convertedStr else "$convertedStr ${toDef.symbol}",
                            highlight = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            mergedUnits.forEach { u ->
                                UltraChip(
                                    selected = u.id == toDef.id,
                                    label = u.symbol,
                                    fontFamily = MonoFontFamily,
                                    onClick = { onUpdateSession { it.copy(toId = u.id) } },
                                )
                            }
                        }
                        if (formula.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${strings.formulaLabel}: $formula",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    enabled = parsedInput != null && converted.isFinite(),
                                    onClick = {
                                        val expr = "$inputStr ${fromDef.symbol} → ${toDef.symbol}"
                                        onPinWorkspace("Convert", expr, convertedStr, toDef.symbol)
                                        onSaveHistory(expr, "$convertedStr ${toDef.symbol}")
                                    },
                                ) {
                                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = strings.workspace, tint = if (parsedInput != null && converted.isFinite()) colors.operatorKey else colors.textTertiary)
                                }
                            }
                        }
                    }

                    // Custom units manager
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.customUnits, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        PrimaryActionButton(strings.add, icon = Icons.Outlined.Add) { showAddUnit = true }
                    }
                    customUnits.forEach { cu ->
                        GlassCard(padding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${cu.name} (${cu.symbol})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text("× ${cu.factorToBase} (${cu.categoryId})", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                IconButton(onClick = { onDeleteCustomUnit(cu) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = colors.negative)
                                }
                            }
                        }
                    }
                } else {
                    val toolSearch = sessionState.toolSearch
                    val activeToolId = sessionState.activeToolId
                    val activeTool = SpecializedToolsEngine.all.firstOrNull { it.id == activeToolId } ?: SpecializedToolsEngine.all.first()
                    val inputs = sessionState.specializedInputs[activeTool.id] ?: activeTool.defaults

                    UltraTextField(
                        value = toolSearch,
                        onValueChange = { q -> onUpdateSession { it.copy(toolSearch = q) } },
                        placeholder = strings.searchPlaceholder,
                        leadingIcon = Icons.Outlined.Search,
                    )

                    val filtered = SpecializedToolsEngine.all.filter {
                        val q = toolSearch.trim().lowercase()
                        q.isEmpty() || it.nameEn.lowercase().contains(q) || it.nameEs.lowercase().contains(q) ||
                            it.categoryEn.lowercase().contains(q) || it.categoryEs.lowercase().contains(q)
                    }

                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        filtered.forEach { tool ->
                            UltraChip(
                                selected = tool.id == activeTool.id,
                                label = if (isEs) tool.nameEs else tool.nameEn,
                                onClick = { onUpdateSession { it.copy(activeToolId = tool.id) } },
                            )
                        }
                    }

                    GlassCard {
                        Text(if (isEs) activeTool.categoryEs else activeTool.categoryEn, style = MaterialTheme.typography.labelSmall, color = colors.operatorKey)
                        Spacer(Modifier.height(4.dp))
                        Text(if (isEs) activeTool.nameEs else activeTool.nameEn, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Spacer(Modifier.height(14.dp))
                        activeTool.inputLabels.forEachIndexed { idx, (en, es) ->
                            UltraTextField(
                                value = inputs.getOrElse(idx) { "0" },
                                onValueChange = { newVal ->
                                    val updated = inputs.toMutableList()
                                    if (idx < updated.size) updated[idx] = newVal
                                    onUpdateSession { cur ->
                                        cur.copy(specializedInputs = cur.specializedInputs + (activeTool.id to updated))
                                    }
                                },
                                label = if (isEs) es else en,
                                fontFamily = MonoFontFamily,
                                modifier = Modifier.padding(bottom = 12.dp),
                            )
                        }
                        val parsed = inputs.map { it.toDoubleOrNull() ?: 0.0 }
                        val out = activeTool.compute(parsed, isEs)
                        Spacer(Modifier.height(4.dp))
                        MetricTile(label = strings.result, value = out, highlight = true, modifier = Modifier.fillMaxWidth())
                    }

                    filtered.forEach { tool ->
                        val active = tool.id == activeTool.id
                        GlassCard(
                            padding = 16.dp,
                            borderColor = if (active) colors.operatorKey.copy(alpha = 0.55f) else null,
                            modifier = Modifier.clickable { onUpdateSession { it.copy(activeToolId = tool.id) } },
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(if (isEs) tool.nameEs else tool.nameEn, style = MaterialTheme.typography.titleSmall, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, color = if (active) colors.operatorKey else colors.textPrimary)
                                Text(if (isEs) tool.categoryEs else tool.categoryEn, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showAddUnit) {
        val cat = UnitConverterEngine.categories[catIndex]
        var name by remember { mutableStateOf("") }
        var sym by remember { mutableStateOf("") }
        var factor by remember { mutableStateOf("1.0") }
        UltraDialog(
            title = strings.customUnits,
            onDismiss = { showAddUnit = false },
            dismissLabel = strings.cancel,
            confirmLabel = strings.save,
            onConfirm = {
                val f = factor.toDoubleOrNull()
                if (f != null && f != 0.0 && name.isNotBlank() && sym.isNotBlank()) {
                    onAddCustomUnit(cat.id, name, sym, f)
                    showAddUnit = false
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UltraTextField(name, { name = it }, label = strings.name)
                UltraTextField(sym, { sym = it }, label = strings.symbol, fontFamily = MonoFontFamily)
                UltraTextField(factor, { factor = it }, label = "Factor → ${cat.baseUnit}", fontFamily = MonoFontFamily)
            }
        }
    }
}
