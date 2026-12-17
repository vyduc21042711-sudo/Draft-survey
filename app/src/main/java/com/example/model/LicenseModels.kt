package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LicensePlanType(
  val durationDays: Int,
  val prefix: String,
  val labelVi: String,
  val labelEn: String
) {
  TRIAL_15D(
    durationDays = 15,
    prefix = "DSTR",
    labelVi = "Dùng thử 15 ngày",
    labelEn = "15-Day Trial"
  ),
  ONE_YEAR(
    durationDays = 365,
    prefix = "DS1Y",
    labelVi = "1 Năm (365 ngày)",
    labelEn = "1 Year (365 days)"
  ),
  LIFETIME(
    durationDays = 0,
    prefix = "DSLT",
    labelVi = "Vĩnh viễn",
    labelEn = "Lifetime"
  );

  companion object {
    fun fromRaw(raw: String?): LicensePlanType =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ONE_YEAR
  }
}

enum class LicenseStatus(
  val labelVi: String,
  val labelEn: String
) {
  ISSUED("Chờ kích hoạt", "Issued"),
  ACTIVE("Đang hoạt động", "Active"),
  REVOKED("Đã thu hồi", "Revoked");

  companion object {
    fun fromRaw(raw: String?): LicenseStatus =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: REVOKED
  }
}

enum class LicenseRequestStatus(
  val labelVi: String,
  val labelEn: String
) {
  PENDING("Chờ duyệt", "Pending"),
  FULFILLED("Đã cấp key", "Fulfilled"),
  REJECTED("Từ chối", "Rejected");

  companion object {
    fun fromRaw(raw: String?): LicenseRequestStatus =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreLicenseKey(
  @DocumentId val id: String = "",
  val keyCode: String = "",
  val boundDeviceId: String = "",
  val targetEmail: String = "",
  val planType: String = LicensePlanType.ONE_YEAR.name,
  val durationDays: Long = 365L,
  val status: String = LicenseStatus.ISSUED.name,
  val issuedByUid: String = "",
  val issuedByEmail: String = "",
  val claimedByUid: String = "",
  val claimedByEmail: String = "",
  val note: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
  val claimedAt: Timestamp? = null,
  val expiresAt: Timestamp? = null
) {
  val planEnum: LicensePlanType
    get() = LicensePlanType.fromRaw(planType)

  val statusEnum: LicenseStatus
    get() = LicenseStatus.fromRaw(status)

  val resolvedKeyCode: String
    get() = keyCode.ifBlank { id }
}

@Keep
@IgnoreExtraProperties
data class FirestoreDeviceActivation(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userEmail: String = "",
  val deviceId: String = "",
  val licenseKeyCode: String = "",
  val planType: String = LicensePlanType.ONE_YEAR.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
  val expiresAt: Timestamp? = null
) {
  val planEnum: LicensePlanType
    get() = LicensePlanType.fromRaw(planType)
}

@Keep
@IgnoreExtraProperties
data class FirestoreLicenseRequest(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userEmail: String = "",
  val displayName: String = "",
  val deviceId: String = "",
  val requestedPlan: String = LicensePlanType.ONE_YEAR.name,
  val note: String = "",
  val status: String = LicenseRequestStatus.PENDING.name,
  val issuedKeyCode: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  val planEnum: LicensePlanType
    get() = LicensePlanType.fromRaw(requestedPlan)

  val statusEnum: LicenseRequestStatus
    get() = LicenseRequestStatus.fromRaw(status)
}

enum class LicenseLockReason {
  NO_LICENSE,
  EXPIRED,
  TRIAL_EXPIRED,
  REVOKED,
  WRONG_DEVICE,
  WRONG_ACCOUNT
}

sealed interface LicenseGateState {
  data object Loading : LicenseGateState

  data class AdminAccess(
    val adminEmail: String,
    val deviceId: String
  ) : LicenseGateState

  data class Active(
    val license: FirestoreLicenseKey,
    val deviceId: String,
    val remainingDays: Long?,
    val fromOfflineCache: Boolean = false
  ) : LicenseGateState

  data class Locked(
    val reason: LicenseLockReason,
    val deviceId: String,
    val userEmail: String,
    val license: FirestoreLicenseKey? = null,
    val latestRequest: FirestoreLicenseRequest? = null,
    val trialAvailable: Boolean = false,
    val trialUsedReason: String? = null
  ) : LicenseGateState

  data class Error(
    val message: String,
    val deviceId: String,
    val userEmail: String
  ) : LicenseGateState
}
