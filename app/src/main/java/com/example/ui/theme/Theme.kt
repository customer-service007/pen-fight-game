package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PenFightColorScheme =
  darkColorScheme(
    primary = BrassGold,
    onPrimary = DeskBevelBottom,
    primaryContainer = DeskWoodMid,
    onPrimaryContainer = ChalkCream,
    secondary = PenBlueLight,
    onSecondary = FloorSlateDeep,
    secondaryContainer = FloorSlateLight,
    onSecondaryContainer = ChalkCream,
    tertiary = PowerGreen,
    onTertiary = FloorSlateDeep,
    background = FloorSlateDeep,
    onBackground = ChalkCream,
    surface = SurfaceGlass,
    onSurface = ChalkCream,
    surfaceVariant = FloorSlateMid,
    onSurfaceVariant = ChalkMuted,
    error = PowerRed,
    onError = ChalkCream,
    outline = SurfaceCardBorder,
    outlineVariant = SurfaceSubtleBorder,
  )

private val PenFightShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun PenFightTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = PenFightColorScheme,
    typography = Typography,
    shapes = PenFightShapes,
    content = content,
  )
}
