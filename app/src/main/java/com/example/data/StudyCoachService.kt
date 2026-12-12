package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.auth.auth
import kotlinx.coroutines.withTimeout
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
 * via Firebase AI Logic (Gemini API) with custom persona and zero external disclosure.
 */
object StudyCoachService {
  private const val TAG = "StudyCoach"
  private const val MODEL_NAME = "gemini-3.8-flash"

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

  private val generativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = MODEL_NAME,
      systemInstruction = content {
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
          """
        )
      }
    )
  }

  suspend fun askCoach(
    prompt: String,
    history: List<ChatMessage>,
    courses: List<CourseEntity>,
  ): String {
    return withTimeout(60_000L) {
      try {
        val courseContext = if (courses.isNotEmpty()) {
          "CURRENT ACTIVE COURSEHUB CATALOG FOR CONTEXT:\n" +
            courses.take(15).joinToString("\n") { c ->
              "- ${c.title} [Category: ${c.category}, Level: ${c.level}, Price: ${c.price}, Duration: ${c.duration}, Instructor: ${c.instructor}]"
            } + "\n\nUser Question:\n"
        } else ""

        val fullPrompt = "$courseContext$prompt"

        // Build chat history excluding the latest prompt
        val chatHistory = history.takeLast(10).map { msg ->
          content(role = if (msg.sender == MessageSender.USER) "user" else "model") {
            text(msg.text)
          }
        }

        val chat = generativeModel.startChat(history = chatHistory)
        val response = chat.sendMessage(fullPrompt)
        response.text?.trim()
          ?: "I'm right here to support your learning journey! What would you like to explore next?"
      } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "askCoach error: ${e.message}", e)
        throw e
      }
    }
  }
}
