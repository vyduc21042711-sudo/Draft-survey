package com.example.ui.reports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DraftSurveyCalculator
import com.example.domain.InsightSeverity
import com.example.model.DraftSurvey
import com.example.model.SurveyType
import com.example.model.Vessel
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.displayLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import com.example.ui.theme.vesselFileAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurveyReportScreen(
  survey: DraftSurvey,
  vessel: Vessel,
  onEditSurvey: () -> Unit,
  onRenameSurvey: (String) -> Unit = {},
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val lang = LocalAppLanguage.current
  var showRenameDialog by remember { mutableStateOf(false) }
  var renameText by remember(survey.fileName, survey.displayTitle) {
    mutableStateOf(survey.fileName.ifBlank { survey.displayTitle })
  }
  val summary = remember(vessel, survey, lang) {
    DraftSurveyCalculator.calculateSurvey(vessel, survey, lang)
  }
  val initRes = summary.initialResult
  val finalRes = summary.finalResult
  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val fileAccent = vesselFileAccent(vessel.id, vessel.name, isDark)

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        title = { Text(tr("Chứng thư & Báo cáo tự động", "Draft Survey Certificate & Report")) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Quay lại", "Back"))
          }
        },
        actions = {
          IconButton(onClick = onEditSurvey) {
            Icon(Icons.Filled.Edit, contentDescription = tr("Chỉnh sửa số liệu", "Edit readings"))
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    },
    bottomBar = {
      Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = { ReportExporter.sharePlainTextReport(context, summary, lang) },
            modifier = Modifier.weight(1f).height(50.dp).testTag("share_report_button"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Chia sẻ", "Share"))
          }
          Button(
            onClick = { ReportExporter.printOrExportPdf(context, summary, lang) },
            modifier = Modifier.weight(1.2f).height(50.dp).testTag("export_pdf_button"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Xuất PDF", "Export PDF"))
          }
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 780.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Primary Result Banner with highlighted metric boxes
        item {
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = fileAccent.container,
                    border = BorderStroke(1.dp, fileAccent.border.copy(alpha = 0.7f)),
                    modifier = Modifier.weight(1f, fill = false)
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Icon(
                        Icons.Filled.Description,
                        contentDescription = null,
                        tint = fileAccent.text,
                        modifier = Modifier.size(18.dp)
                      )
                      Text(
                        text = survey.displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = fileAccent.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                  IconButton(
                    onClick = {
                      renameText = survey.fileName.ifBlank { survey.displayTitle }
                      showRenameDialog = true
                    },
                    modifier = Modifier.size(40.dp).testTag("report_rename_survey_btn")
                  ) {
                    Icon(
                      Icons.Filled.Edit,
                      contentDescription = tr("Đổi tên file", "Rename File"),
                      tint = MaterialTheme.colorScheme.primaryContainer,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                }
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.secondary
                ) {
                  Text(
                    text = survey.surveyTypeEnum.displayLabel(lang),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }

              Text(
                text = listOfNotNull(
                  vessel.name.takeIf { it != survey.displayTitle },
                  survey.surveyNumber.takeIf { it.isNotBlank() && it != survey.displayTitle }?.let { "${tr("Số", "No.")}: $it" },
                  survey.portName.takeIf { it.isNotBlank() }?.let { "${tr("Cảng", "Port")} $it" },
                  survey.cargoName.takeIf { it.isNotBlank() }
                ).joinToString(" • ").ifBlank { tr("Hồ sơ giám định mớn nước", "Draft Survey Record") },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primaryContainer
              )

              // Highlighted Primary Cargo & Constant Tiles (Initial & Final only)
              val hasCargo = finalRes != null
              val cargoTileLabel = if (survey.surveyTypeEnum == SurveyType.LOADING) {
                tr("LƯỢNG HÀNG ĐÃ XẾP", "CARGO LOADED")
              } else {
                tr("LƯỢNG HÀNG ĐÃ DỠ", "CARGO DISCHARGED")
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  modifier = Modifier.weight(1.35f)
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = cargoTileLabel,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                      text = if (hasCargo) "${"%.2f".format(summary.cargoWeight)} MT" else tr("Chưa có Final", "Pending Final"),
                      style = MonoNumericStyles.HeroMetric,
                      color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                  }
                }
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.weight(0.95f)
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = tr("HẰNG SỐ TÀU", "SHIP'S CONSTANT"),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                      text = "${"%.2f".format(summary.shipConstant)} MT",
                      style = MonoNumericStyles.ValueLarge.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                  }
                }
              }

              if (summary.blDifference != null && summary.blDifferencePercent != null) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      "${tr("So với B/L", "vs B/L")} (${"%.2f".format(survey.blQuantity)} MT)",
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                      "${if (summary.blDifference >= 0) "+" else ""}${"%.2f".format(summary.blDifference)} MT (${"%.3f".format(summary.blDifferencePercent)}%)",
                      style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                  }
                }
              }
            }
          }
        }

        // Automated Findings Section
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(tr("Phân tích & Đánh giá tự động", "Automated Survey Insights"), style = MaterialTheme.typography.titleMedium)
              summary.insights.forEach { insight ->
                val (bg, fg, icon) = when (insight.severity) {
                  InsightSeverity.SUCCESS -> Triple(
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                    Icons.Filled.CheckCircle
                  )
                  InsightSeverity.WARNING -> Triple(
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                    Icons.Filled.Warning
                  )
                  InsightSeverity.INFO -> Triple(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    Icons.Filled.Info
                  )
                }
                Surface(shape = RoundedCornerShape(12.dp), color = bg) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                  ) {
                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Text(insight.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fg)
                      Text(insight.detail, style = MaterialTheme.typography.bodySmall, color = fg)
                    }
                  }
                }
              }
            }
          }
        }

        // Detailed Comparison Table with highlighted critical rows
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = tr("Bảng đối chiếu chi tiết Initial vs Final", "Detailed Initial vs Final Comparison"),
                style = MaterialTheme.typography.titleMedium
              )
              Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(tr("Chỉ tiêu", "Parameter"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
                Text("Initial", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.85f))
                Text("Final", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.85f))
              }
              HorizontalDivider()

              fun f(d: Double?, dec: Int = 2): String = if (d == null) "—" else "%.${dec}f".format(d)

              ReportRow(tr("Mũi TB (Fwd Mean)", "Fwd Mean (m)"), f(initRes.fwdMean, 3), f(finalRes?.fwdMean, 3))
              ReportRow(tr("Giữa TB (Mid Mean)", "Mid Mean (m)"), f(initRes.midMean, 3), f(finalRes?.midMean, 3))
              ReportRow(tr("Lái TB (Aft Mean)", "Aft Mean (m)"), f(initRes.aftMean, 3), f(finalRes?.aftMean, 3))
              ReportRow(
                tr("Khoảng cách dF/dM/dA (m)", "Mark Dist dF/dM/dA (m)"),
                "${f(initRes.effectiveFwdMarkDist, 2)} / ${f(initRes.effectiveMidMarkDist, 2)} / ${f(initRes.effectiveAftMarkDist, 2)}",
                if (finalRes != null) "${f(finalRes.effectiveFwdMarkDist, 2)} / ${f(finalRes.effectiveMidMarkDist, 2)} / ${f(finalRes.effectiveAftMarkDist, 2)}" else "—"
              )
              ReportRow(tr("Mũi hiệu chỉnh (m)", "Fwd Corrected (m)"), f(initRes.fwdCorrected, 3), f(finalRes?.fwdCorrected, 3))
              ReportRow(tr("Giữa hiệu chỉnh (m)", "Mid Corrected (m)"), f(initRes.midCorrected, 3), f(finalRes?.midCorrected, 3))
              ReportRow(tr("Lái hiệu chỉnh (m)", "Aft Corrected (m)"), f(initRes.aftCorrected, 3), f(finalRes?.aftCorrected, 3))
              ReportRow("True Trim (m / °)", "${f(initRes.trueTrim, 3)} m (${f(initRes.trimAngleDeg, 2)}°)", if (finalRes != null) "${f(finalRes.trueTrim, 3)} m (${f(finalRes.trimAngleDeg, 2)}°)" else "—")
              ReportRow("List / Heel (m / °)", "${f(initRes.listMeters, 3)} m (${f(initRes.listAngleDeg, 2)}°)", if (finalRes != null) "${f(finalRes.listMeters, 3)} m (${f(finalRes.listAngleDeg, 2)}°)" else "—")
              fun fmtHogSagCm(res: com.example.domain.StageCalculationResult?): String = when {
                res == null -> "—"
                res.isSagging -> "Sag +${"%.1f".format(res.hullDeflection * 100.0)} cm"
                res.isHogging -> "Hog ${"%.1f".format(res.hullDeflection * 100.0)} cm"
                else -> "0.0 cm"
              }
              ReportRow(
                tr("Biến dạng (Hog / Sag)", "Deflection (Hog / Sag)"),
                fmtHogSagCm(initRes),
                fmtHogSagCm(finalRes)
              )
              ReportRow(
                label = tr("Mớn D(M/M) (m)", "Mean Draft D(M/M) (m)"),
                initialValue = f(initRes.selectedMeanDraft, 4),
                finalValue = f(finalRes?.selectedMeanDraft, 4),
                bold = true,
                highlighted = true
              )
              ReportRow(tr("Δ Bảng thủy tĩnh", "Hydrostatic Δ (MT)"), f(initRes.displacementTab), f(finalRes?.displacementTab))
              ReportRow("TPC (MT/cm)", f(initRes.tpc), f(finalRes?.tpc))
              ReportRow("LCF (m)", f(initRes.lcf, 3), f(finalRes?.lcf, 3))
              ReportRow(tr("Hiệu chỉnh Δ1", "1st Trim Corr. Δ1"), f(initRes.firstTrimCorrection), f(finalRes?.firstTrimCorrection))
              ReportRow(tr("Hiệu chỉnh Δ2", "2nd Trim Corr. Δ2"), f(initRes.secondTrimCorrection), f(finalRes?.secondTrimCorrection))
              ReportRow(tr("Tỷ trọng nước", "Water Density (SG)"), f(initRes.stage.waterDensity, 4), f(finalRes?.stage?.waterDensity, 4))
              ReportRow(
                label = tr("Δ theo tỷ trọng", "Density Corrected Δ"),
                initialValue = f(initRes.densityCorrectedDisplacement),
                finalValue = f(finalRes?.densityCorrectedDisplacement),
                bold = true,
                highlighted = true
              )
              ReportRow("Ballast Water", f(initRes.stage.ballastWater), f(finalRes?.stage?.ballastWater))
              ReportRow(
                label = tr("FO + DO + FW + Khác", "FO + DO + FW + Others"),
                initialValue = f(initRes.totalDeductibles - initRes.stage.ballastWater),
                finalValue = if (finalRes != null) f(finalRes.totalDeductibles - finalRes.stage.ballastWater) else "—"
              )
              ReportRow(tr("Tổng khấu trừ", "Total Deductibles"), f(initRes.totalDeductibles), f(finalRes?.totalDeductibles), bold = true)
              HorizontalDivider(Modifier.padding(vertical = 2.dp))
              ReportRow(
                label = tr("Net Displacement (MT)", "Net Displacement (MT)"),
                initialValue = f(initRes.netDisplacement),
                finalValue = f(finalRes?.netDisplacement),
                bold = true,
                highlightedSecondary = true
              )
            }
          }
        }
      }
    }
  }

  if (showRenameDialog) {
    AlertDialog(
      onDismissRequest = { showRenameDialog = false },
      title = { Text(tr("Đổi tên file Draft Survey", "Rename Draft Survey File")) },
      text = {
        OutlinedTextField(
          value = renameText,
          onValueChange = { renameText = it },
          label = { Text(tr("Tên file Draft Survey", "Draft Survey File Name")) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("report_rename_survey_input")
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val trimmed = renameText.trim()
            if (trimmed.isNotEmpty()) {
              onRenameSurvey(trimmed)
            }
            showRenameDialog = false
          },
          enabled = renameText.trim().isNotEmpty(),
          modifier = Modifier.testTag("confirm_report_rename_survey_btn")
        ) {
          Text(tr("Lưu tên", "Save Name"))
        }
      },
      dismissButton = {
        TextButton(onClick = { showRenameDialog = false }) { Text(tr("Hủy", "Cancel")) }
      }
    )
  }
}

@Composable
private fun ReportRow(
  label: String,
  initialValue: String,
  finalValue: String,
  bold: Boolean = false,
  highlighted: Boolean = false,
  highlightedSecondary: Boolean = false
) {
  val bgColor = when {
    highlightedSecondary -> MaterialTheme.colorScheme.secondaryContainer
    highlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
    else -> MaterialTheme.colorScheme.surface
  }
  val labelColor = when {
    highlightedSecondary -> MaterialTheme.colorScheme.onSecondaryContainer
    highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }
  val valueColor = when {
    highlightedSecondary -> MaterialTheme.colorScheme.onSecondaryContainer
    bold || highlighted -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurface
  }

  Surface(
    shape = RoundedCornerShape(8.dp),
    color = bgColor,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = if (highlighted || highlightedSecondary) 8.dp else 2.dp, vertical = if (highlighted || highlightedSecondary) 6.dp else 3.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = label,
        style = if (bold) MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
        color = labelColor,
        modifier = Modifier.weight(1.3f)
      )
      Text(
        text = initialValue,
        style = if (bold) MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold) else MonoNumericStyles.ValueSmall,
        textAlign = TextAlign.End,
        color = valueColor,
        modifier = Modifier.weight(0.85f)
      )
      Text(
        text = finalValue,
        style = if (bold) MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold) else MonoNumericStyles.ValueSmall,
        textAlign = TextAlign.End,
        color = if (highlightedSecondary) MaterialTheme.colorScheme.onSecondaryContainer else if (bold) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(0.85f)
      )
    }
  }
}
