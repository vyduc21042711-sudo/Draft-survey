package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.SurveyRepository
import com.example.data.firebase.DeviceIdProvider
import com.example.data.firebase.LicenseRepository
import com.example.data.firebase.LocalOfflineTrialInfo
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutWithCredentialClear
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.local.DraftSurveyDatabase
import com.example.data.local.ThemePreferenceStore
import com.example.domain.LicenseEngine
import com.example.model.DraftStageData
import com.example.model.DraftSurvey
import com.example.model.LicenseGateState
import com.example.model.LicensePlanType
import com.example.model.LoadLineSeason
import com.example.model.MaxLoadCalculation
import com.example.model.MaxLoadDraftMode
import com.example.model.SurveyFolder
import com.example.model.Vessel
import com.example.ui.AppScreen
import com.example.ui.DraftSurveyViewModel
import com.example.ui.UiState
import com.example.ui.airdraft.AirDraftCalculatorScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.average.AverageCalculatorScreen
import com.example.ui.bunker.BunkerCalculatorScreen
import com.example.ui.checklist.CheckListAndOtherDraftScreen
import com.example.ui.dewpoint.DewPointScreen
import com.example.ui.directory.DirectoryDrawerSheetContent
import com.example.ui.directory.DirectoryHomeScreen
import com.example.ui.directory.DirectoryModule
import com.example.ui.directory.DirectoryModuleBadgeIcon
import com.example.ui.directory.DraftChangeDirectoryScreen
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import com.example.ui.imsbc.ImsbcLookupScreen
import com.example.ui.interpolation.InterpolationScreen
import com.example.ui.license.AdminKeyConsoleScreen
import com.example.ui.license.LicenseActivationScreen
import com.example.ui.license.LicenseViewModel
import com.example.ui.loadline.LoadLineScreen
import com.example.ui.maxload.MaxLoadListScreen
import com.example.ui.maxload.MaxLoadWorkspaceScreen
import com.example.ui.reports.SurveyReportScreen
import com.example.ui.surveys.SurveyListScreen
import com.example.ui.surveys.SurveyWorkspaceScreen
import com.example.ui.theme.DraftSurveyTheme
import com.example.ui.trimming.TrimmingWorkspaceScreen
import com.example.ui.units.QuickCargoReference
import com.example.ui.units.UnitConverterScreen
import com.example.ui.vessels.VesselEditorScreen
import com.example.ui.vessels.VesselListScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      DraftSurveyRootGate()
    }
  }
}

@Composable
private fun DraftSurveyRootGate() {
  val context = LocalContext.current
  val themeStore = remember(context) { ThemePreferenceStore(context.applicationContext) }
  val themeMode by themeStore.themeMode.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
  val language by themeStore.language.collectAsStateWithLifecycle(initialValue = AppLanguage.VIETNAMESE)

  val isDarkTheme = when (themeMode) {
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
  }

  val currentUser by remember { Firebase.auth.authStateFlow() }
    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

  val credentialManager = remember(context) { CredentialManager.create(context) }
  val deviceIdProvider = remember(context) { DeviceIdProvider(context.applicationContext) }
  val coroutineScope = rememberCoroutineScope()

  val localTrial by deviceIdProvider.observeLocalOfflineTrial()
    .collectAsStateWithLifecycle(initialValue = LocalOfflineTrialInfo())
  var offlineDeviceId by remember { mutableStateOf("") }
  var showAuthWhenOfflineTrialActive by remember { mutableStateOf(false) }
  var showOfflineTrialInfoDialog by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    offlineDeviceId = deviceIdProvider.getOrCreateDeviceId()
    deviceIdProvider.readLocalOfflineTrial()
  }

  CompositionLocalProvider(LocalAppLanguage provides language) {
    DraftSurveyTheme(darkTheme = isDarkTheme) {
      val user = currentUser
      if (user == null) {
        if (localTrial.isActive && !showAuthWhenOfflineTrialActive) {
          val offlineBadge = tr(
            "Dùng thử Offline • còn ${localTrial.remainingDays} ngày",
            "Offline Trial • ${localTrial.remainingDays} days left"
          )
          DraftSurveyApp(
            licenseBadgeLabel = offlineBadge,
            onOpenLicenseInfo = { showOfflineTrialInfoDialog = true },
            onOpenAdminConsole = null
          )

          if (showOfflineTrialInfoDialog) {
            val resolvedDevice = offlineDeviceId.ifBlank { localTrial.deviceId }
            val syntheticTrial = LicenseEngine.buildLocalOfflineTrialLicense(
              deviceId = resolvedDevice.ifBlank { "DSID-OFFLINE-TRIAL" },
              userEmail = "",
              startedAtMillis = localTrial.startedAtMillis,
              expiresAtMillis = localTrial.expiresAtMillis
            )
            AccountLicenseInfoDialog(
              userEmail = "",
              deviceId = resolvedDevice,
              isAdmin = false,
              gateState = LicenseGateState.Active(
                license = syntheticTrial,
                deviceId = resolvedDevice,
                remainingDays = localTrial.remainingDays,
                fromOfflineCache = true
              ),
              isBusy = false,
              feedbackMessage = null,
              onActivateUpgradeKey = {},
              onOpenAdminConsole = null,
              onRequestSignInUpgrade = {
                showOfflineTrialInfoDialog = false
                showAuthWhenOfflineTrialActive = true
              },
              onSignOut = {},
              onDismiss = { showOfflineTrialInfoDialog = false }
            )
          }
        } else {
          AuthScreen(
            onAuthSuccess = { showAuthWhenOfflineTrialActive = false },
            deviceId = offlineDeviceId,
            localTrial = localTrial,
            canNavigateBackToOffline = localTrial.isActive,
            onStartOfflineTrial = {
              coroutineScope.launch {
                deviceIdProvider.startLocalOfflineTrial()
                showAuthWhenOfflineTrialActive = false
              }
            },
            onBackToOffline = { showAuthWhenOfflineTrialActive = false }
          )
        }
      } else {
        key(user.uid) {
          val licenseViewModel: LicenseViewModel = viewModel(
            key = user.uid,
            factory = viewModelFactory {
              initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val firestore = FirebaseFirestore.getInstance(
                  app.getString(R.string.firestore_database_id)
                )
                LicenseViewModel(
                  repository = LicenseRepository(firestore, Firebase.auth),
                  deviceIdProvider = DeviceIdProvider(app),
                  currentUserId = user.uid,
                  currentUserEmail = user.email.orEmpty(),
                  isEmailVerified = user.isEmailVerified,
                  displayName = user.displayName.orEmpty()
                )
              }
            }
          )

          val gateState by licenseViewModel.gateState.collectAsStateWithLifecycle()
          val deviceId by licenseViewModel.deviceIdFlow.collectAsStateWithLifecycle()
          val isBusy by licenseViewModel.isBusy.collectAsStateWithLifecycle()
          val feedbackMessage by licenseViewModel.feedbackMessage.collectAsStateWithLifecycle()

          var showAdminConsole by remember { mutableStateOf(false) }
          var showAccountLicenseDialog by remember { mutableStateOf(false) }

          val handleSignOut: () -> Unit = {
            showAdminConsole = false
            showAccountLicenseDialog = false
            showAuthWhenOfflineTrialActive = false
            signOutWithCredentialClear(credentialManager, coroutineScope)
          }

          when (val gate = gateState) {
            is LicenseGateState.Loading -> {
              LicenseGateLoadingScreen()
            }

            is LicenseGateState.Locked -> {
              LicenseActivationScreen(
                gateState = gate,
                userEmail = user.email.orEmpty(),
                deviceId = gate.deviceId,
                isBusy = isBusy,
                feedbackMessage = feedbackMessage,
                onActivateKey = { keyCode -> licenseViewModel.activateLicenseKey(keyCode) },
                onStartFreeTrial = { licenseViewModel.startFreeTrial15Days() },
                onSubmitRequest = { plan, note -> licenseViewModel.submitRequest(plan, note) },
                onSignOut = handleSignOut,
                onClearFeedback = { licenseViewModel.clearFeedback() }
              )
            }

            is LicenseGateState.Error -> {
              LicenseGateErrorScreen(
                message = gate.message,
                userEmail = gate.userEmail,
                deviceId = gate.deviceId,
                canStartOfflineTrial = !localTrial.consumed && !licenseViewModel.isAdmin,
                onStartOfflineTrial = { licenseViewModel.startFreeTrial15Days() },
                onRetry = { licenseViewModel.retryLicenseCheck() },
                onSignOut = handleSignOut
              )
            }

            is LicenseGateState.AdminAccess,
            is LicenseGateState.Active -> {
              val licenseBadgeLabel = when (gate) {
                is LicenseGateState.AdminAccess -> tr("Admin • Cấp Key", "Admin • Key Console")
                is LicenseGateState.Active -> {
                  val offlineSuffix = if (gate.fromOfflineCache) " (Offline)" else ""
                  when (gate.license.planEnum) {
                    LicensePlanType.LIFETIME -> tr("Vĩnh viễn", "Lifetime") + offlineSuffix
                    LicensePlanType.TRIAL_15D -> {
                      val days = gate.remainingDays ?: 0L
                      tr("Dùng thử • còn $days ngày", "Trial • $days days left") + offlineSuffix
                    }
                    LicensePlanType.ONE_YEAR -> {
                      val days = gate.remainingDays ?: 0L
                      tr("Gói 1 Năm • còn $days ngày", "1-Year • $days days left") + offlineSuffix
                    }
                  }
                }
                else -> ""
              }

              if (licenseViewModel.isAdmin && showAdminConsole) {
                val adminLicensesState by licenseViewModel.adminLicensesState.collectAsStateWithLifecycle()
                val adminRequestsState by licenseViewModel.adminRequestsState.collectAsStateWithLifecycle()
                val lastIssuedKey by licenseViewModel.lastIssuedKey.collectAsStateWithLifecycle()

                AdminKeyConsoleScreen(
                  adminEmail = user.email.orEmpty(),
                  licensesState = adminLicensesState,
                  requestsState = adminRequestsState,
                  lastIssuedKey = lastIssuedKey,
                  isBusy = isBusy,
                  feedbackMessage = feedbackMessage,
                  onIssueKey = { devId, email, plan, note, reqId ->
                    licenseViewModel.adminIssueKey(devId, email, plan, note, reqId)
                  },
                  onToggleRevoke = { license -> licenseViewModel.adminToggleRevoke(license) },
                  onExtendOneYear = { license -> licenseViewModel.adminExtendOneYear(license) },
                  onUpgradeLifetime = { license -> licenseViewModel.adminUpgradeLifetime(license) },
                  onDeleteKey = { license -> licenseViewModel.adminDeleteKey(license) },
                  onRejectRequest = { req -> licenseViewModel.adminRejectRequest(req) },
                  onClearFeedback = { licenseViewModel.clearFeedback() },
                  onBack = { showAdminConsole = false }
                )
              } else {
                DraftSurveyApp(
                  licenseBadgeLabel = licenseBadgeLabel,
                  onOpenLicenseInfo = { showAccountLicenseDialog = true },
                  onOpenAdminConsole = if (licenseViewModel.isAdmin) {
                    { showAdminConsole = true }
                  } else {
                    null
                  }
                )
              }

              if (showAccountLicenseDialog) {
                AccountLicenseInfoDialog(
                  userEmail = user.email.orEmpty(),
                  deviceId = deviceId.orEmpty(),
                  isAdmin = licenseViewModel.isAdmin,
                  gateState = gate,
                  isBusy = isBusy,
                  feedbackMessage = feedbackMessage,
                  onActivateUpgradeKey = { keyCode -> licenseViewModel.activateLicenseKey(keyCode) },
                  onOpenAdminConsole = if (licenseViewModel.isAdmin) {
                    {
                      showAccountLicenseDialog = false
                      showAdminConsole = true
                    }
                  } else {
                    null
                  },
                  onSignOut = handleSignOut,
                  onDismiss = {
                    licenseViewModel.clearFeedback()
                    showAccountLicenseDialog = false
                  }
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LicenseGateLoadingScreen() {
  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars),
      contentAlignment = Alignment.Center
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(24.dp)
      ) {
        CircularProgressIndicator()
        Text(
          text = tr("Đang kiểm tra bản quyền & ID máy...", "Verifying license & Device ID..."),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )
      }
    }
  }
}

@Composable
private fun LicenseGateErrorScreen(
  message: String,
  userEmail: String,
  deviceId: String,
  canStartOfflineTrial: Boolean = false,
  onStartOfflineTrial: () -> Unit = {},
  onRetry: () -> Unit,
  onSignOut: () -> Unit
) {
  val context = LocalContext.current
  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(24.dp),
      contentAlignment = Alignment.Center
    ) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(38.dp)
          )
          Text(
            text = tr("Không thể xác minh bản quyền", "Unable to verify license"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
          )
          Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
          )
          if (userEmail.isNotBlank()) {
            Text(
              text = userEmail,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary
            )
          }
          if (deviceId.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = deviceId,
                  style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                  fontWeight = FontWeight.Bold
                )
                IconButton(
                  onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Device ID", deviceId))
                  }
                ) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = tr("Sao chép ID máy", "Copy Device ID"))
                }
              }
            }
          }
          if (canStartOfflineTrial) {
            Button(
              onClick = onStartOfflineTrial,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("error_start_offline_trial_btn")
            ) {
              Text(
                text = tr("Dùng Thử 15 Ngày (Offline • Không cần mạng)", "Start 15-Day Offline Trial"),
                fontWeight = FontWeight.ExtraBold
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedButton(
              onClick = onSignOut,
              modifier = Modifier.weight(1f).height(48.dp)
            ) {
              Text(tr("Đổi TK", "Sign Out"), fontWeight = FontWeight.Bold)
            }
            Button(
              onClick = onRetry,
              modifier = Modifier.weight(1f).height(48.dp)
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(tr("Thử lại", "Retry"), fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AccountLicenseInfoDialog(
  userEmail: String,
  deviceId: String,
  isAdmin: Boolean,
  gateState: LicenseGateState,
  isBusy: Boolean,
  feedbackMessage: String?,
  onActivateUpgradeKey: (String) -> Unit,
  onOpenAdminConsole: (() -> Unit)?,
  onRequestSignInUpgrade: (() -> Unit)? = null,
  onSignOut: () -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
  var copied by remember { mutableStateOf(false) }
  var upgradeKeyInput by remember { mutableStateOf("") }
  val isOfflineGuest = userEmail.isBlank() && onRequestSignInUpgrade != null

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = if (isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.VerifiedUser,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary
        )
        Text(
          text = tr("Tài khoản & Bản quyền", "Account & License"),
          fontWeight = FontWeight.ExtraBold
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (isOfflineGuest) {
            tr("Chế độ: Dùng thử Offline (Không cần đăng nhập / Admin duyệt)", "Mode: Offline Trial (No sign-in or Admin required)")
          } else {
            tr("Tài khoản Google: ", "Google Account: ") + userEmail.ifBlank { "-" }
          },
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold
        )

        if (deviceId.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = tr("ID Máy", "Device ID"),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                  text = deviceId,
                  style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
              }
              IconButton(
                onClick = {
                  val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                  cm?.setPrimaryClip(ClipData.newPlainText("ID máy", deviceId))
                  copied = true
                },
                modifier = Modifier.testTag("account_dialog_copy_device_id")
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentCopy,
                  contentDescription = tr("Sao chép ID máy", "Copy Device ID"),
                  tint = MaterialTheme.colorScheme.primary
                )
              }
            }
          }
          if (copied) {
            Text(
              text = tr("Đã sao chép ID máy vào bộ nhớ tạm.", "Device ID copied to clipboard."),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary
            )
          }
        }

        when (gateState) {
          is LicenseGateState.AdminAccess -> {
            Text(
              text = tr("Quyền hạn: Quản trị viên (Admin cấp Key 1 Năm / Vĩnh viễn)", "Role: Admin (Issue 1-Year / Lifetime Keys)"),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
          }
          is LicenseGateState.Active -> {
            val lic = gateState.license
            Text(
              text = tr("Mã Key: ", "Key Code: ") + lic.resolvedKeyCode,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
              fontWeight = FontWeight.Bold
            )
            val expDate = lic.expiresAt?.toDate()?.let { dateFmt.format(it) } ?: "-"
            val days = gateState.remainingDays ?: 0L
            val planDetails = when (lic.planEnum) {
              LicensePlanType.LIFETIME -> tr("Thời hạn: Vĩnh viễn", "Plan: Lifetime")
              LicensePlanType.TRIAL_15D -> tr(
                "Thời hạn: Dùng thử 15 ngày • Hết hạn: $expDate (còn $days ngày)",
                "Plan: 15-Day Trial • Expires: $expDate ($days days left)"
              )
              LicensePlanType.ONE_YEAR -> tr(
                "Thời hạn: 1 Năm • Hết hạn: $expDate (còn $days ngày)",
                "Plan: 1 Year • Expires: $expDate ($days days left)"
              )
            }
            Text(text = planDetails, style = MaterialTheme.typography.bodySmall)

            if (isOfflineGuest) {
              HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
              Text(
                text = tr(
                  "Khi có mạng hoặc muốn nhập mã khóa 1 Năm / Vĩnh viễn (hoặc mở quyền Admin), hãy đăng nhập Google:",
                  "Sign in with Google anytime to enter a 1-Year / Lifetime key or open Admin console:"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Button(
                onClick = onRequestSignInUpgrade!!,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("dialog_sign_in_upgrade_btn")
              ) {
                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Đăng nhập Google / Nhập Key", "Google Sign-In / Enter Key"), fontWeight = FontWeight.Bold)
              }
            } else if (!isAdmin && lic.planEnum == LicensePlanType.TRIAL_15D) {
              HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
              Text(
                text = tr("Nâng cấp bằng mã Key từ Admin:", "Upgrade with Admin License Key:"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
              )
              OutlinedTextField(
                value = upgradeKeyInput,
                onValueChange = { upgradeKeyInput = it.uppercase() },
                label = { Text(tr("Nhập mã DS1Y-... hoặc DSLT-...", "Enter DS1Y-... or DSLT-...")) },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("dialog_upgrade_key_input")
              )
              if (!feedbackMessage.isNullOrBlank()) {
                Text(
                  text = feedbackMessage,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary
                )
              }
              Button(
                onClick = { onActivateUpgradeKey(upgradeKeyInput) },
                enabled = !isBusy && upgradeKeyInput.isNotBlank(),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("dialog_activate_upgrade_key_btn")
              ) {
                Text(
                  text = if (isBusy) tr("Đang kích hoạt...", "Activating...") else tr("Kích hoạt Key Nâng Cấp", "Activate Upgrade Key"),
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
          else -> Unit
        }

        if (onOpenAdminConsole != null) {
          Button(
            onClick = onOpenAdminConsole,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("dialog_open_admin_console_btn")
          ) {
            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Mở Bảng Admin Cấp Key", "Open Admin Key Console"), fontWeight = FontWeight.Bold)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(tr("Đóng", "Close"), fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = if (isOfflineGuest) null else {
      {
        TextButton(
          onClick = onSignOut,
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("dialog_sign_out_btn")
        ) {
          Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(tr("Đăng xuất", "Sign Out"), fontWeight = FontWeight.Bold)
        }
      }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftSurveyApp(
  licenseBadgeLabel: String = "",
  onOpenLicenseInfo: (() -> Unit)? = null,
  onOpenAdminConsole: (() -> Unit)? = null
) {
  val viewModel: DraftSurveyViewModel = viewModel(
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
        val db = DraftSurveyDatabase.getInstance(app)
        DraftSurveyViewModel(
          repository = SurveyRepository(
            vesselDao = db.vesselDao(),
            surveyDao = db.draftSurveyDao(),
            maxLoadDao = db.maxLoadDao(),
            folderDao = db.surveyFolderDao(),
            trimmingProjectDao = db.trimmingProjectDao(),
            ventilationLogDao = db.ventilationLogDao(),
            averageTableDao = db.averageTableDao(),
            bunkerVoyageDao = db.bunkerVoyageDao(),
            airDraftRunDao = db.airDraftRunDao(),
            airDraftVesselConfigDao = db.airDraftVesselConfigDao()
          ),
          themeStore = ThemePreferenceStore(app)
        )
      }
    }
  )

  val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
  val language by viewModel.language.collectAsStateWithLifecycle()
  val orderedDirectoryModules by viewModel.directoryModulesOrder.collectAsStateWithLifecycle()
  val vesselsState by viewModel.vesselsState.collectAsStateWithLifecycle()
  val surveysState by viewModel.surveysState.collectAsStateWithLifecycle()
  val folders by viewModel.foldersState.collectAsStateWithLifecycle()
  val maxLoadState by viewModel.maxLoadState.collectAsStateWithLifecycle()
  val trimmingProjects by viewModel.trimmingProjectsState.collectAsStateWithLifecycle()
  val ventilationLogs by viewModel.ventilationLogsState.collectAsStateWithLifecycle()
  val averageTables by viewModel.averageTablesState.collectAsStateWithLifecycle()
  val bunkerVoyages by viewModel.bunkerVoyagesState.collectAsStateWithLifecycle()
  val airDraftRuns by viewModel.airDraftRunsState.collectAsStateWithLifecycle()
  val airDraftVesselHeights by viewModel.airDraftVesselHeightsState.collectAsStateWithLifecycle()
  val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
  val screenStack by viewModel.screenStack.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
  val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

  val isDarkTheme = when (themeMode) {
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
  }

  val snackbarHostState = remember { SnackbarHostState() }
  var showThemeMenu by remember { mutableStateOf(false) }
  var showLanguageMenu by remember { mutableStateOf(false) }
  var showQuickSurveyVesselDialog by remember { mutableStateOf(false) }

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val coroutineScope = rememberCoroutineScope()

  LaunchedEffect(bannerMessage) {
    val msg = bannerMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearBanner()
    }
  }

  val currentScreen = screenStack.lastOrNull() ?: AppScreen.Home
  val activeDrawerModule = (currentScreen as? AppScreen.DirectoryModuleView)?.module
    ?: if (currentScreen is AppScreen.TrimmingWorkspace) DirectoryModule.TRIM else null
  val drawerGesturesEnabled = currentScreen is AppScreen.Home || currentScreen is AppScreen.DirectoryModuleView

  val vesselsList = remember(vesselsState) {
    (vesselsState as? UiState.Success)?.data ?: emptyList()
  }
  val surveysList = remember(surveysState) {
    (surveysState as? UiState.Success)?.data ?: emptyList()
  }
  val maxLoadList = remember(maxLoadState) {
    (maxLoadState as? UiState.Success)?.data ?: emptyList()
  }

  val startSurveyWithVessel: (Vessel, String) -> Unit = { vessel, preselectedFolderId ->
    val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
    val count = surveysList.size
    val newSurvey = DraftSurvey(
      vesselId = vessel.id,
      vesselName = vessel.name,
      imoNumber = vessel.imoNumber,
      folderId = preselectedFolderId.ifBlank { SurveyFolder.vesselFolderId(vessel.id) },
      surveyNumber = "DS-${SimpleDateFormat("yyyy", Locale.getDefault()).format(Date())}-${(count + 1).toString().padStart(3, '0')}",
      initialStage = DraftStageData(
        surveyTimeText = nowStr,
        waterDensity = vessel.stdDensity
      ),
      intermediateStage = DraftStageData(
        waterDensity = vessel.stdDensity
      ),
      finalStage = DraftStageData(
        waterDensity = vessel.stdDensity
      )
    )
    viewModel.navigateTo(AppScreen.SurveyWorkspace(newSurvey, vessel))
  }

  CompositionLocalProvider(LocalAppLanguage provides language) {
    DraftSurveyTheme(darkTheme = isDarkTheme) {
      ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerGesturesEnabled,
        drawerContent = {
          DirectoryDrawerSheetContent(
            activeModule = activeDrawerModule,
            orderedModules = orderedDirectoryModules,
            onNavigateHome = {
              coroutineScope.launch { drawerState.close() }
              viewModel.switchDirectoryModuleFromDrawer(null)
            },
            onSelectModule = { module ->
              coroutineScope.launch { drawerState.close() }
              viewModel.switchDirectoryModuleFromDrawer(module)
            },
            onCreateSampleVessel = {
              coroutineScope.launch { drawerState.close() }
              viewModel.createPresetSupramaxVessel()
            },
            licenseBadgeLabel = licenseBadgeLabel,
            onOpenAdminConsole = onOpenAdminConsole?.let { openAdmin ->
              {
                coroutineScope.launch { drawerState.close() }
                openAdmin()
              }
            },
            onOpenLicenseInfo = onOpenLicenseInfo?.let { openInfo ->
              {
                coroutineScope.launch { drawerState.close() }
                openInfo()
              }
            }
          )
        }
      ) {
        Scaffold(
          modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
          contentWindowInsets = WindowInsets.navigationBars,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          topBar = {
            if (currentScreen is AppScreen.DirectoryModuleView) {
              val mod = currentScreen.module
              TopAppBar(
                navigationIcon = {
                  IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.testTag("module_back_to_directory")
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                      contentDescription = tr("Về thư mục chính", "Back to Directory")
                    )
                  }
                },
                title = {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    DirectoryModuleBadgeIcon(
                      module = mod,
                      badgeSize = 28.dp,
                      cornerRadius = 8.dp
                    )
                    Text(
                      text = tr(mod.barTitleVi, mod.barTitleEn),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold
                    )
                  }
                },
                actions = {
                  IconButton(
                    onClick = { coroutineScope.launch { drawerState.open() } },
                    modifier = Modifier.testTag("module_drawer_button")
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Menu,
                      contentDescription = tr("Mở menu thư mục", "Open directory menu")
                    )
                  }

                  Box {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = MaterialTheme.colorScheme.secondaryContainer,
                      modifier = Modifier.padding(end = 2.dp)
                    ) {
                      TextButton(
                        onClick = { showLanguageMenu = true },
                        modifier = Modifier.testTag("language_menu_button")
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Language,
                          contentDescription = tr("Chọn ngôn ngữ", "Select language"),
                          tint = MaterialTheme.colorScheme.onSecondaryContainer,
                          modifier = Modifier.size(16.dp)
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
                      expanded = showLanguageMenu,
                      onDismissRequest = { showLanguageMenu = false }
                    ) {
                      DropdownMenuItem(
                        text = { Text("Tiếng Việt (VI)") },
                        trailingIcon = {
                          if (language == AppLanguage.VIETNAMESE) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                          }
                        },
                        onClick = {
                          viewModel.setLanguage(AppLanguage.VIETNAMESE)
                          showLanguageMenu = false
                        },
                        modifier = Modifier.testTag("lang_vi_item")
                      )
                      DropdownMenuItem(
                        text = { Text("English (EN)") },
                        trailingIcon = {
                          if (language == AppLanguage.ENGLISH) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                          }
                        },
                        onClick = {
                          viewModel.setLanguage(AppLanguage.ENGLISH)
                          showLanguageMenu = false
                        },
                        modifier = Modifier.testTag("lang_en_item")
                      )
                    }
                  }

                  Box {
                    IconButton(
                      onClick = { showThemeMenu = true },
                      modifier = Modifier.testTag("theme_menu_button")
                    ) {
                      Icon(
                        imageVector = when (themeMode) {
                          AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                          AppThemeMode.LIGHT -> Icons.Filled.LightMode
                          AppThemeMode.DARK -> Icons.Filled.DarkMode
                        },
                        contentDescription = tr("Chế độ sáng / tối", "Light / Dark mode")
                      )
                    }
                    DropdownMenu(
                      expanded = showThemeMenu,
                      onDismissRequest = { showThemeMenu = false }
                    ) {
                      DropdownMenuItem(
                        text = { Text(tr("Giao diện Sáng", "Light Theme")) },
                        leadingIcon = { Icon(Icons.Filled.LightMode, contentDescription = null) },
                        trailingIcon = {
                          if (themeMode == AppThemeMode.LIGHT) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                          }
                        },
                        onClick = {
                          viewModel.setThemeMode(AppThemeMode.LIGHT)
                          showThemeMenu = false
                        },
                        modifier = Modifier.testTag("theme_light_item")
                      )
                      DropdownMenuItem(
                        text = { Text(tr("Giao diện Tối", "Dark Theme")) },
                        leadingIcon = { Icon(Icons.Filled.DarkMode, contentDescription = null) },
                        trailingIcon = {
                          if (themeMode == AppThemeMode.DARK) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                          }
                        },
                        onClick = {
                          viewModel.setThemeMode(AppThemeMode.DARK)
                          showThemeMenu = false
                        },
                        modifier = Modifier.testTag("theme_dark_item")
                      )
                      DropdownMenuItem(
                        text = { Text(tr("Theo hệ thống", "System Default")) },
                        leadingIcon = { Icon(Icons.Filled.BrightnessAuto, contentDescription = null) },
                        trailingIcon = {
                          if (themeMode == AppThemeMode.SYSTEM) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                          }
                        },
                        onClick = {
                          viewModel.setThemeMode(AppThemeMode.SYSTEM)
                          showThemeMenu = false
                        },
                        modifier = Modifier.testTag("theme_system_item")
                      )
                    }
                  }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
              )
            }
          }
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
          ) {
            when (currentScreen) {
              is AppScreen.Home -> {
                DirectoryHomeScreen(
                  vesselCount = vesselsList.size,
                  surveyCount = surveysList.size,
                  maxLoadCount = maxLoadList.size,
                  trimmingCount = trimmingProjects.size,
                  averageCount = averageTables.size,
                  bunkerCount = bunkerVoyages.size,
                  airDraftCount = airDraftRuns.size,
                  orderedModules = orderedDirectoryModules,
                  language = language,
                  themeMode = themeMode,
                  onSelectLanguage = { viewModel.setLanguage(it) },
                  onSelectThemeMode = { viewModel.setThemeMode(it) },
                  onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                  onSelectModule = { module -> viewModel.openDirectoryModule(module) },
                  onUpdateModuleOrder = { updated -> viewModel.updateDirectoryModulesOrder(updated) },
                  onResetModuleOrder = { viewModel.resetDirectoryModulesOrder() },
                  onQuickStartSurvey = {
                    when {
                      vesselsList.size == 1 -> startSurveyWithVessel(vesselsList.first(), "")
                      else -> showQuickSurveyVesselDialog = true
                    }
                  },
                  onShowMessage = { msg -> viewModel.showMessage(msg) },
                  licenseBadgeLabel = licenseBadgeLabel,
                  onOpenLicenseInfo = onOpenLicenseInfo,
                  onOpenAdminConsole = onOpenAdminConsole
                )
              }

              is AppScreen.DirectoryModuleView -> {
                BackHandler { viewModel.navigateBack() }
                when (currentScreen.module) {
                  DirectoryModule.DRAFT_SURVEY -> {
                    SurveyListScreen(
                      surveysState = surveysState,
                      vesselsState = vesselsState,
                      folders = folders,
                      onOpenSurveyWorkspace = { survey, vessel ->
                        viewModel.navigateTo(AppScreen.SurveyWorkspace(survey, vessel))
                      },
                      onOpenSurveyReport = { surveyId ->
                        viewModel.navigateTo(AppScreen.SurveyReport(surveyId))
                      },
                      onCreateNewSurveyWithVessel = { vessel, preselectedFolderId ->
                        startSurveyWithVessel(vessel, preselectedFolderId)
                      },
                      onCreateFirstVessel = {
                        viewModel.navigateTo(AppScreen.VesselEditor(null))
                      },
                      onCreateSampleVessel = {
                        viewModel.createPresetSupramaxVessel()
                      },
                      onDeleteSurvey = { surveyId ->
                        viewModel.deleteSurvey(surveyId)
                      },
                      onSaveFolder = { folder ->
                        viewModel.saveFolder(folder)
                      },
                      onDeleteFolder = { folderId ->
                        viewModel.deleteFolder(folderId)
                      },
                      onUpdateSurveyMeta = { updatedSurvey ->
                        viewModel.saveSurvey(updatedSurvey)
                      }
                    )
                  }

                  DirectoryModule.VESSEL_DATA -> {
                    VesselListScreen(
                      vesselsState = vesselsState,
                      onCreateVessel = {
                        viewModel.navigateTo(AppScreen.VesselEditor(null))
                      },
                      onCreateSampleVessel = {
                        viewModel.createPresetSupramaxVessel()
                      },
                      onEditVessel = { vessel ->
                        viewModel.navigateTo(AppScreen.VesselEditor(vessel))
                      },
                      onDeleteVessel = { vesselId ->
                        viewModel.deleteVessel(vesselId)
                      },
                      onStartSurveyWithVessel = { vessel ->
                        startSurveyWithVessel(vessel, "")
                      },
                      onImportVessels = { imported ->
                        viewModel.importVessels(imported)
                      },
                      onShowMessage = { msg ->
                        viewModel.showMessage(msg)
                      }
                    )
                  }

                  DirectoryModule.DRAFT_CHANGE -> {
                    DraftChangeDirectoryScreen(
                      vessels = vesselsList,
                      surveys = surveysList,
                      onCreatePresetVessel = { viewModel.createPresetSupramaxVessel() },
                      onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                  }

                  DirectoryModule.TRIM -> {
                    TrimmingWorkspaceScreen(
                      initialProject = null,
                      vessels = vesselsList,
                      surveys = surveysList,
                      savedProjects = trimmingProjects,
                      onSaveProject = { proj, onSaved -> viewModel.saveTrimmingProject(proj, onSaved) },
                      onDeleteProject = { id -> viewModel.deleteTrimmingProject(id) },
                      onUpdateVessel = { updated -> viewModel.saveVessel(updated) },
                      onEditVesselData = { v -> viewModel.navigateTo(AppScreen.VesselEditor(v)) },
                      onShowMessage = { msg -> viewModel.showMessage(msg) },
                      onBack = { viewModel.navigateBack() }
                    )
                  }

                  DirectoryModule.BY_HOLD -> {
                    MaxLoadListScreen(
                      maxLoadState = maxLoadState,
                      vesselsState = vesselsState,
                      onOpenMaxLoad = { calc, vessel ->
                        viewModel.navigateTo(AppScreen.MaxLoadWorkspace(calc, vessel))
                      },
                      onCreateWithVessel = { vessel ->
                        val hasSummer = vessel.seasonalDrafts.summer > 0.0
                        val newCalc = MaxLoadCalculation(
                          vesselId = vessel.id,
                          vesselName = vessel.name,
                          lightShip = vessel.lightShip,
                          waterDensity = vessel.stdDensity,
                          maxLimitDraft = if (hasSummer) vessel.seasonalDrafts.summer else (vessel.sortedRows().lastOrNull()?.draft?.coerceAtMost(9.0) ?: 9.0),
                          draftMode = if (hasSummer) MaxLoadDraftMode.SEASONAL.code else MaxLoadDraftMode.CUSTOM.code,
                          selectedSeason = LoadLineSeason.SUMMER.code,
                          seasonalDrafts = vessel.seasonalDrafts,
                        )
                        viewModel.navigateTo(AppScreen.MaxLoadWorkspace(newCalc, vessel))
                      },
                      onCreateMpFortunePreset = {
                        viewModel.createPresetMpFortuneVessel { createdVessel ->
                          val presetCalc = MaxLoadCalculation(
                            vesselId = createdVessel.id,
                            vesselName = createdVessel.name,
                            cargoName = "COAL",
                            stowageFactor = 1.20,
                            loadPortZone = "SUMMER",
                            disportZone = "SUMMER",
                            limitingPoint = 9.30,
                            waterDensity = 1.025,
                            maxLimitDraft = 9.000,
                            draftMode = MaxLoadDraftMode.CUSTOM.code,
                            selectedSeason = LoadLineSeason.SUMMER.code,
                            seasonalDrafts = createdVessel.seasonalDrafts,
                            sagAllowance = 0.000,
                            lightShip = 6443.0,
                            ballast = 150.0,
                            freshWater = 150.0,
                            fuelOil = 632.5,
                            dieselOil = 70.0,
                            constant = 350.0,
                            hoggingSaggingMt = 0.0,
                            otherOrConsumption = 0.0,
                            postConsumption = 0.0,
                            cargoDeclaredToLoad = 23700.0,
                            chartererNomination = 26000.0,
                            molooPercent = 10.0
                          )
                          viewModel.navigateTo(AppScreen.MaxLoadWorkspace(presetCalc, createdVessel))
                        }
                      },
                      onCreateFirstVessel = {
                        viewModel.navigateTo(AppScreen.VesselEditor(null))
                      },
                      onRenameCalculation = { calc, newName ->
                        viewModel.saveMaxLoadCalculation(calc.copy(fileName = newName))
                      },
                      onDeleteCalculation = { id ->
                        viewModel.deleteMaxLoadCalculation(id)
                      },
                      onOpenHoldTrimming = {
                        viewModel.navigateTo(AppScreen.TrimmingWorkspace(null))
                      }
                    )
                  }

                  DirectoryModule.LOAD_LINE -> {
                    LoadLineScreen()
                  }

                  DirectoryModule.UNIT_CONVERTER -> {
                    val quickCargoRefs = remember(maxLoadState, surveysState, language) {
                      val fromMaxLoad = maxLoadList
                        .filter { it.maxLoadableResult > 0.0 }
                        .take(3)
                        .map { QuickCargoReference(it.displayFileName, it.maxLoadableResult) }
                      val fromSurveys = surveysList
                        .filter { it.hasFinalStage && it.cargoWeight > 0.0 }
                        .take(3)
                        .map { QuickCargoReference("${str(language, "Giám định", "Survey")}: ${it.displayTitle}", it.cargoWeight) }
                      fromMaxLoad + fromSurveys
                    }
                    UnitConverterScreen(
                      quickCargoReferences = quickCargoRefs,
                      showToolModeSwitcher = false,
                      onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                  }

                  DirectoryModule.CHECK_LIST_OTHER_DRAFT -> {
                    CheckListAndOtherDraftScreen(
                      vessels = vesselsList,
                      surveys = surveysList,
                      onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                  }

                  DirectoryModule.INTERPOLATION -> {
                    InterpolationScreen(
                      onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                  }

                  DirectoryModule.IMSBC_CODE -> {
                    ImsbcLookupScreen(
                      onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                  }

                  DirectoryModule.DEW_POINT -> {
                    DewPointScreen(
                      vessels = vesselsList,
                      savedLogs = ventilationLogs,
                      onSaveLog = { record -> viewModel.saveVentilationLog(record) },
                      onDeleteLog = { id -> viewModel.deleteVentilationLog(id) },
                      onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                  }

                  DirectoryModule.AVERAGE_CALC -> {
                    AverageCalculatorScreen(
                      savedRecords = averageTables,
                      onSaveRecord = { rec -> viewModel.saveAverageTable(rec) },
                      onDeleteRecord = { id -> viewModel.deleteAverageTable(id) },
                      onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                  }

                  DirectoryModule.BUNKER_CALCULATE -> {
                    BunkerCalculatorScreen(
                      savedVoyages = bunkerVoyages,
                      onSaveVoyage = { plan -> viewModel.saveBunkerVoyage(plan) },
                      onDeleteVoyage = { id -> viewModel.deleteBunkerVoyage(id) },
                      onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                  }

                  DirectoryModule.AIR_DRAFT_CALCULATE -> {
                    AirDraftCalculatorScreen(
                      vessels = vesselsList,
                      surveys = surveysList,
                      savedRuns = airDraftRuns,
                      vesselHeightsMap = airDraftVesselHeights,
                      onSaveVesselHeights = { cfg -> viewModel.saveAirDraftVesselHeights(cfg) },
                      onSaveRun = { run, onSaved -> viewModel.saveAirDraftRun(run, onSaved) },
                      onDeleteRun = { id -> viewModel.deleteAirDraftRun(id) },
                      onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                  }
                }
              }

                is AppScreen.VesselEditor -> {
                  VesselEditorScreen(
                    initialVessel = currentScreen.vessel,
                    isSaving = isSaving,
                    onSave = { vessel ->
                      viewModel.saveVessel(vessel) {
                        viewModel.navigateBack()
                      }
                    },
                    onBack = { viewModel.navigateBack() },
                    onShowMessage = { msg -> viewModel.showMessage(msg) }
                  )
                }

                is AppScreen.SurveyWorkspace -> {
                  val liveVessel = vesselsList.firstOrNull { it.id == currentScreen.vessel.id } ?: currentScreen.vessel
                  SurveyWorkspaceScreen(
                    initialSurvey = currentScreen.survey,
                    vessel = liveVessel,
                    folders = folders,
                    isSaving = isSaving,
                    onSaveSurvey = { updatedSurvey, openReportAfter ->
                      viewModel.saveSurvey(updatedSurvey) { savedId ->
                        if (openReportAfter) {
                          viewModel.popToHome()
                          viewModel.navigateTo(AppScreen.SurveyReport(savedId))
                        } else {
                          viewModel.popToHome()
                        }
                      }
                    },
                    onBack = { viewModel.navigateBack() }
                  )
                }

                is AppScreen.MaxLoadWorkspace -> {
                  MaxLoadWorkspaceScreen(
                    initialCalc = currentScreen.calculation,
                    vessel = currentScreen.vessel,
                    isSaving = isSaving,
                    onSave = { updatedCalc ->
                      viewModel.saveMaxLoadCalculation(updatedCalc) {
                        viewModel.popToHome()
                      }
                    },
                    onUpdateVesselHolds = { updatedVessel ->
                      viewModel.saveVessel(updatedVessel)
                    },
                    onOpenTrimmingWithHolds = { trimmingProject ->
                      viewModel.navigateTo(AppScreen.TrimmingWorkspace(trimmingProject))
                    },
                    onBack = { viewModel.navigateBack() }
                  )
                }

                is AppScreen.TrimmingWorkspace -> {
                  val vessels = (vesselsState as? UiState.Success)?.data ?: emptyList()
                  val surveys = (surveysState as? UiState.Success)?.data ?: emptyList()
                  TrimmingWorkspaceScreen(
                    initialProject = currentScreen.project,
                    vessels = vessels,
                    surveys = surveys,
                    savedProjects = trimmingProjects,
                    onSaveProject = { proj, onSaved -> viewModel.saveTrimmingProject(proj, onSaved) },
                    onDeleteProject = { id -> viewModel.deleteTrimmingProject(id) },
                    onUpdateVessel = { updated -> viewModel.saveVessel(updated) },
                    onEditVesselData = { v -> viewModel.navigateTo(AppScreen.VesselEditor(v)) },
                    onShowMessage = { msg -> viewModel.showMessage(msg) },
                    onBack = { viewModel.navigateBack() }
                  )
                }

                is AppScreen.SurveyReport -> {
                  val surveys = (surveysState as? UiState.Success)?.data ?: emptyList()
                  val vessels = (vesselsState as? UiState.Success)?.data ?: emptyList()
                  val survey = surveys.firstOrNull { it.id == currentScreen.surveyId }
                  val vessel = survey?.let { s -> vessels.firstOrNull { it.id == s.vesselId } }
                  if (survey != null && vessel != null) {
                    SurveyReportScreen(
                      survey = survey,
                      vessel = vessel,
                      onEditSurvey = {
                        viewModel.navigateBack()
                        viewModel.navigateTo(AppScreen.SurveyWorkspace(survey, vessel))
                      },
                      onRenameSurvey = { newName ->
                        viewModel.saveSurvey(survey.copy(fileName = newName))
                      },
                      onBack = { viewModel.navigateBack() }
                    )
                  } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                      Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                      ) {
                        Text(tr("Không tìm thấy hồ sơ giám định hoặc tàu liên kết.", "Survey or linked vessel not found."))
                        Button(onClick = { viewModel.popToHome() }) {
                          Text(tr("Về trang chính", "Back to Home"))
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

      if (showQuickSurveyVesselDialog) {
        AlertDialog(
          onDismissRequest = { showQuickSurveyVesselDialog = false },
          title = { Text(tr("Chọn tàu để Giám Định Mớn Nước", "Select Vessel for Draft Survey")) },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              if (vesselsList.isEmpty()) {
                Text(
                  text = tr(
                    "Chưa có tàu nào trong danh bạ. Bạn có thể nạp nhanh tàu mẫu Supramax hoặc tạo tàu mới.",
                    "No vessels saved yet. Load a sample Supramax vessel or create a new one."
                  ),
                  style = MaterialTheme.typography.bodySmall
                )
              } else {
                vesselsList.forEach { vessel ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable {
                        showQuickSurveyVesselDialog = false
                        startSurveyWithVessel(vessel, "")
                      }
                  ) {
                    Row(
                      modifier = Modifier.padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      Icon(Icons.Filled.DirectionsBoat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      Column {
                        Text(vessel.name, fontWeight = FontWeight.Bold)
                        Text(
                          text = "LBP ${"%.1f".format(vessel.lbp)} m • ${vessel.hydrostaticRows.size} rows",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                    }
                  }
                }
              }
            }
          },
          confirmButton = {
            if (vesselsList.isEmpty()) {
              Button(
                onClick = {
                  showQuickSurveyVesselDialog = false
                  viewModel.createPresetSupramaxVessel()
                }
              ) {
                Text(tr("Nạp tàu mẫu Supramax", "Load Sample Supramax"))
              }
            } else {
              TextButton(onClick = { showQuickSurveyVesselDialog = false }) {
                Text(tr("Đóng", "Close"))
              }
            }
          },
          dismissButton = {
            TextButton(
              onClick = {
                showQuickSurveyVesselDialog = false
                viewModel.navigateTo(AppScreen.VesselEditor(null))
              }
            ) {
              Text(tr("Tạo tàu mới", "New Vessel"))
            }
          }
        )
      }
    }
  }
}
