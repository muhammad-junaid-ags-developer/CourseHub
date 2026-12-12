package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class GuestPersonalizationPreferences(
  val interests: String = "",
  val grindField: String = "",
  val experienceLevel: String = "",
  val hasConfigured: Boolean = false,
)

class SessionManager(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences("coursehub_user_session_prefs", Context.MODE_PRIVATE)

  // Stored separately so signing out NEVER clears the device's fresh-install status
  private val devicePrefs: SharedPreferences =
    context.getSharedPreferences("coursehub_device_onboarding_prefs", Context.MODE_PRIVATE)

  fun hasHandledFreshInstallPersonalization(): Boolean {
    return devicePrefs.getBoolean(KEY_FRESH_INSTALL_PERSONALIZATION_HANDLED, false)
  }

  fun markFreshInstallPersonalizationHandled() {
    devicePrefs.edit()
      .putBoolean(KEY_FRESH_INSTALL_PERSONALIZATION_HANDLED, true)
      .apply()
  }

  fun saveGuestPreferences(interests: String, grindField: String, experienceLevel: String) {
    devicePrefs.edit()
      .putString(KEY_GUEST_INTERESTS, interests)
      .putString(KEY_GUEST_GRIND_FIELD, grindField)
      .putString(KEY_GUEST_EXPERIENCE_LEVEL, experienceLevel)
      .putBoolean(KEY_HAS_GUEST_PREFERENCES, true)
      .putBoolean(KEY_FRESH_INSTALL_PERSONALIZATION_HANDLED, true)
      .apply()
  }

  fun getGuestPreferences(): GuestPersonalizationPreferences {
    val hasConfigured = devicePrefs.getBoolean(KEY_HAS_GUEST_PREFERENCES, false)
    val interests = devicePrefs.getString(KEY_GUEST_INTERESTS, "") ?: ""
    val grindField = devicePrefs.getString(KEY_GUEST_GRIND_FIELD, "") ?: ""
    val experienceLevel = devicePrefs.getString(KEY_GUEST_EXPERIENCE_LEVEL, "") ?: ""
    return GuestPersonalizationPreferences(
      interests = interests,
      grindField = grindField,
      experienceLevel = experienceLevel,
      hasConfigured = hasConfigured && (interests.isNotBlank() || grindField.isNotBlank()),
    )
  }

  fun clearGuestPreferences() {
    devicePrefs.edit()
      .remove(KEY_GUEST_INTERESTS)
      .remove(KEY_GUEST_GRIND_FIELD)
      .remove(KEY_GUEST_EXPERIENCE_LEVEL)
      .putBoolean(KEY_HAS_GUEST_PREFERENCES, false)
      .putBoolean(KEY_FRESH_INSTALL_PERSONALIZATION_HANDLED, true)
      .apply()
  }

  fun saveSession(session: UserSession) {
    prefs.edit().apply {
      putString("key_username", session.username)
      putString("key_user_id", session.userId)
      putString("key_email", session.email)
      putString("key_role", session.role)
      putBoolean("key_is_admin", session.isAdmin)
      putLong("key_created_at", session.createdAt)
      putBoolean("key_is_email_verified", session.isEmailVerified)
      putBoolean("key_is_account_disabled", session.isAccountDisabled)
      putLong("key_last_reminder_at", session.lastReminderAt)
      putString("key_interests", session.interests)
      putString("key_grind_field", session.grindField)
      putString("key_experience_level", session.experienceLevel)
      putBoolean("key_has_completed_onboarding", session.hasCompletedOnboarding)
      putBoolean("key_is_google_account", session.isGoogleAccount)
      putLong("key_deletion_requested_at", session.deletionRequestedAt)
      putLong("key_deletion_grace_ends_at", session.deletionGraceEndsAt)
      putBoolean("key_is_logged_in", true)
      apply()
    }
    if (session.hasCompletedOnboarding) {
      markFreshInstallPersonalizationHandled()
    }
  }

  fun getCachedSession(): UserSession? {
    val isLoggedIn = prefs.getBoolean("key_is_logged_in", false)
    if (!isLoggedIn) return null

    val username = prefs.getString("key_username", null) ?: return null
    var email = prefs.getString("key_email", "") ?: ""
    // Eliminate any legacy synthetic coursehub.edu email
    if (email.endsWith("@coursehub.edu", ignoreCase = true)) {
      email = ""
    }
    val userId = prefs.getString("key_user_id", "CH-00000") ?: "CH-00000"
    val roleRaw = prefs.getString("key_role", "Student") ?: "Student"
    val isGoogleAccount = prefs.getBoolean("key_is_google_account", false) ||
      userId.startsWith(UserEntity.GOOGLE_USER_ID_PREFIX, ignoreCase = true)
    val isMasterOwnerAdmin = isGoogleAccount &&
      email.trim().equals(UserEntity.MASTER_OWNER_ADMIN_EMAIL, ignoreCase = true)
    val isAdmin = isMasterOwnerAdmin
    val role = if (isAdmin) "Administrator" else if (roleRaw == "Administrator") "Student" else roleRaw
    val isProtected = isAdmin || isGoogleAccount
    val createdAt = prefs.getLong("key_created_at", System.currentTimeMillis())
    val isEmailVerified = if (isProtected) true else prefs.getBoolean("key_is_email_verified", false)
    val isAccountDisabled = if (isProtected) false else prefs.getBoolean("key_is_account_disabled", false)
    val lastReminderAt = prefs.getLong("key_last_reminder_at", 0L)
    val interests = prefs.getString("key_interests", "") ?: ""
    val grindField = prefs.getString("key_grind_field", "") ?: ""
    val experienceLevel = prefs.getString("key_experience_level", "") ?: ""
    val hasCompletedOnboarding = prefs.getBoolean("key_has_completed_onboarding", false)
    val deletionRequestedAt = prefs.getLong("key_deletion_requested_at", 0L)
    val deletionGraceEndsAt = prefs.getLong("key_deletion_grace_ends_at", 0L)

    return UserSession(
      username = username,
      email = email,
      userId = userId,
      isAdmin = isAdmin,
      role = role,
      createdAt = createdAt,
      isEmailVerified = isEmailVerified,
      isAccountDisabled = isAccountDisabled,
      lastReminderAt = lastReminderAt,
      interests = interests,
      grindField = grindField,
      experienceLevel = experienceLevel,
      hasCompletedOnboarding = hasCompletedOnboarding,
      isGoogleAccount = isGoogleAccount,
      deletionRequestedAt = deletionRequestedAt,
      deletionGraceEndsAt = deletionGraceEndsAt,
    )
  }

  fun clearSession() {
    prefs.edit().clear().apply()
  }

  companion object {
    private const val KEY_FRESH_INSTALL_PERSONALIZATION_HANDLED = "key_fresh_install_personalization_handled"
    private const val KEY_HAS_GUEST_PREFERENCES = "key_has_guest_preferences"
    private const val KEY_GUEST_INTERESTS = "key_guest_interests"
    private const val KEY_GUEST_GRIND_FIELD = "key_guest_grind_field"
    private const val KEY_GUEST_EXPERIENCE_LEVEL = "key_guest_experience_level"
  }
}
