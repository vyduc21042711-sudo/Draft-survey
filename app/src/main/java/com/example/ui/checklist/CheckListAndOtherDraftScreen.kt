package com.example.ui.checklist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CheckListDraftCalculator
import com.example.domain.KnownSideMode
import com.example.domain.ListSide
import com.example.domain.OppositeDraftListUnit
import com.example.model.DraftSurvey
import com.example.model.Vessel
import com.example.ui.components.NumericInputField
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import kotlin.math.abs

@Composable
fun CheckListAndOtherDraftScreen(
  vessels: List<Vessel>,
  surveys: List<DraftSurvey>,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current

  var selectedTabIndex by remember { mutableIntStateOf(0) }
  var selectedVesselId by remember(vessels) { mutableStateOf(vessels.firstOrNull()?.id) }
  val initialVesselBreadth = vessels.firstOrNull()?.breadth?.takeIf { it > 0.0 }

  // Tab 1 State: Calculate List Degrees (from Port & Stbd Mid Drafts + Breadth)
  var anglePortMidText by remember { mutableStateOf("2.5") }
  var angleStbdMidText by remember { mutableStateOf("2.6") }
  var angleBreadthText by remember { mutableStateOf(initialVesselBreadth?.let { "%.2f".format(it) } ?: "32") }
  var angleCalculated by remember { mutableStateOf(true) }

  // Tab 2 State: Calculate List in cm/m (from Degrees + Breadth)
  var heightDegText by remember { mutableStateOf("0.5") }
  var heightBreadthText by remember { mutableStateOf(initialVesselBreadth?.let { "%.2f".format(it) } ?: "27") }
  var heightListSide by remember { mutableStateOf(ListSide.PORT) }
  var heightCalculated by remember { mutableStateOf(true) }

  // Tab 3 State: 6 Drafts Opposite-Side Solver (with separate Fwd, Mid, Aft breadths)
  var sixFwdBreadthText by remember { mutableStateOf(initialVesselBreadth?.let { "%.2f".format(it * 0.50) } ?: "16.00") }
  var sixMidBreadthText by remember { mutableStateOf(initialVesselBreadth?.let { "%.2f".format(it) } ?: "32.00") }
  var sixAftBreadthText by remember { mutableStateOf(initialVesselBreadth?.let { "%.2f".format(it * 0.70) } ?: "22.00") }
  var sixListUnit by remember { mutableStateOf(OppositeDraftListUnit.DEGREES) }
  var sixListValueText by remember { mutableStateOf("0.5") }
  var sixListSide by remember { mutableStateOf(ListSide.STARBOARD) }
  var sixKnownPreset by remember { mutableStateOf(ShipBlueprintKnownPreset.ALL_PORT) }
  var fwdKnownSide by remember { mutableStateOf(KnownSideMode.PORT) }
  var midKnownSide by remember { mutableStateOf(KnownSideMode.PORT) }
  var aftKnownSide by remember { mutableStateOf(KnownSideMode.PORT) }
  var fwdKnownDraftText by remember { mutableStateOf("8.400") }
  var midKnownDraftText by remember { mutableStateOf("8.500") }
  var aftKnownDraftText by remember { mutableStateOf("8.600") }
  var sixCalculated by remember { mutableStateOf(true) }

  val effectiveFwdKnownSide = when (sixKnownPreset) {
    ShipBlueprintKnownPreset.ALL_PORT -> KnownSideMode.PORT
    ShipBlueprintKnownPreset.ALL_STARBOARD -> KnownSideMode.STARBOARD
    ShipBlueprintKnownPreset.PER_STATION -> fwdKnownSide
  }
  val effectiveMidKnownSide = when (sixKnownPreset) {
    ShipBlueprintKnownPreset.ALL_PORT -> KnownSideMode.PORT
    ShipBlueprintKnownPreset.ALL_STARBOARD -> KnownSideMode.STARBOARD
    ShipBlueprintKnownPreset.PER_STATION -> midKnownSide
  }
  val effectiveAftKnownSide = when (sixKnownPreset) {
    ShipBlueprintKnownPreset.ALL_PORT -> KnownSideMode.PORT
    ShipBlueprintKnownPreset.ALL_STARBOARD -> KnownSideMode.STARBOARD
    ShipBlueprintKnownPreset.PER_STATION -> aftKnownSide
  }

  Column(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    TabRow(
      selectedTabIndex = selectedTabIndex,
      containerColor = MaterialTheme.colorScheme.surface,
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxWidth()
    ) {
      Tab(
        selected = selectedTabIndex == 0,
        onClick = { selectedTabIndex = 0 },
        modifier = Modifier.testTag("checklist_tab_degrees"),
        text = {
          Text(
            text = tr("Độ nghiêng (°)", "List (°)"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Medium
          )
        }
      )
      Tab(
        selected = selectedTabIndex == 1,
        onClick = { selectedTabIndex = 1 },
        modifier = Modifier.testTag("checklist_tab_cm"),
        text = {
          Text(
            text = tr("Nghiêng cm / m", "List cm / m"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Medium
          )
        }
      )
      Tab(
        selected = selectedTabIndex == 2,
        onClick = { selectedTabIndex = 2 },
        modifier = Modifier.testTag("checklist_tab_six_drafts"),
        text = {
          Text(
            text = tr("6 Mớn (Mạn kia)", "6 Drafts (Other)"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (selectedTabIndex == 2) FontWeight.Bold else FontWeight.Medium
          )
        }
      )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Quick Vessel Breadth Import Bar
        if (vessels.isNotEmpty()) {
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.DirectionsBoat,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = tr("Nạp chiều rộng B từ Ship Data", "Import Breadth B from Ship Data"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                  )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(vessels, key = { it.id }) { vessel ->
                    val hasBreadth = vessel.breadth > 0.0
                    FilterChip(
                      selected = selectedVesselId == vessel.id,
                      onClick = {
                        selectedVesselId = vessel.id
                        if (hasBreadth) {
                          val formatted = "%.2f".format(vessel.breadth)
                          angleBreadthText = formatted
                          heightBreadthText = formatted
                          sixMidBreadthText = formatted
                          sixFwdBreadthText = "%.2f".format(vessel.breadth * 0.50)
                          sixAftBreadthText = "%.2f".format(vessel.breadth * 0.70)
                          onShowMessage(
                            str(
                              lang,
                              "Đã nạp B giữa = $formatted m từ ${vessel.name} (có thể chỉnh riêng B mũi/lái)",
                              "Loaded Mid Breadth = $formatted m from ${vessel.name} (adjust Fwd/Aft B as needed)"
                            )
                          )
                        } else {
                          onShowMessage(
                            str(
                              lang,
                              "${vessel.name} chưa nhập chiều rộng B trong Ship Data.",
                              "${vessel.name} has no Breadth B entered in Ship Data."
                            )
                          )
                        }
                      },
                      label = {
                        val bSuffix = if (hasBreadth) " • B=${"%.2f".format(vessel.breadth)}m" else ""
                        Text("${vessel.name}$bSuffix", maxLines = 1)
                      }
                    )
                  }
                }
              }
            }
          }
        }

        when (selectedTabIndex) {
          // TAB 0: Calculate Degrees of List (Port Mid, Stbd Mid, Breadth -> Degrees + Direction)
          0 -> {
            item {
              val portVal = anglePortMidText.toDoubleOrNull()
              val stbdVal = angleStbdMidText.toDoubleOrNull()
              val breadthVal = angleBreadthText.toDoubleOrNull()
              val result = if (angleCalculated && portVal != null && stbdVal != null && breadthVal != null && breadthVal > 0.0) {
                CheckListDraftCalculator.calculateListAngle(
                  portMidDraft = portVal,
                  stbdMidDraft = stbdVal,
                  breadth = breadthVal
                )
              } else null

              Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                  verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Text(
                      text = tr(
                        "Tính Độ Nghiêng Tàu (Độ °)",
                        "Calculate How Many Degrees of Your Vessel's List"
                      ),
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                      textAlign = TextAlign.Center
                    )
                    Text(
                      text = tr(
                        "Công thức: θ = arctan(|Stbd Mid − Port Mid| / Breadth)",
                        "Formula: θ = arctan(|Stbd Mid − Port Mid| / Breadth)"
                      ),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      textAlign = TextAlign.Center
                    )
                  }

                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericInputField(
                      value = anglePortMidText,
                      onValueChange = {
                        anglePortMidText = it
                        angleCalculated = true
                      },
                      label = tr("Mớn giữa Trái (Port Mid)", "Port Side Mid Draft"),
                      suffix = "m",
                      modifier = Modifier.weight(1f),
                      testTag = "checklist_angle_port_input"
                    )
                    NumericInputField(
                      value = angleStbdMidText,
                      onValueChange = {
                        angleStbdMidText = it
                        angleCalculated = true
                      },
                      label = tr("Mớn giữa Phải (Stbd Mid)", "Stbd Side Mid Draft"),
                      suffix = "m",
                      modifier = Modifier.weight(1f),
                      testTag = "checklist_angle_stbd_input"
                    )
                  }

                  NumericInputField(
                    value = angleBreadthText,
                    onValueChange = {
                      angleBreadthText = it
                      angleCalculated = true
                    },
                    label = tr("Chiều rộng tàu (Breadth in Meter)", "Breadth in Meter"),
                    suffix = "m",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "checklist_angle_breadth_input"
                  )

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Button(
                      onClick = {
                        if (portVal == null || stbdVal == null || breadthVal == null || breadthVal <= 0.0) {
                          onShowMessage(
                            str(
                              lang,
                              "Vui lòng nhập đầy đủ mớn Trái, mớn Phải và chiều rộng > 0.",
                              "Please enter valid Port Draft, Stbd Draft, and Breadth > 0."
                            )
                          )
                        } else {
                          angleCalculated = true
                        }
                      },
                      shape = RoundedCornerShape(14.dp),
                      modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("checklist_angle_calc_btn")
                    ) {
                      Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(tr("TÍNH TOÁN", "CALCULATE"), fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                      onClick = {
                        anglePortMidText = ""
                        angleStbdMidText = ""
                        angleBreadthText = initialVesselBreadth?.let { "%.2f".format(it) } ?: ""
                        angleCalculated = false
                      },
                      shape = RoundedCornerShape(14.dp),
                      modifier = Modifier
                        .weight(0.75f)
                        .minimumInteractiveComponentSize()
                        .testTag("checklist_angle_reset_btn")
                    ) {
                      Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(tr("ĐẶT LẠI", "RESET"), fontWeight = FontWeight.Bold)
                    }
                  }

                  if (result != null) {
                    val sideText = when (result.listSide) {
                      ListSide.STARBOARD -> tr("Nghiêng Phải (Starboard Side)", "List to Starboard Side")
                      ListSide.PORT -> tr("Nghiêng Trái (Port Side)", "List to Port Side")
                      ListSide.EVEN -> tr("Cân bằng ngang (Even Heel)", "Upright (Even Heel)")
                    }
                    Surface(
                      shape = RoundedCornerShape(16.dp),
                      color = MaterialTheme.colorScheme.tertiaryContainer,
                      border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        Text(
                          text = "${"%.3f".format(result.degrees)}° $sideText",
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.ExtraBold,
                          color = MaterialTheme.colorScheme.onTertiaryContainer,
                          textAlign = TextAlign.Center,
                          modifier = Modifier.testTag("checklist_angle_result_text")
                        )
                        Text(
                          text = tr(
                            "Chênh lệch 2 mạn: ${"%.3f".format(result.absDiffMeters)} m (${"%.2f".format(result.absDiffCm)} cm)",
                            "Side Difference: ${"%.3f".format(result.absDiffMeters)} m (${"%.2f".format(result.absDiffCm)} cm)"
                          ),
                          style = MonoNumericStyles.ValueSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                        )
                        if (result.listSide != ListSide.EVEN) {
                          OutlinedButton(
                            onClick = {
                              sixMidBreadthText = "%.2f".format(result.breadth)
                              sixListUnit = OppositeDraftListUnit.DEGREES
                              sixListValueText = "%.3f".format(result.degrees)
                              sixListSide = result.listSide
                              sixCalculated = true
                              selectedTabIndex = 2
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("checklist_angle_apply_six_btn")
                          ) {
                            Text(
                              text = tr("Dùng góc này tính 6 Mớn", "Use in 6-Draft Solver"),
                              style = MaterialTheme.typography.labelMedium,
                              fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          // TAB 1: Calculate Centimeters/Meters of List (Degrees + Breadth -> cm / m)
          1 -> {
            item {
              val degVal = heightDegText.toDoubleOrNull()
              val breadthVal = heightBreadthText.toDoubleOrNull()
              val result = if (heightCalculated && degVal != null && breadthVal != null && breadthVal > 0.0) {
                CheckListDraftCalculator.calculateListHeight(
                  heelDegrees = degVal,
                  breadth = breadthVal,
                  listSide = heightListSide
                )
              } else null

              Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                  verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Text(
                      text = tr(
                        "Tính Độ Chênh Mớn Do Nghiêng (cm / m)",
                        "Calculate How Many Centimeters of Your Vessel's List"
                      ),
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                      textAlign = TextAlign.Center
                    )
                    Text(
                      text = tr(
                        "Công thức: ΔD (m) = Breadth × tan(θ°)  •  ΔD (cm) = ΔD (m) × 100",
                        "Formula: ΔD (m) = Breadth × tan(θ°)  •  ΔD (cm) = ΔD (m) × 100"
                      ),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      textAlign = TextAlign.Center
                    )
                  }

                  NumericInputField(
                    value = heightDegText,
                    onValueChange = {
                      heightDegText = it
                      heightCalculated = true
                    },
                    label = tr("Độ nghiêng Heel / List (in Degree)", "Heel/List (in Degree)"),
                    suffix = "°",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "checklist_cm_deg_input"
                  )

                  NumericInputField(
                    value = heightBreadthText,
                    onValueChange = {
                      heightBreadthText = it
                      heightCalculated = true
                    },
                    label = tr("Chiều rộng tàu Breadth (in Meters)", "Breadth (in Meters)"),
                    suffix = "m",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "checklist_cm_breadth_input"
                  )

                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      text = tr("Hướng nghiêng (List Direction)", "List Direction"),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      FilterChip(
                        selected = heightListSide == ListSide.PORT,
                        onClick = {
                          heightListSide = ListSide.PORT
                          heightCalculated = true
                        },
                        label = { Text(tr("Nghiêng Trái (Port Side)", "List to Port Side")) },
                        modifier = Modifier.weight(1f)
                      )
                      FilterChip(
                        selected = heightListSide == ListSide.STARBOARD,
                        onClick = {
                          heightListSide = ListSide.STARBOARD
                          heightCalculated = true
                        },
                        label = { Text(tr("Nghiêng Phải (Starboard)", "List to Starboard")) },
                        modifier = Modifier.weight(1f)
                      )
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Button(
                      onClick = {
                        if (degVal == null || breadthVal == null || breadthVal <= 0.0) {
                          onShowMessage(
                            str(
                              lang,
                              "Vui lòng nhập góc nghiêng (°) và chiều rộng tàu > 0.",
                              "Please enter valid Heel/List (degrees) and Breadth > 0."
                            )
                          )
                        } else {
                          heightCalculated = true
                        }
                      },
                      shape = RoundedCornerShape(14.dp),
                      modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("checklist_cm_calc_btn")
                    ) {
                      Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(tr("TÍNH TOÁN", "CALCULATE"), fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                      onClick = {
                        heightDegText = ""
                        heightBreadthText = initialVesselBreadth?.let { "%.2f".format(it) } ?: ""
                        heightCalculated = false
                      },
                      shape = RoundedCornerShape(14.dp),
                      modifier = Modifier
                        .weight(0.75f)
                        .minimumInteractiveComponentSize()
                        .testTag("checklist_cm_reset_btn")
                    ) {
                      Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(tr("ĐẶT LẠI", "RESET"), fontWeight = FontWeight.Bold)
                    }
                  }

                  if (result != null) {
                    val sideLabel = when (result.listSide) {
                      ListSide.PORT -> tr("Nghiêng Trái (Port Side)", "List to Port Side")
                      ListSide.STARBOARD -> tr("Nghiêng Phải (Starboard Side)", "List to Starboard Side")
                      ListSide.EVEN -> tr("Cân bằng (Even)", "Even")
                    }
                    Surface(
                      shape = RoundedCornerShape(16.dp),
                      color = MaterialTheme.colorScheme.tertiaryContainer,
                      border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        Text(
                          text = "${"%.2f".format(result.absDiffCm)} cm (${"%.3f".format(result.absDiffMeters)} m) $sideLabel",
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.ExtraBold,
                          color = MaterialTheme.colorScheme.onTertiaryContainer,
                          textAlign = TextAlign.Center,
                          modifier = Modifier.testTag("checklist_cm_result_text")
                        )
                        Text(
                          text = tr(
                            "Độ chênh mỗi bên so với tâm tàu (B/2): ±${"%.2f".format(result.halfBreadthDeltaCm)} cm (±${"%.3f".format(result.halfBreadthDeltaMeters)} m)",
                            "Half-breadth offset from centerline (B/2): ±${"%.2f".format(result.halfBreadthDeltaCm)} cm (±${"%.3f".format(result.halfBreadthDeltaMeters)} m)"
                          ),
                          style = MonoNumericStyles.ValueSmall,
                          color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f),
                          textAlign = TextAlign.Center
                        )
                        if (result.listSide != ListSide.EVEN) {
                          OutlinedButton(
                            onClick = {
                              sixMidBreadthText = "%.2f".format(result.breadth)
                              sixListUnit = OppositeDraftListUnit.DEGREES
                              sixListValueText = "%.3f".format(result.heelDegrees)
                              sixListSide = result.listSide
                              sixCalculated = true
                              selectedTabIndex = 2
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("checklist_cm_apply_six_btn")
                          ) {
                            Text(
                              text = tr("Áp dụng vào 6 Mớn", "Apply to 6-Draft Solver"),
                              style = MaterialTheme.typography.labelMedium,
                              fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          // TAB 2: 6 Drafts Opposite-Side Solver (Different Fwd / Mid / Aft breadths + uniform Listing)
          2 -> {
            val fwdBreadthVal = sixFwdBreadthText.toDoubleOrNull() ?: 0.0
            val midBreadthVal = sixMidBreadthText.toDoubleOrNull() ?: 0.0
            val aftBreadthVal = sixAftBreadthText.toDoubleOrNull() ?: 0.0
            val listVal = sixListValueText.toDoubleOrNull() ?: 0.0
            val fwdKnown = fwdKnownDraftText.toDoubleOrNull()
            val midKnown = midKnownDraftText.toDoubleOrNull()
            val aftKnown = aftKnownDraftText.toDoubleOrNull()

            val anyBreadthPositive = fwdBreadthVal > 0.0 || midBreadthVal > 0.0 || aftBreadthVal > 0.0
            val solved = if (sixCalculated && anyBreadthPositive) {
              CheckListDraftCalculator.calculateSixDraftsFromList(
                fwdBreadth = fwdBreadthVal,
                midBreadth = midBreadthVal,
                aftBreadth = aftBreadthVal,
                listValue = listVal,
                listValueUnit = sixListUnit,
                listSide = sixListSide,
                fwdKnownDraft = fwdKnown,
                fwdKnownSide = effectiveFwdKnownSide,
                midKnownDraft = midKnown,
                midKnownSide = effectiveMidKnownSide,
                aftKnownDraft = aftKnown,
                aftKnownSide = effectiveAftKnownSide
              )
            } else null

            // Optional Survey Prefill Chips
            val usableSurveys = surveys.filter { it.hasFinalStage || it.initialStage.midPort > 0.0 || it.initialStage.fwdPort > 0.0 }
            if (usableSurveys.isNotEmpty()) {
              item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(usableSurveys.take(5), key = { it.id }) { sv ->
                    OutlinedButton(
                      onClick = {
                        val st = if (sv.hasFinalStage) sv.finalStage else sv.initialStage
                        fwdKnownDraftText = "%.3f".format(if (effectiveFwdKnownSide == KnownSideMode.PORT) st.fwdPort else st.fwdStbd)
                        midKnownDraftText = "%.3f".format(if (effectiveMidKnownSide == KnownSideMode.PORT) st.midPort else st.midStbd)
                        aftKnownDraftText = "%.3f".format(if (effectiveAftKnownSide == KnownSideMode.PORT) st.aftPort else st.aftStbd)
                        vessels.firstOrNull { it.id == sv.vesselId }?.let { v ->
                          if (v.breadth > 0.0) {
                            sixMidBreadthText = "%.2f".format(v.breadth)
                          }
                        }
                        sixCalculated = true
                      },
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                      Text(tr("Lấy mớn ${sv.displayTitle}", "From ${sv.displayTitle}"), style = MaterialTheme.typography.labelSmall)
                    }
                  }
                }
              }
            }

            // Visual Top-Down Ship Blueprint (Port | Center Breadths & Shared List | Stbd)
            item {
              CheckListShipBlueprintCard(
                knownPreset = sixKnownPreset,
                onSelectKnownPreset = { sixKnownPreset = it },
                listUnit = sixListUnit,
                onSelectListUnit = { targetUnit ->
                  if (sixListUnit != targetUnit && solved != null) {
                    sixListValueText = when (targetUnit) {
                      OppositeDraftListUnit.DEGREES -> "%.3f".format(solved.listDegrees)
                      OppositeDraftListUnit.CENTIMETERS -> "%.2f".format(solved.mid.absDiffCm)
                      OppositeDraftListUnit.METERS -> "%.3f".format(solved.mid.absDiffMeters)
                    }
                  }
                  sixListUnit = targetUnit
                  sixCalculated = true
                },
                listValueText = sixListValueText,
                onListValueChange = {
                  sixListValueText = it
                  sixCalculated = true
                },
                listSide = sixListSide,
                onSelectListSide = {
                  sixListSide = it
                  sixCalculated = true
                },
                fwdBreadthText = sixFwdBreadthText,
                onFwdBreadthChange = {
                  sixFwdBreadthText = it
                  sixCalculated = true
                },
                midBreadthText = sixMidBreadthText,
                onMidBreadthChange = {
                  sixMidBreadthText = it
                  sixCalculated = true
                },
                aftBreadthText = sixAftBreadthText,
                onAftBreadthChange = {
                  sixAftBreadthText = it
                  sixCalculated = true
                },
                onSyncAllBreadthToMid = {
                  val b = sixMidBreadthText.ifBlank { "32.00" }
                  sixFwdBreadthText = b
                  sixAftBreadthText = b
                  sixCalculated = true
                },
                fwdKnownSide = effectiveFwdKnownSide,
                onToggleFwdKnownSide = {
                  fwdKnownSide = if (fwdKnownSide == KnownSideMode.PORT) KnownSideMode.STARBOARD else KnownSideMode.PORT
                },
                midKnownSide = effectiveMidKnownSide,
                onToggleMidKnownSide = {
                  midKnownSide = if (midKnownSide == KnownSideMode.PORT) KnownSideMode.STARBOARD else KnownSideMode.PORT
                },
                aftKnownSide = effectiveAftKnownSide,
                onToggleAftKnownSide = {
                  aftKnownSide = if (aftKnownSide == KnownSideMode.PORT) KnownSideMode.STARBOARD else KnownSideMode.PORT
                },
                fwdKnownDraftText = fwdKnownDraftText,
                onFwdKnownDraftChange = {
                  fwdKnownDraftText = it
                  sixCalculated = true
                },
                midKnownDraftText = midKnownDraftText,
                onMidKnownDraftChange = {
                  midKnownDraftText = it
                  sixCalculated = true
                },
                aftKnownDraftText = aftKnownDraftText,
                onAftKnownDraftChange = {
                  aftKnownDraftText = it
                  sixCalculated = true
                },
                solved = solved
              )
            }

            // Action Buttons (Calculate / Reset)
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Button(
                  onClick = {
                    if (!anyBreadthPositive) {
                      onShowMessage(str(lang, "Vui lòng nhập chiều rộng B > 0.", "Please enter Breadth B > 0."))
                    } else {
                      sixCalculated = true
                    }
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("sixdraft_calc_btn")
                ) {
                  Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(tr("TÍNH 6 MỚN", "CALCULATE"), fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                  onClick = {
                    fwdKnownDraftText = ""
                    midKnownDraftText = ""
                    aftKnownDraftText = ""
                    sixCalculated = false
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(tr("Đặt lại", "Reset"))
                }
              }
            }

            // Step 3: Complete 6-Draft Table + Visual Cross-Section + Copy Action
            if (solved != null && (solved.fwd.hasKnownDraft || solved.mid.hasKnownDraft || solved.aft.hasKnownDraft)) {
              item {
                Card(
                  shape = RoundedCornerShape(20.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = tr("Bảng Kết Quả 6 Mớn Đầy Đủ (m)", "Complete 6-Draft Table (m)"),
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                          text = tr(
                            "Nghiêng ${"%.3f".format(solved.listDegrees)}° • B: Fwd ${"%.1f".format(solved.fwd.breadthMeters)}m / Mid ${"%.1f".format(solved.mid.breadthMeters)}m / Aft ${"%.1f".format(solved.aft.breadthMeters)}m",
                            "List ${"%.3f".format(solved.listDegrees)}° • B: Fwd ${"%.1f".format(solved.fwd.breadthMeters)}m / Mid ${"%.1f".format(solved.mid.breadthMeters)}m / Aft ${"%.1f".format(solved.aft.breadthMeters)}m"
                          ),
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }

                      OutlinedButton(
                        onClick = {
                          val summaryText = buildString {
                            appendLine("6 DRAFTS (List=${"%.3f".format(solved.listDegrees)}° ${solved.listSide.name})")
                            if (solved.fwd.hasKnownDraft) {
                              appendLine("FWD (B=${"%.2f".format(solved.fwd.breadthMeters)}m): P=${"%.3f".format(solved.fwd.portDraft)} m | S=${"%.3f".format(solved.fwd.stbdDraft)} m | Mean=${"%.3f".format(solved.fwd.meanDraft)} m")
                            }
                            if (solved.mid.hasKnownDraft) {
                              appendLine("MID (B=${"%.2f".format(solved.mid.breadthMeters)}m): P=${"%.3f".format(solved.mid.portDraft)} m | S=${"%.3f".format(solved.mid.stbdDraft)} m | Mean=${"%.3f".format(solved.mid.meanDraft)} m")
                            }
                            if (solved.aft.hasKnownDraft) {
                              appendLine("AFT (B=${"%.2f".format(solved.aft.breadthMeters)}m): P=${"%.3f".format(solved.aft.portDraft)} m | S=${"%.3f".format(solved.aft.stbdDraft)} m | Mean=${"%.3f".format(solved.aft.meanDraft)} m")
                            }
                            solved.quarterMean?.let { qm ->
                              appendLine("Quarter Mean: ${"%.3f".format(qm)} m${solved.observedTrim?.let { " | Trim: ${"%+.3f".format(it)} m" } ?: ""}")
                            }
                          }
                          @Suppress("DEPRECATION")
                          clipboardManager.setText(AnnotatedString(summaryText))
                          onShowMessage(
                            str(lang, "Đã sao chép bảng 6 mớn vào bộ nhớ tạm.", "Copied 6-draft table to clipboard.")
                          )
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("sixdraft_copy_btn")
                      ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Sao chép", "Copy"), style = MaterialTheme.typography.labelMedium)
                      }
                    }

                    if (solved.hasNegativeCalculatedDraft) {
                      Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                      ) {
                        Row(
                          modifier = Modifier.padding(10.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                          Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                          Text(
                            text = tr(
                              "Có mớn mạn đối diện tính ra bị âm (< 0 m) do mớn nhập nhỏ hơn độ nghiêng ΔD. Đã giới hạn ở 0.000 m.",
                              "Calculated opposite-side draft would be negative (< 0 m) because known draft < list ΔD. Clamped to 0.000 m."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                          )
                        }
                      }
                    }

                    // 6-Draft Table with per-station B and delta
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.surface,
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    ) {
                      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                          Text(tr("Vị trí / B", "Pos / B"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.95f))
                          Text("Port (m)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                          Text("Stbd (m)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                          Text("Mean (m)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider()
                        SixDraftSummaryRow(tr("Mũi (Fwd)", "Fwd"), solved.fwd)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        SixDraftSummaryRow(tr("Giữa (Mid)", "Mid"), solved.mid)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        SixDraftSummaryRow(tr("Lái (Aft)", "Aft"), solved.aft)
                      }
                    }

                    if (solved.quarterMean != null || solved.observedTrim != null) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        SummaryStatPill(
                          label = tr("Quarter Mean", "Quarter Mean"),
                          value = solved.quarterMean?.let { "${"%.3f".format(it)} m" } ?: "—",
                          modifier = Modifier.weight(1f)
                        )
                        SummaryStatPill(
                          label = tr("Simple Mean", "Simple Mean"),
                          value = solved.simpleMean?.let { "${"%.3f".format(it)} m" } ?: "—",
                          modifier = Modifier.weight(1f)
                        )
                        SummaryStatPill(
                          label = tr("Trim (A−F)", "Trim (A−F)"),
                          value = solved.observedTrim?.let { "${"%+.3f".format(it)} m" } ?: "—",
                          modifier = Modifier.weight(1f)
                        )
                      }
                    }

                    // Cross-Section Diagram
                    val signedVisualDeg = when (solved.listSide) {
                      ListSide.STARBOARD -> solved.listDegrees.toFloat()
                      ListSide.PORT -> -solved.listDegrees.toFloat()
                      ListSide.EVEN -> 0f
                    }
                    val visualPort = if (solved.mid.hasKnownDraft) solved.mid.portDraft else if (solved.fwd.hasKnownDraft) solved.fwd.portDraft else solved.aft.portDraft
                    val visualStbd = if (solved.mid.hasKnownDraft) solved.mid.stbdDraft else if (solved.fwd.hasKnownDraft) solved.fwd.stbdDraft else solved.aft.stbdDraft
                    CheckListCrossSectionCanvas(
                      heelDeg = signedVisualDeg,
                      portDraft = visualPort,
                      stbdDraft = visualStbd,
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                    )
                  }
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
private fun SixDraftSummaryRow(
  label: String,
  station: com.example.domain.StationOppositeDraftResult
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(0.95f)) {
      Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
      Text(
        text = "B=${"%.1f".format(station.breadthMeters)}m • Δ${"%.1f".format(station.absDiffCm)}cm",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    Text(
      text = if (station.hasKnownDraft) "%.3f".format(station.portDraft) else "—",
      style = MonoNumericStyles.ValueSmall,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(1f)
    )
    Text(
      text = if (station.hasKnownDraft) "%.3f".format(station.stbdDraft) else "—",
      style = MonoNumericStyles.ValueSmall,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(1f)
    )
    Text(
      text = if (station.hasKnownDraft) "%.3f".format(station.meanDraft) else "—",
      style = MonoNumericStyles.ValueSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(1f)
    )
  }
}

@Composable
private fun SummaryStatPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(value, style = MonoNumericStyles.ValueSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
  }
}

@Composable
private fun CheckListCrossSectionCanvas(
  heelDeg: Float,
  portDraft: Double,
  stbdDraft: Double,
  modifier: Modifier = Modifier
) {
  val hullFill = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
  val hullStroke = MaterialTheme.colorScheme.primary
  val waterColor = MaterialTheme.colorScheme.secondary
  val waterFill = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
  val guideColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
  val accentColor = MaterialTheme.colorScheme.tertiary

  Box(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val cx = w / 2f
      val cy = h * 0.55f

      drawRect(
        color = waterFill,
        topLeft = Offset(0f, cy),
        size = Size(w, h - cy)
      )
      drawLine(
        color = waterColor,
        start = Offset(12f, cy),
        end = Offset(w - 12f, cy),
        strokeWidth = 3f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
      )
      drawLine(
        color = guideColor,
        start = Offset(cx, 12f),
        end = Offset(cx, h - 10f),
        strokeWidth = 2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
      )

      val visualAngle = heelDeg.coerceIn(-25f, 25f)
      val hullHalfW = maxOf(80f, w * 0.22f)
      val hullTop = cy - h * 0.27f
      val hullBot = cy + h * 0.23f

      rotate(degrees = visualAngle, pivot = Offset(cx, cy)) {
        val hullPath = Path().apply {
          moveTo(cx - hullHalfW, hullTop)
          lineTo(cx + hullHalfW, hullTop)
          lineTo(cx + hullHalfW * 0.90f, hullBot - 14f)
          quadraticTo(cx + hullHalfW * 0.80f, hullBot, cx + hullHalfW * 0.5f, hullBot)
          lineTo(cx - hullHalfW * 0.5f, hullBot)
          quadraticTo(cx - hullHalfW * 0.80f, hullBot, cx - hullHalfW * 0.90f, hullBot - 14f)
          close()
        }
        drawPath(hullPath, color = hullFill)
        drawPath(hullPath, color = hullStroke, style = Stroke(width = 3.5f))

        drawRect(
          color = hullStroke.copy(alpha = 0.35f),
          topLeft = Offset(cx - hullHalfW * 0.45f, hullTop - 10f),
          size = Size(hullHalfW * 0.90f, 10f)
        )
        drawLine(
          color = accentColor,
          start = Offset(cx, hullTop - 22f),
          end = Offset(cx, hullBot - 6f),
          strokeWidth = 2.5f
        )
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .padding(horizontal = 8.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
      ) {
        Text(
          text = "PORT: ${"%.3f".format(portDraft)} m",
          style = MonoNumericStyles.ValueSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
      ) {
        Text(
          text = "STBD: ${"%.3f".format(stbdDraft)} m",
          style = MonoNumericStyles.ValueSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
      }
    }
  }
}
