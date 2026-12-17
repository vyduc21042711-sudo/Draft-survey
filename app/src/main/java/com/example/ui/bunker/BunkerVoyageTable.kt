package com.example.ui.bunker

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BunkerLegComputed
import com.example.domain.BunkerVoyageSummary
import com.example.model.BunkerLeg
import com.example.model.BunkerLoadCondition
import com.example.model.BunkerVoyagePlan
import com.example.ui.components.clearOnFocus
import com.example.ui.i18n.tr
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

// Modern maritime bridge-grade spreadsheet palette
internal val ExcelBorder = Color(0xFFCBD5E1)
internal val ExcelTextDark = Color(0xFF0F172A)
internal val ExcelTextBlue = Color(0xFF1D4ED8)
internal val ExcelTextRed = Color(0xFFDC2626)
internal val ExcelTextMuted = Color(0xFF64748B)

private val GridGroupBorder = Color(0xFF64748B)
private val FreezeDividerColor = Color(0xFF0284C7)

private val HeaderSlateBg = Color(0xFF1E293B)
private val HeaderSeaPrimary = Color(0xFF0F766E)
private val HeaderSeaSub = Color(0xFFE6FFFA)
private val HeaderSeaDistSub = Color(0xFFF0FDFA)
private val HeaderPortPrimary = Color(0xFFB45309)
private val HeaderPortSub = Color(0xFFFEF3C7)
private val HeaderPortSoft = Color(0xFFFFFBEB)
private val HeaderRobPrimary = Color(0xFF1E40AF)
private val HeaderRobArrSub = Color(0xFFDBEAFE)
private val HeaderRobDepSub = Color(0xFFD1FAE5)
private val HeaderSupplyPrimary = Color(0xFF047857)
private val HeaderSupplySub = Color(0xFFECFDF5)
private val HeaderFwPrimary = Color(0xFF0369A1)
private val HeaderFwSub = Color(0xFFE0F2FE)

private val CellComputedNeutral = Color(0xFFF1F5F9)
private val CellComputedBlue = Color(0xFFEFF6FF)
private val CellComputedTeal = Color(0xFFF0FDFA)
private val CellComputedAmber = Color(0xFFFFFBEB)
private val CellComputedRose = Color(0xFFFFF1F2)
private val CellComputedSageArr = Color(0xFFEFF6FF)
private val CellComputedSageDep = Color(0xFFECFDF5)
private val CellComputedFw = Color(0xFFF0F9FF)
private val CellStartHighlight = Color(0xFFFEF9C3)
private val CellInputAccentBar = Color(0xFF93C5FD)
private val CellCrossedBg = Color(0xFFF1F5F9)
private val CellZebraOdd = Color(0xFFF8FAFC)
private val FooterBg = Color(0xFFE2E8F0)

// Column widths aligned precisely across all header tiers, data rows, and footer totals
private val WIdx = 50.dp
private val WPort = 108.dp

private val WNonEca = 68.dp
private val WEca = 58.dp
private val WTotalDist = 62.dp
private val WCond = 78.dp
private val WSpd = 62.dp
private val WSteam = 62.dp
private val WSeaFoRate = 64.dp
private val WSeaFo = 60.dp
private val WSeaEcaDo = 60.dp
private val WSeaDoRate = 60.dp
private val WSeaDo = 60.dp
private val WSeaFwRate = 60.dp
private val WSeaFw = 60.dp

private val WHrs = 62.dp
private val WPortFoRate = 60.dp
private val WPortFo = 64.dp
private val WPortDoRate = 60.dp
private val WPortDo = 62.dp
private val WPortFwRate = 60.dp
private val WPortFw = 62.dp

private val WRarrFo = 76.dp
private val WRarrDo = 70.dp
private val WRdepFo = 76.dp
private val WRdepDo = 70.dp

private val WSupFo = 64.dp
private val WSupDo = 62.dp
private val WSupFw = 62.dp

private val WFwArr = 68.dp
private val WFwDep = 68.dp

private val WMenu = 48.dp

private val WDistGroup = WNonEca + WEca + WTotalDist // 188.dp
private val WSeaDoGroup = WSeaDoRate + WSeaDo // 120.dp
private val WSeaFwGroup = WSeaFwRate + WSeaFw // 120.dp
private val WSeaGroup = WDistGroup + WCond + WSpd + WSteam + WSeaFoRate + WSeaFo + WSeaEcaDo + WSeaDoGroup + WSeaFwGroup // 814.dp
private val WPortFoGroup = WPortFoRate + WPortFo // 124.dp
private val WPortDoGroup = WPortDoRate + WPortDo // 122.dp
private val WPortFwGroup = WPortFwRate + WPortFw // 122.dp
private val WPortGroup = WHrs + WPortFoGroup + WPortDoGroup + WPortFwGroup // 430.dp
private val WArrGroup = WRarrFo + WRarrDo // 146.dp
private val WDepGroup = WRdepFo + WRdepDo // 146.dp
private val WRobGroup = WArrGroup + WDepGroup // 292.dp
private val WSupplyGroup = WSupFo + WSupDo + WSupFw // 188.dp
private val WFwGroup = WFwArr + WFwDep // 136.dp

private val HeaderTier1H = 28.dp
private val HeaderTier2H = 38.dp
private val HeaderTier3H = 24.dp
private val HeaderTotalH = HeaderTier1H + HeaderTier2H + HeaderTier3H // 90.dp
private val DataRowH = 50.dp
private val FooterRowH = 42.dp

@Composable
fun BunkerVoyageTableCard(
  summary: BunkerVoyageSummary,
  onUpdatePlan: (BunkerVoyagePlan) -> Unit,
  onAddRow: () -> Unit,
  onInsertRowAbove: (Int) -> Unit,
  onInsertRowBelow: (Int) -> Unit,
  onDeleteRow: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val scrollState = rememberScrollState()
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current
  val plan = summary.plan

  val sectionOffsetsPx = remember(density) {
    with(density) {
      listOf(
        0,
        WSeaGroup.roundToPx(),
        (WSeaGroup + WPortGroup).roundToPx(),
        (WSeaGroup + WPortGroup + WRobGroup).roundToPx(),
        (WSeaGroup + WPortGroup + WRobGroup + WSupplyGroup).roundToPx()
      )
    }
  }

  val activeSectionIdx = remember(scrollState.value, sectionOffsetsPx) {
    var active = 0
    for (i in sectionOffsetsPx.indices) {
      if (scrollState.value >= sectionOffsetsPx[i] - 48) {
        active = i
      }
    }
    active
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = Color.White,
    border = BorderStroke(1.2.dp, Color(0xFF1E293B)),
    shadowElevation = 4.dp,
    modifier = modifier
      .fillMaxWidth()
      .testTag("bunker_voyage_card")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Sleek Maritime Header & Live KPI Ribbon
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFF0F172A))
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = tr("BẢNG NHẬP DỮ LIỆU BUNKER & FW", "VOYAGE BUNKER & FW WORKSHEET"),
              color = Color(0xFFFACC15),
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.7.sp
            )
            Text(
              text = tr(
                "2 cột đầu cố định • Chọn nút nhóm bên dưới để nhảy nhanh cột",
                "First 2 columns pinned • Tap section pills to jump"
              ),
              color = Color(0xFF94A3B8),
              fontSize = 10.5.sp
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF1E293B),
            border = BorderStroke(1.dp, Color(0xFF334155))
          ) {
            Text(
              text = "${plan.foGrade} / ${plan.doGrade} / FW",
              color = Color(0xFF38BDF8),
              fontSize = 10.5.sp,
              fontWeight = FontWeight.ExtraBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }

        // Compact Live Voyage KPI Strip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          LiveKpiChip(
            label = tr("Quãng đường", "Dist / Steam"),
            value = "${"%.0f".format(Locale.US, summary.totalDistanceNm)} NM",
            subValue = "${"%.2f".format(Locale.US, summary.totalSteamDays)} d",
            accentColor = Color(0xFF38BDF8),
            isAlert = false,
            modifier = Modifier.weight(1f)
          )
          LiveKpiChip(
            label = "Final ${plan.foGrade}",
            value = "${"%.1f".format(Locale.US, summary.finalRobFo)} MT",
            subValue = "Cons ${"%.1f".format(Locale.US, summary.totalConsFo)}",
            accentColor = Color(0xFF4ADE80),
            isAlert = summary.minRobFo < -1e-6 || summary.finalRobFo < -1e-6,
            modifier = Modifier.weight(1f)
          )
          LiveKpiChip(
            label = "Final ${plan.doGrade}",
            value = "${"%.1f".format(Locale.US, summary.finalRobDo)} MT",
            subValue = "Cons ${"%.1f".format(Locale.US, summary.totalConsDo)}",
            accentColor = Color(0xFFFBBF24),
            isAlert = summary.minRobDo < -1e-6 || summary.finalRobDo < -1e-6,
            modifier = Modifier.weight(1f)
          )
          LiveKpiChip(
            label = "Final FW",
            value = "${"%.1f".format(Locale.US, summary.finalFwMt)} MT",
            subValue = "Cons ${"%.1f".format(Locale.US, summary.totalConsFw)}",
            accentColor = Color(0xFF60A5FA),
            isAlert = summary.minFwMt < -1e-6 || summary.finalFwMt < -1e-6,
            modifier = Modifier.weight(1f)
          )
        }
      }

      // Quick Section Navigation Bar
      val sectionLabels = listOf(
        tr("Chạy biển", "Sea Passage") to HeaderSeaPrimary,
        tr("Trong cầu", "Port") to HeaderPortPrimary,
        "R.O.B." to HeaderRobPrimary,
        "Supply" to HeaderSupplyPrimary,
        "FW ROB" to HeaderFwPrimary
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFFF1F5F9))
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        sectionLabels.forEachIndexed { idx, (label, accent) ->
          val selected = idx == activeSectionIdx
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (selected) accent else Color.White,
            border = BorderStroke(1.dp, if (selected) accent else Color(0xFFCBD5E1)),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(20.dp))
              .clickable {
                scope.launch {
                  scrollState.animateScrollTo(sectionOffsetsPx[idx])
                }
              }
              .testTag("bunker_jump_section_$idx")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(if (selected) Color.White else accent)
              )
              Text(
                text = label,
                color = if (selected) Color.White else ExcelTextDark,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }
          }
        }
      }

      // Frozen Left Pane (No. + PORTS OF CALL) + Accent Freeze Line + Horizontally Scrollable Right Pane
      Row(modifier = Modifier.fillMaxWidth()) {
        // Frozen first 2 columns
        Column(modifier = Modifier.width(WIdx + WPort)) {
          ExcelFrozenHeader()

          summary.rows.forEachIndexed { idx, row ->
            ExcelFrozenDataRow(
              row = row,
              plan = plan,
              rowIdx = idx,
              rowCount = summary.rows.size,
              onUpdatePlan = onUpdatePlan,
              onInsertAbove = { onInsertRowAbove(idx) },
              onInsertBelow = { onInsertRowBelow(idx) },
              onDelete = { onDeleteRow(idx) }
            )
          }

          ExcelFrozenTotalFooter()
        }

        // Crisp sky-blue freeze-pane separator bar matching exact grid height
        Box(
          modifier = Modifier
            .width(2.5.dp)
            .height(HeaderTotalH + DataRowH * summary.rows.size + FooterRowH)
            .background(FreezeDividerColor)
        )

        // Scrollable columns (Sea Passage, Port, R.O.B., Supply, FW, Menu)
        Column(
          modifier = Modifier
            .weight(1f)
            .horizontalScroll(scrollState)
        ) {
          ExcelScrollableHeader()

          summary.rows.forEachIndexed { idx, row ->
            ExcelScrollableDataRow(
              row = row,
              plan = plan,
              rowCount = summary.rows.size,
              onUpdatePlan = onUpdatePlan,
              onInsertAbove = { onInsertRowAbove(idx) },
              onInsertBelow = { onInsertRowBelow(idx) },
              onDelete = { onDeleteRow(idx) }
            )
          }

          ExcelScrollableTotalFooter(summary = summary)
        }
      }

      // Bottom Legend + Add / Delete Row Action Bar
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFFF8FAFC))
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Legend Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Box(
              modifier = Modifier
                .size(14.dp, 12.dp)
                .background(Color.White, RoundedCornerShape(3.dp))
                .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(3.dp))
            )
            Text(
              text = tr("Ô trắng: Nhập liệu", "White: Editable"),
              color = Color(0xFF334155),
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Box(
              modifier = Modifier
                .size(14.dp, 12.dp)
                .background(CellComputedBlue, RoundedCornerShape(3.dp))
                .border(1.dp, ExcelBorder, RoundedCornerShape(3.dp))
            )
            Text(
              text = tr("Ô màu: Tự tính toán", "Tinted: Auto-calc"),
              color = Color(0xFF334155),
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FilledTonalButton(
            onClick = onAddRow,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = Color(0xFFDBEAFE),
              contentColor = ExcelTextBlue
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("bunker_add_row_btn")
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(
              text = tr("Thêm dòng cảng", "Add Port Row"),
              fontWeight = FontWeight.ExtraBold,
              fontSize = 13.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          OutlinedButton(
            onClick = {
              if (summary.rows.size > 1) {
                onDeleteRow(summary.rows.lastIndex)
              }
            },
            enabled = summary.rows.size > 1,
            border = BorderStroke(
              1.2.dp,
              if (summary.rows.size > 1) ExcelTextRed.copy(alpha = 0.7f) else ExcelTextMuted.copy(alpha = 0.35f)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("bunker_remove_row_btn")
          ) {
            Icon(
              Icons.Filled.Remove,
              contentDescription = null,
              tint = if (summary.rows.size > 1) ExcelTextRed else ExcelTextMuted,
              modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = tr("Xóa dòng cảng", "Delete Port Row"),
              color = if (summary.rows.size > 1) ExcelTextRed else ExcelTextMuted,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 13.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        Text(
          text = tr(
            "Chạm vào số thứ tự (No.) để chèn hoặc xóa bất kỳ dòng nào (tối thiểu 1 dòng).",
            "Tap any No. cell to insert or delete a row (1 row minimum)."
          ),
          color = ExcelTextMuted,
          fontSize = 11.sp,
          lineHeight = 14.sp
        )
      }
    }
  }
}

@Composable
private fun LiveKpiChip(
  label: String,
  value: String,
  subValue: String,
  accentColor: Color,
  isAlert: Boolean,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (isAlert) Color(0xFF450A0A) else Color(0xFF1E293B),
    border = BorderStroke(
      1.dp,
      if (isAlert) Color(0xFFF87171) else accentColor.copy(alpha = 0.35f)
    ),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
      Text(
        text = label,
        color = Color(0xFFCBD5E1),
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = value,
        color = if (isAlert) Color(0xFFFCA5A5) else accentColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = subValue,
        color = Color(0xFF94A3B8),
        fontSize = 8.5.sp,
        fontFamily = FontFamily.Monospace,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun ExcelFrozenHeader() {
  Row(modifier = Modifier.height(HeaderTotalH)) {
    HeaderBox(
      text = "No.",
      width = WIdx,
      height = HeaderTotalH,
      bg = HeaderSlateBg,
      textColor = Color.White,
      fontSize = 11.sp
    )
    HeaderBox(
      text = "PORTS\nOF CALL",
      width = WPort,
      height = HeaderTotalH,
      bg = HeaderSlateBg,
      textColor = Color.White,
      fontSize = 11.sp
    )
  }
}

@Composable
private fun ExcelScrollableHeader() {
  Row(modifier = Modifier.height(HeaderTotalH)) {

    // SEA PASSAGE CONSUMPTIONS (13 columns)
    Column(modifier = Modifier.width(WSeaGroup)) {
      HeaderBox(
        text = "SEA PASSAGE CONSUMPTIONS",
        width = WSeaGroup,
        height = HeaderTier1H,
        bg = HeaderSeaPrimary,
        textColor = Color.White,
        fontSize = 11.5.sp,
        borderColor = GridGroupBorder
      )
      Row(modifier = Modifier.height(HeaderTier2H + HeaderTier3H)) {
        // DISTANCES (3 subcols)
        Column(modifier = Modifier.width(WDistGroup)) {
          HeaderBox("DISTANCES (NM)", WDistGroup, HeaderTier2H, HeaderSeaDistSub, ExcelTextDark, 10.sp)
          Row(modifier = Modifier.height(HeaderTier3H)) {
            HeaderBox("Non-ECA", WNonEca, HeaderTier3H, Color.White, ExcelTextDark, 9.5.sp)
            HeaderBox("ECA", WEca, HeaderTier3H, Color.White, ExcelTextDark, 9.5.sp)
            HeaderBox("Total", WTotalDist, HeaderTier3H, HeaderSeaSub, HeaderSeaPrimary, 9.5.sp)
          }
        }
        HeaderBox("Cond.\n(L / B)", WCond, HeaderTier2H + HeaderTier3H, HeaderSeaSub, ExcelTextDark, 9.5.sp)
        HeaderBox("Ave.\nSpd.", WSpd, HeaderTier2H + HeaderTier3H, HeaderSeaDistSub, ExcelTextBlue, 10.sp)
        HeaderBox("Steam\nDays", WSteam, HeaderTier2H + HeaderTier3H, HeaderSeaSub, HeaderSeaPrimary, 9.5.sp)
        HeaderBox("FO Rate\n(/day)", WSeaFoRate, HeaderTier2H + HeaderTier3H, HeaderSeaDistSub, ExcelTextDark, 9.5.sp)
        HeaderBox("Sea FO\nCons.", WSeaFo, HeaderTier2H + HeaderTier3H, HeaderSeaSub, ExcelTextDark, 9.5.sp)
        HeaderBox("ECA\nDO", WSeaEcaDo, HeaderTier2H + HeaderTier3H, HeaderSeaSub, ExcelTextDark, 9.5.sp)
        // Aux DO (per day / Total)
        Column(modifier = Modifier.width(WSeaDoGroup)) {
          HeaderBox("Aux DO", WSeaDoGroup, HeaderTier2H, HeaderSeaDistSub, ExcelTextDark, 10.sp)
          Row(modifier = Modifier.height(HeaderTier3H)) {
            HeaderBox("/day", WSeaDoRate, HeaderTier3H, Color.White, ExcelTextDark, 9.5.sp)
            HeaderBox("Total", WSeaDo, HeaderTier3H, HeaderSeaSub, ExcelTextDark, 9.5.sp)
          }
        }
        // Sea FW (per day / Total)
        Column(modifier = Modifier.width(WSeaFwGroup)) {
          HeaderBox("Sea FW", WSeaFwGroup, HeaderTier2H, HeaderFwSub, HeaderFwPrimary, 10.sp)
          Row(modifier = Modifier.height(HeaderTier3H)) {
            HeaderBox("/day", WSeaFwRate, HeaderTier3H, Color.White, ExcelTextBlue, 9.5.sp)
            HeaderBox("Total", WSeaFw, HeaderTier3H, HeaderFwSub, ExcelTextDark, 9.5.sp)
          }
        }
      }
    }

    // PORT CONSUMPTIONS (7 columns)
    Column(modifier = Modifier.width(WPortGroup)) {
      HeaderBox(
        text = "PORT CONSUMPTIONS",
        width = WPortGroup,
        height = HeaderTier1H,
        bg = HeaderPortPrimary,
        textColor = Color.White,
        fontSize = 11.5.sp,
        borderColor = GridGroupBorder
      )
      Row(modifier = Modifier.height(HeaderTier2H + HeaderTier3H)) {
        HeaderBox("Hours\nin Port", WHrs, HeaderTier2H + HeaderTier3H, HeaderPortSoft, ExcelTextBlue, 10.sp)
        Column(modifier = Modifier.width(WPortFoGroup)) {
          HeaderBox("FO", WPortFoGroup, HeaderTier2H, HeaderPortSoft, ExcelTextDark, 10.5.sp)
          Row(modifier = Modifier.height(HeaderTier3H)) {
            HeaderBox("/day", WPortFoRate, HeaderTier3H, Color.White, ExcelTextDark, 9.5.sp)
            HeaderBox("Total", WPortFo, HeaderTier3H, HeaderPortSub, ExcelTextDark, 9.5.sp)
          }
        }
        Column(modifier = Modifier.width(WPortDoGroup)) {
          HeaderBox("DO", WPortDoGroup, HeaderTier2H, HeaderPortSoft, ExcelTextDark, 10.5.sp)
          Row(modifier = Modifier.height(HeaderTier3H)) {
            HeaderBox("/day", WPortDoRate, HeaderTier3H, Color.White, ExcelTextDark, 9.5.sp)
            HeaderBox("Total", WPortDo, HeaderTier3H, HeaderPortSub, ExcelTextDark, 9.5.sp)
          }
        }
        Column(modifier = Modifier.width(WPortFwGroup)) {
          HeaderBox("Port FW", WPortFwGroup, HeaderTier2H, HeaderFwSub, HeaderFwPrimary, 10.sp)
          Row(modifier = Modifier.height(HeaderTier3H)) {
            HeaderBox("/day", WPortFwRate, HeaderTier3H, Color.White, ExcelTextBlue, 9.5.sp)
            HeaderBox("Total", WPortFw, HeaderTier3H, HeaderFwSub, ExcelTextDark, 9.5.sp)
          }
        }
      }
    }

    // R.O.B. (4 columns)
    Column(modifier = Modifier.width(WRobGroup)) {
      HeaderBox(
        text = "R.O.B. (REMAINING ON BOARD)",
        width = WRobGroup,
        height = HeaderTier1H,
        bg = HeaderRobPrimary,
        textColor = Color.White,
        fontSize = 11.5.sp,
        borderColor = GridGroupBorder
      )
      Row(modifier = Modifier.height(HeaderTier2H + HeaderTier3H)) {
        Column(modifier = Modifier.width(WArrGroup)) {
          HeaderBox("ARRIVAL", WArrGroup, HeaderTier2H, HeaderRobArrSub, HeaderRobPrimary, 10.sp)
          Row(modifier = Modifier.height(HeaderTier3H)) {
            HeaderBox("FO", WRarrFo, HeaderTier3H, HeaderRobArrSub, ExcelTextDark, 10.sp)
            HeaderBox("DO", WRarrDo, HeaderTier3H, HeaderRobArrSub, ExcelTextDark, 10.sp)
          }
        }
        Column(modifier = Modifier.width(WDepGroup)) {
          HeaderBox("DEPARTURE", WDepGroup, HeaderTier2H, HeaderRobDepSub, HeaderSupplyPrimary, 10.sp)
          Row(modifier = Modifier.height(HeaderTier3H)) {
            HeaderBox("FO", WRdepFo, HeaderTier3H, HeaderRobDepSub, ExcelTextDark, 10.sp)
            HeaderBox("DO", WRdepDo, HeaderTier3H, HeaderRobDepSub, ExcelTextDark, 10.sp)
          }
        }
      }
    }

    // SUPPLY (REQUIRED) (3 columns: FO, DO, FW)
    Column(modifier = Modifier.width(WSupplyGroup)) {
      HeaderBox(
        text = "SUPPLY (BUNKERING)",
        width = WSupplyGroup,
        height = HeaderTier1H + HeaderTier2H,
        bg = HeaderSupplyPrimary,
        textColor = Color.White,
        fontSize = 10.5.sp,
        borderColor = GridGroupBorder
      )
      Row(modifier = Modifier.height(HeaderTier3H)) {
        HeaderBox("FO", WSupFo, HeaderTier3H, HeaderSupplySub, ExcelTextDark, 10.sp)
        HeaderBox("DO", WSupDo, HeaderTier3H, HeaderSupplySub, ExcelTextDark, 10.sp)
        HeaderBox("FW", WSupFw, HeaderTier3H, HeaderFwSub, ExcelTextBlue, 10.sp)
      }
    }

    // FW ROB (2 columns: ARR, DEP)
    Column(modifier = Modifier.width(WFwGroup)) {
      HeaderBox(
        text = "FW R.O.B.",
        width = WFwGroup,
        height = HeaderTier1H,
        bg = HeaderFwPrimary,
        textColor = Color.White,
        fontSize = 11.5.sp,
        borderColor = GridGroupBorder
      )
      Row(modifier = Modifier.height(HeaderTier2H + HeaderTier3H)) {
        HeaderBox("ARR", WFwArr, HeaderTier2H + HeaderTier3H, HeaderFwSub, ExcelTextDark, 10.5.sp)
        HeaderBox("DEP", WFwDep, HeaderTier2H + HeaderTier3H, HeaderFwSub, ExcelTextDark, 10.5.sp)
      }
    }

    // Action column header
    HeaderBox("", WMenu, HeaderTotalH, HeaderSlateBg, Color.White, 10.sp)
  }
}

@Composable
private fun ExcelFrozenDataRow(
  row: BunkerLegComputed,
  plan: BunkerVoyagePlan,
  rowIdx: Int,
  rowCount: Int,
  onUpdatePlan: (BunkerVoyagePlan) -> Unit,
  onInsertAbove: () -> Unit,
  onInsertBelow: () -> Unit,
  onDelete: () -> Unit
) {
  var showRowMenu by remember { mutableStateOf(false) }
  val rowBg = if (row.isOriginRow) Color(0xFFF0F9FF) else if (rowIdx % 2 == 1) CellZebraOdd else Color.White

  Row(
    modifier = Modifier
      .height(DataRowH)
      .testTag("bunker_frozen_row_${row.index}"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // 1. No. (tapping opens quick row actions including delete right on frozen left side)
    Box(
      modifier = Modifier
        .width(WIdx)
        .height(DataRowH)
        .background(rowBg)
        .border(0.5.dp, ExcelBorder)
        .clickable { showRowMenu = true }
        .testTag("bunker_frozen_row_${row.index}_menu"),
      contentAlignment = Alignment.Center
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = if (row.isOriginRow) HeaderRobPrimary else Color(0xFFE2E8F0)
        ) {
          Text(
            text = row.index.toString(),
            color = if (row.isOriginRow) Color.White else ExcelTextDark,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
          )
        }
        Text(
          text = if (row.isOriginRow) "START" else "•••",
          color = if (row.isOriginRow) HeaderRobPrimary else ExcelTextMuted,
          fontSize = 7.5.sp,
          fontWeight = FontWeight.Bold,
          lineHeight = 9.sp
        )
      }
      DropdownMenu(expanded = showRowMenu, onDismissRequest = { showRowMenu = false }) {
        DropdownMenuItem(
          text = { Text(tr("Chèn dòng bên trên", "Insert row above")) },
          leadingIcon = { Icon(Icons.Filled.Add, null) },
          onClick = { showRowMenu = false; onInsertAbove() }
        )
        DropdownMenuItem(
          text = { Text(tr("Chèn dòng bên dưới", "Insert row below")) },
          leadingIcon = { Icon(Icons.Filled.Add, null) },
          onClick = { showRowMenu = false; onInsertBelow() }
        )
        DropdownMenuItem(
          text = { Text(tr("Tự động tính lại FW dòng này", "Auto-compute FW for row")) },
          leadingIcon = { Icon(Icons.Filled.RestartAlt, null) },
          onClick = {
            showRowMenu = false
            val mutable = plan.legs.toMutableList()
            if (rowIdx in mutable.indices) {
              mutable[rowIdx] = mutable[rowIdx].copy(fwArrMt = null, fwDepMt = null)
              onUpdatePlan(plan.copy(legs = mutable))
            }
          }
        )
        if (rowCount > 1) {
          DropdownMenuItem(
            text = { Text(tr("Xóa dòng này", "Delete row"), color = ExcelTextRed) },
            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = ExcelTextRed) },
            onClick = { showRowMenu = false; onDelete() }
          )
        }
      }
    }

    // 2. PORTS OF CALL
    ExcelTextCell(
      value = row.leg.portOrPoint,
      onValueChange = { txt ->
        val mutable = plan.legs.toMutableList()
        if (rowIdx in mutable.indices) {
          mutable[rowIdx] = mutable[rowIdx].copy(portOrPoint = txt)
          onUpdatePlan(plan.copy(legs = mutable))
        }
      },
      width = WPort,
      bg = rowBg,
      placeholder = if (row.isOriginRow) "NOON" else tr("Cảng...", "Port..."),
      testTag = "bunker_leg_${row.index}_point"
    )
  }
}

@Composable
private fun ExcelScrollableDataRow(
  row: BunkerLegComputed,
  plan: BunkerVoyagePlan,
  rowCount: Int,
  onUpdatePlan: (BunkerVoyagePlan) -> Unit,
  onInsertAbove: () -> Unit,
  onInsertBelow: () -> Unit,
  onDelete: () -> Unit
) {
  val leg = row.leg
  val rowIdx = row.index - 1
  var showMenu by remember { mutableStateOf(false) }

  fun updateLeg(transform: (BunkerLeg) -> BunkerLeg) {
    val mutable = plan.legs.toMutableList()
    if (rowIdx in mutable.indices) {
      mutable[rowIdx] = transform(mutable[rowIdx])
      onUpdatePlan(plan.copy(legs = mutable))
    }
  }

  val isBlank = row.isBlankRow
  val showRob = row.isOriginRow || !isBlank
  val inputBg = if (rowIdx % 2 == 1) Color(0xFFFCFDFF) else Color.White

  Row(
    modifier = Modifier
      .height(DataRowH)
      .testTag("bunker_leg_row_${row.index}"),
    verticalAlignment = Alignment.CenterVertically
  ) {

    // 3..15 SEA PASSAGE CONSUMPTIONS (crossed out on Row 1 / origin)
    if (row.isOriginRow) {
      CrossedCell(WNonEca)
      CrossedCell(WEca)
      CrossedCell(WTotalDist)
      CrossedCell(WCond)
      CrossedCell(WSpd)
      CrossedCell(WSteam)
      CrossedCell(WSeaFoRate)
      CrossedCell(WSeaFo)
      CrossedCell(WSeaEcaDo)
      CrossedCell(WSeaDoRate)
      CrossedCell(WSeaDo)
      CrossedCell(WSeaFwRate)
      CrossedCell(WSeaFw)
    } else {
      ExcelNumericCell(
        value = leg.nonEcaNm,
        decimals = 0,
        blankWhenZero = true,
        dashPlaceholder = "-",
        width = WNonEca,
        bg = inputBg,
        textColor = ExcelTextDark,
        onCommit = { v -> updateLeg { it.copy(nonEcaNm = v ?: 0.0) } },
        testTag = "bunker_leg_${row.index}_non_eca"
      )
      ExcelNumericCell(
        value = leg.ecaNm,
        decimals = 0,
        blankWhenZero = true,
        dashPlaceholder = "-",
        width = WEca,
        bg = inputBg,
        textColor = ExcelTextDark,
        onCommit = { v -> updateLeg { it.copy(ecaNm = v ?: 0.0) } },
        testTag = "bunker_leg_${row.index}_eca"
      )
      ExcelComputedCell(
        text = if (row.totalDistNm > 1e-6) "%.0f".format(Locale.US, row.totalDistNm) else "-",
        width = WTotalDist,
        bg = CellComputedTeal,
        textColor = HeaderSeaPrimary
      )
      ExcelLoadConditionCell(
        selected = leg.loadCondition,
        ballastSpeedKn = plan.ballastSpeedKn,
        ballastSeaFoPerDay = plan.ballastSeaFoPerDay,
        ballastSeaDoPerDay = plan.ballastSeaDoPerDay,
        ladenSpeedKn = plan.ladenSpeedKn,
        ladenSeaFoPerDay = plan.ladenSeaFoPerDay,
        ladenSeaDoPerDay = plan.ladenSeaDoPerDay,
        width = WCond,
        onSelect = { chosen ->
          updateLeg {
            when (chosen) {
              BunkerLoadCondition.BALLAST -> it.copy(
                loadCondition = BunkerLoadCondition.BALLAST,
                avgSpeedKn = plan.ballastSpeedKn,
                seaFoPerDay = plan.ballastSeaFoPerDay,
                seaDoPerDay = plan.ballastSeaDoPerDay
              )
              BunkerLoadCondition.LADEN -> it.copy(
                loadCondition = BunkerLoadCondition.LADEN,
                avgSpeedKn = plan.ladenSpeedKn,
                seaFoPerDay = plan.ladenSeaFoPerDay,
                seaDoPerDay = plan.ladenSeaDoPerDay
              )
              null -> it.copy(loadCondition = null)
            }
          }
        },
        testTag = "bunker_leg_${row.index}_cond"
      )
      ExcelNumericCell(
        value = row.avgSpeedKn,
        decimals = 2,
        blankWhenZero = true,
        dashPlaceholder = "-",
        width = WSpd,
        bg = inputBg,
        textColor = ExcelTextBlue,
        onCommit = { v ->
          val newSpd = v ?: 0.0
          updateLeg { current ->
            val expectedCondSpd = when (current.loadCondition) {
              BunkerLoadCondition.BALLAST -> plan.ballastSpeedKn
              BunkerLoadCondition.LADEN -> plan.ladenSpeedKn
              null -> null
            }
            val keepCond = expectedCondSpd != null && abs(newSpd - expectedCondSpd) <= 1e-3
            current.copy(
              avgSpeedKn = newSpd,
              loadCondition = if (keepCond) current.loadCondition else null
            )
          }
        },
        testTag = "bunker_leg_${row.index}_speed"
      )
      ExcelComputedCell(
        text = if (row.steamDays > 1e-6) "%.2f".format(Locale.US, row.steamDays) else "-",
        width = WSteam,
        bg = CellComputedBlue,
        textColor = ExcelTextDark
      )
      ExcelNumericCell(
        value = row.seaFoPerDay,
        decimals = 2,
        blankWhenZero = true,
        dashPlaceholder = "-",
        width = WSeaFoRate,
        bg = inputBg,
        textColor = ExcelTextDark,
        onCommit = { v -> updateLeg { it.copy(seaFoPerDay = v) } },
        testTag = "bunker_leg_${row.index}_sea_fo_rate"
      )
      ExcelComputedCell(
        text = if (row.seaFoCons > 1e-6) "%.0f".format(Locale.US, row.seaFoCons) else "-",
        width = WSeaFo,
        bg = CellComputedTeal,
        textColor = ExcelTextDark
      )
      ExcelComputedCell(
        text = if (row.seaEcaDoCons > 1e-6) "%.2f".format(Locale.US, row.seaEcaDoCons) else "-",
        width = WSeaEcaDo,
        bg = CellComputedTeal,
        textColor = ExcelTextDark
      )
      ExcelNumericCell(
        value = row.seaDoPerDay,
        decimals = 2,
        blankWhenZero = true,
        dashPlaceholder = "-",
        width = WSeaDoRate,
        bg = inputBg,
        textColor = ExcelTextDark,
        onCommit = { v -> updateLeg { it.copy(seaDoPerDay = v) } },
        testTag = "bunker_leg_${row.index}_sea_do_rate"
      )
      ExcelComputedCell(
        text = if (row.seaDoCons > 1e-6) "%.2f".format(Locale.US, row.seaDoCons) else "-",
        width = WSeaDo,
        bg = CellComputedTeal,
        textColor = ExcelTextDark
      )
      ExcelNumericCell(
        value = row.seaFwPerDay,
        decimals = 1,
        blankWhenZero = true,
        dashPlaceholder = "-",
        width = WSeaFwRate,
        bg = inputBg,
        textColor = ExcelTextBlue,
        onCommit = { v -> updateLeg { it.copy(seaFwPerDay = v) } },
        testTag = "bunker_leg_${row.index}_sea_fw_rate"
      )
      ExcelComputedCell(
        text = if (row.seaFwCons > 1e-6) "%.1f".format(Locale.US, row.seaFwCons) else "-",
        width = WSeaFw,
        bg = CellComputedFw,
        textColor = ExcelTextDark,
        testTag = "bunker_leg_${row.index}_sea_fw_total"
      )
    }

    // PORT CONSUMPTIONS (7 cols)
    ExcelNumericCell(
      value = leg.hoursInPort,
      decimals = 0,
      blankWhenZero = !row.isOriginRow && isBlank,
      dashPlaceholder = "-",
      width = WHrs,
      bg = inputBg,
      textColor = ExcelTextBlue,
      onCommit = { v -> updateLeg { it.copy(hoursInPort = v ?: 0.0) } },
      testTag = "bunker_leg_${row.index}_hours"
    )
    ExcelNumericCell(
      value = row.portFoPerDay,
      decimals = 2,
      blankWhenZero = true,
      dashPlaceholder = "-",
      width = WPortFoRate,
      bg = inputBg,
      textColor = ExcelTextDark,
      onCommit = { v -> updateLeg { it.copy(portFoPerDay = v) } },
      testTag = "bunker_leg_${row.index}_port_fo_rate"
    )
    ExcelComputedCell(
      text = if (row.portFoCons > 1e-6) "%.2f".format(Locale.US, row.portFoCons) else "-",
      width = WPortFo,
      bg = CellComputedAmber,
      textColor = ExcelTextDark
    )
    ExcelNumericCell(
      value = row.portDoPerDay,
      decimals = 2,
      blankWhenZero = true,
      dashPlaceholder = "-",
      width = WPortDoRate,
      bg = inputBg,
      textColor = ExcelTextDark,
      onCommit = { v -> updateLeg { it.copy(portDoPerDay = v) } },
      testTag = "bunker_leg_${row.index}_port_do_rate"
    )
    ExcelComputedCell(
      text = if (row.portDoCons > 1e-6) "%.2f".format(Locale.US, row.portDoCons) else "-",
      width = WPortDo,
      bg = CellComputedAmber,
      textColor = ExcelTextDark
    )
    ExcelNumericCell(
      value = row.portFwPerDay,
      decimals = 1,
      blankWhenZero = true,
      dashPlaceholder = "-",
      width = WPortFwRate,
      bg = inputBg,
      textColor = ExcelTextBlue,
      onCommit = { v -> updateLeg { it.copy(portFwPerDay = v) } },
      testTag = "bunker_leg_${row.index}_port_fw_rate"
    )
    ExcelComputedCell(
      text = if (row.portFwCons > 1e-6) "%.1f".format(Locale.US, row.portFwCons) else "-",
      width = WPortFw,
      bg = CellComputedFw,
      textColor = ExcelTextDark,
      testTag = "bunker_leg_${row.index}_port_fw_total"
    )

    // R.O.B. (ARRIVAL & DEPARTURE)
    if (row.isOriginRow) {
      ExcelNumericCell(
        value = plan.startRobFoMt,
        decimals = 2,
        blankWhenZero = false,
        dashPlaceholder = "0.00",
        width = WRarrFo,
        bg = CellStartHighlight,
        textColor = HeaderRobPrimary,
        underlined = true,
        fontSize = 12.sp,
        onCommit = { v -> onUpdatePlan(plan.copy(startRobFoMt = v ?: 0.0)) },
        testTag = "bunker_leg_1_start_rob_fo"
      )
      ExcelNumericCell(
        value = plan.startRobDoMt,
        decimals = 2,
        blankWhenZero = false,
        dashPlaceholder = "0.00",
        width = WRarrDo,
        bg = CellStartHighlight,
        textColor = HeaderRobPrimary,
        underlined = true,
        fontSize = 12.sp,
        onCommit = { v -> onUpdatePlan(plan.copy(startRobDoMt = v ?: 0.0)) },
        testTag = "bunker_leg_1_start_rob_do"
      )
    } else {
      val negArrFo = showRob && row.arrivalRobFo < -1e-6
      val negArrDo = showRob && row.arrivalRobDo < -1e-6
      ExcelComputedCell(
        text = if (showRob) "%.2f".format(Locale.US, row.arrivalRobFo) else "-",
        width = WRarrFo,
        bg = if (negArrFo) CellComputedRose else CellComputedSageArr,
        textColor = if (negArrFo) ExcelTextRed else HeaderRobPrimary,
        fontSize = 12.sp,
        testTag = "bunker_leg_${row.index}_arr_rob_fo"
      )
      ExcelComputedCell(
        text = if (showRob) "%.2f".format(Locale.US, row.arrivalRobDo) else "-",
        width = WRarrDo,
        bg = if (negArrDo) CellComputedRose else CellComputedSageArr,
        textColor = if (negArrDo) ExcelTextRed else HeaderRobPrimary,
        fontSize = 12.sp,
        testTag = "bunker_leg_${row.index}_arr_rob_do"
      )
    }

    val negDepFo = showRob && row.departureRobFo < -1e-6
    val negDepDo = showRob && row.departureRobDo < -1e-6
    ExcelComputedCell(
      text = if (showRob) "%.2f".format(Locale.US, row.departureRobFo) else "-",
      width = WRdepFo,
      bg = if (negDepFo) CellComputedRose else CellComputedSageDep,
      textColor = if (negDepFo) ExcelTextRed else ExcelTextDark,
      underlined = row.isOriginRow,
      fontSize = 12.sp,
      testTag = "bunker_leg_${row.index}_dep_rob_fo"
    )
    ExcelComputedCell(
      text = if (showRob) "%.2f".format(Locale.US, row.departureRobDo) else "-",
      width = WRdepDo,
      bg = if (negDepDo) CellComputedRose else CellComputedSageDep,
      textColor = if (negDepDo) ExcelTextRed else ExcelTextDark,
      underlined = row.isOriginRow,
      fontSize = 12.sp,
      testTag = "bunker_leg_${row.index}_dep_rob_do"
    )

    // SUPPLY (REQUIRED): FO, DO, FW
    ExcelNumericCell(
      value = leg.supplyFoMt,
      decimals = 2,
      blankWhenZero = true,
      dashPlaceholder = "-",
      width = WSupFo,
      bg = inputBg,
      textColor = HeaderSupplyPrimary,
      onCommit = { v -> updateLeg { it.copy(supplyFoMt = v ?: 0.0) } },
      testTag = "bunker_leg_${row.index}_supply_fo"
    )
    ExcelNumericCell(
      value = leg.supplyDoMt,
      decimals = 2,
      blankWhenZero = true,
      dashPlaceholder = "-",
      width = WSupDo,
      bg = inputBg,
      textColor = HeaderSupplyPrimary,
      onCommit = { v -> updateLeg { it.copy(supplyDoMt = v ?: 0.0) } },
      testTag = "bunker_leg_${row.index}_supply_do"
    )
    ExcelNumericCell(
      value = leg.supplyFwMt,
      decimals = 1,
      blankWhenZero = true,
      dashPlaceholder = "-",
      width = WSupFw,
      bg = inputBg,
      textColor = ExcelTextBlue,
      onCommit = { v -> updateLeg { it.copy(supplyFwMt = v ?: 0.0) } },
      testTag = "bunker_leg_${row.index}_supply_fw"
    )

    // FW ROB (ARR / DEP)
    if (row.isOriginRow) {
      ExcelNumericCell(
        value = leg.fwArrMt ?: plan.startFwMt,
        decimals = 1,
        blankWhenZero = false,
        dashPlaceholder = "0.0",
        width = WFwArr,
        bg = CellStartHighlight,
        textColor = HeaderFwPrimary,
        underlined = true,
        onCommit = { v ->
          val fwVal = v ?: 0.0
          val mutable = plan.legs.toMutableList()
          mutable[rowIdx] = mutable[rowIdx].copy(fwArrMt = fwVal)
          onUpdatePlan(plan.copy(startFwMt = fwVal, legs = mutable))
        },
        testTag = "bunker_leg_1_fw_arr"
      )
    } else {
      val negFwArr = showRob && row.fwArrival < -1e-6
      ExcelNumericCell(
        value = leg.fwArrMt ?: row.fwArrival,
        decimals = 1,
        blankWhenZero = false,
        dashPlaceholder = "-",
        width = WFwArr,
        bg = if (negFwArr) CellComputedRose else CellComputedFw,
        textColor = if (negFwArr) ExcelTextRed else ExcelTextDark,
        onCommit = { v -> updateLeg { it.copy(fwArrMt = v) } },
        testTag = "bunker_leg_${row.index}_fw_arr"
      )
    }

    val negFwDep = showRob && row.fwDeparture < -1e-6
    ExcelNumericCell(
      value = leg.fwDepMt ?: row.fwDeparture,
      decimals = 1,
      blankWhenZero = false,
      dashPlaceholder = "-",
      width = WFwDep,
      bg = if (negFwDep) CellComputedRose else if (row.isOriginRow) Color.White else CellComputedFw,
      textColor = if (negFwDep) ExcelTextRed else ExcelTextDark,
      onCommit = { v -> updateLeg { it.copy(fwDepMt = v) } },
      testTag = "bunker_leg_${row.index}_fw_dep"
    )

    // Row menu (48dp touch target)
    Box(
      modifier = Modifier
        .width(WMenu)
        .height(DataRowH)
        .background(Color(0xFFF8FAFC))
        .border(0.5.dp, ExcelBorder),
      contentAlignment = Alignment.Center
    ) {
      IconButton(
        onClick = { showMenu = true },
        modifier = Modifier
          .size(48.dp)
          .testTag("bunker_leg_${row.index}_more")
      ) {
        Icon(
          Icons.Filled.MoreVert,
          contentDescription = tr("Tùy chọn dòng ${row.index}", "Row ${row.index} actions"),
          tint = ExcelTextMuted,
          modifier = Modifier.size(18.dp)
        )
      }
      DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
        DropdownMenuItem(
          text = { Text(tr("Chèn dòng bên trên", "Insert row above")) },
          leadingIcon = { Icon(Icons.Filled.Add, null) },
          onClick = { showMenu = false; onInsertAbove() }
        )
        DropdownMenuItem(
          text = { Text(tr("Chèn dòng bên dưới", "Insert row below")) },
          leadingIcon = { Icon(Icons.Filled.Add, null) },
          onClick = { showMenu = false; onInsertBelow() }
        )
        DropdownMenuItem(
          text = { Text(tr("Tự động tính lại FW dòng này", "Auto-compute FW for row")) },
          leadingIcon = { Icon(Icons.Filled.RestartAlt, null) },
          onClick = {
            showMenu = false
            updateLeg { it.copy(fwArrMt = null, fwDepMt = null) }
          }
        )
        if (rowCount > 1) {
          DropdownMenuItem(
            text = { Text(tr("Xóa dòng này", "Delete row"), color = ExcelTextRed) },
            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = ExcelTextRed) },
            onClick = { showMenu = false; onDelete() }
          )
        }
      }
    }
  }
}

@Composable
private fun ExcelFrozenTotalFooter() {
  Box(
    modifier = Modifier
      .width(WIdx + WPort)
      .height(FooterRowH)
      .background(HeaderSlateBg)
      .border(0.8.dp, HeaderSlateBg)
      .testTag("bunker_frozen_total"),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = "TOTAL",
      color = Color(0xFFFACC15),
      fontSize = 12.sp,
      fontWeight = FontWeight.ExtraBold,
      letterSpacing = 0.8.sp
    )
  }
}

@Composable
private fun ExcelScrollableTotalFooter(summary: BunkerVoyageSummary) {
  Row(
    modifier = Modifier
      .height(FooterRowH)
      .testTag("bunker_total_row"),
    verticalAlignment = Alignment.CenterVertically
  ) {

    FooterNumCell("%.0f".format(Locale.US, summary.totalNonEcaNm), WNonEca, FooterBg, ExcelTextDark)
    FooterNumCell("%.0f".format(Locale.US, summary.totalEcaNm), WEca, FooterBg, ExcelTextDark)
    FooterNumCell("%.0f".format(Locale.US, summary.totalDistanceNm), WTotalDist, HeaderSeaSub, HeaderSeaPrimary)
    FooterNumCell("", WCond, FooterBg, ExcelTextDark)
    FooterNumCell("%.2f".format(Locale.US, summary.avgSpeedKn), WSpd, FooterBg, ExcelTextBlue)
    FooterNumCell("%.2f".format(Locale.US, summary.totalSteamDays), WSteam, CellComputedBlue, ExcelTextDark)
    FooterNumCell("%.2f".format(Locale.US, summary.avgSeaFoPerDay), WSeaFoRate, FooterBg, ExcelTextBlue)
    FooterNumCell("%.0f".format(Locale.US, summary.totalSeaConsFo), WSeaFo, HeaderSeaSub, HeaderSeaPrimary)
    FooterNumCell("%.2f".format(Locale.US, summary.totalSeaEcaDo), WSeaEcaDo, HeaderSeaSub, HeaderSeaPrimary)
    FooterNumCell("%.2f".format(Locale.US, summary.avgSeaDoPerDay), WSeaDoRate, FooterBg, ExcelTextDark)
    FooterNumCell("%.2f".format(Locale.US, summary.totalSeaConsDo), WSeaDo, HeaderSeaSub, HeaderSeaPrimary)
    FooterNumCell("%.1f".format(Locale.US, summary.avgSeaFwPerDay), WSeaFwRate, HeaderFwSub, ExcelTextBlue)
    FooterNumCell("%.1f".format(Locale.US, summary.totalSeaConsFw), WSeaFw, HeaderFwSub, HeaderFwPrimary)

    FooterNumCell("%.0f".format(Locale.US, summary.totalPortHours), WHrs, FooterBg, ExcelTextDark)
    FooterNumCell("%.2f".format(Locale.US, summary.avgPortFoPerDay), WPortFoRate, FooterBg, ExcelTextDark)
    FooterNumCell("%.2f".format(Locale.US, summary.totalPortConsFo), WPortFo, HeaderPortSub, HeaderPortPrimary)
    FooterNumCell("%.2f".format(Locale.US, summary.avgPortDoPerDay), WPortDoRate, FooterBg, ExcelTextDark)
    FooterNumCell("%.2f".format(Locale.US, summary.totalPortConsDo), WPortDo, HeaderPortSub, HeaderPortPrimary)
    FooterNumCell("%.1f".format(Locale.US, summary.avgPortFwPerDay), WPortFwRate, HeaderFwSub, ExcelTextBlue)
    FooterNumCell("%.1f".format(Locale.US, summary.totalPortConsFw), WPortFw, HeaderFwSub, HeaderFwPrimary)

    // R.O.B. footer summary
    val robShortage = summary.minRobFo < -1e-6 || summary.minRobDo < -1e-6
    Box(
      modifier = Modifier
        .width(WRobGroup)
        .height(FooterRowH)
        .background(if (robShortage) CellComputedRose else HeaderRobArrSub)
        .border(0.8.dp, ExcelBorder)
        .padding(horizontal = 10.dp),
      contentAlignment = Alignment.CenterEnd
    ) {
      Text(
        text = "FINAL: FO ${"%.2f".format(Locale.US, summary.finalRobFo)}  |  DO ${"%.2f".format(Locale.US, summary.finalRobDo)}",
        color = if (robShortage) ExcelTextRed else HeaderRobPrimary,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace,
        maxLines = 1
      )
    }

    FooterNumCell("%.0f".format(Locale.US, summary.totalRecvFo), WSupFo, HeaderSupplySub, HeaderSupplyPrimary)
    FooterNumCell("%.0f".format(Locale.US, summary.totalRecvDo), WSupDo, HeaderSupplySub, HeaderSupplyPrimary)
    FooterNumCell("%.1f".format(Locale.US, summary.totalRecvFw), WSupFw, HeaderFwSub, ExcelTextBlue)

    Box(
      modifier = Modifier
        .width(WFwGroup + WMenu)
        .height(FooterRowH)
        .background(if (summary.finalFwMt < -1e-6) CellComputedRose else HeaderFwSub)
        .border(0.8.dp, ExcelBorder),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "FW: ${"%.1f".format(Locale.US, summary.finalFwMt)} MT",
        color = if (summary.finalFwMt < -1e-6) ExcelTextRed else HeaderFwPrimary,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace
      )
    }
  }
}

@Composable
private fun HeaderBox(
  text: String,
  width: Dp,
  height: Dp,
  bg: Color,
  textColor: Color = ExcelTextDark,
  fontSize: TextUnit,
  borderColor: Color = ExcelBorder
) {
  Box(
    modifier = Modifier
      .width(width)
      .height(height)
      .background(bg)
      .border(0.5.dp, borderColor)
      .padding(horizontal = 2.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = text,
      color = textColor,
      fontSize = fontSize,
      lineHeight = (fontSize.value + 2f).sp,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center
    )
  }
}

@Composable
private fun CrossedCell(width: Dp) {
  Box(
    modifier = Modifier
      .width(width)
      .height(DataRowH)
      .background(CellCrossedBg)
      .border(0.5.dp, ExcelBorder)
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val effect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
      drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(4f, 4f),
        end = Offset(size.width - 4f, size.height - 4f),
        strokeWidth = 1.1f,
        pathEffect = effect
      )
      drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(size.width - 4f, 4f),
        end = Offset(4f, size.height - 4f),
        strokeWidth = 1.1f,
        pathEffect = effect
      )
    }
  }
}

@Composable
private fun ExcelTextCell(
  value: String,
  onValueChange: (String) -> Unit,
  width: Dp,
  bg: Color,
  placeholder: String,
  testTag: String
) {
  var text by remember { mutableStateOf(value) }
  LaunchedEffect(value) {
    if (text != value) text = value
  }
  Box(
    modifier = Modifier
      .width(width)
      .height(DataRowH)
      .background(bg)
      .border(0.5.dp, ExcelBorder)
      .padding(horizontal = 6.dp),
    contentAlignment = Alignment.CenterStart
  ) {
    if (text.isEmpty() && placeholder.isNotEmpty()) {
      Text(
        text = placeholder,
        color = ExcelTextMuted.copy(alpha = 0.65f),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1
      )
    }
    BasicTextField(
      value = text,
      onValueChange = {
        text = it
        onValueChange(it)
      },
      singleLine = true,
      textStyle = TextStyle(
        color = ExcelTextDark,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
      ),
      cursorBrush = SolidColor(ExcelTextBlue),
      modifier = Modifier
        .fillMaxWidth()
        .testTag(testTag)
    )
  }
}

@Composable
private fun ExcelNumericCell(
  value: Double,
  decimals: Int,
  blankWhenZero: Boolean,
  dashPlaceholder: String,
  width: Dp,
  bg: Color,
  textColor: Color,
  underlined: Boolean = false,
  fontSize: TextUnit = 11.5.sp,
  onCommit: (Double?) -> Unit,
  testTag: String
) {
  fun fmt(v: Double): String =
    if (blankWhenZero && abs(v) < 1e-6) ""
    else "%.${decimals}f".format(Locale.US, v)

  var text by remember { mutableStateOf(fmt(value)) }
  LaunchedEffect(value, decimals, blankWhenZero) {
    val parsed = text.toDoubleOrNull()
    val formatted = fmt(value)
    if (parsed == null) {
      if (text.isEmpty() && formatted.isNotEmpty()) {
        text = formatted
      }
    } else if (abs(parsed - value) > 1e-4) {
      text = formatted
    }
  }

  Box(
    modifier = Modifier
      .width(width)
      .height(DataRowH)
      .background(bg)
      .border(0.5.dp, ExcelBorder)
  ) {
    // Subtle bottom input cue bar so editable cells stand out cleanly from calculated cells
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(horizontal = 6.dp, vertical = 4.dp)
        .fillMaxWidth()
        .height(1.5.dp)
        .background(CellInputAccentBar.copy(alpha = 0.6f), RoundedCornerShape(1.dp))
    )

    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 5.dp),
      contentAlignment = Alignment.CenterEnd
    ) {
      if (text.isEmpty() && dashPlaceholder.isNotEmpty()) {
        Text(
          text = dashPlaceholder,
          color = ExcelTextMuted.copy(alpha = 0.65f),
          fontSize = fontSize,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      }
      BasicTextField(
        value = text,
        onValueChange = { raw ->
          val norm = raw.replace(',', '.')
          if (norm.isEmpty() || norm.matches(Regex("^\\d*(\\.\\d*)?$"))) {
            text = norm
            onCommit(norm.toDoubleOrNull())
          }
        },
        singleLine = true,
        textStyle = TextStyle(
          color = textColor,
          fontSize = fontSize,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace,
          textAlign = TextAlign.End,
          textDecoration = if (underlined) TextDecoration.Underline else TextDecoration.None
        ),
        cursorBrush = SolidColor(textColor),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
          .fillMaxWidth()
          .clearOnFocus(text) {
            text = ""
          }
          .testTag(testTag)
      )
    }
  }
}

@Composable
private fun ExcelComputedCell(
  text: String,
  width: Dp,
  bg: Color,
  textColor: Color,
  underlined: Boolean = false,
  fontSize: TextUnit = 11.5.sp,
  testTag: String? = null
) {
  val base = Modifier
    .width(width)
    .height(DataRowH)
    .background(bg)
    .border(0.5.dp, ExcelBorder)
    .padding(horizontal = 5.dp)
  Box(
    modifier = if (testTag != null) base.testTag(testTag) else base,
    contentAlignment = Alignment.CenterEnd
  ) {
    Text(
      text = text,
      color = textColor,
      fontSize = fontSize,
      fontWeight = FontWeight.ExtraBold,
      fontFamily = FontFamily.Monospace,
      textAlign = TextAlign.End,
      textDecoration = if (underlined) TextDecoration.Underline else TextDecoration.None,
      maxLines = 1,
      overflow = TextOverflow.Clip
    )
  }
}

@Composable
private fun ExcelLoadConditionCell(
  selected: BunkerLoadCondition?,
  ballastSpeedKn: Double,
  ballastSeaFoPerDay: Double,
  ballastSeaDoPerDay: Double,
  ladenSpeedKn: Double,
  ladenSeaFoPerDay: Double,
  ladenSeaDoPerDay: Double,
  width: Dp,
  onSelect: (BunkerLoadCondition?) -> Unit,
  testTag: String
) {
  var expanded by remember { mutableStateOf(false) }

  val pillBg = when (selected) {
    BunkerLoadCondition.BALLAST -> Color(0xFFDBEAFE)
    BunkerLoadCondition.LADEN -> Color(0xFFDCFCE7)
    null -> Color(0xFFF8FAFC)
  }
  val pillBorder = when (selected) {
    BunkerLoadCondition.BALLAST -> Color(0xFF60A5FA)
    BunkerLoadCondition.LADEN -> Color(0xFF4ADE80)
    null -> Color(0xFFCBD5E1)
  }
  val labelText = when (selected) {
    BunkerLoadCondition.BALLAST -> "Ballast"
    BunkerLoadCondition.LADEN -> "Laden"
    null -> "L / B"
  }
  val textColor = when (selected) {
    BunkerLoadCondition.BALLAST -> ExcelTextBlue
    BunkerLoadCondition.LADEN -> Color(0xFF15803D)
    null -> ExcelTextMuted
  }

  Box(
    modifier = Modifier
      .width(width)
      .height(DataRowH)
      .background(Color.White)
      .border(0.5.dp, ExcelBorder)
      .clickable { expanded = true }
      .padding(horizontal = 4.dp)
      .testTag(testTag),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = pillBg,
      border = BorderStroke(1.dp, pillBorder)
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Text(
          text = labelText,
          color = textColor,
          fontSize = 10.5.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          overflow = TextOverflow.Clip
        )
        Icon(
          imageVector = Icons.Filled.ArrowDropDown,
          contentDescription = tr("Chọn Laden hoặc Ballast", "Select Laden or Ballast"),
          tint = textColor,
          modifier = Modifier.size(13.dp)
        )
      }
    }

    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      DropdownMenuItem(
        text = {
          Text(
            text = "Ballast (${"%.2f".format(Locale.US, ballastSpeedKn)} kn • FO ${"%.1f".format(Locale.US, ballastSeaFoPerDay)} • DO ${"%.2f".format(Locale.US, ballastSeaDoPerDay)})",
            fontWeight = FontWeight.Bold,
            color = ExcelTextBlue
          )
        },
        onClick = {
          expanded = false
          onSelect(BunkerLoadCondition.BALLAST)
        }
      )
      DropdownMenuItem(
        text = {
          Text(
            text = "Laden (${"%.2f".format(Locale.US, ladenSpeedKn)} kn • FO ${"%.1f".format(Locale.US, ladenSeaFoPerDay)} • DO ${"%.2f".format(Locale.US, ladenSeaDoPerDay)})",
            fontWeight = FontWeight.Bold,
            color = Color(0xFF15803D)
          )
        },
        onClick = {
          expanded = false
          onSelect(BunkerLoadCondition.LADEN)
        }
      )
      if (selected != null) {
        DropdownMenuItem(
          text = { Text(tr("Bỏ chọn (tự nhập)", "Clear (manual speed)"), color = ExcelTextMuted) },
          onClick = {
            expanded = false
            onSelect(null)
          }
        )
      }
    }
  }
}

@Composable
private fun FooterNumCell(
  text: String,
  width: Dp,
  bg: Color,
  textColor: Color
) {
  Box(
    modifier = Modifier
      .width(width)
      .height(FooterRowH)
      .background(bg)
      .border(0.6.dp, ExcelBorder)
      .padding(horizontal = 5.dp),
    contentAlignment = Alignment.CenterEnd
  ) {
    Text(
      text = text,
      color = textColor,
      fontSize = 11.sp,
      fontWeight = FontWeight.ExtraBold,
      fontFamily = FontFamily.Monospace,
      maxLines = 1
    )
  }
}

internal fun formatBlankIfZero(value: Double): String {
  if (abs(value) < 1e-6) return ""
  return BigDecimal.valueOf(value)
    .setScale(3, RoundingMode.HALF_UP)
    .stripTrailingZeros()
    .toPlainString()
}
