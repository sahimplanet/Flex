package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val VoraDarkColorScheme = darkColorScheme(
  primary = DarkInk,
  onPrimary = DarkBg,
  primaryContainer = DarkSurfaceVariant,
  onPrimaryContainer = DarkInk,
  secondary = VoraCyan,
  onSecondary = DarkBg,
  secondaryContainer = Color(0xFF0E2B36),
  onSecondaryContainer = VoraCyan,
  tertiary = VoraRose,
  onTertiary = Color.White,
  background = DarkBg,
  onBackground = DarkInk,
  surface = DarkSurface,
  onSurface = DarkInk,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkInkMuted,
  outline = DarkOutline,
  outlineVariant = Color(0xFF20222C),
)

private val VoraLightColorScheme = lightColorScheme(
  primary = LightInk,
  onPrimary = Color.White,
  primaryContainer = LightSurfaceVariant,
  onPrimaryContainer = LightInk,
  secondary = VoraCyanDark,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFE0F6FC),
  onSecondaryContainer = Color(0xFF005B75),
  tertiary = VoraRose,
  onTertiary = Color.White,
  background = LightBg,
  onBackground = LightInk,
  surface = LightSurface,
  onSurface = LightInk,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightInkMuted,
  outline = LightOutline,
  outlineVariant = Color(0xFFECEEF3),
)

val VoraShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun VoraTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val useDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
  }
  val scheme = if (useDark) VoraDarkColorScheme else VoraLightColorScheme
  MaterialTheme(
    colorScheme = scheme,
    typography = VoraTypography,
    shapes = VoraShapes,
    content = content,
  )
}
