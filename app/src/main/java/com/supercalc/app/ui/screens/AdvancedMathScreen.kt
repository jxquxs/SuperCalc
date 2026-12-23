package com.supercalc.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.supercalc.app.core.engine.AdvancedMathEngine
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.core.model.AngleMode
import com.supercalc.app.core.model.AppLanguage
import com.supercalc.app.ui.MathSessionState
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.MetricTile
import com.supercalc.app.ui.components.PillSegmentRow
import com.supercalc.app.ui.components.PrimaryActionButton
import com.supercalc.app.ui.components.StatusBadge
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily

@Composable
fun AdvancedMathScreen(
    angleMode: AngleMode,
    sessionState: MathSessionState,
    onUpdateSession: ((MathSessionState) -> MathSessionState) -> Unit,
    onSaveHistory: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current
    val isEs = strings.language == AppLanguage.ES

    val tab = sessionState.tab

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        PillSegmentRow(
            items = listOf(if (isEs) "Álgebra" else "Algebra", if (isEs) "Matrices" else "Matrices", if (isEs) "Cálculo" else "Calculus"),
            selectedIndex = tab,
            onSelect = { idx -> onUpdateSession { it.copy(tab = idx) } },
        )

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (!motion.effectiveEnabled) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else fadeIn(tween(200)) togetherWith fadeOut(tween(140))
            },
            label = "math_tab",
        ) { currentTab ->
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                when (currentTab) {
                    0 -> {
                        val qa = sessionState.qa
                        val qb = sessionState.qb
                        val qc = sessionState.qc
                        GlassCard {
                            Text("ax² + bx + c = 0", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleMedium, color = colors.operatorKey)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UltraTextField(qa, { v -> onUpdateSession { it.copy(qa = v) } }, label = "a", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(qb, { v -> onUpdateSession { it.copy(qb = v) } }, label = "b", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(qc, { v -> onUpdateSession { it.copy(qc = v) } }, label = "c", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val sol = AdvancedMathEngine.solveQuadratic(qa.toDoubleOrNull() ?: 0.0, qb.toDoubleOrNull() ?: 0.0, qc.toDoubleOrNull() ?: 0.0, isEs)
                            Spacer(Modifier.height(12.dp))
                            MetricTile(strings.result, sol.headline, highlight = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(12.dp))
                            Text(strings.steps, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Spacer(Modifier.height(6.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceHighlight.copy(alpha = 0.45f))
                                    .padding(12.dp),
                            ) {
                                sol.steps.forEach { Text("• $it", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary) }
                            }
                        }

                        val a1 = sessionState.a1; val b1 = sessionState.b1; val c1 = sessionState.c1
                        val a2 = sessionState.a2; val b2 = sessionState.b2; val c2 = sessionState.c2
                        GlassCard {
                            Text("2×2 System  (a₁x + b₁y = c₁)", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(a1, { v -> onUpdateSession { it.copy(a1 = v) } }, label = "a₁", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(b1, { v -> onUpdateSession { it.copy(b1 = v) } }, label = "b₁", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(c1, { v -> onUpdateSession { it.copy(c1 = v) } }, label = "c₁", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(a2, { v -> onUpdateSession { it.copy(a2 = v) } }, label = "a₂", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(b2, { v -> onUpdateSession { it.copy(b2 = v) } }, label = "b₂", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(c2, { v -> onUpdateSession { it.copy(c2 = v) } }, label = "c₂", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val sys = AdvancedMathEngine.solveSystem2x2(
                                a1.toDoubleOrNull() ?: 0.0, b1.toDoubleOrNull() ?: 0.0, c1.toDoubleOrNull() ?: 0.0,
                                a2.toDoubleOrNull() ?: 0.0, b2.toDoubleOrNull() ?: 0.0, c2.toDoubleOrNull() ?: 0.0, isEs,
                            )
                            Spacer(Modifier.height(12.dp))
                            MetricTile(strings.result, sys.headline, highlight = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            sys.steps.forEach { Text("• $it", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) }
                        }

                        val polyStr = sessionState.polyStr
                        GlassCard {
                            Text(if (isEs) "Raíces polinomiales" else "Polynomial Roots", style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(10.dp))
                            UltraTextField(polyStr, { v -> onUpdateSession { it.copy(polyStr = v) } }, label = "aₙ, …, a₁, a₀", fontFamily = MonoFontFamily)
                            val coeffs = polyStr.split(",").mapNotNull { it.trim().toDoubleOrNull() }
                            val pSol = if (coeffs.size >= 2) AdvancedMathEngine.solvePolynomial(coeffs, isEs) else null
                            if (pSol != null) {
                                Spacer(Modifier.height(12.dp))
                                MetricTile(if (pSol.isApprox) strings.approxNote else strings.result, pSol.headline, highlight = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }

                    1 -> {
                        val m00 = sessionState.m00; val m01 = sessionState.m01
                        val m10 = sessionState.m10; val m11 = sessionState.m11
                        GlassCard {
                            Text("2×2 Matrix A", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UltraTextField(m00, { v -> onUpdateSession { it.copy(m00 = v) } }, label = "a₁₁", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(m01, { v -> onUpdateSession { it.copy(m01 = v) } }, label = "a₁₂", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UltraTextField(m10, { v -> onUpdateSession { it.copy(m10 = v) } }, label = "a₂₁", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(m11, { v -> onUpdateSession { it.copy(m11 = v) } }, label = "a₂₂", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val mat = arrayOf(
                                doubleArrayOf(m00.toDoubleOrNull() ?: 0.0, m01.toDoubleOrNull() ?: 0.0),
                                doubleArrayOf(m10.toDoubleOrNull() ?: 0.0, m11.toDoubleOrNull() ?: 0.0),
                            )
                            val det = AdvancedMathEngine.determinant(mat)
                            val inv = AdvancedMathEngine.inverseMatrix(mat)
                            Spacer(Modifier.height(12.dp))
                            MetricTile("det(A)", strings.formatNumber(det, 5), highlight = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceHighlight.copy(alpha = 0.45f))
                                        .padding(12.dp),
                                ) {
                                    Text("A⁻¹:\n${inv?.let { AdvancedMathEngine.formatMatrix(it) } ?: "Singular"}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceHighlight.copy(alpha = 0.45f))
                                        .padding(12.dp),
                                ) {
                                    Text("Aᵀ:\n${AdvancedMathEngine.formatMatrix(AdvancedMathEngine.transpose(mat))}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                        }

                        val vax = sessionState.vax; val vay = sessionState.vay; val vaz = sessionState.vaz
                        val vbx = sessionState.vbx; val vby = sessionState.vby; val vbz = sessionState.vbz
                        GlassCard {
                            Text("3D Vectors a & b", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(vax, { v -> onUpdateSession { it.copy(vax = v) } }, label = "aₓ", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(vay, { v -> onUpdateSession { it.copy(vay = v) } }, label = "aᵧ", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(vaz, { v -> onUpdateSession { it.copy(vaz = v) } }, label = "a_z", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(vbx, { v -> onUpdateSession { it.copy(vbx = v) } }, label = "bₓ", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(vby, { v -> onUpdateSession { it.copy(vby = v) } }, label = "bᵧ", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(vbz, { v -> onUpdateSession { it.copy(vbz = v) } }, label = "b_z", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val vOps = AdvancedMathEngine.vectorOps(
                                Triple(vax.toDoubleOrNull() ?: 0.0, vay.toDoubleOrNull() ?: 0.0, vaz.toDoubleOrNull() ?: 0.0),
                                Triple(vbx.toDoubleOrNull() ?: 0.0, vby.toDoubleOrNull() ?: 0.0, vbz.toDoubleOrNull() ?: 0.0),
                            )
                            Spacer(Modifier.height(12.dp))
                            vOps.forEach { (k, v) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceHighlight.copy(alpha = 0.4f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(k, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    Text(v, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                }
                            }
                        }
                    }

                    2 -> {
                        val expr = sessionState.expr
                        val x0 = sessionState.x0
                        val aStr = sessionState.aStr
                        val bStr = sessionState.bStr
                        GlassCard {
                            StatusBadge(strings.approxNote, colors.info)
                            Spacer(Modifier.height(12.dp))
                            UltraTextField(expr, { v -> onUpdateSession { it.copy(expr = v) } }, label = "f(x)", fontFamily = MonoFontFamily)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UltraTextField(x0, { v -> onUpdateSession { it.copy(x0 = v) } }, label = "x₀", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(aStr, { v -> onUpdateSession { it.copy(aStr = v) } }, label = "a", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(bStr, { v -> onUpdateSession { it.copy(bStr = v) } }, label = "b", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val xv = x0.toDoubleOrNull() ?: 0.0
                            val av = aStr.toDoubleOrNull() ?: 0.0
                            val bv = bStr.toDoubleOrNull() ?: 1.0
                            val deriv = AdvancedMathEngine.numericalDerivative(expr, xv, AngleMode.RAD)
                            val integ = AdvancedMathEngine.numericalIntegral(expr, av, bv, 200, AngleMode.RAD)
                            val root = AdvancedMathEngine.findRoot(expr, xv, AngleMode.RAD)
                            val limit = AdvancedMathEngine.numericalLimit(expr, xv, AngleMode.RAD)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricTile("f'(x₀)", strings.formatNumber(deriv, 5), Modifier.weight(1f), true)
                                MetricTile("∫ₐᵇ f(x)dx", strings.formatNumber(integ, 5), Modifier.weight(1f), true)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Limit: ${limit.headline}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            Text("Root near x₀: ${root?.let { strings.formatNumber(it, 6) } ?: "—"}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Spacer(Modifier.height(12.dp))
                            PrimaryActionButton(strings.save, Modifier.fillMaxWidth()) {
                                onSaveHistory("∫ $expr [$av,$bv]", strings.formatNumber(integ, 5))
                            }
                        }

                        val sumExpr = sessionState.sumExpr
                        val kStart = sessionState.kStart
                        val kEnd = sessionState.kEnd
                        GlassCard {
                            Text("Summation Σ", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(10.dp))
                            UltraTextField(sumExpr, { v -> onUpdateSession { it.copy(sumExpr = v) } }, label = "Term in k", fontFamily = MonoFontFamily)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UltraTextField(kStart, { v -> onUpdateSession { it.copy(kStart = v) } }, label = "k start", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                                UltraTextField(kEnd, { v -> onUpdateSession { it.copy(kEnd = v) } }, label = "k end", fontFamily = MonoFontFamily, modifier = Modifier.weight(1f))
                            }
                            val sumVal = AdvancedMathEngine.summation(sumExpr, kStart.toIntOrNull() ?: 1, kEnd.toIntOrNull() ?: 10)
                            Spacer(Modifier.height(12.dp))
                            MetricTile("Σ", strings.formatNumber(sumVal, 6), highlight = true, modifier = Modifier.fillMaxWidth())
                        }

                        val odeExpr = sessionState.odeExpr
                        GlassCard {
                            Text("ODE RK4: dy/dx = f(x, y)", fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = colors.operatorKey)
                            Spacer(Modifier.height(10.dp))
                            UltraTextField(odeExpr, { v -> onUpdateSession { it.copy(odeExpr = v) } }, label = "f(x, y), y(0)=1", fontFamily = MonoFontFamily)
                            val pts = remember(odeExpr) { AdvancedMathEngine.solveOdeRk4(odeExpr, 0.0, 1.0, 2.0, 20) }
                            Spacer(Modifier.height(12.dp))
                            SparklineChart(pts.map { it.second }, colors.operatorKey, Modifier.fillMaxWidth().height(92.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("y(2.0) ≈ ${pts.lastOrNull()?.second?.let { strings.formatNumber(it, 5) } ?: "—"}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
