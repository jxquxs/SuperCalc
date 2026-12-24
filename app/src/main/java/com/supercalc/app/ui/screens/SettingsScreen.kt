package com.supercalc.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supercalc.app.core.localization.LocalStrings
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
import com.supercalc.app.core.model.VaultTriggerType
import com.supercalc.app.ui.components.PillSegmentRow
import com.supercalc.app.ui.components.PrimaryActionButton
import com.supercalc.app.ui.components.StatusBadge
import com.supercalc.app.ui.components.UltraChip
import com.supercalc.app.ui.components.UltraDialog
import com.supercalc.app.ui.components.UltraGroupedSection
import com.supercalc.app.ui.components.UltraRowDivider
import com.supercalc.app.ui.components.UltraSettingsRow
import com.supercalc.app.ui.components.UltraSlider
import com.supercalc.app.ui.components.UltraSwitch
import com.supercalc.app.ui.components.UltraTextField
import com.supercalc.app.ui.theme.BadgeIndigo
import com.supercalc.app.ui.theme.BadgeMint
import com.supercalc.app.ui.theme.BadgeRose
import com.supercalc.app.ui.theme.BadgeSlate
import com.supercalc.app.ui.theme.BadgeTeal
import com.supercalc.app.ui.theme.DisplayFontFamily
import com.supercalc.app.ui.theme.LocalMotionConfig
import com.supercalc.app.ui.theme.LocalUltraColors
import com.supercalc.app.ui.theme.UltraMotion
import com.supercalc.app.ui.theme.resolveAccent

@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    hasMetalsKey: Boolean,
    onUpdatePrefs: ((AppPreferences) -> AppPreferences) -> Unit,
    onSaveMetalsKey: (String) -> Unit,
    onClearMarketCache: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenSafeSpace: () -> Unit,
    onResetVault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalUltraColors.current
    val strings = LocalStrings.current
    val motion = LocalMotionConfig.current

    var metalsKeyInput by remember { mutableStateOf("") }
    var confirmResetVault by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // Liquid Glass Hero & Live Intensity Controls
        UltraGroupedSection(
            title = strings.liquidGlassLabel,
            footer = strings.liquidGlassSubtitle,
            borderColor = if (prefs.liquidGlassEnabled) colors.operatorKey.copy(alpha = 0.45f) else null,
        ) {
            LiquidGlassPreviewBanner(
                enabled = prefs.liquidGlassEnabled,
                intensity = prefs.glassIntensity,
                accent = colors.operatorKey,
                isDark = colors.isDark,
            )
            UltraRowDivider(insetStart = false)
            UltraSettingsRow(
                title = strings.liquidGlassLabel,
                subtitle = if (prefs.liquidGlassEnabled) {
                    when (prefs.glassIntensity) {
                        GlassIntensity.SUBTLE -> strings.glassSubtle
                        GlassIntensity.BALANCED -> strings.glassBalanced
                        GlassIntensity.DEEP -> strings.glassDeep
                    }
                } else strings.darkMode + " / " + strings.lightMode,
                icon = Icons.Outlined.AutoAwesome,
                iconBg = colors.operatorKey,
                trailing = {
                    UltraSwitch(
                        checked = prefs.liquidGlassEnabled,
                        onCheckedChange = { v -> onUpdatePrefs { it.copy(liquidGlassEnabled = v) } },
                        modifier = Modifier.testTag("settings_liquid_glass_toggle"),
                    )
                },
            )
            AnimatedVisibility(
                visible = prefs.liquidGlassEnabled,
                enter = fadeIn(tween(180)) + expandVertically(tween(UltraMotion.drawerDuration(motion.effectiveEnabled))),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(UltraMotion.drawerDuration(motion.effectiveEnabled))),
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 2.dp)) {
                    Text(
                        strings.glassIntensityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    PillSegmentRow(
                        items = listOf(strings.glassSubtle, strings.glassBalanced, strings.glassDeep),
                        selectedIndex = prefs.glassIntensity.ordinal,
                        onSelect = { idx -> onUpdatePrefs { it.copy(glassIntensity = GlassIntensity.entries[idx]) } },
                        modifier = Modifier.testTag("settings_glass_intensity"),
                    )
                }
            }
        }

        // Appearance (Theme, Accent Swatches, Button Shape, Display Toggles)
        UltraGroupedSection(title = strings.appearanceSection) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, tint = BadgeIndigo, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.themeModeLabel, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                }
                Spacer(Modifier.height(10.dp))
                PillSegmentRow(
                    items = listOf(strings.darkMode, strings.lightMode, strings.systemMode),
                    selectedIndex = prefs.themeMode.ordinal,
                    onSelect = { idx -> onUpdatePrefs { it.copy(themeMode = ThemeMode.entries[idx]) } },
                )
            }
            UltraRowDivider(insetStart = false)
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(strings.accentColor, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val swatch = resolveAccent(preset, colors.isDark)
                        val selected = prefs.accentPreset == preset
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) colors.textPrimary.copy(alpha = 0.85f) else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { onUpdatePrefs { it.copy(accentPreset = preset) } }
                                .padding(6.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(swatch),
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = preset.name, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            UltraRowDivider(insetStart = false)
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.RoundedCorner, contentDescription = null, tint = BadgeTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.buttonShapeLabel, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                }
                Spacer(Modifier.height(10.dp))
                PillSegmentRow(
                    items = listOf("Circle", "Squircle", "Rounded"),
                    selectedIndex = prefs.buttonShape.ordinal,
                    onSelect = { idx -> onUpdatePrefs { it.copy(buttonShape = ButtonShapeStyle.entries[idx]) } },
                )
            }
            UltraRowDivider(insetStart = false)
            UltraSettingsRow(
                title = strings.hapticsLabel,
                icon = Icons.Outlined.Vibration,
                iconBg = BadgeMint,
                trailing = { UltraSwitch(prefs.hapticsEnabled, { v -> onUpdatePrefs { it.copy(hapticsEnabled = v) } }) },
            )
            UltraRowDivider()
            UltraSettingsRow(
                title = strings.soundLabel,
                icon = Icons.Outlined.VolumeUp,
                iconBg = BadgeRose,
                trailing = { UltraSwitch(prefs.soundEnabled, { v -> onUpdatePrefs { it.copy(soundEnabled = v) } }) },
            )
            UltraRowDivider()
            UltraSettingsRow(
                title = strings.groupingLabel,
                icon = Icons.Outlined.Calculate,
                iconBg = BadgeIndigo,
                trailing = { UltraSwitch(prefs.useGroupingSeparators, { v -> onUpdatePrefs { it.copy(useGroupingSeparators = v) } }) },
            )
            UltraRowDivider()
            UltraSettingsRow(
                title = strings.highContrastLabel,
                icon = Icons.Outlined.Contrast,
                iconBg = BadgeSlate,
                trailing = { UltraSwitch(prefs.highContrast, { v -> onUpdatePrefs { it.copy(highContrast = v) } }) },
            )
        }

        // Language
        UltraGroupedSection(title = strings.languageSection) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Language, contentDescription = null, tint = BadgeTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.languageSection, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                }
                Spacer(Modifier.height(10.dp))
                PillSegmentRow(
                    items = listOf("English", "Español"),
                    selectedIndex = if (prefs.language == AppLanguage.EN) 0 else 1,
                    onSelect = { idx -> onUpdatePrefs { it.copy(language = if (idx == 0) AppLanguage.EN else AppLanguage.ES) } },
                    modifier = Modifier.testTag("settings_language_toggle"),
                )
            }
        }

        // Calculator Preferences
        UltraGroupedSection(title = strings.calculatorSection) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(strings.angleModeLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Spacer(Modifier.height(8.dp))
                PillSegmentRow(
                    items = AngleMode.entries.map { it.name },
                    selectedIndex = prefs.angleMode.ordinal,
                    onSelect = { idx -> onUpdatePrefs { it.copy(angleMode = AngleMode.entries[idx]) } },
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.precision, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text("${prefs.decimalPrecision}", style = MaterialTheme.typography.labelLarge, color = colors.operatorKey)
                }
                UltraSlider(
                    value = prefs.decimalPrecision.toFloat(),
                    onValueChange = { v -> onUpdatePrefs { it.copy(decimalPrecision = v.toInt().coerceIn(1, 12)) } },
                    valueRange = 1f..12f,
                )
            }
            UltraRowDivider(insetStart = false)
            UltraSettingsRow(
                title = strings.autoSaveHistoryLabel,
                icon = Icons.Outlined.History,
                iconBg = BadgeSlate,
                trailing = { UltraSwitch(prefs.autoSaveHistory, { v -> onUpdatePrefs { it.copy(autoSaveHistory = v) } }) },
            )
        }

        // Performance & Animations
        UltraGroupedSection(title = strings.performanceSection) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ShowChart, contentDescription = null, tint = colors.positive, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.graphQualityLabel, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                }
                Spacer(Modifier.height(8.dp))
                PillSegmentRow(
                    items = listOf("High", "Balanced", "Saver"),
                    selectedIndex = prefs.graphQuality.ordinal,
                    onSelect = { idx -> onUpdatePrefs { it.copy(graphQuality = GraphQuality.entries[idx]) } },
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Animation, contentDescription = null, tint = BadgeIndigo, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.animationLabel, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                }
                Spacer(Modifier.height(8.dp))
                PillSegmentRow(
                    items = listOf("Full", "Reduced", "Off"),
                    selectedIndex = prefs.animationIntensity.ordinal,
                    onSelect = { idx -> onUpdatePrefs { it.copy(animationIntensity = AnimationIntensity.entries[idx]) } },
                )
            }
            UltraRowDivider(insetStart = false)
            UltraSettingsRow(
                title = strings.batterySaverLabel,
                icon = Icons.Outlined.BatterySaver,
                iconBg = colors.positive,
                trailing = { UltraSwitch(prefs.batterySaverMode, { v -> onUpdatePrefs { it.copy(batterySaverMode = v) } }) },
            )
            UltraRowDivider()
            UltraSettingsRow(
                title = strings.backgroundDataLabel,
                icon = Icons.Outlined.Sync,
                iconBg = BadgeTeal,
                trailing = { UltraSwitch(prefs.backgroundDataAllowed, { v -> onUpdatePrefs { it.copy(backgroundDataAllowed = v) } }) },
            )
        }

        // Data & Market Providers
        UltraGroupedSection(
            title = strings.dataServicesSection,
            footer = strings.paidApiNotice,
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("• FX Rates: Frankfurter API (api.frankfurter.dev) — free, no key, daily ECB reference.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text("• Crypto: CoinGecko public tier + Coinbase Exchange fallback — free, IP rate-limited.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                if (hasMetalsKey) {
                    StatusBadge(strings.metalsKeySaved, colors.positive)
                }
                UltraTextField(
                    value = metalsKeyInput,
                    onValueChange = { metalsKeyInput = it },
                    label = strings.metalsApiKeyLabel,
                    placeholder = strings.metalsApiKeyHint,
                    visualTransformation = PasswordVisualTransformation(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrimaryActionButton(strings.save, Modifier.weight(1f)) {
                        onSaveMetalsKey(metalsKeyInput)
                        metalsKeyInput = ""
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceHighlight)
                            .clickable(onClick = onClearMarketCache)
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(strings.clearCache, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    }
                }
            }
        }

        // Privacy & Optional Safe Space (Disabled by default)
        UltraGroupedSection(
            title = strings.privacySection,
            footer = strings.safeSpaceSubtitle,
            borderColor = if (prefs.safeSpaceEnabled) colors.operatorKey.copy(alpha = 0.5f) else null,
        ) {
            UltraSettingsRow(
                title = strings.enableSafeSpace,
                icon = Icons.Outlined.Lock,
                iconBg = colors.negative,
                trailing = { UltraSwitch(prefs.safeSpaceEnabled, { v -> onUpdatePrefs { it.copy(safeSpaceEnabled = v) } }) },
            )
            AnimatedVisibility(visible = prefs.safeSpaceEnabled) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.triggerLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VaultTriggerType.entries.forEach { tr ->
                            UltraChip(
                                selected = prefs.vaultTrigger == tr,
                                label = when (tr) {
                                    VaultTriggerType.LONG_PRESS_EQUALS -> "Hold ="
                                    VaultTriggerType.LONG_PRESS_ONE -> "Hold 1"
                                    VaultTriggerType.LONG_PRESS_ZERO -> "Hold 0"
                                    VaultTriggerType.CUSTOM_SEQUENCE -> "Sequence"
                                    VaultTriggerType.SETTINGS_ONLY -> "Settings"
                                },
                                onClick = { onUpdatePrefs { it.copy(vaultTrigger = tr) } },
                            )
                        }
                    }
                    if (prefs.vaultTrigger == VaultTriggerType.CUSTOM_SEQUENCE) {
                        UltraTextField(
                            value = prefs.vaultSequence,
                            onValueChange = { seq -> onUpdatePrefs { it.copy(vaultSequence = seq.take(10)) } },
                            label = strings.sequenceLabel,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Fingerprint, contentDescription = null, tint = colors.operatorKey, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.biometricToggle, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                        UltraSwitch(prefs.vaultBiometricsEnabled, { v -> onUpdatePrefs { it.copy(vaultBiometricsEnabled = v) } })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PrimaryActionButton(strings.openVaultNow, Modifier.weight(1f), onClick = onOpenSafeSpace)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.negative.copy(alpha = 0.14f))
                                .clickable { confirmResetVault = true }
                                .padding(horizontal = 16.dp),
                        ) {
                            Text(strings.reset, style = MaterialTheme.typography.labelLarge, color = colors.negative)
                        }
                    }
                }
            }
        }

        // Data Management
        UltraGroupedSection(title = strings.dataSection) {
            UltraSettingsRow(
                title = "${strings.clearAll}: ${strings.toolName(ToolDestination.HISTORY)}",
                icon = Icons.Outlined.DeleteOutline,
                iconBg = colors.negative,
                onClick = onClearHistory,
            )
            UltraRowDivider()
            UltraSettingsRow(
                title = strings.clearCache,
                icon = Icons.Outlined.CloudDownload,
                iconBg = BadgeSlate,
                onClick = onClearMarketCache,
            )
        }

        // Credits
        UltraGroupedSection(title = strings.creditsSection) {
            CreditsCard(allowNetwork = prefs.backgroundDataAllowed)
        }
        Spacer(Modifier.height(28.dp))
    }

    if (confirmResetVault) {
        UltraDialog(
            title = strings.resetVault,
            onDismiss = { confirmResetVault = false },
            dismissLabel = strings.cancel,
            confirmLabel = strings.delete,
            isDestructive = true,
            onConfirm = {
                onResetVault()
                confirmResetVault = false
            },
        ) {
            Text(strings.recoveryCodeWarning, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}

/**
 * Interactive mini preview showing real-time Liquid Glass vs Classic iOS surface contrast.
 */
@Composable
private fun LiquidGlassPreviewBanner(
    enabled: Boolean,
    intensity: GlassIntensity,
    accent: Color,
    isDark: Boolean,
) {
    val glassAlpha by animateColorAsState(
        targetValue = when {
            !enabled && isDark -> Color(0xFF1C1C1F)
            !enabled -> Color(0xFFFFFFFF)
            intensity == GlassIntensity.SUBTLE -> if (isDark) Color(0xB8181820) else Color(0xCCFFFFFF)
            intensity == GlassIntensity.BALANCED -> if (isDark) Color(0x881A1A26) else Color(0xAAFFFFFF)
            else -> if (isDark) Color(0x5E161624) else Color(0x88FFFFFF)
        },
        animationSpec = tween(260),
        label = "prev_glass",
    )

    val bgBrush = if (enabled) {
        Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = if (isDark) 0.45f else 0.30f),
                if (isDark) Color(0xFF283A8A) else Color(0xFF9AC5FF),
                if (isDark) Color(0xFF4A2070) else Color(0xFFD6B8FF),
            ),
        )
    } else {
        Brush.linearGradient(
            colors = if (isDark) listOf(Color(0xFF0A0A0D), Color(0xFF151519)) else listOf(Color(0xFFEBEBF2), Color(0xFFF7F7FA)),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .padding(12.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Mini frosted calculator readout chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(glassAlpha)
                    .border(
                        width = if (enabled) 1.dp else 0.75.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (enabled) 0.48f else 0.12f),
                                Color.White.copy(alpha = if (enabled) 0.08f else 0.04f),
                            ),
                        ),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Icon(
                    Icons.Outlined.BlurOn,
                    contentDescription = null,
                    tint = if (enabled) accent else if (isDark) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    "42,085.6",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 20.sp,
                    color = if (isDark) Color.White else Color(0xFF111114),
                )
            }

            // Mini dimensional accent key
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (enabled) 0.88f else 1f))
                    .border(
                        width = if (enabled) 1.dp else 0.dp,
                        color = Color.White.copy(alpha = if (enabled) 0.42f else 0f),
                        shape = CircleShape,
                    ),
            ) {
                Text("=", fontSize = 24.sp, fontWeight = FontWeight.Medium, color = Color.White)
            }
        }
    }
}
