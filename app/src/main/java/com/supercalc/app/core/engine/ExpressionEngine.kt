package com.supercalc.app.core.engine

import com.supercalc.app.core.model.AngleMode
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

sealed interface EvalResult {
    data class ExactDecimal(val value: BigDecimal) : EvalResult {
        val asDouble: Double get() = value.toDouble()
    }
    data class NumberValue(val value: Double) : EvalResult
    data class ComplexValue(val value: Complex) : EvalResult
    data class Error(val code: EvalErrorCode, val detail: String = "") : EvalResult
}

enum class EvalErrorCode {
    SYNTAX,
    DIV_ZERO,
    DOMAIN,
    OVERFLOW,
}

data class PhysicalConstant(
    val symbol: String,
    val nameEn: String,
    val nameEs: String,
    val value: Double,
    val unit: String,
)

object BuiltInConstants {
    val all = listOf(
        PhysicalConstant("π", "Pi", "Pi", Math.PI, ""),
        PhysicalConstant("e", "Euler's Number", "Número de Euler", Math.E, ""),
        PhysicalConstant("φ", "Golden Ratio", "Razón áurea", 1.618033988749895, ""),
        PhysicalConstant("Nₐ", "Avogadro Constant", "Constante de Avogadro", 6.02214076e23, "mol⁻¹"),
        PhysicalConstant("c", "Speed of Light", "Velocidad de la luz", 299792458.0, "m/s"),
        PhysicalConstant("h", "Planck Constant", "Constante de Planck", 6.62607015e-34, "J·s"),
        PhysicalConstant("G", "Gravitational Constant", "Constante gravitacional", 6.67430e-11, "m³/(kg·s²)"),
        PhysicalConstant("kB", "Boltzmann Constant", "Constante de Boltzmann", 1.380649e-23, "J/K"),
        PhysicalConstant("qₑ", "Elementary Charge", "Carga elemental", 1.602176634e-19, "C"),
        PhysicalConstant("R", "Ideal Gas Constant", "Constante de gases ideales", 8.314462618, "J/(mol·K)"),
        PhysicalConstant("g₀", "Standard Gravity", "Gravedad estándar", 9.80665, "m/s²"),
    )

    fun lookupMap(): Map<String, Double> = mapOf(
        "pi" to Math.PI,
        "π" to Math.PI,
        "e" to Math.E,
        "phi" to 1.618033988749895,
        "φ" to 1.618033988749895,
        "na" to 6.02214076e23,
        "c" to 299792458.0,
        "h" to 6.62607015e-34,
        "g" to 6.67430e-11,
        "kb" to 1.380649e-23,
        "qe" to 1.602176634e-19,
        "r" to 8.314462618,
        "g0" to 9.80665,
    )
}

/**
 * Pure Kotlin recursive-descent expression parser and evaluator.
 * Uses BigDecimal for pure basic arithmetic (+, -, *, /, %, ^ integer)
 * and Double with trig/hyperbolic/log/combinatorics for scientific & graphing paths.
 */
object ExpressionEngine {

    private val MC = MathContext(34, RoundingMode.HALF_EVEN)

    fun normalize(raw: String): String {
        return raw
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace('–', '-')
            .replace("∛(", "cbrt(")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt")
            .replace("π", "pi")
            .replace("φ", "phi")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace(" ", "")
            .let { stripThousandsCommas(it) }
    }

    private fun stripThousandsCommas(input: String): String {
        // Strip commas only when clearly used as thousands separators (e.g. 1,000),
        // preserving commas inside multi-argument function calls like log(8,2)
        return input.replace(Regex("""(?<=\d),(?=\d{3}(?!\d))"""), "")
    }

    fun evaluate(
        rawExpression: String,
        angleMode: AngleMode = AngleMode.DEG,
        variables: Map<String, Double> = emptyMap(),
        customFunctions: Map<String, String> = emptyMap(),
        allowExactDecimal: Boolean = true,
    ): EvalResult {
        val trimmed = rawExpression.trim()
        if (trimmed.isEmpty()) return EvalResult.Error(EvalErrorCode.SYNTAX)

        // Replace unicode symbols cleanly before parsing
        val cleaned = stripThousandsCommas(
            trimmed
                .replace("×", "*")
                .replace("÷", "/")
                .replace("−", "-")
                .replace("–", "-")
                .replace("π", "(pi)")
                .replace("φ", "(phi)")
                .replace("Nₐ", "(na)")
                .replace("qₑ", "(qe)")
                .replace("g₀", "(g0)")
                .replace("²", "^2")
                .replace("³", "^3")
                .replace("∛(", "cbrt(")
                .replace("√(", "sqrt(")
                .replace("√", "sqrt")
                .replace(" ", "")
        )

        val mergedVars = BuiltInConstants.lookupMap().toMutableMap()
        variables.forEach { (k, v) -> mergedVars[k.lowercase()] = v }

        // Try exact BigDecimal path for pure basic expressions (no functions/variables)
        if (allowExactDecimal && !containsAlpha(cleaned) && !cleaned.contains('!')) {
            val exact = try {
                BigDecimalParser(cleaned).parse()
            } catch (_: DivZeroEx) {
                return EvalResult.Error(EvalErrorCode.DIV_ZERO)
            } catch (_: Throwable) {
                null
            }
            if (exact != null) return EvalResult.ExactDecimal(exact)
        }

        // General scientific Double evaluator
        return try {
            val value = DoubleParser(
                input = cleaned,
                angleMode = angleMode,
                variables = mergedVars,
                customFunctions = customFunctions.mapKeys { it.key.lowercase() },
                depth = 0,
            ).parse()
            if (value.isNaN()) EvalResult.Error(EvalErrorCode.DOMAIN)
            else if (value.isInfinite()) EvalResult.Error(EvalErrorCode.OVERFLOW)
            else EvalResult.NumberValue(cleanEpsilon(value))
        } catch (_: DivZeroEx) {
            EvalResult.Error(EvalErrorCode.DIV_ZERO)
        } catch (_: DomainEx) {
            EvalResult.Error(EvalErrorCode.DOMAIN)
        } catch (_: Throwable) {
            EvalResult.Error(EvalErrorCode.SYNTAX)
        }
    }

    fun evalDouble(
        expression: String,
        angleMode: AngleMode = AngleMode.RAD,
        variables: Map<String, Double> = emptyMap(),
        customFunctions: Map<String, String> = emptyMap(),
    ): Double {
        return when (val r = evaluate(expression, angleMode, variables, customFunctions, allowExactDecimal = false)) {
            is EvalResult.NumberValue -> r.value
            is EvalResult.ExactDecimal -> r.asDouble
            else -> Double.NaN
        }
    }

    fun toFraction(value: Double, maxDenom: Long = 10000L): Pair<Long, Long>? {
        if (!value.isFinite() || abs(value) > 1e7) return null
        val sign = if (value < 0) -1L else 1L
        val x = abs(value)
        var h1 = 1L; var h2 = 0L
        var k1 = 0L; var k2 = 1L
        var b = x
        for (i in 0 until 24) {
            val a = floor(b).toLong()
            val h = a * h1 + h2
            val k = a * k1 + k2
            if (k > maxDenom) break
            h2 = h1; h1 = h
            k2 = k1; k1 = k
            val diff = b - a
            if (diff < 1e-10) break
            b = 1.0 / diff
            if (abs(x - h1.toDouble() / k1.toDouble()) < 1e-9) break
        }
        if (k1 == 0L || k1 == 1L) return null
        return if (abs(x - h1.toDouble() / k1.toDouble()) < 1e-7) (sign * h1) to k1 else null
    }

    private fun cleanEpsilon(v: Double): Double = when {
        abs(v) < 1e-14 -> 0.0
        abs(v - round(v)) < 1e-13 && abs(v) < 1e12 -> round(v)
        else -> v
    }

    private fun containsAlpha(s: String): Boolean = s.any { it.isLetter() && it != 'E' }

    private class DivZeroEx : RuntimeException()
    private class DomainEx : RuntimeException()

    private fun factorial(n: Double): Double {
        if (n < 0) throw DomainEx()
        if (abs(n - round(n)) < 1e-10 && n <= 170.0) {
            var acc = 1.0
            val k = round(n).toInt()
            for (i in 2..k) acc *= i
            return acc
        }
        if (n > 170.0) return Double.POSITIVE_INFINITY
        // Lanczos Gamma(n+1) approximation for non-integers
        return gamma(n + 1.0)
    }

    private fun gamma(z: Double): Double {
        val g = 7.0
        val p = doubleArrayOf(
            0.99999999999980993,
            676.5203681218851,
            -1259.1392167224028,
            771.32342877765313,
            -176.61502916214059,
            12.507343278686905,
            -0.13857109526572012,
            9.9843695780195716e-6,
            1.5056327351493116e-7,
        )
        if (z < 0.5) return Math.PI / (sin(Math.PI * z) * gamma(1.0 - z))
        val zm = z - 1.0
        var x = p[0]
        for (i in 1 until p.size) x += p[i] / (zm + i)
        val t = zm + g + 0.5
        return sqrt(2.0 * Math.PI) * t.pow(zm + 0.5) * exp(-t) * x
    }

    private fun nCr(n: Double, r: Double): Double {
        val ni = round(n).toInt(); val ri = round(r).toInt()
        if (ni < 0 || ri < 0 || ri > ni) throw DomainEx()
        val k = minOf(ri, ni - ri)
        var res = 1.0
        for (i in 1..k) {
            res = res * (ni - k + i) / i
        }
        return res
    }

    private fun nPr(n: Double, r: Double): Double {
        val ni = round(n).toInt(); val ri = round(r).toInt()
        if (ni < 0 || ri < 0 || ri > ni) throw DomainEx()
        var res = 1.0
        for (i in 0 until ri) res *= (ni - i)
        return res
    }

    private class BigDecimalParser(private val s: String) {
        private var pos = 0

        fun parse(): BigDecimal {
            val v = parseExpr()
            if (pos != s.length) throw IllegalArgumentException("Unexpected char at $pos")
            return v.stripTrailingZeros().let { if (it.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else it }
        }

        private fun peek(): Char? = if (pos < s.length) s[pos] else null

        private fun parseExpr(): BigDecimal {
            var left = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; left = left.add(parseTerm(), MC) }
                    '-' -> { pos++; left = left.subtract(parseTerm(), MC) }
                    else -> return left
                }
            }
        }

        private fun parseTerm(): BigDecimal {
            var left = parseUnary()
            while (true) {
                val c = peek()
                when {
                    c == '*' -> { pos++; left = left.multiply(parseUnary(), MC) }
                    c == '/' -> {
                        pos++
                        val r = parseUnary()
                        if (r.compareTo(BigDecimal.ZERO) == 0) throw DivZeroEx()
                        left = left.divide(r, MC)
                    }
                    c == '(' -> { // implicit multiply: 2(3+4)
                        left = left.multiply(parseUnary(), MC)
                    }
                    else -> return left
                }
            }
        }

        private fun parseUnary(): BigDecimal {
            return when (peek()) {
                '+' -> { pos++; parseUnary() }
                '-' -> { pos++; parseUnary().negate() }
                else -> parsePower()
            }
        }

        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            if (peek() == '^') {
                pos++
                val exp = parseUnary()
                val expInt = try { exp.intValueExact() } catch (_: Throwable) { throw IllegalArgumentException("Non-int exp") }
                if (abs(expInt) > 200) throw IllegalArgumentException("Exp too large")
                return if (expInt >= 0) base.pow(expInt, MC)
                else {
                    if (base.compareTo(BigDecimal.ZERO) == 0) throw DivZeroEx()
                    BigDecimal.ONE.divide(base.pow(-expInt, MC), MC)
                }
            }
            return base
        }

        private fun parsePostfix(): BigDecimal {
            var v = parsePrimary()
            while (peek() == '%') {
                pos++
                v = v.divide(BigDecimal(100), MC)
            }
            return v
        }

        private fun parsePrimary(): BigDecimal {
            if (peek() == '(') {
                pos++
                val v = parseExpr()
                if (peek() != ')') throw IllegalArgumentException("Missing )")
                pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (pos < s.length && s[pos] == 'E') {
                pos++
                if (pos < s.length && (s[pos] == '+' || s[pos] == '-')) pos++
                while (pos < s.length && s[pos].isDigit()) pos++
            }
            if (start == pos) throw IllegalArgumentException("Expected number")
            return BigDecimal(s.substring(start, pos), MC)
        }
    }

    private class DoubleParser(
        private val input: String,
        private val angleMode: AngleMode,
        private val variables: Map<String, Double>,
        private val customFunctions: Map<String, String>,
        private val depth: Int,
    ) {
        private var pos = 0

        fun parse(): Double {
            if (depth > 8) throw DomainEx()
            val v = parseExpr()
            if (pos != input.length) throw IllegalArgumentException("Unexpected trailing input")
            return v
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun toRad(x: Double): Double = when (angleMode) {
            AngleMode.DEG -> x * Math.PI / 180.0
            AngleMode.RAD -> x
            AngleMode.GRAD -> x * Math.PI / 200.0
        }

        private fun fromRad(x: Double): Double = when (angleMode) {
            AngleMode.DEG -> x * 180.0 / Math.PI
            AngleMode.RAD -> x
            AngleMode.GRAD -> x * 200.0 / Math.PI
        }

        private fun parseExpr(): Double {
            var left = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; left += parseTerm() }
                    '-' -> { pos++; left -= parseTerm() }
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double {
            var left = parseUnary()
            while (true) {
                val c = peek()
                when {
                    c == '*' -> { pos++; left *= parseUnary() }
                    c == '/' -> {
                        pos++
                        val r = parseUnary()
                        if (r == 0.0) throw DivZeroEx()
                        left /= r
                    }
                    c == 'm' && input.startsWith("mod", pos, ignoreCase = true) -> {
                        pos += 3
                        val r = parseUnary()
                        if (r == 0.0) throw DivZeroEx()
                        left %= r
                    }
                    c == '(' || (c != null && c.isLetter()) -> {
                        left *= parseUnary()
                    }
                    else -> return left
                }
            }
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                '+' -> { pos++; parseUnary() }
                '-' -> { pos++; -parseUnary() }
                else -> parsePower()
            }
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            if (peek() == '^') {
                pos++
                val exp = parseUnary()
                if (base == 0.0 && exp < 0.0) throw DivZeroEx()
                if (base < 0 && abs(exp - round(exp)) > 1e-12) throw DomainEx()
                return base.pow(exp)
            }
            return base
        }

        private fun parsePostfix(): Double {
            var v = parsePrimary()
            while (true) {
                when (peek()) {
                    '!' -> { pos++; v = factorial(v) }
                    '%' -> { pos++; v /= 100.0 }
                    else -> return v
                }
            }
        }

        private fun parsePrimary(): Double {
            val c = peek() ?: throw IllegalArgumentException("Unexpected EOF")
            if (c == '(') {
                pos++
                val v = parseExpr()
                if (peek() != ')') throw IllegalArgumentException("Missing )")
                pos++
                return v
            }
            if (c.isDigit() || c == '.') {
                val start = pos
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                if (pos < input.length && (input[pos] == 'E' || input[pos] == 'e')) {
                    val save = pos
                    pos++
                    if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                    val expStart = pos
                    while (pos < input.length && input[pos].isDigit()) pos++
                    if (expStart == pos) pos = save
                }
                return input.substring(start, pos).toDouble()
            }
            if (c.isLetter()) {
                val start = pos
                while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_')) pos++
                val name = input.substring(start, pos).lowercase()
                if (peek() == '(') {
                    pos++
                    val args = mutableListOf<Double>()
                    if (peek() != ')') {
                        args.add(parseExpr())
                        while (peek() == ';' || peek() == ',') {
                            pos++
                            args.add(parseExpr())
                        }
                    }
                    if (peek() != ')') throw IllegalArgumentException("Missing ) for $name")
                    pos++
                    return evalFunction(name, args)
                }
                // Variable or constant (also handle glued tokens like 2pi or sin30 or sqrt9)
                variables[name]?.let { return it }
                val knownFuncs = listOf("arcsin", "arccos", "arctan", "asinh", "acosh", "atanh", "sinh", "cosh", "tanh", "sqrt", "cbrt", "asin", "acos", "atan", "sin", "cos", "tan", "log10", "log", "ln", "exp", "abs")
                val funcPrefix = knownFuncs.firstOrNull { name.startsWith(it) && name.length > it.length }
                if (funcPrefix != null) {
                    pos = start + funcPrefix.length
                    return evalFunction(funcPrefix, listOf(parsePrimary()))
                }
                val matchPrefix = variables.keys.sortedByDescending { it.length }.firstOrNull { name.startsWith(it) && it.length < name.length }
                if (matchPrefix != null) {
                    pos = start + matchPrefix.length
                    return variables.getValue(matchPrefix)
                }
                if (name in knownFuncs) {
                    return evalFunction(name, listOf(parsePrimary()))
                }
                throw IllegalArgumentException("Unknown symbol: $name")
            }
            throw IllegalArgumentException("Unexpected char: $c")
        }

        private fun evalFunction(name: String, args: List<Double>): Double {
            if (customFunctions.containsKey(name) && args.isNotEmpty()) {
                val body = customFunctions.getValue(name)
                val nextVars = variables.toMutableMap()
                nextVars["x"] = args[0]
                if (args.size > 1) nextVars["y"] = args[1]
                return DoubleParser(
                    input = body.replace(" ", "").replace("×", "*").replace("÷", "/").replace("−", "-"),
                    angleMode = angleMode,
                    variables = nextVars,
                    customFunctions = customFunctions,
                    depth = depth + 1,
                ).parse()
            }
            val a = args.firstOrNull() ?: throw IllegalArgumentException("Missing argument")
            val b = args.getOrNull(1)
            return when (name) {
                "sin" -> sin(toRad(a))
                "cos" -> cos(toRad(a))
                "tan" -> {
                    val rad = toRad(a)
                    if (abs(cos(rad)) < 1e-15) throw DomainEx()
                    tan(rad)
                }
                "asin", "arcsin" -> {
                    if (a < -1.0 || a > 1.0) throw DomainEx()
                    fromRad(asin(a))
                }
                "acos", "arccos" -> {
                    if (a < -1.0 || a > 1.0) throw DomainEx()
                    fromRad(acos(a))
                }
                "atan", "arctan" -> fromRad(atan(a))
                "sinh" -> sinh(a)
                "cosh" -> cosh(a)
                "tanh" -> tanh(a)
                "asinh" -> ln(a + sqrt(a * a + 1.0))
                "acosh" -> {
                    if (a < 1.0) throw DomainEx()
                    ln(a + sqrt(a * a - 1.0))
                }
                "atanh" -> {
                    if (abs(a) >= 1.0) throw DomainEx()
                    0.5 * ln((1.0 + a) / (1.0 - a))
                }
                "sqrt" -> {
                    if (a < 0.0) throw DomainEx()
                    sqrt(a)
                }
                "cbrt" -> cbrt(a)
                "root" -> {
                    val n = b ?: 2.0
                    if (n == 0.0) throw DivZeroEx()
                    if (a < 0.0 && abs(n % 2.0) == 1.0) -(-a).pow(1.0 / n)
                    else if (a < 0.0) throw DomainEx()
                    else a.pow(1.0 / n)
                }
                "log", "log10" -> {
                    if (a <= 0.0) throw DomainEx()
                    if (b != null) {
                        if (b <= 0.0 || b == 1.0) throw DomainEx()
                        ln(a) / ln(b)
                    } else log10(a)
                }
                "ln" -> {
                    if (a <= 0.0) throw DomainEx()
                    ln(a)
                }
                "exp" -> exp(a)
                "abs" -> abs(a)
                "floor" -> floor(a)
                "ceil" -> ceil(a)
                "round" -> round(a)
                "fact" -> factorial(a)
                "mod" -> {
                    val d = b ?: throw IllegalArgumentException("mod requires 2 args")
                    if (d == 0.0) throw DivZeroEx()
                    a % d
                }
                "ncr" -> nCr(a, b ?: throw IllegalArgumentException("nCr requires 2 args"))
                "npr" -> nPr(a, b ?: throw IllegalArgumentException("nPr requires 2 args"))
                else -> throw IllegalArgumentException("Unknown function: $name")
            }
        }
    }
}
