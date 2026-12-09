package com.github.ljarka.toad.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Calm Deep Forest palette — Shinrin-yoku / mindfulness-inspired forest sanctuary. */
object ToadColors {
    val ForestCanvas = Color(0xFF163020)
    val ForestDeep = Color(0xFF0E2116)
    val ForestCard = Color(0xFF1D3B29)
    val ForestCardElevated = Color(0xFF244732)
    val ForestGlass = Color(0x940B1A11)
    val ForestGlassStrong = Color(0xBD0D1E14)
    val ForestGlassBorder = Color(0x24DCEBE0)
    val ForestDivider = Color(0x1ADCEBE0)

    val MossGlow = Color(0xFF74C69D)
    val MossContainer = Color(0xFF26533A)
    val SoftWhite = Color(0xFFF2F7F3)
    val SageMuted = Color(0xFF9BB5A3)
    val SageSubtle = Color(0xFF769280)
    val WarmBark = Color(0xFFD4A373)
    val Terracotta = Color(0xFFE08E6D)
    val SoftError = Color(0xFFE57373)
}

private val CalmForestDarkColors = darkColorScheme(
    primary = ToadColors.MossGlow,
    onPrimary = ToadColors.ForestDeep,
    primaryContainer = ToadColors.MossContainer,
    onPrimaryContainer = ToadColors.SoftWhite,
    secondary = ToadColors.WarmBark,
    onSecondary = ToadColors.ForestDeep,
    secondaryContainer = Color(0xFF33281D),
    onSecondaryContainer = Color(0xFFF3DEC7),
    tertiary = ToadColors.Terracotta,
    background = ToadColors.ForestCanvas,
    onBackground = ToadColors.SoftWhite,
    surface = ToadColors.ForestCanvas,
    onSurface = ToadColors.SoftWhite,
    surfaceVariant = ToadColors.ForestCard,
    onSurfaceVariant = ToadColors.SageMuted,
    surfaceContainerLowest = ToadColors.ForestDeep,
    surfaceContainerLow = Color(0xFF13291B),
    surfaceContainer = ToadColors.ForestCard,
    surfaceContainerHigh = ToadColors.ForestCardElevated,
    surfaceContainerHighest = Color(0xFF2A523B),
    outline = ToadColors.ForestGlassBorder,
    outlineVariant = ToadColors.ForestDivider,
    error = ToadColors.SoftError,
    onError = ToadColors.ForestDeep,
)

private val MorningClearingLightColors = lightColorScheme(
    primary = Color(0xFF2D6A4F),
    onPrimary = Color(0xFFF7FAF7),
    primaryContainer = Color(0xFFD8F3DC),
    onPrimaryContainer = Color(0xFF13331B),
    secondary = Color(0xFF8C5E3B),
    onSecondary = Color(0xFFFFFBF7),
    background = Color(0xFFF4F7F3),
    onBackground = Color(0xFF16261C),
    surface = Color(0xFFF4F7F3),
    onSurface = Color(0xFF16261C),
    surfaceVariant = Color(0xFFE4ECE5),
    onSurfaceVariant = Color(0xFF4F6657),
)

private val ToadTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp,
    ),
)

@Composable
fun ToadTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) CalmForestDarkColors else MorningClearingLightColors,
        typography = ToadTypography,
        content = content,
    )
}
