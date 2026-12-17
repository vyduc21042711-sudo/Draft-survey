package com.example.ui.checklist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.components.clearOnFocus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.KnownSideMode
import com.example.domain.ListSide
import com.example.domain.OppositeDraftListUnit
import com.example.domain.SixDraftsFromListResult
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr

private val ShipBpBgTop = Color(0xFF071426)
private val ShipBpBgBottom = Color(0xFF0D223D)
private val ShipBpCardSurface = Color(0xFF0F1F36)
private val ShipBpInputFill = Color(0xFF0B182C)
private val ShipBpCyan = Color(0xFF67C9FF)
private val ShipBpCyanGlow = Color(0xFF38BDF8)
private val ShipBpGold = Color(0xFFD9A63A)
private val ShipBpCalcTeal = Color(0xFF2DD4BF)
private val ShipBpTextPrimary = Color(0xFFF8FAFC)
private val ShipBpTextMuted = Color(0xFFA3B8CC)
private val ShipBpPillActive = Color(0xFF7CC4FA)
private val ShipBpPortAccent = Color(0xFFF87171)
private val ShipBpStbdAccent = Color(0xFF34D399)

enum class ShipBlueprintKnownPreset {
  ALL_PORT,
  ALL_STARBOARD,
  PER_STATION
}

@Composable
fun CheckListShipBlueprintCard(
  knownPreset: ShipBlueprintKnownPreset,
  onSelectKnownPreset: (ShipBlueprintKnownPreset) -> Unit,
  listUnit: OppositeDraftListUnit,
  onSelectListUnit: (OppositeDraftListUnit) -> Unit,
  listValueText: String,
  onListValueChange: (String) -> Unit,
  listSide: ListSide,
  onSelectListSide: (ListSide) -> Unit,
  fwdBreadthText: String,
  onFwdBreadthChange: (String) -> Unit,
  midBreadthText: String,
  onMidBreadthChange: (String) -> Unit,
  aftBreadthText: String,
  onAftBreadthChange: (String) -> Unit,
  onSyncAllBreadthToMid: () -> Unit,
  fwdKnownSide: KnownSideMode,
  onToggleFwdKnownSide: () -> Unit,
  midKnownSide: KnownSideMode,
  onToggleMidKnownSide: () -> Unit,
  aftKnownSide: KnownSideMode,
  onToggleAftKnownSide: () -> Unit,
  fwdKnownDraftText: String,
  onFwdKnownDraftChange: (String) -> Unit,
  midKnownDraftText: String,
  onMidKnownDraftChange: (String) -> Unit,
  aftKnownDraftText: String,
  onAftKnownDraftChange: (String) -> Unit,
  solved: SixDraftsFromListResult?,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current

  Surface(
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.2.dp, ShipBpCyan.copy(alpha = 0.5f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("checklist_ship_blueprint_card")
  ) {
    Column(
      modifier = Modifier
        .background(Brush.verticalGradient(listOf(ShipBpBgTop, ShipBpBgBottom)))
        .padding(horizontal = 10.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // 1. Known Side Selector Row ("Lựa chọn mớn đã biết bên nào")
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = tr(
            "CHỌN BÊN MỚN ĐÃ BIẾT (NHẬP BÊN ĐÓ → TÍNH MẠN KIA)",
            "SELECT KNOWN SIDE (ENTER KNOWN SIDE → CALC OPPOSITE)"
          ),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = ShipBpCyan,
          letterSpacing = 0.5.sp,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(
            ShipBlueprintKnownPreset.ALL_PORT to tr("Biết Trái (P)", "Known Port"),
            ShipBlueprintKnownPreset.ALL_STARBOARD to tr("Biết Phải (S)", "Known Stbd"),
            ShipBlueprintKnownPreset.PER_STATION to tr("Từng điểm", "Per Point")
          ).forEach { (preset, label) ->
            val selected = knownPreset == preset
            FilterChip(
              selected = selected,
              onClick = { onSelectKnownPreset(preset) },
              label = {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                containerColor = ShipBpInputFill,
                labelColor = ShipBpTextMuted,
                selectedContainerColor = ShipBpGold,
                selectedLabelColor = ShipBpBgTop
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = ShipBpCyan.copy(alpha = 0.35f),
                selectedBorderColor = ShipBpGold
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("sixdraft_known_${preset.name.lowercase()}_chip")
            )
          }
        }
      }

      // 2. Centered Shared Listing Control ("List chung cho cả 3 mớn và đặt ở giữa")
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = ShipBpCardSurface.copy(alpha = 0.96f),
          border = BorderStroke(1.3.dp, ShipBpGold.copy(alpha = 0.85f)),
          modifier = Modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth(0.92f)
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = tr("LIST CHUNG TOÀN TÀU (ĐẶT Ở GIỮA)", "SHARED VESSEL LISTING (CENTER)"),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = ShipBpGold,
              letterSpacing = 0.6.sp
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              ShipBlueprintNumericBox(
                value = listValueText,
                onValueChange = onListValueChange,
                placeholder = "0.5",
                suffix = when (listUnit) {
                  OppositeDraftListUnit.DEGREES -> "°"
                  OppositeDraftListUnit.CENTIMETERS -> "cm"
                  OppositeDraftListUnit.METERS -> "m"
                },
                borderColor = ShipBpGold,
                textColor = ShipBpTextPrimary,
                modifier = Modifier.weight(1f),
                testTag = "sixdraft_list_input"
              )

              // Port / Stbd Direction Toggle Pills
              Row(
                modifier = Modifier.weight(1.25f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                val portSel = listSide == ListSide.PORT
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (portSel) ShipBpPortAccent else ShipBpInputFill,
                  border = BorderStroke(1.dp, if (portSel) ShipBpPortAccent else ShipBpCyan.copy(alpha = 0.35f)),
                  modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectListSide(ListSide.PORT) }
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                      text = tr("← Trái", "← Port"),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (portSel) ShipBpBgTop else ShipBpTextMuted,
                      maxLines = 1
                    )
                  }
                }

                val stbdSel = listSide == ListSide.STARBOARD
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (stbdSel) ShipBpStbdAccent else ShipBpInputFill,
                  border = BorderStroke(1.dp, if (stbdSel) ShipBpStbdAccent else ShipBpCyan.copy(alpha = 0.35f)),
                  modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectListSide(ListSide.STARBOARD) }
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                      text = tr("Phải →", "Stbd →"),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (stbdSel) ShipBpBgTop else ShipBpTextMuted,
                      maxLines = 1
                    )
                  }
                }
              }
            }

            // Unit selector row (° / Mid cm / Mid m) + Sync button
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              listOf(
                OppositeDraftListUnit.DEGREES to tr("Độ (°)", "Deg (°)"),
                OppositeDraftListUnit.CENTIMETERS to "Mid cm",
                OppositeDraftListUnit.METERS to "Mid m"
              ).forEach { (u, lbl) ->
                val active = listUnit == u
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = if (active) ShipBpPillActive else ShipBpInputFill,
                  border = BorderStroke(1.dp, if (active) ShipBpPillActive else ShipBpCyan.copy(alpha = 0.3f)),
                  modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectListUnit(u) }
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = lbl,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (active) ShipBpBgTop else ShipBpTextMuted,
                      maxLines = 1
                    )
                  }
                }
              }
            }

            if (solved != null) {
              val sideSummary = when (solved.listSide) {
                ListSide.PORT -> str(lang, "Trái sâu hơn", "Port deeper")
                ListSide.STARBOARD -> str(lang, "Phải sâu hơn", "Stbd deeper")
                ListSide.EVEN -> str(lang, "Cân bằng", "Even")
              }
              Text(
                text = "θ = ${"%.3f".format(solved.listDegrees)}° • $sideSummary",
                style = TextStyle(
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.sp,
                  color = ShipBpCalcTeal
                ),
                maxLines = 1
              )
            }
          }
        }
      }

      // 3. Column Legend: PORT | CENTER BREADTH (MŨI / GIỮA / LÁI) | STBD
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "< ${str(lang, "TRÁI (PORT)", "PORT")}",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = ShipBpPortAccent,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(0.30f)
        )
        Text(
          text = str(lang, "CHIỀU RỘNG B (GIỮA)", "BREADTH B (CENTER)"),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = ShipBpCyan,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(0.40f)
        )
        Text(
          text = "${str(lang, "PHẢI (STBD)", "STBD")} >",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = ShipBpStbdAccent,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(0.30f)
        )
      }

      // 4. Interactive Top-Down Ship Hull Silhouette + 3 Station Rows (Fwd / Mid / Aft)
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
        Canvas(modifier = Modifier.matchParentSize()) {
          val w = size.width
          val h = size.height
          val effHullLeft = if (hullLeftX > 0f && hullRightX > hullLeftX) hullLeftX else w * 0.30f
          val effHullRight = if (hullRightX > hullLeftX) hullRightX else w * 0.70f
          val hullW = (effHullRight - effHullLeft).coerceAtLeast(60f)
          val cx = (effHullLeft + effHullRight) / 2f
          val halfW = hullW / 2f

          val fwdY = if (stationCenterY[0] > 0f) stationCenterY[0] else h * 0.22f
          val midY = if (stationCenterY[1] > 0f) stationCenterY[1] else h * 0.52f
          val aftY = if (stationCenterY[2] > 0f) stationCenterY[2] else h * 0.82f

          val bowTipY = 4.dp.toPx()
          val sternY = h - 10.dp.toPx()

          val fwdInset = halfW * 0.16f
          val aftInset = halfW * 0.08f
          val sternInset = halfW * 0.28f

          val fpX = effHullLeft + fwdInset
          val fsX = effHullRight - fwdInset
          val mpX = effHullLeft
          val msX = effHullRight
          val apX = effHullLeft + aftInset
          val asX = effHullRight - aftInset

          val hullPath = Path().apply {
            moveTo(cx, bowTipY)
            quadraticTo(effHullLeft + halfW * 0.22f, bowTipY + (fwdY - bowTipY) * 0.42f, fpX, fwdY)
            quadraticTo(effHullLeft, (fwdY + midY) * 0.5f, mpX, midY)
            quadraticTo(effHullLeft, (midY + aftY) * 0.5f, apX, aftY)
            quadraticTo(effHullLeft + sternInset * 0.75f, (aftY + sternY) * 0.55f, effHullLeft + sternInset, sternY)
            quadraticTo(cx, sternY + 6.dp.toPx(), effHullRight - sternInset, sternY)
            quadraticTo(effHullRight - sternInset * 0.75f, (aftY + sternY) * 0.55f, asX, aftY)
            quadraticTo(effHullRight, (midY + aftY) * 0.5f, msX, midY)
            quadraticTo(effHullRight, (fwdY + midY) * 0.5f, fsX, fwdY)
            quadraticTo(effHullRight - halfW * 0.22f, bowTipY + (fwdY - bowTipY) * 0.42f, cx, bowTipY)
            close()
          }

          drawPath(path = hullPath, color = ShipBpCyanGlow.copy(alpha = 0.08f))
          drawPath(
            path = hullPath,
            color = ShipBpCyanGlow.copy(alpha = 0.22f),
            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
          )
          drawPath(
            path = hullPath,
            color = ShipBpCyan,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
          )

          // Centerline dashed axis down the vessel
          val clDash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()), 0f)
          drawLine(
            color = ShipBpCyan.copy(alpha = 0.35f),
            start = Offset(cx, bowTipY + 12.dp.toPx()),
            end = Offset(cx, sternY - 4.dp.toPx()),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = clDash
          )

          // Bow emblem hatch
          val bowBoxW = 18.dp.toPx()
          val bowBoxH = 9.dp.toPx()
          drawRoundRect(
            color = ShipBpCyan.copy(alpha = 0.45f),
            topLeft = Offset(cx - bowBoxW / 2f, bowTipY + 14.dp.toPx()),
            size = Size(bowBoxW, bowBoxH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx())
          )

          // Stern rudder tick
          drawLine(
            color = ShipBpCyan.copy(alpha = 0.65f),
            start = Offset(cx, sternY + 4.dp.toPx()),
            end = Offset(cx, h - 1.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
          )

          // Station leader lines & glowing pins
          val pinSpecs = listOf(
            Triple(fwdY, fpX, fsX),
            Triple(midY, mpX, msX),
            Triple(aftY, apX, asX)
          )
          pinSpecs.forEachIndexed { idx, (y, portX, stbdX) ->
            val lStart = if (leftBoxRightX[idx] > 0f) leftBoxRightX[idx] else portX - 10.dp.toPx()
            if (portX > lStart) {
              drawLine(
                color = ShipBpGold.copy(alpha = 0.85f),
                start = Offset(lStart, y),
                end = Offset(portX - 3.dp.toPx(), y),
                strokeWidth = 1.5.dp.toPx()
              )
            }
            val rEnd = if (rightBoxLeftX[idx] > 0f) rightBoxLeftX[idx] else stbdX + 10.dp.toPx()
            if (rEnd > stbdX) {
              drawLine(
                color = ShipBpGold.copy(alpha = 0.85f),
                start = Offset(stbdX + 3.dp.toPx(), y),
                end = Offset(rEnd, y),
                strokeWidth = 1.5.dp.toPx()
              )
            }
            listOf(portX, stbdX).forEach { px ->
              drawCircle(color = ShipBpCyanGlow.copy(alpha = 0.35f), radius = 6.dp.toPx(), center = Offset(px, y))
              drawCircle(color = ShipBpCyan, radius = 3.5.dp.toPx(), center = Offset(px, y))
              drawCircle(color = ShipBpBgTop, radius = 1.5.dp.toPx(), center = Offset(px, y))
            }
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 30.dp, bottom = 22.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // ROW 0: MŨI (FWD)
          ShipBlueprintStationRow(
            stationIndex = 0,
            stationTitle = tr("MŨI (FWD)", "FWD"),
            portCode = "FP",
            stbdCode = "FS",
            breadthLabel = tr("B Mũi", "B Fwd"),
            breadthText = fwdBreadthText,
            onBreadthChange = onFwdBreadthChange,
            breadthTestTag = "sixdraft_fwd_breadth_input",
            diffMeters = solved?.fwd?.absDiffMeters,
            knownSide = fwdKnownSide,
            allowPerStationToggle = knownPreset == ShipBlueprintKnownPreset.PER_STATION,
            onToggleKnownSide = onToggleFwdKnownSide,
            knownDraftText = fwdKnownDraftText,
            onKnownDraftChange = onFwdKnownDraftChange,
            calculatedOppositeDraft = solved?.fwd?.takeIf { it.hasKnownDraft }?.let {
              if (fwdKnownSide == KnownSideMode.PORT) it.stbdDraft else it.portDraft
            },
            inputTestTag = "sixdraft_fwd_input",
            outputTestTag = "sixdraft_fwd_output",
            rootCoords = rootCoords,
            onLeftBoxRightX = { leftBoxRightX[0] = it },
            onRightBoxLeftX = { rightBoxLeftX[0] = it },
            onCenterY = { stationCenterY[0] = it },
            onHullHorizontalBounds = null
          )

          // ROW 1: GIỮA (MID)
          ShipBlueprintStationRow(
            stationIndex = 1,
            stationTitle = tr("GIỮA (MID)", "MID"),
            portCode = "MP",
            stbdCode = "MS",
            breadthLabel = tr("B Giữa", "B Mid"),
            breadthText = midBreadthText,
            onBreadthChange = onMidBreadthChange,
            breadthTestTag = "sixdraft_breadth_input",
            diffMeters = solved?.mid?.absDiffMeters,
            knownSide = midKnownSide,
            allowPerStationToggle = knownPreset == ShipBlueprintKnownPreset.PER_STATION,
            onToggleKnownSide = onToggleMidKnownSide,
            knownDraftText = midKnownDraftText,
            onKnownDraftChange = onMidKnownDraftChange,
            calculatedOppositeDraft = solved?.mid?.takeIf { it.hasKnownDraft }?.let {
              if (midKnownSide == KnownSideMode.PORT) it.stbdDraft else it.portDraft
            },
            inputTestTag = "sixdraft_mid_input",
            outputTestTag = "sixdraft_mid_output",
            rootCoords = rootCoords,
            onLeftBoxRightX = { leftBoxRightX[1] = it },
            onRightBoxLeftX = { rightBoxLeftX[1] = it },
            onCenterY = { stationCenterY[1] = it },
            onHullHorizontalBounds = { l, r ->
              hullLeftX = l
              hullRightX = r
            }
          )

          // ROW 2: LÁI (AFT)
          ShipBlueprintStationRow(
            stationIndex = 2,
            stationTitle = tr("LÁI (AFT)", "AFT"),
            portCode = "AP",
            stbdCode = "AS",
            breadthLabel = tr("B Lái", "B Aft"),
            breadthText = aftBreadthText,
            onBreadthChange = onAftBreadthChange,
            breadthTestTag = "sixdraft_aft_breadth_input",
            diffMeters = solved?.aft?.absDiffMeters,
            knownSide = aftKnownSide,
            allowPerStationToggle = knownPreset == ShipBlueprintKnownPreset.PER_STATION,
            onToggleKnownSide = onToggleAftKnownSide,
            knownDraftText = aftKnownDraftText,
            onKnownDraftChange = onAftKnownDraftChange,
            calculatedOppositeDraft = solved?.aft?.takeIf { it.hasKnownDraft }?.let {
              if (aftKnownSide == KnownSideMode.PORT) it.stbdDraft else it.portDraft
            },
            inputTestTag = "sixdraft_aft_input",
            outputTestTag = "sixdraft_aft_output",
            rootCoords = rootCoords,
            onLeftBoxRightX = { leftBoxRightX[2] = it },
            onRightBoxLeftX = { rightBoxLeftX[2] = it },
            onCenterY = { stationCenterY[2] = it },
            onHullHorizontalBounds = null
          )
        }
      }

      // Quick helper bar inside ship footer
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
      ) {
        OutlinedButton(
          onClick = onSyncAllBreadthToMid,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, ShipBpCyan.copy(alpha = 0.45f)),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier.height(32.dp)
        ) {
          Text(
            text = tr("Đồng bộ B Mũi & Lái = B Giữa", "Set Fwd & Aft B = Mid B"),
            style = MaterialTheme.typography.labelSmall,
            color = ShipBpCyan
          )
        }
      }
    }
  }
}

@Composable
private fun ShipBlueprintStationRow(
  stationIndex: Int,
  stationTitle: String,
  portCode: String,
  stbdCode: String,
  breadthLabel: String,
  breadthText: String,
  onBreadthChange: (String) -> Unit,
  breadthTestTag: String,
  diffMeters: Double?,
  knownSide: KnownSideMode,
  allowPerStationToggle: Boolean,
  onToggleKnownSide: () -> Unit,
  knownDraftText: String,
  onKnownDraftChange: (String) -> Unit,
  calculatedOppositeDraft: Double?,
  inputTestTag: String,
  outputTestTag: String,
  rootCoords: LayoutCoordinates?,
  onLeftBoxRightX: (Float) -> Unit,
  onRightBoxLeftX: (Float) -> Unit,
  onCenterY: (Float) -> Unit,
  onHullHorizontalBounds: ((Float, Float) -> Unit)?
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // LEFT COLUMN: PORT SIDE DRAFT
    Box(
      modifier = Modifier
        .weight(0.30f)
        .onGloballyPositioned { coords ->
          val root = rootCoords ?: return@onGloballyPositioned
          val topLeft = root.localPositionOf(coords, Offset.Zero)
          onLeftBoxRightX(topLeft.x + coords.size.width)
          onCenterY(topLeft.y + coords.size.height / 2f)
        }
    ) {
      if (knownSide == KnownSideMode.PORT) {
        ShipBlueprintDraftSideBox(
          code = "$portCode (${tr("Nhập", "In")})",
          value = knownDraftText,
          onValueChange = onKnownDraftChange,
          isEditable = true,
          accentColor = ShipBpGold,
          testTag = inputTestTag
        )
      } else {
        ShipBlueprintCalculatedDraftBox(
          code = "$portCode (${tr("Tính", "Calc")})",
          draft = calculatedOppositeDraft,
          accentColor = ShipBpCalcTeal,
          testTag = outputTestTag
        )
      }
    }

    Spacer(Modifier.width(6.dp))

    // CENTER COLUMN: LOCAL BREADTH B AT STATION (ENTERED IN THE MIDDLE OF THE HULL)
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .weight(0.40f)
        .onGloballyPositioned { coords ->
          if (stationIndex == 1 && onHullHorizontalBounds != null) {
            val root = rootCoords ?: return@onGloballyPositioned
            val topLeft = root.localPositionOf(coords, Offset.Zero)
            onHullHorizontalBounds(topLeft.x, topLeft.x + coords.size.width)
          }
        }
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp)
      ) {
        Text(
          text = stationTitle,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = ShipBpCyan,
          fontSize = 10.sp,
          letterSpacing = 0.6.sp,
          maxLines = 1
        )
        ShipBlueprintNumericBox(
          value = breadthText,
          onValueChange = onBreadthChange,
          placeholder = breadthLabel,
          prefix = "$breadthLabel:",
          suffix = "m",
          borderColor = ShipBpCyan.copy(alpha = 0.65f),
          textColor = ShipBpTextPrimary,
          modifier = Modifier.fillMaxWidth(),
          testTag = breadthTestTag
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          if (diffMeters != null) {
            Text(
              text = "Δ${"%.1f".format(diffMeters * 100.0)}cm",
              style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = ShipBpGold
              ),
              maxLines = 1
            )
          }
          if (allowPerStationToggle) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = ShipBpInputFill,
              border = BorderStroke(1.dp, ShipBpGold.copy(alpha = 0.7f)),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onToggleKnownSide)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
              ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = ShipBpGold, modifier = Modifier.size(11.dp))
                Text(
                  text = if (knownSide == KnownSideMode.PORT) "P→S" else "S→P",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                  color = ShipBpGold
                )
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.width(6.dp))

    // RIGHT COLUMN: STARBOARD SIDE DRAFT
    Box(
      modifier = Modifier
        .weight(0.30f)
        .onGloballyPositioned { coords ->
          val root = rootCoords ?: return@onGloballyPositioned
          val topLeft = root.localPositionOf(coords, Offset.Zero)
          onRightBoxLeftX(topLeft.x)
        }
    ) {
      if (knownSide == KnownSideMode.STARBOARD) {
        ShipBlueprintDraftSideBox(
          code = "$stbdCode (${tr("Nhập", "In")})",
          value = knownDraftText,
          onValueChange = onKnownDraftChange,
          isEditable = true,
          accentColor = ShipBpGold,
          testTag = inputTestTag
        )
      } else {
        ShipBlueprintCalculatedDraftBox(
          code = "$stbdCode (${tr("Tính", "Calc")})",
          draft = calculatedOppositeDraft,
          accentColor = ShipBpCalcTeal,
          testTag = outputTestTag
        )
      }
    }
  }
}

@Composable
private fun ShipBlueprintDraftSideBox(
  code: String,
  value: String,
  onValueChange: (String) -> Unit,
  isEditable: Boolean,
  accentColor: Color,
  testTag: String
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Text(
      text = code,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
      color = accentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    ShipBlueprintNumericBox(
      value = value,
      onValueChange = onValueChange,
      placeholder = "0.000",
      suffix = "m",
      borderColor = if (isEditable) accentColor else ShipBpCalcTeal,
      textColor = ShipBpTextPrimary,
      modifier = Modifier.fillMaxWidth(),
      testTag = testTag
    )
  }
}

@Composable
private fun ShipBlueprintCalculatedDraftBox(
  code: String,
  draft: Double?,
  accentColor: Color,
  testTag: String
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Text(
      text = code,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
      color = accentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = ShipBpCalcTeal.copy(alpha = 0.14f),
      border = BorderStroke(1.3.dp, accentColor.copy(alpha = 0.85f)),
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 46.dp)
        .testTag(testTag)
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
      ) {
        Text(
          text = if (draft != null) "${"%.3f".format(draft)}m" else "—",
          style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.5.sp,
            color = accentColor,
            textAlign = TextAlign.Center
          ),
          maxLines = 1
        )
      }
    }
  }
}

@Composable
private fun ShipBlueprintNumericBox(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  borderColor: Color,
  textColor: Color,
  prefix: String? = null,
  suffix: String? = null,
  modifier: Modifier = Modifier,
  testTag: String? = null
) {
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
      fontSize = 14.sp,
      color = textColor,
      textAlign = TextAlign.Center
    ),
    cursorBrush = SolidColor(borderColor),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = (if (testTag != null) modifier.testTag(testTag) else modifier)
      .clearOnFocus(value) { onValueChange("") },
    decorationBox = { innerTextField ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
          .defaultMinSize(minHeight = 46.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(ShipBpInputFill)
          .border(1.4.dp, borderColor, RoundedCornerShape(12.dp))
          .padding(horizontal = 6.dp, vertical = 8.dp)
      ) {
        if (prefix != null) {
          Text(
            text = prefix,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
            color = ShipBpCyan,
            maxLines = 1
          )
          Spacer(Modifier.width(3.dp))
        }
        Box(
          modifier = Modifier.weight(1f),
          contentAlignment = Alignment.Center
        ) {
          if (value.isEmpty()) {
            Text(
              text = placeholder,
              style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = ShipBpTextMuted.copy(alpha = 0.55f),
                textAlign = TextAlign.Center
              ),
              maxLines = 1
            )
          }
          innerTextField()
        }
        if (suffix != null) {
          Spacer(Modifier.width(2.dp))
          Text(
            text = suffix,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = ShipBpTextMuted
          )
        }
      }
    }
  )
}
