package com.example.ui.license

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.LicenseEngine
import com.example.model.FirestoreLicenseRequest
import com.example.model.LicenseGateState
import com.example.model.LicenseLockReason
import com.example.model.LicensePlanType
import com.example.model.LicenseRequestStatus
import com.example.ui.i18n.tr
import kotlinx.coroutines.launch

@Composable
fun LicenseActivationScreen(
  gateState: LicenseGateState,
  userEmail: String,
  deviceId: String,
  isBusy: Boolean,
  feedbackMessage: String?,
  onActivateKey: (String) -> Unit,
  onStartFreeTrial: () -> Unit = {},
  onSubmitRequest: (LicensePlanType, String) -> Unit,
  onSignOut: () -> Unit,
  onClearFeedback: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var keyInput by remember { mutableStateOf("") }
  var selectedPlan by remember { mutableStateOf(LicensePlanType.ONE_YEAR) }
  var requestNote by remember { mutableStateOf("") }

  LaunchedEffect(feedbackMessage) {
    if (!feedbackMessage.isNullOrBlank()) {
      snackbarHostState.showSnackbar(feedbackMessage)
      onClearFeedback()
    }
  }

  val lockedState = gateState as? LicenseGateState.Locked
  val latestReq: FirestoreLicenseRequest? = lockedState?.latestRequest
  val fulfilledKey = latestReq
    ?.takeIf { it.statusEnum == LicenseRequestStatus.FULFILLED && it.issuedKeyCode.isNotBlank() }
    ?.issuedKeyCode

  val copyText: (String, String) -> Unit = { label, value ->
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, value))
    scope.launch {
      snackbarHostState.showSnackbar("Đã sao chép $label: $value")
    }
  }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.statusBars),
    contentWindowInsets = WindowInsets.navigationBars,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .background(
          Brush.verticalGradient(
            colors = listOf(
              MaterialTheme.colorScheme.background,
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
              MaterialTheme.colorScheme.background
            )
          )
        ),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 560.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .imePadding()
          .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Header banner
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0xFF0A2342),
          border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
              ) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = Color(0xFFFBBF24).copy(alpha = 0.2f),
                  modifier = Modifier.size(42.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Lock,
                      contentDescription = null,
                      tint = Color(0xFFFBBF24)
                    )
                  }
                }
                Column {
                  Text(
                    text = tr("Kích Hoạt Bản Quyền", "License Activation"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                  )
                  Text(
                    text = userEmail.ifBlank { "Google Account" },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFCBD5E1)
                  )
                }
              }

              TextButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("license_sign_out_btn")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                  contentDescription = tr("Đăng xuất", "Sign out"),
                  tint = Color(0xFF7DD3FC),
                  modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = tr("Đổi TK", "Sign Out"),
                  color = Color(0xFF7DD3FC),
                  fontWeight = FontWeight.Bold
                )
              }
            }

            if (lockedState != null) {
              val bannerText = when (lockedState.reason) {
                LicenseLockReason.NO_LICENSE -> tr(
                  "Tài khoản hoặc thiết bị này chưa có mã khóa hợp lệ. Bạn có thể dùng thử 15 ngày hoặc gửi ID máy cho Admin để nhận key.",
                  "No active license found. Start a 15-day free trial or share your Device ID with Admin to receive a key."
                )
                LicenseLockReason.TRIAL_EXPIRED -> tr(
                  "Thời gian dùng thử 15 ngày đã kết thúc. Vui lòng nhập mã khóa 1 Năm hoặc Vĩnh viễn từ Admin để tiếp tục.",
                  "Your 15-day free trial has ended. Please enter a 1-Year or Lifetime key from Admin to continue."
                )
                LicenseLockReason.EXPIRED -> tr(
                  "Mã khóa 1 năm của bạn đã hết hạn. Vui lòng gia hạn hoặc nhập mã khóa mới từ Admin.",
                  "Your 1-year license key has expired. Please renew or enter a new key from Admin."
                )
                LicenseLockReason.REVOKED -> tr(
                  "Mã khóa trên thiết bị này đã bị Admin thu hồi.",
                  "The license key on this device has been revoked by Admin."
                )
                LicenseLockReason.WRONG_DEVICE -> tr(
                  "Mã khóa này không khớp với ID máy hiện tại.",
                  "This license key is bound to a different Device ID."
                )
                LicenseLockReason.WRONG_ACCOUNT -> tr(
                  "Mã khóa này được gắn cho tài khoản Google khác.",
                  "This license key is bound to a different Google account."
                )
              }
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = bannerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                  )
                }
              }
            }
          }
        }

        // Device ID Card
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Smartphone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
              )
              Text(
                text = tr("ID Máy Của Bạn (Device ID)", "Your Device ID"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
            }

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = deviceId.ifBlank { "..." },
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                  ),
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.weight(1f)
                )
                IconButton(
                  onClick = { if (deviceId.isNotBlank()) copyText("ID máy", deviceId) },
                  modifier = Modifier.testTag("license_copy_device_id_btn")
                ) {
                  Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = tr("Sao chép ID máy", "Copy Device ID"),
                    tint = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }

            Text(
              text = tr(
                "Admin (${LicenseEngine.ADMIN_EMAIL}) sẽ dựa trên ID máy này để cấp mã key 1 năm hoặc vĩnh viễn cho bạn.",
                "Admin (${LicenseEngine.ADMIN_EMAIL}) uses this Device ID to issue a 1-Year or Lifetime key."
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        // 15-Day Free Trial Card (shown when eligible or informing user if already claimed)
        if (lockedState != null) {
          if (lockedState.trialAvailable) {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.HourglassTop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                  )
                  Text(
                    text = tr("Dùng Thử Miễn Phí 15 Ngày (Offline)", "15-Day Free Offline Trial"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                  )
                }
                Text(
                  text = tr(
                    "Tự kích hoạt ngay để sử dụng đầy đủ toàn bộ tính năng kể cả khi Offline ngoài biển — không cần chờ Admin duyệt.",
                    "Activate immediately to unlock all tools even offline onboard — no Admin approval needed."
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Button(
                  onClick = onStartFreeTrial,
                  enabled = !isBusy && deviceId.isNotBlank(),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("license_start_trial_btn")
                ) {
                  Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = tr("Bắt Đầu Dùng Thử 15 Ngày (Offline)", "Start 15-Day Offline Trial"),
                    fontWeight = FontWeight.ExtraBold
                  )
                }
              }
            }
          } else {
            val usedNotice = when {
              lockedState.reason == LicenseLockReason.TRIAL_EXPIRED -> tr(
                "Đã hết thời gian dùng thử 15 ngày trên thiết bị này.",
                "Your 15-day free trial has expired on this device."
              )
              !lockedState.trialUsedReason.isNullOrBlank() -> lockedState.trialUsedReason
              else -> null
            }
            if (usedNotice != null) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.HourglassTop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = usedNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
        }

        // If Admin already fulfilled their request, show quick 1-tap fill & activate card!
        if (!fulfilledKey.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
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
                  text = tr("Admin đã cấp mã khóa cho máy này!", "Admin issued a key for your device!"),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer
                )
              }
              Text(
                text = fulfilledKey,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSecondaryContainer
              )
              Button(
                onClick = {
                  keyInput = fulfilledKey
                  onActivateKey(fulfilledKey)
                },
                enabled = !isBusy && deviceId.isNotBlank(),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("license_auto_activate_btn")
              ) {
                Icon(Icons.Filled.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  text = tr("Kích hoạt bằng key vừa cấp", "Activate Issued Key Now"),
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        // Manual License Key Input Card
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
              )
              Text(
                text = tr("Nhập Mã Khóa (License Key)", "Enter License Key"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
            }

            OutlinedTextField(
              value = keyInput,
              onValueChange = { keyInput = it.uppercase() },
              label = { Text(tr("Mã key (VD: DS1Y-XXXX-XXXX-XXXX)", "Key code (e.g. DS1Y-XXXX-XXXX-XXXX)")) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("license_key_input")
            )

            Button(
              onClick = { onActivateKey(keyInput) },
              enabled = !isBusy && keyInput.isNotBlank() && deviceId.isNotBlank(),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("license_activate_btn")
            ) {
              if (isBusy) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(tr("Đang kiểm tra...", "Verifying..."), fontWeight = FontWeight.Bold)
              } else {
                Icon(Icons.Filled.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Kích Hoạt Bản Quyền", "Activate License"), fontWeight = FontWeight.ExtraBold)
              }
            }
          }
        }

        // Send Request to Admin Card
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
              text = tr("Gửi Yêu Cầu Cấp Key Tới Admin", "Request License Key from Admin"),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = tr(
                "Chọn gói mong muốn rồi nhấn gửi để ID máy của bạn hiển thị ngay trong bảng quản lý của Admin.",
                "Choose a plan and submit so Admin sees your Device ID immediately."
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              listOf(LicensePlanType.ONE_YEAR, LicensePlanType.LIFETIME).forEach { plan ->
                FilterChip(
                  selected = selectedPlan == plan,
                  onClick = { selectedPlan = plan },
                  label = {
                    Text(
                      text = tr(plan.labelVi, plan.labelEn),
                      fontWeight = FontWeight.SemiBold
                    )
                  },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("license_req_plan_${plan.name.lowercase()}")
                )
              }
            }

            OutlinedTextField(
              value = requestNote,
              onValueChange = { requestNote = it.take(200) },
              label = { Text(tr("Họ tên / Tên tàu (không bắt buộc)", "Name / Vessel (optional)")) },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("license_req_note_input")
            )

            if (latestReq != null && latestReq.statusEnum == LicenseRequestStatus.PENDING) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = tr(
                    "Trạng thái yêu cầu: Đang chờ Admin duyệt (${latestReq.planEnum.labelVi}). Bạn có thể cập nhật nếu muốn.",
                    "Request status: Pending Admin approval (${latestReq.planEnum.labelEn})."
                  ),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(10.dp)
                )
              }
            } else if (latestReq != null && latestReq.statusEnum == LicenseRequestStatus.REJECTED) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = tr(
                    "Yêu cầu trước đã bị từ chối. Bạn có thể gửi lại yêu cầu mới.",
                    "Previous request was rejected. You may submit again."
                  ),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(10.dp)
                )
              }
            }

            OutlinedButton(
              onClick = { onSubmitRequest(selectedPlan, requestNote) },
              enabled = !isBusy && deviceId.isNotBlank(),
              shape = RoundedCornerShape(14.dp),
              contentPadding = PaddingValues(vertical = 12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("license_submit_request_btn")
            ) {
              Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                text = if (latestReq?.statusEnum == LicenseRequestStatus.PENDING) {
                  tr("Cập nhật yêu cầu gửi Admin", "Update Admin Request")
                } else {
                  tr("Gửi yêu cầu cấp key", "Send Key Request to Admin")
                },
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }
  }
}
