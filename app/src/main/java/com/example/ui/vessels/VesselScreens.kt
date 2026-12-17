package com.example.ui.vessels

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.local.AppLanguage
import com.example.domain.HydrostaticExcelCodec
import com.example.domain.ShipDataPackageCodec
import com.example.model.CargoHoldSpec
import com.example.model.DraftMarkOption
import com.example.model.DraftMarkRules
import com.example.model.HydrostaticRow
import com.example.model.SampleVesselPresets
import com.example.model.SeasonalLoadLineDrafts
import com.example.model.Vessel
import com.example.ui.UiState
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import java.io.File
import java.io.FileOutputStream

@Composable
fun VesselListScreen(
  vesselsState: UiState<List<Vessel>>,
  onCreateVessel: () -> Unit,
  onCreateSampleVessel: () -> Unit,
  onEditVessel: (Vessel) -> Unit,
  onDeleteVessel: (String) -> Unit,
  onStartSurveyWithVessel: (Vessel) -> Unit,
  onImportVessels: (List<Vessel>) -> Unit = {},
  onShowMessage: (String) -> Unit = {},
  modifier: Modifier = Modifier
) {
  var vesselToDelete by remember { mutableStateOf<Vessel?>(null) }
  var pendingExportVessels by remember { mutableStateOf<List<Vessel>>(emptyList()) }
  var showFleetExportMenu by remember { mutableStateOf(false) }

  val context = LocalContext.current
  val lang = LocalAppLanguage.current

  val importShipDataLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      val result = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          ShipDataPackageCodec.importFromStream(stream).getOrThrow()
        } ?: error(str(lang, "Không thể mở file đã chọn.", "Unable to open selected file."))
      }
      result.onSuccess { imported ->
        onImportVessels(imported)
      }.onFailure { err ->
        onShowMessage(
          str(
            lang,
            "Lỗi nhập Ship Data: ${err.localizedMessage ?: "File .json không hợp lệ"}",
            "Ship Data import error: ${err.localizedMessage ?: "Invalid .json file"}"
          )
        )
      }
    }
  }

  val exportShipDataLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri: Uri? ->
    val target = pendingExportVessels
    if (uri != null && target.isNotEmpty()) {
      val result = runCatching {
        val bytes = ShipDataPackageCodec.exportToBytes(target)
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(bytes)
        } ?: error(str(lang, "Không thể ghi file.", "Unable to write file."))
      }
      result.onSuccess {
        val msg = if (target.size == 1) {
          str(
            lang,
            "Đã xuất Ship Data tàu \"${target.first().name}\" ra file .json",
            "Exported Ship Data for \"${target.first().name}\" to .json"
          )
        } else {
          str(
            lang,
            "Đã xuất Ship Data ${target.size} tàu ra file .json",
            "Exported Ship Data for ${target.size} vessels to .json"
          )
        }
        onShowMessage(msg)
      }.onFailure { err ->
        onShowMessage(
          str(
            lang,
            "Lỗi xuất file: ${err.localizedMessage ?: "Không xác định"}",
            "Export failed: ${err.localizedMessage ?: "Unknown"}"
          )
        )
      }
    }
  }

  val launchImportFile = {
    importShipDataLauncher.launch(arrayOf("application/json", "text/plain", "text/*", "*/*"))
  }

  val launchExportToFile: (List<Vessel>) -> Unit = { target ->
    if (target.isNotEmpty()) {
      pendingExportVessels = target
      exportShipDataLauncher.launch(ShipDataPackageCodec.suggestedFileName(target))
    }
  }

  val launchShareToDevice: (List<Vessel>) -> Unit = { target ->
    if (target.isNotEmpty()) {
      shareShipDataPackage(context, target, lang).onFailure { err ->
        onShowMessage(
          str(
            lang,
            "Không thể chia sẻ file: ${err.localizedMessage ?: "Lỗi"}",
            "Unable to share file: ${err.localizedMessage ?: "Error"}"
          )
        )
      }
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    when (vesselsState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(
            text = vesselsState.message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error
          )
        }
      }
      is UiState.Success -> {
        val vessels = vesselsState.data
        if (vessels.isEmpty()) {
          Column(
            modifier = Modifier
              .widthIn(max = 560.dp)
              .fillMaxSize()
              .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(76.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.DirectionsBoat,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(38.dp)
                )
              }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
              text = tr("Chưa có hồ sơ tàu nào", "No vessel profiles yet"),
              style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = tr(
                "Nhập thông số tàu (LBP, Lightship, khoảng cách thước mớn và Bảng thủy tĩnh) hoặc nhập trực tiếp từ file Ship Data (.json) chuyển từ máy khác.",
                "Enter vessel particulars (LBP, Lightship, draft marks, Hydrostatic Table) or import a portable Ship Data (.json) file from another device."
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
              onClick = onCreateVessel,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_first_vessel_button"),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Filled.Add, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(tr("Nhập thông số tàu mới", "Add new vessel particulars"))
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = launchImportFile,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("import_ship_data_empty_btn"),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Filled.FileUpload, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(tr("Nhập Ship Data từ file (.json)", "Import Ship Data from file (.json)"))
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = onCreateSampleVessel,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_sample_vessel_button"),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Filled.Anchor, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(tr("Thêm tàu mẫu Supramax (56,800 DWT)", "Add sample Supramax (56,800 DWT)"))
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            item {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = tr("Đội tàu đã lưu (${vessels.size})", "Saved fleet (${vessels.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                  )
                  TextButton(onClick = onCreateSampleVessel) {
                    Text(tr("+ Tàu mẫu", "+ Sample vessel"))
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  OutlinedButton(
                    onClick = launchImportFile,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("import_ship_data_btn"),
                    shape = RoundedCornerShape(12.dp)
                  ) {
                    Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Nhập từ file", "Import file"), maxLines = 1)
                  }
                  Box(modifier = Modifier.weight(1f)) {
                    FilledTonalButton(
                      onClick = { showFleetExportMenu = true },
                      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_all_ship_data_btn"),
                      shape = RoundedCornerShape(12.dp)
                    ) {
                      Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(tr("Xuất tất cả", "Export all"), maxLines = 1)
                    }
                    DropdownMenu(
                      expanded = showFleetExportMenu,
                      onDismissRequest = { showFleetExportMenu = false }
                    ) {
                      DropdownMenuItem(
                        text = { Text(tr("Lưu ra file (.json)", "Save to file (.json)")) },
                        leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null) },
                        onClick = {
                          showFleetExportMenu = false
                          launchExportToFile(vessels)
                        },
                        modifier = Modifier.testTag("export_all_save_file_item")
                      )
                      DropdownMenuItem(
                        text = { Text(tr("Gửi file cho máy khác", "Share file to another device")) },
                        leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                        onClick = {
                          showFleetExportMenu = false
                          launchShareToDevice(vessels)
                        },
                        modifier = Modifier.testTag("export_all_share_item")
                      )
                    }
                  }
                }
              }
            }
            items(vessels, key = { it.id }) { vessel ->
              VesselCard(
                vessel = vessel,
                onEdit = { onEditVessel(vessel) },
                onDelete = { vesselToDelete = vessel },
                onStartSurvey = { onStartSurveyWithVessel(vessel) },
                onSaveToFile = { launchExportToFile(listOf(vessel)) },
                onShareToDevice = { launchShareToDevice(listOf(vessel)) }
              )
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = onCreateVessel,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("fab_add_vessel"),
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
      Icon(Icons.Filled.Add, contentDescription = tr("Thêm tàu mới", "Add new vessel"))
    }
  }

  if (vesselToDelete != null) {
    AlertDialog(
      onDismissRequest = { vesselToDelete = null },
      title = { Text(tr("Xóa hồ sơ tàu?", "Delete vessel profile?")) },
      text = {
        Text(
          tr(
            "Bạn có chắc muốn xóa tàu ${vesselToDelete?.name} khỏi danh sách?",
            "Are you sure you want to remove ${vesselToDelete?.name} from the fleet list?"
          )
        )
      },
      confirmButton = {
        Button(
          onClick = {
            vesselToDelete?.let { onDeleteVessel(it.id) }
            vesselToDelete = null
          }
        ) {
          Text(tr("Xóa", "Delete"))
        }
      },
      dismissButton = {
        TextButton(onClick = { vesselToDelete = null }) {
          Text(tr("Hủy", "Cancel"))
        }
      }
    )
  }
}

@Composable
private fun VesselCard(
  vessel: Vessel,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onStartSurvey: () -> Unit,
  onSaveToFile: () -> Unit,
  onShareToDevice: () -> Unit
) {
  var showExportMenu by remember { mutableStateOf(false) }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("vessel_card_${vessel.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = vessel.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
          )
          val meta = listOfNotNull(
            vessel.imoNumber.takeIf { it.isNotBlank() }?.let { "IMO $it" },
            vessel.callSign.takeIf { it.isNotBlank() },
            vessel.flag.takeIf { it.isNotBlank() }
          ).joinToString(" • ")
          if (meta.isNotBlank()) {
            Text(
              text = meta,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Row {
          Box {
            IconButton(
              onClick = { showExportMenu = true },
              modifier = Modifier.testTag("export_vessel_${vessel.id}")
            ) {
              Icon(
                Icons.Filled.Share,
                contentDescription = tr("Xuất / Chia sẻ Ship Data", "Export / Share Ship Data"),
                tint = MaterialTheme.colorScheme.primary
              )
            }
            DropdownMenu(
              expanded = showExportMenu,
              onDismissRequest = { showExportMenu = false }
            ) {
              DropdownMenuItem(
                text = { Text(tr("Lưu Ship Data (.json)", "Save Ship Data (.json)")) },
                leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null) },
                onClick = {
                  showExportMenu = false
                  onSaveToFile()
                },
                modifier = Modifier.testTag("save_vessel_file_${vessel.id}")
              )
              DropdownMenuItem(
                text = { Text(tr("Gửi file cho máy khác", "Share file to another device")) },
                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                onClick = {
                  showExportMenu = false
                  onShareToDevice()
                },
                modifier = Modifier.testTag("share_vessel_file_${vessel.id}")
              )
            }
          }
          IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_vessel_${vessel.id}")) {
            Icon(Icons.Filled.Edit, contentDescription = tr("Sửa thông số tàu", "Edit vessel particulars"))
          }
          IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_vessel_${vessel.id}")) {
            Icon(Icons.Filled.Delete, contentDescription = tr("Xóa tàu", "Delete vessel"), tint = MaterialTheme.colorScheme.error)
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        VesselStat("LBP", "${"%.2f".format(vessel.lbp)} m")
        VesselStat("Lightship", "${"%.1f".format(vessel.lightShip)} MT")
        VesselStat(
          tr("Hầm hàng", "Holds"),
          if (vessel.cargoHolds.isNotEmpty()) tr("${vessel.cargoHolds.size} hầm", "${vessel.cargoHolds.size} holds") else tr("Chưa cài", "Not set")
        )
        VesselStat(tr("Thủy tĩnh", "Hydrostatic"), tr("${vessel.hydrostaticRows.size} mốc", "${vessel.hydrostaticRows.size} rows"))
      }

      FilledTonalButton(
        onClick = onStartSurvey,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_survey_${vessel.id}"),
        shape = RoundedCornerShape(12.dp)
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(tr("Tạo giám định mớn nước cho tàu này", "Create draft survey for this vessel"))
      }
    }
  }
}

private fun shareShipDataPackage(
  context: Context,
  vessels: List<Vessel>,
  lang: AppLanguage
): Result<String> = runCatching {
  val fileName = ShipDataPackageCodec.suggestedFileName(vessels)
  val dir = File(context.cacheDir, "exports").apply { mkdirs() }
  val outFile = File(dir, fileName)
  FileOutputStream(outFile).use { out ->
    out.write(ShipDataPackageCodec.exportToBytes(vessels))
  }
  val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  val chooserTitle = str(lang, "Gửi Ship Data ($fileName)", "Share Ship Data ($fileName)")
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "application/json"
    putExtra(Intent.EXTRA_STREAM, uri)
    putExtra(Intent.EXTRA_SUBJECT, fileName)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  context.startActivity(Intent.createChooser(intent, chooserTitle))
  fileName
}

@Composable
private fun VesselStat(label: String, value: String) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
      text = value,
      style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VesselEditorScreen(
  initialVessel: Vessel?,
  isSaving: Boolean,
  onSave: (Vessel) -> Unit,
  onBack: () -> Unit,
  onShowMessage: (String) -> Unit = {}
) {
  BackHandler(onBack = onBack)

  var name by remember { mutableStateOf(initialVessel?.name ?: "") }
  var imo by remember { mutableStateOf(initialVessel?.imoNumber ?: "") }
  var callSign by remember { mutableStateOf(initialVessel?.callSign ?: "") }
  var flag by remember { mutableStateOf(initialVessel?.flag ?: "") }
  var lbpText by remember { mutableStateOf((initialVessel?.lbp ?: 182.5).toString()) }
  var breadthText by remember { mutableStateOf((initialVessel?.effectiveBreadth ?: 32.2).let { "%.2f".format(java.util.Locale.US, it).trimEnd('0').trimEnd('.') }) }
  var lightShipText by remember { mutableStateOf((initialVessel?.lightShip ?: 8450.0).toString()) }
  var dwtText by remember { mutableStateOf((initialVessel?.dwt ?: 56800.0).toString()) }
  var stdDensityText by remember { mutableStateOf((initialVessel?.stdDensity ?: 1.025).toString()) }
  val initialActiveOpt = remember(initialVessel) {
    initialVessel?.let { v ->
      v.resolvedDraftMarkOptions().getOrNull(v.resolvedActiveMarkOptionIndex())
    }
  }
  var fwdMarkDist by remember { mutableStateOf(initialActiveOpt?.fwd ?: initialVessel?.fwdMarkDist ?: 1.8) }
  var midMarkDist by remember { mutableStateOf(initialActiveOpt?.mid ?: initialVessel?.midMarkDist ?: 0.0) }
  var aftMarkDist by remember { mutableStateOf(initialActiveOpt?.aft ?: initialVessel?.aftMarkDist ?: 2.4) }
  var markRules by remember { mutableStateOf(initialVessel?.markRules ?: DraftMarkRules()) }
  var seasonTfText by remember { mutableStateOf(initialVessel?.seasonalDrafts?.tropicalFresh?.takeIf { it > 0 }?.toString() ?: "") }
  var seasonFText by remember { mutableStateOf(initialVessel?.seasonalDrafts?.fresh?.takeIf { it > 0 }?.toString() ?: "") }
  var seasonTText by remember { mutableStateOf(initialVessel?.seasonalDrafts?.tropical?.takeIf { it > 0 }?.toString() ?: "") }
  var seasonSText by remember { mutableStateOf(initialVessel?.seasonalDrafts?.summer?.takeIf { it > 0 }?.toString() ?: "") }
  var seasonWText by remember { mutableStateOf(initialVessel?.seasonalDrafts?.winter?.takeIf { it > 0 }?.toString() ?: "") }
  var seasonWnaText by remember { mutableStateOf(initialVessel?.seasonalDrafts?.wna?.takeIf { it > 0 }?.toString() ?: "") }
  var hydroRows by remember {
    mutableStateOf(
      initialVessel?.sortedRows()?.ifEmpty { SampleVesselPresets.supramaxHydrostaticRows() }
        ?: SampleVesselPresets.supramaxHydrostaticRows()
    )
  }
  var cargoHolds by remember {
    mutableStateOf(
      initialVessel?.sortedHolds()?.ifEmpty { SampleVesselPresets.supramaxCargoHolds() }
        ?: SampleVesselPresets.supramaxCargoHolds()
    )
  }

  var editingRowIndex by remember { mutableStateOf<Int?>(null) }
  var showNewRowDialog by remember { mutableStateOf(false) }
  var editingHoldIndex by remember { mutableStateOf<Int?>(null) }
  var showNewHoldDialog by remember { mutableStateOf(false) }
  var hydroSearchQuery by remember { mutableStateOf("") }
  var validationError by remember { mutableStateOf<String?>(null) }
  var excelStatusMessage by remember { mutableStateOf<String?>(null) }
  var showEditorExportMenu by remember { mutableStateOf(false) }
  var pendingEditorExportVessel by remember { mutableStateOf<Vessel?>(null) }
  val context = LocalContext.current
  val lang = LocalAppLanguage.current

  fun buildCurrentVesselOrNull(requireValidName: Boolean): Vessel? {
    val trimmedName = name.trim()
    val lbp = lbpText.toDoubleOrNull()
    val breadthVal = breadthText.toDoubleOrNull() ?: 0.0
    val lightShip = lightShipText.toDoubleOrNull() ?: 0.0
    val dwt = dwtText.toDoubleOrNull() ?: 0.0
    val stdDensity = stdDensityText.toDoubleOrNull() ?: 1.025
    val fwdDist = fwdMarkDist.coerceIn(-50.0, 50.0)
    val midDist = midMarkDist.coerceIn(-50.0, 50.0)
    val aftDist = aftMarkDist.coerceIn(-50.0, 50.0)

    if (requireValidName && trimmedName.isEmpty()) {
      validationError = str(lang, "Vui lòng nhập tên tàu.", "Please enter vessel name.")
      return null
    }
    if (lbp == null || lbp <= 0.0 || lbp > 600.0) {
      validationError = str(lang, "Chiều dài LBP phải lớn hơn 0 và nhỏ hơn 600 m.", "LBP must be greater than 0 and less than 600 m.")
      return null
    }
    if (stdDensity < 0.95 || stdDensity > 1.1) {
      validationError = str(lang, "Tỷ trọng chuẩn bảng thủy tĩnh phải trong khoảng 0.95 – 1.10.", "Hydrostatic standard density must be within 0.95 – 1.10.")
      return null
    }
    if (hydroRows.size < 2) {
      validationError = str(lang, "Bảng thủy tĩnh cần ít nhất 2 mốc mớn nước để nội suy.", "Hydrostatic table requires at least 2 draft rows for interpolation.")
      return null
    }

    validationError = null
    return (initialVessel ?: Vessel()).copy(
      name = trimmedName.ifBlank { "Vessel" },
      imoNumber = imo.trim(),
      callSign = callSign.trim(),
      flag = flag.trim(),
      lbp = lbp,
      breadth = breadthVal.coerceIn(0.0, 120.0),
      lightShip = lightShip.coerceIn(0.0, 500000.0),
      dwt = dwt.coerceIn(0.0, 500000.0),
      stdDensity = stdDensity,
      fwdMarkDist = fwdDist,
      midMarkDist = midDist,
      aftMarkDist = aftDist,
      draftMarkOptions = listOf(
        DraftMarkOption(code = "OPT-1", fwd = fwdDist, mid = midDist, aft = aftDist)
      ),
      activeMarkOptionIndex = 0,
      markRules = DraftMarkRules(
        fwdSteps = markRules.fwdSteps.sortedBy { it.fromDraft },
        midSteps = markRules.midSteps.sortedBy { it.fromDraft },
        aftSteps = markRules.aftSteps.sortedBy { it.fromDraft }
      ),
      seasonalDrafts = SeasonalLoadLineDrafts(
        tropicalFresh = (seasonTfText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        fresh = (seasonFText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        tropical = (seasonTText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        summer = (seasonSText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        winter = (seasonWText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        wna = (seasonWnaText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
      ),
      hydrostaticRows = hydroRows.sortedBy { it.draft },
      cargoHolds = cargoHolds.sortedBy { it.holdNo }
    )
  }

  val exportEditorShipDataLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri: Uri? ->
    val target = pendingEditorExportVessel
    if (uri != null && target != null) {
      val result = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(ShipDataPackageCodec.exportToBytes(listOf(target)))
        } ?: error(str(lang, "Không thể ghi file.", "Unable to write file."))
      }
      result.onSuccess {
        val msg = str(
          lang,
          "Đã xuất Ship Data tàu \"${target.name}\" ra file .json",
          "Exported Ship Data for \"${target.name}\" to .json"
        )
        excelStatusMessage = msg
        onShowMessage(msg)
      }.onFailure { err ->
        validationError = str(
          lang,
          "Lỗi xuất Ship Data: ${err.localizedMessage ?: "Không xác định"}",
          "Ship Data export error: ${err.localizedMessage ?: "Unknown"}"
        )
      }
    }
  }

  val importExcelLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      val displayName = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) cursor.getString(0) else null
        }
      }.getOrNull()

      val result = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          HydrostaticExcelCodec.importFromStream(stream, displayName).getOrThrow()
        } ?: error(str(lang, "Không thể mở file đã chọn.", "Unable to open selected file."))
      }
      result.onSuccess { imported ->
        hydroRows = imported
        validationError = null
        excelStatusMessage = str(
          lang,
          "Đã nhập ${imported.size} mốc thủy tĩnh từ ${displayName ?: "Excel"}.",
          "Imported ${imported.size} hydrostatic rows from ${displayName ?: "Excel"}."
        )
      }.onFailure { err ->
        validationError = str(
          lang,
          "Lỗi nhập Excel: ${err.localizedMessage ?: "Định dạng không hợp lệ"}",
          "Excel import error: ${err.localizedMessage ?: "Invalid format"}"
        )
      }
    }
  }

  val exportXlsxLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
  ) { uri: Uri? ->
    if (uri != null) {
      val result = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          HydrostaticExcelCodec.exportToXlsx(hydroRows, name.ifBlank { "Vessel" }, out)
        } ?: error(str(lang, "Không thể ghi file Excel.", "Unable to write Excel file."))
      }
      result.onSuccess {
        validationError = null
        excelStatusMessage = str(
          lang,
          "Đã xuất ${hydroRows.size} mốc thủy tĩnh ra file Excel (.xlsx).",
          "Exported ${hydroRows.size} hydrostatic rows to Excel (.xlsx)."
        )
      }.onFailure { err ->
        validationError = str(
          lang,
          "Lỗi xuất Excel: ${err.localizedMessage ?: "Không xác định"}",
          "Excel export error: ${err.localizedMessage ?: "Unknown"}"
        )
      }
    }
  }

  val exportCsvLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv")
  ) { uri: Uri? ->
    if (uri != null) {
      val result = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(HydrostaticExcelCodec.exportToCsvBytes(hydroRows))
        } ?: error(str(lang, "Không thể ghi file CSV.", "Unable to write CSV file."))
      }
      result.onSuccess {
        validationError = null
        excelStatusMessage = str(
          lang,
          "Đã xuất ${hydroRows.size} mốc thủy tĩnh ra file CSV.",
          "Exported ${hydroRows.size} hydrostatic rows to CSV."
        )
      }.onFailure { err ->
        validationError = str(
          lang,
          "Lỗi xuất CSV: ${err.localizedMessage ?: "Không xác định"}",
          "CSV export error: ${err.localizedMessage ?: "Unknown"}"
        )
      }
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        title = {
          Text(
            if (initialVessel == null) tr("Thêm thông số tàu", "Add Vessel Particulars")
            else tr("Chỉnh sửa thông số tàu", "Edit Vessel Particulars")
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Quay lại", "Back"))
          }
        },
        actions = {
          Box {
            IconButton(
              onClick = { showEditorExportMenu = true },
              modifier = Modifier.testTag("editor_export_ship_data_btn")
            ) {
              Icon(
                Icons.Filled.Share,
                contentDescription = tr("Xuất / Chia sẻ Ship Data", "Export / Share Ship Data")
              )
            }
            DropdownMenu(
              expanded = showEditorExportMenu,
              onDismissRequest = { showEditorExportMenu = false }
            ) {
              DropdownMenuItem(
                text = { Text(tr("Lưu Ship Data (.json)", "Save Ship Data (.json)")) },
                leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null) },
                onClick = {
                  showEditorExportMenu = false
                  buildCurrentVesselOrNull(requireValidName = true)?.let { vessel ->
                    pendingEditorExportVessel = vessel
                    exportEditorShipDataLauncher.launch(ShipDataPackageCodec.suggestedFileName(listOf(vessel)))
                  }
                }
              )
              DropdownMenuItem(
                text = { Text(tr("Gửi file cho máy khác", "Share file to another device")) },
                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                onClick = {
                  showEditorExportMenu = false
                  buildCurrentVesselOrNull(requireValidName = true)?.let { vessel ->
                    shareShipDataPackage(context, listOf(vessel), lang).onFailure { err ->
                      onShowMessage(
                        str(
                          lang,
                          "Không thể chia sẻ file: ${err.localizedMessage ?: "Lỗi"}",
                          "Unable to share file: ${err.localizedMessage ?: "Error"}"
                        )
                      )
                    }
                  }
                }
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface
        )
      )
    },
    bottomBar = {
      Surface(
        tonalElevation = 3.dp,
        shadowElevation = 8.dp
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          Button(
            onClick = {
              buildCurrentVesselOrNull(requireValidName = true)?.let { onSave(it) }
            },
            enabled = !isSaving,
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().height(52.dp).testTag("save_vessel_button"),
            shape = RoundedCornerShape(14.dp)
          ) {
            if (isSaving) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
              Spacer(Modifier.width(8.dp))
              Text(tr("Đang lưu...", "Saving..."))
            } else {
              Icon(Icons.Filled.Save, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(tr("Lưu hồ sơ tàu", "Save Vessel Profile"))
            }
          }
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        if (validationError != null) {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
              Text(
                text = validationError!!,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp)
              )
            }
          }
        }

        item {
          Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(tr("1. Thông số định danh tàu", "1. Vessel Identification"), style = MaterialTheme.typography.titleMedium)
              OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(tr("Tên tàu (Vessel Name) *", "Vessel Name *")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("vessel_name_input"),
                shape = RoundedCornerShape(12.dp)
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                  value = imo,
                  onValueChange = { imo = it },
                  label = { Text(tr("Số IMO", "IMO No.")) },
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                  value = callSign,
                  onValueChange = { callSign = it },
                  label = { Text(tr("Hô hiệu", "Call Sign")) },
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp)
                )
              }
              OutlinedTextField(
                value = flag,
                onValueChange = { flag = it },
                label = { Text(tr("Cờ tàu / Quốc tịch", "Flag / Registry")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
              )
            }
          }
        }

        item {
          Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(tr("2. Kích thước chính & Trọng lượng", "2. Principal Dimensions & Weights"), style = MaterialTheme.typography.titleMedium)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(
                  value = lbpText,
                  onValueChange = { lbpText = it },
                  label = "LBP (m) *",
                  suffix = "m",
                  modifier = Modifier.weight(1f)
                )
                NumericInputField(
                  value = breadthText,
                  onValueChange = { breadthText = it },
                  label = tr("Rộng B (m)", "Breadth B"),
                  suffix = "m",
                  modifier = Modifier.weight(1f),
                  testTag = "vessel_breadth_input"
                )
                NumericInputField(
                  value = lightShipText,
                  onValueChange = { lightShipText = it },
                  label = "Lightship",
                  suffix = "MT",
                  modifier = Modifier.weight(1f)
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                  value = dwtText,
                  onValueChange = { dwtText = it },
                  label = "DWT",
                  suffix = "MT",
                  modifier = Modifier.weight(1f)
                )
                NumericInputField(
                  value = stdDensityText,
                  onValueChange = { stdDensityText = it },
                  label = tr("Tỷ trọng bảng", "Table Density"),
                  modifier = Modifier.weight(1f)
                )
              }
              HorizontalDivider()
              DraftMarksCorrectionCard(
                fwdBaseDist = fwdMarkDist,
                midBaseDist = midMarkDist,
                aftBaseDist = aftMarkDist,
                markRules = markRules,
                onUpdateBaseDistances = { newFwd, newMid, newAft ->
                  fwdMarkDist = newFwd
                  midMarkDist = newMid
                  aftMarkDist = newAft
                },
                onUpdateMarkRules = { updatedRules ->
                  markRules = updatedRules
                }
              )

              HorizontalDivider()
              Text(
                text = tr("Mớn nước Load Line theo mùa (m) — Dùng cho Max Loadable", "Seasonal Load Line Drafts (m) — For Max Loadable"),
                style = MaterialTheme.typography.labelLarge
              )
              Text(
                text = tr(
                  "Nhập sẵn mớn theo Giấy chứng nhận mạn khô để chọn nhanh trong Max Loadable & tự động cảnh báo quá vùng.",
                  "Pre-configure Load Line Certificate drafts for quick selection and zone overload checks in Max Loadable."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(seasonTfText, { seasonTfText = it }, "TF", "m", Modifier.weight(1f))
                NumericInputField(seasonFText, { seasonFText = it }, "Fresh (F)", "m", Modifier.weight(1f))
                NumericInputField(seasonTText, { seasonTText = it }, "Tropical (T)", "m", Modifier.weight(1f))
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumericInputField(seasonSText, { seasonSText = it }, "Summer (S)", "m", Modifier.weight(1f))
                NumericInputField(seasonWText, { seasonWText = it }, "Winter (W)", "m", Modifier.weight(1f))
                NumericInputField(seasonWnaText, { seasonWnaText = it }, "WNA", "m", Modifier.weight(1f))
              }
            }
          }
        }

        item {
          Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(Icons.Filled.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Text(
                    tr("3. Bảng thủy tĩnh (${hydroRows.size} mốc)", "3. Hydrostatic Table (${hydroRows.size} rows)"),
                    style = MaterialTheme.typography.titleMedium
                  )
                }
                TextButton(onClick = { showNewRowDialog = true }) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(tr("Thêm mốc", "Add row"))
                }
              }

              if (excelStatusMessage != null) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                  Text(
                    text = excelStatusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                  )
                }
              }

              // Import / Export Excel buttons
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                  onClick = {
                    importExcelLauncher.launch(
                      arrayOf(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "text/csv",
                        "text/comma-separated-values",
                        "text/tab-separated-values",
                        "*/*"
                      )
                    )
                  },
                  modifier = Modifier.weight(1f).height(48.dp).testTag("import_hydro_excel_button"),
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(tr("Nhập Excel/CSV", "Import Excel/CSV"), maxLines = 1)
                }
                OutlinedButton(
                  onClick = {
                    val safeName = name.trim().ifEmpty { "Hydrostatic" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    exportXlsxLauncher.launch("${safeName}_Hydrostatic.xlsx")
                  },
                  modifier = Modifier.weight(1f).height(48.dp).testTag("export_hydro_xlsx_button"),
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(tr("Xuất .XLSX", "Export .XLSX"), maxLines = 1)
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = tr("Hỗ trợ cột: Draft, Displacement, TPC, LCF, MTC", "Supported columns: Draft, Displacement, TPC, LCF, MTC"),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.weight(1f)
                )
                TextButton(
                  onClick = {
                    val safeName = name.trim().ifEmpty { "Hydrostatic" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    exportCsvLauncher.launch("${safeName}_Hydrostatic.csv")
                  },
                  modifier = Modifier.testTag("export_hydro_csv_button")
                ) {
                  Text(tr("Xuất .CSV", "Export .CSV"))
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                  onClick = {
                    hydroRows = SampleVesselPresets.supramaxHydrostaticRows()
                    excelStatusMessage = str(lang, "Đã nạp bảng thủy tĩnh mẫu Supramax.", "Loaded sample Supramax hydrostatic table.")
                  },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                  Text("Supramax", maxLines = 1)
                }
                OutlinedButton(
                  onClick = {
                    hydroRows = SampleVesselPresets.handysizeHydrostaticRows()
                    excelStatusMessage = str(lang, "Đã nạp bảng thủy tĩnh mẫu Handysize.", "Loaded sample Handysize hydrostatic table.")
                  },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                  Text("Handysize", maxLines = 1)
                }
                OutlinedButton(
                  onClick = {
                    hydroRows = SampleVesselPresets.mpFortuneHydrostaticRows()
                    if (name.isBlank()) name = "M.V. MP FORTUNE"
                    lightShipText = "6443.0"
                    excelStatusMessage = str(lang, "Đã nạp bảng thủy tĩnh M.V. MP FORTUNE.", "Loaded M.V. MP FORTUNE hydrostatic table.")
                  },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                  Text("MP Fortune", maxLines = 1)
                }
              }

              val sortedForDisplay = remember(hydroRows) { hydroRows.sortedBy { it.draft } }
              if (sortedForDisplay.isNotEmpty()) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                ) {
                  Text(
                    text = tr(
                      "Phạm vi dữ liệu: ${"%.2f".format(sortedForDisplay.first().draft)} m → ${"%.2f".format(sortedForDisplay.last().draft)} m (Tổng ${sortedForDisplay.size} mốc)",
                      "Data range: ${"%.2f".format(sortedForDisplay.first().draft)} m → ${"%.2f".format(sortedForDisplay.last().draft)} m (Total ${sortedForDisplay.size} rows)"
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
                  )
                }
              }
              if (sortedForDisplay.size > 20) {
                OutlinedTextField(
                  value = hydroSearchQuery,
                  onValueChange = { hydroSearchQuery = it },
                  label = { Text(tr("Lọc nhanh theo mớn nước (vd: 9.0)", "Quick filter by draft (e.g. 9.0)")) },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(10.dp)
                )
              }

              // Table Header
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(tr("Mớn (m)", "Draft (m)"), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f))
                Text("Δ (MT)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.2f))
                Text("TPC", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.8f))
                Text("LCF", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.8f))
                Text("MTC", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f))
                Spacer(Modifier.width(36.dp))
              }
              HorizontalDivider()
            }
          }
        }

        val sortedHydroIndexed = hydroRows
          .sortedBy { it.draft }
          .mapIndexed { idx, r -> idx to r }
          .filter { (_, r) ->
            val q = hydroSearchQuery.trim()
            q.isEmpty() || "%.2f".format(r.draft).contains(q)
          }

        items(
          items = sortedHydroIndexed,
          key = { (idx, r) -> "${idx}_${r.draft}" }
        ) { (index, row) ->
          Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("${"%.2f".format(row.draft)}", style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.9f))
                Text("${"%.0f".format(row.displacement)}", style = MonoNumericStyles.ValueSmall, modifier = Modifier.weight(1.2f))
                Text("${"%.1f".format(row.tpc)}", style = MonoNumericStyles.ValueSmall, modifier = Modifier.weight(0.8f))
                Text("${"%.2f".format(row.lcf)}", style = MonoNumericStyles.ValueSmall, modifier = Modifier.weight(0.8f))
                Text("${"%.0f".format(row.mtc)}", style = MonoNumericStyles.ValueSmall, modifier = Modifier.weight(0.9f))
                IconButton(
                  onClick = { editingRowIndex = index },
                  modifier = Modifier.size(36.dp)
                ) {
                  Icon(Icons.Filled.Edit, contentDescription = tr("Sửa mốc thủy tĩnh", "Edit hydrostatic row"), modifier = Modifier.size(16.dp))
                }
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            }
          }
        }

        // Section 4: Cargo Holds (Grain, Bale, Tanktop Strength, Area & LCG)
        item {
          Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(Icons.Filled.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                  Text(
                    tr(
                      "4. Hầm hàng: Grain, Bale, Tanktop & LCG (${cargoHolds.size} hầm)",
                      "4. Cargo Holds: Grain, Bale, Tanktop & LCG (${cargoHolds.size} holds)"
                    ),
                    style = MaterialTheme.typography.titleMedium
                  )
                }
                TextButton(onClick = { showNewHoldDialog = true }, modifier = Modifier.testTag("add_cargo_hold_button")) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(tr("Thêm hầm", "Add hold"))
                }
              }

              val totalGrain = cargoHolds.sumOf { it.grainVolumeM3 }
              val totalBale = cargoHolds.sumOf { it.baleVolumeM3 }
              val totalArea = cargoHolds.sumOf { it.tanktopAreaM2 }
              val totalTanktopCap = cargoHolds.sumOf { it.maxTanktopWeightMt }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = tr(
                      "Grain: ${"%,.0f".format(totalGrain)} m³ • Bale: ${"%,.0f".format(totalBale)} m³ • Đáy: ${"%,.0f".format(totalArea)} m² • Tải TT: ${"%,.0f".format(totalTanktopCap)} MT",
                      "Grain: ${"%,.0f".format(totalGrain)} m³ • Bale: ${"%,.0f".format(totalBale)} m³ • Area: ${"%,.0f".format(totalArea)} m² • Max TT: ${"%,.0f".format(totalTanktopCap)} MT"
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                  )
                  Text(
                    text = tr(
                      "Dữ liệu này được dùng chung tự động cho cả Maxloadable và Trimming Cargo (LCG từ ⊗: + Lái / - Mũi).",
                      "Shared automatically by Maxloadable and Trimming Cargo (LCG from ⊗: + Aft / - Fwd)."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                  )
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                  onClick = { cargoHolds = SampleVesselPresets.supramaxCargoHolds() },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) { Text(tr("Hầm Supramax", "Supramax"), maxLines = 1) }
                OutlinedButton(
                  onClick = { cargoHolds = SampleVesselPresets.handysizeCargoHolds() },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) { Text(tr("Hầm Handysize", "Handysize"), maxLines = 1) }
                OutlinedButton(
                  onClick = { cargoHolds = SampleVesselPresets.mpFortuneCargoHolds() },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) { Text(tr("Hầm MP Fortune", "MP Fortune"), maxLines = 1) }
              }

              HorizontalDivider()

              cargoHolds.sortedBy { it.holdNo }.forEachIndexed { index, hold ->
                val lcgSide = when {
                  hold.lcgMeters < -0.05 -> tr("Mũi (Fwd)", "Fwd")
                  hold.lcgMeters > 0.05 -> tr("Lái (Aft)", "Aft")
                  else -> tr("Giữa (Mid)", "Mid")
                }
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingHoldIndex = index }
                    .testTag("vessel_hold_row_${hold.holdNo}")
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Text(hold.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Surface(
                          shape = RoundedCornerShape(8.dp),
                          color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                          Text(
                            text = "LCG ${"%+.2f".format(hold.lcgMeters)} m • $lcgSide",
                            style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                          )
                        }
                      }
                      Text(
                        text = "Grain: ${"%,.0f".format(hold.grainVolumeM3)} m³  •  Bale: ${"%,.0f".format(hold.baleVolumeM3)} m³",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                      Text(
                        text = tr(
                          "Diện tích đáy: ${"%,.1f".format(hold.tanktopAreaM2)} m²  •  Tanktop: ${"%.1f".format(hold.maxTanktopStrengthMtPerM2)} MT/m² (Tối đa ${"%,.0f".format(hold.maxTanktopWeightMt)} MT)",
                          "Area: ${"%,.1f".format(hold.tanktopAreaM2)} m²  •  Tanktop: ${"%.1f".format(hold.maxTanktopStrengthMtPerM2)} MT/m² (Max ${"%,.0f".format(hold.maxTanktopWeightMt)} MT)"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                    IconButton(
                      onClick = { editingHoldIndex = index },
                      modifier = Modifier.size(40.dp)
                    ) {
                      Icon(Icons.Filled.Edit, contentDescription = tr("Sửa hầm hàng", "Edit cargo hold"), modifier = Modifier.size(18.dp))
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

  if (showNewRowDialog) {
    HydrostaticRowDialog(
      initialRow = null,
      onDismiss = { showNewRowDialog = false },
      onConfirm = { newRow ->
        hydroRows = (hydroRows + newRow).sortedBy { it.draft }
        showNewRowDialog = false
      },
      onDelete = null
    )
  }

  val sortedRows = remember(hydroRows) { hydroRows.sortedBy { it.draft } }
  val editIdx = editingRowIndex
  if (editIdx != null && editIdx in sortedRows.indices) {
    HydrostaticRowDialog(
      initialRow = sortedRows[editIdx],
      onDismiss = { editingRowIndex = null },
      onConfirm = { updated ->
        val mutable = sortedRows.toMutableList()
        mutable[editIdx] = updated
        hydroRows = mutable.sortedBy { it.draft }
        editingRowIndex = null
      },
      onDelete = if (sortedRows.size > 2) {
        {
          val mutable = sortedRows.toMutableList()
          mutable.removeAt(editIdx)
          hydroRows = mutable
          editingRowIndex = null
        }
      } else null
    )
  }

  if (showNewHoldDialog) {
    val nextNo = (cargoHolds.maxOfOrNull { it.holdNo } ?: 0) + 1
    CargoHoldDialog(
      initialHold = null,
      defaultHoldNo = nextNo,
      onDismiss = { showNewHoldDialog = false },
      onConfirm = { newHold ->
        cargoHolds = (cargoHolds + newHold).sortedBy { it.holdNo }
        showNewHoldDialog = false
      },
      onDelete = null
    )
  }

  val sortedHolds = remember(cargoHolds) { cargoHolds.sortedBy { it.holdNo } }
  val editHoldIdx = editingHoldIndex
  if (editHoldIdx != null && editHoldIdx in sortedHolds.indices) {
    CargoHoldDialog(
      initialHold = sortedHolds[editHoldIdx],
      defaultHoldNo = sortedHolds[editHoldIdx].holdNo,
      onDismiss = { editingHoldIndex = null },
      onConfirm = { updated ->
        val mutable = sortedHolds.toMutableList()
        mutable[editHoldIdx] = updated
        cargoHolds = mutable.sortedBy { it.holdNo }
        editingHoldIndex = null
      },
      onDelete = if (sortedHolds.size > 1) {
        {
          val mutable = sortedHolds.toMutableList()
          mutable.removeAt(editHoldIdx)
          cargoHolds = mutable
          editingHoldIndex = null
        }
      } else null
    )
  }
}

@Composable
private fun CargoHoldDialog(
  initialHold: CargoHoldSpec?,
  defaultHoldNo: Int,
  onDismiss: () -> Unit,
  onConfirm: (CargoHoldSpec) -> Unit,
  onDelete: (() -> Unit)?
) {
  var holdNoText by remember { mutableStateOf((initialHold?.holdNo ?: defaultHoldNo).toString()) }
  var holdName by remember { mutableStateOf(initialHold?.name ?: "Hầm $defaultHoldNo (Hold $defaultHoldNo)") }
  var grainText by remember { mutableStateOf((initialHold?.grainVolumeM3 ?: 9000.0).toString()) }
  var baleText by remember { mutableStateOf((initialHold?.baleVolumeM3 ?: 8600.0).toString()) }
  var areaText by remember { mutableStateOf((initialHold?.tanktopAreaM2 ?: 330.0).toString()) }
  var strengthText by remember { mutableStateOf((initialHold?.maxTanktopStrengthMtPerM2 ?: 18.0).toString()) }
  var lcgPlusFwdInputMode by remember { mutableStateOf(false) }
  var lcgText by remember { mutableStateOf("%.2f".format(initialHold?.lcgMeters ?: 0.0)) }

  val rawEnteredLcg = lcgText.toDoubleOrNull() ?: 0.0
  val storedLcgAftPos = if (lcgPlusFwdInputMode) -rawEnteredLcg else rawEnteredLcg

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initialHold == null) tr("Thêm hầm hàng", "Add Cargo Hold") else tr("Sửa thông số hầm hàng", "Edit Cargo Hold")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(holdNoText, { holdNoText = it }, tr("Số hầm", "Hold No."), modifier = Modifier.weight(0.6f))
          OutlinedTextField(
            value = holdName,
            onValueChange = { holdName = it },
            label = { Text(tr("Tên hầm", "Hold Name")) },
            singleLine = true,
            modifier = Modifier.weight(1.4f),
            shape = RoundedCornerShape(12.dp)
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(grainText, { grainText = it }, "Grain (m³)", modifier = Modifier.weight(1f))
          NumericInputField(baleText, { baleText = it }, "Bale (m³)", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(areaText, { areaText = it }, tr("Diện tích đáy (m²)", "Tanktop Area (m²)"), modifier = Modifier.weight(1f))
          NumericInputField(strengthText, { strengthText = it }, "Tanktop (MT/m²)", modifier = Modifier.weight(1f))
        }
        NumericInputField(
          value = lcgText,
          onValueChange = { lcgText = it },
          label = if (lcgPlusFwdInputMode) {
            tr("LCG hầm (+Mũi / -Lái)", "Hold LCG (+Fwd / -Aft)")
          } else {
            tr("LCG hầm (+Lái / -Mũi, chuẩn Hydro)", "Hold LCG (+Aft / -Fwd, Hydro std)")
          },
          suffix = "m",
          modifier = Modifier.fillMaxWidth(),
          testTag = "vessel_hold_lcg_input"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          FilterChip(
            selected = !lcgPlusFwdInputMode,
            onClick = {
              if (lcgPlusFwdInputMode) {
                val flipped = -(lcgText.toDoubleOrNull() ?: 0.0)
                lcgText = "%.2f".format(flipped)
                lcgPlusFwdInputMode = false
              }
            },
            label = { Text(tr("+ Lái / - Mũi", "+ Aft / - Fwd"), maxLines = 1) },
            modifier = Modifier.weight(1f)
          )
          FilterChip(
            selected = lcgPlusFwdInputMode,
            onClick = {
              if (!lcgPlusFwdInputMode) {
                val flipped = -(lcgText.toDoubleOrNull() ?: 0.0)
                lcgText = "%.2f".format(flipped)
                lcgPlusFwdInputMode = true
              }
            },
            label = { Text(tr("+ Mũi / - Lái", "+ Fwd / - Aft"), maxLines = 1) },
            modifier = Modifier.weight(1f)
          )
        }
        val previewCap = (areaText.toDoubleOrNull() ?: 0.0) * (strengthText.toDoubleOrNull() ?: 0.0)
        val posPreview = when {
          storedLcgAftPos < -0.05 -> tr("${"%.2f".format(-storedLcgAftPos)} m trước giữa tàu (Mũi)", "${"%.2f".format(-storedLcgAftPos)} m Fwd of ⊗")
          storedLcgAftPos > 0.05 -> tr("${"%.2f".format(storedLcgAftPos)} m sau giữa tàu (Lái)", "${"%.2f".format(storedLcgAftPos)} m Aft of ⊗")
          else -> tr("Ngay giữa tàu (⊗)", "At Amidships (⊗)")
        }
        Text(
          text = tr(
            "Tải TT tối đa: ${"%,.1f".format(previewCap)} MT • Vị trí LCG: $posPreview",
            "Max Tanktop: ${"%,.1f".format(previewCap)} MT • LCG Pos: $posPreview"
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.secondary
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val no = holdNoText.toIntOrNull()?.coerceAtLeast(1) ?: defaultHoldNo
          onConfirm(
            CargoHoldSpec(
              holdNo = no,
              name = holdName.trim().ifEmpty { "Hầm $no (Hold $no)" },
              grainVolumeM3 = (grainText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
              baleVolumeM3 = (baleText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
              tanktopAreaM2 = (areaText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
              maxTanktopStrengthMtPerM2 = (strengthText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
              lcgMeters = storedLcgAftPos,
            )
          )
        },
        modifier = Modifier.testTag("vessel_hold_save_btn")
      ) { Text(tr("Lưu", "Save")) }
    },
    dismissButton = {
      Row {
        if (onDelete != null) {
          TextButton(onClick = onDelete) {
            Text(tr("Xóa", "Delete"), color = MaterialTheme.colorScheme.error)
          }
        }
        TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) }
      }
    }
  )
}

@Composable
private fun HydrostaticRowDialog(
  initialRow: HydrostaticRow?,
  onDismiss: () -> Unit,
  onConfirm: (HydrostaticRow) -> Unit,
  onDelete: (() -> Unit)?
) {
  var draftText by remember { mutableStateOf((initialRow?.draft ?: 6.0).toString()) }
  var dispText by remember { mutableStateOf((initialRow?.displacement ?: 29000.0).toString()) }
  var tpcText by remember { mutableStateOf((initialRow?.tpc ?: 54.0).toString()) }
  var lcfText by remember { mutableStateOf((initialRow?.lcf ?: 0.5).toString()) }
  var mtcText by remember { mutableStateOf((initialRow?.mtc ?: 690.0).toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initialRow == null) tr("Thêm mốc thủy tĩnh", "Add Hydrostatic Row") else tr("Sửa mốc mớn nước", "Edit Hydrostatic Row")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(draftText, { draftText = it }, tr("Mớn (m)", "Draft (m)"), modifier = Modifier.weight(1f))
          NumericInputField(dispText, { dispText = it }, "Δ (MT)", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(tpcText, { tpcText = it }, "TPC", modifier = Modifier.weight(1f))
          NumericInputField(lcfText, { lcfText = it }, "LCF (m)", modifier = Modifier.weight(1f))
        }
        NumericInputField(mtcText, { mtcText = it }, "MTC (MT·m/cm)", modifier = Modifier.fillMaxWidth())
        Text(
          text = tr(
            "LCF dương (+) nếu tâm nổi sau giữa tàu, âm (-) nếu trước giữa tàu.",
            "LCF is positive (+) if aft of amidships, negative (-) if forward."
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(
            HydrostaticRow(
              draft = draftText.toDoubleOrNull() ?: 0.0,
              displacement = dispText.toDoubleOrNull() ?: 0.0,
              tpc = tpcText.toDoubleOrNull() ?: 0.0,
              lcf = lcfText.toDoubleOrNull() ?: 0.0,
              mtc = mtcText.toDoubleOrNull() ?: 0.0,
            )
          )
        }
      ) {
        Text(tr("Lưu", "Save"))
      }
    },
    dismissButton = {
      Row {
        if (onDelete != null) {
          TextButton(onClick = onDelete) {
            Text(tr("Xóa", "Delete"), color = MaterialTheme.colorScheme.error)
          }
        }
        TextButton(onClick = onDismiss) {
          Text(tr("Hủy", "Cancel"))
        }
      }
    }
  )
}
