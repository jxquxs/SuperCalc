package com.supercalc.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.supercalc.app.core.feedback.LocalUiFeedback
import com.supercalc.app.core.feedback.UiFeedback
import com.supercalc.app.core.localization.LocalStrings
import com.supercalc.app.core.localization.stringsFor
import com.supercalc.app.core.model.ToolDestination
import com.supercalc.app.ui.SuperCalcViewModel
import com.supercalc.app.ui.components.GlassTier
import com.supercalc.app.ui.components.LiquidGlassBackdrop
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.components.ultraSurface
import com.supercalc.app.ui.theme.SuperCalcTheme
import com.supercalc.app.ui.theme.LocalGlassSpec
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.UltraMotion
import com.supercalc.app.ui.theme.adaptiveBlur
import kotlinx.coroutines.delay

fun iconForTool(dest: ToolDestination): ImageVector = when (dest) {
    ToolDestination.CALCULATOR -> Icons.Outlined.Calculate
    ToolDestination.SCIENTIFIC -> Icons.Outlined.Science
    ToolDestination.GRAPHING -> Icons.Outlined.ShowChart
    ToolDestination.CONVERTERS -> Icons.Outlined.SwapHoriz
    ToolDestination.FINANCE -> Icons.Outlined.TrendingUp
    ToolDestination.CHEMISTRY -> Icons.Outlined.Biotech
    ToolDestination.MATHEMATICS -> Icons.Outlined.Functions
    ToolDestination.STATISTICS -> Icons.Outlined.Analytics
    ToolDestination.PROGRAMMER -> Icons.Outlined.Code
    ToolDestination.HISTORY -> Icons.Outlined.History
    ToolDestination.SAFE_SPACE -> Icons.Outlined.Lock
    ToolDestination.SETTINGS -> Icons.Outlined.Settings
}

private fun badgeColorForTool(dest: ToolDestination): Color = when (dest) {
    ToolDestination.CALCULATOR -> Color(0xFFFF9F0A)
    ToolDestination.SCIENTIFIC -> Color(0xFF5E5CE6)
    ToolDestination.GRAPHING -> Color(0xFF0A84FF)
    ToolDestination.CONVERTERS -> Color(0xFF30D158)
    ToolDestination.FINANCE -> Color(0xFF32ADE6)
    ToolDestination.CHEMISTRY -> Color(0xFF00C7BE)
    ToolDestination.MATHEMATICS -> Color(0xFFBF5AF2)
    ToolDestination.STATISTICS -> Color(0xFFFF375F)
    ToolDestination.PROGRAMMER -> Color(0xFF64D2FF)
    ToolDestination.HISTORY -> Color(0xFF8E8E93)
    ToolDestination.SAFE_SPACE -> Color(0xFFFF453A)
    ToolDestination.SETTINGS -> Color(0xFF636366)
}

@Composable
fun SuperCalcApp(
    viewModel: SuperCalcViewModel,
    onRequestBiometric: ((onSuccess: () -> Unit) -> Unit)? = null,
    onSecureScreenChanged: (Boolean) -> Unit = {},
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val currentTool by viewModel.currentTool.collectAsStateWithLifecycle()
    val calc by viewModel.calc.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val workspace by viewModel.workspace.collectAsStateWithLifecycle()
    val customConstants by viewModel.customConstants.collectAsStateWithLifecycle()
    val customFunctions by viewModel.customFunctions.collectAsStateWithLifecycle()
    val customUnits by viewModel.customUnits.collectAsStateWithLifecycle()
    val marketQuotes by viewModel.marketQuotes.collectAsStateWithLifecycle()
    val isRefreshingMarket by viewModel.isRefreshingMarket.collectAsStateWithLifecycle()
    val marketStatus by viewModel.marketStatus.collectAsStateWithLifecycle()
    val fxHistory by viewModel.fxHistory.collectAsStateWithLifecycle()
    val vaultEntries by viewModel.vaultEntries.collectAsStateWithLifecycle()
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val showSearchBar by viewModel.isSearchOpen.collectAsStateWithLifecycle()
    val converterState by viewModel.converterState.collectAsStateWithLifecycle()
    val financeState by viewModel.financeState.collectAsStateWithLifecycle()
    val graphState by viewModel.graphState.collectAsStateWithLifecycle()
    val chemistryState by viewModel.chemistryState.collectAsStateWithLifecycle()
    val scientificState by viewModel.scientificState.collectAsStateWithLifecycle()
    val mathState by viewModel.mathState.collectAsStateWithLifecycle()
    val statsState by viewModel.statsState.collectAsStateWithLifecycle()
    val programmerState by viewModel.programmerState.collectAsStateWithLifecycle()
    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()

    val strings = remember(prefs.language) { stringsFor(prefs.language) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showWorkspaceStrip by remember { mutableStateOf(false) }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2600L)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(currentTool) {
        onSecureScreenChanged(currentTool == ToolDestination.SAFE_SPACE)
    }

    when {
        showToolsSheet -> BackHandler { showToolsSheet = false }
        showSearchBar -> BackHandler { viewModel.setSearchOpen(false) }
        showWorkspaceStrip -> BackHandler { showWorkspaceStrip = false }
        currentTool != ToolDestination.CALCULATOR -> BackHandler {
            if (!viewModel.navigateBack()) viewModel.navigateTo(ToolDestination.CALCULATOR, addToStack = false)
        }
    }

    SuperCalcTheme(
        themeMode = prefs.themeMode,
        liquidGlassEnabled = prefs.liquidGlassEnabled,
        glassIntensity = prefs.glassIntensity,
        accentPreset = prefs.accentPreset,
        animationIntensity = prefs.animationIntensity,
        batterySaverMode = prefs.batterySaverMode,
        highContrast = prefs.highContrast,
    ) {
        val uiFeedback = remember(viewModel) { UiFeedback(tap = viewModel::uiTap) }
        CompositionLocalProvider(LocalStrings provides strings, LocalUiFeedback provides uiFeedback) {
            val colors = LocalUltraColors.current
            val glass = LocalGlassSpec.current
            val motion = LocalMotionConfig.current

            // Brief, tasteful transition blur pulse on screen switches (API 31+ & full motion only)
            val transBlur = remember { Animatable(0f) }
            LaunchedEffect(currentTool) {
                if (motion.transitionBlurEnabled) {
                    transBlur.snapTo(8f)
                    transBlur.animateTo(0f, tween(280, easing = UltraMotion.StandardEasing))
                } else {
                    transBlur.snapTo(0f)
                }
            }

            LiquidGlassBackdrop {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWide = maxWidth >= 680.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isWide) {
                            // Sleek Adaptive Translucent Side Rail
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(78.dp)
                                    .fillMaxHeight()
                                    .padding(vertical = 12.dp, horizontal = 8.dp)
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                                    .ultraSurface(
                                        shape = RoundedCornerShape(26.dp),
                                        tier = GlassTier.TIER_2,
                                        shadowElevation = if (glass.enabled) 12.dp else 0.dp,
                                    )
                                    .padding(vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val railItems = buildList {
                                    addAll(prefs.pinnedTools.take(6))
                                    if (ToolDestination.HISTORY !in this) add(ToolDestination.HISTORY)
                                    if (ToolDestination.SETTINGS !in this) add(ToolDestination.SETTINGS)
                                }
                                railItems.forEach { dest ->
                                    DockIconButton(
                                        icon = iconForTool(dest),
                                        contentDescription = strings.toolName(dest),
                                        selected = currentTool == dest,
                                        onClick = { viewModel.navigateTo(dest) },
                                        testTag = "rail_${dest.route}",
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                DockIconButton(
                                    icon = Icons.Rounded.Apps,
                                    contentDescription = strings.allTools,
                                    selected = showToolsSheet,
                                    accentAlways = true,
                                    onClick = { showToolsSheet = true },
                                    testTag = "rail_all_tools",
                                )
                            }
                        }

                        // Main Shell Column
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .adaptiveBlur(
                                    radius = if (showToolsSheet && motion.transitionBlurEnabled) 10.dp else 0.dp,
                                    enabled = showToolsSheet && motion.transitionBlurEnabled,
                                ),
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Minimal iOS Top Chrome
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.statusBars)
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            AnimatedVisibility(
                                                visible = currentTool != ToolDestination.CALCULATOR,
                                                enter = fadeIn() + scaleIn(initialScale = 0.8f),
                                                exit = fadeOut() + scaleOut(targetScale = 0.8f),
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        if (!viewModel.navigateBack()) viewModel.navigateTo(ToolDestination.CALCULATOR, false)
                                                    },
                                                    modifier = Modifier
                                                        .padding(end = 4.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (glass.enabled) colors.surfaceElevated.copy(alpha = glass.tier2Alpha)
                                                            else Color.Transparent,
                                                        ),
                                                ) {
                                                    Icon(
                                                        Icons.AutoMirrored.Outlined.ArrowBack,
                                                        contentDescription = strings.close,
                                                        tint = colors.textPrimary,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                            AnimatedContent(
                                                targetState = strings.toolName(currentTool),
                                                transitionSpec = {
                                                    (fadeIn(tween(180)) + slideInHorizontally { it / 6 }) togetherWith
                                                        (fadeOut(tween(140)) + slideOutHorizontally { -it / 6 })
                                                },
                                                label = "top_title",
                                            ) { title ->
                                                Text(
                                                    text = if (currentTool == ToolDestination.CALCULATOR) "" else title,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        // Minimal Circular Glass Action Cluster
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier
                                                .ultraSurface(
                                                    shape = CircleShape,
                                                    tier = GlassTier.TIER_1,
                                                    tintOverride = if (glass.enabled) colors.surfaceElevated else colors.surface,
                                                )
                                                .padding(horizontal = 4.dp),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val opening = !showSearchBar
                                                    viewModel.setSearchOpen(opening)
                                                    if (opening) showWorkspaceStrip = false
                                                },
                                                modifier = Modifier.testTag("top_search_btn"),
                                            ) {
                                                Icon(
                                                    if (showSearchBar) Icons.Outlined.Close else Icons.Outlined.Search,
                                                    contentDescription = strings.searchPlaceholder,
                                                    tint = if (showSearchBar) colors.operatorKey else colors.textPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    showWorkspaceStrip = !showWorkspaceStrip
                                                    if (showWorkspaceStrip) viewModel.setSearchOpen(false)
                                                },
                                                modifier = Modifier.testTag("top_workspace_btn"),
                                            ) {
                                                Icon(
                                                    if (showWorkspaceStrip) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                    contentDescription = strings.workspace,
                                                    tint = if (showWorkspaceStrip || workspace.isNotEmpty()) colors.operatorKey else colors.textSecondary,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.navigateTo(ToolDestination.HISTORY) },
                                                modifier = Modifier.testTag("top_history_btn"),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.History,
                                                    contentDescription = strings.toolName(ToolDestination.HISTORY),
                                                    tint = if (currentTool == ToolDestination.HISTORY) colors.operatorKey else colors.textPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.navigateTo(ToolDestination.SETTINGS) },
                                                modifier = Modifier.testTag("top_settings_btn"),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Settings,
                                                    contentDescription = strings.toolName(ToolDestination.SETTINGS),
                                                    tint = if (currentTool == ToolDestination.SETTINGS) colors.operatorKey else colors.textSecondary,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                    }

                                    // Expandable Unified Natural-Language Search
                                    AnimatedVisibility(
                                        visible = showSearchBar,
                                        enter = fadeIn(tween(180)) + expandVertically(tween(UltraMotion.drawerDuration(motion.effectiveEnabled))),
                                        exit = fadeOut(tween(140)) + shrinkVertically(tween(UltraMotion.drawerDuration(motion.effectiveEnabled))),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 12.dp)
                                                .ultraSurface(shape = RoundedCornerShape(24.dp), tier = GlassTier.TIER_2)
                                                .padding(16.dp),
                                        ) {
                                            UltraTextField(
                                                value = searchQuery,
                                                onValueChange = { viewModel.updateSearch(it) },
                                                placeholder = strings.searchPlaceholder,
                                                leadingIcon = Icons.Outlined.Search,
                                                trailing = if (searchQuery.isNotEmpty()) {
                                                    {
                                                        IconButton(onClick = { viewModel.updateSearch("") }) {
                                                            Icon(Icons.Outlined.Close, contentDescription = strings.clear, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                } else null,
                                                testTag = "unified_search_input",
                                            )
                                            if (searchQuery.isNotBlank()) {
                                                Spacer(Modifier.height(12.dp))
                                                if (searchResults.isEmpty()) {
                                                    Text(
                                                        strings.searchNoResults,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.textSecondary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                                    )
                                                } else {
                                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        searchResults.forEach { item ->
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clip(RoundedCornerShape(16.dp))
                                                                    .background(colors.surfaceHighlight.copy(alpha = if (glass.enabled) 0.50f else 0.72f))
                                                                    .clickable { viewModel.openSearchResult(item) }
                                                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                                                    .testTag("search_result_${item.id}"),
                                                            ) {
                                                                Box(
                                                                    contentAlignment = Alignment.Center,
                                                                    modifier = Modifier
                                                                        .size(36.dp)
                                                                        .clip(RoundedCornerShape(11.dp))
                                                                        .background(badgeColorForTool(item.target).copy(alpha = 0.18f)),
                                                                ) {
                                                                    Icon(iconForTool(item.target), contentDescription = null, tint = badgeColorForTool(item.target), modifier = Modifier.size(19.dp))
                                                                }
                                                                Spacer(Modifier.width(12.dp))
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                                    Spacer(Modifier.height(2.dp))
                                                                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                                }
                                                                item.previewValue?.let { pv ->
                                                                    Spacer(Modifier.width(10.dp))
                                                                    Text(
                                                                        pv,
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        color = if (item.isAmbiguous) colors.warning else colors.operatorKey,
                                                                        maxLines = 1,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                Spacer(Modifier.height(10.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    listOf("150 cm to feet", "50 miles to km", "25 USD to EUR", "graph x²", "molar mass of water").forEach { hint ->
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(colors.surfaceHighlight.copy(alpha = 0.7f))
                                                                .clickable { viewModel.updateSearch(hint) }
                                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                                        ) {
                                                            Text(hint, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Expandable Calculation Workspace Pinboard
                                    AnimatedVisibility(
                                        visible = showWorkspaceStrip,
                                        enter = fadeIn(tween(180)) + expandVertically(tween(UltraMotion.drawerDuration(motion.effectiveEnabled))),
                                        exit = fadeOut(tween(140)) + shrinkVertically(tween(UltraMotion.drawerDuration(motion.effectiveEnabled))),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 10.dp)
                                                .ultraSurface(shape = RoundedCornerShape(18.dp), tier = GlassTier.TIER_2)
                                                .padding(10.dp),
                                        ) {
                                            if (workspace.isEmpty()) {
                                                Text(strings.workspaceEmpty, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, modifier = Modifier.padding(4.dp))
                                            } else {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    workspace.forEach { w ->
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(14.dp))
                                                                .background(colors.operatorKey.copy(alpha = 0.14f))
                                                                .border(0.75.dp, colors.operatorKey.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                                                .clickable {
                                                                    viewModel.onCalcKey(w.output.replace(",", "").replace(" ", ""))
                                                                    viewModel.navigateTo(ToolDestination.CALCULATOR)
                                                                }
                                                                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                                                        ) {
                                                            Column {
                                                                Text(w.title, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
                                                                Text("${w.output} ${w.unit}".trim(), style = MaterialTheme.typography.labelLarge, color = colors.operatorKey, maxLines = 1)
                                                            }
                                                            IconButton(onClick = { viewModel.deleteWorkspaceItem(w) }) {
                                                                Icon(Icons.Outlined.Close, contentDescription = strings.delete, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Animated Fluid Screen Viewport with subtle transition blur
                                AnimatedContent(
                                    targetState = currentTool,
                                    transitionSpec = {
                                        if (!motion.effectiveEnabled) {
                                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                        } else {
                                            val forward = targetState.ordinal >= initialState.ordinal
                                            val inOffset = if (forward) { w: Int -> w / 10 } else { w: Int -> -w / 10 }
                                            val outOffset = if (forward) { w: Int -> -w / 14 } else { w: Int -> w / 14 }
                                            (fadeIn(tween(220, easing = UltraMotion.StandardEasing)) +
                                                scaleIn(initialScale = 0.97f, animationSpec = tween(260, easing = UltraMotion.StandardEasing)) +
                                                slideInHorizontally(tween(260, easing = UltraMotion.StandardEasing), inOffset)) togetherWith
                                                (fadeOut(tween(160, easing = UltraMotion.StandardEasing)) +
                                                    scaleOut(targetScale = 0.98f, animationSpec = tween(180)) +
                                                    slideOutHorizontally(tween(200, easing = UltraMotion.StandardEasing), outOffset))
                                        }
                                    },
                                    label = "screen_switch",
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .adaptiveBlur(
                                            radius = transBlur.value.dp,
                                            enabled = transBlur.value > 0.4f && motion.transitionBlurEnabled,
                                        ),
                                ) { dest ->
                                    val bottomSafe = if (!isWide) 96.dp else 0.dp
                                    Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomSafe)) {
                                        when (dest) {
                                            ToolDestination.CALCULATOR -> BasicCalculatorScreen(
                                                state = calc,
                                                prefs = prefs,
                                                onKey = viewModel::onCalcKey,
                                                onBackspace = viewModel::onCalcBackspace,
                                                onClear = viewModel::onCalcClear,
                                                onToggleSign = viewModel::onCalcToggleSign,
                                                onEquals = { viewModel.onCalcEquals("basic") },
                                                onMemoryAdd = viewModel::memoryAdd,
                                                onMemorySub = viewModel::memorySub,
                                                onMemoryRecall = viewModel::memoryRecall,
                                                onMemoryClear = viewModel::memoryClear,
                                                onCopy = viewModel::copyToClipboard,
                                                onPaste = viewModel::pasteFromClipboard,
                                                onPinWorkspace = { expr, out -> viewModel.pinToWorkspace(expr, ToolDestination.CALCULATOR, expr, out) },
                                                onToggleFraction = viewModel::toggleFractionMode,
                                                onVaultLongPress = viewModel::openSafeSpaceFromTrigger,
                                            )

                                            ToolDestination.SCIENTIFIC -> ScientificScreen(
                                                state = calc,
                                                prefs = prefs,
                                                sessionState = scientificState,
                                                onUpdateSession = viewModel::updateScientificState,
                                                customConstants = customConstants,
                                                customFunctions = customFunctions,
                                                onAngleModeChange = { m -> viewModel.prefsManager.update { it.copy(angleMode = m) } },
                                                onKey = viewModel::onCalcKey,
                                                onBackspace = viewModel::onCalcBackspace,
                                                onClear = viewModel::onCalcClear,
                                                onEquals = { viewModel.onCalcEquals("scientific") },
                                                onAddConstant = viewModel::addCustomConstant,
                                                onDeleteConstant = viewModel::deleteCustomConstant,
                                                onAddFunction = viewModel::addCustomFunction,
                                                onDeleteFunction = viewModel::deleteCustomFunction,
                                            )

                                            ToolDestination.GRAPHING -> GraphingScreen(
                                                prefs = prefs,
                                                sessionState = graphState,
                                                onUpdateSession = viewModel::updateGraphState,
                                                onPinWorkspace = { title, expr, out -> viewModel.pinToWorkspace(title, ToolDestination.GRAPHING, expr, out) },
                                            )

                                            ToolDestination.CONVERTERS -> ConvertersScreen(
                                                customUnits = customUnits,
                                                sessionState = converterState,
                                                onUpdateSession = viewModel::updateConverterState,
                                                onAddCustomUnit = viewModel::addCustomUnit,
                                                onDeleteCustomUnit = viewModel::deleteCustomUnit,
                                                onPinWorkspace = { title, expr, out, unit -> viewModel.pinToWorkspace(title, ToolDestination.CONVERTERS, expr, out, unit) },
                                                onSaveHistory = { expr, res -> viewModel.saveHistory(expr, res, "converter") },
                                            )

                                            ToolDestination.FINANCE -> FinanceMarketsScreen(
                                                quotes = marketQuotes,
                                                isRefreshing = isRefreshingMarket,
                                                marketStatus = marketStatus,
                                                fxHistory = fxHistory,
                                                hasMetalsKey = vaultState.hasMetalsApiKey,
                                                sessionState = financeState,
                                                onUpdateSession = viewModel::updateFinanceState,
                                                onRefresh = { viewModel.refreshMarkets(force = true) },
                                                onLoadFxHistory = viewModel::loadFxHistory,
                                                onOpenSettings = { viewModel.navigateTo(ToolDestination.SETTINGS) },
                                                onPinWorkspace = { title, out -> viewModel.pinToWorkspace(title, ToolDestination.FINANCE, title, out) },
                                            )

                                            ToolDestination.CHEMISTRY -> ChemistryScreen(
                                                sessionState = chemistryState,
                                                onUpdateSession = viewModel::updateChemistryState,
                                                onSaveHistory = { expr, res -> viewModel.saveHistory(expr, res, "chemistry") },
                                            )

                                            ToolDestination.MATHEMATICS -> AdvancedMathScreen(
                                                angleMode = prefs.angleMode,
                                                sessionState = mathState,
                                                onUpdateSession = viewModel::updateMathState,
                                                onSaveHistory = { expr, res -> viewModel.saveHistory(expr, res, "math") },
                                            )

                                            ToolDestination.STATISTICS -> StatisticsScreen(
                                                sessionState = statsState,
                                                onUpdateSession = viewModel::updateStatsState,
                                                onSaveHistory = { expr, res -> viewModel.saveHistory(expr, res, "stats") },
                                            )

                                            ToolDestination.PROGRAMMER -> ProgrammerScreen(
                                                sessionState = programmerState,
                                                onUpdateSession = viewModel::updateProgrammerState,
                                                onCopy = viewModel::copyToClipboard,
                                            )

                                            ToolDestination.HISTORY -> HistoryScreen(
                                                entries = history,
                                                onToggleFavorite = viewModel::toggleHistoryFavorite,
                                                onRename = viewModel::renameHistory,
                                                onReuse = { expr -> viewModel.applyExpressionAndJump(expr, ToolDestination.CALCULATOR) },
                                                onCopy = viewModel::copyToClipboard,
                                                onDelete = viewModel::deleteHistory,
                                                onClearAll = viewModel::clearHistory,
                                            )

                                            ToolDestination.SAFE_SPACE -> SafeSpaceScreen(
                                                prefs = prefs,
                                                vaultState = vaultState,
                                                entries = vaultEntries,
                                                onSetup = viewModel::setupVault,
                                                onClearRecoveryBanner = viewModel::clearRecoveryBanner,
                                                onUnlockCredential = viewModel::unlockVault,
                                                onUnlockRecovery = viewModel::unlockVaultWithRecovery,
                                                onRequestBiometric = {
                                                    onRequestBiometric?.invoke { viewModel.unlockVaultAfterBiometric() }
                                                },
                                                onLock = viewModel::lockVault,
                                                onSaveNote = viewModel::saveVaultNote,
                                                onSaveBlob = viewModel::saveVaultBlob,
                                                onDecryptTitle = viewModel::decryptTitle,
                                                onDecryptBlob = viewModel::decryptBlob,
                                                onTogglePin = viewModel::togglePinVaultEntry,
                                                onDelete = viewModel::deleteVaultEntry,
                                            )

                                            ToolDestination.SETTINGS -> SettingsScreen(
                                                prefs = prefs,
                                                hasMetalsKey = vaultState.hasMetalsApiKey,
                                                onUpdatePrefs = { fn -> viewModel.prefsManager.update(fn) },
                                                onSaveMetalsKey = viewModel::saveMetalsApiKey,
                                                onClearMarketCache = viewModel::clearMarketCache,
                                                onClearHistory = viewModel::clearHistory,
                                                onOpenSafeSpace = viewModel::openSafeSpaceFromTrigger,
                                                onResetVault = viewModel::resetAndWipeVault,
                                            )
                                        }
                                    }
                                }
                            }

                            // Floating Glass Bottom All Tools Dock (Phones)
                            if (!isWide) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .ultraSurface(
                                                shape = CircleShape,
                                                tier = GlassTier.TIER_2,
                                                shadowElevation = if (glass.enabled) 18.dp else 10.dp,
                                            )
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                    ) {
                                        val dockTools = prefs.pinnedTools.take(4)
                                        dockTools.forEach { dest ->
                                            DockIconButton(
                                                icon = iconForTool(dest),
                                                contentDescription = strings.toolName(dest),
                                                selected = currentTool == dest,
                                                onClick = { viewModel.navigateTo(dest) },
                                                testTag = "quick_tool_${dest.route}",
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(24.dp)
                                                .background(colors.divider),
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            colors.operatorKey,
                                                            colors.operatorKey.copy(alpha = 0.85f),
                                                        ),
                                                    ),
                                                )
                                                .clickable { showToolsSheet = true }
                                                .padding(horizontal = 16.dp)
                                                .testTag("top_tools_btn"),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Apps,
                                                contentDescription = strings.allTools,
                                                tint = colors.operatorKeyContent,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = strings.tools,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.operatorKeyContent,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Custom Glass Toast Capsule
                    AnimatedVisibility(
                        visible = toast != null,
                        enter = fadeIn(tween(180)) + slideInVertically { -it },
                        exit = fadeOut(tween(180)) + slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 60.dp, start = 20.dp, end = 20.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .ultraSurface(
                                    shape = CircleShape,
                                    tier = GlassTier.TIER_2,
                                    shadowElevation = 14.dp,
                                )
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = toast.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Custom Glass All Tools Sheet Overlay
                    AnimatedVisibility(
                        visible = showToolsSheet,
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(180)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.30f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { showToolsSheet = false },
                                ),
                        )
                    }

                    AnimatedVisibility(
                        visible = showToolsSheet,
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = if (motion.effectiveEnabled) UltraMotion.IntOffsetSpring else tween(0),
                        ) + fadeIn(tween(180)),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = tween(if (motion.effectiveEnabled) 220 else 0, easing = UltraMotion.StandardEasing),
                        ) + fadeOut(tween(160)),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                                .ultraSurface(
                                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                                    tier = GlassTier.TIER_2,
                                    shadowElevation = 28.dp,
                                )
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 22.dp, vertical = 14.dp),
                        ) {
                            // Drag handle
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(bottom = 16.dp)
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(colors.textTertiary.copy(alpha = 0.45f)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    strings.allTools,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                                IconButton(
                                    onClick = { showToolsSheet = false },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.surfaceHighlight.copy(alpha = 0.6f)),
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = strings.close, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            val visibleTools = ToolDestination.entries.filter {
                                it != ToolDestination.SAFE_SPACE || prefs.safeSpaceEnabled
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 150.dp),
                                modifier = Modifier.heightIn(max = 480.dp),
                                contentPadding = PaddingValues(bottom = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(visibleTools, key = { it.route }) { dest ->
                                    val isPinned = dest in prefs.pinnedTools
                                    val active = dest == currentTool
                                    val badgeColor = badgeColorForTool(dest)
                                    Column(
                                        modifier = Modifier
                                            .ultraSurface(
                                                shape = RoundedCornerShape(20.dp),
                                                tier = GlassTier.TIER_1,
                                                tintOverride = if (active) colors.operatorKey.copy(alpha = 0.22f) else null,
                                                borderOverride = if (active) colors.operatorKey.copy(alpha = 0.7f) else null,
                                            )
                                            .clickable {
                                                viewModel.navigateTo(dest)
                                                showToolsSheet = false
                                            }
                                            .padding(12.dp)
                                            .testTag("tool_card_${dest.route}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(badgeColor),
                                            ) {
                                                Icon(iconForTool(dest), contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                            }
                                            if (dest != ToolDestination.SAFE_SPACE) {
                                                IconButton(onClick = { viewModel.togglePinnedTool(dest) }) {
                                                    Icon(
                                                        if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                        contentDescription = if (isPinned) strings.unpinTool else strings.pinTool,
                                                        tint = if (isPinned) colors.operatorKey else colors.textTertiary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(strings.toolName(dest), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(strings.toolSubtitle(dest), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    accentAlways: Boolean = false,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val colors = LocalUltraColors.current
    val motion = LocalMotionConfig.current
    val feedback = LocalUiFeedback.current
    val bg by animateColorAsState(
        targetValue = when {
            accentAlways -> colors.operatorKey
            selected -> colors.operatorKey.copy(alpha = 0.20f)
            else -> Color.Transparent
        },
        animationSpec = tween(if (motion.effectiveEnabled) 180 else 0),
        label = "dock_bg",
    )
    val tint by animateColorAsState(
        targetValue = when {
            accentAlways -> colors.operatorKeyContent
            selected -> colors.operatorKey
            else -> colors.textSecondary
        },
        animationSpec = tween(if (motion.effectiveEnabled) 180 else 0),
        label = "dock_tint",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = {
                feedback.tap()
                onClick()
            })
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}
