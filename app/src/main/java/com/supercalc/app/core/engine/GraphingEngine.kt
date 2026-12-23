package com.supercalc.app.core.engine

import androidx.compose.ui.graphics.Color
import com.supercalc.app.core.model.AngleMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class GraphMode {
    CARTESIAN,
    PARAMETRIC,
    POLAR,
    IMPLICIT,
    SURFACE_3D,
}

data class GraphFunction(
    val id: String,
    val expression: String,
    val expressionY: String = "sin(t)", // used for parametric y(t)
    val color: Color,
    val visible: Boolean = true,
)

data class GraphAnalysis(
    val roots: List<Double>,
    val extrema: List<Pair<Double, Double>>,
    val intersections: List<Pair<Double, Double>>,
    val areaApprox: Double?,
)

object GraphingEngine {

    fun sampleCartesian(
        expr: String,
        xMin: Double,
        xMax: Double,
        samples: Int,
        angleMode: AngleMode = AngleMode.RAD,
    ): List<Pair<Double, Double>> {
        val out = ArrayList<Pair<Double, Double>>(samples)
        val dx = (xMax - xMin) / samples.coerceAtLeast(1)
        for (i in 0..samples) {
            val x = xMin + i * dx
            val y = ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to x))
            out.add(x to y)
        }
        return out
    }

    fun sampleParametric(
        xExpr: String,
        yExpr: String,
        tMin: Double = 0.0,
        tMax: Double = 2.0 * PI,
        samples: Int = 240,
    ): List<Pair<Double, Double>> {
        val out = ArrayList<Pair<Double, Double>>(samples)
        val dt = (tMax - tMin) / samples.coerceAtLeast(1)
        for (i in 0..samples) {
            val t = tMin + i * dt
            val x = ExpressionEngine.evalDouble(xExpr, AngleMode.RAD, mapOf("t" to t))
            val y = ExpressionEngine.evalDouble(yExpr, AngleMode.RAD, mapOf("t" to t))
            out.add(x to y)
        }
        return out
    }

    fun samplePolar(
        rExpr: String,
        thetaMax: Double = 2.0 * PI,
        samples: Int = 280,
    ): List<Pair<Double, Double>> {
        val out = ArrayList<Pair<Double, Double>>(samples)
        val dt = thetaMax / samples.coerceAtLeast(1)
        for (i in 0..samples) {
            val th = i * dt
            val r = ExpressionEngine.evalDouble(rExpr, AngleMode.RAD, mapOf("t" to th, "x" to th))
            if (r.isFinite()) out.add((r * cos(th)) to (r * sin(th)))
            else out.add(Double.NaN to Double.NaN)
        }
        return out
    }

    /** Returns segments ((x1,y1),(x2,y2)) where f(x,y) = 0 using cell sign-change sampling. */
    fun sampleImplicit(
        expr: String,
        xMin: Double,
        xMax: Double,
        yMin: Double,
        yMax: Double,
        grid: Int = 44,
    ): List<Pair<Double, Double>> {
        val pts = mutableListOf<Pair<Double, Double>>()
        val dx = (xMax - xMin) / grid
        val dy = (yMax - yMin) / grid
        val vals = Array(grid + 1) { r ->
            val y = yMin + r * dy
            DoubleArray(grid + 1) { c ->
                val x = xMin + c * dx
                ExpressionEngine.evalDouble(expr, AngleMode.RAD, mapOf("x" to x, "y" to y))
            }
        }
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val v0 = vals[r][c]
                val v1 = vals[r][c + 1]
                val v2 = vals[r + 1][c]
                val v3 = vals[r + 1][c + 1]
                if (!v0.isFinite() || !v1.isFinite() || !v2.isFinite() || !v3.isFinite()) continue
                val hasPos = v0 > 0 || v1 > 0 || v2 > 0 || v3 > 0
                val hasNeg = v0 < 0 || v1 < 0 || v2 < 0 || v3 < 0
                if (hasPos && hasNeg) {
                    pts.add((xMin + (c + 0.5) * dx) to (yMin + (r + 0.5) * dy))
                }
            }
        }
        return pts
    }

    /** Returns z-value grid for 3D surface z = f(x, y) */
    fun sampleSurface3D(
        expr: String,
        range: Double = 4.0,
        grid: Int = 20,
    ): Array<DoubleArray> {
        val step = (2.0 * range) / grid
        return Array(grid + 1) { r ->
            val y = -range + r * step
            DoubleArray(grid + 1) { c ->
                val x = -range + c * step
                val z = ExpressionEngine.evalDouble(expr, AngleMode.RAD, mapOf("x" to x, "y" to y))
                if (z.isFinite()) z.coerceIn(-range * 3, range * 3) else 0.0
            }
        }
    }

    fun analyze(
        functions: List<GraphFunction>,
        xMin: Double,
        xMax: Double,
        integrateEnabled: Boolean,
        integralA: Double,
        integralB: Double,
    ): GraphAnalysis {
        val active = functions.filter { it.visible && it.expression.isNotBlank() }
        val primary = active.firstOrNull() ?: return GraphAnalysis(emptyList(), emptyList(), emptyList(), null)

        val roots = mutableListOf<Double>()
        val extrema = mutableListOf<Pair<Double, Double>>()
        val samples = 240
        val dx = (xMax - xMin) / samples
        var prevX = xMin
        var prevY = ExpressionEngine.evalDouble(primary.expression, AngleMode.RAD, mapOf("x" to prevX))
        var prevSlope = Double.NaN

        for (i in 1..samples) {
            val x = xMin + i * dx
            val y = ExpressionEngine.evalDouble(primary.expression, AngleMode.RAD, mapOf("x" to x))
            if (prevY.isFinite() && y.isFinite()) {
                if (prevY == 0.0) roots.add(prevX)
                else if (prevY * y < 0.0 && roots.size < 8) {
                    val frac = abs(prevY) / (abs(prevY) + abs(y))
                    roots.add(prevX + frac * dx)
                }
                val slope = y - prevY
                if (prevSlope.isFinite() && prevSlope * slope < 0.0 && extrema.size < 6) {
                    extrema.add(prevX to prevY)
                }
                prevSlope = slope
            }
            prevX = x
            prevY = y
        }

        val intersections = mutableListOf<Pair<Double, Double>>()
        if (active.size >= 2) {
            val f1 = active[0].expression
            val f2 = active[1].expression
            var pDiff = ExpressionEngine.evalDouble(f1, AngleMode.RAD, mapOf("x" to xMin)) -
                ExpressionEngine.evalDouble(f2, AngleMode.RAD, mapOf("x" to xMin))
            for (i in 1..samples) {
                val x = xMin + i * dx
                val y1 = ExpressionEngine.evalDouble(f1, AngleMode.RAD, mapOf("x" to x))
                val y2 = ExpressionEngine.evalDouble(f2, AngleMode.RAD, mapOf("x" to x))
                val d = y1 - y2
                if (pDiff.isFinite() && d.isFinite() && pDiff * d < 0.0 && intersections.size < 6) {
                    val ix = x - dx * (abs(d) / (abs(pDiff) + abs(d)))
                    val iy = ExpressionEngine.evalDouble(f1, AngleMode.RAD, mapOf("x" to ix))
                    if (iy.isFinite()) intersections.add(ix to iy)
                }
                pDiff = d
            }
        }

        val area = if (integrateEnabled && integralA < integralB) {
            AdvancedMathEngine.numericalIntegral(primary.expression, integralA, integralB, 120, AngleMode.RAD)
                .takeIf { it.isFinite() }
        } else null

        return GraphAnalysis(roots, extrema, intersections, area)
    }
}
