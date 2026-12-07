package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LastChanceDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = CrispWhite,
    primaryContainer = CrimsonDark,
    onPrimaryContainer = CrispWhite,
    secondary = GoldAccent,
    onSecondary = PitchBlack,
    secondaryContainer = GoldDark,
    onSecondaryContainer = GoldBright,
    tertiary = EmeraldGreen,
    onTertiary = PitchBlack,
    tertiaryContainer = EmeraldDark,
    onTertiaryContainer = CrispWhite,
    background = PitchBlack,
    onBackground = CrispWhite,
    surface = CharcoalSurface,
    onSurface = CrispWhite,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = SlateMuted,
    outline = CharcoalBorder,
    outlineVariant = CrimsonBorder,
    error = ErrorRed,
    onError = CrispWhite
)

val LastChanceShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LastChanceTheme(
    content: @Composable () -> Unit
) {

    MaterialTheme(
        colorScheme = LastChanceDarkColorScheme,
        typography = LastChanceTypography,
        shapes = LastChanceShapes,
        content = content
    )
}
