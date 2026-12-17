package com.example.data.firebase

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.LicenseEngine
import com.example.model.FirestoreLicenseKey
import com.example.model.LicensePlanType
import com.example.model.LicenseStatus
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Date
import java.util.UUID
import kotlin.math.ceil

private val Context.licenseDeviceDataStore by preferencesDataStore(name = "license_device_prefs")

data class LocalOfflineTrialInfo(
  val consumed: Boolean = false,
  val startedAtMillis: Long = 0L,
  val expiresAtMillis: Long = 0L,
  val lastSeenAtMillis: Long = 0L,
  val deviceId: String = "",
  val isClockTampered: Boolean = false,
  val isExpired: Boolean = false,
  val remainingDays: Long = 0L
) {
  val isActive: Boolean
    get() = consumed && !isExpired && !isClockTampered && remainingDays > 0L
}

class DeviceIdProvider(context: Context) {
  private val appContext = context.applicationContext

  private object Keys {
    val FALLBACK_SEED = stringPreferencesKey("fallback_device_seed")
    val OFFLINE_TRIAL_CONSUMED = booleanPreferencesKey("offline_trial_consumed")
    val OFFLINE_TRIAL_STARTED_AT = longPreferencesKey("offline_trial_started_at")
    val OFFLINE_TRIAL_EXPIRES_AT = longPreferencesKey("offline_trial_expires_at")
    val OFFLINE_TRIAL_LAST_SEEN_AT = longPreferencesKey("offline_trial_last_seen_at")
    val OFFLINE_TRIAL_DEVICE_ID = stringPreferencesKey("offline_trial_device_id")

    fun cachedKeyCode(uid: String, deviceId: String) = stringPreferencesKey("cached_key_${uid}_$deviceId")
    fun cachedPlan(uid: String, deviceId: String) = stringPreferencesKey("cached_plan_${uid}_$deviceId")
    fun cachedEmail(uid: String, deviceId: String) = stringPreferencesKey("cached_email_${uid}_$deviceId")
    fun cachedExpiresMillis(uid: String, deviceId: String) = longPreferencesKey("cached_exp_${uid}_$deviceId")
    fun cachedStatus(uid: String, deviceId: String) = stringPreferencesKey("cached_status_${uid}_$deviceId")
  }

  @SuppressLint("HardwareIds")
  suspend fun getOrCreateDeviceId(): String {
    val androidId = runCatching {
      Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
    }.getOrNull()?.trim().orEmpty()

    val validAndroidId = androidId.takeIf { it.isNotBlank() && it != "9774d56d682e549c" }
    if (validAndroidId != null) {
      return LicenseEngine.formatDeviceIdFromRaw("aid:$validAndroidId")
    }

    val prefs = appContext.licenseDeviceDataStore.data.first()
    val savedSeed = prefs[Keys.FALLBACK_SEED]
    val resolvedSeed = if (!savedSeed.isNullOrBlank()) {
      savedSeed
    } else {
      val newSeed = "fp:${Build.BRAND}:${Build.MODEL}:${UUID.randomUUID()}"
      appContext.licenseDeviceDataStore.edit { it[Keys.FALLBACK_SEED] = newSeed }
      newSeed
    }
    return LicenseEngine.formatDeviceIdFromRaw(resolvedSeed)
  }

  fun observeLocalOfflineTrial(): Flow<LocalOfflineTrialInfo> =
    appContext.licenseDeviceDataStore.data.map { prefs ->
      parseOfflineTrial(prefs, System.currentTimeMillis())
    }

  suspend fun readLocalOfflineTrial(nowMillis: Long = System.currentTimeMillis()): LocalOfflineTrialInfo {
    val prefs = appContext.licenseDeviceDataStore.data.first()
    val info = parseOfflineTrial(prefs, nowMillis)
    if (info.consumed && nowMillis > info.lastSeenAtMillis) {
      appContext.licenseDeviceDataStore.edit { mutable ->
        val existingLastSeen = mutable[Keys.OFFLINE_TRIAL_LAST_SEEN_AT] ?: 0L
        if (nowMillis > existingLastSeen) {
          mutable[Keys.OFFLINE_TRIAL_LAST_SEEN_AT] = nowMillis
        }
      }
    }
    return info
  }

  suspend fun startLocalOfflineTrial(nowMillis: Long = System.currentTimeMillis()): Result<LocalOfflineTrialInfo> {
    val deviceId = getOrCreateDeviceId()
    var result: Result<LocalOfflineTrialInfo>? = null
    appContext.licenseDeviceDataStore.edit { prefs ->
      val current = parseOfflineTrial(prefs, nowMillis)
      if (current.consumed) {
        result = if (current.isActive) {
          Result.success(current)
        } else {
          Result.failure(IllegalStateException("Thiết bị này đã hết lượt dùng thử 15 ngày."))
        }
      } else {
        val expiresAt = nowMillis + LicenseEngine.TRIAL_MILLIS
        prefs[Keys.OFFLINE_TRIAL_CONSUMED] = true
        prefs[Keys.OFFLINE_TRIAL_STARTED_AT] = nowMillis
        prefs[Keys.OFFLINE_TRIAL_EXPIRES_AT] = expiresAt
        prefs[Keys.OFFLINE_TRIAL_LAST_SEEN_AT] = nowMillis
        prefs[Keys.OFFLINE_TRIAL_DEVICE_ID] = deviceId
        result = Result.success(
          LocalOfflineTrialInfo(
            consumed = true,
            startedAtMillis = nowMillis,
            expiresAtMillis = expiresAt,
            lastSeenAtMillis = nowMillis,
            deviceId = deviceId,
            isClockTampered = false,
            isExpired = false,
            remainingDays = LicenseEngine.TRIAL_DAYS
          )
        )
      }
    }
    return result ?: Result.failure(IllegalStateException("Không thể kích hoạt dùng thử Offline."))
  }

  private fun parseOfflineTrial(prefs: Preferences, nowMillis: Long): LocalOfflineTrialInfo {
    val consumed = prefs[Keys.OFFLINE_TRIAL_CONSUMED] == true
    val deviceId = prefs[Keys.OFFLINE_TRIAL_DEVICE_ID].orEmpty()
    if (!consumed) {
      return LocalOfflineTrialInfo(consumed = false, deviceId = deviceId)
    }

    val startedAt = prefs[Keys.OFFLINE_TRIAL_STARTED_AT] ?: 0L
    val rawExpiresAt = prefs[Keys.OFFLINE_TRIAL_EXPIRES_AT] ?: 0L
    val expiresAt = if (startedAt > 0L) {
      minOf(rawExpiresAt, startedAt + LicenseEngine.TRIAL_MILLIS)
    } else {
      0L
    }
    val lastSeenAt = prefs[Keys.OFFLINE_TRIAL_LAST_SEEN_AT] ?: startedAt
    val clockTampered = lastSeenAt > 0L && (nowMillis + CLOCK_ROLLBACK_TOLERANCE_MILLIS < lastSeenAt)
    val expired = clockTampered || expiresAt <= 0L || nowMillis >= expiresAt
    val remainingDays = if (expired) {
      0L
    } else {
      ceil((expiresAt - nowMillis) / 86_400_000.0).toLong().coerceAtLeast(1L)
    }
    return LocalOfflineTrialInfo(
      consumed = true,
      startedAtMillis = startedAt,
      expiresAtMillis = expiresAt,
      lastSeenAtMillis = lastSeenAt,
      deviceId = deviceId,
      isClockTampered = clockTampered,
      isExpired = expired,
      remainingDays = remainingDays
    )
  }

  suspend fun cacheVerifiedLicense(uid: String, deviceId: String, license: FirestoreLicenseKey) {
    appContext.licenseDeviceDataStore.edit { prefs ->
      prefs[Keys.cachedKeyCode(uid, deviceId)] = license.resolvedKeyCode
      prefs[Keys.cachedPlan(uid, deviceId)] = license.planEnum.name
      prefs[Keys.cachedEmail(uid, deviceId)] = license.targetEmail
      prefs[Keys.cachedStatus(uid, deviceId)] = license.statusEnum.name
      val expMillis = license.expiresAt?.toDate()?.time
      if (expMillis != null) {
        prefs[Keys.cachedExpiresMillis(uid, deviceId)] = expMillis
      } else {
        prefs.remove(Keys.cachedExpiresMillis(uid, deviceId))
      }
    }
  }

  suspend fun clearCachedLicense(uid: String, deviceId: String) {
    appContext.licenseDeviceDataStore.edit { prefs ->
      prefs.remove(Keys.cachedKeyCode(uid, deviceId))
      prefs.remove(Keys.cachedPlan(uid, deviceId))
      prefs.remove(Keys.cachedEmail(uid, deviceId))
      prefs.remove(Keys.cachedExpiresMillis(uid, deviceId))
      prefs.remove(Keys.cachedStatus(uid, deviceId))
    }
  }

  suspend fun readCachedLicense(uid: String, deviceId: String): FirestoreLicenseKey? {
    val prefs = appContext.licenseDeviceDataStore.data.first()
    val keyCode = prefs[Keys.cachedKeyCode(uid, deviceId)] ?: return null
    val planRaw = prefs[Keys.cachedPlan(uid, deviceId)] ?: return null
    val statusRaw = prefs[Keys.cachedStatus(uid, deviceId)] ?: return null
    if (statusRaw != LicenseStatus.ACTIVE.name) return null
    val targetEmail = prefs[Keys.cachedEmail(uid, deviceId)].orEmpty()
    val expMillis = prefs[Keys.cachedExpiresMillis(uid, deviceId)]
    val plan = LicensePlanType.fromRaw(planRaw)
    if ((plan == LicensePlanType.ONE_YEAR || plan == LicensePlanType.TRIAL_15D) && expMillis == null) return null

    return FirestoreLicenseKey(
      id = keyCode,
      keyCode = keyCode,
      boundDeviceId = deviceId,
      targetEmail = targetEmail,
      planType = plan.name,
      durationDays = plan.durationDays.toLong(),
      status = LicenseStatus.ACTIVE.name,
      claimedByUid = uid,
      expiresAt = expMillis?.let { Timestamp(Date(it)) }
    )
  }

  private companion object {
    const val CLOCK_ROLLBACK_TOLERANCE_MILLIS = 5 * 60 * 1000L
  }
}
