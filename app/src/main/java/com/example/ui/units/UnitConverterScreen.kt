package com.example.ui.units

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.domain.MeasurementUnit
import com.example.domain.UnitCategory
import com.example.domain.UnitConverterEngine
import com.example.model.DraftSurvey
import com.example.model.TrimmingProject
import com.example.model.Vessel
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.chipLabel
import com.example.ui.i18n.displayName
import com.example.ui.i18n.str
import com.example.ui.i18n.subtitle
import com.example.ui.i18n.title
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import com.example.ui.trimming.HoldTrimmingCalculatorSection

data class QuickCargoReference(
  val label: String,
  val metricTons: Double
)

private enum class ConverterToolMode {
  UNIT_CONVERTER,
  DENSITY_DRAFT,
  HOLD_TRIMMING
}

@Composable
fun UnitConverterScreen(
  quickCargoReferences: List<QuickCargoReference>,
  vessels: List<Vessel> = emptyList(),
  surveys: List<DraftSurvey> = emptyList(),
  savedTrimmingProjects: List<TrimmingProject> = emptyList(),
  onSaveTrimmingProject: (TrimmingProject, (String) -> Unit) -> Unit = { _, _ -> },
  onDeleteTrimmingProject: (String) -> Unit = {},
  onUpdateVessel: (Vessel) -> Unit = {},
  onEditVesselData: ((Vessel) -> Unit)? = null,
  onCreatePresetVessel: () -> Unit = {},
  showToolModeSwitcher: Boolean = false,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val clipboard = LocalClipboardManager.current
  val lang = LocalAppLanguage.current

  var toolMode by remember { mutableStateOf(ConverterToolMode.UNIT_CONVERTER) }

  // Prioritized Cargo category selected by default
  var selectedCategory by remember { mutableStateOf(UnitCategory.CARGO_MASS) }
  var inputValueText by remember { mutableStateOf(UnitCategory.CARGO_MASS.defaultSampleValue) }
  var fromUnitId by remember { mutableStateOf(UnitCategory.CARGO_MASS.defaultFromUnitId) }
  var toUnitId by remember { mutableStateOf(UnitCategory.CARGO_MASS.defaultToUnitId) }

  // Stowage factor helper state (for Cargo <-> Hold Volume)
  var stowageFactorText by remember { mutableStateOf("1.20") }
  var sfReverseMode by remember { mutableStateOf(false) } // false: Cargo Mass -> Volume, true: Hold Volume (m3) -> Cargo MT
  var holdVolumeM3Text by remember { mutableStateOf("28486.2") }

  val categoryUnits = remember(selectedCategory) {
    UnitConverterEngine.unitsFor(selectedCategory)
  }
  val fromUnit = remember(fromUnitId, categoryUnits) {
    UnitConverterEngine.getUnit(fromUnitId)?.takeIf { it.category == selectedCategory } ?: categoryUnits.first()
  }
  val toUnit = remember(toUnitId, categoryUnits) {
    UnitConverterEngine.getUnit(toUnitId)?.takeIf { it.category == selectedCategory }
      ?: categoryUnits.getOrElse(1) { categoryUnits.first() }
  }

  val numericInput = inputValueText.toDoubleOrNull() ?: 0.0
  val primaryResult = remember(numericInput, fromUnit.id, toUnit.id) {
    UnitConverterEngine.convert(numericInput, fromUnit.id, toUnit.id)
  }
  val allResults = remember(numericInput, fromUnit.id) {
    UnitConverterEngine.convertAll(numericInput, fromUnit.id)
  }

  val oneUnitRate = remember(fromUnit.id, toUnit.id) {
    UnitConverterEngine.convert(1.0, fromUnit.id, toUnit.id)
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Header + Prioritized Category Strip
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = when (toolMode) {
                  ConverterToolMode.DENSITY_DRAFT -> tr("Đổi mớn theo tỷ trọng nước", "Draft Change by Water Density")
                  ConverterToolMode.HOLD_TRIMMING -> tr("Trimming Hầm 1,2,3 (Table & LCF)", "Hold 1-2-3 Trimming (Table & LCF)")
                  ConverterToolMode.UNIT_CONVERTER -> tr("Đổi đơn vị đo lường", "Maritime Unit Converter")
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = when (toolMode) {
                  ConverterToolMode.DENSITY_DRAFT -> tr("Tính độ chìm/nổi (FWA, DWA) & tra ngược Bảng Thủy Tĩnh", "Calculate FWA / DWA draft shift & Hydrostatic table lookup")
                  ConverterToolMode.HOLD_TRIMMING -> tr("Cân đối Trim mũi/lái theo Trimming Table, LCF & nạp dự án riêng", "Trim Fwd/Aft by Trimming Table, LCF & import custom projects")
                  ConverterToolMode.UNIT_CONVERTER -> selectedCategory.subtitle(lang)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            if (toolMode == ConverterToolMode.UNIT_CONVERTER && selectedCategory == UnitCategory.CARGO_MASS) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
              ) {
                Text(
                  text = tr("ƯU TIÊN HÀNG HÓA", "CARGO PRIORITY"),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
          }

          if (showToolModeSwitcher) {
            // Top-level Tool Mode Bar: Unit Converter vs Draft vs Density vs Hold Trimming
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              FilterChip(
                selected = toolMode == ConverterToolMode.UNIT_CONVERTER,
                onClick = { toolMode = ConverterToolMode.UNIT_CONVERTER },
                leadingIcon = {
                  Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                  Text(
                    text = tr("Đổi ĐV", "Units"),
                    maxLines = 1,
                    fontWeight = FontWeight.SemiBold,
                    overflow = TextOverflow.Ellipsis
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                  .weight(0.9f)
                  .height(46.dp)
                  .testTag("units_tab_converter")
              )

              FilterChip(
                selected = toolMode == ConverterToolMode.DENSITY_DRAFT,
                onClick = { toolMode = ConverterToolMode.DENSITY_DRAFT },
                leadingIcon = {
                  Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                  Text(
                    text = tr("Đổi mớn", "Density"),
                    maxLines = 1,
                    fontWeight = FontWeight.SemiBold,
                    overflow = TextOverflow.Ellipsis
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.secondary,
                  selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                  selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondary
                ),
                modifier = Modifier
                  .weight(0.95f)
                  .height(46.dp)
                  .testTag("units_tab_density_draft")
              )

              FilterChip(
                selected = toolMode == ConverterToolMode.HOLD_TRIMMING,
                onClick = { toolMode = ConverterToolMode.HOLD_TRIMMING },
                leadingIcon = {
                  Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                  Text(
                    text = tr("Trimming Hầm", "Trimming"),
                    maxLines = 1,
                    fontWeight = FontWeight.Bold,
                    overflow = TextOverflow.Ellipsis
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                  selectedLabelColor = MaterialTheme.colorScheme.onTertiary,
                  selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiary
                ),
                modifier = Modifier
                  .weight(1.15f)
                  .height(46.dp)
                  .testTag("units_tab_hold_trimming")
              )
            }
          }

          if (toolMode == ConverterToolMode.UNIT_CONVERTER) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              items(UnitCategory.entries, key = { it.name }) { category ->
                val isSelected = category == selectedCategory
                FilterChip(
                  selected = isSelected,
                  onClick = {
                    selectedCategory = category
                    fromUnitId = category.defaultFromUnitId
                    toUnitId = category.defaultToUnitId
                    inputValueText = category.defaultSampleValue
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = categoryIcon(category),
                      contentDescription = null,
                      modifier = Modifier.size(18.dp)
                    )
                  },
                  label = {
                    Text(
                      text = category.chipLabel(lang),
                      maxLines = 1,
                      fontWeight = if (category == UnitCategory.CARGO_MASS) FontWeight.Bold else FontWeight.Medium
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                  ),
                  modifier = Modifier
                    .height(44.dp)
                    .testTag("unit_category_${category.name.lowercase()}")
                )
              }
            }
          }
        }
      }

      if (toolMode == ConverterToolMode.DENSITY_DRAFT) {
        item {
          DensityDraftCalculatorContent(
            vessels = vessels,
            surveys = surveys,
            onCreatePresetVessel = onCreatePresetVessel,
            onShowMessage = onShowMessage
          )
        }
      } else if (toolMode == ConverterToolMode.HOLD_TRIMMING) {
        item {
          HoldTrimmingCalculatorSection(
            initialProject = null,
            vessels = vessels,
            surveys = surveys,
            savedProjects = savedTrimmingProjects,
            onSaveProject = onSaveTrimmingProject,
            onDeleteProject = onDeleteTrimmingProject,
            onUpdateVessel = onUpdateVessel,
            onEditVesselData = onEditVesselData,
            onShowMessage = onShowMessage
          )
        }
      } else {

      // Quick Cargo Presets & Saved Survey/MaxLoad Tonnage Imports
      if (selectedCategory == UnitCategory.CARGO_MASS) {
        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = tr("Nạp nhanh khối lượng hàng hóa (MT)", "Quick Cargo Mass Presets (MT)"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickCargoReferences) { ref ->
                  FilterChip(
                    selected = false,
                    onClick = {
                      fromUnitId = "mass_mt"
                      inputValueText = UnitConverterEngine.formatSmart(ref.metricTons, 2).replace(",", "")
                    },
                    label = {
                      Text("${ref.label}: ${UnitConverterEngine.formatSmart(ref.metricTons, 1)} MT", maxLines = 1)
                    },
                    modifier = Modifier.height(40.dp)
                  )
                }
                val standardPresets = listOf("1" to "1 MT", "100" to "100 MT", "1000" to "1,000 MT", "10000" to "10,000 MT", "25000" to "25,000 MT")
                items(standardPresets) { (rawVal, label) ->
                  FilterChip(
                    selected = inputValueText == rawVal && fromUnit.id == "mass_mt",
                    onClick = {
                      fromUnitId = "mass_mt"
                      inputValueText = rawVal
                    },
                    label = { Text(label) },
                    modifier = Modifier.height(40.dp)
                  )
                }
              }
            }
          }
        }
      }

      // Main Hero Converter Card
      item {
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
            NumericInputField(
              value = inputValueText,
              onValueChange = { inputValueText = it },
              label = "${tr("Giá trị cần đổi", "Input Value")} (${fromUnit.symbol})",
              suffix = fromUnit.symbol,
              modifier = Modifier.fillMaxWidth().testTag("unit_input_field")
            )

            // From -> Swap -> To Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              UnitDropdownSelector(
                label = tr("Từ đơn vị", "From"),
                selectedUnit = fromUnit,
                units = categoryUnits,
                lang = lang,
                onSelectUnit = { fromUnitId = it.id },
                modifier = Modifier.weight(1f).testTag("unit_from_dropdown")
              )

              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
              ) {
                IconButton(
                  onClick = {
                    val prevFrom = fromUnit.id
                    fromUnitId = toUnit.id
                    toUnitId = prevFrom
                  },
                  modifier = Modifier.fillMaxSize().testTag("unit_swap_button")
                ) {
                  Icon(
                    imageVector = Icons.Filled.SwapVert,
                    contentDescription = tr("Đảo chiều đơn vị", "Swap units"),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                  )
                }
              }

              UnitDropdownSelector(
                label = tr("Sang đơn vị", "To"),
                selectedUnit = toUnit,
                units = categoryUnits,
                lang = lang,
                onSelectUnit = { toUnitId = it.id },
                modifier = Modifier.weight(1f).testTag("unit_to_dropdown")
              )
            }

            // Highlighted Result Box
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.primary
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "${toUnit.displayName(lang)} (${toUnit.symbol})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  IconButton(
                    onClick = {
                      val formatted = UnitConverterEngine.formatSmart(primaryResult, toUnit.preferredDecimals)
                      clipboard.setText(AnnotatedString("$formatted ${toUnit.symbol}"))
                      onShowMessage(str(lang, "Đã sao chép: $formatted ${toUnit.symbol}", "Copied: $formatted ${toUnit.symbol}"))
                    },
                    modifier = Modifier.size(48.dp).testTag("copy_unit_result_button")
                  ) {
                    Icon(
                      imageVector = Icons.Filled.ContentCopy,
                      contentDescription = tr("Sao chép kết quả", "Copy result"),
                      tint = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                }

                Text(
                  text = "${UnitConverterEngine.formatSmart(primaryResult, toUnit.preferredDecimals)} ${toUnit.symbol}",
                  style = MonoNumericStyles.HeroMetric,
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.testTag("unit_result_text")
                )

                val isReciprocalPair =
                  (selectedCategory == UnitCategory.STOWAGE_FACTOR && ((fromUnit.id == "sf_mt_m3") != (toUnit.id == "sf_mt_m3"))) ||
                    (selectedCategory == UnitCategory.DENSITY && ((fromUnit.id == "den_m3_mt") != (toUnit.id == "den_m3_mt")) && fromUnit.id != "den_api" && toUnit.id != "den_api")
                val rateDisplay = when {
                  selectedCategory == UnitCategory.TEMPERATURE || (selectedCategory == UnitCategory.DENSITY && (fromUnit.id == "den_api" || toUnit.id == "den_api")) ->
                    tr("Công thức chuyển đổi phi tuyến chuẩn quốc tế", "Standard non-linear conversion formula")
                  isReciprocalPair ->
                    tr("Công thức nghịch đảo: MT/m³ = 1 ÷ (m³/MT)", "Reciprocal formula: MT/m³ = 1 ÷ (m³/MT)")
                  else ->
                    "1 ${fromUnit.symbol} = ${UnitConverterEngine.formatSmart(oneUnitRate, 5)} ${toUnit.symbol}"
                }
                Text(
                  text = rateDisplay,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primaryContainer
                )

                if (selectedCategory == UnitCategory.LENGTH_DRAFT) {
                  val meters = UnitConverterEngine.convert(numericInput, fromUnit.id, "len_m")
                  HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
                  Text(
                    text = "${tr("Mớn thước hệ Anh (Feet-Inches)", "Imperial Draft (Feet-Inches)")}: ${UnitConverterEngine.formatFeetAndInches(meters)}",
                    style = MonoNumericStyles.ValueSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                  )
                }
              }
            }
          }
        }
      }

      // Dedicated Cargo Tonnage <-> Hold Volume Converter via Stowage Factor
      if (selectedCategory == UnitCategory.CARGO_MASS || selectedCategory == UnitCategory.STOWAGE_FACTOR) {
        item {
          val sf = (stowageFactorText.toDoubleOrNull() ?: 1.20).coerceAtLeast(0.01)
          val effectiveSfM3Mt = if (selectedCategory == UnitCategory.STOWAGE_FACTOR) {
            UnitConverterEngine.convert(numericInput.coerceAtLeast(0.01), fromUnit.id, "sf_m3_mt")
          } else {
            sf
          }

          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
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
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(Icons.Filled.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                  Text(
                    text = tr("Quy đổi Hàng ↔ Thể tích hầm (SF)", "Cargo ↔ Hold Volume (SF)"),
                    style = MaterialTheme.typography.titleMedium
                  )
                }
                TextButton(
                  onClick = { sfReverseMode = !sfReverseMode },
                  modifier = Modifier.testTag("toggle_sf_reverse_button")
                ) {
                  Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(if (sfReverseMode) "m³ → MT" else "MT → m³")
                }
              }

              if (selectedCategory == UnitCategory.CARGO_MASS) {
                NumericInputField(
                  value = stowageFactorText,
                  onValueChange = { stowageFactorText = it },
                  label = tr("Hệ số xếp hàng Stowage Factor (m³/MT)", "Stowage Factor (m³/MT)"),
                  suffix = "m³/MT",
                  modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  val cargoSfs = listOf(
                    "0.40" to str(lang, "Quặng sắt 0.40", "Iron Ore 0.40"),
                    "0.90" to str(lang, "Xi măng 0.90", "Cement 0.90"),
                    "1.20" to str(lang, "Than (Coal) 1.20", "Coal 1.20"),
                    "1.35" to str(lang, "Lúa mì 1.35", "Wheat 1.35"),
                    "2.50" to str(lang, "Dăm gỗ 2.50", "Woodchips 2.50")
                  )
                  items(cargoSfs) { (valStr, title) ->
                    FilterChip(
                      selected = stowageFactorText == valStr,
                      onClick = { stowageFactorText = valStr },
                      label = { Text(title, maxLines = 1) },
                      modifier = Modifier.height(38.dp)
                    )
                  }
                }
              } else {
                Text(
                  text = "${tr("Đang dùng", "Using")} SF = ${UnitConverterEngine.formatSmart(effectiveSfM3Mt, 4)} m³/MT (${UnitConverterEngine.formatSmart(UnitConverterEngine.convert(effectiveSfM3Mt, "sf_m3_mt", "sf_mt_m3"), 4)} MT/m³ • ${UnitConverterEngine.formatSmart(UnitConverterEngine.convert(effectiveSfM3Mt, "sf_m3_mt", "sf_ft3_lt"), 2)} ft³/LT)",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.secondary,
                  fontWeight = FontWeight.SemiBold
                )
              }

              AnimatedVisibility(visible = sfReverseMode) {
                NumericInputField(
                  value = holdVolumeM3Text,
                  onValueChange = { holdVolumeM3Text = it },
                  label = tr("Dung tích hầm hàng khả dụng (Grain/Bale m³)", "Available Hold Capacity (Grain/Bale m³)"),
                  suffix = "m³",
                  modifier = Modifier.fillMaxWidth()
                )
              }

              HorizontalDivider()

              if (!sfReverseMode) {
                val massVal = if (selectedCategory == UnitCategory.CARGO_MASS) numericInput else 1000.0
                val massUnit = if (selectedCategory == UnitCategory.CARGO_MASS) fromUnit.id else "mass_mt"
                val volM3 = UnitConverterEngine.cargoWeightToVolumeM3(
                  massValue = massVal,
                  massUnitId = massUnit,
                  stowageFactor = effectiveSfM3Mt,
                  sfUnitId = "sf_m3_mt"
                )
                val volFt3 = UnitConverterEngine.convert(volM3, "vol_m3", "vol_ft3")
                ResultMetricRow(
                  label = "${tr("Khối lượng", "Cargo")} (${UnitConverterEngine.formatSmart(massVal, 2)} ${UnitConverterEngine.getUnit(massUnit)?.symbol ?: "MT"}) ${tr("cần thể tích:", "requires volume:")}",
                  value = "${UnitConverterEngine.formatSmart(volM3, 2)} m³",
                  subValue = "${UnitConverterEngine.formatSmart(volFt3, 1)} ft³"
                )
              } else {
                val volM3 = holdVolumeM3Text.toDoubleOrNull() ?: 0.0
                val cargoMt = UnitConverterEngine.cargoVolumeToWeightMt(
                  volumeValue = volM3,
                  volumeUnitId = "vol_m3",
                  stowageFactor = effectiveSfM3Mt,
                  sfUnitId = "sf_m3_mt"
                )
                val cargoLt = UnitConverterEngine.convert(cargoMt, "mass_mt", "mass_lt")
                ResultMetricRow(
                  label = "${tr("Dung tích", "Hold")} ${UnitConverterEngine.formatSmart(volM3, 1)} m³ ${tr("chứa tối đa:", "holds max:")}",
                  value = "${UnitConverterEngine.formatSmart(cargoMt, 2)} MT",
                  subValue = "${UnitConverterEngine.formatSmart(cargoLt, 2)} LT"
                )
              }
            }
          }
        }
      }

      // All Units Breakdown Table
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = "${tr("Bảng quy đổi tất cả đơn vị", "All Units Breakdown")} (${selectedCategory.title(lang)})",
              style = MaterialTheme.typography.titleMedium
            )
            Text(
              text = tr("Chạm vào từng dòng để sao chép giá trị hoặc chọn làm đơn vị đích.", "Tap any row to copy the value or set it as target unit."),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider()

            allResults.forEach { itemResult ->
              val isTarget = itemResult.unit.id == toUnit.id
              val isSource = itemResult.unit.id == fromUnit.id
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                  isTarget -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                  isSource -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                  else -> MaterialTheme.colorScheme.surface
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    toUnitId = itemResult.unit.id
                    clipboard.setText(AnnotatedString("${itemResult.formattedValue} ${itemResult.unit.symbol}"))
                    onShowMessage(str(lang, "Đã sao chép ${itemResult.formattedValue} ${itemResult.unit.symbol}", "Copied ${itemResult.formattedValue} ${itemResult.unit.symbol}"))
                  }
                  .testTag("unit_row_${itemResult.unit.id}")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = itemResult.unit.symbol,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (isTarget) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = itemResult.unit.displayName(lang),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Text(
                      text = itemResult.formattedValue,
                      style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
                      color = if (isTarget) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                      imageVector = Icons.Filled.ContentCopy,
                      contentDescription = "${tr("Sao chép", "Copy")} ${itemResult.unit.symbol}",
                      modifier = Modifier.size(16.dp),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (selectedCategory == UnitCategory.DENSITY || selectedCategory == UnitCategory.LENGTH_DRAFT) {
        item {
          Surface(
            onClick = { toolMode = ConverterToolMode.DENSITY_DRAFT },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("jump_to_density_draft_banner")
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = tr("Tính thay đổi mớn khi đổi Density (FWA / DWA)", "Calculate Draft Change by Water Density (FWA / DWA)"),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                  text = tr("Chạm để tính độ chìm/nổi (cm, mm) khi chuyển từ biển sang nước ngọt/lợ.", "Tap to compute draft sinkage/rise when water density changes."),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
              }
              Icon(
                imageVector = Icons.Filled.Science,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
          }
        }
      }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdownSelector(
  label: String,
  selectedUnit: MeasurementUnit,
  units: List<MeasurementUnit>,
  lang: AppLanguage,
  onSelectUnit: (MeasurementUnit) -> Unit,
  modifier: Modifier = Modifier
) {
  var expanded by remember { mutableStateOf(false) }

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = !expanded },
    modifier = modifier
  ) {
    OutlinedTextField(
      value = "${selectedUnit.symbol} — ${selectedUnit.displayName(lang)}",
      onValueChange = {},
      readOnly = true,
      singleLine = true,
      label = { Text(label) },
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        .fillMaxWidth()
    )
    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false }
    ) {
      units.forEach { unit ->
        DropdownMenuItem(
          text = {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(unit.symbol, fontWeight = FontWeight.Bold)
              Text(
                text = unit.displayName(lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          },
          onClick = {
            onSelectUnit(unit)
            expanded = false
          }
        )
      }
    }
  }
}

@Composable
private fun ResultMetricRow(
  label: String,
  value: String,
  subValue: String
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.weight(1f)
      )
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = value,
          style = MonoNumericStyles.ValueLarge,
          color = MaterialTheme.colorScheme.secondary,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = subValue,
          style = MonoNumericStyles.ValueSmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
        )
      }
    }
  }
}

private fun categoryIcon(category: UnitCategory): ImageVector = when (category) {
  UnitCategory.CARGO_MASS -> Icons.Filled.Inventory2
  UnitCategory.STOWAGE_FACTOR -> Icons.Filled.Anchor
  UnitCategory.LENGTH_DRAFT -> Icons.Filled.Straighten
  UnitCategory.DENSITY -> Icons.Filled.Science
  UnitCategory.VOLUME -> Icons.Filled.Opacity
  UnitCategory.TEMPERATURE -> Icons.Filled.Thermostat
  UnitCategory.SPEED -> Icons.Filled.Speed
  UnitCategory.PRESSURE -> Icons.Filled.Compress
}
