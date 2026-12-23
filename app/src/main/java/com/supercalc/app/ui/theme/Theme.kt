package com.supercalc.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.supercalc.app.core.model.AccentPreset
import com.supercalc.app.core.model.AnimationIntensity
import com.supercalc.app.core.model.GlassIntensity
import com.supercalc.app.core.model.ThemeMode

@Immutable
data class UltraColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val digitKey: Color,
    val digitKeyPressed: Color,
    val functionKey: Color,
    val functionKeyPressed: Color,
    val functionKeyContent: Color,
    val operatorKey: Color,
    val operatorKeyContent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val hairlineStrong: Color,
    val positive: Color,
    val negative: Color,
    val warning: Color,
    val info: Color,
)

@Immutable
data class UltraGlassSpec(
    val enabled: Boolean = false,
    val intensity: GlassIntensity = GlassIntensity.BALANCED,
    val tier1Alpha: Float = 1f,
    val tier2Alpha: Float = 1f,
    val tier3Alpha: Float = 1f,
    val specularTop: Color = Color.Transparent,
    val specularBottom: Color = Color.Transparent,
    val innerHighlight: Color = Color.Transparent,
    val meshAlpha: Float = 0f,
    val blurRadius: Dp = 0.dp,
    val keySpecularAlpha: Float = 0f,
    val dockBorderAlpha: Float = 0f,
)

@Immutable
data class UltraMotionConfig(
    val intensity: AnimationIntensity = AnimationIntensity.FULL,
    val batterySaver: Boolean = false,
    val systemReducedMotion: Boolean = false,
) {
    val effectiveFull: Boolean
        get() = intensity == AnimationIntensity.FULL && !batterySaver && !systemReducedMotion
    val effectiveEnabled: Boolean
        get() = intensity != AnimationIntensity.OFF && !systemReducedMotion
    val transitionBlurEnabled: Boolean
        get() = effectiveFull
    val ambientAnimationEnabled: Boolean
        get() = effectiveFull
}

val LocalUltraColors = staticCompositionLocalOf {
    UltraColors(
        isDark = true,
        background = DarkBackground,
        surface = DarkSurface,
        surfaceElevated = DarkSurfaceElevated,
        surfaceHighlight = DarkSurfaceHighlight,
        digitKey = DarkDigitKey,
        digitKeyPressed = DarkDigitKeyPressed,
        functionKey = DarkFunctionKey,
        functionKeyPressed = DarkFunctionKeyPressed,
        functionKeyContent = Color.Black,
        operatorKey = AccentOrangeDark,
        operatorKeyContent = Color.White,
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        textTertiary = DarkTextTertiary,
        divider = DarkDivider,
        hairlineStrong = DarkHairlineStrong,
        positive = PositiveGreen,
        negative = NegativeRed,
        warning = WarningAmber,
        info = InfoBlue,
    )
}

val LocalGlassSpec = staticCompositionLocalOf { UltraGlassSpec() }
val LocalMotionConfig = staticCompositionLocalOf { UltraMotionConfig() }

private val UltraShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

fun resolveAccent(preset: AccentPreset, isDark: Boolean): Color = when (preset) {
    AccentPreset.ORANGE -> if (isDark) AccentOrangeDark else AccentOrangeLight
    AccentPreset.BLUE -> if (isDark) AccentBlue else AccentBlueLight
    AccentPreset.EMERALD -> if (isDark) AccentEmerald else PositiveGreenLight
    AccentPreset.CORAL -> if (isDark) AccentCoral else NegativeRedLight
    AccentPreset.VIOLET -> if (isDark) AccentViolet else AccentVioletLight
    AccentPreset.CYAN -> if (isDark) AccentGraphite else InfoBlueLight
}

@Composable
private fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            scale == 0f
        } catch (_: Throwable) {
            false
        }
    }
}

@Composable
fun SuperCalcTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    liquidGlassEnabled: Boolean = false,
    glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    accentPreset: AccentPreset = AccentPreset.ORANGE,
    animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    batterySaverMode: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val systemReduced = rememberSystemReducedMotion()
    val motionConfig = remember(animationIntensity, batterySaverMode, systemReduced) {
        UltraMotionConfig(animationIntensity, batterySaverMode, systemReduced)
    }
    val animMs = if (motionConfig.effectiveEnabled) 260 else 0

    val targetAccent = resolveAccent(accentPreset, isDark)
    val accent by animateColorAsState(targetAccent, tween(animMs), label = "theme_accent")

    val targetBg = if (isDark) {
        if (liquidGlassEnabled) Color(0xFF050508) else DarkBackground
    } else {
        if (liquidGlassEnabled) Color(0xFFECEEF6) else LightBackground
    }
    val bg by animateColorAsState(targetBg, tween(animMs), label = "theme_bg")

    val targetSurface = if (isDark) {
        if (highContrast) Color(0xFF0D0D10) else DarkSurface
    } else LightSurface
    val surface by animateColorAsState(targetSurface, tween(animMs), label = "theme_surface")

    val targetElevated = if (isDark) {
        if (highContrast) Color(0xFF17171B) else DarkSurfaceElevated
    } else LightSurfaceElevated
    val surfaceElevated by animateColorAsState(targetElevated, tween(animMs), label = "theme_elev")

    val targetHighlight = if (isDark) {
        if (highContrast) Color(0xFF28282E) else DarkSurfaceHighlight
    } else LightSurfaceHighlight
    val surfaceHighlight by animateColorAsState(targetHighlight, tween(animMs), label = "theme_high")

    val ultraColors = if (isDark) {
        UltraColors(
            isDark = true,
            background = bg,
            surface = surface,
            surfaceElevated = surfaceElevated,
            surfaceHighlight = surfaceHighlight,
            digitKey = if (highContrast) Color(0xFF26262C) else DarkDigitKey,
            digitKeyPressed = DarkDigitKeyPressed,
            functionKey = DarkFunctionKey,
            functionKeyPressed = DarkFunctionKeyPressed,
            functionKeyContent = Color.Black,
            operatorKey = accent,
            operatorKeyContent = if (accentPreset == AccentPreset.CYAN || accentPreset == AccentPreset.EMERALD) Color.Black else Color.White,
            textPrimary = DarkTextPrimary,
            textSecondary = if (highContrast) Color(0xFFD5D5DC) else DarkTextSecondary,
            textTertiary = DarkTextTertiary,
            divider = if (highContrast) Color(0x3DFFFFFF) else DarkDivider,
            hairlineStrong = if (highContrast) Color(0x52FFFFFF) else DarkHairlineStrong,
            positive = PositiveGreen,
            negative = NegativeRed,
            warning = WarningAmber,
            info = InfoBlue,
        )
    } else {
        UltraColors(
            isDark = false,
            background = bg,
            surface = surface,
            surfaceElevated = surfaceElevated,
            surfaceHighlight = surfaceHighlight,
            digitKey = LightDigitKey,
            digitKeyPressed = LightDigitKeyPressed,
            functionKey = LightFunctionKey,
            functionKeyPressed = LightFunctionKeyPressed,
            functionKeyContent = LightTextPrimary,
            operatorKey = accent,
            operatorKeyContent = Color.White,
            textPrimary = LightTextPrimary,
            textSecondary = if (highContrast) Color(0xFF3A3A40) else LightTextSecondary,
            textTertiary = LightTextTertiary,
            divider = if (highContrast) Color(0x2E000000) else LightDivider,
            hairlineStrong = if (highContrast) Color(0x40000000) else LightHairlineStrong,
            positive = PositiveGreenLight,
            negative = NegativeRedLight,
            warning = WarningAmberLight,
            info = InfoBlueLight,
        )
    }

    // Optical tier alphas & specular highlights (differentiated by elevation + intensity)
    val hcBoost = if (highContrast) 0.16f else 0f
    val rawTier1 = if (!liquidGlassEnabled) 1f else when (glassIntensity) {
        GlassIntensity.SUBTLE -> (if (isDark) 0.72f else 0.80f) + hcBoost
        GlassIntensity.BALANCED -> (if (isDark) 0.56f else 0.66f) + hcBoost
        GlassIntensity.DEEP -> (if (isDark) 0.40f else 0.52f) + hcBoost
    }.coerceAtMost(0.96f)
    val rawTier2 = if (!liquidGlassEnabled) 1f else when (glassIntensity) {
        GlassIntensity.SUBTLE -> (if (isDark) 0.80f else 0.86f) + hcBoost
        GlassIntensity.BALANCED -> (if (isDark) 0.68f else 0.74f) + hcBoost
        GlassIntensity.DEEP -> (if (isDark) 0.54f else 0.62f) + hcBoost
    }.coerceAtMost(0.97f)
    val rawTier3 = if (!liquidGlassEnabled) 1f else when (glassIntensity) {
        GlassIntensity.SUBTLE -> (if (isDark) 0.84f else 0.90f) + hcBoost
        GlassIntensity.BALANCED -> (if (isDark) 0.72f else 0.80f) + hcBoost
        GlassIntensity.DEEP -> (if (isDark) 0.58f else 0.68f) + hcBoost
    }.coerceAtMost(0.98f)
    val rawMesh = if (!liquidGlassEnabled) 0f else when (glassIntensity) {
        GlassIntensity.SUBTLE -> if (isDark) 0.24f else 0.20f
        GlassIntensity.BALANCED -> if (isDark) 0.42f else 0.34f
        GlassIntensity.DEEP -> if (isDark) 0.62f else 0.48f
    }
    val rawBlur = if (!liquidGlassEnabled) 0.dp else when (glassIntensity) {
        GlassIntensity.SUBTLE -> 10.dp
        GlassIntensity.BALANCED -> 18.dp
        GlassIntensity.DEEP -> 26.dp
    }
    val rawSpecTopAlpha = if (!liquidGlassEnabled) {
        if (isDark) 0.08f else 0.05f
    } else when (glassIntensity) {
        GlassIntensity.SUBTLE -> if (isDark) 0.18f else 0.62f
        GlassIntensity.BALANCED -> if (isDark) 0.28f else 0.78f
        GlassIntensity.DEEP -> if (isDark) 0.38f else 0.92f
    }
    val rawSpecBotAlpha = if (!liquidGlassEnabled) {
        if (isDark) 0.04f else 0.04f
    } else when (glassIntensity) {
        GlassIntensity.SUBTLE -> if (isDark) 0.06f else 0.14f
        GlassIntensity.BALANCED -> if (isDark) 0.10f else 0.22f
        GlassIntensity.DEEP -> if (isDark) 0.16f else 0.30f
    }

    val tier1Alpha by animateFloatAsState(rawTier1, tween(animMs), label = "glass_t1")
    val tier2Alpha by animateFloatAsState(rawTier2, tween(animMs), label = "glass_t2")
    val tier3Alpha by animateFloatAsState(rawTier3, tween(animMs), label = "glass_t3")
    val meshAlpha by animateFloatAsState(rawMesh, tween(animMs), label = "glass_mesh")
    val blurRadius by animateDpAsState(rawBlur, tween(animMs), label = "glass_blur")
    val specTopAlpha by animateFloatAsState(rawSpecTopAlpha, tween(animMs), label = "glass_stop")
    val specBotAlpha by animateFloatAsState(rawSpecBotAlpha, tween(animMs), label = "glass_sbot")

    val glassSpec = UltraGlassSpec(
        enabled = liquidGlassEnabled,
        intensity = glassIntensity,
        tier1Alpha = tier1Alpha,
        tier2Alpha = tier2Alpha,
        tier3Alpha = tier3Alpha,
        specularTop = if (liquidGlassEnabled) Color.White.copy(alpha = specTopAlpha) else ultraColors.divider,
        specularBottom = if (liquidGlassEnabled) {
            if (isDark) Color.White.copy(alpha = specBotAlpha) else Color.Black.copy(alpha = specBotAlpha * 0.45f)
        } else ultraColors.divider,
        innerHighlight = if (liquidGlassEnabled) {
            Color.White.copy(alpha = if (isDark) specTopAlpha * 0.34f else 0.45f)
        } else Color.Transparent,
        meshAlpha = meshAlpha,
        blurRadius = blurRadius,
        keySpecularAlpha = if (liquidGlassEnabled) specTopAlpha * 0.85f else if (isDark) 0.12f else 0.0f,
        dockBorderAlpha = if (liquidGlassEnabled) specTopAlpha else if (isDark) 0.14f else 0.09f,
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = ultraColors.operatorKeyContent,
            secondary = DarkFunctionKey,
            onSecondary = Color.Black,
            background = ultraColors.background,
            onBackground = ultraColors.textPrimary,
            surface = ultraColors.surface,
            onSurface = ultraColors.textPrimary,
            surfaceVariant = ultraColors.surfaceElevated,
            onSurfaceVariant = ultraColors.textSecondary,
            outline = ultraColors.divider,
            error = NegativeRed,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = LightFunctionKey,
            onSecondary = LightTextPrimary,
            background = ultraColors.background,
            onBackground = ultraColors.textPrimary,
            surface = ultraColors.surface,
            onSurface = ultraColors.textPrimary,
            surfaceVariant = ultraColors.surfaceElevated,
            onSurfaceVariant = ultraColors.textSecondary,
            outline = ultraColors.divider,
            error = NegativeRedLight,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(
        LocalUltraColors provides ultraColors,
        LocalGlassSpec provides glassSpec,
        LocalMotionConfig provides motionConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CalculatorTypography,
            shapes = UltraShapes,
            content = content,
        )
    }
}
