package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AuraDarkColorScheme = darkColorScheme(
    primary = AzureAccent,
    onPrimary = TextPrimary,
    primaryContainer = AzureSoft,
    onPrimaryContainer = TextPrimary,
    secondary = EmeraldUnlock,
    onSecondary = PureOled,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = EmeraldUnlock,
    tertiary = AmberGlow,
    onTertiary = PureOled,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = AmberGlow,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = SurfaceCharcoal,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = PureOled,
    surfaceContainerLow = SurfaceCharcoal,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceCardHigh,
    surfaceContainerHighest = BorderHairline,
    outline = BorderHairline,
    outlineVariant = SurfaceCardHigh,
    error = CoralPulse,
    onError = TextPrimary,
)

private val AuraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AuraIslandTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AuraDarkColorScheme,
        typography = AppTypography,
        shapes = AuraShapes,
        content = content,
    )
}
