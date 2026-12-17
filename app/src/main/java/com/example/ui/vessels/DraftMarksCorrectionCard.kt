package com.example.ui.vessels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppLanguage
import com.example.model.DraftMarkRules
import com.example.model.DraftMarkStep
import com.example.ui.components.clearOnFocus
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

private val BpCardBg = Color(0xFF0D1B2A)
private val BpCardBorder = Color(0xFF233852)
private val BpCellBg = Color(0xFF132437)
private val BpCellBorder = Color(0xFF2D4461)
private val BpActiveHeaderBg = Color(0xFF103752)
private val BpGold = Color(0xFFF3BA2F)
private val BpCyan = Color(0xFF38BDF8)
private val BpGreen = Color(0xFF68E365)
private val BpRed = Color(0xFFFF6B6B)
private val BpMuted = Color(0xFF8FA3BA)
private val BpInfoBg = Color(0xFF0A1624)

@Composable
fun DraftMarksCorrectionCard(
  fwdBaseDist: Double,
  midBaseDist: Double,
  aftBaseDist: Double,
  markRules: DraftMarkRules,
  onUpdateBaseDistances: (fwd: Double, mid: Double, aft: Double) -> Unit,
  onUpdateMarkRules: (DraftMarkRules) -> Unit,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  val case2Count = listOf(
    markRules.fwdSteps.isNotEmpty(),
    markRules.midSteps.isNotEmpty(),
    markRules.aftSteps.isNotEmpty()
  ).count { it }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = BpCardBg,
    border = BorderStroke(1.2.dp, BpCardBorder),
    modifier = modifier
      .fillMaxWidth()
      .testTag("draft_marks_correction_card")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            Icons.Filled.Straighten,
            contentDescription = null,
            tint = BpGold,
            modifier = Modifier.size(18.dp)
          )
          Column {
            Text(
              text = tr(
                "KHOẢNG CÁCH 3 MỚN (F / M / A)",
                "3-STATION DRAFT MARKS (F / M / A)"
              ),
              color = BpGold,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 13.5.sp,
              letterSpacing = 0.8.sp
            )
            Text(
              text = tr(
                "Mỗi mớn có 2 trường hợp riêng biệt • Tự nhảy khi đọc đến ngưỡng",
                "2 separate cases per station • Auto-switch by draft reading"
              ),
              color = BpMuted,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        if (case2Count > 0) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = BpActiveHeaderBg,
            border = BorderStroke(1.dp, BpCyan.copy(alpha = 0.7f))
          ) {
            Text(
              text = "$case2Count/3 TH 2",
              color = BpCyan,
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }

      // Station 1: Forward (F)
      StationTwoCaseCard(
        stationCode = "F",
        stationTitle = tr("F — Mũi (Fwd)", "F — Forward (Fwd)"),
        baseDist = fwdBaseDist,
        onBaseDistChange = { newFwd ->
          onUpdateBaseDistances(newFwd, midBaseDist, aftBaseDist)
        },
        case2Step = markRules.fwdSteps.firstOrNull(),
        onCase2Change = { updatedStep ->
          onUpdateMarkRules(
            markRules.copy(fwdSteps = if (updatedStep == null) emptyList() else listOf(updatedStep))
          )
        },
        tagPrefix = "station_case_fwd"
      )

      // Station 2: Midship (M)
      StationTwoCaseCard(
        stationCode = "M",
        stationTitle = tr("M — Giữa (Mid)", "M — Midship (Mid)"),
        baseDist = midBaseDist,
        onBaseDistChange = { newMid ->
          onUpdateBaseDistances(fwdBaseDist, newMid, aftBaseDist)
        },
        case2Step = markRules.midSteps.firstOrNull(),
        onCase2Change = { updatedStep ->
          onUpdateMarkRules(
            markRules.copy(midSteps = if (updatedStep == null) emptyList() else listOf(updatedStep))
          )
        },
        tagPrefix = "station_case_mid"
      )

      // Station 3: Aft (A)
      StationTwoCaseCard(
        stationCode = "A",
        stationTitle = tr("A — Lái (Aft)", "A — Aft (Aft)"),
        baseDist = aftBaseDist,
        onBaseDistChange = { newAft ->
          onUpdateBaseDistances(fwdBaseDist, midBaseDist, newAft)
        },
        case2Step = markRules.aftSteps.firstOrNull(),
        onCase2Change = { updatedStep ->
          onUpdateMarkRules(
            markRules.copy(aftSteps = if (updatedStep == null) emptyList() else listOf(updatedStep))
          )
        },
        tagPrefix = "station_case_aft"
      )

      // Sign Convention Box
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = BpInfoBg,
        border = BorderStroke(1.dp, BpCellBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              Icons.Filled.Info,
              contentDescription = null,
              tint = BpCyan,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = if (lang == AppLanguage.VIETNAMESE) "QUY ƯỚC DẤU (SIGN CONVENTION)" else "SIGN CONVENTION",
              color = BpCyan,
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.8.sp
            )
          }

          SignConventionLine(
            station = "F",
            positiveText = if (lang == AppLanguage.VIETNAMESE) "Sau F.P. (Aft of F.P.)" else "Aft of F.P.",
            negativeText = if (lang == AppLanguage.VIETNAMESE) "Trước F.P. (Fwd of F.P.)" else "Fwd of F.P."
          )
          SignConventionLine(
            station = "M",
            positiveText = if (lang == AppLanguage.VIETNAMESE) "Trước M.P. (Fwd of M.P.)" else "Fwd of M.P.",
            negativeText = if (lang == AppLanguage.VIETNAMESE) "Sau M.P. (Aft of M.P.)" else "Aft of M.P."
          )
          SignConventionLine(
            station = "A",
            positiveText = if (lang == AppLanguage.VIETNAMESE) "Trước A.P. (Fwd of A.P.)" else "Fwd of A.P.",
            negativeText = if (lang == AppLanguage.VIETNAMESE) "Sau A.P. (Aft of A.P.)" else "Aft of A.P."
          )
        }
      }
    }
  }
}

@Composable
private fun StationTwoCaseCard(
  stationCode: String,
  stationTitle: String,
  baseDist: Double,
  onBaseDistChange: (Double) -> Unit,
  case2Step: DraftMarkStep?,
  onCase2Change: (DraftMarkStep?) -> Unit,
  tagPrefix: String
) {
  val isCase2Enabled = case2Step != null
  var dist1Text by remember { mutableStateOf(formatCleanDraftMark(baseDist)) }
  var thresholdText by remember { mutableStateOf(formatCleanDraftMark(case2Step?.fromDraft ?: 9.0)) }
  var dist2Text by remember { mutableStateOf(formatCleanDraftMark(case2Step?.markDist ?: baseDist)) }
  var strictGreater by remember { mutableStateOf(case2Step?.strictGreater ?: true) }

  LaunchedEffect(baseDist) {
    val parsed = dist1Text.toDoubleOrNull()
    if ((parsed == null || abs(parsed - baseDist) > 1e-5) && dist1Text.isNotEmpty() && dist1Text != "-") {
      dist1Text = formatCleanDraftMark(baseDist)
    }
  }

  LaunchedEffect(case2Step?.fromDraft, case2Step?.markDist, case2Step?.strictGreater) {
    if (case2Step != null) {
      val parsedThr = thresholdText.toDoubleOrNull()
      if ((parsedThr == null || abs(parsedThr - case2Step.fromDraft) > 1e-5) && thresholdText.isNotEmpty()) {
        thresholdText = formatCleanDraftMark(case2Step.fromDraft)
      }
      val parsedDist = dist2Text.toDoubleOrNull()
      if ((parsedDist == null || abs(parsedDist - case2Step.markDist) > 1e-5) && dist2Text.isNotEmpty() && dist2Text != "-") {
        dist2Text = formatCleanDraftMark(case2Step.markDist)
      }
      strictGreater = case2Step.strictGreater
    }
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isCase2Enabled) BpActiveHeaderBg.copy(alpha = 0.42f) else BpInfoBg,
    border = BorderStroke(1.1.dp, if (isCase2Enabled) BpCyan.copy(alpha = 0.72f) else BpCellBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(tagPrefix)
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // Station title + TH 2 toggle switch
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stationTitle,
          color = BpGreen,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 13.sp,
          modifier = Modifier.weight(1f)
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = tr("Bật TH 2", "Case 2"),
            color = if (isCase2Enabled) BpCyan else BpMuted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
          )
          Switch(
            checked = isCase2Enabled,
            onCheckedChange = { checked ->
              if (checked) {
                val initThr = thresholdText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 9.0
                val initDist2 = dist2Text.toDoubleOrNull()?.coerceIn(-50.0, 50.0) ?: baseDist
                thresholdText = formatCleanDraftMark(initThr)
                dist2Text = formatCleanDraftMark(initDist2)
                onCase2Change(
                  DraftMarkStep(
                    fromDraft = initThr,
                    markDist = initDist2,
                    strictGreater = strictGreater
                  )
                )
              } else {
                onCase2Change(null)
              }
            },
            colors = SwitchDefaults.colors(
              checkedThumbColor = BpCardBg,
              checkedTrackColor = BpCyan,
              uncheckedThumbColor = BpMuted,
              uncheckedTrackColor = BpCellBg
            ),
            modifier = Modifier.testTag("${tagPrefix}_switch")
          )
        }
      }

      // Case 1 (TH 1) — Direct separate input
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = BpCellBg,
          border = BorderStroke(1.dp, BpGreen.copy(alpha = 0.65f)),
          modifier = Modifier.widthIn(min = 52.dp)
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "TH 1",
              color = BpGreen,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isCase2Enabled) {
              val inv = if (strictGreater) "≤" else "<"
              val thrShow = formatCleanDraftMark(case2Step?.fromDraft ?: 9.0)
              tr("Mặc định (khi đọc $inv $thrShow m)", "Base (when draft $inv $thrShow m)")
            } else {
              tr("Mặc định (luôn áp dụng)", "Default (always active)")
            },
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = tr("Khoảng cách d${stationCode}₁ tới trụ", "Distance d${stationCode}₁ to perp."),
            color = BpMuted,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        BlueprintInlineNumberBox(
          value = dist1Text,
          onValueChange = { raw ->
            val norm = raw.replace(',', '.')
            if (norm.isEmpty() || norm == "-" || norm.matches(Regex("^-?\\d*(\\.\\d*)?$"))) {
              dist1Text = norm
              val parsed = norm.toDoubleOrNull()
              if (parsed != null) {
                onBaseDistChange(parsed.coerceIn(-50.0, 50.0))
              } else if (norm.isEmpty()) {
                onBaseDistChange(0.0)
              }
            }
          },
          label = "d${stationCode}₁",
          suffix = "m",
          modifier = Modifier.widthIn(min = 116.dp, max = 138.dp),
          testTag = "${tagPrefix}_dist1_input"
        )
      }

      // Case 2 (TH 2) — Direct separate input with draft threshold (> or >=)
      if (case2Step != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = BpActiveHeaderBg,
            border = BorderStroke(1.dp, BpCyan),
            modifier = Modifier.widthIn(min = 52.dp)
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "TH 2",
                color = BpCyan,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }
          }

          // Operator toggle (> or >=)
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = BpCellBg,
            border = BorderStroke(1.2.dp, BpCyan),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .widthIn(min = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable {
                val nextStrict = !strictGreater
                strictGreater = nextStrict
                onCase2Change(case2Step.copy(strictGreater = nextStrict))
              }
              .testTag("${tagPrefix}_op_btn")
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 12.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (strictGreater) ">" else "≥",
                color = BpCyan,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
              )
            }
          }

          // Threshold draft input
          BlueprintInlineNumberBox(
            value = thresholdText,
            onValueChange = { raw ->
              val norm = raw.replace(',', '.')
              if (norm.isEmpty() || norm.matches(Regex("^\\d*(\\.\\d*)?$"))) {
                thresholdText = norm
                val parsed = norm.toDoubleOrNull()
                if (parsed != null) {
                  onCase2Change(case2Step.copy(fromDraft = parsed.coerceAtLeast(0.0)))
                }
              }
            },
            label = tr("Khi mớn", "When draft"),
            suffix = "m",
            modifier = Modifier.weight(1f),
            testTag = "${tagPrefix}_threshold_input"
          )

          // New mark distance d2 input
          BlueprintInlineNumberBox(
            value = dist2Text,
            onValueChange = { raw ->
              val norm = raw.replace(',', '.')
              if (norm.isEmpty() || norm == "-" || norm.matches(Regex("^-?\\d*(\\.\\d*)?$"))) {
                dist2Text = norm
                val parsed = norm.toDoubleOrNull()
                if (parsed != null) {
                  onCase2Change(case2Step.copy(markDist = parsed.coerceIn(-50.0, 50.0)))
                }
              }
            },
            label = "d${stationCode}₂",
            suffix = "m",
            modifier = Modifier.weight(1f),
            testTag = "${tagPrefix}_dist2_input"
          )
        }

        val opTxt = if (case2Step.strictGreater) ">" else "≥"
        val inverseOp = if (case2Step.strictGreater) "≤" else "<"
        val thrFmt = formatCleanDraftMark(case2Step.fromDraft)
        Text(
          text = tr(
            "• Tự nhảy: Đọc $inverseOp $thrFmt m → ${formatSignedClean(baseDist)} m   |   $opTxt $thrFmt m → ${formatSignedClean(case2Step.markDist)} m",
            "• Auto: Draft $inverseOp $thrFmt m → ${formatSignedClean(baseDist)} m   |   $opTxt $thrFmt m → ${formatSignedClean(case2Step.markDist)} m"
          ),
          color = BpCyan,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

@Composable
private fun SignConventionLine(
  station: String,
  positiveText: String,
  negativeText: String
) {
  val annotated = buildAnnotatedString {
    withStyle(SpanStyle(color = BpGreen, fontWeight = FontWeight.ExtraBold)) {
      append("$station — ")
    }
    withStyle(SpanStyle(color = BpGreen, fontWeight = FontWeight.SemiBold)) {
      append("$positiveText (+)")
    }
    withStyle(SpanStyle(color = BpMuted)) {
      append("  |  ")
    }
    withStyle(SpanStyle(color = BpRed, fontWeight = FontWeight.SemiBold)) {
      append("$negativeText (-)")
    }
  }
  Text(
    text = annotated,
    fontSize = 12.sp,
    lineHeight = 17.sp
  )
}

@Composable
private fun BlueprintInlineNumberBox(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  suffix: String,
  modifier: Modifier = Modifier,
  testTag: String
) {
  Column(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(BpCellBg)
      .border(1.1.dp, BpCellBorder, RoundedCornerShape(10.dp))
      .padding(horizontal = 9.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.Center
  ) {
    Text(
      text = label,
      color = BpMuted,
      fontSize = 10.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
          color = Color.White,
          fontSize = 14.5.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace
        ),
        cursorBrush = SolidColor(BpCyan),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
          .weight(1f)
          .clearOnFocus(value) { onValueChange("") }
          .testTag(testTag)
      )
      Text(
        text = suffix,
        color = BpGold,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold
      )
    }
  }
}

internal fun formatSignedClean(value: Double): String {
  if (abs(value) < 1e-6) return "0"
  val clean = BigDecimal.valueOf(value)
    .setScale(3, RoundingMode.HALF_UP)
    .stripTrailingZeros()
    .toPlainString()
  return if (value > 0.0) "+$clean" else clean
}

private fun formatCleanDraftMark(value: Double): String {
  if (abs(value) < 1e-6) return "0"
  return BigDecimal.valueOf(value)
    .setScale(3, RoundingMode.HALF_UP)
    .stripTrailingZeros()
    .toPlainString()
}
