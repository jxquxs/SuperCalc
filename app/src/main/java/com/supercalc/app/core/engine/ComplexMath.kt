package com.supercalc.app.core.engine

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

data class Complex(val re: Double, val im: Double = 0.0) {
    operator fun plus(o: Complex) = Complex(re + o.re, im + o.im)
    operator fun minus(o: Complex) = Complex(re - o.re, im - o.im)
    operator fun times(o: Complex) = Complex(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun div(o: Complex): Complex {
        val denom = o.re * o.re + o.im * o.im
        require(denom != 0.0) { "Division by zero" }
        return Complex((re * o.re + im * o.im) / denom, (im * o.re - re * o.im) / denom)
    }

    fun magnitude(): Double = sqrt(re * re + im * im)
    fun angleRad(): Double = atan2(im, re)
    fun conjugate(): Complex = Complex(re, -im)
    fun pow(exp: Double): Complex {
        val r = magnitude()
        if (r == 0.0) return Complex(0.0, 0.0)
        val theta = angleRad()
        val rn = Math.pow(r, exp)
        return Complex(rn * cos(theta * exp), rn * sin(theta * exp))
    }

    fun sqrtC(): Complex = pow(0.5)
    fun lnC(): Complex = Complex(ln(magnitude()), angleRad())

    fun format(precision: Int = 6): String {
        val r = if (abs(re) < 1e-12) 0.0 else re
        val i = if (abs(im) < 1e-12) 0.0 else im
        fun fmt(d: Double): String {
            val s = "%.${precision}f".format(java.util.Locale.US, d).trimEnd('0').trimEnd('.')
            return if (s == "-0" || s.isEmpty()) "0" else s
        }
        return when {
            i == 0.0 -> fmt(r)
            r == 0.0 -> if (i == 1.0) "i" else if (i == -1.0) "-i" else "${fmt(i)}i"
            i > 0.0 -> "${fmt(r)} + ${if (i == 1.0) "" else fmt(i)}i"
            else -> "${fmt(r)} − ${if (i == -1.0) "" else fmt(-i)}i"
        }
    }
}
