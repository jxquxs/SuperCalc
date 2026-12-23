package com.supercalc.app.data.local

import android.content.Context
import com.supercalc.app.core.model.AccentPreset
import com.supercalc.app.core.model.AngleMode
import com.supercalc.app.core.model.AnimationIntensity
import com.supercalc.app.core.model.AppLanguage
import com.supercalc.app.core.model.AppPreferences
import com.supercalc.app.core.model.ButtonShapeStyle
import com.supercalc.app.core.model.GlassIntensity
import com.supercalc.app.core.model.GraphQuality
import com.supercalc.app.core.model.ThemeMode
import com.supercalc.app.core.model.ToolDestination
import com.supercalc.app.core.model.VaultAuthMode
import com.supercalc.app.core.model.VaultTriggerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local preference persistence (never stores plaintext PIN/password or API keys).
 */
class PreferencesManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("calculator_ultra_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppPreferences> = _state.asStateFlow()

    private fun load(): AppPreferences {
        val pinnedRaw = prefs.getString("pinned_tools", null)
        val pinned = pinnedRaw?.split(",")?.mapNotNull { r ->
            ToolDestination.entries.firstOrNull { it.route == r }
        }?.takeIf { it.isNotEmpty() } ?: AppPreferences().pinnedTools

        val favFx = prefs.getString("fx_favorites", null)
            ?.split(",")?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
            ?: AppPreferences().currencyFavorites

        return AppPreferences(
            themeMode = enumOrDefault(prefs.getString("theme_mode", null), ThemeMode.DARK),
            liquidGlassEnabled = prefs.getBoolean("liquid_glass_enabled", false),
            glassIntensity = enumOrDefault(prefs.getString("glass_intensity", null), GlassIntensity.BALANCED),
            accentPreset = enumOrDefault(prefs.getString("accent", null), AccentPreset.ORANGE),
            buttonShape = enumOrDefault(prefs.getString("btn_shape", null), ButtonShapeStyle.CIRCLE),
            language = enumOrDefault(prefs.getString("language", null), AppLanguage.EN),
            angleMode = enumOrDefault(prefs.getString("angle_mode", null), AngleMode.DEG),
            decimalPrecision = prefs.getInt("precision", 8).coerceIn(1, 12),
            useGroupingSeparators = prefs.getBoolean("grouping", true),
            hapticsEnabled = prefs.getBoolean("haptics", true),
            soundEnabled = prefs.getBoolean("sound", false),
            animationIntensity = enumOrDefault(prefs.getString("anim", null), AnimationIntensity.FULL),
            batterySaverMode = prefs.getBoolean("battery_saver", false),
            graphQuality = enumOrDefault(prefs.getString("graph_quality", null), GraphQuality.HIGH),
            autoSaveHistory = prefs.getBoolean("auto_history", true),
            highContrast = prefs.getBoolean("high_contrast", false),
            refreshFrequencyMinutes = prefs.getInt("refresh_min", 15),
            backgroundDataAllowed = prefs.getBoolean("bg_data", true),
            memoryRegister = prefs.getString("memory_reg", "0") ?: "0",
            pinnedTools = pinned,
            safeSpaceEnabled = prefs.getBoolean("safe_space_enabled", false),
            vaultTrigger = enumOrDefault(prefs.getString("vault_trigger", null), VaultTriggerType.LONG_PRESS_EQUALS),
            vaultLongPressMs = prefs.getLong("vault_lp_ms", 1200L),
            vaultSequence = prefs.getString("vault_seq", "1984=") ?: "1984=",
            vaultBiometricsEnabled = prefs.getBoolean("vault_bio", false),
            vaultAutoLockSeconds = prefs.getInt("vault_autolock", 60),
            vaultAuthMode = enumOrDefault(prefs.getString("vault_auth_mode", null), VaultAuthMode.PIN),
            currencyFavorites = favFx,
            metalsProvider = prefs.getString("metals_provider", "metals.dev") ?: "metals.dev",
        )
    }

    fun update(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_state.value)
        _state.value = next
        prefs.edit()
            .putString("theme_mode", next.themeMode.name)
            .putBoolean("liquid_glass_enabled", next.liquidGlassEnabled)
            .putString("glass_intensity", next.glassIntensity.name)
            .putString("accent", next.accentPreset.name)
            .putString("btn_shape", next.buttonShape.name)
            .putString("language", next.language.name)
            .putString("angle_mode", next.angleMode.name)
            .putInt("precision", next.decimalPrecision)
            .putBoolean("grouping", next.useGroupingSeparators)
            .putBoolean("haptics", next.hapticsEnabled)
            .putBoolean("sound", next.soundEnabled)
            .putString("anim", next.animationIntensity.name)
            .putBoolean("battery_saver", next.batterySaverMode)
            .putString("graph_quality", next.graphQuality.name)
            .putBoolean("auto_history", next.autoSaveHistory)
            .putBoolean("high_contrast", next.highContrast)
            .putInt("refresh_min", next.refreshFrequencyMinutes)
            .putBoolean("bg_data", next.backgroundDataAllowed)
            .putString("memory_reg", next.memoryRegister)
            .putString("pinned_tools", next.pinnedTools.joinToString(",") { it.route })
            .putBoolean("safe_space_enabled", next.safeSpaceEnabled)
            .putString("vault_trigger", next.vaultTrigger.name)
            .putLong("vault_lp_ms", next.vaultLongPressMs)
            .putString("vault_seq", next.vaultSequence)
            .putBoolean("vault_bio", next.vaultBiometricsEnabled)
            .putInt("vault_autolock", next.vaultAutoLockSeconds)
            .putString("vault_auth_mode", next.vaultAuthMode.name)
            .putString("fx_favorites", next.currencyFavorites.joinToString(","))
            .putString("metals_provider", next.metalsProvider)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default
}
