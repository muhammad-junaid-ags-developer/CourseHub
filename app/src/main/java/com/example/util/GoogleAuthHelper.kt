package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.R
import com.example.data.CourseDao
import com.example.data.FirebaseFirestoreService
import com.example.data.GuestPersonalizationPreferences
import com.example.data.SessionManager
import com.example.data.UserEntity
import com.example.data.UserSession
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

sealed class GoogleAuthResult {
  data class Success(val session: UserSession, val userEntity: UserEntity) : GoogleAuthResult()
  data class Error(val message: String) : GoogleAuthResult()
  data object Cancelled : GoogleAuthResult()
}

object GoogleAuthHelper {
  private const val TAG = "GoogleAuthHelper"

  // The only account allowed to be Administrator. Signing in with this
  // verified Google account automatically grants admin access.
  val ADMIN_EMAILS = setOf("junaidallied6@gmail.com")

  fun isCurrentFirebaseUserAdmin(): Boolean {
    val user = try {
      Firebase.auth.currentUser
    } catch (_: Throwable) {
      null
    } ?: return false
    val email = user.email?.trim()?.lowercase().orEmpty()
    return user.isEmailVerified && email in ADMIN_EMAILS
  }

  /**
   * Returns the SHA-1 fingerprint of the key this app is actually signed with.
   */
  fun getAppSha1Fingerprint(context: Context): String? {
    return try {
      val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
      }
      val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo.signingInfo?.apkContentsSigners
      } else {
        @Suppress("DEPRECATION")
        packageInfo.signatures
      }
      val cert = signatures?.firstOrNull() ?: return null
      val digest = MessageDigest.getInstance("SHA-1").digest(cert.toByteArray())
      digest.joinToString(":") { "%02X".format(it) }
    } catch (e: Throwable) {
      Log.w(TAG, "Could not read signing certificate: ${e.message}")
      null
    }
  }

  private fun noCredentialMessage(context: Context): String {
    val sha1 = getAppSha1Fingerprint(context)
    return buildString {
      append(
        "No Google account credential was returned for this app. Ensure at least one Google account " +
          "is signed in on the device and the signing key is registered for package ${context.packageName}."
      )
      if (sha1 != null) {
        append("\n\nThis build's SHA-1:\n$sha1")
      }
    }
  }

  fun isFirebaseInitialized(): Boolean {
    return try {
      Firebase.auth
      true
    } catch (e: Throwable) {
      Log.w(TAG, "Firebase is not yet initialized: ${e.message}")
      false
    }
  }

  fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
      if (current is Activity) return current
      current = current.baseContext
    }
    return null
  }

  private fun resolveWebClientId(context: Context, serverClientId: String?): String? {
    val explicit = serverClientId?.trim().orEmpty()
    if (explicit.isNotBlank()) return explicit
    val buildConfigId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
    if (buildConfigId.isNotBlank()) return buildConfigId
    return runCatching {
      val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
      if (resId != 0) context.getString(resId).trim() else null
    }.getOrNull()?.takeIf { it.isNotBlank() }
  }

  /**
   * Silent Auto-Sign-In on startup using GetGoogleIdOption (one option per GetCredentialRequest).
   */
  suspend fun attemptAutoSignIn(context: Context): GoogleAuthResult? {
    if (!isFirebaseInitialized()) return null
    val existingUser = Firebase.auth.currentUser
    if (existingUser != null) {
      val email = existingUser.email.orEmpty()
      if (email.isNotBlank()) {
        val displayName = existingUser.displayName?.ifBlank { null } ?: email.substringBefore('@')
        val isAdmin = existingUser.isEmailVerified && email.lowercase() in ADMIN_EMAILS
        val userId = stableUserIdFromEmail(email)
        val session = UserSession(
          username = displayName,
          email = email,
          userId = userId,
          isAdmin = isAdmin,
          isEmailVerified = true,
          isAccountDisabled = false,
          isGoogleAccount = true,
        )
        val entity = UserEntity(
          username = displayName,
          passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
          userId = userId,
          email = email,
          isAdmin = isAdmin,
          isEmailVerified = true,
          isAccountDisabled = false,
        )
        return GoogleAuthResult.Success(session, entity)
      }
    }

    val clientId = resolveWebClientId(context, null) ?: return null
    val credentialManager = CredentialManager.create(context)
    val googleIdOption = GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(clientId)
      .setAutoSelectEnabled(true)
      .build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(googleIdOption)
      .build()

    return try {
      val result = credentialManager.getCredential(context, request)
      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
        val authResult = Firebase.auth.signInWithCredential(authCredential).await()
        val fbUser = authResult.user ?: return null
        val finalEmail = fbUser.email.orEmpty()
        val finalName = fbUser.displayName?.ifBlank { null } ?: finalEmail.substringBefore('@')
        val isAdmin = fbUser.isEmailVerified && finalEmail.lowercase() in ADMIN_EMAILS
        val userId = stableUserIdFromEmail(finalEmail)
        val session = UserSession(
          username = finalName,
          email = finalEmail,
          userId = userId,
          isAdmin = isAdmin,
          isEmailVerified = true,
          isAccountDisabled = false,
          isGoogleAccount = true,
        )
        val entity = UserEntity(
          username = finalName,
          passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
          userId = userId,
          email = finalEmail,
          isAdmin = isAdmin,
          isEmailVerified = true,
          isAccountDisabled = false,
        )
        GoogleAuthResult.Success(session, entity)
      } else {
        null
      }
    } catch (e: Exception) {
      Log.d(TAG, "Silent Google auto-sign-in skipped: ${e.message}")
      null
    }
  }

  /**
   * Interactive Google Sign-In exclusively via Jetpack Credential Manager (GetSignInWithGoogleOption).
   * Uses one credential option per GetCredentialRequest to keep the bottom sheet responsive on API 36.
   */
  suspend fun signInWithGoogle(
    context: Context,
    serverClientId: String? = null,
  ): GoogleAuthResult {
    return signInWithCredentialManager(context, serverClientId)
  }

  suspend fun signInWithCredentialManager(
    context: Context,
    serverClientId: String? = null,
  ): GoogleAuthResult {
    val clientId = resolveWebClientId(context, serverClientId)
    if (clientId.isNullOrBlank()) {
      return GoogleAuthResult.Error("Google Sign-In configuration missing: default_web_client_id not found.")
    }

    val credentialManager = CredentialManager.create(context)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(signInOption)
      .build()

    val credentialContext = context.findActivity() ?: context

    return try {
      val result = credentialManager.getCredential(
        request = request,
        context = credentialContext,
      )

      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val idToken = googleIdTokenCredential.idToken
        val email = googleIdTokenCredential.id
        val displayName = googleIdTokenCredential.displayName ?: email.substringBefore('@')

        val auth = Firebase.auth
        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        val authResult = auth.signInWithCredential(firebaseCredential).await()
        val fbUser = authResult.user
        val finalEmail = fbUser?.email ?: email
        val finalName = fbUser?.displayName?.ifBlank { null } ?: displayName
        val isVerified = fbUser?.isEmailVerified ?: true
        val isAdmin = isVerified && finalEmail.lowercase() in ADMIN_EMAILS

        val session = UserSession(
          username = finalName,
          email = finalEmail,
          userId = stableUserIdFromEmail(finalEmail),
          isAdmin = isAdmin,
          isEmailVerified = true,
          isAccountDisabled = false,
          isGoogleAccount = true,
        )
        val entity = UserEntity(
          username = finalName,
          passwordHash = UserEntity.GOOGLE_AUTH_PASSWORD_TOKEN,
          userId = session.userId,
          email = finalEmail,
          isAdmin = session.isAdmin,
          isEmailVerified = true,
          isAccountDisabled = false,
        )
        GoogleAuthResult.Success(session, entity)
      } else {
        GoogleAuthResult.Error("Unsupported credential received.")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
      GoogleAuthResult.Cancelled
    } catch (e: GetCredentialUnknownException) {
      Log.e(TAG, "Credential Manager unknown error", e)
      val sha1 = getAppSha1Fingerprint(context)
      GoogleAuthResult.Error(
        "Google Sign-In couldn't complete (${e.localizedMessage ?: e.type ?: "unknown error"}).\n\n" +
          "Verify package ${context.packageName} and SHA-1 are registered in Firebase." +
          (if (sha1 != null) "\n\nThis build's SHA-1:\n$sha1" else "")
      )
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google credential offered by Credential Manager", e)
      GoogleAuthResult.Error(noCredentialMessage(context))
    } catch (e: GetCredentialException) {
      Log.e(TAG, "Credential Manager error", e)
      val sha1 = getAppSha1Fingerprint(context)
      GoogleAuthResult.Error(
        "Google Sign-In failed: ${e.localizedMessage ?: "Please verify your Google account setup."}" +
          (if (sha1 != null) "\n\nThis build's SHA-1:\n$sha1" else "")
      )
    } catch (e: Exception) {
      Log.e(TAG, "Unexpected error during Google Sign-In", e)
      GoogleAuthResult.Error("Sign-in failed: ${e.localizedMessage}")
    }
  }

  /**
   * Sign-Out Flow: Clear Credential Manager state BEFORE signing out of Firebase inside NonCancellable.
   */
  fun signOut(
    context: Context,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
  ) {
    val credentialManager = CredentialManager.create(context)
    scope.launch {
      withContext(NonCancellable) {
        try {
          credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
          Log.w(TAG, "Failed to clear credential state: ${e.message}")
        } finally {
          try {
            Firebase.auth.signOut()
          } catch (_: Exception) {
            // Ignored if Firebase is not initialized
          }
          onSignOutComplete()
        }
      }
    }
  }

  /**
   * Merges incoming Google Sign-In profile fields with any existing account record
   * or guest fresh-install preferences so saved personalization is never wiped.
   */
  fun reconcileUserPreferences(
    baseEntity: UserEntity,
    baseSession: UserSession,
    existingUser: UserEntity?,
    guestPrefs: GuestPersonalizationPreferences? = null,
  ): Pair<UserEntity, UserSession> {
    val hasExistingPrefs = existingUser != null && (
      existingUser.hasCompletedOnboarding ||
        existingUser.interests.isNotBlank() ||
        existingUser.grindField.isNotBlank() ||
        existingUser.experienceLevel.isNotBlank()
      )

    val mergedInterests: String
    val mergedGrind: String
    val mergedExperience: String
    val mergedCompleted: Boolean

    if (hasExistingPrefs) {
      mergedInterests = existingUser!!.interests
      mergedGrind = existingUser.grindField
      mergedExperience = existingUser.experienceLevel
      mergedCompleted = existingUser.hasCompletedOnboarding ||
        existingUser.interests.isNotBlank() ||
        existingUser.grindField.isNotBlank()
    } else if (guestPrefs != null && guestPrefs.hasConfigured) {
      mergedInterests = guestPrefs.interests
      mergedGrind = guestPrefs.grindField
      mergedExperience = guestPrefs.experienceLevel
      mergedCompleted = true
    } else {
      mergedInterests = baseEntity.interests
      mergedGrind = baseEntity.grindField
      mergedExperience = baseEntity.experienceLevel
      mergedCompleted = baseEntity.hasCompletedOnboarding
    }

    val mergedCreatedAt = existingUser?.createdAt ?: baseEntity.createdAt
    val mergedLastReminderAt = existingUser?.lastReminderAt ?: baseEntity.lastReminderAt
    val mergedDeletionRequestedAt = existingUser?.deletionRequestedAt ?: baseEntity.deletionRequestedAt
    val mergedDeletionGraceEndsAt = existingUser?.deletionGraceEndsAt ?: baseEntity.deletionGraceEndsAt
    val mergedDeletionEmailsSentDays = existingUser?.deletionEmailsSentDays ?: baseEntity.deletionEmailsSentDays
    val mergedLastDeletionEmailSentAt = existingUser?.lastDeletionEmailSentAt ?: baseEntity.lastDeletionEmailSentAt
    val isGoogleAccount = baseSession.isGoogleAccount ||
      baseEntity.isGoogleAccount() ||
      (existingUser?.isGoogleAccount() == true)
    val effectiveEmail = baseEntity.email.ifBlank { existingUser?.email.orEmpty() }
    val isMasterOwner = isGoogleAccount &&
      effectiveEmail.trim().equals(UserEntity.MASTER_OWNER_ADMIN_EMAIL, ignoreCase = true)
    val isProtectedAccount = isGoogleAccount || isMasterOwner
    val mergedIsEmailVerified = if (isProtectedAccount) true else (baseEntity.isEmailVerified || (existingUser?.isEmailVerified == true))
    val mergedIsAccountDisabled = if (isProtectedAccount) false else (baseEntity.isAccountDisabled || (existingUser?.isAccountDisabled == true))

    val updatedEntity = baseEntity.copy(
      isAdmin = isMasterOwner,
      createdAt = mergedCreatedAt,
      lastReminderAt = mergedLastReminderAt,
      isEmailVerified = mergedIsEmailVerified,
      isAccountDisabled = mergedIsAccountDisabled,
      interests = mergedInterests,
      grindField = mergedGrind,
      experienceLevel = mergedExperience,
      hasCompletedOnboarding = mergedCompleted,
      deletionRequestedAt = mergedDeletionRequestedAt,
      deletionGraceEndsAt = mergedDeletionGraceEndsAt,
      deletionEmailsSentDays = mergedDeletionEmailsSentDays,
      lastDeletionEmailSentAt = mergedLastDeletionEmailSentAt,
    )
    val updatedSession = baseSession.copy(
      isAdmin = isMasterOwner,
      role = if (isMasterOwner) "Administrator" else "Student",
      createdAt = mergedCreatedAt,
      lastReminderAt = mergedLastReminderAt,
      isEmailVerified = mergedIsEmailVerified,
      isAccountDisabled = mergedIsAccountDisabled,
      interests = mergedInterests,
      grindField = mergedGrind,
      experienceLevel = mergedExperience,
      hasCompletedOnboarding = mergedCompleted,
      isGoogleAccount = isGoogleAccount,
      deletionRequestedAt = mergedDeletionRequestedAt,
      deletionGraceEndsAt = mergedDeletionGraceEndsAt,
    )
    return updatedEntity to updatedSession
  }

  /**
   * Resolves existing Room + Firestore user preferences before writing a Google Sign-In user
   * so existing onboarding completion and saved interests/focus are always preserved.
   */
  suspend fun reconcileWithLocalAndCloud(
    context: Context,
    baseEntity: UserEntity,
    baseSession: UserSession,
    courseDao: CourseDao,
  ): Pair<UserEntity, UserSession> {
    val sessionManager = SessionManager(context)
    val guestPrefs = sessionManager.getGuestPreferences()

    val localByUsername = courseDao.getUserByUsername(baseEntity.username)
    val localByEmail = if (baseEntity.email.isNotBlank()) {
      courseDao.getUserByEmail(baseEntity.email)
    } else {
      null
    }
    val cloudByEmail = if (baseEntity.email.isNotBlank()) {
      runCatching { FirebaseFirestoreService.findUserOnFirestore(baseEntity.email, courseDao) }.getOrNull()
    } else {
      null
    }
    val cloudByUsername = runCatching {
      FirebaseFirestoreService.findUserOnFirestore(baseEntity.username, courseDao)
    }.getOrNull()

    val candidates = listOfNotNull(cloudByEmail, cloudByUsername, localByEmail, localByUsername)
    val preferredExisting = candidates.firstOrNull {
      it.hasCompletedOnboarding || it.interests.isNotBlank() || it.grindField.isNotBlank()
    } ?: candidates.firstOrNull()

    return reconcileUserPreferences(
      baseEntity = baseEntity,
      baseSession = baseSession,
      existingUser = preferredExisting,
      guestPrefs = guestPrefs,
    )
  }

  /**
   * Derives a stable user ID from the Google email so the same account always
   * gets the same ID (enrollments and records stay attached across sign-ins).
   */
  private fun stableUserIdFromEmail(email: String): String {
    val hash = email.lowercase().hashCode()
    val abs = if (hash == Int.MIN_VALUE) 0 else if (hash < 0) -hash else hash
    val suffix = abs.toString().takeLast(5).padStart(5, '0')
    return "CH-G-$suffix"
  }
}
