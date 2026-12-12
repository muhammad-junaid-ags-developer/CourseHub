package com.example

import com.example.data.ChatMessage
import com.example.data.CoachMessageEntity
import com.example.data.MessageSender
import com.example.data.StudyCoachService
import com.example.data.UserSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachChatPersistenceTest {

  @Test
  fun resolveAccountKey_prioritizesFirebaseUid_andIsolatesAccounts() {
    val junaidSession = UserSession(
      username = "Junaid",
      email = "junaidallied6@gmail.com",
      userId = "CH-G-10000",
    )
    val aliceSession = UserSession(
      username = "Alice",
      email = "alice@example.com",
      userId = "CH-G-20001",
    )

    assertEquals("uid_junaid_1", StudyCoachService.resolveAccountKey(junaidSession, firebaseUidOverride = "uid_junaid_1"))
    assertEquals("uid_alice_2", StudyCoachService.resolveAccountKey(aliceSession, firebaseUidOverride = "uid_alice_2"))
    assertEquals("session_ch-g-10000", StudyCoachService.resolveAccountKey(junaidSession, firebaseUidOverride = ""))
    assertEquals("guest_local", StudyCoachService.resolveAccountKey(null, firebaseUidOverride = null))
  }

  @Test
  fun coachMessageEntity_roundTripPreservesDataAndHandlesUnknownSender() {
    val msg = ChatMessage(
      id = "msg-uuid-123",
      sender = MessageSender.USER,
      text = "Explain Jetpack Compose WindowInsets",
      timestamp = 1_765_000_000_000L,
    )
    val entity = CoachMessageEntity.fromChatMessage(
      message = msg,
      accountKey = "uid_alice_2",
      isSyncedToCloud = false,
    )

    assertEquals("uid_alice_2", entity.accountKey)
    assertEquals("USER", entity.sender)
    assertFalse(entity.isSyncedToCloud)

    val restored = entity.toChatMessage()
    assertEquals(msg, restored)

    val unknownSenderEntity = entity.copy(sender = "UNKNOWN_LEGACY", isSyncedToCloud = true)
    assertTrue(unknownSenderEntity.isSyncedToCloud)
    assertEquals(MessageSender.COACH, unknownSenderEntity.toChatMessage().sender)
  }

  @Test
  fun formatCoachErrorMessage_surfacesAppCheckAndNetworkErrorsDistinctly() {
    val appCheckErr = IllegalStateException("HTTP 403 App Check token is invalid")
    assertTrue(StudyCoachService.isAppCheckFailure(appCheckErr))
    val appCheckMsg = StudyCoachService.formatCoachErrorMessage(appCheckErr)
    assertTrue(appCheckMsg.contains("403", ignoreCase = true))
    assertTrue(appCheckMsg.contains("App verification", ignoreCase = true))

    val diagErr = StudyCoachService.AppCheckDiagnosticException("reCAPTCHA site key mismatch")
    val diagMsg = StudyCoachService.formatCoachErrorMessage(diagErr)
    assertTrue(diagMsg.contains("reCAPTCHA site key mismatch"))

    val networkErr = java.net.UnknownHostException("Unable to resolve host")
    assertFalse(StudyCoachService.isAppCheckFailure(networkErr))
    val networkMsg = StudyCoachService.formatCoachErrorMessage(networkErr)
    assertTrue(networkMsg.contains("internet connection", ignoreCase = true))

    val genericErr = IllegalStateException("Model not found in region")
    val genericMsg = StudyCoachService.formatCoachErrorMessage(genericErr)
    assertTrue(genericMsg.contains("Model not found in region"))
  }

  @Test
  fun isTransientServerErrorMessage_onlyRetriesTransientErrors() {
    assertTrue(StudyCoachService.isTransientServerErrorMessage("503 Service Unavailable"))
    assertTrue(StudyCoachService.isTransientServerErrorMessage("429 Too Many Requests"))
    assertFalse(StudyCoachService.isTransientServerErrorMessage("403 App Check attestation failed"))
    assertFalse(StudyCoachService.isTransientServerErrorMessage("400 Invalid thinking level"))
  }

  @Test
  fun buildLiveContextBlock_includesStudentProfileEnrollmentsAndCourseDetails() {
    val session = UserSession(
      username = "Junaid",
      email = "junaid@example.com",
      userId = "CH-10001",
      grindField = "Mobile App Development",
      experienceLevel = "Intermediate",
      isEmailVerified = true,
    )
    val course = com.example.data.CourseEntity(
      id = "c1",
      title = "Jetpack Compose Mastery",
      category = "Mobile Development",
      subtitle = "Build modern Android apps",
      description = "Learn Compose from scratch.",
      instructor = "Junaid",
      duration = "6 Weeks",
      level = "Intermediate",
      price = "PKR 2,000",
      originalPrice = "PKR 4,000",
      rating = 4.9,
      reviewCount = 12,
      enrolledStudents = "150",
      colorHex = 0xFF3B82F6L,
      drawableName = "img_course_tech",
    )
    val enrollment = com.example.data.EnrollmentEntity(
      id = 1L,
      courseId = 1L,
      courseTitle = "Jetpack Compose Mastery",
      price = "PKR 2,000",
      username = "Junaid",
      userId = "CH-10001",
      userEmail = "junaid@example.com",
      status = "Accepted",
    )
    val request = com.example.data.CourseRequestEntity(
      id = "r1",
      username = "Junaid",
      userId = "CH-10001",
      userEmail = "junaid@example.com",
      requestedTitle = "Kotlin Multiplatform",
      details = "Share code across Android and iOS",
      preferredLevel = "Intermediate",
      status = "Approved",
    )

    val context = StudyCoachService.buildLiveContextBlock(
      courses = listOf(course),
      userSession = session,
      enrollments = listOf(enrollment),
      courseRequest = request,
    )

    assertTrue(context.contains("CH-10001"))
    assertTrue(context.contains("Mobile App Development"))
    assertTrue(context.contains("Jetpack Compose Mastery"))
    assertTrue(context.contains("was PKR 4,000"))
    assertTrue(context.contains("Status = Accepted"))
    assertTrue(context.contains("Kotlin Multiplatform"))
  }
}
