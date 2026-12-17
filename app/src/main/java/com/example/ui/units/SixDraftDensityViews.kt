package com.example.ui.units

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DensityDraftCalculator
import com.example.domain.SixDraftDensityResult
import com.example.domain.SixDraftsInput
import com.example.model.DraftStageData
import com.example.model.MeanDraftMode
import com.example.model.Vessel
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import java.util.Locale
import kotlin.math.abs

@Composable
fun SixDraftInputsGrid(
  fwdPortText: String,
  onFwdPortChange: (String) -> Unit,
  fwdStbdText: String,
  onFwdStbdChange: (String) -> Unit,
  midPortText: String,
  onMidPortChange: (String) -> Unit,
  midStbdText: String,
  onMidStbdChange: (String) -> Unit,
  aftPortText: String,
  onAftPortChange: (String) -> Unit,
  aftStbdText: String,
  onAftStbdChange: (String) -> Unit,
  meanMode: MeanDraftMode,
  onMeanModeChange: (MeanDraftMode) -> Unit,
  drafts: SixDraftsInput,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      MeanDraftMode.entries.forEach { mode ->
        val selected = mode == meanMode
        FilterChip(
          selected = selected,
          onClick = { onMeanModeChange(mode) },
          label = {
            Text(
              text = if (mode == MeanDraftMode.QUARTER_MEAN) "Quarter Mean (F+A+6M)/8" else "Simple Mean (F+A+2M)/4",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              style = MaterialTheme.typography.labelSmall
            )
          },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
          ),
          modifier = Modifier.weight(1f).height(40.dp).testTag("six_draft_mean_mode_${mode.code.lowercase()}")
        )
      }
    }

    // Fwd Port / Stbd
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      NumericInputField(
        value = fwdPortText,
        onValueChange = onFwdPortChange,
        label = tr("Mũi Trái (Fwd P)", "Fwd Port"),
        suffix = "m",
        modifier = Modifier.weight(1f).testTag("six_draft_fwd_p")
      )
      NumericInputField(
        value = fwdStbdText,
        onValueChange = onFwdStbdChange,
        label = tr("Mũi Phải (Fwd S)", "Fwd Stbd"),
        suffix = "m",
        modifier = Modifier.weight(1f).testTag("six_draft_fwd_s")
      )
    }

    // Mid Port / Stbd
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      NumericInputField(
        value = midPortText,
        onValueChange = onMidPortChange,
        label = tr("Giữa Trái (Mid P)", "Mid Port"),
        suffix = "m",
        modifier = Modifier.weight(1f).testTag("six_draft_mid_p")
      )
      NumericInputField(
        value = midStbdText,
        onValueChange = onMidStbdChange,
        label = tr("Giữa Phải (Mid S)", "Mid Stbd"),
        suffix = "m",
        modifier = Modifier.weight(1f).testTag("six_draft_mid_s")
      )
    }

    // Aft Port / Stbd
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      NumericInputField(
        value = aftPortText,
        onValueChange = onAftPortChange,
        label = tr("Lái Trái (Aft P)", "Aft Port"),
        suffix = "m",
        modifier = Modifier.weight(1f).testTag("six_draft_aft_p")
      )
      NumericInputField(
        value = aftStbdText,
        onValueChange = onAftStbdChange,
        label = tr("Lái Phải (Aft S)", "Aft Stbd"),
        suffix = "m",
        modifier = Modifier.weight(1f).testTag("six_draft_aft_s")
      )
    }

    // Live computed summary strip
    val deflCm = drafts.hullDeflectionCm
    val deflSign = if (deflCm > 0.05) "+" else if (deflCm < -0.05) "" else ""
    val deflTag = when {
      deflCm > 0.05 -> tr("Võng", "Sag")
      deflCm < -0.05 -> tr("Vồng", "Hog")
      else -> tr("Thẳng", "Even")
    }
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "${tr("Mớn TB:", "Mean:")} ${"%.3f".format(Locale.US, drafts.meanDraft(meanMode))} m",
          style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
          text = "Trim: ${if (drafts.observedTrim >= 0) "+" else ""}${"%.3f".format(Locale.US, drafts.observedTrim)} m",
          style = MonoNumericStyles.ValueSmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
          text = "$deflTag $deflSign${"%.1f".format(Locale.US, deflCm)} cm",
          style = MonoNumericStyles.ValueSmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer
        )
      }
    }
  }
}

@Composable
fun ThreeMeanInputsGrid(
  fwdMeanText: String,
  onFwdMeanChange: (String) -> Unit,
  midMeanText: String,
  onMidMeanChange: (String) -> Unit,
  aftMeanText: String,
  onAftMeanChange: (String) -> Unit,
  meanMode: MeanDraftMode,
  onMeanModeChange: (MeanDraftMode) -> Unit,
  drafts: SixDraftsInput,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      MeanDraftMode.entries.forEach { mode ->
        val selected = mode == meanMode
        FilterChip(
          selected = selected,
          onClick = { onMeanModeChange(mode) },
          label = {
            Text(
              text = if (mode == MeanDraftMode.QUARTER_MEAN) "Quarter Mean (F+A+6M)/8" else "Simple Mean (F+A+2M)/4",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              style = MaterialTheme.typography.labelSmall
            )
          },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
          ),
          modifier = Modifier.weight(1f).height(40.dp).testTag("three_mean_mode_${mode.code.lowercase()}")
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      NumericInputField(
        value = fwdMeanText,
        onValueChange = onFwdMeanChange,
        label = tr("Mũi TB (Fwd)", "Fwd Mean"),
        suffix = "m",
        modifier = Modifier.weight(1f).testTag("three_mean_fwd")
      )
      NumericInputField(
        value = midMeanText,
        onValueChange = onMidMeanChange,
        label = tr("Giữa TB (Mid)", "Mid Mean"),
        suffix = "m",
        modifier = Modifier.weight(1f).testTag("three_mean_mid")
      )
      NumericInputField(
        value = aftMeanText,
        onValueChange = onAftMeanChange,
        label = tr("Lái TB (Aft)", "Aft Mean"),
        suffix = "m",
        modifier = Modifier.weight(1f).testTag("three_mean_aft")
      )
    }

    // Live computed summary strip
    val deflCm = drafts.hullDeflectionCm
    val deflSign = if (deflCm > 0.05) "+" else if (deflCm < -0.05) "" else ""
    val deflTag = when {
      deflCm > 0.5 -> tr("Võng", "Sag")
      deflCm < -0.5 -> tr("Vồng", "Hog")
      else -> tr("Thẳng", "Even")
    }
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "${tr("Mớn TB:", "Mean:")} ${"%.3f".format(Locale.US, drafts.meanDraft(meanMode))} m",
          style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
          text = "Trim: ${if (drafts.observedTrim >= 0) "+" else ""}${"%.3f".format(Locale.US, drafts.observedTrim)} m",
          style = MonoNumericStyles.ValueSmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
          text = "$deflTag $deflSign${"%.1f".format(Locale.US, deflCm)} cm",
          style = MonoNumericStyles.ValueSmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer
        )
      }
    }
  }
}

@Composable
fun SixDraftDensityTableCard(
  sixResult: SixDraftDensityResult,
  preferHydrostatic: Boolean,
  onToggleMethod: (Boolean) -> Unit,
  onShowMessage: (String) -> Unit,
  isThreeMeansMode: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  val clipboard = LocalClipboardManager.current
  val res = sixResult.densityResult
  val hydroDrafts = sixResult.hydrostaticAdjustedDrafts
  val hydroCm = res.hydrostaticChangeCm
  val hasHydro = hydroDrafts != null && hydroCm != null
  val newDrafts = if (preferHydrostatic && hydroDrafts != null && hydroCm != null) hydroDrafts else sixResult.fwaAdjustedDrafts
  val deltaCm = if (preferHydrostatic && hydroDrafts != null && hydroCm != null) hydroCm else res.draftChangeCm
  val deltaSign = if (deltaCm > 1e-6) "+" else if (deltaCm < -1e-6) "-" else ""
  val absDeltaCm = abs(deltaCm)

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = modifier.fillMaxWidth().testTag("six_draft_density_result_card")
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
            text = if (isThreeMeansMode) {
              tr("Bảng 3 Mớn TB Mới (sau đổi Density)", "Updated 3 Mean Drafts (After Density Change)")
            } else {
              tr("Bảng 6 Mớn Nước Mới (sau đổi Density)", "Updated 6 Drafts Table (After Density Change)")
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = if (res.isValid) {
              "${"%.3f".format(Locale.US, res.fromDensity)} → ${"%.3f".format(Locale.US, res.toDensity)} T/m³  •  Δd = $deltaSign${"%.1f".format(Locale.US, absDeltaCm)} cm"
            } else {
              tr("Kiểm tra lại thông số đầu vào", "Check input parameters")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        IconButton(
          onClick = {
            if (res.isValid) {
              val summary = buildString {
                if (isThreeMeansMode) {
                  append("${str(lang, "3 Mớn TB mới tại", "3 New Mean Drafts at")} ρ=${"%.3f".format(Locale.US, res.toDensity)} (Δd=$deltaSign${"%.1f".format(Locale.US, absDeltaCm)} cm):\n")
                  append("Fwd Mean: ${"%.3f".format(Locale.US, newDrafts.fwdMean)} m\n")
                  append("Mid Mean: ${"%.3f".format(Locale.US, newDrafts.midMean)} m\n")
                  append("Aft Mean: ${"%.3f".format(Locale.US, newDrafts.aftMean)} m\n")
                  append("Mean: ${"%.3f".format(Locale.US, newDrafts.meanDraft(sixResult.meanMode))} m")
                } else {
                  append("${str(lang, "6 Mớn mới tại", "6 New Drafts at")} ρ=${"%.3f".format(Locale.US, res.toDensity)} (Δd=$deltaSign${"%.1f".format(Locale.US, absDeltaCm)} cm):\n")
                  append("Fwd P: ${"%.3f".format(Locale.US, newDrafts.fwdPort)} m | Fwd S: ${"%.3f".format(Locale.US, newDrafts.fwdStbd)} m\n")
                  append("Mid P: ${"%.3f".format(Locale.US, newDrafts.midPort)} m | Mid S: ${"%.3f".format(Locale.US, newDrafts.midStbd)} m\n")
                  append("Aft P: ${"%.3f".format(Locale.US, newDrafts.aftPort)} m | Aft S: ${"%.3f".format(Locale.US, newDrafts.aftStbd)} m\n")
                  append("Mean: ${"%.3f".format(Locale.US, newDrafts.meanDraft(sixResult.meanMode))} m")
                }
              }
              clipboard.setText(AnnotatedString(summary))
              onShowMessage(
                if (isThreeMeansMode) {
                  str(lang, "Đã sao chép bảng 3 mớn TB mới.", "Copied updated 3 mean drafts.")
                } else {
                  str(lang, "Đã sao chép bảng 6 mớn mới.", "Copied updated 6 drafts table.")
                }
              )
            }
          },
          modifier = Modifier.size(48.dp).testTag("copy_six_draft_density_button")
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = tr("Sao chép bảng mớn mới", "Copy new drafts"),
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }

      if (hasHydro) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FilterChip(
            selected = !preferHydrostatic,
            onClick = { onToggleMethod(false) },
            label = { Text(tr("Theo FWA / DWA", "By FWA / DWA"), maxLines = 1) },
            modifier = Modifier.weight(1f).height(40.dp).testTag("six_draft_method_fwa")
          )
          FilterChip(
            selected = preferHydrostatic,
            onClick = { onToggleMethod(true) },
            leadingIcon = { Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(tr("Bảng Thủy Tĩnh", "Hydrostatic Curve"), maxLines = 1) },
            modifier = Modifier.weight(1f).height(40.dp).testTag("six_draft_method_hydro")
          )
        }
      }

      if (isThreeMeansMode) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = tr("Vị trí", "Position"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.9f)
          )
          Text(
            text = tr("Mớn cũ (ρ₁)", "Old Mean (ρ₁)"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
          )
          Text(
            text = tr("Mớn mới (ρ₂)", "New Mean (ρ₂)"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
          )
        }
        HorizontalDivider()
        ThreeMeanComparisonRow(
          label = tr("Mũi TB (Fwd)", "Fwd Mean"),
          oldMean = sixResult.originalDrafts.fwdMean,
          newMean = newDrafts.fwdMean,
          isValid = res.isValid,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ThreeMeanComparisonRow(
          label = tr("Giữa TB (Mid)", "Mid Mean"),
          oldMean = sixResult.originalDrafts.midMean,
          newMean = newDrafts.midMean,
          isValid = res.isValid,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ThreeMeanComparisonRow(
          label = tr("Lái TB (Aft)", "Aft Mean"),
          oldMean = sixResult.originalDrafts.aftMean,
          newMean = newDrafts.aftMean,
          isValid = res.isValid,
        )
      } else {
        // Column headers: Position | Port | Starboard
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = tr("Vị trí", "Position"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.75f)
          )
          Text(
            text = tr("Trái (Port)", "Port (L)"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
          )
          Text(
            text = tr("Phải (Stbd)", "Stbd (R)"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
          )
        }

        HorizontalDivider()

        SixDraftComparisonRow(
          label = tr("Mũi (Fwd)", "Fwd"),
          oldPort = sixResult.originalDrafts.fwdPort,
          newPort = newDrafts.fwdPort,
          oldStbd = sixResult.originalDrafts.fwdStbd,
          newStbd = newDrafts.fwdStbd,
          isValid = res.isValid,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        SixDraftComparisonRow(
          label = tr("Giữa (Mid)", "Mid"),
          oldPort = sixResult.originalDrafts.midPort,
          newPort = newDrafts.midPort,
          oldStbd = sixResult.originalDrafts.midStbd,
          newStbd = newDrafts.midStbd,
          isValid = res.isValid,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        SixDraftComparisonRow(
          label = tr("Lái (Aft)", "Aft"),
          oldPort = sixResult.originalDrafts.aftPort,
          newPort = newDrafts.aftPort,
          oldStbd = sixResult.originalDrafts.aftStbd,
          newStbd = newDrafts.aftStbd,
          isValid = res.isValid,
        )
      }

      // Mean Drafts Summary Strip
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column {
            Text(tr("Mũi TB mới", "New Fwd Mean"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(
              text = if (res.isValid) "${"%.3f".format(Locale.US, newDrafts.fwdMean)} m" else "--",
              style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
          }
          Column {
            Text(tr("Giữa TB mới", "New Mid Mean"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(
              text = if (res.isValid) "${"%.3f".format(Locale.US, newDrafts.midMean)} m" else "--",
              style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
          }
          Column {
            Text(tr("Lái TB mới", "New Aft Mean"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(
              text = if (res.isValid) "${"%.3f".format(Locale.US, newDrafts.aftMean)} m" else "--",
              style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SixDraftComparisonRow(
  label: String,
  oldPort: Double,
  newPort: Double,
  oldStbd: Double,
  newStbd: Double,
  isValid: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.weight(0.75f)
    )
    Column(
      horizontalAlignment = Alignment.End,
      modifier = Modifier.weight(1f)
    ) {
      Text(
        text = if (isValid) "${"%.3f".format(Locale.US, newPort)} m" else "--",
        style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary
      )
      Text(
        text = "${tr("Cũ", "Old")}: ${"%.3f".format(Locale.US, oldPort)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    Column(
      horizontalAlignment = Alignment.End,
      modifier = Modifier.weight(1f)
    ) {
      Text(
        text = if (isValid) "${"%.3f".format(Locale.US, newStbd)} m" else "--",
        style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary
      )
      Text(
        text = "${tr("Cũ", "Old")}: ${"%.3f".format(Locale.US, oldStbd)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun ThreeMeanComparisonRow(
  label: String,
  oldMean: Double,
  newMean: Double,
  isValid: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.weight(0.9f)
    )
    Text(
      text = "${"%.3f".format(Locale.US, oldMean)} m",
      style = MonoNumericStyles.ValueMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(1f)
    )
    Text(
      text = if (isValid) "${"%.3f".format(Locale.US, newMean)} m" else "--",
      style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.primary,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(1f)
    )
  }
}

@Composable
fun AttitudeResultsCard(
  drafts: SixDraftsInput,
  vesselLbp: Double,
  vesselBreadth: Double,
  showSixStationHeel: Boolean,
  isValid: Boolean,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = LocalAppLanguage.current
  val clipboard = LocalClipboardManager.current

  val trimM = drafts.observedTrim
  val trimCm = trimM * 100.0
  val trimDeg = drafts.trimAngleDeg(vesselLbp)
  val trimStatus = when {
    trimM > 0.01 -> tr("Chúi lái (By Stern +)", "By Stern (+)")
    trimM < -0.01 -> tr("Chúi mũi (By Bow −)", "By Bow (−)")
    else -> tr("Cân bằng (Even Keel)", "Even Keel")
  }

  val hogSagCm = drafts.hullDeflectionCm
  val hogSagM = drafts.hullDeflectionMeters
  val hogSagStatus = when {
    drafts.isSagging -> tr("Võng (Sagging +)", "Sagging (+)")
    drafts.isHogging -> tr("Vồng (Hogging −)", "Hogging (−)")
    else -> tr("Thân thẳng (Straight)", "Straight Hull")
  }

  val listM = drafts.listMeters
  val listCm = listM * 100.0
  val listDeg = drafts.listAngleDeg(vesselBreadth)
  val heelStatus = when {
    listM > 0.005 -> tr("Nghiêng Phải (Stbd +)", "Stbd Heel (+)")
    listM < -0.005 -> tr("Nghiêng Trái (Port −)", "Port Heel (−)")
    else -> tr("Thẳng đứng (Upright)", "Upright")
  }

  fun fmtSigned(v: Double, decimals: Int): String =
    if (v >= 0) "+${"%.${decimals}f".format(Locale.US, v)}" else "${"%.${decimals}f".format(Locale.US, v)}"

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier.fillMaxWidth().testTag("attitude_results_card")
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
            text = tr("Kết quả Trim • Hog/Sag • Heeling", "Trim • Hog/Sag • Heeling Analysis"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = tr(
              "LBP ${"%.1f".format(Locale.US, vesselLbp)}m • B ${"%.1f".format(Locale.US, vesselBreadth)}m",
              "LBP ${"%.1f".format(Locale.US, vesselLbp)}m • Breadth ${"%.1f".format(Locale.US, vesselBreadth)}m"
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        IconButton(
          onClick = {
            if (isValid) {
              val summary = buildString {
                append("Trim: ${fmtSigned(trimM, 3)} m (${fmtSigned(trimDeg, 2)}°)\n")
                append("Hog/Sag: ${fmtSigned(hogSagCm, 1)} cm (${fmtSigned(hogSagM, 3)} m)\n")
                append("Heeling/List: ${fmtSigned(listDeg, 2)}° (${fmtSigned(listCm, 1)} cm)")
              }
              clipboard.setText(AnnotatedString(summary))
              onShowMessage(str(lang, "Đã sao chép kết quả Trim, Hog/Sag & Heeling.", "Copied Trim, Hog/Sag & Heeling summary."))
            }
          },
          modifier = Modifier.size(48.dp).testTag("copy_attitude_results_btn")
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = tr("Sao chép Trim, Hog/Sag & Heeling", "Copy Trim, Hog/Sag & Heeling"),
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }

      // 3-column metrics row: Trim | Hog/Sag (cm) | Heeling
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        AttitudeMetricBox(
          title = tr("Độ chúi (Trim)", "Trim"),
          mainValue = if (isValid) "${fmtSigned(trimM, 3)} m" else "--",
          subValue = if (isValid) "${fmtSigned(trimCm, 1)} cm • ${fmtSigned(trimDeg, 2)}°" else "--",
          badgeText = trimStatus,
          highlighted = abs(trimM) > 0.01,
          testTag = "attitude_trim_value",
          modifier = Modifier.weight(1f)
        )
        AttitudeMetricBox(
          title = tr("Võng / Vồng", "Hog / Sag"),
          mainValue = if (isValid) "${fmtSigned(hogSagCm, 1)} cm" else "--",
          subValue = if (isValid) "${fmtSigned(hogSagM, 3)} m" else "--",
          badgeText = hogSagStatus,
          highlighted = drafts.isSagging || drafts.isHogging,
          testTag = "attitude_hogsag_value",
          modifier = Modifier.weight(1f)
        )
        AttitudeMetricBox(
          title = tr("Nghiêng (Heel)", "Heeling / List"),
          mainValue = if (isValid) "${fmtSigned(listDeg, 2)}°" else "--",
          subValue = if (isValid) "${fmtSigned(listCm, 1)} cm (${fmtSigned(listM, 3)} m)" else "--",
          badgeText = heelStatus,
          highlighted = abs(listM) > 0.005,
          testTag = "attitude_heel_value",
          modifier = Modifier.weight(1f)
        )
      }

      // Detailed breakdown formulas
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = "${tr("• Trim = Lái TB − Mũi TB =", "• Trim = Aft Mean − Fwd Mean =")} ${"%.3f".format(Locale.US, drafts.aftMean)} − ${"%.3f".format(Locale.US, drafts.fwdMean)} = ${fmtSigned(trimM, 3)} m",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "${tr("• Hog/Sag = Giữa TB − (Mũi+Lái)/2 =", "• Hog/Sag = Mid Mean − (Fwd+Aft)/2 =")} ${"%.3f".format(Locale.US, drafts.midMean)} − ${"%.3f".format(Locale.US, drafts.endsMean)} = ${fmtSigned(hogSagCm, 1)} cm",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          if (showSixStationHeel) {
            Text(
              text = "${tr("• Heeling từng trạm (Phải − Trái):", "• Station Heel (Stbd − Port):")} " +
                "${tr("Mũi", "Fwd")} ${fmtSigned(drafts.fwdHeelMeters * 100.0, 1)} cm • " +
                "${tr("Giữa", "Mid")} ${fmtSigned(drafts.midHeelMeters * 100.0, 1)} cm • " +
                "${tr("Lái", "Aft")} ${fmtSigned(drafts.aftHeelMeters * 100.0, 1)} cm",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            Text(
              text = tr(
                "• Chế độ Mớn TB coi Trái = Phải (Heeling = 0.00°). Chọn \"6 Mớn (T/P)\" để đo độ nghiêng ngang.",
                "• Mean draft mode assumes Port = Stbd (Heeling = 0.00°). Switch to \"All 6 Drafts (P/S)\" to compute transverse heel."
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AttitudeMetricBox(
  title: String,
  mainValue: String,
  subValue: String,
  badgeText: String,
  highlighted: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (highlighted) {
      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    },
    border = BorderStroke(
      width = 1.dp,
      color = if (highlighted) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
      } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
      }
    ),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = mainValue,
        style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
        color = if (highlighted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag(testTag)
      )
      Text(
        text = subValue,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = badgeText,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (highlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun SixDraftDensityConverterDialog(
  vessel: Vessel,
  stage: DraftStageData,
  meanMode: MeanDraftMode,
  onDismiss: () -> Unit,
  onApplyAdjustedStage: (DraftStageData) -> Unit,
) {
  val initialFromDensity = if (stage.waterDensity > 0.5) stage.waterDensity else vessel.stdDensity
  var fromDensityText by remember { mutableStateOf("%.3f".format(Locale.US, initialFromDensity)) }
  var toDensityText by remember {
    mutableStateOf(if (abs(initialFromDensity - 1.000) < 0.002) "1.025" else "1.000")
  }
  var preferHydrostatic by remember { mutableStateOf(vessel.hydrostaticRows.isNotEmpty()) }

  val fromDensity = fromDensityText.toDoubleOrNull() ?: 0.0
  val toDensity = toDensityText.toDoubleOrNull() ?: 0.0
  val drafts = remember(stage) { SixDraftsInput.fromStage(stage) }

  val sixResult = remember(vessel, drafts, meanMode, fromDensity, toDensity) {
    DensityDraftCalculator.calculateSixDraftsWithVessel(
      vessel = vessel,
      drafts = drafts,
      meanMode = meanMode,
      fromDensity = fromDensity,
      toDensity = toDensity,
    )
  }

  val hydroDrafts = sixResult.hydrostaticAdjustedDrafts
  val hydroCm = sixResult.densityResult.hydrostaticChangeCm
  val hasHydro = hydroDrafts != null && hydroCm != null
  val activeNewDrafts = if (preferHydrostatic && hydroDrafts != null && hydroCm != null) {
    hydroDrafts
  } else {
    sixResult.fwaAdjustedDrafts
  }
  val activeDeltaCm = if (preferHydrostatic && hydroDrafts != null && hydroCm != null) {
    hydroCm
  } else {
    sixResult.densityResult.draftChangeCm
  }
  val sign = if (activeDeltaCm > 1e-6) "+" else if (activeDeltaCm < -1e-6) "-" else ""

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = tr("Đổi cả 6 mớn theo tỷ trọng", "Adjust All 6 Drafts by Density"),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = tr(
            "Quy đổi đồng bộ cả 6 mớn (Mũi/Giữa/Lái • Trái/Phải) từ tỷ trọng hiện tại sang tỷ trọng mới theo bảng thủy tĩnh của tàu ${vessel.name}.",
            "Shift all 6 observed drafts (Fwd/Mid/Aft • Port/Stbd) to a target water density using ${vessel.name}'s hydrostatic table."
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          NumericInputField(
            value = fromDensityText,
            onValueChange = { fromDensityText = it },
            label = tr("ρ₁ Hiện tại", "From ρ₁"),
            suffix = "",
            modifier = Modifier.weight(1f).testTag("stage_density_from_input")
          )
          IconButton(
            onClick = {
              val prev = fromDensityText
              fromDensityText = toDensityText
              toDensityText = prev
            },
            modifier = Modifier.size(44.dp)
          ) {
            Icon(Icons.Filled.SwapHoriz, contentDescription = tr("Đảo tỷ trọng", "Swap densities"))
          }
          NumericInputField(
            value = toDensityText,
            onValueChange = { toDensityText = it },
            label = tr("ρ₂ Đích mới", "To ρ₂"),
            suffix = "",
            modifier = Modifier.weight(1f).testTag("stage_density_to_input")
          )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          val quickTargets = listOf("1.000" to "Ngọt 1.000", "1.010" to "Lợ 1.010", "1.015" to "Lợ 1.015", "1.025" to "Biển 1.025")
          items(quickTargets) { (valStr, lbl) ->
            FilterChip(
              selected = toDensityText == valStr,
              onClick = { toDensityText = valStr },
              label = { Text(lbl, maxLines = 1) },
              modifier = Modifier.height(36.dp)
            )
          }
        }

        if (hasHydro) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
              selected = !preferHydrostatic,
              onClick = { preferHydrostatic = false },
              label = { Text("FWA/DWA", maxLines = 1) },
              modifier = Modifier.weight(1f).height(38.dp)
            )
            FilterChip(
              selected = preferHydrostatic,
              onClick = { preferHydrostatic = true },
              label = { Text(tr("Bảng thủy tĩnh", "Hydrostatic"), maxLines = 1) },
              modifier = Modifier.weight(1f).height(38.dp)
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = if (sixResult.densityResult.isValid) {
                "${tr("Biến thiên mớn:", "Draft Shift:")} $sign${"%.1f".format(Locale.US, abs(activeDeltaCm))} cm  (FWA: ${"%.1f".format(Locale.US, sixResult.densityResult.fwaCm)} cm)"
              } else {
                tr("Nhập đầy đủ 6 mớn & tỷ trọng hợp lệ", "Enter valid 6 drafts & densities")
              },
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
            SixDraftComparisonRow(
              label = tr("Mũi", "Fwd"),
              oldPort = drafts.fwdPort,
              newPort = activeNewDrafts.fwdPort,
              oldStbd = drafts.fwdStbd,
              newStbd = activeNewDrafts.fwdStbd,
              isValid = sixResult.densityResult.isValid,
            )
            SixDraftComparisonRow(
              label = tr("Giữa", "Mid"),
              oldPort = drafts.midPort,
              newPort = activeNewDrafts.midPort,
              oldStbd = drafts.midStbd,
              newStbd = activeNewDrafts.midStbd,
              isValid = sixResult.densityResult.isValid,
            )
            SixDraftComparisonRow(
              label = tr("Lái", "Aft"),
              oldPort = drafts.aftPort,
              newPort = activeNewDrafts.aftPort,
              oldStbd = drafts.aftStbd,
              newStbd = activeNewDrafts.aftStbd,
              isValid = sixResult.densityResult.isValid,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (sixResult.densityResult.isValid) {
            val rounded = SixDraftsInput(
              fwdPort = kotlin.math.round(activeNewDrafts.fwdPort * 1000.0) / 1000.0,
              fwdStbd = kotlin.math.round(activeNewDrafts.fwdStbd * 1000.0) / 1000.0,
              midPort = kotlin.math.round(activeNewDrafts.midPort * 1000.0) / 1000.0,
              midStbd = kotlin.math.round(activeNewDrafts.midStbd * 1000.0) / 1000.0,
              aftPort = kotlin.math.round(activeNewDrafts.aftPort * 1000.0) / 1000.0,
              aftStbd = kotlin.math.round(activeNewDrafts.aftStbd * 1000.0) / 1000.0,
            )
            onApplyAdjustedStage(rounded.applyToStage(stage, toDensity.coerceIn(0.95, 1.1)))
          }
        },
        enabled = sixResult.densityResult.isValid && drafts.meanDraft(meanMode) > 0.0,
        modifier = Modifier.testTag("apply_six_draft_density_btn")
      ) {
        Text(tr("Áp dụng 6 mớn & ρ mới", "Apply 6 Drafts & New ρ"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(tr("Hủy", "Cancel"))
      }
    }
  )
}
