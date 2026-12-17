package com.example.ui.directory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class ModuleVisualStyle(
  val gradientStart: Color,
  val gradientEnd: Color,
  val accentTint: Color,
)

fun directoryModuleVisualStyle(module: DirectoryModule): ModuleVisualStyle = when (module) {
  DirectoryModule.DRAFT_SURVEY -> ModuleVisualStyle(
    gradientStart = Color(0xFF0B3B6E),
    gradientEnd = Color(0xFF0284C7),
    accentTint = Color(0xFF0284C7)
  )
  DirectoryModule.BY_HOLD -> ModuleVisualStyle(
    gradientStart = Color(0xFF0F766E),
    gradientEnd = Color(0xFF14B8A6),
    accentTint = Color(0xFF0F766E)
  )
  DirectoryModule.VESSEL_DATA -> ModuleVisualStyle(
    gradientStart = Color(0xFF1E3A8A),
    gradientEnd = Color(0xFF3B82F6),
    accentTint = Color(0xFF2563EB)
  )
  DirectoryModule.DRAFT_CHANGE -> ModuleVisualStyle(
    gradientStart = Color(0xFF0369A1),
    gradientEnd = Color(0xFF38BDF8),
    accentTint = Color(0xFF0369A1)
  )
  DirectoryModule.TRIM -> ModuleVisualStyle(
    gradientStart = Color(0xFF0E7490),
    gradientEnd = Color(0xFF06B6D4),
    accentTint = Color(0xFF0E7490)
  )
  DirectoryModule.LOAD_LINE -> ModuleVisualStyle(
    gradientStart = Color(0xFFB45309),
    gradientEnd = Color(0xFFF59E0B),
    accentTint = Color(0xFFD97706)
  )
  DirectoryModule.UNIT_CONVERTER -> ModuleVisualStyle(
    gradientStart = Color(0xFF334155),
    gradientEnd = Color(0xFF64748B),
    accentTint = Color(0xFF475569)
  )
  DirectoryModule.CHECK_LIST_OTHER_DRAFT -> ModuleVisualStyle(
    gradientStart = Color(0xFF1D4ED8),
    gradientEnd = Color(0xFF60A5FA),
    accentTint = Color(0xFF1D4ED8)
  )
  DirectoryModule.INTERPOLATION -> ModuleVisualStyle(
    gradientStart = Color(0xFF5B21B6),
    gradientEnd = Color(0xFF8B5CF6),
    accentTint = Color(0xFF7C3AED)
  )
  DirectoryModule.IMSBC_CODE -> ModuleVisualStyle(
    gradientStart = Color(0xFFC2410C),
    gradientEnd = Color(0xFFFB923C),
    accentTint = Color(0xFFEA580C)
  )
  DirectoryModule.DEW_POINT -> ModuleVisualStyle(
    gradientStart = Color(0xFF3730A3),
    gradientEnd = Color(0xFF6366F1),
    accentTint = Color(0xFF4F46E5)
  )
  DirectoryModule.AVERAGE_CALC -> ModuleVisualStyle(
    gradientStart = Color(0xFF9F1239),
    gradientEnd = Color(0xFFF43F5E),
    accentTint = Color(0xFFE11D48)
  )
  DirectoryModule.BUNKER_CALCULATE -> ModuleVisualStyle(
    gradientStart = Color(0xFF065F46),
    gradientEnd = Color(0xFF10B981),
    accentTint = Color(0xFF059669)
  )
  DirectoryModule.AIR_DRAFT_CALCULATE -> ModuleVisualStyle(
    gradientStart = Color(0xFF0C4A6E),
    gradientEnd = Color(0xFF06B6D4),
    accentTint = Color(0xFF0284C7)
  )
}

@Composable
fun DirectoryModuleBadgeIcon(
  module: DirectoryModule,
  badgeSize: Dp = 52.dp,
  cornerRadius: Dp = 15.dp,
  modifier: Modifier = Modifier
) {
  val style = directoryModuleVisualStyle(module)
  val shape = RoundedCornerShape(cornerRadius)
  val gradientBrush = Brush.linearGradient(
    colors = listOf(style.gradientStart, style.gradientEnd)
  )

  Surface(
    shape = shape,
    color = Color.Transparent,
    shadowElevation = if (badgeSize >= 44.dp) 4.dp else 1.dp,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
    modifier = modifier.size(badgeSize)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(shape)
        .background(gradientBrush),
      contentAlignment = Alignment.Center
    ) {
      // Subtle top-left gloss highlight for instrument-badge depth
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          color = Color.White.copy(alpha = 0.14f),
          radius = size.minDimension * 0.65f,
          center = Offset(size.width * 0.18f, size.height * 0.14f)
        )
      }
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .padding(badgeSize * 0.21f)
      ) {
        drawDirectoryModuleGlyph(module)
      }
    }
  }
}

private fun DrawScope.drawDirectoryModuleGlyph(module: DirectoryModule) {
  val w = size.width
  val h = size.height
  val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
  val thinStroke = Stroke(width = w * 0.068f, cap = StrokeCap.Round, join = StrokeJoin.Round)
  val primaryInk = Color.White
  val secondaryInk = Color.White.copy(alpha = 0.36f)
  val accentInk = Color(0xFFE0F2FE)

  when (module) {
    DirectoryModule.DRAFT_SURVEY -> {
      // Ship stem/hull profile + draft marks + waterline wave
      val hull = Path().apply {
        moveTo(w * 0.14f, h * 0.26f)
        lineTo(w * 0.86f, h * 0.26f)
        lineTo(w * 0.72f, h * 0.68f)
        lineTo(w * 0.24f, h * 0.68f)
        close()
      }
      drawPath(hull, color = secondaryInk)
      drawPath(hull, color = primaryInk, style = stroke)

      // Vertical draft graduation ticks on bow
      val tickX = w * 0.36f
      drawLine(primaryInk, Offset(tickX, h * 0.34f), Offset(tickX, h * 0.62f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
      listOf(0.38f, 0.48f, 0.58f).forEach { ty ->
        drawLine(primaryInk, Offset(tickX - w * 0.07f, h * ty), Offset(tickX + w * 0.07f, h * ty), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
      }
      // Plumb triangle indicator on right
      val delta = Path().apply {
        moveTo(w * 0.60f, h * 0.37f)
        lineTo(w * 0.69f, h * 0.56f)
        lineTo(w * 0.51f, h * 0.56f)
        close()
      }
      drawPath(delta, color = primaryInk)

      // Waterline wave
      val wave = Path().apply {
        moveTo(w * 0.06f, h * 0.82f)
        quadraticTo(w * 0.24f, h * 0.74f, w * 0.42f, h * 0.82f)
        quadraticTo(w * 0.60f, h * 0.90f, w * 0.78f, h * 0.82f)
        quadraticTo(w * 0.88f, h * 0.78f, w * 0.94f, h * 0.82f)
      }
      drawPath(wave, color = accentInk, style = stroke)
    }

    DirectoryModule.BY_HOLD -> {
      // Cargo holds cross-section: outer coaming + 4 cargo hold bays with cargo heaps
      drawRoundRect(
        color = secondaryInk,
        topLeft = Offset(w * 0.08f, h * 0.20f),
        size = Size(w * 0.84f, h * 0.62f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
      )
      drawRoundRect(
        color = primaryInk,
        topLeft = Offset(w * 0.08f, h * 0.20f),
        size = Size(w * 0.84f, h * 0.62f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        style = stroke
      )
      // Vertical hold bulkheads
      drawLine(primaryInk, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.82f), strokeWidth = w * 0.075f)
      drawLine(primaryInk, Offset(w * 0.08f, h * 0.51f), Offset(w * 0.92f, h * 0.51f), strokeWidth = w * 0.075f)
      // Bulk cargo mounds inside the 4 bays
      val centers = listOf(0.29f to 0.47f, 0.71f to 0.47f, 0.29f to 0.78f, 0.71f to 0.78f)
      centers.forEach { (cx, by) ->
        val pile = Path().apply {
          moveTo(w * (cx - 0.12f), h * by)
          lineTo(w * cx, h * (by - 0.16f))
          lineTo(w * (cx + 0.12f), h * by)
          close()
        }
        drawPath(pile, color = primaryInk)
      }
    }

    DirectoryModule.VESSEL_DATA -> {
      // Sleek vessel silhouette with bridge superstructure & funnel
      val cabin = Path().apply {
        moveTo(w * 0.18f, h * 0.50f)
        lineTo(w * 0.18f, h * 0.26f)
        lineTo(w * 0.36f, h * 0.26f)
        lineTo(w * 0.36f, h * 0.38f)
        lineTo(w * 0.46f, h * 0.38f)
        lineTo(w * 0.46f, h * 0.50f)
        close()
      }
      drawPath(cabin, color = primaryInk)
      // Funnel
      drawRoundRect(
        color = accentInk,
        topLeft = Offset(w * 0.22f, h * 0.14f),
        size = Size(w * 0.09f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
      )
      // Hull
      val hull = Path().apply {
        moveTo(w * 0.08f, h * 0.50f)
        lineTo(w * 0.92f, h * 0.50f)
        lineTo(w * 0.78f, h * 0.76f)
        lineTo(w * 0.16f, h * 0.76f)
        close()
      }
      drawPath(hull, color = secondaryInk)
      drawPath(hull, color = primaryInk, style = stroke)
      // Waterline
      drawLine(accentInk, Offset(w * 0.06f, h * 0.87f), Offset(w * 0.94f, h * 0.87f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
    }

    DirectoryModule.DRAFT_CHANGE -> {
      // Two density waterlines + hull stem + vertical shift indicator
      drawLine(secondaryInk, Offset(w * 0.08f, h * 0.34f), Offset(w * 0.92f, h * 0.34f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
      drawLine(primaryInk, Offset(w * 0.08f, h * 0.66f), Offset(w * 0.92f, h * 0.66f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
      // Stem bar
      val stem = Path().apply {
        moveTo(w * 0.24f, h * 0.16f)
        lineTo(w * 0.48f, h * 0.16f)
        lineTo(w * 0.42f, h * 0.82f)
        lineTo(w * 0.24f, h * 0.82f)
        close()
      }
      drawPath(stem, color = secondaryInk)
      drawPath(stem, color = primaryInk, style = thinStroke)
      // Up-down arrow on right showing draft shift
      drawLine(primaryInk, Offset(w * 0.72f, h * 0.22f), Offset(w * 0.72f, h * 0.78f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
      // Bottom arrowhead
      val arrowDown = Path().apply {
        moveTo(w * 0.61f, h * 0.68f)
        lineTo(w * 0.72f, h * 0.82f)
        lineTo(w * 0.83f, h * 0.68f)
      }
      drawPath(arrowDown, color = primaryInk, style = stroke)
      val arrowUp = Path().apply {
        moveTo(w * 0.61f, h * 0.32f)
        lineTo(w * 0.72f, h * 0.18f)
        lineTo(w * 0.83f, h * 0.32f)
      }
      drawPath(arrowUp, color = primaryInk, style = stroke)
    }

    DirectoryModule.TRIM -> {
      // Vessel profile balanced on LCF fulcrum triangle
      val hull = Path().apply {
        moveTo(w * 0.08f, h * 0.38f)
        lineTo(w * 0.92f, h * 0.48f)
        lineTo(w * 0.82f, h * 0.64f)
        lineTo(w * 0.16f, h * 0.56f)
        close()
      }
      drawPath(hull, color = secondaryInk)
      drawPath(hull, color = primaryInk, style = stroke)
      // Fulcrum triangle at LCF
      val fulcrum = Path().apply {
        moveTo(w * 0.50f, h * 0.64f)
        lineTo(w * 0.62f, h * 0.84f)
        lineTo(w * 0.38f, h * 0.84f)
        close()
      }
      drawPath(fulcrum, color = primaryInk)
      // Fore/Aft trim direction cues
      drawLine(accentInk, Offset(w * 0.18f, h * 0.20f), Offset(w * 0.18f, h * 0.32f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
      drawLine(accentInk, Offset(w * 0.82f, h * 0.26f), Offset(w * 0.82f, h * 0.38f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
    }

    DirectoryModule.LOAD_LINE -> {
      // Authentic Plimsoll Load Line Mark + TF/F/T/S/W ladder
      val cx = w * 0.34f
      val cy = h * 0.52f
      val r = w * 0.24f
      drawCircle(color = secondaryInk, radius = r, center = Offset(cx, cy))
      drawCircle(color = primaryInk, radius = r, center = Offset(cx, cy), style = stroke)
      // Horizontal Plimsoll line through circle
      drawLine(primaryInk, Offset(w * 0.04f, cy), Offset(w * 0.62f, cy), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
      // Deck line above
      drawLine(accentInk, Offset(w * 0.18f, h * 0.16f), Offset(w * 0.50f, h * 0.16f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
      // Vertical ladder spine on right
      val ladderX = w * 0.72f
      drawLine(primaryInk, Offset(ladderX, h * 0.22f), Offset(ladderX, h * 0.84f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
      // Zone ticks off spine (TF, F, T, S, W)
      listOf(0.24f, 0.40f, 0.54f, 0.68f, 0.82f).forEachIndexed { i, ty ->
        val dir = if (i % 2 == 0) 1f else -1f
        drawLine(
          primaryInk,
          Offset(ladderX, h * ty),
          Offset(ladderX + dir * w * 0.18f, h * ty),
          strokeWidth = w * 0.07f,
          cap = StrokeCap.Round
        )
      }
    }

    DirectoryModule.UNIT_CONVERTER -> {
      // Precision scale bar + opposed conversion arrows
      drawRoundRect(
        color = secondaryInk,
        topLeft = Offset(w * 0.10f, h * 0.14f),
        size = Size(w * 0.80f, h * 0.20f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
      )
      listOf(0.22f, 0.36f, 0.50f, 0.64f, 0.78f).forEachIndexed { idx, x ->
        val tickH = if (idx % 2 == 0) 0.14f else 0.09f
        drawLine(primaryInk, Offset(w * x, h * 0.14f), Offset(w * x, h * (0.14f + tickH)), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
      }
      // Top arrow right
      drawLine(primaryInk, Offset(w * 0.16f, h * 0.52f), Offset(w * 0.84f, h * 0.52f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
      val rightHead = Path().apply {
        moveTo(w * 0.70f, h * 0.40f)
        lineTo(w * 0.86f, h * 0.52f)
        lineTo(w * 0.70f, h * 0.64f)
      }
      drawPath(rightHead, color = primaryInk, style = stroke)
      // Bottom arrow left
      drawLine(accentInk, Offset(w * 0.84f, h * 0.78f), Offset(w * 0.16f, h * 0.78f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
      val leftHead = Path().apply {
        moveTo(w * 0.30f, h * 0.66f)
        lineTo(w * 0.14f, h * 0.78f)
        lineTo(w * 0.30f, h * 0.90f)
      }
      drawPath(leftHead, color = accentInk, style = stroke)
    }

    DirectoryModule.CHECK_LIST_OTHER_DRAFT -> {
      // Clipboard + checkmarks
      drawRoundRect(
        color = secondaryInk,
        topLeft = Offset(w * 0.16f, h * 0.16f),
        size = Size(w * 0.68f, h * 0.74f),
        cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
      )
      drawRoundRect(
        color = primaryInk,
        topLeft = Offset(w * 0.16f, h * 0.16f),
        size = Size(w * 0.68f, h * 0.74f),
        cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
        style = stroke
      )
      // Top clip
      drawRoundRect(
        color = primaryInk,
        topLeft = Offset(w * 0.36f, h * 0.08f),
        size = Size(w * 0.28f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
      )
      // Check 1
      val c1 = Path().apply {
        moveTo(w * 0.28f, h * 0.43f)
        lineTo(w * 0.36f, h * 0.51f)
        lineTo(w * 0.48f, h * 0.37f)
      }
      drawPath(c1, color = primaryInk, style = thinStroke)
      drawLine(accentInk, Offset(w * 0.56f, h * 0.44f), Offset(w * 0.74f, h * 0.44f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
      // Check 2
      val c2 = Path().apply {
        moveTo(w * 0.28f, h * 0.67f)
        lineTo(w * 0.36f, h * 0.75f)
        lineTo(w * 0.48f, h * 0.61f)
      }
      drawPath(c2, color = primaryInk, style = thinStroke)
      drawLine(accentInk, Offset(w * 0.56f, h * 0.68f), Offset(w * 0.74f, h * 0.68f), strokeWidth = w * 0.075f, cap = StrokeCap.Round)
    }

    DirectoryModule.INTERPOLATION -> {
      // Axes + smooth curve + plotted nodes + crosshair
      drawLine(secondaryInk, Offset(w * 0.14f, h * 0.12f), Offset(w * 0.14f, h * 0.86f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
      drawLine(secondaryInk, Offset(w * 0.14f, h * 0.86f), Offset(w * 0.90f, h * 0.86f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
      // Interpolation guide crosshairs to center point
      drawLine(secondaryInk, Offset(w * 0.52f, h * 0.50f), Offset(w * 0.52f, h * 0.86f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
      drawLine(secondaryInk, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.52f, h * 0.50f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
      // Curve
      val curve = Path().apply {
        moveTo(w * 0.22f, h * 0.74f)
        cubicTo(w * 0.38f, h * 0.66f, w * 0.56f, h * 0.34f, w * 0.84f, h * 0.22f)
      }
      drawPath(curve, color = primaryInk, style = stroke)
      // Plotted dots
      drawCircle(color = primaryInk, radius = w * 0.08f, center = Offset(w * 0.22f, h * 0.74f))
      drawCircle(color = accentInk, radius = w * 0.105f, center = Offset(w * 0.52f, h * 0.50f))
      drawCircle(color = primaryInk, radius = w * 0.08f, center = Offset(w * 0.84f, h * 0.22f))
    }

    DirectoryModule.IMSBC_CODE -> {
      // Maritime code book + safety hazard diamond
      drawRoundRect(
        color = secondaryInk,
        topLeft = Offset(w * 0.14f, h * 0.14f),
        size = Size(w * 0.72f, h * 0.74f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
      )
      drawRoundRect(
        color = primaryInk,
        topLeft = Offset(w * 0.14f, h * 0.14f),
        size = Size(w * 0.72f, h * 0.74f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        style = stroke
      )
      // Book spine
      drawLine(primaryInk, Offset(w * 0.28f, h * 0.14f), Offset(w * 0.28f, h * 0.88f), strokeWidth = w * 0.07f)
      // Cargo safety diamond
      val diamond = Path().apply {
        moveTo(w * 0.57f, h * 0.30f)
        lineTo(w * 0.76f, h * 0.51f)
        lineTo(w * 0.57f, h * 0.72f)
        lineTo(w * 0.38f, h * 0.51f)
        close()
      }
      drawPath(diamond, color = primaryInk)
    }

    DirectoryModule.DEW_POINT -> {
      // Hygrometer water droplet + airflow ventilation waves
      val drop = Path().apply {
        moveTo(w * 0.38f, h * 0.14f)
        cubicTo(w * 0.62f, h * 0.44f, w * 0.64f, h * 0.78f, w * 0.38f, h * 0.82f)
        cubicTo(w * 0.12f, h * 0.78f, w * 0.14f, h * 0.44f, w * 0.38f, h * 0.14f)
        close()
      }
      drawPath(drop, color = secondaryInk)
      drawPath(drop, color = primaryInk, style = stroke)
      // Ventilation airflow curved lines on right
      val wind1 = Path().apply {
        moveTo(w * 0.60f, h * 0.34f)
        quadraticTo(w * 0.80f, h * 0.26f, w * 0.90f, h * 0.36f)
      }
      val wind2 = Path().apply {
        moveTo(w * 0.64f, h * 0.56f)
        quadraticTo(w * 0.82f, h * 0.48f, w * 0.92f, h * 0.58f)
      }
      val wind3 = Path().apply {
        moveTo(w * 0.58f, h * 0.76f)
        quadraticTo(w * 0.76f, h * 0.70f, w * 0.86f, h * 0.78f)
      }
      drawPath(wind1, color = accentInk, style = thinStroke)
      drawPath(wind2, color = primaryInk, style = thinStroke)
      drawPath(wind3, color = accentInk, style = thinStroke)
    }

    DirectoryModule.AVERAGE_CALC -> {
      // 6-reading matrix grid + highlighted mean bar
      drawRoundRect(
        color = secondaryInk,
        topLeft = Offset(w * 0.10f, h * 0.14f),
        size = Size(w * 0.80f, h * 0.72f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
      )
      drawRoundRect(
        color = primaryInk,
        topLeft = Offset(w * 0.10f, h * 0.14f),
        size = Size(w * 0.80f, h * 0.72f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        style = stroke
      )
      // Highlighted bottom average row
      drawRoundRect(
        color = primaryInk,
        topLeft = Offset(w * 0.12f, h * 0.66f),
        size = Size(w * 0.76f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
      )
      // Grid dividers
      drawLine(primaryInk, Offset(w * 0.10f, h * 0.40f), Offset(w * 0.90f, h * 0.40f), strokeWidth = w * 0.065f)
      drawLine(primaryInk, Offset(w * 0.46f, h * 0.14f), Offset(w * 0.46f, h * 0.66f), strokeWidth = w * 0.065f)
      drawLine(primaryInk, Offset(w * 0.68f, h * 0.14f), Offset(w * 0.68f, h * 0.66f), strokeWidth = w * 0.065f)
    }

    DirectoryModule.BUNKER_CALCULATE -> {
      // Bunker tank gauge + marine fuel drop
      drawRoundRect(
        color = secondaryInk,
        topLeft = Offset(w * 0.12f, h * 0.18f),
        size = Size(w * 0.56f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
      )
      drawRoundRect(
        color = primaryInk,
        topLeft = Offset(w * 0.12f, h * 0.18f),
        size = Size(w * 0.56f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
        style = stroke
      )
      // Tank fill wave inside bottom half
      drawRoundRect(
        color = primaryInk,
        topLeft = Offset(w * 0.18f, h * 0.54f),
        size = Size(w * 0.44f, h * 0.26f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
      )
      // Fuel droplet on top-right
      val oilDrop = Path().apply {
        moveTo(w * 0.80f, h * 0.22f)
        cubicTo(w * 0.96f, h * 0.44f, w * 0.96f, h * 0.68f, w * 0.80f, h * 0.70f)
        cubicTo(w * 0.64f, h * 0.68f, w * 0.64f, h * 0.44f, w * 0.80f, h * 0.22f)
        close()
      }
      drawPath(oilDrop, color = accentInk)
      // Gauge ticks on tank
      drawLine(accentInk, Offset(w * 0.22f, h * 0.34f), Offset(w * 0.42f, h * 0.34f), strokeWidth = w * 0.065f, cap = StrokeCap.Round)
      drawLine(accentInk, Offset(w * 0.22f, h * 0.44f), Offset(w * 0.36f, h * 0.44f), strokeWidth = w * 0.065f, cap = StrokeCap.Round)
    }

    DirectoryModule.AIR_DRAFT_CALCULATE -> {
      // Overhead clearance bridge beam + waterline + hatch cover + vertical Air Draft double-arrow
      // Overhead clearance span
      drawLine(accentInk, Offset(w * 0.08f, h * 0.14f), Offset(w * 0.92f, h * 0.14f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
      // Vertical clearance arrow from hatch top to overhead span
      drawLine(primaryInk, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.58f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
      val upArrow = Path().apply {
        moveTo(w * 0.37f, h * 0.33f)
        lineTo(w * 0.50f, h * 0.20f)
        lineTo(w * 0.63f, h * 0.33f)
      }
      drawPath(upArrow, color = primaryInk, style = stroke)
      // Hatch coaming box on deck
      drawRoundRect(
        color = secondaryInk,
        topLeft = Offset(w * 0.24f, h * 0.60f),
        size = Size(w * 0.52f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
      )
      drawRoundRect(
        color = primaryInk,
        topLeft = Offset(w * 0.24f, h * 0.60f),
        size = Size(w * 0.52f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        style = thinStroke
      )
      // Hull / waterline below
      drawLine(accentInk, Offset(w * 0.08f, h * 0.85f), Offset(w * 0.92f, h * 0.85f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
    }
  }
}
