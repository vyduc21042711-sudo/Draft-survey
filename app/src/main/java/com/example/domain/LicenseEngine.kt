package com.example.domain

import com.example.model.FirestoreLicenseKey
import com.example.model.LicenseLockReason
import com.example.model.LicensePlanType
import com.example.model.LicenseStatus
import com.google.firebase.Timestamp
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

object LicenseEngine {
  const val ADMIN_EMAIL = "Vudoan211510@gmail.com"
  const val TRIAL_DAYS = 15L
  const val TRIAL_MILLIS = TRIAL_DAYS * 86_400_000L
  const val ONE_YEAR_DAYS = 365L
  const val ONE_YEAR_MILLIS = ONE_YEAR_DAYS * 86_400_000L

  private const val KEY_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
  private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{8,64}$")
  private val secureRandom = SecureRandom()

  fun isAdminEmail(email: String?, isEmailVerified: Boolean): Boolean {
    if (!isEmailVerified) return false
    val normalized = email?.trim()?.lowercase(Locale.US) ?: return false
    return normalized == ADMIN_EMAIL.lowercase(Locale.US)
  }

  /**
   * Produces a deterministic, zero-permission, Play-compliant Device ID fingerprint
   * formatted as DSID-XXXX-XXXX-XXXX-XXXX from ANDROID_ID or fallback seed.
   */
  fun formatDeviceIdFromRaw(rawId: String): String {
    val cleaned = rawId.trim().lowercase(Locale.US)
    require(cleaned.isNotEmpty()) { "Raw device seed must not be blank" }
    val digest = MessageDigest.getInstance("SHA-256")
      .digest("DraftSurveyDeviceV1:$cleaned".toByteArray(Charsets.UTF_8))
    val hex = digest.joinToString("") { "%02X".format(Locale.US, it) }
    return "DSID-${hex.substring(0, 4)}-${hex.substring(4, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}"
  }

  fun normalizeDeviceIdInput(raw: String): String =
    raw.trim().uppercase(Locale.US).replace(" ", "")

  fun isValidDeviceId(deviceId: String): Boolean =
    VALID_ID_REGEX.matches(deviceId.trim())

  fun normalizeKeyInput(raw: String): String =
    raw.trim().uppercase(Locale.US).replace(" ", "")

  fun isValidKeyFormat(keyCode: String): Boolean =
    VALID_ID_REGEX.matches(keyCode.trim())

  fun generateLicenseKeyCode(
    planType: LicensePlanType,
    randomSource: SecureRandom = secureRandom
  ): String {
    val groups = List(3) {
      buildString(4) {
        repeat(4) {
          append(KEY_ALPHABET[randomSource.nextInt(KEY_ALPHABET.length)])
        }
      }
    }
    return "${planType.prefix}-${groups[0]}-${groups[1]}-${groups[2]}"
  }

  fun trialLicenseKeyCode(deviceId: String): String =
    "DSTR-${normalizeDeviceIdInput(deviceId)}"

  fun buildLocalOfflineTrialLicense(
    deviceId: String,
    userEmail: String = "",
    startedAtMillis: Long,
    expiresAtMillis: Long
  ): FirestoreLicenseKey {
    val normalizedDevice = normalizeDeviceIdInput(deviceId)
    val trialCode = trialLicenseKeyCode(normalizedDevice)
    val cleanEmail = userEmail.trim().lowercase(Locale.US)
    return FirestoreLicenseKey(
      id = trialCode,
      keyCode = trialCode,
      boundDeviceId = normalizedDevice,
      targetEmail = cleanEmail,
      planType = LicensePlanType.TRIAL_15D.name,
      durationDays = TRIAL_DAYS,
      status = LicenseStatus.ACTIVE.name,
      claimedByEmail = cleanEmail,
      note = "Dùng thử miễn phí 15 ngày (Offline)",
      claimedAt = Timestamp(Date(startedAtMillis)),
      expiresAt = Timestamp(Date(expiresAtMillis))
    )
  }

  data class LicenseEvaluation(
    val isValid: Boolean,
    val lockReason: LicenseLockReason? = null,
    val remainingDays: Long? = null
  )

  fun evaluateLicenseAccess(
    license: FirestoreLicenseKey?,
    currentDeviceId: String,
    userEmail: String,
    nowMillis: Long
  ): LicenseEvaluation {
    if (license == null) {
      return LicenseEvaluation(isValid = false, lockReason = LicenseLockReason.NO_LICENSE)
    }

    if (license.statusEnum == LicenseStatus.REVOKED) {
      return LicenseEvaluation(isValid = false, lockReason = LicenseLockReason.REVOKED)
    }

    if (!license.boundDeviceId.equals(currentDeviceId.trim(), ignoreCase = true)) {
      return LicenseEvaluation(isValid = false, lockReason = LicenseLockReason.WRONG_DEVICE)
    }

    val normalizedUserEmail = userEmail.trim().lowercase(Locale.US)
    val boundEmail = license.targetEmail.trim().lowercase(Locale.US)
    if (boundEmail.isNotEmpty() && boundEmail != normalizedUserEmail) {
      return LicenseEvaluation(isValid = false, lockReason = LicenseLockReason.WRONG_ACCOUNT)
    }

    val claimedEmail = license.claimedByEmail.trim().lowercase(Locale.US)
    if (license.statusEnum == LicenseStatus.ACTIVE && claimedEmail.isNotEmpty() && claimedEmail != normalizedUserEmail) {
      return LicenseEvaluation(isValid = false, lockReason = LicenseLockReason.WRONG_ACCOUNT)
    }

    if (license.statusEnum != LicenseStatus.ACTIVE) {
      return LicenseEvaluation(isValid = false, lockReason = LicenseLockReason.NO_LICENSE)
    }

    return when (license.planEnum) {
      LicensePlanType.LIFETIME -> LicenseEvaluation(isValid = true, remainingDays = null)
      LicensePlanType.ONE_YEAR,
      LicensePlanType.TRIAL_15D -> {
        val expiresMillis = license.expiresAt?.toDate()?.time
        if (expiresMillis == null || expiresMillis <= nowMillis) {
          val expiredReason = if (license.planEnum == LicensePlanType.TRIAL_15D) {
            LicenseLockReason.TRIAL_EXPIRED
          } else {
            LicenseLockReason.EXPIRED
          }
          LicenseEvaluation(isValid = false, lockReason = expiredReason, remainingDays = 0L)
        } else {
          val remainingMs = expiresMillis - nowMillis
          val days = ceil(remainingMs / 86_400_000.0).toLong().coerceAtLeast(1L)
          LicenseEvaluation(isValid = true, remainingDays = days)
        }
      }
    }
  }
}
