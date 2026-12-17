package com.example.ui.directory

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.domain.ImsbcCatalog
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr

enum class DirectoryModule(
  val gridTitleVi: String,
  val gridTitleEn: String,
  val barTitleVi: String,
  val barTitleEn: String,
  val icon: ImageVector,
  val testTag: String,
) {
  DRAFT_SURVEY(
    gridTitleVi = "Giám Định\nMớn Nước",
    gridTitleEn = "Draft\nSurvey",
    barTitleVi = "Giám Định Mớn Nước",
    barTitleEn = "Draft Survey",
    icon = Icons.Filled.Calculate,
    testTag = "dir_tile_draft_survey"
  ),
  BY_HOLD(
    gridTitleVi = "Maxloadable",
    gridTitleEn = "Maxloadable",
    barTitleVi = "Maxloadable",
    barTitleEn = "Maxloadable",
    icon = Icons.Filled.GridView,
    testTag = "dir_tile_by_hold"
  ),
  VESSEL_DATA(
    gridTitleVi = "Dữ Liệu\nTàu",
    gridTitleEn = "Vessel\nData",
    barTitleVi = "Dữ Liệu Tàu",
    barTitleEn = "Vessel Particulars",
    icon = Icons.Filled.DirectionsBoat,
    testTag = "dir_tile_vessel_data"
  ),
  DRAFT_CHANGE(
    gridTitleVi = "Change trim\ndue to Density",
    gridTitleEn = "Change trim\ndue to Density",
    barTitleVi = "Change trim due to Density",
    barTitleEn = "Change trim due to Density",
    icon = Icons.Filled.SwapHoriz,
    testTag = "dir_tile_draft_change"
  ),
  TRIM(
    gridTitleVi = "Trimming Cargo by\nLCF & Trimming table",
    gridTitleEn = "Trimming Cargo by\nLCF & Trimming table",
    barTitleVi = "Trimming Cargo by LCF & Trimming table",
    barTitleEn = "Trimming Cargo by LCF & Trimming table",
    icon = Icons.Filled.SwapVert,
    testTag = "dir_tile_trim"
  ),
  LOAD_LINE(
    gridTitleVi = "Loadline Zone",
    gridTitleEn = "Loadline Zone",
    barTitleVi = "Loadline Zone",
    barTitleEn = "Loadline Zone",
    icon = Icons.Filled.Public,
    testTag = "dir_tile_loadline"
  ),
  UNIT_CONVERTER(
    gridTitleVi = "Chuyển Đổi\nĐơn Vị",
    gridTitleEn = "Unit\nConverter",
    barTitleVi = "Chuyển Đổi Đơn Vị",
    barTitleEn = "Unit Converter",
    icon = Icons.Filled.Straighten,
    testTag = "dir_tile_unit_converter"
  ),
  CHECK_LIST_OTHER_DRAFT(
    gridTitleVi = "Check List &\nother draft",
    gridTitleEn = "Check List &\nother draft",
    barTitleVi = "Check List & other draft",
    barTitleEn = "Check List & other draft",
    icon = Icons.Filled.FactCheck,
    testTag = "dir_tile_check_list_other_draft"
  ),
  INTERPOLATION(
    gridTitleVi = "Nội suy",
    gridTitleEn = "Interpolation",
    barTitleVi = "Nội suy",
    barTitleEn = "Interpolation",
    icon = Icons.Filled.Timeline,
    testTag = "dir_tile_interpolation"
  ),
  IMSBC_CODE(
    gridTitleVi = "Tra cứu\nIMSBC Code",
    gridTitleEn = "IMSBC\nCode",
    barTitleVi = "Tra cứu hàng IMSBC",
    barTitleEn = "IMSBC Code Lookup",
    icon = Icons.Filled.MenuBook,
    testTag = "dir_tile_imsbc_code"
  ),
  DEW_POINT(
    gridTitleVi = "Dew Point &\nThông Gió",
    gridTitleEn = "Dew Point\n& Vent",
    barTitleVi = "Tính Dewpoint & Thông Gió",
    barTitleEn = "Dew Point & Ventilation",
    icon = Icons.Filled.Thermostat,
    testTag = "dir_tile_dew_point"
  ),
  AVERAGE_CALC(
    gridTitleVi = "Tính\nTrung Bình",
    gridTitleEn = "Average\nTable",
    barTitleVi = "Tính Trung Bình",
    barTitleEn = "Average Table",
    icon = Icons.Filled.TableChart,
    testTag = "dir_tile_average_calc"
  ),
  BUNKER_CALCULATE(
    gridTitleVi = "BUNKER\nCALCULATE",
    gridTitleEn = "BUNKER\nCALCULATE",
    barTitleVi = "BUNKER CALCULATE",
    barTitleEn = "BUNKER CALCULATE",
    icon = Icons.Filled.LocalGasStation,
    testTag = "dir_tile_bunker_calculate"
  ),
  AIR_DRAFT_CALCULATE(
    gridTitleVi = "Air Draft\ncalculate",
    gridTitleEn = "Air Draft\ncalculate",
    barTitleVi = "Air Draft calculate",
    barTitleEn = "Air Draft calculate",
    icon = Icons.Filled.ArrowUpward,
    testTag = "dir_tile_air_draft_calculate"
  );

  companion object {
    fun resolveOrder(savedNames: List<String>): List<DirectoryModule> {
      val byName = entries.associateBy { it.name }
      val ordered = LinkedHashSet<DirectoryModule>(entries.size)
      savedNames.forEach { name ->
        byName[name]?.let { ordered.add(it) }
      }
      entries.forEach { ordered.add(it) }
      return ordered.toList()
    }

    fun moveItem(list: List<DirectoryModule>, fromIndex: Int, toIndex: Int): List<DirectoryModule> {
      if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return list
      val mutable = list.toMutableList()
      val item = mutable.removeAt(fromIndex)
      mutable.add(toIndex, item)
      return mutable
    }
  }
}

@Composable
fun DirectoryHomeScreen(
  vesselCount: Int,
  surveyCount: Int,
  maxLoadCount: Int,
  trimmingCount: Int,
  averageCount: Int = 0,
  bunkerCount: Int = 0,
  airDraftCount: Int = 0,
  orderedModules: List<DirectoryModule> = DirectoryModule.entries,
  language: AppLanguage,
  themeMode: AppThemeMode,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectThemeMode: (AppThemeMode) -> Unit,
  onOpenDrawer: () -> Unit,
  onSelectModule: (DirectoryModule) -> Unit,
  onUpdateModuleOrder: (List<DirectoryModule>) -> Unit = {},
  onResetModuleOrder: () -> Unit = {},
  onQuickStartSurvey: () -> Unit,
  onShowMessage: (String) -> Unit = {},
  licenseBadgeLabel: String = "",
  onOpenLicenseInfo: (() -> Unit)? = null,
  onOpenAdminConsole: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  var showLangMenu by remember { mutableStateOf(false) }
  var showThemeMenu by remember { mutableStateOf(false) }
  var isEditingOrder by remember { mutableStateOf(false) }
  var selectedForMove by remember { mutableStateOf<DirectoryModule?>(null) }

  BackHandler(enabled = isEditingOrder) {
    isEditingOrder = false
    selectedForMove = null
  }

  val bgBrush = Brush.verticalGradient(
    colors = listOf(
      MaterialTheme.colorScheme.background,
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
      MaterialTheme.colorScheme.background
    )
  )

  fun moveSelectedBy(delta: Int) {
    val picked = selectedForMove ?: return
    val fromIdx = orderedModules.indexOf(picked)
    if (fromIdx < 0) return
    val toIdx = (fromIdx + delta).coerceIn(0, orderedModules.lastIndex)
    if (toIdx != fromIdx) {
      onUpdateModuleOrder(DirectoryModule.moveItem(orderedModules, fromIdx, toIdx))
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(bgBrush),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 560.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // 1. Top Navigation Row: Drawer + Edit Order + Language + Theme
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = onOpenDrawer,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("directory_drawer_button")
          ) {
            Icon(
              imageVector = Icons.Filled.Menu,
              contentDescription = tr("Mở menu thư mục", "Open directory menu"),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp)
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (onOpenAdminConsole != null) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
              ) {
                TextButton(
                  onClick = onOpenAdminConsole,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("directory_admin_key_btn"),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = tr("Quản lý Key Admin", "Admin Key Console"),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "Admin Key",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                  )
                }
              }
            }

            // Edit Menu Order Toggle Button
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (isEditingOrder) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
              }
            ) {
              TextButton(
                onClick = {
                  isEditingOrder = !isEditingOrder
                  if (!isEditingOrder) {
                    selectedForMove = null
                  } else if (selectedForMove == null) {
                    selectedForMove = orderedModules.firstOrNull()
                  }
                },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("directory_edit_order_btn"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Icon(
                  imageVector = if (isEditingOrder) Icons.Filled.Check else Icons.Filled.Edit,
                  contentDescription = tr("Tùy chỉnh vị trí menu", "Customize menu order"),
                  modifier = Modifier.size(16.dp),
                  tint = if (isEditingOrder) {
                    MaterialTheme.colorScheme.onPrimary
                  } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  }
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = if (isEditingOrder) tr("Xong", "Done") else tr("Sắp xếp", "Edit"),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (isEditingOrder) {
                    MaterialTheme.colorScheme.onPrimary
                  } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  }
                )
              }
            }

            Box {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
              ) {
                TextButton(
                  onClick = { showLangMenu = true },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("directory_language_button"),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = tr("Chọn ngôn ngữ", "Select language"),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = language.shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                  )
                }
              }
              DropdownMenu(
                expanded = showLangMenu,
                onDismissRequest = { showLangMenu = false }
              ) {
                DropdownMenuItem(
                  text = { Text("Tiếng Việt (VI)") },
                  trailingIcon = { if (language == AppLanguage.VIETNAMESE) Icon(Icons.Filled.Check, null) },
                  onClick = {
                    onSelectLanguage(AppLanguage.VIETNAMESE)
                    showLangMenu = false
                  }
                )
                DropdownMenuItem(
                  text = { Text("English (EN)") },
                  trailingIcon = { if (language == AppLanguage.ENGLISH) Icon(Icons.Filled.Check, null) },
                  onClick = {
                    onSelectLanguage(AppLanguage.ENGLISH)
                    showLangMenu = false
                  }
                )
              }
            }

            Box {
              IconButton(
                onClick = { showThemeMenu = true },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("directory_theme_button")
              ) {
                Icon(
                  imageVector = when (themeMode) {
                    AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                    AppThemeMode.LIGHT -> Icons.Filled.LightMode
                    AppThemeMode.DARK -> Icons.Filled.DarkMode
                  },
                  contentDescription = tr("Chế độ sáng / tối", "Theme mode"),
                  tint = MaterialTheme.colorScheme.primary
                )
              }
              DropdownMenu(
                expanded = showThemeMenu,
                onDismissRequest = { showThemeMenu = false }
              ) {
                DropdownMenuItem(
                  text = { Text(tr("Giao diện Sáng", "Light Theme")) },
                  leadingIcon = { Icon(Icons.Filled.LightMode, null) },
                  trailingIcon = { if (themeMode == AppThemeMode.LIGHT) Icon(Icons.Filled.Check, null) },
                  onClick = { onSelectThemeMode(AppThemeMode.LIGHT); showThemeMenu = false }
                )
                DropdownMenuItem(
                  text = { Text(tr("Giao diện Tối", "Dark Theme")) },
                  leadingIcon = { Icon(Icons.Filled.DarkMode, null) },
                  trailingIcon = { if (themeMode == AppThemeMode.DARK) Icon(Icons.Filled.Check, null) },
                  onClick = { onSelectThemeMode(AppThemeMode.DARK); showThemeMenu = false }
                )
                DropdownMenuItem(
                  text = { Text(tr("Theo hệ thống", "System Default")) },
                  leadingIcon = { Icon(Icons.Filled.BrightnessAuto, null) },
                  trailingIcon = { if (themeMode == AppThemeMode.SYSTEM) Icon(Icons.Filled.Check, null) },
                  onClick = { onSelectThemeMode(AppThemeMode.SYSTEM); showThemeMenu = false }
                )
              }
            }
          }
        }
      }

      // 2. Admiralty Maritime Command Hero Banner
      item {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = Color.Transparent,
          shadowElevation = 6.dp,
          border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors = listOf(
                    Color(0xFF071A33),
                    Color(0xFF0E3460),
                    Color(0xFF134E6F)
                  )
                )
              )
          ) {
            // Subtle nautical compass arcs & grid depth
            Canvas(modifier = Modifier.matchParentSize()) {
              val ringCenter = Offset(size.width * 0.88f, size.height * 0.18f)
              drawCircle(
                color = Color(0xFF7DD3FC).copy(alpha = 0.08f),
                radius = size.height * 0.68f,
                center = ringCenter,
                style = Stroke(width = 1.5.dp.toPx())
              )
              drawCircle(
                color = Color(0xFF7DD3FC).copy(alpha = 0.05f),
                radius = size.height * 0.98f,
                center = ringCenter,
                style = Stroke(width = 1.dp.toPx())
              )
              drawCircle(
                color = Color(0xFFFBBF24).copy(alpha = 0.08f),
                radius = size.height * 0.36f,
                center = Offset(size.width * 0.08f, size.height * 0.88f),
                style = Stroke(width = 1.5.dp.toPx())
              )
            }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0B2545),
                shadowElevation = 8.dp,
                border = BorderStroke(1.5.dp, Color(0xFF7DD3FC).copy(alpha = 0.45f)),
                modifier = Modifier.size(84.dp)
              ) {
                Image(
                  painter = painterResource(id = R.drawable.img_launcher_emblem),
                  contentDescription = stringResource(R.string.app_name),
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                )
              }

              Spacer(Modifier.height(2.dp))

              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
              )

              Text(
                text = "MARINE DRAFT SURVEY",
                style = MaterialTheme.typography.labelMedium.copy(
                  letterSpacing = 2.2.sp,
                  fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFFBBF24),
                textAlign = TextAlign.Center
              )

              Text(
                text = tr(
                  "Giám định mớn nước • Thủy tĩnh • Cân bằng tàu",
                  "Draft Survey • Hydrostatics • Vessel Trim & Stability"
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFFCBD5E1),
                textAlign = TextAlign.Center
              )

              Spacer(Modifier.height(2.dp))

              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                HeroStatChip(
                  label = tr("$vesselCount Tàu", "$vesselCount Vessels"),
                  accent = Color(0xFF38BDF8)
                )
                HeroStatChip(
                  label = tr("$surveyCount Hồ sơ", "$surveyCount Surveys"),
                  accent = Color(0xFF34D399)
                )
                HeroStatChip(
                  label = tr("${orderedModules.size} Công cụ", "${orderedModules.size} Tools"),
                  accent = Color(0xFFFBBF24)
                )
              }

              if (licenseBadgeLabel.isNotBlank() && onOpenLicenseInfo != null) {
                Spacer(Modifier.height(2.dp))
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = Color.White.copy(alpha = 0.14f),
                  border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.55f)),
                  modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenLicenseInfo)
                    .minimumInteractiveComponentSize()
                    .testTag("directory_license_info_chip")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Icon(
                      imageVector = if (onOpenAdminConsole != null) Icons.Filled.AdminPanelSettings else Icons.Filled.Key,
                      contentDescription = null,
                      tint = Color(0xFFFBBF24),
                      modifier = Modifier.size(15.dp)
                    )
                    Text(
                      text = licenseBadgeLabel,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = Color.White
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 2b. Edit Mode Control Panel (visible when editing order)
      item {
        AnimatedVisibility(
          visible = isEditingOrder,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut()
        ) {
          EditOrderControlCard(
            selectedModule = selectedForMove,
            selectedIndex = selectedForMove?.let { orderedModules.indexOf(it) } ?: -1,
            totalCount = orderedModules.size,
            onMoveLeft = { moveSelectedBy(-1) },
            onMoveRight = { moveSelectedBy(1) },
            onMoveUpRow = { moveSelectedBy(-3) },
            onMoveDownRow = { moveSelectedBy(3) },
            onResetDefault = {
              onResetModuleOrder()
              selectedForMove = DirectoryModule.entries.firstOrNull()
              onShowMessage(str(lang, "Đã khôi phục thứ tự thư mục mặc định", "Restored default menu order"))
            },
            onDone = {
              isEditingOrder = false
              selectedForMove = null
              onShowMessage(str(lang, "Đã lưu vị trí thư mục mới", "Saved custom menu order"))
            }
          )
        }
      }

      // 3. 3-Column Module Directory Grid (customizable order)
      item {
        val rows = remember(orderedModules) { orderedModules.chunked(3) }
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          rows.forEachIndexed { rowIdx, rowModules ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              rowModules.forEachIndexed { colIdx, module ->
                val flatIndex = rowIdx * 3 + colIdx
                val badgeCount = when (module) {
                  DirectoryModule.DRAFT_SURVEY -> surveyCount
                  DirectoryModule.VESSEL_DATA -> vesselCount
                  DirectoryModule.TRIM -> trimmingCount
                  DirectoryModule.BY_HOLD -> maxLoadCount
                  DirectoryModule.IMSBC_CODE -> ImsbcCatalog.allCargoes.size
                  DirectoryModule.AVERAGE_CALC -> averageCount
                  DirectoryModule.BUNKER_CALCULATE -> bunkerCount
                  DirectoryModule.AIR_DRAFT_CALCULATE -> airDraftCount
                  else -> 0
                }
                val isSelected = isEditingOrder && selectedForMove == module
                DirectoryTileCard(
                  module = module,
                  positionNumber = flatIndex + 1,
                  badgeCount = badgeCount,
                  isEditing = isEditingOrder,
                  isSelectedForMove = isSelected,
                  onClick = {
                    if (!isEditingOrder) {
                      onSelectModule(module)
                    } else {
                      val currentPicked = selectedForMove
                      if (currentPicked == null) {
                        selectedForMove = module
                      } else if (currentPicked == module) {
                        selectedForMove = null
                      } else {
                        val fromIdx = orderedModules.indexOf(currentPicked)
                        val toIdx = orderedModules.indexOf(module)
                        if (fromIdx >= 0 && toIdx >= 0) {
                          onUpdateModuleOrder(DirectoryModule.moveItem(orderedModules, fromIdx, toIdx))
                        }
                      }
                    }
                  },
                  onLongClick = {
                    if (!isEditingOrder) {
                      isEditingOrder = true
                      selectedForMove = module
                    } else {
                      selectedForMove = module
                    }
                  },
                  modifier = Modifier.weight(1f)
                )
              }
              repeat(3 - rowModules.size) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      // 4. Outlined Local Status Summary Pill
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
          border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = if (isEditingOrder) {
              tr(
                "Mẹo: Chạm 1 ô rồi chạm ô đích để chuyển vị trí, hoặc dùng 4 nút mũi tên. Nhấn Xong để hoàn tất.",
                "Tip: Tap a folder then tap destination to move it, or use the arrow buttons. Tap Done when finished."
              )
            } else {
              tr(
                "Dữ liệu offline sẵn sàng: $vesselCount tàu • $surveyCount hồ sơ giám định • Nhấn giữ ô để sắp xếp",
                "Offline database ready: $vesselCount vessels • $surveyCount surveys • Long-press tile to reorder"
              )
            },
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
          )
        }
      }

      // 5. Golden Quick Action Pill Button
      item {
        Surface(
          shape = RoundedCornerShape(28.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shadowElevation = 4.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
          modifier = Modifier
            .fillMaxWidth(0.92f)
            .height(54.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = !isEditingOrder, onClick = onQuickStartSurvey)
            .testTag("directory_quick_start_survey_btn")
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Star,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = tr("Tạo Giám Định Mớn Nước Mới", "Start New Draft Survey"),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      // 6. Clean Footer Caption
      item {
        Text(
          text = tr(
            "v1.0 • Máy tính giám định mớn nước chuyên nghiệp",
            "v1.0 • Professional Marine Draft Survey Calculator"
          ),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
        )
      }
    }
  }
}

@Composable
private fun EditOrderControlCard(
  selectedModule: DirectoryModule?,
  selectedIndex: Int,
  totalCount: Int,
  onMoveLeft: () -> Unit,
  onMoveRight: () -> Unit,
  onMoveUpRow: () -> Unit,
  onMoveDownRow: () -> Unit,
  onResetDefault: () -> Unit,
  onDone: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("directory_edit_control_card")
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Filled.OpenWith,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = if (selectedModule != null && selectedIndex >= 0) {
              "#${selectedIndex + 1}: ${tr(selectedModule.barTitleVi, selectedModule.barTitleEn)}"
            } else {
              tr("Chạm 1 ô để chọn di chuyển", "Tap a folder to move")
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        OutlinedButton(
          onClick = onResetDefault,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("directory_reset_order_btn")
        ) {
          Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(tr("Mặc định", "Reset"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          val canBack = selectedModule != null && selectedIndex > 0
          val canFwd = selectedModule != null && selectedIndex in 0 until (totalCount - 1)
          val canUp = selectedModule != null && selectedIndex >= 3
          val canDown = selectedModule != null && selectedIndex in 0..(totalCount - 4)

          FilledTonalIconButton(
            onClick = onMoveLeft,
            enabled = canBack,
            modifier = Modifier
              .size(48.dp)
              .testTag("directory_move_left_btn")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Sang trái", "Move left"))
          }
          FilledTonalIconButton(
            onClick = onMoveRight,
            enabled = canFwd,
            modifier = Modifier
              .size(48.dp)
              .testTag("directory_move_right_btn")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = tr("Sang phải", "Move right"))
          }
          FilledTonalIconButton(
            onClick = onMoveUpRow,
            enabled = canUp,
            modifier = Modifier
              .size(48.dp)
              .testTag("directory_move_up_btn")
          ) {
            Icon(Icons.Filled.ArrowUpward, contentDescription = tr("Lên hàng trên", "Move up row"))
          }
          FilledTonalIconButton(
            onClick = onMoveDownRow,
            enabled = canDown,
            modifier = Modifier
              .size(48.dp)
              .testTag("directory_move_down_btn")
          ) {
            Icon(Icons.Filled.ArrowDownward, contentDescription = tr("Xuống hàng dưới", "Move down row"))
          }
        }

        Button(
          onClick = onDone,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .height(48.dp)
            .testTag("directory_edit_done_btn")
        ) {
          Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(tr("Xong", "Done"), fontWeight = FontWeight.ExtraBold)
        }
      }
    }
  }
}

@Composable
private fun HeroStatChip(
  label: String,
  accent: Color,
) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = Color.White.copy(alpha = 0.10f),
    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f))
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(accent)
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = Color.White
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DirectoryTileCard(
  module: DirectoryModule,
  positionNumber: Int,
  badgeCount: Int,
  isEditing: Boolean,
  isSelectedForMove: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val style = directoryModuleVisualStyle(module)
  val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

  val borderColor by animateColorAsState(
    targetValue = when {
      isSelectedForMove -> MaterialTheme.colorScheme.primary
      isEditing -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
      else -> style.accentTint.copy(alpha = if (isDark) 0.34f else 0.22f)
    },
    label = "tileBorderColor"
  )
  val borderWidth by animateDpAsState(
    targetValue = if (isSelectedForMove) 2.5.dp else if (isEditing) 1.5.dp else 1.dp,
    label = "tileBorderWidth"
  )
  val containerColor by animateColorAsState(
    targetValue = when {
      isSelectedForMove -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
      else -> MaterialTheme.colorScheme.surface
    },
    label = "tileBgColor"
  )

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = containerColor,
    tonalElevation = if (isSelectedForMove) 6.dp else 2.dp,
    shadowElevation = if (isSelectedForMove) 6.dp else 2.dp,
    border = BorderStroke(borderWidth, borderColor),
    modifier = modifier
      .height(132.dp)
      .clip(RoundedCornerShape(18.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick
      )
      .minimumInteractiveComponentSize()
      .testTag(module.testTag)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              style.accentTint.copy(alpha = if (isDark) 0.14f else 0.06f),
              Color.Transparent
            )
          )
        )
        .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
      if (isEditing) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (isSelectedForMove) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.secondaryContainer
          },
          modifier = Modifier.align(Alignment.TopStart)
        ) {
          Text(
            text = "#$positionNumber",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (isSelectedForMove) {
              MaterialTheme.colorScheme.onPrimary
            } else {
              MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
          )
        }
        Icon(
          imageVector = Icons.Filled.OpenWith,
          contentDescription = null,
          tint = if (isSelectedForMove) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .size(16.dp)
        )
      } else if (badgeCount > 0) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = style.accentTint.copy(alpha = if (isDark) 0.28f else 0.13f),
          border = BorderStroke(0.6.dp, style.accentTint.copy(alpha = 0.35f)),
          modifier = Modifier.align(Alignment.TopEnd)
        ) {
          Text(
            text = badgeCount.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (isDark) Color.White else style.gradientStart,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        DirectoryModuleBadgeIcon(
          module = module,
          badgeSize = 52.dp,
          cornerRadius = 15.dp
        )

        Spacer(Modifier.height(8.dp))

        Text(
          text = tr(module.gridTitleVi, module.gridTitleEn),
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 14.sp
          ),
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
fun DirectoryDrawerSheetContent(
  activeModule: DirectoryModule?,
  orderedModules: List<DirectoryModule> = DirectoryModule.entries,
  onNavigateHome: () -> Unit,
  onSelectModule: (DirectoryModule) -> Unit,
  onCreateSampleVessel: () -> Unit,
  licenseBadgeLabel: String = "",
  onOpenAdminConsole: (() -> Unit)? = null,
  onOpenLicenseInfo: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  ModalDrawerSheet(modifier = modifier.widthIn(max = 310.dp)) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .padding(vertical = 12.dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_launcher_emblem),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(12.dp))
        )
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = tr("Thư mục tính năng", "Feature Directory"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

      NavigationDrawerItem(
        label = { Text(tr("Thư mục chính", "Directory Home"), fontWeight = FontWeight.SemiBold) },
        selected = activeModule == null,
        onClick = onNavigateHome,
        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
        modifier = Modifier.padding(horizontal = 12.dp)
      )

      if (onOpenAdminConsole != null) {
        NavigationDrawerItem(
          label = { Text(tr("Quản lý Key (Admin)", "Admin Key Console"), fontWeight = FontWeight.Bold) },
          selected = false,
          onClick = onOpenAdminConsole,
          icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
          modifier = Modifier
            .padding(horizontal = 12.dp)
            .testTag("drawer_admin_console_item")
        )
      }

      if (onOpenLicenseInfo != null) {
        NavigationDrawerItem(
          label = {
            Text(
              text = licenseBadgeLabel.ifBlank { tr("Bản quyền & ID Máy", "License & Device ID") },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          },
          selected = false,
          onClick = onOpenLicenseInfo,
          icon = { Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
          modifier = Modifier
            .padding(horizontal = 12.dp)
            .testTag("drawer_license_info_item")
        )
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp, horizontal = 16.dp))

      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
      ) {
        items(orderedModules.size, key = { orderedModules[it].name }) { index ->
          val module = orderedModules[index]
          NavigationDrawerItem(
            label = {
              Text(
                text = tr(module.barTitleVi, module.barTitleEn),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (activeModule == module) FontWeight.Bold else FontWeight.Medium
              )
            },
            selected = activeModule == module,
            onClick = { onSelectModule(module) },
            icon = {
              DirectoryModuleBadgeIcon(
                module = module,
                badgeSize = 30.dp,
                cornerRadius = 8.dp
              )
            }
          )
        }
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

      TextButton(
        onClick = onCreateSampleVessel,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp)
      ) {
        Icon(Icons.Filled.DirectionsBoat, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(tr("Nạp nhanh tàu mẫu Supramax", "Load Sample Supramax Vessel"))
      }
    }
  }
}
