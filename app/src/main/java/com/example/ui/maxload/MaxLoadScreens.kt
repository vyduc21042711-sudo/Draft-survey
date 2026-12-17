package com.example.ui.maxload

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.HoldAllocationResult
import com.example.domain.MaxLoadCalculator
import com.example.domain.MaxLoadSummary
import com.example.domain.TrimmingCalculator
import com.example.domain.ZoneLimitEvaluation
import com.example.model.CargoHoldSpec
import com.example.model.HoldAllocationMode
import com.example.model.HoldCompareBasis
import com.example.model.LoadLineSeason
import com.example.model.MaxLoadCalculation
import com.example.model.MaxLoadDraftMode
import com.example.model.SampleVesselPresets
import com.example.model.SeasonalLoadLineDrafts
import com.example.model.TrimmingProject
import com.example.model.Vessel
import com.example.ui.UiState
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.loadline.LoadLineScreen
import com.example.ui.reports.ReportExporter
import com.example.ui.theme.MonoNumericStyles
import com.example.ui.theme.vesselFileAccent
import java.util.Locale
import kotlin.math.abs

@Composable
fun MaxLoadListScreen(
  maxLoadState: UiState<List<MaxLoadCalculation>>,
  vesselsState: UiState<List<Vessel>>,
  onOpenMaxLoad: (MaxLoadCalculation, Vessel) -> Unit,
  onCreateWithVessel: (Vessel) -> Unit,
  onCreateMpFortunePreset: () -> Unit,
  onCreateFirstVessel: () -> Unit,
  onRenameCalculation: (MaxLoadCalculation, String) -> Unit = { _, _ -> },
  onDeleteCalculation: (String) -> Unit,
  onOpenHoldTrimming: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val vessels = (vesselsState as? UiState.Success)?.data ?: emptyList()
  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  var selectedVesselFolderId by remember { mutableStateOf<String?>(null) }
  var showVesselPicker by remember { mutableStateOf(false) }
  var itemToDelete by remember { mutableStateOf<MaxLoadCalculation?>(null) }
  var itemToRename by remember { mutableStateOf<MaxLoadCalculation?>(null) }
  var renameText by remember { mutableStateOf("") }

  if (selectedVesselFolderId != null && vessels.none { it.id == selectedVesselFolderId }) {
    selectedVesselFolderId = null
  }

  fun launchCreateMaxLoad() {
    val preselected = selectedVesselFolderId?.let { id -> vessels.firstOrNull { it.id == id } }
    when {
      vessels.isEmpty() -> onCreateFirstVessel()
      preselected != null -> onCreateWithVessel(preselected)
      vessels.size == 1 -> onCreateWithVessel(vessels.first())
      else -> showVesselPicker = true
    }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    when (maxLoadState) {
      is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
      is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(maxLoadState.message, color = MaterialTheme.colorScheme.error)
      }
      is UiState.Success -> {
        val list = maxLoadState.data
        val displayedList = remember(list, selectedVesselFolderId) {
          if (selectedVesselFolderId == null) list
          else list.filter { it.vesselId == selectedVesselFolderId }
        }
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          if (vessels.isNotEmpty()) {
            item {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    text = tr("Thư mục tàu (Tự động phân loại)", "Vessel Folders (Auto-Organized)"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                      FilterChip(
                        selected = selectedVesselFolderId == null,
                        onClick = { selectedVesselFolderId = null },
                        label = { Text("${tr("Tất cả", "All")} (${list.size})") },
                        modifier = Modifier.testTag("maxload_folder_all")
                      )
                    }
                    items(vessels, key = { it.id }) { vessel ->
                      val count = list.count { it.vesselId == vessel.id }
                      val accent = vesselFileAccent(vessel.id, vessel.name, isDark)
                      val isSelected = selectedVesselFolderId == vessel.id
                      FilterChip(
                        selected = isSelected,
                        onClick = {
                          selectedVesselFolderId = if (isSelected) null else vessel.id
                        },
                        leadingIcon = {
                          Icon(
                            Icons.Filled.Folder,
                            contentDescription = null,
                            tint = accent.text,
                            modifier = Modifier.size(16.dp)
                          )
                        },
                        label = {
                          Text(
                            text = "${vessel.name} ($count)",
                            color = if (isSelected) accent.text else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                          )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                          selectedContainerColor = accent.container,
                          selectedLeadingIconColor = accent.text
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                          enabled = true,
                          selected = isSelected,
                          borderColor = accent.border.copy(alpha = 0.55f),
                          selectedBorderColor = accent.border
                        ),
                        modifier = Modifier.testTag("maxload_folder_${vessel.id}")
                      )
                    }
                  }
                }
              }
            }
          }

          item {
            OutlinedButton(
              onClick = onOpenHoldTrimming,
              modifier = Modifier.fillMaxWidth().height(46.dp).testTag("open_hold_trimming_from_maxload"),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(tr("Trimming Hầm 1,2,3 (Trimming Table & LCF)", "Hold 1-2-3 Trimming (Table & LCF)"))
            }
          }

          if (list.isEmpty()) {
            item {
              Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
              ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Text(tr("Chưa có bảng tính Max Loadable", "No Max Loadable Files Yet"), style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = if (vessels.isNotEmpty()) {
                      tr(
                        "Chọn tàu có sẵn để tính lượng hàng xếp tối đa theo mớn giới hạn cảng và tỷ trọng nước.",
                        "Select a vessel to compute maximum cargo capacity from port draft limit and water density."
                      )
                    } else {
                      tr(
                        "Hãy tạo hồ sơ tàu hoặc nạp nhanh tàu mẫu M.V. MP FORTUNE để kiểm tra công thức Pre-Loading.",
                        "Add a vessel profile or load sample M.V. MP FORTUNE to test the Pre-Loading calculation."
                      )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Button(
                    onClick = { launchCreateMaxLoad() },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("new_maxload_button"),
                    shape = RoundedCornerShape(12.dp)
                  ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (vessels.isNotEmpty()) tr("Tạo bảng tính Max Loadable", "New Max Loadable File") else tr("Nhập thông số tàu mới", "Add New Vessel"))
                  }
                  OutlinedButton(
                    onClick = onCreateMpFortunePreset,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sample_mp_fortune_button"),
                    shape = RoundedCornerShape(12.dp)
                  ) {
                    Icon(Icons.Filled.Anchor, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Tạo nhanh mẫu M.V. MP FORTUNE (9.0m / COAL)", "Load Sample M.V. MP FORTUNE (9.0m / COAL)"))
                  }
                }
              }
            }
          } else if (displayedList.isEmpty()) {
            item {
              Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(20.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Text(tr("Chưa có file trong thư mục tàu này", "No files in this vessel folder"), style = MaterialTheme.typography.titleMedium)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { selectedVesselFolderId = null }) {
                      Text(tr("Xem tất cả", "Show All"))
                    }
                    Button(onClick = { launchCreateMaxLoad() }) {
                      Text(tr("Tạo file mới", "New File"))
                    }
                  }
                }
              }
            }
          } else {
            items(displayedList, key = { it.id }) { calc ->
              val vessel = vessels.firstOrNull { it.id == calc.vesselId }
              val fileAccent = vesselFileAccent(calc.vesselId, calc.vesselName, isDark)
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable(enabled = vessel != null) { if (vessel != null) onOpenMaxLoad(calc, vessel) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, fileAccent.border.copy(alpha = 0.55f))
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                  ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      if (calc.vesselName.isNotBlank()) {
                        Surface(
                          shape = RoundedCornerShape(8.dp),
                          color = fileAccent.container,
                          border = BorderStroke(1.dp, fileAccent.border.copy(alpha = 0.55f))
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                          ) {
                            Icon(Icons.Filled.Folder, contentDescription = null, tint = fileAccent.text, modifier = Modifier.size(12.dp))
                            Text(
                              text = calc.vesselName,
                              style = MaterialTheme.typography.labelSmall,
                              color = fileAccent.text,
                              fontWeight = FontWeight.Bold
                            )
                          }
                        }
                      }
                      Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = fileAccent.container.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, fileAccent.border.copy(alpha = 0.6f))
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                          Icon(Icons.Filled.Description, contentDescription = null, tint = fileAccent.text, modifier = Modifier.size(17.dp))
                          Text(
                            text = calc.displayFileName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = fileAccent.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                          )
                        }
                      }
                      Text(
                        text = listOfNotNull(
                          calc.cargoName.takeIf { it.isNotBlank() },
                          calc.loadingPort.takeIf { it.isNotBlank() }?.let { "${tr("Cảng", "Port")} $it" },
                          "${tr("Mớn GH", "Limit")} ${"%.3f".format(calc.maxLimitDraft)}m",
                          "ρ=${"%.4f".format(calc.waterDensity)}"
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      IconButton(
                        onClick = {
                          itemToRename = calc
                          renameText = calc.fileName.ifBlank { calc.displayFileName }
                        },
                        modifier = Modifier.size(48.dp).testTag("rename_maxload_${calc.id}")
                      ) {
                        Icon(Icons.Filled.Edit, contentDescription = tr("Đổi tên file", "Rename file"), tint = MaterialTheme.colorScheme.primary)
                      }
                      IconButton(
                        onClick = { itemToDelete = calc },
                        modifier = Modifier.size(48.dp)
                      ) {
                        Icon(Icons.Filled.Delete, contentDescription = tr("Xóa", "Delete"), tint = MaterialTheme.colorScheme.error)
                      }
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                  ) {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ) {
                      Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                          "Max Loadable Cargo",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                          text = "${"%,.2f".format(calc.maxLoadableResult)} MT",
                          style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
                          color = MaterialTheme.colorScheme.secondary
                        )
                      }
                    }
                    if (calc.chartererNomination > 0) {
                      Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                      ) {
                        Text(
                          text = "C/P: ${"%,.0f".format(calc.chartererNomination)} MT ±${"%.0f".format(calc.molooPercent)}%",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { launchCreateMaxLoad() },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("fab_new_maxload"),
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
      Icon(Icons.Filled.Add, contentDescription = tr("Tính Max Loadable mới", "New Max Loadable"))
    }
  }

  if (showVesselPicker) {
    AlertDialog(
      onDismissRequest = { showVesselPicker = false },
      title = { Text(tr("Chọn tàu tính Max Loadable", "Select Vessel")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          vessels.forEach { vessel ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  showVesselPicker = false
                  onCreateWithVessel(vessel)
                }
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(Icons.Filled.DirectionsBoat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                  Text(vessel.name, style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Lightship ${"%.0f".format(vessel.lightShip)} MT • ${vessel.hydrostaticRows.size} ${tr("mốc thủy tĩnh", "hydro rows")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showVesselPicker = false }) { Text(tr("Đóng", "Close")) }
      }
    )
  }

  if (itemToRename != null) {
    AlertDialog(
      onDismissRequest = { itemToRename = null },
      title = { Text(tr("Đổi tên file lưu", "Rename Saved File")) },
      text = {
        OutlinedTextField(
          value = renameText,
          onValueChange = { renameText = it },
          label = { Text(tr("Tên file Max Loadable", "Max Loadable File Name")) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("rename_maxload_dialog_input")
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val target = itemToRename
            val trimmed = renameText.trim()
            if (target != null && trimmed.isNotEmpty()) {
              onRenameCalculation(target, trimmed)
            }
            itemToRename = null
          },
          enabled = renameText.trim().isNotEmpty(),
          modifier = Modifier.testTag("confirm_rename_maxload_button")
        ) { Text(tr("Lưu tên", "Save Name")) }
      },
      dismissButton = {
        TextButton(onClick = { itemToRename = null }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }

  if (itemToDelete != null) {
    AlertDialog(
      onDismissRequest = { itemToDelete = null },
      title = { Text(tr("Xóa bảng tính?", "Delete Calculation?")) },
      text = { Text("${tr("Xóa bảng tính", "Delete")} \"${itemToDelete?.displayFileName}\"?") },
      confirmButton = {
        Button(onClick = {
          itemToDelete?.let { onDeleteCalculation(it.id) }
          itemToDelete = null
        }) { Text(tr("Xóa", "Delete")) }
      },
      dismissButton = {
        TextButton(onClick = { itemToDelete = null }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaxLoadWorkspaceScreen(
  initialCalc: MaxLoadCalculation,
  vessel: Vessel,
  isSaving: Boolean,
  onSave: (MaxLoadCalculation) -> Unit,
  onUpdateVesselHolds: (Vessel) -> Unit = {},
  onOpenTrimmingWithHolds: (TrimmingProject) -> Unit = {},
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val lang = LocalAppLanguage.current

  var workingVessel by remember(vessel.id, vessel.cargoHolds) { mutableStateOf(vessel) }
  var editingHoldIndex by remember { mutableStateOf<Int?>(null) }
  var showSaveNameDialog by remember { mutableStateOf(false) }
  var showLoadLinePicker by remember { mutableStateOf(false) }
  var pendingSaveFileName by remember { mutableStateOf("") }
  var saveAsNewFile by remember { mutableStateOf(false) }

  var fileName by remember { mutableStateOf(initialCalc.fileName) }
  var voyageNo by remember { mutableStateOf(initialCalc.voyageNo) }
  var loadingPort by remember { mutableStateOf(initialCalc.loadingPort) }
  var dischargingPort by remember { mutableStateOf(initialCalc.dischargingPort) }
  var cargoName by remember { mutableStateOf(initialCalc.cargoName) }
  var stowageFactorText by remember { mutableStateOf(initialCalc.stowageFactor.toString()) }
  var loadPortZone by remember { mutableStateOf(initialCalc.loadPortZone) }
  var disportZone by remember { mutableStateOf(initialCalc.disportZone) }
  var limitingPointText by remember { mutableStateOf(initialCalc.limitingPoint.toString()) }

  var maxLimitDraftText by remember { mutableStateOf(initialCalc.maxLimitDraft.toString()) }
  val initialSeasonal = remember(initialCalc, vessel) {
    if (initialCalc.seasonalDrafts.hasAnyConfigured) initialCalc.seasonalDrafts else vessel.seasonalDrafts
  }
  var draftMode by remember { mutableStateOf(initialCalc.draftModeEnum) }
  var selectedSeason by remember { mutableStateOf(initialCalc.selectedSeasonEnum) }
  var showSeasonalEditor by remember { mutableStateOf(false) }
  var seasonTfText by remember { mutableStateOf(if (initialSeasonal.tropicalFresh > 0) formatDecimalClean(initialSeasonal.tropicalFresh) else "") }
  var seasonFText by remember { mutableStateOf(if (initialSeasonal.fresh > 0) formatDecimalClean(initialSeasonal.fresh) else "") }
  var seasonTText by remember { mutableStateOf(if (initialSeasonal.tropical > 0) formatDecimalClean(initialSeasonal.tropical) else "") }
  var seasonSText by remember { mutableStateOf(if (initialSeasonal.summer > 0) formatDecimalClean(initialSeasonal.summer) else "") }
  var seasonWText by remember { mutableStateOf(if (initialSeasonal.winter > 0) formatDecimalClean(initialSeasonal.winter) else "") }
  var seasonWnaText by remember { mutableStateOf(if (initialSeasonal.wna > 0) formatDecimalClean(initialSeasonal.wna) else "") }
  var sagAllowanceCmText by remember {
    mutableStateOf(
      formatDecimalClean("%.2f".format(Locale.US, initialCalc.sagAllowance * 100.0).toDouble())
    )
  }
  var waterDensityText by remember { mutableStateOf(initialCalc.waterDensity.toString()) }
  var lightShipText by remember { mutableStateOf(initialCalc.lightShip.toString()) }

  var ballastText by remember { mutableStateOf(initialCalc.ballast.toString()) }
  var freshWaterText by remember { mutableStateOf(initialCalc.freshWater.toString()) }
  var fuelOilText by remember { mutableStateOf(initialCalc.fuelOil.toString()) }
  var dieselOilText by remember { mutableStateOf(initialCalc.dieselOil.toString()) }
  var constantText by remember { mutableStateOf(initialCalc.constant.toString()) }
  var hogSagMtText by remember { mutableStateOf(initialCalc.hoggingSaggingMt.toString()) }
  var otherConsumptionText by remember { mutableStateOf(initialCalc.otherOrConsumption.toString()) }
  var postConsumptionText by remember { mutableStateOf(initialCalc.postConsumption.toString()) }
  var cargoDeclaredText by remember { mutableStateOf(if (initialCalc.cargoDeclaredToLoad > 0) initialCalc.cargoDeclaredToLoad.toString() else "") }

  var nominationText by remember { mutableStateOf(if (initialCalc.chartererNomination > 0) initialCalc.chartererNomination.toString() else "") }
  var molooText by remember { mutableStateOf(initialCalc.molooPercent.toString()) }
  var preparedBy by remember { mutableStateOf(initialCalc.preparedBy) }
  var notedBy by remember { mutableStateOf(initialCalc.notedBy) }

  var useBaleVolume by remember { mutableStateOf(initialCalc.useBaleVolume) }
  var compareBasis by remember { mutableStateOf(initialCalc.compareBasisEnum) }
  var allocationMode by remember { mutableStateOf(initialCalc.allocationModeEnum) }
  var manualWeightTexts by remember {
    mutableStateOf(
      initialCalc.manualHoldWeights.mapValues { (_, v) -> if (v > 0.0) formatDecimalClean(v) else "" }
    )
  }
  var excludedHoldNos by remember { mutableStateOf(initialCalc.excludedHoldNos) }

  var hasUnsavedHolds by remember { mutableStateOf(false) }
  var holdGrainTexts by remember(vessel.id) {
    mutableStateOf(vessel.sortedHolds().associate { it.holdNo to formatDecimalClean(it.grainVolumeM3) })
  }
  var holdBaleTexts by remember(vessel.id) {
    mutableStateOf(vessel.sortedHolds().associate { it.holdNo to formatDecimalClean(it.baleVolumeM3) })
  }
  var holdAreaTexts by remember(vessel.id) {
    mutableStateOf(vessel.sortedHolds().associate { it.holdNo to formatDecimalClean(it.tanktopAreaM2) })
  }
  var holdTanktopTexts by remember(vessel.id) {
    mutableStateOf(vessel.sortedHolds().associate { it.holdNo to formatDecimalClean(it.maxTanktopStrengthMtPerM2) })
  }

  fun syncHoldInputMaps(holds: List<CargoHoldSpec>) {
    holdGrainTexts = holds.associate { it.holdNo to formatDecimalClean(it.grainVolumeM3) }
    holdBaleTexts = holds.associate { it.holdNo to formatDecimalClean(it.baleVolumeM3) }
    holdAreaTexts = holds.associate { it.holdNo to formatDecimalClean(it.tanktopAreaM2) }
    holdTanktopTexts = holds.associate { it.holdNo to formatDecimalClean(it.maxTanktopStrengthMtPerM2) }
  }

  val manualWeightsParsed = remember(manualWeightTexts) {
    manualWeightTexts.mapValues { (_, raw) -> (raw.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) }
  }

  val editedSeasonalDrafts = remember(
    seasonTfText, seasonFText, seasonTText, seasonSText, seasonWText, seasonWnaText
  ) {
    SeasonalLoadLineDrafts(
      tropicalFresh = (seasonTfText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      fresh = (seasonFText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      tropical = (seasonTText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      summer = (seasonSText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      winter = (seasonWText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      wna = (seasonWnaText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    )
  }

  val currentCalc = remember(
    initialCalc, workingVessel, fileName, voyageNo, loadingPort, dischargingPort, cargoName,
    stowageFactorText, loadPortZone, disportZone, limitingPointText,
    maxLimitDraftText, draftMode, selectedSeason, editedSeasonalDrafts,
    sagAllowanceCmText, waterDensityText, lightShipText,
    ballastText, freshWaterText, fuelOilText, dieselOilText, constantText,
    hogSagMtText, otherConsumptionText, postConsumptionText, cargoDeclaredText,
    nominationText, molooText, preparedBy, notedBy,
    useBaleVolume, compareBasis, allocationMode, manualWeightsParsed, excludedHoldNos
  ) {
    initialCalc.copy(
      vesselId = workingVessel.id,
      fileName = fileName,
      vesselName = workingVessel.name,
      voyageNo = voyageNo,
      loadingPort = loadingPort,
      dischargingPort = dischargingPort,
      cargoName = cargoName,
      stowageFactor = stowageFactorText.toDoubleOrNull() ?: 1.20,
      loadPortZone = loadPortZone,
      disportZone = disportZone,
      limitingPoint = limitingPointText.toDoubleOrNull() ?: 0.0,
      waterDensity = (waterDensityText.toDoubleOrNull() ?: 1.025).coerceIn(0.95, 1.1),
      maxLimitDraft = (maxLimitDraftText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      draftMode = draftMode.code,
      selectedSeason = selectedSeason.code,
      seasonalDrafts = editedSeasonalDrafts,
      sagAllowance = ((sagAllowanceCmText.toDoubleOrNull() ?: 0.0) / 100.0).coerceAtLeast(0.0),
      lightShip = lightShipText.toDoubleOrNull() ?: workingVessel.lightShip,
      ballast = (ballastText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      freshWater = (freshWaterText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      fuelOil = (fuelOilText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      dieselOil = (dieselOilText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      constant = constantText.toDoubleOrNull() ?: 0.0,
      hoggingSaggingMt = hogSagMtText.toDoubleOrNull() ?: 0.0,
      otherOrConsumption = (otherConsumptionText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      postConsumption = (postConsumptionText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      cargoDeclaredToLoad = (cargoDeclaredText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      chartererNomination = (nominationText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
      molooPercent = (molooText.toDoubleOrNull() ?: 10.0).coerceIn(0.0, 100.0),
      preparedBy = preparedBy,
      notedBy = notedBy,
      useBaleVolume = useBaleVolume,
      compareBasis = compareBasis.code,
      allocationMode = allocationMode.code,
      manualHoldWeights = manualWeightsParsed,
      excludedHoldNos = excludedHoldNos,
    )
  }

  val summary = remember(workingVessel, currentCalc) {
    MaxLoadCalculator.calculate(workingVessel, currentCalc)
  }

  val calcToSave = remember(currentCalc, summary) {
    currentCalc.copy(maxLoadableResult = summary.maxLoadableCargo)
  }

  if (showLoadLinePicker) {
    Dialog(
      onDismissRequest = { showLoadLinePicker = false },
      properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
      Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
      ) {
        LoadLineScreen(
          onSelectForLoadPort = { zoneName ->
            loadPortZone = zoneName
            showLoadLinePicker = false
          },
          onSelectForDisport = { zoneName ->
            disportZone = zoneName
            showLoadLinePicker = false
          },
          onCloseDialog = { showLoadLinePicker = false }
        )
      }
    }
  }

  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val fileAccent = vesselFileAccent(vessel.id, vessel.name, isDark)

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = fileName.trim().ifBlank { currentCalc.displayFileName },
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = fileAccent.text,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${vessel.name} • Max Load: ${"%,.2f".format(summary.maxLoadableCargo)} MT",
              style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.secondary
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Quay lại", "Back"))
          }
        },
        actions = {
          IconButton(onClick = { ReportExporter.shareMaxLoadText(context, summary, lang) }) {
            Icon(Icons.Filled.Share, contentDescription = tr("Chia sẻ", "Share"))
          }
          IconButton(onClick = { ReportExporter.printMaxLoadPdf(context, summary, lang) }) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = tr("Xuất PDF", "Export PDF"))
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    },
    bottomBar = {
      Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = { ReportExporter.printMaxLoadPdf(context, summary, lang) },
            modifier = Modifier.weight(1f).height(50.dp),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Xuất PDF", "Export PDF"))
          }
          Button(
            onClick = {
              pendingSaveFileName = fileName.trim().ifBlank { calcToSave.displayFileName }
              saveAsNewFile = false
              showSaveNameDialog = true
            },
            enabled = !isSaving,
            modifier = Modifier.weight(1.2f).height(50.dp).testTag("save_maxload_button"),
            shape = RoundedCornerShape(12.dp)
          ) {
            if (isSaving) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
              Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(tr("Lưu bảng tính", "Save File"))
            }
          }
        }
      }
    }
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Live Hero Result Banner
        item {
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text("MAX LOADABLE CARGO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primaryContainer)
                  Text(
                    text = "${"%,.2f".format(summary.maxLoadableCargo)} MT",
                    style = MonoNumericStyles.HeroMetric,
                    color = MaterialTheme.colorScheme.onPrimary
                  )
                }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (summary.isWithinMoloo) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                ) {
                  Text(
                    text = if (currentCalc.chartererNomination > 0) {
                      if (summary.isWithinMoloo) tr("ĐẠT MOLOO", "WITHIN MOLOO") else tr("NGOÀI MOLOO", "OUTSIDE MOLOO")
                    } else "PRE-LOADING",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                  )
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HeroMini("SW Draft", "${"%.3f".format(summary.effectiveSaltWaterDraft)} m")
                HeroMini("Deadweight (C)", "${"%,.1f".format(summary.totalDeadweight)} MT")
                HeroMini("NCW (D)", "${"%,.1f".format(summary.totalNcw)} MT")
                HeroMini(tr("Thể tích hàng", "Cargo Vol."), "${"%,.0f".format(summary.requiredCargoVolumeM3)} m³")
              }

              if (summary.exceedsLimitingPoint || summary.isDraftOutOfTableRange) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                  Text(
                    text = buildString {
                      if (summary.exceedsLimitingPoint) {
                        append(tr(
                          "Cảnh báo: Mớn nước hiệu chỉnh vượt Limiting Point (${"%.2f".format(currentCalc.limitingPoint)}m). ",
                          "Warning: Corrected draft exceeds Limiting Point (${"%.2f".format(currentCalc.limitingPoint)}m). "
                        ))
                      }
                      if (summary.isDraftOutOfTableRange) {
                        append(tr(
                          "Mớn nước ngoài khoảng bảng thủy tĩnh, đang ngoại suy.",
                          "Draft lies outside hydrostatic table range; extrapolating linearly."
                        ))
                      }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(10.dp)
                  )
                }
              }

              if (summary.hasAnyZoneOverloadWarning) {
                ZoneOverloadWarningBanner(
                  summary = summary,
                  selectedSeason = selectedSeason,
                  onApplyLimitDraft = { safeDraft, safeSeason ->
                    maxLimitDraftText = "%.3f".format(Locale.US, safeDraft)
                    if (safeSeason != null && editedSeasonalDrafts.draftFor(safeSeason) > 0.0) {
                      selectedSeason = safeSeason
                      draftMode = MaxLoadDraftMode.SEASONAL
                    } else {
                      draftMode = MaxLoadDraftMode.CUSTOM
                    }
                  }
                )
              }
            }
          }
        }

        // File Name input card
        item {
          Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text(tr("Tên file lưu (theo ý muốn)", "Custom File Name")) },
                placeholder = { Text(calcToSave.displayFileName) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("maxload_file_name_input")
              )
              Text(
                text = tr(
                  "Tên này dùng để lưu danh sách và đặt tên mặc định khi xuất PDF / chia sẻ.",
                  "Used in saved file list and as default PDF / share filename."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        // 1. Draft limit & Density (Seasonal Load Line OR Custom Draft)
        item {
          Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = tr("1. Mớn nước hạn chế & Tỷ trọng nước", "1. Draft Limit & Water Density"),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.weight(1f)
                )
                TextButton(
                  onClick = { showSeasonalEditor = !showSeasonalEditor },
                  modifier = Modifier.testTag("toggle_seasonal_drafts_editor_btn")
                ) {
                  Icon(
                    imageVector = if (showSeasonalEditor) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(tr("Mớn các mùa", "Seasonal Drafts"), maxLines = 1)
                }
              }

              // Toggle: Select from Seasonal Drafts vs Type Custom Draft
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                FilterChip(
                  selected = draftMode == MaxLoadDraftMode.SEASONAL,
                  onClick = {
                    draftMode = MaxLoadDraftMode.SEASONAL
                    val seasonDraft = editedSeasonalDrafts.draftFor(selectedSeason)
                    if (seasonDraft > 0.0) {
                      maxLimitDraftText = "%.3f".format(Locale.US, seasonDraft)
                    } else {
                      showSeasonalEditor = true
                    }
                  },
                  label = { Text(tr("Chọn theo mùa (Load Line)", "By Season (Load Line)"), maxLines = 1) },
                  modifier = Modifier.weight(1f).testTag("draft_mode_seasonal_chip")
                )
                FilterChip(
                  selected = draftMode == MaxLoadDraftMode.CUSTOM,
                  onClick = { draftMode = MaxLoadDraftMode.CUSTOM },
                  label = { Text(tr("Tự đánh mớn (Tự do)", "Custom Draft"), maxLines = 1) },
                  modifier = Modifier.weight(1f).testTag("draft_mode_custom_chip")
                )
              }

              // Season quick selection strip
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                LoadLineSeason.entries.forEach { season ->
                  val d = editedSeasonalDrafts.draftFor(season)
                  val isSelected = draftMode == MaxLoadDraftMode.SEASONAL && selectedSeason == season
                  FilterChip(
                    selected = isSelected,
                    onClick = {
                      selectedSeason = season
                      draftMode = MaxLoadDraftMode.SEASONAL
                      if (d > 0.0) {
                        maxLimitDraftText = "%.3f".format(Locale.US, d)
                      } else {
                        showSeasonalEditor = true
                      }
                    },
                    label = {
                      val draftTag = if (d > 0.0) " • ${"%.2f".format(d)}m" else ""
                      Text("${season.shortCode}$draftTag", maxLines = 1)
                    },
                    modifier = Modifier.testTag("season_chip_${season.shortCode.lowercase()}")
                  )
                }
              }

              // Expandable Seasonal Drafts Table Editor
              if (showSeasonalEditor || (draftMode == MaxLoadDraftMode.SEASONAL && !editedSeasonalDrafts.hasAnyConfigured)) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Text(
                      text = tr("Bảng mớn hạn chế theo mùa của tàu (m)", "Vessel Seasonal Load Line Drafts (m)"),
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.secondary,
                      fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      NumericInputField(seasonTfText, {
                        seasonTfText = it
                        if (draftMode == MaxLoadDraftMode.SEASONAL && selectedSeason == LoadLineSeason.TROPICAL_FRESH) {
                          it.toDoubleOrNull()?.let { v -> maxLimitDraftText = "%.3f".format(Locale.US, v) }
                        }
                      }, "TF", "m", Modifier.weight(1f), testTag = "season_input_tf")
                      NumericInputField(seasonFText, {
                        seasonFText = it
                        if (draftMode == MaxLoadDraftMode.SEASONAL && selectedSeason == LoadLineSeason.FRESH) {
                          it.toDoubleOrNull()?.let { v -> maxLimitDraftText = "%.3f".format(Locale.US, v) }
                        }
                      }, "Fresh (F)", "m", Modifier.weight(1f), testTag = "season_input_f")
                      NumericInputField(seasonTText, {
                        seasonTText = it
                        if (draftMode == MaxLoadDraftMode.SEASONAL && selectedSeason == LoadLineSeason.TROPICAL) {
                          it.toDoubleOrNull()?.let { v -> maxLimitDraftText = "%.3f".format(Locale.US, v) }
                        }
                      }, "Tropical (T)", "m", Modifier.weight(1f), testTag = "season_input_t")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      NumericInputField(seasonSText, {
                        seasonSText = it
                        if (draftMode == MaxLoadDraftMode.SEASONAL && selectedSeason == LoadLineSeason.SUMMER) {
                          it.toDoubleOrNull()?.let { v -> maxLimitDraftText = "%.3f".format(Locale.US, v) }
                        }
                      }, "Summer (S)", "m", Modifier.weight(1f), testTag = "season_input_s")
                      NumericInputField(seasonWText, {
                        seasonWText = it
                        if (draftMode == MaxLoadDraftMode.SEASONAL && selectedSeason == LoadLineSeason.WINTER) {
                          it.toDoubleOrNull()?.let { v -> maxLimitDraftText = "%.3f".format(Locale.US, v) }
                        }
                      }, "Winter (W)", "m", Modifier.weight(1f), testTag = "season_input_w")
                      NumericInputField(seasonWnaText, {
                        seasonWnaText = it
                        if (draftMode == MaxLoadDraftMode.SEASONAL && selectedSeason == LoadLineSeason.WNA) {
                          it.toDoubleOrNull()?.let { v -> maxLimitDraftText = "%.3f".format(Locale.US, v) }
                        }
                      }, "WNA", "m", Modifier.weight(1f), testTag = "season_input_wna")
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.End
                    ) {
                      OutlinedButton(
                        onClick = {
                          val updatedVessel = workingVessel.copy(seasonalDrafts = editedSeasonalDrafts)
                          workingVessel = updatedVessel
                          onUpdateVesselHolds(updatedVessel)
                        },
                        modifier = Modifier.height(44.dp).testTag("save_seasonal_drafts_to_vessel_btn"),
                        shape = RoundedCornerShape(10.dp)
                      ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Lưu bảng mớn mùa vào hồ sơ tàu", "Save seasonal drafts to Vessel"))
                      }
                    }
                  }
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(
                  value = if (draftMode == MaxLoadDraftMode.SEASONAL && editedSeasonalDrafts.draftFor(selectedSeason) > 0.0) {
                    "%.3f".format(Locale.US, summary.resolvedLimitDraft)
                  } else {
                    maxLimitDraftText
                  },
                  onValueChange = { typed ->
                    draftMode = MaxLoadDraftMode.CUSTOM
                    maxLimitDraftText = typed
                  },
                  label = if (draftMode == MaxLoadDraftMode.SEASONAL) {
                    tr("Mớn ${selectedSeason.shortCode} áp dụng", "${selectedSeason.shortCode} Draft")
                  } else {
                    tr("Max Limit Draft (Tự nhập)", "Max Limit Draft (Custom)")
                  },
                  suffix = "m",
                  modifier = Modifier.weight(1f),
                  testTag = "max_limit_draft_input"
                )
                NumericInputField(sagAllowanceCmText, { sagAllowanceCmText = it }, tr("Trừ Sagging (-)", "Sagging Allow. (-)"), "cm", Modifier.weight(1f), testTag = "sag_allowance_cm_input")
              }

              if (summary.hasAnyZoneOverloadWarning) {
                ZoneOverloadWarningBanner(
                  summary = summary,
                  selectedSeason = selectedSeason,
                  onApplyLimitDraft = { safeDraft, safeSeason ->
                    maxLimitDraftText = "%.3f".format(Locale.US, safeDraft)
                    if (safeSeason != null && editedSeasonalDrafts.draftFor(safeSeason) > 0.0) {
                      selectedSeason = safeSeason
                      draftMode = MaxLoadDraftMode.SEASONAL
                    } else {
                      draftMode = MaxLoadDraftMode.CUSTOM
                    }
                  }
                )
              }

              NumericInputField(waterDensityText, { waterDensityText = it }, "Water Density (T/m³)", null, Modifier.fillMaxWidth())
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                  "1.025" to tr("Biển 1.025", "Sea 1.025"),
                  "1.015" to tr("Lợ 1.015", "Brackish 1.015"),
                  "1.000" to tr("Ngọt 1.000", "Fresh 1.000")
                ).forEach { (v, label) ->
                  FilterChip(
                    selected = waterDensityText == v,
                    onClick = { waterDensityText = v },
                    label = { Text(label) }
                  )
                }
              }
              HorizontalDivider()
              CalcLine("Salt Water Draft (with Sag. Allow)", "${"%.3f".format(summary.effectiveSaltWaterDraft)} m", bold = true, highlighted = true)
              CalcLine("${tr("Displ. @", "Displ. @")} ${"%.3f".format(vessel.stdDensity)} (${tr("Nội suy thủy tĩnh", "Hydrostatic Interp.")})", "${"%,.2f".format(summary.displacementAtStdDensity)} MT")
              CalcLine("Density Correction (S.G Corr.)", "${"%,.2f".format(summary.densityCorrection)} MT")
              CalcLine("Displ. at Loading Port (A)", "${"%,.2f".format(summary.displacementAtLoadingPort)} MT", bold = true, highlighted = true)
              NumericInputField(lightShipText, { lightShipText = it }, "Light Ship (B)", "MT", Modifier.fillMaxWidth())
              CalcLine("Total Deadweight (C = A - B)", "${"%,.2f".format(summary.totalDeadweight)} MT", bold = true, highlightedSecondary = true)
            }
          }
        }

        // 2. Non Cargo Weights (NCW)
        item {
          Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(tr("2. Khấu trừ Non Cargo Weights (NCW)", "2. Non Cargo Weights (NCW)"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(ballastText, { ballastText = it }, "1. Ballast", "MT", Modifier.weight(1f))
                NumericInputField(freshWaterText, { freshWaterText = it }, "2. Fresh Water", "MT", Modifier.weight(1f))
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(fuelOilText, { fuelOilText = it }, "3. Fuel Oil", "MT", Modifier.weight(1f))
                NumericInputField(dieselOilText, { dieselOilText = it }, "4. Diesel Oil", "MT", Modifier.weight(1f))
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(constantText, { constantText = it }, "5. Constant", "MT", Modifier.weight(1f))
                NumericInputField(hogSagMtText, { hogSagMtText = it }, "6. Hog/Sag", "MT", Modifier.weight(1f))
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(otherConsumptionText, { otherConsumptionText = it }, "7. Other / Cons.", "MT", Modifier.weight(1f))
                NumericInputField(postConsumptionText, { postConsumptionText = it }, tr("Consumption sau", "Consumption"), "MT", Modifier.weight(1f))
              }
              HorizontalDivider()
              CalcLine("Total NCW (D)", "${"%,.2f".format(summary.totalNcw)} MT", bold = true, highlighted = true)
              CalcLine("Loadable Cargo (E = C - D)", "${"%,.2f".format(summary.loadableCargoBeforeConsumption)} MT", bold = true)
              CalcLine("Max. Loadable Cargo", "${"%,.2f".format(summary.maxLoadableCargo)} MT", bold = true, highlightedSecondary = true)
              NumericInputField(
                value = cargoDeclaredText,
                onValueChange = { cargoDeclaredText = it },
                label = "Cargo Declared to Load",
                suffix = "MT",
                modifier = Modifier.fillMaxWidth().testTag("cargo_declared_input")
              )
              if (summary.maxLoadableCargo > 0.0) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = tr("Phân bổ hầm mặc định theo Cargo Declared", "Default hold distribution uses Cargo Declared"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                  )
                  TextButton(
                    onClick = { cargoDeclaredText = "%.2f".format(summary.maxLoadableCargo) },
                    modifier = Modifier.testTag("fill_declared_maxload_button")
                  ) {
                    Text(tr("Lấy = Max Load", "Set = Max Load"))
                  }
                }
              }
              if (currentCalc.cargoDeclaredToLoad > 0) {
                CalcLine("Difference (Declared - Max)", "${"%,.2f".format(summary.declaredDifference)} MT", bold = true, highlighted = true)
              }
            }
          }
        }

        // 3. Charter Party Comparison (MOLOO)
        item {
          Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(tr("3. Đối chiếu Charter Party (MOLOO ±%)", "3. Charter Party Comparison (MOLOO ±%)"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(nominationText, { nominationText = it }, "Charterer Nomination", "MT", Modifier.weight(1.3f))
                NumericInputField(molooText, { molooText = it }, "MOLOO", "%", Modifier.weight(0.7f))
              }
              if (currentCalc.chartererNomination > 0) {
                HorizontalDivider()
                CalcLine("MORE (+${"%.1f".format(currentCalc.molooPercent)}%)", "+${"%,.2f".format(summary.molooMoreDelta)} → ${"%,.2f".format(summary.molooMoreTotal)} MT")
                CalcLine("LESS (-${"%.1f".format(currentCalc.molooPercent)}%)", "${"%,.2f".format(summary.molooLessDelta)} → ${"%,.2f".format(summary.molooLessTotal)} MT")
                CalcLine("ACTUAL LOADABLE", "${"%,.2f".format(summary.maxLoadableCargo)} MT (${"%.1f".format(summary.actualPctVsNomination)}%)", bold = true, highlightedSecondary = true)
                if (currentCalc.cargoDeclaredToLoad > 0) {
                  CalcLine("ADJUSTED LOADABLE", "${"%,.2f".format(currentCalc.cargoDeclaredToLoad)} MT (${"%.1f".format(summary.adjustedPctVsNomination)}%)", bold = true, highlighted = true)
                }
              }
            }
          }
        }

        // 4. Voyage & Cargo Info
        item {
          Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(tr("4. Thông tin chuyến & Hàng hóa", "4. Voyage & Cargo Details"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(voyageNo, { voyageNo = it }, label = { Text("Voy No.") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(cargoName, { cargoName = it }, label = { Text(tr("Loại hàng", "Cargo")) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(loadingPort, { loadingPort = it }, label = { Text("Loading Port") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(dischargingPort, { dischargingPort = it }, label = { Text("Discharging Port") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(stowageFactorText, { stowageFactorText = it }, "Stowage Factor", "m³/MT", Modifier.weight(1f))
                NumericInputField(limitingPointText, { limitingPointText = it }, "Limiting Point", "m", Modifier.weight(1f))
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(loadPortZone, { loadPortZone = it }, label = { Text("Loadport Zone") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(disportZone, { disportZone = it }, label = { Text("Disport Zone") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                listOf("TROPICAL", "SUMMER", "WINTER", "WNA", "TROPICAL FRESH", "FRESH").forEach { z ->
                  FilterChip(
                    selected = loadPortZone.equals(z, ignoreCase = true),
                    onClick = { loadPortZone = z },
                    label = { Text(tr("Load: $z", "Load: $z"), maxLines = 1) }
                  )
                }
              }
              if (summary.hasAnyZoneOverloadWarning) {
                ZoneOverloadWarningBanner(
                  summary = summary,
                  selectedSeason = selectedSeason,
                  onApplyLimitDraft = { safeDraft, safeSeason ->
                    maxLimitDraftText = "%.3f".format(Locale.US, safeDraft)
                    if (safeSeason != null && editedSeasonalDrafts.draftFor(safeSeason) > 0.0) {
                      selectedSeason = safeSeason
                      draftMode = MaxLoadDraftMode.SEASONAL
                    } else {
                      draftMode = MaxLoadDraftMode.CUSTOM
                    }
                  }
                )
              }
              OutlinedButton(
                onClick = { showLoadLinePicker = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_loadline_lookup_from_maxload"),
                shape = RoundedCornerShape(12.dp)
              ) {
                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Tra cứu bản đồ Load Line (chọn vùng Loadport/Disport)", "Lookup Load Line Chart (Select Loadport/Disport Zone)"))
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(preparedBy, { preparedBy = it }, label = { Text("Prepared by") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(notedBy, { notedBy = it }, label = { Text("Noted by") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
              }
            }
          }
        }

        // 5. Hold Distribution + Volume & Tanktop Strength Comparison
        item {
          val holdDist = summary.holdDistribution
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                  Text(tr("5. Phân bổ hầm hàng & Kiểm tra Tanktop / Thể tích", "5. Hold Distribution, Capacity & Tanktop Check"), style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = if (allocationMode == HoldAllocationMode.MANUAL) {
                      "${tr("Nhập khối lượng bổ từng hầm (MT) đối chiếu với", "Enter manual tonnage per hold (MT) vs")} ${"%,.1f".format(holdDist.targetCargoMt)} MT"
                    } else {
                      "${tr("Chia lượng hàng vào từng hầm theo tỷ lệ thể tích", "Distribute cargo proportionally by hold volume")} (${if (useBaleVolume) "Bale" else "Grain"})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              if (!holdDist.hasHoldsConfigured) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Tàu này chưa cấu hình danh sách hầm hàng.", "No cargo holds configured for this vessel."), style = MaterialTheme.typography.titleSmall)
                    Text(
                      text = tr("Nạp nhanh bộ hầm mẫu để kiểm tra phân bổ hàng, thể tích hầm và sức bền đáy Tanktop.", "Load sample cargo holds to check distribution, cubic capacity, and tanktop strength."),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      OutlinedButton(
                        onClick = {
                          val holds = SampleVesselPresets.mpFortuneCargoHolds()
                          val updated = workingVessel.copy(cargoHolds = holds)
                          workingVessel = updated
                          syncHoldInputMaps(holds)
                          hasUnsavedHolds = false
                          onUpdateVesselHolds(updated)
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                      ) { Text("MP Fortune", maxLines = 1) }
                      OutlinedButton(
                        onClick = {
                          val holds = SampleVesselPresets.supramaxCargoHolds()
                          val updated = workingVessel.copy(cargoHolds = holds)
                          workingVessel = updated
                          syncHoldInputMaps(holds)
                          hasUnsavedHolds = false
                          onUpdateVesselHolds(updated)
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                      ) { Text("Supramax", maxLines = 1) }
                      OutlinedButton(
                        onClick = {
                          val holds = SampleVesselPresets.handysizeCargoHolds()
                          val updated = workingVessel.copy(cargoHolds = holds)
                          workingVessel = updated
                          syncHoldInputMaps(holds)
                          hasUnsavedHolds = false
                          onUpdateVesselHolds(updated)
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                      ) { Text("Handysize", maxLines = 1) }
                    }
                  }
                }
              } else {
                // Allocation Mode, Basis & Grain/Bale controls
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(tr("Chế độ phân bổ hầm:", "Allocation Mode:"), style = MaterialTheme.typography.labelMedium)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                      selected = allocationMode == HoldAllocationMode.PROPORTIONAL,
                      onClick = { allocationMode = HoldAllocationMode.PROPORTIONAL },
                      label = { Text(tr("Theo tỷ lệ thể tích", "Proportional (Vol)")) },
                      modifier = Modifier.testTag("alloc_mode_proportional")
                    )
                    FilterChip(
                      selected = allocationMode == HoldAllocationMode.MANUAL,
                      onClick = {
                        if (manualWeightTexts.isEmpty() && holdDist.holdResults.isNotEmpty()) {
                          manualWeightTexts = holdDist.holdResults
                            .filter { it.isIncluded }
                            .associate { it.hold.holdNo to "%.1f".format(it.allocatedCargoMt) }
                        }
                        allocationMode = HoldAllocationMode.MANUAL
                      },
                      label = { Text(tr("Bổ bằng tay (MT)", "Manual Input (MT)")) },
                      modifier = Modifier.testTag("alloc_mode_manual")
                    )
                  }

                  Text("${tr("Nguồn hàng phân bổ", "Target Cargo Basis")} (${"%,.2f".format(holdDist.targetCargoMt)} MT):", style = MaterialTheme.typography.labelMedium)
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HoldCompareBasis.entries.forEach { basis ->
                      FilterChip(
                        selected = compareBasis == basis,
                        onClick = { compareBasis = basis },
                        label = {
                          Text(
                            when (basis) {
                              HoldCompareBasis.DECLARED -> "Cargo Declared"
                              HoldCompareBasis.MAX_LOADABLE -> "Max Load"
                              HoldCompareBasis.NOMINATION -> "C/P Nom."
                            },
                            maxLines = 1
                          )
                        },
                        modifier = Modifier.testTag("compare_basis_${basis.code.lowercase()}")
                      )
                    }
                  }
                  if (compareBasis == HoldCompareBasis.DECLARED && currentCalc.cargoDeclaredToLoad <= 0.0) {
                    Text(
                      text = tr(
                        "Chưa nhập Cargo Declared to Load ở mục 2 — đang tạm dùng Max Loadable (${"%,.1f".format(summary.maxLoadableCargo)} MT).",
                        "Cargo Declared to Load is empty in Section 2 — falling back to Max Loadable (${"%,.1f".format(summary.maxLoadableCargo)} MT)."
                      ),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }

                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                      selected = !useBaleVolume,
                      onClick = { useBaleVolume = false },
                      label = { Text(tr("Dung tích Grain", "Grain Capacity")) }
                    )
                    FilterChip(
                      selected = useBaleVolume,
                      onClick = { useBaleVolume = true },
                      label = { Text(tr("Dung tích Bale", "Bale Capacity")) }
                    )
                  }
                }

                // Manual allocation balance card
                if (allocationMode == HoldAllocationMode.MANUAL) {
                  val diff = holdDist.allocationDifferenceMt
                  val isBalanced = abs(diff) <= 0.5
                  val balanceBg = when {
                    isBalanced -> MaterialTheme.colorScheme.secondaryContainer
                    diff > 0 -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.tertiaryContainer
                  }
                  val balanceFg = when {
                    isBalanced -> MaterialTheme.colorScheme.onSecondaryContainer
                    diff > 0 -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onTertiaryContainer
                  }
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = balanceBg,
                    modifier = Modifier.fillMaxWidth().testTag("manual_allocation_balance_card")
                  ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("Cân đối bổ hàng bằng tay", "Manual Allocation Balance"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = balanceFg)
                        Text(
                          text = when {
                            isBalanced -> tr("ĐÃ ĐỦ LƯỢNG", "BALANCED")
                            diff > 0 -> "${tr("VƯỢT", "EXCESS")} +${"%,.1f".format(diff)} MT"
                            else -> "${tr("CÒN THIẾU", "SHORT")} ${"%,.1f".format(-diff)} MT"
                          },
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          color = balanceFg
                        )
                      }
                      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${tr("Mục tiêu", "Target")} (${when (compareBasis) {
                          HoldCompareBasis.DECLARED -> "Cargo Declared"
                          HoldCompareBasis.MAX_LOADABLE -> "Max Load"
                          HoldCompareBasis.NOMINATION -> "C/P Nom."
                        }}): ${"%,.1f".format(holdDist.targetCargoMt)} MT", style = MaterialTheme.typography.bodySmall, color = balanceFg)
                        Text("${tr("Đã bổ", "Allocated")}: ${"%,.1f".format(holdDist.totalAllocatedCargoMt)} MT", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = balanceFg)
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                          onClick = {
                            val prop = MaxLoadCalculator.calculateHoldDistribution(
                              vessel = workingVessel,
                              calc = currentCalc.copy(allocationMode = HoldAllocationMode.PROPORTIONAL.code),
                              maxLoadableCargo = summary.maxLoadableCargo
                            )
                            manualWeightTexts = prop.holdResults
                              .filter { it.isIncluded }
                              .associate { it.hold.holdNo to "%.1f".format(it.allocatedCargoMt) }
                          },
                          modifier = Modifier.weight(1f).testTag("autofill_manual_proportional_button"),
                          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                          Text(tr("Điền theo tỷ lệ", "Fill by Volume %"), maxLines = 1)
                        }
                        OutlinedButton(
                          onClick = { manualWeightTexts = emptyMap() },
                          modifier = Modifier.weight(1f).testTag("clear_manual_weights_button"),
                          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                          Text(tr("Xóa về 0", "Clear to 0"), maxLines = 1)
                        }
                      }
                    }
                  }
                }

                // Dual Verdict Summary Cards: Volume Sufficiency & Tanktop Strength
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                  VerdictStatusCard(
                    title = tr("THỂ TÍCH HẦM", "HOLD CAPACITY"),
                    isOk = holdDist.isAllVolumeSufficient,
                    statusLabel = if (holdDist.isAllVolumeSufficient) tr("ĐỦ THỂ TÍCH", "SUFFICIENT") else tr("THIẾU THỂ TÍCH", "INSUFFICIENT"),
                    line1 = "${tr("Cần", "Req.")}: ${"%,.0f".format(holdDist.totalRequiredCargoVolumeM3)} m³",
                    line2 = "${tr("Hầm", "Avail.")}: ${"%,.0f".format(holdDist.totalActiveHoldVolumeM3)} m³ (${"%.1f".format(holdDist.overallVolumeFillPct)}%)",
                    line3 = if (holdDist.overallVolumeMarginM3 >= 0) {
                      "${tr("Còn dư", "Margin")}: +${"%,.0f".format(holdDist.overallVolumeMarginM3)} m³"
                    } else {
                      "${tr("Thiếu", "Short")}: ${"%,.0f".format(holdDist.overallVolumeMarginM3)} m³"
                    },
                    modifier = Modifier.weight(1f).testTag("hold_volume_verdict_card")
                  )

                  VerdictStatusCard(
                    title = "TANKTOP STRENGTH",
                    isOk = holdDist.isAllTanktopSafe,
                    statusLabel = if (holdDist.isAllTanktopSafe) tr("ĐẠT TANKTOP", "SAFE TANKTOP") else tr("VƯỢT TẢI", "OVERLOADED"),
                    line1 = "${tr("Tối đa đáy", "Max Load")}: ${"%,.0f".format(holdDist.totalPermissibleTanktopWeightMt)} MT",
                    line2 = "${tr("Mức tải cao nhất", "Peak Load")}: ${"%.1f".format(holdDist.maxTanktopUtilizationPct)}%",
                    line3 = if (holdDist.isAllTanktopSafe) {
                      tr("Tất cả ${holdDist.activeHoldCount} hầm an toàn", "All ${holdDist.activeHoldCount} holds safe")
                    } else {
                      "${tr("Quá tải hầm", "Overload Holds")}: ${holdDist.overloadedHoldNos.joinToString(", ")}"
                    },
                    modifier = Modifier.weight(1f).testTag("hold_tanktop_verdict_card")
                  )
                }

                if (hasUnsavedHolds) {
                  OutlinedButton(
                    onClick = {
                      onUpdateVesselHolds(workingVessel)
                      hasUnsavedHolds = false
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_hold_specs_button"),
                    shape = RoundedCornerShape(12.dp)
                  ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Lưu thông số Tanktop & Capacity vào hồ sơ tàu", "Save Tanktop & Capacity to Vessel Profile"))
                  }
                }

                HorizontalDivider()

                // Per-hold breakdown cards with direct inline inputs
                holdDist.holdResults.forEachIndexed { idx, res ->
                  val holdNo = res.hold.holdNo
                  val capText = if (useBaleVolume) {
                    holdBaleTexts[holdNo] ?: formatDecimalClean(res.hold.baleVolumeM3)
                  } else {
                    holdGrainTexts[holdNo] ?: formatDecimalClean(res.hold.grainVolumeM3)
                  }
                  val areaText = holdAreaTexts[holdNo] ?: formatDecimalClean(res.hold.tanktopAreaM2)
                  val tanktopText = holdTanktopTexts[holdNo] ?: formatDecimalClean(res.hold.maxTanktopStrengthMtPerM2)
                  val manualText = manualWeightTexts[holdNo] ?: ""

                  HoldAllocationRowCard(
                    res = res,
                    isManualMode = allocationMode == HoldAllocationMode.MANUAL,
                    useBaleVolume = useBaleVolume,
                    manualWeightText = manualText,
                    capacityText = capText,
                    tanktopAreaText = areaText,
                    tanktopStrengthText = tanktopText,
                    onManualWeightChange = { raw ->
                      manualWeightTexts = manualWeightTexts.toMutableMap().apply { put(holdNo, raw) }
                    },
                    onCapacityChange = { raw ->
                      if (useBaleVolume) {
                        holdBaleTexts = holdBaleTexts.toMutableMap().apply { put(holdNo, raw) }
                      } else {
                        holdGrainTexts = holdGrainTexts.toMutableMap().apply { put(holdNo, raw) }
                      }
                      val parsed = (raw.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                      val updatedHolds = workingVessel.sortedHolds().map { h ->
                        if (h.holdNo == holdNo) {
                          if (useBaleVolume) h.copy(baleVolumeM3 = parsed) else h.copy(grainVolumeM3 = parsed)
                        } else h
                      }
                      workingVessel = workingVessel.copy(cargoHolds = updatedHolds)
                      hasUnsavedHolds = true
                    },
                    onTanktopStrengthChange = { raw ->
                      holdTanktopTexts = holdTanktopTexts.toMutableMap().apply { put(holdNo, raw) }
                      val parsed = (raw.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                      val updatedHolds = workingVessel.sortedHolds().map { h ->
                        if (h.holdNo == holdNo) h.copy(maxTanktopStrengthMtPerM2 = parsed) else h
                      }
                      workingVessel = workingVessel.copy(cargoHolds = updatedHolds)
                      hasUnsavedHolds = true
                    },
                    onTanktopAreaChange = { raw ->
                      holdAreaTexts = holdAreaTexts.toMutableMap().apply { put(holdNo, raw) }
                      val parsed = (raw.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                      val updatedHolds = workingVessel.sortedHolds().map { h ->
                        if (h.holdNo == holdNo) h.copy(tanktopAreaM2 = parsed) else h
                      }
                      workingVessel = workingVessel.copy(cargoHolds = updatedHolds)
                      hasUnsavedHolds = true
                    },
                    onToggleInclude = { checked ->
                      excludedHoldNos = if (checked) {
                        excludedHoldNos - holdNo
                      } else {
                        excludedHoldNos + holdNo
                      }
                    },
                    onEditHold = { editingHoldIndex = idx }
                  )
                }

                OutlinedButton(
                  onClick = {
                    val base = TrimmingCalculator.buildProjectFromMaxLoad(
                      vessel = workingVessel,
                      meanDraft = summary.effectiveSaltWaterDraft,
                      plannedByHold = holdDist.holdResults.associate { it.hold.holdNo to it.allocatedCargoMt },
                      calcTitle = currentCalc.displayFileName
                    )
                    onOpenTrimmingWithHolds(base)
                  },
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("maxload_open_trimming_btn"),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(tr("Tính Trimming Hầm 1,2,3 (Table & LCF)", "Calculate Hold Trimming (Table & LCF)"))
                }
              }
            }
          }
        }
      }
    }
  }

  val sortedHolds = remember(workingVessel) { workingVessel.sortedHolds() }
  val editHoldIdx = editingHoldIndex
  if (editHoldIdx != null && editHoldIdx in sortedHolds.indices) {
    MaxLoadHoldEditDialog(
      hold = sortedHolds[editHoldIdx],
      onDismiss = { editingHoldIndex = null },
      onConfirm = { updatedHold ->
        val mutable = sortedHolds.toMutableList()
        mutable[editHoldIdx] = updatedHold
        val sortedUpdated = mutable.sortedBy { it.holdNo }
        val updatedVessel = workingVessel.copy(cargoHolds = sortedUpdated)
        workingVessel = updatedVessel
        syncHoldInputMaps(sortedUpdated)
        hasUnsavedHolds = false
        onUpdateVesselHolds(updatedVessel)
        editingHoldIndex = null
      }
    )
  }

  if (showSaveNameDialog) {
    AlertDialog(
      onDismissRequest = { showSaveNameDialog = false },
      title = { Text(tr("Lưu file Max Loadable", "Save Max Loadable File")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = pendingSaveFileName,
            onValueChange = { pendingSaveFileName = it },
            label = { Text(tr("Tên file lưu", "File Name")) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("save_maxload_filename_dialog_input")
          )
          if (initialCalc.id.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(tr("Hình thức lưu:", "Save Mode:"), style = MaterialTheme.typography.labelMedium)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                  selected = !saveAsNewFile,
                  onClick = { saveAsNewFile = false },
                  label = { Text(tr("Ghi đè file này", "Overwrite")) },
                  modifier = Modifier.testTag("save_overwrite_chip")
                )
                FilterChip(
                  selected = saveAsNewFile,
                  onClick = { saveAsNewFile = true },
                  label = { Text(tr("Lưu thành file mới", "Save as New")) },
                  modifier = Modifier.testTag("save_as_new_chip")
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val resolvedName = pendingSaveFileName.trim().ifBlank { calcToSave.displayFileName }
            fileName = resolvedName
            if (hasUnsavedHolds) {
              onUpdateVesselHolds(workingVessel)
              hasUnsavedHolds = false
            }
            val payload = calcToSave.copy(
              id = if (saveAsNewFile) "" else calcToSave.id,
              fileName = resolvedName
            )
            showSaveNameDialog = false
            onSave(payload)
          },
          enabled = pendingSaveFileName.trim().isNotEmpty(),
          modifier = Modifier.testTag("confirm_save_maxload_filename_button")
        ) {
          Text(tr("Lưu file", "Save"))
        }
      },
      dismissButton = {
        TextButton(onClick = { showSaveNameDialog = false }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }
}

@Composable
private fun VerdictStatusCard(
  title: String,
  isOk: Boolean,
  statusLabel: String,
  line1: String,
  line2: String,
  line3: String,
  modifier: Modifier = Modifier
) {
  val bg = if (isOk) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
  val fg = if (isOk) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = bg,
    border = BorderStroke(1.5.dp, if (isOk) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(title, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
          imageVector = if (isOk) Icons.Filled.CheckCircle else Icons.Filled.Warning,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(16.dp)
        )
        Text(statusLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = fg)
      }
      Text(line1, style = MaterialTheme.typography.bodySmall, color = fg)
      Text(line2, style = MaterialTheme.typography.bodySmall, color = fg)
      Text(line3, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg)
    }
  }
}

@Composable
private fun HoldAllocationRowCard(
  res: HoldAllocationResult,
  isManualMode: Boolean,
  useBaleVolume: Boolean,
  manualWeightText: String,
  capacityText: String,
  tanktopAreaText: String,
  tanktopStrengthText: String,
  onManualWeightChange: (String) -> Unit,
  onCapacityChange: (String) -> Unit,
  onTanktopStrengthChange: (String) -> Unit,
  onTanktopAreaChange: (String) -> Unit,
  onToggleInclude: (Boolean) -> Unit,
  onEditHold: () -> Unit
) {
  val borderColor = when {
    !res.isIncluded -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    !res.isTanktopSafe || !res.isVolumeSufficient -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
  }
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (res.isIncluded) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f),
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth().testTag("hold_alloc_${res.hold.holdNo}")
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Checkbox(
            checked = res.isIncluded,
            onCheckedChange = onToggleInclude
          )
          Column {
            Text(
              text = res.hold.name,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (res.isIncluded) {
                if (isManualMode) "${tr("Chiếm", "Share")} ${"%.1f".format(res.volumeRatioPct)}% ${tr("mục tiêu", "of target")}"
                else "${tr("Tỷ lệ thể tích", "Vol. Share")}: ${"%.1f".format(res.volumeRatioPct)}%"
              } else tr("Bỏ qua không xếp hàng", "Excluded"),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "${"%,.1f".format(res.allocatedCargoMt)} MT",
            style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
            color = if (res.isIncluded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
          )
          IconButton(onClick = onEditHold, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Edit, contentDescription = tr("Sửa đầy đủ thông số hầm", "Edit hold specs"), modifier = Modifier.size(18.dp))
          }
        }
      }

      if (res.isIncluded && isManualMode) {
        NumericInputField(
          value = manualWeightText,
          onValueChange = onManualWeightChange,
          label = "${tr("Bổ hàng bằng tay", "Manual Cargo")} (Hold ${res.hold.holdNo})",
          suffix = "MT",
          modifier = Modifier.fillMaxWidth().testTag("manual_hold_weight_${res.hold.holdNo}")
        )
      }

      // Direct inline Capacity, Tanktop Strength & Area inputs per hold
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        NumericInputField(
          value = capacityText,
          onValueChange = onCapacityChange,
          label = if (useBaleVolume) "Cap. Bale" else "Capacity",
          suffix = "m³",
          modifier = Modifier.weight(1f).testTag("hold_cap_${res.hold.holdNo}")
        )
        NumericInputField(
          value = tanktopStrengthText,
          onValueChange = onTanktopStrengthChange,
          label = "Tanktop",
          suffix = "MT/m²",
          modifier = Modifier.weight(1f).testTag("hold_tanktop_${res.hold.holdNo}")
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        NumericInputField(
          value = tanktopAreaText,
          onValueChange = onTanktopAreaChange,
          label = tr("Diện tích đáy hầm", "Tanktop Area"),
          suffix = "m²",
          modifier = Modifier.weight(1f).testTag("hold_area_${res.hold.holdNo}")
        )
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
              text = tr("Giới hạn Tanktop", "Tanktop Limit"),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "${"%,.0f".format(res.permissibleTanktopWeightMt)} MT",
              style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface
            )
          }
        }
      }

      if (res.isIncluded) {
        // Volume bar
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(
            text = "${tr("Thể tích", "Volume")}: ${"%,.0f".format(res.requiredVolumeM3)} / ${"%,.0f".format(res.holdCapacityM3)} m³ (${"%.1f".format(res.volumeFillPct)}%)",
            style = MaterialTheme.typography.bodySmall
          )
          Text(
            text = if (res.isVolumeSufficient) tr("ĐỦ", "OK") else tr("TRÀN", "OVER"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (res.isVolumeSufficient) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
          )
        }
        LinearProgressIndicator(
          progress = { (res.volumeFillPct / 100.0).toFloat().coerceIn(0f, 1f) },
          color = if (res.isVolumeSufficient) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
          modifier = Modifier.fillMaxWidth().height(6.dp)
        )

        // Tanktop bar
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(
            text = "Tanktop: ${"%.2f".format(res.appliedTanktopMtPerM2)} / ${"%.2f".format(res.hold.maxTanktopStrengthMtPerM2)} MT/m² (Max ${"%,.0f".format(res.permissibleTanktopWeightMt)} MT)",
            style = MaterialTheme.typography.bodySmall
          )
          Text(
            text = if (res.isTanktopSafe) tr("ĐẠT", "OK") else tr("QUÁ TẢI", "OVER"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (res.isTanktopSafe) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
          )
        }
        LinearProgressIndicator(
          progress = { (res.tanktopUtilizationPct / 100.0).toFloat().coerceIn(0f, 1f) },
          color = if (res.isTanktopSafe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
          modifier = Modifier.fillMaxWidth().height(6.dp)
        )
      }
    }
  }
}

private fun formatDecimalClean(value: Double): String {
  if (value == 0.0) return "0"
  return if (value % 1.0 == 0.0) value.toLong().toString()
  else value.toBigDecimal().stripTrailingZeros().toPlainString()
}

@Composable
private fun MaxLoadHoldEditDialog(
  hold: CargoHoldSpec,
  onDismiss: () -> Unit,
  onConfirm: (CargoHoldSpec) -> Unit
) {
  var grainText by remember { mutableStateOf(hold.grainVolumeM3.toString()) }
  var baleText by remember { mutableStateOf(hold.baleVolumeM3.toString()) }
  var areaText by remember { mutableStateOf(hold.tanktopAreaM2.toString()) }
  var strengthText by remember { mutableStateOf(hold.maxTanktopStrengthMtPerM2.toString()) }
  var lcgText by remember { mutableStateOf("%.2f".format(hold.lcgMeters)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${tr("Sửa", "Edit")} ${hold.name}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(grainText, { grainText = it }, "Grain (m³)", modifier = Modifier.weight(1f))
          NumericInputField(baleText, { baleText = it }, "Bale (m³)", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(areaText, { areaText = it }, tr("Đáy hầm (m²)", "Area (m²)"), modifier = Modifier.weight(1f))
          NumericInputField(strengthText, { strengthText = it }, "Tanktop (MT/m²)", modifier = Modifier.weight(1f))
        }
        NumericInputField(lcgText, { lcgText = it }, tr("LCG hầm (+Lái / -Mũi)", "Hold LCG (+Aft / -Fwd)"), "m", modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(
            hold.copy(
              grainVolumeM3 = (grainText.toDoubleOrNull() ?: hold.grainVolumeM3).coerceAtLeast(0.0),
              baleVolumeM3 = (baleText.toDoubleOrNull() ?: hold.baleVolumeM3).coerceAtLeast(0.0),
              tanktopAreaM2 = (areaText.toDoubleOrNull() ?: hold.tanktopAreaM2).coerceAtLeast(0.0),
              maxTanktopStrengthMtPerM2 = (strengthText.toDoubleOrNull() ?: hold.maxTanktopStrengthMtPerM2).coerceAtLeast(0.0),
              lcgMeters = lcgText.toDoubleOrNull() ?: hold.lcgMeters,
            )
          )
        }
      ) { Text(tr("Cập nhật", "Update")) }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) }
    }
  )
}

@Composable
private fun HeroMini(label: String, value: String) {
  Column {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primaryContainer)
    Text(value, style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimary)
  }
}

@Composable
private fun CalcLine(
  label: String,
  value: String,
  bold: Boolean = false,
  highlighted: Boolean = false,
  highlightedSecondary: Boolean = false
) {
  if (highlighted || highlightedSecondary) {
    val bg = if (highlightedSecondary) {
      MaterialTheme.colorScheme.secondaryContainer
    } else {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    }
    val fg = if (highlightedSecondary) {
      MaterialTheme.colorScheme.onSecondaryContainer
    } else {
      MaterialTheme.colorScheme.onPrimaryContainer
    }
    val valColor = if (highlightedSecondary) {
      MaterialTheme.colorScheme.onSecondaryContainer
    } else {
      MaterialTheme.colorScheme.primary
    }
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = bg,
      border = if (highlightedSecondary) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary) else null,
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
          color = fg,
          modifier = Modifier.weight(1f)
        )
        Text(
          text = value,
          style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
          color = valColor
        )
      }
    }
  } else {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = label,
        style = if (bold) MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f)
      )
      Text(
        text = value,
        style = if (bold) MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold) else MonoNumericStyles.ValueSmall,
        color = if (bold) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
      )
    }
  }
}

@Composable
private fun ZoneOverloadWarningBanner(
  summary: MaxLoadSummary,
  selectedSeason: LoadLineSeason,
  onApplyLimitDraft: (Double, LoadLineSeason?) -> Unit
) {
  val overChecks = listOfNotNull(
    summary.loadPortZoneCheck.takeIf { it.isOverLimit }?.let { "Loadport Zone" to it },
    summary.disportZoneCheck.takeIf { it.isOverLimit }?.let { "Disport Zone" to it }
  )
  if (overChecks.isEmpty()) return

  val strictestCheck: ZoneLimitEvaluation? = overChecks
    .map { it.second }
    .filter { it.zoneDraftLimitMeters != null && it.zoneDraftLimitMeters > 0.0 }
    .minByOrNull { it.zoneDraftLimitMeters!! }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.errorContainer,
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
    modifier = Modifier.fillMaxWidth().testTag("zone_overload_warning_banner")
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(
          imageVector = Icons.Filled.Error,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(20.dp)
        )
        Text(
          text = tr("CẢNH BÁO: MAX LOAD CAO HƠN VÙNG ĐÃ ĐẶT!", "WARNING: MAX LOAD EXCEEDS SELECTED ZONE!"),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onErrorContainer
        )
      }

      overChecks.forEach { (portTitle, check) ->
        val detail = if (check.zoneMaxLoadableMt != null && check.zoneDraftLimitMeters != null) {
          tr(
            "• $portTitle [${check.zoneLabel}]: Max Load tính ra (${"%,.2f".format(summary.maxLoadableCargo)} MT) cao hơn giới hạn vùng (${"%,.2f".format(check.zoneMaxLoadableMt)} MT @ ${"%.3f".format(check.zoneDraftLimitMeters)}m) → Vượt +${"%,.2f".format(check.excessCargoMt)} MT (+${"%.3f".format(check.excessDraftMeters)}m).",
            "• $portTitle [${check.zoneLabel}]: Calculated Max Load (${"%,.2f".format(summary.maxLoadableCargo)} MT) exceeds zone limit (${"%,.2f".format(check.zoneMaxLoadableMt)} MT @ ${"%.3f".format(check.zoneDraftLimitMeters)}m) by +${"%,.2f".format(check.excessCargoMt)} MT (+${"%.3f".format(check.excessDraftMeters)}m)."
          )
        } else {
          tr(
            "• $portTitle [${check.zoneLabel}]: Mớn mùa [${selectedSeason.shortCode}] đang chọn cho phép tải cao hơn vùng đã đặt [${check.zoneLabel}]. Hãy nhập bảng mớn các mùa để tính mức chênh lệch MT chính xác.",
            "• $portTitle [${check.zoneLabel}]: Selected [${selectedSeason.shortCode}] seasonal draft exceeds [${check.zoneLabel}] zone limit. Enter seasonal drafts to calculate exact MT excess."
          )
        }
        Text(
          text = detail,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer
        )
      }

      if (strictestCheck?.zoneDraftLimitMeters != null) {
        OutlinedButton(
          onClick = {
            onApplyLimitDraft(strictestCheck.zoneDraftLimitMeters, strictestCheck.parsedSeason)
          },
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
          modifier = Modifier.fillMaxWidth().height(44.dp).testTag("apply_strictest_zone_limit_btn"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text(
            text = tr(
              "Hạ về giới hạn vùng ${strictestCheck.parsedSeason?.shortCode ?: ""} (${"%.3f".format(strictestCheck.zoneDraftLimitMeters)} m)",
              "Apply zone limit ${strictestCheck.parsedSeason?.shortCode ?: ""} (${"%.3f".format(strictestCheck.zoneDraftLimitMeters)} m)"
            ),
            color = MaterialTheme.colorScheme.onErrorContainer,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

