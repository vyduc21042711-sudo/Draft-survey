package com.example.ui.trimming

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.domain.HoldModeSolution
import com.example.domain.TrimmingCalculator
import com.example.domain.TrimmingExcelCodec
import com.example.domain.TrimmingProjectCodec
import com.example.model.DraftSurvey
import com.example.model.HoldTrimSpec
import com.example.model.LongitudinalSignMode
import com.example.model.TrimmingProject
import com.example.model.Vessel
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import java.io.File
import java.io.FileOutputStream

private enum class TrimmingWorkspaceTab(
  val titleVi: String,
  val titleEn: String,
  val icon: ImageVector,
  val tag: String
) {
  TRIM_CALC("Tính Trim", "Trim Calc", Icons.Filled.Calculate, "trim_tab_calc"),
  TRIM_TABLE("Bảng Trim", "Trim Table", Icons.Filled.TableChart, "trim_tab_table"),
  HYDROSTATIC("Thủy tĩnh", "Hydrostatic", Icons.Filled.Waves, "trim_tab_hydro"),
  HOLD_LCG("LCG Hầm", "Hold LCG", Icons.Filled.Straighten, "trim_tab_lcg"),
  COMPARE("So sánh", "Compare", Icons.AutoMirrored.Filled.CompareArrows, "trim_tab_compare")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrimmingWorkspaceScreen(
  initialProject: TrimmingProject?,
  vessels: List<Vessel>,
  surveys: List<DraftSurvey>,
  savedProjects: List<TrimmingProject>,
  onSaveProject: (TrimmingProject, onSaved: (String) -> Unit) -> Unit,
  onDeleteProject: (String) -> Unit,
  onUpdateVessel: (Vessel) -> Unit = {},
  onEditVesselData: ((Vessel) -> Unit)? = null,
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val lang = LocalAppLanguage.current

  var activeTab by rememberSaveable { mutableStateOf(TrimmingWorkspaceTab.TRIM_CALC) }
  var hasUserCustomProjectChange by remember { mutableStateOf(initialProject != null || savedProjects.isNotEmpty()) }
  var activeProject by remember {
    mutableStateOf(resolveInitialTrimmingProject(initialProject, savedProjects, vessels))
  }
  LaunchedEffect(initialProject) {
    if (initialProject != null) {
      hasUserCustomProjectChange = true
      activeProject = syncProjectIfVesselMatches(initialProject, vessels)
    }
  }
  // When Room loads saved vessels or after returning from Ship Data editor, keep linked Ship Data synchronized
  LaunchedEffect(vessels) {
    val current = activeProject
    val matched = findLinkedVessel(current, vessels)
    if (matched != null) {
      activeProject = TrimmingCalculator.syncProjectWithVessel(current, matched, rebuildTrimTable = false)
    } else if (!hasUserCustomProjectChange && current.vesselId.isBlank() && vessels.isNotEmpty()) {
      activeProject = buildDefaultFromFirstVessel(vessels.first())
    }
  }

  var showSavedProjectsDialog by remember { mutableStateOf(false) }
  var showSaveDialog by remember { mutableStateOf(false) }
  var saveAsNew by remember { mutableStateOf(false) }
  var pendingSaveName by remember { mutableStateOf("") }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = tr("TRIMMING CARGO BY LCF & TRIMMING TABLE 100MT", "TRIMMING CARGO BY LCF & TRIMMING TABLE 100MT"),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = activeProject.vesselName.ifBlank { activeProject.displayTitle },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("trimming_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Quay lại", "Back"))
          }
        },
        actions = {
          IconButton(
            onClick = { showSavedProjectsDialog = true },
            modifier = Modifier.testTag("trimming_open_saved_btn")
          ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = tr("Dự án đã lưu", "Saved Projects"))
          }
          IconButton(
            onClick = {
              pendingSaveName = activeProject.displayTitle
              saveAsNew = false
              showSaveDialog = true
            },
            modifier = Modifier.testTag("trimming_save_project_btn")
          ) {
            Icon(Icons.Filled.Save, contentDescription = tr("Lưu dự án", "Save Project"))
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    },
    bottomBar = {
      NavigationBar(windowInsets = WindowInsets.navigationBars) {
        TrimmingWorkspaceTab.entries.forEach { tab ->
          NavigationBarItem(
            selected = activeTab == tab,
            onClick = { activeTab = tab },
            icon = { Icon(tab.icon, contentDescription = null) },
            label = {
              Text(
                text = if (lang == com.example.data.local.AppLanguage.ENGLISH) tab.titleEn else tab.titleVi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            },
            modifier = Modifier.testTag(tab.tag)
          )
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        item {
          TrimmingBodyOrchestrator(
            activeTab = activeTab,
            activeProject = activeProject,
            vessels = vessels,
            surveys = surveys,
            onProjectChange = { next ->
              hasUserCustomProjectChange = true
              activeProject = next
            },
            onSaveProject = onSaveProject,
            onUpdateVessel = onUpdateVessel,
            onEditVesselData = onEditVesselData,
            onShowMessage = onShowMessage
          )
        }
      }
    }
  }

  if (showSavedProjectsDialog) {
    SavedTrimmingProjectsDialog(
      activeProject = activeProject,
      savedProjects = savedProjects,
      onSelectProject = { selected ->
        hasUserCustomProjectChange = true
        activeProject = syncProjectIfVesselMatches(selected, vessels)
        showSavedProjectsDialog = false
      },
      onNewMpFortune = {
        hasUserCustomProjectChange = true
        activeProject = TrimmingProject.createMpFortuneTrimmingProject()
        showSavedProjectsDialog = false
      },
      onDeleteProject = onDeleteProject,
      onDismiss = { showSavedProjectsDialog = false }
    )
  }

  if (showSaveDialog) {
    SaveTrimmingProjectDialog(
      pendingSaveName = pendingSaveName,
      onNameChange = { pendingSaveName = it },
      hasExistingId = activeProject.id.isNotBlank(),
      saveAsNew = saveAsNew,
      onSaveAsNewChange = { saveAsNew = it },
      onConfirm = {
        val resolvedName = pendingSaveName.trim().ifBlank { activeProject.displayTitle }
        val toSave = activeProject.copy(
          id = if (saveAsNew) "" else activeProject.id,
          projectName = resolvedName
        )
        showSaveDialog = false
        onSaveProject(toSave) { newId ->
          activeProject = toSave.copy(id = newId)
        }
      },
      onDismiss = { showSaveDialog = false }
    )
  }
}

/**
 * Embedded version used inside the Units / Tools screen (renders 5-tab selector inline inside LazyColumn).
 */
@Composable
fun HoldTrimmingCalculatorSection(
  initialProject: TrimmingProject? = null,
  vessels: List<Vessel> = emptyList(),
  surveys: List<DraftSurvey> = emptyList(),
  savedProjects: List<TrimmingProject> = emptyList(),
  onSaveProject: (TrimmingProject, onSaved: (String) -> Unit) -> Unit = { _, _ -> },
  onDeleteProject: (String) -> Unit = {},
  onUpdateVessel: (Vessel) -> Unit = {},
  onEditVesselData: ((Vessel) -> Unit)? = null,
  onShowMessage: (String) -> Unit = {},
) {
  val lang = LocalAppLanguage.current
  var activeTab by rememberSaveable { mutableStateOf(TrimmingWorkspaceTab.TRIM_CALC) }
  var hasUserCustomProjectChange by remember { mutableStateOf(initialProject != null || savedProjects.isNotEmpty()) }
  var activeProject by remember {
    mutableStateOf(resolveInitialTrimmingProject(initialProject, savedProjects, vessels))
  }
  LaunchedEffect(initialProject) {
    if (initialProject != null) {
      hasUserCustomProjectChange = true
      activeProject = syncProjectIfVesselMatches(initialProject, vessels)
    }
  }
  LaunchedEffect(vessels) {
    val current = activeProject
    val matched = findLinkedVessel(current, vessels)
    if (matched != null) {
      activeProject = TrimmingCalculator.syncProjectWithVessel(current, matched, rebuildTrimTable = false)
    } else if (!hasUserCustomProjectChange && current.vesselId.isBlank() && vessels.isNotEmpty()) {
      activeProject = buildDefaultFromFirstVessel(vessels.first())
    }
  }

  var showSavedProjectsDialog by remember { mutableStateOf(false) }
  var showSaveDialog by remember { mutableStateOf(false) }
  var saveAsNew by remember { mutableStateOf(false) }
  var pendingSaveName by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Quick Saved/Save Header + Inline 5-Tab Bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      OutlinedButton(
        onClick = { showSavedProjectsDialog = true },
        modifier = Modifier.weight(1f).height(42.dp).testTag("trimming_open_saved_btn"),
        shape = RoundedCornerShape(20.dp)
      ) {
        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("${tr("Dự án", "Saved")} (${savedProjects.size})", maxLines = 1)
      }
      Button(
        onClick = {
          pendingSaveName = activeProject.displayTitle
          saveAsNew = false
          showSaveDialog = true
        },
        modifier = Modifier.weight(1f).height(42.dp).testTag("trimming_save_project_btn"),
        shape = RoundedCornerShape(20.dp)
      ) {
        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("Lưu dự án", "Save Project"), maxLines = 1)
      }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(TrimmingWorkspaceTab.entries) { tab ->
        FilterChip(
          selected = activeTab == tab,
          onClick = { activeTab = tab },
          leadingIcon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text(if (lang == com.example.data.local.AppLanguage.ENGLISH) tab.titleEn else tab.titleVi) },
          modifier = Modifier.height(40.dp).testTag(tab.tag)
        )
      }
    }

    TrimmingBodyOrchestrator(
      activeTab = activeTab,
      activeProject = activeProject,
      vessels = vessels,
      surveys = surveys,
      onProjectChange = { next ->
        hasUserCustomProjectChange = true
        activeProject = next
      },
      onSaveProject = onSaveProject,
      onUpdateVessel = onUpdateVessel,
      onEditVesselData = onEditVesselData,
      onShowMessage = onShowMessage
    )
  }

  if (showSavedProjectsDialog) {
    SavedTrimmingProjectsDialog(
      activeProject = activeProject,
      savedProjects = savedProjects,
      onSelectProject = { selected ->
        hasUserCustomProjectChange = true
        activeProject = syncProjectIfVesselMatches(selected, vessels)
        showSavedProjectsDialog = false
      },
      onNewMpFortune = {
        hasUserCustomProjectChange = true
        activeProject = TrimmingProject.createMpFortuneTrimmingProject()
        showSavedProjectsDialog = false
      },
      onDeleteProject = onDeleteProject,
      onDismiss = { showSavedProjectsDialog = false }
    )
  }

  if (showSaveDialog) {
    SaveTrimmingProjectDialog(
      pendingSaveName = pendingSaveName,
      onNameChange = { pendingSaveName = it },
      hasExistingId = activeProject.id.isNotBlank(),
      saveAsNew = saveAsNew,
      onSaveAsNewChange = { saveAsNew = it },
      onConfirm = {
        val resolvedName = pendingSaveName.trim().ifBlank { activeProject.displayTitle }
        val toSave = activeProject.copy(
          id = if (saveAsNew) "" else activeProject.id,
          projectName = resolvedName
        )
        showSaveDialog = false
        onSaveProject(toSave) { newId ->
          activeProject = toSave.copy(id = newId)
        }
      },
      onDismiss = { showSaveDialog = false }
    )
  }
}

@Composable
private fun TrimmingBodyOrchestrator(
  activeTab: TrimmingWorkspaceTab,
  activeProject: TrimmingProject,
  vessels: List<Vessel>,
  surveys: List<DraftSurvey>,
  onProjectChange: (TrimmingProject) -> Unit,
  onSaveProject: (TrimmingProject, onSaved: (String) -> Unit) -> Unit,
  onUpdateVessel: (Vessel) -> Unit,
  onEditVesselData: ((Vessel) -> Unit)?,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val lang = LocalAppLanguage.current
  val linkedVessel = remember(activeProject.vesselId, vessels) {
    findLinkedVessel(activeProject, vessels)
  }
  val syncShipDataEditsToVessel: (TrimmingProject) -> Unit = { updatedProj ->
    onProjectChange(updatedProj)
    if (linkedVessel != null) {
      onUpdateVessel(TrimmingCalculator.applyProjectDataToVessel(updatedProj, linkedVessel))
    }
  }

  var fixedMiddleHoldMtText by remember(activeProject.id) { mutableStateOf("") }
  val fixedMidVal = fixedMiddleHoldMtText.toDoubleOrNull()?.takeIf { it >= 0.0 }

  val currentSolution = remember(activeProject, fixedMidVal) {
    TrimmingCalculator.solveForMethod(activeProject, activeProject.methodEnum, fixedMidVal)
  }
  val comparison = remember(activeProject, fixedMidVal) {
    TrimmingCalculator.compareMethods(activeProject, fixedMidVal)
  }

  var showVesselPickerDialog by remember { mutableStateOf(false) }
  var showQuickInputsDialog by remember { mutableStateOf(false) }
  var showPasteProjectDialog by remember { mutableStateOf(false) }
  var pasteBuffer by remember { mutableStateOf("") }

  // Excel SAF Launchers for Trim Table
  val saveTrimTableXlsxLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          TrimmingExcelCodec.exportTrimTableToXlsx(
            rows = activeProject.trimTableRows,
            holdNos = activeProject.holds.map { it.holdNo },
            vesselName = activeProject.vesselName.ifBlank { activeProject.displayTitle },
            outputStream = out
          )
        } ?: error("Cannot write file")
      }.onSuccess {
        onShowMessage(str(lang, "Đã lưu Bảng Trim (.xlsx)", "Saved Trimming Table (.xlsx)"))
      }.onFailure { err ->
        onShowMessage(err.localizedMessage ?: "Export error")
      }
    }
  }

  val importTrimTableLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      val name = resolveDisplayName(context, uri)
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          TrimmingExcelCodec.importTrimTableFromStream(
            stream,
            activeProject.holds.map { it.holdNo },
            name
          ).getOrThrow()
        } ?: error("Cannot read file")
      }.onSuccess { (rows, discoveredHolds) ->
        val existingByNo = activeProject.holds.associateBy { it.holdNo }
        val mergedHolds = (activeProject.holds.map { it.holdNo } + discoveredHolds).distinct().sorted().map { hNo ->
          existingByNo[hNo] ?: HoldTrimSpec(holdNo = hNo, name = "CH $hNo")
        }
        onProjectChange(activeProject.copy(holds = mergedHolds, trimTableRows = rows))
        onShowMessage(str(lang, "Đã nhập ${rows.size} mốc mớn Bảng Trim", "Imported ${rows.size} Trimming Table rows"))
      }.onFailure { err ->
        onShowMessage(err.localizedMessage ?: "Import error")
      }
    }
  }

  // Excel SAF Launchers for Hydrostatic Table
  val saveHydroXlsxLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          TrimmingExcelCodec.exportTrimHydroToXlsx(
            rows = activeProject.hydroRows,
            vesselName = activeProject.vesselName.ifBlank { activeProject.displayTitle },
            outputStream = out
          )
        } ?: error("Cannot write file")
      }.onSuccess {
        onShowMessage(str(lang, "Đã lưu Bảng Thủy tĩnh (.xlsx)", "Saved Hydrostatics (.xlsx)"))
      }.onFailure { err ->
        onShowMessage(err.localizedMessage ?: "Export error")
      }
    }
  }

  val importHydroLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      val name = resolveDisplayName(context, uri)
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          TrimmingExcelCodec.importTrimHydroFromStream(stream, name).getOrThrow()
        } ?: error("Cannot read file")
      }.onSuccess { rows ->
        val updated = activeProject.copy(hydroRows = rows)
        syncShipDataEditsToVessel(updated)
        onShowMessage(
          if (linkedVessel != null) {
            str(lang, "Đã nhập ${rows.size} mốc Thủy tĩnh & đồng bộ vào Ship Data", "Imported ${rows.size} Hydrostatic rows & synced to Ship Data")
          } else {
            str(lang, "Đã nhập ${rows.size} mốc Thủy tĩnh", "Imported ${rows.size} Hydrostatic rows")
          }
        )
      }.onFailure { err ->
        onShowMessage(err.localizedMessage ?: "Import error")
      }
    }
  }

  // Full Project JSON / CSV Importer
  val importProjectFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
      }.onSuccess { content ->
        TrimmingProjectCodec.parseExternalProject(content, activeProject).onSuccess { res ->
          onProjectChange(res.project)
          onShowMessage(str(lang, "Đã nạp dự án (${res.formatDetected})", "Imported project (${res.formatDetected})"))
        }.onFailure { err ->
          onShowMessage(err.localizedMessage ?: "Import error")
        }
      }
    }
  }

  when (activeTab) {
    TrimmingWorkspaceTab.TRIM_CALC -> {
      TrimCalcTabContent(
        project = activeProject,
        solution = currentSolution,
        surveys = surveys,
        vessels = vessels,
        fixedMiddleHoldMtText = fixedMiddleHoldMtText,
        onFixedMiddleHoldMtTextChange = { fixedMiddleHoldMtText = it },
        onUpdateProject = onProjectChange,
        onApplyAndSaveSolution = { sol ->
          val weightMap = sol.allocations.associate { it.holdNo to it.weightMt }
          val nextHolds = activeProject.holds.map { h ->
            val w = weightMap[h.holdNo]
            if (w != null) h.copy(plannedCargoMt = Math.round(w * 10.0) / 10.0) else h.copy(plannedCargoMt = 0.0)
          }
          val updated = activeProject.copy(holds = nextHolds)
          onProjectChange(updated)
          if (updated.id.isNotBlank()) {
            onSaveProject(updated) { _ -> }
          } else {
            onShowMessage(str(lang, "Đã áp dụng phương án chia hàng vào các hầm!", "Applied cargo distribution to holds!"))
          }
        },
        onShareReport = {
          val weightMap = currentSolution.allocations.associate { it.holdNo to it.weightMt }
          val evalProject = activeProject.copy(
            holds = activeProject.holds.map { h ->
              h.copy(plannedCargoMt = weightMap[h.holdNo] ?: 0.0)
            }
          )
          val sum = TrimmingCalculator.calculate(evalProject)
          val text = TrimmingProjectCodec.buildShareTextReport(sum, lang)
          val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Trimming Plan - ${activeProject.displayTitle}")
            putExtra(Intent.EXTRA_TEXT, text)
          }
          context.startActivity(Intent.createChooser(intent, str(lang, "Chia sẻ bảng tính Trimming", "Share Trimming Calculation")))
        },
        onShowMessage = onShowMessage
      )
    }

    TrimmingWorkspaceTab.TRIM_TABLE -> {
      TrimTableTabContent(
        project = activeProject,
        onUpdateProject = onProjectChange,
        onOpenVesselPicker = { showVesselPickerDialog = true },
        onSaveXlsx = {
          val safeVessel = activeProject.vesselName.ifBlank { "Vessel" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
          saveTrimTableXlsxLauncher.launch("${safeVessel}_TrimTable.xlsx")
        },
        onShareXlsx = {
          val safeVessel = activeProject.vesselName.ifBlank { "Vessel" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
          shareXlsxFile(context, "${safeVessel}_TrimTable.xlsx") { out ->
            TrimmingExcelCodec.exportTrimTableToXlsx(
              rows = activeProject.trimTableRows,
              holdNos = activeProject.holds.map { it.holdNo },
              vesselName = activeProject.vesselName.ifBlank { activeProject.displayTitle },
              outputStream = out
            )
          }.onFailure { err -> onShowMessage(err.localizedMessage ?: "Share error") }
        },
        onImportExcel = {
          importTrimTableLauncher.launch(
            arrayOf(
              "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
              "text/csv",
              "text/comma-separated-values",
              "text/plain",
              "*/*"
            )
          )
        },
        onShowMessage = onShowMessage
      )
    }

    TrimmingWorkspaceTab.HYDROSTATIC -> {
      TrimHydrostaticTabContent(
        project = activeProject,
        linkedVessel = linkedVessel,
        onSyncFromShipData = if (linkedVessel != null) {
          {
            val synced = TrimmingCalculator.syncProjectWithVessel(activeProject, linkedVessel, rebuildTrimTable = true)
            onProjectChange(synced)
            onShowMessage(str(lang, "Đã nạp lại Thủy tĩnh & LCG từ ${linkedVessel.name}", "Reloaded Hydrostatics & Hold LCG from ${linkedVessel.name}"))
          }
        } else null,
        onEditShipData = onEditVesselData,
        onUpdateProject = syncShipDataEditsToVessel,
        onOpenVesselPicker = { showVesselPickerDialog = true },
        onSaveXlsx = {
          val safeVessel = activeProject.vesselName.ifBlank { "Vessel" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
          saveHydroXlsxLauncher.launch("${safeVessel}_Hydrostatics.xlsx")
        },
        onShareXlsx = {
          val safeVessel = activeProject.vesselName.ifBlank { "Vessel" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
          shareXlsxFile(context, "${safeVessel}_Hydrostatics.xlsx") { out ->
            TrimmingExcelCodec.exportTrimHydroToXlsx(
              rows = activeProject.hydroRows,
              vesselName = activeProject.vesselName.ifBlank { activeProject.displayTitle },
              outputStream = out
            )
          }.onFailure { err -> onShowMessage(err.localizedMessage ?: "Share error") }
        },
        onImportExcel = {
          importHydroLauncher.launch(
            arrayOf(
              "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
              "text/csv",
              "text/comma-separated-values",
              "text/plain",
              "*/*"
            )
          )
        },
        onShowMessage = onShowMessage
      )
    }

    TrimmingWorkspaceTab.HOLD_LCG -> {
      TrimHoldLcgTabContent(
        project = activeProject,
        linkedVessel = linkedVessel,
        onSyncFromShipData = if (linkedVessel != null) {
          {
            val synced = TrimmingCalculator.syncProjectWithVessel(activeProject, linkedVessel, rebuildTrimTable = true)
            onProjectChange(synced)
            onShowMessage(str(lang, "Đã nạp lại LCG hầm từ ${linkedVessel.name}", "Reloaded Hold LCGs from ${linkedVessel.name}"))
          }
        } else null,
        onEditShipData = onEditVesselData,
        onUpdateProject = syncShipDataEditsToVessel,
        onOpenVesselPicker = { showVesselPickerDialog = true },
        onShowMessage = onShowMessage
      )
    }

    TrimmingWorkspaceTab.COMPARE -> {
      TrimCompareTabContent(
        project = activeProject,
        comparison = comparison,
        onOpenVesselPicker = { showVesselPickerDialog = true },
        onOpenQuickInputs = { showQuickInputsDialog = true },
        onSelectHoldCount = { mode ->
          val avail = activeProject.holds.map { it.holdNo }.sorted()
          val nextSel = when (mode) {
            com.example.model.TrimmingHoldCountMode.ONE_HOLD -> listOf(activeProject.selectedHoldNos.firstOrNull() ?: avail.firstOrNull() ?: 1)
            com.example.model.TrimmingHoldCountMode.TWO_HOLDS -> if (avail.size >= 2) listOf(avail.first(), avail.last()) else avail
            com.example.model.TrimmingHoldCountMode.THREE_HOLDS -> if (avail.size >= 3) listOf(avail.first(), avail[avail.size / 2], avail.last()) else avail
          }
          onProjectChange(activeProject.copy(holdCountMode = mode.code, selectedHoldNos = nextSel))
        }
      )
    }
  }

  // Vessel & Project Import Picker Dialog
  if (showVesselPickerDialog) {
    AlertDialog(
      onDismissRequest = { showVesselPickerDialog = false },
      title = { Text(tr("Chọn Tàu / Nạp Dự án", "Select Vessel / Import Project")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            onClick = {
              val preset = TrimmingProject.createMpFortuneTrimmingProject()
              onProjectChange(preset.copy(id = activeProject.id))
              showVesselPickerDialog = false
              onShowMessage(str(lang, "Đã nạp mẫu MP Fortune (5 hầm)", "Loaded MP Fortune preset"))
            },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text("MP Fortune (Preset 5 Holds)", fontWeight = FontWeight.Bold)
              Text("LBP 160.50 m • 5 holds • +Fwd / -Aft", style = MaterialTheme.typography.labelSmall)
            }
          }

          vessels.forEach { v ->
            Surface(
              onClick = {
                val built = TrimmingCalculator.buildProjectFromVessel(
                  vessel = v,
                  meanDraft = activeProject.effectiveQuarterMean.takeIf { it > 0.5 } ?: 7.5,
                  includeAllHolds = true,
                  targetSignMode = activeProject.lcfSignModeEnum
                ).copy(
                  id = activeProject.id,
                  dfPort = activeProject.dfPort, dfStbd = activeProject.dfStbd,
                  dmPort = activeProject.dmPort, dmStbd = activeProject.dmStbd,
                  daPort = activeProject.daPort, daStbd = activeProject.daStbd,
                  remainingCargoMt = activeProject.remainingCargoMt,
                  targetTrimMeters = activeProject.targetTrimMeters,
                  waterDensity = activeProject.waterDensity
                )
                onProjectChange(built)
                showVesselPickerDialog = false
                onShowMessage(str(lang, "Đã nạp thủy tĩnh & hầm từ ${v.name}", "Loaded ${v.name}"))
              },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(v.name, fontWeight = FontWeight.Bold)
                Text("LBP ${"%.1f".format(v.lbp)} m • ${v.hydrostaticRows.size} hydro rows • ${v.cargoHolds.size} holds", style = MaterialTheme.typography.labelSmall)
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = {
                showVesselPickerDialog = false
                importProjectFileLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
              },
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(tr("File JSON/CSV", "Import File"))
            }
            OutlinedButton(
              onClick = {
                showVesselPickerDialog = false
                pasteBuffer = ""
                showPasteProjectDialog = true
              },
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(tr("Dán dự án", "Paste"))
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showVesselPickerDialog = false }) { Text(tr("Đóng", "Close")) } }
    )
  }

  // Quick Inputs Dialog (from Compare tab [Inputs] button)
  if (showQuickInputsDialog) {
    var cargoStr by remember { mutableStateOf(fmtTrimNum(activeProject.remainingCargoMt, 1)) }
    var trimStr by remember { mutableStateOf(fmtTrimNum(activeProject.targetTrimMeters, 2)) }
    var rhoStr by remember { mutableStateOf(fmtTrimNum(activeProject.waterDensity, 3)) }
    AlertDialog(
      onDismissRequest = { showQuickInputsDialog = false },
      title = { Text(tr("Sửa nhanh Cargo / Trim / Density", "Quick Edit Inputs")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          NumericInputField(value = cargoStr, onValueChange = { cargoStr = it }, label = "Remaining Cargo (MT)", suffix = "MT", modifier = Modifier.fillMaxWidth())
          NumericInputField(value = trimStr, onValueChange = { trimStr = it }, label = "Required Trim (m)", suffix = "m", modifier = Modifier.fillMaxWidth())
          NumericInputField(value = rhoStr, onValueChange = { rhoStr = it }, label = "Density ρ", suffix = "t/m³", modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          onProjectChange(
            activeProject.copy(
              remainingCargoMt = cargoStr.toDoubleOrNull()?.takeIf { it >= 0.0 } ?: activeProject.remainingCargoMt,
              targetTrimMeters = trimStr.toDoubleOrNull() ?: activeProject.targetTrimMeters,
              waterDensity = rhoStr.toDoubleOrNull()?.takeIf { it in 0.90..1.10 } ?: activeProject.waterDensity
            )
          )
          showQuickInputsDialog = false
        }) { Text(tr("Áp dụng", "Apply")) }
      },
      dismissButton = { TextButton(onClick = { showQuickInputsDialog = false }) { Text(tr("Hủy", "Cancel")) } }
    )
  }

  // Paste External Project Dialog
  if (showPasteProjectDialog) {
    AlertDialog(
      onDismissRequest = { showPasteProjectDialog = false },
      title = { Text(tr("Đưa dự án Trimming vào đây", "Import / Paste Trimming Project")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              val snippet = TrimmingProjectCodec.sampleImportSnippet()
              pasteBuffer = snippet
              clipboard.setText(AnnotatedString(snippet))
              onShowMessage(str(lang, "Đã điền & sao chép mẫu CSV!", "Loaded sample CSV!"))
            }
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("Chèn mẫu chuẩn", "Fill Sample"))
          }
          OutlinedTextField(
            value = pasteBuffer,
            onValueChange = { pasteBuffer = it },
            minLines = 6,
            maxLines = 10,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("trimming_paste_input")
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            TrimmingProjectCodec.parseExternalProject(pasteBuffer, activeProject).onSuccess { res ->
              onProjectChange(res.project)
              showPasteProjectDialog = false
              onShowMessage(str(lang, "Đã nạp dự án (${res.formatDetected})", "Imported (${res.formatDetected})"))
            }.onFailure { err ->
              onShowMessage(err.localizedMessage ?: "Invalid format")
            }
          },
          enabled = pasteBuffer.trim().isNotEmpty()
        ) { Text(tr("Nạp", "Import")) }
      },
      dismissButton = { TextButton(onClick = { showPasteProjectDialog = false }) { Text(tr("Hủy", "Cancel")) } }
    )
  }
}

@Composable
private fun SavedTrimmingProjectsDialog(
  activeProject: TrimmingProject,
  savedProjects: List<TrimmingProject>,
  onSelectProject: (TrimmingProject) -> Unit,
  onNewMpFortune: () -> Unit,
  onDeleteProject: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(tr("Dự án Trimming của bạn", "Saved Trimming Projects")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onNewMpFortune) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(tr("Tạo mẫu MP Fortune mới", "New MP Fortune Project"))
        }
        if (savedProjects.isEmpty()) {
          Text(tr("Chưa có dự án nào được lưu.", "No saved projects yet."), style = MaterialTheme.typography.bodySmall)
        } else {
          savedProjects.forEach { proj ->
            Surface(
              onClick = { onSelectProject(proj) },
              shape = RoundedCornerShape(10.dp),
              color = if (proj.id == activeProject.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(proj.displayTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                  Text(
                    "${proj.vesselName.ifBlank { "-" }} • ${proj.holds.size} ${tr("hầm", "holds")} • ${"%,.0f".format(proj.remainingCargoMt)} MT",
                    style = MaterialTheme.typography.labelSmall
                  )
                }
                IconButton(onClick = { onDeleteProject(proj.id) }, modifier = Modifier.size(36.dp)) {
                  Icon(Icons.Filled.Delete, contentDescription = tr("Xóa", "Delete"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Đóng", "Close")) } }
  )
}

@Composable
private fun SaveTrimmingProjectDialog(
  pendingSaveName: String,
  onNameChange: (String) -> Unit,
  hasExistingId: Boolean,
  saveAsNew: Boolean,
  onSaveAsNewChange: (Boolean) -> Unit,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(tr("Lưu dự án Trimming", "Save Trimming Project")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = pendingSaveName,
          onValueChange = onNameChange,
          label = { Text(tr("Tên dự án Trimming", "Project Name")) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("trimming_save_name_input")
        )
        if (hasExistingId) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !saveAsNew, onClick = { onSaveAsNewChange(false) }, label = { Text(tr("Ghi đè", "Overwrite")) })
            FilterChip(selected = saveAsNew, onClick = { onSaveAsNewChange(true) }, label = { Text(tr("Lưu mới", "Save as New")) })
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = onConfirm, enabled = pendingSaveName.trim().isNotEmpty(), modifier = Modifier.testTag("trimming_confirm_save_btn")) {
        Text(tr("Lưu", "Save"))
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) } }
  )
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? = runCatching {
  context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
    if (cursor.moveToFirst()) cursor.getString(0) else null
  }
}.getOrNull()

private fun shareXlsxFile(
  context: android.content.Context,
  fileName: String,
  writeAction: (java.io.OutputStream) -> Unit
): Result<Unit> = runCatching {
  val dir = File(context.cacheDir, "exports").apply { mkdirs() }
  val outFile = File(dir, fileName)
  FileOutputStream(outFile).use { writeAction(it) }
  val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    putExtra(Intent.EXTRA_STREAM, uri)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  context.startActivity(Intent.createChooser(intent, fileName))
}

private fun findLinkedVessel(project: TrimmingProject, vessels: List<Vessel>): Vessel? {
  if (vessels.isEmpty()) return null
  if (project.vesselId.isNotBlank()) {
    vessels.firstOrNull { it.id == project.vesselId }?.let { return it }
  }
  return null
}

private fun buildDefaultFromFirstVessel(vessel: Vessel): TrimmingProject {
  val rows = vessel.sortedRows()
  val midDraft = if (rows.isNotEmpty()) (rows.first().draft + rows.last().draft) / 2.0 else 7.5
  return TrimmingCalculator.buildProjectFromVessel(
    vessel = vessel,
    meanDraft = midDraft,
    includeAllHolds = true,
    targetSignMode = LongitudinalSignMode.MIDSHIP_PLUS_FWD
  )
}

private fun syncProjectIfVesselMatches(project: TrimmingProject, vessels: List<Vessel>): TrimmingProject {
  val matched = findLinkedVessel(project, vessels) ?: return project
  return TrimmingCalculator.syncProjectWithVessel(project, matched, rebuildTrimTable = false)
}

private fun resolveInitialTrimmingProject(
  initialProject: TrimmingProject?,
  savedProjects: List<TrimmingProject>,
  vessels: List<Vessel>,
): TrimmingProject {
  if (initialProject != null) return syncProjectIfVesselMatches(initialProject, vessels)
  val saved = savedProjects.firstOrNull()
  if (saved != null) return syncProjectIfVesselMatches(saved, vessels)
  val firstVessel = vessels.firstOrNull()
  if (firstVessel != null) return buildDefaultFromFirstVessel(firstVessel)
  return TrimmingProject.createMpFortuneTrimmingProject()
}
