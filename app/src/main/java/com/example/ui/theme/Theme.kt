package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = RapidoYellow,
    onPrimary = Color.Black,
    secondary = RapidoYellowLight,
    onSecondary = Color.Black,
    background = RapidoDarkBg,
    onBackground = RapidoWhite,
    surface = RapidoCardBg,
    onSurface = RapidoWhite,
    outline = RapidoBorder,
    error = RapidoRed,
    onError = RapidoWhite
  )

private val LightColorScheme =
  lightColorScheme(
    primary = RapidoYellow,
    onPrimary = Color.Black,
    secondary = RapidoDarkBg,
    onSecondary = RapidoWhite,
    background = RapidoLightGrey,
    onBackground = RapidoDarkBg,
    surface = Color.White,
    onSurface = RapidoDarkBg,
    outline = Color.LightGray,
    error = RapidoRed,
    onError = RapidoWhite
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Disable dynamic colors to enforce the high-contrast Rapido brand
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  
  // Custom Status Bar and Navigation Bar colors are handled by edge-to-edge
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
