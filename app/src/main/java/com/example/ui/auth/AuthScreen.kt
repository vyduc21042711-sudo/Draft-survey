package com.example.ui.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.LocalOfflineTrialInfo
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.i18n.tr

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  deviceId: String = "",
  localTrial: LocalOfflineTrialInfo = LocalOfflineTrialInfo(),
  canNavigateBackToOffline: Boolean = false,
  onStartOfflineTrial: () -> Unit = {},
  onBackToOffline: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isCheckingAuto by remember { mutableStateOf(true) }
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var copiedDeviceId by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isCheckingAuto = false
        onAuthSuccess()
      },
      onUnauthenticated = {
        isCheckingAuto = false
      },
      scope = scope
    )
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            Color(0xFF06162B),
            Color(0xFF0D2D52),
            Color(0xFF0F3C5C)
          )
        )
      )
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        color = Color(0xFF38BDF8).copy(alpha = 0.08f),
        radius = size.minDimension * 0.55f,
        center = Offset(size.width * 0.85f, size.height * 0.14f),
        style = Stroke(width = 1.5.dp.toPx())
      )
      drawCircle(
        color = Color(0xFFFBBF24).copy(alpha = 0.07f),
        radius = size.minDimension * 0.36f,
        center = Offset(size.width * 0.12f, size.height * 0.86f),
        style = Stroke(width = 1.5.dp.toPx())
      )
    }

    Column(
      modifier = Modifier
        .widthIn(max = 460.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      if (canNavigateBackToOffline) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Start
        ) {
          OutlinedButton(
            onClick = onBackToOffline,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.55f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF7DD3FC)),
            modifier = Modifier
              .height(48.dp)
              .testTag("auth_back_to_offline_btn")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = tr(
                "Quay lại dùng thử Offline (còn ${localTrial.remainingDays} ngày)",
                "Back to Offline Trial (${localTrial.remainingDays}d left)"
              ),
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF0B2545),
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, Color(0xFF7DD3FC).copy(alpha = 0.45f)),
        modifier = Modifier.size(92.dp)
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_launcher_emblem),
          contentDescription = stringResource(R.string.app_name),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
          textAlign = TextAlign.Center
        )
        Text(
          text = "MARINE LICENSE & COMMAND",
          style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
          fontWeight = FontWeight.Bold,
          color = Color(0xFFFBBF24),
          textAlign = TextAlign.Center
        )
        Text(
          text = stringResource(R.string.auth_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFFCBD5E1),
          textAlign = TextAlign.Center
        )
      }

      // Self-service 15-Day Offline Trial Card (no Admin approval, no internet needed)
      if (!localTrial.consumed) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0xFF0F766E).copy(alpha = 0.34f),
          border = BorderStroke(1.5.dp, Color(0xFF34D399).copy(alpha = 0.7f)),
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
                imageVector = Icons.Filled.OfflineBolt,
                contentDescription = null,
                tint = Color(0xFF6EE7B7),
                modifier = Modifier.size(22.dp)
              )
              Text(
                text = tr(
                  "Dùng Thử Miễn Phí 15 Ngày (Offline)",
                  "15-Day Free Offline Trial"
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
              )
            }
            Text(
              text = tr(
                "Tự kích hoạt ngay để dùng đầy đủ tính năng hoàn toàn offline ngoài biển. Không cần Internet và không cần Admin phê duyệt.",
                "Activate immediately for full offline access onboard. No Internet or Admin approval required."
              ),
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFD1FAE5)
            )
            Button(
              onClick = onStartOfflineTrial,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF10B981),
                contentColor = Color(0xFF042F2E)
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("auth_start_offline_trial_btn")
            ) {
              Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = tr("Bắt Đầu Dùng Thử 15 Ngày Ngay", "Start 15-Day Offline Trial Now"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
              )
            }
          }
        }
      } else if (!localTrial.isActive) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFFF59E0B).copy(alpha = 0.16f),
          border = BorderStroke(1.2.dp, Color(0xFFFBBF24).copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = if (localTrial.isClockTampered) Icons.Filled.Warning else Icons.Filled.HourglassTop,
              contentDescription = null,
              tint = Color(0xFFFBBF24),
              modifier = Modifier.size(22.dp)
            )
            Text(
              text = tr(
                "Đã hết 15 ngày dùng thử trên thiết bị này. Vui lòng đăng nhập Google để nhập mã khóa 1 Năm hoặc Vĩnh viễn từ Admin.",
                "Your 15-day offline trial has ended on this device. Sign in with Google to enter a 1-Year or Lifetime key."
              ),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = Color.White
            )
          }
        }
      }

      if (deviceId.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.White.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.28f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (copiedDeviceId) {
                  tr("ID Máy (Đã sao chép)", "Device ID (Copied)")
                } else {
                  tr("ID Máy của bạn", "Your Device ID")
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF93C5FD)
              )
              Text(
                text = deviceId,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.Bold,
                color = Color.White
              )
            }
            IconButton(
              onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("ID máy", deviceId))
                copiedDeviceId = true
              },
              modifier = Modifier.testTag("auth_copy_device_id_btn")
            ) {
              Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = tr("Sao chép ID máy", "Copy Device ID"),
                tint = Color(0xFF7DD3FC)
              )
            }
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          FeatureSecurityRow(
            icon = Icons.Filled.Key,
            title = tr("Bản quyền 1 Năm & Vĩnh viễn", "1-Year & Lifetime License Keys"),
            desc = tr(
              "Gửi ID máy cho Admin để nhận mã khóa DS1Y / DSLT kích hoạt dài hạn.",
              "Share your Device ID with Admin to activate a 1-Year or Lifetime key."
            )
          )
          FeatureSecurityRow(
            icon = Icons.Filled.VerifiedUser,
            title = tr("Đăng nhập Google (Admin / Kích hoạt Key)", "Google Sign-In (Admin & Key Users)"),
            desc = tr(
              "Admin và người dùng nhập mã khóa dài hạn đăng nhập bằng tài khoản Google.",
              "Sign in with Google to activate paid keys or open the Admin key console."
            )
          )
          FeatureSecurityRow(
            icon = Icons.Filled.Shield,
            title = tr("Làm việc hoàn toàn Offline ngoài biển", "Full Offline Operation Onboard"),
            desc = tr(
              "Toàn bộ công cụ Giám định, Maxload, Trimming, Bunker và Air Draft lưu cục bộ trên máy.",
              "All Draft Survey, Maxload, Trimming, Bunker and Air Draft tools work offline."
            )
          )
        }
      }

      if (!errorMessage.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = errorMessage!!,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
          )
        }
      }

      Button(
        onClick = {
          errorMessage = null
          isSigningIn = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isSigningIn = false
              onAuthSuccess()
            },
            onAuthError = { msg ->
              isSigningIn = false
              errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
              isSigningIn = false
            }
          )
        },
        enabled = !isSigningIn && !isCheckingAuto,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = Color.White,
          contentColor = Color(0xFF0B2545),
          disabledContainerColor = Color.White.copy(alpha = 0.65f),
          disabledContentColor = Color(0xFF0B2545)
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("google_sign_in_button")
      ) {
        if (isSigningIn || isCheckingAuto) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = Color(0xFF0B2545),
            strokeWidth = 2.4.dp
          )
          Spacer(Modifier.width(12.dp))
          Text(
            text = stringResource(R.string.auth_signing_in),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
        } else {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = stringResource(R.string.auth_sign_in_google),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
          )
        }
      }
    }
  }
}

@Composable
private fun FeatureSecurityRow(
  icon: ImageVector,
  title: String,
  desc: String
) {
  Row(
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = Color(0xFF38BDF8).copy(alpha = 0.16f),
      modifier = Modifier.size(36.dp)
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color(0xFF7DD3FC),
          modifier = Modifier.size(18.dp)
        )
      }
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = Color.White
      )
      Text(
        text = desc,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFFCBD5E1)
      )
    }
  }
}
