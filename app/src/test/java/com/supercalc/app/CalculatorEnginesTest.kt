package com.supercalc.app

import com.supercalc.app.core.engine.AdvancedMathEngine
import com.supercalc.app.core.engine.ChemistryEngine
import com.supercalc.app.core.engine.EvalErrorCode
import com.supercalc.app.core.engine.EvalResult
import com.supercalc.app.core.engine.ExpressionEngine
import com.supercalc.app.core.engine.FinanceCalcEngine
import com.supercalc.app.core.engine.IntBitWidth
import com.supercalc.app.core.engine.NaturalLanguageSearch
import com.supercalc.app.core.engine.NumberBase
import com.supercalc.app.core.engine.ProgrammerEngine
import com.supercalc.app.core.engine.StatisticsEngine
import com.supercalc.app.core.engine.UnitConverterEngine
import com.supercalc.app.core.localization.EnglishStrings
import com.supercalc.app.core.localization.SpanishStrings
import com.supercalc.app.core.model.AngleMode
import com.supercalc.app.core.model.ToolDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalculatorEnginesTest {

    @Test
    fun exactDecimalAndPrecedence() {
        val r1 = ExpressionEngine.evaluate("0.1+0.2") as EvalResult.ExactDecimal
        assertEquals(0, r1.value.compareTo(BigDecimal("0.3")))

        val r2 = ExpressionEngine.evaluate("2+3*4-6/2") as EvalResult.ExactDecimal
        assertEquals(0, r2.value.compareTo(BigDecimal("11")))

        val r3 = ExpressionEngine.evaluate("2(3+4)^2") as EvalResult.ExactDecimal
        assertEquals(0, r3.value.compareTo(BigDecimal("98")))
    }

    @Test
    fun divisionByZeroAndDomainErrors() {
        val dz = ExpressionEngine.evaluate("5/0") as EvalResult.Error
        assertEquals(EvalErrorCode.DIV_ZERO, dz.code)

        val dom = ExpressionEngine.evaluate("sqrt(-9)") as EvalResult.Error
        assertEquals(EvalErrorCode.DOMAIN, dom.code)
    }

    @Test
    fun scientificTrigAndCombinatorics() {
        val sin30 = ExpressionEngine.evalDouble("sin(30)", AngleMode.DEG)
        assertEquals(0.5, sin30, 1e-9)

        val sinPi2 = ExpressionEngine.evalDouble("sin(pi/2)", AngleMode.RAD)
        assertEquals(1.0, sinPi2, 1e-9)

        val fact5 = ExpressionEngine.evalDouble("5!", AngleMode.DEG)
        assertEquals(120.0, fact5, 1e-9)

        val comb = ExpressionEngine.evalDouble("nCr(10;3)", AngleMode.DEG)
        assertEquals(120.0, comb, 1e-9)

        val custom = ExpressionEngine.evalDouble("double(7)", AngleMode.DEG, customFunctions = mapOf("double" to "2*x"))
        assertEquals(14.0, custom, 1e-9)

        val frac = ExpressionEngine.toFraction(0.75)
        assertEquals(3L to 4L, frac)
    }

    @Test
    fun advancedMathSolvers() {
        val quad = AdvancedMathEngine.solveQuadratic(1.0, -5.0, 6.0, false)
        assertTrue(quad.headline.contains("3") && quad.headline.contains("2"))

        val sys = AdvancedMathEngine.solveSystem2x2(2.0, 3.0, 8.0, 1.0, -1.0, -1.0, false)
        assertTrue(sys.headline.contains("1") && sys.headline.contains("2"))

        val mat = arrayOf(doubleArrayOf(4.0, 7.0), doubleArrayOf(2.0, 6.0))
        assertEquals(10.0, AdvancedMathEngine.determinant(mat), 1e-9)
        assertNotNull(AdvancedMathEngine.inverseMatrix(mat))

        val deriv = AdvancedMathEngine.numericalDerivative("x^2", 3.0, AngleMode.RAD)
        assertEquals(6.0, deriv, 1e-4)

        val integ = AdvancedMathEngine.numericalIntegral("x^2", 0.0, 3.0, 100, AngleMode.RAD)
        assertEquals(9.0, integ, 1e-3)
    }

    @Test
    fun chemistryMolarMassAndBalancer() {
        val h2o = ChemistryEngine.molarMass("H2O")
        assertNotNull(h2o)
        assertEquals(18.015, h2o!!.totalMass, 0.02)

        val caoh2 = ChemistryEngine.molarMass("Ca(OH)2")
        assertNotNull(caoh2)
        assertEquals(74.092, caoh2!!.totalMass, 0.05)

        val balanced = ChemistryEngine.balanceEquation("Fe + O2 -> Fe2O3")
        assertEquals("4Fe + 3O2 → 2Fe2O3", balanced)

        val ph = ChemistryEngine.calculatePh(0.001)
        assertNotNull(ph)
        assertEquals(3.0, ph!!.first, 1e-6)
    }

    @Test
    fun unitConverters() {
        val len = UnitConverterEngine.categories.first { it.id == "length" }
        val mi = len.units.first { it.id == "mi" }
        val km = len.units.first { it.id == "km" }
        val (res, _) = UnitConverterEngine.convert(50.0, mi, km, "length")
        assertEquals(80.4672, res, 1e-4)

        val temp = UnitConverterEngine.categories.first { it.id == "temperature" }
        val c = temp.units.first { it.id == "c" }
        val f = temp.units.first { it.id == "f" }
        val (resF, _) = UnitConverterEngine.convert(100.0, c, f, "temperature")
        assertEquals(212.0, resF, 1e-6)
    }

    @Test
    fun financeAndStatsAndProgrammer() {
        val ci = FinanceCalcEngine.compoundInterest(1000.0, 10.0, 2.0, 1)
        assertEquals("1,210.00", ci.first().value)

        val stats = StatisticsEngine.summarize(listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))
        assertNotNull(stats)
        assertEquals(5.0, stats!!.mean, 1e-9)
        assertEquals(2.0, stats.popStdDev, 1e-9)

        assertEquals("FF", ProgrammerEngine.formatInBase(255L, NumberBase.HEX, IntBitWidth.BYTE, false))
        assertEquals("-1", ProgrammerEngine.formatInBase(255L, NumberBase.DEC, IntBitWidth.BYTE, true))
        assertEquals(0x0FL, ProgrammerEngine.bitwiseOp(0xFFL, 0x0FL, "AND", IntBitWidth.BYTE))
        assertEquals(1L, ProgrammerEngine.toggleBit(0L, 0, IntBitWidth.BYTE))
    }

    @Test
    fun bilingualNaturalLanguageSearch() {
        val enRes = NaturalLanguageSearch.search("Convert 50 miles to km", EnglishStrings, AngleMode.DEG)
        assertTrue(enRes.any { it.target == ToolDestination.CONVERTERS && it.previewValue?.contains("80.46") == true })

        val esRes = NaturalLanguageSearch.search("grafica x al cuadrado", SpanishStrings, AngleMode.DEG)
        assertTrue(esRes.any { it.target == ToolDestination.GRAPHING && it.payload == "graph:x^2" })

        val chemRes = NaturalLanguageSearch.search("molar mass of water", EnglishStrings, AngleMode.DEG)
        assertTrue(chemRes.any { it.target == ToolDestination.CHEMISTRY && it.payload == "chem:H2O" })
    }
}
