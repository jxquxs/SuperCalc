package com.supercalc.app.ui

import kotlinx.coroutines.flow.first
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.supercalc.app.core.engine.BuiltInConstants
import com.supercalc.app.core.engine.EvalErrorCode
import com.supercalc.app.core.engine.EvalResult
import com.supercalc.app.core.engine.ExpressionEngine
import com.supercalc.app.core.engine.FinanceCalcType
import com.supercalc.app.core.engine.GraphFunction
import com.supercalc.app.core.engine.GraphMode
import com.supercalc.app.core.engine.MarketSearch
import com.supercalc.app.core.engine.NaturalLanguageSearch
import com.supercalc.app.core.engine.PeriodicTableData
import com.supercalc.app.core.engine.UnitConverterEngine
import com.supercalc.app.core.feedback.FeedbackEngine
import com.supercalc.app.core.localization.stringsFor
import com.supercalc.app.core.model.AppLanguage
import com.supercalc.app.core.model.AppPreferences
import com.supercalc.app.core.model.NavBackEntry
import com.supercalc.app.core.model.SearchCommand
import com.supercalc.app.core.model.SearchResultItem
import com.supercalc.app.core.model.ToolDestination
import com.supercalc.app.core.model.VaultTriggerType
import com.supercalc.app.ui.theme.GraphSeriesColors
import com.supercalc.app.data.local.CalculatorDatabase
import com.supercalc.app.data.local.CustomConstantEntity
import com.supercalc.app.data.local.CustomFunctionEntity
import com.supercalc.app.data.local.CustomUnitEntity
import com.supercalc.app.data.local.HistoryEntity
import com.supercalc.app.data.local.MarketCacheEntity
import com.supercalc.app.data.local.PreferencesManager
import com.supercalc.app.data.local.VaultEntryEntity
import com.supercalc.app.data.local.WorkspaceEntity
import com.supercalc.app.data.network.MarketRefreshResult
import com.supercalc.app.data.network.MarketRepository
import com.supercalc.app.security.VaultCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal

data class CalculatorUiState(
    val expression: String = "",
    val livePreview: String = "",
    val displayResult: String = "0",
    val lastNumericValue: Double = 0.0,
    val errorText: String? = null,
    val justEvaluated: Boolean = false,
    val showFraction: Boolean = false,
    val fractionText: String? = null,
    val sequenceBuffer: String = "",
)

data class VaultSessionState(
    val isConfigured: Boolean = false,
    val isUnlocked: Boolean = false,
    val recoveryCodeJustCreated: String? = null,
    val authError: String? = null,
    val lockoutSeconds: Long = 0L,
    val hasMetalsApiKey: Boolean = false,
)

class SuperCalcViewModel(app: Application) : AndroidViewModel(app) {

    private val db = CalculatorDatabase.getInstance(app)
    val prefsManager = PreferencesManager(app)
    val cryptoManager = VaultCryptoManager(app)
    val marketRepo = MarketRepository(db.marketCacheDao(), cryptoManager)
    val feedback = FeedbackEngine(app)

    val prefs: StateFlow<AppPreferences> = prefsManager.state

    val history: StateFlow<List<HistoryEntity>> = db.historyDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workspace: StateFlow<List<WorkspaceEntity>> = db.workspaceDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customConstants: StateFlow<List<CustomConstantEntity>> = db.customMathDao().observeConstants()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customFunctions: StateFlow<List<CustomFunctionEntity>> = db.customMathDao().observeFunctions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customUnits: StateFlow<List<CustomUnitEntity>> = db.customMathDao().observeUnits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val marketQuotes: StateFlow<List<MarketCacheEntity>> = db.marketCacheDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaultEntries: StateFlow<List<VaultEntryEntity>> = db.vaultDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTool = MutableStateFlow(ToolDestination.CALCULATOR)
    val currentTool: StateFlow<ToolDestination> = _currentTool.asStateFlow()

    private val _backStack = mutableListOf<NavBackEntry>()

    private val _calc = MutableStateFlow(CalculatorUiState())
    val calc: StateFlow<CalculatorUiState> = _calc.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<SearchResultItem>>(emptyList())
    val searchResults: StateFlow<List<SearchResultItem>> = _searchResults.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _isRefreshingMarket = MutableStateFlow(false)
    val isRefreshingMarket: StateFlow<Boolean> = _isRefreshingMarket.asStateFlow()

    private val _marketStatus = MutableStateFlow<MarketRefreshResult?>(null)
    val marketStatus: StateFlow<MarketRefreshResult?> = _marketStatus.asStateFlow()

    private val _fxHistory = MutableStateFlow<List<Pair<String, Double>>>(emptyList())
    val fxHistory: StateFlow<List<Pair<String, Double>>> = _fxHistory.asStateFlow()

    private val _vaultState = MutableStateFlow(
        VaultSessionState(
            isConfigured = cryptoManager.isConfigured,
            isUnlocked = false,
            lockoutSeconds = cryptoManager.remainingLockoutSeconds(),
            hasMetalsApiKey = cryptoManager.hasMetalsApiKey,
        )
    )
    val vaultState: StateFlow<VaultSessionState> = _vaultState.asStateFlow()

    // Session-persistent tool states (inputs/categories/tabs stay intact across tab switches)
    private var commandSeq = 1L

    private val _converterState = MutableStateFlow(ConverterSessionState())
    val converterState: StateFlow<ConverterSessionState> = _converterState.asStateFlow()

    private val _financeState = MutableStateFlow(FinanceSessionState())
    val financeState: StateFlow<FinanceSessionState> = _financeState.asStateFlow()

    private val _graphState = MutableStateFlow(GraphSessionState())
    val graphState: StateFlow<GraphSessionState> = _graphState.asStateFlow()

    private val _chemistryState = MutableStateFlow(ChemistrySessionState())
    val chemistryState: StateFlow<ChemistrySessionState> = _chemistryState.asStateFlow()

    private val _scientificState = MutableStateFlow(ScientificSessionState())
    val scientificState: StateFlow<ScientificSessionState> = _scientificState.asStateFlow()

    private val _mathState = MutableStateFlow(MathSessionState())
    val mathState: StateFlow<MathSessionState> = _mathState.asStateFlow()

    private val _statsState = MutableStateFlow(StatsSessionState())
    val statsState: StateFlow<StatsSessionState> = _statsState.asStateFlow()

    private val _programmerState = MutableStateFlow(ProgrammerSessionState())
    val programmerState: StateFlow<ProgrammerSessionState> = _programmerState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToast() { _toastMessage.value = null }
    fun showToast(msg: String) { _toastMessage.value = msg }

    fun updateConverterState(transform: (ConverterSessionState) -> ConverterSessionState) {
        _converterState.value = transform(_converterState.value)
    }

    fun updateFinanceState(transform: (FinanceSessionState) -> FinanceSessionState) {
        _financeState.value = transform(_financeState.value)
    }

    fun updateGraphState(transform: (GraphSessionState) -> GraphSessionState) {
        _graphState.value = transform(_graphState.value)
    }

    fun updateChemistryState(transform: (ChemistrySessionState) -> ChemistrySessionState) {
        _chemistryState.value = transform(_chemistryState.value)
    }

    fun updateScientificState(transform: (ScientificSessionState) -> ScientificSessionState) {
        _scientificState.value = transform(_scientificState.value)
    }

    fun updateMathState(transform: (MathSessionState) -> MathSessionState) {
        _mathState.value = transform(_mathState.value)
    }

    fun updateStatsState(transform: (StatsSessionState) -> StatsSessionState) {
        _statsState.value = transform(_statsState.value)
    }

    fun updateProgrammerState(transform: (ProgrammerSessionState) -> ProgrammerSessionState) {
        _programmerState.value = transform(_programmerState.value)
    }

    fun setSearchOpen(open: Boolean) {
        _isSearchOpen.value = open
    }

    fun toggleSearchOpen() {
        _isSearchOpen.value = !_isSearchOpen.value
    }

    fun navigateTo(dest: ToolDestination, addToStack: Boolean = true) {
        if (dest == _currentTool.value) return
        if (dest == ToolDestination.SAFE_SPACE && !prefs.value.safeSpaceEnabled) return
        if (addToStack) {
            _backStack.add(NavBackEntry(tool = _currentTool.value, reopenSearch = false))
        }
        _isSearchOpen.value = false
        _currentTool.value = dest
    }

    fun navigateBack(): Boolean {
        val prev = _backStack.removeLastOrNull() ?: return false
        _currentTool.value = prev.tool
        if (prev.reopenSearch) {
            _searchQuery.value = prev.searchQuery
            val s = stringsFor(prefs.value.language)
            _searchResults.value = NaturalLanguageSearch.search(prev.searchQuery, s, prefs.value.angleMode)
            _isSearchOpen.value = true
        } else {
            _isSearchOpen.value = false
        }
        return true
    }

    private var marketSearchJob: kotlinx.coroutines.Job? = null

    fun updateSearch(query: String) {
        _searchQuery.value = query
        val s = stringsFor(prefs.value.language)
        _searchResults.value = NaturalLanguageSearch.search(query, s, prefs.value.angleMode)
        marketSearchJob?.cancel()
        if (MarketSearch.symbolFor(query) == null) return
        val base = _searchResults.value
        val isEs = prefs.value.language == com.supercalc.app.core.model.AppLanguage.ES
        marketSearchJob = viewModelScope.launch {
            suspend fun show() {
                val quotes = db.marketCacheDao().observeAll().first()
                MarketSearch.result(query, quotes, isEs)?.let { _searchResults.value = listOf(it) + base }
            }
            show()
            if (prefs.value.backgroundDataAllowed) {
                marketRepo.refreshAll(false)
                show()
            }
        }
    }

    fun openSearchResult(item: SearchResultItem) {
        val prevTool = _currentTool.value
        val prevQuery = _searchQuery.value
        val seq = commandSeq++

        // Apply typed command atomically BEFORE switching screens (prevents race/reset bugs)
        when (val cmd = item.command) {
            is SearchCommand.UnitConversion -> {
                val cIdx = UnitConverterEngine.categories.indexOfFirst { it.id == cmd.categoryId }
                if (cIdx >= 0) {
                    _converterState.value = _converterState.value.copy(
                        tab = 0,
                        catIndex = cIdx,
                        fromId = cmd.fromUnitId,
                        toId = cmd.toUnitId,
                        inputStr = cmd.rawValue,
                        lastCommandId = seq,
                    )
                }
            }
            is SearchCommand.CurrencyConversion -> {
                _financeState.value = _financeState.value.copy(
                    tab = 1,
                    fxAmount = cmd.rawValue,
                    fxFrom = cmd.fromCurrency,
                    fxTo = cmd.toCurrency,
                    lastCommandId = seq,
                )
                refreshMarkets(force = false)
                loadFxHistory(cmd.fromCurrency, cmd.toCurrency)
            }
            is SearchCommand.FinanceCalculator -> {
                val calcType = runCatching { FinanceCalcType.valueOf(cmd.calcTypeName) }.getOrNull()
                if (calcType != null) {
                    _financeState.value = _financeState.value.copy(
                        tab = 0,
                        calcType = calcType,
                        lastCommandId = seq,
                    )
                }
            }
            is SearchCommand.GraphExpression -> {
                _graphState.value = _graphState.value.copy(
                    mode = GraphMode.CARTESIAN,
                    functions = listOf(
                        GraphFunction("srch_$seq", cmd.expression, "sin(t)", GraphSeriesColors[0], true)
                    ),
                    newExpr = cmd.expression,
                    lastCommandId = seq,
                )
            }
            is SearchCommand.ChemistryMolarMass -> {
                _chemistryState.value = _chemistryState.value.copy(
                    tab = 0,
                    formula = cmd.formula,
                    lastCommandId = seq,
                )
            }
            is SearchCommand.PeriodicElement -> {
                _chemistryState.value = _chemistryState.value.copy(
                    tab = 3,
                    selectedElement = PeriodicTableData.bySymbol[cmd.symbol],
                    lastCommandId = seq,
                )
            }
            is SearchCommand.CalcExpression -> {
                _calc.value = _calc.value.copy(
                    expression = cmd.expression,
                    justEvaluated = false,
                    errorText = null,
                )
                evaluateLive(cmd.expression)
            }
            is SearchCommand.OpenTool -> {
                // Target destination opens preserving its existing session state
            }
        }

        // Remember search origin so Back reopens search with the previous query intact
        _backStack.add(
            NavBackEntry(
                tool = prevTool,
                reopenSearch = true,
                searchQuery = prevQuery,
            )
        )
        _isSearchOpen.value = false
        if (item.target != _currentTool.value) {
            if (item.target != ToolDestination.SAFE_SPACE || prefs.value.safeSpaceEnabled) {
                _currentTool.value = item.target
            }
        }
    }

    fun togglePinnedTool(dest: ToolDestination) {
        if (dest == ToolDestination.SAFE_SPACE) return
        prefsManager.update { cur ->
            val list = cur.pinnedTools.toMutableList()
            if (dest in list) {
                if (list.size > 1) list.remove(dest)
            } else {
                list.add(dest)
            }
            cur.copy(pinnedTools = list)
        }
    }

    // ---- Calculator Input ----

    private fun userVars(): Map<String, Double> = buildMap {
        customConstants.value.forEach { put(it.symbol.lowercase(), it.value) }
        put("ans", _calc.value.lastNumericValue)
    }

    private fun userFuncs(): Map<String, String> = customFunctions.value.associate { it.name.lowercase() to it.expression }

    fun uiTap() {
        val p = prefs.value
        feedback.uiTap(p.hapticsEnabled, p.soundEnabled)
    }

    fun onCalcKey(token: String) {
        val p = prefs.value
        feedback.keyTap(p.hapticsEnabled, p.soundEnabled)

        // Track custom sequence trigger if Safe Space is armed
        if (p.safeSpaceEnabled && p.vaultTrigger == VaultTriggerType.CUSTOM_SEQUENCE && token.length == 1) {
            val nextSeq = (_calc.value.sequenceBuffer + token).takeLast(12)
            _calc.value = _calc.value.copy(sequenceBuffer = nextSeq)
            if (p.vaultSequence.isNotEmpty() && nextSeq.endsWith(p.vaultSequence)) {
                _calc.value = _calc.value.copy(sequenceBuffer = "")
                openSafeSpaceFromTrigger()
                return
            }
        }

        val cur = _calc.value
        val nextExpr = if (cur.justEvaluated && token in listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "(", "sin(", "cos(", "tan(", "ln(", "log(", "sqrt(", "π", "e")) {
            if (token == ".") "0." else token
        } else {
            val base = if (cur.justEvaluated) cur.displayResult.replace(",", "").replace(" ", "") else cur.expression
            if (base == "0" && token in "0123456789") token
            else base + token
        }
        _calc.value = cur.copy(expression = nextExpr, justEvaluated = false, errorText = null)
        evaluateLive(nextExpr)
    }

    fun onCalcBackspace() {
        val p = prefs.value
        feedback.keyTap(p.hapticsEnabled, p.soundEnabled)
        val cur = _calc.value
        if (cur.expression.isEmpty()) {
            _calc.value = cur.copy(displayResult = "0", livePreview = "", errorText = null)
            return
        }
        val next = cur.expression.dropLast(1)
        _calc.value = cur.copy(expression = next, justEvaluated = false, errorText = null)
        evaluateLive(next)
    }

    fun onCalcClear() {
        val p = prefs.value
        feedback.keyTap(p.hapticsEnabled, p.soundEnabled)
        _calc.value = CalculatorUiState()
    }

    fun onCalcToggleSign() {
        val p = prefs.value
        feedback.keyTap(p.hapticsEnabled, p.soundEnabled)
        val cur = _calc.value
        val base = if (cur.justEvaluated || cur.expression.isEmpty()) {
            cur.displayResult.replace(",", "").replace(" ", "")
        } else {
            cur.expression
        }
        if (base.isBlank() || base == "0") return
        val next = when {
            base.startsWith("−(") && base.endsWith(")") -> base.drop(2).dropLast(1)
            base.startsWith("-(") && base.endsWith(")") -> base.drop(2).dropLast(1)
            base.startsWith("-") -> base.drop(1)
            base.startsWith("−") -> base.drop(1)
            base.all { it.isDigit() || it == '.' } -> "−$base"
            else -> "−($base)"
        }
        _calc.value = cur.copy(expression = next, justEvaluated = false, errorText = null)
        evaluateLive(next)
    }

    fun onCalcEquals(category: String = "basic") {
        val p = prefs.value
        val s = stringsFor(p.language)
        val expr = _calc.value.expression.ifBlank { return }

        // Also check sequence trigger ending with '='
        if (p.safeSpaceEnabled && p.vaultTrigger == VaultTriggerType.CUSTOM_SEQUENCE) {
            val nextSeq = (_calc.value.sequenceBuffer + "=").takeLast(12)
            _calc.value = _calc.value.copy(sequenceBuffer = nextSeq)
            if (p.vaultSequence.isNotEmpty() && nextSeq.endsWith(p.vaultSequence)) {
                _calc.value = _calc.value.copy(sequenceBuffer = "")
                openSafeSpaceFromTrigger()
                return
            }
        }

        val res = ExpressionEngine.evaluate(
            rawExpression = expr,
            angleMode = p.angleMode,
            variables = userVars(),
            customFunctions = userFuncs(),
        )
        when (res) {
            is EvalResult.ExactDecimal -> {
                val formatted = s.formatBigDecimal(res.value, p.decimalPrecision, p.useGroupingSeparators)
                val frac = ExpressionEngine.toFraction(res.asDouble)?.let { "${it.first}/${it.second}" }
                feedback.equalsTap(p.hapticsEnabled, p.soundEnabled)
                _calc.value = _calc.value.copy(
                    displayResult = formatted,
                    livePreview = "",
                    lastNumericValue = res.asDouble,
                    errorText = null,
                    justEvaluated = true,
                    fractionText = frac,
                )
                if (p.autoSaveHistory) saveHistory(expr, formatted, category)
            }
            is EvalResult.NumberValue -> {
                val formatted = s.formatNumber(res.value, p.decimalPrecision, p.useGroupingSeparators)
                val frac = ExpressionEngine.toFraction(res.value)?.let { "${it.first}/${it.second}" }
                feedback.equalsTap(p.hapticsEnabled, p.soundEnabled)
                _calc.value = _calc.value.copy(
                    displayResult = formatted,
                    livePreview = "",
                    lastNumericValue = res.value,
                    errorText = null,
                    justEvaluated = true,
                    fractionText = frac,
                )
                if (p.autoSaveHistory) saveHistory(expr, formatted, category)
            }
            is EvalResult.ComplexValue -> {
                val formatted = res.value.format(p.decimalPrecision.coerceAtMost(8))
                feedback.equalsTap(p.hapticsEnabled, p.soundEnabled)
                _calc.value = _calc.value.copy(displayResult = formatted, livePreview = "", errorText = null, justEvaluated = true)
                if (p.autoSaveHistory) saveHistory(expr, formatted, category)
            }
            is EvalResult.Error -> {
                feedback.error(p.hapticsEnabled, p.soundEnabled)
                val msg = when (res.code) {
                    EvalErrorCode.DIV_ZERO -> s.divisionByZero
                    EvalErrorCode.DOMAIN -> s.undefinedOp
                    EvalErrorCode.OVERFLOW -> "Overflow"
                    EvalErrorCode.SYNTAX -> s.invalidExpression
                }
                _calc.value = _calc.value.copy(errorText = msg, livePreview = "")
            }
        }
    }

    fun toggleFractionMode() {
        _calc.value = _calc.value.copy(showFraction = !_calc.value.showFraction)
    }

    fun applyExpressionAndJump(expr: String, dest: ToolDestination = ToolDestination.SCIENTIFIC) {
        _calc.value = _calc.value.copy(expression = expr, justEvaluated = false, errorText = null)
        evaluateLive(expr)
        navigateTo(dest)
    }

    fun memoryAdd() {
        val curVal = currentNumericBigDecimal()
        val mem = prefs.value.memoryRegister.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val next = mem.add(curVal).stripTrailingZeros().let { if (it.compareTo(BigDecimal.ZERO) == 0) "0" else it.toPlainString() }
        prefsManager.update { it.copy(memoryRegister = next) }
        showToast("M+ ($next)")
    }

    fun memorySub() {
        val curVal = currentNumericBigDecimal()
        val mem = prefs.value.memoryRegister.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val next = mem.subtract(curVal).stripTrailingZeros().let { if (it.compareTo(BigDecimal.ZERO) == 0) "0" else it.toPlainString() }
        prefsManager.update { it.copy(memoryRegister = next) }
        showToast("M− ($next)")
    }

    fun memoryRecall() {
        val mem = prefs.value.memoryRegister
        val next = if (_calc.value.justEvaluated) mem else _calc.value.expression + mem
        _calc.value = _calc.value.copy(expression = next, justEvaluated = false, errorText = null)
        evaluateLive(next)
    }

    fun memoryClear() {
        prefsManager.update { it.copy(memoryRegister = "0") }
        showToast(stringsFor(prefs.value.language).memoryCleared)
    }

    private fun currentNumericBigDecimal(): BigDecimal {
        val raw = _calc.value.displayResult.replace(",", "").replace(" ", "").replace("−", "-")
        return raw.toBigDecimalOrNull() ?: BigDecimal.valueOf(_calc.value.lastNumericValue)
    }

    private fun evaluateLive(expr: String) {
        if (expr.isBlank()) {
            _calc.value = _calc.value.copy(livePreview = "", displayResult = "0")
            return
        }
        val p = prefs.value
        val s = stringsFor(p.language)
        val res = ExpressionEngine.evaluate(expr, p.angleMode, userVars(), userFuncs())
        when (res) {
            is EvalResult.ExactDecimal -> _calc.value = _calc.value.copy(
                livePreview = s.formatBigDecimal(res.value, p.decimalPrecision, p.useGroupingSeparators),
                lastNumericValue = res.asDouble,
            )
            is EvalResult.NumberValue -> _calc.value = _calc.value.copy(
                livePreview = s.formatNumber(res.value, p.decimalPrecision, p.useGroupingSeparators),
                lastNumericValue = res.value,
            )
            else -> _calc.value = _calc.value.copy(livePreview = "")
        }
    }

    fun copyToClipboard(text: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("SuperCalc", text))
        showToast(stringsFor(prefs.value.language).copied)
    }

    fun pasteFromClipboard() {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val txt = cm.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString() ?: return
        val sanitized = txt.trim().take(120)
        if (sanitized.isNotEmpty()) {
            onCalcKey(sanitized)
        }
    }

    // ---- History & Workspace & Custom Math ----

    fun saveHistory(expression: String, result: String, category: String = "basic") {
        viewModelScope.launch {
            db.historyDao().insert(HistoryEntity(expression = expression, result = result, category = category))
        }
    }

    fun toggleHistoryFavorite(entry: HistoryEntity) {
        viewModelScope.launch { db.historyDao().update(entry.copy(isFavorite = !entry.isFavorite)) }
    }

    fun renameHistory(entry: HistoryEntity, newLabel: String) {
        viewModelScope.launch { db.historyDao().update(entry.copy(label = newLabel.trim())) }
    }

    fun deleteHistory(entry: HistoryEntity) {
        viewModelScope.launch { db.historyDao().delete(entry) }
    }

    fun clearHistory() {
        viewModelScope.launch { db.historyDao().clearAll() }
    }

    fun pinToWorkspace(title: String, target: ToolDestination, expression: String, output: String, unit: String = "") {
        viewModelScope.launch {
            db.workspaceDao().insert(
                WorkspaceEntity(title = title, moduleRoute = target.route, expression = expression, output = output, unit = unit)
            )
            showToast("${stringsFor(prefs.value.language).workspace}: $output")
        }
    }

    fun deleteWorkspaceItem(item: WorkspaceEntity) {
        viewModelScope.launch { db.workspaceDao().delete(item) }
    }

    fun addCustomConstant(name: String, symbol: String, value: Double, unit: String) {
        if (name.isBlank() || symbol.isBlank() || !value.isFinite()) return
        viewModelScope.launch {
            db.customMathDao().insertConstant(CustomConstantEntity(name = name.trim(), symbol = symbol.trim(), value = value, unit = unit.trim()))
        }
    }

    fun deleteCustomConstant(c: CustomConstantEntity) {
        viewModelScope.launch { db.customMathDao().deleteConstant(c) }
    }

    fun addCustomFunction(name: String, expr: String, desc: String) {
        if (name.isBlank() || expr.isBlank()) return
        viewModelScope.launch {
            db.customMathDao().insertFunction(CustomFunctionEntity(name = name.trim(), expression = expr.trim(), description = desc.trim()))
        }
    }

    fun deleteCustomFunction(f: CustomFunctionEntity) {
        viewModelScope.launch { db.customMathDao().deleteFunction(f) }
    }

    fun addCustomUnit(categoryId: String, name: String, symbol: String, factorToBase: Double) {
        if (name.isBlank() || symbol.isBlank() || factorToBase == 0.0) return
        viewModelScope.launch {
            db.customMathDao().insertUnit(CustomUnitEntity(categoryId = categoryId, name = name.trim(), symbol = symbol.trim(), factorToBase = factorToBase))
        }
    }

    fun deleteCustomUnit(u: CustomUnitEntity) {
        viewModelScope.launch { db.customMathDao().deleteUnit(u) }
    }

    // ---- Market Data ----

    fun refreshMarkets(force: Boolean = false) {
        if (_isRefreshingMarket.value) return
        if (!force && !prefs.value.backgroundDataAllowed) return
        viewModelScope.launch {
            _isRefreshingMarket.value = true
            val res = marketRepo.refreshAll(force)
            _marketStatus.value = res
            _isRefreshingMarket.value = false
        }
    }

    fun loadFxHistory(base: String, target: String) {
        viewModelScope.launch {
            _fxHistory.value = runCatching { marketRepo.fetchFxHistory(base, target) }.getOrDefault(emptyList())
        }
    }

    fun saveMetalsApiKey(key: String) {
        cryptoManager.saveMetalsApiKey(key)
        _vaultState.value = _vaultState.value.copy(hasMetalsApiKey = cryptoManager.hasMetalsApiKey)
        showToast(stringsFor(prefs.value.language).metalsKeySaved)
        if (key.isNotBlank()) refreshMarkets(force = true)
    }

    fun clearMarketCache() {
        viewModelScope.launch { marketRepo.clearCache() }
    }

    // ---- Safe Space ----

    fun openSafeSpaceFromTrigger() {
        if (!prefs.value.safeSpaceEnabled) return
        _vaultState.value = _vaultState.value.copy(
            isConfigured = cryptoManager.isConfigured,
            isUnlocked = cryptoManager.isUnlocked,
            lockoutSeconds = cryptoManager.remainingLockoutSeconds(),
            authError = null,
        )
        navigateTo(ToolDestination.SAFE_SPACE)
    }

    fun setupVault(credential: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val recovery = cryptoManager.setupVault(credential)
            _vaultState.value = _vaultState.value.copy(
                isConfigured = true,
                isUnlocked = true,
                recoveryCodeJustCreated = recovery,
                authError = null,
                lockoutSeconds = 0L,
            )
        }
    }

    fun clearRecoveryBanner() {
        _vaultState.value = _vaultState.value.copy(recoveryCodeJustCreated = null)
    }

    fun unlockVault(credential: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val ok = cryptoManager.unlockWithCredential(credential)
            _vaultState.value = _vaultState.value.copy(
                isUnlocked = ok,
                authError = if (ok) null else stringsFor(prefs.value.language).wrongCredential,
                lockoutSeconds = cryptoManager.remainingLockoutSeconds(),
            )
        }
    }

    fun unlockVaultWithRecovery(code: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val ok = cryptoManager.unlockWithRecoveryCode(code)
            _vaultState.value = _vaultState.value.copy(
                isUnlocked = ok,
                authError = if (ok) null else stringsFor(prefs.value.language).wrongCredential,
                lockoutSeconds = cryptoManager.remainingLockoutSeconds(),
            )
        }
    }

    fun unlockVaultAfterBiometric() {
        val ok = cryptoManager.unlockAfterBiometric()
        _vaultState.value = _vaultState.value.copy(
            isUnlocked = ok,
            authError = if (ok) null else stringsFor(prefs.value.language).wrongCredential,
        )
    }

    fun lockVault() {
        cryptoManager.lock()
        _vaultState.value = _vaultState.value.copy(isUnlocked = false, recoveryCodeJustCreated = null, authError = null)
    }

    fun resetAndWipeVault() {
        viewModelScope.launch(Dispatchers.IO) {
            cryptoManager.resetAndWipe()
            db.vaultDao().clearAll()
            _vaultState.value = VaultSessionState(
                isConfigured = false,
                isUnlocked = false,
                hasMetalsApiKey = cryptoManager.hasMetalsApiKey,
            )
            prefsManager.update { it.copy(safeSpaceEnabled = false, vaultBiometricsEnabled = false) }
            if (_currentTool.value == ToolDestination.SAFE_SPACE) _currentTool.value = ToolDestination.SETTINGS
        }
    }

    fun saveVaultNote(existing: VaultEntryEntity?, title: String, body: String, folder: String) {
        if (!cryptoManager.isUnlocked) return
        viewModelScope.launch(Dispatchers.IO) {
            val encTitle = cryptoManager.encryptText(title.ifBlank { "Untitled" })
            val fileName = if (existing != null && existing.encryptedFileName.isNotEmpty()) {
                cryptoManager.deleteEncryptedBlob(existing.encryptedFileName)
                cryptoManager.writeEncryptedBlob(body.toByteArray(Charsets.UTF_8))
            } else {
                cryptoManager.writeEncryptedBlob(body.toByteArray(Charsets.UTF_8))
            }
            val now = System.currentTimeMillis()
            if (existing != null) {
                db.vaultDao().update(existing.copy(encryptedTitle = encTitle, encryptedFileName = fileName, folderOrAlbum = folder.ifBlank { "General" }, updatedAt = now))
            } else {
                db.vaultDao().insert(VaultEntryEntity(entryType = "NOTE", folderOrAlbum = folder.ifBlank { "General" }, encryptedTitle = encTitle, encryptedFileName = fileName, mimeType = "text/plain", createdAt = now, updatedAt = now))
            }
        }
    }

    fun saveVaultBlob(entryType: String, title: String, bytes: ByteArray, mime: String, album: String) {
        if (!cryptoManager.isUnlocked) return
        viewModelScope.launch(Dispatchers.IO) {
            val encTitle = cryptoManager.encryptText(title.ifBlank { entryType })
            val fileName = cryptoManager.writeEncryptedBlob(bytes)
            db.vaultDao().insert(VaultEntryEntity(entryType = entryType, folderOrAlbum = album.ifBlank { "Default" }, encryptedTitle = encTitle, encryptedFileName = fileName, mimeType = mime))
        }
    }

    suspend fun decryptTitle(entry: VaultEntryEntity): String = withContext(Dispatchers.IO) {
        if (!cryptoManager.isUnlocked) return@withContext "Locked"
        runCatching { cryptoManager.decryptText(entry.encryptedTitle) }.getOrDefault("Encrypted item")
    }

    suspend fun decryptBlob(entry: VaultEntryEntity): ByteArray? = withContext(Dispatchers.IO) {
        if (!cryptoManager.isUnlocked) return@withContext null
        runCatching { cryptoManager.readEncryptedBlob(entry.encryptedFileName) }.getOrNull()
    }

    fun togglePinVaultEntry(entry: VaultEntryEntity) {
        viewModelScope.launch { db.vaultDao().update(entry.copy(isPinned = !entry.isPinned)) }
    }

    fun deleteVaultEntry(entry: VaultEntryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            cryptoManager.deleteEncryptedBlob(entry.encryptedFileName)
            db.vaultDao().delete(entry)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        prefsManager.update { it.copy(language = lang) }
    }

    override fun onCleared() {
        super.onCleared()
        cryptoManager.lock()
        feedback.release()
    }
}
