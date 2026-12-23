package com.supercalc.app.ui

import androidx.compose.runtime.Immutable
import com.supercalc.app.core.engine.ChemElement
import com.supercalc.app.core.engine.FinanceCalcType
import com.supercalc.app.core.engine.GraphFunction
import com.supercalc.app.core.engine.GraphMode
import com.supercalc.app.core.engine.SpecializedToolsEngine
import com.supercalc.app.ui.theme.GraphSeriesColors

@Immutable
data class ConverterSessionState(
    val tab: Int = 0,
    val catIndex: Int = 0,
    val fromId: String = "mi",
    val toId: String = "km",
    val inputStr: String = "50",
    val toolSearch: String = "",
    val activeToolId: String = SpecializedToolsEngine.all.first().id,
    val specializedInputs: Map<String, List<String>> = emptyMap(),
    val lastCommandId: Long = 0L,
)

@Immutable
data class FinanceSessionState(
    val tab: Int = 0,
    val calcType: FinanceCalcType = FinanceCalcType.COMPOUND,
    val fxAmount: String = "100",
    val fxFrom: String = "USD",
    val fxTo: String = "EUR",
    val fxFeePct: String = "0",
    val customRateStr: String = "",
    val metalUnitIdx: Int = 0,
    val calcInputs: Map<String, List<String>> = emptyMap(),
    val lastCommandId: Long = 0L,
)

@Immutable
data class GraphSessionState(
    val mode: GraphMode = GraphMode.CARTESIAN,
    val functions: List<GraphFunction> = listOf(
        GraphFunction("f1", "sin(x)", "cos(t)", GraphSeriesColors[0], true),
        GraphFunction("f2", "0.25*x^2 - 1", "sin(t)", GraphSeriesColors[1], true),
    ),
    val newExpr: String = "cos(x)",
    val newExprY: String = "sin(2*t)",
    val surfaceExpr: String = "sin(sqrt(x^2+y^2))",
    val xMin: Double = -8.0,
    val xMax: Double = 8.0,
    val yMin: Double = -6.0,
    val yMax: Double = 6.0,
    val showGrid: Boolean = true,
    val showTangent: Boolean = false,
    val tangentX: Float = 1.0f,
    val showArea: Boolean = false,
    val yaw: Float = 0.65f,
    val pitch: Float = 0.55f,
    val lastCommandId: Long = 0L,
)

@Immutable
data class ChemistrySessionState(
    val tab: Int = 0,
    val formula: String = "H2SO4",
    val selectedElement: ChemElement? = null,
    val elementSearch: String = "",
    val lastCommandId: Long = 0L,
)

@Immutable
data class ScientificSessionState(
    val tab: Int = 0,
    val isSecond: Boolean = false,
    val isHyp: Boolean = false,
)

@Immutable
data class MathSessionState(
    val tab: Int = 0,
    val qa: String = "1",
    val qb: String = "-5",
    val qc: String = "6",
    val a1: String = "2",
    val b1: String = "3",
    val c1: String = "8",
    val a2: String = "1",
    val b2: String = "-1",
    val c2: String = "-1",
    val polyStr: String = "1, -6, 11, -6",
    val m00: String = "4",
    val m01: String = "7",
    val m10: String = "2",
    val m11: String = "6",
    val vax: String = "1",
    val vay: String = "2",
    val vaz: String = "3",
    val vbx: String = "4",
    val vby: String = "5",
    val vbz: String = "6",
    val expr: String = "x^2 * sin(x)",
    val x0: String = "1.5",
    val aStr: String = "0",
    val bStr: String = "3.14159",
    val sumExpr: String = "1/k^2",
    val kStart: String = "1",
    val kEnd: String = "100",
    val odeExpr: String = "x - y",
)

@Immutable
data class StatsSessionState(
    val tab: Int = 0,
    val rawData: String = "12, 15, 18, 22, 22, 24, 29, 31, 35, 42",
    val xyData: String = "1,2; 2,4.1; 3,5.9; 4,8.2; 5,9.8; 6,12.1",
    val chartKind: Int = 0,
)

@Immutable
data class ProgrammerSessionState(
    val input: String = "255",
    val inputBase: Int = 10,
    val bitWidth: Int = 8,
    val signed: Boolean = false,
    val operandBStr: String = "15",
)
