package com.example.ui.airdraft

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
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
import androidx.core.content.FileProvider
import com.example.domain.AirDraftCalculator
import com.example.domain.AirDraftExcelCodec
import com.example.domain.AirDraftSurveyStage
import com.example.model.AirDraftCalculationResult
import com.example.model.AirDraftHatchInput
import com.example.model.AirDraftHatchResult
import com.example.model.AirDraftSavedRun
import com.example.model.AirDraftVesselHeights
import com.example.model.CargoHoldSpec
import com.example.model.DraftSurvey
import com.example.model.Vessel
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun AirDraftCalculatorScreen(
  vessels: List<Vessel>,
  surveys: List<DraftSurvey>,
  savedRuns: List<AirDraftSavedRun>,
  vesselHeightsMap: Map<String, AirDraftVesselHeights>,
  onSaveVesselHeights: (AirDraftVesselHeights) -> Unit,
  onSaveRun: (AirDraftSavedRun, (String) -> Unit) -> Unit,
  onDeleteRun: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val lang = LocalAppLanguage.current

  var selectedVesselId by remember(vessels) {
    mutableStateOf(vessels.firstOrNull()?.id ?: CUSTOM_VESSEL_ID)
  }
  val activeVessel = remember(vessels, selectedVesselId) {
    vessels.firstOrNull { it.id == selectedVesselId } ?: vessels.firstOrNull()
  }
  val effectiveVesselId = activeVessel?.id ?: CUSTOM_VESSEL_ID
  var customLbpText by remember { mutableStateOf("160.40") }
  val activeLbp = activeVessel?.lbp?.takeIf { it > 1.0 } ?: (customLbpText.replace(',', '.').toDoubleOrNull() ?: 160.40)
  val activeVesselName = activeVessel?.name ?: tr("TÀU TÙY CHỈNH", "CUSTOM SHIP")

  var fwdDraftText by remember { mutableStateOf("") }
  var aftDraftText by remember { mutableStateOf("") }
  var applyAllText by remember { mutableStateOf("") }
  var activeStageTag by remember { mutableStateOf("") }

  // Per-hold height text & custom hold specs for active vessel
  val hatchHeightTexts = remember { mutableStateMapOf<Int, String>() }
  val savedConfig = vesselHeightsMap[effectiveVesselId]

  val effectiveHolds: List<CargoHoldSpec> = remember(activeVessel, savedConfig, activeLbp) {
    when {
      savedConfig != null && savedConfig.customHolds.isNotEmpty() -> savedConfig.customHolds.sortedBy { it.holdNo }
      activeVessel != null && activeVessel.cargoHolds.isNotEmpty() -> activeVessel.sortedHolds()
      else -> AirDraftCalculator.defaultFallbackHolds(activeLbp)
    }
  }

  // Hydrate height text fields whenever selected vessel or stored vessel config changes
  LaunchedEffect(effectiveVesselId, savedConfig?.updatedAtMillis, effectiveHolds.size) {
    hatchHeightTexts.clear()
    val stored = savedConfig?.heightsByHoldNo.orEmpty()
    effectiveHolds.forEach { h ->
      val v = stored[h.holdNo]
      if (v != null && v > 0.0) {
        hatchHeightTexts[h.holdNo] = formatNumClean(v)
      }
    }
  }

  val fwdDraftVal = fwdDraftText.replace(',', '.').toDoubleOrNull()
  val aftDraftVal = aftDraftText.replace(',', '.').toDoubleOrNull()

  val calculationResult: AirDraftCalculationResult = remember(
    activeVesselName,
    activeLbp,
    fwdDraftVal,
    aftDraftVal,
    effectiveHolds,
    hatchHeightTexts.toMap()
  ) {
    val inputs = effectiveHolds.map { h ->
      AirDraftHatchInput(
        holdNo = h.holdNo,
        name = h.name.ifBlank { "Hatch ${h.holdNo}" },
        lcgMeters = h.lcgMeters,
        keelToHatchHeightM = hatchHeightTexts[h.holdNo]?.replace(',', '.')?.toDoubleOrNull()
      )
    }
    AirDraftCalculator.calculate(
      vesselName = activeVesselName,
      lbp = activeLbp,
      fwdDraftM = fwdDraftVal,
      aftDraftM = aftDraftVal,
      hatches = inputs
    )
  }

  var showVesselMenu by remember { mutableStateOf(false) }
  var surveyPickerStage by remember { mutableStateOf<AirDraftSurveyStage?>(null) }
  var surveyPickerCandidates by remember { mutableStateOf<List<DraftSurvey>>(emptyList()) }
  var editingHoldLcg by remember { mutableStateOf<CargoHoldSpec?>(null) }
  var showSaveRunDialog by remember { mutableStateOf(false) }
  var showExcelExportDialog by remember { mutableStateOf(false) }
  var pendingRunsToExport by remember { mutableStateOf<List<AirDraftSavedRun>>(emptyList()) }

  val createExcelLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
  ) { uri ->
    if (uri != null && pendingRunsToExport.isNotEmpty()) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          AirDraftExcelCodec.exportRunsToXlsx(pendingRunsToExport, out, lang)
        } ?: error("Cannot open output stream")
      }.onSuccess {
        onShowMessage(
          str(
            lang,
            "Đã lưu ${pendingRunsToExport.size} lần tính vào 1 file Excel (.xlsx)",
            "Saved ${pendingRunsToExport.size} runs to 1 Excel file (.xlsx)"
          )
        )
      }.onFailure { err ->
        onShowMessage(
          str(
            lang,
            "Lỗi xuất Excel: ${err.localizedMessage ?: "Lỗi"}",
            "Excel export failed: ${err.localizedMessage ?: "Error"}"
          )
        )
      }
    }
  }

  fun persistHeightsForVessel(updatedMap: Map<Int, Double>, customHoldsOverride: List<CargoHoldSpec>? = null) {
    val holdsToKeep = customHoldsOverride ?: savedConfig?.customHolds.orEmpty()
    onSaveVesselHeights(
      AirDraftVesselHeights(
        vesselId = effectiveVesselId,
        heightsByHoldNo = updatedMap,
        customHolds = holdsToKeep
      )
    )
  }

  fun currentHeightDoubles(): Map<Int, Double> = buildMap {
    effectiveHolds.forEach { h ->
      val v = hatchHeightTexts[h.holdNo]?.replace(',', '.')?.toDoubleOrNull()
      if (v != null && v > 0.0) put(h.holdNo, v)
    }
  }

  fun handleCopyFromStage(stage: AirDraftSurveyStage) {
    val vessel = activeVessel
    if (vessel == null) {
      onShowMessage(str(lang, "Chưa có tàu để lấy số liệu Draft Survey", "No active vessel found for Draft Survey"))
      return
    }
    val vesselSurveys = surveys.filter { it.vesselId == vessel.id }.ifEmpty { surveys }
    val matching = vesselSurveys.filter { AirDraftCalculator.stageDataForSurvey(it, stage) != null }
    if (matching.isEmpty()) {
      onShowMessage(
        str(
          lang,
          "Không tìm thấy hồ sơ giám định có giai đoạn ${stage.name} cho tàu ${vessel.name}",
          "No survey with ${stage.name} stage data found for ${vessel.name}"
        )
      )
      return
    }
    if (matching.size == 1) {
      val drafts = AirDraftCalculator.extractPerpendicularDrafts(vessel, matching.first(), stage)
      if (drafts != null) {
        fwdDraftText = "%.3f".format(Locale.US, drafts.first)
        aftDraftText = "%.3f".format(Locale.US, drafts.second)
        activeStageTag = stage.name
        onShowMessage(
          str(
            lang,
            "Đã nạp FP/AP từ ${matching.first().displayTitle} (${stage.name})",
            "Loaded FP/AP from ${matching.first().displayTitle} (${stage.name})"
          )
        )
      }
    } else {
      surveyPickerStage = stage
      surveyPickerCandidates = matching
    }
  }

  fun buildCurrentRunSnapshot(label: String, notes: String): AirDraftSavedRun = AirDraftSavedRun(
    vesselId = effectiveVesselId,
    vesselName = activeVesselName,
    runLabel = label,
    stageTag = activeStageTag,
    lbp = activeLbp,
    fwdDraftM = fwdDraftVal ?: 0.0,
    aftDraftM = aftDraftVal ?: 0.0,
    trimMeters = calculationResult.trimMeters ?: 0.0,
    highestHoldNo = calculationResult.highestHatch?.holdNo,
    highestHatchName = calculationResult.highestHatch?.name ?: "",
    highestAirDraftM = calculationResult.highestHatch?.airDraftM,
    hatches = calculationResult.hatches,
    notes = notes
  )

  fun shareXlsxRuns(runsToShare: List<AirDraftSavedRun>) {
    runCatching {
      val dir = File(context.cacheDir, "exports").apply { mkdirs() }
      val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
      val safeShip = activeVesselName.replace(Regex("""[^A-Za-z0-9_-]"""), "_").take(24).ifBlank { "Vessel" }
      val file = File(dir, "AirDraft_${safeShip}_$stamp.xlsx")
      file.outputStream().use { out ->
        AirDraftExcelCodec.exportRunsToXlsx(runsToShare, out, lang)
      }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Air Draft Report - $activeVesselName (${runsToShare.size} runs)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(intent, str(lang, "Chia sẻ file Excel Air Draft", "Share Air Draft Excel")))
    }.onFailure { err ->
      onShowMessage(str(lang, "Không thể chia sẻ: ${err.localizedMessage ?: "Lỗi"}", "Share failed: ${err.localizedMessage ?: "Error"}"))
    }
  }

  val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
  val inputFieldBg = if (isDark) Color(0xFF423A0C) else Color(0xFFFEF08A)
  val inputFieldText = if (isDark) Color(0xFFFEF9C3) else Color(0xFF1E293B)
  val inputFieldBorder = if (isDark) Color(0xFFFACC15).copy(alpha = 0.7f) else Color(0xFFCA8A04)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Header Bar: Active Ship Selector + Save Run + Multi-Run Excel Export
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        shadowElevation = 2.dp,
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
            Box(modifier = Modifier.weight(1f)) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(enabled = vessels.isNotEmpty()) { showVesselMenu = true }
                  .testTag("air_draft_vessel_selector")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(
                      imageVector = Icons.Filled.DirectionsBoat,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp)
                    )
                    Column {
                      Text(
                        text = activeVesselName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = tr(
                          "Chiều cao hầm được lưu riêng theo từng tàu",
                          "Heights saved per vessel"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                  if (vessels.size > 1) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                  }
                }
              }

              DropdownMenu(
                expanded = showVesselMenu,
                onDismissRequest = { showVesselMenu = false }
              ) {
                vessels.forEach { v ->
                  DropdownMenuItem(
                    text = {
                      Column {
                        Text(v.name, fontWeight = FontWeight.Bold)
                        Text(
                          "LBP ${"%.2f".format(Locale.US, v.lbp)} m • ${v.cargoHolds.size} holds",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                    },
                    onClick = {
                      selectedVesselId = v.id
                      showVesselMenu = false
                    }
                  )
                }
              }
            }
          }

          if (activeVessel == null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = tr("Chiều dài LBP (m):", "Custom LBP (m):"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
              )
              HighlightNumericBox(
                value = customLbpText,
                onValueChange = { customLbpText = sanitizeDecimalInput(it) },
                suffix = "m",
                bgColor = inputFieldBg,
                textColor = inputFieldText,
                borderColor = inputFieldBorder,
                modifier = Modifier.width(120.dp)
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = {
                if (fwdDraftVal == null || aftDraftVal == null) {
                  onShowMessage(
                    str(
                      lang,
                      "Vui lòng nhập mớn nước Forward (FP) và Aft (AP) trước khi lưu",
                      "Please enter Forward (FP) and Aft (AP) drafts before saving"
                    )
                  )
                } else {
                  showSaveRunDialog = true
                }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("air_draft_save_run_btn")
            ) {
              Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = tr("Lưu lần tính", "Save Run"),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            FilledTonalButton(
              onClick = { showExcelExportDialog = true },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
              ),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("air_draft_export_excel_btn")
            ) {
              Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = tr("Xuất Excel (${savedRuns.size})", "Export Excel (${savedRuns.size})"),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }

    // 2. Main Responsive Calculator Panels (Two columns on wide screen, stacked on phone)
    item {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 700.dp
        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
          ) {
            Column(
              modifier = Modifier.weight(0.44f),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              DraftsAtPerpendicularsCard(
                fwdText = fwdDraftText,
                aftText = aftDraftText,
                trimMeters = calculationResult.trimMeters,
                inputBg = inputFieldBg,
                inputText = inputFieldText,
                inputBorder = inputFieldBorder,
                onFwdChange = {
                  fwdDraftText = sanitizeDecimalInput(it)
                  activeStageTag = ""
                },
                onAftChange = {
                  aftDraftText = sanitizeDecimalInput(it)
                  activeStageTag = ""
                },
                onCopyStage = { stage -> handleCopyFromStage(stage) }
              )
              HighestPointCard(highest = calculationResult.highestHatch)
            }
            CargoHoldsCard(
              vesselName = activeVesselName,
              lbp = activeLbp,
              applyAllText = applyAllText,
              onApplyAllChange = { applyAllText = sanitizeDecimalInput(it) },
              onApplyAllClick = {
                val v = applyAllText.replace(',', '.').toDoubleOrNull()
                if (v == null || v <= 0.0) {
                  onShowMessage(str(lang, "Nhập chiều cao hợp lệ (> 0 m) để áp dụng", "Enter a valid height (> 0 m) to apply"))
                } else {
                  val formatted = formatNumClean(v)
                  val map = mutableMapOf<Int, Double>()
                  effectiveHolds.forEach { h ->
                    hatchHeightTexts[h.holdNo] = formatted
                    map[h.holdNo] = v
                  }
                  persistHeightsForVessel(map)
                  onShowMessage(str(lang, "Đã áp dụng ${formatted} m cho tất cả ${effectiveHolds.size} hầm", "Applied ${formatted} m to all ${effectiveHolds.size} hatches"))
                }
              },
              hatches = calculationResult.hatches,
              heightTexts = hatchHeightTexts,
              onHatchHeightChange = { holdNo, raw ->
                val clean = sanitizeDecimalInput(raw)
                hatchHeightTexts[holdNo] = clean
                persistHeightsForVessel(currentHeightDoubles())
              },
              onEditHatchLcg = { holdNo ->
                editingHoldLcg = effectiveHolds.firstOrNull { it.holdNo == holdNo }
              },
              inputBg = inputFieldBg,
              inputText = inputFieldText,
              inputBorder = inputFieldBorder,
              modifier = Modifier.weight(0.56f)
            )
          }
        } else {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            DraftsAtPerpendicularsCard(
              fwdText = fwdDraftText,
              aftText = aftDraftText,
              trimMeters = calculationResult.trimMeters,
              inputBg = inputFieldBg,
              inputText = inputFieldText,
              inputBorder = inputFieldBorder,
              onFwdChange = {
                fwdDraftText = sanitizeDecimalInput(it)
                activeStageTag = ""
              },
              onAftChange = {
                aftDraftText = sanitizeDecimalInput(it)
                activeStageTag = ""
              },
              onCopyStage = { stage -> handleCopyFromStage(stage) }
            )
            HighestPointCard(highest = calculationResult.highestHatch)
            CargoHoldsCard(
              vesselName = activeVesselName,
              lbp = activeLbp,
              applyAllText = applyAllText,
              onApplyAllChange = { applyAllText = sanitizeDecimalInput(it) },
              onApplyAllClick = {
                val v = applyAllText.replace(',', '.').toDoubleOrNull()
                if (v == null || v <= 0.0) {
                  onShowMessage(str(lang, "Nhập chiều cao hợp lệ (> 0 m) để áp dụng", "Enter a valid height (> 0 m) to apply"))
                } else {
                  val formatted = formatNumClean(v)
                  val map = mutableMapOf<Int, Double>()
                  effectiveHolds.forEach { h ->
                    hatchHeightTexts[h.holdNo] = formatted
                    map[h.holdNo] = v
                  }
                  persistHeightsForVessel(map)
                  onShowMessage(str(lang, "Đã áp dụng ${formatted} m cho tất cả ${effectiveHolds.size} hầm", "Applied ${formatted} m to all ${effectiveHolds.size} hatches"))
                }
              },
              hatches = calculationResult.hatches,
              heightTexts = hatchHeightTexts,
              onHatchHeightChange = { holdNo, raw ->
                val clean = sanitizeDecimalInput(raw)
                hatchHeightTexts[holdNo] = clean
                persistHeightsForVessel(currentHeightDoubles())
              },
              onEditHatchLcg = { holdNo ->
                editingHoldLcg = effectiveHolds.firstOrNull { it.holdNo == holdNo }
              },
              inputBg = inputFieldBg,
              inputText = inputFieldText,
              inputBorder = inputFieldBorder,
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      }
    }

    // 3. Saved Runs Section
    item {
      AirDraftSavedRunsSection(
        runs = savedRuns,
        activeVesselId = effectiveVesselId,
        onLoadRun = { run ->
          if (vessels.any { it.id == run.vesselId }) {
            selectedVesselId = run.vesselId
          } else {
            customLbpText = formatNumClean(run.lbp)
          }
          fwdDraftText = "%.3f".format(Locale.US, run.fwdDraftM)
          aftDraftText = "%.3f".format(Locale.US, run.aftDraftM)
          activeStageTag = run.stageTag
          val map = mutableMapOf<Int, Double>()
          run.hatches.forEach { h ->
            val hv = h.keelToHatchHeightM
            if (hv != null && hv > 0.0) {
              hatchHeightTexts[h.holdNo] = formatNumClean(hv)
              map[h.holdNo] = hv
            }
          }
          onShowMessage(str(lang, "Đã nạp \"${run.runLabel}\"", "Loaded \"${run.runLabel}\""))
        },
        onDeleteRun = onDeleteRun,
        onOpenMultiExport = { showExcelExportDialog = true }
      )
    }

    // 4. Air Draft Formula & Usage Guide at the bottom
    item {
      AirDraftCalculationGuideCard()
    }
  }

  // Dialogs
  val stagePicking = surveyPickerStage
  if (stagePicking != null) {
    SurveyStagePickerDialog(
      stage = stagePicking,
      surveys = surveyPickerCandidates,
      onSelect = { chosen ->
        val vessel = activeVessel
        if (vessel != null) {
          val drafts = AirDraftCalculator.extractPerpendicularDrafts(vessel, chosen, stagePicking)
          if (drafts != null) {
            fwdDraftText = "%.3f".format(Locale.US, drafts.first)
            aftDraftText = "%.3f".format(Locale.US, drafts.second)
            activeStageTag = stagePicking.name
          }
        }
        surveyPickerStage = null
      },
      onDismiss = { surveyPickerStage = null }
    )
  }

  val holdToEdit = editingHoldLcg
  if (holdToEdit != null) {
    EditHoldLcgDialog(
      hold = holdToEdit,
      onSave = { newLcg ->
        val updatedHolds = effectiveHolds.map {
          if (it.holdNo == holdToEdit.holdNo) it.copy(lcgMeters = newLcg) else it
        }
        persistHeightsForVessel(currentHeightDoubles(), updatedHolds)
        editingHoldLcg = null
      },
      onDismiss = { editingHoldLcg = null }
    )
  }

  if (showSaveRunDialog) {
    SaveAirDraftRunDialog(
      defaultLabel = if (activeStageTag.isNotBlank()) {
        "$activeVesselName - $activeStageTag"
      } else {
        "${tr("Lần", "Run")} #${savedRuns.size + 1} - $activeVesselName"
      },
      defaultStage = activeStageTag,
      onConfirm = { label, notes ->
        val snapshot = buildCurrentRunSnapshot(label, notes)
        onSaveRun(snapshot) {
          showSaveRunDialog = false
        }
      },
      onDismiss = { showSaveRunDialog = false }
    )
  }

  if (showExcelExportDialog) {
    val currentCanBeIncluded = fwdDraftVal != null && aftDraftVal != null && calculationResult.highestHatch != null
    MultiRunExcelExportDialog(
      savedRuns = savedRuns,
      activeVesselId = effectiveVesselId,
      activeVesselName = activeVesselName,
      currentSnapshot = if (currentCanBeIncluded) buildCurrentRunSnapshot(
        label = tr("Lần đang tính hiện tại", "Current Workspace"),
        notes = ""
      ) else null,
      onExportToFile = { selectedRuns ->
        pendingRunsToExport = selectedRuns
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val safeShip = activeVesselName.replace(Regex("""[^A-Za-z0-9_-]"""), "_").take(24).ifBlank { "Vessel" }
        showExcelExportDialog = false
        createExcelLauncher.launch("AirDraft_${safeShip}_$stamp.xlsx")
      },
      onShareFile = { selectedRuns ->
        showExcelExportDialog = false
        shareXlsxRuns(selectedRuns)
      },
      onDismiss = { showExcelExportDialog = false }
    )
  }
}

@Composable
private fun DraftsAtPerpendicularsCard(
  fwdText: String,
  aftText: String,
  trimMeters: Double?,
  inputBg: Color,
  inputText: Color,
  inputBorder: Color,
  onFwdChange: (String) -> Unit,
  onAftChange: (String) -> Unit,
  onCopyStage: (AirDraftSurveyStage) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = tr("MỚN NƯỚC TẠI ĐƯỜNG VUÔNG GÓC (DRAFTS AT PERPENDICULARS)", "DRAFTS AT PERPENDICULARS"),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        color = Color(0xFFD97706)
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Forward (FP)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
          Text("m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HighlightNumericBox(
          value = fwdText,
          onValueChange = onFwdChange,
          suffix = "m",
          bgColor = inputBg,
          textColor = inputText,
          borderColor = inputBorder,
          modifier = Modifier
            .width(150.dp)
            .testTag("air_draft_fwd_input")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Aft (AP)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
          Text("m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HighlightNumericBox(
          value = aftText,
          onValueChange = onAftChange,
          suffix = "m",
          bgColor = inputBg,
          textColor = inputText,
          borderColor = inputBorder,
          modifier = Modifier
            .width(150.dp)
            .testTag("air_draft_aft_input")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Trim", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
          if (trimMeters != null) {
            Text(
              text = when {
                trimMeters > 0.002 -> tr("Chúi lái (By Stern)", "By Stern (+)")
                trimMeters < -0.002 -> tr("Chúi mũi (By Head)", "By Head (-)")
                else -> tr("Cân bằng (Even Keel)", "Even Keel")
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
        ReadonlyMetricBox(
          text = if (trimMeters != null) "${if (trimMeters >= 0) "+" else ""}${"%.3f".format(Locale.US, trimMeters)} m" else "—",
          modifier = Modifier.width(150.dp)
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

      Text(
        text = tr("SAO CHÉP TỪ GIÁM ĐỊNH MỚN NƯỚC (COPY FROM DRAFT SURVEY)", "COPY FROM DRAFT SURVEY"),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        StageCopyChip(
          label = "INITIAL",
          onClick = { onCopyStage(AirDraftSurveyStage.INITIAL) },
          modifier = Modifier
            .weight(1f)
            .testTag("air_draft_copy_initial")
        )
        StageCopyChip(
          label = "INTERIM",
          onClick = { onCopyStage(AirDraftSurveyStage.INTERIM) },
          modifier = Modifier
            .weight(1f)
            .testTag("air_draft_copy_interim")
        )
        StageCopyChip(
          label = "FINAL",
          onClick = { onCopyStage(AirDraftSurveyStage.FINAL) },
          modifier = Modifier
            .weight(1f)
            .testTag("air_draft_copy_final")
        )
      }
    }
  }
}

@Composable
private fun StageCopyChip(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.2.dp, Color(0xFF10B981).copy(alpha = 0.65f)),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = Color(0xFF10B981).copy(alpha = 0.08f),
      contentColor = Color(0xFF059669)
    ),
    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
    modifier = modifier.height(48.dp)
  ) {
    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
    Spacer(Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.ExtraBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
private fun HighestPointCard(highest: AirDraftHatchResult?) {
  val hasResult = highest != null && highest.airDraftM != null
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (hasResult) Color(0xFF065F46).copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (hasResult) 1.5.dp else 1.dp,
      color = if (hasResult) Color(0xFF10B981).copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("air_draft_highest_point_card")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = tr("ĐIỂM CAO NHẤT (HIGHEST POINT)", "HIGHEST POINT"),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        color = Color(0xFFD97706)
      )
      if (!hasResult) {
        Text(
          text = tr(
            "Nhập mớn nước (FP, AP) và ít nhất một chiều cao hầm để xem điểm cao nhất.",
            "Enter the drafts and at least one height to see the highest point."
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = highest.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = tr(
                "Cao đáy→nắp: ${"%.2f".format(Locale.US, highest.keelToHatchHeightM ?: 0.0)} m • Mớn tại hầm: ${"%.3f".format(Locale.US, highest.draftAtHatchM ?: 0.0)} m",
                "Ht: ${"%.2f".format(Locale.US, highest.keelToHatchHeightM ?: 0.0)} m • Draft: ${"%.3f".format(Locale.US, highest.draftAtHatchM ?: 0.0)} m"
              ),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF059669)
          ) {
            Text(
              text = "${"%.3f".format(Locale.US, highest.airDraftM!!)} m",
              style = MaterialTheme.typography.titleMedium,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CargoHoldsCard(
  vesselName: String,
  lbp: Double,
  applyAllText: String,
  onApplyAllChange: (String) -> Unit,
  onApplyAllClick: () -> Unit,
  hatches: List<AirDraftHatchResult>,
  heightTexts: Map<Int, String>,
  onHatchHeightChange: (Int, String) -> Unit,
  onEditHatchLcg: (Int) -> Unit,
  inputBg: Color,
  inputText: Color,
  inputBorder: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    shadowElevation = 2.dp,
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = tr("CÁC HẦM HÀNG (CARGO HOLDS)", "CARGO HOLDS"),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        color = Color(0xFFD97706)
      )
      Text(
        text = tr(
          "Theo tàu $vesselName (LBP ${"%.2f".format(Locale.US, lbp)} m, LCG tính từ MID -F)",
          "Based on active ship $vesselName (LBP ${"%.2f".format(Locale.US, lbp)} m, LCG ref MID -F)"
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = tr("Áp dụng chiều cao cho tất cả", "Apply height to all"),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f)
        )
        HighlightNumericBox(
          value = applyAllText,
          onValueChange = onApplyAllChange,
          suffix = "m",
          bgColor = inputBg,
          textColor = inputText,
          borderColor = inputBorder,
          modifier = Modifier
            .width(105.dp)
            .testTag("air_draft_apply_all_input")
        )
        Button(
          onClick = onApplyAllClick,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 14.dp),
          modifier = Modifier
            .height(48.dp)
            .testTag("air_draft_apply_all_btn")
        ) {
          Text(tr("Áp dụng", "Apply"), fontWeight = FontWeight.Bold)
        }
      }

      hatches.forEach { hatch ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (hatch.isHighestPoint) {
            Color(0xFF059669).copy(alpha = 0.09f)
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
          },
          border = BorderStroke(
            width = if (hatch.isHighestPoint) 1.5.dp else 1.dp,
            color = if (hatch.isHighestPoint) Color(0xFF10B981).copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "Hatch ${hatch.holdNo}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold
                )
                if (hatch.isHighestPoint) {
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF059669)
                  ) {
                    Text(
                      text = tr("CAO NHẤT", "HIGHEST"),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.ExtraBold,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
              ) {
                Text(
                  text = "LCG ${"%.2f".format(Locale.US, hatch.lcgMeters)} · from FP ${"%.2f".format(Locale.US, hatch.fromFpMeters)} m",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                  onClick = { onEditHatchLcg(hatch.holdNo) },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = tr("Sửa LCG hầm", "Edit hatch LCG"),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  text = "HT. KEEL → HATCH COVER",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                HighlightNumericBox(
                  value = heightTexts[hatch.holdNo] ?: "",
                  onValueChange = { onHatchHeightChange(hatch.holdNo, it) },
                  suffix = "m",
                  bgColor = inputBg,
                  textColor = inputText,
                  borderColor = inputBorder,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("air_draft_hatch_${hatch.holdNo}_height")
                )
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  text = "AIR DRAFT",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ReadonlyMetricBox(
                  text = if (hatch.airDraftM != null) "${"%.3f".format(Locale.US, hatch.airDraftM)} m" else "—",
                  highlight = hatch.isHighestPoint,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("air_draft_hatch_${hatch.holdNo}_result")
                )
              }
            }

            if (hatch.draftAtHatchM != null) {
              Text(
                text = tr(
                  "Mớn nước tại nắp hầm: ${"%.3f".format(Locale.US, hatch.draftAtHatchM)} m",
                  "Waterline draft at hatch: ${"%.3f".format(Locale.US, hatch.draftAtHatchM)} m"
                ),
                style = MaterialTheme.typography.labelSmall,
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
private fun HighlightNumericBox(
  value: String,
  onValueChange: (String) -> Unit,
  suffix: String,
  bgColor: Color,
  textColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = bgColor,
    border = BorderStroke(1.2.dp, borderColor),
    modifier = modifier.heightIn(min = 48.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = TextStyle(
          color = textColor,
          fontSize = 15.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace,
          textAlign = TextAlign.End
        ),
        cursorBrush = SolidColor(textColor),
        modifier = Modifier.weight(1f)
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = suffix,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = textColor.copy(alpha = 0.75f)
      )
    }
  }
}

@Composable
private fun ReadonlyMetricBox(
  text: String,
  highlight: Boolean = false,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (highlight) Color(0xFF059669).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(
      1.dp,
      if (highlight) Color(0xFF10B981) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    ),
    modifier = modifier.heightIn(min = 48.dp)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      contentAlignment = Alignment.CenterEnd
    ) {
      Text(
        text = text,
        fontFamily = FontFamily.Monospace,
        fontSize = 15.sp,
        fontWeight = FontWeight.ExtraBold,
        color = if (highlight) Color(0xFF059669) else MaterialTheme.colorScheme.onSurface
      )
    }
  }
}

private fun sanitizeDecimalInput(raw: String): String {
  val normalized = raw.replace(',', '.')
  val sb = StringBuilder()
  var dotSeen = false
  normalized.forEachIndexed { idx, ch ->
    when {
      ch.isDigit() -> sb.append(ch)
      ch == '.' && !dotSeen -> {
        dotSeen = true
        sb.append(ch)
      }
      ch == '-' && idx == 0 -> sb.append(ch)
    }
  }
  return sb.toString()
}

private fun formatNumClean(v: Double): String {
  val rounded = "%.3f".format(Locale.US, v)
  return rounded.trimEnd('0').trimEnd('.')
}

private const val CUSTOM_VESSEL_ID = "__custom_air_draft_vessel__"
