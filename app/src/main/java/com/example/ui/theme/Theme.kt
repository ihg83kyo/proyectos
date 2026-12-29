package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PitWallColorScheme = lightColorScheme(
    primary = PitWallNavy,
    onPrimary = TextOnDark,
    primaryContainer = PitWallSlate,
    onPrimaryContainer = TextOnDark,
    secondary = PitAmber,
    onSecondary = PitWallNavy,
    secondaryContainer = PitAmberContainer,
    onSecondaryContainer = PitAmberOnContainer,
    tertiary = PitEmerald,
    onTertiary = PitWallNavy,
    tertiaryContainer = PitEmeraldContainer,
    onTertiaryContainer = PitEmeraldOnContainer,
    error = PitCrimson,
    onError = SurfaceCard,
    errorContainer = PitCrimsonContainer,
    onErrorContainer = PitCrimsonOnContainer,
    background = SurfaceCanvas,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = SurfaceCard,
    surfaceContainerLow = SurfaceSubtle,
    surfaceContainer = SurfaceCanvas,
    surfaceContainerHigh = SurfaceMuted,
    surfaceContainerHighest = BorderLight,
    outline = BorderLight,
    outlineVariant = SurfaceMuted
)

val PitWallShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HServiautozTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PitWallColorScheme,
        typography = AppTypography,
        shapes = PitWallShapes,
        content = content
    )
}
