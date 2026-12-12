package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.util.UUID

class FirebaseFirestoreServiceRuleTest : FirestoreEmulatorTestBase() {

  @Before
  fun wireServiceInstances() {
    FirebaseFirestoreService.setTestInstances(firestore, auth)
  }

  @Test
  fun saveUserToCloudSuspend_authenticatedOwner_writesAndReadsOwnProfile() = runBlocking {
    val aliceUid = signInTestUser(ALICE_EMAIL)
    val uniqueSuffix = UUID.randomUUID().toString().take(8)
    val user = UserEntity(
      username = "alice_$uniqueSuffix",
      passwordHash = "GOOGLE_AUTH_TOKEN",
      userId = "CH-G-$uniqueSuffix",
      email = ALICE_EMAIL,
      isAdmin = false,
      isEmailVerified = true,
      interests = "Android",
      grindField = "Mobile",
      experienceLevel = "Intermediate",
      hasCompletedOnboarding = true,
    )

    withTimeout(DEFAULT_TIMEOUT_MS) {
      FirebaseFirestoreService.saveUserToCloudSuspend(user)
    }

    val snapshot = withTimeout(DEFAULT_TIMEOUT_MS) {
      firestore.collection("users")
        .whereEqualTo("authUid", aliceUid)
        .get()
        .await()
    }
    assertTrue(snapshot.documents.any { it.getString("username") == user.username })
  }

  @Test
  fun saveEnrollmentToCloudSuspend_authenticatedOwner_createsPendingEnrollment() = runBlocking {
    val aliceUid = signInTestUser(ALICE_EMAIL)
    val uniqueTid = "TID-${UUID.randomUUID().toString().take(8)}"
    val enrollment = EnrollmentEntity(
      id = 101L,
      username = "alice_student",
      userId = "CH-G-10001",
      userEmail = ALICE_EMAIL,
      courseId = 55L,
      courseTitle = "Kotlin Jetpack Compose",
      price = "PKR 5,000",
      paymentMethod = "EasyPaisa",
      transactionId = uniqueTid,
      status = "Pending",
      receiptImage = "",
    )

    withTimeout(DEFAULT_TIMEOUT_MS) {
      FirebaseFirestoreService.saveEnrollmentToCloudSuspend(enrollment)
    }

    val snapshot = withTimeout(DEFAULT_TIMEOUT_MS) {
      firestore.collection("enrollments")
        .whereEqualTo("authUid", aliceUid)
        .get()
        .await()
    }
    assertTrue(snapshot.documents.any { it.getString("transactionId") == uniqueTid })
  }

  @Test
  fun saveReviewToCloudSuspend_authenticatedOwner_createsReview() = runBlocking {
    signInTestUser(ALICE_EMAIL)
    val uniqueComment = "Great course ${UUID.randomUUID().toString().take(8)}"
    val review = ReviewEntity(
      id = System.currentTimeMillis(),
      courseId = "course_kotlin",
      authorName = "Alice",
      role = "Student",
      rating = 5.0f,
      comment = uniqueComment,
      timestamp = System.currentTimeMillis(),
    )

    withTimeout(DEFAULT_TIMEOUT_MS) {
      FirebaseFirestoreService.saveReviewToCloudSuspend(review)
    }

    val snapshot = withTimeout(DEFAULT_TIMEOUT_MS) {
      firestore.collection("reviews")
        .whereEqualTo("courseId", "course_kotlin")
        .get()
        .await()
    }
    assertTrue(snapshot.documents.any { it.getString("comment") == uniqueComment })
  }

  @Test
  fun submitCourseRequestSuspend_authenticatedOwner_createsCourseRequest() = runBlocking {
    val aliceUid = signInTestUser(ALICE_EMAIL)
    val reqId = "req_${UUID.randomUUID().toString().take(8)}"
    val request = CourseRequestEntity(
      id = reqId,
      username = "alice_student",
      userId = "CH-G-10001",
      userEmail = ALICE_EMAIL,
      requestedTitle = "Firebase Security Architecture",
      details = "Please add a dedicated rules course",
      preferredLevel = "Intermediate",
      status = "Under Review",
    )

    withTimeout(DEFAULT_TIMEOUT_MS) {
      FirebaseFirestoreService.submitCourseRequestSuspend(request)
    }

    val snapshot = withTimeout(DEFAULT_TIMEOUT_MS) {
      firestore.collection("course_requests")
        .whereEqualTo("authUid", aliceUid)
        .get()
        .await()
    }
    assertTrue(snapshot.documents.any { it.getString("id") == reqId })
  }

  @Test
  fun getEnrollmentById_crossUserAccess_failsWithPermissionDenied() = runBlocking {
    signInTestUser(ALICE_EMAIL)
    val uniqueTid = "TID-${UUID.randomUUID().toString().take(8)}"
    val enrollment = EnrollmentEntity(
      id = 202L,
      username = "alice_student",
      userId = "CH-G-10001",
      userEmail = ALICE_EMAIL,
      courseId = 77L,
      courseTitle = "Android Security",
      price = "PKR 4,000",
      paymentMethod = "EasyPaisa",
      transactionId = uniqueTid,
      status = "Pending",
      receiptImage = "",
    )
    withTimeout(DEFAULT_TIMEOUT_MS) {
      FirebaseFirestoreService.saveEnrollmentToCloudSuspend(enrollment)
    }
    val docId = FirebaseFirestoreService.getEnrollmentDocId(enrollment)

    signInTestUser(BOB_EMAIL)
    try {
      withTimeout(DEFAULT_TIMEOUT_MS) {
        firestore.collection("enrollments").document(docId).get().await()
      }
      fail("Expected PERMISSION_DENIED for cross-user enrollment read")
    } catch (e: Exception) {
      val firestoreException = checkNotNull(e.unwrapFirestoreException()) {
        "Expected FirebaseFirestoreException, got $e"
      }
      assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreException.code)
    }
  }

  @Test
  fun observeUsers_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
    auth.signOut()

    val usersFlow = callbackFlow {
      val registration = firestore.collection("users").addSnapshotListener { snapshot, error ->
        if (error != null) {
          close(error)
          return@addSnapshotListener
        }
        if (snapshot != null) {
          trySend(snapshot.documents.size)
        }
      }
      awaitClose { registration.remove() }
    }

    try {
      withTimeout(FLOW_TIMEOUT_MS) {
        usersFlow.first()
      }
      fail("Expected PERMISSION_DENIED when querying users unauthenticated")
    } catch (e: Exception) {
      val firestoreException = checkNotNull(e.unwrapFirestoreException()) {
        "Expected nested FirebaseFirestoreException, got $e"
      }
      assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreException.code)
    }
  }

  private companion object {
    const val ALICE_EMAIL = "alice@test.com"
    const val BOB_EMAIL = "bob@test.com"
    const val DEFAULT_TIMEOUT_MS = 5000L
    const val FLOW_TIMEOUT_MS = 3000L
  }
}
