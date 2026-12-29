package com.supercalc.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.supercalc.app.core.engine.AdvancedMathEngine
import com.supercalc.app.core.engine.ExpressionEngine
import com.supercalc.app.core.engine.GraphAnalysis
import com.supercalc.app.core.engine.GraphFunction
import com.supercalc.app.core.engine.GraphMode
import com.supercalc.app.core.engine.GraphingEngine
import com.supercalc.app.core.export.ExportManager
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.core.model.AngleMode
import com.supercalc.app.core.model.AppPreferences
import com.supercalc.app.core.model.GraphQuality
import com.supercalc.app.ui.components.GlassCard
import com.supercalc.app.ui.components.GlassTier
import com.supercalc.app.ui.components.StatusBadge
import com.supercalc.app.ui.components.UltraChip
import com.supercalc.app.ui.components.UltraSlider
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.components.ultraSurface
import com.supercalc.app.ui.theme.GraphSeriesColors
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.MonoFontFamily
import com.supercalc.app.ui.theme.UltraMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GraphingScreen(
    prefs: AppPreferences,
    sessionState: com.supercalc.app.ui.GraphSessionState,
    onUpdateSession: ((com.supercalc.app.ui.GraphSessionState) -> com.supercalc.app.ui.GraphSessionState) -> Unit,
    onPinWorkspace: (String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val context = LocalContext.current

    val mode = sessionState.mode
    val functions = sessionState.functions
    val newExpr = sessionState.newExpr
    val newExprY = sessionState.newExprY
    val surfaceExpr = sessionState.surfaceExpr
    val xMin = sessionState.xMin
    val xMax = sessionState.xMax
    val yMin = sessionState.yMin
    val yMax = sessionState.yMax
    val showGrid = sessionState.showGrid
    val showTangent = sessionState.showTangent
    val tangentX = sessionState.tangentX
    val showArea = sessionState.showArea
    val yaw = sessionState.yaw
    val pitch = sessionState.pitch

    val drawProgress = remember { Animatable(1f) }
    LaunchedEffect(functions, mode, surfaceExpr) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(
            1f,
            animationSpec = tween(
                durationMillis = if (prefs.batterySaverMode) 0 else 440,
                easing = UltraMotion.StandardEasing,
            ),
        )
    }

    val sampleCount = when (prefs.graphQuality) {
        GraphQuality.HIGH -> 320
        GraphQuality.BALANCED -> 200
        GraphQuality.BATTERY_SAVER -> 110
    }

    var sampledCurves by remember { mutableStateOf<Map<String, List<Pair<Double, Double>>>>(emptyMap()) }
    var implicitPoints by remember { mutableStateOf<List<Pair<Double, Double>>>(emptyList()) }
    var surfaceGrid by remember { mutableStateOf<Array<DoubleArray>>(emptyArray()) }
    var analysis by remember { mutableStateOf(GraphAnalysis(emptyList(), emptyList(), emptyList(), null)) }

    LaunchedEffect(functions, xMin, xMax, yMin, yMax, mode, surfaceExpr, showArea, sampleCount) {
        withContext(Dispatchers.Default) {
            when (mode) {
                GraphMode.CARTESIAN -> {
                    val map = functions.filter { it.visible }.associate { fn ->
                        fn.id to GraphingEngine.sampleCartesian(fn.expression, xMin, xMax, sampleCount, AngleMode.RAD)
                    }
                    sampledCurves = map
                    analysis = GraphingEngine.analyze(functions, xMin, xMax, showArea, -2.0, 2.0)
                }
                GraphMode.PARAMETRIC -> {
                    sampledCurves = functions.filter { it.visible }.associate { fn ->
                        fn.id to GraphingEngine.sampleParametric(fn.expression, fn.expressionY, 0.0, 2.0 * PI, sampleCount)
                    }
                }
                GraphMode.POLAR -> {
                    sampledCurves = functions.filter { it.visible }.associate { fn ->
                        fn.id to GraphingEngine.samplePolar(fn.expression, 4.0 * PI, sampleCount)
                    }
                }
                GraphMode.IMPLICIT -> {
                    val primary = functions.firstOrNull { it.visible }?.expression ?: "x^2+y^2-9"
                    implicitPoints = GraphingEngine.sampleImplicit(primary, xMin, xMax, yMin, yMax, 46)
                }
                GraphMode.SURFACE_3D -> {
                    surfaceGrid = GraphingEngine.sampleSurface3D(surfaceExpr, 4.0, if (prefs.graphQuality == GraphQuality.BATTERY_SAVER) 14 else 20)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Refined Mode Rail
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val modes = listOf(
                GraphMode.CARTESIAN to strings.cartesian,
                GraphMode.PARAMETRIC to strings.parametric,
                GraphMode.POLAR to strings.polar,
                GraphMode.IMPLICIT to strings.implicit,
                GraphMode.SURFACE_3D to strings.surface3d,
            )
            modes.forEach { (m, label) ->
                UltraChip(
                    selected = mode == m,
                    label = label,
                    onClick = {
                        onUpdateSession { cur ->
                            val nextFns = when {
                                m == GraphMode.IMPLICIT && cur.functions.firstOrNull()?.expression?.contains("y") != true ->
                                    listOf(GraphFunction("imp", "x^2 + y^2 - 9", "sin(t)", GraphSeriesColors[0], true))
                                m == GraphMode.POLAR && cur.functions.firstOrNull()?.expression == "sin(x)" ->
                                    listOf(GraphFunction("pol", "3*cos(4*t)", "sin(t)", GraphSeriesColors[0], true))
                                m == GraphMode.PARAMETRIC ->
                                    listOf(GraphFunction("par", "3*cos(t)", "2*sin(2*t)", GraphSeriesColors[0], true))
                                else -> cur.functions
                            }
                            cur.copy(mode = m, functions = nextFns)
                        }
                    },
                )
            }
        }

        // Interactive Canvas Card
        GlassCard(padding = 8.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (colors.isDark) Color(0xFF07070A) else Color(0xFFF9F9FC))
                    .pointerInput(mode) {
                        if (mode == GraphMode.SURFACE_3D) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                onUpdateSession { cur ->
                                    cur.copy(
                                        yaw = cur.yaw + drag.x * 0.01f,
                                        pitch = (cur.pitch + drag.y * 0.01f).coerceIn(-1.2f, 1.2f),
                                    )
                                }
                            }
                        } else {
                            detectTransformGestures { _, pan, zoom, _ ->
                                onUpdateSession { cur ->
                                    val xSpan = cur.xMax - cur.xMin
                                    val ySpan = cur.yMax - cur.yMin
                                    val dxWorld = -pan.x / size.width * xSpan
                                    val dyWorld = pan.y / size.height * ySpan
                                    val cx = (cur.xMin + cur.xMax) / 2.0 + dxWorld
                                    val cy = (cur.yMin + cur.yMax) / 2.0 + dyWorld
                                    val z = zoom.coerceIn(0.5f, 2.0f).toDouble()
                                    val newHalfX = (xSpan / 2.0 / z).coerceIn(0.25, 250.0)
                                    val newHalfY = (ySpan / 2.0 / z).coerceIn(0.25, 250.0)
                                    cur.copy(
                                        xMin = cx - newHalfX,
                                        xMax = cx + newHalfX,
                                        yMin = cy - newHalfY,
                                        yMax = cy + newHalfY,
                                    )
                                }
                            }
                        }
                    }
                    .testTag("graph_canvas"),
            ) {
                val progress = drawProgress.value
                val axisCol = colors.textSecondary.copy(alpha = 0.65f)
                val gridCol = colors.divider.copy(alpha = 0.7f)
                val accentCol = colors.operatorKey

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    if (mode == GraphMode.SURFACE_3D) {
                        val grid = surfaceGrid
                        if (grid.size > 1) {
                            val n = grid.size
                            val cosY = cos(yaw); val sinY = sin(yaw)
                            val cosP = cos(pitch); val sinP = sin(pitch)
                            fun proj(ix: Int, iy: Int, z: Double): Offset {
                                val x = -4.0 + 8.0 * ix / (n - 1)
                                val y = -4.0 + 8.0 * iy / (n - 1)
                                val xr = x * cosY - y * sinY
                                val yr = x * sinY + y * cosY
                                val y2 = yr * cosP - z * sinP
                                val scale = minOf(w, h) / 13.5f
                                return Offset(w / 2f + (xr * scale).toFloat(), h / 2f - (y2 * scale * 0.9f).toFloat())
                            }
                            for (r in 0 until n) {
                                val path = Path()
                                for (c in 0 until n) {
                                    val p = proj(c, r, grid[r][c])
                                    if (c == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                                }
                                drawPath(path, accentCol.copy(alpha = 0.45f + 0.45f * r / n), style = Stroke(2.2f))
                            }
                            for (c in 0 until n) {
                                val path = Path()
                                for (r in 0 until n) {
                                    val p = proj(c, r, grid[r][c])
                                    if (r == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                                }
                                drawPath(path, Color(0xFF0A84FF).copy(alpha = 0.35f + 0.4f * c / n), style = Stroke(1.8f))
                            }
                        }
                        return@Canvas
                    }

                    fun toScreen(x: Double, y: Double): Offset {
                        val sx = ((x - xMin) / (xMax - xMin)) * w
                        val sy = ((yMax - y) / (yMax - yMin)) * h
                        return Offset(sx.toFloat(), sy.toFloat())
                    }

                    if (showGrid) {
                        val xStep = niceStep(xMax - xMin)
                        val yStep = niceStep(yMax - yMin)
                        var gx = kotlin.math.ceil(xMin / xStep) * xStep
                        while (gx <= xMax) {
                            val sx = toScreen(gx, 0.0).x
                            drawLine(gridCol, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
                            gx += xStep
                        }
                        var gy = kotlin.math.ceil(yMin / yStep) * yStep
                        while (gy <= yMax) {
                            val sy = toScreen(0.0, gy).y
                            drawLine(gridCol, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                            gy += yStep
                        }
                    }

                    val origin = toScreen(0.0, 0.0)
                    if (origin.y in 0f..h) drawLine(axisCol, Offset(0f, origin.y), Offset(w, origin.y), strokeWidth = 2.2f)
                    if (origin.x in 0f..w) drawLine(axisCol, Offset(origin.x, 0f), Offset(origin.x, h), strokeWidth = 2.2f)

                    if (mode == GraphMode.IMPLICIT) {
                        implicitPoints.forEach { (px, py) ->
                            val o = toScreen(px, py)
                            drawCircle(accentCol, radius = 4f, center = o)
                        }
                        return@Canvas
                    }

                    if (mode == GraphMode.CARTESIAN && showArea) {
                        val primary = functions.firstOrNull { it.visible }
                        val pts = primary?.let { sampledCurves[it.id] }.orEmpty().filter { it.first in -2.0..2.0 && it.second.isFinite() }
                        if (pts.size >= 2) {
                            val areaPath = Path()
                            val start0 = toScreen(pts.first().first, 0.0)
                            areaPath.moveTo(start0.x, start0.y)
                            pts.forEach { (x, y) ->
                                val s = toScreen(x, y)
                                areaPath.lineTo(s.x, s.y)
                            }
                            val end0 = toScreen(pts.last().first, 0.0)
                            areaPath.lineTo(end0.x, end0.y)
                            areaPath.close()
                            drawPath(
                                areaPath,
                                brush = Brush.verticalGradient(listOf(accentCol.copy(alpha = 0.34f), accentCol.copy(alpha = 0.04f))),
                            )
                        }
                    }

                    functions.filter { it.visible }.forEach { fn ->
                        val pts = sampledCurves[fn.id].orEmpty()
                        val limit = (pts.size * progress).toInt().coerceAtLeast(0)
                        val path = Path()
                        var penDown = false
                        var prevY = 0f
                        for (i in 0 until limit) {
                            val (x, y) = pts[i]
                            if (!x.isFinite() || !y.isFinite() || kotlin.math.abs(y) > 1e5) {
                                penDown = false
                                continue
                            }
                            val s = toScreen(x, y)
                            if (penDown && kotlin.math.abs(s.y - prevY) > h * 1.4f) penDown = false
                            if (!penDown) {
                                path.moveTo(s.x, s.y)
                                penDown = true
                            } else {
                                path.lineTo(s.x, s.y)
                            }
                            prevY = s.y
                        }
                        // Soft subtle glow under curve + crisp foreground stroke
                        drawPath(path, fn.color.copy(alpha = 0.25f), style = Stroke(width = 11f, cap = StrokeCap.Round))
                        drawPath(path, fn.color, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                    }

                    if (mode == GraphMode.CARTESIAN) {
                        analysis.roots.forEach { r ->
                            drawCircle(Color(0xFF30D158), radius = 6.5f, center = toScreen(r, 0.0))
                        }
                        analysis.intersections.forEach { (ix, iy) ->
                            drawCircle(Color(0xFFFFD60A), radius = 6.5f, center = toScreen(ix, iy))
                        }
                        if (showTangent) {
                            val expr = functions.firstOrNull { it.visible }?.expression ?: return@Canvas
                            val tx = tangentX.toDouble()
                            val ty = ExpressionEngine.evalDouble(expr, AngleMode.RAD, mapOf("x" to tx))
                            val slope = AdvancedMathEngine.numericalDerivative(expr, tx, AngleMode.RAD)
                            if (ty.isFinite() && slope.isFinite()) {
                                val p1 = toScreen(xMin, ty + slope * (xMin - tx))
                                val p2 = toScreen(xMax, ty + slope * (xMax - tx))
                                drawLine(Color(0xFFBF5AF2), p1, p2, strokeWidth = 3f)
                                drawCircle(Color(0xFFBF5AF2), radius = 7.5f, center = toScreen(tx, ty))
                            }
                        }
                    }
                }

                // Floating Glass Toolbar Pill inside canvas
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .ultraSurface(shape = CircleShape, tier = GlassTier.TIER_2, shadowElevation = 6.dp)
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onUpdateSession { it.copy(showGrid = !it.showGrid) } }) {
                        Icon(Icons.Outlined.GridOn, contentDescription = strings.grid, tint = if (showGrid) colors.operatorKey else colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onUpdateSession { it.copy(xMin = -8.0, xMax = 8.0, yMin = -6.0, yMax = 6.0, yaw = 0.65f, pitch = 0.55f) } }) {
                        Icon(Icons.Outlined.FitScreen, contentDescription = strings.autoScale, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = {
                        val reportLines = functions.map { "y = ${it.expression}" } +
                            listOf("Roots: ${analysis.roots.joinToString { "%.3f".format(it) }}")
                        ExportManager.shareBitmapPng(context, "graph_export.png", ExportManager.renderLinesToBitmap("SuperCalc — Graph", reportLines))
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = strings.exportImage, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Cartesian Analysis Controls
        if (mode == GraphMode.CARTESIAN) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                UltraChip(selected = showTangent, label = strings.tangent, onClick = { onUpdateSession { it.copy(showTangent = !it.showTangent) } })
                UltraChip(selected = showArea, label = "${strings.integralArea} [−2, 2]", onClick = { onUpdateSession { it.copy(showArea = !it.showArea) } })
                if (analysis.roots.isNotEmpty()) {
                    StatusBadge("${strings.roots}: ${analysis.roots.take(3).joinToString { "%.2f".format(it) }}", colors.positive)
                }
                if (analysis.intersections.isNotEmpty()) {
                    StatusBadge("${strings.intersections}: ${analysis.intersections.size}", colors.warning)
                }
                analysis.areaApprox?.let { a ->
                    StatusBadge("∫ = %.3f".format(a), colors.operatorKey)
                }
            }
            if (showTangent) {
                val expr = functions.firstOrNull { it.visible }?.expression ?: "x"
                val slope = AdvancedMathEngine.numericalDerivative(expr, tangentX.toDouble(), AngleMode.RAD)
                GlassCard(padding = 18.dp) {
                    Text("x₀ = %.2f  ·  f'(x₀) ≈ %.4f".format(tangentX, slope), fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    UltraSlider(value = tangentX, onValueChange = { v -> onUpdateSession { it.copy(tangentX = v) } }, valueRange = xMin.toFloat()..xMax.toFloat())
                }
            }
        }

        // Equations Editor
        if (mode == GraphMode.SURFACE_3D) {
            GlassCard(padding = 18.dp) {
                UltraTextField(
                    value = surfaceExpr,
                    onValueChange = { v -> onUpdateSession { it.copy(surfaceExpr = v) } },
                    label = "z = f(x, y)",
                    fontFamily = MonoFontFamily,
                )
                Spacer(Modifier.height(8.dp))
                Text("Drag the 3D surface to rotate.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        } else {
            GlassCard(padding = 18.dp) {
                functions.forEach { fn ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceHighlight.copy(alpha = 0.45f))
                            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(fn.color))
                        Spacer(Modifier.width(12.dp))
                        com.supercalc.app.ui.components.MathText(
                            text = when (mode) {
                                GraphMode.PARAMETRIC -> "(${fn.expression}, ${fn.expressionY})"
                                GraphMode.POLAR -> "r(t) = ${fn.expression}"
                                GraphMode.IMPLICIT -> "${fn.expression} = 0"
                                else -> "y = ${fn.expression}"
                            },
                            fontFamily = MonoFontFamily,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = {
                            onUpdateSession { cur ->
                                cur.copy(functions = cur.functions.map { if (it.id == fn.id) it.copy(visible = !it.visible) else it })
                            }
                        }) {
                            Icon(if (fn.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        if (functions.size > 1) {
                            IconButton(onClick = {
                                onUpdateSession { cur ->
                                    cur.copy(functions = cur.functions.filterNot { it.id == fn.id })
                                }
                            }) {
                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = colors.negative, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UltraTextField(
                        value = newExpr,
                        onValueChange = { v -> onUpdateSession { it.copy(newExpr = v) } },
                        label = if (mode == GraphMode.PARAMETRIC) "x(t)" else if (mode == GraphMode.POLAR) "r(t)" else "f(x)",
                        fontFamily = MonoFontFamily,
                        modifier = Modifier.weight(1f),
                        testTag = "graph_expr_input",
                    )
                    if (mode == GraphMode.PARAMETRIC) {
                        UltraTextField(
                            value = newExprY,
                            onValueChange = { v -> onUpdateSession { it.copy(newExprY = v) } },
                            label = "y(t)",
                            fontFamily = MonoFontFamily,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.operatorKey)
                            .clickable {
                                if (newExpr.isNotBlank()) {
                                    val trimmed = newExpr.trim()
                                    val trimmedY = newExprY.trim()
                                    onUpdateSession { cur ->
                                        val nextColor = GraphSeriesColors[cur.functions.size % GraphSeriesColors.size]
                                        cur.copy(functions = cur.functions + GraphFunction("f${System.nanoTime()}", trimmed, trimmedY, nextColor, true))
                                    }
                                    onPinWorkspace("Graph", trimmed, trimmed)
                                }
                            }
                            .testTag("graph_add_btn"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = strings.addFunctionPlot, tint = colors.operatorKeyContent)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun niceStep(span: Double): Double {
    val raw = span / 8.0
    val pow10 = Math.pow(10.0, kotlin.math.floor(kotlin.math.log10(raw.coerceAtLeast(1e-6))))
    val n = raw / pow10
    return when {
        n < 1.5 -> pow10
        n < 3.5 -> 2.0 * pow10
        n < 7.5 -> 5.0 * pow10
        else -> 10.0 * pow10
    }
}
