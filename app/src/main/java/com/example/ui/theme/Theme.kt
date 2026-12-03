package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemePreset

@Immutable
data class IndustrialExtendedColors(
  val headerGradientStart: Color = NavyPrimary,
  val headerGradientEnd: Color = NavySecondary,
  val cardBorder: Color = BorderGrey,
  val accentRed: Color = AveryRed,
  val accentRedSoft: Color = AveryRedSoft,
  val isDarkControl: Boolean = false,
)

val LocalIndustrialColors = staticCompositionLocalOf { IndustrialExtendedColors() }

private val NavyLightScheme =
  lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyLight,
    onPrimaryContainer = NavyPrimary,
    secondary = NavySecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = TextPrimary,
    tertiary = AveryRed,
    onTertiary = Color.White,
    tertiaryContainer = AveryRedSoft,
    onTertiaryContainer = AveryRed,
    background = SurfaceGrey,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFEDF2F7),
    onSurfaceVariant = TextSecondary,
    outline = BorderGrey,
    error = StatusRedFg,
    errorContainer = StatusRedBg,
  )

private val SlateLightScheme =
  lightColorScheme(
    primary = SlatePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = SlatePrimary,
    secondary = SlateAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = TextPrimary,
    tertiary = AveryRed,
    onTertiary = Color.White,
    tertiaryContainer = AveryRedSoft,
    onTertiaryContainer = AveryRed,
    background = SurfaceGrey,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFEBF0F5),
    onSurfaceVariant = TextSecondary,
    outline = BorderGrey,
    error = StatusRedFg,
    errorContainer = StatusRedBg,
  )

private val CrimsonLightScheme =
  lightColorScheme(
    primary = AveryRed,
    onPrimary = Color.White,
    primaryContainer = AveryRedSoft,
    onPrimaryContainer = Color(0xFF880B1F),
    secondary = NavyPrimary,
    onSecondary = Color.White,
    secondaryContainer = NavyLight,
    onSecondaryContainer = NavyPrimary,
    tertiary = NavySecondary,
    onTertiary = Color.White,
    background = SurfaceGrey,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF3ECEE),
    onSurfaceVariant = TextSecondary,
    outline = BorderGrey,
    error = StatusRedFg,
    errorContainer = StatusRedBg,
  )

private val DarkControlScheme =
  darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF061529),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF93C5FD),
    onSecondary = Color(0xFF08203E),
    tertiary = Color(0xFFF87171),
    onTertiary = Color(0xFF450A0A),
    tertiaryContainer = Color(0xFF7F1D1D),
    onTertiaryContainer = Color(0xFFFEE2E2),
    background = DarkBg,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkCard,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurface,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = DarkBorder,
    error = Color(0xFFFCA5A5),
    errorContainer = Color(0xFF7F1D1D),
  )

val IndustrialShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun PaxarMaintenanceTheme(
  themePreset: ThemePreset = ThemePreset.NAVY_INDUSTRIAL,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when (themePreset) {
      ThemePreset.NAVY_INDUSTRIAL -> NavyLightScheme
      ThemePreset.SLATE_STEEL -> SlateLightScheme
      ThemePreset.CRIMSON_ACCENT -> CrimsonLightScheme
      ThemePreset.DARK_CONTROL -> DarkControlScheme
    }

  val extended =
    when (themePreset) {
      ThemePreset.NAVY_INDUSTRIAL ->
        IndustrialExtendedColors(NavyPrimary, NavySecondary, BorderGrey, AveryRed, AveryRedSoft, false)
      ThemePreset.SLATE_STEEL ->
        IndustrialExtendedColors(SlatePrimary, SlateSecondary, BorderGrey, AveryRed, AveryRedSoft, false)
      ThemePreset.CRIMSON_ACCENT ->
        IndustrialExtendedColors(Color(0xFF8C0B20), AveryRed, BorderGrey, AveryRed, AveryRedSoft, false)
      ThemePreset.DARK_CONTROL ->
        IndustrialExtendedColors(Color(0xFF0F1E33), Color(0xFF1B3457), DarkBorder, Color(0xFFEF4444), Color(0xFF450A0A), true)
    }

  CompositionLocalProvider(LocalIndustrialColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = IndustrialShapes,
      content = content,
    )
  }
}
