package com.example.ui.airdraft

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AirDraftSurveyStage
import com.example.model.AirDraftSavedRun
import com.example.model.CargoHoldSpec
import com.example.model.DraftSurvey
import com.example.ui.i18n.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AirDraftSavedRunsSection(
  runs: List<AirDraftSavedRun>,
  activeVesselId: String,
  onLoadRun: (AirDraftSavedRun) -> Unit,
  onDeleteRun: (String) -> Unit,
  onOpenMultiExport: () -> Unit,
) {
  val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    shadowElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("air_draft_saved_runs_section")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = tr("CÁC LẦN TÍNH ĐÃ LƯU (${runs.size})", "SAVED AIR DRAFT RUNS (${runs.size})"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = tr(
              "Có thể chọn nhiều lần để xuất chung vào 1 file Excel (.xlsx)",
              "Export multiple saved runs together into 1 Excel (.xlsx) workbook"
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        OutlinedButton(
          onClick = onOpenMultiExport,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .height(48.dp)
            .testTag("air_draft_multi_export_btn")
        ) {
          Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(tr("Xuất Excel", "Export Excel"), fontWeight = FontWeight.Bold)
        }
      }

      if (runs.isEmpty()) {
        Text(
          text = tr(
            "Chưa có lần tính nào được lưu. Nhấn \"Lưu lần tính\" ở trên để lưu lại từng đợt đo.",
            "No saved runs yet. Tap \"Save Run\" above to archive measurements."
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      } else {
        runs.forEach { run ->
          val isCurrentShip = run.vesselId == activeVesselId
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isCurrentShip) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            } else {
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            },
            border = BorderStroke(
              1.dp,
              if (isCurrentShip) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
            ),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(
                    Icons.Filled.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = run.runLabel.ifBlank { run.vesselName },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                if (run.highestAirDraftM != null) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF059669).copy(alpha = 0.14f)
                  ) {
                    Text(
                      text = "${run.highestHatchName}: ${"%.2f".format(Locale.US, run.highestAirDraftM)} m",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.ExtraBold,
                      color = Color(0xFF059669),
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                  }
                }
              }

              Text(
                text = "${run.vesselName} • ${dateFmt.format(Date(run.createdAtMillis))} • FP ${"%.2f".format(Locale.US, run.fwdDraftM)}m / AP ${"%.2f".format(Locale.US, run.aftDraftM)}m (Trim ${"%+.2f".format(Locale.US, run.trimMeters)}m)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )

              val perHatchPreview = run.hatches
                .filter { it.airDraftM != null }
                .joinToString(" | ") { h -> "H${h.holdNo}: ${"%.2f".format(Locale.US, h.airDraftM)}m" }
              if (perHatchPreview.isNotBlank()) {
                Text(
                  text = perHatchPreview,
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = FontFamily.Monospace,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
              ) {
                IconButton(
                  onClick = { onDeleteRun(run.id) },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = tr("Xóa lần tính", "Delete run"),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Spacer(Modifier.width(4.dp))
                OutlinedButton(
                  onClick = { onLoadRun(run) },
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp),
                  modifier = Modifier.height(48.dp)
                ) {
                  Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(tr("Nạp lại", "Load"), fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun SaveAirDraftRunDialog(
  defaultLabel: String,
  defaultStage: String,
  onConfirm: (label: String, notes: String) -> Unit,
  onDismiss: () -> Unit
) {
  var label by remember { mutableStateOf(defaultLabel) }
  var notes by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(tr("Lưu lần tính Air Draft", "Save Air Draft Run"), fontWeight = FontWeight.Bold)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text(tr("Tên lần tính (VD: Initial / Đang làm hàng)", "Run Label")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        if (defaultStage.isNotBlank()) {
          Text(
            text = tr("Giai đoạn Draft Survey: $defaultStage", "Draft Survey Stage: $defaultStage"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(tr("Ghi chú (Cảng / Cầu bến / Ghi nhớ)", "Notes (Port / Berth)")) },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(label.trim().ifBlank { defaultLabel }, notes.trim()) },
        modifier = Modifier.height(48.dp)
      ) {
        Text(tr("Lưu", "Save"), fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
        Text(tr("Hủy", "Cancel"))
      }
    }
  )
}

@Composable
internal fun MultiRunExcelExportDialog(
  savedRuns: List<AirDraftSavedRun>,
  activeVesselId: String,
  activeVesselName: String,
  currentSnapshot: AirDraftSavedRun?,
  onExportToFile: (List<AirDraftSavedRun>) -> Unit,
  onShareFile: (List<AirDraftSavedRun>) -> Unit,
  onDismiss: () -> Unit
) {
  var onlyCurrentVessel by remember { mutableStateOf(false) }
  var includeCurrentUnsaved by remember { mutableStateOf(currentSnapshot != null && savedRuns.isEmpty()) }
  val filteredSaved = remember(savedRuns, onlyCurrentVessel, activeVesselId) {
    if (onlyCurrentVessel) savedRuns.filter { it.vesselId == activeVesselId } else savedRuns
  }
  val selectedIds = remember(filteredSaved.map { it.id }) {
    mutableStateListOf<String>().apply { addAll(filteredSaved.map { it.id }) }
  }
  val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

  fun resolveSelectedRuns(): List<AirDraftSavedRun> = buildList {
    addAll(filteredSaved.filter { it.id in selectedIds })
    if (includeCurrentUnsaved && currentSnapshot != null) {
      add(currentSnapshot.copy(createdAtMillis = System.currentTimeMillis()))
    }
  }

  val totalSelectedCount = selectedIds.count { id -> filteredSaved.any { it.id == id } } +
    if (includeCurrentUnsaved && currentSnapshot != null) 1 else 0

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        tr("Xuất nhiều lần ra 1 file Excel (.xlsx)", "Export Multiple Runs to 1 Excel (.xlsx)"),
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = !onlyCurrentVessel,
            onClick = { onlyCurrentVessel = false },
            label = { Text(tr("Tất cả tàu (${savedRuns.size})", "All ships (${savedRuns.size})")) }
          )
          FilterChip(
            selected = onlyCurrentVessel,
            onClick = { onlyCurrentVessel = true },
            label = { Text(activeVesselName, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          )
        }

        if (currentSnapshot != null) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .clickable { includeCurrentUnsaved = !includeCurrentUnsaved }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Checkbox(
              checked = includeCurrentUnsaved,
              onCheckedChange = { includeCurrentUnsaved = it }
            )
            Text(
              text = tr("Gộp thêm bảng đang tính hiện tại", "Include current active calculation"),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        HorizontalDivider()

        if (filteredSaved.isEmpty()) {
          Text(
            text = tr(
              "Chưa có lần tính nào được lưu cho bộ lọc này.",
              "No saved runs match this filter yet."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 220.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            items(filteredSaved.size, key = { filteredSaved[it].id }) { idx ->
              val run = filteredSaved[idx]
              val checked = run.id in selectedIds
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .clickable {
                    if (checked) selectedIds.remove(run.id) else selectedIds.add(run.id)
                  }
                  .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { nowChecked ->
                    if (nowChecked && run.id !in selectedIds) selectedIds.add(run.id)
                    if (!nowChecked) selectedIds.remove(run.id)
                  }
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = run.runLabel.ifBlank { run.vesselName },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${dateFmt.format(Date(run.createdAtMillis))} • Max: ${run.highestAirDraftM?.let { "%.2f m".format(Locale.US, it) } ?: "-"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          enabled = totalSelectedCount > 0,
          onClick = { onShareFile(resolveSelectedRuns()) },
          modifier = Modifier.height(48.dp)
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(tr("Chia sẻ", "Share"))
        }
        Button(
          enabled = totalSelectedCount > 0,
          onClick = { onExportToFile(resolveSelectedRuns()) },
          modifier = Modifier.height(48.dp)
        ) {
          Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(tr("Lưu .xlsx ($totalSelectedCount)", "Save .xlsx ($totalSelectedCount)"))
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
        Text(tr("Đóng", "Close"))
      }
    }
  )
}

@Composable
internal fun SurveyStagePickerDialog(
  stage: AirDraftSurveyStage,
  surveys: List<DraftSurvey>,
  onSelect: (DraftSurvey) -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        tr("Chọn hồ sơ Draft Survey (${stage.name})", "Select Draft Survey (${stage.name})"),
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      LazyColumn(
        modifier = Modifier.heightIn(max = 260.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        items(surveys.size, key = { surveys[it].id }) { idx ->
          val s = surveys[idx]
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable { onSelect(s) }
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(s.displayTitle, fontWeight = FontWeight.Bold)
              Text(
                "${s.vesselName} • ${s.portName.ifBlank { s.surveyNumber }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
        Text(tr("Đóng", "Close"))
      }
    }
  )
}

@Composable
internal fun EditHoldLcgDialog(
  hold: CargoHoldSpec,
  onSave: (Double) -> Unit,
  onDismiss: () -> Unit
) {
  var lcgText by remember(hold) { mutableStateOf("%.2f".format(Locale.US, hold.lcgMeters)) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(tr("Chỉnh tọa độ LCG - Hatch ${hold.holdNo}", "Edit LCG - Hatch ${hold.holdNo}"), fontWeight = FontWeight.Bold)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = tr(
            "LCG tính từ mặt cắt giữa tàu (MID): âm (-) về mũi (Fwd), dương (+) về lái (Aft).",
            "LCG ref MID: negative (-) Forward, positive (+) Aft."
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
          value = lcgText,
          onValueChange = { lcgText = it.replace(',', '.') },
          label = { Text("LCG (m)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = lcgText.toDoubleOrNull()
          if (parsed != null && parsed.isFinite()) {
            onSave(parsed)
          }
        },
        modifier = Modifier.height(48.dp)
      ) {
        Text(tr("Lưu", "Save"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
        Text(tr("Hủy", "Cancel"))
      }
    }
  )
}

@Composable
internal fun AirDraftCalculationGuideCard() {
  var expanded by remember { mutableStateOf(true) }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
    shadowElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("air_draft_guide_card")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
          .clickable { expanded = !expanded }
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Filled.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
          )
          Column {
            Text(
              text = tr("HƯỚNG DẪN CÁCH TÍNH AIR DRAFT", "HOW TO CALCULATE AIR DRAFT"),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = tr(
                "Công thức chuẩn hàng hải theo mớn nước mũi/lái và LCG từng hầm",
                "Standard marine formula from FP/AP drafts and per-hatch LCG"
              ),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Icon(
          imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = if (expanded) tr("Thu gọn", "Collapse") else tr("Mở rộng", "Expand"),
          tint = MaterialTheme.colorScheme.primary
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

          GuideStepBlock(
            stepNumber = "1",
            title = tr("Vị trí hầm hàng tính từ mũi (from FP)", "Hatch Position from FP"),
            formula = "from FP = (LBP / 2) + LCG",
            note = tr(
              "LCG quy ước theo mặt cắt giữa tàu (MID -F): âm (-) là về phía mũi, dương (+) là về phía lái.",
              "LCG ref MID -F: negative (-) is Forward of midship, positive (+) is Aft of midship."
            )
          )

          GuideStepBlock(
            stepNumber = "2",
            title = tr("Độ chúi (Trim) & Mớn nước tại nắp hầm", "Trim & Waterline Draft at Hatch"),
            formula = "Trim = Aft (AP) − Forward (FP)\nDraft @ Hatch = Forward (FP) + Trim × (from FP / LBP)",
            note = tr(
              "Trim dương (+): chúi lái; Trim âm (−): chúi mũi. Bấm INITIAL / INTERIM / FINAL để chép nhanh từ hồ sơ Giám định mớn nước.",
              "Positive Trim (+): by stern; Negative Trim (−): by head. Use INITIAL / INTERIM / FINAL to copy from Draft Survey."
            )
          )

          GuideStepBlock(
            stepNumber = "3",
            title = tr("Air Draft tại từng nắp hầm", "Air Draft per Hatch"),
            formula = "Air Draft = Height (Keel → Hatch Cover) − Draft @ Hatch",
            note = tr(
              "Lấy chiều cao kết cấu từ mặt đáy ki tàu đến đỉnh nắp hầm trừ đi mớn nước thực tế tại đúng vị trí hầm đó.",
              "Structural height from keel to top of hatch cover minus the interpolated waterline draft at that hatch."
            )
          )

          GuideStepBlock(
            stepNumber = "4",
            title = tr("Điểm cao nhất & Lưu nhiều lần ra Excel", "Highest Point & Multi-Run Excel Export"),
            formula = "Max Air Draft = max(Air Draft của tất cả các hầm)",
            note = tr(
              "Chiều cao nắp hầm được tự động nhớ riêng theo từng tàu. Nhấn \"Lưu lần tính\" sau mỗi đợt đo, rồi chọn \"Xuất Excel\" để gộp nhiều lần vào chung 1 file .xlsx (có cả bảng tổng hợp & chi tiết).",
              "Hatch cover heights auto-save per vessel. Tap \"Save Run\" after each check, then \"Export Excel\" to combine multiple runs into a single .xlsx workbook."
            )
          )
        }
      }
    }
  }
}

@Composable
private fun GuideStepBlock(
  stepNumber: String,
  title: String,
  formula: String,
  note: String
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.primary
        ) {
          Text(
            text = stepNumber,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = formula,
          style = MaterialTheme.typography.labelMedium,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
      }

      Text(
        text = note,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}
