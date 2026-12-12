package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
  @PrimaryKey
  val username: String,
  val passwordHash: String,
  val userId: String,
  val email: String = "",
  val isAdmin: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val isEmailVerified: Boolean = false,
  val isAccountDisabled: Boolean = false,
  val lastReminderAt: Long = 0L,
  val interests: String = "",
  val grindField: String = "",
  val experienceLevel: String = "",
  val hasCompletedOnboarding: Boolean = false,
  val deletionRequestedAt: Long = 0L,
  val deletionGraceEndsAt: Long = 0L,
  val deletionEmailsSentDays: Int = 0,
  val lastDeletionEmailSentAt: Long = 0L,
) {
  fun isGoogleAccount(): Boolean =
    isGoogleAccountCredentials(passwordHash = passwordHash, userId = userId)

  fun isMasterOwnerAdmin(): Boolean =
    email.trim().equals(MASTER_OWNER_ADMIN_EMAIL, ignoreCase = true) && isGoogleAccount()

  fun isExemptFromAutoDisable(): Boolean = isMasterOwnerAdmin() || isGoogleAccount()

  fun isPendingDeletion(): Boolean =
    deletionRequestedAt > 0L && deletionGraceEndsAt > deletionRequestedAt

  fun isDeletionGraceExpired(now: Long = System.currentTimeMillis()): Boolean =
    isPendingDeletion() && now >= deletionGraceEndsAt

  fun deletionDaysRemaining(now: Long = System.currentTimeMillis()): Int {
    if (!isPendingDeletion() || now >= deletionGraceEndsAt) return 0
    return (((deletionGraceEndsAt - now) / ONE_DAY_MS).toInt() + 1).coerceIn(1, DELETION_GRACE_PERIOD_DAYS)
  }

  fun currentDeletionDayNumber(now: Long = System.currentTimeMillis()): Int {
    if (!isPendingDeletion()) return 0
    return (((now - deletionRequestedAt).coerceAtLeast(0L) / ONE_DAY_MS).toInt() + 1)
      .coerceIn(1, DELETION_GRACE_PERIOD_DAYS)
  }

  fun hasValidRealEmail(): Boolean =
    email.isNotBlank() &&
      email.contains("@") &&
      !email.endsWith("@coursehub.edu", ignoreCase = true)

  fun shouldSendDailyDeletionEmail(now: Long = System.currentTimeMillis()): Boolean {
    if (!isPendingDeletion() || now >= deletionGraceEndsAt || !hasValidRealEmail()) return false
    val targetDay = currentDeletionDayNumber(now)
    if (deletionEmailsSentDays >= targetDay) return false
    return lastDeletionEmailSentAt == 0L || (now - lastDeletionEmailSentAt) >= ONE_DAY_MS
  }

  companion object {
    const val MASTER_OWNER_ADMIN_EMAIL = "junaidallied6@gmail.com"
    const val GOOGLE_AUTH_PASSWORD_TOKEN = "GOOGLE_AUTH_TOKEN"
    const val GOOGLE_USER_ID_PREFIX = "CH-G-"
    const val DELETION_GRACE_PERIOD_DAYS = 3
    const val ONE_DAY_MS = 24L * 60 * 60 * 1000L
    const val DELETION_GRACE_PERIOD_MS = DELETION_GRACE_PERIOD_DAYS * ONE_DAY_MS

    fun isGoogleAccountCredentials(passwordHash: String, userId: String): Boolean {
      return passwordHash == GOOGLE_AUTH_PASSWORD_TOKEN ||
        userId.startsWith(GOOGLE_USER_ID_PREFIX, ignoreCase = true)
    }
  }
}
