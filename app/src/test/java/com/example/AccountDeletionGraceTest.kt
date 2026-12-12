package com.example

import com.example.data.GuestPersonalizationPreferences
import com.example.data.UserEntity
import com.example.data.UserSession
import com.example.util.GoogleAuthHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountDeletionGraceTest {

  private val baseTime = 1_750_000_000_000L

  @Test
  fun threeDayGraceLifecycleTracksRemainingDaysAndExpiry() {
    val graceEnd = baseTime + UserEntity.DELETION_GRACE_PERIOD_MS
    val user = UserEntity(
      username = "student1",
      passwordHash = "pass123",
      userId = "CH-10001",
      email = "student1@example.com",
      deletionRequestedAt = baseTime,
      deletionGraceEndsAt = graceEnd,
      deletionEmailsSentDays = 1,
      lastDeletionEmailSentAt = baseTime,
    )

    assertTrue(user.isPendingDeletion())
    assertFalse(user.isDeletionGraceExpired(baseTime))
    assertEquals(3, user.deletionDaysRemaining(baseTime + 1_000L))
    assertEquals(1, user.currentDeletionDayNumber(baseTime + 1_000L))

    // Day 2
    val day2 = baseTime + UserEntity.ONE_DAY_MS + 1_000L
    assertFalse(user.isDeletionGraceExpired(day2))
    assertEquals(2, user.deletionDaysRemaining(day2))
    assertEquals(2, user.currentDeletionDayNumber(day2))

    // Day 3
    val day3 = baseTime + (2 * UserEntity.ONE_DAY_MS) + 1_000L
    assertFalse(user.isDeletionGraceExpired(day3))
    assertEquals(1, user.deletionDaysRemaining(day3))
    assertEquals(3, user.currentDeletionDayNumber(day3))

    // Expired after 3 full days
    val expiredAt = graceEnd + 1L
    assertTrue(user.isDeletionGraceExpired(expiredAt))
    assertEquals(0, user.deletionDaysRemaining(expiredAt))
  }

  @Test
  fun dailyEmailScheduleDispatchesOncePerDayForThreeDays() {
    val graceEnd = baseTime + UserEntity.DELETION_GRACE_PERIOD_MS
    val day1SentUser = UserEntity(
      username = "student2",
      passwordHash = "pass123",
      userId = "CH-10002",
      email = "student2@example.com",
      deletionRequestedAt = baseTime,
      deletionGraceEndsAt = graceEnd,
      deletionEmailsSentDays = 1,
      lastDeletionEmailSentAt = baseTime,
    )

    // Still Day 1 (12 hours later): should NOT send duplicate email
    assertFalse(day1SentUser.shouldSendDailyDeletionEmail(baseTime + 12L * 60 * 60 * 1000L))

    // Day 2 (24 hours later): SHOULD send Day 2 email
    val day2Now = baseTime + UserEntity.ONE_DAY_MS
    assertTrue(day1SentUser.shouldSendDailyDeletionEmail(day2Now))

    val day2SentUser = day1SentUser.copy(
      deletionEmailsSentDays = 2,
      lastDeletionEmailSentAt = day2Now,
    )
    assertFalse(day2SentUser.shouldSendDailyDeletionEmail(day2Now + 60_000L))

    // Day 3 (48 hours later): SHOULD send Day 3 email
    val day3Now = baseTime + 2L * UserEntity.ONE_DAY_MS
    assertTrue(day2SentUser.shouldSendDailyDeletionEmail(day3Now))

    val day3SentUser = day2SentUser.copy(
      deletionEmailsSentDays = 3,
      lastDeletionEmailSentAt = day3Now,
    )
    assertFalse(day3SentUser.shouldSendDailyDeletionEmail(day3Now + 60_000L))
    // After expiry, shouldSendDailyDeletionEmail returns false (permanent deletion handles final email)
    assertFalse(day3SentUser.shouldSendDailyDeletionEmail(graceEnd + 1_000L))
  }

  @Test
  fun legacyNoEmailOrSyntheticCourseHubEmailSkipsDailyEmailSchedule() {
    val graceEnd = baseTime + UserEntity.DELETION_GRACE_PERIOD_MS
    val noEmailUser = UserEntity(
      username = "old_user_no_email",
      passwordHash = "pass123",
      userId = "CH-10003",
      email = "",
      deletionRequestedAt = baseTime,
      deletionGraceEndsAt = graceEnd,
    )
    val syntheticEmailUser = noEmailUser.copy(email = "old@coursehub.edu")
    val validEmailUser = noEmailUser.copy(email = "real.student@gmail.com")

    assertFalse(noEmailUser.hasValidRealEmail())
    assertFalse(noEmailUser.shouldSendDailyDeletionEmail(baseTime + UserEntity.ONE_DAY_MS))

    assertFalse(syntheticEmailUser.hasValidRealEmail())
    assertFalse(syntheticEmailUser.shouldSendDailyDeletionEmail(baseTime + UserEntity.ONE_DAY_MS))

    assertTrue(validEmailUser.hasValidRealEmail())
    assertTrue(validEmailUser.shouldSendDailyDeletionEmail(baseTime + UserEntity.ONE_DAY_MS))
  }

  @Test
  fun googleReconcilePreservesActiveGraceDeletionState() {
    val graceEnd = baseTime + UserEntity.DELETION_GRACE_PERIOD_MS
    val existingPendingUser = UserEntity(
      username = "GoogleStudent",
      passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
      userId = "CH-G-44444",
      email = "googlestudent@gmail.com",
      isEmailVerified = true,
      deletionRequestedAt = baseTime,
      deletionGraceEndsAt = graceEnd,
      deletionEmailsSentDays = 2,
      lastDeletionEmailSentAt = baseTime + UserEntity.ONE_DAY_MS,
    )
    val incomingEntity = UserEntity(
      username = "GoogleStudent",
      passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
      userId = "CH-G-44444",
      email = "googlestudent@gmail.com",
      isEmailVerified = true,
    )
    val incomingSession = UserSession(
      username = "GoogleStudent",
      email = "googlestudent@gmail.com",
      userId = "CH-G-44444",
      isEmailVerified = true,
      isGoogleAccount = true,
    )

    val (mergedEntity, mergedSession) = GoogleAuthHelper.reconcileUserPreferences(
      baseEntity = incomingEntity,
      baseSession = incomingSession,
      existingUser = existingPendingUser,
      guestPrefs = GuestPersonalizationPreferences(),
    )

    assertTrue(mergedEntity.isPendingDeletion())
    assertEquals(baseTime, mergedEntity.deletionRequestedAt)
    assertEquals(graceEnd, mergedEntity.deletionGraceEndsAt)
    assertEquals(2, mergedEntity.deletionEmailsSentDays)

    assertTrue(mergedSession.isPendingDeletion())
    assertEquals(baseTime, mergedSession.deletionRequestedAt)
    assertEquals(graceEnd, mergedSession.deletionGraceEndsAt)
    assertEquals(2, mergedSession.deletionDaysRemaining(baseTime + UserEntity.ONE_DAY_MS + 1_000L))
  }
}
