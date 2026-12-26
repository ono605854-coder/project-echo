package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class EchoExtendedColors(
    val heroGradient: Brush,
    val accentGradient: Brush,
    val cyanGlow: Color,
    val violetGlow: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val glassCard: Color,
    val cardAlt: Color,
    val secondaryBackground: Color,
    val glassBorder: Color,
    val mutedText: Color,
    val primaryButtonBg: Color,
    val primaryButtonContent: Color,
    val hostAAccent: Color,
    val hostBAccent: Color,
    val isDark: Boolean
)

val LocalEchoColors = staticCompositionLocalOf {
    EchoExtendedColors(
        heroGradient = Brush.linearGradient(listOf(EchoLightButtonDark, EchoLightButtonDark)),
        accentGradient = Brush.linearGradient(listOf(EchoLightButtonDark, EchoLightButtonDark)),
        cyanGlow = EchoLightTextPrimary,
        violetGlow = EchoLightButtonDark,
        success = EchoStatusSuccessLight,
        warning = EchoStatusWarningLight,
        danger = EchoStatusErrorLight,
        glassCard = EchoLightCard,
        cardAlt = EchoLightCardAlt,
        secondaryBackground = EchoLightSecondaryBg,
        glassBorder = EchoLightBorder,
        mutedText = EchoLightTextMuted,
        primaryButtonBg = EchoLightButtonDark,
        primaryButtonContent = EchoLightButtonText,
        hostAAccent = EchoLightButtonDark,
        hostBAccent = EchoLightTextSecondary,
        isDark = false
    )
}

private val EchoLightColorScheme = lightColorScheme(
    primary = EchoLightButtonDark,
    onPrimary = EchoLightButtonText,
    primaryContainer = EchoLightCardAlt,
    onPrimaryContainer = EchoLightTextPrimary,
    secondary = EchoLightTextSecondary,
    onSecondary = Color.White,
    secondaryContainer = EchoLightSecondaryBg,
    onSecondaryContainer = EchoLightTextPrimary,
    tertiary = EchoLightButtonDark,
    onTertiary = Color.White,
    tertiaryContainer = EchoLightCardAlt,
    onTertiaryContainer = EchoLightTextPrimary,
    background = EchoLightBackground,
    onBackground = EchoLightTextPrimary,
    surface = EchoLightBackground,
    onSurface = EchoLightTextPrimary,
    surfaceVariant = EchoLightCardAlt,
    onSurfaceVariant = EchoLightTextSecondary,
    surfaceContainerLowest = EchoLightBackground,
    surfaceContainerLow = EchoLightSecondaryBg,
    surfaceContainer = EchoLightCard,
    surfaceContainerHigh = EchoLightSecondaryBg,
    surfaceContainerHighest = EchoLightCardAlt,
    outline = EchoLightBorder,
    outlineVariant = EchoLightBorder,
    error = EchoStatusErrorLight,
    onError = Color.White,
    errorContainer = Color(0xFFFDF2F2),
    onErrorContainer = EchoStatusErrorLight
)

private val EchoDarkColorScheme = darkColorScheme(
    primary = EchoDarkButtonLight,
    onPrimary = EchoDarkButtonText,
    primaryContainer = EchoDarkCardAlt,
    onPrimaryContainer = EchoDarkTextPrimary,
    secondary = EchoDarkTextSecondary,
    onSecondary = EchoDarkBackground,
    secondaryContainer = EchoDarkCardAlt,
    onSecondaryContainer = EchoDarkTextPrimary,
    tertiary = EchoDarkTextPrimary,
    onTertiary = EchoDarkBackground,
    tertiaryContainer = EchoDarkCardAlt,
    onTertiaryContainer = EchoDarkTextPrimary,
    background = EchoDarkBackground,
    onBackground = EchoDarkTextPrimary,
    surface = EchoDarkBackground,
    onSurface = EchoDarkTextPrimary,
    surfaceVariant = EchoDarkCardAlt,
    onSurfaceVariant = EchoDarkTextSecondary,
    surfaceContainerLowest = EchoDarkBackground,
    surfaceContainerLow = EchoDarkSecondaryBg,
    surfaceContainer = EchoDarkCard,
    surfaceContainerHigh = EchoDarkCard,
    surfaceContainerHighest = EchoDarkCardAlt,
    outline = EchoDarkBorder,
    outlineVariant = EchoDarkBorder,
    error = EchoStatusErrorDark,
    onError = EchoDarkBackground,
    errorContainer = Color(0xFF2B1C1B),
    onErrorContainer = EchoStatusErrorDark
)

val EchoShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun ProjectEchoTheme(
    themeMode: String = "LIGHT",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode.uppercase()) {
        "DARK" -> true
        "SYSTEM" -> systemDark
        else -> false
    }

    val colorScheme = if (useDark) EchoDarkColorScheme else EchoLightColorScheme
    val extendedColors = if (useDark) {
        EchoExtendedColors(
            heroGradient = Brush.linearGradient(listOf(EchoDarkCard, EchoDarkCard)),
            accentGradient = Brush.linearGradient(listOf(EchoDarkButtonLight, EchoDarkButtonLight)),
            cyanGlow = EchoDarkTextPrimary,
            violetGlow = EchoDarkTextPrimary,
            success = EchoStatusSuccessDark,
            warning = EchoStatusWarningDark,
            danger = EchoStatusErrorDark,
            glassCard = EchoDarkCard,
            cardAlt = EchoDarkCardAlt,
            secondaryBackground = EchoDarkSecondaryBg,
            glassBorder = EchoDarkBorder,
            mutedText = EchoDarkTextMuted,
            primaryButtonBg = EchoDarkButtonLight,
            primaryButtonContent = EchoDarkButtonText,
            hostAAccent = EchoDarkTextPrimary,
            hostBAccent = EchoDarkTextSecondary,
            isDark = true
        )
    } else {
        EchoExtendedColors(
            heroGradient = Brush.linearGradient(listOf(EchoLightCard, EchoLightSecondaryBg)),
            accentGradient = Brush.linearGradient(listOf(EchoLightButtonDark, EchoLightButtonDark)),
            cyanGlow = EchoLightTextPrimary,
            violetGlow = EchoLightButtonDark,
            success = EchoStatusSuccessLight,
            warning = EchoStatusWarningLight,
            danger = EchoStatusErrorLight,
            glassCard = EchoLightCard,
            cardAlt = EchoLightCardAlt,
            secondaryBackground = EchoLightSecondaryBg,
            glassBorder = EchoLightBorder,
            mutedText = EchoLightTextMuted,
            primaryButtonBg = EchoLightButtonDark,
            primaryButtonContent = EchoLightButtonText,
            hostAAccent = EchoLightButtonDark,
            hostBAccent = EchoLightTextSecondary,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalEchoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EchoTypography,
            shapes = EchoShapes,
            content = content
        )
    }
}
