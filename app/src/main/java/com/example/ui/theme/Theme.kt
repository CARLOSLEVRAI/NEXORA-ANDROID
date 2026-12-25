package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NexoraDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = ElectricVioletContainer,
    onPrimaryContainer = ElectricVioletSoft,
    secondary = LuminousCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = LuminousCyanContainer,
    onSecondaryContainer = LuminousCyanSoft,
    tertiary = RoseAccent,
    onTertiary = Color.White,
    tertiaryContainer = RoseContainer,
    onTertiaryContainer = Color(0xFFFDA4AF),
    background = MidnightNavy,
    onBackground = TextPrimaryDark,
    surface = MidnightNavyElevated,
    onSurface = TextPrimaryDark,
    surfaceVariant = MidnightNavyCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = MidnightNavy,
    surfaceContainerLow = Color(0xFF0E1529),
    surfaceContainer = MidnightNavyElevated,
    surfaceContainerHigh = MidnightNavyCard,
    surfaceContainerHighest = Color(0xFF1E2B4D),
    outline = MidnightNavyStroke,
    outlineVariant = Color(0xFF1C2745),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
)

private val NexoraLightColorScheme = lightColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = ElectricVioletLightContainer,
    onPrimaryContainer = Color(0xFF4C1D95),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = LuminousCyanLightContainer,
    onSecondaryContainer = Color(0xFF155E75),
    tertiary = RoseAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE4E6),
    onTertiaryContainer = Color(0xFF9F1239),
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFDEE6F6),
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White,
)

val NexoraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

object NexoraGradients {
    val brandPrimary = Brush.linearGradient(
        colors = listOf(ElectricViolet, LuminousCyan),
    )
    val brandSubtle = Brush.linearGradient(
        colors = listOf(ElectricViolet.copy(alpha = 0.25f), LuminousCyan.copy(alpha = 0.18f)),
    )
    val cardOverlay = Brush.verticalGradient(
        colors = listOf(Color.Transparent, MidnightNavy.copy(alpha = 0.55f), MidnightNavy.copy(alpha = 0.94f)),
    )
    val premiumGold = Brush.linearGradient(
        colors = listOf(Color(0xFF9333EA), ElectricViolet, LuminousCyan),
    )
}

@Composable
fun NexoraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) NexoraDarkColorScheme else NexoraLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NexoraTypography,
        shapes = NexoraShapes,
        content = content,
    )
}
