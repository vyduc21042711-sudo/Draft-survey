package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val MaritimeLightColorScheme = lightColorScheme(
  primary = DeepNavy,
  onPrimary = Color.White,
  primaryContainer = PaleSeaBlue,
  onPrimaryContainer = DeepNavy,
  secondary = SteelTeal,
  onSecondary = Color.White,
  secondaryContainer = EmeraldContainer,
  onSecondaryContainer = OnEmeraldContainer,
  tertiary = SignalAmber,
  onTertiary = Color.White,
  tertiaryContainer = AmberContainer,
  onTertiaryContainer = OnAmberContainer,
  background = SeaMistSurface,
  onBackground = DeepNavy,
  surface = CardWhite,
  onSurface = DeepNavy,
  surfaceVariant = Color(0xFFE8EEF5),
  onSurfaceVariant = Color(0xFF293B52),
  outline = SoftSlateBorder,
  error = AlertCoral,
  onError = Color.White,
  errorContainer = AlertContainer,
  onErrorContainer = OnAlertContainer,
)

private val MaritimeDarkColorScheme = darkColorScheme(
  primary = DarkBridgePrimary,
  onPrimary = DarkBridgeBg,
  primaryContainer = AdmiraltyBlue,
  onPrimaryContainer = DarkBridgeText,
  secondary = DarkBridgeSecondary,
  onSecondary = DarkBridgeBg,
  secondaryContainer = Color(0xFF134E4A),
  onSecondaryContainer = EmeraldContainer,
  tertiary = Color(0xFFFBBF24),
  onTertiary = Color(0xFF451A03),
  tertiaryContainer = Color(0xFF78350F),
  onTertiaryContainer = AmberContainer,
  background = DarkBridgeBg,
  onBackground = DarkBridgeText,
  surface = DarkBridgeSurface,
  onSurface = DarkBridgeText,
  surfaceVariant = DarkBridgeSurfaceElevated,
  onSurfaceVariant = DarkBridgeMuted,
  outline = Color(0xFF28466B),
  error = Color(0xFFF87171),
  onError = Color(0xFF450A0A),
  errorContainer = Color(0xFF7F1D1D),
  onErrorContainer = AlertContainer,
)

val MaritimeShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun DraftSurveyTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> MaritimeDarkColorScheme
    else -> MaritimeLightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = DraftSurveyTypography,
    shapes = MaritimeShapes,
    content = content
  )
}
