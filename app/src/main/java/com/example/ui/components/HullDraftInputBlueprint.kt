package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.StageCalculationResult
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import kotlin.math.abs

private val BlueprintBgTop = Color(0xFF071426)
private val BlueprintBgBottom = Color(0xFF0D223D)
private val BlueprintCardSurface = Color(0xFF0F1F36)
private val BlueprintInputFill = Color(0xFF0B182C)
private val BlueprintCyan = Color(0xFF67C9FF)
private val BlueprintCyanGlow = Color(0xFF38BDF8)
private val BlueprintGold = Color(0xFFD9A63A)
private val BlueprintTextPrimary = Color(0xFFF8FAFC)
private val BlueprintTextMuted = Color(0xFFA3B8CC)
private val BlueprintPillActive = Color(0xFF7CC4FA)
private val BlueprintSagTeal = Color(0xFF2DD4BF)
private val BlueprintHogAmber = Color(0xFFFBBF24)

@Composable
fun HullDraftInputBlueprint(
  densityText: String,
  onDensityChange: (String) -> Unit,
  fwdPortText: String,
  onFwdPortChange: (String) -> Unit,
  fwdStbdText: String,
  onFwdStbdChange: (String) -> Unit,
  midPortText: String,
  onMidPortChange: (String) -> Unit,
  midStbdText: String,
  onMidStbdChange: (String) -> Unit,
  aftPortText: String,
  onAftPortChange: (String) -> Unit,
  aftStbdText: String,
  onAftStbdChange: (String) -> Unit,
  stageResult: StageCalculationResult,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Gold-bordered Dock Water Density Card (matching screenshot header)
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = BlueprintCardSurface,
      border = BorderStroke(1.5.dp, BlueprintGold),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Waves,
            contentDescription = null,
            tint = BlueprintGold,
            modifier = Modifier.size(22.dp)
          )
          Text(
            text = tr("Tỷ trọng nước (t/m³)", "Dock water density (t/m³)"),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = BlueprintTextMuted,
            modifier = Modifier.weight(1f)
          )
          BlueprintNumericInputBox(
            value = densityText,
            onValueChange = onDensityChange,
            placeholder = "1.025",
            suffix = null,
            borderColor = BlueprintGold,
            modifier = Modifier.width(106.dp),
            testTag = "stage_water_density_input"
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          listOf(
            "1.025" to tr("Biển 1.025", "Sea 1.025"),
            "1.015" to tr("Lợ 1.015", "Brackish 1.015"),
            "1.000" to tr("Ngọt 1.000", "Fresh 1.000")
          ).forEach { (preset, label) ->
            val selected = densityText == preset
            FilterChip(
              selected = selected,
              onClick = { onDensityChange(preset) },
              label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
              colors = FilterChipDefaults.filterChipColors(
                containerColor = BlueprintInputFill,
                labelColor = BlueprintTextMuted,
                selectedContainerColor = BlueprintPillActive,
                selectedLabelColor = BlueprintBgTop
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = BlueprintCyan.copy(alpha = 0.35f),
                selectedBorderColor = BlueprintPillActive
              ),
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
    }

    // 2. Interactive Vertical Ship-Hull Blueprint Input Canvas
    Surface(
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.2.dp, BlueprintCyan.copy(alpha = 0.45f)),
      modifier = Modifier.fillMaxWidth().testTag("hull_draft_input_blueprint")
    ) {
      Column(
        modifier = Modifier
          .background(Brush.verticalGradient(listOf(BlueprintBgTop, BlueprintBgBottom)))
          .padding(horizontal = 10.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Side headers: < PORT   |   STBD >
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "< ${str(lang, "TRÁI (PORT)", "PORT")}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = BlueprintCyan,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.255f)
          )
          Spacer(modifier = Modifier.weight(0.49f))
          Text(
            text = "${str(lang, "PHẢI (STBD)", "STBD")} >",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = BlueprintCyan,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.255f)
          )
        }

        // Blueprint Box: Background Canvas + Foreground 3-Station Input Grid
        var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var hullLeftX by remember { mutableStateOf(0f) }
        var hullRightX by remember { mutableStateOf(0f) }
        val leftBoxRightX = remember { mutableStateListOf(0f, 0f, 0f) }
        val rightBoxLeftX = remember { mutableStateListOf(0f, 0f, 0f) }
        val stationCenterY = remember { mutableStateListOf(0f, 0f, 0f) }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { rootCoords = it }
        ) {
          // Background Glowing Hull Silhouette + Dashed Sections + Gold Leader Lines
          Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val effHullLeft = if (hullLeftX > 0f && hullRightX > hullLeftX) hullLeftX else w * 0.27f
            val effHullRight = if (hullRightX > hullLeftX) hullRightX else w * 0.73f
            val hullW = (effHullRight - effHullLeft).coerceAtLeast(60f)
            val cx = (effHullLeft + effHullRight) / 2f
            val halfW = hullW / 2f

            val fwdY = if (stationCenterY[0] > 0f) stationCenterY[0] else h * 0.21f
            val midY = if (stationCenterY[1] > 0f) stationCenterY[1] else h * 0.50f
            val aftY = if (stationCenterY[2] > 0f) stationCenterY[2] else h * 0.80f

            val bowTipY = 4.dp.toPx()
            val sternY = h - 10.dp.toPx()

            // Rail X positions at each longitudinal station
            val fwdInset = halfW * 0.14f
            val aftInset = halfW * 0.08f
            val sternInset = halfW * 0.26f

            val fpX = effHullLeft + fwdInset
            val fsX = effHullRight - fwdInset
            val mpX = effHullLeft
            val msX = effHullRight
            val apX = effHullLeft + aftInset
            val asX = effHullRight - aftInset

            val hullPath = Path().apply {
              moveTo(cx, bowTipY)
              // Bow -> Port Fwd -> Port Mid -> Port Aft -> Transom
              quadraticTo(effHullLeft + halfW * 0.24f, bowTipY + (fwdY - bowTipY) * 0.42f, fpX, fwdY)
              quadraticTo(effHullLeft, (fwdY + midY) * 0.5f, mpX, midY)
              quadraticTo(effHullLeft, (midY + aftY) * 0.5f, apX, aftY)
              quadraticTo(effHullLeft + sternInset * 0.75f, (aftY + sternY) * 0.55f, effHullLeft + sternInset, sternY)
              quadraticTo(cx, sternY + 6.dp.toPx(), effHullRight - sternInset, sternY)
              // Transom -> Stbd Aft -> Stbd Mid -> Stbd Fwd -> Bow
              quadraticTo(effHullRight - sternInset * 0.75f, (aftY + sternY) * 0.55f, asX, aftY)
              quadraticTo(effHullRight, (midY + aftY) * 0.5f, msX, midY)
              quadraticTo(effHullRight, (fwdY + midY) * 0.5f, fsX, fwdY)
              quadraticTo(effHullRight - halfW * 0.24f, bowTipY + (fwdY - bowTipY) * 0.42f, cx, bowTipY)
              close()
            }

            // Soft hull fill + outer cyan glow + sharp inner stroke
            drawPath(path = hullPath, color = BlueprintCyanGlow.copy(alpha = 0.07f))
            drawPath(
              path = hullPath,
              color = BlueprintCyanGlow.copy(alpha = 0.22f),
              style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
              path = hullPath,
              color = BlueprintCyan,
              style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Bow foredeck subtle line + hatch coaming pill
            drawArc(
              color = BlueprintCyan.copy(alpha = 0.35f),
              startAngle = 200f,
              sweepAngle = 140f,
              useCenter = false,
              topLeft = Offset(fpX + 8.dp.toPx(), bowTipY + 14.dp.toPx()),
              size = Size((fsX - fpX - 16.dp.toPx()).coerceAtLeast(20f), 18.dp.toPx()),
              style = Stroke(width = 1.2.dp.toPx())
            )
            val bowBoxW = 20.dp.toPx()
            val bowBoxH = 10.dp.toPx()
            drawRoundRect(
              color = BlueprintCyan.copy(alpha = 0.42f),
              topLeft = Offset(cx - bowBoxW / 2f, bowTipY + 18.dp.toPx()),
              size = Size(bowBoxW, bowBoxH),
              cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
              style = Stroke(width = 1.2.dp.toPx())
            )

            // Stern rudder tick mark
            drawLine(
              color = BlueprintCyan.copy(alpha = 0.65f),
              start = Offset(cx, sternY + 4.dp.toPx()),
              end = Offset(cx, h - 1.dp.toPx()),
              strokeWidth = 2.dp.toPx(),
              cap = StrokeCap.Round
            )

            // Cross-section dashed lines + gold leader lines + glowing Port/Stbd pins
            val pinSpecs = listOf(
              Triple(fwdY, fpX, fsX),
              Triple(midY, mpX, msX),
              Triple(aftY, apX, asX)
            )
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
            pinSpecs.forEachIndexed { idx, (y, portX, stbdX) ->
              // Dashed internal hull line
              drawLine(
                color = BlueprintCyan.copy(alpha = 0.48f),
                start = Offset(portX, y),
                end = Offset(stbdX, y),
                strokeWidth = 1.3.dp.toPx(),
                pathEffect = dashEffect
              )

              // Left Gold Leader Line
              val lStart = if (leftBoxRightX[idx] > 0f) leftBoxRightX[idx] else portX - 16.dp.toPx()
              if (portX > lStart) {
                drawLine(
                  color = BlueprintGold,
                  start = Offset(lStart, y),
                  end = Offset(portX - 4.dp.toPx(), y),
                  strokeWidth = 1.6.dp.toPx()
                )
              }

              // Right Gold Leader Line
              val rEnd = if (rightBoxLeftX[idx] > 0f) rightBoxLeftX[idx] else stbdX + 16.dp.toPx()
              if (rEnd > stbdX) {
                drawLine(
                  color = BlueprintGold,
                  start = Offset(stbdX + 4.dp.toPx(), y),
                  end = Offset(rEnd, y),
                  strokeWidth = 1.6.dp.toPx()
                )
              }

              // Port & Stbd glowing hull dots
              listOf(portX, stbdX).forEach { px ->
                drawCircle(
                  color = BlueprintCyanGlow.copy(alpha = 0.32f),
                  radius = 7.dp.toPx(),
                  center = Offset(px, y)
                )
                drawCircle(
                  color = BlueprintCyan,
                  radius = 4.dp.toPx(),
                  center = Offset(px, y)
                )
                drawCircle(
                  color = BlueprintBgTop,
                  radius = 1.8.dp.toPx(),
                  center = Offset(px, y)
                )
              }
            }
          }

          // Foreground 3-Row Station Inputs
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 40.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            // FWD Row
            HullStationRow(
              stationIndex = 0,
              rootCoords = rootCoords,
              onLeftBoxRightX = { leftBoxRightX[0] = it },
              onRightBoxLeftX = { rightBoxLeftX[0] = it },
              onCenterY = { stationCenterY[0] = it },
              onHullHorizontalBounds = null,
              portText = fwdPortText,
              onPortChange = onFwdPortChange,
              portCode = "FP",
              portTestTag = "fwd_port_input",
              stbdText = fwdStbdText,
              onStbdChange = onFwdStbdChange,
              stbdCode = "FS",
              stbdTestTag = "fwd_stbd_input",
              centerContent = {
                StationCenterContent(
                  title = tr("FWD • MŨI TB", "FWD MEAN"),
                  meanValueMeters = stageResult.fwdMean,
                  meanTestTag = "fwd_mean_display"
                )
              }
            )

            // MID Row (with Heeling in ° AND Hog / Sag right in Midship!)
            HullStationRow(
              stationIndex = 1,
              rootCoords = rootCoords,
              onLeftBoxRightX = { leftBoxRightX[1] = it },
              onRightBoxLeftX = { rightBoxLeftX[1] = it },
              onCenterY = { stationCenterY[1] = it },
              onHullHorizontalBounds = { left, right ->
                hullLeftX = left
                hullRightX = right
              },
              portText = midPortText,
              onPortChange = onMidPortChange,
              portCode = "MP",
              portTestTag = "mid_port_input",
              stbdText = midStbdText,
              onStbdChange = onMidStbdChange,
              stbdCode = "MS",
              stbdTestTag = "mid_stbd_input",
              centerContent = {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(5.dp),
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
                ) {
                  StationCenterContent(
                    title = tr("MID • GIỮA TB", "MID MEAN"),
                    meanValueMeters = stageResult.midMean,
                    meanTestTag = "mid_mean_display"
                  )
                  MidshipHeelingAndHogSagBadges(result = stageResult)
                }
              }
            )

            // AFT Row
            HullStationRow(
              stationIndex = 2,
              rootCoords = rootCoords,
              onLeftBoxRightX = { leftBoxRightX[2] = it },
              onRightBoxLeftX = { rightBoxLeftX[2] = it },
              onCenterY = { stationCenterY[2] = it },
              onHullHorizontalBounds = null,
              portText = aftPortText,
              onPortChange = onAftPortChange,
              portCode = "AP",
              portTestTag = "aft_port_input",
              stbdText = aftStbdText,
              onStbdChange = onAftStbdChange,
              stbdCode = "AS",
              stbdTestTag = "aft_stbd_input",
              centerContent = {
                StationCenterContent(
                  title = tr("AFT • LÁI TB", "AFT MEAN"),
                  meanValueMeters = stageResult.aftMean,
                  meanTestTag = "aft_mean_display"
                )
              }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HullStationRow(
  stationIndex: Int,
  rootCoords: LayoutCoordinates?,
  onLeftBoxRightX: (Float) -> Unit,
  onRightBoxLeftX: (Float) -> Unit,
  onCenterY: (Float) -> Unit,
  onHullHorizontalBounds: ((Float, Float) -> Unit)?,
  portText: String,
  onPortChange: (String) -> Unit,
  portCode: String,
  portTestTag: String,
  stbdText: String,
  onStbdChange: (String) -> Unit,
  stbdCode: String,
  stbdTestTag: String,
  centerContent: @Composable () -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // Left Port Input Box
    Box(
      modifier = Modifier
        .weight(0.255f)
        .onGloballyPositioned { coords ->
          val root = rootCoords ?: return@onGloballyPositioned
          val topLeft = root.localPositionOf(coords, Offset.Zero)
          onLeftBoxRightX(topLeft.x + coords.size.width)
          onCenterY(topLeft.y + coords.size.height / 2f)
        }
    ) {
      BlueprintNumericInputBox(
        value = portText,
        onValueChange = onPortChange,
        placeholder = portCode,
        suffix = "m",
        borderColor = BlueprintGold,
        modifier = Modifier.fillMaxWidth(),
        testTag = portTestTag
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    // Center Hull Zone (aligned with hull wall lines)
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .weight(0.49f)
        .onGloballyPositioned { coords ->
          if (stationIndex == 1 && onHullHorizontalBounds != null) {
            val root = rootCoords ?: return@onGloballyPositioned
            val topLeft = root.localPositionOf(coords, Offset.Zero)
            onHullHorizontalBounds(topLeft.x, topLeft.x + coords.size.width)
          }
        }
    ) {
      centerContent()
    }

    Spacer(modifier = Modifier.width(12.dp))

    // Right Stbd Input Box
    Box(
      modifier = Modifier
        .weight(0.255f)
        .onGloballyPositioned { coords ->
          val root = rootCoords ?: return@onGloballyPositioned
          val topLeft = root.localPositionOf(coords, Offset.Zero)
          onRightBoxLeftX(topLeft.x)
        }
    ) {
      BlueprintNumericInputBox(
        value = stbdText,
        onValueChange = onStbdChange,
        placeholder = stbdCode,
        suffix = "m",
        borderColor = BlueprintGold,
        modifier = Modifier.fillMaxWidth(),
        testTag = stbdTestTag
      )
    }
  }
}

@Composable
private fun StationCenterContent(
  title: String,
  meanValueMeters: Double,
  meanTestTag: String
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = BlueprintCyan,
      letterSpacing = 0.8.sp,
      maxLines = 1
    )
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = BlueprintInputFill.copy(alpha = 0.85f),
      border = BorderStroke(1.dp, BlueprintCyan.copy(alpha = 0.45f)),
      modifier = Modifier.width(116.dp)
    ) {
      Text(
        text = "${"%.3f".format(meanValueMeters)} m",
        style = TextStyle(
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          fontSize = 18.5.sp,
          color = BlueprintTextPrimary,
          textAlign = TextAlign.Center
        ),
        maxLines = 1,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 7.dp)
          .testTag(meanTestTag)
      )
    }
  }
}

@Composable
private fun MidshipHeelingAndHogSagBadges(result: StageCalculationResult) {
  val isHeeling = abs(result.listAngleDeg) >= 0.03
  val heelSide = when {
    result.listMeters > 0.005 -> tr("Phải", "Stbd")
    result.listMeters < -0.005 -> tr("Trái", "Port")
    else -> tr("CB", "Even")
  }
  val heelSigned = if (result.listAngleDeg >= 0) {
    "+${"%.2f".format(result.listAngleDeg)}°"
  } else {
    "${"%.2f".format(result.listAngleDeg)}°"
  }
  val heelAccent = if (isHeeling) BlueprintHogAmber else BlueprintSagTeal

  // 1. Heeling in degrees pill
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = BlueprintInputFill.copy(alpha = 0.94f),
    border = BorderStroke(1.dp, heelAccent.copy(alpha = 0.78f)),
    modifier = Modifier.fillMaxWidth().testTag("mid_heeling_deg_badge")
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      Canvas(modifier = Modifier.size(width = 12.dp, height = 10.dp)) {
        val dy = (result.listAngleDeg.toFloat() * 1.4f).coerceIn(-4f, 4f)
        drawLine(
          color = BlueprintTextMuted.copy(alpha = 0.45f),
          start = Offset(0f, size.height / 2f),
          end = Offset(size.width, size.height / 2f),
          strokeWidth = 1.dp.toPx()
        )
        drawLine(
          color = heelAccent,
          start = Offset(1f, size.height / 2f - dy),
          end = Offset(size.width - 1f, size.height / 2f + dy),
          strokeWidth = 2.dp.toPx(),
          cap = StrokeCap.Round
        )
      }
      Spacer(Modifier.width(3.dp))
      Text(
        text = "Heel $heelSigned $heelSide",
        style = TextStyle(
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          color = heelAccent
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }

  // 2. Hog / Sag deflection pill
  val hogSagAccent = when {
    result.isHogging -> BlueprintHogAmber
    result.isSagging -> BlueprintSagTeal
    else -> BlueprintTextMuted
  }
  val deflectionCm = result.hullDeflection * 100.0
  val hogSagText = when {
    result.isHogging -> "HOG ${"%.1f".format(deflectionCm)} cm"
    result.isSagging -> "SAG +${"%.1f".format(deflectionCm)} cm"
    else -> "HOG/SAG 0.0 cm"
  }

  Surface(
    shape = RoundedCornerShape(8.dp),
    color = BlueprintInputFill.copy(alpha = 0.94f),
    border = BorderStroke(1.dp, hogSagAccent.copy(alpha = 0.78f)),
    modifier = Modifier.fillMaxWidth().testTag("mid_hog_sag_badge")
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      Canvas(modifier = Modifier.size(width = 16.dp, height = 10.dp)) {
        val midY = size.height / 2f
        val bend = when {
          result.isHogging -> -4.5.dp.toPx()
          result.isSagging -> 4.5.dp.toPx()
          else -> 0f
        }
        val path = Path().apply {
          moveTo(1f, midY)
          quadraticTo(size.width / 2f, midY + bend, size.width - 1f, midY)
        }
        drawPath(
          path = path,
          color = hogSagAccent,
          style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
      }
      Spacer(Modifier.width(4.dp))
      Text(
        text = hogSagText,
        style = TextStyle(
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          fontSize = 11.sp,
          color = hogSagAccent
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun BlueprintNumericInputBox(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  suffix: String?,
  borderColor: Color,
  modifier: Modifier = Modifier,
  minHeightDp: Int = 52,
  textSizeSp: Float = 17.5f,
  testTag: String? = null
) {
  val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier
  Box(
    modifier = taggedModifier
      .defaultMinSize(minHeight = minHeightDp.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(BlueprintInputFill)
      .border(1.4.dp, borderColor, RoundedCornerShape(10.dp))
      .padding(horizontal = 8.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.fillMaxWidth()
    ) {
      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.Center
      ) {
        if (value.isEmpty()) {
          Text(
            text = placeholder,
            style = TextStyle(
              fontFamily = FontFamily.Monospace,
              fontSize = textSizeSp.sp,
              color = BlueprintTextMuted.copy(alpha = 0.55f),
              textAlign = TextAlign.Center
            ),
            maxLines = 1
          )
        }
        BasicTextField(
          value = value,
          onValueChange = { raw ->
            val normalized = raw.replace(',', '.')
            if (normalized.isEmpty() || normalized == "-" || normalized.matches(Regex("^-?\\d*(\\.\\d*)?$"))) {
              onValueChange(normalized)
            }
          },
          singleLine = true,
          textStyle = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = textSizeSp.sp,
            color = BlueprintTextPrimary,
            textAlign = TextAlign.Center
          ),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          cursorBrush = SolidColor(BlueprintCyan),
          modifier = Modifier
            .fillMaxWidth()
            .clearOnFocus(value) { onValueChange("") }
        )
      }
      if (!suffix.isNullOrBlank()) {
        Spacer(Modifier.width(3.dp))
        Text(
          text = suffix,
          style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = BlueprintGold,
            fontWeight = FontWeight.SemiBold
          )
        )
      }
    }
  }
}
