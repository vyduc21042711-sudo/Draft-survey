package com.example.ui.average

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import com.example.ui.components.clearOnFocus
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppLanguage
import com.example.domain.AverageCalculator
import com.example.model.AverageRowEntry
import com.example.model.AverageTableRecord
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class AverageEditableRow(
  val stt: Int,
  val maxText: String = "",
  val minText: String = "",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AverageCalculatorScreen(
  savedRecords: List<AverageTableRecord>,
  onSaveRecord: (AverageTableRecord) -> Unit,
  onDeleteRecord: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val language = LocalAppLanguage.current
  val clipboard = LocalClipboardManager.current

  var activeTab by rememberSaveable { mutableIntStateOf(0) }
  var editingId by rememberSaveable { mutableStateOf("") }
  var editingCreatedAt by rememberSaveable { mutableStateOf(0L) }
  var titleText by rememberSaveable { mutableStateOf("") }
  var notesText by rememberSaveable { mutableStateOf("") }

  val rows = remember {
    mutableStateListOf<AverageEditableRow>().apply {
      addAll(sampleTenRows())
    }
  }

  val domainRows = remember(rows.toList()) {
    rows.map { r ->
      AverageRowEntry(
        stt = r.stt,
        maxVal = r.maxText.replace(',', '.').toDoubleOrNull(),
        minVal = r.minText.replace(',', '.').toDoubleOrNull()
      )
    }
  }

  val summary = remember(domainRows) {
    AverageCalculator.summarize(domainRows)
  }

  fun loadRecordIntoEditor(record: AverageTableRecord) {
    editingId = record.id
    editingCreatedAt = record.createdAtMillis
    titleText = record.title
    notesText = record.notes
    rows.clear()
    rows.addAll(
      record.rows.sortedBy { it.stt }.map {
        AverageEditableRow(
          stt = it.stt,
          maxText = it.maxVal?.let { v -> AverageCalculator.formatCleanNumber(v) } ?: "",
          minText = it.minVal?.let { v -> AverageCalculator.formatCleanNumber(v) } ?: ""
        )
      }
    )
    activeTab = 0
  }

  fun saveCurrent(asNewCopy: Boolean = false) {
    if (summary.validRowCount == 0) {
      onShowMessage(str(language, "Hãy nhập ít nhất 1 dòng số liệu trước khi lưu", "Enter at least 1 row before saving"))
      return
    }
    val resolvedTitle = titleText.trim().ifBlank {
      val nowStr = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
      "${str(language, "Bảng TB", "Avg Table")} $nowStr"
    }
    val record = AverageTableRecord(
      id = if (asNewCopy) "" else editingId,
      title = resolvedTitle,
      notes = notesText.trim(),
      rows = domainRows,
      overallAverage = summary.overallAverage,
      createdAtMillis = if (asNewCopy) 0L else editingCreatedAt
    )
    onSaveRecord(record)
    if (asNewCopy || editingId.isBlank()) {
      editingId = ""
      editingCreatedAt = 0L
    }
  }

  Column(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    PrimaryTabRow(
      selectedTabIndex = activeTab,
      containerColor = MaterialTheme.colorScheme.surface
    ) {
      Tab(
        selected = activeTab == 0,
        onClick = { activeTab = 0 },
        text = { Text(tr("Bảng Tính TB", "Average Table")) },
        icon = { Icon(Icons.Filled.TableChart, null, modifier = Modifier.size(18.dp)) },
        modifier = Modifier.testTag("avg_tab_calculator")
      )
      Tab(
        selected = activeTab == 1,
        onClick = { activeTab = 1 },
        text = { Text(tr("Đã Lưu (${savedRecords.size})", "Saved (${savedRecords.size})")) },
        icon = { Icon(Icons.Filled.History, null, modifier = Modifier.size(18.dp)) },
        modifier = Modifier.testTag("avg_tab_saved")
      )
    }

    if (activeTab == 1) {
      AverageSavedListTab(
        savedRecords = savedRecords,
        onOpenRecord = { rec ->
          loadRecordIntoEditor(rec)
          onShowMessage(str(language, "Đã mở \"${rec.title}\"", "Opened \"${rec.title}\""))
        },
        onCopyRecord = { rec ->
          clipboard.setText(AnnotatedString(formatAverageClipboardText(rec, language)))
          onShowMessage(str(language, "Đã sao chép \"${rec.title}\"", "Copied \"${rec.title}\""))
        },
        onDeleteRecord = onDeleteRecord,
        modifier = Modifier.weight(1f)
      )
      return@Column
    }

    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. Title & Notes Card
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
          ),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = if (editingId.isBlank()) {
                  tr("Bảng Tính Trung Bình Max / Min", "Max / Min Average Calculator")
                } else {
                  tr("Đang chỉnh sửa bảng đã lưu", "Editing Saved Table")
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
              )
              if (editingId.isNotBlank()) {
                AssistChip(
                  onClick = {
                    editingId = ""
                    editingCreatedAt = 0L
                    titleText = ""
                    notesText = ""
                    rows.clear()
                    rows.addAll((1..10).map { AverageEditableRow(it) })
                  },
                  label = { Text(tr("Tạo bảng mới", "New Table")) }
                )
              }
            }

            OutlinedTextField(
              value = titleText,
              onValueChange = { titleText = it },
              label = { Text(tr("Tên bảng / Hạng mục đo", "Table Title / Measurement Item")) },
              placeholder = { Text(tr("VD: Đo mớn nước mũi / Nhiệt độ / Độ sâu", "e.g. Draft readings / Soundings")) },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("avg_title_input")
            )

            OutlinedTextField(
              value = notesText,
              onValueChange = { notesText = it },
              label = { Text(tr("Ghi chú", "Notes")) },
              placeholder = { Text(tr("Nhập ghi chú cho bảng số liệu này...", "Enter notes for this measurement table...")) },
              leadingIcon = { Icon(Icons.Filled.NoteAlt, null) },
              minLines = 2,
              maxLines = 4,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("avg_notes_input")
            )
          }
        }
      }

      // 2. Quick Actions Row (+ row, - row, sample 10, clear)
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          AssistChip(
            onClick = { rows.add(AverageEditableRow(stt = rows.size + 1)) },
            leadingIcon = { Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp)) },
            label = { Text(tr("Thêm dòng", "Add Row")) },
            modifier = Modifier.testTag("avg_add_row_btn")
          )
          AssistChip(
            enabled = rows.size > 1,
            onClick = { if (rows.size > 1) rows.removeAt(rows.lastIndex) },
            leadingIcon = { Icon(Icons.Filled.Remove, null, modifier = Modifier.size(16.dp)) },
            label = { Text(tr("Bớt dòng", "Remove Row")) },
            modifier = Modifier.testTag("avg_remove_row_btn")
          )
          AssistChip(
            onClick = {
              rows.clear()
              rows.addAll(sampleTenRows())
            },
            label = { Text(tr("Mẫu như ảnh (10 dòng)", "Sample (10 Rows)")) },
            modifier = Modifier.testTag("avg_sample_btn")
          )
          AssistChip(
            onClick = {
              val count = rows.size.coerceAtLeast(10)
              rows.clear()
              rows.addAll((1..count).map { AverageEditableRow(it) })
            },
            leadingIcon = { Icon(Icons.Filled.DeleteSweep, null, modifier = Modifier.size(16.dp)) },
            label = { Text(tr("Xóa số", "Clear Numbers")) },
            modifier = Modifier.testTag("avg_clear_btn")
          )
        }
      }

      // 3. Bordered Excel-Style Table (STT | max | min | TRUNG BÌNH)
      item {
        val borderColor = MaterialTheme.colorScheme.outline
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.2.dp, borderColor),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            // Table Header
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
              verticalAlignment = Alignment.CenterVertically
            ) {
              TableHeaderCell("STT", Modifier.weight(0.65f))
              VerticalDivider(color = borderColor, thickness = 1.dp)
              TableHeaderCell("max", Modifier.weight(1f))
              VerticalDivider(color = borderColor, thickness = 1.dp)
              TableHeaderCell("min", Modifier.weight(1f))
              VerticalDivider(color = borderColor, thickness = 1.dp)
              TableHeaderCell(tr("TRUNG BÌNH", "AVERAGE"), Modifier.weight(1.25f))
            }
            HorizontalDivider(color = borderColor, thickness = 1.dp)

            // Data Rows
            rows.forEachIndexed { idx, row ->
              val rowAvg = summary.rowAverages.getOrNull(idx)
              val rowBg = if (idx % 2 == 0) {
                MaterialTheme.colorScheme.surface
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
              }

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(44.dp)
                  .background(rowBg),
                verticalAlignment = Alignment.CenterVertically
              ) {
                // STT
                Box(
                  modifier = Modifier
                    .weight(0.65f)
                    .padding(horizontal = 4.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = row.stt.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }

                VerticalDivider(color = borderColor, thickness = 1.dp)

                // max input cell
                TableNumericInputCell(
                  value = row.maxText,
                  onValueChange = { rows[idx] = row.copy(maxText = it) },
                  testTag = "avg_max_${row.stt}",
                  modifier = Modifier.weight(1f)
                )

                VerticalDivider(color = borderColor, thickness = 1.dp)

                // min input cell
                TableNumericInputCell(
                  value = row.minText,
                  onValueChange = { rows[idx] = row.copy(minText = it) },
                  testTag = "avg_min_${row.stt}",
                  modifier = Modifier.weight(1f)
                )

                VerticalDivider(color = borderColor, thickness = 1.dp)

                // TRUNG BÌNH cell
                Box(
                  modifier = Modifier
                    .weight(1.25f)
                    .padding(horizontal = 8.dp),
                  contentAlignment = Alignment.CenterEnd
                ) {
                  Text(
                    text = AverageCalculator.formatCleanNumber(rowAvg),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (rowAvg != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("avg_row_result_${row.stt}")
                  )
                }
              }

              HorizontalDivider(color = borderColor, thickness = 1.dp)
            }

            // Bottom Summary Row (spanning STT + max + min | overall TRUNG BÌNH)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .weight(2.65f)
                  .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = tr("TRUNG BÌNH", "OVERALL AVERAGE"),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              VerticalDivider(color = borderColor, thickness = 1.2.dp)

              Box(
                modifier = Modifier
                  .weight(1.25f)
                  .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterEnd
              ) {
                Text(
                  text = AverageCalculator.formatCleanNumber(summary.overallAverage),
                  style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold
                  ),
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("avg_overall_result")
                )
              }
            }
          }
        }
      }

      // 4. Extra Stats Strip
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          StatPill(
            label = tr("Số dòng hợp lệ", "Valid Rows"),
            value = "${summary.validRowCount}/${rows.size}",
            modifier = Modifier.weight(1f)
          )
          StatPill(
            label = tr("Giá trị Max", "Highest"),
            value = AverageCalculator.formatCleanNumber(summary.overallMax),
            modifier = Modifier.weight(1f)
          )
          StatPill(
            label = tr("Giá trị Min", "Lowest"),
            value = AverageCalculator.formatCleanNumber(summary.overallMin),
            modifier = Modifier.weight(1f)
          )
        }
      }
    }

    // Bottom Action Bar
    Surface(
      tonalElevation = 4.dp,
      shadowElevation = 6.dp,
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .widthIn(max = 760.dp)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          enabled = summary.validRowCount > 0,
          onClick = {
            val snapshot = AverageTableRecord(
              title = titleText.trim().ifBlank { str(language, "Bảng trung bình", "Average Table") },
              notes = notesText.trim(),
              rows = domainRows,
              overallAverage = summary.overallAverage
            )
            clipboard.setText(AnnotatedString(formatAverageClipboardText(snapshot, language)))
            onShowMessage(str(language, "Đã sao chép bảng trung bình", "Copied average table"))
          },
          modifier = Modifier
            .weight(0.95f)
            .heightIn(min = 48.dp)
            .testTag("avg_copy_btn")
        ) {
          Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(tr("Chép bảng", "Copy"))
        }

        if (editingId.isNotBlank()) {
          OutlinedButton(
            enabled = summary.validRowCount > 0,
            onClick = { saveCurrent(asNewCopy = true) },
            modifier = Modifier
              .weight(0.95f)
              .heightIn(min = 48.dp)
              .testTag("avg_save_new_btn")
          ) {
            Text(tr("Lưu mới", "Save New"))
          }
        }

        Button(
          enabled = summary.validRowCount > 0,
          onClick = { saveCurrent(asNewCopy = false) },
          modifier = Modifier
            .weight(1.25f)
            .heightIn(min = 48.dp)
            .testTag("avg_save_btn")
        ) {
          Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            if (editingId.isNotBlank()) {
              tr("Cập nhật", "Update")
            } else {
              tr("Lưu bảng", "Save Table")
            }
          )
        }
      }
    }
  }
}

@Composable
private fun AverageSavedListTab(
  savedRecords: List<AverageTableRecord>,
  onOpenRecord: (AverageTableRecord) -> Unit,
  onCopyRecord: (AverageTableRecord) -> Unit,
  onDeleteRecord: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

  LazyColumn(
    modifier = modifier
      .widthIn(max = 760.dp)
      .fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    if (savedRecords.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Filled.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            Text(
              text = tr("Chưa có bảng tính nào được lưu.", "No saved average tables yet."),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = tr(
                "Nhập giá trị ở tab \"Bảng Tính TB\" kèm ghi chú rồi bấm \"Lưu bảng\" để lưu lại.",
                "Enter values and notes in the Average Table tab and tap Save Table."
              ),
              style = MaterialTheme.typography.bodySmall,
              textAlign = TextAlign.Center,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    } else {
      items(savedRecords, key = { it.id }) { record ->
        val validCount = record.rows.count { it.rowAverage != null }
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenRecord(record) }
            .testTag("avg_saved_card_${record.id}")
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = record.title.ifBlank { tr("Bảng trung bình", "Average Table") },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${dateFmt.format(Date(record.updatedAtMillis))} • $validCount/${record.rows.size} ${tr("dòng", "rows")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
              ) {
                Text(
                  text = "TB: ${AverageCalculator.formatCleanNumber(record.overallAverage)}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
              }
            }

            if (record.notes.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.Top
                ) {
                  Icon(
                    imageVector = Icons.Filled.NoteAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = record.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
              verticalAlignment = Alignment.CenterVertically
            ) {
              IconButton(
                onClick = { onCopyRecord(record) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Filled.ContentCopy, tr("Sao chép", "Copy"), tint = MaterialTheme.colorScheme.primary)
              }
              IconButton(
                onClick = { onOpenRecord(record) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Filled.Edit, tr("Mở / Sửa", "Open / Edit"), tint = MaterialTheme.colorScheme.primary)
              }
              IconButton(
                onClick = { onDeleteRecord(record.id) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Filled.Delete, tr("Xóa", "Delete"), tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TableHeaderCell(text: String, modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.padding(horizontal = 4.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.ExtraBold,
      color = MaterialTheme.colorScheme.primary,
      textAlign = TextAlign.Center,
      maxLines = 1
    )
  }
}

@Composable
private fun TableNumericInputCell(
  value: String,
  onValueChange: (String) -> Unit,
  testTag: String,
  modifier: Modifier = Modifier
) {
  val textColor = MaterialTheme.colorScheme.onSurface
  Box(
    modifier = modifier
      .height(44.dp)
      .padding(horizontal = 6.dp),
    contentAlignment = Alignment.CenterEnd
  ) {
    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = true,
      textStyle = TextStyle(
        color = textColor,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.End
      ),
      cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      decorationBox = { innerTextField ->
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.CenterEnd
        ) {
          if (value.isEmpty()) {
            Text(
              text = "0",
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            )
          }
          innerTextField()
        }
      },
      modifier = Modifier
        .fillMaxWidth()
        .clearOnFocus(value) { onValueChange("") }
        .testTag(testTag)
    )
  }
}

@Composable
private fun StatPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurface
      )
    }
  }
}

private fun sampleTenRows(): List<AverageEditableRow> = listOf(
  AverageEditableRow(1, "26", "35"),
  AverageEditableRow(2, "29", "35"),
  AverageEditableRow(3, "35", "35"),
  AverageEditableRow(4, "20", "35"),
  AverageEditableRow(5, "25", "35"),
  AverageEditableRow(6, "25", "35"),
  AverageEditableRow(7, "25", "35"),
  AverageEditableRow(8, "25", "35"),
  AverageEditableRow(9, "25", "35"),
  AverageEditableRow(10, "25", "35"),
)

private fun formatAverageClipboardText(record: AverageTableRecord, language: AppLanguage): String = buildString {
  appendLine("=== ${record.title.ifBlank { str(language, "BẢNG TÍNH TRUNG BÌNH", "AVERAGE TABLE") }} ===")
  if (record.notes.isNotBlank()) {
    appendLine("${str(language, "Ghi chú", "Notes")}: ${record.notes}")
  }
  appendLine("STT\tmax\tmin\t${str(language, "TRUNG BÌNH", "AVERAGE")}")
  record.rows.forEach { r ->
    val maxStr = AverageCalculator.formatCleanNumber(r.maxVal)
    val minStr = AverageCalculator.formatCleanNumber(r.minVal)
    val avgStr = AverageCalculator.formatCleanNumber(r.rowAverage)
    appendLine("${r.stt}\t$maxStr\t$minStr\t$avgStr")
  }
  appendLine("${str(language, "TRUNG BÌNH", "OVERALL AVERAGE")}\t\t\t${AverageCalculator.formatCleanNumber(record.overallAverage)}")
}
