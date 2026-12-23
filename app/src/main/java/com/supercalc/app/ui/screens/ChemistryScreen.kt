package com.supercalc.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supercalc.app.core.engine.ChemElement
import com.supercalc.app.core.engine.ChemistryEngine
import com.supercalc.app.core.engine.PeriodicTableData
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.core.model.AppLanguage
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.GlassTier
import com.supercalc.app.ui.components.MetricTile
import com.supercalc.app.ui.components.PillSegmentRow
import com.supercalc.app.ui.components.PrimaryActionButton
import com.supercalc.app.ui.components.UltraChip
import com.supercalc.app.ui.components.UltraDialog
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.components.ultraSurface
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily

@Composable
fun ChemistryScreen(
    sessionState: com.supercalc.app.ui.ChemistrySessionState,
    onUpdateSession: ((com.supercalc.app.ui.ChemistrySessionState) -> com.supercalc.app.ui.ChemistrySessionState) -> Unit,
    onSaveHistory: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current
    val isEs = strings.language == AppLanguage.ES

    val tab = sessionState.tab
    val formula = sessionState.formula
    val selectedElement = sessionState.selectedElement

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        PillSegmentRow(
            items = listOf(strings.molarMass, strings.solutionsGas, strings.balancer, strings.periodicTable),
            selectedIndex = tab,
            onSelect = { idx -> onUpdateSession { it.copy(tab = idx) } },
        )

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (!motion.effectiveEnabled) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else fadeIn(tween(200)) togetherWith fadeOut(tween(140))
            },
            label = "chem_tab",
            modifier = Modifier.weight(1f),
        ) { currentTab ->
            when (currentTab) {
                0 -> {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        GlassCard {
                            UltraTextField(
                                value = formula,
                                onValueChange = { v -> onUpdateSession { it.copy(formula = v) } },
                                label = strings.formulaLabel,
                                placeholder = "H2O, NaCl, Ca(OH)2, C6H12O6",
                                fontFamily = MonoFontFamily,
                                testTag = "chem_formula_input",
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("H2O", "NaCl", "CO2", "H2SO4", "Ca(OH)2", "C6H12O6", "NH3").forEach { ex ->
                                    UltraChip(selected = formula == ex, label = ex, fontFamily = MonoFontFamily, onClick = { onUpdateSession { it.copy(formula = ex) } })
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            val res = remember(formula) { ChemistryEngine.molarMass(formula) }
                            if (res == null) {
                                Text(strings.invalidExpression, color = colors.negative, style = MaterialTheme.typography.bodyMedium)
                            } else {
                                MetricTile(
                                    label = "${strings.molarMass} (${res.formula})",
                                    value = "${strings.formatNumber(res.totalMass, 4)} g/mol",
                                    highlight = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(12.dp))
                                res.breakdown.forEachIndexed { idx, el ->
                                    val barCol = if (idx % 2 == 0) colors.operatorKey else colors.info
                                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${el.symbol} × ${el.count}", fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                            Text("%.3f g/mol (%.1f%%)".format(el.subtotalMass, el.percent), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(colors.surfaceHighlight),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth((el.percent / 100.0).toFloat().coerceIn(0.03f, 1f))
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Brush.horizontalGradient(listOf(barCol, barCol.copy(alpha = 0.72f)))),
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                PrimaryActionButton(strings.save, Modifier.fillMaxWidth()) {
                                    onSaveHistory("M(${res.formula})", "%.4f g/mol".format(res.totalMass))
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        var pStr by remember { mutableStateOf("1") }
                        var vStr by remember { mutableStateOf("") }
                        var nStr by remember { mutableStateOf("1") }
                        var tStr by remember { mutableStateOf("298.15") }
                        GlassCard {
                            Text("PV = nRT  (R = 0.08206 L·atm/mol·K)", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Text("Leave exactly one field empty to solve.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(pStr, { pStr = it }, label = "P (atm)", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(vStr, { vStr = it }, label = "V (L)", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(nStr, { nStr = it }, label = "n (mol)", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(tStr, { tStr = it }, label = "T (K)", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val sol = ChemistryEngine.idealGas(
                                pStr.toDoubleOrNull(), vStr.toDoubleOrNull(), nStr.toDoubleOrNull(), tStr.toDoubleOrNull(),
                            )
                            Spacer(Modifier.height(10.dp))
                            MetricTile(
                                label = sol?.first ?: "PV = nRT",
                                value = sol?.second?.let { strings.formatNumber(it, 5) } ?: "—",
                                highlight = sol != null,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        var c1 by remember { mutableStateOf("2.0") }
                        var v1 by remember { mutableStateOf("") }
                        var c2 by remember { mutableStateOf("0.5") }
                        var v2 by remember { mutableStateOf("250") }
                        GlassCard {
                            Text("C₁V₁ = C₂V₂", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(c1, { c1 = it }, label = "C₁ (M)", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(v1, { v1 = it }, label = "V₁ (mL)", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(c2, { c2 = it }, label = "C₂ (M)", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(v2, { v2 = it }, label = "V₂ (mL)", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val dil = ChemistryEngine.dilution(c1.toDoubleOrNull(), v1.toDoubleOrNull(), c2.toDoubleOrNull(), v2.toDoubleOrNull())
                            Spacer(Modifier.height(10.dp))
                            MetricTile(dil?.first ?: "Dilution", dil?.second?.let { strings.formatNumber(it, 4) } ?: "—", highlight = dil != null, modifier = Modifier.fillMaxWidth())
                        }

                        var hConc by remember { mutableStateOf("0.001") }
                        GlassCard {
                            Text("pH / pOH  (25°C)", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(10.dp))
                            UltraTextField(hConc, { hConc = it }, label = "[H⁺] (mol/L)", fontFamily = MonoFontFamily)
                            val phRes = hConc.toDoubleOrNull()?.let { ChemistryEngine.calculatePh(it) }
                            if (phRes != null) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricTile("pH", "%.3f".format(phRes.first), Modifier.weight(1f), true)
                                    MetricTile("pOH", "%.3f".format(phRes.second), Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                2 -> {
                    var eq by remember { mutableStateOf("Fe + O2 -> Fe2O3") }
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        GlassCard {
                            UltraTextField(eq, { eq = it }, label = strings.balancer, fontFamily = MonoFontFamily)
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("H2 + O2 -> H2O", "Fe + O2 -> Fe2O3", "CH4 + O2 -> CO2 + H2O", "N2 + H2 -> NH3").forEach { ex ->
                                    UltraChip(selected = eq == ex, label = ex, fontFamily = MonoFontFamily, onClick = { eq = ex })
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            val balanced = remember(eq) { ChemistryEngine.balanceEquation(eq) }
                            MetricTile(
                                label = strings.result,
                                value = balanced ?: "Check formula syntax (use ->)",
                                highlight = balanced != null,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                3 -> {
                    val search = sessionState.elementSearch
                    var cat by remember { mutableStateOf("All") }
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        UltraTextField(
                            value = search,
                            onValueChange = { q -> onUpdateSession { it.copy(elementSearch = q) } },
                            placeholder = strings.searchElement,
                            leadingIcon = Icons.Outlined.Search,
                        )
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PeriodicTableData.categories.forEach { c ->
                                UltraChip(selected = cat == c, label = c, onClick = { cat = c })
                            }
                        }
                        val filtered = remember(search, cat, isEs) {
                            val q = search.trim().lowercase()
                            PeriodicTableData.all.filter { el ->
                                (cat == "All" || el.category == cat) &&
                                    (q.isEmpty() || el.symbol.lowercase().contains(q) || el.nameEn.lowercase().contains(q) || el.nameEs.lowercase().contains(q) || el.number.toString() == q)
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 86.dp),
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(filtered, key = { it.number }) { el ->
                                val catColor = categoryColor(el.category)
                                Column(
                                    modifier = Modifier
                                        .ultraSurface(
                                            shape = RoundedCornerShape(16.dp),
                                            tier = GlassTier.TIER_1,
                                            borderOverride = catColor.copy(alpha = 0.55f),
                                        )
                                        .clickable { onUpdateSession { it.copy(selectedElement = el) } }
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text("${el.number}", style = MaterialTheme.typography.labelSmall, color = catColor)
                                    Text(el.symbol, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                    Text(if (isEs) el.nameEs else el.nameEn, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("%.2f".format(el.mass), fontFamily = MonoFontFamily, fontSize = 10.sp, color = colors.textTertiary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedElement?.let { el ->
        val catColor = categoryColor(el.category)
        UltraDialog(
            title = "${el.number} · ${el.symbol} — ${if (isEs) el.nameEs else el.nameEn}",
            onDismiss = { onUpdateSession { it.copy(selectedElement = null) } },
            dismissLabel = strings.close,
            confirmLabel = strings.molarMass,
            onConfirm = {
                onUpdateSession { it.copy(formula = el.symbol, tab = 0, selectedElement = null) }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(catColor.copy(alpha = 0.18f))
                        .border(0.75.dp, catColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(el.category, style = MaterialTheme.typography.labelSmall, color = catColor)
                }
                ElementPropRow(strings.atomicMass, "${el.mass} u")
                ElementPropRow(strings.electronConfig, el.electronConfig)
                ElementPropRow("${strings.groupLabel} / ${strings.periodLabel}", "${el.group} · ${el.period}")
                ElementPropRow("State (STP)", el.state)
                el.electronegativity?.let { ElementPropRow(strings.electronegativity, "$it") }
                el.density?.let { ElementPropRow(strings.densityLabel, "$it g/cm³") }
                el.meltingC?.let { ElementPropRow(strings.meltingPoint, "$it °C") }
                el.boilingC?.let { ElementPropRow(strings.boilingPoint, "$it °C") }
            }
        }
    }
}

@Composable
private fun ElementPropRow(label: String, value: String) {
    val colors = LocalUltraColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Text(value, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
    }
}

private fun categoryColor(cat: String): Color = when (cat) {
    "Alkali Metal" -> Color(0xFFFF453A)
    "Alkaline Earth" -> Color(0xFFFF9F0A)
    "Transition Metal" -> Color(0xFF0A84FF)
    "Post-Transition" -> Color(0xFF64D2FF)
    "Metalloid" -> Color(0xFF30D158)
    "Nonmetal" -> Color(0xFFFFD60A)
    "Halogen" -> Color(0xFFBF5AF2)
    "Noble Gas" -> Color(0xFFFF375F)
    "Lanthanide" -> Color(0xFF5E5CE6)
    "Actinide" -> Color(0xFFAC8E68)
    else -> Color(0xFF98989D)
}
