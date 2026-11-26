package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = PixelIndigoLight,
    onPrimary = StudioSlate950,
    primaryContainer = PixelIndigoContainerDark,
    onPrimaryContainer = StudioSlate100,
    secondary = PixelCyanLight,
    onSecondary = StudioSlate950,
    secondaryContainer = PixelCyanContainerDark,
    onSecondaryContainer = StudioSlate100,
    tertiary = PixelMagentaLight,
    onTertiary = StudioSlate950,
    tertiaryContainer = PixelMagentaContainerDark,
    onTertiaryContainer = StudioSlate100,
    background = StudioSlate950,
    onBackground = StudioSlate100,
    surface = StudioSlate900,
    onSurface = StudioSlate100,
    surfaceVariant = StudioSlate800,
    onSurfaceVariant = StudioSlate200,
    outline = StudioSlate700,
    error = PixelErrorDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = PixelIndigo,
    onPrimary = Color.White,
    primaryContainer = PixelIndigoContainerLight,
    onPrimaryContainer = StudioInk,
    secondary = PixelCyan,
    onSecondary = Color.White,
    secondaryContainer = PixelCyanContainerLight,
    onSecondaryContainer = StudioInk,
    tertiary = PixelMagenta,
    onTertiary = Color.White,
    tertiaryContainer = PixelMagentaContainerLight,
    onTertiaryContainer = StudioInk,
    background = StudioWhite,
    onBackground = StudioInk,
    surface = StudioWhite,
    onSurface = StudioInk,
    surfaceVariant = StudioSurfaceTint,
    onSurfaceVariant = StudioInkMuted,
    outline = StudioBorderLight,
    error = PixelErrorLight,
    errorContainer = PixelErrorContainerLight,
    onErrorContainer = StudioInk,
  )

private val PixelAiShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
  )

@Composable
fun PixelAiTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = PixelAiTypography,
    shapes = PixelAiShapes,
    content = content,
  )
}
