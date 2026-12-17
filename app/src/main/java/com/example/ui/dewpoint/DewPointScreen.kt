package com.example.ui.dewpoint

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.example.ui.components.clearOnFocus
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.DewPointCalculationResult
import com.example.domain.DewPointCalculator
import com.example.domain.PsychrometerType
import com.example.domain.VentilationEvaluation
import com.example.model.SavedHoldVentEntry
import com.example.model.VentilationLogRecord
import com.example.model.VentilationMethod
import com.example.model.Vessel
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HoldTempRowInput(
  val holdNo: Int,
  val dryText: String = "",
  val wetText: String = ""
)

private sealed interface HoldComputedRow {
  val holdNo: Int

  data class Incomplete(override val holdNo: Int) : HoldComputedRow
  data class Invalid(override val holdNo: Int, val reasonVi: String, val reasonEn: String) : HoldComputedRow
  data class Ready(
    override val holdNo: Int,
    val evaluation: VentilationEvaluation,
    val method: VentilationMethod
  ) : HoldComputedRow
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DewPointScreen(
  vessels: List<Vessel> = emptyList(),
  savedLogs: List<VentilationLogRecord> = emptyList(),
  onSaveLog: (VentilationLogRecord) -> Unit = {},
  onDeleteLog: (String) -> Unit = {},
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val language = LocalAppLanguage.current
  val clipboard = LocalClipboardManager.current

  var activeTab by rememberSaveable { mutableIntStateOf(0) }
  var holdCount by rememberSaveable { mutableIntStateOf(5) }
  var logTimeText by rememberSaveable { mutableStateOf(currentWatchTimeStr()) }
  var vesselName by rememberSaveable { mutableStateOf(vessels.firstOrNull()?.name ?: "") }
  var cargoName by rememberSaveable { mutableStateOf("") }
  var outsideDryText by rememberSaveable { mutableStateOf("21.0") }
  var outsideWetText by rememberSaveable { mutableStateOf("17.5") }
  var psychrometerName by rememberSaveable { mutableStateOf(PsychrometerType.ASPIRATED_WHIRLING.name) }

  val holdInputs = remember {
    mutableStateListOf(
      HoldTempRowInput(1, "28.0", "24.5"),
      HoldTempRowInput(2, "27.5", "24.0"),
      HoldTempRowInput(3, "23.5", "20.5"),
      HoldTempRowInput(4, "20.0", "15.0"),
      HoldTempRowInput(5, "26.0", "22.5"),
      HoldTempRowInput(6),
      HoldTempRowInput(7),
      HoldTempRowInput(8),
      HoldTempRowInput(9),
    )
  }

  val psychrometerType = remember(psychrometerName) {
    PsychrometerType.entries.firstOrNull { it.name == psychrometerName }
      ?: PsychrometerType.ASPIRATED_WHIRLING
  }

  val outsideDry = outsideDryText.replace(',', '.').toDoubleOrNull()
  val outsideWet = outsideWetText.replace(',', '.').toDoubleOrNull()
  val outsideAir = remember(outsideDry, outsideWet, psychrometerType) {
    if (outsideDry != null && outsideWet != null) {
      DewPointCalculator.computePsychrometrics(outsideDry, outsideWet, psychrometerType)
    } else null
  }
  val outsideInvalid = outsideDry != null && outsideWet != null && outsideWet > outsideDry

  val computedRows: List<HoldComputedRow> = remember(
    holdCount,
    holdInputs.toList(),
    outsideDry,
    outsideWet,
    outsideInvalid,
    psychrometerType
  ) {
    (0 until holdCount).map { idx ->
      val input = holdInputs[idx]
      val dry = input.dryText.replace(',', '.').toDoubleOrNull()
      val wet = input.wetText.replace(',', '.').toDoubleOrNull()

      when {
        dry == null || wet == null || outsideDry == null || outsideWet == null || outsideInvalid ->
          HoldComputedRow.Incomplete(input.holdNo)
        else -> {
          when (
            val eval = DewPointCalculator.evaluateVentilation(
              holdDryC = dry,
              holdWetC = wet,
              outsideDryC = outsideDry,
              outsideWetC = outsideWet,
              explicitCargoTempC = null,
              psychrometerType = psychrometerType
            )
          ) {
            is DewPointCalculationResult.Error ->
              HoldComputedRow.Invalid(input.holdNo, eval.messageVi, eval.messageEn)
            is DewPointCalculationResult.Success ->
              HoldComputedRow.Ready(
                holdNo = input.holdNo,
                evaluation = eval.evaluation,
                method = DewPointCalculator.determineVentilationMethod(eval.evaluation)
              )
          }
        }
      }
    }
  }

  val readyRows = computedRows.filterIsInstance<HoldComputedRow.Ready>()

  fun buildCurrentRecord(): VentilationLogRecord? {
    val out = outsideAir ?: return null
    if (readyRows.isEmpty()) return null
    val entries = readyRows.map { row ->
      SavedHoldVentEntry(
        holdNo = row.holdNo,
        dryBulbC = row.evaluation.holdAir.dryBulbC,
        wetBulbC = row.evaluation.holdAir.wetBulbC,
        cargoTempC = null,
        dewPointC = row.evaluation.holdAir.dewPointC,
        relativeHumidityPct = row.evaluation.holdAir.relativeHumidityPct,
        dewPointDiffC = row.evaluation.dewPointDiffC,
        threeDegreeDiffC = row.evaluation.threeDegreeDiffC,
        methodCode = row.method.code,
        cargoSweatRisk = row.evaluation.cargoSweatRisk,
        shipSweatRisk = row.evaluation.shipSweatRisk
      )
    }
    return VentilationLogRecord(
      id = "",
      logTimeText = logTimeText.ifBlank { currentWatchTimeStr() },
      vesselName = vesselName,
      cargoName = cargoName,
      holdCount = holdCount,
      psychrometerType = psychrometerType.name,
      outsideDryC = out.dryBulbC,
      outsideWetC = out.wetBulbC,
      outsideDewPointC = out.dewPointC,
      outsideRhPct = out.relativeHumidityPct,
      holdEntries = entries
    )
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
        text = { Text(tr("Bảng 5–9 Hầm", "5–9 Holds Table")) },
        icon = { Icon(Icons.Filled.TableChart, null, modifier = Modifier.size(18.dp)) },
        modifier = Modifier.testTag("dewpoint_tab_table")
      )
      Tab(
        selected = activeTab == 1,
        onClick = { activeTab = 1 },
        text = { Text(tr("Bảng đã lưu (${savedLogs.size})", "Saved Log (${savedLogs.size})")) },
        icon = { Icon(Icons.Filled.History, null, modifier = Modifier.size(18.dp)) },
        modifier = Modifier.testTag("dewpoint_tab_history")
      )
    }

    if (activeTab == 1) {
      DewPointSavedHistoryTab(
        savedLogs = savedLogs,
        onLoadRecord = { rec ->
          holdCount = rec.holdCount.coerceIn(5, 9)
          logTimeText = rec.logTimeText
          vesselName = rec.vesselName
          cargoName = rec.cargoName
          outsideDryText = fmtDec(rec.outsideDryC)
          outsideWetText = fmtDec(rec.outsideWetC)
          psychrometerName = rec.psychrometerType
          val map = rec.holdEntries.associateBy { it.holdNo }
          for (i in 0 until 9) {
            val e = map[i + 1]
            holdInputs[i] = if (e != null) {
              HoldTempRowInput(
                holdNo = i + 1,
                dryText = fmtDec(e.dryBulbC),
                wetText = fmtDec(e.wetBulbC)
              )
            } else {
              HoldTempRowInput(i + 1)
            }
          }
          activeTab = 0
          onShowMessage(str(language, "Đã nạp dữ liệu ca đo vào bảng", "Loaded saved watch log into table"))
        },
        onDeleteRecord = onDeleteLog,
        onShowMessage = onShowMessage,
        modifier = Modifier.weight(1f)
      )
      return@Column
    }

    LazyColumn(
      modifier = Modifier
        .widthIn(max = 880.dp)
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. Watch & Outside Air Card
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
          ),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Filled.Thermostat, null, tint = MaterialTheme.colorScheme.primary)
              Text(
                text = tr(
                  "Thời gian đo & Nhiệt độ BÊN NGOÀI",
                  "Watch Time & OUTSIDE Air Readings"
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedTextField(
                value = logTimeText,
                onValueChange = { logTimeText = it },
                label = { Text(tr("Thời gian đo", "Watch Time")) },
                trailingIcon = {
                  IconButton(onClick = { logTimeText = currentWatchTimeStr() }) {
                    Icon(Icons.Filled.AccessTime, tr("Giờ hiện tại", "Now"), modifier = Modifier.size(18.dp))
                  }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("dewpoint_time_input")
              )
              OutlinedTextField(
                value = cargoName,
                onValueChange = { cargoName = it },
                label = { Text(tr("Tên hàng (tùy chọn)", "Cargo (optional)")) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("dewpoint_cargo_name_input")
              )
            }

            OutlinedTextField(
              value = vesselName,
              onValueChange = { vesselName = it },
              label = { Text(tr("Tên tàu (tùy chọn)", "Vessel Name (optional)")) },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("dewpoint_vessel_input")
            )

            if (vessels.isNotEmpty()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                vessels.take(5).forEach { v ->
                  AssistChip(
                    onClick = {
                      vesselName = v.name
                      if (v.cargoHolds.size in 5..9) {
                        holdCount = v.cargoHolds.size
                      }
                    },
                    label = {
                      Text(
                        if (v.cargoHolds.size in 5..9) "${v.name} (${v.cargoHolds.size}H)" else v.name
                      )
                    }
                  )
                }
              }
            }

            // Hold count 5..9 selector + Psychrometer selector
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = tr("Số hầm:", "Holds:"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
              )
              (5..9).forEach { count ->
                FilterChip(
                  selected = holdCount == count,
                  onClick = { holdCount = count },
                  label = { Text("$count") },
                  modifier = Modifier.testTag("dewpoint_hold_count_$count")
                )
              }
              Spacer(Modifier.width(6.dp))
              PsychrometerType.entries.forEach { type ->
                FilterChip(
                  selected = psychrometerType == type,
                  onClick = { psychrometerName = type.name },
                  label = { Text(tr(type.labelVi, type.labelEn)) }
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              OutlinedTextField(
                value = outsideDryText,
                onValueChange = { outsideDryText = it },
                label = { Text(tr("Khô Bên ngoài (°C)", "Outside Dry (°C)")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .clearOnFocus(outsideDryText) { outsideDryText = "" }
                  .testTag("dewpoint_out_dry_input")
              )
              OutlinedTextField(
                value = outsideWetText,
                onValueChange = { outsideWetText = it },
                label = { Text(tr("Ướt Bên ngoài (°C)", "Outside Wet (°C)")) },
                isError = outsideInvalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .clearOnFocus(outsideWetText) { outsideWetText = "" }
                  .testTag("dewpoint_out_wet_input")
              )
            }

            if (outsideInvalid) {
              Text(
                text = tr(
                  "Nhiệt độ ướt bên ngoài không thể lớn hơn nhiệt độ khô.",
                  "Outside wet bulb cannot exceed dry bulb."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
              )
            } else if (outsideAir != null) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "${tr("DP Ngoài", "Outside DP")}: ${fmtDec(outsideAir.dewPointC)}°C",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                  )
                  Text(
                    text = "RH: ${fmtDec(outsideAir.relativeHumidityPct)}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = "${fmtDec(outsideAir.absoluteHumidityGPerM3)} g/m³",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
        }
      }

      // 2. Quick Fill Bar
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          AssistChip(
            onClick = {
              holdCount = 5
              outsideDryText = "21.0"
              outsideWetText = "17.5"
              val sample = listOf(
                HoldTempRowInput(1, "28.0", "24.5"),
                HoldTempRowInput(2, "27.5", "24.0"),
                HoldTempRowInput(3, "23.5", "20.5"),
                HoldTempRowInput(4, "20.0", "15.0"),
                HoldTempRowInput(5, "26.0", "22.5"),
              )
              sample.forEachIndexed { i, item -> holdInputs[i] = item }
            },
            label = { Text(tr("Mẫu 5 hầm", "Sample 5 Holds")) },
            modifier = Modifier.testTag("dewpoint_preset_5_btn")
          )
          AssistChip(
            onClick = {
              val first = holdInputs[0]
              for (i in 1 until holdCount) {
                holdInputs[i] = holdInputs[i].copy(
                  dryText = first.dryText,
                  wetText = first.wetText
                )
              }
            },
            label = { Text(tr("Lấy CH 1 cho tất cả", "Fill CH 1 to All")) },
            modifier = Modifier.testTag("dewpoint_copy_ch1_btn")
          )
          AssistChip(
            onClick = {
              for (i in 0 until 9) {
                holdInputs[i] = HoldTempRowInput(i + 1)
              }
            },
            leadingIcon = { Icon(Icons.Filled.DeleteSweep, null, modifier = Modifier.size(16.dp)) },
            label = { Text(tr("Xóa số hầm", "Clear Holds")) },
            modifier = Modifier.testTag("dewpoint_clear_btn")
          )
        }
      }

      // 3. Multi-Hold Input & Comparison Table (5..9 Holds)
      item {
        val tableScroll = rememberScrollState()
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(tableScroll)
          ) {
            // Header Row
            Row(
              modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                .padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              TableColHeader(tr("Hầm", "Hold"), 50.dp)
              TableColHeader(tr("Khô (°C)", "Dry °C"), 82.dp)
              TableColHeader(tr("Ướt (°C)", "Wet °C"), 82.dp)
              TableColHeader(tr("Phương pháp thông gió", "Ventilation Method"), 196.dp)
              TableColHeader(tr("DP / RH", "DP / RH"), 84.dp)
              TableColHeader(tr("ΔDP (H-O)", "ΔDP (H-O)"), 74.dp)
              TableColHeader(tr("Δ3°C (H-O)", "Δ3°C (H-O)"), 76.dp)
            }

            (0 until holdCount).forEach { idx ->
              val input = holdInputs[idx]
              val computed = computedRows[idx]
              val rowBg = if (idx % 2 == 0) {
                MaterialTheme.colorScheme.surface
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
              }

              Row(
                modifier = Modifier
                  .background(rowBg)
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "CH ${input.holdNo}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.width(50.dp)
                )

                CompactTableNumberField(
                  value = input.dryText,
                  onValueChange = { holdInputs[idx] = input.copy(dryText = it) },
                  placeholder = "28.0",
                  width = 82.dp,
                  tag = "dewpoint_hold_dry_${input.holdNo}"
                )

                CompactTableNumberField(
                  value = input.wetText,
                  onValueChange = { holdInputs[idx] = input.copy(wetText = it) },
                  placeholder = "24.5",
                  isError = computed is HoldComputedRow.Invalid,
                  width = 82.dp,
                  tag = "dewpoint_hold_wet_${input.holdNo}"
                )

                when (computed) {
                  is HoldComputedRow.Incomplete -> {
                    Text(
                      text = "—",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.width(196.dp + 84.dp + 74.dp + 76.dp)
                    )
                  }

                  is HoldComputedRow.Invalid -> {
                    Row(
                      modifier = Modifier.width(196.dp + 84.dp + 74.dp + 76.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                      Text(
                        text = tr(computed.reasonVi, computed.reasonEn),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2
                      )
                    }
                  }

                  is HoldComputedRow.Ready -> {
                    val ev = computed.evaluation
                    val (bg, fg) = methodColors(computed.method)

                    // 4th column: Ventilation Method badge + sweat tag
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = bg,
                      border = BorderStroke(0.8.dp, fg.copy(alpha = 0.4f)),
                      modifier = Modifier
                        .width(196.dp)
                        .padding(end = 6.dp)
                    ) {
                      Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text(
                          text = tr(computed.method.shortVi, computed.method.shortEn),
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.ExtraBold,
                          color = fg,
                          maxLines = 1
                        )
                        val noteText = when {
                          ev.cargoSweatRisk -> tr("Nguy cơ Mồ hôi hàng!", "Cargo Sweat Risk!")
                          ev.shipSweatRisk && computed.method != VentilationMethod.KEEP_SEALED_NO_VENT ->
                            tr("Xả mồ hôi tàu bề mặt", "Sweep Ship Sweat")
                          ev.shipSweatRisk -> tr("Theo dõi Mồ hôi tàu", "Watch Ship Sweat")
                          else -> tr(computed.method.labelVi, computed.method.labelEn)
                        }
                        Text(
                          text = noteText,
                          style = MaterialTheme.typography.labelSmall,
                          color = Color(0xFF212121),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }

                    // DP & RH
                    Column(modifier = Modifier.width(84.dp).padding(end = 6.dp)) {
                      Text(
                        text = "${fmtDec(ev.holdAir.dewPointC)}°C",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                      )
                      Text(
                        text = "${fmtDec(ev.holdAir.relativeHumidityPct)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }

                    // Delta DP
                    Text(
                      text = "${fmtSigned(ev.dewPointDiffC)}°",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = if (ev.dewPointDiffC > 0) Color(0xFF1B5E20) else Color(0xFFB71C1C),
                      modifier = Modifier.width(74.dp).padding(end = 6.dp)
                    )

                    // Delta 3-deg
                    Text(
                      text = "${fmtSigned(ev.threeDegreeDiffC)}°",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = if (ev.threeDegreeDiffC >= 3.0) Color(0xFF1B5E20) else Color(0xFFE65100),
                      modifier = Modifier.width(76.dp).padding(end = 6.dp)
                    )
                  }
                }
              }

              if (idx < holdCount - 1) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
              }
            }
          }
        }
      }

      // 4. Quick Glance Summary by Hold (no horizontal scroll needed)
      if (readyRows.isNotEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(Icons.Filled.Air, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                  text = tr("Tóm tắt phương pháp thông gió từng hầm", "Per-Hold Ventilation Method Summary"),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
              }
              readyRows.chunked(2).forEach { pair ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  pair.forEach { row ->
                    val (bg, fg) = methodColors(row.method)
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = bg,
                      border = BorderStroke(0.8.dp, fg.copy(alpha = 0.35f)),
                      modifier = Modifier.weight(1f)
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Text(
                          text = "CH ${row.holdNo} (${fmtDec(row.evaluation.holdAir.dewPointC)}°)",
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          color = Color(0xFF212121)
                        )
                        Text(
                          text = tr(row.method.shortVi, row.method.shortEn),
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.ExtraBold,
                          color = fg
                        )
                      }
                    }
                  }
                  if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }

      // 5. Maritime Rule Legend Footer
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
          ) {
            Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
              text = tr(
                "• Quy tắc Điểm sương: DP ngoài < DP hầm; Quy tắc 3°C: T_khô hầm − T_khô ngoài ≥ 3°C.\n• Đạt cả Điểm sương & 3°C → Thông gió.\n• Chỉ đạt Điểm sương → Thông gió bề mặt thận trọng / theo dõi.\n• DP ngoài ≥ DP hầm → Đóng kín hầm, không thông gió.",
                "• Dew Point Rule: Outside DP < Hold DP; 3°C Rule: Hold Dry − Outside Dry ≥ 3°C.\n• Both Dew Point & 3°C pass → Ventilate.\n• Only Dew Point passes → Caution / surface vent.\n• Outside DP ≥ Hold DP → Seal holds, do not ventilate."
              ),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }

    // Sticky Bottom Bar: Save to Saved Table + Copy Report
    Surface(
      tonalElevation = 4.dp,
      shadowElevation = 6.dp,
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .widthIn(max = 880.dp)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          enabled = readyRows.isNotEmpty() && outsideAir != null,
          onClick = {
            val rec = buildCurrentRecord() ?: return@OutlinedButton
            clipboard.setText(AnnotatedString(formatSingleLogForClipboard(rec, language)))
            onShowMessage(str(language, "Đã sao chép bảng thông gió 5–9 hầm", "Copied multi-hold ventilation table"))
          },
          modifier = Modifier
            .weight(0.95f)
            .heightIn(min = 48.dp)
            .testTag("dewpoint_copy_log_btn")
        ) {
          Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(tr("Chép bảng", "Copy"))
        }

        Button(
          enabled = readyRows.isNotEmpty() && outsideAir != null,
          onClick = {
            val rec = buildCurrentRecord() ?: return@Button
            onSaveLog(rec)
            logTimeText = currentWatchTimeStr()
          },
          modifier = Modifier
            .weight(1.35f)
            .heightIn(min = 48.dp)
            .testTag("dewpoint_save_log_btn")
        ) {
          Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(tr("Lưu vào bảng kết quả", "Save to Log Table"))
        }
      }
    }
  }
}

@Composable
private fun TableColHeader(text: String, width: Dp) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.ExtraBold,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.width(width).padding(end = 6.dp)
  )
}

@Composable
private fun CompactTableNumberField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  width: Dp,
  tag: String,
  isError: Boolean = false
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    placeholder = { Text(placeholder, style = MaterialTheme.typography.labelSmall) },
    isError = isError,
    singleLine = true,
    textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .width(width)
      .padding(end = 6.dp)
      .clearOnFocus(value) { onValueChange("") }
      .testTag(tag)
  )
}

private fun currentWatchTimeStr(): String =
  SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())

private fun fmtDec(v: Double): String = String.format(Locale.US, "%.1f", v)

private fun fmtSigned(v: Double): String =
  if (v >= 0) "+${String.format(Locale.US, "%.1f", v)}" else String.format(Locale.US, "%.1f", v)
