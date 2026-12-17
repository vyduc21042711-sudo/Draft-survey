package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.StageCalculationResult
import com.example.ui.i18n.str
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HullDraftDiagram(
  result: StageCalculationResult,
  stageLabel: String,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  val navyColor = MaterialTheme.colorScheme.primary
  val tealColor = MaterialTheme.colorScheme.secondary
  val amberColor = MaterialTheme.colorScheme.tertiary
  val surfaceColor = MaterialTheme.colorScheme.surface
  val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
  val onSurface = MaterialTheme.colorScheme.onSurface
  val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
  val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  val textMeasurer = rememberTextMeasurer()

  val trimDirectionLabel = when {
    result.trueTrim > 0.01 -> str(lang, "Chúi lái", "By Stern")
    result.trueTrim < -0.01 -> str(lang, "Chúi mũi", "By Bow")
    else -> str(lang, "Cân bằng", "Even Keel")
  }
  val listDirectionLabel = when {
    result.listMeters > 0.005 -> str(lang, "Nghiêng Phải", "Stbd Heel")
    result.listMeters < -0.005 -> str(lang, "Nghiêng Trái", "Port Heel")
    else -> str(lang, "Cân bằng", "Upright")
  }

  Card(
    modifier = modifier.fillMaxWidth().testTag("hull_draft_diagram_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = surfaceColor),
    border = BorderStroke(1.dp, outlineColor),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "${tr("Sơ đồ 6 mớn nước, Trim & List", "6-Draft, Trim & List Diagram")} ($stageLabel)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = onSurface
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer
          ) {
            Text(
              text = "Trim: ${signedDeg(result.trimAngleDeg)} ($trimDirectionLabel • ${signedMeters(result.trueTrim, 2)})",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (abs(result.listMeters) >= 0.01) {
              MaterialTheme.colorScheme.tertiaryContainer
            } else {
              MaterialTheme.colorScheme.secondaryContainer
            }
          ) {
            Text(
              text = "List: ${signedDeg(result.listAngleDeg)} ($listDirectionLabel • ${signedMeters(result.listMeters, 3)})",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (abs(result.listMeters) >= 0.01) {
                MaterialTheme.colorScheme.onTertiaryContainer
              } else {
                MaterialTheme.colorScheme.onSecondaryContainer
              },
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }

      // 1. SIDE PROFILE VIEW: Trim angle (°), Hull deflection, Aft/Mid/Fwd perpendicular drafts
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = surfaceVariant.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, outlineColor),
        modifier = Modifier.fillMaxWidth()
      ) {
        val profileTitle = str(lang, "MẶT CẮT DỌC • TRIM (${signedDeg(result.trimAngleDeg)})", "SIDE PROFILE • TRIM (${signedDeg(result.trimAngleDeg)})")
        val sternLabel = str(lang, "Lái", "Aft")
        val midLabel = str(lang, "Giữa", "Mid")
        val bowLabel = str(lang, "Mũi", "Fwd")

        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(136.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
          val w = size.width
          val h = size.height
          val waterY = h * 0.69f

          // Title pill
          drawCanvasPill(
            textMeasurer = textMeasurer,
            text = profileTitle,
            topLeft = Offset(4f, 2f),
            bgColor = navyColor.copy(alpha = 0.12f),
            textColor = navyColor,
            fontSizeSp = 9.5f
          )

          // Water body gradient
          drawRect(
            brush = Brush.verticalGradient(
              colors = listOf(tealColor.copy(alpha = 0.20f), tealColor.copy(alpha = 0.04f)),
              startY = waterY,
              endY = h
            ),
            topLeft = Offset(0f, waterY),
            size = Size(w, h - waterY)
          )

          val trimDeltaPx = (result.trueTrim.toFloat().coerceIn(-3.5f, 3.5f)) * 4.5f
          val sagPx = (result.hullDeflection.toFloat().coerceIn(-0.4f, 0.4f)) * 16f

          val aftX = w * 0.12f
          val midX = w * 0.50f
          val fwdX = w * 0.86f

          val keelBaseY = h * 0.80f
          val aftKeelY = keelBaseY + trimDeltaPx
          val fwdKeelY = keelBaseY - trimDeltaPx
          val midKeelY = (aftKeelY + fwdKeelY) / 2f + sagPx

          val deckBaseY = h * 0.36f
          val aftDeckY = deckBaseY + trimDeltaPx * 0.7f
          val fwdDeckY = deckBaseY - trimDeltaPx * 0.7f - 5f
          val midDeckY = (aftDeckY + fwdDeckY) / 2f + sagPx

          // Hull silhouette
          val hullPath = Path().apply {
            moveTo(aftX, aftDeckY)
            quadraticTo(midX, midDeckY, fwdX + 18f, fwdDeckY)
            lineTo(fwdX, fwdKeelY)
            quadraticTo(midX, midKeelY, aftX + 6f, aftKeelY)
            lineTo(aftX - 6f, aftDeckY + 16f)
            close()
          }
          drawPath(path = hullPath, color = navyColor.copy(alpha = 0.14f))
          drawPath(path = hullPath, color = navyColor, style = Stroke(width = 3f, cap = StrokeCap.Round))

          // Accommodation & funnel
          val bridgePath = Path().apply {
            moveTo(aftX + 8f, aftDeckY)
            lineTo(aftX + 8f, aftDeckY - 22f)
            lineTo(aftX + 40f, aftDeckY - 22f)
            lineTo(aftX + 48f, aftDeckY)
            close()
          }
          drawPath(bridgePath, color = navyColor.copy(alpha = 0.85f))
          drawRect(
            color = amberColor,
            topLeft = Offset(aftX + 15f, aftDeckY - 32f),
            size = Size(10f, 10f)
          )

          // Waterline
          drawLine(
            color = tealColor,
            start = Offset(6f, waterY),
            end = Offset(w - 6f, waterY),
            strokeWidth = 2.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
          )

          // Horizontal keel reference line & Trim angle arc at midship keel
          drawLine(
            color = onSurfaceVariant.copy(alpha = 0.35f),
            start = Offset(aftX, keelBaseY),
            end = Offset(fwdX, keelBaseY),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
          )
          if (abs(trimDeltaPx) > 1.5f) {
            val arcRadius = 42f
            val sweep = if (trimDeltaPx > 0) -14f else 14f
            drawArc(
              color = amberColor,
              startAngle = 0f,
              sweepAngle = sweep,
              useCenter = false,
              topLeft = Offset(midX - arcRadius, keelBaseY - arcRadius),
              size = Size(arcRadius * 2f, arcRadius * 2f),
              style = Stroke(width = 2.5f)
            )
          }

          // Station markers & mean corrected draft tags directly on image
          val stations = listOf(
            Triple(aftX + 10f, sternLabel, result.aftCorrected),
            Triple(midX, midLabel, result.midCorrected),
            Triple(fwdX - 8f, bowLabel, result.fwdCorrected)
          )
          stations.forEach { (px, label, corrVal) ->
            drawLine(
              color = amberColor,
              start = Offset(px, waterY - 18f),
              end = Offset(px, waterY + 12f),
              strokeWidth = 2.2f
            )
            drawCircle(color = amberColor, radius = 4.5f, center = Offset(px, waterY))

            drawCanvasPillCentered(
              textMeasurer = textMeasurer,
              text = "$label ${"%.2f".format(corrVal)}m",
              centerX = px,
              topY = waterY + 14f,
              bgColor = surfaceColor.copy(alpha = 0.92f),
              borderColor = navyColor.copy(alpha = 0.4f),
              textColor = onSurface,
              fontSizeSp = 10.5f
            )
          }
        }
      }

      // 2. DUAL VISUAL PANEL: (Left) 6-Draft Top-Down Plan | (Right) Transverse Heel / List (°)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // LEFT: 6-Draft Plan View (FP, FS, MP, MS, AP, AS)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = surfaceVariant.copy(alpha = 0.28f),
          border = BorderStroke(1.dp, outlineColor),
          modifier = Modifier.weight(1.48f)
        ) {
          val planTitle = str(lang, "6 MỚN NƯỚC (TRÁI / PHẢI)", "6 DRAFTS (PORT / STBD)")
          val portSideLabel = str(lang, "TRÁI (P)", "PORT (P)")
          val stbdSideLabel = str(lang, "PHẢI (S)", "STBD (S)")

          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(166.dp)
              .padding(6.dp)
          ) {
            val w = size.width
            val h = size.height

            drawCanvasPill(
              textMeasurer = textMeasurer,
              text = planTitle,
              topLeft = Offset(2f, 2f),
              bgColor = tealColor.copy(alpha = 0.14f),
              textColor = tealColor,
              fontSizeSp = 9f
            )

            // Side indicators (Port = top rail, Stbd = bottom rail when bow points right)
            drawCanvasTextRight(
              textMeasurer = textMeasurer,
              text = portSideLabel,
              rightX = w - 2f,
              topY = 3f,
              textColor = amberColor,
              fontSizeSp = 8.5f,
              bold = true
            )
            drawCanvasTextRight(
              textMeasurer = textMeasurer,
              text = stbdSideLabel,
              rightX = w - 2f,
              topY = h - 18f,
              textColor = tealColor,
              fontSizeSp = 8.5f,
              bold = true
            )

            // Hull Plan Outline (Stern Left -> Bow Right)
            val centerY = h * 0.51f
            val halfBeam = h * 0.21f
            val sternX = w * 0.08f
            val parallelStart = w * 0.22f
            val parallelEnd = w * 0.74f
            val bowX = w * 0.94f

            val planPath = Path().apply {
              moveTo(sternX, centerY - halfBeam * 0.65f)
              quadraticTo(parallelStart * 0.72f, centerY - halfBeam, parallelStart, centerY - halfBeam)
              lineTo(parallelEnd, centerY - halfBeam)
              quadraticTo(w * 0.87f, centerY - halfBeam * 0.85f, bowX, centerY)
              quadraticTo(w * 0.87f, centerY + halfBeam * 0.85f, parallelEnd, centerY + halfBeam)
              lineTo(parallelStart, centerY + halfBeam)
              quadraticTo(parallelStart * 0.72f, centerY + halfBeam, sternX, centerY + halfBeam * 0.65f)
              close()
            }
            drawPath(path = planPath, color = navyColor.copy(alpha = 0.13f))
            drawPath(path = planPath, color = navyColor, style = Stroke(width = 2.6f))

            // Centerline dashed
            drawLine(
              color = navyColor.copy(alpha = 0.35f),
              start = Offset(sternX + 4f, centerY),
              end = Offset(bowX - 6f, centerY),
              strokeWidth = 1.4f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
            )

            // 3 hatch rectangles along deck for vessel context
            val hatchW = (parallelEnd - parallelStart) * 0.22f
            val hatchH = halfBeam * 0.72f
            for (idx in 0..2) {
              val hx = parallelStart + 10f + idx * (hatchW + 8f)
              drawRoundRect(
                color = navyColor.copy(alpha = 0.22f),
                topLeft = Offset(hx, centerY - hatchH * 0.5f),
                size = Size(hatchW, hatchH),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.4f)
              )
            }

            // 6 Draft mark pins + pills
            val aftPinX = w * 0.18f
            val midPinX = w * 0.50f
            val fwdPinX = w * 0.82f

            val portRailY = centerY - halfBeam * 0.92f
            val stbdRailY = centerY + halfBeam * 0.92f

            val sixMarks = listOf(
              MarkPoint(aftPinX, portRailY, "AP", result.stage.aftPort, true),
              MarkPoint(midPinX, portRailY - 2f, "MP", result.stage.midPort, true),
              MarkPoint(fwdPinX, centerY - halfBeam * 0.56f, "FP", result.stage.fwdPort, true),
              MarkPoint(aftPinX, stbdRailY, "AS", result.stage.aftStbd, false),
              MarkPoint(midPinX, stbdRailY + 2f, "MS", result.stage.midStbd, false),
              MarkPoint(fwdPinX, centerY + halfBeam * 0.56f, "FS", result.stage.fwdStbd, false),
            )

            sixMarks.forEach { m ->
              val accent = if (m.isPort) amberColor else tealColor
              drawCircle(color = accent, radius = 4.2f, center = Offset(m.x, m.y))
              val labelTopY = if (m.isPort) {
                (m.y - 27f).coerceAtLeast(18f)
              } else {
                (m.y + 7f).coerceAtMost(h - 32f)
              }
              drawLine(
                color = accent.copy(alpha = 0.7f),
                start = Offset(m.x, m.y),
                end = Offset(m.x, if (m.isPort) labelTopY + 18f else labelTopY),
                strokeWidth = 1.4f
              )
              drawCanvasPillCentered(
                textMeasurer = textMeasurer,
                text = "${m.code} ${"%.2f".format(m.value)}",
                centerX = m.x.coerceIn(34f, w - 34f),
                topY = labelTopY,
                bgColor = surfaceColor.copy(alpha = 0.96f),
                borderColor = accent.copy(alpha = 0.75f),
                textColor = onSurface,
                fontSizeSp = 9.8f
              )
            }
          }
        }

        // RIGHT: Transverse Cross-Section showing Heel / List angle (°)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = surfaceVariant.copy(alpha = 0.28f),
          border = BorderStroke(1.dp, outlineColor),
          modifier = Modifier.weight(1f)
        ) {
          val listTitle = str(lang, "GÓC LIST (°)", "LIST ANGLE")
          val portShort = str(lang, "P", "P")
          val stbdShort = str(lang, "S", "S")

          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(166.dp)
              .padding(6.dp)
          ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.50f
            val waterY = h * 0.62f

            drawCanvasPill(
              textMeasurer = textMeasurer,
              text = listTitle,
              topLeft = Offset(2f, 2f),
              bgColor = amberColor.copy(alpha = 0.16f),
              textColor = amberColor,
              fontSizeSp = 9f
            )

            // Water gradient
            drawRect(
              brush = Brush.verticalGradient(
                colors = listOf(tealColor.copy(alpha = 0.22f), tealColor.copy(alpha = 0.05f)),
                startY = waterY,
                endY = h
              ),
              topLeft = Offset(0f, waterY),
              size = Size(w, h - waterY)
            )
            drawLine(
              color = tealColor,
              start = Offset(4f, waterY),
              end = Offset(w - 4f, waterY),
              strokeWidth = 2.4f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )

            // Plumb vertical line (0 deg reference)
            drawLine(
              color = onSurfaceVariant.copy(alpha = 0.45f),
              start = Offset(cx, h * 0.19f),
              end = Offset(cx, h * 0.90f),
              strokeWidth = 1.6f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
            )

            // Amplify visual heel smoothly so small real-world angles (0.3°–3°) are visually distinct
            val visualHeelDeg = (result.listAngleDeg.toFloat() * 7.5f).coerceIn(-18f, 18f)
            val pivot = Offset(cx, waterY)

            rotate(degrees = visualHeelDeg, pivot = pivot) {
              val halfW = w * 0.30f
              val deckY = waterY - 28f
              val keelY = waterY + 26f

              val sectionPath = Path().apply {
                moveTo(cx - halfW, deckY)
                lineTo(cx + halfW, deckY)
                lineTo(cx + halfW * 0.95f, keelY - 10f)
                quadraticTo(cx + halfW * 0.85f, keelY, cx, keelY)
                quadraticTo(cx - halfW * 0.85f, keelY, cx - halfW * 0.95f, keelY - 10f)
                close()
              }
              drawPath(path = sectionPath, color = navyColor.copy(alpha = 0.16f))
              drawPath(path = sectionPath, color = navyColor, style = Stroke(width = 2.8f, cap = StrokeCap.Round))

              // Hatch coaming on deck
              drawRect(
                color = navyColor.copy(alpha = 0.7f),
                topLeft = Offset(cx - halfW * 0.48f, deckY - 9f),
                size = Size(halfW * 0.96f, 9f),
                style = Stroke(width = 2f)
              )

              // Tilted ship centerline mast
              drawLine(
                color = amberColor,
                start = Offset(cx, deckY - 26f),
                end = Offset(cx, keelY),
                strokeWidth = 2.6f
              )
            }

            // Angle arc at top of mast showing List in degrees
            if (abs(visualHeelDeg) > 1.0f) {
              val arcR = 26f
              drawArc(
                color = amberColor,
                startAngle = -90f,
                sweepAngle = visualHeelDeg,
                useCenter = false,
                topLeft = Offset(cx - arcR, pivot.y - 30f - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 2.6f)
              )
            }

            // Port / Stbd draft labels near sides
            val midPortShown = if (result.stage.midPort > 0.0) result.stage.midPort else result.fwdMean
            val midStbdShown = if (result.stage.midStbd > 0.0) result.stage.midStbd else result.fwdMean
            drawCanvasTextOnly(
              textMeasurer = textMeasurer,
              text = "$portShort ${"%.2f".format(midPortShown)}",
              topLeft = Offset(2f, waterY + 4f),
              textColor = amberColor,
              fontSizeSp = 9.5f,
              bold = true
            )
            drawCanvasTextRight(
              textMeasurer = textMeasurer,
              text = "$stbdShort ${"%.2f".format(midStbdShown)}",
              rightX = w - 2f,
              topY = waterY + 4f,
              textColor = tealColor,
              fontSizeSp = 9.5f,
              bold = true
            )

            // Prominent List Degree badge at bottom center
            drawCanvasPillCentered(
              textMeasurer = textMeasurer,
              text = "${signedDeg(result.listAngleDeg)} ($listDirectionLabel)",
              centerX = cx,
              topY = h - 24f,
              bgColor = surfaceColor.copy(alpha = 0.96f),
              borderColor = amberColor.copy(alpha = 0.7f),
              textColor = onSurface,
              fontSizeSp = 10f
            )
          }
        }
      }

      // 3. COMPACT 4-COLUMN NUMERIC STRIP
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        DraftMiniStat(label = "Trim (°)", value = signedDeg(result.trimAngleDeg))
        DraftMiniStat(label = "List (°)", value = signedDeg(result.listAngleDeg))
        DraftMiniStat(label = "D (M/M)", value = "${"%.3f".format(result.selectedMeanDraft)} m")
        DraftMiniStat(
          label = when {
            result.isSagging -> tr("Võng (Sag)", "Sagging")
            result.isHogging -> tr("Vồng (Hog)", "Hogging")
            else -> tr("Biến dạng", "Deflection")
          },
          value = "${"%.1f".format(abs(result.hullDeflection) * 100.0)} cm"
        )
      }
    }
  }
}

private data class MarkPoint(
  val x: Float,
  val y: Float,
  val code: String,
  val value: Double,
  val isPort: Boolean
)

private fun DrawScope.drawCanvasTextOnly(
  textMeasurer: TextMeasurer,
  text: String,
  topLeft: Offset,
  textColor: Color,
  fontSizeSp: Float,
  bold: Boolean = false
) {
  val layout = textMeasurer.measure(
    text = text,
    style = TextStyle(
      fontSize = fontSizeSp.sp,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
      color = textColor
    )
  )
  drawText(textLayoutResult = layout, topLeft = topLeft)
}

private fun DrawScope.drawCanvasTextRight(
  textMeasurer: TextMeasurer,
  text: String,
  rightX: Float,
  topY: Float,
  textColor: Color,
  fontSizeSp: Float,
  bold: Boolean = false
) {
  val layout = textMeasurer.measure(
    text = text,
    style = TextStyle(
      fontSize = fontSizeSp.sp,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
      color = textColor
    )
  )
  drawText(
    textLayoutResult = layout,
    topLeft = Offset((rightX - layout.size.width).coerceAtLeast(0f), topY)
  )
}

private fun DrawScope.drawCanvasPill(
  textMeasurer: TextMeasurer,
  text: String,
  topLeft: Offset,
  bgColor: Color,
  textColor: Color,
  fontSizeSp: Float
) {
  val layout = textMeasurer.measure(
    text = text,
    style = TextStyle(
      fontSize = fontSizeSp.sp,
      fontWeight = FontWeight.Bold,
      color = textColor
    )
  )
  val padX = 7f
  val padY = 3f
  drawRoundRect(
    color = bgColor,
    topLeft = topLeft,
    size = Size(layout.size.width + padX * 2f, layout.size.height + padY * 2f),
    cornerRadius = CornerRadius(6f, 6f)
  )
  drawText(
    textLayoutResult = layout,
    topLeft = Offset(topLeft.x + padX, topLeft.y + padY)
  )
}

private fun DrawScope.drawCanvasPillCentered(
  textMeasurer: TextMeasurer,
  text: String,
  centerX: Float,
  topY: Float,
  bgColor: Color,
  borderColor: Color,
  textColor: Color,
  fontSizeSp: Float
) {
  val layout = textMeasurer.measure(
    text = text,
    style = TextStyle(
      fontSize = fontSizeSp.sp,
      fontWeight = FontWeight.Bold,
      color = textColor
    )
  )
  val padX = 6f
  val padY = 3f
  val boxW = layout.size.width + padX * 2f
  val boxH = layout.size.height + padY * 2f
  val left = (centerX - boxW / 2f).coerceIn(1f, (size.width - boxW - 1f).coerceAtLeast(1f))
  drawRoundRect(
    color = bgColor,
    topLeft = Offset(left, topY),
    size = Size(boxW, boxH),
    cornerRadius = CornerRadius(6f, 6f)
  )
  drawRoundRect(
    color = borderColor,
    topLeft = Offset(left, topY),
    size = Size(boxW, boxH),
    cornerRadius = CornerRadius(6f, 6f),
    style = Stroke(width = 1.2f)
  )
  drawText(
    textLayoutResult = layout,
    topLeft = Offset(left + padX, topY + padY)
  )
}

private fun signedDeg(deg: Double): String =
  if (deg >= 0) "+${"%.2f".format(deg)}°" else "${"%.2f".format(deg)}°"

private fun signedMeters(meters: Double, decimals: Int = 2): String =
  if (meters >= 0) "+${"%.${decimals}f".format(meters)} m" else "${"%.${decimals}f".format(meters)} m"

@Composable
private fun DraftMiniStat(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
      text = value,
      style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@Composable
fun Modifier.clearOnFocus(
  currentValue: String,
  enabled: Boolean = true,
  onClear: () -> Unit
): Modifier {
  val latestValue by rememberUpdatedState(currentValue)
  val latestOnClear by rememberUpdatedState(onClear)
  var wasFocused by remember { mutableStateOf(false) }
  return this.onFocusChanged { focusState ->
    val isFocused = focusState.isFocused
    if (enabled && isFocused && !wasFocused && latestValue.isNotEmpty()) {
      latestOnClear()
    }
    wasFocused = isFocused
  }
}

@Composable
fun NumericInputField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  suffix: String? = null,
  modifier: Modifier = Modifier,
  testTag: String? = null
) {
  val baseModifier = if (testTag != null) modifier.testTag(testTag) else modifier
  OutlinedTextField(
    value = value,
    onValueChange = { raw ->
      // Allow digits, dot, comma (normalized), and leading minus
      val normalized = raw.replace(',', '.')
      if (normalized.isEmpty() || normalized == "-" || normalized.matches(Regex("^-?\\d*(\\.\\d*)?$"))) {
        onValueChange(normalized)
      }
    },
    label = { Text(label, maxLines = 1) },
    suffix = if (suffix != null) {
      { Text(suffix, style = MaterialTheme.typography.bodySmall) }
    } else null,
    singleLine = true,
    textStyle = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    shape = RoundedCornerShape(12.dp),
    modifier = baseModifier.clearOnFocus(value) { onValueChange("") }
  )
}
