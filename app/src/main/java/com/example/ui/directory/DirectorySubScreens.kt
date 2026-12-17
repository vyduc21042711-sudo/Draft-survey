package com.example.ui.directory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DraftSurveyCalculator
import com.example.model.DraftSurvey
import com.example.model.SurveyStatus
import com.example.model.Vessel
import com.example.ui.UiState
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import com.example.ui.units.DensityDraftCalculatorContent

/**
 * Module 3: Hydrostatic Table Explorer & Quick Interpolator
 */
@Composable
fun HydrostaticTableDirectoryScreen(
  vesselsState: UiState<List<Vessel>>,
  onEditVesselHydrostatics: (Vessel) -> Unit,
  onCreateSampleVessel: () -> Unit,
  onCreateNewVessel: () -> Unit,
  modifier: Modifier = Modifier
) {
  val vessels = (vesselsState as? UiState.Success)?.data ?: emptyList()
  var selectedVesselId by remember(vessels) { mutableStateOf(vessels.firstOrNull()?.id) }
  val activeVessel = vessels.firstOrNull { it.id == selectedVesselId } ?: vessels.firstOrNull()
  var lookupDraftText by remember(activeVessel?.id) {
    mutableStateOf(
      activeVessel?.sortedRows()?.let { rows ->
        if (rows.isNotEmpty()) "%.3f".format((rows.first().draft + rows.last().draft) / 2.0) else "8.500"
      } ?: "8.500"
    )
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      if (vessels.isEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Icon(
                Icons.AutoMirrored.Filled.ShowChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
              )
              Text(
                text = tr("Chưa có Bảng Thủy Tĩnh nào", "No Vessel Hydrostatic Tables Yet"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = tr(
                  "Tạo tàu mới hoặc nạp nhanh tàu mẫu Supramax để xem, tra cứu nội suy và chỉnh sửa bảng thủy tĩnh.",
                  "Create a vessel or load a sample Supramax vessel to inspect, interpolate, and edit hydrostatic tables."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onCreateSampleVessel) {
                  Text(tr("Nạp tàu mẫu", "Load Sample"))
                }
                OutlinedButton(onClick = onCreateNewVessel) {
                  Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(tr("Tạo tàu mới", "New Vessel"))
                }
              }
            }
          }
        }
      } else {
        // Vessel Selector + Edit button
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = tr("Chọn tàu để tra Bảng Thủy Tĩnh", "Select Vessel Hydrostatic Table"),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                if (activeVessel != null) {
                  OutlinedButton(
                    onClick = { onEditVesselHydrostatics(activeVessel) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("hydro_edit_vessel_btn")
                  ) {
                    Icon(Icons.Filled.Edit, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Chỉnh sửa / Excel", "Edit / Excel"), style = MaterialTheme.typography.labelMedium)
                  }
                }
              }

              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vessels, key = { it.id }) { vessel ->
                  FilterChip(
                    selected = vessel.id == activeVessel?.id,
                    onClick = { selectedVesselId = vessel.id },
                    leadingIcon = { Icon(Icons.Filled.DirectionsBoat, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("${vessel.name} (${vessel.hydrostaticRows.size})") }
                  )
                }
              }
            }
          }
        }

        if (activeVessel != null) {
          val sortedRows = activeVessel.sortedRows()
          val lookupDraft = lookupDraftText.toDoubleOrNull() ?: 0.0
          val interp = if (sortedRows.size >= 2 && lookupDraft > 0.0) {
            DraftSurveyCalculator.lookupHydrostatics(sortedRows, lookupDraft)
          } else null

          // Quick Draft Interpolator Card
          item {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.primary)
                  Text(
                    text = tr("Nội suy nhanh theo Mớn nước", "Instant Draft Interpolation"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
                NumericInputField(
                  value = lookupDraftText,
                  onValueChange = { lookupDraftText = it },
                  label = tr("Nhập Mớn nước cần tra (m)", "Enter Draft to Lookup (m)"),
                  suffix = "m",
                  modifier = Modifier.fillMaxWidth(),
                  testTag = "hydro_dir_lookup_input"
                )
                if (interp != null) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    HydroMetricPill("Disp (MT)", "%,.1f".format(interp.displacement), Modifier.weight(1f))
                    HydroMetricPill("TPC", "%.2f".format(interp.tpc), Modifier.weight(1f))
                    HydroMetricPill("MTC", "%.2f".format(interp.mtc), Modifier.weight(1f))
                    HydroMetricPill("LCF (m)", "%+.2f".format(interp.lcf), Modifier.weight(1f))
                  }
                }
              }
            }
          }

          // Full Table Listing
          item {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = tr(
                    "Bảng Thủy Tĩnh (${sortedRows.size} mốc • ρ chuẩn ${"%.3f".format(activeVessel.stdDensity)})",
                    "Hydrostatic Table (${sortedRows.size} rows • Std ρ ${"%.3f".format(activeVessel.stdDensity)})"
                  ),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                  Text("Draft(m)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                  Text("Disp(MT)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                  Text("TPC", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                  Text("MTC", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                  Text("LCF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                }
                HorizontalDivider()
                sortedRows.forEach { row ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable { lookupDraftText = "%.3f".format(row.draft) }
                      .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text("%.2f".format(row.draft), style = MonoNumericStyles.ValueSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                    Text("%,.1f".format(row.displacement), style = MonoNumericStyles.ValueSmall, modifier = Modifier.weight(1.2f))
                    Text("%.2f".format(row.tpc), style = MonoNumericStyles.ValueSmall, modifier = Modifier.weight(0.8f))
                    Text("%.1f".format(row.mtc), style = MonoNumericStyles.ValueSmall, modifier = Modifier.weight(0.9f))
                    Text("%+.2f".format(row.lcf), style = MonoNumericStyles.ValueSmall, modifier = Modifier.weight(0.8f))
                  }
                  HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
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
private fun HydroMetricPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
      Text(value, style = MonoNumericStyles.ValueSmall, fontWeight = FontWeight.Bold, maxLines = 1)
    }
  }
}

/**
 * Module 4: Standalone Density Draft Change Calculator (FWA / DWA)
 */
@Composable
fun DraftChangeDirectoryScreen(
  vessels: List<Vessel>,
  surveys: List<DraftSurvey>,
  onCreatePresetVessel: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item {
        DensityDraftCalculatorContent(
          vessels = vessels,
          surveys = surveys,
          onCreatePresetVessel = onCreatePresetVessel,
          onShowMessage = onShowMessage
        )
      }
    }
  }
}

/**
 * Module 8: A4 Survey Reports Archive Screen
 */
@Composable
fun ReportsDirectoryScreen(
  surveysState: UiState<List<DraftSurvey>>,
  onOpenReport: (String) -> Unit,
  onOpenSurveysList: () -> Unit,
  modifier: Modifier = Modifier
) {
  val surveys = (surveysState as? UiState.Success)?.data ?: emptyList()

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (surveys.isEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                Icons.Filled.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
              )
              Text(
                text = tr("Chưa có báo cáo giám định nào", "No Draft Survey Reports Yet"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = tr(
                  "Tạo và lưu một hồ sơ giám định mớn nước để xem và in báo cáo chuẩn 1 trang A4.",
                  "Create and save a draft survey to view, print, and share its single-page A4 report."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Button(onClick = onOpenSurveysList) {
                Icon(Icons.Filled.Assessment, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Đi tới Giám Định Mớn Nước", "Go to Draft Surveys"))
              }
            }
          }
        }
      } else {
        item {
          Text(
            text = tr(
              "Chọn hồ sơ để xem, in PDF 1 trang A4 hoặc chia sẻ báo cáo (${surveys.size} hồ sơ):",
              "Select a survey to preview, print 1-page A4 PDF, or share (${surveys.size} records):"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        items(surveys, key = { it.id }) { survey ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onOpenReport(survey.id) }
              .testTag("report_dir_item_${survey.id}")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(44.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Description, null, tint = MaterialTheme.colorScheme.primary)
                  }
                }
                Column {
                  Text(
                    text = survey.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  val typeLabel = if (survey.surveyTypeEnum == com.example.model.SurveyType.LOADING) tr("Xếp hàng", "Loading") else tr("Dỡ hàng", "Discharging")
                  Text(
                    text = "${survey.vesselName} • $typeLabel • ${if (survey.statusEnum == SurveyStatus.COMPLETED) tr("Hoàn thành", "Completed") else tr("Đang lập", "Draft")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
              Spacer(Modifier.width(8.dp))
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = if (survey.hasFinalStage) "${"%,.1f".format(survey.cargoWeight)} MT" else "—",
                  style = MonoNumericStyles.ValueMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.secondary
                )
                Text(
                  text = tr("Mở A4", "Open A4"),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }
        }
      }
    }
  }
}
