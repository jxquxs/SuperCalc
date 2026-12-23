package com.supercalc.app.core.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

data class StatsSummary(
    val count: Int,
    val sum: Double,
    val mean: Double,
    val median: Double,
    val mode: List<Double>,
    val min: Double,
    val max: Double,
    val range: Double,
    val sampleVariance: Double,
    val popVariance: Double,
    val sampleStdDev: Double,
    val popStdDev: Double,
    val q1: Double,
    val q3: Double,
    val iqr: Double,
    val p90: Double,
)

data class LinearRegResult(
    val slope: Double,
    val intercept: Double,
    val r: Double,
    val rSquared: Double,
)

object StatisticsEngine {

    fun parseDataset(text: String): List<Double> =
        text.split(',', ';', ' ', '\n', '\t')
            .mapNotNull { it.trim().toDoubleOrNull() }
            .filter { it.isFinite() }

    fun summarize(raw: List<Double>): StatsSummary? {
        if (raw.isEmpty()) return null
        val sorted = raw.sorted()
        val n = sorted.size
        val sum = sorted.sum()
        val mean = sum / n
        val median = percentile(sorted, 50.0)
        val freq = sorted.groupingBy { "%.6f".format(java.util.Locale.US, it) }.eachCount()
        val maxF = freq.values.maxOrNull() ?: 1
        val mode = if (maxF == 1) emptyList() else freq.filterValues { it == maxF }.keys.mapNotNull { it.toDoubleOrNull() }
        val popVar = sorted.sumOf { (it - mean) * (it - mean) } / n
        val sampleVar = if (n > 1) sorted.sumOf { (it - mean) * (it - mean) } / (n - 1) else 0.0
        val q1 = percentile(sorted, 25.0)
        val q3 = percentile(sorted, 75.0)
        return StatsSummary(
            count = n,
            sum = sum,
            mean = mean,
            median = median,
            mode = mode,
            min = sorted.first(),
            max = sorted.last(),
            range = sorted.last() - sorted.first(),
            sampleVariance = sampleVar,
            popVariance = popVar,
            sampleStdDev = sqrt(sampleVar),
            popStdDev = sqrt(popVar),
            q1 = q1,
            q3 = q3,
            iqr = q3 - q1,
            p90 = percentile(sorted, 90.0),
        )
    }

    fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.isEmpty()) return Double.NaN
        if (sorted.size == 1) return sorted[0]
        val rank = (p.coerceIn(0.0, 100.0) / 100.0) * (sorted.size - 1)
        val lo = rank.toInt()
        val hi = (lo + 1).coerceAtMost(sorted.size - 1)
        val frac = rank - lo
        return sorted[lo] + frac * (sorted[hi] - sorted[lo])
    }

    fun linearRegression(points: List<Pair<Double, Double>>): LinearRegResult? {
        if (points.size < 2) return null
        val n = points.size.toDouble()
        val mx = points.sumOf { it.first } / n
        val my = points.sumOf { it.second } / n
        var sxx = 0.0; var syy = 0.0; var sxy = 0.0
        for ((x, y) in points) {
            sxx += (x - mx) * (x - mx)
            syy += (y - my) * (y - my)
            sxy += (x - mx) * (y - my)
        }
        if (abs(sxx) < 1e-12) return null
        val slope = sxy / sxx
        val intercept = my - slope * mx
        val r = if (syy > 1e-12) sxy / sqrt(sxx * syy) else 0.0
        return LinearRegResult(slope, intercept, r, r * r)
    }

    fun polynomialRegression(points: List<Pair<Double, Double>>, degree: Int = 2): DoubleArray? {
        val d = degree.coerceIn(1, 4)
        if (points.size <= d) return null
        val m = d + 1
        val a = Array(m) { DoubleArray(m + 1) }
        for (i in 0 until m) {
            for (j in 0 until m) {
                a[i][j] = points.sumOf { it.first.pow((i + j).toDouble()) }
            }
            a[i][m] = points.sumOf { it.second * it.first.pow(i.toDouble()) }
        }
        // Gaussian elimination
        for (i in 0 until m) {
            var pivot = i
            for (r in i + 1 until m) if (abs(a[r][i]) > abs(a[pivot][i])) pivot = r
            if (abs(a[pivot][i]) < 1e-12) return null
            val t = a[i]; a[i] = a[pivot]; a[pivot] = t
            val pv = a[i][i]
            for (c in i..m) a[i][c] /= pv
            for (r in 0 until m) {
                if (r != i) {
                    val f = a[r][i]
                    for (c in i..m) a[r][c] -= f * a[i][c]
                }
            }
        }
        return DoubleArray(m) { i -> a[i][m] }
    }

    fun normalPdf(x: Double, mean: Double, sd: Double): Double {
        if (sd <= 0.0) return 0.0
        val z = (x - mean) / sd
        return exp(-0.5 * z * z) / (sd * sqrt(2.0 * PI))
    }

    fun normalCdf(x: Double, mean: Double, sd: Double): Double {
        if (sd <= 0.0) return 0.0
        val z = (x - mean) / (sd * sqrt(2.0))
        return 0.5 * (1.0 + erf(z))
    }

    private fun erf(x: Double): Double {
        val sign = if (x < 0) -1.0 else 1.0
        val ax = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * ax)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-ax * ax)
        return sign * y
    }

    fun binomialPmf(k: Int, n: Int, p: Double): Double {
        if (k < 0 || k > n || p < 0.0 || p > 1.0) return 0.0
        var comb = 1.0
        val r = minOf(k, n - k)
        for (i in 1..r) comb = comb * (n - r + i) / i
        return comb * p.pow(k) * (1.0 - p).pow(n - k)
    }

    fun poissonPmf(k: Int, lambda: Double): Double {
        if (k < 0 || lambda <= 0.0) return 0.0
        var fact = 1.0
        for (i in 2..k) fact *= i
        return exp(-lambda) * lambda.pow(k) / fact
    }

    fun histogram(values: List<Double>, bins: Int = 8): List<Pair<String, Int>> {
        if (values.isEmpty()) return emptyList()
        val lo = values.min()
        val hi = values.max()
        val b = bins.coerceIn(3, 12)
        if (lo == hi) return listOf("%.1f".format(lo) to values.size)
        val width = (hi - lo) / b
        val counts = IntArray(b)
        values.forEach { v ->
            val idx = ((v - lo) / width).toInt().coerceIn(0, b - 1)
            counts[idx]++
        }
        return counts.mapIndexed { i, c -> "%.1f".format(lo + i * width) to c }
    }
}
