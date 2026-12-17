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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SixDraftsInput
import com.example.model.MeanDraftMode
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DensityHullIllustrationCard(
  oldDrafts: SixDraftsInput,
  newDrafts: SixDraftsInput,
  fromDensity: Double,
  toDensity: Double,
  deltaCm: Double,
  meanMode: MeanDraftMode,
  vesselLbp: Double,
  vesselBreadth: Double,
  showSixMarksPlan: Boolean,
  modifier: Modifier = Modifier,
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

  val trimMeters = newDrafts.observedTrim
  val trimDeg = newDrafts.trimAngleDeg(vesselLbp)
  val hogSagCm = newDrafts.hullDeflectionCm
  val listMeters = newDrafts.listMeters
  val listDeg = newDrafts.listAngleDeg(vesselBreadth)
  val newMeanDraft = newDrafts.meanDraft(meanMode)

  val trimDirectionLabel = when {
    trimMeters > 0.01 -> str(lang, "Chúi lái", "By Stern")
    trimMeters < -0.01 -> str(lang, "Chúi mũi", "By Bow")
    else -> str(lang, "Cân bằng", "Even Keel")
  }
  val hogSagLabel = when {
    newDrafts.isSagging -> str(lang, "Võng (Sag)", "Sagging")
    newDrafts.isHogging -> str(lang, "Vồng (Hog)", "Hogging")
    else -> str(lang, "Thẳng", "Straight")
  }
  val heelDirectionLabel = when {
    listMeters > 0.005 -> str(lang, "Nghiêng Phải", "Stbd Heel")
    listMeters < -0.005 -> str(lang, "Nghiêng Trái", "Port Heel")
    else -> str(lang, "Thẳng đứng", "Upright")
  }

  Card(
    modifier = modifier.fillMaxWidth().testTag("density_hull_illustration_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = surfaceColor),
    border = BorderStroke(1.dp, outlineColor),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = tr("Hình ảnh minh họa Mớn nước, Trim, Hog/Sag & Heeling", "Draft, Trim, Hog/Sag & Heeling Illustration"),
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
              text = "Trim: ${signedVal(trimMeters, 2)} m (${signedVal(trimDeg, 2)}° • $trimDirectionLabel)",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (newDrafts.isSagging || newDrafts.isHogging) {
              MaterialTheme.colorScheme.tertiaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceVariant
            }
          ) {
            Text(
              text = "$hogSagLabel: ${signedVal(hogSagCm, 1)} cm",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (newDrafts.isSagging || newDrafts.isHogging) {
                MaterialTheme.colorScheme.onTertiaryContainer
              } else {
                onSurfaceVariant
              },
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (abs(listMeters) >= 0.005) {
              MaterialTheme.colorScheme.secondaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceVariant
            }
          ) {
            Text(
              text = "Heeling: ${signedVal(listDeg, 2)}° ($heelDirectionLabel)",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (abs(listMeters) >= 0.005) {
                MaterialTheme.colorScheme.onSecondaryContainer
              } else {
                onSurfaceVariant
              },
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }

      // 1. SIDE PROFILE VIEW: Hull, Trim, Hog/Sag, Old Waterline (rho1) vs New Waterline (rho2)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = surfaceVariant.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, outlineColor),
        modifier = Modifier.fillMaxWidth()
      ) {
        val profileTitle = str(
          lang,
          "MẶT CẮT DỌC • ĐƯỜNG NƯỚC ρ₁=${"%.3f".format(Locale.US, fromDensity)} → ρ₂=${"%.3f".format(Locale.US, toDensity)}",
          "SIDE PROFILE • WATERLINE ρ₁=${"%.3f".format(Locale.US, fromDensity)} → ρ₂=${"%.3f".format(Locale.US, toDensity)}"
        )
        val aftLabel = str(lang, "Lái", "Aft")
        val midLabel = str(lang, "Giữa", "Mid")
        val fwdLabel = str(lang, "Mũi", "Fwd")
        val shiftText = when {
          deltaCm > 0.05 -> str(lang, "Chìm +${"%.1f".format(Locale.US, deltaCm)} cm", "Sink +${"%.1f".format(Locale.US, deltaCm)} cm")
          deltaCm < -0.05 -> str(lang, "Nổi ${"%.1f".format(Locale.US, deltaCm)} cm", "Rise ${"%.1f".format(Locale.US, deltaCm)} cm")
          else -> str(lang, "Giữ nguyên", "Unchanged")
        }

        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
          val w = size.width
          val h = size.height
          val oldWaterY = h * 0.67f
          // Visually amplify density draft shift smoothly up to +/-16 px so users immediately see sink vs rise
          val waterShiftPx = (deltaCm.toFloat() * 0.65f).coerceIn(-16f, 16f)
          // Positive deltaCm means vessel sinks deeper -> waterline sits HIGHER up on hull
          val newWaterY = (oldWaterY - waterShiftPx).coerceIn(h * 0.42f, h * 0.80f)

          drawPill(
            textMeasurer = textMeasurer,
            text = profileTitle,
            topLeft = Offset(4f, 2f),
            bgColor = navyColor.copy(alpha = 0.12f),
            textColor = navyColor,
            fontSizeSp = 9f
          )

          // Shaded water up to new waterline
          drawRect(
            brush = Brush.verticalGradient(
              colors = listOf(tealColor.copy(alpha = 0.24f), tealColor.copy(alpha = 0.05f)),
              startY = newWaterY,
              endY = h
            ),
            topLeft = Offset(0f, newWaterY),
            size = Size(w, h - newWaterY)
          )

          val trimDeltaPx = (trimMeters.toFloat().coerceIn(-3.5f, 3.5f)) * 4.5f
          val sagPx = (newDrafts.hullDeflectionMeters.toFloat().coerceIn(-0.4f, 0.4f)) * 18f

          val aftX = w * 0.11f
          val midX = w * 0.50f
          val fwdX = w * 0.86f

          val keelBaseY = h * 0.80f
          val aftKeelY = keelBaseY + trimDeltaPx
          val fwdKeelY = keelBaseY - trimDeltaPx
          val midKeelY = (aftKeelY + fwdKeelY) / 2f + sagPx

          val deckBaseY = h * 0.35f
          val aftDeckY = deckBaseY + trimDeltaPx * 0.7f
          val fwdDeckY = deckBaseY - trimDeltaPx * 0.7f - 5f
          val midDeckY = (aftDeckY + fwdDeckY) / 2f + sagPx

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

          // Bridge & funnel at aft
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
            topLeft = Offset(aftX + 15f, aftDeckY - 31f),
            size = Size(10f, 9f)
          )

          // Old Waterline (rho1) dashed amber if shift is non-zero
          if (abs(waterShiftPx) > 1.2f) {
            drawLine(
              color = amberColor.copy(alpha = 0.85f),
              start = Offset(6f, oldWaterY),
              end = Offset(w - 6f, oldWaterY),
              strokeWidth = 1.8f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )
          }

          // New Waterline (rho2) prominent dashed teal
          drawLine(
            color = tealColor,
            start = Offset(6f, newWaterY),
            end = Offset(w - 6f, newWaterY),
            strokeWidth = 2.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
          )

          // Waterline shift badge at right side
          drawPillCentered(
            textMeasurer = textMeasurer,
            text = shiftText,
            centerX = w * 0.72f,
            topY = 2f,
            bgColor = if (deltaCm >= 0) amberColor.copy(alpha = 0.18f) else tealColor.copy(alpha = 0.18f),
            borderColor = if (deltaCm >= 0) amberColor else tealColor,
            textColor = onSurface,
            fontSizeSp = 8.8f
          )

          // Station markers (Aft, Mid, Fwd) showing New Drafts
          val stations = listOf(
            Triple(aftX + 12f, aftLabel, newDrafts.aftMean),
            Triple(midX, midLabel, newDrafts.midMean),
            Triple(fwdX - 8f, fwdLabel, newDrafts.fwdMean)
          )
          stations.forEach { (px, label, valM) ->
            drawLine(
              color = amberColor,
              start = Offset(px, newWaterY - 16f),
              end = Offset(px, newWaterY + 11f),
              strokeWidth = 2.2f
            )
            drawCircle(color = amberColor, radius = 4.2f, center = Offset(px, newWaterY))

            drawPillCentered(
              textMeasurer = textMeasurer,
              text = "$label ${"%.2f".format(Locale.US, valM)}m",
              centerX = px,
              topY = (newWaterY + 13f).coerceAtMost(h - 24f),
              bgColor = surfaceColor.copy(alpha = 0.94f),
              borderColor = navyColor.copy(alpha = 0.45f),
              textColor = onSurface,
              fontSizeSp = 10.2f
            )
          }
        }
      }

      // 2. DUAL VISUAL PANEL: Plan View (6 Marks or 3 Means) + Transverse Heeling / List View
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // LEFT: Plan View
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = surfaceVariant.copy(alpha = 0.28f),
          border = BorderStroke(1.dp, outlineColor),
          modifier = Modifier.weight(1.45f)
        ) {
          val planTitle = if (showSixMarksPlan) {
            str(lang, "6 MỚN MỚI (TRÁI / PHẢI)", "6 NEW DRAFTS (PORT / STBD)")
          } else {
            str(lang, "MỚN TB LÁI / GIỮA / MŨI", "AFT / MID / FWD MEAN")
          }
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

            drawPill(
              textMeasurer = textMeasurer,
              text = planTitle,
              topLeft = Offset(2f, 2f),
              bgColor = tealColor.copy(alpha = 0.14f),
              textColor = tealColor,
              fontSizeSp = 8.8f
            )

            drawTextRight(
              textMeasurer = textMeasurer,
              text = portSideLabel,
              rightX = w - 2f,
              topY = 3f,
              textColor = amberColor,
              fontSizeSp = 8.5f,
              bold = true
            )
            drawTextRight(
              textMeasurer = textMeasurer,
              text = stbdSideLabel,
              rightX = w - 2f,
              topY = h - 18f,
              textColor = tealColor,
              fontSizeSp = 8.5f,
              bold = true
            )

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

            drawLine(
              color = navyColor.copy(alpha = 0.35f),
              start = Offset(sternX + 4f, centerY),
              end = Offset(bowX - 6f, centerY),
              strokeWidth = 1.4f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
            )

            val aftPinX = w * 0.18f
            val midPinX = w * 0.50f
            val fwdPinX = w * 0.82f
            val portRailY = centerY - halfBeam * 0.92f
            val stbdRailY = centerY + halfBeam * 0.92f

            if (showSixMarksPlan) {
              val marks = listOf(
                Triple(aftPinX, portRailY, "AP ${"%.2f".format(Locale.US, newDrafts.aftPort)}") to true,
                Triple(midPinX, portRailY - 2f, "MP ${"%.2f".format(Locale.US, newDrafts.midPort)}") to true,
                Triple(fwdPinX, centerY - halfBeam * 0.56f, "FP ${"%.2f".format(Locale.US, newDrafts.fwdPort)}") to true,
                Triple(aftPinX, stbdRailY, "AS ${"%.2f".format(Locale.US, newDrafts.aftStbd)}") to false,
                Triple(midPinX, stbdRailY + 2f, "MS ${"%.2f".format(Locale.US, newDrafts.midStbd)}") to false,
                Triple(fwdPinX, centerY + halfBeam * 0.56f, "FS ${"%.2f".format(Locale.US, newDrafts.fwdStbd)}") to false,
              )
              marks.forEach { (pt, isPort) ->
                val (px, py, txt) = pt
                val accent = if (isPort) amberColor else tealColor
                drawCircle(color = accent, radius = 4f, center = Offset(px, py))
                val labelTopY = if (isPort) (py - 26f).coerceAtLeast(18f) else (py + 7f).coerceAtMost(h - 32f)
                drawLine(
                  color = accent.copy(alpha = 0.7f),
                  start = Offset(px, py),
                  end = Offset(px, if (isPort) labelTopY + 18f else labelTopY),
                  strokeWidth = 1.4f
                )
                drawPillCentered(
                  textMeasurer = textMeasurer,
                  text = txt,
                  centerX = px.coerceIn(34f, w - 34f),
                  topY = labelTopY,
                  bgColor = surfaceColor.copy(alpha = 0.96f),
                  borderColor = accent.copy(alpha = 0.75f),
                  textColor = onSurface,
                  fontSizeSp = 9.6f
                )
              }
            } else {
              // 3 Mean / 1 Mean labels directly along centerline
              val meanPins = listOf(
                Triple(aftPinX, "A ${"%.2f".format(Locale.US, newDrafts.aftMean)}", oldDrafts.aftMean),
                Triple(midPinX, "M ${"%.2f".format(Locale.US, newDrafts.midMean)}", oldDrafts.midMean),
                Triple(fwdPinX, "F ${"%.2f".format(Locale.US, newDrafts.fwdMean)}", oldDrafts.fwdMean),
              )
              meanPins.forEach { (px, txt, _) ->
                drawCircle(color = tealColor, radius = 4.5f, center = Offset(px, centerY))
                drawPillCentered(
                  textMeasurer = textMeasurer,
                  text = txt,
                  centerX = px.coerceIn(34f, w - 34f),
                  topY = (centerY - 30f).coerceAtLeast(20f),
                  bgColor = surfaceColor.copy(alpha = 0.96f),
                  borderColor = tealColor.copy(alpha = 0.75f),
                  textColor = onSurface,
                  fontSizeSp = 10f
                )
              }
            }
          }
        }

        // RIGHT: Transverse Cross-Section showing Heeling / List (°)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = surfaceVariant.copy(alpha = 0.28f),
          border = BorderStroke(1.dp, outlineColor),
          modifier = Modifier.weight(1f)
        ) {
          val heelTitle = str(lang, "HEELING / LIST", "HEELING / LIST")
          val portShort = "P"
          val stbdShort = "S"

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

            drawPill(
              textMeasurer = textMeasurer,
              text = heelTitle,
              topLeft = Offset(2f, 2f),
              bgColor = amberColor.copy(alpha = 0.16f),
              textColor = amberColor,
              fontSizeSp = 8.6f
            )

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

            drawLine(
              color = onSurfaceVariant.copy(alpha = 0.45f),
              start = Offset(cx, h * 0.19f),
              end = Offset(cx, h * 0.90f),
              strokeWidth = 1.6f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
            )

            val visualHeelDeg = (listDeg.toFloat() * 7.5f).coerceIn(-18f, 18f)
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

              drawLine(
                color = amberColor,
                start = Offset(cx, deckY - 24f),
                end = Offset(cx, keelY),
                strokeWidth = 2.6f
              )
            }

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

            drawTextOnly(
              textMeasurer = textMeasurer,
              text = "$portShort ${"%.2f".format(Locale.US, newDrafts.midPort)}",
              topLeft = Offset(2f, waterY + 4f),
              textColor = amberColor,
              fontSizeSp = 9.5f,
              bold = true
            )
            drawTextRight(
              textMeasurer = textMeasurer,
              text = "$stbdShort ${"%.2f".format(Locale.US, newDrafts.midStbd)}",
              rightX = w - 2f,
              topY = waterY + 4f,
              textColor = tealColor,
              fontSizeSp = 9.5f,
              bold = true
            )

            drawPillCentered(
              textMeasurer = textMeasurer,
              text = "${signedVal(listDeg, 2)}° ($heelDirectionLabel)",
              centerX = cx,
              topY = h - 24f,
              bgColor = surfaceColor.copy(alpha = 0.96f),
              borderColor = amberColor.copy(alpha = 0.7f),
              textColor = onSurface,
              fontSizeSp = 9.6f
            )
          }
        }
      }

      // 3. COMPACT 4-COLUMN ATTITUDE STRIP
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        AttitudeMiniStat(label = "Trim", value = "${signedVal(trimMeters, 2)} m")
        AttitudeMiniStat(label = hogSagLabel, value = "${signedVal(hogSagCm, 1)} cm")
        AttitudeMiniStat(label = "Heel", value = "${signedVal(listMeters * 100.0, 1)} cm")
        AttitudeMiniStat(label = "D(M/M)", value = "${"%.3f".format(Locale.US, newMeanDraft)} m")
      }
    }
  }
}

@Composable
private fun AttitudeMiniStat(label: String, value: String) {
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

private fun signedVal(value: Double, decimals: Int): String =
  if (value >= 0) "+${"%.${decimals}f".format(Locale.US, value)}" else "${"%.${decimals}f".format(Locale.US, value)}"

private fun DrawScope.drawTextOnly(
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

private fun DrawScope.drawTextRight(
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

private fun DrawScope.drawPill(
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

private fun DrawScope.drawPillCentered(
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
