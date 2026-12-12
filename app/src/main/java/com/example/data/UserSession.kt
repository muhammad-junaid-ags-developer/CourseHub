package com.example.data

data class UserSession(
  val username: String,
  val email: String,
  val userId: String = "CH-${username.hashCode().let { if (it < 0) -it else it }.toString().take(5)}",
  val isAdmin: Boolean = false,
  val role: String = if (isAdmin) "Administrator" else "Student",
  val createdAt: Long = System.currentTimeMillis(),
  val token: String = "session_${System.currentTimeMillis()}",
  val isEmailVerified: Boolean = false,
  val isAccountDisabled: Boolean = false,
  val lastReminderAt: Long = 0L,
  val interests: String = "",
  val grindField: String = "",
  val experienceLevel: String = "",
  val hasCompletedOnboarding: Boolean = false,
  val isGoogleAccount: Boolean = userId.startsWith(UserEntity.GOOGLE_USER_ID_PREFIX, ignoreCase = true),
  val deletionRequestedAt: Long = 0L,
  val deletionGraceEndsAt: Long = 0L,
) {
  fun isMasterOwnerAdmin(): Boolean =
    email.trim().equals(UserEntity.MASTER_OWNER_ADMIN_EMAIL, ignoreCase = true) && isGoogleAccount

  fun isExemptFromAutoDisable(): Boolean = isMasterOwnerAdmin() || isGoogleAccount

  fun isPendingDeletion(): Boolean =
    deletionRequestedAt > 0L && deletionGraceEndsAt > deletionRequestedAt

  fun deletionDaysRemaining(now: Long = System.currentTimeMillis()): Int {
    if (!isPendingDeletion() || now >= deletionGraceEndsAt) return 0
    return (((deletionGraceEndsAt - now) / UserEntity.ONE_DAY_MS).toInt() + 1)
      .coerceIn(1, UserEntity.DELETION_GRACE_PERIOD_DAYS)
  }
}
