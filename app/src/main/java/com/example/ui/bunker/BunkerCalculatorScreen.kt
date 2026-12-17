package com.example.ui.bunker

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BunkerCalculator
import com.example.domain.BunkerVoyageSummary
import com.example.model.BunkerLeg
import com.example.model.BunkerLoadCondition
import com.example.model.BunkerVoyagePlan
import com.example.model.DieselOilGrade
import com.example.model.FuelOilGrade
import com.example.ui.components.clearOnFocus
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

private val BkPanelBg = Color(0xFF0F172A)
private val BkPanelBorder = Color(0xFF233852)
private val BkInputBg = Color(0xFF1E293B)
private val BkYellowField = Color(0xFFFEF08A)
private val BkGold = Color(0xFFFACC15)
private val BkCyan = Color(0xFF38BDF8)
private val BkGreenBtn = Color(0xFF22C55E)
private val BkRedAlert = Color(0xFFF87171)
private val BkMutedLight = Color(0xFFCBD5E1)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BunkerCalculatorScreen(
  savedVoyages: List<BunkerVoyagePlan>,
  onSaveVoyage: (BunkerVoyagePlan) -> Unit,
  onDeleteVoyage: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val lang = LocalAppLanguage.current

  var activeTab by rememberSaveable { mutableIntStateOf(0) }
  var plan by remember { mutableStateOf(BunkerVoyagePlan()) }
  var showHelpDialog by remember { mutableStateOf(false) }
  var showClearConfirm by remember { mutableStateOf(false) }
  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }
  var pendingDateMillis by remember { mutableStateOf<Long?>(null) }

  val summary = remember(plan) { BunkerCalculator.calculate(plan) }

  Column(modifier = modifier.fillMaxSize()) {
    PrimaryTabRow(selectedTabIndex = activeTab) {
      Tab(
        selected = activeTab == 0,
        onClick = { activeTab = 0 },
        icon = { Icon(Icons.Filled.LocalGasStation, contentDescription = null) },
        text = { Text(tr("Tính Bunker", "Bunker Sheet"), fontWeight = FontWeight.Bold) },
        modifier = Modifier.testTag("bunker_tab_calc")
      )
      Tab(
        selected = activeTab == 1,
        onClick = { activeTab = 1 },
        icon = { Icon(Icons.Filled.History, contentDescription = null) },
        text = { Text(tr("Đã lưu (${savedVoyages.size})", "Saved (${savedVoyages.size})"), fontWeight = FontWeight.Bold) },
        modifier = Modifier.testTag("bunker_tab_saved")
      )
    }

    if (activeTab == 0) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
      ) {
        LazyColumn(
          modifier = Modifier
            .widthIn(max = 1140.dp)
            .fillMaxSize(),
          contentPadding = PaddingValues(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Header strip with Sample Excel button & Help
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "BUNKER & FW CONSUMPTION",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.primary
                )
                Text(
                  text = tr(
                    "Bảng tính Sea Passage (Non-ECA / ECA), Port, R.O.B., Supply & FW",
                    "Sea Passage (Non-ECA / ECA), Port, R.O.B., Supply & FW sheet"
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedButton(
                  onClick = {
                    plan = BunkerVoyagePlan.sampleExcelVoyage().copy(
                      startTimeMillis = plan.startTimeMillis
                    )
                    onShowMessage(str(lang, "Đã nạp dữ liệu mẫu Excel (NOON → Fangcheng)", "Loaded Excel sample voyage"))
                  },
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("bunker_sample_btn")
                ) {
                  Text(tr("Mẫu Excel", "Sample"), fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                }
                OutlinedButton(
                  onClick = { showHelpDialog = true },
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("bunker_help_btn")
                ) {
                  Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Help", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
              }
            }
          }

          // Voyage Title
          item {
            OutlinedTextField(
              value = plan.title,
              onValueChange = { plan = plan.copy(title = it) },
              label = { Text(tr("Tên chuyến đi / Số hiệu (tùy chọn)", "Voyage Name / Ref (optional)")) },
              placeholder = { Text(tr("VD: NOON → Indo → Limit 10 → Fangcheng", "e.g. NOON → Indo → Fangcheng")) },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("bunker_voyage_title_input")
            )
          }

          // Compact Default Rates + Start ROB/FW Card
          item {
            VoyageDefaultsCard(
              plan = plan,
              onPlanChange = { plan = it },
              onOpenDatePicker = { showDatePicker = true },
              modifier = Modifier.fillMaxWidth()
            )
          }

          // Main Excel-style Multi-Column Spreadsheet Table
          item {
            BunkerVoyageTableCard(
              summary = summary,
              onUpdatePlan = { updatedPlan -> plan = updatedPlan },
              onAddRow = {
                plan = plan.copy(legs = plan.legs + BunkerLeg())
              },
              onInsertRowAbove = { idx ->
                val mutable = plan.legs.toMutableList()
                mutable.add(idx.coerceIn(0, mutable.size), BunkerLeg())
                plan = plan.copy(legs = mutable)
              },
              onInsertRowBelow = { idx ->
                val mutable = plan.legs.toMutableList()
                mutable.add((idx + 1).coerceIn(0, mutable.size), BunkerLeg())
                plan = plan.copy(legs = mutable)
              },
              onDeleteRow = { idx ->
                val mutable = plan.legs.toMutableList()
                if (mutable.size > 1 && idx in mutable.indices) {
                  mutable.removeAt(idx)
                  plan = plan.copy(legs = mutable)
                }
              }
            )
          }

          // Action buttons: Generate PDF, Clear, Save
          item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Button(
                  onClick = { BunkerReportExporter.printOrExportPdf(context, summary, lang) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = BkGreenBtn,
                    contentColor = Color(0xFF052E16)
                  ),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("bunker_generate_pdf_btn")
                ) {
                  Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Generate PDF", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }

                OutlinedButton(
                  onClick = { showClearConfirm = true },
                  border = BorderStroke(1.3.dp, BkRedAlert),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("bunker_clear_btn")
                ) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = BkRedAlert, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Clear", color = BkRedAlert, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
              }

              Button(
                onClick = {
                  val activePorts = plan.legs.map { it.portOrPoint.trim() }.filter { it.isNotEmpty() }
                  val autoTitle = plan.title.trim().ifBlank {
                    when {
                      activePorts.size >= 2 -> "${activePorts.first()} → ${activePorts.last()}"
                      activePorts.size == 1 -> activePorts.first()
                      else -> "Bunker ${SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())}"
                    }
                  }
                  onSaveVoyage(plan.copy(title = autoTitle))
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("bunker_save_btn")
              ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  text = if (plan.id.isBlank()) tr("Lưu bảng tính Bunker", "Save Bunker Sheet")
                  else tr("Cập nhật bảng tính đã lưu", "Update Saved Sheet"),
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }

          item { Spacer(Modifier.height(16.dp)) }
        }
      }
    } else {
      SavedBunkerVoyagesList(
        savedVoyages = savedVoyages,
        onLoadVoyage = { loaded ->
          plan = loaded
          activeTab = 0
        },
        onDeleteVoyage = onDeleteVoyage
      )
    }
  }

  // Date Picker
  if (showDatePicker) {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      val localCal = Calendar.getInstance().apply { timeInMillis = plan.startTimeMillis }
      set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = utcCal.timeInMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pendingDateMillis = datePickerState.selectedDateMillis ?: utcCal.timeInMillis
            showDatePicker = false
            showTimePicker = true
          }
        ) { Text(tr("Chọn giờ →", "Next: Time →")) }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text(tr("Hủy", "Cancel")) }
      }
    ) {
      DatePicker(state = datePickerState)
    }
  }

  // Time Picker
  if (showTimePicker) {
    val localCal = remember(plan.startTimeMillis) {
      Calendar.getInstance().apply { timeInMillis = plan.startTimeMillis }
    }
    val timePickerState = rememberTimePickerState(
      initialHour = localCal.get(Calendar.HOUR_OF_DAY),
      initialMinute = localCal.get(Calendar.MINUTE),
      is24Hour = true
    )
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      title = { Text(tr("Chọn giờ bắt đầu", "Select Start Time")) },
      text = {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          TimePicker(state = timePickerState)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val utcSelected = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
              timeInMillis = pendingDateMillis ?: plan.startTimeMillis
            }
            val combinedLocal = Calendar.getInstance().apply {
              set(Calendar.YEAR, utcSelected.get(Calendar.YEAR))
              set(Calendar.MONTH, utcSelected.get(Calendar.MONTH))
              set(Calendar.DAY_OF_MONTH, utcSelected.get(Calendar.DAY_OF_MONTH))
              set(Calendar.HOUR_OF_DAY, timePickerState.hour)
              set(Calendar.MINUTE, timePickerState.minute)
              set(Calendar.SECOND, 0)
              set(Calendar.MILLISECOND, 0)
            }
            plan = plan.copy(startTimeMillis = combinedLocal.timeInMillis)
            showTimePicker = false
          }
        ) { Text(tr("Xác nhận", "Confirm")) }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text(tr("Xóa trắng bảng tính?", "Reset all inputs?")) },
      text = {
        Text(
          tr(
            "Toàn bộ số liệu trong bảng và ROB ban đầu sẽ được đặt lại.",
            "All table entries and starting ROB values will be cleared."
          )
        )
      },
      confirmButton = {
        Button(
          onClick = {
            plan = BunkerVoyagePlan(
              foGrade = plan.foGrade,
              doGrade = plan.doGrade,
              startTimeMillis = System.currentTimeMillis()
            )
            showClearConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) { Text("Clear") }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }

  if (showHelpDialog) {
    AlertDialog(
      onDismissRequest = { showHelpDialog = false },
      title = { Text("Hướng dẫn bảng Bunker & FW", fontWeight = FontWeight.ExtraBold) },
      text = {
        Text(
          text = tr(
            "• Dòng 1 (NOON / Cảng đầu): Nhập trực tiếp ARRIVAL ROB (FO, DO), Hours in Port và FW ARR.\n" +
              "• Các dòng tiếp theo (Cảng đến): Nhập quãng đường Non-ECA & ECA (NM), chọn Laden / Ballast để cột Ave. Spd., Sea FO/d và Sea DO/d tự nhảy theo định mức Ballast hoặc Laden → tự tính Steam Time, F.O. và D.O.\n" +
              "• PORT CONSUMPTIONS: Nhập Hours in Port & định mức FO/DO per day → tự tính tổng tiêu thụ tại cảng.\n" +
              "• R.O.B.: ARRIVAL = Departure trước − tiêu thụ trên biển; DEPARTURE = Arrival − tiêu thụ tại cảng + SUPPLY.\n" +
              "• FW (Nước ngọt): Có 2 cột Sea FW (tiêu thụ trên biển = Steam Days × Sea FW/ngày) và Port FW (tiêu thụ trong cầu = Hours in Port / 24 × Port FW/ngày), cùng cột nhận nước SUPPLY FW.",
              "• Row 1 (NOON / Origin): Enter starting ARRIVAL ROB (FO/DO), Hours in Port, and initial FW ARR.\n" +
              "• Subsequent rows: Enter Non-ECA & ECA distances (NM), choose Laden / Ballast so Ave. Spd., Sea FO/d, and Sea DO/d automatically apply your Ballast or Laden profile. ECA leg main-engine FO automatically switches to D.O.\n" +
              "• PORT CONSUMPTIONS: Enter Hours in Port and FO/DO/FW per-day rates.\n" +
              "• R.O.B.: ARRIVAL = Previous Departure − Sea Consumption; DEPARTURE = Arrival − Port Consumption + SUPPLY.\n" +
              "• FW: Sea FW = Steam Days × Sea FW/day; Port FW = (Hours in Port / 24) × Port FW/day."
          ),
          style = MaterialTheme.typography.bodySmall
        )
      },
      confirmButton = {
        Button(onClick = { showHelpDialog = false }) { Text(tr("Đóng", "OK")) }
      }
    )
  }
}

@Composable
private fun VoyageDefaultsCard(
  plan: BunkerVoyagePlan,
  onPlanChange: (BunkerVoyagePlan) -> Unit,
  onOpenDatePicker: () -> Unit,
  modifier: Modifier = Modifier
) {
  var showFoMenu by remember { mutableStateOf(false) }
  var showDoMenu by remember { mutableStateOf(false) }

  val startFormatted = remember(plan.startTimeMillis) {
    SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.ENGLISH).format(Date(plan.startTimeMillis))
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = BkPanelBg,
    border = BorderStroke(1.dp, BkPanelBorder),
    modifier = modifier.testTag("bunker_defaults_card")
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = tr("BỐ TRÍ ĐỊNH MỨC TIÊU THỤ & R.O.B.", "BUNKER CONSUMPTION DEFAULTS & ROB"),
          color = BkGold,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 0.7.sp,
          modifier = Modifier.weight(1f)
        )

        // Grade selectors
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Box {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = BkInputBg,
              border = BorderStroke(1.dp, BkPanelBorder),
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { showFoMenu = true }
                .testTag("bunker_fo_grade_btn")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("FO: ${plan.foGrade}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Filled.ArrowDropDown, null, tint = BkMutedLight, modifier = Modifier.size(14.dp))
              }
            }
            DropdownMenu(expanded = showFoMenu, onDismissRequest = { showFoMenu = false }) {
              FuelOilGrade.entries.forEach { g ->
                DropdownMenuItem(
                  text = { Text(g.code, fontWeight = FontWeight.Bold) },
                  onClick = { showFoMenu = false; onPlanChange(plan.copy(foGrade = g.code)) }
                )
              }
            }
          }

          Box {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = BkInputBg,
              border = BorderStroke(1.dp, BkPanelBorder),
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { showDoMenu = true }
                .testTag("bunker_do_grade_btn")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("DO: ${plan.doGrade}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Filled.ArrowDropDown, null, tint = BkMutedLight, modifier = Modifier.size(14.dp))
              }
            }
            DropdownMenu(expanded = showDoMenu, onDismissRequest = { showDoMenu = false }) {
              DieselOilGrade.entries.forEach { g ->
                DropdownMenuItem(
                  text = { Text(g.code, fontWeight = FontWeight.Bold) },
                  onClick = { showDoMenu = false; onPlanChange(plan.copy(doGrade = g.code)) }
                )
              }
            }
          }
        }
      }

      // Section 1: Start ROB & Departure Time
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF152033),
        border = BorderStroke(1.dp, BkPanelBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = tr("ĐẦU CHUYẾN & THỜI GIAN KHỞI HÀNH", "START R.O.B. & DEPARTURE TIME"),
            color = BkMutedLight,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            CompactParamBox(
              label = "Start ${plan.foGrade}",
              value = plan.startRobFoMt,
              decimals = 2,
              onCommit = { onPlanChange(plan.copy(startRobFoMt = it)) },
              modifier = Modifier.weight(1f),
              testTag = "bunker_start_rob_fo_input"
            )
            CompactParamBox(
              label = "Start ${plan.doGrade}",
              value = plan.startRobDoMt,
              decimals = 2,
              onCommit = { onPlanChange(plan.copy(startRobDoMt = it)) },
              modifier = Modifier.weight(1f),
              testTag = "bunker_start_rob_do_input"
            )
            CompactParamBox(
              label = "Start FW (MT)",
              value = plan.startFwMt,
              decimals = 1,
              onCommit = { fw ->
                val mutable = plan.legs.toMutableList()
                if (mutable.isNotEmpty()) {
                  mutable[0] = mutable[0].copy(fwArrMt = fw)
                }
                onPlanChange(plan.copy(startFwMt = fw, legs = mutable))
              },
              modifier = Modifier.weight(1f),
              testTag = "bunker_start_fw_input"
            )
          }

          Surface(
            shape = RoundedCornerShape(8.dp),
            color = BkInputBg,
            border = BorderStroke(1.dp, BkPanelBorder),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 40.dp)
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onOpenDatePicker)
              .testTag("bunker_start_time_btn")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "${tr("Khởi hành", "Start")}: $startFormatted",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
              )
              Icon(
                Icons.Filled.CalendarMonth,
                contentDescription = tr("Chọn ngày giờ", "Select date & time"),
                tint = BkCyan,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      // Section 2: At-Sea Consumption by Load Condition (BALLAST vs LADEN)
      @Composable
      fun BallastConditionCard(cardMod: Modifier) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFF13223D),
          border = BorderStroke(1.dp, BkCyan.copy(alpha = 0.45f)),
          modifier = cardMod
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = BkCyan.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, BkCyan.copy(alpha = 0.5f))
              ) {
                Text(
                  text = "BALLAST",
                  color = BkCyan,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
              }
              Text(
                text = tr("Chạy không hàng (At Sea)", "Ballast Passage"),
                color = BkMutedLight,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              CompactParamBox(
                label = tr("Tốc độ (kn)", "Speed (kn)"),
                value = plan.ballastSpeedKn,
                decimals = 2,
                onCommit = { spd ->
                  val updatedLegs = plan.legs.mapIndexed { idx, leg ->
                    if (idx > 0 && leg.loadCondition == BunkerLoadCondition.BALLAST) {
                      leg.copy(avgSpeedKn = spd)
                    } else leg
                  }
                  onPlanChange(plan.copy(ballastSpeedKn = spd, legs = updatedLegs))
                },
                modifier = Modifier.weight(1f),
                testTag = "bunker_ballast_speed_input"
              )
              CompactParamBox(
                label = "Sea ${plan.foGrade}/d",
                value = plan.ballastSeaFoPerDay,
                decimals = 2,
                onCommit = { fo ->
                  val updatedLegs = plan.legs.mapIndexed { idx, leg ->
                    if (idx > 0 && leg.loadCondition == BunkerLoadCondition.BALLAST) {
                      leg.copy(seaFoPerDay = fo)
                    } else leg
                  }
                  onPlanChange(plan.copy(ballastSeaFoPerDay = fo, legs = updatedLegs))
                },
                modifier = Modifier.weight(1f),
                testTag = "bunker_ballast_fo_input"
              )
              CompactParamBox(
                label = "Sea ${plan.doGrade}/d",
                value = plan.ballastSeaDoPerDay,
                decimals = 2,
                onCommit = { doRate ->
                  val updatedLegs = plan.legs.mapIndexed { idx, leg ->
                    if (idx > 0 && leg.loadCondition == BunkerLoadCondition.BALLAST) {
                      leg.copy(seaDoPerDay = doRate)
                    } else leg
                  }
                  onPlanChange(plan.copy(ballastSeaDoPerDay = doRate, legs = updatedLegs))
                },
                modifier = Modifier.weight(1f),
                testTag = "bunker_ballast_do_input"
              )
            }
          }
        }
      }

      @Composable
      fun LadenConditionCard(cardMod: Modifier) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFF0A261B),
          border = BorderStroke(1.dp, BkGreenBtn.copy(alpha = 0.45f)),
          modifier = cardMod
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = BkGreenBtn.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, BkGreenBtn.copy(alpha = 0.5f))
              ) {
                Text(
                  text = "LADEN",
                  color = Color(0xFF4ADE80),
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
              }
              Text(
                text = tr("Chạy chở hàng (At Sea)", "Laden Passage"),
                color = BkMutedLight,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              CompactParamBox(
                label = tr("Tốc độ (kn)", "Speed (kn)"),
                value = plan.ladenSpeedKn,
                decimals = 2,
                onCommit = { spd ->
                  val updatedLegs = plan.legs.mapIndexed { idx, leg ->
                    if (idx > 0 && leg.loadCondition == BunkerLoadCondition.LADEN) {
                      leg.copy(avgSpeedKn = spd)
                    } else leg
                  }
                  onPlanChange(plan.copy(ladenSpeedKn = spd, legs = updatedLegs))
                },
                modifier = Modifier.weight(1f),
                testTag = "bunker_laden_speed_input"
              )
              CompactParamBox(
                label = "Sea ${plan.foGrade}/d",
                value = plan.ladenSeaFoPerDay,
                decimals = 2,
                onCommit = { fo ->
                  val updatedLegs = plan.legs.mapIndexed { idx, leg ->
                    if (idx > 0 && leg.loadCondition == BunkerLoadCondition.LADEN) {
                      leg.copy(seaFoPerDay = fo)
                    } else leg
                  }
                  onPlanChange(plan.copy(ladenSeaFoPerDay = fo, legs = updatedLegs))
                },
                modifier = Modifier.weight(1f),
                testTag = "bunker_laden_fo_input"
              )
              CompactParamBox(
                label = "Sea ${plan.doGrade}/d",
                value = plan.ladenSeaDoPerDay,
                decimals = 2,
                onCommit = { doRate ->
                  val updatedLegs = plan.legs.mapIndexed { idx, leg ->
                    if (idx > 0 && leg.loadCondition == BunkerLoadCondition.LADEN) {
                      leg.copy(seaDoPerDay = doRate)
                    } else leg
                  }
                  onPlanChange(plan.copy(ladenSeaDoPerDay = doRate, legs = updatedLegs))
                },
                modifier = Modifier.weight(1f),
                testTag = "bunker_laden_do_input"
              )
            }
          }
        }
      }

      @Composable
      fun PortAndFwCard(cardMod: Modifier, wideMode: Boolean) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFF1A2234),
          border = BorderStroke(1.dp, BkPanelBorder),
          modifier = cardMod
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = tr("TRONG CẦU & NƯỚC NGỌT (PORT & FW)", "AT PORT & FRESH WATER"),
              color = BkGold,
              fontSize = 10.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.6.sp
            )
            if (wideMode) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                CompactParamBox(
                  label = "Port ${plan.foGrade}/d",
                  value = plan.portFoPerDay,
                  decimals = 2,
                  onCommit = { onPlanChange(plan.copy(portFoPerDay = it)) },
                  modifier = Modifier.weight(1f),
                  testTag = "bunker_port_fo_input"
                )
                CompactParamBox(
                  label = "Port ${plan.doGrade}/d",
                  value = plan.portDoPerDay,
                  decimals = 2,
                  onCommit = { onPlanChange(plan.copy(portDoPerDay = it)) },
                  modifier = Modifier.weight(1f),
                  testTag = "bunker_port_do_input"
                )
                CompactParamBox(
                  label = "Sea FW/d",
                  value = plan.seaFwPerDay,
                  decimals = 1,
                  onCommit = { onPlanChange(plan.copy(seaFwPerDay = it)) },
                  modifier = Modifier.weight(1f),
                  testTag = "bunker_sea_fw_input"
                )
                CompactParamBox(
                  label = "Port FW/d",
                  value = plan.portFwPerDay,
                  decimals = 1,
                  onCommit = { onPlanChange(plan.copy(portFwPerDay = it)) },
                  modifier = Modifier.weight(1f),
                  testTag = "bunker_port_fw_input"
                )
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                CompactParamBox(
                  label = "Port ${plan.foGrade}/d",
                  value = plan.portFoPerDay,
                  decimals = 2,
                  onCommit = { onPlanChange(plan.copy(portFoPerDay = it)) },
                  modifier = Modifier.weight(1f),
                  testTag = "bunker_port_fo_input"
                )
                CompactParamBox(
                  label = "Port ${plan.doGrade}/d",
                  value = plan.portDoPerDay,
                  decimals = 2,
                  onCommit = { onPlanChange(plan.copy(portDoPerDay = it)) },
                  modifier = Modifier.weight(1f),
                  testTag = "bunker_port_do_input"
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                CompactParamBox(
                  label = "Sea FW/d",
                  value = plan.seaFwPerDay,
                  decimals = 1,
                  onCommit = { onPlanChange(plan.copy(seaFwPerDay = it)) },
                  modifier = Modifier.weight(1f),
                  testTag = "bunker_sea_fw_input"
                )
                CompactParamBox(
                  label = "Port FW/d",
                  value = plan.portFwPerDay,
                  decimals = 1,
                  onCommit = { onPlanChange(plan.copy(portFwPerDay = it)) },
                  modifier = Modifier.weight(1f),
                  testTag = "bunker_port_fw_input"
                )
              }
            }
          }
        }
      }

      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 660.dp
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (isWide) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              BallastConditionCard(Modifier.weight(1f))
              LadenConditionCard(Modifier.weight(1f))
            }
          } else {
            BallastConditionCard(Modifier.fillMaxWidth())
            LadenConditionCard(Modifier.fillMaxWidth())
          }
          PortAndFwCard(Modifier.fillMaxWidth(), wideMode = isWide)
        }
      }
    }
  }
}

@Composable
private fun CompactParamBox(
  label: String,
  value: Double,
  decimals: Int,
  onCommit: (Double) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String
) {
  var text by remember { mutableStateOf(formatFixedVal(value, decimals)) }
  LaunchedEffect(value, decimals) {
    val parsed = text.toDoubleOrNull()
    if (parsed == null || abs(parsed - value) > 1e-4) {
      if (text.isNotEmpty() || value != 0.0) {
        text = formatFixedVal(value, decimals)
      }
    }
  }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(
      text = label,
      color = BkMutedLight,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 38.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(BkYellowField)
        .padding(horizontal = 6.dp, vertical = 7.dp),
      contentAlignment = Alignment.Center
    ) {
      BasicTextField(
        value = text,
        onValueChange = { raw ->
          val norm = raw.replace(',', '.')
          if (norm.isEmpty() || norm.matches(Regex("^\\d*(\\.\\d*)?$"))) {
            text = norm
            onCommit(norm.toDoubleOrNull() ?: 0.0)
          }
        },
        singleLine = true,
        textStyle = TextStyle(
          color = Color(0xFF0F172A),
          fontSize = 13.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace,
          textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(Color(0xFF0F172A)),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
          .fillMaxWidth()
          .clearOnFocus(text) { text = "" }
          .testTag(testTag)
      )
    }
  }
}

@Composable
private fun SavedBunkerVoyagesList(
  savedVoyages: List<BunkerVoyagePlan>,
  onLoadVoyage: (BunkerVoyagePlan) -> Unit,
  onDeleteVoyage: (String) -> Unit
) {
  var itemToDelete by remember { mutableStateOf<BunkerVoyagePlan?>(null) }
  val dtFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

  if (savedVoyages.isEmpty()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      contentAlignment = Alignment.Center
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(Icons.Filled.LocalGasStation, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
        Text(
          text = tr("Chưa có bảng tính Bunker nào được lưu", "No saved bunker sheets yet"),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = tr(
            "Nhập số liệu trong tab Tính Bunker rồi nhấn Lưu để mở lại sau.",
            "Enter voyage figures in Bunker Sheet tab and tap Save."
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  } else {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(savedVoyages, key = { it.id }) { saved ->
          val computed = remember(saved) { BunkerCalculator.calculate(saved) }
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onLoadVoyage(saved) }
              .testTag("saved_bunker_card_${saved.id}")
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
                    text = saved.title.ifBlank { tr("Bảng Bunker", "Bunker Sheet") },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = "${"%.0f".format(Locale.US, computed.totalDistanceNm)} NM • ${"%.2f".format(Locale.US, computed.totalSteamDays)}d • ${dtFmt.format(Date(saved.updatedAtMillis))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                IconButton(onClick = { itemToDelete = saved }) {
                  Icon(Icons.Filled.Delete, contentDescription = tr("Xóa", "Delete"), tint = MaterialTheme.colorScheme.error)
                }
              }
              HorizontalDivider()
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Final ${saved.foGrade}: ${"%.2f".format(Locale.US, computed.finalRobFo)} MT",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (computed.finalRobFo < -1e-6) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Text(
                  text = "Final ${saved.doGrade}: ${"%.2f".format(Locale.US, computed.finalRobDo)} MT",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (computed.finalRobDo < -1e-6) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                )
              }
            }
          }
        }
      }
    }
  }

  if (itemToDelete != null) {
    AlertDialog(
      onDismissRequest = { itemToDelete = null },
      title = { Text(tr("Xóa bảng tính Bunker?", "Delete saved sheet?")) },
      text = { Text(itemToDelete?.title.orEmpty()) },
      confirmButton = {
        Button(
          onClick = {
            itemToDelete?.let { onDeleteVoyage(it.id) }
            itemToDelete = null
          }
        ) { Text(tr("Xóa", "Delete")) }
      },
      dismissButton = {
        TextButton(onClick = { itemToDelete = null }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }
}

private fun formatFixedVal(value: Double, decimals: Int): String =
  BigDecimal.valueOf(value.coerceAtLeast(0.0))
    .setScale(decimals, RoundingMode.HALF_UP)
    .toPlainString()
