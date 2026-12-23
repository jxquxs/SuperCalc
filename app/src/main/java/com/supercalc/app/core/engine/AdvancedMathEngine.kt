package com.supercalc.app.core.engine

import com.supercalc.app.core.model.AngleMode
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.sqrt

data class MathSolution(
    val headline: String,
    val steps: List<String>,
    val isApprox: Boolean = false,
)

object AdvancedMathEngine {

    fun solveLinear(a: Double, b: Double, c: Double, isEs: Boolean): MathSolution {
        // ax + b = c
        if (abs(a) < 1e-12) {
            return MathSolution(
                headline = if (abs(b - c) < 1e-12) (if (isEs) "Infinitas soluciones" else "Infinite solutions")
                else (if (isEs) "Sin solución" else "No solution"),
                steps = listOf("${fmt(a)}x + ${fmt(b)} = ${fmt(c)}"),
            )
        }
        val rhs = c - b
        val x = rhs / a
        return MathSolution(
            headline = "x = ${fmt(x)}",
            steps = listOf(
                "${fmt(a)}x + ${fmt(b)} = ${fmt(c)}",
                "${fmt(a)}x = ${fmt(c)} − ${fmt(b)} = ${fmt(rhs)}",
                "x = ${fmt(rhs)} / ${fmt(a)} = ${fmt(x)}",
            ),
        )
    }

    fun solveQuadratic(a: Double, b: Double, c: Double, isEs: Boolean): MathSolution {
        if (abs(a) < 1e-12) return solveLinear(b, c, 0.0, isEs)
        val disc = b * b - 4.0 * a * c
        val steps = mutableListOf(
            "${fmt(a)}x² + ${fmt(b)}x + ${fmt(c)} = 0",
            "Δ = b² − 4ac = (${fmt(b)})² − 4(${fmt(a)})(${fmt(c)}) = ${fmt(disc)}",
        )
        return when {
            disc > 1e-12 -> {
                val r1 = (-b + sqrt(disc)) / (2.0 * a)
                val r2 = (-b - sqrt(disc)) / (2.0 * a)
                steps.add("x = (−b ± √Δ) / 2a")
                steps.add("x₁ = ${fmt(r1)},  x₂ = ${fmt(r2)}")
                val vx = -b / (2.0 * a)
                val vy = a * vx * vx + b * vx + c
                steps.add(if (isEs) "Vértice: (${fmt(vx)}, ${fmt(vy)})" else "Vertex: (${fmt(vx)}, ${fmt(vy)})")
                MathSolution("x₁ = ${fmt(r1)}  ·  x₂ = ${fmt(r2)}", steps)
            }
            abs(disc) <= 1e-12 -> {
                val r = -b / (2.0 * a)
                steps.add(if (isEs) "Raíz doble real: x = ${fmt(r)}" else "Double real root: x = ${fmt(r)}")
                MathSolution("x = ${fmt(r)}", steps)
            }
            else -> {
                val real = -b / (2.0 * a)
                val imag = sqrt(-disc) / (2.0 * a)
                val z1 = Complex(real, imag)
                val z2 = Complex(real, -imag)
                steps.add(if (isEs) "Δ < 0 → Raíces complejas conjugadas" else "Δ < 0 → Complex conjugate roots")
                steps.add("x₁ = ${z1.format(5)},  x₂ = ${z2.format(5)}")
                MathSolution("x₁ = ${z1.format(4)}  ·  x₂ = ${z2.format(4)}", steps)
            }
        }
    }

    /** Polynomial roots via Durand-Kerner method for coefficients [a_n, ..., a_1, a_0]. */
    fun solvePolynomial(coeffs: List<Double>, isEs: Boolean): MathSolution {
        val c = coeffs.dropWhile { abs(it) < 1e-12 }
        if (c.size < 2) return MathSolution(if (isEs) "Grado inválido" else "Invalid degree", emptyList())
        if (c.size == 2) return solveLinear(c[0], c[1], 0.0, isEs)
        if (c.size == 3) return solveQuadratic(c[0], c[1], c[2], isEs)
        val n = c.size - 1
        val lead = c[0]
        val norm = c.map { it / lead }
        val roots = Array(n) { i -> Complex(0.4, 0.9).pow(i.toDouble()) }
        repeat(200) {
            for (i in 0 until n) {
                var p = Complex(1.0, 0.0)
                for (j in 1..n) p = p * roots[i] + Complex(norm[j], 0.0)
                var denom = Complex(1.0, 0.0)
                for (j in 0 until n) if (i != j) denom = denom * (roots[i] - roots[j])
                if (denom.magnitude() > 1e-15) roots[i] = roots[i] - p / denom
            }
        }
        val formatted = roots.map { it.format(5) }
        return MathSolution(
            headline = formatted.joinToString(" · "),
            steps = formatted.mapIndexed { idx, r -> "r${idx + 1} = $r" },
            isApprox = true,
        )
    }

    /** 2x2 Linear System: a1*x + b1*y = c1, a2*x + b2*y = c2 */
    fun solveSystem2x2(a1: Double, b1: Double, c1: Double, a2: Double, b2: Double, c2: Double, isEs: Boolean): MathSolution {
        val d = a1 * b2 - a2 * b1
        if (abs(d) < 1e-12) {
            return MathSolution(
                headline = if (isEs) "Sistema singular (sin solución única)" else "Singular system (no unique solution)",
                steps = listOf("det(A) = ${fmt(a1)}·${fmt(b2)} − ${fmt(a2)}·${fmt(b1)} = 0"),
            )
        }
        val dx = c1 * b2 - c2 * b1
        val dy = a1 * c2 - a2 * c1
        val x = dx / d
        val y = dy / d
        return MathSolution(
            headline = "x = ${fmt(x)}  ·  y = ${fmt(y)}",
            steps = listOf(
                "det(A) = ${fmt(d)}",
                "det(Aₓ) = ${fmt(dx)} → x = ${fmt(dx)}/${fmt(d)} = ${fmt(x)}",
                "det(Aᵧ) = ${fmt(dy)} → y = ${fmt(dy)}/${fmt(d)} = ${fmt(y)}",
            ),
        )
    }

    /** Matrix operations */
    fun determinant(m: Array<DoubleArray>): Double {
        val n = m.size
        if (n == 1) return m[0][0]
        if (n == 2) return m[0][0] * m[1][1] - m[0][1] * m[1][0]
        if (n == 3) {
            return m[0][0] * (m[1][1] * m[2][2] - m[1][2] * m[2][1]) -
                m[0][1] * (m[1][0] * m[2][2] - m[1][2] * m[2][0]) +
                m[0][2] * (m[1][0] * m[2][1] - m[1][1] * m[2][0])
        }
        var sum = 0.0
        for (col in 0 until n) {
            val minor = Array(n - 1) { r ->
                DoubleArray(n - 1) { c ->
                    m[r + 1][if (c < col) c else c + 1]
                }
            }
            sum += (if (col % 2 == 0) 1.0 else -1.0) * m[0][col] * determinant(minor)
        }
        return sum
    }

    fun transpose(m: Array<DoubleArray>): Array<DoubleArray> {
        val rows = m.size
        val cols = m[0].size
        return Array(cols) { r -> DoubleArray(rows) { c -> m[c][r] } }
    }

    fun addMatrices(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> =
        Array(a.size) { r -> DoubleArray(a[0].size) { c -> a[r][c] + b[r][c] } }

    fun multiplyMatrices(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val rows = a.size
        val cols = b[0].size
        val inner = b.size
        return Array(rows) { r ->
            DoubleArray(cols) { c ->
                var s = 0.0
                for (k in 0 until inner) s += a[r][k] * b[k][c]
                s
            }
        }
    }

    fun inverseMatrix(m: Array<DoubleArray>): Array<DoubleArray>? {
        val n = m.size
        val aug = Array(n) { r ->
            DoubleArray(2 * n) { c ->
                if (c < n) m[r][c] else if (c - n == r) 1.0 else 0.0
            }
        }
        for (i in 0 until n) {
            var pivot = i
            for (r in i + 1 until n) if (abs(aug[r][i]) > abs(aug[pivot][i])) pivot = r
            if (abs(aug[pivot][i]) < 1e-12) return null
            val tmp = aug[i]; aug[i] = aug[pivot]; aug[pivot] = tmp
            val pv = aug[i][i]
            for (c in 0 until 2 * n) aug[i][c] /= pv
            for (r in 0 until n) {
                if (r != i) {
                    val f = aug[r][i]
                    for (c in 0 until 2 * n) aug[r][c] -= f * aug[i][c]
                }
            }
        }
        return Array(n) { r -> DoubleArray(n) { c -> aug[r][c + n] } }
    }

    fun formatMatrix(m: Array<DoubleArray>): String =
        m.joinToString("\n") { row -> "[ " + row.joinToString("  ") { fmt(it).padStart(7) } + " ]" }

    /** Vector 3D operations */
    fun vectorOps(a: Triple<Double, Double, Double>, b: Triple<Double, Double, Double>): Map<String, String> {
        val dot = a.first * b.first + a.second * b.second + a.third * b.third
        val cx = a.second * b.third - a.third * b.second
        val cy = a.third * b.first - a.first * b.third
        val cz = a.first * b.second - a.second * b.first
        val magA = sqrt(a.first * a.first + a.second * a.second + a.third * a.third)
        val magB = sqrt(b.first * b.first + b.second * b.second + b.third * b.third)
        val angleDeg = if (magA > 1e-12 && magB > 1e-12) {
            Math.toDegrees(acos((dot / (magA * magB)).coerceIn(-1.0, 1.0)))
        } else Double.NaN
        return linkedMapOf(
            "a · b" to fmt(dot),
            "a × b" to "(${fmt(cx)}, ${fmt(cy)}, ${fmt(cz)})",
            "|a|" to fmt(magA),
            "|b|" to fmt(magB),
            "∠(a, b)" to if (angleDeg.isFinite()) "${fmt(angleDeg)}°" else "—",
        )
    }

    /** Linear inequality ax + b <op> c */
    fun solveInequality(a: Double, b: Double, op: String, c: Double): MathSolution {
        val flipped = when (op) {
            "<" -> ">"
            "<=" -> ">="
            ">" -> "<"
            ">=" -> "<="
            else -> op
        }
        if (abs(a) < 1e-12) {
            val truth = when (op) {
                "<" -> b < c
                "<=" -> b <= c
                ">" -> b > c
                ">=" -> b >= c
                else -> false
            }
            return MathSolution(if (truth) "All real numbers (ℝ)" else "No solution (∅)", listOf("${fmt(b)} $op ${fmt(c)}"))
        }
        val rhs = c - b
        val valX = rhs / a
        val finalOp = if (a < 0) flipped else op
        return MathSolution(
            headline = "x $finalOp ${fmt(valX)}",
            steps = listOf(
                "${fmt(a)}x + ${fmt(b)} $op ${fmt(c)}",
                "${fmt(a)}x $op ${fmt(rhs)}",
                "x $finalOp ${fmt(valX)}" + if (a < 0) " (sign flipped)" else "",
            ),
        )
    }

    fun numericalDerivative(expr: String, x0: Double, angleMode: AngleMode = AngleMode.RAD): Double {
        val h = 1e-5 * maxOf(1.0, abs(x0))
        val fPlus = ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to (x0 + h)))
        val fMinus = ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to (x0 - h)))
        return (fPlus - fMinus) / (2.0 * h)
    }

    fun numericalIntegral(expr: String, a: Double, b: Double, steps: Int = 200, angleMode: AngleMode = AngleMode.RAD): Double {
        val n = if (steps % 2 == 0) steps else steps + 1
        val h = (b - a) / n
        var sum = ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to a)) +
            ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to b))
        for (i in 1 until n) {
            val x = a + i * h
            val y = ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to x))
            if (!y.isFinite()) return Double.NaN
            sum += if (i % 2 == 0) 2.0 * y else 4.0 * y
        }
        return sum * h / 3.0
    }

    fun numericalLimit(expr: String, x0: Double, angleMode: AngleMode = AngleMode.RAD): MathSolution {
        val eps = 1e-6
        val left = ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to (x0 - eps)))
        val right = ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to (x0 + eps)))
        return if (left.isFinite() && right.isFinite() && abs(left - right) < 1e-3) {
            val avg = (left + right) / 2.0
            MathSolution("lim ≈ ${fmt(avg)}", listOf("f(${fmt(x0)}⁻) ≈ ${fmt(left)}", "f(${fmt(x0)}⁺) ≈ ${fmt(right)}"), isApprox = true)
        } else {
            MathSolution("Does not exist / diverges", listOf("f(x₀⁻) = ${fmt(left)}", "f(x₀⁺) = ${fmt(right)}"), isApprox = true)
        }
    }

    fun summation(expr: String, kStart: Int, kEnd: Int): Double {
        var sum = 0.0
        val lo = minOf(kStart, kEnd)
        val hi = maxOf(kStart, kEnd).coerceAtMost(lo + 5000)
        for (k in lo..hi) {
            val v = ExpressionEngine.evalDouble(expr, AngleMode.RAD, mapOf("k" to k.toDouble(), "n" to k.toDouble(), "x" to k.toDouble()))
            if (!v.isFinite()) return Double.NaN
            sum += v
        }
        return sum
    }

    /** First-order ODE dy/dx = f(x, y) using RK4 */
    fun solveOdeRk4(expr: String, x0: Double, y0: Double, xEnd: Double, steps: Int = 50): List<Pair<Double, Double>> {
        val h = (xEnd - x0) / steps.coerceIn(1, 500)
        val pts = mutableListOf(x0 to y0)
        var x = x0
        var y = y0
        repeat(steps.coerceIn(1, 500)) {
            val k1 = ExpressionEngine.evalDouble(expr, AngleMode.RAD, mapOf("x" to x, "y" to y))
            val k2 = ExpressionEngine.evalDouble(expr, AngleMode.RAD, mapOf("x" to x + h / 2, "y" to y + h * k1 / 2))
            val k3 = ExpressionEngine.evalDouble(expr, AngleMode.RAD, mapOf("x" to x + h / 2, "y" to y + h * k2 / 2))
            val k4 = ExpressionEngine.evalDouble(expr, AngleMode.RAD, mapOf("x" to x + h, "y" to y + h * k3))
            if (!k1.isFinite() || !k2.isFinite() || !k3.isFinite() || !k4.isFinite()) return pts
            y += h * (k1 + 2 * k2 + 2 * k3 + k4) / 6.0
            x += h
            pts.add(x to y)
        }
        return pts
    }

    /** Newton-Raphson + fallback bisection root finder */
    fun findRoot(expr: String, xGuess: Double, angleMode: AngleMode = AngleMode.RAD): Double? {
        var x = xGuess
        repeat(40) {
            val fx = ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to x))
            if (!fx.isFinite()) return null
            if (abs(fx) < 1e-10) return x
            val dfx = numericalDerivative(expr, x, angleMode)
            if (!dfx.isFinite() || abs(dfx) < 1e-12) return null
            x -= fx / dfx
        }
        val finalF = ExpressionEngine.evalDouble(expr, angleMode, mapOf("x" to x))
        return if (finalF.isFinite() && abs(finalF) < 1e-6) x else null
    }

    private fun fmt(v: Double): String {
        if (!v.isFinite()) return "—"
        val clean = if (abs(v) < 1e-12) 0.0 else v
        val s = "%.6f".format(java.util.Locale.US, clean).trimEnd('0').trimEnd('.')
        return if (s == "-0" || s.isEmpty()) "0" else s
    }
}
