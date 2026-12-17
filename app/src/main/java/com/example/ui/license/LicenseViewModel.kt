package com.example.ui.license

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.DeviceIdProvider
import com.example.data.firebase.LicenseRepository
import com.example.data.firebase.LocalOfflineTrialInfo
import com.example.data.firebase.TrialEligibility
import com.example.domain.LicenseEngine
import com.example.model.FirestoreLicenseKey
import com.example.model.FirestoreLicenseRequest
import com.example.model.LicenseGateState
import com.example.model.LicenseLockReason
import com.example.model.LicensePlanType
import com.example.model.LicenseStatus
import com.example.ui.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class LicenseViewModel(
  private val repository: LicenseRepository,
  private val deviceIdProvider: DeviceIdProvider,
  private val currentUserId: String,
  private val currentUserEmail: String,
  private val isEmailVerified: Boolean,
  private val displayName: String
) : ViewModel() {

  val isAdmin: Boolean = LicenseEngine.isAdminEmail(currentUserEmail, isEmailVerified)

  private val _deviceIdFlow = MutableStateFlow<String?>(null)
  val deviceIdFlow: StateFlow<String?> = _deviceIdFlow.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val _lastIssuedKey = MutableStateFlow<FirestoreLicenseKey?>(null)
  val lastIssuedKey: StateFlow<FirestoreLicenseKey?> = _lastIssuedKey.asStateFlow()

  private val _refreshTick = MutableStateFlow(0)

  init {
    viewModelScope.launch {
      _deviceIdFlow.value = deviceIdProvider.getOrCreateDeviceId()
      deviceIdProvider.readLocalOfflineTrial()
    }
  }

  fun retryLicenseCheck() {
    _refreshTick.value += 1
  }

  val myRequestsState: StateFlow<List<FirestoreLicenseRequest>> = repository.observeUserOwnRequests(currentUserId)
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      Log.w(TAG, "Error observing user license requests", firestoreError ?: error)
      emit(emptyList())
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList()
    )

  val gateState: StateFlow<LicenseGateState> = combine(_deviceIdFlow, _refreshTick) { deviceId, _ ->
    deviceId
  }
    .flatMapLatest { deviceId ->
      if (deviceId == null) {
        flowOf(LicenseGateState.Loading)
      } else if (isAdmin) {
        flowOf(LicenseGateState.AdminAccess(adminEmail = currentUserEmail, deviceId = deviceId))
      } else {
        observeRegularUserGate(deviceId)
      }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = LicenseGateState.Loading
    )

  private fun observeRegularUserGate(deviceId: String): Flow<LicenseGateState> {
    val activeLicenseFlow: Flow<FirestoreLicenseKey?> = combine(
      repository.observeDeviceActivation(currentUserId, deviceId),
      repository.observeUserClaimedLicenses(currentUserId)
    ) { activation, claimedList ->
      val keyFromActivation = activation?.licenseKeyCode?.takeIf { it.isNotBlank() }
      val keyFromClaimed = claimedList
        .firstOrNull { it.boundDeviceId.equals(deviceId, ignoreCase = true) }
        ?.resolvedKeyCode
      keyFromActivation ?: keyFromClaimed
    }.flatMapLatest { resolvedKeyCode ->
      if (resolvedKeyCode.isNullOrBlank()) {
        flowOf(null)
      } else {
        repository.observeLicenseByCode(resolvedKeyCode)
      }
    }

    val safeTrialEligibilityFlow: Flow<TrialEligibility> = repository
      .observeTrialEligibility(currentUserId, deviceId)
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) throw error
        Log.w(TAG, "Offline fallback for trial eligibility", firestoreError ?: error)
        emit(TrialEligibility(isEligible = true, reasonMessage = null))
      }

    val localTrialFlow: Flow<LocalOfflineTrialInfo> = deviceIdProvider.observeLocalOfflineTrial()

    return combine(
      activeLicenseFlow,
      myRequestsState,
      safeTrialEligibilityFlow,
      localTrialFlow
    ) { license, requests, trialEligibility, localTrial ->
      val now = System.currentTimeMillis()
      val latestReq = requests.firstOrNull { it.deviceId.equals(deviceId, ignoreCase = true) }
        ?: requests.firstOrNull()
      val eval = LicenseEngine.evaluateLicenseAccess(
        license = license,
        currentDeviceId = deviceId,
        userEmail = currentUserEmail,
        nowMillis = now
      )
      if (eval.isValid && license != null) {
        deviceIdProvider.cacheVerifiedLicense(currentUserId, deviceId, license)
        LicenseGateState.Active(
          license = license,
          deviceId = deviceId,
          remainingDays = eval.remainingDays,
          fromOfflineCache = false
        )
      } else if (eval.lockReason == LicenseLockReason.REVOKED) {
        deviceIdProvider.clearCachedLicense(currentUserId, deviceId)
        LicenseGateState.Locked(
          reason = LicenseLockReason.REVOKED,
          deviceId = deviceId,
          userEmail = currentUserEmail,
          license = license,
          latestRequest = latestReq,
          trialAvailable = false,
          trialUsedReason = trialEligibility.reasonMessage
        )
      } else if (localTrial.isActive && !localTrial.isClockTampered && now < localTrial.expiresAtMillis) {
        val localLicense = LicenseEngine.buildLocalOfflineTrialLicense(
          deviceId = deviceId,
          userEmail = "",
          startedAtMillis = localTrial.startedAtMillis,
          expiresAtMillis = localTrial.expiresAtMillis
        )
        LicenseGateState.Active(
          license = localLicense,
          deviceId = deviceId,
          remainingDays = localTrial.remainingDays,
          fromOfflineCache = true
        )
      } else {
        if (license != null && (
            eval.lockReason == LicenseLockReason.EXPIRED ||
              eval.lockReason == LicenseLockReason.TRIAL_EXPIRED ||
              eval.lockReason == LicenseLockReason.WRONG_DEVICE
          )
        ) {
          deviceIdProvider.clearCachedLicense(currentUserId, deviceId)
        }
        val effectiveReason = when {
          localTrial.consumed && localTrial.isExpired -> LicenseLockReason.TRIAL_EXPIRED
          else -> eval.lockReason ?: LicenseLockReason.NO_LICENSE
        }
        val canOfferTrial = trialEligibility.isEligible &&
          !localTrial.consumed &&
          effectiveReason != LicenseLockReason.REVOKED
        val usedReason = when {
          localTrial.consumed && localTrial.isExpired ->
            "Thiết bị này đã sử dụng hết 15 ngày dùng thử miễn phí."
          else -> trialEligibility.reasonMessage
        }
        LicenseGateState.Locked(
          reason = effectiveReason,
          deviceId = deviceId,
          userEmail = currentUserEmail,
          license = license,
          latestRequest = latestReq,
          trialAvailable = canOfferTrial,
          trialUsedReason = usedReason
        )
      }
    }.catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing license gate", rootError)

      val now = System.currentTimeMillis()
      val cached = deviceIdProvider.readCachedLicense(currentUserId, deviceId)
      val cachedEval = LicenseEngine.evaluateLicenseAccess(
        license = cached,
        currentDeviceId = deviceId,
        userEmail = currentUserEmail,
        nowMillis = now
      )
      val localTrial = deviceIdProvider.readLocalOfflineTrial(now)
      val notPermissionDenied = firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED

      when {
        cached != null && cachedEval.isValid && notPermissionDenied -> {
          emit(
            LicenseGateState.Active(
              license = cached,
              deviceId = deviceId,
              remainingDays = cachedEval.remainingDays,
              fromOfflineCache = true
            )
          )
        }
        localTrial.isActive && notPermissionDenied -> {
          val localLicense = LicenseEngine.buildLocalOfflineTrialLicense(
            deviceId = deviceId,
            userEmail = "",
            startedAtMillis = localTrial.startedAtMillis,
            expiresAtMillis = localTrial.expiresAtMillis
          )
          emit(
            LicenseGateState.Active(
              license = localLicense,
              deviceId = deviceId,
              remainingDays = localTrial.remainingDays,
              fromOfflineCache = true
            )
          )
        }
        else -> {
          emit(
            LicenseGateState.Error(
              message = rootError.localizedMessage ?: "Không thể kiểm tra bản quyền lúc này.",
              deviceId = deviceId,
              userEmail = currentUserEmail
            )
          )
        }
      }
    }
  }

  val adminLicensesState: StateFlow<UiState<List<FirestoreLicenseKey>>> = if (isAdmin) {
    repository.observeAllLicensesForAdmin(currentUserId)
      .map<List<FirestoreLicenseKey>, UiState<List<FirestoreLicenseKey>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Admin licenses observation error", rootError)
        emit(UiState.Error(rootError.message ?: "Không thể tải danh sách key"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
      )
  } else {
    MutableStateFlow(UiState.Success(emptyList()))
  }

  val adminRequestsState: StateFlow<UiState<List<FirestoreLicenseRequest>>> = if (isAdmin) {
    repository.observeAllRequestsForAdmin(currentUserId)
      .map<List<FirestoreLicenseRequest>, UiState<List<FirestoreLicenseRequest>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Admin requests observation error", rootError)
        emit(UiState.Error(rootError.message ?: "Không thể tải danh sách yêu cầu"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
      )
  } else {
    MutableStateFlow(UiState.Success(emptyList()))
  }

  fun activateLicenseKey(rawKeyCode: String) {
    val deviceId = _deviceIdFlow.value ?: return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.redeemLicenseKey(rawKeyCode, deviceId)
      _isBusy.value = false
      res.onSuccess { activated ->
        deviceIdProvider.cacheVerifiedLicense(currentUserId, deviceId, activated)
        val planLabel = activated.planEnum.labelVi
        _feedbackMessage.value = "Kích hoạt thành công gói $planLabel cho máy $deviceId!"
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Không thể kích hoạt mã key."
      }
    }
  }

  fun startFreeTrial15Days() {
    val deviceId = _deviceIdFlow.value ?: return
    viewModelScope.launch {
      _isBusy.value = true
      val localRes = deviceIdProvider.startLocalOfflineTrial()
      if (localRes.isFailure) {
        _isBusy.value = false
        _feedbackMessage.value = localRes.exceptionOrNull()?.localizedMessage
          ?: "Thiết bị này đã sử dụng hết lượt dùng thử 15 ngày."
        return@launch
      }

      // Immediately unlock locally (offline-first, no Admin approval needed).
      // Best-effort sync to Firestore when online without blocking or failing offline usage.
      val cloudRes = runCatching { repository.startFreeTrial15Days(deviceId) }.getOrNull()
      cloudRes?.onSuccess { trialLicense ->
        deviceIdProvider.cacheVerifiedLicense(currentUserId, deviceId, trialLicense)
      }
      _isBusy.value = false
      _feedbackMessage.value = "Đã kích hoạt dùng thử miễn phí 15 ngày (Dùng Offline) cho máy $deviceId!"
    }
  }

  fun submitRequest(planType: LicensePlanType, note: String) {
    val deviceId = _deviceIdFlow.value ?: return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.submitLicenseRequest(
        deviceId = deviceId,
        planType = planType,
        note = note,
        displayName = displayName
      )
      _isBusy.value = false
      res.onSuccess {
        _feedbackMessage.value = "Đã gửi yêu cầu cấp key (${planType.labelVi}) tới Admin ${LicenseEngine.ADMIN_EMAIL}."
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Không gửi được yêu cầu."
      }
    }
  }

  fun adminIssueKey(
    deviceId: String,
    targetEmail: String,
    planType: LicensePlanType,
    note: String,
    fulfillRequestId: String? = null
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.adminIssueLicenseKey(
        rawDeviceId = deviceId,
        rawTargetEmail = targetEmail,
        planType = planType,
        rawNote = note,
        fulfillRequestId = fulfillRequestId
      )
      _isBusy.value = false
      res.onSuccess { created ->
        _lastIssuedKey.value = created
        _feedbackMessage.value = "Đã tạo key ${created.resolvedKeyCode} (${planType.labelVi}) cho máy ${created.boundDeviceId}"
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Lỗi tạo mã key"
      }
    }
  }

  fun adminToggleRevoke(license: FirestoreLicenseKey) {
    val targetStatus = if (license.statusEnum == LicenseStatus.REVOKED) {
      if (license.claimedByUid.isNotBlank()) LicenseStatus.ACTIVE else LicenseStatus.ISSUED
    } else {
      LicenseStatus.REVOKED
    }
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.adminUpdateLicenseStatus(license.resolvedKeyCode, targetStatus)
      _isBusy.value = false
      res.onSuccess {
        val label = if (targetStatus == LicenseStatus.REVOKED) "Đã thu hồi key" else "Đã mở khóa lại key"
        _feedbackMessage.value = "$label ${license.resolvedKeyCode}"
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Không thể cập nhật trạng thái key"
      }
    }
  }

  fun adminExtendOneYear(license: FirestoreLicenseKey) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.adminExtendLicenseOneYear(license)
      _isBusy.value = false
      res.onSuccess {
        _feedbackMessage.value = "Đã gia hạn thêm 1 năm (365 ngày) cho key ${license.resolvedKeyCode}"
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Không thể gia hạn key"
      }
    }
  }

  fun adminUpgradeLifetime(license: FirestoreLicenseKey) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.adminUpgradeLicenseLifetime(license)
      _isBusy.value = false
      res.onSuccess {
        _feedbackMessage.value = "Đã nâng cấp key ${license.resolvedKeyCode} lên Vĩnh viễn"
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Không thể nâng cấp key"
      }
    }
  }

  fun adminDeleteKey(license: FirestoreLicenseKey) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.adminDeleteLicense(license.resolvedKeyCode)
      _isBusy.value = false
      res.onSuccess {
        if (_lastIssuedKey.value?.resolvedKeyCode == license.resolvedKeyCode) {
          _lastIssuedKey.value = null
        }
        _feedbackMessage.value = "Đã xóa key ${license.resolvedKeyCode}"
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Không thể xóa key"
      }
    }
  }

  fun adminRejectRequest(request: FirestoreLicenseRequest) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.adminRejectRequest(request.id, "Yêu cầu bị từ chối bởi Admin")
      _isBusy.value = false
      res.onSuccess {
        _feedbackMessage.value = "Đã từ chối yêu cầu của ${request.userEmail}"
      }.onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Không thể từ chối yêu cầu"
      }
    }
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun clearLastIssuedKey() {
    _lastIssuedKey.value = null
  }

  private companion object {
    const val TAG = "LicenseVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
