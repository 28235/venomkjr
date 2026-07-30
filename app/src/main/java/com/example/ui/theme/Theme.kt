package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = M3PrimaryDark,
    primaryContainer = M3PrimaryContainerDark,
    secondary = M3SecondaryDark,
    background = M3BackgroundDark,
    surface = M3SurfaceDark,
    surfaceVariant = M3SurfaceVariantDark
  )

private val LightColorScheme =
  lightColorScheme(
    primary = M3Primary,
    primaryContainer = M3PrimaryContainer,
    onPrimary = M3OnPrimary,
    onPrimaryContainer = M3OnPrimaryContainer,
    secondary = M3Secondary,
    secondaryContainer = M3SecondaryContainer,
    onSecondaryContainer = M3OnSecondaryContainer,
    tertiary = M3Tertiary,
    tertiaryContainer = M3TertiaryContainer,
    background = M3Background,
    onBackground = M3OnBackground,
    surface = M3Surface,
    surfaceVariant = M3SurfaceVariant,
    onSurfaceVariant = M3OnSurfaceVariant,
    outline = M3Outline
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
