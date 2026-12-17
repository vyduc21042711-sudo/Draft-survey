package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.domain.LicenseEngine
import com.example.model.FirestoreDeviceActivation
import com.example.model.FirestoreLicenseKey
import com.example.model.FirestoreLicenseRequest
import com.example.model.LicensePlanType
import com.example.model.LicenseRequestStatus
import com.example.model.LicenseStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.Locale

data class TrialEligibility(
  val isEligible: Boolean,
  val reasonMessage: String? = null
)

class LicenseRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireSignedInUser(): Triple<String, String, Boolean> {
    val user = auth.currentUser
      ?: throw IllegalStateException("Vui lòng đăng nhập Google trước.")
    val email = user.email?.trim()?.lowercase(Locale.US).orEmpty()
    require(email.isNotEmpty() && user.isEmailVerified) {
      "Tài khoản Google chưa xác thực email hợp lệ."
    }
    return Triple(user.uid, email, LicenseEngine.isAdminEmail(email, user.isEmailVerified))
  }

  fun observeDeviceActivation(userId: String, deviceId: String): Flow<FirestoreDeviceActivation?> = flow {
    if (userId.isBlank() || !LicenseEngine.isValidDeviceId(deviceId)) {
      emit(null)
      return@flow
    }
    val path = "users/$userId/activations/$deviceId"
    emitAll(
      db.collection("users").document(userId)
        .collection("activations").document(deviceId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(
            FirestoreDeviceActivation::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        }
        .catch { error ->
          logFlowErrorIfSignedIn(error, userId, OperationType.GET, path)
          throw error
        }
    )
  }

  fun observeUserClaimedLicenses(userId: String): Flow<List<FirestoreLicenseKey>> = flow {
    if (userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "licenses"
    emitAll(
      db.collection(path)
        .whereEqualTo("claimedByUid", userId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FirestoreLicenseKey::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        }
        .catch { error ->
          logFlowErrorIfSignedIn(error, userId, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeLicenseByCode(keyCode: String): Flow<FirestoreLicenseKey?> = flow {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank() || !LicenseEngine.isValidKeyFormat(keyCode)) {
      emit(null)
      return@flow
    }
    val path = "licenses/$keyCode"
    emitAll(
      db.collection("licenses").document(keyCode)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(
            FirestoreLicenseKey::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        }
        .catch { error ->
          logFlowErrorIfSignedIn(error, uid, OperationType.GET, path)
          throw error
        }
    )
  }

  fun observeUserOwnRequests(userId: String): Flow<List<FirestoreLicenseRequest>> = flow {
    if (userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "license_requests"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", userId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FirestoreLicenseRequest::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowErrorIfSignedIn(error, userId, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeAllLicensesForAdmin(adminUid: String): Flow<List<FirestoreLicenseKey>> = flow {
    if (adminUid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "licenses"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FirestoreLicenseKey::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowErrorIfSignedIn(error, adminUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeTrialEligibility(userId: String, deviceId: String): Flow<TrialEligibility> = flow {
    if (userId.isBlank() || !LicenseEngine.isValidDeviceId(deviceId)) {
      emit(TrialEligibility(isEligible = false))
      return@flow
    }
    val deviceFlow = db.collection("trial_devices").document(deviceId)
      .snapshots()
      .catch { error ->
        logFlowErrorIfSignedIn(error, userId, OperationType.GET, "trial_devices/$deviceId")
        throw error
      }
    val userFlow = db.collection("user_trial_claims").document(userId)
      .snapshots()
      .catch { error ->
        logFlowErrorIfSignedIn(error, userId, OperationType.GET, "user_trial_claims/$userId")
        throw error
      }
    emitAll(
      combine(deviceFlow, userFlow) { deviceSnap, userSnap ->
        when {
          deviceSnap.exists() -> TrialEligibility(
            isEligible = false,
            reasonMessage = "Thiết bị này đã sử dụng lượt dùng thử 15 ngày trước đó."
          )
          userSnap.exists() -> TrialEligibility(
            isEligible = false,
            reasonMessage = "Tài khoản Google này đã sử dụng lượt dùng thử 15 ngày trước đó."
          )
          else -> TrialEligibility(isEligible = true, reasonMessage = null)
        }
      }
    )
  }

  fun observeAllRequestsForAdmin(adminUid: String): Flow<List<FirestoreLicenseRequest>> = flow {
    if (adminUid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "license_requests"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FirestoreLicenseRequest::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logFlowErrorIfSignedIn(error, adminUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  suspend fun startFreeTrial15Days(rawDeviceId: String): Result<FirestoreLicenseKey> {
    var path = "trial_devices"
    return try {
      val (uid, email, _) = requireSignedInUser()
      val deviceId = LicenseEngine.normalizeDeviceIdInput(rawDeviceId)
      require(LicenseEngine.isValidDeviceId(deviceId)) { "ID máy không hợp lệ." }

      val trialKeyCode = LicenseEngine.trialLicenseKeyCode(deviceId)
      val trialDeviceRef = db.collection("trial_devices").document(deviceId)
      val userTrialRef = db.collection("user_trial_claims").document(uid)
      val licenseRef = db.collection("licenses").document(trialKeyCode)
      val activationRef = db.collection("users").document(uid)
        .collection("activations").document(deviceId)

      path = trialDeviceRef.path
      if (trialDeviceRef.get().await().exists()) {
        return Result.failure(IllegalStateException("Thiết bị này đã dùng hết lượt dùng thử 15 ngày."))
      }
      path = userTrialRef.path
      if (userTrialRef.get().await().exists()) {
        return Result.failure(IllegalStateException("Tài khoản Google này đã dùng hết lượt dùng thử 15 ngày."))
      }
      path = licenseRef.path
      if (licenseRef.get().await().exists()) {
        return Result.failure(IllegalStateException("Thiết bị này đã kích hoạt dùng thử trước đó."))
      }

      val existingActivationSnap = activationRef.get().await()
      val expiresAt = Timestamp(Date(System.currentTimeMillis() + LicenseEngine.TRIAL_MILLIS))

      val batch = db.batch()
      batch.set(
        trialDeviceRef,
        mapOf(
          "deviceId" to deviceId,
          "claimedByUid" to uid,
          "licenseKeyCode" to trialKeyCode,
          "createdAt" to FieldValue.serverTimestamp(),
          "expiresAt" to expiresAt
        )
      )
      batch.set(
        userTrialRef,
        mapOf(
          "userId" to uid,
          "userEmail" to email,
          "deviceId" to deviceId,
          "licenseKeyCode" to trialKeyCode,
          "createdAt" to FieldValue.serverTimestamp(),
          "expiresAt" to expiresAt
        )
      )
      batch.set(
        licenseRef,
        mapOf(
          "keyCode" to trialKeyCode,
          "boundDeviceId" to deviceId,
          "targetEmail" to email,
          "planType" to LicensePlanType.TRIAL_15D.name,
          "durationDays" to 15L,
          "status" to LicenseStatus.ACTIVE.name,
          "issuedByUid" to uid,
          "issuedByEmail" to email,
          "claimedByUid" to uid,
          "claimedByEmail" to email,
          "note" to "Dùng thử miễn phí 15 ngày",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
          "claimedAt" to FieldValue.serverTimestamp(),
          "expiresAt" to expiresAt
        )
      )

      if (existingActivationSnap.exists()) {
        batch.update(
          activationRef,
          mapOf(
            "userEmail" to email,
            "licenseKeyCode" to trialKeyCode,
            "planType" to LicensePlanType.TRIAL_15D.name,
            "updatedAt" to FieldValue.serverTimestamp(),
            "expiresAt" to expiresAt
          )
        )
      } else {
        batch.set(
          activationRef,
          mapOf(
            "userId" to uid,
            "userEmail" to email,
            "deviceId" to deviceId,
            "licenseKeyCode" to trialKeyCode,
            "planType" to LicensePlanType.TRIAL_15D.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
            "expiresAt" to expiresAt
          )
        )
      }

      batch.commit().await()

      val freshLicense = licenseRef.get().await().toObject(
        FirestoreLicenseKey::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
      ) ?: FirestoreLicenseKey(
        id = trialKeyCode,
        keyCode = trialKeyCode,
        boundDeviceId = deviceId,
        targetEmail = email,
        planType = LicensePlanType.TRIAL_15D.name,
        durationDays = 15L,
        status = LicenseStatus.ACTIVE.name,
        issuedByUid = uid,
        issuedByEmail = email,
        claimedByUid = uid,
        claimedByEmail = email,
        note = "Dùng thử miễn phí 15 ngày",
        expiresAt = expiresAt
      )
      Result.success(freshLicense)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun redeemLicenseKey(rawKeyCode: String, deviceId: String): Result<FirestoreLicenseKey> {
    val keyCode = LicenseEngine.normalizeKeyInput(rawKeyCode)
    var path = "licenses/$keyCode"
    return try {
      val (uid, email, _) = requireSignedInUser()
      require(LicenseEngine.isValidKeyFormat(keyCode)) {
        "Mã key không đúng định dạng (ví dụ: DS1Y-XXXX-XXXX-XXXX)."
      }
      require(LicenseEngine.isValidDeviceId(deviceId)) {
        "ID máy không hợp lệ."
      }

      val licenseRef = db.collection("licenses").document(keyCode)
      path = licenseRef.path
      val snapshot = licenseRef.get().await()
      if (!snapshot.exists()) {
        return Result.failure(IllegalArgumentException("Không tìm thấy mã key \"$keyCode\"."))
      }

      val license = snapshot.toObject(
        FirestoreLicenseKey::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
      ) ?: return Result.failure(IllegalStateException("Không đọc được dữ liệu mã key."))

      if (license.statusEnum == LicenseStatus.REVOKED) {
        return Result.failure(IllegalStateException("Mã key này đã bị Admin thu hồi."))
      }

      if (!license.boundDeviceId.equals(deviceId, ignoreCase = true)) {
        return Result.failure(
          IllegalStateException("Mã key này chỉ cấp cho ID máy ${license.boundDeviceId}, không khớp máy hiện tại.")
        )
      }

      val targetEmail = license.targetEmail.trim().lowercase(Locale.US)
      if (targetEmail.isNotEmpty() && targetEmail != email) {
        return Result.failure(
          IllegalStateException("Mã key này được gán riêng cho tài khoản $targetEmail.")
        )
      }

      val activationRef = db.collection("users").document(uid)
        .collection("activations").document(deviceId)
      val existingActivationSnap = activationRef.get().await()

      if (license.statusEnum == LicenseStatus.ACTIVE) {
        if (license.claimedByUid != uid) {
          return Result.failure(
            IllegalStateException("Mã key này đã được kích hoạt trên tài khoản Google khác.")
          )
        }
        val eval = LicenseEngine.evaluateLicenseAccess(
          license = license,
          currentDeviceId = deviceId,
          userEmail = email,
          nowMillis = System.currentTimeMillis()
        )
        if (!eval.isValid) {
          return Result.failure(IllegalStateException("Mã key đã hết hạn sử dụng."))
        }
        // Restore device activation pointer on same account + same device
        writeActivationPointerOnly(
          activationRef = activationRef,
          exists = existingActivationSnap.exists(),
          uid = uid,
          email = email,
          deviceId = deviceId,
          keyCode = keyCode,
          planType = license.planEnum,
          expiresAt = license.expiresAt
        )
        return Result.success(license)
      }

      // Transition ISSUED -> ACTIVE atomically via WriteBatch
      val computedExpiresAt = when (license.planEnum) {
        LicensePlanType.ONE_YEAR -> Timestamp(Date(System.currentTimeMillis() + LicenseEngine.ONE_YEAR_MILLIS))
        LicensePlanType.TRIAL_15D -> Timestamp(Date(System.currentTimeMillis() + LicenseEngine.TRIAL_MILLIS))
        LicensePlanType.LIFETIME -> null
      }

      val batch = db.batch()
      val licenseUpdate = buildMap<String, Any> {
        put("status", LicenseStatus.ACTIVE.name)
        put("claimedByUid", uid)
        put("claimedByEmail", email)
        put("claimedAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
        if (computedExpiresAt != null) {
          put("expiresAt", computedExpiresAt)
        }
      }
      batch.update(licenseRef, licenseUpdate)

      if (existingActivationSnap.exists()) {
        val activationUpdate = buildMap<String, Any> {
          put("userEmail", email)
          put("licenseKeyCode", keyCode)
          put("planType", license.planEnum.name)
          put("updatedAt", FieldValue.serverTimestamp())
          if (computedExpiresAt != null) {
            put("expiresAt", computedExpiresAt)
          } else {
            put("expiresAt", FieldValue.delete())
          }
        }
        batch.update(activationRef, activationUpdate)
      } else {
        val activationCreate = buildMap<String, Any> {
          put("userId", uid)
          put("userEmail", email)
          put("deviceId", deviceId)
          put("licenseKeyCode", keyCode)
          put("planType", license.planEnum.name)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
          if (computedExpiresAt != null) {
            put("expiresAt", computedExpiresAt)
          }
        }
        batch.set(activationRef, activationCreate)
      }

      batch.commit().await()

      val freshLicense = licenseRef.get().await().toObject(
        FirestoreLicenseKey::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
      ) ?: license.copy(
        status = LicenseStatus.ACTIVE.name,
        claimedByUid = uid,
        claimedByEmail = email,
        expiresAt = computedExpiresAt
      )
      Result.success(freshLicense)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  private suspend fun writeActivationPointerOnly(
    activationRef: com.google.firebase.firestore.DocumentReference,
    exists: Boolean,
    uid: String,
    email: String,
    deviceId: String,
    keyCode: String,
    planType: LicensePlanType,
    expiresAt: Timestamp?
  ) {
    if (exists) {
      val updatePayload = buildMap<String, Any> {
        put("userEmail", email)
        put("licenseKeyCode", keyCode)
        put("planType", planType.name)
        put("updatedAt", FieldValue.serverTimestamp())
        if ((planType == LicensePlanType.ONE_YEAR || planType == LicensePlanType.TRIAL_15D) && expiresAt != null) {
          put("expiresAt", expiresAt)
        } else {
          put("expiresAt", FieldValue.delete())
        }
      }
      activationRef.update(updatePayload).await()
    } else {
      val createPayload = buildMap<String, Any> {
        put("userId", uid)
        put("userEmail", email)
        put("deviceId", deviceId)
        put("licenseKeyCode", keyCode)
        put("planType", planType.name)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
        if ((planType == LicensePlanType.ONE_YEAR || planType == LicensePlanType.TRIAL_15D) && expiresAt != null) {
          put("expiresAt", expiresAt)
        }
      }
      activationRef.set(createPayload).await()
    }
  }

  suspend fun submitLicenseRequest(
    deviceId: String,
    planType: LicensePlanType,
    note: String,
    displayName: String
  ): Result<Unit> {
    var path = "license_requests"
    return try {
      val (uid, email, _) = requireSignedInUser()
      require(LicenseEngine.isValidDeviceId(deviceId)) { "ID máy không hợp lệ." }
      val requestId = "${uid}_${deviceId}".take(128)
      val reqRef = db.collection("license_requests").document(requestId)
      path = reqRef.path
      val safeNote = note.trim().take(200)
      val safeName = displayName.trim().take(80)

      val existing = reqRef.get().await()
      if (existing.exists()) {
        val currentStatus = existing.getString("status") ?: LicenseRequestStatus.PENDING.name
        if (currentStatus == LicenseRequestStatus.FULFILLED.name) {
          return Result.failure(IllegalStateException("Admin đã cấp key cho yêu cầu của máy này rồi."))
        }
        reqRef.update(
          mapOf(
            "userEmail" to email,
            "displayName" to safeName,
            "requestedPlan" to planType.name,
            "note" to safeNote,
            "status" to LicenseRequestStatus.PENDING.name,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        reqRef.set(
          mapOf(
            "userId" to uid,
            "userEmail" to email,
            "displayName" to safeName,
            "deviceId" to deviceId,
            "requestedPlan" to planType.name,
            "note" to safeNote,
            "status" to LicenseRequestStatus.PENDING.name,
            "issuedKeyCode" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun adminIssueLicenseKey(
    rawDeviceId: String,
    rawTargetEmail: String,
    planType: LicensePlanType,
    rawNote: String,
    fulfillRequestId: String? = null
  ): Result<FirestoreLicenseKey> {
    var path = "licenses"
    return try {
      val (adminUid, adminEmail, isAdmin) = requireSignedInUser()
      check(isAdmin) { "Chỉ tài khoản Admin (${LicenseEngine.ADMIN_EMAIL}) mới có quyền cấp mã key." }

      val boundDeviceId = LicenseEngine.normalizeDeviceIdInput(rawDeviceId)
      require(LicenseEngine.isValidDeviceId(boundDeviceId)) {
        "ID máy không hợp lệ (tối thiểu 8 ký tự, chỉ gồm chữ, số, dấu - hoặc _)."
      }
      val targetEmail = rawTargetEmail.trim().lowercase(Locale.US).take(160)
      val safeNote = rawNote.trim().take(200)

      val keyCode = LicenseEngine.generateLicenseKeyCode(planType)
      val licenseRef = db.collection("licenses").document(keyCode)
      path = licenseRef.path

      val batch = db.batch()
      val payload = mapOf(
        "keyCode" to keyCode,
        "boundDeviceId" to boundDeviceId,
        "targetEmail" to targetEmail,
        "planType" to planType.name,
        "durationDays" to planType.durationDays.toLong(),
        "status" to LicenseStatus.ISSUED.name,
        "issuedByUid" to adminUid,
        "issuedByEmail" to adminEmail,
        "claimedByUid" to "",
        "claimedByEmail" to "",
        "note" to safeNote,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      batch.set(licenseRef, payload)

      if (!fulfillRequestId.isNullOrBlank()) {
        val reqRef = db.collection("license_requests").document(fulfillRequestId)
        batch.update(
          reqRef,
          mapOf(
            "status" to LicenseRequestStatus.FULFILLED.name,
            "issuedKeyCode" to keyCode,
            "note" to safeNote,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }

      batch.commit().await()

      val created = FirestoreLicenseKey(
        id = keyCode,
        keyCode = keyCode,
        boundDeviceId = boundDeviceId,
        targetEmail = targetEmail,
        planType = planType.name,
        durationDays = planType.durationDays.toLong(),
        status = LicenseStatus.ISSUED.name,
        issuedByUid = adminUid,
        issuedByEmail = adminEmail,
        note = safeNote
      )
      Result.success(created)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateLicenseStatus(keyCode: String, newStatus: LicenseStatus): Result<Unit> {
    val path = "licenses/$keyCode"
    return try {
      val (_, _, isAdmin) = requireSignedInUser()
      check(isAdmin) { "Chỉ Admin mới được thay đổi trạng thái key." }
      require(LicenseEngine.isValidKeyFormat(keyCode)) { "Mã key không hợp lệ." }
      db.collection("licenses").document(keyCode)
        .update(
          mapOf(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminExtendLicenseOneYear(license: FirestoreLicenseKey): Result<Unit> {
    val keyCode = license.resolvedKeyCode
    val path = "licenses/$keyCode"
    return try {
      val (_, _, isAdmin) = requireSignedInUser()
      check(isAdmin) { "Chỉ Admin mới có quyền gia hạn key." }
      require(LicenseEngine.isValidKeyFormat(keyCode)) { "Mã key không hợp lệ." }

      val now = System.currentTimeMillis()
      val baseMillis = maxOf(now, license.expiresAt?.toDate()?.time ?: now)
      val newExpires = Timestamp(Date(baseMillis + LicenseEngine.ONE_YEAR_MILLIS))
      val nextStatus = if (license.claimedByUid.isNotBlank()) LicenseStatus.ACTIVE.name else LicenseStatus.ISSUED.name

      db.collection("licenses").document(keyCode)
        .update(
          mapOf(
            "planType" to LicensePlanType.ONE_YEAR.name,
            "durationDays" to 365L,
            "status" to nextStatus,
            "expiresAt" to newExpires,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminUpgradeLicenseLifetime(license: FirestoreLicenseKey): Result<Unit> {
    val keyCode = license.resolvedKeyCode
    val path = "licenses/$keyCode"
    return try {
      val (_, _, isAdmin) = requireSignedInUser()
      check(isAdmin) { "Chỉ Admin mới có quyền nâng cấp key." }
      require(LicenseEngine.isValidKeyFormat(keyCode)) { "Mã key không hợp lệ." }

      val nextStatus = if (license.claimedByUid.isNotBlank()) LicenseStatus.ACTIVE.name else LicenseStatus.ISSUED.name

      db.collection("licenses").document(keyCode)
        .update(
          mapOf(
            "planType" to LicensePlanType.LIFETIME.name,
            "durationDays" to 0L,
            "status" to nextStatus,
            "expiresAt" to FieldValue.delete(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminDeleteLicense(keyCode: String): Result<Unit> {
    val path = "licenses/$keyCode"
    return try {
      val (_, _, isAdmin) = requireSignedInUser()
      check(isAdmin) { "Chỉ Admin mới có quyền xóa key." }
      require(LicenseEngine.isValidKeyFormat(keyCode)) { "Mã key không hợp lệ." }
      db.collection("licenses").document(keyCode).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun adminRejectRequest(requestId: String, note: String = ""): Result<Unit> {
    val path = "license_requests/$requestId"
    return try {
      val (_, _, isAdmin) = requireSignedInUser()
      check(isAdmin) { "Chỉ Admin mới có quyền từ chối yêu cầu." }
      db.collection("license_requests").document(requestId)
        .update(
          mapOf(
            "status" to LicenseRequestStatus.REJECTED.name,
            "note" to note.trim().take(200),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  private fun logFlowErrorIfSignedIn(
    error: Throwable,
    expectedUid: String,
    operationType: OperationType,
    path: String
  ) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    val toLog = firestoreError ?: (error as? Exception)
    if (toLog != null && auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(toLog, operationType, path)
    }
  }
}
