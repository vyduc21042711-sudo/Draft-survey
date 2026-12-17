package com.example.ui.dewpoint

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AppLanguage
import com.example.model.SavedHoldVentEntry
import com.example.model.VentilationLogRecord
import com.example.model.VentilationMethod
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import java.util.Locale

@Composable
fun DewPointSavedHistoryTab(
  savedLogs: List<VentilationLogRecord>,
  onLoadRecord: (VentilationLogRecord) -> Unit,
  onDeleteRecord: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val language = LocalAppLanguage.current
  val clipboard = LocalClipboardManager.current
  var detailRecord by remember { mutableStateOf<VentilationLogRecord?>(null) }

  val maxHoldCols = remember(savedLogs) {
    (savedLogs.maxOfOrNull { rec ->
      maxOf(rec.holdCount, rec.holdEntries.maxOfOrNull { it.holdNo } ?: 5)
    } ?: 5).coerceIn(5, 9)
  }

  LazyColumn(
    modifier = modifier
      .widthIn(max = 880.dp)
      .fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = tr(
                "Bảng Lưu Nhiều Kết Quả Thông Gió (${savedLogs.size})",
                "Saved Multi-Watch Ventilation Log (${savedLogs.size})"
              ),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = tr(
                "Vuốt ngang để đối chiếu kết quả từng ca đo của 5–9 hầm; chạm dòng để xem chi tiết.",
                "Scroll horizontally to compare watch readings across holds 1–9; tap a row for details."
              ),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          if (savedLogs.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
              onClick = {
                clipboard.setText(AnnotatedString(formatAllLogsForClipboard(savedLogs, language)))
                onShowMessage(
                  str(
                    language,
                    "Đã sao chép toàn bộ ${savedLogs.size} dòng nhật ký",
                    "Copied all ${savedLogs.size} ventilation log rows"
                  )
                )
              },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("dewpoint_copy_all_logs_btn")
            ) {
              Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(tr("Chép bảng", "Copy All"))
            }
          }
        }
      }
    }

    if (savedLogs.isEmpty()) {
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
            Icon(
              imageVector = Icons.Filled.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(34.dp)
            )
            Text(
              text = tr(
                "Chưa có kết quả nào được lưu.",
                "No saved ventilation logs yet."
              ),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = tr(
                "Nhập nhiệt độ Khô / Ướt trong tab \"Bảng 5–9 Hầm\" rồi bấm \"Lưu kết quả vào bảng\" để lưu lại theo từng thời điểm.",
                "Enter Dry / Wet bulb temperatures in \"5–9 Holds Table\" and tap Save to store watch records."
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    } else {
      // Comparison Spreadsheet Matrix Table across all saved watch entries
      item {
        val hScroll = rememberScrollState()
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(hScroll)
          ) {
            // Table Header
            Row(
              modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                .padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              HistoryCellHeader(tr("Thời gian", "Time"), 118.dp)
              HistoryCellHeader(tr("Tàu / Hàng", "Vessel / Cargo"), 130.dp)
              HistoryCellHeader(tr("Ngoài trời\n(Khô/Ướt/DP)", "Outside\n(D/W/DP)"), 112.dp)
              for (h in 1..maxHoldCols) {
                HistoryCellHeader("CH $h", 104.dp)
              }
              HistoryCellHeader(tr("Thao tác", "Actions"), 110.dp)
            }

            savedLogs.forEachIndexed { idx, record ->
              val rowBg = if (idx % 2 == 0) {
                MaterialTheme.colorScheme.surface
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
              }
              val entryMap = remember(record.holdEntries) { record.holdEntries.associateBy { it.holdNo } }

              Row(
                modifier = Modifier
                  .background(rowBg)
                  .clickable { detailRecord = record }
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.width(118.dp).padding(end = 6.dp)) {
                  Text(
                    text = record.logTimeText.ifBlank { "-" },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${record.holdCount} ${tr("hầm", "holds")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }

                Column(modifier = Modifier.width(130.dp).padding(end = 6.dp)) {
                  Text(
                    text = record.vesselName.ifBlank { tr("Chưa ghi tên tàu", "Vessel N/A") },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = record.cargoName.ifBlank { "-" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                Column(modifier = Modifier.width(112.dp).padding(end = 6.dp)) {
                  Text(
                    text = "${fmt1(record.outsideDryC)}° / ${fmt1(record.outsideWetC)}°",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                  )
                  Text(
                    text = "DP ${fmt1(record.outsideDewPointC)}°C",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.tertiary
                  )
                }

                for (h in 1..maxHoldCols) {
                  val entry = entryMap[h]
                  Box(
                    modifier = Modifier
                      .width(104.dp)
                      .padding(end = 6.dp)
                  ) {
                    if (entry != null) {
                      val (pillBg, pillFg) = methodColors(entry.methodEnum)
                      Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = pillBg,
                        border = BorderStroke(0.6.dp, pillFg.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                      ) {
                        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                          Text(
                            text = "DP ${fmt1(entry.dewPointC)}°",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF212121),
                            maxLines = 1
                          )
                          Text(
                            text = tr(entry.methodEnum.shortVi, entry.methodEnum.shortEn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = pillFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                          )
                        }
                      }
                    } else {
                      Text(
                        text = "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                }

                Row(
                  modifier = Modifier.width(110.dp),
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  IconButton(
                    onClick = { onLoadRecord(record) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("dewpoint_load_log_${record.id}")
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Edit,
                      contentDescription = tr("Nạp vào bảng", "Load into editor"),
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                  IconButton(
                    onClick = { onDeleteRecord(record.id) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("dewpoint_delete_log_${record.id}")
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Delete,
                      contentDescription = tr("Xóa bản ghi", "Delete record"),
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                }
              }

              if (idx < savedLogs.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
              }
            }
          }
        }
      }
    }
  }

  detailRecord?.let { active ->
    SavedLogDetailDialog(
      record = active,
      onLoadIntoEditor = {
        detailRecord = null
        onLoadRecord(active)
      },
      onCopy = {
        clipboard.setText(AnnotatedString(formatSingleLogForClipboard(active, language)))
        onShowMessage(str(language, "Đã sao chép chi tiết ca đo", "Copied watch log details"))
      },
      onDismiss = { detailRecord = null }
    )
  }
}

@Composable
private fun SavedLogDetailDialog(
  record: VentilationLogRecord,
  onLoadIntoEditor: () -> Unit,
  onCopy: () -> Unit,
  onDismiss: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .padding(horizontal = 16.dp, vertical = 24.dp)
        .widthIn(max = 720.dp)
        .fillMaxWidth()
        .heightIn(max = 740.dp)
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
              text = "${record.logTimeText.ifBlank { tr("Nhật ký thông gió", "Ventilation Log") }}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = buildString {
                if (record.vesselName.isNotBlank()) append(record.vesselName)
                if (record.cargoName.isNotBlank()) {
                  if (isNotEmpty()) append(" • ")
                  append(record.cargoName)
                }
                if (isEmpty()) append("${record.holdCount} ${tr("hầm hàng", "cargo holds")}")
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Filled.Close, contentDescription = tr("Đóng", "Close"))
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = tr(
              "Ngoài trời: Khô ${fmt1(record.outsideDryC)}°C • Ướt ${fmt1(record.outsideWetC)}°C • DP ${fmt1(record.outsideDewPointC)}°C • RH ${fmt1(record.outsideRhPct)}%",
              "Outside Air: Dry ${fmt1(record.outsideDryC)}°C • Wet ${fmt1(record.outsideWetC)}°C • DP ${fmt1(record.outsideDewPointC)}°C • RH ${fmt1(record.outsideRhPct)}%"
            ),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
          )
        }

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          record.holdEntries.forEach { entry ->
            val (bg, fg) = methodColors(entry.methodEnum)
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = bg.copy(alpha = 0.72f),
              border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "CH ${entry.holdNo}  •  Khô ${fmt1(entry.dryBulbC)}° / Ướt ${fmt1(entry.wetBulbC)}°",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A)
                  )
                  Text(
                    text = "DP ${fmt1(entry.dewPointC)}°C (${fmt1(entry.relativeHumidityPct)}%)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = fg
                  )
                }
                Text(
                  text = "ΔDP = ${fmtSigned(entry.dewPointDiffC)}°C  |  Δ3°C = ${fmtSigned(entry.threeDegreeDiffC)}°C",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF333333)
                )
                Text(
                  text = tr(entry.methodEnum.labelVi, entry.methodEnum.labelEn),
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = fg
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = onCopy,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
          ) {
            Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Sao chép", "Copy"))
          }
          Button(
            onClick = onLoadIntoEditor,
            modifier = Modifier
              .weight(1.2f)
              .heightIn(min = 48.dp)
          ) {
            Icon(Icons.Filled.TableChart, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Nạp vào bảng", "Load to Table"))
          }
        }
      }
    }
  }
}

@Composable
private fun HistoryCellHeader(text: String, width: androidx.compose.ui.unit.Dp) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.ExtraBold,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.width(width).padding(end = 6.dp)
  )
}

internal fun methodColors(method: VentilationMethod): Pair<Color, Color> = when (method) {
  VentilationMethod.SURFACE_VENTILATION_RECOMMENDED -> Color(0xFFE8F5E9) to Color(0xFF1B5E20)
  VentilationMethod.CONTROLLED_VENT_DP_ONLY -> Color(0xFFFFF8E1) to Color(0xFFE65100)
  VentilationMethod.KEEP_SEALED_NO_VENT -> Color(0xFFFFEBEE) to Color(0xFFB71C1C)
}

private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)

private fun fmtSigned(v: Double): String =
  if (v >= 0) "+${String.format(Locale.US, "%.1f", v)}" else String.format(Locale.US, "%.1f", v)

internal fun formatSingleLogForClipboard(rec: VentilationLogRecord, language: AppLanguage): String = buildString {
  appendLine("=== VENTILATION & DEW POINT TABLE ===")
  appendLine("Time: ${rec.logTimeText} | Vessel: ${rec.vesselName.ifBlank { "-" }} | Cargo: ${rec.cargoName.ifBlank { "-" }}")
  appendLine("Outside Air: Dry ${fmt1(rec.outsideDryC)}°C | Wet ${fmt1(rec.outsideWetC)}°C | DP ${fmt1(rec.outsideDewPointC)}°C | RH ${fmt1(rec.outsideRhPct)}%")
  appendLine("Hold\tDry(°C)\tWet(°C)\tMethod\tDP(°C)\tRH(%)\tdDP\td3°C")
  rec.holdEntries.forEach { e ->
    val methodText = str(language, e.methodEnum.shortVi, e.methodEnum.shortEn)
    appendLine("CH ${e.holdNo}\t${fmt1(e.dryBulbC)}\t${fmt1(e.wetBulbC)}\t$methodText\t${fmt1(e.dewPointC)}\t${fmt1(e.relativeHumidityPct)}\t${fmtSigned(e.dewPointDiffC)}\t${fmtSigned(e.threeDegreeDiffC)}")
  }
}

private fun formatAllLogsForClipboard(logs: List<VentilationLogRecord>, language: AppLanguage): String = buildString {
  appendLine("=== SAVED CARGO HOLD VENTILATION LOGS (${logs.size}) ===")
  logs.forEachIndexed { index, rec ->
    if (index > 0) appendLine()
    append(formatSingleLogForClipboard(rec, language))
  }
}
