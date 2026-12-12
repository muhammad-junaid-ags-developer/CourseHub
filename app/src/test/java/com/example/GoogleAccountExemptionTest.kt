package com.example

import com.example.data.GuestPersonalizationPreferences
import com.example.data.UserEntity
import com.example.data.UserSession
import com.example.util.GoogleAuthHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleAccountExemptionTest {

  @Test
  fun googleAccountsDetectedByAuthTokenOrIdPrefix() {
    val tokenUser = UserEntity(
      username = "GoogleStudent",
      passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
      userId = "CH-99999",
      email = "student@gmail.com",
    )
    val prefixUser = UserEntity(
      username = "PrefixStudent",
      passwordHash = "legacy_token",
      userId = "CH-G-12345",
      email = "prefix@gmail.com",
    )
    val usernameOnlyUser = UserEntity(
      username = "PlainStudent",
      passwordHash = "password123",
      userId = "CH-54321",
      email = "",
    )

    assertTrue(tokenUser.isGoogleAccount())
    assertTrue(tokenUser.isExemptFromAutoDisable())
    assertTrue(prefixUser.isGoogleAccount())
    assertTrue(prefixUser.isExemptFromAutoDisable())
    assertFalse(usernameOnlyUser.isGoogleAccount())
    assertFalse(usernameOnlyUser.isExemptFromAutoDisable())
  }

  @Test
  fun googleUserSessionExemptsAutoDisableRegardlessOfCreationAge() {
    val googleSession = UserSession(
      username = "GoogleLearner",
      email = "learner@gmail.com",
      userId = "CH-G-55555",
      isGoogleAccount = true,
      createdAt = 1_600_000_000_000L, // > 30 days old
    )
    val regularUnverifiedSession = UserSession(
      username = "RegularLearner",
      email = "",
      userId = "CH-11111",
      isEmailVerified = false,
      isGoogleAccount = false,
      createdAt = 1_600_000_000_000L, // > 30 days old
    )

    assertTrue(googleSession.isExemptFromAutoDisable())
    assertFalse(regularUnverifiedSession.isExemptFromAutoDisable())
  }

  @Test
  fun reconcileUserPreferencesHealsStaleDisabledGoogleRecord() {
    val staleCorruptedCloudGoogleUser = UserEntity(
      username = "OldGoogleUser",
      passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
      userId = "CH-G-77777",
      email = "oldgoogle@gmail.com",
      createdAt = 1_600_000_000_000L, // > 30 days ago
      isEmailVerified = false, // Stale misclassification
      isAccountDisabled = true, // Stale auto-disable flag
      interests = "Cloud & DevOps",
      grindField = "Cloud & DevOps",
      hasCompletedOnboarding = true,
    )
    val incomingGoogleEntity = UserEntity(
      username = "OldGoogleUser",
      passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
      userId = "CH-G-77777",
      email = "oldgoogle@gmail.com",
      isEmailVerified = true,
      isAccountDisabled = false,
    )
    val incomingGoogleSession = UserSession(
      username = "OldGoogleUser",
      email = "oldgoogle@gmail.com",
      userId = "CH-G-77777",
      isEmailVerified = true,
      isAccountDisabled = false,
      isGoogleAccount = true,
    )

    val (healedEntity, healedSession) = GoogleAuthHelper.reconcileUserPreferences(
      baseEntity = incomingGoogleEntity,
      baseSession = incomingGoogleSession,
      existingUser = staleCorruptedCloudGoogleUser,
      guestPrefs = GuestPersonalizationPreferences(),
    )

    assertTrue(healedEntity.isEmailVerified)
    assertFalse(healedEntity.isAccountDisabled)
    assertTrue(healedSession.isEmailVerified)
    assertFalse(healedSession.isAccountDisabled)
    assertTrue(healedSession.isGoogleAccount)
    assertEquals("Cloud & DevOps", healedSession.grindField)
  }
}
