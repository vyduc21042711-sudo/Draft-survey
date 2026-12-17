package com.example.ui.trimming

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.HoldModeSolution
import com.example.domain.TrimComparisonResult
import com.example.domain.TrimmingCalculator
import com.example.model.DraftSurvey
import com.example.model.TrimmingHoldCountMode
import com.example.model.TrimmingMethod
import com.example.model.TrimmingProject
import com.example.model.Vessel
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import kotlin.math.abs

@Composable
internal fun TrimCalcTabContent(
  project: TrimmingProject,
  solution: HoldModeSolution,
  surveys: List<DraftSurvey>,
  vessels: List<Vessel>,
  fixedMiddleHoldMtText: String,
  onFixedMiddleHoldMtTextChange: (String) -> Unit,
  onUpdateProject: (TrimmingProject) -> Unit,
  onApplyAndSaveSolution: (HoldModeSolution) -> Unit,
  onShareReport: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val lang = LocalAppLanguage.current

  var dfPortText by remember(project.id, project.dfPort) { mutableStateOf(fmtTrimNum(project.dfPort, 2)) }
  var dfStbdText by remember(project.id, project.dfStbd) { mutableStateOf(fmtTrimNum(project.dfStbd, 2)) }
  var dmPortText by remember(project.id, project.dmPort) { mutableStateOf(fmtTrimNum(project.dmPort, 2)) }
  var dmStbdText by remember(project.id, project.dmStbd) { mutableStateOf(fmtTrimNum(project.dmStbd, 2)) }
  var daPortText by remember(project.id, project.daPort) { mutableStateOf(fmtTrimNum(project.daPort, 2)) }
  var daStbdText by remember(project.id, project.daStbd) { mutableStateOf(fmtTrimNum(project.daStbd, 2)) }
  var remCargoText by remember(project.id, project.remainingCargoMt) { mutableStateOf(fmtTrimNum(project.remainingCargoMt, 1)) }
  var reqTrimText by remember(project.id, project.targetTrimMeters) { mutableStateOf(fmtTrimNum(project.targetTrimMeters, 2)) }
  var densityText by remember(project.id, project.waterDensity) { mutableStateOf(fmtTrimNum(project.waterDensity, 3)) }

  var showSurveyMenu by remember { mutableStateOf(false) }

  val selectedHoldNos = remember(project.holds, project.holdCountMode, project.selectedHoldNos) {
    TrimmingCalculator.resolveSelectedHoldNos(project)
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Segmented Calculation Method Selector (Trimming Table | Hydrostatic (LCF + LCG))
    SegmentedTwoChoiceBar(
      leftLabel = tr("Trimming Table", "Trimming Table"),
      rightLabel = tr("Hydrostatic (LCF + LCG)", "Hydrostatic (LCF + LCG)"),
      leftSelected = project.methodEnum == TrimmingMethod.TRIMMING_TABLE,
      onSelectLeft = { onUpdateProject(project.copy(method = TrimmingMethod.TRIMMING_TABLE.code)) },
      onSelectRight = { onUpdateProject(project.copy(method = TrimmingMethod.LCF_HYDROSTATIC.code)) },
      leftTag = "trim_calc_method_table",
      rightTag = "trim_calc_method_lcf"
    )

    // 2. Segmented Hold Count Selector (1 Hold | 2 Holds | 3 Holds)
    HoldCountSegmentedBar(
      selected = project.holdCountModeEnum,
      onSelect = { mode ->
        val avail = project.holds.map { it.holdNo }.sorted()
        val nextSel = when (mode) {
          TrimmingHoldCountMode.ONE_HOLD -> listOf(selectedHoldNos.firstOrNull() ?: avail.firstOrNull() ?: 1)
          TrimmingHoldCountMode.TWO_HOLDS -> {
            if (avail.size >= 2) listOf(avail.first(), avail.last()) else avail
          }
          TrimmingHoldCountMode.THREE_HOLDS -> {
            if (avail.size >= 3) listOf(avail.first(), avail[avail.size / 2], avail.last()) else avail
          }
        }
        onUpdateProject(project.copy(holdCountMode = mode.code, selectedHoldNos = nextSel))
      }
    )

    // 3. Current Drafts (m) Card — 6 Port/Stbd Inputs + Mean Pills + Q-Mean / Ends Mean / Actual Trim
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = tr("Mớn nước hiện tại (m)", "Current Drafts (m)"),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = tr("Nhập số đọc Trái (P) & Phải (S) bằng mét", "Enter Port (P) & Starboard (S) readings in meters"),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (surveys.isNotEmpty()) {
              Box {
                IconButton(
                  onClick = { showSurveyMenu = true },
                  modifier = Modifier.size(44.dp).testTag("trim_calc_load_survey_btn")
                ) {
                  Icon(Icons.Filled.Inventory2, contentDescription = tr("Nạp từ Giám định", "Load from Survey"))
                }
                DropdownMenu(expanded = showSurveyMenu, onDismissRequest = { showSurveyMenu = false }) {
                  surveys.take(8).forEach { s ->
                    val stage = when {
                      s.hasIntermediateStage -> s.intermediateStage
                      s.hasFinalStage -> s.finalStage
                      else -> s.initialStage
                    }
                    val v = vessels.firstOrNull { it.id == s.vesselId }
                    DropdownMenuItem(
                      text = { Text("${s.displayTitle} (F ${"%.2f".format((stage.fwdPort + stage.fwdStbd) / 2.0)} / A ${"%.2f".format((stage.aftPort + stage.aftStbd) / 2.0)})") },
                      onClick = {
                        showSurveyMenu = false
                        val base = if (v != null) {
                          TrimmingCalculator.buildProjectFromVessel(
                            vessel = v,
                            meanDraft = (stage.fwdPort + stage.fwdStbd + stage.aftPort + stage.aftStbd) / 4.0,
                            includeAllHolds = true,
                            targetSignMode = project.lcfSignModeEnum
                          ).copy(id = project.id, projectName = project.projectName)
                        } else project
                        val updated = base.copy(
                          dfPort = stage.fwdPort,
                          dfStbd = stage.fwdStbd,
                          dmPort = stage.midPort,
                          dmStbd = stage.midStbd,
                          daPort = stage.aftPort,
                          daStbd = stage.aftStbd,
                          initialFwdDraft = (stage.fwdPort + stage.fwdStbd) / 2.0,
                          initialAftDraft = (stage.aftPort + stage.aftStbd) / 2.0,
                          waterDensity = stage.waterDensity.takeIf { it > 0.5 } ?: base.waterDensity
                        )
                        dfPortText = fmtTrimNum(updated.dfPort, 2)
                        dfStbdText = fmtTrimNum(updated.dfStbd, 2)
                        dmPortText = fmtTrimNum(updated.dmPort, 2)
                        dmStbdText = fmtTrimNum(updated.dmStbd, 2)
                        daPortText = fmtTrimNum(updated.daPort, 2)
                        daStbdText = fmtTrimNum(updated.daStbd, 2)
                        densityText = fmtTrimNum(updated.waterDensity, 3)
                        onUpdateProject(updated)
                        onShowMessage(str(lang, "Đã nạp mớn nước từ ${s.displayTitle}", "Loaded drafts from ${s.displayTitle}"))
                      }
                    )
                  }
                }
              }
            }
            IconButton(
              onClick = {
                val def = TrimmingProject.createMpFortuneTrimmingProject()
                val updated = project.copy(
                  dfPort = def.dfPort, dfStbd = def.dfStbd,
                  dmPort = def.dmPort, dmStbd = def.dmStbd,
                  daPort = def.daPort, daStbd = def.daStbd,
                  initialFwdDraft = def.initialFwdDraft,
                  initialAftDraft = def.initialAftDraft
                )
                dfPortText = fmtTrimNum(updated.dfPort, 2)
                dfStbdText = fmtTrimNum(updated.dfStbd, 2)
                dmPortText = fmtTrimNum(updated.dmPort, 2)
                dmStbdText = fmtTrimNum(updated.dmStbd, 2)
                daPortText = fmtTrimNum(updated.daPort, 2)
                daStbdText = fmtTrimNum(updated.daStbd, 2)
                onUpdateProject(updated)
                onShowMessage(str(lang, "Đã đặt lại mớn nước mẫu", "Reset sample drafts"))
              },
              modifier = Modifier.size(44.dp).testTag("trim_calc_reset_drafts_btn")
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = tr("Đặt lại mớn", "Reset drafts"))
            }
          }
        }

        // Row Fwd
        DraftPairRow(
          portLabel = "df Port (m)",
          stbdLabel = "df Stbd (m)",
          meanTitle = "df Mean",
          portText = dfPortText,
          stbdText = dfStbdText,
          meanValue = project.effectiveDfMean,
          onPortChange = { raw ->
            dfPortText = raw
            raw.toDoubleOrNull()?.let { v ->
              val updated = project.copy(dfPort = v)
              onUpdateProject(updated.copy(initialFwdDraft = updated.effectiveDfMean))
            }
          },
          onStbdChange = { raw ->
            dfStbdText = raw
            raw.toDoubleOrNull()?.let { v ->
              val updated = project.copy(dfStbd = v)
              onUpdateProject(updated.copy(initialFwdDraft = updated.effectiveDfMean))
            }
          },
          portTag = "trim_df_port",
          stbdTag = "trim_df_stbd"
        )

        // Row Mid
        DraftPairRow(
          portLabel = "dm Port (m)",
          stbdLabel = "dm Stbd (m)",
          meanTitle = "dm Mean",
          portText = dmPortText,
          stbdText = dmStbdText,
          meanValue = project.effectiveDmMean,
          onPortChange = { raw ->
            dmPortText = raw
            raw.toDoubleOrNull()?.let { v -> onUpdateProject(project.copy(dmPort = v)) }
          },
          onStbdChange = { raw ->
            dmStbdText = raw
            raw.toDoubleOrNull()?.let { v -> onUpdateProject(project.copy(dmStbd = v)) }
          },
          portTag = "trim_dm_port",
          stbdTag = "trim_dm_stbd"
        )

        // Row Aft
        DraftPairRow(
          portLabel = "da Port (m)",
          stbdLabel = "da Stbd (m)",
          meanTitle = "da Mean",
          portText = daPortText,
          stbdText = daStbdText,
          meanValue = project.effectiveDaMean,
          onPortChange = { raw ->
            daPortText = raw
            raw.toDoubleOrNull()?.let { v ->
              val updated = project.copy(daPort = v)
              onUpdateProject(updated.copy(initialAftDraft = updated.effectiveDaMean))
            }
          },
          onStbdChange = { raw ->
            daStbdText = raw
            raw.toDoubleOrNull()?.let { v ->
              val updated = project.copy(daStbd = v)
              onUpdateProject(updated.copy(initialAftDraft = updated.effectiveDaMean))
            }
          },
          portTag = "trim_da_port",
          stbdTag = "trim_da_stbd"
        )

        // Summary Strip: Quarter Mean | Ends Mean (F/A) | Actual Trim
        val actTrim = project.effectiveActualTrim
        val trimDesc = when {
          abs(actTrim) < 0.005 -> "(Even)"
          actTrim > 0 -> "(Stern)"
          else -> "(Head)"
        }
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Quarter Mean", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("${"%.2f".format(project.effectiveQuarterMean)} m", style = MonoNumericStyles.ValueMedium, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Ends Mean (F/A)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("${"%.2f".format(project.effectiveEndsMean)} m", style = MonoNumericStyles.ValueMedium, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1.1f), horizontalAlignment = Alignment.End) {
              Text("Actual Trim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = "${"%+.2f".format(actTrim)} m $trimDesc",
                style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.tertiary
              )
            }
          }
        }
      }
    }

    // 4. Remaining Cargo, Required Trim, Water Density & Selected Holds Card
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = tr("Hàng còn lại & Trim mục tiêu", "Remaining Cargo & Required Trim"),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = tr("Trim = da - df (+ Chúi lái / - Chúi mũi)", "Trim = da - df (+ By Stern, - By Head)"),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          NumericInputField(
            value = remCargoText,
            onValueChange = { raw ->
              remCargoText = raw
              raw.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let {
                onUpdateProject(project.copy(remainingCargoMt = it))
              }
            },
            label = tr("Remaining Cargo", "Remaining Cargo"),
            suffix = "MT",
            modifier = Modifier.weight(1f),
            testTag = "trim_remaining_cargo_input"
          )
          NumericInputField(
            value = reqTrimText,
            onValueChange = { raw ->
              reqTrimText = raw
              raw.toDoubleOrNull()?.let {
                onUpdateProject(project.copy(targetTrimMeters = it))
              }
            },
            label = tr("Required Trim", "Required Trim"),
            suffix = "m",
            modifier = Modifier.weight(1f),
            testTag = "trim_required_trim_input"
          )
        }

        // Density ρ input + quick density pills
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          NumericInputField(
            value = densityText,
            onValueChange = { raw ->
              densityText = raw
              raw.toDoubleOrNull()?.takeIf { it in 0.90..1.10 }?.let {
                onUpdateProject(project.copy(waterDensity = it))
              }
            },
            label = tr("Tỷ trọng nước ρ", "Water Density ρ"),
            suffix = "t/m³",
            modifier = Modifier.weight(1f),
            testTag = "trim_density_input"
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              listOf("1.025", "1.015", "1.000").forEach { dStr ->
                val active = abs(project.waterDensity - dStr.toDouble()) < 0.0005
                FilterChip(
                  selected = active,
                  onClick = {
                    densityText = dStr
                    onUpdateProject(project.copy(waterDensity = dStr.toDouble()))
                  },
                  label = { Text(dStr, style = MaterialTheme.typography.labelSmall) },
                  modifier = Modifier.height(34.dp)
                )
              }
            }
            Text(
              text = "TPC ${"%.2f".format(TrimmingCalculator.resolveEffectiveParameters(project).tpcActual)} • MTC ${"%.1f".format(TrimmingCalculator.resolveEffectiveParameters(project).mtcActual)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1
            )
          }
        }

        // Hold Selector for active 1 / 2 / 3 Holds mode
        Text(
          text = tr(
            "Chọn ${project.holdCountModeEnum.count} hầm để chia hàng:",
            "Select ${project.holdCountModeEnum.count} Cargo Hold(s):"
          ),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(project.holds.sortedBy { it.holdNo }, key = { it.holdNo }) { hold ->
            val isSelected = hold.holdNo in selectedHoldNos
            FilterChip(
              selected = isSelected,
              onClick = {
                val targetCount = project.holdCountModeEnum.count
                val next = when {
                  targetCount == 1 -> listOf(hold.holdNo)
                  isSelected && selectedHoldNos.size > 1 -> selectedHoldNos - hold.holdNo
                  !isSelected -> {
                    val updated = (selectedHoldNos + hold.holdNo).takeLast(targetCount)
                    updated.sorted()
                  }
                  else -> selectedHoldNos
                }
                onUpdateProject(project.copy(selectedHoldNos = next))
              },
              leadingIcon = if (isSelected) {
                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else null,
              label = { Text(hold.shortLabel, fontWeight = FontWeight.Bold) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
              ),
              modifier = Modifier.height(40.dp).testTag("trim_hold_pick_${hold.holdNo}")
            )
          }
        }

        // Optional 3-Hold Middle Hold Override
        if (project.holdCountModeEnum == TrimmingHoldCountMode.THREE_HOLDS && selectedHoldNos.size == 3) {
          val midHoldNo = selectedHoldNos[1]
          NumericInputField(
            value = fixedMiddleHoldMtText,
            onValueChange = onFixedMiddleHoldMtTextChange,
            label = tr("Cố định Hầm giữa CH $midHoldNo (để trống = Tự cân đối)", "Fix Middle Hold CH $midHoldNo (blank = Auto Balance)"),
            suffix = "MT",
            modifier = Modifier.fillMaxWidth(),
            testTag = "trim_3hold_middle_override"
          )
        }
      }
    }

    // 5. Calculated Distribution & Resulting Drafts Hero Card + Ship Trim Profile
    TrimCalcSolutionResultCard(
      project = project,
      solution = solution,
      onApplyToProject = { onApplyAndSaveSolution(solution) },
      onShareReport = onShareReport
    )
  }
}

@Composable
private fun DraftPairRow(
  portLabel: String,
  stbdLabel: String,
  meanTitle: String,
  portText: String,
  stbdText: String,
  meanValue: Double,
  onPortChange: (String) -> Unit,
  onStbdChange: (String) -> Unit,
  portTag: String,
  stbdTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    NumericInputField(
      value = portText,
      onValueChange = onPortChange,
      label = portLabel,
      modifier = Modifier.weight(1f),
      testTag = portTag
    )
    NumericInputField(
      value = stbdText,
      onValueChange = onStbdChange,
      label = stbdLabel,
      modifier = Modifier.weight(1f),
      testTag = stbdTag
    )
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
      modifier = Modifier.width(88.dp).height(54.dp)
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Text(meanTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${"%.2f".format(meanValue)} m", style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold))
      }
    }
  }
}

@Composable
internal fun SegmentedTwoChoiceBar(
  leftLabel: String,
  rightLabel: String,
  leftSelected: Boolean,
  onSelectLeft: () -> Unit,
  onSelectRight: () -> Unit,
  leftTag: String,
  rightTag: String,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth().height(48.dp)
  ) {
    Row(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxSize()
          .background(
            if (leftSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
          )
          .clickable(onClick = onSelectLeft)
          .testTag(leftTag),
        contentAlignment = Alignment.Center
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(horizontal = 8.dp)
        ) {
          if (leftSelected) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
          }
          Text(
            text = leftLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (leftSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (leftSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
      Box(
        modifier = Modifier
          .width(1.dp)
          .fillMaxSize()
          .padding(vertical = 8.dp)
          .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
      )
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxSize()
          .background(
            if (!leftSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
          )
          .clickable(onClick = onSelectRight)
          .testTag(rightTag),
        contentAlignment = Alignment.Center
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(horizontal = 8.dp)
        ) {
          if (!leftSelected) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
          }
          Text(
            text = rightLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (!leftSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (!leftSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

@Composable
internal fun HoldCountSegmentedBar(
  selected: TrimmingHoldCountMode,
  onSelect: (TrimmingHoldCountMode) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth().height(46.dp)
  ) {
    Row(modifier = Modifier.fillMaxSize()) {
      TrimmingHoldCountMode.entries.forEachIndexed { idx, mode ->
        val isSel = mode == selected
        val label = when (mode) {
          TrimmingHoldCountMode.ONE_HOLD -> tr("1 Hầm", "1 Hold")
          TrimmingHoldCountMode.TWO_HOLDS -> tr("2 Hầm", "2 Holds")
          TrimmingHoldCountMode.THREE_HOLDS -> tr("3 Hầm", "3 Holds")
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxSize()
            .background(if (isSel) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable { onSelect(mode) }
            .testTag("trim_hold_count_${mode.count}"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            if (isSel) {
              Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
              color = if (isSel) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
            )
          }
        }
        if (idx < TrimmingHoldCountMode.entries.lastIndex) {
          Box(
            modifier = Modifier
              .width(1.dp)
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
          )
        }
      }
    }
  }
}

@Composable
private fun TrimCalcSolutionResultCard(
  project: TrimmingProject,
  solution: HoldModeSolution,
  onApplyToProject: () -> Unit,
  onShareReport: () -> Unit,
) {
  val isDark = isSystemInDarkTheme()
  val hullColor = MaterialTheme.colorScheme.onPrimary
  val waterColor = MaterialTheme.colorScheme.tertiaryContainer
  val methodBadge = if (solution.method == TrimmingMethod.TRIMMING_TABLE) {
    tr("TRIMMING TABLE 100MT", "TRIMMING TABLE 100MT")
  } else {
    tr("HYDROSTATIC (LCF + LCG)", "HYDROSTATIC (LCF + LCG)")
  }
  val statusText = when {
    solution.statusOk -> tr("CHECK OK • Đạt Trim mục tiêu", "CHECK OK • Target trim achieved")
    solution.messageCode == "OUT_OF_RANGE" -> tr(
      "NGOÀI DẢI (${"%+.2f".format(solution.minAchievableTrimMeters)}..${"%+.2f".format(solution.maxAchievableTrimMeters)} m)",
      "OUT OF RANGE (${"%+.2f".format(solution.minAchievableTrimMeters)}..${"%+.2f".format(solution.maxAchievableTrimMeters)} m)"
    )
    else -> tr("KẾT QUẢ TÍNH 1 HẦM", "1-HOLD RESULT")
  }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = methodBadge,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primaryContainer,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = statusText,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold
          )
        }
        IconButton(onClick = onShareReport, modifier = Modifier.size(44.dp).testTag("trim_calc_share_btn")) {
          Icon(Icons.Filled.Share, contentDescription = tr("Chia sẻ", "Share"), tint = MaterialTheme.colorScheme.onPrimary)
        }
      }

      // Per-Hold Cargo Distribution Tiles
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        solution.allocations.forEach { alloc ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.weight(1f)
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text("CH ${alloc.holdNo}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
              Text(
                text = "${"%,.0f".format(alloc.weightMt)} MT",
                style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondaryContainer
              )
              Text(
                text = "dF ${"%+.1f".format(alloc.deltaFwdCm)} / dA ${"%+.1f".format(alloc.deltaAftCm)} cm",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                maxLines = 1
              )
            }
          }
        }
      }

      // Resulting Drafts df New | da New | New Trim
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("df New", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("${"%.2f".format(solution.newFwdDraftMeters)} m", style = MonoNumericStyles.ValueLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
          }
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("da New", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("${"%.2f".format(solution.newAftDraftMeters)} m", style = MonoNumericStyles.ValueLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
          }
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer,
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("New Trim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
            Text("${"%+.2f".format(solution.newTrimMeters)} m", style = MonoNumericStyles.ValueLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
          }
        }
      }

      // Live Side-Profile Ship Trim Canvas
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDark) Color(0xFF0A1D37) else Color(0xFF0F2D54),
        modifier = Modifier.fillMaxWidth().height(84.dp)
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
          val w = size.width
          val h = size.height
          val waterY = h * 0.62f
          val tiltPx = (solution.newTrimMeters.coerceIn(-2.0, 2.0) / 2.0 * (h * 0.18f)).toFloat()
          val aftY = waterY + tiltPx * 0.5f
          val fwdY = waterY - tiltPx * 0.5f

          drawLine(
            color = waterColor.copy(alpha = 0.55f),
            start = Offset(0f, waterY),
            end = Offset(w, waterY),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
          )

          val keelAftY = aftY + 12f
          val keelFwdY = fwdY + 12f
          val deckAftY = aftY - 20f
          val deckFwdY = fwdY - 24f

          val hullPath = Path().apply {
            moveTo(w * 0.06f, deckAftY)
            lineTo(w * 0.94f, deckFwdY)
            lineTo(w * 0.89f, keelFwdY)
            lineTo(w * 0.10f, keelAftY)
            close()
          }
          drawPath(hullPath, color = hullColor.copy(alpha = 0.14f))
          drawPath(hullPath, color = hullColor.copy(alpha = 0.85f), style = Stroke(width = 2.5f))

          val cabinPath = Path().apply {
            moveTo(w * 0.08f, deckAftY)
            lineTo(w * 0.08f, deckAftY - 12f)
            lineTo(w * 0.19f, deckAftY - 12f)
            lineTo(w * 0.21f, deckAftY)
            close()
          }
          drawPath(cabinPath, color = waterColor.copy(alpha = 0.65f))

          val allHolds = project.holds.sortedBy { it.holdNo }
          val weightByHold = solution.allocations.associate { it.holdNo to it.weightMt }
          val maxW = (solution.allocations.maxOfOrNull { it.weightMt } ?: 1.0).coerceAtLeast(1.0)
          if (allHolds.isNotEmpty()) {
            val blockStart = w * 0.26f
            val blockEnd = w * 0.84f
            val slotW = (blockEnd - blockStart) / allHolds.size
            allHolds.forEachIndexed { idx, hSpec ->
              val frac = idx.toFloat() / allHolds.size.toFloat()
              val localDeckY = deckAftY + (deckFwdY - deckAftY) * (0.25f + frac * 0.55f)
              val localKeelY = keelAftY + (keelFwdY - keelAftY) * (0.25f + frac * 0.55f)
              val wMt = weightByHold[hSpec.holdNo] ?: 0.0
              val ratio = if (wMt > 0.0) (wMt / maxW).toFloat().coerceIn(0.22f, 1f) else 0.12f
              val boxH = (localKeelY - localDeckY) * 0.72f * ratio
              val left = blockStart + idx * slotW + 4f
              drawRect(
                color = waterColor.copy(alpha = if (wMt > 0.0) 0.7f else 0.15f),
                topLeft = Offset(left, localKeelY - 4f - boxH),
                size = androidx.compose.ui.geometry.Size(slotW - 8f, boxH)
              )
            }
          }
        }
      }

      FilledTonalButton(
        onClick = onApplyToProject,
        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("trim_calc_apply_btn"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
      ) {
        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(tr("Áp dụng & Lưu vào Dự án", "Apply & Save to Project"), fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
internal fun TrimCompareTabContent(
  project: TrimmingProject,
  comparison: TrimComparisonResult,
  onOpenVesselPicker: () -> Unit,
  onOpenQuickInputs: () -> Unit,
  onSelectHoldCount: (TrimmingHoldCountMode) -> Unit,
) {
  val activeLabel = if (project.methodEnum == TrimmingMethod.TRIMMING_TABLE) {
    tr("Trimming Table", "Trimming Table")
  } else {
    tr("Hydrostatic LCF", "Hydrostatic LCF")
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Vessel Summary Banner
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(Icons.Filled.DirectionsBoat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text(project.vesselName.ifBlank { project.displayTitle }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text = "${project.holds.size} ${tr("hầm", "holds")} • Q-Mean ${"%.2f".format(project.effectiveQuarterMean)}m • Ends ${"%.3f".format(project.effectiveEndsMean)}m",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        FilledTonalButton(
          onClick = onOpenVesselPicker,
          modifier = Modifier.height(42.dp).testTag("trim_compare_vessels_btn"),
          shape = RoundedCornerShape(20.dp),
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
          )
        ) {
          Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(tr("Tàu", "Vessels"))
        }
      }
    }

    // 2. Trimming Table vs Hydrostatic LCF Header + KPI Strip + 1/2/3 Hold Selector
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Column {
              Text(
                text = tr("Trimming Table vs Hydrostatic LCF", "Trimming Table vs Hydrostatic LCF"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Diff = LCF − Trim Table (Active: $activeLabel)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          FilledTonalButton(
            onClick = onOpenQuickInputs,
            modifier = Modifier.height(40.dp).testTag("trim_compare_inputs_btn"),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
          ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("Nhập", "Inputs"))
          }
        }

        // KPI Strip: Cargo | Req Trim | Act Trim | Density
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            CompareKpiCell("Cargo", "${"%,.0f".format(project.remainingCargoMt)} MT", Modifier.weight(1f))
            CompareKpiCell("Req Trim", "${"%.2f".format(project.targetTrimMeters)} m", Modifier.weight(1f))
            CompareKpiCell("Act Trim", "${"%+.2f".format(project.effectiveActualTrim)} m", Modifier.weight(1f))
            CompareKpiCell("Density ρ", "${"%.3f".format(project.waterDensity)}", Modifier.weight(0.9f))
          }
        }

        HoldCountSegmentedBar(
          selected = project.holdCountModeEnum,
          onSelect = onSelectHoldCount
        )
      }
    }

    // 3. Delta Summary Amber Pill Card
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        CompareDeltaMetric(
          label = "Max Hold Δ",
          value = "${"%,.0f".format(comparison.maxHoldDiffMt)} MT",
          accent = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier.weight(1f)
        )
        CompareDeltaMetric(
          label = "Trim Δ",
          value = "${"%+.1f".format(comparison.trimDiffCm)} cm",
          accent = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.weight(1f)
        )
        CompareDeltaMetric(
          label = "df Δ",
          value = "${"%+.1f".format(comparison.dfDiffCm)} cm",
          accent = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.weight(1f)
        )
        CompareDeltaMetric(
          label = "da Δ",
          value = "${"%+.1f".format(comparison.daDiffCm)} cm",
          accent = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.weight(1f)
        )
      }
    }

    // 4. Hold Allocation Comparison Table
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
          Text(
            "Hold (${project.holdCountModeEnum.count} ${tr("Hầm", if (project.holdCountModeEnum.count == 1) "Hold" else "Holds")})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1.2f)
          )
          Text("Table (MT)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
          Text("LCF (MT)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
          Text("Diff (MT)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
        }

        comparison.holdComparisons.forEach { row ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("CH ${row.holdNo}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.2f))
            Text("%,.0f".format(row.tableMt), style = MonoNumericStyles.ValueMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            Text("%,.0f".format(row.lcfMt), style = MonoNumericStyles.ValueMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            Text(
              text = "%+,.0f".format(row.diffMt),
              style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
              color = if (row.diffMt >= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
              textAlign = TextAlign.End,
              modifier = Modifier.weight(0.9f)
            )
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          val tOk = comparison.tableSolution.statusOk
          val lOk = comparison.lcfSolution.statusOk
          Text(
            text = "Trim Table: ${if (tOk) "CHECK OK" else comparison.tableSolution.messageCode}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (tOk) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
          )
          Text(
            text = "Hydrostatic LCF: ${if (lOk) "CHECK OK" else comparison.lcfSolution.messageCode}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (lOk) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
          )
        }
      }
    }

    // 5. Result Draft Comparison Table (df New, da New, New Trim)
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
          Text("Result Draft", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
          Text("Table (m)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
          Text("LCF (m)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
          Text("Diff (cm)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
        }

        CompareDraftRow("df New", comparison.tableSolution.newFwdDraftMeters, comparison.lcfSolution.newFwdDraftMeters, comparison.dfDiffCm)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        CompareDraftRow("da New", comparison.tableSolution.newAftDraftMeters, comparison.lcfSolution.newAftDraftMeters, comparison.daDiffCm)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        CompareDraftRow("New Trim", comparison.tableSolution.newTrimMeters, comparison.lcfSolution.newTrimMeters, comparison.trimDiffCm)
      }
    }
  }
}

@Composable
private fun CompareKpiCell(title: String, value: String, modifier: Modifier = Modifier) {
  Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
  }
}

@Composable
private fun CompareDeltaMetric(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
  Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.78f))
    Text(value, style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold), color = accent, maxLines = 1)
  }
}

@Composable
private fun CompareDraftRow(label: String, tableM: Double, lcfM: Double, diffCm: Double) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.2f))
    Text("%.2f".format(tableM), style = MonoNumericStyles.ValueMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    Text("%.2f".format(lcfM), style = MonoNumericStyles.ValueMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    Text(
      text = "%+.1f".format(diffCm),
      style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
      color = if (abs(diffCm) < 0.05) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.9f)
    )
  }
}

internal fun fmtTrimNum(v: Double, decimals: Int): String =
  "%.${decimals}f".format(java.util.Locale.US, v).trimEnd('0').trimEnd('.').let {
    if (it == "-0" || it.isEmpty()) "0" else it
  }
