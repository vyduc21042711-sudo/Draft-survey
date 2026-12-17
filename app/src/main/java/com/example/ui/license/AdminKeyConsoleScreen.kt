package com.example.ui.license

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.LicenseEngine
import com.example.model.FirestoreLicenseKey
import com.example.model.FirestoreLicenseRequest
import com.example.model.LicensePlanType
import com.example.model.LicenseRequestStatus
import com.example.model.LicenseStatus
import com.example.ui.UiState
import com.example.ui.i18n.tr
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private enum class AdminConsoleTab(val labelVi: String, val labelEn: String) {
  ISSUE("Tạo Key", "Issue Key"),
  REQUESTS("Yêu Cầu", "Requests"),
  KEYS("Danh Sách Key", "All Keys")
}

private enum class KeyFilterMode(val labelVi: String, val labelEn: String) {
  ALL("Tất cả", "All"),
  ACTIVE("Đang dùng", "Active"),
  TRIAL("Dùng thử 15d", "15d Trial"),
  ISSUED("Chờ kích hoạt", "Issued"),
  ONE_YEAR("1 Năm", "1 Year"),
  LIFETIME("Vĩnh viễn", "Lifetime"),
  REVOKED("Thu hồi", "Revoked")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminKeyConsoleScreen(
  adminEmail: String,
  licensesState: UiState<List<FirestoreLicenseKey>>,
  requestsState: UiState<List<FirestoreLicenseRequest>>,
  lastIssuedKey: FirestoreLicenseKey?,
  isBusy: Boolean,
  feedbackMessage: String?,
  onIssueKey: (deviceId: String, targetEmail: String, planType: LicensePlanType, note: String, fulfillRequestId: String?) -> Unit,
  onToggleRevoke: (FirestoreLicenseKey) -> Unit,
  onExtendOneYear: (FirestoreLicenseKey) -> Unit,
  onUpgradeLifetime: (FirestoreLicenseKey) -> Unit,
  onDeleteKey: (FirestoreLicenseKey) -> Unit,
  onRejectRequest: (FirestoreLicenseRequest) -> Unit,
  onClearFeedback: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var selectedTab by remember { mutableIntStateOf(0) }
  var deviceIdInput by remember { mutableStateOf("") }
  var targetEmailInput by remember { mutableStateOf("") }
  var selectedPlan by remember { mutableStateOf(LicensePlanType.ONE_YEAR) }
  var noteInput by remember { mutableStateOf("") }
  var linkedRequestId by remember { mutableStateOf<String?>(null) }

  var searchQuery by remember { mutableStateOf("") }
  var keyFilter by remember { mutableStateOf(KeyFilterMode.ALL) }
  var confirmDeleteTarget by remember { mutableStateOf<FirestoreLicenseKey?>(null) }

  LaunchedEffect(feedbackMessage) {
    if (!feedbackMessage.isNullOrBlank()) {
      snackbarHostState.showSnackbar(feedbackMessage)
      onClearFeedback()
    }
  }

  val licenses = (licensesState as? UiState.Success)?.data ?: emptyList()
  val requests = (requestsState as? UiState.Success)?.data ?: emptyList()
  val pendingRequestsCount = requests.count { it.statusEnum == LicenseRequestStatus.PENDING }

  val copyText: (String, String) -> Unit = { label, value ->
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, value))
    scope.launch {
      snackbarHostState.showSnackbar("Đã sao chép $label: $value")
    }
  }

  val shareKey: (FirestoreLicenseKey) -> Unit = { key ->
    val planText = when (key.planEnum) {
      LicensePlanType.LIFETIME -> "Vĩnh viễn"
      LicensePlanType.TRIAL_15D -> "Dùng thử 15 ngày"
      LicensePlanType.ONE_YEAR -> "1 Năm (365 ngày)"
    }
    val text = buildString {
      appendLine("Draft Survey - Mã Kích Hoạt Bản Quyền")
      appendLine("Mã Key: ${key.resolvedKeyCode}")
      appendLine("ID Máy: ${key.boundDeviceId}")
      appendLine("Gói: $planText")
      if (key.targetEmail.isNotBlank()) appendLine("Tài khoản Google: ${key.targetEmail}")
      if (key.note.isNotBlank()) appendLine("Ghi chú: ${key.note}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Chia sẻ mã Key"))
  }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.statusBars),
    contentWindowInsets = WindowInsets.navigationBars,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("admin_back_btn")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = tr("Quay lại", "Back")
            )
          }
        },
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.AdminPanelSettings,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Column {
              Text(
                text = tr("Admin Quản Lý License Key", "Admin Key Console"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
              )
              Text(
                text = adminEmail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxSize()
      ) {
        // KPI Summary Strip
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          AdminStatCard(
            label = tr("Tổng Key", "Total"),
            value = licenses.size.toString(),
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
          )
          AdminStatCard(
            label = tr("Đang dùng", "Active"),
            value = licenses.count { it.statusEnum == LicenseStatus.ACTIVE }.toString(),
            accent = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f)
          )
          AdminStatCard(
            label = tr("Chờ duyệt", "Pending"),
            value = pendingRequestsCount.toString(),
            accent = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f)
          )
        }

        val tabs = AdminConsoleTab.entries
        PrimaryTabRow(selectedTabIndex = selectedTab) {
          tabs.forEachIndexed { idx, tab ->
            val label = if (tab == AdminConsoleTab.REQUESTS && pendingRequestsCount > 0) {
              "${tr(tab.labelVi, tab.labelEn)} ($pendingRequestsCount)"
            } else {
              tr(tab.labelVi, tab.labelEn)
            }
            Tab(
              selected = selectedTab == idx,
              onClick = { selectedTab = idx },
              text = {
                Text(
                  text = label,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  fontWeight = FontWeight.Bold
                )
              },
              modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
            )
          }
        }

        when (tabs[selectedTab]) {
          AdminConsoleTab.ISSUE -> {
            LazyColumn(
              modifier = Modifier
                .fillMaxSize()
                .imePadding(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              if (lastIssuedKey != null) {
                item {
                  Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Column(
                      modifier = Modifier.padding(16.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        Icon(
                          imageVector = Icons.Filled.CheckCircle,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                          text = tr("Mã Key Vừa Tạo", "Newly Generated License Key"),
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.ExtraBold,
                          color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                      }
                      Text(
                        text = lastIssuedKey.resolvedKeyCode,
                        style = MaterialTheme.typography.headlineSmall.copy(
                          fontFamily = FontFamily.Monospace,
                          fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                      )
                      Text(
                        text = "ID Máy: ${lastIssuedKey.boundDeviceId} • ${tr(lastIssuedKey.planEnum.labelVi, lastIssuedKey.planEnum.labelEn)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                      )
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                          onClick = { copyText("Mã Key", lastIssuedKey.resolvedKeyCode) },
                          modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                          Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(Modifier.width(6.dp))
                          Text(tr("Sao chép Key", "Copy Key"), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                          onClick = { shareKey(lastIssuedKey) },
                          modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(Modifier.width(6.dp))
                          Text(tr("Chia sẻ", "Share"), fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }
                }
              }

              item {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = MaterialTheme.colorScheme.surface,
                  tonalElevation = 2.dp,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    Text(
                      text = tr("Cấp Mã Khóa Cho ID Máy", "Issue Key Bound to Device ID"),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.ExtraBold
                    )

                    OutlinedTextField(
                      value = deviceIdInput,
                      onValueChange = { deviceIdInput = it.uppercase() },
                      label = { Text(tr("ID Máy (VD: DSID-XXXX-XXXX-XXXX-XXXX) *", "Device ID *")) },
                      singleLine = true,
                      keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_device_id_input")
                    )

                    OutlinedTextField(
                      value = targetEmailInput,
                      onValueChange = { targetEmailInput = it },
                      label = {
                        Text(
                          tr(
                            "Email Google cố định (để trống nếu dùng cho mọi TK trên máy đó)",
                            "Optional Google Email lock (blank = any account on device)"
                          )
                        )
                      },
                      singleLine = true,
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_target_email_input")
                    )

                    Text(
                      text = tr("Thời hạn mã khóa", "License Plan Duration"),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold
                    )

                    LazyRow(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      items(LicensePlanType.entries, key = { it.name }) { plan ->
                        FilterChip(
                          selected = selectedPlan == plan,
                          onClick = { selectedPlan = plan },
                          label = {
                            Text(
                              text = tr(plan.labelVi, plan.labelEn),
                              fontWeight = FontWeight.Bold
                            )
                          },
                          modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_plan_${plan.name.lowercase()}")
                        )
                      }
                    }

                    OutlinedTextField(
                      value = noteInput,
                      onValueChange = { noteInput = it.take(200) },
                      label = { Text(tr("Ghi chú (tên người dùng / tên tàu)", "Note (user / vessel name)")) },
                      singleLine = true,
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_note_input")
                    )

                    if (!linkedRequestId.isNullOrBlank()) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Text(
                          text = tr("Đang cấp cho yêu cầu đã chọn", "Linked to pending request"),
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = { linkedRequestId = null }) {
                          Text(tr("Bỏ liên kết", "Unlink"))
                        }
                      }
                    }

                    Button(
                      onClick = {
                        onIssueKey(
                          deviceIdInput,
                          targetEmailInput,
                          selectedPlan,
                          noteInput,
                          linkedRequestId
                        )
                        linkedRequestId = null
                      },
                      enabled = !isBusy && LicenseEngine.isValidDeviceId(LicenseEngine.normalizeDeviceIdInput(deviceIdInput)),
                      shape = RoundedCornerShape(14.dp),
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_issue_key_btn")
                    ) {
                      if (isBusy) {
                        CircularProgressIndicator(
                          modifier = Modifier.size(20.dp),
                          color = MaterialTheme.colorScheme.onPrimary,
                          strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Đang tạo key...", "Issuing key..."))
                      } else {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                          text = tr(
                            "Tạo Key ${selectedPlan.labelVi}",
                            "Generate ${selectedPlan.labelEn} Key"
                          ),
                          fontWeight = FontWeight.ExtraBold
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          AdminConsoleTab.REQUESTS -> {
            when (requestsState) {
              is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator()
                }
              }
              is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                  Text(requestsState.message, color = MaterialTheme.colorScheme.error)
                }
              }
              is UiState.Success -> {
                if (requests.isEmpty()) {
                  Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                      text = tr("Chưa có yêu cầu cấp key nào từ người dùng.", "No license requests yet."),
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                } else {
                  LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    items(requests, key = { it.id }) { req ->
                      AdminRequestCard(
                        request = req,
                        isBusy = isBusy,
                        onIssueOneYear = {
                          onIssueKey(
                            req.deviceId,
                            req.userEmail,
                            LicensePlanType.ONE_YEAR,
                            req.note.ifBlank { req.displayName },
                            req.id
                          )
                        },
                        onIssueLifetime = {
                          onIssueKey(
                            req.deviceId,
                            req.userEmail,
                            LicensePlanType.LIFETIME,
                            req.note.ifBlank { req.displayName },
                            req.id
                          )
                        },
                        onPrefillIssueForm = {
                          deviceIdInput = req.deviceId
                          targetEmailInput = req.userEmail
                          selectedPlan = req.planEnum
                          noteInput = req.note.ifBlank { req.displayName }
                          linkedRequestId = req.id
                          selectedTab = 0
                        },
                        onCopyKey = { keyCode -> copyText("Mã Key", keyCode) },
                        onReject = { onRejectRequest(req) }
                      )
                    }
                  }
                }
              }
            }
          }

          AdminConsoleTab.KEYS -> {
            Column(modifier = Modifier.fillMaxSize()) {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(tr("Tìm theo mã key, ID máy, email...", "Search key, Device ID, email...")) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 8.dp)
              )

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                val quickFilters = listOf(
                  KeyFilterMode.ALL,
                  KeyFilterMode.ACTIVE,
                  KeyFilterMode.TRIAL,
                  KeyFilterMode.ISSUED,
                  KeyFilterMode.ONE_YEAR,
                  KeyFilterMode.LIFETIME,
                  KeyFilterMode.REVOKED
                )
                LazyColumnFilterRow(
                  filters = quickFilters,
                  selected = keyFilter,
                  onSelect = { keyFilter = it }
                )
              }

              when (licensesState) {
                is UiState.Loading -> {
                  Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                  }
                }
                is UiState.Error -> {
                  Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(licensesState.message, color = MaterialTheme.colorScheme.error)
                  }
                }
                is UiState.Success -> {
                  val filtered = remember(licenses, searchQuery, keyFilter) {
                    val q = searchQuery.trim().lowercase(Locale.US)
                    licenses.filter { key ->
                      val matchesFilter = when (keyFilter) {
                        KeyFilterMode.ALL -> true
                        KeyFilterMode.ACTIVE -> key.statusEnum == LicenseStatus.ACTIVE
                        KeyFilterMode.TRIAL -> key.planEnum == LicensePlanType.TRIAL_15D
                        KeyFilterMode.ISSUED -> key.statusEnum == LicenseStatus.ISSUED
                        KeyFilterMode.REVOKED -> key.statusEnum == LicenseStatus.REVOKED
                        KeyFilterMode.ONE_YEAR -> key.planEnum == LicensePlanType.ONE_YEAR
                        KeyFilterMode.LIFETIME -> key.planEnum == LicensePlanType.LIFETIME
                      }
                      val matchesSearch = q.isEmpty() ||
                        key.resolvedKeyCode.lowercase(Locale.US).contains(q) ||
                        key.boundDeviceId.lowercase(Locale.US).contains(q) ||
                        key.targetEmail.lowercase(Locale.US).contains(q) ||
                        key.claimedByEmail.lowercase(Locale.US).contains(q) ||
                        key.note.lowercase(Locale.US).contains(q)
                      matchesFilter && matchesSearch
                    }
                  }

                  if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                      Text(
                        text = tr("Không có mã key nào phù hợp.", "No matching license keys."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  } else {
                    LazyColumn(
                      modifier = Modifier.fillMaxSize(),
                      contentPadding = PaddingValues(16.dp),
                      verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                      items(filtered, key = { it.resolvedKeyCode }) { license ->
                        AdminLicenseItemCard(
                          license = license,
                          isBusy = isBusy,
                          onCopyKey = { copyText("Mã Key", license.resolvedKeyCode) },
                          onShareKey = { shareKey(license) },
                          onExtendOneYear = { onExtendOneYear(license) },
                          onUpgradeLifetime = { onUpgradeLifetime(license) },
                          onToggleRevoke = { onToggleRevoke(license) },
                          onRequestDelete = { confirmDeleteTarget = license }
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
  }

  val targetToDelete = confirmDeleteTarget
  if (targetToDelete != null) {
    AlertDialog(
      onDismissRequest = { confirmDeleteTarget = null },
      title = { Text(tr("Xóa vĩnh viễn mã Key?", "Delete License Key?")) },
      text = {
        Text(
          tr(
            "Bạn có chắc muốn xóa mã ${targetToDelete.resolvedKeyCode} (ID máy: ${targetToDelete.boundDeviceId})? Thiết bị đang dùng key này sẽ bị khóa ngay.",
            "Are you sure you want to delete ${targetToDelete.resolvedKeyCode}?"
          )
        )
      },
      confirmButton = {
        Button(
          onClick = {
            confirmDeleteTarget = null
            onDeleteKey(targetToDelete)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
          Text(tr("Xóa Key", "Delete"))
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeleteTarget = null }) {
          Text(tr("Hủy", "Cancel"))
        }
      }
    )
  }
}

@Composable
private fun LazyColumnFilterRow(
  filters: List<KeyFilterMode>,
  selected: KeyFilterMode,
  onSelect: (KeyFilterMode) -> Unit
) {
  androidx.compose.foundation.lazy.LazyRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    items(filters, key = { it.name }) { mode ->
      FilterChip(
        selected = selected == mode,
        onClick = { onSelect(mode) },
        label = { Text(tr(mode.labelVi, mode.labelEn), fontWeight = FontWeight.SemiBold) },
        modifier = Modifier.height(48.dp)
      )
    }
  }
}

@Composable
private fun AdminStatCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = accent.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        color = accent
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun AdminRequestCard(
  request: FirestoreLicenseRequest,
  isBusy: Boolean,
  onIssueOneYear: () -> Unit,
  onIssueLifetime: () -> Unit,
  onPrefillIssueForm: () -> Unit,
  onCopyKey: (String) -> Unit,
  onReject: () -> Unit
) {
  val statusColor = when (request.statusEnum) {
    LicenseRequestStatus.PENDING -> MaterialTheme.colorScheme.tertiary
    LicenseRequestStatus.FULFILLED -> MaterialTheme.colorScheme.secondary
    LicenseRequestStatus.REJECTED -> MaterialTheme.colorScheme.error
  }
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = request.displayName.ifBlank { request.userEmail },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = request.userEmail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = statusColor.copy(alpha = 0.14f)
        ) {
          Text(
            text = tr(request.statusEnum.labelVi, request.statusEnum.labelEn),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
          )
        }
      }

      Text(
        text = "ID Máy: ${request.deviceId}",
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
        fontWeight = FontWeight.Bold
      )
      Text(
        text = "Gói yêu cầu: ${tr(request.planEnum.labelVi, request.planEnum.labelEn)}" +
          if (request.note.isNotBlank()) " • ${request.note}" else "",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (request.issuedKeyCode.isNotBlank()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Đã cấp: ${request.issuedKeyCode}",
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.secondary
          )
          IconButton(onClick = { onCopyKey(request.issuedKeyCode) }) {
            Icon(Icons.Filled.ContentCopy, contentDescription = "Sao chép key")
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onIssueOneYear,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).height(48.dp)
          ) {
            Text(tr("Cấp 1 Năm", "1 Year"), fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = onIssueLifetime,
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier.weight(1f).height(48.dp)
          ) {
            Text(tr("Vĩnh Viễn", "Lifetime"), fontWeight = FontWeight.Bold)
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          TextButton(onClick = onPrefillIssueForm, enabled = !isBusy) {
            Text(tr("Chỉnh chi tiết trước khi cấp", "Edit & Issue"))
          }
          if (request.statusEnum == LicenseRequestStatus.PENDING) {
            TextButton(onClick = onReject, enabled = !isBusy) {
              Text(tr("Từ chối", "Reject"), color = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminLicenseItemCard(
  license: FirestoreLicenseKey,
  isBusy: Boolean,
  onCopyKey: () -> Unit,
  onShareKey: () -> Unit,
  onExtendOneYear: () -> Unit,
  onUpgradeLifetime: () -> Unit,
  onToggleRevoke: () -> Unit,
  onRequestDelete: () -> Unit
) {
  val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
  val statusColor = when (license.statusEnum) {
    LicenseStatus.ACTIVE -> MaterialTheme.colorScheme.secondary
    LicenseStatus.ISSUED -> MaterialTheme.colorScheme.primary
    LicenseStatus.REVOKED -> MaterialTheme.colorScheme.error
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = license.resolvedKeyCode,
          style = MaterialTheme.typography.titleSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold
          ),
          modifier = Modifier.weight(1f)
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = statusColor.copy(alpha = 0.14f)
        ) {
          Text(
            text = tr(license.statusEnum.labelVi, license.statusEnum.labelEn),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
          )
        }
      }

      Text(
        text = "ID Máy: ${license.boundDeviceId}",
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        fontWeight = FontWeight.SemiBold
      )

      val planInfo = when (license.planEnum) {
        LicensePlanType.LIFETIME -> tr("Gói: Vĩnh viễn", "Plan: Lifetime")
        LicensePlanType.TRIAL_15D -> {
          val expStr = license.expiresAt?.toDate()?.let { dateFmt.format(it) } ?: tr("Chưa kích hoạt", "Not claimed")
          tr("Gói: Dùng thử 15 ngày • Hết hạn: $expStr", "Plan: 15-Day Trial • Expires: $expStr")
        }
        LicensePlanType.ONE_YEAR -> {
          val expStr = license.expiresAt?.toDate()?.let { dateFmt.format(it) } ?: tr("Chưa kích hoạt", "Not claimed")
          tr("Gói: 1 Năm • Hết hạn: $expStr", "Plan: 1 Year • Expires: $expStr")
        }
      }
      Text(
        text = planInfo,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      val accountInfo = when {
        license.claimedByEmail.isNotBlank() -> tr("Đã kích hoạt bởi: ${license.claimedByEmail}", "Claimed by: ${license.claimedByEmail}")
        license.targetEmail.isNotBlank() -> tr("Khóa cho TK: ${license.targetEmail}", "Locked to: ${license.targetEmail}")
        else -> tr("TK Google: Bất kỳ trên đúng ID máy", "Account: Any verified Google account on bound device")
      }
      Text(
        text = accountInfo,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (license.note.isNotBlank()) {
        Text(
          text = tr("Ghi chú: ${license.note}", "Note: ${license.note}"),
          style = MaterialTheme.typography.bodySmall
        )
      }

      HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row {
          IconButton(onClick = onCopyKey) {
            Icon(Icons.Filled.ContentCopy, contentDescription = tr("Sao chép key", "Copy key"))
          }
          IconButton(onClick = onShareKey) {
            Icon(Icons.Filled.Share, contentDescription = tr("Chia sẻ key", "Share key"))
          }
          if (license.planEnum == LicensePlanType.ONE_YEAR || license.planEnum == LicensePlanType.TRIAL_15D) {
            IconButton(onClick = onExtendOneYear, enabled = !isBusy) {
              Icon(
                imageVector = Icons.Filled.EventRepeat,
                contentDescription = tr("Nâng cấp / Gia hạn +1 năm", "Upgrade / Extend +1 Year"),
                tint = MaterialTheme.colorScheme.primary
              )
            }
            IconButton(onClick = onUpgradeLifetime, enabled = !isBusy) {
              Icon(
                imageVector = Icons.Filled.AllInclusive,
                contentDescription = tr("Nâng cấp Vĩnh viễn", "Upgrade to Lifetime"),
                tint = MaterialTheme.colorScheme.secondary
              )
            }
          }
        }

        Row {
          IconButton(onClick = onToggleRevoke, enabled = !isBusy) {
            Icon(
              imageVector = if (license.statusEnum == LicenseStatus.REVOKED) Icons.Filled.LockOpen else Icons.Filled.Block,
              contentDescription = if (license.statusEnum == LicenseStatus.REVOKED) {
                tr("Mở khóa key", "Reactivate key")
              } else {
                tr("Thu hồi key", "Revoke key")
              },
              tint = if (license.statusEnum == LicenseStatus.REVOKED) {
                MaterialTheme.colorScheme.secondary
              } else {
                MaterialTheme.colorScheme.tertiary
              }
            )
          }
          IconButton(onClick = onRequestDelete, enabled = !isBusy) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = tr("Xóa key", "Delete key"),
              tint = MaterialTheme.colorScheme.error
            )
          }
        }
      }
    }
  }
}
