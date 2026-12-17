package com.example.ui.trimming

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.TrimmingCalculator
import com.example.model.HoldTableEffect
import com.example.model.HoldTrimSpec
import com.example.model.LongitudinalSignMode
import com.example.model.TrimHydroRow
import com.example.model.TrimTableDraftRow
import com.example.model.TrimmingProject
import com.example.model.Vessel
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrimTableTabContent(
  project: TrimmingProject,
  onUpdateProject: (TrimmingProject) -> Unit,
  onOpenVesselPicker: () -> Unit,
  onSaveXlsx: () -> Unit,
  onShareXlsx: () -> Unit,
  onImportExcel: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val holds = remember(project.holds) { project.holds.sortedBy { it.holdNo } }
  val tableRows = remember(project.trimTableRows) { project.trimTableRows.sortedBy { it.draftMeters } }

  var editingCell by remember { mutableStateOf<Pair<Double, Int>?>(null) } // draftMeters to holdNo
  var editingRowDraft by remember { mutableStateOf<TrimTableDraftRow?>(null) }
  var showAddDraftRowDialog by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Vessel Header + Cargo Holds Removable Chips
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Filled.DirectionsBoat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
              Text(project.vesselName.ifBlank { project.displayTitle }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = "${holds.size} ${tr("hầm", "holds")} • ${tableRows.size} ${tr("mốc mớn Bảng Trim", "Trimming Table draft rows")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          FilledTonalButton(
            onClick = onOpenVesselPicker,
            modifier = Modifier.height(42.dp).testTag("trim_table_vessels_btn"),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
          ) {
            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("Tàu", "Vessels"))
          }
        }

        Text(
          text = tr("Các hầm hàng (chạm × để xóa):", "Cargo Holds (tap × to remove):"),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CargoHoldsChipFlow(
          holds = holds,
          onRemoveHold = { holdNo ->
            if (holds.size <= 1) {
              onShowMessage(str(lang, "Cần ít nhất 1 hầm hàng.", "At least 1 cargo hold is required."))
            } else {
              val nextHolds = holds.filterNot { it.holdNo == holdNo }
              val nextSelected = project.selectedHoldNos.filter { it != holdNo }
              val nextRows = tableRows.map { r -> r.copy(holdEffects = r.holdEffects - holdNo) }
              onUpdateProject(project.copy(holds = nextHolds, selectedHoldNos = nextSelected, trimTableRows = nextRows))
            }
          },
          onAddHold = {
            val nextNo = (holds.maxOfOrNull { it.holdNo } ?: 0) + 1
            val newHold = HoldTrimSpec(holdNo = nextNo, name = "CH $nextNo", lcgInput = -20.0)
            val nextRows = tableRows.map { r ->
              r.copy(holdEffects = r.holdEffects + (nextNo to HoldTableEffect(0.0, 0.0)))
            }
            onUpdateProject(project.copy(holds = holds + newHold, trimTableRows = nextRows))
          }
        )
      }
    }

    // 2. Excel Import / Export (.xlsx) Card
    ExcelImportExportCard(
      title = tr("Nhập / Xuất Excel (.xlsx)", "Excel Import / Export (.xlsx)"),
      subtitle = tr(
        "Xuất mẫu .xlsx để chỉnh sửa nhanh trên máy tính hoặc nhập bảng từ Excel / CSV.",
        "Export an .xlsx template to edit quickly in desktop Excel, then import the updated sheet back."
      ),
      importButtonLabel = tr("Nhập Bảng Trim từ Excel (.xlsx / .csv)", "Import Table from Excel (.xlsx / .csv)"),
      onSaveXlsx = onSaveXlsx,
      onShareXlsx = onShareXlsx,
      onImportExcel = onImportExcel,
      testTagPrefix = "trim_table"
    )

    // 3. Action Row: [+ Add Draft Row] [Restore Sample]
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      Button(
        onClick = { showAddDraftRowDialog = true },
        modifier = Modifier.weight(1f).height(46.dp).testTag("trim_table_add_row_btn"),
        shape = RoundedCornerShape(24.dp)
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("Thêm mốc mớn", "Add Draft Row"), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      OutlinedButton(
        onClick = {
          val sample = TrimmingProject.mpFortuneSampleTrimTable()
          onUpdateProject(project.copy(trimTableRows = sample))
          onShowMessage(str(lang, "Đã khôi phục Bảng Trim mẫu!", "Restored sample Trimming Table!"))
        },
        modifier = Modifier.weight(1f).height(46.dp).testTag("trim_table_restore_sample_btn"),
        shape = RoundedCornerShape(24.dp)
      ) {
        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("Khôi phục mẫu", "Restore Sample"), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }

    Text(
      text = tr(
        "Đơn vị: Biến thiên mớn Mũi (F) & Lái (A) tính bằng cm mỗi 100 MT hàng xếp. Chạm từng ô để sửa nhanh, hoặc chạm cột Mớn để sửa cả hàng.",
        "Units: Fore (F) & Aft (A) draft changes in cm per 100 MT loaded. Tap any cell to quick-edit, or tap Draft column to edit the entire row."
      ),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    // 4. Draft-indexed Horizontal Scrollable Trimming Table
    if (tableRows.isEmpty()) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(tr("Chưa có mốc mớn Bảng Trim", "No Trimming Table rows yet"), fontWeight = FontWeight.Bold)
          Text(
            tr("Thêm mốc mớn, nhập Excel hoặc vào tab Thủy tĩnh để tự tạo Bảng Trim.", "Add a draft row, import Excel, or generate from Hydrostatics."),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
          )
        }
      }
    } else {
      val scrollState = rememberScrollState()
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
      ) {
        Column(modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState)) {
          // Header
          Row(
            modifier = Modifier
              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              "Draft (m)",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.width(84.dp)
            )
            holds.forEach { h ->
              Column(modifier = Modifier.width(122.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("CH ${h.holdNo}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("(F / A cm)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }

          tableRows.forEach { row ->
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier
                  .width(84.dp)
                  .clickable { editingRowDraft = row }
              ) {
                Text(
                  text = "%.2f".format(row.draftMeters),
                  style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                )
              }
              holds.forEach { h ->
                val eff = row.holdEffects[h.holdNo] ?: HoldTableEffect(h.fwdEffectPer100MtCm, h.aftEffectPer100MtCm)
                Column(
                  modifier = Modifier
                    .width(122.dp)
                    .clickable { editingCell = row.draftMeters to h.holdNo }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Text(
                    text = "F ${"%+.2f".format(eff.fwdCmPer100Mt)}",
                    style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                  )
                  Text(
                    text = "A ${"%+.2f".format(eff.aftCmPer100Mt)}",
                    style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.secondary
                  )
                }
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
          }
        }
      }
    }
  }

  // Quick Edit Single Cell (Draft, HoldNo)
  editingCell?.let { (draftM, holdNo) ->
    val targetRow = tableRows.firstOrNull { abs(it.draftMeters - draftM) < 1e-4 }
    val curEff = targetRow?.holdEffects?.get(holdNo) ?: HoldTableEffect()
    var fwdStr by remember(draftM, holdNo) { mutableStateOf(fmtTrimNum(curEff.fwdCmPer100Mt, 2)) }
    var aftStr by remember(draftM, holdNo) { mutableStateOf(fmtTrimNum(curEff.aftCmPer100Mt, 2)) }
    AlertDialog(
      onDismissRequest = { editingCell = null },
      title = { Text("Draft ${"%.2f".format(draftM)} m • CH $holdNo") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(value = fwdStr, onValueChange = { fwdStr = it }, label = "Fore F (cm / 100 MT)", suffix = "cm", modifier = Modifier.fillMaxWidth())
          NumericInputField(value = aftStr, onValueChange = { aftStr = it }, label = "Aft A (cm / 100 MT)", suffix = "cm", modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          val f = fwdStr.toDoubleOrNull() ?: curEff.fwdCmPer100Mt
          val a = aftStr.toDoubleOrNull() ?: curEff.aftCmPer100Mt
          val nextRows = tableRows.map { r ->
            if (abs(r.draftMeters - draftM) < 1e-4) {
              r.copy(holdEffects = r.holdEffects + (holdNo to HoldTableEffect(f, a)))
            } else r
          }
          onUpdateProject(project.copy(trimTableRows = nextRows))
          editingCell = null
        }) { Text(tr("Lưu", "Save")) }
      },
      dismissButton = { TextButton(onClick = { editingCell = null }) { Text(tr("Hủy", "Cancel")) } }
    )
  }

  // Edit / Delete Entire Draft Row
  editingRowDraft?.let { row ->
    var draftStr by remember(row) { mutableStateOf(fmtTrimNum(row.draftMeters, 2)) }
    val fwdMap = remember(row) {
      mutableStateMapOf<Int, String>().apply {
        holds.forEach { h -> put(h.holdNo, fmtTrimNum(row.holdEffects[h.holdNo]?.fwdCmPer100Mt ?: 0.0, 2)) }
      }
    }
    val aftMap = remember(row) {
      mutableStateMapOf<Int, String>().apply {
        holds.forEach { h -> put(h.holdNo, fmtTrimNum(row.holdEffects[h.holdNo]?.aftCmPer100Mt ?: 0.0, 2)) }
      }
    }
    AlertDialog(
      onDismissRequest = { editingRowDraft = null },
      title = { Text(tr("Sửa hàng mớn ${"%.2f".format(row.draftMeters)} m", "Edit Row ${"%.2f".format(row.draftMeters)} m")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(value = draftStr, onValueChange = { draftStr = it }, label = "Draft (m)", suffix = "m", modifier = Modifier.fillMaxWidth())
          holds.forEach { h ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              NumericInputField(
                value = fwdMap[h.holdNo] ?: "0",
                onValueChange = { fwdMap[h.holdNo] = it },
                label = "CH${h.holdNo} F",
                modifier = Modifier.weight(1f)
              )
              NumericInputField(
                value = aftMap[h.holdNo] ?: "0",
                onValueChange = { aftMap[h.holdNo] = it },
                label = "CH${h.holdNo} A",
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (tableRows.size > 1) {
            TextButton(onClick = {
              onUpdateProject(project.copy(trimTableRows = tableRows.filterNot { abs(it.draftMeters - row.draftMeters) < 1e-4 }))
              editingRowDraft = null
            }) { Text(tr("Xóa", "Delete"), color = MaterialTheme.colorScheme.error) }
          }
          Button(onClick = {
            val newD = draftStr.toDoubleOrNull() ?: row.draftMeters
            val eff = holds.associate { h ->
              val f = fwdMap[h.holdNo]?.toDoubleOrNull() ?: 0.0
              val a = aftMap[h.holdNo]?.toDoubleOrNull() ?: 0.0
              h.holdNo to HoldTableEffect(f, a)
            }
            val updated = (tableRows.filterNot { abs(it.draftMeters - row.draftMeters) < 1e-4 } + TrimTableDraftRow(newD, eff))
              .sortedBy { it.draftMeters }
            onUpdateProject(project.copy(trimTableRows = updated))
            editingRowDraft = null
          }) { Text(tr("Lưu", "Save")) }
        }
      },
      dismissButton = { TextButton(onClick = { editingRowDraft = null }) { Text(tr("Hủy", "Cancel")) } }
    )
  }

  // Add New Draft Row Dialog
  if (showAddDraftRowDialog) {
    val suggested = (tableRows.lastOrNull()?.draftMeters ?: 6.0) + 1.0
    var draftStr by remember { mutableStateOf(fmtTrimNum(suggested, 2)) }
    AlertDialog(
      onDismissRequest = { showAddDraftRowDialog = false },
      title = { Text(tr("Thêm mốc mớn Bảng Trim", "Add Trimming Table Row")) },
      text = {
        NumericInputField(value = draftStr, onValueChange = { draftStr = it }, label = "Draft (m)", suffix = "m", modifier = Modifier.fillMaxWidth())
      },
      confirmButton = {
        Button(onClick = {
          val d = draftStr.toDoubleOrNull() ?: suggested
          val baseEffects = holds.associate { h ->
            val interp = TrimmingCalculator.interpolateTrimTableEffects(
              tableRows, h.holdNo, d, HoldTableEffect(h.fwdEffectPer100MtCm, h.aftEffectPer100MtCm)
            )
            h.holdNo to interp
          }
          val next = (tableRows.filterNot { abs(it.draftMeters - d) < 1e-4 } + TrimTableDraftRow(d, baseEffects))
            .sortedBy { it.draftMeters }
          onUpdateProject(project.copy(trimTableRows = next))
          showAddDraftRowDialog = false
        }) { Text(tr("Thêm", "Add")) }
      },
      dismissButton = { TextButton(onClick = { showAddDraftRowDialog = false }) { Text(tr("Hủy", "Cancel")) } }
    )
  }
}

@Composable
internal fun TrimHydrostaticTabContent(
  project: TrimmingProject,
  linkedVessel: Vessel? = null,
  onSyncFromShipData: (() -> Unit)? = null,
  onEditShipData: ((Vessel) -> Unit)? = null,
  onUpdateProject: (TrimmingProject) -> Unit,
  onOpenVesselPicker: () -> Unit,
  onSaveXlsx: () -> Unit,
  onShareXlsx: () -> Unit,
  onImportExcel: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val hydroRows = remember(project.hydroRows) { project.hydroRows.sortedBy { it.draftMeters } }
  val signLabel = signModeDescription(project.lcfSignModeEnum, lang)

  var showEditParticularsDialog by remember { mutableStateOf(false) }
  var editingHydroRow by remember { mutableStateOf<TrimHydroRow?>(null) }
  var showAddHydroDialog by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Vessel Summary
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Filled.DirectionsBoat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
              Text(project.vesselName.ifBlank { project.displayTitle }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = "${hydroRows.size} ${tr("mốc thủy tĩnh", "hydrostatic draft rows")} • LBP ${"%.2f".format(project.lbp)} m",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          FilledTonalButton(
            onClick = onOpenVesselPicker,
            modifier = Modifier.height(42.dp).testTag("trim_hydro_vessels_btn"),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
          ) {
            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("Tàu", "Vessels"))
          }
        }

        ShipDataSyncBanner(
          linkedVessel = linkedVessel,
          detailText = if (linkedVessel != null) {
            tr(
              "Đang lấy trực tiếp bảng Thủy tĩnh từ Ship Data (${linkedVessel.hydrostaticRows.size} mốc). Sửa/nhập Excel ở đây sẽ tự đồng bộ lại vào Ship Data.",
              "Linked directly to Ship Data Hydrostatic Table (${linkedVessel.hydrostaticRows.size} rows). Edits or Excel imports sync automatically with Ship Data."
            )
          } else {
            tr(
              "Chưa gắn file Ship Data. Bấm 'Tàu' để chọn tàu dùng chung bảng Thủy tĩnh, tránh nhập lại.",
              "Not linked to a Ship Data file yet. Tap 'Vessels' to share the Hydrostatic table from Ship Data."
            )
          },
          onSyncFromShipData = onSyncFromShipData,
          onEditShipData = if (linkedVessel != null && onEditShipData != null) {
            { onEditShipData(linkedVessel) }
          } else null,
          onOpenVesselPicker = onOpenVesselPicker
        )
      }
    }

    // 2. Hydrostatic Excel Import / Export (.xlsx)
    ExcelImportExportCard(
      title = tr("Nhập / Xuất Thủy tĩnh (.xlsx)", "Hydrostatic Excel Import / Export (.xlsx)"),
      subtitle = tr(
        "Xuất mẫu .xlsx hoặc nhập bảng Excel / CSV có các cột Draft, TPC, MTC (hoặc MCTC) và LCF.",
        "Export an .xlsx template or import an external Excel / CSV table with Draft, TPC, MTC (or MCTC), and LCF columns."
      ),
      importButtonLabel = tr("Nhập Thủy tĩnh từ Excel (.xlsx / .csv)", "Import Hydrostatics from Excel (.xlsx / .csv)"),
      onSaveXlsx = onSaveXlsx,
      onShareXlsx = onShareXlsx,
      onImportExcel = onImportExcel,
      testTagPrefix = "trim_hydro"
    )

    // 3. Hydrostatic Table Particulars Card
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(tr("Thông số Bảng Thủy tĩnh", "Hydrostatic Table Particulars"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = "LBP: ${"%.2f".format(project.lbp)} m • $signLabel",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = tr("Giá trị TPC & MTC theo nước biển chuẩn ρ = ${"%.3f".format(project.stdDensity)} t/m³", "TPC & MTC values are at standard Seawater ρ = ${"%.3f".format(project.stdDensity)} t/m³"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary
          )
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
          onClick = { showEditParticularsDialog = true },
          modifier = Modifier.height(42.dp).testTag("trim_hydro_edit_ref_btn"),
          shape = RoundedCornerShape(20.dp),
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
          )
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(tr("LBP / Quy ước", "Edit LBP / Ref"))
        }
      }
    }

    // 4. [+ Add Hydro Row] [Restore Presets] & Prominent Generate Trimming Table CTA
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      Button(
        onClick = { showAddHydroDialog = true },
        modifier = Modifier.weight(1f).height(46.dp).testTag("trim_hydro_add_row_btn"),
        shape = RoundedCornerShape(24.dp)
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("Thêm mốc mớn", "Add Hydro Row"), maxLines = 1)
      }
      OutlinedButton(
        onClick = {
          onUpdateProject(
            project.copy(
              hydroRows = TrimmingProject.mpFortuneHydroRowsPlusFwd(),
              lcfSignMode = LongitudinalSignMode.MIDSHIP_PLUS_FWD.code,
              lcgSignMode = LongitudinalSignMode.MIDSHIP_PLUS_FWD.code,
              lbp = 160.50
            )
          )
          onShowMessage(str(lang, "Đã khôi phục Thủy tĩnh mẫu MP Fortune!", "Restored preset Hydrostatics!"))
        },
        modifier = Modifier.weight(1f).height(46.dp).testTag("trim_hydro_restore_btn"),
        shape = RoundedCornerShape(24.dp)
      ) {
        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("Khôi phục mẫu", "Restore Presets"), maxLines = 1)
      }
    }

    FilledTonalButton(
      onClick = {
        val populated = TrimmingCalculator.populateTableFromHydrostatics(project)
        onUpdateProject(populated)
        onShowMessage(
          str(
            lang,
            "Đã tạo Bảng Trim (${populated.trimTableRows.size} mốc mớn) từ Thủy tĩnh & LCG!",
            "Generated Trimming Table (${populated.trimTableRows.size} rows) from Hydrostatics & LCGs!"
          )
        )
      },
      modifier = Modifier.fillMaxWidth().height(54.dp).testTag("trim_hydro_generate_table_btn"),
      shape = RoundedCornerShape(26.dp),
      colors = ButtonDefaults.filledTonalButtonColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
      )
    ) {
      Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(20.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = tr("Tạo Bảng Trim từ Thủy tĩnh & LCG", "Generate Trimming Table from Hydrostatics & LCGs"),
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center
      )
    }

    Text(
      text = tr(
        "Chạm vào bất kỳ dòng mớn nào để sửa TPC (t/cm), MTC (t·m/cm) và LCF ($signLabel).",
        "Tap any draft row to edit TPC (t/cm), MTC (t·m/cm), and LCF ($signLabel)."
      ),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    // 5. Hydrostatic Rows List
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
          Text("Draft (m)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
          Text("TPC (t/cm)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
          Text("MTC (t·m/cm)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
          Text("LCF (m)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
        }
        hydroRows.forEach { r ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { editingHydroRow = r }
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("%.2f".format(r.draftMeters), style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.9f))
            Text("%.2f".format(r.tpc), style = MonoNumericStyles.ValueMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            Text("%.1f".format(r.mtc), style = MonoNumericStyles.ValueMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
            Text("%+.2f".format(r.lcfInput), style = MonoNumericStyles.ValueMedium, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
        }
      }
    }
  }

  // Edit LBP & Sign Convention Dialog
  if (showEditParticularsDialog) {
    EditLbpAndSignDialog(
      project = project,
      onDismiss = { showEditParticularsDialog = false },
      onConfirm = { newLbp, newStdRho, newMode ->
        val updated = convertSignConvention(project.copy(lbp = newLbp, stdDensity = newStdRho), newMode)
        onUpdateProject(updated)
        showEditParticularsDialog = false
      }
    )
  }

  // Edit / Add Hydro Row Dialog
  editingHydroRow?.let { row ->
    HydroRowEditDialog(
      initial = row,
      canDelete = hydroRows.size > 1,
      onDismiss = { editingHydroRow = null },
      onDelete = {
        onUpdateProject(project.copy(hydroRows = hydroRows.filterNot { abs(it.draftMeters - row.draftMeters) < 1e-4 }))
        editingHydroRow = null
      },
      onSave = { updated ->
        val next = (hydroRows.filterNot { abs(it.draftMeters - row.draftMeters) < 1e-4 } + updated).sortedBy { it.draftMeters }
        onUpdateProject(project.copy(hydroRows = next))
        editingHydroRow = null
      }
    )
  }
  if (showAddHydroDialog) {
    val last = hydroRows.lastOrNull() ?: TrimHydroRow(draftMeters = 6.0, tpc = 38.0, mtc = 460.0, lcfInput = 0.0)
    HydroRowEditDialog(
      initial = last.copy(draftMeters = last.draftMeters + 1.0),
      canDelete = false,
      onDismiss = { showAddHydroDialog = false },
      onDelete = {},
      onSave = { added ->
        val next = (hydroRows.filterNot { abs(it.draftMeters - added.draftMeters) < 1e-4 } + added).sortedBy { it.draftMeters }
        onUpdateProject(project.copy(hydroRows = next))
        showAddHydroDialog = false
      }
    )
  }
}

@Composable
internal fun TrimHoldLcgTabContent(
  project: TrimmingProject,
  linkedVessel: Vessel? = null,
  onSyncFromShipData: (() -> Unit)? = null,
  onEditShipData: ((Vessel) -> Unit)? = null,
  onUpdateProject: (TrimmingProject) -> Unit,
  onOpenVesselPicker: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val lang = LocalAppLanguage.current
  val holds = remember(project.holds) { project.holds.sortedBy { it.holdNo } }
  val signLabel = signModeDescription(project.lcgSignModeEnum, lang)

  var showConventionDialog by remember { mutableStateOf(false) }
  var showEditAllDialog by remember { mutableStateOf(false) }
  var editingHold by remember { mutableStateOf<HoldTrimSpec?>(null) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Vessel Bar + Cargo Hold Chips
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Filled.DirectionsBoat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
              Text(project.vesselName.ifBlank { project.displayTitle }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = "${holds.size} ${tr("hầm", "holds")} • LCG Sign: $signLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          FilledTonalButton(
            onClick = onOpenVesselPicker,
            modifier = Modifier.height(42.dp).testTag("trim_lcg_vessels_btn"),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
          ) {
            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("Tàu", "Vessels"))
          }
        }

        ShipDataSyncBanner(
          linkedVessel = linkedVessel,
          detailText = if (linkedVessel != null) {
            tr(
              "LCG hầm, Grain, Bale, diện tích & sức chịu đáy lấy từ Ship Data: ${linkedVessel.name}. Sửa LCG ở đây tự cập nhật Ship Data.",
              "Hold LCG, Grain, Bale, tanktop area & strength are synced with Ship Data: ${linkedVessel.name}."
            )
          } else {
            tr(
              "Chưa gắn file Ship Data. Bấm 'Tàu' để nạp trực tiếp LCG hầm từ hồ sơ tàu.",
              "Not linked to a Ship Data file yet. Tap 'Vessels' to load Hold LCGs from Ship Data."
            )
          },
          onSyncFromShipData = onSyncFromShipData,
          onEditShipData = if (linkedVessel != null && onEditShipData != null) {
            { onEditShipData(linkedVessel) }
          } else null,
          onOpenVesselPicker = onOpenVesselPicker
        )

        Text(
          text = tr("Các hầm hàng (chạm × để xóa):", "Cargo Holds (tap × to remove):"),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CargoHoldsChipFlow(
          holds = holds,
          onRemoveHold = { holdNo ->
            if (holds.size <= 1) {
              onShowMessage(str(lang, "Cần ít nhất 1 hầm hàng.", "At least 1 cargo hold is required."))
            } else {
              onUpdateProject(
                project.copy(
                  holds = holds.filterNot { it.holdNo == holdNo },
                  selectedHoldNos = project.selectedHoldNos.filter { it != holdNo }
                )
              )
            }
          },
          onAddHold = {
            val nextNo = (holds.maxOfOrNull { it.holdNo } ?: 0) + 1
            onUpdateProject(project.copy(holds = holds + HoldTrimSpec(holdNo = nextNo, name = "CH $nextNo", lcgInput = -20.0)))
          }
        )
      }
    }

    // 2. Hold LCG Reference Convention Card
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(tr("Quy ước gốc tọa độ LCG hầm", "Hold LCG Reference Convention"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = "$signLabel • LBP ${"%.2f".format(project.lbp)} m",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
          onClick = { showConventionDialog = true },
          modifier = Modifier.height(42.dp).testTag("trim_lcg_convention_btn"),
          shape = RoundedCornerShape(20.dp),
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
          )
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(tr("Quy ước", "Convention"))
        }
      }
    }

    // 3. [Edit All LCGs] [Restore Presets]
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      Button(
        onClick = { showEditAllDialog = true },
        modifier = Modifier.weight(1f).height(46.dp).testTag("trim_lcg_edit_all_btn"),
        shape = RoundedCornerShape(24.dp)
      ) {
        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("Sửa tất cả LCG", "Edit All LCGs"), maxLines = 1)
      }
      OutlinedButton(
        onClick = {
          onUpdateProject(
            project.copy(
              holds = TrimmingProject.mpFortuneFiveHoldsPlusFwd(),
              lcfSignMode = LongitudinalSignMode.MIDSHIP_PLUS_FWD.code,
              lcgSignMode = LongitudinalSignMode.MIDSHIP_PLUS_FWD.code,
              lbp = 160.50
            )
          )
          onShowMessage(str(lang, "Đã khôi phục LCG các hầm mẫu MP Fortune!", "Restored Hold LCG presets!"))
        },
        modifier = Modifier.weight(1f).height(46.dp).testTag("trim_lcg_restore_btn"),
        shape = RoundedCornerShape(24.dp)
      ) {
        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("Khôi phục mẫu", "Restore Presets"), maxLines = 1)
      }
    }

    Text(
      text = tr(
        "Chạm vào bất kỳ dòng hầm nào để sửa LCG, hoặc bấm 'Sửa tất cả LCG' để nhập nhanh hàng loạt.",
        "Tap any hold row to edit its LCG, or tap 'Edit All LCGs' for rapid batch entry."
      ),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    // 4. Cargo Hold LCG Table
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
          Text("Cargo Hold", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
          Text("Position", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
          Text("LCG (m)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
        }
        holds.forEach { h ->
          val aftPos = TrimmingCalculator.toAftPositiveFromMidship(h.lcgInput, project.lbp, project.lcgSignModeEnum)
          val posText = when {
            project.lcgSignModeEnum == LongitudinalSignMode.FROM_AP -> "${"%.2f".format(h.lcgInput)} m from AP"
            aftPos < -0.05 -> "${"%.2f".format(abs(aftPos))} m Fwd of ⊗"
            aftPos > 0.05 -> "${"%.2f".format(abs(aftPos))} m Aft of ⊗"
            else -> "At Midships ⊗"
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { editingHold = h }
              .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(h.shortLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
            Text(posText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.3f))
            Text(
              text = "%+.2f m".format(h.lcgInput),
              style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.secondary,
              textAlign = TextAlign.End,
              modifier = Modifier.weight(0.9f)
            )
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
        }
      }
    }
  }

  // Convention Picker Dialog
  if (showConventionDialog) {
    EditLbpAndSignDialog(
      project = project,
      onDismiss = { showConventionDialog = false },
      onConfirm = { newLbp, newStdRho, newMode ->
        val updated = convertSignConvention(project.copy(lbp = newLbp, stdDensity = newStdRho), newMode)
        onUpdateProject(updated)
        showConventionDialog = false
      }
    )
  }

  // Single Hold LCG Edit
  editingHold?.let { h ->
    var lcgStr by remember(h) { mutableStateOf(fmtTrimNum(h.lcgInput, 2)) }
    AlertDialog(
      onDismissRequest = { editingHold = null },
      title = { Text("${h.shortLabel} • LCG (m)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(signLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          NumericInputField(value = lcgStr, onValueChange = { lcgStr = it }, label = "LCG (m)", suffix = "m", modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          val v = lcgStr.toDoubleOrNull() ?: h.lcgInput
          onUpdateProject(project.copy(holds = holds.map { if (it.holdNo == h.holdNo) it.copy(lcgInput = v) else it }))
          editingHold = null
        }) { Text(tr("Lưu", "Save")) }
      },
      dismissButton = { TextButton(onClick = { editingHold = null }) { Text(tr("Hủy", "Cancel")) } }
    )
  }

  // Batch Edit All LCGs
  if (showEditAllDialog) {
    val lcgBuffers = remember(holds) {
      mutableStateMapOf<Int, String>().apply {
        holds.forEach { put(it.holdNo, fmtTrimNum(it.lcgInput, 2)) }
      }
    }
    AlertDialog(
      onDismissRequest = { showEditAllDialog = false },
      title = { Text(tr("Sửa nhanh tất cả LCG", "Edit All Hold LCGs")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(signLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          holds.forEach { h ->
            NumericInputField(
              value = lcgBuffers[h.holdNo] ?: "0",
              onValueChange = { lcgBuffers[h.holdNo] = it },
              label = "${h.shortLabel} LCG",
              suffix = "m",
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          val nextHolds = holds.map { h ->
            val v = lcgBuffers[h.holdNo]?.toDoubleOrNull() ?: h.lcgInput
            h.copy(lcgInput = v)
          }
          onUpdateProject(project.copy(holds = nextHolds))
          showEditAllDialog = false
        }) { Text(tr("Lưu tất cả", "Save All")) }
      },
      dismissButton = { TextButton(onClick = { showEditAllDialog = false }) { Text(tr("Hủy", "Cancel")) } }
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CargoHoldsChipFlow(
  holds: List<HoldTrimSpec>,
  onRemoveHold: (Int) -> Unit,
  onAddHold: () -> Unit,
) {
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    holds.forEach { h ->
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.height(38.dp).clickable { onRemoveHold(h.holdNo) }
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(h.shortLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
          Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(15.dp))
        }
      }
    }
    OutlinedButton(
      onClick = onAddHold,
      modifier = Modifier.height(38.dp),
      shape = RoundedCornerShape(18.dp),
      contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
      Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text(tr("Thêm hầm", "Add Hold"))
    }
  }
}

@Composable
private fun ExcelImportExportCard(
  title: String,
  subtitle: String,
  importButtonLabel: String,
  onSaveXlsx: () -> Unit,
  onShareXlsx: () -> Unit,
  onImportExcel: () -> Unit,
  testTagPrefix: String,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        FilledTonalButton(
          onClick = onSaveXlsx,
          modifier = Modifier.weight(1f).height(46.dp).testTag("${testTagPrefix}_save_xlsx_btn"),
          shape = RoundedCornerShape(24.dp),
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
          )
        ) {
          Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Save .xlsx", fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(
          onClick = onShareXlsx,
          modifier = Modifier.weight(1f).height(46.dp).testTag("${testTagPrefix}_share_xlsx_btn"),
          shape = RoundedCornerShape(24.dp)
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Share .xlsx", fontWeight = FontWeight.SemiBold)
        }
      }
      Button(
        onClick = onImportExcel,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("${testTagPrefix}_import_xlsx_btn"),
        shape = RoundedCornerShape(24.dp)
      ) {
        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(importButtonLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
private fun EditLbpAndSignDialog(
  project: TrimmingProject,
  onDismiss: () -> Unit,
  onConfirm: (lbp: Double, stdDensity: Double, signMode: LongitudinalSignMode) -> Unit,
) {
  var lbpText by remember { mutableStateOf(fmtTrimNum(project.lbp, 2)) }
  var rhoText by remember { mutableStateOf(fmtTrimNum(project.stdDensity, 3)) }
  var chosenMode by remember { mutableStateOf(project.lcfSignModeEnum) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(tr("LBP & Quy ước tọa độ dọc", "LBP & Reference Convention")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NumericInputField(value = lbpText, onValueChange = { lbpText = it }, label = "LBP", suffix = "m", modifier = Modifier.fillMaxWidth())
        NumericInputField(value = rhoText, onValueChange = { rhoText = it }, label = tr("Tỷ trọng chuẩn ρ", "Standard ρ"), suffix = "t/m³", modifier = Modifier.fillMaxWidth())
        Text(tr("Quy ước dấu LCF & LCG:", "LCF & LCG Sign Convention:"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        listOf(
          LongitudinalSignMode.MIDSHIP_PLUS_FWD to tr("Midships (+Mũi / -Lái)", "Midships (+Fwd / -Aft)"),
          LongitudinalSignMode.MIDSHIP_PLUS_AFT to tr("Midships (+Lái / -Mũi)", "Midships (+Aft / -Fwd)"),
          LongitudinalSignMode.FROM_AP to tr("Tính từ AP (0 → LBP)", "From AP (0 → LBP)")
        ).forEach { (mode, label) ->
          FilterChip(
            selected = chosenMode == mode,
            onClick = { chosenMode = mode },
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth()
          )
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        val newLbp = lbpText.toDoubleOrNull()?.takeIf { it > 10.0 } ?: project.lbp
        val newRho = rhoText.toDoubleOrNull()?.takeIf { it in 0.90..1.10 } ?: project.stdDensity
        onConfirm(newLbp, newRho, chosenMode)
      }) { Text(tr("Áp dụng", "Apply")) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) } }
  )
}

@Composable
private fun HydroRowEditDialog(
  initial: TrimHydroRow,
  canDelete: Boolean,
  onDismiss: () -> Unit,
  onDelete: () -> Unit,
  onSave: (TrimHydroRow) -> Unit,
) {
  var draftText by remember(initial) { mutableStateOf(fmtTrimNum(initial.draftMeters, 2)) }
  var tpcText by remember(initial) { mutableStateOf(fmtTrimNum(initial.tpc, 2)) }
  var mtcText by remember(initial) { mutableStateOf(fmtTrimNum(initial.mtc, 1)) }
  var lcfText by remember(initial) { mutableStateOf(fmtTrimNum(initial.lcfInput, 2)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(tr("Thông số Thủy tĩnh theo mớn", "Hydrostatic Draft Row")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInputField(value = draftText, onValueChange = { draftText = it }, label = "Draft (m)", suffix = "m", modifier = Modifier.fillMaxWidth())
        NumericInputField(value = tpcText, onValueChange = { tpcText = it }, label = "TPC (t/cm)", suffix = "t/cm", modifier = Modifier.fillMaxWidth())
        NumericInputField(value = mtcText, onValueChange = { mtcText = it }, label = "MTC (t·m/cm)", suffix = "t·m/cm", modifier = Modifier.fillMaxWidth())
        NumericInputField(value = lcfText, onValueChange = { lcfText = it }, label = "LCF (m)", suffix = "m", modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (canDelete) {
          IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = tr("Xóa", "Delete"), tint = MaterialTheme.colorScheme.error)
          }
        }
        Button(onClick = {
          onSave(
            TrimHydroRow(
              draftMeters = draftText.toDoubleOrNull() ?: initial.draftMeters,
              tpc = tpcText.toDoubleOrNull()?.takeIf { it > 0.1 } ?: initial.tpc,
              mtc = mtcText.toDoubleOrNull()?.takeIf { it > 0.1 } ?: initial.mtc,
              lcfInput = lcfText.toDoubleOrNull() ?: initial.lcfInput
            )
          )
        }) { Text(tr("Lưu", "Save")) }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) } }
  )
}

internal fun convertSignConvention(project: TrimmingProject, newMode: LongitudinalSignMode): TrimmingProject {
  val safeLbp = project.lbp.coerceAtLeast(10.0)
  val oldLcfMode = project.lcfSignModeEnum
  val oldLcgMode = project.lcgSignModeEnum

  val newLcfInput = TrimmingCalculator.fromAftPositiveToInput(
    TrimmingCalculator.toAftPositiveFromMidship(project.lcfInput, safeLbp, oldLcfMode), safeLbp, newMode
  )
  val newHydroRows = project.hydroRows.map { r ->
    val aft = TrimmingCalculator.toAftPositiveFromMidship(r.lcfInput, safeLbp, oldLcfMode)
    r.copy(lcfInput = Math.round(TrimmingCalculator.fromAftPositiveToInput(aft, safeLbp, newMode) * 1000.0) / 1000.0)
  }
  val newHolds = project.holds.map { h ->
    val aft = TrimmingCalculator.toAftPositiveFromMidship(h.lcgInput, safeLbp, oldLcgMode)
    h.copy(lcgInput = Math.round(TrimmingCalculator.fromAftPositiveToInput(aft, safeLbp, newMode) * 100.0) / 100.0)
  }
  return project.copy(
    lcfSignMode = newMode.code,
    lcgSignMode = newMode.code,
    lcfInput = Math.round(newLcfInput * 1000.0) / 1000.0,
    hydroRows = newHydroRows,
    holds = newHolds
  )
}

private fun signModeDescription(mode: LongitudinalSignMode, lang: com.example.data.local.AppLanguage): String = when (mode) {
  LongitudinalSignMode.MIDSHIP_PLUS_FWD -> str(lang, "Midships (+Mũi / -Lái)", "+Fwd / -Aft from ⊗")
  LongitudinalSignMode.MIDSHIP_PLUS_AFT -> str(lang, "Midships (+Lái / -Mũi)", "+Aft / -Fwd from ⊗")
  LongitudinalSignMode.FROM_AP -> str(lang, "Từ AP (0 → LBP)", "From AP (0 → LBP)")
}

@Composable
private fun ShipDataSyncBanner(
  linkedVessel: Vessel?,
  detailText: String,
  onSyncFromShipData: (() -> Unit)?,
  onEditShipData: (() -> Unit)?,
  onOpenVesselPicker: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (linkedVessel != null) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    },
    border = BorderStroke(
      1.dp,
      if (linkedVessel != null) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
      }
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = detailText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (linkedVessel != null && onSyncFromShipData != null) {
          OutlinedButton(
            onClick = onSyncFromShipData,
            modifier = Modifier.weight(1f).height(40.dp).testTag("trim_sync_ship_data_btn"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 8.dp)
          ) {
            Text(tr("Nạp lại Ship Data", "Reload Ship Data"), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        if (linkedVessel != null && onEditShipData != null) {
          FilledTonalButton(
            onClick = onEditShipData,
            modifier = Modifier.weight(1f).height(40.dp).testTag("trim_open_ship_data_btn"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 8.dp)
          ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("Sửa Ship Data", "Edit Ship Data"), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        } else {
          OutlinedButton(
            onClick = onOpenVesselPicker,
            modifier = Modifier.fillMaxWidth().height(40.dp),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text(tr("Chọn tàu từ Ship Data", "Select Vessel from Ship Data"))
          }
        }
      }
    }
  }
}
