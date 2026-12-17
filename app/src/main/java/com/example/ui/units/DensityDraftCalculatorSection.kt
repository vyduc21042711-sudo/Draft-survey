package com.example.ui.units

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DensityDraftCalculator
import com.example.domain.SixDraftDensityResult
import com.example.domain.SixDraftsInput
import com.example.domain.UnitConverterEngine
import com.example.model.DraftStageData
import com.example.model.DraftSurvey
import com.example.model.MeanDraftMode
import com.example.model.Vessel
import com.example.ui.components.DensityHullIllustrationCard
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import com.example.ui.theme.vesselFileAccent
import java.util.Locale
import kotlin.math.abs

private enum class DensityDraftInputMode {
  SIX_DRAFTS,
  THREE_MEANS,
  SINGLE_MEAN,
}

private data class DensityScenarioPreset(
  val fromDensity: String,
  val toDensity: String,
  val labelVi: String,
  val labelEn: String,
)

private val DENSITY_SCENARIO_PRESETS = listOf(
  DensityScenarioPreset("1.025", "1.000", "Biển → Ngọt (1.025→1.000)", "Sea → Fresh (1.025→1.000)"),
  DensityScenarioPreset("1.000", "1.025", "Ngọt → Biển (1.000→1.025)", "Fresh → Sea (1.000→1.025)"),
  DensityScenarioPreset("1.025", "1.012", "Biển → Lợ (1.025→1.012)", "Sea → Brackish (1.025→1.012)"),
  DensityScenarioPreset("1.012", "1.025", "Lợ → Biển (1.012→1.025)", "Brackish → Sea (1.012→1.025)"),
)

private data class SurveyDraftPreset(
  val key: String,
  val label: String,
  val stage: DraftStageData,
  val meanDraftMeters: Double,
)

@Composable
fun DensityDraftCalculatorContent(
  vessels: List<Vessel>,
  surveys: List<DraftSurvey> = emptyList(),
  onCreatePresetVessel: () -> Unit = {},
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  val clipboard = LocalClipboardManager.current
  val isDark = isSystemInDarkTheme()

  val vesselsWithHydro = remember(vessels) {
    vessels.filter { it.hydrostaticRows.isNotEmpty() }
  }

  var hasAutoEnabledVessel by remember { mutableStateOf(vesselsWithHydro.isNotEmpty()) }
  var useVesselTable by remember { mutableStateOf(vesselsWithHydro.isNotEmpty()) }
  var selectedVesselId by remember { mutableStateOf(vesselsWithHydro.firstOrNull()?.id ?: "") }

  LaunchedEffect(vesselsWithHydro) {
    if (vesselsWithHydro.isEmpty()) {
      useVesselTable = false
      selectedVesselId = ""
      hasAutoEnabledVessel = false
    } else {
      if (selectedVesselId.isBlank() || vesselsWithHydro.none { it.id == selectedVesselId }) {
        selectedVesselId = vesselsWithHydro.first().id
      }
      if (!hasAutoEnabledVessel) {
        useVesselTable = true
        hasAutoEnabledVessel = true
      }
    }
  }

  val selectedVessel = remember(vesselsWithHydro, selectedVesselId) {
    vesselsWithHydro.firstOrNull { it.id == selectedVesselId } ?: vesselsWithHydro.firstOrNull()
  }

  val matchingSurveyPresets = remember(selectedVessel, surveys, lang) {
    if (selectedVessel == null) emptyList()
    else {
      surveys
        .filter {
          it.vesselId == selectedVessel.id ||
            it.vesselName.trim().equals(selectedVessel.name.trim(), ignoreCase = true)
        }
        .flatMap { survey ->
          buildList {
            if (survey.hasFinalStage && (survey.finalStage.fwdPort > 0.0 || survey.finalStage.aftPort > 0.0)) {
              val six = SixDraftsInput.fromStage(survey.finalStage)
              add(
                SurveyDraftPreset(
                  key = "${survey.id}_final",
                  label = "${survey.displayTitle} • Final (${"%.2f".format(Locale.US, six.quarterMean)}m)",
                  stage = survey.finalStage,
                  meanDraftMeters = six.quarterMean,
                )
              )
            }
            if (survey.hasIntermediateStage && (survey.intermediateStage.fwdPort > 0.0 || survey.intermediateStage.aftPort > 0.0)) {
              val six = SixDraftsInput.fromStage(survey.intermediateStage)
              add(
                SurveyDraftPreset(
                  key = "${survey.id}_inter",
                  label = "${survey.displayTitle} • Inter (${"%.2f".format(Locale.US, six.quarterMean)}m)",
                  stage = survey.intermediateStage,
                  meanDraftMeters = six.quarterMean,
                )
              )
            }
            if (survey.initialStage.fwdPort > 0.0 || survey.initialStage.aftPort > 0.0) {
              val six = SixDraftsInput.fromStage(survey.initialStage)
              add(
                SurveyDraftPreset(
                  key = "${survey.id}_init",
                  label = "${survey.displayTitle} • Initial (${"%.2f".format(Locale.US, six.quarterMean)}m)",
                  stage = survey.initialStage,
                  meanDraftMeters = six.quarterMean,
                )
              )
            }
          }
        }
        .take(6)
    }
  }

  var inputMode by remember { mutableStateOf(DensityDraftInputMode.SIX_DRAFTS) }
  var meanMode by remember { mutableStateOf(MeanDraftMode.QUARTER_MEAN) }
  var preferHydroForSix by remember { mutableStateOf(true) }

  var currentDraftText by remember { mutableStateOf("9.000") }
  var fwdPortText by remember { mutableStateOf("8.500") }
  var fwdStbdText by remember { mutableStateOf("8.540") }
  var midPortText by remember { mutableStateOf("9.000") }
  var midStbdText by remember { mutableStateOf("9.020") }
  var aftPortText by remember { mutableStateOf("9.500") }
  var aftStbdText by remember { mutableStateOf("9.540") }

  var fwdMeanText by remember { mutableStateOf("8.520") }
  var midMeanText by remember { mutableStateOf("9.010") }
  var aftMeanText by remember { mutableStateOf("9.520") }

  var fromDensityText by remember { mutableStateOf("1.025") }
  var toDensityText by remember { mutableStateOf("1.000") }
  var manualDispText by remember { mutableStateOf("31534.0") }
  var manualTpcText by remember { mutableStateOf("41.0") }

  val sixDraftsInput = remember(
    fwdPortText, fwdStbdText, midPortText, midStbdText, aftPortText, aftStbdText
  ) {
    SixDraftsInput(
      fwdPort = fwdPortText.toDoubleOrNull() ?: 0.0,
      fwdStbd = fwdStbdText.toDoubleOrNull() ?: 0.0,
      midPort = midPortText.toDoubleOrNull() ?: 0.0,
      midStbd = midStbdText.toDoubleOrNull() ?: 0.0,
      aftPort = aftPortText.toDoubleOrNull() ?: 0.0,
      aftStbd = aftStbdText.toDoubleOrNull() ?: 0.0,
    )
  }

  val threeMeanDraftsInput = remember(fwdMeanText, midMeanText, aftMeanText) {
    SixDraftsInput.fromThreeMeans(
      fwdMean = fwdMeanText.toDoubleOrNull() ?: 0.0,
      midMean = midMeanText.toDoubleOrNull() ?: 0.0,
      aftMean = aftMeanText.toDoubleOrNull() ?: 0.0,
    )
  }

  val singleDraft = currentDraftText.toDoubleOrNull() ?: 0.0
  val activeDraftsInput = when (inputMode) {
    DensityDraftInputMode.SIX_DRAFTS -> sixDraftsInput
    DensityDraftInputMode.THREE_MEANS -> threeMeanDraftsInput
    DensityDraftInputMode.SINGLE_MEAN -> SixDraftsInput.fromThreeMeans(singleDraft, singleDraft, singleDraft)
  }
  val currentDraft = when (inputMode) {
    DensityDraftInputMode.SIX_DRAFTS -> sixDraftsInput.meanDraft(meanMode)
    DensityDraftInputMode.THREE_MEANS -> threeMeanDraftsInput.meanDraft(meanMode)
    DensityDraftInputMode.SINGLE_MEAN -> singleDraft
  }
  val fromDensity = fromDensityText.toDoubleOrNull() ?: 0.0
  val toDensity = toDensityText.toDoubleOrNull() ?: 0.0
  val manualDisp = manualDispText.toDoubleOrNull() ?: 0.0
  val manualTpc = manualTpcText.toDoubleOrNull() ?: 0.0

  val sixResult: SixDraftDensityResult? = remember(
    inputMode,
    useVesselTable,
    selectedVessel,
    activeDraftsInput,
    meanMode,
    fromDensity,
    toDensity,
    manualDisp,
    manualTpc
  ) {
    if (inputMode == DensityDraftInputMode.SINGLE_MEAN) null
    else if (useVesselTable && selectedVessel != null) {
      DensityDraftCalculator.calculateSixDraftsWithVessel(
        vessel = selectedVessel,
        drafts = activeDraftsInput,
        meanMode = meanMode,
        fromDensity = fromDensity,
        toDensity = toDensity,
      )
    } else {
      DensityDraftCalculator.calculateSixDraftsManual(
        drafts = activeDraftsInput,
        meanMode = meanMode,
        fromDensity = fromDensity,
        toDensity = toDensity,
        displacementMt = manualDisp,
        tpcMtPerCm = manualTpc,
      )
    }
  }

  val result = remember(
    sixResult,
    useVesselTable,
    selectedVessel,
    singleDraft,
    fromDensity,
    toDensity,
    manualDisp,
    manualTpc
  ) {
    sixResult?.densityResult ?: if (useVesselTable && selectedVessel != null) {
      DensityDraftCalculator.calculateWithVessel(
        vessel = selectedVessel,
        currentDraftMeters = singleDraft,
        fromDensity = fromDensity,
        toDensity = toDensity,
      )
    } else {
      DensityDraftCalculator.calculateManual(
        currentDraftMeters = singleDraft,
        fromDensity = fromDensity,
        toDensity = toDensity,
        displacementMt = manualDisp,
        tpcMtPerCm = manualTpc,
      )
    }
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Source Mode Selector Card (Manual vs Fleet Vessel Hydrostatic)
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = tr("Bảng thủy tĩnh tàu (Tự động Δ, TPC, LCF, MTC)", "Ship Hydrostatic Table (Auto Δ, TPC, LCF, MTC)"),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FilterChip(
            selected = useVesselTable,
            onClick = {
              if (vesselsWithHydro.isNotEmpty()) {
                useVesselTable = true
              } else {
                onShowMessage(
                  str(
                    lang,
                    "Chưa có tàu nào có bảng thủy tĩnh. Nhấn \"Tạo tàu mẫu\" bên dưới hoặc chọn Nhập tay.",
                    "No vessel with hydrostatic table yet. Tap \"Add Preset Vessel\" below or use Manual mode."
                  )
                )
              }
            },
            leadingIcon = {
              Icon(Icons.Filled.DirectionsBoat, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            label = {
              Text(
                text = tr("Bảng thủy tĩnh tàu", "Vessel Table (Auto)"),
                maxLines = 1,
                fontWeight = FontWeight.Bold,
                overflow = TextOverflow.Ellipsis
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
              .weight(1.15f)
              .height(48.dp)
              .testTag("density_mode_vessel")
          )

          FilterChip(
            selected = !useVesselTable,
            onClick = { useVesselTable = false },
            leadingIcon = {
              Icon(Icons.Filled.Straighten, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            label = {
              Text(
                text = tr("Nhập tay (Δ, TPC)", "Manual (Δ, TPC)"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
              .weight(0.85f)
              .height(48.dp)
              .testTag("density_mode_manual")
          )
        }

        if (vesselsWithHydro.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = tr(
                  "Chưa có tàu nào có bảng thủy tĩnh trong đội tàu. Tạo nhanh tàu mẫu để phần mềm tự lấy Δ, TPC, LCF, MTC hoàn toàn tự động.",
                  "No vessel with a hydrostatic table is in your fleet yet. Create a sample vessel to auto-load Δ, TPC, LCF, and MTC automatically."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
              )
              OutlinedButton(
                onClick = onCreatePresetVessel,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp).testTag("density_create_preset_vessel_btn")
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Tạo nhanh tàu mẫu (có Bảng Thủy Tĩnh)", "Create Sample Vessel (with Hydrostatic Table)"))
              }
            }
          }
        }

        AnimatedVisibility(visible = useVesselTable && vesselsWithHydro.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = tr("Chọn tàu (tự động nội suy Δ, TPC, LCF, MTC & tra ngược mớn mới):", "Select vessel (auto-interpolates Δ, TPC, LCF, MTC & exact table draft):"),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(vesselsWithHydro, key = { it.id }) { vessel ->
                val isSelected = vessel.id == selectedVessel?.id
                val accent = vesselFileAccent(vessel.id, vessel.name, isDark)
                FilterChip(
                  selected = isSelected,
                  onClick = {
                    selectedVesselId = vessel.id
                    fromDensityText = "%.3f".format(Locale.US, vessel.stdDensity)
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.Anchor,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                      tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else accent.text
                    )
                  },
                  label = {
                    Text(
                      text = "${vessel.name} (${vessel.hydrostaticRows.size} ${tr("mức", "rows")} • Std ${"%.3f".format(Locale.US, vessel.stdDensity)})",
                      maxLines = 1
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                  ),
                  modifier = Modifier
                    .height(42.dp)
                    .testTag("density_vessel_${vessel.id}")
                )
              }
            }

            if (matchingSurveyPresets.isNotEmpty()) {
              Text(
                text = tr("Nạp nhanh 6 mớn & ρ₁ từ hồ sơ giám định của tàu này:", "Auto-fill 6 drafts & ρ₁ from this vessel's surveys:"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(matchingSurveyPresets, key = { it.key }) { preset ->
                  FilterChip(
                    selected = false,
                    onClick = {
                      val loadedSix = SixDraftsInput.fromStage(preset.stage)
                      fwdPortText = "%.3f".format(Locale.US, preset.stage.fwdPort)
                      fwdStbdText = "%.3f".format(Locale.US, preset.stage.fwdStbd)
                      midPortText = "%.3f".format(Locale.US, preset.stage.midPort)
                      midStbdText = "%.3f".format(Locale.US, preset.stage.midStbd)
                      aftPortText = "%.3f".format(Locale.US, preset.stage.aftPort)
                      aftStbdText = "%.3f".format(Locale.US, preset.stage.aftStbd)
                      fwdMeanText = "%.3f".format(Locale.US, loadedSix.fwdMean)
                      midMeanText = "%.3f".format(Locale.US, loadedSix.midMean)
                      aftMeanText = "%.3f".format(Locale.US, loadedSix.aftMean)
                      currentDraftText = "%.3f".format(Locale.US, preset.meanDraftMeters)
                      if (preset.stage.waterDensity > 0.5) {
                        fromDensityText = "%.3f".format(Locale.US, preset.stage.waterDensity)
                      }
                      onShowMessage(str(lang, "Đã nạp mớn nước từ ${preset.label}", "Loaded drafts from ${preset.label}"))
                    },
                    leadingIcon = {
                      Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(preset.label, maxLines = 1) },
                    modifier = Modifier.height(40.dp).testTag("density_survey_preset_${preset.key}")
                  )
                }
              }
            }
          }
        }
      }
    }

    // Inputs Card
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Toggle: 6 Drafts (P/S) vs 3 Means (Fwd/Mid/Aft Mean) vs Single Mean Draft
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          FilterChip(
            selected = inputMode == DensityDraftInputMode.SIX_DRAFTS,
            onClick = { inputMode = DensityDraftInputMode.SIX_DRAFTS },
            label = {
              Text(
                text = tr("6 Mớn (T/P)", "6 Drafts (P/S)"),
                maxLines = 1,
                fontWeight = if (inputMode == DensityDraftInputMode.SIX_DRAFTS) FontWeight.Bold else FontWeight.Normal,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.secondary,
              selectedLabelColor = MaterialTheme.colorScheme.onSecondary
            ),
            modifier = Modifier
              .weight(1.05f)
              .height(44.dp)
              .testTag("density_draft_mode_six")
          )
          FilterChip(
            selected = inputMode == DensityDraftInputMode.THREE_MEANS,
            onClick = { inputMode = DensityDraftInputMode.THREE_MEANS },
            label = {
              Text(
                text = tr("3 Mớn TB", "3 Means"),
                maxLines = 1,
                fontWeight = if (inputMode == DensityDraftInputMode.THREE_MEANS) FontWeight.Bold else FontWeight.Normal,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.secondary,
              selectedLabelColor = MaterialTheme.colorScheme.onSecondary
            ),
            modifier = Modifier
              .weight(1f)
              .height(44.dp)
              .testTag("density_draft_mode_three")
          )
          FilterChip(
            selected = inputMode == DensityDraftInputMode.SINGLE_MEAN,
            onClick = { inputMode = DensityDraftInputMode.SINGLE_MEAN },
            label = {
              Text(
                text = tr("1 Mớn TB", "1 Mean"),
                maxLines = 1,
                fontWeight = if (inputMode == DensityDraftInputMode.SINGLE_MEAN) FontWeight.Bold else FontWeight.Normal,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.secondary,
              selectedLabelColor = MaterialTheme.colorScheme.onSecondary
            ),
            modifier = Modifier
              .weight(0.9f)
              .height(44.dp)
              .testTag("density_draft_mode_single")
          )
        }

        when (inputMode) {
          DensityDraftInputMode.SIX_DRAFTS -> {
            SixDraftInputsGrid(
              fwdPortText = fwdPortText,
              onFwdPortChange = { fwdPortText = it },
              fwdStbdText = fwdStbdText,
              onFwdStbdChange = { fwdStbdText = it },
              midPortText = midPortText,
              onMidPortChange = { midPortText = it },
              midStbdText = midStbdText,
              onMidStbdChange = { midStbdText = it },
              aftPortText = aftPortText,
              onAftPortChange = { aftPortText = it },
              aftStbdText = aftStbdText,
              onAftStbdChange = { aftStbdText = it },
              meanMode = meanMode,
              onMeanModeChange = { meanMode = it },
              drafts = sixDraftsInput,
            )
          }
          DensityDraftInputMode.THREE_MEANS -> {
            ThreeMeanInputsGrid(
              fwdMeanText = fwdMeanText,
              onFwdMeanChange = { fwdMeanText = it },
              midMeanText = midMeanText,
              onMidMeanChange = { midMeanText = it },
              aftMeanText = aftMeanText,
              onAftMeanChange = { aftMeanText = it },
              meanMode = meanMode,
              onMeanModeChange = { meanMode = it },
              drafts = threeMeanDraftsInput,
            )
          }
          DensityDraftInputMode.SINGLE_MEAN -> {
            NumericInputField(
              value = currentDraftText,
              onValueChange = { currentDraftText = it },
              label = tr("Mớn nước hiện tại (m)", "Current Mean Draft (m)"),
              suffix = "m",
              modifier = Modifier.fillMaxWidth().testTag("density_draft_current_input")
            )
            Text(
              text = "${tr("Quy đổi hệ Anh:", "Imperial:")} ${UnitConverterEngine.formatFeetAndInches(currentDraft.coerceAtLeast(0.0))}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        // From Density -> Swap -> To Density
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          NumericInputField(
            value = fromDensityText,
            onValueChange = { fromDensityText = it },
            label = tr("Tỷ trọng đầu (ρ₁)", "From Density (ρ₁)"),
            suffix = "T/m³",
            modifier = Modifier.weight(1f).testTag("density_from_input")
          )

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(48.dp)
          ) {
            IconButton(
              onClick = {
                val prevFrom = fromDensityText
                fromDensityText = toDensityText
                toDensityText = prevFrom
              },
              modifier = Modifier.fillMaxSize().testTag("density_draft_swap_button")
            ) {
              Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = tr("Đảo chiều tỷ trọng", "Swap densities"),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
              )
            }
          }

          NumericInputField(
            value = toDensityText,
            onValueChange = { toDensityText = it },
            label = tr("Tỷ trọng mới (ρ₂)", "To Density (ρ₂)"),
            suffix = "T/m³",
            modifier = Modifier.weight(1f).testTag("density_to_input")
          )
        }

        // Quick Water Density Scenarios
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = tr("Tình huống chuyển vùng nước phổ biến:", "Common Water Density Transitions:"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DENSITY_SCENARIO_PRESETS) { preset ->
              val selected = fromDensityText == preset.fromDensity && toDensityText == preset.toDensity
              FilterChip(
                selected = selected,
                onClick = {
                  fromDensityText = preset.fromDensity
                  toDensityText = preset.toDensity
                },
                leadingIcon = {
                  Icon(Icons.Filled.Opacity, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                  Text(if (lang == com.example.data.local.AppLanguage.ENGLISH) preset.labelEn else preset.labelVi, maxLines = 1)
                },
                modifier = Modifier.height(40.dp)
              )
            }
          }
        }

        HorizontalDivider()

        if (!useVesselTable || selectedVessel == null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            NumericInputField(
              value = manualDispText,
              onValueChange = { manualDispText = it },
              label = tr("Lượng giãn nước Δ (MT)", "Displacement Δ (MT)"),
              suffix = "MT",
              modifier = Modifier.weight(1f).testTag("density_draft_disp_input")
            )
            NumericInputField(
              value = manualTpcText,
              onValueChange = { manualTpcText = it },
              label = "TPC (MT/cm)",
              suffix = "MT/cm",
              modifier = Modifier.weight(1f).testTag("density_draft_tpc_input")
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = "${tr("Thông số nội suy từ", "Interpolated from")} ${selectedVessel.name}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "${tr("Δ Bảng", "Table Δ")} (${"%.3f".format(Locale.US, result.stdDensityUsed)}):",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = "${UnitConverterEngine.formatSmart(result.displacementTabMt, 1)} MT",
                  style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold)
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "${tr("Δ Thực tế tại ρ₁", "Actual Δ at ρ₁")} (${"%.3f".format(Locale.US, fromDensity)}):",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = "${UnitConverterEngine.formatSmart(result.actualDisplacementMt, 1)} MT",
                  style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold)
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "TPC (${tr("tại mớn", "at draft")} ${"%.2f".format(Locale.US, currentDraft)}m):",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = "${UnitConverterEngine.formatSmart(result.tpcUsedMtPerCm, 2)} MT/cm",
                  style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold)
                )
              }
              if (result.lcfUsedMeters != null && result.mtcUsedMtMPerCm != null) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = tr("LCF / MTC (nội suy tự động):", "LCF / MTC (auto-interpolated):"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "${"%.2f".format(Locale.US, result.lcfUsedMeters)} m  •  ${UnitConverterEngine.formatSmart(result.mtcUsedMtMPerCm, 1)} MT·m/cm",
                    style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold)
                  )
                }
              }

              if (result.isDraftOutOfTableRange) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(top = 4.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = tr("Mớn vượt ngoài giới hạn bảng thủy tĩnh (đang ngoại suy tuyến tính).", "Draft exceeds vessel hydrostatic table bounds (linearly extrapolated)."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                  )
                }
              }
            }
          }
        }
      }
    }

    // Highlighted Result Box
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.primary
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = when {
              !result.isValid -> MaterialTheme.colorScheme.errorContainer
              result.isSinkingDeeper -> MaterialTheme.colorScheme.tertiaryContainer
              result.isRisingLighter -> MaterialTheme.colorScheme.secondaryContainer
              else -> MaterialTheme.colorScheme.primaryContainer
            }
          ) {
            Text(
              text = when {
                !result.isValid -> tr("NHẬP THIẾU HOẶC CHƯA HỢP LỆ", "INVALID OR INCOMPLETE INPUT")
                result.isSinkingDeeper -> tr("MỚN TĂNG • TÀU CHÌM XUỐNG", "DRAFT INCREASES • SINKS DEEPER")
                result.isRisingLighter -> tr("MỚN GIẢM • TÀU NỔI LÊN", "DRAFT DECREASES • RISES")
                else -> tr("MỚN KHÔNG ĐỔI", "NO DRAFT CHANGE")
              },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = when {
                !result.isValid -> MaterialTheme.colorScheme.onErrorContainer
                result.isSinkingDeeper -> MaterialTheme.colorScheme.onTertiaryContainer
                result.isRisingLighter -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onPrimaryContainer
              },
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
          }

          IconButton(
            onClick = {
              if (result.isValid) {
                val sign = if (result.draftChangeCm >= 0) "+" else ""
                val summary = buildString {
                  append("${str(lang, "Mớn mới", "New Draft")}: ${"%.3f".format(Locale.US, result.newDraftMeters)} m")
                  append(" | ${str(lang, "Thay đổi", "Change")}: $sign${"%.1f".format(Locale.US, result.draftChangeCm)} cm ($sign${"%.0f".format(Locale.US, result.draftChangeMm)} mm)")
                  append(" | FWA: ${"%.1f".format(Locale.US, result.fwaCm)} cm (${"%.0f".format(Locale.US, result.fwaMm)} mm)")
                  if (result.hydrostaticNewDraftMeters != null && result.hydrostaticChangeCm != null) {
                    val hSign = if (result.hydrostaticChangeCm >= 0) "+" else ""
                    append(" | ${str(lang, "Bảng thủy tĩnh", "Hydrostatic Table")}: ${"%.3f".format(Locale.US, result.hydrostaticNewDraftMeters)} m ($hSign${"%.1f".format(Locale.US, result.hydrostaticChangeCm)} cm)")
                  }
                }
                clipboard.setText(AnnotatedString(summary))
                onShowMessage(str(lang, "Đã sao chép kết quả đổi mớn theo tỷ trọng.", "Copied density draft change result."))
              }
            },
            modifier = Modifier.size(48.dp).testTag("copy_density_draft_result")
          ) {
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = tr("Sao chép kết quả đổi mớn", "Copy density draft result"),
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(18.dp)
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = tr("Mớn nước mới dự kiến (theo FWA / DWA)", "Projected New Draft (FWA / DWA Formula)"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primaryContainer
          )
          Text(
            text = if (result.isValid) "${"%.3f".format(Locale.US, result.newDraftMeters)} m" else "--",
            style = MonoNumericStyles.HeroMetric,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("density_new_draft_text")
          )
          if (result.isValid) {
            Text(
              text = "${tr("Hệ Anh:", "Imperial:")} ${UnitConverterEngine.formatFeetAndInches(result.newDraftMeters)}",
              style = MonoNumericStyles.ValueSmall,
              color = MaterialTheme.colorScheme.primaryContainer
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f))

        // Delta Draft + FWA Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
            modifier = Modifier.weight(1f)
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Text(
                text = tr("Độ thay đổi mớn (Δd)", "Draft Change (Δd)"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primaryContainer
              )
              val sign = if (result.draftChangeCm > 1e-6) "+" else if (result.draftChangeCm < -1e-6) "-" else ""
              val absCm = abs(result.draftChangeCm)
              val absMm = abs(result.draftChangeMm)
              val absM = abs(result.draftChangeMeters)
              Text(
                text = if (result.isValid) "$sign${"%.1f".format(Locale.US, absCm)} cm" else "--",
                style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("density_draft_change_text")
              )
              Text(
                text = if (result.isValid) "$sign${"%.0f".format(Locale.US, absMm)} mm ($sign${"%.3f".format(Locale.US, absM)} m)" else "--",
                style = MonoNumericStyles.ValueSmall,
                color = MaterialTheme.colorScheme.primaryContainer
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
            modifier = Modifier.weight(1f)
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Text(
                text = tr("Hiệu chỉnh nước ngọt (FWA)", "Fresh Water Allow. (FWA)"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primaryContainer
              )
              Text(
                text = if (result.isValid) "${"%.1f".format(Locale.US, result.fwaCm)} cm" else "--",
                style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("density_fwa_text")
              )
              Text(
                text = if (result.isValid) "${"%.0f".format(Locale.US, result.fwaMm)} mm" else "--",
                style = MonoNumericStyles.ValueSmall,
                color = MaterialTheme.colorScheme.primaryContainer
              )
            }
          }
        }

        // Exact Hydrostatic Curve Breakdown when Vessel is selected
        if (result.isValid && result.hydrostaticNewDraftMeters != null && result.hydrostaticChangeCm != null) {
          val hSign = if (result.hydrostaticChangeCm > 1e-6) "+" else if (result.hydrostaticChangeCm < -1e-6) "-" else ""
          val hAbsCm = abs(result.hydrostaticChangeCm)
          val hAbsMm = abs(result.hydrostaticChangeMm ?: 0.0)
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Science,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = tr("Tra ngược Bảng Thủy Tĩnh (Nội suy chính xác Δ₁·ρ₁ = Δ₂·ρ₂)", "Exact Hydrostatic Curve Lookup (Δ₁·ρ₁ = Δ₂·ρ₂)"),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "${"%.3f".format(Locale.US, result.hydrostaticNewDraftMeters)} m",
                  style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.testTag("density_hydro_new_draft_text")
                )
                Text(
                  text = "$hSign${"%.1f".format(Locale.US, hAbsCm)} cm ($hSign${"%.0f".format(Locale.US, hAbsMm)} mm)",
                  style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSecondaryContainer
                )
              }
              if (result.hydrostaticTargetDispTabMt != null) {
                Text(
                  text = "${tr("Δ bảng tương đương tại ρ₂:", "Equivalent Table Δ at ρ₂:")} ${UnitConverterEngine.formatSmart(result.hydrostaticTargetDispTabMt, 1)} MT",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
              }
            }
          }
        }
      }
    }

    if (inputMode != DensityDraftInputMode.SINGLE_MEAN && sixResult != null) {
      SixDraftDensityTableCard(
        sixResult = sixResult,
        preferHydrostatic = preferHydroForSix,
        onToggleMethod = { preferHydroForSix = it },
        onShowMessage = onShowMessage,
        isThreeMeansMode = (inputMode == DensityDraftInputMode.THREE_MEANS),
      )
    }

    val effectiveDeltaCm = when {
      sixResult != null -> {
        val hydroCm = sixResult.densityResult.hydrostaticChangeCm
        if (preferHydroForSix && sixResult.hydrostaticAdjustedDrafts != null && hydroCm != null) hydroCm
        else sixResult.densityResult.draftChangeCm
      }
      useVesselTable && selectedVessel != null && result.hydrostaticChangeCm != null -> result.hydrostaticChangeCm
      else -> result.draftChangeCm
    }
    val effectiveNewDrafts = when {
      sixResult != null -> {
        val hydroDrafts = sixResult.hydrostaticAdjustedDrafts
        if (preferHydroForSix && hydroDrafts != null) hydroDrafts else sixResult.fwaAdjustedDrafts
      }
      else -> {
        if (result.isValid) activeDraftsInput.shiftedBy(effectiveDeltaCm / 100.0) else activeDraftsInput
      }
    }
    val vesselLbp = selectedVessel?.lbp ?: 180.0
    val vesselBreadth = selectedVessel?.effectiveBreadth ?: 32.2

    AttitudeResultsCard(
      drafts = effectiveNewDrafts,
      vesselLbp = vesselLbp,
      vesselBreadth = vesselBreadth,
      showSixStationHeel = (inputMode == DensityDraftInputMode.SIX_DRAFTS),
      isValid = result.isValid,
      onShowMessage = onShowMessage,
    )

    DensityHullIllustrationCard(
      oldDrafts = activeDraftsInput,
      newDrafts = effectiveNewDrafts,
      fromDensity = fromDensity,
      toDensity = toDensity,
      deltaCm = if (result.isValid) effectiveDeltaCm else 0.0,
      meanMode = meanMode,
      vesselLbp = vesselLbp,
      vesselBreadth = vesselBreadth,
      showSixMarksPlan = (inputMode == DensityDraftInputMode.SIX_DRAFTS),
    )

    // Maritime Formula & Rule-of-Thumb Guide
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = tr("Công thức & Quy tắc hàng hải", "Maritime Formulas & Rules"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
        }
        Text(
          text = tr(
            "• FWA (mm) = Δ / (4 × TPC)\n" +
              "• Δd (cm) = FWA (cm) × (ρ₁ − ρ₂) / 0.025 = Δ × (ρ₁ − ρ₂) / TPC\n" +
              "• Từ nước mặn ra nước ngọt/lợ (ρ₁ > ρ₂): Tỷ trọng giảm → sức nổi giảm → MỚN TĂNG (+).\n" +
              "• Từ nước ngọt/lợ ra nước mặn (ρ₁ < ρ₂): Tỷ trọng tăng → sức nổi tăng → MỚN GIẢM (−).",
            "• FWA (mm) = Δ / (4 × TPC)\n" +
              "• Δd (cm) = FWA (cm) × (ρ₁ − ρ₂) / 0.025 = Δ × (ρ₁ − ρ₂) / TPC\n" +
              "• Salt/Dense → Fresh/Less Dense (ρ₁ > ρ₂): Buoyancy decreases → Draft INCREASES (+).\n" +
              "• Fresh → Salt/Denser (ρ₁ < ρ₂): Buoyancy increases → Draft DECREASES (−)."
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}
