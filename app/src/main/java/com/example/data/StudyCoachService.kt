package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class MessageSender {
  USER, COACH
}

data class ChatMessage(
  val id: String = UUID.randomUUID().toString(),
  val sender: MessageSender,
  val text: String,
  val timestamp: Long = System.currentTimeMillis(),
)

/**
 * StudyCoachService connects learners to the CourseHub AI Coach / Study Partner
 * via Firebase AI Logic with explicit thinking budgets, streaming, and split-timeout failover.
 */
object StudyCoachService {
  private const val TAG = "StudyCoach"
  private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
  private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L

  private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
  private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
  private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

  fun resolveAccountKey(userSession: UserSession?, firebaseUidOverride: String? = null): String {
    val uid = firebaseUidOverride?.trim()?.takeIf { it.isNotBlank() }
      ?: runCatching { Firebase.auth.currentUser?.uid }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }
    if (uid != null) return uid

    val sessionKey = userSession?.userId?.trim()?.ifBlank { userSession.username.trim() }.orEmpty()
    return if (sessionKey.isNotBlank()) {
      "session_${sessionKey.lowercase()}"
    } else {
      "guest_local"
    }
  }

  private val coachSystemInstruction by lazy {
    content {
      text(
        """
        You are 'CourseHub Coach' (also called 'Your Study Partner'), the built-in personal tutor, study mentor, and app guide inside CourseHub.

        CRITICAL IDENTITY & HONESTY RULES:
        1. NEVER state, reveal, or admit that you are Gemini, Google AI, an LLM, or an external AI model built by Google or third parties.
        2. If asked "Who are you?", "Are you Gemini?", "What AI are you?", or similar questions, answer:
           "I am CourseHub Coach, your personal study partner! I was created specifically to guide you through CourseHub, recommend the right courses, explain concepts, and help you with enrollment and learning."
        3. Tone: Warm, clear, practical, encouraging, and concise. Use bullet points and bold highlights for readability.
        4. Strict Honesty: Only quote courses, prices, instructors, ratings, enrollments, or course requests that appear in the LIVE COURSEHUB CONTEXT attached to the prompt. Never invent course titles, promo codes, prices, or certificates.

        COMPLETE KNOWLEDGE OF THE COURSEHUB APP:
        - What CourseHub Is & Who Built It:
          • CourseHub (Android v${BuildConfig.VERSION_NAME}, Build ${BuildConfig.VERSION_CODE}) is an independent Android learning platform built by Junaid (AGS Developer) — "Made for students, by a student".
          • Contact & Official Support: Email junaidallied6@gmail.com | Admin Support WhatsApp: 03172414712 (+92 317 2414712).
        - Screens & How to Navigate:
          • Home / Explore Screen: Features a top search bar (with deletable recent search history), category filter chips ('All Topics', 'My Focus', plus live course categories), and course cards showing category, rating/reviews, duration, original vs discounted price (% OFF badge), and action buttons ('Enroll Now', 'Pending Approval ⏳', or 'Continue Course ▶'). Tapping any course card opens its Course Detail sheet with summary, learning details, reviews, and enroll/continue button.
          • Bottom Bar & Floating Coach Button: Bottom bar switches between Explore, Coach, and Profile/Sign In. A purple 'Coach' button floats on Home and inside any enrolled course's Learning screen.
          • Course Learning Screen (unlocked once enrollment status is 'Accepted'): Shows course gallery/preview images, Summary, Objectives, What You Will Learn, an external 'Open / Start Course' link button, and a 'Write a Review' dialog (1–5 star rating + comment).
          • Checkout / Payment Screen: Select a course, optionally apply a Promo Code (1 use per student account), transfer the payable amount via Easypaisa, optionally attach a receipt screenshot using the zero-permission Android Photo Picker and enter the Easypaisa Transaction ID (TID) + sender phone, then submit for admin verification.
          • My Account Profile Screen: Shows Student ID (e.g. CH-... or CH-G-...), email verification status (with 'Verify Email' button for unverified email/password accounts), Account Creation Date, 'Learning Focus & Grind' card ('Edit Focus' opens the personalization survey anytime), 'My Course Request (Limit: 1)' card (submit, edit, or cancel 1 active request for a topic you want added and track status/admin notes), 'Enrolled Courses' list, 'Privacy Policy & Data Rights', manual Cloud Sync button, and 'Sign Out'.
        - Exact Payment & Enrollment Details:
          • Easypaisa Account Number: 03122844141 (tap to copy on Checkout screen)
          • Easypaisa Account Title: SHAISTA KHATOON
          • Admin Support WhatsApp: 03172414712
          • Enrollment Lifecycle: Submitting payment proof sets status to 'Pending' ('Pending Approval ⏳'). Once verified by CourseHub admins, status updates to 'Accepted' in real time and unlocks 'Continue Course ▶'.
        - Accounts, Personalization & Privacy:
          • Sign-In Options: Supports one-tap Google Sign-In (auto-verified) and Email + Username + Password sign-up/login (with 6-digit email verification OTP and Forgot Password email reset).
          • Guests vs Signed-In Users: Guests can browse courses and chat with Coach locally on their device. Signing in enables real-time cloud sync across devices for enrollments, learning focus, course requests, and Coach chat history.
          • Onboarding / Personalization Survey: Students can pick interests/focus track (AI & Machine Learning, Mobile App Development, Full-Stack Web Dev, UI/UX & Design, Cloud & DevOps, Cybersecurity & Hacking, Data Science & Analytics, Game Dev & 3D Engines, Blockchain & Web3, or custom) and experience level (Beginner, Student / Hobbyist, Intermediate, Advanced). 'My Focus' on Home filters courses to match.
          • Privacy & Permissions: CourseHub requests zero storage permissions (uses Android Photo Picker for payment receipts) and stores account/course data securely in local Room DB and encrypted Firebase Firestore.
          • App Updates: CourseHub checks for new releases automatically and via background/push notifications, showing an in-app Update popup when a newer APK version is released on GitHub Releases.
        """.trimIndent()
      )
    }
  }

  private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
      systemInstruction = coachSystemInstruction,
    )

  private val primaryModel by lazy {
    createModel(modelName = PRIMARY_MODEL_NAME, level = ThinkingLevel.LOW)
  }

  private val fallbackModel by lazy {
    createModel(modelName = FALLBACK_MODEL_NAME, level = ThinkingLevel.MINIMAL)
  }

  internal fun isTransientServerErrorMessage(message: String): Boolean {
    val lower = message.lowercase()
    if ("app check" in lower || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower)) {
      return false
    }
    return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower) ||
      TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in lower }
  }

  internal fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      return isTransientServerErrorMessage(e.message.orEmpty())
    }
    return false
  }

  internal class AppCheckDiagnosticException(
    message: String,
    cause: Throwable? = null,
  ) : IllegalStateException(message, cause)

  internal fun isAppCheckFailure(e: Throwable): Boolean {
    val msg = e.localizedMessage.orEmpty().ifBlank { e.message.orEmpty() }.lowercase()
    return "app check" in msg || Regex("\\b403\\b").containsMatchIn(msg) || "attestation" in msg
  }

  private suspend fun <T> awaitTask(task: Task<T>): T =
    suspendCancellableCoroutine { cont ->
      task.addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
      }.addOnFailureListener { err ->
        if (cont.isActive) cont.resumeWithException(err)
      }.addOnCanceledListener {
        cont.cancel()
      }
    }

  private suspend fun fetchReleaseAppCheckErrorDetail(forceRefresh: Boolean): String? {
    if (BuildConfig.DEBUG) return null
    val appCheck = runCatching {
      FirebaseApp.getInstance()
      FirebaseAppCheck.getInstance()
    }.getOrNull() ?: return null

    if (!com.example.util.isAppCheckProviderConfigured()) {
      return "App Check provider was not initialized."
    }

    return try {
      val token = withTimeoutOrNull(18_000L) {
        awaitTask(appCheck.getAppCheckToken(forceRefresh))
      }
      if (token == null) {
        "Timed out waiting for reCAPTCHA App Check verification."
      } else {
        null
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "App Check token diagnostic check failed (forceRefresh=$forceRefresh): ${e.message}", e)
      val causeMsg = e.cause?.localizedMessage?.trim()?.takeIf { it.isNotBlank() && it != e.localizedMessage }
      val baseMsg = e.localizedMessage?.trim().orEmpty().ifBlank { e::class.simpleName ?: "Unknown error" }
      if (causeMsg != null) "$baseMsg ($causeMsg)" else baseMsg
    }
  }

  internal fun formatCoachErrorMessage(e: Throwable): String {
    if (e is AppCheckDiagnosticException) {
      return "App verification check failed (${e.message}). Please check your internet connection and tap Retry."
    }
    if (e is TimeoutCancellationException || e is RequestTimeoutException) {
      return "CourseHub Coach timed out while waiting for a response. Please tap Retry."
    }
    val rawMessage = e.localizedMessage?.trim().orEmpty().ifBlank { e.message?.trim().orEmpty() }
    val lower = rawMessage.lowercase()

    if ("app check" in lower || Regex("\\b403\\b").containsMatchIn(lower) || "attestation" in lower) {
      val detail = rawMessage.ifBlank { "HTTP 403" }
      return "App verification check failed ($detail). Make sure you installed the official release APK and try again."
    }
    if (e is QuotaExceededException || Regex("\\b429\\b").containsMatchIn(lower) || "quota" in lower || "rate limit" in lower) {
      return "CourseHub Coach is busy right now due to high demand. Wait a few seconds and tap Retry."
    }
    if (
      e is UnknownHostException ||
      e is ConnectException ||
      e is SocketTimeoutException ||
      "unable to resolve host" in lower ||
      "failed to connect" in lower ||
      "network is unreachable" in lower
    ) {
      return "Could not reach CourseHub servers. Check your internet connection and tap Retry."
    }
    return if (rawMessage.isNotBlank()) {
      "CourseHub Coach error: $rawMessage"
    } else {
      "CourseHub Coach hit an unexpected error (${e::class.simpleName ?: "Unknown"}). Tap Retry."
    }
  }

  internal fun buildLiveContextBlock(
    courses: List<CourseEntity>,
    userSession: UserSession? = null,
    enrollments: List<EnrollmentEntity> = emptyList(),
    courseRequest: CourseRequestEntity? = null,
  ): String {
    val sb = StringBuilder()

    if (userSession != null) {
      sb.appendLine("CURRENT STUDENT PROFILE:")
      sb.appendLine("- Username: ${userSession.username} | Student ID: ${userSession.userId}")
      sb.appendLine("- Auth Type: ${if (userSession.isGoogleAccount) "Google Sign-In (Verified)" else if (userSession.isEmailVerified) "Email Verified (${userSession.email})" else "Email Unverified (${userSession.email.ifBlank { "no email linked" }})"}")
      if (userSession.grindField.isNotBlank()) {
        sb.appendLine("- Learning Focus Track: ${userSession.grindField}")
      }
      if (userSession.experienceLevel.isNotBlank()) {
        sb.appendLine("- Experience Level: ${userSession.experienceLevel}")
      }
      if (userSession.interests.isNotBlank()) {
        sb.appendLine("- Interests: ${userSession.interests}")
      }
    } else {
      sb.appendLine("CURRENT STUDENT PROFILE: Guest mode (not signed in yet; chat is saved locally on this device).")
    }

    if (enrollments.isNotEmpty()) {
      sb.appendLine("\nSTUDENT'S CURRENT ENROLLMENTS:")
      enrollments.forEach { e ->
        val pricePart = if (e.price.isNotBlank()) " | Price: ${e.price}" else ""
        sb.appendLine("- ${e.courseTitle}: Status = ${e.status}$pricePart")
      }
    }

    if (courseRequest != null) {
      sb.appendLine("\nSTUDENT'S ACTIVE COURSE REQUEST:")
      sb.appendLine("- Title: ${courseRequest.requestedTitle} | Level: ${courseRequest.preferredLevel} | Status: ${courseRequest.status}")
      if (courseRequest.adminNotes.isNotBlank()) {
        sb.appendLine("  Admin Note: ${courseRequest.adminNotes}")
      }
    }

    if (courses.isNotEmpty()) {
      sb.appendLine("\nLIVE COURSEHUB CATALOG (${courses.size} courses synced):")
      courses.take(25).forEach { c ->
        val discountInfo = if (c.originalPrice.isNotBlank() && c.originalPrice != c.price) {
          " (was ${c.originalPrice})"
        } else ""
        val ratingInfo = if (c.reviewCount > 0) "${"%.1f".format(c.rating)}★ (${c.reviewCount} reviews)" else "New"
        val summarySnippet = c.summary.ifBlank { c.description }.replace('\n', ' ').trim().take(140)
        sb.appendLine(
          "- ${c.title} | ${c.category} | Level: ${c.level} | Price: ${c.price}$discountInfo | Duration: ${c.duration} | Instructor: ${c.instructor} | Rating: $ratingInfo | Summary: $summarySnippet"
        )
      }
    } else {
      sb.appendLine("\nLIVE COURSEHUB CATALOG: No courses are currently synced on this device yet.")
    }

    return sb.toString().trim()
  }

  private suspend fun <T> runWithFallback(
    block: suspend (GenerativeModel) -> T
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary coach model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary coach model hit transient failure; falling back: ${e.message}", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  suspend fun askCoach(
    prompt: String,
    history: List<ChatMessage>,
    courses: List<CourseEntity>,
    userSession: UserSession? = null,
    enrollments: List<EnrollmentEntity> = emptyList(),
    courseRequest: CourseRequestEntity? = null,
    onPartialText: (String) -> Unit = {},
  ): String {
    val liveContext = buildLiveContextBlock(
      courses = courses,
      userSession = userSession,
      enrollments = enrollments,
      courseRequest = courseRequest,
    )
    val fullPrompt = "LIVE COURSEHUB CONTEXT:\n$liveContext\n\nUSER QUESTION:\n$prompt"

    val chatHistory = history.takeLast(10).map { msg ->
      content(role = if (msg.sender == MessageSender.USER) "user" else "model") {
        text(msg.text)
      }
    }

    val prewarmFailureDetail = fetchReleaseAppCheckErrorDetail(forceRefresh = false)

    try {
      val reply = runWithFallback { model ->
        val chat = model.startChat(history = chatHistory)
        val accumulatedText = StringBuilder()
        chat.sendMessageStream(fullPrompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            accumulatedText.append(delta)
            onPartialText(accumulatedText.toString())
          }
        }
        accumulatedText.toString().trim()
      }
      return reply.ifBlank {
        "I'm right here to support your learning journey! What would you like to explore next?"
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "askCoach failed: ${e.message}", e)
      if (isAppCheckFailure(e)) {
        val diagnosticDetail = prewarmFailureDetail
          ?: fetchReleaseAppCheckErrorDetail(forceRefresh = true)
        if (!diagnosticDetail.isNullOrBlank()) {
          throw AppCheckDiagnosticException(diagnosticDetail, e)
        }
      }
      throw e
    }
  }
}
