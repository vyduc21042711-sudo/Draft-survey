package com.example.ui.surveys

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DraftSurvey
import com.example.model.SurveyFolder
import com.example.model.SurveyStatus
import com.example.model.SurveyType
import com.example.model.Vessel
import com.example.ui.UiState
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import com.example.ui.theme.vesselFileAccent

private const val FOLDER_FILTER_ALL = "__ALL__"
private const val FOLDER_FILTER_UNFILED = "__UNFILED__"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SurveyListScreen(
  surveysState: UiState<List<DraftSurvey>>,
  vesselsState: UiState<List<Vessel>>,
  folders: List<SurveyFolder>,
  onOpenSurveyWorkspace: (DraftSurvey, Vessel) -> Unit,
  onOpenSurveyReport: (String) -> Unit,
  onCreateNewSurveyWithVessel: (Vessel, String) -> Unit,
  onCreateFirstVessel: () -> Unit,
  onCreateSampleVessel: () -> Unit,
  onDeleteSurvey: (String) -> Unit,
  onSaveFolder: (SurveyFolder) -> Unit,
  onDeleteFolder: (String) -> Unit,
  onUpdateSurveyMeta: (DraftSurvey) -> Unit,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  val vessels = (vesselsState as? UiState.Success)?.data ?: emptyList()

  var selectedVesselIdFilter by remember { mutableStateOf<String?>(null) }
  var selectedFolderFilter by remember { mutableStateOf(FOLDER_FILTER_ALL) }

  var showVesselPicker by remember { mutableStateOf(false) }
  var surveyToDelete by remember { mutableStateOf<DraftSurvey?>(null) }

  // Folder CRUD dialog state
  var editingFolder by remember { mutableStateOf<SurveyFolder?>(null) }
  var showCreateFolderDialog by remember { mutableStateOf(false) }
  var folderToDelete by remember { mutableStateOf<SurveyFolder?>(null) }

  // Move/rename survey dialog state
  var surveyToMoveOrRename by remember { mutableStateOf<DraftSurvey?>(null) }

  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

  // Reset invalid filters if items were deleted
  if (selectedVesselIdFilter != null && vessels.none { it.id == selectedVesselIdFilter }) {
    selectedVesselIdFilter = null
  }
  val validAutoFolderIds = remember(vessels) { vessels.map { SurveyFolder.vesselFolderId(it.id) }.toSet() }
  if (selectedFolderFilter != FOLDER_FILTER_ALL &&
    selectedFolderFilter != FOLDER_FILTER_UNFILED &&
    folders.none { it.id == selectedFolderFilter } &&
    selectedFolderFilter !in validAutoFolderIds
  ) {
    selectedFolderFilter = FOLDER_FILTER_ALL
  }

  fun activeCreateFolderId(): String =
    if (selectedFolderFilter != FOLDER_FILTER_ALL && selectedFolderFilter != FOLDER_FILTER_UNFILED) {
      selectedFolderFilter
    } else if (selectedVesselIdFilter != null) {
      SurveyFolder.vesselFolderId(selectedVesselIdFilter!!)
    } else {
      ""
    }

  fun launchCreateSurvey() {
    val folderLinkedVessel = folders.firstOrNull { it.id == selectedFolderFilter }?.linkedVesselId
      ?: vessels.firstOrNull { SurveyFolder.vesselFolderId(it.id) == selectedFolderFilter }?.id
    val preselectedVessel = (selectedVesselIdFilter ?: folderLinkedVessel)?.let { id ->
      vessels.firstOrNull { it.id == id }
    }
    when {
      vessels.isEmpty() -> onCreateFirstVessel()
      preselectedVessel != null -> onCreateNewSurveyWithVessel(preselectedVessel, activeCreateFolderId())
      vessels.size == 1 -> onCreateNewSurveyWithVessel(vessels.first(), activeCreateFolderId())
      else -> showVesselPicker = true
    }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    when (surveysState) {
      is UiState.Loading -> {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(
            text = surveysState.message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyLarge
          )
        }
      }
      is UiState.Success -> {
        val allSurveys = surveysState.data
        val vesselById = remember(vessels) { vessels.associateBy { it.id } }
        val customFolders = remember(folders) { folders.filter { !it.isAutoVesselFolder } }
        val folderNameById = remember(folders, vessels) {
          buildMap {
            vessels.forEach { v -> put(SurveyFolder.vesselFolderId(v.id), v.name) }
            folders.forEach { f -> put(f.id, f.name) }
          }
        }

        val vesselFilteredSurveys = remember(allSurveys, selectedVesselIdFilter) {
          if (selectedVesselIdFilter == null) allSurveys
          else allSurveys.filter { it.vesselId == selectedVesselIdFilter }
        }

        val displayedSurveys = remember(vesselFilteredSurveys, selectedFolderFilter) {
          when (selectedFolderFilter) {
            FOLDER_FILTER_ALL -> vesselFilteredSurveys
            FOLDER_FILTER_UNFILED -> vesselFilteredSurveys.filter { it.folderId.isBlank() }
            else -> vesselFilteredSurveys.filter { it.folderId == selectedFolderFilter }
          }
        }

        val selectedCustomFolderObj = customFolders.firstOrNull { it.id == selectedFolderFilter }
        val selectedAutoVessel = vessels.firstOrNull { SurveyFolder.vesselFolderId(it.id) == selectedFolderFilter }

        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          if (vessels.isNotEmpty()) {
            item {
              FilledTonalButton(
                onClick = { launchCreateSurvey() },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("new_standard_survey_btn"),
                shape = RoundedCornerShape(12.dp)
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Tạo hồ sơ giám định mới", "New Draft Survey"))
              }
            }
          }

          // Auto-organized Vessel Folders & Optional Custom Subfolders
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = tr("Thư mục tàu (Tự động phân loại)", "Vessel Folders (Auto-Organized)"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                  TextButton(
                    onClick = { showCreateFolderDialog = true },
                    modifier = Modifier.testTag("add_survey_folder_btn")
                  ) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("+ Thư mục riêng", "+ Custom Folder"))
                  }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  item {
                    FilterChip(
                      selected = selectedFolderFilter == FOLDER_FILTER_ALL && selectedVesselIdFilter == null,
                      onClick = {
                        selectedVesselIdFilter = null
                        selectedFolderFilter = FOLDER_FILTER_ALL
                      },
                      label = { Text("${str(lang, "Tất cả", "All")} (${allSurveys.size})") },
                      modifier = Modifier.testTag("filter_folder_all")
                    )
                  }
                  items(vessels, key = { it.id }) { vessel ->
                    val autoFolderId = SurveyFolder.vesselFolderId(vessel.id)
                    val count = allSurveys.count {
                      it.folderId == autoFolderId || (it.folderId.isBlank() && it.vesselId == vessel.id)
                    }
                    val accent = vesselFileAccent(vessel.id, vessel.name, isDark)
                    val isSelected = selectedFolderFilter == autoFolderId
                    FilterChip(
                      selected = isSelected,
                      onClick = {
                        selectedVesselIdFilter = null
                        selectedFolderFilter = if (isSelected) FOLDER_FILTER_ALL else autoFolderId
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
                      modifier = Modifier.testTag("filter_vessel_${vessel.id}")
                    )
                  }
                }

                val unfiledCount = vesselFilteredSurveys.count { it.folderId.isBlank() }
                if (customFolders.isNotEmpty() || unfiledCount > 0) {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (unfiledCount > 0) {
                      item {
                        FilterChip(
                          selected = selectedFolderFilter == FOLDER_FILTER_UNFILED,
                          onClick = {
                            selectedVesselIdFilter = null
                            selectedFolderFilter = if (selectedFolderFilter == FOLDER_FILTER_UNFILED) FOLDER_FILTER_ALL else FOLDER_FILTER_UNFILED
                          },
                          label = { Text("${str(lang, "Chưa phân mục", "Unfiled")} ($unfiledCount)") },
                          modifier = Modifier.testTag("filter_folder_unfiled")
                        )
                      }
                    }
                    items(customFolders, key = { it.id }) { folder ->
                      val count = vesselFilteredSurveys.count { it.folderId == folder.id }
                      FilterChip(
                        selected = selectedFolderFilter == folder.id,
                        onClick = {
                          selectedVesselIdFilter = null
                          selectedFolderFilter = if (selectedFolderFilter == folder.id) FOLDER_FILTER_ALL else folder.id
                        },
                        leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("${folder.name} ($count)") },
                        modifier = Modifier.testTag("filter_folder_${folder.id}")
                      )
                    }
                  }
                }

                if (selectedAutoVessel != null) {
                  val accent = vesselFileAccent(selectedAutoVessel.id, selectedAutoVessel.name, isDark)
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.container.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, accent.border.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Icon(Icons.Filled.DirectionsBoat, contentDescription = null, tint = accent.text, modifier = Modifier.size(17.dp))
                      Text(
                        text = tr(
                          "File mới của tàu ${selectedAutoVessel.name} được tự động lưu vào thư mục này.",
                          "New files for ${selectedAutoVessel.name} are automatically filed here."
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent.text,
                        fontWeight = FontWeight.SemiBold
                      )
                    }
                  }
                } else if (selectedCustomFolderObj != null) {
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(
                          text = selectedCustomFolderObj.name,
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                      }
                      Row {
                        TextButton(
                          onClick = { editingFolder = selectedCustomFolderObj },
                          modifier = Modifier.testTag("rename_selected_folder_btn")
                        ) {
                          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(4.dp))
                          Text(tr("Đổi tên", "Rename"))
                        }
                        TextButton(
                          onClick = { folderToDelete = selectedCustomFolderObj },
                          modifier = Modifier.testTag("delete_selected_folder_btn")
                        ) {
                          Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(4.dp))
                          Text(tr("Xóa", "Delete"), color = MaterialTheme.colorScheme.error)
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          if (allSurveys.isEmpty()) {
            item {
              EmptySurveyGuideCard(
                hasVessels = vessels.isNotEmpty(),
                onStartSurvey = { launchCreateSurvey() },
                onCreateSampleVessel = onCreateSampleVessel
              )
            }
          } else if (displayedSurveys.isEmpty()) {
            item {
              Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(20.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Text(
                    text = tr("Không có hồ sơ nào trong bộ lọc này", "No surveys match this filter"),
                    style = MaterialTheme.typography.titleMedium
                  )
                  Text(
                    text = tr(
                      "Bạn có thể tạo mới trực tiếp vào bộ lọc này hoặc xóa bộ lọc để xem toàn bộ hồ sơ.",
                      "Create a new survey inside this filter or reset filters to view all records."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                      selectedVesselIdFilter = null
                      selectedFolderFilter = FOLDER_FILTER_ALL
                    }) {
                      Text(tr("Xem tất cả", "Show All"))
                    }
                    if (vessels.isNotEmpty()) {
                      Button(onClick = { launchCreateSurvey() }) {
                        Text(tr("Tạo hồ sơ mới", "New Survey"))
                      }
                    }
                  }
                }
              }
            }
          } else {
            item {
              Text(
                text = "${tr("Hồ sơ giám định", "Draft Surveys")} (${displayedSurveys.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
              )
            }
            items(displayedSurveys, key = { it.id }) { survey ->
              val vessel = vesselById[survey.vesselId]
              val resolvedFolderName = folderNameById[survey.folderId] ?: survey.vesselName
              SurveyRecordCard(
                survey = survey,
                folderName = resolvedFolderName,
                onOpenWorkspace = {
                  if (vessel != null) {
                    onOpenSurveyWorkspace(survey, vessel)
                  }
                },
                onOpenReport = { onOpenSurveyReport(survey.id) },
                onMoveOrRename = { surveyToMoveOrRename = survey },
                onDelete = { surveyToDelete = survey },
                canOpenWorkspace = vessel != null
              )
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { launchCreateSurvey() },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("fab_new_survey"),
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
      Icon(Icons.Filled.Add, contentDescription = tr("Tạo hồ sơ giám định mới", "New Draft Survey"))
    }
  }

  if (showVesselPicker) {
    AlertDialog(
      onDismissRequest = { showVesselPicker = false },
      title = { Text(tr("Chọn tàu giám định", "Select Vessel for Survey")) },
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
                  onCreateNewSurveyWithVessel(vessel, activeCreateFolderId())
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
                    "LBP ${"%.1f".format(vessel.lbp)}m • DWT ${"%.0f".format(vessel.dwt)} MT",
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
        TextButton(onClick = { showVesselPicker = false }) {
          Text(tr("Đóng", "Close"))
        }
      }
    )
  }

  if (showCreateFolderDialog || editingFolder != null) {
    FolderNameDialog(
      existing = editingFolder,
      onDismiss = {
        showCreateFolderDialog = false
        editingFolder = null
      },
      onSave = { folder ->
        onSaveFolder(folder)
        selectedFolderFilter = folder.id.ifBlank { selectedFolderFilter }
        showCreateFolderDialog = false
        editingFolder = null
      }
    )
  }

  if (folderToDelete != null) {
    val target = folderToDelete!!
    AlertDialog(
      onDismissRequest = { folderToDelete = null },
      title = { Text(tr("Xóa thư mục con?", "Delete Subfolder?")) },
      text = {
        Text(
          tr(
            "Xóa thư mục \"${target.name}\"? Các hồ sơ giám định bên trong vẫn được giữ nguyên (chuyển về Chưa phân mục).",
            "Delete subfolder \"${target.name}\"? Surveys inside will be kept under Unfiled."
          )
        )
      },
      confirmButton = {
        Button(onClick = {
          onDeleteFolder(target.id)
          if (selectedFolderFilter == target.id) {
            selectedFolderFilter = FOLDER_FILTER_ALL
          }
          folderToDelete = null
        }) { Text(tr("Xóa", "Delete")) }
      },
      dismissButton = {
        TextButton(onClick = { folderToDelete = null }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }

  if (surveyToMoveOrRename != null) {
    MoveAndRenameSurveyDialog(
      survey = surveyToMoveOrRename!!,
      folders = folders,
      onDismiss = { surveyToMoveOrRename = null },
      onSave = { updated ->
        onUpdateSurveyMeta(updated)
        surveyToMoveOrRename = null
      },
      onQuickCreateFolder = { newFolder ->
        onSaveFolder(newFolder)
      }
    )
  }

  if (surveyToDelete != null) {
    AlertDialog(
      onDismissRequest = { surveyToDelete = null },
      title = { Text(tr("Xóa hồ sơ giám định?", "Delete Survey Record?")) },
      text = {
        Text(
          "${tr("Xóa hồ sơ", "Delete")} ${surveyToDelete?.displayTitle}?"
        )
      },
      confirmButton = {
        Button(onClick = {
          surveyToDelete?.let { onDeleteSurvey(it.id) }
          surveyToDelete = null
        }) { Text(tr("Xóa", "Delete")) }
      },
      dismissButton = {
        TextButton(onClick = { surveyToDelete = null }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }
}

@Composable
private fun FolderNameDialog(
  existing: SurveyFolder?,
  onDismiss: () -> Unit,
  onSave: (SurveyFolder) -> Unit
) {
  var nameText by remember(existing) { mutableStateOf(existing?.name ?: "") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        if (existing == null) tr("Tạo thư mục con mới", "New Custom Subfolder")
        else tr("Đổi tên thư mục con", "Rename Subfolder")
      )
    },
    text = {
      OutlinedTextField(
        value = nameText,
        onValueChange = { nameText = it },
        label = { Text(tr("Tên thư mục", "Subfolder Name")) },
        placeholder = { Text(tr("VD: Cảng Cẩm Phả 2026 / Than Indo", "e.g., Cam Pha 2026 / Coal Cargo")) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("folder_name_input"),
        shape = RoundedCornerShape(12.dp)
      )
    },
    confirmButton = {
      Button(
        onClick = {
          val trimmed = nameText.trim()
          if (trimmed.isNotEmpty()) {
            onSave(
              (existing ?: SurveyFolder(id = java.util.UUID.randomUUID().toString()))
                .copy(name = trimmed, updatedAtMillis = System.currentTimeMillis())
            )
          }
        },
        enabled = nameText.isNotBlank(),
        modifier = Modifier.testTag("confirm_folder_name_btn")
      ) {
        Text(tr("Lưu", "Save"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) }
    }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoveAndRenameSurveyDialog(
  survey: DraftSurvey,
  folders: List<SurveyFolder>,
  onDismiss: () -> Unit,
  onSave: (DraftSurvey) -> Unit,
  onQuickCreateFolder: (SurveyFolder) -> Unit
) {
  val autoVesselFolderId = SurveyFolder.vesselFolderId(survey.vesselId)
  val customFolders = remember(folders) { folders.filter { !it.isAutoVesselFolder } }
  var fileNameText by remember(survey) { mutableStateOf(survey.fileName.ifBlank { survey.displayTitle }) }
  var chosenFolderId by remember(survey) {
    mutableStateOf(survey.folderId.ifBlank { autoVesselFolderId })
  }
  var newFolderName by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(tr("Đổi tên file & Thư mục", "Rename File & Folder")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = fileNameText,
          onValueChange = { fileNameText = it },
          label = { Text(tr("Tên file Draft Survey", "Draft Survey File Name")) },
          placeholder = { Text(tr("VD: Chuyến 05 - Than Cẩm Phả", "e.g., Voy 05 - Coal Loading")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("rename_survey_file_input"),
          shape = RoundedCornerShape(12.dp)
        )
        Text(
          text = tr(
            "Tên này sẽ hiển thị ở danh sách hồ sơ, báo cáo và tên file PDF khi xuất.",
            "Displayed in your survey list, report header, and exported PDF filename."
          ),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
          text = tr("Thư mục lưu trữ:", "Folder:"),
          style = MaterialTheme.typography.labelLarge
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          if (autoVesselFolderId.isNotBlank()) {
            FilterChip(
              selected = chosenFolderId == autoVesselFolderId || chosenFolderId.isBlank(),
              onClick = { chosenFolderId = autoVesselFolderId },
              leadingIcon = { Icon(Icons.Filled.DirectionsBoat, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text("${survey.vesselName.ifBlank { tr("Tàu", "Vessel") }} (${tr("Tự động", "Auto")})") }
            )
          }
          customFolders.forEach { folder ->
            FilterChip(
              selected = chosenFolderId == folder.id,
              onClick = { chosenFolderId = folder.id },
              leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text(folder.name) }
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          OutlinedTextField(
            value = newFolderName,
            onValueChange = { newFolderName = it },
            label = { Text(tr("Hoặc tạo thư mục nhanh", "Or new folder")) },
            singleLine = true,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp)
          )
          OutlinedButton(
            onClick = {
              val trimmed = newFolderName.trim()
              if (trimmed.isNotEmpty()) {
                val created = SurveyFolder(
                  id = java.util.UUID.randomUUID().toString(),
                  name = trimmed
                )
                onQuickCreateFolder(created)
                chosenFolderId = created.id
                newFolderName = ""
              }
            },
            enabled = newFolderName.isNotBlank(),
            modifier = Modifier.height(48.dp)
          ) {
            Text(tr("Tạo", "Add"))
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val trimmed = fileNameText.trim()
          if (trimmed.isNotEmpty()) {
            onSave(
              survey.copy(
                fileName = trimmed,
                folderId = chosenFolderId
              )
            )
          }
        },
        enabled = fileNameText.trim().isNotEmpty(),
        modifier = Modifier.testTag("confirm_move_rename_survey_btn")
      ) { Text(tr("Lưu tên", "Save Name")) }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(tr("Hủy", "Cancel")) }
    }
  )
}

@Composable
private fun EmptySurveyGuideCard(
  hasVessels: Boolean,
  onStartSurvey: () -> Unit,
  onCreateSampleVessel: () -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = if (hasVessels) tr("Sẵn sàng giám định mớn nước", "Ready for Draft Survey") else tr("Bước 1: Thiết lập thông số tàu", "Step 1: Configure Vessel Particulars"),
        style = MaterialTheme.typography.titleLarge
      )
      Text(
        text = if (hasVessels) {
          tr(
            "Bạn đã có hồ sơ tàu. Hãy tạo hồ sơ giám định gồm đủ Initial, Trung gian (Constant tay) và Final trong cùng một file.",
            "Vessel profiles are ready. Create a survey record with Initial, Intermediate (manual Constant), and Final stages inside one file."
          )
        } else {
          tr(
            "Để tính toán chính xác theo bảng thủy tĩnh và khoảng cách thước mớn, hãy thêm thông số tàu trước hoặc tạo nhanh tàu mẫu Supramax.",
            "Add your vessel's hydrostatic table and draft mark distances first, or load a sample Supramax vessel."
          )
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Button(
        onClick = onStartSurvey,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_start_survey_btn"),
        shape = RoundedCornerShape(12.dp)
      ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(if (hasVessels) tr("Tạo hồ sơ giám định ngay", "Start New Draft Survey") else tr("Nhập thông số tàu mới", "Add New Vessel"))
      }
      if (!hasVessels) {
        OutlinedButton(
          onClick = onCreateSampleVessel,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_sample_vessel_btn"),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Filled.DirectionsBoat, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(tr("Nạp nhanh tàu mẫu Supramax (56,800 DWT)", "Load Sample Supramax (56,800 DWT)"))
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SurveyRecordCard(
  survey: DraftSurvey,
  folderName: String?,
  onOpenWorkspace: () -> Unit,
  onOpenReport: () -> Unit,
  onMoveOrRename: () -> Unit,
  onDelete: () -> Unit,
  canOpenWorkspace: Boolean
) {
  val isCompleted = survey.statusEnum == SurveyStatus.COMPLETED && survey.hasFinalStage
  val isLoading = survey.surveyTypeEnum == SurveyType.LOADING
  val hasCustomFileName = survey.fileName.isNotBlank()
  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val fileAccent = vesselFileAccent(survey.vesselId, survey.vesselName, isDark)
  val displayedFileName = if (hasCustomFileName) survey.fileName.trim() else survey.displayTitle

  Card(
    modifier = Modifier.fillMaxWidth().testTag("survey_card_${survey.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, fileAccent.border.copy(alpha = 0.55f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            val (typeBg, typeFg, typeText) = when (survey.surveyTypeEnum) {
              SurveyType.LOADING -> Triple(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer,
                tr("XẾP HÀNG", "LOADING")
              )
              SurveyType.DISCHARGING -> Triple(
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.onTertiaryContainer,
                tr("DỠ HÀNG", "DISCHARGING")
              )
            }
            Surface(shape = RoundedCornerShape(8.dp), color = typeBg) {
              Text(
                text = typeText,
                style = MaterialTheme.typography.labelSmall,
                color = typeFg,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              )
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (isCompleted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
            ) {
              Text(
                text = if (isCompleted) tr("Hoàn thành", "Completed") else tr("Đang đo Initial", "Initial Active"),
                style = MaterialTheme.typography.labelSmall,
                color = if (isCompleted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              )
            }
            if (survey.hasIntermediateStage) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
              ) {
                Text(
                  text = tr("Có Trung gian", "Has Interm."),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
              }
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = fileAccent.container,
              border = BorderStroke(1.dp, fileAccent.border.copy(alpha = 0.55f)),
              modifier = Modifier.clickable(onClick = onMoveOrRename)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
              ) {
                Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(12.dp), tint = fileAccent.text)
                Spacer(Modifier.width(3.dp))
                Text(
                  text = folderName?.takeIf { it.isNotBlank() } ?: survey.vesselName.ifBlank { tr("Chọn thư mục", "Folder") },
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
              Icon(
                Icons.Filled.Description,
                contentDescription = null,
                tint = fileAccent.text,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = displayedFileName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = fileAccent.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          val subtitle = listOfNotNull(
            survey.vesselName.takeIf { it.isNotBlank() && it != displayedFileName },
            survey.surveyNumber.takeIf { it.isNotBlank() && it != displayedFileName },
            survey.portName.takeIf { it.isNotBlank() },
            survey.cargoName.takeIf { it.isNotBlank() }
          ).joinToString(" • ")
          if (subtitle.isNotBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onMoveOrRename,
            modifier = Modifier.size(48.dp).testTag("move_rename_survey_${survey.id}")
          ) {
            Icon(
              Icons.Filled.Edit,
              contentDescription = tr("Đổi tên file & Thư mục", "Rename file & folder"),
              tint = MaterialTheme.colorScheme.primary
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp)
          ) {
            Icon(Icons.Filled.Delete, contentDescription = tr("Xóa hồ sơ", "Delete"), tint = MaterialTheme.colorScheme.error)
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (survey.hasFinalStage) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.weight(1.3f)
        ) {
          Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            val cargoTitle = when {
              survey.hasFinalStage && isLoading -> tr("Hàng đã xếp (Loaded)", "Cargo Loaded")
              survey.hasFinalStage -> tr("Hàng đã dỡ (Discharged)", "Cargo Discharged")
              else -> tr("Khối lượng hàng", "Cargo Weight")
            }
            Text(
              text = cargoTitle,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = if (survey.hasFinalStage) "${"%.2f".format(survey.cargoWeight)} MT" else tr("Chờ số liệu Final", "Awaiting Final"),
              style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
              color = if (survey.hasFinalStage) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          modifier = Modifier.weight(0.9f)
        ) {
          Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.End) {
            Text(
              text = tr("Constant tàu", "Constant"),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
              text = "${"%.2f".format(survey.shipConstant)} MT",
              style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = onOpenWorkspace,
          enabled = canOpenWorkspace,
          modifier = Modifier.weight(1f).height(48.dp),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(tr("Nhập mớn", "Enter Drafts"))
        }
        Button(
          onClick = onOpenReport,
          modifier = Modifier.weight(1f).height(48.dp),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Filled.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(tr("Báo cáo", "Report"))
        }
      }
    }
  }
}
