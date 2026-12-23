package com.supercalc.app.core.engine

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

data class ElementBreakdown(
    val symbol: String,
    val count: Int,
    val atomicMass: Double,
    val subtotalMass: Double,
    val percent: Double,
)

data class MolarMassResult(
    val formula: String,
    val totalMass: Double,
    val breakdown: List<ElementBreakdown>,
)

object ChemistryEngine {
    const val R_LATM = 0.082057366 // L·atm/(mol·K)
    const val R_SI = 8.314462618 // J/(mol·K)

    fun parseFormulaCounts(formula: String): Map<String, Int>? {
        val clean = formula.trim().replace(" ", "")
        if (clean.isEmpty()) return null
        val stack = ArrayDeque<MutableMap<String, Int>>()
        stack.addLast(mutableMapOf())
        var i = 0
        while (i < clean.length) {
            val ch = clean[i]
            when {
                ch == '(' || ch == '[' -> {
                    stack.addLast(mutableMapOf())
                    i++
                }
                ch == ')' || ch == ']' -> {
                    if (stack.size < 2) return null
                    i++
                    val numStart = i
                    while (i < clean.length && clean[i].isDigit()) i++
                    val mult = if (numStart == i) 1 else clean.substring(numStart, i).toIntOrNull() ?: return null
                    val top = stack.removeLast()
                    val parent = stack.last()
                    top.forEach { (sym, cnt) -> parent[sym] = (parent[sym] ?: 0) + cnt * mult }
                }
                ch.isUpperCase() -> {
                    val start = i
                    i++
                    while (i < clean.length && clean[i].isLowerCase()) i++
                    val sym = clean.substring(start, i)
                    if (!PeriodicTableData.bySymbol.containsKey(sym)) return null
                    val numStart = i
                    while (i < clean.length && clean[i].isDigit()) i++
                    val count = if (numStart == i) 1 else clean.substring(numStart, i).toIntOrNull() ?: return null
                    val map = stack.last()
                    map[sym] = (map[sym] ?: 0) + count
                }
                else -> return null
            }
        }
        return if (stack.size == 1 && stack.last().isNotEmpty()) stack.last() else null
    }

    fun molarMass(formula: String): MolarMassResult? {
        val counts = parseFormulaCounts(formula) ?: return null
        val total = counts.entries.sumOf { (sym, cnt) -> (PeriodicTableData.bySymbol[sym]?.mass ?: 0.0) * cnt }
        if (total <= 0.0) return null
        val breakdown = counts.entries.map { (sym, cnt) ->
            val mass = PeriodicTableData.bySymbol.getValue(sym).mass
            val sub = mass * cnt
            ElementBreakdown(sym, cnt, mass, sub, sub / total * 100.0)
        }.sortedByDescending { it.subtotalMass }
        return MolarMassResult(formula.trim(), total, breakdown)
    }

    fun calculatePh(hPlusMolar: Double): Triple<Double, Double, Double>? {
        if (hPlusMolar <= 0.0) return null
        val ph = -log10(hPlusMolar)
        val poh = 14.0 - ph
        val oh = 10.0.pow(-poh)
        return Triple(ph, poh, oh)
    }

    fun dilution(c1: Double?, v1: Double?, c2: Double?, v2: Double?): Pair<String, Double>? {
        val nulls = listOf(c1, v1, c2, v2).count { it == null }
        if (nulls != 1) return null
        return when {
            c1 == null -> if (v1!! == 0.0) null else "C₁" to (c2!! * v2!! / v1)
            v1 == null -> if (c1 == 0.0) null else "V₁" to (c2!! * v2!! / c1)
            c2 == null -> if (v2!! == 0.0) null else "C₂" to (c1 * v1 / v2)
            else -> if (c2 == 0.0) null else "V₂" to (c1 * v1 / c2)
        }
    }

    /** PV = nRT using L, atm, mol, K */
    fun idealGas(pAtm: Double?, vL: Double?, nMol: Double?, tK: Double?): Pair<String, Double>? {
        val nulls = listOf(pAtm, vL, nMol, tK).count { it == null }
        if (nulls != 1) return null
        return when {
            pAtm == null -> if (vL!! <= 0.0) null else "P (atm)" to (nMol!! * R_LATM * tK!! / vL)
            vL == null -> if (pAtm <= 0.0) null else "V (L)" to (nMol!! * R_LATM * tK!! / pAtm)
            nMol == null -> if (tK!! <= 0.0) null else "n (mol)" to (pAtm * vL / (R_LATM * tK))
            else -> if (nMol <= 0.0) null else "T (K)" to (pAtm * vL / (nMol * R_LATM))
        }
    }

    /** Balances simple chemical equation like "H2 + O2 -> H2O" using nullspace integer search. */
    fun balanceEquation(input: String): String? {
        val parts = input.replace("→", "->").replace("=", "->").split("->")
        if (parts.size != 2) return null
        val left = parts[0].split("+").map { it.trim() }.filter { it.isNotEmpty() }
        val right = parts[1].split("+").map { it.trim() }.filter { it.isNotEmpty() }
        if (left.isEmpty() || right.isEmpty()) return null

        val leftCounts = left.map { parseFormulaCounts(it) ?: return null }
        val rightCounts = right.map { parseFormulaCounts(it) ?: return null }
        val elements = (leftCounts.flatMap { it.keys } + rightCounts.flatMap { it.keys }).distinct()
        val species = left.size + right.size

        // Build matrix A (rows = elements, cols = species)
        val rows = elements.size
        val mat = Array(rows) { r ->
            val el = elements[r]
            DoubleArray(species) { c ->
                if (c < left.size) (leftCounts[c][el] ?: 0).toDouble()
                else -(rightCounts[c - left.size][el] ?: 0).toDouble()
            }
        }

        // Gaussian elimination to RREF
        var pivotRow = 0
        val pivotCols = mutableListOf<Int>()
        for (col in 0 until species) {
            if (pivotRow >= rows) break
            var best = pivotRow
            for (r in pivotRow + 1 until rows) if (abs(mat[r][col]) > abs(mat[best][col])) best = r
            if (abs(mat[best][col]) < 1e-9) continue
            val tmp = mat[pivotRow]; mat[pivotRow] = mat[best]; mat[best] = tmp
            val pv = mat[pivotRow][col]
            for (c in col until species) mat[pivotRow][c] /= pv
            for (r in 0 until rows) {
                if (r != pivotRow && abs(mat[r][col]) > 1e-9) {
                    val f = mat[r][col]
                    for (c in col until species) mat[r][c] -= f * mat[pivotRow][c]
                }
            }
            pivotCols.add(col)
            pivotRow++
        }

        // Try fixing single free variable (last col) to integers 1..20
        val freeCol = (0 until species).firstOrNull { it !in pivotCols } ?: return null
        for (scale in 1..24) {
            val sol = DoubleArray(species)
            sol[freeCol] = scale.toDouble()
            var valid = true
            for (idx in pivotCols.indices) {
                val pCol = pivotCols[idx]
                val v = -mat[idx][freeCol] * scale
                if (v <= 1e-6 || abs(v - Math.round(v)) > 1e-5) {
                    valid = false
                    break
                }
                sol[pCol] = Math.round(v).toDouble()
            }
            if (valid) {
                val ints = sol.map { Math.round(it).toInt() }
                if (ints.all { it > 0 }) {
                    val lhsStr = left.indices.joinToString(" + ") { i -> (if (ints[i] == 1) "" else "${ints[i]}") + left[i] }
                    val rhsStr = right.indices.joinToString(" + ") { i -> (if (ints[left.size + i] == 1) "" else "${ints[left.size + i]}") + right[i] }
                    return "$lhsStr → $rhsStr"
                }
            }
        }
        return null
    }
}
