package com.supercalc.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*

private val atom = Regex("""[-−]?(\d[\d,.]*|[a-zA-Zπ])""")

private fun wrapped(s: String): Boolean {
    if (!s.startsWith("(") || !s.endsWith(")")) return false
    var depth = 0
    s.forEachIndexed { i, c ->
        if (c == '(') depth++
        if (c == ')') depth--
        if (depth == 0 && i < s.lastIndex) return false
    }
    return depth == 0
}

private fun strip(s: String) = if (wrapped(s)) s.substring(1, s.length - 1) else s

/** Numerator and denominator when the whole text is one fraction, nested or not. */
private fun splitFraction(src: String): Pair<String, String>? {
    val s = strip(src.trim())
    var depth = 0
    val slashes = s.indices.filter { i ->
        if (s[i] == '(') depth++
        if (s[i] == ')') depth--
        s[i] == '/' && depth == 0
    }
    if (slashes.size != 1) return null
    val top = s.substring(0, slashes[0]).trim()
    val bottom = s.substring(slashes[0] + 1).trim()
    if (!(atom.matches(top) || wrapped(top)) || !(atom.matches(bottom) || wrapped(bottom))) return null
    return strip(top) to strip(bottom)
}

private val power = Regex("""\^(\([^()]*\)|[-−]?(?:\d+(?:\.\d+)?|[a-zA-Zπ])|)""")
private val matrix = Regex("""\[\s*(\[[^\[\]]*\](?:\s*,\s*\[[^\[\]]*\])*)\s*\]""")

private fun overline(s: String) = s.map { "$it\u0305" }.joinToString("")

/** Display-only symbols. The stored expression is never changed. */
fun prettySymbols(src: String): String = src
    .replace(Regex("""(?:sqrt|√)\(([^()]*)\)""")) { "√" + overline(it.groupValues[1]) }
    .replace(Regex("""(?:cbrt|∛)\(([^()]*)\)""")) { "∛" + overline(it.groupValues[1]) }
    .replace(Regex("""(?<![a-zA-Z])pi(?![a-zA-Z])"""), "π")
    .replace(Regex("""(?<![a-zA-Z])integral(?![a-zA-Z])"""), "∫")
    .replace(Regex("""(?<![a-zA-Z])sum(?=\()"""), "Σ")
    .replace("<=", "≤").replace(">=", "≥").replace("!=", "≠")
    .replace(Regex("""_(\d)""")) { "₀₁₂₃₄₅₆₇₈₉"[it.groupValues[1].toInt()].toString() }

/** Plain-text version for PDF and image exports. */
fun plainMath(src: String): String = prettySymbols(src)
    .replace(Regex("""\^(-?\d+)""")) { m ->
        m.groupValues[1].map { if (it == '-') '⁻' else "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("")
    }

/** Visual only: the underlying expression string is never modified. */
fun formatMath(raw: String): AnnotatedString = buildAnnotatedString {
    val src = prettySymbols(raw)
        .replace(Regex("""([∫Σ])\(([^(),]+),([^(),]+)\)""")) { "${it.groupValues[1]}\u0001${it.groupValues[2]}\u0002${it.groupValues[3]}\u0003" }
    var last = 0
    power.findAll(src).forEach { m ->
        appendWithLimits(src.substring(last, m.range.first))
        val e = m.groupValues[1].removeSurrounding("(", ")")
        withStyle(SpanStyle(baselineShift = BaselineShift(0.45f), fontSize = 0.6.em)) {
            append(e.ifEmpty { "□" })
        }
        last = m.range.last + 1
    }
    appendWithLimits(src.substring(last))
}

/** Draws the lower and upper limits of an integral or sum. */
private fun AnnotatedString.Builder.appendWithLimits(part: String) {
    var shift: BaselineShift? = null
    part.forEach { c ->
        when (c) {
            '\u0001' -> shift = BaselineShift(-0.3f)
            '\u0002' -> shift = BaselineShift(0.6f)
            '\u0003' -> shift = null
            else -> {
                val s = shift
                if (s == null) append(c)
                else withStyle(SpanStyle(baselineShift = s, fontSize = 0.55.em)) { append(c) }
            }
        }
    }
}

@Composable
fun MathText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle = LocalTextStyle.current,
) {
    val merged = style.merge(TextStyle(color = color, fontSize = fontSize, fontFamily = fontFamily,
        fontWeight = fontWeight, letterSpacing = letterSpacing, lineHeight = lineHeight))
    val eq = if (text.trimStart().startsWith("=")) "= " else ""
    var body = text.trim().removePrefix("=").trim()
    val sign = if (body.startsWith("-(") || body.startsWith("−(")) "−" else ""
    if (sign.isNotEmpty()) body = body.substring(1)
    val parts = splitFraction(body)
    val rows = matrix.matchEntire(body)?.let { m ->
        Regex("""\[([^\[\]]*)\]""").findAll(m.groupValues[1]).map { it.groupValues[1].split(",") }.toList()
    }
    if (parts == null && rows == null) {
        Text(remember(text) { formatMath(text) }, modifier, style = merged, textAlign = textAlign, maxLines = maxLines,
            softWrap = softWrap, overflow = overflow)
        return
    }
    val small = if (merged.fontSize.isSp) merged.copy(fontSize = merged.fontSize * 0.7f) else merged
    val line = if (merged.color == Color.Unspecified) LocalContentColor.current else merged.color
    Box(modifier.semantics(mergeDescendants = true) { contentDescription = text },
        contentAlignment = if (textAlign == TextAlign.End) Alignment.CenterEnd else Alignment.CenterStart) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (eq.isNotEmpty() || sign.isNotEmpty()) Text(eq + sign, style = small)
            if (parts != null) {
                Column(Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
                    MathText(parts.first, style = small)
                    HorizontalDivider(thickness = 2.dp, color = line)
                    MathText(parts.second, style = small)
                }
            } else if (rows != null) {
                Text("[", style = merged)
                Column {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            row.forEach { MathText(it.trim(), style = small) }
                        }
                    }
                }
                Text("]", style = merged)
            }
        }
    }
}
