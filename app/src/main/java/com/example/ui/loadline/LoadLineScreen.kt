package com.example.ui.loadline

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.AppLanguage
import com.example.domain.LoadLineCatalog
import com.example.domain.LoadLineLocator
import com.example.domain.LoadLineLookupResult
import com.example.domain.LoadLineMarkCode
import com.example.domain.LoadLineZoneCategory
import com.example.domain.LoadLineZoneSpec
import com.example.domain.WorldPortSpec
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.theme.MonoNumericStyles
import java.util.Calendar
import kotlin.math.abs

private val ZoneTropicalBg = Color(0xFF0F766E)
private val ZoneSummerBg = Color(0xFFD97706)
private val ZoneWinterBg = Color(0xFF1D4ED8)
private val ZoneWnaBg = Color(0xFF6D28D9)
private val ZoneFreshBg = Color(0xFF0284C7)

@Composable
fun LoadLineScreen(
  modifier: Modifier = Modifier,
  onSelectForLoadPort: ((String) -> Unit)? = null,
  onSelectForDisport: ((String) -> Unit)? = null,
  onCloseDialog: (() -> Unit)? = null
) {
  val lang = LocalAppLanguage.current
  val isVi = lang == AppLanguage.VIETNAMESE
  val calendar = remember { Calendar.getInstance() }
  val todayMonth = remember { calendar.get(Calendar.MONTH) + 1 }
  val todayDay = remember { calendar.get(Calendar.DAY_OF_MONTH) }

  var selectedMonth by rememberSaveable { mutableIntStateOf(todayMonth) }
  var selectedDay by rememberSaveable { mutableIntStateOf(todayDay) }
  var isShipOver100m by rememberSaveable { mutableStateOf(true) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf<LoadLineZoneCategory?>(null) }
  var showPlimsollGuide by rememberSaveable { mutableStateOf(false) }
  var showFullscreenChart by remember { mutableStateOf(false) }
  var highlightedMark by remember { mutableStateOf(LoadLineMarkCode.S) }

  // Port / Coordinate Finder State
  var lookupMode by remember { mutableStateOf(LoadLineLookupMode.PORT_NAME) }
  var portInput by rememberSaveable { mutableStateOf("") }
  var selectedPort by remember { mutableStateOf<WorldPortSpec?>(LoadLineLocator.worldPorts.firstOrNull()) }
  var latInput by rememberSaveable { mutableStateOf("20.86") }
  var isNorth by rememberSaveable { mutableStateOf(true) }
  var lonInput by rememberSaveable { mutableStateOf("106.68") }
  var isEast by rememberSaveable { mutableStateOf(true) }

  val maxDaysInSelectedMonth = remember(selectedMonth) { maxDaysForMonth(selectedMonth) }
  val clampedDay = selectedDay.coerceIn(1, maxDaysInSelectedMonth)

  val portSuggestions = remember(portInput) {
    LoadLineLocator.searchPorts(portInput, limit = 10)
  }

  val parsedCoordResult = remember(latInput, isNorth, lonInput, isEast) {
    val pairInLat = LoadLineLocator.parseCoordinatePair(latInput)
    if (pairInLat != null) {
      Pair<Double?, Double?>(pairInLat.first, pairInLat.second)
    } else {
      val parsedLat = LoadLineLocator.parseCoordinateComponent(latInput, isLatitude = true)?.let { rawLat ->
        val upper = latInput.uppercase()
        when {
          upper.contains('S') || latInput.trim().startsWith("-") -> rawLat
          upper.contains('N') -> abs(rawLat)
          else -> if (isNorth) abs(rawLat) else -abs(rawLat)
        }
      }
      val parsedLon = LoadLineLocator.parseCoordinateComponent(lonInput, isLatitude = false)?.let { rawLon ->
        val upper = lonInput.uppercase()
        when {
          upper.contains('W') || lonInput.trim().startsWith("-") -> rawLon
          upper.contains('E') -> abs(rawLon)
          else -> if (isEast) abs(rawLon) else -abs(rawLon)
        }
      }
      Pair(parsedLat, parsedLon)
    }
  }

  val coordErrorMessage: String? = remember(lookupMode, latInput, lonInput, parsedCoordResult, isVi) {
    if (lookupMode != LoadLineLookupMode.COORDINATES) {
      null
    } else {
      val (pLat, pLon) = parsedCoordResult
      when {
        latInput.isBlank() || lonInput.isBlank() -> null
        pLat == null -> str(lang, "Vĩ độ chưa hợp lệ (nhập -90..90 hoặc 20°51.6').", "Invalid Latitude (enter 0..90 or 20°51.6').")
        pLon == null -> str(lang, "Kinh độ chưa hợp lệ (nhập -180..180 hoặc 106°40.8').", "Invalid Longitude (enter 0..180 or 106°40.8').")
        else -> null
      }
    }
  }

  val resolvedLookup: LoadLineLookupResult? = remember(
    lookupMode,
    portInput,
    selectedPort,
    parsedCoordResult,
    selectedMonth,
    clampedDay,
    isShipOver100m
  ) {
    when (lookupMode) {
      LoadLineLookupMode.PORT_NAME -> {
        val pastedCoords = LoadLineLocator.parseCoordinatePair(portInput)
        if (pastedCoords != null) {
          LoadLineLocator.resolveByCoordinates(
            lat = pastedCoords.first,
            lon = pastedCoords.second,
            month = selectedMonth,
            day = clampedDay,
            isShipOver100m = isShipOver100m
          )
        } else {
          val activePort = selectedPort ?: portSuggestions.firstOrNull()
          activePort?.let { port ->
            LoadLineLocator.resolveByPort(
              port = port,
              month = selectedMonth,
              day = clampedDay,
              isShipOver100m = isShipOver100m
            )
          }
        }
      }
      LoadLineLookupMode.COORDINATES -> {
        val latVal = parsedCoordResult.first
        val lonVal = parsedCoordResult.second
        if (latVal != null && lonVal != null) {
          LoadLineLocator.resolveByCoordinates(
            lat = latVal,
            lon = lonVal,
            month = selectedMonth,
            day = clampedDay,
            isShipOver100m = isShipOver100m
          )
        } else {
          null
        }
      }
    }
  }

  val filteredZones = remember(searchQuery, selectedCategory) {
    LoadLineCatalog.filterZones(
      query = searchQuery,
      categoryFilter = selectedCategory
    )
  }

  val isPickerMode = onSelectForLoadPort != null || onSelectForDisport != null

  if (showFullscreenChart) {
    FullscreenLoadLineChartDialog(
      pinnedLookup = resolvedLookup,
      markColor = resolvedLookup?.let { markAccentColor(it.activeMark) } ?: ZoneSummerBg,
      onDismiss = { showFullscreenChart = false }
    )
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 820.dp)
        .fillMaxSize()
        .testTag("load_line_screen_list"),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (isPickerMode) {
        item(key = "picker_header") {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = tr("Tra cứu nhanh Load Line Chart", "Quick Load Line Lookup"),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                  text = tr(
                    "Tìm cảng/vùng biển để áp dụng vùng mớn nước cho Loadport hoặc Disport.",
                    "Search port/sea to apply Load Line zone to Loadport or Disport."
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
              }
              if (onCloseDialog != null) {
                IconButton(
                  onClick = onCloseDialog,
                  modifier = Modifier.testTag("close_loadline_picker_btn")
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = tr("Đóng", "Close"),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                  )
                }
              }
            }
          }
        }
      }

      // 1. Port / Coordinate & Date Zone Finder Card
      item(key = "port_coord_finder_card") {
        LoadLinePortOrPositionFinderCard(
          lookupMode = lookupMode,
          onLookupModeChange = { nextMode ->
            lookupMode = nextMode
            if (nextMode == LoadLineLookupMode.COORDINATES && selectedPort != null) {
              val p = selectedPort!!
              latInput = "%.2f".format(abs(p.lat))
              isNorth = p.lat >= 0.0
              lonInput = "%.2f".format(abs(p.lon))
              isEast = p.lon >= 0.0
            }
          },
          portInput = portInput,
          onPortInputChange = { next ->
            portInput = next
            val matches = LoadLineLocator.searchPorts(next, limit = 1)
            if (next.isNotBlank() && matches.isNotEmpty()) {
              selectedPort = matches.first()
            }
          },
          portSuggestions = portSuggestions,
          selectedPort = selectedPort,
          onSelectPort = { port ->
            selectedPort = port
            portInput = port.name
            latInput = "%.2f".format(abs(port.lat))
            isNorth = port.lat >= 0.0
            lonInput = "%.2f".format(abs(port.lon))
            isEast = port.lon >= 0.0
          },
          latInput = latInput,
          onLatInputChange = { next ->
            latInput = next
            val upper = next.uppercase()
            if (upper.contains('S') || next.trim().startsWith("-")) isNorth = false
            else if (upper.contains('N')) isNorth = true
          },
          isNorth = isNorth,
          onToggleNorth = {
            isNorth = !isNorth
            latInput = latInput.removePrefix("-").replace(Regex("[NSns]"), "").trim()
          },
          lonInput = lonInput,
          onLonInputChange = { next ->
            lonInput = next
            val upper = next.uppercase()
            if (upper.contains('W') || next.trim().startsWith("-")) isEast = false
            else if (upper.contains('E')) isEast = true
          },
          isEast = isEast,
          onToggleEast = {
            isEast = !isEast
            lonInput = lonInput.removePrefix("-").replace(Regex("[EWew]"), "").trim()
          },
          onApplyQuickCoordPreset = { presetLat, presetLon ->
            lookupMode = LoadLineLookupMode.COORDINATES
            latInput = "%.2f".format(abs(presetLat))
            isNorth = presetLat >= 0.0
            lonInput = "%.2f".format(abs(presetLon))
            isEast = presetLon >= 0.0
          },
          selectedMonth = selectedMonth,
          clampedDay = clampedDay,
          isShipOver100m = isShipOver100m,
          isVi = isVi,
          resolvedResult = resolvedLookup,
          coordErrorMessage = coordErrorMessage,
          markAccentColorProvider = ::markAccentColor,
          onOpenZoomChart = { showFullscreenChart = true },
          onSelectForLoadPort = onSelectForLoadPort,
          onSelectForDisport = onSelectForDisport
        )
      }

      // 2. Date & Vessel Length Quick Lookup Card
      item(key = "date_and_length_controls") {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.CalendarMonth,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary
                )
                Column {
                  Text(
                    text = tr(
                      "Ngày tra cứu: %02d/%02d".format(clampedDay, selectedMonth),
                      "Lookup Date: ${monthShortName(selectedMonth, false)} $clampedDay"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = tr("Tự động xác định Tropical / Summer / Winter", "Automatically evaluates active Load Line"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              TextButton(
                onClick = {
                  selectedMonth = todayMonth
                  selectedDay = todayDay
                },
                modifier = Modifier.testTag("loadline_today_button")
              ) {
                Text(tr("Hôm nay", "Today"))
              }
            }

            // Month selector strip
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              (1..12).forEach { month ->
                FilterChip(
                  selected = selectedMonth == month,
                  onClick = {
                    selectedMonth = month
                    selectedDay = selectedDay.coerceIn(1, maxDaysForMonth(month))
                  },
                  label = {
                    Text(
                      text = monthShortName(month, isVi),
                      maxLines = 1
                    )
                  },
                  modifier = Modifier.testTag("loadline_month_$month")
                )
              }
            }

            // Day stepper + Ship length selector
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  text = tr("Ngày:", "Day:"),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                  onClick = {
                    selectedDay = if (clampedDay <= 1) maxDaysInSelectedMonth else clampedDay - 1
                  },
                  modifier = Modifier.size(48.dp).testTag("loadline_day_minus")
                ) {
                  Icon(Icons.Filled.Remove, contentDescription = tr("Giảm ngày", "Previous day"))
                }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                  Text(
                    text = "%02d".format(clampedDay),
                    style = MonoNumericStyles.ValueMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                  )
                }
                IconButton(
                  onClick = {
                    selectedDay = if (clampedDay >= maxDaysInSelectedMonth) 1 else clampedDay + 1
                  },
                  modifier = Modifier.size(48.dp).testTag("loadline_day_plus")
                ) {
                  Icon(Icons.Filled.Add, contentDescription = tr("Tăng ngày", "Next day"))
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                  selected = isShipOver100m,
                  onClick = { isShipOver100m = true },
                  label = { Text("> 100 m", maxLines = 1) },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.DirectionsBoat,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp)
                    )
                  },
                  modifier = Modifier.testTag("ship_len_over_100_chip")
                )
                FilterChip(
                  selected = !isShipOver100m,
                  onClick = { isShipOver100m = false },
                  label = { Text("≤ 100 m", maxLines = 1) },
                  modifier = Modifier.testTag("ship_len_under_100_chip")
                )
              }
            }
          }
        }
      }

      // 3. Official World Load Line Map Preview Card (with live target pin overlay)
      item(key = "chart_preview_card") {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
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
                  imageVector = Icons.Filled.Public,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary
                )
                Column {
                  Text(
                    text = tr("Bản đồ World Load Line (1968)", "World Load Line Chart"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = tr("Chạm bản đồ để phóng to, kéo xem kinh tuyến & ranh giới", "Tap chart to zoom & inspect coordinates and zone lines"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              Button(
                onClick = { showFullscreenChart = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.height(48.dp).testTag("open_fullscreen_chart_btn")
              ) {
                Icon(Icons.Filled.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr("Phóng to", "Zoom"))
              }
            }

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2924f / 2069f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .clickable { showFullscreenChart = true }
                .testTag("loadline_chart_preview_image")
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_world_loadline_chart),
                contentDescription = tr("Bản đồ phân vùng Load Line thế giới", "World Load Line Zones Chart"),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
              )
              if (resolvedLookup != null) {
                val pinLabel = buildString {
                  resolvedLookup.matchedPort?.let { append("${it.name} • ") }
                  append(LoadLineLocator.formatCoordPair(resolvedLookup.lat, resolvedLookup.lon))
                  append(" → ${resolvedLookup.activeMark.code}")
                }
                WorldLoadLinePinOverlay(
                  lat = resolvedLookup.lat,
                  lon = resolvedLookup.lon,
                  pinColor = markAccentColor(resolvedLookup.activeMark),
                  label = pinLabel
                )
              }
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .padding(8.dp)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.Fullscreen,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = tr("Chạm để Zoom", "Tap to Zoom"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                  )
                }
              }
            }
          }
        }
      }

      // 3. Collapsible Plimsoll Mark & Legend Card
      item(key = "plimsoll_card") {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { showPlimsollGuide = !showPlimsollGuide }
                .padding(vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Column {
                  Text(
                    text = tr("Dấu Plimsoll & Ý nghĩa các vạch (TF / F / T / S / W / WNA)", "Plimsoll Mark & Freeboard Legend"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = tr("Chạm để xem sơ đồ dấu mạn khô & công thức FWA", "Tap to view Plimsoll ladder diagram & FWA"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              Icon(
                imageVector = if (showPlimsollGuide) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = tr("Mở rộng / Thu gọn", "Expand or collapse")
              )
            }

            if (showPlimsollGuide) {
              HorizontalDivider()
              PlimsollDiagramSection(
                selectedMark = highlightedMark,
                onSelectMark = { highlightedMark = it }
              )
            }
          }
        }
      }

      // 4. Port / Sea Search Bar & Category Chips
      item(key = "search_and_filter") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
              Text(
                tr(
                  "Tìm cảng hoặc vùng biển (vd: Cam Pha, Singapore, Busan, Santos...)",
                  "Search port or sea (e.g. Cam Pha, Singapore, Busan, Santos...)"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Filled.Clear, contentDescription = tr("Xóa tìm kiếm", "Clear search"))
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("loadline_search_input")
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilterChip(
              selected = selectedCategory == null,
              onClick = { selectedCategory = null },
              label = { Text(tr("Tất cả (${LoadLineCatalog.allZones.size})", "All (${LoadLineCatalog.allZones.size})")) }
            )
            LoadLineZoneCategory.entries.forEach { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                label = { Text(if (isVi) cat.titleVi else cat.titleEn, maxLines = 1) }
              )
            }
          }
        }
      }

      // 5. Zone Cards List
      if (filteredZones.isEmpty()) {
        item(key = "empty_zones") {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = tr("Không tìm thấy vùng Load Line phù hợp.", "No matching Load Line zone found."),
                style = MaterialTheme.typography.titleSmall
              )
              Text(
                text = tr("Thử tìm bằng tên cảng tiếng Anh không dấu (vd: Hai Phong, Shanghai, Rotterdam).", "Try searching major ports or sea names (e.g. Singapore, Busan, Rotterdam)."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      } else {
        items(filteredZones, key = { it.id }) { zone ->
          val activeMark = zone.resolveMark(
            month = selectedMonth,
            day = clampedDay,
            isShipOver100m = isShipOver100m
          )
          LoadLineZoneCard(
            zone = zone,
            activeMark = activeMark,
            isShipOver100m = isShipOver100m,
            isVi = isVi,
            onSelectForLoadPort = onSelectForLoadPort,
            onSelectForDisport = onSelectForDisport
          )
        }
      }

      item(key = "bottom_spacer") {
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun LoadLineZoneCard(
  zone: LoadLineZoneSpec,
  activeMark: LoadLineMarkCode,
  isShipOver100m: Boolean,
  isVi: Boolean,
  onSelectForLoadPort: ((String) -> Unit)?,
  onSelectForDisport: ((String) -> Unit)?
) {
  val markBg = markAccentColor(activeMark)
  val scheduleText = if (isShipOver100m) {
    if (isVi) zone.scheduleOver100mVi else zone.scheduleOver100mEn
  } else {
    if (isVi) zone.scheduleUnderOrEqual100mVi else zone.scheduleUnderOrEqual100mEn
  }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, markBg.copy(alpha = 0.45f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("loadline_zone_card_${zone.id}")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isVi) zone.titleVi else zone.titleEn,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = if (isVi) zone.regionVi else zone.regionEn,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = markBg
        ) {
          Text(
            text = "${activeMark.maxLoadZoneName} (${activeMark.code})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          Text(
            text = scheduleText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "${tr("Ranh giới", "Boundaries")}: ${zone.coordinatesSummary}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      if (onSelectForLoadPort != null || onSelectForDisport != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (onSelectForLoadPort != null) {
            OutlinedButton(
              onClick = { onSelectForLoadPort(activeMark.maxLoadZoneName) },
              modifier = Modifier.weight(1f).height(48.dp)
            ) {
              Text(
                text = tr("Chọn Loadport: ${activeMark.code}", "Set Loadport: ${activeMark.code}"),
                maxLines = 1
              )
            }
          }
          if (onSelectForDisport != null) {
            OutlinedButton(
              onClick = { onSelectForDisport(activeMark.maxLoadZoneName) },
              modifier = Modifier.weight(1f).height(48.dp)
            ) {
              Text(
                text = tr("Chọn Disport: ${activeMark.code}", "Set Disport: ${activeMark.code}"),
                maxLines = 1
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlimsollDiagramSection(
  selectedMark: LoadLineMarkCode,
  onSelectMark: (LoadLineMarkCode) -> Unit
) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val onSurface = MaterialTheme.colorScheme.onSurface

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // Schematic Plimsoll Ring & Seasonal Ladder
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      modifier = Modifier
        .width(126.dp)
        .height(140.dp)
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        val ringCx = size.width * 0.28f
        val ringCy = size.height * 0.54f
        val ringR = size.minDimension * 0.19f

        // Plimsoll circle & horizontal summer bar
        drawCircle(
          color = primaryColor,
          radius = ringR,
          center = Offset(ringCx, ringCy),
          style = Stroke(width = 3.dp.toPx())
        )
        drawLine(
          color = primaryColor,
          start = Offset(ringCx - ringR * 1.45f, ringCy),
          end = Offset(ringCx + ringR * 1.45f, ringCy),
          strokeWidth = 3.dp.toPx()
        )

        // Vertical ladder spine on right (forward side)
        val spineX = size.width * 0.66f
        val tfY = size.height * 0.18f
        val fY = size.height * 0.34f
        val tY = size.height * 0.37f
        val sY = ringCy
        val wY = size.height * 0.72f
        val wnaY = size.height * 0.87f

        drawLine(
          color = onSurface,
          start = Offset(spineX, tfY),
          end = Offset(spineX, wnaY),
          strokeWidth = 2.5.dp.toPx()
        )

        val steps = listOf(
          Triple(LoadLineMarkCode.TF, tfY, true),
          Triple(LoadLineMarkCode.F, fY, true),
          Triple(LoadLineMarkCode.T, tY, false),
          Triple(LoadLineMarkCode.S, sY, false),
          Triple(LoadLineMarkCode.W, wY, false),
          Triple(LoadLineMarkCode.WNA, wnaY, false)
        )
        steps.forEach { (code, y, pointsLeft) ->
          val isSelected = selectedMark == code
          val strokeColor = if (isSelected) markAccentColor(code) else onSurface
          val strokeW = if (isSelected) 3.5.dp.toPx() else 2.2.dp.toPx()
          val endX = if (pointsLeft) spineX - size.width * 0.16f else spineX + size.width * 0.18f
          drawLine(
            color = strokeColor,
            start = Offset(spineX, y),
            end = Offset(endX, y),
            strokeWidth = strokeW
          )
        }
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        LoadLineMarkCode.entries.forEach { mark ->
          FilterChip(
            selected = selectedMark == mark,
            onClick = { onSelectMark(mark) },
            label = { Text(mark.code, fontWeight = FontWeight.Bold) }
          )
        }
      }
      Text(
        text = tr(selectedMark.labelVi, selectedMark.labelEn),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = markAccentColor(selectedMark)
      )
      Text(
        text = tr(selectedMark.summaryVi, selectedMark.summaryEn),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = tr(
          "FWA = Lượng giãn nước (Δ) / (4 × TPC) (mm)",
          "FWA = Displacement (Δ) / (4 × TPC) (mm)"
        ),
        style = MonoNumericStyles.ValueSmall,
        color = MaterialTheme.colorScheme.primary
      )
    }
  }
}

@Composable
private fun FullscreenLoadLineChartDialog(
  pinnedLookup: LoadLineLookupResult?,
  markColor: Color,
  onDismiss: () -> Unit
) {
  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }
  var containerSize by remember { mutableStateOf(IntSize.Zero) }

  fun clampOffset(candidate: Offset, targetScale: Float): Offset {
    if (targetScale <= 1f || containerSize.width == 0 || containerSize.height == 0) {
      return Offset.Zero
    }
    val maxX = (containerSize.width * (targetScale - 1f)) / 2f
    val maxY = (containerSize.height * (targetScale - 1f)) / 2f
    return Offset(
      x = candidate.x.coerceIn(-maxX, maxX),
      y = candidate.y.coerceIn(-maxY, maxY)
    )
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = Color(0xFF0A111A)
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Top Toolbar inside fullscreen chart viewer
        Surface(
          color = Color(0xFF101C2B),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = tr("Bản đồ World Load Line (Zoom ${"%.1f".format(scale)}x)", "World Load Line Chart (${"%.1f".format(scale)}x)"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
              )
              Text(
                text = if (pinnedLookup != null) {
                  val namePart = pinnedLookup.matchedPort?.name?.let { "$it • " } ?: ""
                  "$namePart${LoadLineLocator.formatCoordPair(pinnedLookup.lat, pinnedLookup.lon)} → ${pinnedLookup.activeMark.maxLoadZoneName} (${pinnedLookup.activeMark.code})"
                } else {
                  tr("Dùng 2 ngón phóng to/thu nhỏ hoặc chạm đúp", "Pinch to zoom, drag to pan, or double-tap")
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFA8BACD),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = {
                  val next = (scale - 0.5f).coerceIn(1f, 6f)
                  scale = next
                  offset = clampOffset(offset, next)
                },
                modifier = Modifier.size(48.dp)
              ) {
                Icon(Icons.Filled.Remove, contentDescription = tr("Thu nhỏ", "Zoom out"), tint = Color.White)
              }
              IconButton(
                onClick = {
                  val next = (scale + 0.5f).coerceIn(1f, 6f)
                  scale = next
                  offset = clampOffset(offset, next)
                },
                modifier = Modifier.size(48.dp)
              ) {
                Icon(Icons.Filled.Add, contentDescription = tr("Phóng to", "Zoom in"), tint = Color.White)
              }
              IconButton(
                onClick = {
                  scale = 1f
                  offset = Offset.Zero
                },
                modifier = Modifier.size(48.dp)
              ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = tr("Mặc định", "Reset zoom"), tint = Color.White)
              }
              IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp).testTag("close_fullscreen_chart_btn")
              ) {
                Icon(Icons.Filled.Close, contentDescription = tr("Đóng", "Close"), tint = Color.White)
              }
            }
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
              detectTapGestures(
                onDoubleTap = {
                  if (scale > 1.2f) {
                    scale = 1f
                    offset = Offset.Zero
                  } else {
                    scale = 2.8f
                    offset = clampOffset(offset, scale)
                  }
                }
              )
            }
            .pointerInput(containerSize) {
              detectTransformGestures { _, pan, zoom, _ ->
                val newScale = (scale * zoom).coerceIn(1f, 6f)
                val newOffset = clampOffset(offset + pan, newScale)
                scale = newScale
                offset = newOffset
              }
            },
          contentAlignment = Alignment.Center
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(2924f / 2069f)
              .graphicsLayer(
                scaleX = scale,
                scaleY = scale,
                translationX = offset.x,
                translationY = offset.y
              )
              .background(Color.White),
            contentAlignment = Alignment.Center
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_world_loadline_chart),
              contentDescription = tr("Bản đồ World Load Line phóng to", "Zoomable World Load Line Chart"),
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize()
            )
            if (pinnedLookup != null) {
              WorldLoadLinePinOverlay(
                lat = pinnedLookup.lat,
                lon = pinnedLookup.lon,
                pinColor = markColor,
                label = null
              )
            }
          }
        }
      }
    }
  }
}

private fun markAccentColor(mark: LoadLineMarkCode): Color {
  return when (mark) {
    LoadLineMarkCode.TF, LoadLineMarkCode.F -> ZoneFreshBg
    LoadLineMarkCode.T -> ZoneTropicalBg
    LoadLineMarkCode.S -> ZoneSummerBg
    LoadLineMarkCode.W -> ZoneWinterBg
    LoadLineMarkCode.WNA -> ZoneWnaBg
  }
}

private fun maxDaysForMonth(month: Int): Int {
  return when (month) {
    2 -> 29
    4, 6, 9, 11 -> 30
    else -> 31
  }
}

private fun monthShortName(month: Int, isVi: Boolean): String {
  return if (isVi) {
    "T$month"
  } else {
    when (month) {
      1 -> "Jan"
      2 -> "Feb"
      3 -> "Mar"
      4 -> "Apr"
      5 -> "May"
      6 -> "Jun"
      7 -> "Jul"
      8 -> "Aug"
      9 -> "Sep"
      10 -> "Oct"
      11 -> "Nov"
      12 -> "Dec"
      else -> "M$month"
    }
  }
}
