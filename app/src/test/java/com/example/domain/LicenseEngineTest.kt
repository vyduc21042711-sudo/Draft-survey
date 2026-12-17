package com.example.domain

import com.example.model.FirestoreLicenseKey
import com.example.model.LicenseLockReason
import com.example.model.LicensePlanType
import com.example.model.LicenseStatus
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class LicenseEngineTest {

  @Test
  fun `isAdminEmail requires verified email matching Vudoan211510@gmail_com case-insensitively`() {
    assertTrue(LicenseEngine.isAdminEmail("Vudoan211510@gmail.com", true))
    assertTrue(LicenseEngine.isAdminEmail("vudoan211510@gmail.com", true))
    assertTrue(LicenseEngine.isAdminEmail("  VUDOAN211510@GMAIL.COM ", true))

    assertFalse(LicenseEngine.isAdminEmail("Vudoan211510@gmail.com", false))
    assertFalse(LicenseEngine.isAdminEmail("other.user@gmail.com", true))
    assertFalse(LicenseEngine.isAdminEmail(null, true))
  }

  @Test
  fun `formatDeviceIdFromRaw generates deterministic DSID format`() {
    val first = LicenseEngine.formatDeviceIdFromRaw("abc123androidid")
    val second = LicenseEngine.formatDeviceIdFromRaw("ABC123ANDROIDID ")
    val third = LicenseEngine.formatDeviceIdFromRaw("differentseed999")

    assertEquals(first, second)
    assertTrue(first.startsWith("DSID-"))
    assertTrue(LicenseEngine.isValidDeviceId(first))
    assertFalse(first == third)
  }

  @Test
  fun `generateLicenseKeyCode formats 1-year and lifetime keys properly`() {
    val key1Y = LicenseEngine.generateLicenseKeyCode(LicensePlanType.ONE_YEAR)
    val keyLT = LicenseEngine.generateLicenseKeyCode(LicensePlanType.LIFETIME)

    assertTrue(key1Y.startsWith("DS1Y-"))
    assertTrue(keyLT.startsWith("DSLT-"))
    assertEquals(19, key1Y.length)
    assertEquals(19, keyLT.length)
    assertTrue(LicenseEngine.isValidKeyFormat(key1Y))
    assertTrue(LicenseEngine.isValidKeyFormat(keyLT))
  }

  @Test
  fun `evaluateLicenseAccess validates active 1-year, expired 1-year, lifetime, revoked, wrong device, and wrong email`() {
    val now = 1_700_000_000_000L
    val deviceId = "DSID-A1B2-C3D4-E5F6"
    val email = "surveyor@gmail.com"

    // 1. Valid 1-Year key with 10 days left
    val validOneYear = FirestoreLicenseKey(
      keyCode = "DS1Y-AAAA-BBBB-CCCC",
      boundDeviceId = deviceId,
      targetEmail = email,
      planType = LicensePlanType.ONE_YEAR.name,
      durationDays = 365L,
      status = LicenseStatus.ACTIVE.name,
      claimedByEmail = email,
      expiresAt = Timestamp(Date(now + 10L * 86_400_000L))
    )
    val evalValid1Y = LicenseEngine.evaluateLicenseAccess(validOneYear, deviceId, email, now)
    assertTrue(evalValid1Y.isValid)
    assertEquals(10L, evalValid1Y.remainingDays)
    assertNull(evalValid1Y.lockReason)

    // 2. Expired 1-Year key
    val expiredOneYear = validOneYear.copy(expiresAt = Timestamp(Date(now - 1000L)))
    val evalExpired = LicenseEngine.evaluateLicenseAccess(expiredOneYear, deviceId, email, now)
    assertFalse(evalExpired.isValid)
    assertEquals(LicenseLockReason.EXPIRED, evalExpired.lockReason)

    // 3. Valid Lifetime key
    val lifetime = FirestoreLicenseKey(
      keyCode = "DSLT-AAAA-BBBB-CCCC",
      boundDeviceId = deviceId,
      targetEmail = "",
      planType = LicensePlanType.LIFETIME.name,
      durationDays = 0L,
      status = LicenseStatus.ACTIVE.name,
      claimedByEmail = email,
      expiresAt = null
    )
    val evalLifetime = LicenseEngine.evaluateLicenseAccess(lifetime, deviceId, email, now)
    assertTrue(evalLifetime.isValid)
    assertNull(evalLifetime.remainingDays)

    // 4. Revoked key
    val revoked = lifetime.copy(status = LicenseStatus.REVOKED.name)
    assertEquals(
      LicenseLockReason.REVOKED,
      LicenseEngine.evaluateLicenseAccess(revoked, deviceId, email, now).lockReason
    )

    // 5. Wrong device
    assertEquals(
      LicenseLockReason.WRONG_DEVICE,
      LicenseEngine.evaluateLicenseAccess(lifetime, "DSID-9999-8888-7777", email, now).lockReason
    )

    // 6. Wrong account
    assertEquals(
      LicenseLockReason.WRONG_ACCOUNT,
      LicenseEngine.evaluateLicenseAccess(lifetime, deviceId, "other@gmail.com", now).lockReason
    )

    // 7. Active 15-day trial and expired 15-day trial
    val trialKey = LicenseEngine.trialLicenseKeyCode(deviceId)
    assertEquals("DSTR-$deviceId", trialKey)
    val trialLicense = FirestoreLicenseKey(
      keyCode = trialKey,
      boundDeviceId = deviceId,
      targetEmail = email,
      planType = LicensePlanType.TRIAL_15D.name,
      durationDays = 15L,
      status = LicenseStatus.ACTIVE.name,
      claimedByEmail = email,
      expiresAt = Timestamp(Date(now + 15L * 86_400_000L))
    )
    val evalTrialActive = LicenseEngine.evaluateLicenseAccess(trialLicense, deviceId, email, now)
    assertTrue(evalTrialActive.isValid)
    assertEquals(15L, evalTrialActive.remainingDays)

    val expiredTrial = trialLicense.copy(expiresAt = Timestamp(Date(now - 500L)))
    val evalTrialExpired = LicenseEngine.evaluateLicenseAccess(expiredTrial, deviceId, email, now)
    assertFalse(evalTrialExpired.isValid)
    assertEquals(LicenseLockReason.TRIAL_EXPIRED, evalTrialExpired.lockReason)

    // 8. Standalone offline 15-day self-trial (no Google account or Admin approval needed)
    val offlineTrial = LicenseEngine.buildLocalOfflineTrialLicense(
      deviceId = deviceId,
      userEmail = "",
      startedAtMillis = now,
      expiresAtMillis = now + LicenseEngine.TRIAL_MILLIS
    )
    val evalOfflineNoEmail = LicenseEngine.evaluateLicenseAccess(offlineTrial, deviceId, "", now)
    assertTrue(evalOfflineNoEmail.isValid)
    assertEquals(15L, evalOfflineNoEmail.remainingDays)
    val evalOfflineWithEmail = LicenseEngine.evaluateLicenseAccess(offlineTrial, deviceId, email, now)
    assertTrue(evalOfflineWithEmail.isValid)
  }
}
