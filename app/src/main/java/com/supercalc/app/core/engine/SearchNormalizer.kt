package com.supercalc.app.core.engine

import java.math.BigDecimal
import java.math.MathContext

/** Rewrites casual English/Spanish queries into the canonical forms the search understands. */
object SearchNormalizer {
    private const val N = """(\d+(?:\.\d+)?)"""

    private fun words(s: String, pattern: String, to: String) =
        s.replace(Regex("(?i)(?<![a-z])(?:$pattern)(?![a-z])"), to)

    private val currencies = listOf(
        "mexican pesos?|pesos? mexicanos?|pesos?" to "mxn",
        "us dollars?|dollars?|dolar(?:es)?" to "usd",
        "balboas?(?: panamenos?)?|panamanian balboas?" to "pab",
        "libras? esterlinas?" to "gbp",
    )

    private val keywords = ("convert convierte dollars dolares mexican mexicanos bitcoin ethereum factorial " +
        "squared cuadrado cuadrada percent meters metros seconds segundos minutes minutos kilometers pounds grams gramos grados").split(' ')

    /** True when one insert, delete or substitution turns a into b. */
    private fun oneEdit(a: String, b: String): Boolean {
        if (a == b || kotlin.math.abs(a.length - b.length) > 1) return false
        val i = a.commonPrefixWith(b).length
        val j = a.substring(i).commonSuffixWith(b.substring(i)).length
        return maxOf(a.length, b.length) - i - j <= 1
    }

    private fun fixTypos(s: String) = Regex("[A-Za-z]{5,}").replace(s) { m ->
        val w = m.value.lowercase()
        if (w in keywords || "${w}s" in keywords) m.value
        else keywords.firstOrNull { oneEdit(w, it) } ?: m.value
    }

    fun normalize(query: String): String {
        var s = query.trim().trim('?', '¿', '.', '!', '¡')
        "áéíóú".forEachIndexed { i, c -> s = s.replace(c, "aeiou"[i]) }
        s = fixTypos(s)
        s = s.replace(Regex("""(?i)^(?:what's|what is|how much is|calculate|cuanto (?:es|son|vale)|cual es|calcula|convert|convierte|convertir)\s+"""), "")
        s = s.replace(Regex("(?i)^(?:the|el|la) "), "")
        s = s.replace(Regex("""(?i)^(?:pi (?:value|valor)|(?:value of|valor de) pi)$"""), "π")
        s = s.replace(Regex("""(?i)$N\s*(?:%|percent|por ciento)\s*(?:of|de)\s*$N"""), "$1/100*$2")
        s = s.replace(Regex("""(?i)(?:square root of|raiz cuadrada de)\s*$N"""), "sqrt($1)")
        s = s.replace(Regex("""(?i)factorial (?:of |de )?$N"""), "$1!")
        s = s.replace(Regex("""(?i)$N\s*(?:to the power of|elevado a(?: la)?)\s*$N"""), "$1^$2")
        s = s.replace(Regex("""(?i)$N\s*(?:squared|al cuadrado)"""), "$1^2")
        s = s.replace(Regex("""(?i)$N\s*(?:times|multiplicado por|por)\s*(?=\d)"""), "$1*")
        currencies.forEach { (p, c) -> s = words(s, p, c) }
        // "pounds"/"libras" mean money only next to another currency
        if (Regex("(?i)(?<![a-z])(usd|mxn|pab|eur)(?![a-z])").containsMatchIn(s)) s = words(s, "pounds?|libras?", "gbp")
        return compound(s) ?: s
    }

    // alias -> (dimension, canonical id, factor to base unit)
    private val units: Map<String, Triple<Char, String, String>> = buildMap {
        fun add(d: Char, id: String, f: String, names: String) =
            names.split(' ').forEach { put(it, Triple(d, id, f)) }
        add('t', "wk", "604800", "wk week weeks semana semanas")
        add('t', "d", "86400", "d day days dia dias")
        add('t', "h", "3600", "h hr hrs hour hours hora horas")
        add('t', "min", "60", "min mins minute minutes minuto minutos")
        add('t', "s", "1", "s sec secs second seconds segundo segundos")
        add('l', "km", "1000", "km kilometer kilometers kilometro kilometros")
        add('l', "m", "1", "m meter meters metro metros")
        add('l', "cm", "0.01", "cm centimeter centimeters centimetro centimetros")
        add('l', "mi", "1609.344", "mi mile miles milla millas")
        add('l', "yd", "0.9144", "yd yard yards yarda yardas")
        add('l', "ft", "0.3048", "ft foot feet pie pies")
        add('l', "in", "0.0254", "in inch inches pulgada pulgadas")
        add('m', "kg", "1000", "kg kilo kilos kilogram kilograms kilogramo kilogramos")
        add('m', "g", "1", "g gram grams gramo gramos")
        add('m', "lb", "453.59237", "lb lbs pound pounds libra libras")
        add('m', "oz", "28.349523125", "oz ounce ounces onza onzas")
    }

    /** "2h 30m to s" -> "2.5 h to s". Mixed dimensions are left untouched. */
    private fun compound(s: String): String? {
        val m = Regex("""(?i)^(.+?)\s+(?:to|a|in|en)\s+([a-z]+)$""").find(s) ?: return null
        val (left, target) = m.destructured
        val part = Regex("""(?i)$N\s*([a-z]+)""")
        val found = part.findAll(left).toList()
        if (found.size < 2 || part.replace(left, "").replace(Regex("""(?i)\b(and|y)\b|[,\s]"""), "").isNotEmpty()) return null
        val to = units[target.lowercase()] ?: return null
        val parts = found.map {
            var name = it.groupValues[2].lowercase()
            if (to.first == 't' && name == "m") name = "min"
            BigDecimal(it.groupValues[1]) to (units[name] ?: return null)
        }
        if (parts.any { it.second.first != to.first }) return null
        val first = parts.first().second
        val total = parts.fold(BigDecimal.ZERO) { acc, (v, u) -> acc + v * BigDecimal(u.third) }
            .divide(BigDecimal(first.third), MathContext.DECIMAL64)
        return "${total.stripTrailingZeros().toPlainString()} ${first.second} to ${to.second}"
    }
}
