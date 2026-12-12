package com.example

import com.example.data.CloudSyncService
import com.example.data.UserEntity
import com.example.data.UserSession
import com.example.util.GoogleAuthHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MasterOwnerAdminTest {

  @Test
  fun onlyGoogleSignedInOwnerEmailIsMasterOwnerAdmin() {
    val googleMasterOwner = UserEntity(
      username = "Junaid Allied",
      passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
      userId = "CH-G-10001",
      email = "JunaidAllied6@gmail.com",
      isAdmin = true,
    )
    assertTrue(googleMasterOwner.isMasterOwnerAdmin())
    assertTrue(googleMasterOwner.isExemptFromAutoDisable())

    val passwordStubSameEmail = UserEntity(
      username = "junaid",
      passwordHash = "junaid123",
      userId = "CH-72941",
      email = "junaidallied6@gmail.com",
      isAdmin = true,
    )
    assertFalse(passwordStubSameEmail.isMasterOwnerAdmin())

    val otherGoogleUser = UserEntity(
      username = "Someone Else",
      passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
      userId = "CH-G-22222",
      email = "other@gmail.com",
      isAdmin = true,
    )
    assertFalse(otherGoogleUser.isMasterOwnerAdmin())
    assertTrue(otherGoogleUser.isGoogleAccount())
    assertTrue(otherGoogleUser.isExemptFromAutoDisable())
  }

  @Test
  fun userSessionMasterOwnerRequiresGoogleAccountAndExactEmail() {
    val masterSession = UserSession(
      username = "Junaid",
      email = "junaidallied6@gmail.com",
      userId = "CH-G-12345",
      isAdmin = true,
      isGoogleAccount = true,
    )
    assertTrue(masterSession.isMasterOwnerAdmin())

    val spoofedNonGoogleAdminSession = UserSession(
      username = "junaid",
      email = "junaidallied6@gmail.com",
      userId = "CH-72941",
      isAdmin = true,
      isGoogleAccount = false,
    )
    assertFalse(spoofedNonGoogleAdminSession.isMasterOwnerAdmin())
  }

  @Test
  fun reconcileUserPreferencesStripsAdminFromNonMasterAccounts() {
    val nonMasterGoogle = UserEntity(
      username = "Legacy Admin",
      passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
      userId = "CH-G-99999",
      email = "legacy@gmail.com",
      isAdmin = true,
    )
    val nonMasterSession = UserSession(
      username = "Legacy Admin",
      email = "legacy@gmail.com",
      userId = "CH-G-99999",
      isAdmin = true,
      role = "Administrator",
      isGoogleAccount = true,
    )
    val (reconciledEntity, reconciledSession) = GoogleAuthHelper.reconcileUserPreferences(
      baseEntity = nonMasterGoogle,
      baseSession = nonMasterSession,
      existingUser = nonMasterGoogle,
      guestPrefs = com.example.data.GuestPersonalizationPreferences(),
    )
    assertFalse(reconciledEntity.isAdmin)
    assertFalse(reconciledSession.isAdmin)
    assertEquals("Student", reconciledSession.role)
    assertTrue(CloudSyncService.PERMANENT_ACCOUNTS.isEmpty())
  }
}
