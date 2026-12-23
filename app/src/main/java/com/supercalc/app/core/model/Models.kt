package com.supercalc.app.core.model

import androidx.compose.runtime.Immutable

enum class ToolDestination(val route: String) {
    CALCULATOR("calculator"),
    SCIENTIFIC("scientific"),
    GRAPHING("graphing"),
    CONVERTERS("converters"),
    FINANCE("finance"),
    CHEMISTRY("chemistry"),
    MATHEMATICS("mathematics"),
    STATISTICS("statistics"),
    PROGRAMMER("programmer"),
    HISTORY("history"),
    SAFE_SPACE("safe_space"),
    SETTINGS("settings"),
}

enum class ThemeMode { DARK, LIGHT, SYSTEM }

enum class AccentPreset { ORANGE, BLUE, EMERALD, CORAL, VIOLET, CYAN }

enum class ButtonShapeStyle { CIRCLE, SQUIRCLE, ROUNDED }

enum class AngleMode { DEG, RAD, GRAD }

enum class AnimationIntensity { FULL, REDUCED, OFF }

enum class GlassIntensity { SUBTLE, BALANCED, DEEP }

enum class GraphQuality { HIGH, BALANCED, BATTERY_SAVER }

enum class AppLanguage(val code: String) {
    EN("en"),
    ES("es"),
}

enum class VaultTriggerType {
    LONG_PRESS_EQUALS,
    LONG_PRESS_ONE,
    LONG_PRESS_ZERO,
    CUSTOM_SEQUENCE,
    SETTINGS_ONLY,
}

enum class VaultAuthMode {
    PIN,
    PASSWORD,
}

@Immutable
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val liquidGlassEnabled: Boolean = false,
    val glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    val accentPreset: AccentPreset = AccentPreset.ORANGE,
    val buttonShape: ButtonShapeStyle = ButtonShapeStyle.CIRCLE,
    val language: AppLanguage = AppLanguage.EN,
    val angleMode: AngleMode = AngleMode.DEG,
    val decimalPrecision: Int = 8,
    val useGroupingSeparators: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    val batterySaverMode: Boolean = false,
    val graphQuality: GraphQuality = GraphQuality.HIGH,
    val autoSaveHistory: Boolean = true,
    val highContrast: Boolean = false,
    val refreshFrequencyMinutes: Int = 15,
    val backgroundDataAllowed: Boolean = true,
    val memoryRegister: String = "0",
    val pinnedTools: List<ToolDestination> = listOf(
        ToolDestination.CALCULATOR,
        ToolDestination.SCIENTIFIC,
        ToolDestination.GRAPHING,
        ToolDestination.CONVERTERS,
        ToolDestination.FINANCE,
    ),
    val safeSpaceEnabled: Boolean = false,
    val vaultTrigger: VaultTriggerType = VaultTriggerType.LONG_PRESS_EQUALS,
    val vaultLongPressMs: Long = 1200L,
    val vaultSequence: String = "1984=",
    val vaultBiometricsEnabled: Boolean = false,
    val vaultAutoLockSeconds: Int = 60,
    val vaultAuthMode: VaultAuthMode = VaultAuthMode.PIN,
    val currencyFavorites: List<String> = listOf("USD", "EUR", "GBP", "JPY", "MXN", "PAB"),
    val metalsProvider: String = "metals.dev",
)

/**
 * Strongly-typed command returned by Unified Natural-Language Search.
 * Every recognized query carries structured destination parameters so target
 * screens initialize immediately with zero fragile string parsing.
 */
sealed interface SearchCommand {
    val target: ToolDestination

    data class UnitConversion(
        val categoryId: String,
        val fromUnitId: String,
        val toUnitId: String,
        val rawValue: String,
        val numericValue: Double,
        val previewResult: Double,
    ) : SearchCommand {
        override val target: ToolDestination = ToolDestination.CONVERTERS
    }

    data class CurrencyConversion(
        val fromCurrency: String,
        val toCurrency: String,
        val rawValue: String,
        val numericValue: Double,
    ) : SearchCommand {
        override val target: ToolDestination = ToolDestination.FINANCE
    }

    data class FinanceCalculator(
        val calcTypeName: String,
    ) : SearchCommand {
        override val target: ToolDestination = ToolDestination.FINANCE
    }

    data class GraphExpression(
        val expression: String,
    ) : SearchCommand {
        override val target: ToolDestination = ToolDestination.GRAPHING
    }

    data class ChemistryMolarMass(
        val formula: String,
    ) : SearchCommand {
        override val target: ToolDestination = ToolDestination.CHEMISTRY
    }

    data class PeriodicElement(
        val symbol: String,
    ) : SearchCommand {
        override val target: ToolDestination = ToolDestination.CHEMISTRY
    }

    data class CalcExpression(
        val expression: String,
        override val target: ToolDestination = ToolDestination.CALCULATOR,
    ) : SearchCommand

    data class OpenTool(
        override val target: ToolDestination,
    ) : SearchCommand
}

@Immutable
data class NavBackEntry(
    val tool: ToolDestination,
    val reopenSearch: Boolean = false,
    val searchQuery: String = "",
)

@Immutable
data class SearchResultItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val previewValue: String? = null,
    val target: ToolDestination,
    val payload: String = "",
    val command: SearchCommand = SearchCommand.OpenTool(target),
    val isAmbiguous: Boolean = false,
)

@Immutable
data class CalcWorkspaceChip(
    val id: Long,
    val title: String,
    val output: String,
    val unit: String = "",
    val target: ToolDestination,
    val expression: String = "",
)
