package com.supercalc.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.supercalc.app.core.engine.StatisticsEngine
import com.supercalc.app.core.export.ExportManager
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.ui.StatsSessionState
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.MetricTile
import com.supercalc.app.ui.components.PillSegmentRow
import com.supercalc.app.ui.components.PrimaryActionButton
import com.supercalc.app.ui.components.UltraChip
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.theme.GraphSeriesColors
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily
import kotlin.random.Random

@Composable
fun StatisticsScreen(
    sessionState: StatsSessionState,
    onUpdateSession: ((StatsSessionState) -> StatsSessionState) -> Unit,
    onSaveHistory: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current
    val context = LocalContext.current

    val tab = sessionState.tab
    val rawData = sessionState.rawData
    val xyData = sessionState.xyData
    val chartKind = sessionState.chartKind

    val dataset = remember(rawData) { StatisticsEngine.parseDataset(rawData) }
    val summary = remember(dataset) { StatisticsEngine.summarize(dataset) }
    val xyPoints = remember(xyData) {
        xyData.split(";").mapNotNull { pair ->
            val p = pair.split(",").mapNotNull { it.trim().toDoubleOrNull() }
            if (p.size == 2) p[0] to p[1] else null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        PillSegmentRow(
            items = listOf(strings.summaryStats, strings.regression, strings.distributions, strings.chartsTab),
            selectedIndex = tab,
            onSelect = { idx -> onUpdateSession { it.copy(tab = idx) } },
        )

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (!motion.effectiveEnabled) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else fadeIn(tween(200)) togetherWith fadeOut(tween(140))
            },
            label = "stats_tab",
        ) { currentTab ->
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                when (currentTab) {
                    0 -> {
                        GlassCard {
                            UltraTextField(
                                value = rawData,
                                onValueChange = { v -> onUpdateSession { it.copy(rawData = v) } },
                                label = strings.enterNumbersHint,
                                singleLine = false,
                                minLines = 2,
                                maxLines = 4,
                                fontFamily = MonoFontFamily,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrimaryActionButton(strings.randomGen, Modifier.weight(1f), Icons.Outlined.Casino) {
                                    val generated = (1..12).map { Random.nextInt(1, 100) }.joinToString(", ")
                                    onUpdateSession { it.copy(rawData = generated) }
                                }
                                PrimaryActionButton(strings.exportCsv, Modifier.weight(1f), Icons.Outlined.Share) {
                                    val csv = "index,value\n" + dataset.mapIndexed { i, v -> "${i + 1},$v" }.joinToString("\n")
                                    ExportManager.shareTextFile(context, "statistics_data.csv", csv, "text/csv")
                                }
                            }
                        }
                        summary?.let { s ->
                            GlassCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricTile(strings.mean, strings.formatNumber(s.mean, 4), Modifier.weight(1f), true)
                                    MetricTile(strings.median, strings.formatNumber(s.median, 4), Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricTile(strings.stdDev, strings.formatNumber(s.sampleStdDev, 4), Modifier.weight(1f))
                                    MetricTile(strings.variance, strings.formatNumber(s.sampleVariance, 4), Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricTile(strings.range, "${strings.formatNumber(s.range, 3)} (${strings.formatNumber(s.min, 2)}–${strings.formatNumber(s.max, 2)})", Modifier.weight(1f))
                                    MetricTile(strings.mode, if (s.mode.isEmpty()) "—" else s.mode.joinToString { strings.formatNumber(it, 2) }, Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(8.dp))
                                MetricTile(
                                    strings.quartiles,
                                    "Q1=${strings.formatNumber(s.q1, 2)} · Q2=${strings.formatNumber(s.median, 2)} · Q3=${strings.formatNumber(s.q3, 2)} · IQR=${strings.formatNumber(s.iqr, 2)} · P90=${strings.formatNumber(s.p90, 2)}",
                                    Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(10.dp))
                                PrimaryActionButton(strings.save, Modifier.fillMaxWidth()) {
                                    onSaveHistory("Stats (n=${s.count})", "μ=${strings.formatNumber(s.mean, 3)}, σ=${strings.formatNumber(s.sampleStdDev, 3)}")
                                }
                            }
                        }
                    }

                    1 -> {
                        GlassCard {
                            UltraTextField(
                                value = xyData,
                                onValueChange = { v -> onUpdateSession { it.copy(xyData = v) } },
                                label = "x,y; x,y; ...",
                                singleLine = false,
                                minLines = 2,
                                maxLines = 4,
                                fontFamily = MonoFontFamily,
                            )
                            val lin = remember(xyPoints) { StatisticsEngine.linearRegression(xyPoints) }
                            val poly = remember(xyPoints) { StatisticsEngine.polynomialRegression(xyPoints, 2) }
                            Spacer(Modifier.height(10.dp))
                            lin?.let { lr ->
                                MetricTile("Linear Fit", "y = %.3fx + %.3f".format(lr.slope, lr.intercept), Modifier.fillMaxWidth(), true)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricTile("r (corr)", "%.4f".format(lr.r), Modifier.weight(1f))
                                    MetricTile("R²", "%.4f".format(lr.rSquared), Modifier.weight(1f))
                                }
                            }
                            poly?.let { p ->
                                Spacer(Modifier.height(10.dp))
                                Text("Quadratic: y = %.3f + %.3fx + %.3fx²".format(p[0], p[1], p[2]), fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }

                    2 -> {
                        var normX by remember { mutableStateOf("1.5") }
                        var normMean by remember { mutableStateOf("0") }
                        var normSd by remember { mutableStateOf("1") }
                        GlassCard {
                            Text("Normal Distribution N(μ, σ)", style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                UltraTextField(normX, { normX = it }, label = "x", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(normMean, { normMean = it }, label = "μ", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(normSd, { normSd = it }, label = "σ", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val pdf = StatisticsEngine.normalPdf(normX.toDoubleOrNull() ?: 0.0, normMean.toDoubleOrNull() ?: 0.0, (normSd.toDoubleOrNull() ?: 1.0).coerceAtLeast(1e-6))
                            val cdf = StatisticsEngine.normalCdf(normX.toDoubleOrNull() ?: 0.0, normMean.toDoubleOrNull() ?: 0.0, (normSd.toDoubleOrNull() ?: 1.0).coerceAtLeast(1e-6))
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile("PDF f(x)", "%.5f".format(pdf), Modifier.weight(1f))
                                MetricTile("CDF P(X≤x)", "%.5f".format(cdf), Modifier.weight(1f), true)
                            }
                        }

                        var binN by remember { mutableStateOf("10") }; var binK by remember { mutableStateOf("4") }; var binP by remember { mutableStateOf("0.5") }
                        GlassCard {
                            Text("Binomial B(n, p)", style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                UltraTextField(binN, { binN = it }, label = "n", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(binK, { binK = it }, label = "k", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(binP, { binP = it }, label = "p", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val pmf = StatisticsEngine.binomialPmf(binK.toIntOrNull() ?: 0, binN.toIntOrNull() ?: 1, binP.toDoubleOrNull() ?: 0.5)
                            Spacer(Modifier.height(10.dp))
                            MetricTile("P(X = k)", "%.5f".format(pmf), Modifier.fillMaxWidth(), true)
                        }

                        var poisL by remember { mutableStateOf("4") }; var poisK by remember { mutableStateOf("3") }
                        GlassCard {
                            Text("Poisson(λ)", style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(poisL, { poisL = it }, label = "λ", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(poisK, { poisK = it }, label = "k", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val p = StatisticsEngine.poissonPmf(poisK.toIntOrNull() ?: 0, poisL.toDoubleOrNull() ?: 1.0)
                            Spacer(Modifier.height(10.dp))
                            MetricTile("P(X = k)", "%.5f".format(p), Modifier.fillMaxWidth(), true)
                        }
                    }

                    3 -> {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("Histogram", "Box Plot", "Scatter", "Donut", "Normal").forEachIndexed { i, lbl ->
                                UltraChip(selected = chartKind == i, label = lbl, onClick = { onUpdateSession { it.copy(chartKind = i) } })
                            }
                        }
                        GlassCard {
                            val accent = colors.operatorKey
                            val muted = colors.textSecondary
                            val medianStrokeCol = if (colors.isDark) Color.White else colors.textPrimary
                            when (chartKind) {
                                0 -> {
                                    val bins = remember(dataset) { StatisticsEngine.histogram(dataset, 7) }
                                    Canvas(modifier = Modifier.fillMaxWidth().height(230.dp)) {
                                        if (bins.isEmpty()) return@Canvas
                                        val maxC = (bins.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                                        val bw = size.width / bins.size
                                        bins.forEachIndexed { i, (_, c) ->
                                            val bh = (c.toFloat() / maxC) * (size.height - 20f)
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.45f))),
                                                topLeft = Offset(i * bw + 8f, size.height - bh),
                                                size = Size((bw - 16f).coerceAtLeast(6f), bh),
                                                cornerRadius = CornerRadius(14f, 14f),
                                            )
                                        }
                                    }
                                }
                                1 -> {
                                    summary?.let { s ->
                                        Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                                            val span = (s.max - s.min).takeIf { it > 1e-6 } ?: 1.0
                                            fun xOf(v: Double) = (((v - s.min) / span) * (size.width - 64f) + 32f).toFloat()
                                            val cy = size.height / 2f
                                            drawLine(muted, Offset(xOf(s.min), cy), Offset(xOf(s.max), cy), 4f, cap = StrokeCap.Round)
                                            drawRoundRect(accent.copy(alpha = 0.28f), Offset(xOf(s.q1), cy - 38f), Size(xOf(s.q3) - xOf(s.q1), 76f), CornerRadius(14f, 14f))
                                            drawRoundRect(accent, Offset(xOf(s.q1), cy - 38f), Size(xOf(s.q3) - xOf(s.q1), 76f), CornerRadius(14f, 14f), style = Stroke(4f))
                                            drawLine(medianStrokeCol, Offset(xOf(s.median), cy - 36f), Offset(xOf(s.median), cy + 36f), 5.5f, cap = StrokeCap.Round)
                                            drawLine(muted, Offset(xOf(s.min), cy - 18f), Offset(xOf(s.min), cy + 18f), 4f, cap = StrokeCap.Round)
                                            drawLine(muted, Offset(xOf(s.max), cy - 18f), Offset(xOf(s.max), cy + 18f), 4f, cap = StrokeCap.Round)
                                        }
                                    }
                                }
                                2 -> {
                                    Canvas(modifier = Modifier.fillMaxWidth().height(230.dp)) {
                                        if (xyPoints.size < 2) return@Canvas
                                        val xMin = xyPoints.minOf { it.first }; val xMax = xyPoints.maxOf { it.first }
                                        val yMin = xyPoints.minOf { it.second }; val yMax = xyPoints.maxOf { it.second }
                                        val xs = (xMax - xMin).takeIf { it > 1e-6 } ?: 1.0
                                        val ys = (yMax - yMin).takeIf { it > 1e-6 } ?: 1.0
                                        fun toO(p: Pair<Double, Double>) = Offset(
                                            ((p.first - xMin) / xs * (size.width - 44f) + 22f).toFloat(),
                                            (size.height - (p.second - yMin) / ys * (size.height - 44f) - 22f).toFloat(),
                                        )
                                        StatisticsEngine.linearRegression(xyPoints)?.let { lr ->
                                            val p1 = xMin to (lr.slope * xMin + lr.intercept)
                                            val p2 = xMax to (lr.slope * xMax + lr.intercept)
                                            drawLine(Color(0xFF0A84FF), toO(p1), toO(p2), 4.5f, cap = StrokeCap.Round)
                                        }
                                        xyPoints.forEach {
                                            drawCircle(accent.copy(alpha = 0.25f), 16f, toO(it))
                                            drawCircle(accent, 9f, toO(it))
                                        }
                                    }
                                }
                                3 -> {
                                    val slices = dataset.take(6).map { kotlin.math.abs(it) }
                                    val total = slices.sum().takeIf { it > 0 } ?: 1.0
                                    Canvas(modifier = Modifier.fillMaxWidth().height(230.dp)) {
                                        var start = -90f
                                        val dim = minOf(size.width, size.height) * 0.72f
                                        val left = (size.width - dim) / 2f
                                        val top = (size.height - dim) / 2f
                                        slices.forEachIndexed { i, v ->
                                            val sweep = (v / total * 360.0).toFloat()
                                            drawArc(
                                                GraphSeriesColors[i % GraphSeriesColors.size],
                                                start,
                                                (sweep - 3f).coerceAtLeast(1f),
                                                false,
                                                Offset(left, top),
                                                Size(dim, dim),
                                                style = Stroke(width = 40f, cap = StrokeCap.Round),
                                            )
                                            start += sweep
                                        }
                                    }
                                }
                                4 -> {
                                    val pts = (-40..40).map { StatisticsEngine.normalPdf(it / 10.0, 0.0, 1.0) }
                                    Canvas(modifier = Modifier.fillMaxWidth().height(220.dp)) {
                                        val maxY = pts.max().coerceAtLeast(0.01)
                                        val line = Path()
                                        val fill = Path()
                                        pts.forEachIndexed { i, y ->
                                            val px = i.toFloat() / (pts.size - 1) * size.width
                                            val py = size.height - (y / maxY).toFloat() * (size.height - 24f) - 10f
                                            if (i == 0) {
                                                line.moveTo(px, py)
                                                fill.moveTo(px, size.height)
                                                fill.lineTo(px, py)
                                            } else {
                                                line.lineTo(px, py)
                                                fill.lineTo(px, py)
                                            }
                                        }
                                        fill.lineTo(size.width, size.height)
                                        fill.close()
                                        drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent)))
                                        drawPath(line, accent, style = Stroke(4.5f, cap = StrokeCap.Round))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
