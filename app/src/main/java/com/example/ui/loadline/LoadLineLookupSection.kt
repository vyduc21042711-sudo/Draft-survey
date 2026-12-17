package com.example.ui.loadline

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.LoadLineLocator
import com.example.domain.LoadLineLookupResult
import com.example.domain.LoadLineMarkCode
import com.example.domain.WorldPortSpec
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles

enum class LoadLineLookupMode {
  PORT_NAME,
  COORDINATES
}

@Composable
fun LoadLinePortOrPositionFinderCard(
  lookupMode: LoadLineLookupMode,
  onLookupModeChange: (LoadLineLookupMode) -> Unit,
  portInput: String,
  onPortInputChange: (String) -> Unit,
  portSuggestions: List<WorldPortSpec>,
  selectedPort: WorldPortSpec?,
  onSelectPort: (WorldPortSpec) -> Unit,
  latInput: String,
  onLatInputChange: (String) -> Unit,
  isNorth: Boolean,
  onToggleNorth: () -> Unit,
  lonInput: String,
  onLonInputChange: (String) -> Unit,
  isEast: Boolean,
  onToggleEast: () -> Unit,
  onApplyQuickCoordPreset: (lat: Double, lon: Double) -> Unit,
  selectedMonth: Int,
  clampedDay: Int,
  isShipOver100m: Boolean,
  isVi: Boolean,
  resolvedResult: LoadLineLookupResult?,
  coordErrorMessage: String?,
  markAccentColorProvider: (LoadLineMarkCode) -> Color,
  onOpenZoomChart: () -> Unit,
  onSelectForLoadPort: ((String) -> Unit)? = null,
  onSelectForDisport: ((String) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("loadline_finder_card")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Card Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Filled.MyLocation,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
          )
          Column {
            Text(
              text = tr(
                "Tra cứu Vùng theo Cảng / Vị trí & Thời gian",
                "Zone Finder by Port / Position & Date"
              ),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = tr(
                "Nhập tên cảng hoặc tọa độ Lat/Lon để xác định vùng trên bản đồ",
                "Enter a port name or Lat/Lon position to resolve active zone"
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      // Mode Toggle Chips (Port Name vs Coordinates)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = lookupMode == LoadLineLookupMode.PORT_NAME,
          onClick = { onLookupModeChange(LoadLineLookupMode.PORT_NAME) },
          leadingIcon = {
            Icon(Icons.Filled.Anchor, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text(tr("Tên cảng", "Port Name"), fontWeight = FontWeight.SemiBold) },
          modifier = Modifier
            .weight(1f)
            .testTag("lookup_mode_port_chip")
        )
        FilterChip(
          selected = lookupMode == LoadLineLookupMode.COORDINATES,
          onClick = { onLookupModeChange(LoadLineLookupMode.COORDINATES) },
          leadingIcon = {
            Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text(tr("Vị trí (Tọa độ)", "Position (Lat/Lon)"), fontWeight = FontWeight.SemiBold) },
          modifier = Modifier
            .weight(1f)
            .testTag("lookup_mode_coord_chip")
        )
      }

      if (lookupMode == LoadLineLookupMode.PORT_NAME) {
        OutlinedTextField(
          value = portInput,
          onValueChange = onPortInputChange,
          placeholder = {
            Text(
              tr(
                "Nhập tên cảng (vd: Hải Phòng, Cẩm Phả, Singapore, Busan, Santos...)",
                "Type port name (e.g. Hai Phong, Singapore, Busan, Rotterdam...)"
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (portInput.isNotEmpty()) {
              IconButton(onClick = { onPortInputChange("") }) {
                Icon(Icons.Filled.Clear, contentDescription = tr("Xóa", "Clear"))
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("loadline_port_name_input")
        )

        // Matching port suggestion chips
        if (portSuggestions.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = if (portInput.isBlank()) {
                tr("Cảng phổ biến (chạm để chọn):", "Popular ports (tap to select):")
              } else {
                tr("Cảng phù hợp (${portSuggestions.size}):", "Matching ports (${portSuggestions.size}):")
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              portSuggestions.forEach { port ->
                val isSelected = selectedPort?.id == port.id
                FilterChip(
                  selected = isSelected,
                  onClick = { onSelectPort(port) },
                  label = {
                    Text(
                      text = "${port.name} (${port.countryCode})",
                      maxLines = 1
                    )
                  },
                  modifier = Modifier.testTag("port_suggestion_${port.id}")
                )
              }
            }
          }
        } else if (portInput.isNotBlank()) {
          Text(
            text = tr(
              "Không thấy cảng trong danh mục có sẵn — chuyển sang tab \"Vị trí (Tọa độ)\" hoặc dán thẳng cặp Lat, Lon (vd: 20.86, 106.68).",
              "Port not in built-in list — switch to \"Position (Lat/Lon)\" or paste coordinates (e.g. 20.86, 106.68)."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      } else {
        // Coordinates mode: Lat + N/S & Lon + E/W
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = latInput,
            onValueChange = onLatInputChange,
            label = { Text(tr("Vĩ độ (Lat)", "Latitude"), maxLines = 1) },
            placeholder = { Text("20.86 / 20°51.6'") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("loadline_lat_input")
          )
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier
              .height(54.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onToggleNorth)
              .minimumInteractiveComponentSize()
              .testTag("loadline_lat_hemi_toggle")
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 14.dp)
            ) {
              Text(
                text = if (isNorth) "N" else "S",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = lonInput,
            onValueChange = onLonInputChange,
            label = { Text(tr("Kinh độ (Lon)", "Longitude"), maxLines = 1) },
            placeholder = { Text("106.68 / 106°40.8'") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("loadline_lon_input")
          )
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier
              .height(54.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onToggleEast)
              .minimumInteractiveComponentSize()
              .testTag("loadline_lon_hemi_toggle")
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 14.dp)
            ) {
              Text(
                text = if (isEast) "E" else "W",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
          }
        }

        // Quick example coordinates strip
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = tr("Mẫu:", "Presets:"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          FilterChip(
            selected = false,
            onClick = { onApplyQuickCoordPreset(20.86, 106.68) },
            label = { Text("Biển Đông (20.86°N, 106.68°E)") }
          )
          FilterChip(
            selected = false,
            onClick = { onApplyQuickCoordPreset(1.26, 103.82) },
            label = { Text("Singapore (1.26°N, 103.82°E)") }
          )
          FilterChip(
            selected = false,
            onClick = { onApplyQuickCoordPreset(51.92, 4.48) },
            label = { Text("North Sea (51.92°N, 4.48°E)") }
          )
          FilterChip(
            selected = false,
            onClick = { onApplyQuickCoordPreset(-20.31, 118.58) },
            label = { Text("NW Aus (20.31°S, 118.58°E)") }
          )
          FilterChip(
            selected = false,
            onClick = { onApplyQuickCoordPreset(-37.83, 144.92) },
            label = { Text("Melbourne (37.83°S, 144.92°E)") }
          )
        }

        if (coordErrorMessage != null) {
          Text(
            text = coordErrorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
          )
        }
      }

      // Summary bar showing current Time & LOA being evaluated
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = tr(
                "Thời gian áp dụng: %02d/%02d".format(clampedDay, selectedMonth),
                "Active Date: %02d/%02d".format(clampedDay, selectedMonth)
              ),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.DirectionsBoat,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = if (isShipOver100m) "> 100 m" else "≤ 100 m",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
      }

      // Resolved Result Card
      if (resolvedResult != null) {
        val markColor = markAccentColorProvider(resolvedResult.activeMark)
        val scheduleLine = if (isShipOver100m) {
          if (isVi) resolvedResult.zone.scheduleOver100mVi else resolvedResult.zone.scheduleOver100mEn
        } else {
          if (isVi) resolvedResult.zone.scheduleUnderOrEqual100mVi else resolvedResult.zone.scheduleUnderOrEqual100mEn
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = markColor.copy(alpha = 0.11f),
          border = BorderStroke(1.5.dp, markColor.copy(alpha = 0.65f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("loadline_resolved_result_box")
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = tr("KẾT QUẢ XÁC ĐỊNH VÙNG", "RESOLVED LOAD LINE ZONE"),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = markColor
                )
                Text(
                  text = if (isVi) resolvedResult.zone.titleVi else resolvedResult.zone.titleEn,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = if (resolvedResult.matchedPort != null) {
                    "${resolvedResult.matchedPort.name} [${resolvedResult.matchedPort.countryCode}] • ${
                      LoadLineLocator.formatCoordPair(resolvedResult.lat, resolvedResult.lon)
                    }"
                  } else {
                    tr(
                      "Tọa độ: ${LoadLineLocator.formatCoordPair(resolvedResult.lat, resolvedResult.lon)}",
                      "Position: ${LoadLineLocator.formatCoordPair(resolvedResult.lat, resolvedResult.lon)}"
                    )
                  },
                  style = MonoNumericStyles.ValueSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              Spacer(Modifier.width(8.dp))

              Surface(
                shape = RoundedCornerShape(10.dp),
                color = markColor
              ) {
                Text(
                  text = "${resolvedResult.activeMark.maxLoadZoneName} (${resolvedResult.activeMark.code})",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
              }
            }

            HorizontalDivider(color = markColor.copy(alpha = 0.25f))

            Text(
              text = if (isVi) resolvedResult.boundaryNoteVi else resolvedResult.boundaryNoteEn,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )

            Text(
              text = scheduleLine,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedButton(
                onClick = onOpenZoomChart,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("resolved_zoom_map_btn")
              ) {
                Icon(Icons.Filled.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr("Xem vị trí trên bản đồ", "View Pin on Chart"), maxLines = 1)
              }

              if (onSelectForLoadPort != null) {
                OutlinedButton(
                  onClick = { onSelectForLoadPort(resolvedResult.activeMark.maxLoadZoneName) },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp)
                ) {
                  Text(tr("Đặt Loadport", "Set Loadport"), maxLines = 1)
                }
              }

              if (onSelectForDisport != null) {
                OutlinedButton(
                  onClick = { onSelectForDisport(resolvedResult.activeMark.maxLoadZoneName) },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp)
                ) {
                  Text(tr("Đặt Disport", "Set Disport"), maxLines = 1)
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
fun WorldLoadLinePinOverlay(
  lat: Double,
  lon: Double,
  pinColor: Color,
  label: String?,
  modifier: Modifier = Modifier
) {
  val (xFrac, yFrac) = LoadLineLocator.latLonToChartNormalized(lat, lon)

  Box(modifier = modifier.fillMaxSize()) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * xFrac
      val cy = size.height * yFrac

      // Crosshair guide lines
      drawLine(
        color = pinColor.copy(alpha = 0.55f),
        start = Offset(0f, cy),
        end = Offset(size.width, cy),
        strokeWidth = 1.2.dp.toPx()
      )
      drawLine(
        color = pinColor.copy(alpha = 0.55f),
        start = Offset(cx, 0f),
        end = Offset(cx, size.height),
        strokeWidth = 1.2.dp.toPx()
      )

      // Outer halo ring
      drawCircle(
        color = pinColor.copy(alpha = 0.25f),
        radius = 14.dp.toPx(),
        center = Offset(cx, cy)
      )
      drawCircle(
        color = Color.White,
        radius = 7.dp.toPx(),
        center = Offset(cx, cy)
      )
      drawCircle(
        color = pinColor,
        radius = 4.8.dp.toPx(),
        center = Offset(cx, cy)
      )
      drawCircle(
        color = Color(0xFF0F172A),
        radius = 7.dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = 1.5.dp.toPx())
      )
    }

    if (label != null) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xCC0B1729),
        border = BorderStroke(1.dp, pinColor),
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(8.dp)
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
      }
    }
  }
}
