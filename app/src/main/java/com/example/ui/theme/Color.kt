package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Maritime Precision Palette
val DeepNavy = Color(0xFF061A35)
val AdmiraltyBlue = Color(0xFF134074)
val SteelTeal = Color(0xFF1D6A96)
val PaleSeaBlue = Color(0xFFD6E6F2)
val SeaMistSurface = Color(0xFFF3F6FA)
val CardWhite = Color(0xFFFFFFFF)
val SoftSlateBorder = Color(0xFFB6C6D9)

val SignalAmber = Color(0xFFD97706)
val AmberContainer = Color(0xFFFEF3C7)
val OnAmberContainer = Color(0xFF78350F)

val SeafoamEmerald = Color(0xFF0F766E)
val EmeraldContainer = Color(0xFFCCFBF1)
val OnEmeraldContainer = Color(0xFF115E59)

val AlertCoral = Color(0xFFDC2626)
val AlertContainer = Color(0xFFFEE2E2)
val OnAlertContainer = Color(0xFF7F1D1D)

// Dark Mode Bridge Palette
val DarkBridgeBg = Color(0xFF081423)
val DarkBridgeSurface = Color(0xFF0F223A)
val DarkBridgeSurfaceElevated = Color(0xFF163050)
val DarkBridgePrimary = Color(0xFF7DD3FC)
val DarkBridgeSecondary = Color(0xFF38BDF8)
val DarkBridgeText = Color(0xFFF8FAFC)
val DarkBridgeMuted = Color(0xFFCBD5E1)

data class FileAccentColors(
  val text: Color,
  val container: Color,
  val border: Color,
)

private data class FileAccentThemePair(
  val light: FileAccentColors,
  val dark: FileAccentColors,
)

private val VesselFileColorPairs = listOf(
  // 1. Ocean Cobalt
  FileAccentThemePair(
    light = FileAccentColors(text = Color(0xFF0D47A1), container = Color(0xFFE3F2FD), border = Color(0xFF64B5F6)),
    dark = FileAccentColors(text = Color(0xFF93C5FD), container = Color(0xFF1E3A5F), border = Color(0xFF3B82F6))
  ),
  // 2. Seafoam Teal
  FileAccentThemePair(
    light = FileAccentColors(text = Color(0xFF0F766E), container = Color(0xFFCCFBF1), border = Color(0xFF5EEAD4)),
    dark = FileAccentColors(text = Color(0xFF5EEAD4), container = Color(0xFF134E4A), border = Color(0xFF14B8A6))
  ),
  // 3. Royal Indigo
  FileAccentThemePair(
    light = FileAccentColors(text = Color(0xFF4338CA), container = Color(0xFFE0E7FF), border = Color(0xFF818CF8)),
    dark = FileAccentColors(text = Color(0xFFA5B4FC), container = Color(0xFF312E81), border = Color(0xFF6366F1))
  ),
  // 4. Maritime Amber / Bronze
  FileAccentThemePair(
    light = FileAccentColors(text = Color(0xFFB45309), container = Color(0xFFFEF3C7), border = Color(0xFFF59E0B)),
    dark = FileAccentColors(text = Color(0xFFFCD34D), container = Color(0xFF78350F), border = Color(0xFFF59E0B))
  ),
  // 5. Harbour Rose / Crimson
  FileAccentThemePair(
    light = FileAccentColors(text = Color(0xFFBE123C), container = Color(0xFFFFE4E6), border = Color(0xFFFB7185)),
    dark = FileAccentColors(text = Color(0xFFFDA4AF), container = Color(0xFF881337), border = Color(0xFFF43F5E))
  ),
  // 6. Emerald Green
  FileAccentThemePair(
    light = FileAccentColors(text = Color(0xFF047857), container = Color(0xFFD1FAE5), border = Color(0xFF34D399)),
    dark = FileAccentColors(text = Color(0xFF6EE7B7), container = Color(0xFF064E3B), border = Color(0xFF10B981))
  ),
)

fun vesselFileAccent(
  vesselId: String,
  vesselName: String = "",
  isDark: Boolean = false
): FileAccentColors {
  val key = vesselId.trim().ifBlank { vesselName.trim().uppercase() }.ifBlank { "default" }
  val index = (key.hashCode() and 0x7FFFFFFF) % VesselFileColorPairs.size
  val pair = VesselFileColorPairs[index]
  return if (isDark) pair.dark else pair.light
}
