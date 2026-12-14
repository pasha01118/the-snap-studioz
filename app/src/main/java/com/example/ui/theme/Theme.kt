package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkGalaxyColorScheme = darkColorScheme(
    primary = NeonBlue,
    onPrimary = GalaxyBase,
    primaryContainer = NeonBlueContainer,
    onPrimaryContainer = NeonBlue,
    secondary = NeonViolet,
    onSecondary = Color.White,
    secondaryContainer = NeonVioletContainer,
    onSecondaryContainer = Color(0xFFC4B5FD),
    tertiary = GuardianGreen,
    onTertiary = GalaxyBase,
    background = GalaxyBase,
    onBackground = TextPrimary,
    surface = GalaxySurface,
    onSurface = TextPrimary,
    surfaceVariant = GalaxySurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = GalaxyBase,
    surfaceContainerLow = GalaxyMidnight,
    surfaceContainer = GalaxySurface,
    surfaceContainerHigh = GalaxySurfaceElevated,
    surfaceContainerHighest = GalaxySurfaceHigh,
    outline = BorderSubtle,
    outlineVariant = Color(0xFF1E293B),
    error = GuardianRed,
    onError = Color.White
)

private val SnapStudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SnapStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkGalaxyColorScheme,
        typography = SnapStudioTypography,
        shapes = SnapStudioShapes,
        content = content
    )
}
