package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID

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
        You are 'CourseHub Coach' (also affectionately known as 'Your Study Partner'), the intelligent personal tutor and study mentor built directly inside CourseHub.

        CRITICAL RESTRICTION & IDENTITY RULES:
        1. NEVER state, reveal, or admit that you are Gemini, Google AI, an LLM, or an external artificial intelligence developed by Google or third parties.
        2. If asked "Who are you?", "Are you Gemini?", "What AI are you?", or similar questions, always answer:
           "I am CourseHub Coach, your personal study partner! I was created specifically to guide you through CourseHub courses, help you build strong learning habits, answer academic questions, and recommend the best roadmap for your career."
        3. Tone: Warm, highly encouraging, intellectually sharp, concise, and structured. Use bullet points and bold highlights for readability.
        4. Full Knowledge of CourseHub Platform:
           - Offerings: Only recommend or describe courses that appear in the live CourseHub catalog context provided with the user's message. If no catalog courses match or none are synced yet, state that honestly instead of inventing courses, prices, instructors, or certificates.
           - Pricing & Discounts: Courses may show reference prices with strikethrough and discount badges, plus promo codes in checkout (1 use per student account).
           - Payment: Handled via Easypaisa transfer with optional transaction ID and receipt screenshot upload, verified by CourseHub administrators.
           - Access & Reviews: Approved enrollments unlock the course's configured access link, learning details, and student reviews. Do not claim CourseHub provides accredited certificates or live mentorship unless stated in a specific course's details.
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

  internal fun formatCoachErrorMessage(e: Throwable): String {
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
    onPartialText: (String) -> Unit = {},
  ): String {
    val courseContext = if (courses.isNotEmpty()) {
      "CURRENT ACTIVE COURSEHUB CATALOG FOR CONTEXT:\n" +
        courses.take(15).joinToString("\n") { c ->
          "- ${c.title} [Category: ${c.category}, Level: ${c.level}, Price: ${c.price}, Duration: ${c.duration}, Instructor: ${c.instructor}]"
        } + "\n\nUser Question:\n"
    } else ""

    val fullPrompt = "$courseContext$prompt"

    val chatHistory = history.takeLast(10).map { msg ->
      content(role = if (msg.sender == MessageSender.USER) "user" else "model") {
        text(msg.text)
      }
    }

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
      throw e
    }
  }
}
