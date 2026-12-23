package com.supercalc.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.supercalc.app.core.engine.EvalErrorCode
import com.supercalc.app.core.engine.EvalResult
import com.supercalc.app.core.engine.ExpressionEngine
import com.supercalc.app.core.engine.FinanceCalcType
import com.supercalc.app.core.engine.NaturalLanguageSearch
import com.supercalc.app.core.localization.EnglishStrings
import com.supercalc.app.core.model.AngleMode
import com.supercalc.app.core.model.AppLanguage
import com.supercalc.app.core.model.SearchCommand
import com.supercalc.app.core.model.ToolDestination
import com.supercalc.app.ui.SuperCalcViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SuperCalcRegressionTest {

    private val enStrings = EnglishStrings

    private fun evalAsDouble(expr: String, mode: AngleMode = AngleMode.DEG): Double {
        return when (val r = ExpressionEngine.evaluate(expr, mode)) {
            is EvalResult.ExactDecimal -> r.asDouble
            is EvalResult.NumberValue -> r.value
            else -> throw AssertionError("Expected numeric result for '$expr' but got $r")
        }
    }

    // ------------------------------------------------------------------------
    // Natural-Language Search Typed Routing Tests
    // ------------------------------------------------------------------------

    @Test
    fun `search parses 150 cm to feet as UnitConversion command`() {
        val results = NaturalLanguageSearch.search("150 cm to feet", enStrings, AngleMode.DEG)
        val cmd = results.mapNotNull { it.command as? SearchCommand.UnitConversion }.firstOrNull()
        assertNotNull("Expected UnitConversion command in $results", cmd)
        cmd!!
        assertEquals("length", cmd.categoryId)
        assertEquals("cm", cmd.fromUnitId)
        assertEquals("ft", cmd.toUnitId)
        assertEquals("150", cmd.rawValue)
        assertTrue("Expected ~4.92126 ft, got ${cmd.previewResult}", abs(cmd.previewResult - 4.92125984) < 1e-3)
    }

    @Test
    fun `search parses convert 50 miles to kilometers as UnitConversion command`() {
        val results = NaturalLanguageSearch.search("convert 50 miles to kilometers", enStrings, AngleMode.DEG)
        val cmd = results.mapNotNull { it.command as? SearchCommand.UnitConversion }.firstOrNull()
        assertNotNull("Expected UnitConversion command in $results", cmd)
        cmd!!
        assertEquals("length", cmd.categoryId)
        assertEquals("mi", cmd.fromUnitId)
        assertEquals("km", cmd.toUnitId)
        assertEquals("50", cmd.rawValue)
        assertTrue("Expected ~80.4672 km, got ${cmd.previewResult}", abs(cmd.previewResult - 80.4672) < 1e-2)
    }

    @Test
    fun `search parses 25 USD to EUR as CurrencyConversion command`() {
        val results = NaturalLanguageSearch.search("25 USD to EUR", enStrings, AngleMode.DEG)
        val cmd = results.mapNotNull { it.command as? SearchCommand.CurrencyConversion }.firstOrNull()
        assertNotNull("Expected CurrencyConversion command in $results", cmd)
        cmd!!
        assertEquals("USD", cmd.fromCurrency)
        assertEquals("EUR", cmd.toCurrency)
        assertEquals("25", cmd.rawValue)
    }

    @Test
    fun `search parses graph x squared and graph x2 unicode`() {
        val r1 = NaturalLanguageSearch.search("graph x squared", enStrings, AngleMode.DEG)
        val c1 = r1.mapNotNull { it.command as? SearchCommand.GraphExpression }.firstOrNull()
        assertNotNull("Expected GraphExpression for 'graph x squared', got $r1", c1)
        assertTrue("Expected x^2 expression, got ${c1!!.expression}", c1.expression.replace(" ", "").contains("x^2"))

        val r2 = NaturalLanguageSearch.search("graph x²", enStrings, AngleMode.DEG)
        val c2 = r2.mapNotNull { it.command as? SearchCommand.GraphExpression }.firstOrNull()
        assertNotNull("Expected GraphExpression for 'graph x²', got $r2", c2)
        assertTrue("Expected x^2 expression, got ${c2!!.expression}", c2.expression.replace(" ", "").contains("x^2"))
    }

    @Test
    fun `search parses molar mass of water and compound interest`() {
        val chemRes = NaturalLanguageSearch.search("find the molar mass of water", enStrings, AngleMode.DEG)
        val chemCmd = chemRes.mapNotNull { it.command as? SearchCommand.ChemistryMolarMass }.firstOrNull()
        assertNotNull("Expected ChemistryMolarMass command in $chemRes", chemCmd)
        assertEquals("H2O", chemCmd!!.formula)

        val finRes = NaturalLanguageSearch.search("calculate compound interest", enStrings, AngleMode.DEG)
        val finCmd = finRes.mapNotNull { it.command as? SearchCommand.FinanceCalculator }.firstOrNull()
        assertNotNull("Expected FinanceCalculator command in $finRes", finCmd)
        assertEquals("COMPOUND", finCmd!!.calcTypeName)
    }

    @Test
    fun `search handles blank and unknown text gracefully`() {
        assertTrue(NaturalLanguageSearch.search("", enStrings, AngleMode.DEG).isEmpty())
        assertTrue(NaturalLanguageSearch.search("   ", enStrings, AngleMode.DEG).isEmpty())
        // Should not throw on arbitrary input
        val weird = NaturalLanguageSearch.search("convert ??? to !!!", enStrings, AngleMode.DEG)
        assertNotNull(weird)
    }

    // ------------------------------------------------------------------------
    // ExpressionEngine Edge Cases & Regressions
    // ------------------------------------------------------------------------

    @Test
    fun `expression engine normalize preserves cos without corrupting into cosqrt`() {
        val norm = ExpressionEngine.normalize("cos(60)")
        assertTrue("Normalized '$norm' should contain 'cos('", norm.contains("cos("))
        assertFalse("Normalized '$norm' must not contain 'cosqrt'", norm.contains("cosqrt"))
        assertEquals(0.5, evalAsDouble("cos(60)", AngleMode.DEG), 1e-9)
    }

    @Test
    fun `expression engine unary minus vs exponentiation precedence`() {
        assertEquals(-4.0, evalAsDouble("-2^2"), 1e-9)
        assertEquals(4.0, evalAsDouble("(-2)^2"), 1e-9)
        assertEquals(0.125, evalAsDouble("2^-3"), 1e-9)
    }

    @Test
    fun `expression engine supports multi-arg log and glued functions`() {
        assertEquals(3.0, evalAsDouble("log(8,2)"), 1e-9)
        assertEquals(0.5, evalAsDouble("sin30", AngleMode.DEG), 1e-9)
        assertEquals(3.0, evalAsDouble("sqrt9"), 1e-9)
    }

    @Test
    fun `expression engine returns DIV_ZERO on division by zero`() {
        val res = ExpressionEngine.evaluate("10/0", AngleMode.DEG)
        assertTrue("Expected EvalResult.Error(DIV_ZERO) but got $res", res is EvalResult.Error && res.code == EvalErrorCode.DIV_ZERO)
    }

    // ------------------------------------------------------------------------
    // ViewModel Search Navigation, Session Preservation & Bug Fixes
    // ------------------------------------------------------------------------

    @Test
    fun `viewModel search jump populates converter state preserves across tabs and back reopens search`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SuperCalcViewModel(app)

        vm.setSearchOpen(true)
        vm.updateSearch("150 cm to feet")
        val item = vm.searchResults.value.first { it.command is SearchCommand.UnitConversion }

        vm.openSearchResult(item)

        assertEquals(ToolDestination.CONVERTERS, vm.currentTool.value)
        assertFalse("Search overlay should close after opening result", vm.isSearchOpen.value)
        val conv = vm.converterState.value
        assertEquals("cm", conv.fromId)
        assertEquals("ft", conv.toId)
        assertEquals("150", conv.inputStr)

        // Switching to another tab and back must preserve converter state
        vm.navigateTo(ToolDestination.GRAPHING)
        vm.navigateTo(ToolDestination.CONVERTERS)
        assertEquals("cm", vm.converterState.value.fromId)
        assertEquals("ft", vm.converterState.value.toId)
        assertEquals("150", vm.converterState.value.inputStr)

        // Navigate back twice (CONVERTERS -> GRAPHING -> CONVERTERS -> CALCULATOR with search reopened)
        assertTrue(vm.navigateBack()) // to GRAPHING
        assertTrue(vm.navigateBack()) // to CONVERTERS
        assertTrue(vm.navigateBack()) // to CALCULATOR & reopen search
        assertEquals(ToolDestination.CALCULATOR, vm.currentTool.value)
        assertTrue("Back from search target should reopen search overlay", vm.isSearchOpen.value)
        assertEquals("150 cm to feet", vm.searchQuery.value)
    }

    @Test
    fun `viewModel routes chemistry finance and graph search commands`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SuperCalcViewModel(app)

        vm.updateSearch("find the molar mass of water")
        val chemItem = vm.searchResults.value.first { it.command is SearchCommand.ChemistryMolarMass }
        vm.openSearchResult(chemItem)
        assertEquals(ToolDestination.CHEMISTRY, vm.currentTool.value)
        assertEquals(0, vm.chemistryState.value.tab)
        assertEquals("H2O", vm.chemistryState.value.formula)

        vm.updateSearch("calculate compound interest")
        val finItem = vm.searchResults.value.first { it.command is SearchCommand.FinanceCalculator }
        vm.openSearchResult(finItem)
        assertEquals(ToolDestination.FINANCE, vm.currentTool.value)
        assertEquals(FinanceCalcType.COMPOUND, vm.financeState.value.calcType)

        vm.updateSearch("graph x²")
        val graphItem = vm.searchResults.value.first { it.command is SearchCommand.GraphExpression }
        vm.openSearchResult(graphItem)
        assertEquals(ToolDestination.GRAPHING, vm.currentTool.value)
        assertTrue(
            "Expected graph functions to contain x^2, got ${vm.graphState.value.functions}",
            vm.graphState.value.functions.any { it.expression.replace(" ", "").contains("x^2") },
        )
    }

    @Test
    fun `viewModel toggleSign handles zero and justEvaluated and memory toasts updated value`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SuperCalcViewModel(app)

        // Toggle sign on initial "0" does not produce "-0"
        vm.onCalcToggleSign()
        assertFalse(vm.calc.value.expression.startsWith("-"))

        // Evaluate 5+3 = 8, then toggle sign -> -8
        vm.onCalcKey("5")
        vm.onCalcKey("+")
        vm.onCalcKey("3")
        vm.onCalcEquals()
        assertEquals("8", vm.calc.value.displayResult)
        vm.onCalcToggleSign()
        assertTrue("Expected negated expression starting with - or −, got '${vm.calc.value.expression}'", vm.calc.value.expression.startsWith("-") || vm.calc.value.expression.startsWith("−"))

        // Memory add should toast the NEW value (not stale 0)
        vm.memoryClear()
        vm.onCalcClear()
        vm.onCalcKey("7")
        vm.onCalcEquals()
        vm.memoryAdd()
        val toastAfterAdd = vm.toastMessage.value ?: ""
        assertTrue("Expected toast to contain updated memory value '7', got '$toastAfterAdd'", toastAfterAdd.contains("7"))

        vm.onCalcClear()
        vm.onCalcKey("2")
        vm.onCalcEquals()
        vm.memorySub()
        val toastAfterSub = vm.toastMessage.value ?: ""
        assertTrue("Expected toast to contain updated memory value '5', got '$toastAfterSub'", toastAfterSub.contains("5"))
    }
}
