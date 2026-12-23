package com.supercalc.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.supercalc.app.core.engine.FinanceCalcEngine
import com.supercalc.app.core.engine.FinanceCalcType
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.core.model.AppLanguage
import com.supercalc.app.data.local.MarketCacheEntity
import com.supercalc.app.data.network.MarketRefreshResult
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.MetricTile
import com.supercalc.app.ui.components.PrimaryActionButton
import com.supercalc.app.ui.components.StatusBadge
import com.supercalc.app.ui.components.UltraChip
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily

@Composable
fun FinanceMarketsScreen(
    quotes: List<MarketCacheEntity>,
    isRefreshing: Boolean,
    marketStatus: MarketRefreshResult?,
    fxHistory: List<Pair<String, Double>>,
    hasMetalsKey: Boolean,
    sessionState: com.supercalc.app.ui.FinanceSessionState,
    onUpdateSession: ((com.supercalc.app.ui.FinanceSessionState) -> com.supercalc.app.ui.FinanceSessionState) -> Unit,
    onRefresh: () -> Unit,
    onLoadFxHistory: (String, String) -> Unit,
    onOpenSettings: () -> Unit,
    onPinWorkspace: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current
    val isEs = strings.language == AppLanguage.ES

    val tab = sessionState.tab
    val calcType = sessionState.calcType
    val fxAmount = sessionState.fxAmount
    val fxFrom = sessionState.fxFrom
    val fxTo = sessionState.fxTo
    val fxFeePct = sessionState.fxFeePct
    val customRateStr = sessionState.customRateStr
    val metalUnitIdx = sessionState.metalUnitIdx

    LaunchedEffect(tab) {
        if (tab in 1..3 && quotes.isEmpty()) onRefresh()
    }
    LaunchedEffect(fxFrom, fxTo, tab) {
        if (tab == 1) onLoadFxHistory(fxFrom, fxTo)
    }

    val spinDeg = if (isRefreshing) {
        val tr = rememberInfiniteTransition(label = "mkt_spin")
        val deg by tr.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "spin_deg",
        )
        deg
    } else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                strings.calculatorsTab,
                strings.currencyTab,
                strings.cryptoTab,
                strings.metalsTab,
                strings.commoditiesTab,
            ).forEachIndexed { idx, label ->
                UltraChip(selected = tab == idx, label = label, onClick = { onUpdateSession { it.copy(tab = idx) } })
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.operatorKey.copy(alpha = 0.16f))
                    .clickable(enabled = !isRefreshing, onClick = onRefresh),
            ) {
                Icon(
                    Icons.Outlined.Refresh,
                    contentDescription = strings.refresh,
                    tint = colors.operatorKey,
                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = spinDeg },
                )
            }
        }

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (!motion.effectiveEnabled) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else fadeIn(tween(200)) togetherWith fadeOut(tween(140))
            },
            label = "fin_tab",
        ) { currentTab ->
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                when (currentTab) {
                    0 -> {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FinanceCalcType.entries.forEach { t ->
                                UltraChip(selected = calcType == t, label = if (isEs) t.titleEs else t.titleEn, onClick = { onUpdateSession { it.copy(calcType = t) } })
                            }
                        }
                        val defaults = listOf(
                            if (calcType == FinanceCalcType.LOAN) "250000" else "10000",
                            if (calcType == FinanceCalcType.PERCENT) "15" else "6.5",
                            if (calcType == FinanceCalcType.LOAN) "30" else "10",
                            if (calcType == FinanceCalcType.COMPOUND) "12" else "500",
                        )
                        val saved = sessionState.calcInputs[calcType.name] ?: defaults
                        val a = saved.getOrElse(0) { defaults[0] }
                        val b = saved.getOrElse(1) { defaults[1] }
                        val c = saved.getOrElse(2) { defaults[2] }
                        val d = saved.getOrElse(3) { defaults[3] }

                        fun setField(index: Int, value: String) {
                            val updated = saved.toMutableList()
                            while (updated.size < 4) updated.add(defaults[updated.size])
                            updated[index] = value
                            onUpdateSession { it.copy(calcInputs = it.calcInputs + (calcType.name to updated)) }
                        }

                        GlassCard {
                            Text(if (isEs) calcType.titleEs else calcType.titleEn, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            Spacer(Modifier.height(14.dp))
                            val fields = when (calcType) {
                                FinanceCalcType.COMPOUND -> listOf("Principal" to a, "Annual Rate %" to b, "Years" to c, "Compounds / Yr" to d)
                                FinanceCalcType.SIMPLE -> listOf("Principal" to a, "Annual Rate %" to b, "Years" to c)
                                FinanceCalcType.LOAN -> listOf("Loan / Mortgage Amount" to a, "APR %" to b, "Years" to c)
                                FinanceCalcType.INVESTMENT -> listOf("Initial Amount" to a, "Annual Return %" to b, "Years" to c, "Monthly Deposit" to d)
                                FinanceCalcType.INFLATION -> listOf("Current Amount" to a, "Annual Inflation %" to b, "Years" to c)
                                FinanceCalcType.PERCENT -> listOf("Base Value" to a, "Percentage %" to b)
                                FinanceCalcType.DISCOUNT -> listOf("Original Price" to a, "Discount %" to b, "Tax %" to c)
                                FinanceCalcType.TAX -> listOf("Amount" to a, "Tax Rate %" to b)
                                FinanceCalcType.MARGIN -> listOf("Cost" to a, "Sell Price" to b)
                                FinanceCalcType.PROFIT_LOSS -> listOf("Buy Price" to a, "Sell Price" to b, "Quantity" to c)
                                FinanceCalcType.ROI -> listOf("Invested" to a, "Returned" to b, "Years" to c)
                                FinanceCalcType.FX_PROFIT -> listOf("Base Amount" to a, "Entry Rate" to b, "Exit Rate" to c, "Fee %" to d)
                            }
                            fields.forEachIndexed { idx, (label, value) ->
                                UltraTextField(
                                    value = value,
                                    onValueChange = { setField(idx, it) },
                                    label = label,
                                    fontFamily = MonoFontFamily,
                                    modifier = Modifier.padding(bottom = 12.dp),
                                )
                            }
                            val av = a.toDoubleOrNull() ?: 0.0
                            val bv = b.toDoubleOrNull() ?: 0.0
                            val cv = c.toDoubleOrNull() ?: 0.0
                            val dv = d.toDoubleOrNull() ?: 0.0
                            val metrics = when (calcType) {
                                FinanceCalcType.COMPOUND -> FinanceCalcEngine.compoundInterest(av, bv, cv, dv.toInt().coerceAtLeast(1))
                                FinanceCalcType.SIMPLE -> FinanceCalcEngine.simpleInterest(av, bv, cv)
                                FinanceCalcType.LOAN -> FinanceCalcEngine.loanPayment(av, bv, cv)
                                FinanceCalcType.INVESTMENT -> FinanceCalcEngine.investmentGrowth(av, dv, bv, cv)
                                FinanceCalcType.INFLATION -> FinanceCalcEngine.inflation(av, bv, cv)
                                FinanceCalcType.PERCENT -> FinanceCalcEngine.percentage(av, bv)
                                FinanceCalcType.DISCOUNT -> FinanceCalcEngine.discount(av, bv, cv)
                                FinanceCalcType.TAX -> FinanceCalcEngine.tax(av, bv)
                                FinanceCalcType.MARGIN -> FinanceCalcEngine.margin(av, bv)
                                FinanceCalcType.PROFIT_LOSS -> FinanceCalcEngine.profitLoss(av, bv, cv)
                                FinanceCalcType.ROI -> FinanceCalcEngine.roi(av, bv, cv)
                                FinanceCalcType.FX_PROFIT -> FinanceCalcEngine.fxProfit(av, bv, cv, dv)
                            }
                            Spacer(Modifier.height(6.dp))
                            metrics.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { m ->
                                        MetricTile(m.label, m.value, Modifier.weight(1f), m.highlight)
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                            metrics.firstOrNull()?.let { lead ->
                                PrimaryActionButton(strings.workspace, Modifier.fillMaxWidth()) {
                                    onPinWorkspace(if (isEs) calcType.titleEs else calcType.titleEn, lead.value)
                                }
                            }
                        }
                    }

                    1 -> {
                        val fxQuotes = quotes.filter { it.category == "fx" }
                        if (fxQuotes.isEmpty()) {
                            GlassCard {
                                Text(
                                    if (isRefreshing) "Loading ECB reference rates from Frankfurter..." else "Tap Refresh to fetch free public FX rates from Frankfurter (api.frankfurter.dev).",
                                    color = colors.textSecondary,
                                )
                                Spacer(Modifier.height(10.dp))
                                PrimaryActionButton(strings.refresh, icon = Icons.Outlined.Refresh, onClick = onRefresh)
                            }
                        } else {
                            val sample = fxQuotes.first()
                            val rateMap = fxQuotes.associate { it.symbol to it.price }
                            val rFrom = rateMap[fxFrom] ?: 1.0
                            val rTo = rateMap[fxTo] ?: 1.0
                            val effectiveRate = customRateStr.toDoubleOrNull()?.takeIf { it > 0 } ?: (rTo / rFrom)
                            val amt = fxAmount.toDoubleOrNull() ?: 0.0
                            val fee = fxFeePct.toDoubleOrNull() ?: 0.0
                            val finalAmt = amt * effectiveRate * (1.0 - fee / 100.0)

                            GlassCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(strings.delayedIndicative, colors.warning, Icons.Outlined.Info)
                                    Text(strings.formatTimestamp(sample.fetchedAtEpochMs, sample.timeZoneId), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("${strings.sourceLabel}: ${sample.source}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                Spacer(Modifier.height(14.dp))
                                UltraTextField(
                                    value = fxAmount,
                                    onValueChange = { v -> onUpdateSession { it.copy(fxAmount = v) } },
                                    label = fxFrom,
                                    fontFamily = MonoFontFamily,
                                    testTag = "fx_amount_input",
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("USD", "EUR", "GBP", "JPY", "CHF", "CAD", "AUD", "CNY", "MXN", "PAB").forEach { code ->
                                        UltraChip(selected = fxFrom == code, label = code, onClick = { onUpdateSession { it.copy(fxFrom = code) } })
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("USD", "EUR", "GBP", "JPY", "CHF", "CAD", "AUD", "CNY", "MXN", "PAB").forEach { code ->
                                        UltraChip(selected = fxTo == code, label = code, onClick = { onUpdateSession { it.copy(fxTo = code) } })
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    UltraTextField(fxFeePct, { v -> onUpdateSession { it.copy(fxFeePct = v) } }, label = strings.conversionFee, fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                    UltraTextField(customRateStr, { v -> onUpdateSession { it.copy(customRateStr = v) } }, label = strings.customRate, fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(14.dp))
                                MetricTile(
                                    label = "1 $fxFrom = %.5f $fxTo".format(effectiveRate),
                                    value = strings.formatCurrency(finalAmt, fxTo),
                                    highlight = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (fxFrom == "PAB" || fxTo == "PAB") {
                                    Spacer(Modifier.height(6.dp))
                                    StatusBadge(strings.peggedReference, colors.info)
                                }
                                if (fxHistory.size >= 2) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("30-Day Trend ($fxFrom/$fxTo)", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    SparklineChart(values = fxHistory.map { it.second }, lineColor = colors.operatorKey, modifier = Modifier.fillMaxWidth().height(92.dp).padding(top = 6.dp))
                                }
                            }

                            GlassCard(padding = 14.dp) {
                                Text(strings.currencyTab, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Spacer(Modifier.height(8.dp))
                                fxQuotes.take(12).forEach { q ->
                                    val valInQ = amt * ((rateMap[q.symbol] ?: 1.0) / rFrom)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.surfaceHighlight.copy(alpha = 0.4f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(q.symbol, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                            Text(q.displayName, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                        Text(strings.formatCurrency(valInQ, q.symbol), fontFamily = MonoFontFamily, color = colors.textPrimary)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        val crypto = quotes.filter { it.category == "crypto" }
                        if (crypto.isEmpty()) {
                            GlassCard {
                                Text(
                                    marketStatus?.errorNote ?: "Tap Refresh to fetch public crypto spot prices (CoinGecko / Coinbase public API).",
                                    color = colors.textSecondary,
                                )
                                Spacer(Modifier.height(10.dp))
                                PrimaryActionButton(strings.refresh, icon = Icons.Outlined.Refresh, onClick = onRefresh)
                            }
                        } else {
                            crypto.forEach { q ->
                                val changeColor = if (q.change24hPct >= 0) colors.positive else colors.negative
                                GlassCard(padding = 14.dp) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("${q.displayName} (${q.symbol})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                            Text("${strings.sourceLabel}: ${q.source}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                        }
                                        StatusBadge(strings.liveLabel, colors.positive)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                                        Text("$%,.2f".format(q.price), style = MaterialTheme.typography.headlineSmall, fontFamily = MonoFontFamily, color = colors.textPrimary)
                                        StatusBadge("%+.2f%% (24h)".format(q.change24hPct), changeColor)
                                    }
                                    val spark = q.historyCsv.split(",").mapNotNull { it.toDoubleOrNull() }
                                    if (spark.size >= 2) {
                                        SparklineChart(spark, changeColor, Modifier.fillMaxWidth().height(60.dp).padding(vertical = 8.dp))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        q.high24h?.let { Text("${strings.high24h}: $%,.2f".format(it), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) }
                                        q.low24h?.let { Text("${strings.low24h}: $%,.2f".format(it), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        q.marketCap?.let { Text("${strings.marketCap}: $${formatCompact(it)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) }
                                        Text("${strings.updatedLabel}: ${strings.formatTimestamp(q.fetchedAtEpochMs, q.timeZoneId)}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        val metals = quotes.filter { it.category == "metal" }
                        if (!hasMetalsKey || metals.isEmpty()) {
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(colors.warning.copy(alpha = 0.18f)),
                                    ) {
                                        Icon(Icons.Outlined.Key, contentDescription = null, tint = colors.warning, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(strings.apiKeyRequired, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Precious metals spot quotes (Gold XAU, Silver XAG, Platinum XPT, Palladium XPD) are never simulated. Add your own metals.dev API key securely in Settings to load real prices.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                                Spacer(Modifier.height(12.dp))
                                PrimaryActionButton(strings.configureInSettings, icon = Icons.Outlined.Key, onClick = onOpenSettings, modifier = Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf(strings.perOunce, strings.perGram, strings.perKg).forEachIndexed { idx, label ->
                                    UltraChip(selected = metalUnitIdx == idx, label = label, onClick = { onUpdateSession { it.copy(metalUnitIdx = idx) } })
                                }
                            }
                            metals.forEach { m ->
                                val divisor = when (metalUnitIdx) { 1 -> 31.1034768; 2 -> 0.0311034768; else -> 1.0 }
                                val price = m.price / divisor
                                GlassCard(padding = 14.dp) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${m.displayName} (${m.symbol})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        StatusBadge(strings.liveLabel, colors.positive)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text("$%,.2f".format(price), style = MaterialTheme.typography.headlineSmall, fontFamily = MonoFontFamily, color = colors.operatorKey)
                                    Text("${strings.sourceLabel}: ${m.source} · ${strings.formatTimestamp(m.fetchedAtEpochMs, m.timeZoneId)}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }

                    4 -> {
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(colors.info.copy(alpha = 0.18f)),
                                ) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.info, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(strings.commoditiesTab, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Live quotes for Crude Oil (WTI/Brent), Natural Gas, Copper, Aluminum, and Agricultural futures require a licensed commercial market-data subscription (e.g., Commodities-API, Alpha Vantage, Twelve Data). No prices are fabricated here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            Spacer(Modifier.height(8.dp))
                            StatusBadge(strings.apiKeyRequired, colors.warning)
                            Spacer(Modifier.height(12.dp))
                            PrimaryActionButton(strings.configureInSettings, onClick = onOpenSettings, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        GlassCard(padding = 12.dp) {
            Text(strings.noTradeDisclaimer, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(Modifier.height(4.dp))
            Text(strings.paidApiNotice, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SparklineChart(values: List<Double>, lineColor: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val span = (max - min).takeIf { it > 1e-12 } ?: 1.0
        val linePath = Path()
        val fillPath = Path()
        values.forEachIndexed { i, v ->
            val x = (i.toFloat() / (values.size - 1)) * size.width
            val y = size.height - ((v - min) / span).toFloat() * (size.height * 0.82f) - size.height * 0.09f
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()
        drawPath(
            fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)),
        )
        drawPath(linePath, lineColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
    }
}

private fun formatCompact(v: Double): String = when {
    v >= 1e12 -> "%.2fT".format(v / 1e12)
    v >= 1e9 -> "%.2fB".format(v / 1e9)
    v >= 1e6 -> "%.2fM".format(v / 1e6)
    else -> "%,.0f".format(v)
}
