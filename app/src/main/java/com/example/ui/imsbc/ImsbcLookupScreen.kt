package com.example.ui.imsbc

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.ImsbcCargoSpec
import com.example.domain.ImsbcCatalog
import com.example.domain.ImsbcGroup
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr

@Composable
fun ImsbcLookupScreen(
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val language = LocalAppLanguage.current
  val clipboard = LocalClipboardManager.current

  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedGroupName by rememberSaveable { mutableStateOf<String?>(null) }
  var onlyUpdated0723 by rememberSaveable { mutableStateOf(false) }
  var showLegend by rememberSaveable { mutableStateOf(false) }
  var selectedCargo by remember { mutableStateOf<ImsbcCargoSpec?>(null) }

  val selectedGroup = remember(selectedGroupName) {
    selectedGroupName?.let { name -> ImsbcGroup.entries.firstOrNull { it.name == name } }
  }

  val filteredCargoes = remember(searchQuery, selectedGroup, onlyUpdated0723) {
    ImsbcCatalog.filterCargoes(
      query = searchQuery,
      groupFilter = selectedGroup,
      onlyUpdated0723 = onlyUpdated0723
    )
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. IMSBC Amendment 07-23 Banner + Collapsible Legend
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          ),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "IMSBC Code — Amendment 07-23",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
                Text(
                  text = tr(
                    "MSC.539(107) hiệu lực 01/01/2025 • ${ImsbcCatalog.allCargoes.size} mặt hàng rời phổ biến",
                    "MSC.539(107) effective 1 Jan 2025 • ${ImsbcCatalog.allCargoes.size} bulk schedules"
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              IconButton(
                onClick = { showLegend = !showLegend },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("imsbc_legend_toggle")
              ) {
                Icon(
                  imageVector = if (showLegend) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                  contentDescription = tr("Chú giải Nhóm & MHB", "Groups & MHB Legend"),
                  tint = MaterialTheme.colorScheme.primary
                )
              }
            }

            AnimatedVisibility(visible = showLegend) {
              Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
              ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ImsbcGroup.entries.forEach { grp ->
                  Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    ImsbcGroupBadge(group = grp)
                    Text(
                      text = tr(grp.descriptionVi, grp.descriptionEn),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                  }
                }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text(
                    text = tr(
                      "Mã MHB: CB (Bắt lửa) • SH (Tự nóng) • WF (Phát khí cháy khi ẩm) • WT (Phát khí độc khi ẩm) • OH (Các nguy hại khác / Hút O₂) • TX (Độc) • CR (Ăn mòn)",
                      "MHB Codes: CB (Combustible) • SH (Self-heating) • WF (Flammable gas when wet) • WT (Toxic gas when wet) • OH (Other / O₂ depletion) • TX (Toxic) • CR (Corrosive)"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                  )
                }
              }
            }
          }
        }
      }

      // 2. Search Bar
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          label = {
            Text(
              tr(
                "Tìm BCSN, tên hàng, mã UN, TML, khí độc...",
                "Search BCSN, cargo name, UN no., TML, hazard..."
              )
            )
          },
          placeholder = {
            Text(
              tr(
                "VD: than, niken, UN 1408, DRI, bot ca...",
                "e.g. coal, nickel, UN 1408, DRI, fish meal..."
              )
            )
          },
          leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null)
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { searchQuery = "" },
                modifier = Modifier.testTag("imsbc_search_clear")
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = tr("Xóa tìm kiếm", "Clear search")
                )
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("imsbc_search_input")
        )
      }

      // 3. Group & 07-23 Filter Chips
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FilterChip(
            selected = selectedGroup == null && !onlyUpdated0723,
            onClick = {
              selectedGroupName = null
              onlyUpdated0723 = false
            },
            label = { Text(tr("Tất cả (${ImsbcCatalog.allCargoes.size})", "All (${ImsbcCatalog.allCargoes.size})")) },
            modifier = Modifier.testTag("imsbc_filter_all")
          )
          FilterChip(
            selected = onlyUpdated0723,
            onClick = { onlyUpdated0723 = !onlyUpdated0723 },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.NewReleases,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
            },
            label = { Text(tr("Mới / Sửa 07-23", "Amdt 07-23")) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
            ),
            modifier = Modifier.testTag("imsbc_filter_0723")
          )
          ImsbcGroup.entries.forEach { grp ->
            FilterChip(
              selected = selectedGroup == grp,
              onClick = {
                selectedGroupName = if (selectedGroup == grp) null else grp.name
              },
              label = { Text(grp.code) },
              modifier = Modifier.testTag("imsbc_filter_${grp.name.lowercase()}")
            )
          }
        }
      }

      // 4. Results count bar
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = tr(
              "Hiển thị ${filteredCargoes.size} / ${ImsbcCatalog.allCargoes.size} mặt hàng",
              "Showing ${filteredCargoes.size} of ${ImsbcCatalog.allCargoes.size} schedules"
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          if (searchQuery.isNotBlank() || selectedGroup != null || onlyUpdated0723) {
            TextButton(
              onClick = {
                searchQuery = ""
                selectedGroupName = null
                onlyUpdated0723 = false
              }
            ) {
              Text(tr("Đặt lại bộ lọc", "Reset filters"))
            }
          }
        }
      }

      // 5. Empty state or Cargo List
      if (filteredCargoes.isEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
              )
              Text(
                text = tr(
                  "Không tìm thấy hàng phù hợp với \"$searchQuery\".",
                  "No IMSBC cargo schedules match \"$searchQuery\"."
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
              )
              OutlinedButton(
                onClick = {
                  searchQuery = ""
                  selectedGroupName = null
                  onlyUpdated0723 = false
                }
              ) {
                Text(tr("Xem tất cả danh mục", "Show all schedules"))
              }
            }
          }
        }
      } else {
        items(filteredCargoes, key = { it.id }) { cargo ->
          ImsbcCargoSummaryCard(
            cargo = cargo,
            onClick = { selectedCargo = cargo }
          )
        }
      }
    }
  }

  selectedCargo?.let { activeCargo ->
    ImsbcCargoDetailDialog(
      cargo = activeCargo,
      onCopySummary = { summaryText ->
        clipboard.setText(AnnotatedString(summaryText))
        onShowMessage(
          str(
            language,
            "Đã sao chép thông tin IMSBC của ${activeCargo.bcsn}",
            "Copied IMSBC details for ${activeCargo.bcsn}"
          )
        )
      },
      onDismiss = { selectedCargo = null }
    )
  }
}

@Composable
fun ImsbcCargoSummaryCard(
  cargo: ImsbcCargoSpec,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(
      width = 1.dp,
      color = if (cargo.tmlRequired) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
      }
    ),
    modifier = modifier
      .fillMaxWidth()
      .testTag("imsbc_card_${cargo.id}")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // Top badges row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        ImsbcGroupBadge(group = cargo.group)

        if (cargo.tmlRequired) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.errorContainer
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.WaterDrop,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(12.dp)
              )
              Text(
                text = tr("Cần TML & MC", "TML & MC Req."),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
            }
          }
        }

        if (cargo.isNewOrUpdated0723) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer
          ) {
            Text(
              text = "07-23",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
          }
        }

        cargo.unNumber?.let { un ->
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
          ) {
            Text(
              text = un,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
          }
        }
      }

      // BCSN & Vietnamese Name
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = cargo.bcsn,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.primary
        )
        Text(
          text = cargo.nameVi,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      // Quick Physical Strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier.weight(1f)
        ) {
          Text(
            text = "SF: ${cargo.stowageFactorM3PerMt} m³/t",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier.weight(1f)
        ) {
          Text(
            text = cargo.classOrMhb,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // Hazard Preview
      Text(
        text = tr(cargo.hazardsVi, cargo.hazardsEn),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun ImsbcGroupBadge(
  group: ImsbcGroup,
  modifier: Modifier = Modifier
) {
  val (bgColor, fgColor) = when (group) {
    ImsbcGroup.A -> Color(0xFFFFEBEE) to Color(0xFFB71C1C)
    ImsbcGroup.B -> Color(0xFFFFF3E0) to Color(0xFFE65100)
    ImsbcGroup.A_AND_B -> Color(0xFFF3E5F5) to Color(0xFF6A1B9A)
    ImsbcGroup.C -> Color(0xFFE8F5E9) to Color(0xFF1B5E20)
  }

  Surface(
    shape = RoundedCornerShape(8.dp),
    color = bgColor,
    border = BorderStroke(0.8.dp, fgColor.copy(alpha = 0.45f)),
    modifier = modifier
  ) {
    Text(
      text = group.code,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.ExtraBold,
      color = fgColor,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
    )
  }
}

@Composable
fun ImsbcCargoDetailDialog(
  cargo: ImsbcCargoSpec,
  onCopySummary: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val language = LocalAppLanguage.current

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .padding(horizontal = 16.dp, vertical = 24.dp)
        .widthIn(max = 680.dp)
        .fillMaxWidth()
        .heightIn(max = 760.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Header Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              ImsbcGroupBadge(group = cargo.group)
              if (cargo.isNewOrUpdated0723) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                  Text(
                    text = "Amdt 07-23",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                  )
                }
              }
            }
            Text(
              text = cargo.bcsn,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = cargo.nameVi,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Filled.Close, contentDescription = tr("Đóng", "Close"))
          }
        }

        // Scrollable Body
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Amendment badge banner
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = tr(cargo.amendmentNoteVi, cargo.amendmentNoteEn),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
          }

          // Technical Grid
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              DetailKeyValueRow(
                label = tr("Phân loại / MHB", "Class / MHB"),
                value = cargo.classOrMhb
              )
              DetailKeyValueRow(
                label = tr("Hệ số chất xếp (SF)", "Stowage Factor (SF)"),
                value = "${cargo.stowageFactorM3PerMt} m³/MT"
              )
              DetailKeyValueRow(
                label = tr("Góc nghỉ (Angle of Repose)", "Angle of Repose"),
                value = cargo.angleOfReposeDeg
              )
              DetailKeyValueRow(
                label = tr("Chứng thư TML & Độ ẩm", "TML & Moisture Cert."),
                value = if (cargo.tmlRequired) {
                  tr("BẮT BUỘC (Kiểm tra MC < TML & Can Test)", "MANDATORY (Verify MC < TML & Can Test)")
                } else {
                  tr("Không yêu cầu TML (Giữ khô theo quy chuẩn)", "Not required (keep dry per schedule)")
                },
                highlightError = cargo.tmlRequired
              )
            }
          }

          DetailSectionCard(
            icon = Icons.Filled.Warning,
            title = tr("Nguy hiểm chính", "Main Hazards"),
            body = tr(cargo.hazardsVi, cargo.hazardsEn),
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
            tintColor = MaterialTheme.colorScheme.error
          )

          DetailSectionCard(
            icon = Icons.Filled.Shield,
            title = tr("Biện pháp xếp hàng & Chuẩn bị hầm", "Carriage & Hold Precautions"),
            body = tr(cargo.carriagePrecautionsVi, cargo.carriagePrecautionsEn),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            tintColor = MaterialTheme.colorScheme.primary
          )

          DetailSectionCard(
            icon = Icons.Filled.Air,
            title = tr("Thông gió & Giám sát khí / nhiệt độ", "Ventilation & Gas/Temp Monitoring"),
            body = tr(cargo.ventilationAndMonitoringVi, cargo.ventilationAndMonitoringEn),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
            tintColor = MaterialTheme.colorScheme.tertiary
          )
        }

        // Bottom Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = {
              val summary = buildString {
                appendLine("=== ${cargo.bcsn} (${cargo.nameVi}) ===")
                appendLine("Group: ${cargo.group.code} | Class/MHB: ${cargo.classOrMhb}")
                appendLine("SF: ${cargo.stowageFactorM3PerMt} m3/MT | Angle: ${cargo.angleOfReposeDeg}")
                appendLine("TML Required: ${if (cargo.tmlRequired) "YES" else "NO"}")
                appendLine("${str(language, "Nguy hiểm", "Hazards")}: ${str(language, cargo.hazardsVi, cargo.hazardsEn)}")
                appendLine("${str(language, "Phòng ngừa", "Precautions")}: ${str(language, cargo.carriagePrecautionsVi, cargo.carriagePrecautionsEn)}")
                appendLine("${str(language, "Thông gió/Đo khí", "Ventilation/Monitoring")}: ${str(language, cargo.ventilationAndMonitoringVi, cargo.ventilationAndMonitoringEn)}")
              }
              onCopySummary(summary)
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("imsbc_copy_btn")
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Sao chép", "Copy"))
          }
          Button(
            onClick = onDismiss,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("imsbc_close_btn")
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Đóng", "Close"))
          }
        }
      }
    }
  }
}

@Composable
private fun DetailKeyValueRow(
  label: String,
  value: String,
  highlightError: Boolean = false
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(0.44f)
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Bold,
      color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(0.56f)
    )
  }
}

@Composable
private fun DetailSectionCard(
  icon: ImageVector,
  title: String,
  body: String,
  containerColor: Color,
  tintColor: Color
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = containerColor,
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
          imageVector = icon,
          contentDescription = null,
          tint = tintColor,
          modifier = Modifier.size(18.dp)
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = tintColor
        )
      }
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface
      )
    }
  }
}
