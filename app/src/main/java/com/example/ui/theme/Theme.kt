package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CosmicDarkColorScheme = darkColorScheme(
  primary = ElectricViolet,
  onPrimary = Color.White,
  primaryContainer = ElectricVioletContainer,
  onPrimaryContainer = TextPrimary,
  secondary = NeonEmerald,
  onSecondary = Color(0xFF041D11),
  secondaryContainer = NeonEmeraldContainer,
  onSecondaryContainer = NeonEmerald,
  tertiary = SkyBlue,
  onTertiary = Color(0xFF041926),
  tertiaryContainer = SkyBlueContainer,
  onTertiaryContainer = SkyBlue,
  background = MidnightBg,
  onBackground = TextPrimary,
  surface = MidnightSurface,
  onSurface = TextPrimary,
  surfaceVariant = CardSurface,
  onSurfaceVariant = TextSecondary,
  surfaceContainerLowest = MidnightBg,
  surfaceContainerLow = MidnightSurface,
  surfaceContainer = CardSurface,
  surfaceContainerHigh = CardSurfaceElevated,
  surfaceContainerHighest = Color(0xFF232957),
  outline = CardBorder,
  outlineVariant = Color(0xFF1D234A),
  error = CoralError,
  onError = Color.White,
  errorContainer = CoralContainer,
  onErrorContainer = CoralError,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ThreeXUiTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = CosmicDarkColorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
