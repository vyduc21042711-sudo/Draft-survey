package com.example.ui.surveys

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DraftSurveyCalculator
import com.example.domain.IntermediateCargoBalance
import com.example.domain.IntermediateSurveyBasis
import com.example.domain.RemainingCargoAction
import com.example.domain.StageCalculationResult
import com.example.domain.SurveyCalculationSummary
import com.example.model.DraftStageData
import com.example.model.DraftSurvey
import com.example.model.MeanDraftMode
import com.example.model.SurveyFolder
import com.example.model.SurveyStatus
import com.example.model.SurveyType
import com.example.model.Vessel
import com.example.ui.components.HullDraftDiagram
import com.example.ui.components.HullDraftInputBlueprint
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.displayLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import com.example.ui.theme.vesselFileAccent
import com.example.ui.units.SixDraftDensityConverterDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SurveyWorkspaceScreen(
  initialSurvey: DraftSurvey,
  vessel: Vessel,
  folders: List<SurveyFolder> = emptyList(),
  isSaving: Boolean,
  onSaveSurvey: (DraftSurvey, openReportAfter: Boolean) -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  val lang = LocalAppLanguage.current

  var selectedTab by remember { mutableIntStateOf(1) } // Start on Initial tab for quick surveyor flow
  var fileName by remember { mutableStateOf(initialSurvey.fileName) }
  var folderId by remember { mutableStateOf(initialSurvey.folderId) }
  var surveyNumber by remember { mutableStateOf(initialSurvey.surveyNumber) }
  var portName by remember { mutableStateOf(initialSurvey.portName) }
  var cargoName by remember { mutableStateOf(initialSurvey.cargoName) }
  var surveyType by remember { mutableStateOf(initialSurvey.surveyTypeEnum) }
  var meanMode by remember { mutableStateOf(initialSurvey.meanModeEnum) }
  var blQuantityText by remember { mutableStateOf(if (initialSurvey.blQuantity > 0) initialSurvey.blQuantity.toString() else "") }
  var surveyorName by remember { mutableStateOf(initialSurvey.surveyorName) }
  var chiefOfficerName by remember { mutableStateOf(initialSurvey.chiefOfficerName) }
  var notes by remember { mutableStateOf(initialSurvey.notes) }

  var manualConstantText by remember {
    mutableStateOf(if (initialSurvey.manualConstant != 0.0) initialSurvey.manualConstant.toString() else "")
  }
  var cargoToLoadText by remember {
    mutableStateOf(
      when {
        initialSurvey.intermediateStage.cargoToLoad > 0.0 -> initialSurvey.intermediateStage.cargoToLoad.toString()
        initialSurvey.blQuantity > 0.0 -> initialSurvey.blQuantity.toString()
        else -> ""
      }
    )
  }
  val hasInitialDraftReadings = initialSurvey.initialStage.fwdPort > 0.0 ||
    initialSurvey.initialStage.fwdStbd > 0.0 ||
    initialSurvey.initialStage.aftPort > 0.0 ||
    initialSurvey.initialStage.aftStbd > 0.0
  var interBalanceBasis by remember {
    mutableStateOf(
      if (hasInitialDraftReadings) IntermediateSurveyBasis.VS_INITIAL else IntermediateSurveyBasis.ON_BOARD
    )
  }

  var initialStage by remember { mutableStateOf(initialSurvey.initialStage) }
  var intermediateStage by remember { mutableStateOf(initialSurvey.intermediateStage) }
  var hasIntermediateStage by remember { mutableStateOf(initialSurvey.hasIntermediateStage) }
  var finalStage by remember { mutableStateOf(initialSurvey.finalStage) }
  var hasFinalStage by remember { mutableStateOf(initialSurvey.hasFinalStage) }

  var showQuickRenameDialog by remember { mutableStateOf(false) }
  var showSaveFileDialog by remember { mutableStateOf(false) }
  var pendingSaveFileName by remember { mutableStateOf("") }
  var saveAsNewFile by remember { mutableStateOf(false) }

  val currentDraftSurvey = remember(
    initialSurvey, fileName, folderId, surveyNumber, portName, cargoName, surveyType, meanMode,
    blQuantityText, surveyorName, chiefOfficerName, notes,
    manualConstantText, initialStage, intermediateStage, hasIntermediateStage,
    finalStage, hasFinalStage
  ) {
    initialSurvey.copy(
      vesselId = vessel.id,
      vesselName = vessel.name,
      imoNumber = vessel.imoNumber,
      folderId = folderId,
      fileName = fileName,
      surveyNumber = surveyNumber,
      portName = portName,
      cargoName = cargoName,
      surveyType = surveyType.code,
      meanMode = meanMode.code,
      blQuantity = blQuantityText.toDoubleOrNull() ?: 0.0,
      surveyorName = surveyorName,
      chiefOfficerName = chiefOfficerName,
      notes = notes,
      status = if (hasFinalStage) SurveyStatus.COMPLETED.code else SurveyStatus.DRAFT.code,
      useManualConstant = hasIntermediateStage,
      manualConstant = manualConstantText.toDoubleOrNull() ?: 0.0,
      initialStage = initialStage,
      intermediateStage = intermediateStage,
      hasIntermediateStage = hasIntermediateStage,
      finalStage = finalStage,
      hasFinalStage = hasFinalStage
    )
  }

  val liveSummary = remember(vessel, currentDraftSurvey, lang) {
    DraftSurveyCalculator.calculateSurvey(vessel, currentDraftSurvey, lang)
  }

  val finalizedSurvey = remember(currentDraftSurvey, liveSummary) {
    currentDraftSurvey.copy(
      cargoWeight = liveSummary.cargoWeight,
      shipConstant = liveSummary.shipConstant
    )
  }

  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val fileAccent = vesselFileAccent(vessel.id, vessel.name, isDark)
  val autoVesselFolderId = remember(vessel.id) { SurveyFolder.vesselFolderId(vessel.id) }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        title = {
          Column {
            val headerTitle = fileName.trim().ifBlank { surveyNumber.trim().ifBlank { vessel.name } }
            Text(
              text = headerTitle,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = fileAccent.text,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            val subtitleText = when {
              selectedTab == 2 && hasIntermediateStage && liveSummary.intermediateCargoOnBoard != null ->
                "${tr("Trung gian (On Board)", "Interm. On Board")}: ${"%.2f".format(liveSummary.intermediateCargoOnBoard)} MT"
              hasFinalStage && surveyType == SurveyType.LOADING ->
                "${tr("Hàng đã xếp", "Cargo Loaded")}: ${"%.2f".format(liveSummary.cargoWeight)} MT"
              hasFinalStage && surveyType == SurveyType.DISCHARGING ->
                "${tr("Hàng đã dỡ", "Cargo Discharged")}: ${"%.2f".format(liveSummary.cargoWeight)} MT"
              else -> "Initial Net: ${"%.2f".format(liveSummary.initialResult.netDisplacement)} MT"
            }
            Text(
              text = "${vessel.name} • $subtitleText",
              style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.secondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Quay lại", "Back"))
          }
        },
        actions = {
          IconButton(
            onClick = {
              pendingSaveFileName = fileName.trim().ifBlank { finalizedSurvey.displayTitle }
              showQuickRenameDialog = true
            },
            modifier = Modifier.testTag("workspace_rename_survey_btn")
          ) {
            Icon(Icons.Filled.Edit, contentDescription = tr("Đổi tên file", "Rename File"), tint = MaterialTheme.colorScheme.primary)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    },
    bottomBar = {
      Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = {
              pendingSaveFileName = fileName.trim().ifBlank { finalizedSurvey.displayTitle }
              saveAsNewFile = false
              showSaveFileDialog = true
            },
            enabled = !isSaving,
            modifier = Modifier.weight(1f).height(50.dp).testTag("save_survey_button"),
            shape = RoundedCornerShape(12.dp)
          ) {
            if (isSaving) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(tr("Lưu hồ sơ", "Save File"))
            }
          }
          Button(
            onClick = { onSaveSurvey(finalizedSurvey, true) },
            enabled = !isSaving,
            modifier = Modifier.weight(1.25f).height(50.dp).testTag("open_report_button"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Filled.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("In Initial & Final", "Report (Init/Final)"))
          }
        }
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      TabRow(selectedTabIndex = selectedTab) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text(tr("Thông tin", "Details"), maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium) }
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text("Initial", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium) }
        )
        Tab(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          text = { Text(tr("Trung gian", "Interm."), maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium) }
        )
        Tab(
          selected = selectedTab == 3,
          onClick = { selectedTab = 3 },
          text = { Text("Final", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium) }
        )
      }

      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          when (selectedTab) {
            0 -> {
              item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("Thông tin chuyến giám định", "Survey Particulars"), style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      SurveyType.entries.forEach { type ->
                        FilterChip(
                          selected = surveyType == type,
                          onClick = { surveyType = type },
                          label = { Text(type.displayLabel(lang)) }
                        )
                      }
                    }

                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                          text = tr("Giai đoạn Trung gian (Constant tay) tích hợp", "Integrated Intermediate Stage"),
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                          text = tr(
                            "Bạn có thể nhập Mớn Trung gian & tự nhập Constant tại tab 'Trung gian'. Khi in/xuất báo cáo, phần mềm chỉ xuất Initial và Final.",
                            "Enter Intermediate drafts & manual Constant under the 'Interm.' tab. Printed/PDF reports include Initial and Final only."
                          ),
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                    }

                    OutlinedTextField(
                      value = fileName,
                      onValueChange = { fileName = it },
                      label = { Text(tr("Tên file Draft Survey (tùy ý)", "Custom File Name")) },
                      placeholder = { Text(finalizedSurvey.displayTitle) },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth().testTag("survey_custom_filename_input"),
                      shape = RoundedCornerShape(12.dp)
                    )
                    Text(
                      text = tr(
                        "Tên này dùng để lưu trong danh sách và đặt tên file PDF / chia sẻ.",
                        "Used in saved list and as exported PDF / share file name."
                      ),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val customFolders = remember(folders) { folders.filter { !it.isAutoVesselFolder } }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text(
                        text = tr("Thư mục lưu trữ (Tự động theo tàu)", "Storage Folder (Auto by Vessel)"),
                        style = MaterialTheme.typography.labelLarge
                      )
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                      ) {
                        FilterChip(
                          selected = folderId == autoVesselFolderId || folderId.isBlank(),
                          onClick = { folderId = autoVesselFolderId },
                          leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, tint = fileAccent.text, modifier = Modifier.size(16.dp)) },
                          label = { Text("${vessel.name} (${tr("Tự động", "Auto")})") }
                        )
                        customFolders.forEach { folder ->
                          FilterChip(
                            selected = folderId == folder.id,
                            onClick = { folderId = folder.id },
                            leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(folder.name) }
                          )
                        }
                      }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      OutlinedTextField(
                        value = surveyNumber,
                        onValueChange = { surveyNumber = it },
                        label = { Text(tr("Số chứng thư / Chuyến", "Cert / Voyage No.")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                      )
                      OutlinedTextField(
                        value = portName,
                        onValueChange = { portName = it },
                        label = { Text(tr("Cảng giám định", "Port of Survey")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                      )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      OutlinedTextField(
                        value = cargoName,
                        onValueChange = { cargoName = it },
                        label = { Text(tr("Tên hàng hóa", "Cargo Name")) },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(12.dp)
                      )
                      NumericInputField(
                        value = blQuantityText,
                        onValueChange = { blQuantityText = it },
                        label = "B/L (MT)",
                        modifier = Modifier.weight(0.8f)
                      )
                    }
                    Text(tr("Công thức tính mớn trung bình", "Mean Draft Formula"), style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      MeanDraftMode.entries.forEach { mode ->
                        FilterChip(
                          selected = meanMode == mode,
                          onClick = { meanMode = mode },
                          label = { Text(mode.displayLabel(lang)) }
                        )
                      }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      OutlinedTextField(
                        value = surveyorName,
                        onValueChange = { surveyorName = it },
                        label = { Text(tr("Giám định viên", "Marine Surveyor")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                      )
                      OutlinedTextField(
                        value = chiefOfficerName,
                        onValueChange = { chiefOfficerName = it },
                        label = { Text(tr("Đại phó / Thuyền trưởng", "Chief Officer / Master")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                      )
                    }
                    OutlinedTextField(
                      value = notes,
                      onValueChange = { notes = it },
                      label = { Text(tr("Ghi chú hiện trường (Thời tiết, mớn nước...)", "Field Remarks (Sea state, swell...)")) },
                      minLines = 3,
                      modifier = Modifier.fillMaxWidth(),
                      shape = RoundedCornerShape(12.dp)
                    )
                  }
                }
              }
            }
            1 -> {
              item(key = "initial_banner") {
                LiveKeyResultsBanner(
                  stageLabel = tr("KẾT QUẢ INITIAL", "INITIAL LIVE RESULTS"),
                  result = liveSummary.initialResult,
                  summary = liveSummary,
                  hasFinalStage = hasFinalStage,
                  isIntermediateTab = false,
                  isFinalTab = false
                )
              }
              item(key = "stage_editor_initial") {
                StageEditorSection(
                  stageTitle = tr("Số liệu Mớn nước Initial (Trước làm hàng)", "Initial Draft Readings (Before Ops)"),
                  vessel = vessel,
                  stage = initialStage,
                  stageResult = liveSummary.initialResult,
                  meanMode = meanMode,
                  onStageChange = { initialStage = it },
                  onFillSample = {
                    val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                    initialStage = DraftStageData(
                      surveyTimeText = nowStr,
                      fwdPort = 3.12,
                      fwdStbd = 3.14,
                      midPort = 3.64,
                      midStbd = 3.66,
                      aftPort = 4.22,
                      aftStbd = 4.24,
                      waterDensity = 1.022,
                      ballastWater = 14200.0,
                      fuelOil = 420.0,
                      dieselOil = 75.0,
                      freshWater = 185.0,
                      others = 30.0
                    )
                  }
                )
              }
              item(key = "initial_diagram") {
                HullDraftDiagram(
                  result = liveSummary.initialResult,
                  stageLabel = "Initial"
                )
              }
              item(key = "initial_breakdown") {
                StageCalculationBreakdownCard(
                  title = tr("Kết quả tính toán Initial", "Initial Calculation Breakdown"),
                  result = liveSummary.initialResult,
                  shipConstant = liveSummary.shipConstant,
                  isManualConstant = false,
                  surveyType = surveyType,
                  isIntermediateTab = false,
                  isFinalTab = false,
                  vesselLightShip = vessel.lightShip,
                  initialNetDisplacement = liveSummary.initialResult.netDisplacement,
                  cargoWeight = liveSummary.cargoWeight,
                  intermediateCargoVsInitial = null,
                  blQuantity = currentDraftSurvey.blQuantity,
                  blDifference = liveSummary.blDifference,
                  blDifferencePercent = liveSummary.blDifferencePercent
                )
              }
            }
            2 -> {
              item(key = "inter_toggle_card") {
                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
                ) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = tr("Kích hoạt Mớn Trung gian (Trong hồ sơ)", "Enable Intermediate Stage"),
                          style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                          text = tr(
                            "Tự nhập Constant (không lấy từ Initial). Chỉ theo dõi trong hồ sơ, KHÔNG xuất hiện khi in Initial / Final.",
                            "Manual Constant entry (independent of Initial). Tracked in workspace only; excluded from Initial / Final printouts."
                          ),
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                      Switch(
                        checked = hasIntermediateStage,
                        onCheckedChange = { enabled ->
                          hasIntermediateStage = enabled
                          if (enabled && intermediateStage.fwdPort == 0.0 && intermediateStage.aftPort == 0.0) {
                            val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                            intermediateStage = intermediateStage.copy(
                              surveyTimeText = nowStr,
                              waterDensity = initialStage.waterDensity
                            )
                          }
                        },
                        modifier = Modifier.testTag("enable_intermediate_stage_switch")
                      )
                    }

                    if (!hasIntermediateStage) {
                      Button(
                        onClick = {
                          hasIntermediateStage = true
                          if (intermediateStage.fwdPort == 0.0 && intermediateStage.aftPort == 0.0) {
                            val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                            intermediateStage = intermediateStage.copy(
                              surveyTimeText = nowStr,
                              waterDensity = initialStage.waterDensity
                            )
                          }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quick_enable_intermediate_btn"),
                        shape = RoundedCornerShape(12.dp)
                      ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Bắt đầu nhập Mớn Trung gian ngay", "Start Entering Intermediate Drafts"))
                      }
                    }
                  }
                }
              }

              if (hasIntermediateStage) {
                val interRes = liveSummary.intermediateResult ?: liveSummary.initialResult
                val interCargoOnBoard = liveSummary.intermediateCargoOnBoard ?: 0.0
                val manualConstVal = manualConstantText.toDoubleOrNull() ?: 0.0
                val cargoToLoadVal = cargoToLoadText.toDoubleOrNull() ?: 0.0
                val intermediateBalance = if (cargoToLoadVal > 0.0) {
                  DraftSurveyCalculator.calculateIntermediateBalance(
                    cargoToLoad = cargoToLoadVal,
                    surveyType = surveyType,
                    basis = interBalanceBasis,
                    cargoOnBoard = interCargoOnBoard,
                    cargoVsInitial = liveSummary.intermediateCargoVsInitial
                  )
                } else {
                  null
                }
                item(key = "inter_banner") {
                  LiveKeyResultsBanner(
                    stageLabel = tr("GIÁM ĐỊNH TRUNG GIAN • CONSTANT TAY", "INTERMEDIATE • MANUAL CONSTANT"),
                    result = interRes,
                    summary = liveSummary,
                    hasFinalStage = hasFinalStage,
                    isIntermediateTab = true,
                    isFinalTab = false,
                    intermediateBalance = intermediateBalance
                  )
                }
                item(key = "inter_cargo_to_load") {
                  CargoToLoadRemainingCard(
                    cargoToLoadText = cargoToLoadText,
                    onCargoToLoadChange = { nextText ->
                      cargoToLoadText = nextText
                      intermediateStage = intermediateStage.copy(
                        cargoToLoad = nextText.toDoubleOrNull() ?: 0.0
                      )
                    },
                    blQuantity = currentDraftSurvey.blQuantity,
                    surveyType = surveyType,
                    selectedBasis = interBalanceBasis,
                    onSelectBasis = { interBalanceBasis = it },
                    cargoOnBoard = interCargoOnBoard,
                    cargoVsInitial = liveSummary.intermediateCargoVsInitial,
                    balance = intermediateBalance
                  )
                }
                item(key = "stage_editor_inter") {
                  StageEditorSection(
                    stageTitle = tr("Số liệu Mớn nước Trung gian (Intermediate)", "Intermediate Draft Readings"),
                    vessel = vessel,
                    stage = intermediateStage,
                    stageResult = interRes,
                    meanMode = meanMode,
                    onStageChange = { intermediateStage = it },
                    onFillSample = {
                      val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                      intermediateStage = DraftStageData(
                        surveyTimeText = nowStr,
                        fwdPort = 7.42,
                        fwdStbd = 7.46,
                        midPort = 7.86,
                        midStbd = 7.90,
                        aftPort = 8.28,
                        aftStbd = 8.32,
                        waterDensity = 1.022,
                        ballastWater = 1200.0,
                        fuelOil = 410.0,
                        dieselOil = 72.0,
                        freshWater = 175.0,
                        others = 30.0,
                        cargoToLoad = cargoToLoadText.toDoubleOrNull() ?: 0.0
                      )
                    }
                  )
                }
                item(key = "inter_manual_constant") {
                  ManualConstantInputCard(
                    manualConstantText = manualConstantText,
                    onManualConstantChange = { manualConstantText = it },
                    vesselLightShip = vessel.lightShip,
                    netDisplacement = interRes.netDisplacement,
                    cargoOnBoard = interCargoOnBoard,
                    cargoVsInitial = liveSummary.intermediateCargoVsInitial,
                    surveyType = surveyType
                  )
                }
                item(key = "inter_diagram") {
                  HullDraftDiagram(
                    result = interRes,
                    stageLabel = "Intermediate"
                  )
                }
                item(key = "inter_breakdown") {
                  StageCalculationBreakdownCard(
                    title = tr("Kết quả tính toán Trung gian", "Intermediate Calculation Breakdown"),
                    result = interRes,
                    shipConstant = manualConstVal,
                    isManualConstant = true,
                    surveyType = surveyType,
                    isIntermediateTab = true,
                    isFinalTab = false,
                    vesselLightShip = vessel.lightShip,
                    initialNetDisplacement = liveSummary.initialResult.netDisplacement,
                    cargoWeight = interCargoOnBoard,
                    intermediateCargoVsInitial = liveSummary.intermediateCargoVsInitial,
                    intermediateBalance = intermediateBalance,
                    blQuantity = currentDraftSurvey.blQuantity,
                    blDifference = liveSummary.blDifference,
                    blDifferencePercent = liveSummary.blDifferencePercent
                  )
                }
              }
            }
            3 -> {
              item(key = "final_toggle_card") {
                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Kích hoạt số liệu Final", "Enable Final Stage"), style = MaterialTheme.typography.titleMedium)
                        Text(
                          tr("Tính ngay lượng hàng đã xếp lên tàu hoặc đã dỡ khỏi tàu", "Calculate Cargo Loaded or Discharged immediately"),
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                      Switch(
                        checked = hasFinalStage,
                        onCheckedChange = { enabled ->
                          hasFinalStage = enabled
                          if (enabled && finalStage.fwdPort == 0.0 && finalStage.aftPort == 0.0) {
                            val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                            finalStage = finalStage.copy(
                              surveyTimeText = nowStr,
                              waterDensity = initialStage.waterDensity
                            )
                          }
                        },
                        modifier = Modifier.testTag("enable_final_stage_switch")
                      )
                    }

                    // Operation selector right inside Final tab so user immediately sees Loaded vs Discharged
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                      SurveyType.entries.forEach { op ->
                        FilterChip(
                          selected = surveyType == op,
                          onClick = { surveyType = op },
                          label = {
                            Text(
                              if (op == SurveyType.LOADING) tr("Xếp hàng (Đã xếp)", "Loading (Loaded)")
                              else tr("Dỡ hàng (Đã dỡ)", "Discharging (Disch.)")
                            )
                          },
                          modifier = Modifier.weight(1f)
                        )
                      }
                    }

                    if (!hasFinalStage) {
                      Button(
                        onClick = {
                          hasFinalStage = true
                          if (finalStage.fwdPort == 0.0 && finalStage.aftPort == 0.0) {
                            val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                            finalStage = finalStage.copy(
                              surveyTimeText = nowStr,
                              waterDensity = initialStage.waterDensity
                            )
                          }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quick_enable_final_btn"),
                        shape = RoundedCornerShape(12.dp)
                      ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Bắt đầu nhập Mớn Final ngay", "Start Entering Final Drafts"))
                      }
                    }
                  }
                }
              }

              if (hasFinalStage) {
                liveSummary.finalResult?.let { finalRes ->
                  item(key = "final_banner") {
                    LiveKeyResultsBanner(
                      stageLabel = if (surveyType == SurveyType.LOADING) {
                        tr("KẾT QUẢ FINAL • HÀNG ĐÃ XẾP", "FINAL RESULTS • CARGO LOADED")
                      } else {
                        tr("KẾT QUẢ FINAL • HÀNG ĐÃ DỠ", "FINAL RESULTS • CARGO DISCHARGED")
                      },
                      result = finalRes,
                      summary = liveSummary,
                      hasFinalStage = true,
                      isIntermediateTab = false,
                      isFinalTab = true
                    )
                  }
                }
                item(key = "stage_editor_final") {
                  StageEditorSection(
                    stageTitle = tr("Số liệu Mớn nước Final (Sau làm hàng)", "Final Draft Readings (After Ops)"),
                    vessel = vessel,
                    stage = finalStage,
                    stageResult = liveSummary.finalResult ?: liveSummary.initialResult,
                    meanMode = meanMode,
                    onStageChange = { finalStage = it },
                    onFillSample = {
                      val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
                      finalStage = DraftStageData(
                        surveyTimeText = nowStr,
                        fwdPort = 10.62,
                        fwdStbd = 10.64,
                        midPort = 10.95,
                        midStbd = 10.97,
                        aftPort = 11.24,
                        aftStbd = 11.26,
                        waterDensity = 1.022,
                        ballastWater = 420.0,
                        fuelOil = 405.0,
                        dieselOil = 70.0,
                        freshWater = 165.0,
                        others = 30.0
                      )
                    }
                  )
                }
                item(key = "final_diagram") {
                  HullDraftDiagram(
                    result = liveSummary.finalResult ?: liveSummary.initialResult,
                    stageLabel = "Final"
                  )
                }
                liveSummary.finalResult?.let { finalRes ->
                  item(key = "final_breakdown") {
                    StageCalculationBreakdownCard(
                      title = tr("Kết quả tính toán Final", "Final Calculation Breakdown"),
                      result = finalRes,
                      shipConstant = liveSummary.shipConstant,
                      isManualConstant = false,
                      surveyType = surveyType,
                      isIntermediateTab = false,
                      isFinalTab = true,
                      vesselLightShip = vessel.lightShip,
                      initialNetDisplacement = liveSummary.initialResult.netDisplacement,
                      cargoWeight = liveSummary.cargoWeight,
                      intermediateCargoVsInitial = null,
                      blQuantity = currentDraftSurvey.blQuantity,
                      blDifference = liveSummary.blDifference,
                      blDifferencePercent = liveSummary.blDifferencePercent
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

  if (showQuickRenameDialog) {
    AlertDialog(
      onDismissRequest = { showQuickRenameDialog = false },
      title = { Text(tr("Đổi tên file Draft Survey", "Rename Draft Survey File")) },
      text = {
        OutlinedTextField(
          value = pendingSaveFileName,
          onValueChange = { pendingSaveFileName = it },
          label = { Text(tr("Tên file lưu (tùy ý)", "Custom File Name")) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("workspace_quick_rename_input")
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val trimmed = pendingSaveFileName.trim()
            if (trimmed.isNotEmpty()) {
              fileName = trimmed
            }
            showQuickRenameDialog = false
          },
          enabled = pendingSaveFileName.trim().isNotEmpty(),
          modifier = Modifier.testTag("confirm_workspace_quick_rename_btn")
        ) {
          Text(tr("Áp dụng", "Apply"))
        }
      },
      dismissButton = {
        TextButton(onClick = { showQuickRenameDialog = false }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }

  if (showSaveFileDialog) {
    AlertDialog(
      onDismissRequest = { showSaveFileDialog = false },
      title = { Text(tr("Lưu file Draft Survey", "Save Draft Survey File")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = pendingSaveFileName,
            onValueChange = { pendingSaveFileName = it },
            label = { Text(tr("Tên file lưu", "File Name")) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("save_survey_filename_dialog_input")
          )
          if (initialSurvey.id.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(tr("Hình thức lưu:", "Save Mode:"), style = MaterialTheme.typography.labelMedium)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                  selected = !saveAsNewFile,
                  onClick = { saveAsNewFile = false },
                  label = { Text(tr("Ghi đè file này", "Overwrite")) },
                  modifier = Modifier.testTag("survey_save_overwrite_chip")
                )
                FilterChip(
                  selected = saveAsNewFile,
                  onClick = { saveAsNewFile = true },
                  label = { Text(tr("Lưu thành file mới", "Save as New")) },
                  modifier = Modifier.testTag("survey_save_as_new_chip")
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val resolvedName = pendingSaveFileName.trim().ifBlank { finalizedSurvey.displayTitle }
            fileName = resolvedName
            val payload = finalizedSurvey.copy(
              id = if (saveAsNewFile) "" else finalizedSurvey.id,
              fileName = resolvedName
            )
            showSaveFileDialog = false
            onSaveSurvey(payload, false)
          },
          enabled = pendingSaveFileName.trim().isNotEmpty(),
          modifier = Modifier.testTag("confirm_save_survey_filename_btn")
        ) {
          Text(tr("Lưu file", "Save"))
        }
      },
      dismissButton = {
        TextButton(onClick = { showSaveFileDialog = false }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }
}

@Composable
private fun ManualConstantInputCard(
  manualConstantText: String,
  onManualConstantChange: (String) -> Unit,
  vesselLightShip: Double,
  netDisplacement: Double,
  cargoOnBoard: Double,
  cargoVsInitial: Double?,
  surveyType: SurveyType
) {
  val constantVal = manualConstantText.toDoubleOrNull() ?: 0.0
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = tr("CONSTANT TỰ NHẬP TAY (KHÔNG LẤY TỪ INITIAL)", "MANUAL SHIP'S CONSTANT (INDEPENDENT OF INITIAL)"),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.secondary
      )
      NumericInputField(
        value = manualConstantText,
        onValueChange = onManualConstantChange,
        label = tr("Nhập Constant tàu (MT)", "Enter Ship's Constant (MT)"),
        suffix = "MT",
        modifier = Modifier.fillMaxWidth(),
        testTag = "intermediate_manual_constant_input"
      )
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "${tr("Công thức", "Formula")}: Net Δ (${"%,.2f".format(netDisplacement)}) - Lightship (${"%,.1f".format(vesselLightShip)}) - Constant (${"%,.2f".format(constantVal)})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "${tr("Hàng hiện có (On Board)", "Cargo On Board")}: ${"%,.2f".format(cargoOnBoard)} MT",
            style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
          )
          if (cargoVsInitial != null) {
            val refLabel = if (surveyType == SurveyType.LOADING) {
              tr("Tham chiếu đã xếp so với Initial Net Δ", "Ref. vs Initial Net Δ (Loaded)")
            } else {
              tr("Tham chiếu đã dỡ so với Initial Net Δ", "Ref. vs Initial Net Δ (Discharged)")
            }
            Text(
              text = "$refLabel: ${"%,.2f".format(cargoVsInitial)} MT",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CargoToLoadRemainingCard(
  cargoToLoadText: String,
  onCargoToLoadChange: (String) -> Unit,
  blQuantity: Double,
  surveyType: SurveyType,
  selectedBasis: IntermediateSurveyBasis,
  onSelectBasis: (IntermediateSurveyBasis) -> Unit,
  cargoOnBoard: Double,
  cargoVsInitial: Double?,
  balance: IntermediateCargoBalance?
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth().testTag("intermediate_cargo_to_load_card")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = tr("CARGO TO LOAD • CÒN LẠI XẾP / DỠ", "CARGO TO LOAD • REMAINING BALANCE"),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = tr(
              "Nhập tổng lượng hàng kế hoạch để tính phần còn phải xếp hoặc dỡ theo số Survey",
              "Enter target cargo quantity to compute remaining load or discharge from survey"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (blQuantity > 0.0) {
          TextButton(
            onClick = { onCargoToLoadChange(blQuantity.toString()) },
            modifier = Modifier.testTag("use_bl_for_cargo_to_load_btn")
          ) {
            Text(tr("Lấy B/L", "Use B/L"), fontWeight = FontWeight.Bold)
          }
        }
      }

      NumericInputField(
        value = cargoToLoadText,
        onValueChange = onCargoToLoadChange,
        label = tr("Cargo to load (MT)", "Cargo to load (MT)"),
        suffix = "MT",
        modifier = Modifier.fillMaxWidth(),
        testTag = "intermediate_cargo_to_load_input"
      )

      // Survey Comparison Basis Chips
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = selectedBasis == IntermediateSurveyBasis.VS_INITIAL,
          onClick = { onSelectBasis(IntermediateSurveyBasis.VS_INITIAL) },
          enabled = cargoVsInitial != null,
          label = {
            Text(
              text = if (surveyType == SurveyType.LOADING) {
                tr("Từ Initial (Đã xếp)", "vs Initial (Loaded)")
              } else {
                tr("Từ Initial (Đã dỡ)", "vs Initial (Disch.)")
              },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          },
          modifier = Modifier.weight(1f).testTag("inter_basis_vs_initial_chip")
        )
        FilterChip(
          selected = selectedBasis == IntermediateSurveyBasis.ON_BOARD,
          onClick = { onSelectBasis(IntermediateSurveyBasis.ON_BOARD) },
          label = {
            Text(
              text = tr("Hàng trên tàu (On Board)", "Cargo On Board"),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          },
          modifier = Modifier.weight(1f).testTag("inter_basis_on_board_chip")
        )
      }

      if (balance != null) {
        val isOverloadDischarge = balance.action == RemainingCargoAction.TO_DISCHARGE &&
          !(surveyType == SurveyType.DISCHARGING && balance.basis == IntermediateSurveyBasis.VS_INITIAL)
        val isNormalDischarge = balance.action == RemainingCargoAction.TO_DISCHARGE &&
          surveyType == SurveyType.DISCHARGING && balance.basis == IntermediateSurveyBasis.VS_INITIAL

        val boxContainer = when (balance.action) {
          RemainingCargoAction.TO_LOAD -> MaterialTheme.colorScheme.primaryContainer
          RemainingCargoAction.TO_DISCHARGE -> if (isOverloadDischarge) {
            MaterialTheme.colorScheme.errorContainer
          } else {
            MaterialTheme.colorScheme.tertiaryContainer
          }
          RemainingCargoAction.ON_TARGET -> MaterialTheme.colorScheme.secondaryContainer
        }
        val boxContent = when (balance.action) {
          RemainingCargoAction.TO_LOAD -> MaterialTheme.colorScheme.onPrimaryContainer
          RemainingCargoAction.TO_DISCHARGE -> if (isOverloadDischarge) {
            MaterialTheme.colorScheme.onErrorContainer
          } else {
            MaterialTheme.colorScheme.onTertiaryContainer
          }
          RemainingCargoAction.ON_TARGET -> MaterialTheme.colorScheme.onSecondaryContainer
        }
        val actionTitle = when (balance.action) {
          RemainingCargoAction.TO_LOAD -> tr(
            "CÒN LẠI CẦN XẾP (TO LOAD)",
            "REMAINING TO LOAD"
          )
          RemainingCargoAction.TO_DISCHARGE -> if (isNormalDischarge) {
            tr("CÒN LẠI CẦN DỠ (TO DISCHARGE)", "REMAINING TO DISCHARGE")
          } else {
            tr("VƯỢT MỨC — CẦN DỠ BỚT (TO DISCHARGE)", "OVER TARGET — TO DISCHARGE")
          }
          RemainingCargoAction.ON_TARGET -> tr(
            "ĐẠT ĐỦ KẾ HOẠCH (ON TARGET)",
            "ON TARGET (COMPLETE)"
          )
        }
        val valueDisplay = when (balance.action) {
          RemainingCargoAction.TO_LOAD -> "+${"%,.2f".format(balance.absoluteRemaining)} MT"
          RemainingCargoAction.TO_DISCHARGE -> if (isNormalDischarge) {
            "${"%,.2f".format(balance.absoluteRemaining)} MT"
          } else {
            "-${"%,.2f".format(balance.absoluteRemaining)} MT"
          }
          RemainingCargoAction.ON_TARGET -> "0.00 MT"
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = boxContainer,
          border = BorderStroke(1.5.dp, boxContent.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().testTag("intermediate_remaining_cargo_result")
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = actionTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = boxContent,
                modifier = Modifier.weight(1f)
              )
              Text(
                text = valueDisplay,
                style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = boxContent
              )
            }
            Text(
              text = "Cargo to load (${"%,.2f".format(balance.targetCargoToLoad)}) − Survey (${"%,.2f".format(balance.surveyCargoAmount)}) = ${signedFormat(balance.remainingSigned)} MT",
              style = MaterialTheme.typography.bodySmall,
              color = boxContent.copy(alpha = 0.85f)
            )
            // Secondary quick cross-check line
            val altBasis = if (balance.basis == IntermediateSurveyBasis.VS_INITIAL) {
              IntermediateSurveyBasis.ON_BOARD
            } else if (cargoVsInitial != null) {
              IntermediateSurveyBasis.VS_INITIAL
            } else {
              null
            }
            if (altBasis != null) {
              val altBalance = DraftSurveyCalculator.calculateIntermediateBalance(
                cargoToLoad = balance.targetCargoToLoad,
                surveyType = surveyType,
                basis = altBasis,
                cargoOnBoard = cargoOnBoard,
                cargoVsInitial = cargoVsInitial
              )
              val altLabel = if (altBasis == IntermediateSurveyBasis.ON_BOARD) {
                tr("Đối chiếu theo Hàng trên tàu (On Board)", "Cross-check vs On Board")
              } else {
                tr("Đối chiếu theo Initial → Trung gian", "Cross-check vs Initial")
              }
              val altVerb = when (altBalance.action) {
                RemainingCargoAction.TO_LOAD -> tr("Cần xếp", "To Load")
                RemainingCargoAction.TO_DISCHARGE -> tr("Cần dỡ", "To Disch.")
                RemainingCargoAction.ON_TARGET -> tr("Đủ", "On Target")
              }
              Text(
                text = "$altLabel (${"%,.2f".format(altBalance.surveyCargoAmount)} MT): $altVerb ${"%,.2f".format(altBalance.absoluteRemaining)} MT",
                style = MaterialTheme.typography.labelSmall,
                color = boxContent.copy(alpha = 0.8f)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LiveKeyResultsBanner(
  stageLabel: String,
  result: StageCalculationResult,
  summary: SurveyCalculationSummary,
  hasFinalStage: Boolean,
  isIntermediateTab: Boolean,
  isFinalTab: Boolean,
  intermediateBalance: IntermediateCargoBalance? = null
) {
  val primaryTitle = when {
    isIntermediateTab -> tr("HÀNG HIỆN CÓ (ON BOARD)", "CARGO ON BOARD")
    hasFinalStage && summary.survey.surveyTypeEnum == SurveyType.LOADING -> tr("LƯỢNG HÀNG ĐÃ XẾP", "CARGO LOADED")
    hasFinalStage && summary.survey.surveyTypeEnum == SurveyType.DISCHARGING -> tr("LƯỢNG HÀNG ĐÃ DỠ", "CARGO DISCHARGED")
    else -> tr("CHIẾM NƯỚC TỊNH (NET Δ)", "NET DISPLACEMENT")
  }
  val primaryValue = when {
    isIntermediateTab -> "${"%,.2f".format(summary.intermediateCargoOnBoard ?: 0.0)} MT"
    hasFinalStage -> "${"%,.2f".format(summary.cargoWeight)} MT"
    else -> "${"%,.2f".format(result.netDisplacement)} MT"
  }
  val constantBadgeLabel = if (isIntermediateTab) {
    "${tr("Const (Tay)", "Manual Const")}: ${"%.1f".format(summary.survey.manualConstant)} MT"
  } else {
    "Constant: ${"%.1f".format(summary.shipConstant)} MT"
  }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().testTag("survey_live_results_banner")
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stageLabel,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.secondaryContainer
        ) {
          Text(
            text = constantBadgeLabel,
            style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        HighlightMetricTile(
          label = primaryTitle,
          value = primaryValue,
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          borderColor = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.weight(1.3f)
        )
        HighlightMetricTile(
          label = "D (M/M)",
          value = "${"%.4f".format(result.selectedMeanDraft)} m",
          containerColor = MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.primary,
          borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
          modifier = Modifier.weight(0.88f)
        )
        HighlightMetricTile(
          label = "TRUE TRIM",
          value = "${signedFormat(result.trueTrim, 3)} m",
          containerColor = MaterialTheme.colorScheme.tertiaryContainer,
          contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
          borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f),
          modifier = Modifier.weight(0.82f)
        )
      }

      if (isIntermediateTab && intermediateBalance != null) {
        val remLabel = when (intermediateBalance.action) {
          RemainingCargoAction.TO_LOAD -> tr("Còn phải xếp", "To Load")
          RemainingCargoAction.TO_DISCHARGE -> tr("Cần dỡ", "To Disch.")
          RemainingCargoAction.ON_TARGET -> tr("Đủ hàng", "On Target")
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surface
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Cargo to load: ${"%,.1f".format(intermediateBalance.targetCargoToLoad)} MT",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "$remLabel: ${"%,.2f".format(intermediateBalance.absoluteRemaining)} MT",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = if (intermediateBalance.action == RemainingCargoAction.TO_DISCHARGE) {
                MaterialTheme.colorScheme.error
              } else {
                MaterialTheme.colorScheme.primary
              }
            )
          }
        }
      }

      if (isFinalTab && hasFinalStage) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surface
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Initial Net Δ: ${"%,.1f".format(summary.initialResult.netDisplacement)} → Final: ${"%,.1f".format(result.netDisplacement)} MT",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            if (summary.blDifference != null && summary.blDifferencePercent != null) {
              Text(
                text = "B/L: ${signedFormat(summary.blDifference, 1)} MT",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HighlightMetricTile(
  label: String,
  value: String,
  containerColor: Color,
  contentColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = contentColor.copy(alpha = 0.85f),
        maxLines = 1
      )
      Text(
        text = value,
        style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
        color = contentColor,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun StageEditorSection(
  stageTitle: String,
  vessel: Vessel,
  stage: DraftStageData,
  stageResult: StageCalculationResult,
  meanMode: MeanDraftMode = MeanDraftMode.QUARTER_MEAN,
  onStageChange: (DraftStageData) -> Unit,
  onFillSample: () -> Unit
) {
  var showSixDraftDensityDialog by remember { mutableStateOf(false) }
  var timeText by remember(stage.surveyTimeText) { mutableStateOf(stage.surveyTimeText) }
  var fwdPortText by remember { mutableStateOf(formatInput(stage.fwdPort)) }
  var fwdStbdText by remember { mutableStateOf(formatInput(stage.fwdStbd)) }

  var midPortText by remember { mutableStateOf(formatInput(stage.midPort)) }
  var midStbdText by remember { mutableStateOf(formatInput(stage.midStbd)) }

  var aftPortText by remember { mutableStateOf(formatInput(stage.aftPort)) }
  var aftStbdText by remember { mutableStateOf(formatInput(stage.aftStbd)) }

  var useCustomMarkDist by remember { mutableStateOf(stage.useCustomMarkDist) }
  var customFwdDistText by remember {
    mutableStateOf(formatMarkDistInput(if (stage.useCustomMarkDist) stage.customFwdMarkDist else stageResult.effectiveFwdMarkDist))
  }
  var customMidDistText by remember {
    mutableStateOf(formatMarkDistInput(if (stage.useCustomMarkDist) stage.customMidMarkDist else stageResult.effectiveMidMarkDist))
  }
  var customAftDistText by remember {
    mutableStateOf(formatMarkDistInput(if (stage.useCustomMarkDist) stage.customAftMarkDist else stageResult.effectiveAftMarkDist))
  }

  var densityText by remember { mutableStateOf(if (stage.waterDensity > 0) stage.waterDensity.toString() else "1.025") }
  var bwText by remember { mutableStateOf(formatInput(stage.ballastWater)) }
  var foText by remember { mutableStateOf(formatInput(stage.fuelOil)) }
  var doText by remember { mutableStateOf(formatInput(stage.dieselOil)) }
  var fwText by remember { mutableStateOf(formatInput(stage.freshWater)) }
  var othersText by remember { mutableStateOf(formatInput(stage.others)) }

  fun emitUpdate() {
    onStageChange(
      DraftStageData(
        surveyTimeText = timeText,
        fwdPort = fwdPortText.toDoubleOrNull() ?: 0.0,
        fwdStbd = fwdStbdText.toDoubleOrNull() ?: 0.0,
        midPort = midPortText.toDoubleOrNull() ?: 0.0,
        midStbd = midStbdText.toDoubleOrNull() ?: 0.0,
        aftPort = aftPortText.toDoubleOrNull() ?: 0.0,
        aftStbd = aftStbdText.toDoubleOrNull() ?: 0.0,
        waterDensity = (densityText.toDoubleOrNull() ?: 1.025).coerceIn(0.95, 1.1),
        ballastWater = (bwText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        fuelOil = (foText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        dieselOil = (doText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        freshWater = (fwText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        others = (othersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
        useCustomMarkDist = useCustomMarkDist,
        customFwdMarkDist = customFwdDistText.toDoubleOrNull() ?: stageResult.effectiveFwdMarkDist,
        customMidMarkDist = customMidDistText.toDoubleOrNull() ?: stageResult.effectiveMidMarkDist,
        customAftMarkDist = customAftDistText.toDoubleOrNull() ?: stageResult.effectiveAftMarkDist,
        aftAtRudder = false,
      )
    )
  }

  Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(stageTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onFillSample) {
          Text(tr("Nạp mẫu", "Load Sample"))
        }
      }

      LaunchedEffect(
        stage.fwdPort, stage.fwdStbd, stage.midPort, stage.midStbd, stage.aftPort, stage.aftStbd,
        stage.waterDensity, stage.ballastWater, stage.useCustomMarkDist, stage.customFwdMarkDist, stage.customMidMarkDist, stage.customAftMarkDist
      ) {
        if ((fwdPortText.toDoubleOrNull() ?: 0.0) != stage.fwdPort) fwdPortText = formatInput(stage.fwdPort)
        if ((fwdStbdText.toDoubleOrNull() ?: 0.0) != stage.fwdStbd) fwdStbdText = formatInput(stage.fwdStbd)

        if ((midPortText.toDoubleOrNull() ?: 0.0) != stage.midPort) midPortText = formatInput(stage.midPort)
        if ((midStbdText.toDoubleOrNull() ?: 0.0) != stage.midStbd) midStbdText = formatInput(stage.midStbd)

        if ((aftPortText.toDoubleOrNull() ?: 0.0) != stage.aftPort) aftPortText = formatInput(stage.aftPort)
        if ((aftStbdText.toDoubleOrNull() ?: 0.0) != stage.aftStbd) aftStbdText = formatInput(stage.aftStbd)

        if (useCustomMarkDist != stage.useCustomMarkDist) useCustomMarkDist = stage.useCustomMarkDist
        if (stage.useCustomMarkDist) {
          if ((customFwdDistText.toDoubleOrNull() ?: 0.0) != stage.customFwdMarkDist) customFwdDistText = formatMarkDistInput(stage.customFwdMarkDist)
          if ((customMidDistText.toDoubleOrNull() ?: 0.0) != stage.customMidMarkDist) customMidDistText = formatMarkDistInput(stage.customMidMarkDist)
          if ((customAftDistText.toDoubleOrNull() ?: 0.0) != stage.customAftMarkDist) customAftDistText = formatMarkDistInput(stage.customAftMarkDist)
        }

        if ((densityText.toDoubleOrNull() ?: 1.025) != stage.waterDensity) densityText = stage.waterDensity.toString()
        if ((bwText.toDoubleOrNull() ?: 0.0) != stage.ballastWater) bwText = formatInput(stage.ballastWater)
        if ((foText.toDoubleOrNull() ?: 0.0) != stage.fuelOil) foText = formatInput(stage.fuelOil)
        if ((doText.toDoubleOrNull() ?: 0.0) != stage.dieselOil) doText = formatInput(stage.dieselOil)
        if ((fwText.toDoubleOrNull() ?: 0.0) != stage.freshWater) fwText = formatInput(stage.freshWater)
        if ((othersText.toDoubleOrNull() ?: 0.0) != stage.others) othersText = formatInput(stage.others)
      }

      HullDraftInputBlueprint(
        densityText = densityText,
        onDensityChange = { densityText = it; emitUpdate() },
        fwdPortText = fwdPortText,
        onFwdPortChange = { fwdPortText = it; emitUpdate() },
        fwdStbdText = fwdStbdText,
        onFwdStbdChange = { fwdStbdText = it; emitUpdate() },
        midPortText = midPortText,
        onMidPortChange = { midPortText = it; emitUpdate() },
        midStbdText = midStbdText,
        onMidStbdChange = { midStbdText = it; emitUpdate() },
        aftPortText = aftPortText,
        onAftPortChange = { aftPortText = it; emitUpdate() },
        aftStbdText = aftStbdText,
        onAftStbdChange = { aftStbdText = it; emitUpdate() },
        stageResult = stageResult
      )

      OutlinedTextField(
        value = timeText,
        onValueChange = { timeText = it; emitUpdate() },
        label = { Text(tr("Thời gian đọc mớn", "Reading Date / Time")) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
      )

      OutlinedButton(
        onClick = { showSixDraftDensityDialog = true },
        enabled = (stage.fwdPort > 0.0 || stage.midPort > 0.0 || stage.aftPort > 0.0),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_stage_density_6draft_dialog_btn")
      ) {
        Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("Đổi cả 6 mớn sang tỷ trọng (Density) mới", "Convert All 6 Drafts to New Density"))
      }

      if (showSixDraftDensityDialog) {
        SixDraftDensityConverterDialog(
          vessel = vessel,
          stage = stage,
          meanMode = meanMode,
          onDismiss = { showSixDraftDensityDialog = false },
          onApplyAdjustedStage = { updatedStage ->
            onStageChange(updatedStage)
            showSixDraftDensityDialog = false
          }
        )
      }

      // Highlighted Mean Drafts & D(M/M) Summary Pill
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth().testTag("mean_draft_summary_strip")
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = tr("TỔNG HỢP MỚN TRUNG BÌNH", "MEAN DRAFT SUMMARY"),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
              text = "D(M/M): ${"%.4f".format(stageResult.selectedMeanDraft)} m",
              style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MeanSummaryCol(tr("Mũi TB", "Fwd Mean"), "${"%.3f".format(stageResult.fwdMean)} m")
            MeanSummaryCol(tr("Giữa TB", "Mid Mean"), "${"%.3f".format(stageResult.midMean)} m")
            MeanSummaryCol(tr("Lái TB", "Aft Mean"), "${"%.3f".format(stageResult.aftMean)} m")
            MeanSummaryCol(tr("Chúi QS", "Obs Trim"), "${signedFormat(stageResult.observedTrim, 3)} m")
          }
        }
      }

      // Mark Distance & Perpendicular Correction Card (dF / dM / dA + live TH 1/TH 2 auto-switch indicator + optional stage override)
      val fwdAutoCase2 = !useCustomMarkDist && stageResult.fwdRuleStep != null
      val midAutoCase2 = !useCustomMarkDist && stageResult.midRuleStep != null
      val aftAutoCase2 = !useCustomMarkDist && stageResult.aftRuleStep != null
      val ruleSwitched = fwdAutoCase2 || midAutoCase2 || aftAutoCase2
      val autoSwitchedSummary = buildList {
        stageResult.fwdRuleStep?.let { step ->
          val op = if (step.strictGreater) ">" else "≥"
          add("F ($op${"%.2f".format(step.fromDraft)}m)")
        }
        stageResult.midRuleStep?.let { step ->
          val op = if (step.strictGreater) ">" else "≥"
          add("M ($op${"%.2f".format(step.fromDraft)}m)")
        }
        stageResult.aftRuleStep?.let { step ->
          val op = if (step.strictGreater) ">" else "≥"
          add("A ($op${"%.2f".format(step.fromDraft)}m)")
        }
      }.joinToString(", ")

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (ruleSwitched || useCustomMarkDist) {
          MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        } else {
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
          1.dp,
          if (ruleSwitched || useCustomMarkDist) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth().testTag("mark_distance_correction_card")
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = tr("Hiệu chỉnh khoảng cách thước mớn (Mũi / Giữa / Lái)", "Perpendicular Mark Distances (Fwd / Mid / Aft)"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = when {
                  useCustomMarkDist -> tr("Đang tự chỉnh riêng cho giai đoạn này", "Using stage-specific custom distances")
                  ruleSwitched -> tr("Tự nhảy TH 2 tại: $autoSwitchedSummary", "Auto-switched Case 2: $autoSwitchedSummary")
                  vessel.markRules.hasAnyRule -> tr("Tự động (TH 1) • Sẵn sàng nhảy TH 2 theo mớn", "Auto (Case 1) • Draft auto-switch ready")
                  else -> tr("Dùng khoảng cách gốc trên tàu • LBM = ${"%.2f".format(stageResult.lbm)} m", "Using vessel base distances • LBM = ${"%.2f".format(stageResult.lbm)} m")
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (ruleSwitched || useCustomMarkDist) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (ruleSwitched) FontWeight.Bold else FontWeight.Normal
              )
            }
            Switch(
              checked = useCustomMarkDist,
              onCheckedChange = { enabled ->
                useCustomMarkDist = enabled
                if (enabled) {
                  customFwdDistText = formatMarkDistInput(stageResult.effectiveFwdMarkDist)
                  customMidDistText = formatMarkDistInput(stageResult.effectiveMidMarkDist)
                  customAftDistText = formatMarkDistInput(stageResult.effectiveAftMarkDist)
                }
                emitUpdate()
              },
              modifier = Modifier.testTag("stage_custom_mark_dist_switch")
            )
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MeanSummaryCol(
              label = if (fwdAutoCase2) "dF (${tr("Mũi • TH 2", "Fwd • C2")})" else "dF (${tr("Mũi", "Fwd")})",
              value = "${"%.2f".format(stageResult.effectiveFwdMarkDist)}m (${signedFormat(stageResult.fwdCorrection, 3)})"
            )
            MeanSummaryCol(
              label = if (midAutoCase2) "dM (${tr("Giữa • TH 2", "Mid • C2")})" else "dM (${tr("Giữa", "Mid")})",
              value = "${"%.2f".format(stageResult.effectiveMidMarkDist)}m (${signedFormat(stageResult.midCorrection, 3)})"
            )
            MeanSummaryCol(
              label = if (aftAutoCase2) "dA (${tr("Lái • TH 2", "Aft • C2")})" else "dA (${tr("Lái", "Aft")})",
              value = "${"%.2f".format(stageResult.effectiveAftMarkDist)}m (${signedFormat(stageResult.aftCorrection, 3)})"
            )
          }

          if (useCustomMarkDist) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              NumericInputField(
                value = customFwdDistText,
                onValueChange = { customFwdDistText = it; emitUpdate() },
                label = tr("dF Mũi", "dF Fwd"),
                suffix = "m",
                modifier = Modifier.weight(1f),
                testTag = "custom_df_input"
              )
              NumericInputField(
                value = customMidDistText,
                onValueChange = { customMidDistText = it; emitUpdate() },
                label = tr("dM Giữa", "dM Mid"),
                suffix = "m",
                modifier = Modifier.weight(1f),
                testTag = "custom_dm_input"
              )
              NumericInputField(
                value = customAftDistText,
                onValueChange = { customAftDistText = it; emitUpdate() },
                label = tr("dA Lái", "dA Aft"),
                suffix = "m",
                modifier = Modifier.weight(1f),
                testTag = "custom_da_input"
              )
            }
          }
        }
      }

      HorizontalDivider(Modifier.padding(vertical = 4.dp))
      Text(
        text = tr("Các lượng khấu trừ (Deductibles - MT)", "Deductibles (MT)"),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInputField(bwText, { bwText = it; emitUpdate() }, "Ballast (BW)", "MT", Modifier.weight(1f))
        NumericInputField(foText, { foText = it; emitUpdate() }, tr("Dầu FO", "Fuel Oil (FO)"), "MT", Modifier.weight(1f))
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInputField(doText, { doText = it; emitUpdate() }, tr("Dầu DO", "Diesel Oil (DO)"), "MT", Modifier.weight(1f))
        NumericInputField(fwText, { fwText = it; emitUpdate() }, tr("Nước ngọt FW", "Fresh Water (FW)"), "MT", Modifier.weight(1f))
      }
      NumericInputField(othersText, { othersText = it; emitUpdate() }, tr("Khác / Dầu nhờn / Cặn", "Others / Lube / Unpumpables"), "MT", Modifier.fillMaxWidth())
    }
  }
}

@Composable
private fun MeanSummaryCol(label: String, value: String) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
    )
    Text(
      text = value,
      style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSecondaryContainer
    )
  }
}

@Composable
private fun StageCalculationBreakdownCard(
  title: String,
  result: StageCalculationResult,
  shipConstant: Double,
  isManualConstant: Boolean,
  surveyType: SurveyType,
  isIntermediateTab: Boolean,
  isFinalTab: Boolean,
  vesselLightShip: Double,
  initialNetDisplacement: Double,
  cargoWeight: Double,
  intermediateCargoVsInitial: Double?,
  intermediateBalance: IntermediateCargoBalance? = null,
  blQuantity: Double,
  blDifference: Double?,
  blDifferencePercent: Double?
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )
      HorizontalDivider()
      CalcRow(
        label = tr("Mớn TB Quarter Mean (D M/M)", "Mean Draft D(M/M)"),
        value = "${"%.4f".format(result.selectedMeanDraft)} m",
        highlighted = true
      )
      CalcRow(tr("Mớn Mũi TB / Giữa TB / Lái TB", "Mean Fwd / Mid / Aft"), "${"%.3f".format(result.fwdMean)} / ${"%.3f".format(result.midMean)} / ${"%.3f".format(result.aftMean)} m")
      CalcRow(
        tr("Khoảng cách dF / dM / dA (LBM)", "Mark Dist dF / dM / dA (LBM)"),
        "${"%.2f".format(result.effectiveFwdMarkDist)} / ${"%.2f".format(result.effectiveMidMarkDist)} / ${"%.2f".format(result.effectiveAftMarkDist)} m (${"%.2f".format(result.lbm)} m)"
      )
      CalcRow(
        tr("Mớn hiệu chỉnh (Mũi / Giữa / Lái)", "Corrected Draft (Fwd / Mid / Aft)"),
        "${"%.3f".format(result.fwdCorrected)} / ${"%.3f".format(result.midCorrected)} / ${"%.3f".format(result.aftCorrected)} m"
      )
      CalcRow(
        tr("Độ chúi thực (True Trim)", "True Trim"),
        "${"%.3f".format(result.trueTrim)} m (${signedFormat(result.trimAngleDeg, 2)}°)"
      )
      CalcRow(
        tr("Độ nghiêng (List / Heel)", "List / Heel"),
        "${signedFormat(result.listMeters, 3)} m (${signedFormat(result.listAngleDeg, 2)}°)"
      )
      val hogSagDisplay = when {
        result.isSagging -> "${tr("Võng (Sag)", "Sagging")} +${"%.1f".format(result.hullDeflection * 100.0)} cm"
        result.isHogging -> "${tr("Vồng (Hog)", "Hogging")} ${"%.1f".format(result.hullDeflection * 100.0)} cm"
        else -> "0.0 cm"
      }
      CalcRow(
        tr("Biến dạng thân tàu (Hog / Sag)", "Hull Deflection (Hog / Sag)"),
        hogSagDisplay
      )
      CalcRow(
        label = tr("Lượng chiếm nước bảng (Δ tab)", "Hydrostatic Displacement (Δ tab)"),
        value = "${"%.2f".format(result.displacementTab)} MT",
        highlighted = true
      )
      CalcRow(tr("TPC / LCF nội suy", "Interpolated TPC / LCF"), "${"%.2f".format(result.tpc)} MT/cm  |  ${"%.3f".format(result.lcf)} m")
      CalcRow(tr("Hiệu chỉnh chúi cấp 1 (Δ1)", "1st Trim Correction (Δ1)"), "${signedFormat(result.firstTrimCorrection)} MT")
      CalcRow(tr("Hiệu chỉnh Nemoto cấp 2 (Δ2)", "2nd Nemoto Correction (Δ2)"), "${signedFormat(result.secondTrimCorrection)} MT")
      CalcRow(
        label = "${tr("Hiệu chỉnh tỷ trọng", "Density Correction")} (${"%.4f".format(result.stage.waterDensity)})",
        value = "${signedFormat(result.densityCorrection)} MT"
      )
      CalcRow(
        label = tr("Δ theo tỷ trọng nước", "Density Corrected Δ"),
        value = "${"%.2f".format(result.densityCorrectedDisplacement)} MT",
        highlighted = true
      )
      CalcRow(tr("Tổng lượng khấu trừ (BW+FO+DO+FW)", "Total Deductibles (BW+FO+DO+FW)"), "-${"%.2f".format(result.totalDeductibles)} MT")
      HorizontalDivider()

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = tr("Lượng chiếm nước tịnh (Net Δ)", "Net Displacement (Net Δ)"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
          )
          Text(
            text = "${"%.2f".format(result.netDisplacement)} MT",
            style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
          )
        }
      }

      CalcRow(
        label = if (isManualConstant) {
          tr("Ship's Constant (Nhập tay)", "Ship's Constant (Manual)")
        } else {
          tr("Ship's Constant ước tính", "Estimated Ship's Constant")
        },
        value = "${"%.2f".format(shipConstant)} MT",
        highlighted = true
      )

      if (isIntermediateTab) {
        CalcRow(tr("Lightship tàu", "Vessel Lightship"), "${"%.2f".format(vesselLightShip)} MT")
        if (intermediateCargoVsInitial != null) {
          CalcRow(
            label = if (surveyType == SurveyType.LOADING) {
              tr("Tham chiếu đã xếp (so với Initial Net Δ)", "Ref. Loaded (vs Initial Net Δ)")
            } else {
              tr("Tham chiếu đã dỡ (so với Initial Net Δ)", "Ref. Discharged (vs Initial Net Δ)")
            },
            value = "${"%,.2f".format(intermediateCargoVsInitial)} MT"
          )
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
          modifier = Modifier.fillMaxWidth().testTag("intermediate_cargo_result_box")
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = tr("HÀNG HIỆN CÓ TRÊN TÀU", "CARGO ON BOARD"),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
              text = "${"%,.2f".format(cargoWeight)} MT",
              style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
          }
        }
        if (intermediateBalance != null) {
          val remTitle = when (intermediateBalance.action) {
            RemainingCargoAction.TO_LOAD -> tr("Còn lại cần xếp (Cargo to load)", "Remaining to Load")
            RemainingCargoAction.TO_DISCHARGE -> tr("Lượng hàng cần dỡ (To Discharge)", "Remaining to Discharge")
            RemainingCargoAction.ON_TARGET -> tr("Cân đối Cargo to load", "Cargo to load Balance")
          }
          CalcRow(
            label = remTitle,
            value = "${"%,.2f".format(intermediateBalance.absoluteRemaining)} MT",
            highlighted = true
          )
        }
      }

      if (isFinalTab) {
        HorizontalDivider(Modifier.padding(vertical = 2.dp))
        CalcRow(
          label = tr("Net Δ giai đoạn Initial", "Initial Net Displacement"),
          value = "${"%,.2f".format(initialNetDisplacement)} MT"
        )
        CalcRow(
          label = tr("Net Δ giai đoạn Final", "Final Net Displacement"),
          value = "${"%,.2f".format(result.netDisplacement)} MT"
        )
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
          modifier = Modifier.fillMaxWidth().testTag("final_cargo_result_box")
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (surveyType == SurveyType.LOADING) {
                tr("LƯỢNG HÀNG ĐÃ XẾP", "CARGO LOADED")
              } else {
                tr("LƯỢNG HÀNG ĐÃ DỠ", "CARGO DISCHARGED")
              },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
              text = "${"%,.2f".format(cargoWeight)} MT",
              style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
          }
        }
      }

      if (isFinalTab && blQuantity > 0.0 && blDifference != null && blDifferencePercent != null) {
        CalcRow(
          label = "${tr("So với B/L", "vs B/L")} (${"%,.1f".format(blQuantity)} MT)",
          value = "${signedFormat(blDifference)} MT (${"%.3f".format(blDifferencePercent)}%)",
          highlighted = true
        )
      }
    }
  }
}

@Composable
private fun CalcRow(
  label: String,
  value: String,
  highlighted: Boolean = false
) {
  if (highlighted) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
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
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.weight(1f)
        )
        Text(
          text = value,
          style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary
        )
      }
    }
  } else {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f)
      )
      Text(value, style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.SemiBold))
    }
  }
}

private fun formatInput(value: Double): String = if (value == 0.0) "" else value.toString()

private fun formatMarkDistInput(value: Double): String =
  "%.3f".format(Locale.US, value).trimEnd('0').trimEnd('.').ifBlank { "0" }

private fun signedFormat(value: Double, decimals: Int = 2): String =
  if (value >= 0) "+${"%.${decimals}f".format(value)}" else "${"%.${decimals}f".format(value)}"
