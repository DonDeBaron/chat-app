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
import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = CyberGreen,
    secondary = CyberCyan,
    tertiary = CyberAmber,
    background = CyberBlack,
    surface = CyberSlate,
    surfaceVariant = CyberCard,
    onPrimary = CyberGreenDim,
    onSecondary = CyberGreenDim,
    onTertiary = CyberGreenDim,
    onBackground = OnCyberText,
    onSurface = OnCyberText,
    onSurfaceVariant = OnCyberSubText
  )

private val LightColorScheme = DarkColorScheme // Keep it consistently dark/tactical for the stealth aesthetic

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark theme for stealth tactical aesthetic
  dynamicColor: Boolean = false, // Disable dynamic colors to enforce the military-grade visual brand
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
