package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.util.GoogleAuthHelper
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

/**
 * FirebaseFirestoreService manages real-time worldwide cloud synchronization
 * for Users, Courses, Enrollments, Reviews, Promo Codes, and Course Requests
 * using Google Cloud Firestore Enterprise Edition (`R.string.firestore_database_id`).
 */
object FirebaseFirestoreService {
  private const val TAG = "FirebaseFirestore"

  private const val COLLECTION_USERS = "users"
  private const val COLLECTION_COURSES = "courses"
  private const val COLLECTION_ENROLLMENTS = "enrollments"
  private const val COLLECTION_REVIEWS = "reviews"
  private const val COLLECTION_PROMO_CODES = "promo_codes"
  private const val COLLECTION_COURSE_REQUESTS = "course_requests"
  private const val COLLECTION_APP_UPDATES = "app_updates"
  private const val COLLECTION_PASSWORD_RESET_OTPS = "password_reset_otps"
  private const val COLLECTION_EMAIL_VERIFICATION_OTPS = "email_verification_otps"
  private const val COLLECTION_COACH_CHATS = "coach_chats"
  private const val SUBCOLLECTION_COACH_MESSAGES = "messages"
  private const val BREVO_SMTP_URL = "https://api.brevo.com/v3/smtp/email"

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val coachSyncMutex = Mutex()

  @Volatile
  private var databaseId: String? = null

  @Volatile
  private var firestoreOverride: FirebaseFirestore? = null

  @Volatile
  private var authOverride: FirebaseAuth? = null

  /**
   * Initializes Firestore with the provisioned enterprise database ID (`R.string.firestore_database_id`).
   * Must be called once from MainActivity.onCreate() before any Firestore operations.
   */
  fun init(context: Context) {
    val appContext = context.applicationContext
    databaseId = appContext.getString(R.string.firestore_database_id)
  }

  /**
   * Test-only injection hook for Robolectric + local Firebase Emulator integration tests.
   */
  fun setTestInstances(db: FirebaseFirestore?, auth: FirebaseAuth?) {
    firestoreOverride = db
    authOverride = auth
  }

  private fun authInstance(): FirebaseAuth? {
    authOverride?.let { return it }
    return try {
      Firebase.auth
    } catch (e: Exception) {
      Log.w(TAG, "FirebaseAuth unavailable: ${e.message}")
      null
    }
  }

  private val firestore: FirebaseFirestore?
    get() {
      firestoreOverride?.let { return it }
      return try {
        val dbId = databaseId ?: run {
          val appCtx = FirebaseApp.getInstance().applicationContext
          appCtx.getString(R.string.firestore_database_id).also { databaseId = it }
        }
        val instance = FirebaseFirestore.getInstance(dbId)
        try {
          val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()
          instance.firestoreSettings = settings
        } catch (_: IllegalStateException) {
          // Settings already applied after first use
        }
        instance
      } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize FirebaseFirestore: ${e.message}")
        null
      }
    }

  private fun currentUser(): FirebaseUser? = authInstance()?.currentUser

  fun isAuthenticated(): Boolean = currentUser() != null

  private fun requireUserId(): String {
    return currentUser()?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun isCurrentUserMasterOwnerAdmin(): Boolean {
    val user = currentUser() ?: return false
    val email = user.email?.trim()?.lowercase().orEmpty()
    return user.isEmailVerified && email == UserEntity.MASTER_OWNER_ADMIN_EMAIL
  }

  private fun isCurrentUserAdmin(): Boolean = isCurrentUserMasterOwnerAdmin()

  private fun safeString(doc: DocumentSnapshot, field: String, default: String = ""): String {
    return when (val v = doc.get(field)) {
      is String -> v
      is Number -> v.toString()
      else -> default
    }
  }

  private fun safeBoolean(doc: DocumentSnapshot, field: String, default: Boolean = false): Boolean {
    return when (val v = doc.get(field)) {
      is Boolean -> v
      is String -> v.equals("true", ignoreCase = true)
      else -> default
    }
  }

  private fun safeLong(doc: DocumentSnapshot, field: String, default: Long = 0L): Long {
    return when (val v = doc.get(field)) {
      is Number -> v.toLong()
      is com.google.firebase.Timestamp -> v.toDate().time
      is String -> v.trim().toLongOrNull() ?: default
      else -> default
    }
  }

  private fun safeDouble(doc: DocumentSnapshot, field: String, default: Double = 0.0): Double {
    return when (val v = doc.get(field)) {
      is Number -> v.toDouble()
      is String -> v.trim().toDoubleOrNull() ?: default
      else -> default
    }
  }

  private fun sanitizeDocId(raw: String): String {
    val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
    return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }
  }

  fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
      ?: causes.firstOrNull { it !is CancellationException }
      ?: exception

    val currentUser = currentUser()
    val providerInfoList = currentUser?.providerData?.map { provider ->
      JSONObject().apply {
        put("providerId", provider.providerId)
        put("email", provider.email)
      }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
      put("userId", currentUser?.uid)
      put("email", currentUser?.email)
      put("emailVerified", currentUser?.isEmailVerified)
      put("tenantId", currentUser?.tenantId)
      put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
      put("error", rootError.message ?: rootError.toString())
      put("operationType", operationType.value)
      put("path", path)
      put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
  }

  /**
   * Checks whether an authenticated Google Sign-In session is active (never uses anonymous auth).
   */
  fun ensureFirebaseAuth(): Boolean {
    return isAuthenticated()
  }

  /**
   * Deterministic Firestore document ID for an enrollment across any phone.
   */
  fun getEnrollmentDocId(enrollment: EnrollmentEntity): String {
    return if (enrollment.transactionId.isNotBlank()) {
      sanitizeDocId("enroll_${enrollment.transactionId}")
    } else {
      val userKey = (if (enrollment.userId.isNotBlank()) enrollment.userId else enrollment.username)
        .lowercase().replace(Regex("[^a-zA-Z0-9_]"), "_")
      val courseKey = enrollment.courseTitle.lowercase().replace(Regex("[^a-zA-Z0-9_]"), "_")
      sanitizeDocId("enroll_${userKey}_${courseKey}")
    }
  }

  fun mapDocToUserEntity(doc: DocumentSnapshot, explicitIdentifier: String? = null): UserEntity {
    val originalUsername = safeString(doc, "username", doc.id).ifBlank { doc.id }
    var originalEmail = safeString(doc, "email", "")
    var isEmailVerified = safeBoolean(doc, "isEmailVerified", false)
    val passwordHash = safeString(doc, "passwordHash", "")
    val userId = safeString(doc, "userId", "CH-${(10000..99999).random()}").ifBlank { "CH-${(10000..99999).random()}" }

    if (originalEmail.endsWith("@coursehub.edu", ignoreCase = true)) {
      originalEmail = ""
      isEmailVerified = false
    }

    val isGoogleAccount = UserEntity.isGoogleAccountCredentials(passwordHash = passwordHash, userId = userId)
    val isMasterOwner = isGoogleAccount && originalEmail.trim().equals(UserEntity.MASTER_OWNER_ADMIN_EMAIL, ignoreCase = true)
    // Strictly enforce only 1 Master Owner Admin (junaidallied6@gmail.com signed in via Google)
    val isAdmin = isMasterOwner
    val isProtectedAccount = isMasterOwner || isGoogleAccount
    if (isProtectedAccount) {
      isEmailVerified = true
    }

    val createdAt = safeLong(doc, "createdAt", System.currentTimeMillis())
    val isExplicitlyDisabled = safeBoolean(doc, "isAccountDisabled", false)
    val isExpired = !isProtectedAccount && !isEmailVerified && (System.currentTimeMillis() - createdAt > 30L * 24 * 60 * 60 * 1000L)
    val isAccountDisabled = if (isProtectedAccount) false else (isExplicitlyDisabled || isExpired)
    val lastReminderAt = safeLong(doc, "lastReminderAt", 0L)
    val deletionRequestedAt = safeLong(doc, "deletionRequestedAt", 0L)
    val deletionGraceEndsAt = safeLong(doc, "deletionGraceEndsAt", 0L)
    val deletionEmailsSentDays = safeLong(doc, "deletionEmailsSentDays", 0L).toInt()
    val lastDeletionEmailSentAt = safeLong(doc, "lastDeletionEmailSentAt", 0L)

    val username = if (explicitIdentifier != null && !explicitIdentifier.contains("@")) explicitIdentifier.trim() else originalUsername
    val email = if (explicitIdentifier != null && explicitIdentifier.contains("@")) explicitIdentifier.trim() else originalEmail

    return UserEntity(
      username = username,
      passwordHash = passwordHash,
      userId = userId,
      email = email,
      isAdmin = isAdmin,
      createdAt = createdAt,
      isEmailVerified = isEmailVerified,
      isAccountDisabled = isAccountDisabled,
      lastReminderAt = lastReminderAt,
      interests = safeString(doc, "interests", ""),
      grindField = safeString(doc, "grindField", ""),
      experienceLevel = safeString(doc, "experienceLevel", ""),
      hasCompletedOnboarding = safeBoolean(doc, "hasCompletedOnboarding", false),
      deletionRequestedAt = deletionRequestedAt,
      deletionGraceEndsAt = deletionGraceEndsAt,
      deletionEmailsSentDays = deletionEmailsSentDays,
      lastDeletionEmailSentAt = lastDeletionEmailSentAt,
    )
  }

  /**
   * Starts listening to user accounts in Firebase Firestore in real-time (auth-gated).
   */
  fun startUserSyncListener(courseDao: CourseDao): ListenerRegistration? {
    val uid = currentUser()?.uid ?: return null
    val db = firestore ?: return null
    return try {
      val query = if (isCurrentUserAdmin()) {
        db.collection(COLLECTION_USERS)
      } else {
        db.collection(COLLECTION_USERS).whereEqualTo("authUid", uid)
      }
      query.addSnapshotListener { snapshots, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, COLLECTION_USERS)
          return@addSnapshotListener
        }
        if (snapshots != null) {
          scope.launch {
            for (change in snapshots.documentChanges) {
              if (change.type == DocumentChange.Type.REMOVED) {
                val removedDoc = change.document
                val removedUsername = safeString(removedDoc, "username", removedDoc.id)
                val removedEmail = safeString(removedDoc, "email", "")
                val removedPasswordHash = safeString(removedDoc, "passwordHash", "")
                val removedUserId = safeString(removedDoc, "userId", "")
                val isRemovedMasterOwner =
                  UserEntity.isGoogleAccountCredentials(removedPasswordHash, removedUserId) &&
                    removedEmail.trim().equals(UserEntity.MASTER_OWNER_ADMIN_EMAIL, ignoreCase = true)
                if (!isRemovedMasterOwner) {
                  courseDao.deleteUserByUsername(removedUsername)
                }
              }
            }
            val users = snapshots.documents.mapNotNull { doc ->
              try {
                val mapped = mapDocToUserEntity(doc)
                if (mapped.username.equals("junaid", ignoreCase = true) && !mapped.isGoogleAccount()) {
                  null
                } else {
                  mapped
                }
              } catch (_: Exception) {
                null
              }
            }
            if (users.isNotEmpty()) {
              courseDao.insertUsers(users)
              courseDao.deleteLegacyPasswordAdminStub()
              courseDao.demoteNonMasterAdmins()
              Log.d(TAG, "Synced ${users.size} users from Firebase Firestore")
            }
          }
        }
      }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_USERS)
      null
    }
  }

  /**
   * Pushes user account to Firebase Firestore (requires authenticated Firebase user).
   */
  fun saveUserToCloud(user: UserEntity) {
    val uid = currentUser()?.uid ?: return
    val db = firestore ?: return
    scope.launch {
      saveUserToCloudSuspend(user, uid, db)
    }
  }

  suspend fun saveUserToCloudSuspend(user: UserEntity, uidOverride: String? = null, dbOverride: FirebaseFirestore? = null) {
    val uid = uidOverride ?: requireUserId()
    val db = dbOverride ?: firestore ?: throw IllegalStateException("Firestore unavailable")
    val docId = sanitizeDocId(user.username.lowercase())
    val path = "$COLLECTION_USERS/$docId"
    val isProtectedAccount = user.isExemptFromAutoDisable()
    val userMap = hashMapOf(
      "authUid" to uid,
      "username" to user.username,
      "passwordHash" to user.passwordHash,
      "userId" to user.userId,
      "email" to user.email,
      "email_lowercase" to user.email.trim().lowercase(),
      "isAdmin" to user.isMasterOwnerAdmin(),
      "createdAt" to user.createdAt,
      "isEmailVerified" to (if (isProtectedAccount) true else user.isEmailVerified),
      "isAccountDisabled" to (if (isProtectedAccount) false else user.isAccountDisabled),
      "lastReminderAt" to user.lastReminderAt,
      "interests" to user.interests,
      "grindField" to user.grindField,
      "experienceLevel" to user.experienceLevel,
      "hasCompletedOnboarding" to user.hasCompletedOnboarding,
      "updatedAt" to FieldValue.serverTimestamp(),
    )
    try {
      db.collection(COLLECTION_USERS).document(docId)
        .set(userMap, SetOptions.merge())
        .await()
      Log.d(TAG, "User '${user.username}' saved to Firebase Firestore successfully")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      throw e
    }
  }

  /**
   * Initializes real-time snapshot listener on the 'courses' collection in Firestore (auth-gated).
   */
  fun startCourseSyncListener(courseDao: CourseDao): ListenerRegistration? {
    if (!isAuthenticated()) return null
    val db = firestore ?: return null
    return try {
      db.collection(COLLECTION_COURSES).addSnapshotListener { snapshots, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, COLLECTION_COURSES)
          return@addSnapshotListener
        }

        if (snapshots != null) {
          scope.launch {
            for (change in snapshots.documentChanges) {
              if (change.type == DocumentChange.Type.REMOVED) {
                val removedId = change.document.getString("id") ?: change.document.id
                courseDao.deleteCourseById(removedId)
              }
            }

            val cloudCourses = mutableListOf<CourseEntity>()
            for (doc in snapshots.documents) {
              try {
                val courseId = doc.getString("id") ?: doc.id
                val isActive = doc.getBoolean("isActive") ?: true
                if (courseId in CloudSyncService.SYSTEM_COURSE_IDS || !isActive) {
                  courseDao.deleteCourseById(courseId)
                  if (courseId in CloudSyncService.SYSTEM_COURSE_IDS && isCurrentUserAdmin()) {
                    db.collection(COLLECTION_COURSES).document(doc.id).delete()
                  }
                  continue
                }
                cloudCourses.add(
                  CourseEntity(
                    id = courseId,
                    title = doc.getString("title") ?: "",
                    category = doc.getString("category") ?: "General",
                    subtitle = doc.getString("subtitle") ?: "",
                    description = doc.getString("description") ?: "",
                    instructor = doc.getString("instructor") ?: "",
                    duration = doc.getString("duration") ?: "",
                    level = doc.getString("level") ?: "All Levels",
                    price = doc.getString("price") ?: "$0.00",
                    originalPrice = doc.getString("originalPrice") ?: "",
                    rating = doc.getDouble("rating") ?: 0.0,
                    reviewCount = (doc.getLong("reviewCount") ?: 0L).toInt(),
                    enrolledStudents = doc.getString("enrolledStudents") ?: "",
                    colorHex = doc.getLong("colorHex") ?: 0xFF3B82F6,
                    drawableName = doc.getString("drawableName") ?: "tech",
                    accessUrl = doc.getString("accessUrl") ?: "",
                    summary = doc.getString("summary") ?: "",
                    objectives = doc.getString("objectives") ?: "",
                    whatYouWillLearn = doc.getString("whatYouWillLearn") ?: "",
                    imageUrls = doc.getString("imageUrls") ?: "",
                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                    isActive = true,
                  )
                )
              } catch (e: Exception) {
                Log.e(TAG, "Error mapping course doc: ${e.message}")
              }
            }

            if (cloudCourses.isNotEmpty()) {
              courseDao.insertCourses(cloudCourses)
              Log.d(TAG, "Successfully synced ${cloudCourses.size} active courses from Firestore")
            }
          }
        }
      }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_COURSES)
      null
    }
  }

  /**
   * Pushes a course to Firestore cloud database (Admin only).
   */
  fun saveCourseToCloud(course: CourseEntity) {
    if (!isAuthenticated()) return
    val db = firestore ?: return
    scope.launch {
      try {
        saveCourseToCloudSuspend(course, db)
      } catch (_: Exception) {
        // Logged in saveCourseToCloudSuspend
      }
    }
  }

  suspend fun saveCourseToCloudSuspend(course: CourseEntity, dbOverride: FirebaseFirestore? = null) {
    requireUserId()
    val db = dbOverride ?: firestore ?: throw IllegalStateException("Firestore unavailable")
    val docId = sanitizeDocId(course.id)
    val path = "$COLLECTION_COURSES/$docId"
    val courseMap = hashMapOf(
      "id" to docId,
      "title" to course.title,
      "category" to course.category,
      "subtitle" to course.subtitle,
      "description" to course.description,
      "instructor" to course.instructor,
      "duration" to course.duration,
      "level" to course.level,
      "price" to course.price,
      "originalPrice" to course.originalPrice,
      "rating" to course.rating,
      "reviewCount" to course.reviewCount,
      "enrolledStudents" to course.enrolledStudents,
      "colorHex" to course.colorHex,
      "drawableName" to course.drawableName,
      "accessUrl" to course.accessUrl,
      "summary" to course.summary,
      "objectives" to course.objectives,
      "whatYouWillLearn" to course.whatYouWillLearn,
      "imageUrls" to course.imageUrls,
      "createdAt" to course.createdAt,
      "isActive" to course.isActive,
      "updatedAt" to FieldValue.serverTimestamp(),
    )
    try {
      db.collection(COLLECTION_COURSES).document(docId)
        .set(courseMap, SetOptions.merge())
        .await()
      Log.d(TAG, "Course '${course.title}' synced to Firestore successfully")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      throw e
    }
  }

  /**
   * Deactivates and deletes a course from Firestore cloud database (Admin only).
   */
  fun deleteCourseFromCloud(courseId: String) {
    if (!isAuthenticated()) return
    val db = firestore ?: return
    val docId = sanitizeDocId(courseId)
    val path = "$COLLECTION_COURSES/$docId"
    scope.launch {
      try {
        runCatching {
          db.collection(COLLECTION_COURSES).document(docId)
            .update(
              mapOf(
                "isActive" to false,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        }
        db.collection(COLLECTION_COURSES).document(docId).delete().await()
        Log.d(TAG, "Course '$docId' deactivated and deleted from Firestore")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, path)
      }
    }
  }

  /**
   * Starts listening to student enrollments in Firestore (auth-gated and scoped).
   */
  fun startEnrollmentSyncListener(context: Context, courseDao: CourseDao): ListenerRegistration? {
    val uid = currentUser()?.uid ?: return null
    val db = firestore ?: return null
    val sessionManager = SessionManager(context)
    return try {
      val query = if (isCurrentUserAdmin()) {
        db.collection(COLLECTION_ENROLLMENTS)
      } else {
        db.collection(COLLECTION_ENROLLMENTS).whereEqualTo("authUid", uid)
      }
      query.addSnapshotListener { snapshots, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, COLLECTION_ENROLLMENTS)
          return@addSnapshotListener
        }

        if (snapshots != null && !snapshots.isEmpty) {
          scope.launch {
            val firestoreEnrollments = snapshots.documents.mapNotNull { doc ->
              try {
                EnrollmentEntity(
                  id = safeLong(doc, "id", 0L),
                  username = safeString(doc, "username", "Student").ifBlank { "Student" },
                  userId = safeString(doc, "userId", ""),
                  userEmail = safeString(doc, "userEmail", ""),
                  courseId = safeLong(doc, "courseId", 0L),
                  courseTitle = safeString(doc, "courseTitle", ""),
                  price = safeString(doc, "price", ""),
                  paymentMethod = safeString(doc, "paymentMethod", "EasyPaisa").ifBlank { "EasyPaisa" },
                  transactionId = safeString(doc, "transactionId", ""),
                  enrolledAt = safeLong(doc, "enrolledAt", System.currentTimeMillis()),
                  status = safeString(doc, "status", "Pending").ifBlank { "Pending" },
                  receiptImage = safeString(doc, "receiptImage", ""),
                )
              } catch (e: Exception) {
                Log.e(TAG, "Error parsing enrollment doc: ${e.message}")
                null
              }
            }

            if (firestoreEnrollments.isNotEmpty()) {
              val localEnrollments = courseDao.getAllEnrollmentsList()
              val session = sessionManager.getCachedSession()
              val currentUserId = session?.userId
              val currentUserEmail = session?.email?.trim()?.lowercase()
              val currentUserIsAdmin = session?.isAdmin ?: false

              var syncedCount = 0
              for (cloud in firestoreEnrollments) {
                val matchedLocal = localEnrollments.firstOrNull { local ->
                  CloudSyncService.isSameEnrollment(cloud, local)
                }
                if (matchedLocal != null) {
                  val statusChanged = !cloud.status.equals(matchedLocal.status, ignoreCase = true)
                  if (statusChanged) {
                    if (!currentUserIsAdmin && (cloud.userId == currentUserId || cloud.userEmail.trim().lowercase() == currentUserEmail)) {
                      com.example.util.NotificationHelper.showEnrollmentStatusUserNotification(
                        context = context,
                        username = cloud.username,
                        courseTitle = cloud.courseTitle,
                        isAccepted = cloud.status.equals("Accepted", ignoreCase = true),
                        enrollmentId = matchedLocal.id
                      )
                    }
                  }

                  val merged = cloud.copy(
                    id = matchedLocal.id,
                    userId = if (cloud.userId.isNotBlank()) cloud.userId else matchedLocal.userId,
                    userEmail = if (cloud.userEmail.isNotBlank()) cloud.userEmail else matchedLocal.userEmail,
                    username = if (cloud.username.isNotBlank()) cloud.username else matchedLocal.username,
                  )
                  courseDao.insertEnrollment(merged)
                  syncedCount++
                } else {
                  if (currentUserIsAdmin && cloud.status.equals("Pending", ignoreCase = true) && cloud.userId != currentUserId) {
                    com.example.util.NotificationHelper.showNewEnrollmentAdminNotification(
                      context = context,
                      username = cloud.username,
                      userId = cloud.userId,
                      courseTitle = cloud.courseTitle,
                      amount = cloud.price,
                      enrollmentId = cloud.id
                    )
                  }

                  val newLocal = cloud.copy(id = 0)
                  courseDao.insertEnrollment(newLocal)
                  syncedCount++
                }
              }
              Log.d(TAG, "Reconciled $syncedCount enrollments from Firestore to Room DB")
            }
          }
        }
      }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_ENROLLMENTS)
      null
    }
  }

  /**
   * Uploads an enrollment request to Firestore cloud.
   */
  fun saveEnrollmentToCloud(enrollment: EnrollmentEntity) {
    val uid = currentUser()?.uid ?: return
    val db = firestore ?: return
    scope.launch {
      try {
        saveEnrollmentToCloudSuspend(enrollment, uid, db)
      } catch (_: Exception) {
        // Logged in saveEnrollmentToCloudSuspend
      }
    }
  }

  suspend fun saveEnrollmentToCloudSuspend(
    enrollment: EnrollmentEntity,
    uidOverride: String? = null,
    dbOverride: FirebaseFirestore? = null,
  ) {
    val uid = uidOverride ?: requireUserId()
    val db = dbOverride ?: firestore ?: throw IllegalStateException("Firestore unavailable")
    val docId = getEnrollmentDocId(enrollment)
    val path = "$COLLECTION_ENROLLMENTS/$docId"
    val map = hashMapOf(
      "authUid" to uid,
      "id" to enrollment.id,
      "username" to enrollment.username,
      "userId" to enrollment.userId,
      "userEmail" to enrollment.userEmail,
      "courseId" to enrollment.courseId,
      "courseTitle" to enrollment.courseTitle,
      "price" to enrollment.price,
      "paymentMethod" to enrollment.paymentMethod,
      "transactionId" to enrollment.transactionId,
      "enrolledAt" to enrollment.enrolledAt,
      "status" to enrollment.status,
      "receiptImage" to enrollment.receiptImage,
      "updatedAt" to FieldValue.serverTimestamp(),
    )
    try {
      db.collection(COLLECTION_ENROLLMENTS).document(docId)
        .set(map, SetOptions.merge())
        .await()
      Log.d(TAG, "Enrollment uploaded to Firestore with docId $docId (Status: ${enrollment.status})")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      throw e
    }
  }

  /**
   * Updates an enrollment status in Firestore (Admin only).
   */
  fun updateEnrollmentStatusInCloud(enrollment: EnrollmentEntity, newStatus: String) {
    if (!isAuthenticated()) return
    val db = firestore ?: return
    scope.launch {
      try {
        updateEnrollmentStatusInCloudSuspend(enrollment, newStatus, db)
      } catch (_: Exception) {
        // Logged in updateEnrollmentStatusInCloudSuspend
      }
    }
  }

  suspend fun updateEnrollmentStatusInCloudSuspend(
    enrollment: EnrollmentEntity,
    newStatus: String,
    dbOverride: FirebaseFirestore? = null,
  ) {
    requireUserId()
    val db = dbOverride ?: firestore ?: throw IllegalStateException("Firestore unavailable")
    val docId = getEnrollmentDocId(enrollment)
    val path = "$COLLECTION_ENROLLMENTS/$docId"
    try {
      db.collection(COLLECTION_ENROLLMENTS).document(docId)
        .set(
          mapOf(
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          SetOptions.merge()
        )
        .await()
      Log.d(TAG, "Enrollment status updated to $newStatus in Firestore doc $docId")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      throw e
    }
  }

  /**
   * Starts listening to student reviews across all courses (auth-gated).
   */
  fun startReviewSyncListener(courseDao: CourseDao): ListenerRegistration? {
    if (!isAuthenticated()) return null
    val db = firestore ?: return null
    return try {
      db.collection(COLLECTION_REVIEWS).addSnapshotListener { snapshots, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, COLLECTION_REVIEWS)
          return@addSnapshotListener
        }

        if (snapshots != null) {
          scope.launch {
            val reviews = snapshots.documents.mapNotNull { doc ->
              try {
                ReviewEntity(
                  id = doc.getLong("id") ?: (doc.id.hashCode().toLong().let { if (it < 0) -it else it }),
                  courseId = doc.getString("courseId") ?: "",
                  authorName = doc.getString("authorName") ?: "Student",
                  role = doc.getString("role") ?: "Student",
                  rating = (doc.getDouble("rating") ?: 5.0).toFloat(),
                  comment = doc.getString("comment") ?: "",
                  timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                )
              } catch (e: Exception) {
                Log.e(TAG, "Error parsing review doc: ${e.message}")
                null
              }
            }

            try {
              val validCloudIds = reviews.map { it.id }.toSet()
              val localReviews = courseDao.getAllReviewsList()
              for (local in localReviews) {
                if (local.id !in validCloudIds) {
                  courseDao.deleteReview(local)
                }
              }
            } catch (e: Exception) {
              Log.e(TAG, "Error pruning deleted reviews: ${e.message}")
            }

            if (reviews.isNotEmpty()) {
              courseDao.insertReviews(reviews)
              Log.d(TAG, "Synced ${reviews.size} reviews from Firestore")
            }
          }
        }
      }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_REVIEWS)
      null
    }
  }

  /**
   * Pushes a new student review to Firestore cloud (requires authenticated user).
   */
  fun saveReviewToCloud(review: ReviewEntity) {
    val uid = currentUser()?.uid ?: return
    val db = firestore ?: return
    scope.launch {
      try {
        saveReviewToCloudSuspend(review, uid, db)
      } catch (_: Exception) {
        // Logged in saveReviewToCloudSuspend
      }
    }
  }

  suspend fun saveReviewToCloudSuspend(
    review: ReviewEntity,
    uidOverride: String? = null,
    dbOverride: FirebaseFirestore? = null,
  ) {
    val uid = uidOverride ?: requireUserId()
    val db = dbOverride ?: firestore ?: throw IllegalStateException("Firestore unavailable")
    val docId = sanitizeDocId("review_${review.courseId}_${review.authorName}_${review.timestamp}")
    val path = "$COLLECTION_REVIEWS/$docId"
    val map = hashMapOf(
      "authUid" to uid,
      "id" to review.id,
      "courseId" to review.courseId,
      "authorName" to review.authorName,
      "role" to review.role,
      "rating" to review.rating.toDouble(),
      "comment" to review.comment,
      "timestamp" to review.timestamp,
      "createdAt" to FieldValue.serverTimestamp(),
    )
    try {
      db.collection(COLLECTION_REVIEWS).document(docId)
        .set(map, SetOptions.merge())
        .await()
      Log.d(TAG, "Review uploaded to Firestore successfully")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      throw e
    }
  }

  /**
   * One-shot fetch of enrollments from Firebase Firestore (auth-gated and scoped).
   */
  suspend fun fetchAllEnrollmentsFromFirestore(courseDao: CourseDao): CloudSyncService.SyncResult {
    val uid = currentUser()?.uid ?: return CloudSyncService.SyncResult(false, 0, "Sign in with Google to sync enrollments.")
    val db = firestore ?: return CloudSyncService.SyncResult(false, 0, "Firestore service not initialized")
    return try {
      val query = if (isCurrentUserAdmin()) {
        db.collection(COLLECTION_ENROLLMENTS)
      } else {
        db.collection(COLLECTION_ENROLLMENTS).whereEqualTo("authUid", uid)
      }
      val snapshot = query.get().await()
      val firestoreEnrollments = snapshot.documents.mapNotNull { doc ->
        try {
          EnrollmentEntity(
            id = safeLong(doc, "id", 0L),
            username = safeString(doc, "username", "Student").ifBlank { "Student" },
            userId = safeString(doc, "userId", ""),
            userEmail = safeString(doc, "userEmail", ""),
            courseId = safeLong(doc, "courseId", 0L),
            courseTitle = safeString(doc, "courseTitle", ""),
            price = safeString(doc, "price", ""),
            paymentMethod = safeString(doc, "paymentMethod", "EasyPaisa").ifBlank { "EasyPaisa" },
            transactionId = safeString(doc, "transactionId", ""),
            enrolledAt = safeLong(doc, "enrolledAt", System.currentTimeMillis()),
            status = safeString(doc, "status", "Pending").ifBlank { "Pending" },
            receiptImage = safeString(doc, "receiptImage", ""),
          )
        } catch (_: Exception) {
          null
        }
      }

      if (firestoreEnrollments.isNotEmpty()) {
        val localEnrollments = courseDao.getAllEnrollmentsList()
        for (cloud in firestoreEnrollments) {
          val matchedLocal = localEnrollments.firstOrNull { local ->
            CloudSyncService.isSameEnrollment(cloud, local)
          }
          if (matchedLocal != null) {
            val merged = cloud.copy(
              id = matchedLocal.id,
              userId = if (cloud.userId.isNotBlank()) cloud.userId else matchedLocal.userId,
              userEmail = if (cloud.userEmail.isNotBlank()) cloud.userEmail else matchedLocal.userEmail,
              username = if (cloud.username.isNotBlank()) cloud.username else matchedLocal.username,
            )
            courseDao.insertEnrollment(merged)
          } else {
            val newLocal = cloud.copy(id = 0)
            courseDao.insertEnrollment(newLocal)
          }
        }
        Log.d(TAG, "One-shot fetch reconciled ${firestoreEnrollments.size} enrollments from Firestore")
      }
      CloudSyncService.SyncResult(true, firestoreEnrollments.size, null)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_ENROLLMENTS)
      val msg = when {
        e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true ->
          "Permission denied while syncing enrollments. Please verify your Google Sign-In session."
        e.message?.contains("offline", ignoreCase = true) == true ->
          "Offline: Could not connect to Google Firebase Firestore."
        else -> e.message ?: "Cloud sync failed"
      }
      CloudSyncService.SyncResult(false, 0, msg)
    }
  }

  /**
   * One-shot fetch of all courses from Firebase Firestore (auth-gated).
   */
  suspend fun fetchAllCoursesFromFirestore(courseDao: CourseDao) {
    if (!isAuthenticated()) return
    val db = firestore ?: return
    try {
      val snapshot = db.collection(COLLECTION_COURSES).get().await()
      val courses = mutableListOf<CourseEntity>()
      for (doc in snapshot.documents) {
        try {
          val courseId = doc.getString("id") ?: doc.id
          val isActive = doc.getBoolean("isActive") ?: true
          if (courseId in CloudSyncService.SYSTEM_COURSE_IDS || !isActive) {
            courseDao.deleteCourseById(courseId)
            continue
          }
          courses.add(
            CourseEntity(
              id = courseId,
              title = doc.getString("title") ?: "",
              category = doc.getString("category") ?: "General",
              subtitle = doc.getString("subtitle") ?: "",
              description = doc.getString("description") ?: "",
              instructor = doc.getString("instructor") ?: "",
              duration = doc.getString("duration") ?: "",
              level = doc.getString("level") ?: "All Levels",
              price = doc.getString("price") ?: "$0.00",
              originalPrice = doc.getString("originalPrice") ?: "",
              rating = doc.getDouble("rating") ?: 0.0,
              reviewCount = (doc.getLong("reviewCount") ?: 0L).toInt(),
              enrolledStudents = doc.getString("enrolledStudents") ?: "",
              colorHex = doc.getLong("colorHex") ?: 0xFF3B82F6,
              drawableName = doc.getString("drawableName") ?: "tech",
              accessUrl = doc.getString("accessUrl") ?: "",
              summary = doc.getString("summary") ?: "",
              objectives = doc.getString("objectives") ?: "",
              whatYouWillLearn = doc.getString("whatYouWillLearn") ?: "",
              imageUrls = doc.getString("imageUrls") ?: "",
              createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
              isActive = true,
            )
          )
        } catch (e: Exception) {
          Log.e(TAG, "Error parsing course doc: ${e.message}")
        }
      }
      if (courses.isNotEmpty()) {
        courseDao.insertCourses(courses)
        Log.d(TAG, "One-shot fetch loaded ${courses.size} active courses from Firestore")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_COURSES)
    }
  }

  /**
   * One-shot fetch of user accounts from Firebase Firestore (auth-gated and scoped).
   */
  suspend fun fetchAllUsersFromFirestore(courseDao: CourseDao) {
    val uid = currentUser()?.uid ?: return
    val db = firestore ?: return
    try {
      val query = if (isCurrentUserMasterOwnerAdmin()) {
        db.collection(COLLECTION_USERS)
      } else {
        db.collection(COLLECTION_USERS).whereEqualTo("authUid", uid)
      }
      val snapshot = query.get().await()
      val users = snapshot.documents.mapNotNull { doc ->
        try {
          val mapped = mapDocToUserEntity(doc)
          if (mapped.username.equals("junaid", ignoreCase = true) && !mapped.isGoogleAccount()) {
            null
          } else {
            mapped
          }
        } catch (_: Exception) {
          null
        }
      }
      if (users.isNotEmpty()) {
        courseDao.insertUsers(users)
        courseDao.deleteLegacyPasswordAdminStub()
        courseDao.demoteNonMasterAdmins()
        Log.d(TAG, "One-shot fetch loaded ${users.size} users from Firestore")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_USERS)
    }
  }

  /**
   * Ensures ONLY junaidallied6@gmail.com (signed in with Google) holds admin privileges in Firestore,
   * removing any legacy password-based "junaid" stub and demoting any non-master admin docs.
   */
  suspend fun enforceSingleMasterAdminInFirestore(courseDao: CourseDao) {
    if (!isCurrentUserMasterOwnerAdmin()) return
    val db = firestore ?: return
    try {
      val snapshot = db.collection(COLLECTION_USERS).get().await()
      for (doc in snapshot.documents) {
        val uname = safeString(doc, "username", doc.id).trim()
        val email = safeString(doc, "email", "").trim()
        val passwordHash = safeString(doc, "passwordHash", "")
        val userId = safeString(doc, "userId", "")
        val isGoogle = UserEntity.isGoogleAccountCredentials(passwordHash = passwordHash, userId = userId)
        val isMasterOwner = isGoogle && email.equals(UserEntity.MASTER_OWNER_ADMIN_EMAIL, ignoreCase = true)

        if (!isMasterOwner && uname.equals("junaid", ignoreCase = true) && !isGoogle) {
          runCatching { doc.reference.delete().await() }
          courseDao.deleteLegacyPasswordAdminStub()
        } else if (!isMasterOwner && safeBoolean(doc, "isAdmin", false)) {
          runCatching {
            doc.reference.update(
              mapOf(
                "isAdmin" to false,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            ).await()
          }
          courseDao.demoteNonMasterAdmins()
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "enforceSingleMasterAdminInFirestore skipped: ${e.message}")
    }
  }

  /**
   * Queries Firestore to find a user by username or email (scoped to authenticated user unless Admin).
   */
  suspend fun findUserOnFirestore(identifier: String, courseDao: CourseDao? = null): UserEntity? = withContext(Dispatchers.IO) {
    val uid = currentUser()?.uid ?: return@withContext null
    val db = firestore ?: return@withContext null
    val clean = identifier.trim().lowercase()
    if (clean.isBlank()) return@withContext null

    try {
      if (isCurrentUserAdmin()) {
        val docId = sanitizeDocId(clean)
        val doc = db.collection(COLLECTION_USERS).document(docId).get().await()
        if (doc.exists()) {
          val user = mapDocToUserEntity(doc, identifier)
          courseDao?.insertUser(user)
          return@withContext user
        }
        val snapshotLower = db.collection(COLLECTION_USERS)
          .whereEqualTo("email_lowercase", clean)
          .get()
          .await()
        if (!snapshotLower.isEmpty) {
          val doc2 = snapshotLower.documents.first()
          val user = mapDocToUserEntity(doc2, identifier)
          courseDao?.insertUser(user)
          return@withContext user
        }
      } else {
        val ownSnapshot = db.collection(COLLECTION_USERS)
          .whereEqualTo("authUid", uid)
          .get()
          .await()
        val matchedDoc = ownSnapshot.documents.firstOrNull { d ->
          val uname = d.getString("username").orEmpty().trim().lowercase()
          val uemail = d.getString("email").orEmpty().trim().lowercase()
          uname == clean || uemail == clean
        }
        if (matchedDoc != null) {
          val user = mapDocToUserEntity(matchedDoc, identifier)
          courseDao?.insertUser(user)
          return@withContext user
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_USERS)
    }
    null
  }

  /**
   * Deletes a review from Firestore cloud database.
   */
  fun deleteReviewFromCloud(courseId: String, reviewAuthor: String, timestamp: Long? = null) {
    if (!isAuthenticated()) return
    val db = firestore ?: return
    scope.launch {
      try {
        if (timestamp != null) {
          val exactDocId = sanitizeDocId("review_${courseId}_${reviewAuthor}_${timestamp}")
          db.collection(COLLECTION_REVIEWS).document(exactDocId).delete().await()
        }
        val matchingDocs = db.collection(COLLECTION_REVIEWS)
          .whereEqualTo("courseId", courseId)
          .get()
          .await()
        for (doc in matchingDocs.documents) {
          val docAuthor = doc.getString("authorName").orEmpty()
          val docTimestamp = doc.getLong("timestamp")
          if (docAuthor.equals(reviewAuthor, ignoreCase = true) && (timestamp == null || docTimestamp == timestamp)) {
            db.collection(COLLECTION_REVIEWS).document(doc.id).delete().await()
          }
        }
        Log.d(TAG, "Review by '$reviewAuthor' for course '$courseId' deleted from Firestore")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, COLLECTION_REVIEWS)
      }
    }
  }

  /**
   * Broadcasts a new app release / update announcement across all users (Admin only).
   */
  suspend fun broadcastAppUpdate(
    versionName: String,
    versionCode: Int,
    title: String,
    releaseNotes: String,
    releaseUrl: String = "https://github.com/muhammad-junaid-ags-developer/CourseHub/releases",
  ): Boolean = withContext(Dispatchers.IO) {
    if (!isAuthenticated()) return@withContext false
    val db = firestore ?: return@withContext false
    val path = "$COLLECTION_APP_UPDATES/latest"
    try {
      val map = hashMapOf(
        "versionName" to versionName.trim(),
        "versionCode" to versionCode,
        "title" to title.trim(),
        "releaseNotes" to releaseNotes.trim(),
        "releaseUrl" to releaseUrl.trim().ifBlank { "https://github.com/muhammad-junaid-ags-developer/CourseHub/releases" },
        "timestamp" to System.currentTimeMillis(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection(COLLECTION_APP_UPDATES).document("latest").set(map, SetOptions.merge()).await()
      Log.d(TAG, "Broadcasted app update $versionName to Firestore")
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      false
    }
  }

  suspend fun fetchLatestAppUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
    if (!isAuthenticated()) return@withContext null
    val db = firestore ?: return@withContext null
    val path = "$COLLECTION_APP_UPDATES/latest"
    try {
      val doc = db.collection(COLLECTION_APP_UPDATES).document("latest").get().await()
      if (doc.exists()) {
        AppUpdateInfo(
          versionName = doc.getString("versionName") ?: "",
          versionCode = (doc.getLong("versionCode") ?: 0L).toInt(),
          title = doc.getString("title") ?: "CourseHub Update Available",
          releaseNotes = doc.getString("releaseNotes") ?: "",
          releaseUrl = doc.getString("releaseUrl") ?: "https://github.com/muhammad-junaid-ags-developer/CourseHub/releases",
          timestamp = doc.getLong("timestamp") ?: 0L,
        )
      } else null
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      null
    }
  }

  fun listenToLatestAppUpdate(onUpdate: (AppUpdateInfo?) -> Unit): ListenerRegistration? {
    if (!isAuthenticated()) return null
    val db = firestore ?: return null
    val path = "$COLLECTION_APP_UPDATES/latest"
    return try {
      db.collection(COLLECTION_APP_UPDATES).document("latest")
        .addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.GET, path)
            return@addSnapshotListener
          }
          if (snapshot != null && snapshot.exists()) {
            val info = AppUpdateInfo(
              versionName = snapshot.getString("versionName") ?: "",
              versionCode = (snapshot.getLong("versionCode") ?: 0L).toInt(),
              title = snapshot.getString("title") ?: "CourseHub Update Available",
              releaseNotes = snapshot.getString("releaseNotes") ?: "",
              releaseUrl = snapshot.getString("releaseUrl") ?: "https://github.com/muhammad-junaid-ags-developer/CourseHub/releases",
              timestamp = snapshot.getLong("timestamp") ?: 0L,
            )
            onUpdate(info)
          } else {
            onUpdate(null)
          }
        }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      null
    }
  }

  // ==========================================
  // PROMO CODE CLOUD ENGINE
  // ==========================================

  private val inMemoryPromoCodes = ConcurrentHashMap<String, PromoCode>()
  private var promoListenerCallback: ((List<PromoCode>) -> Unit)? = null

  fun listenToPromoCodes(onUpdate: (List<PromoCode>) -> Unit): ListenerRegistration? {
    promoListenerCallback = onUpdate
    if (inMemoryPromoCodes.isNotEmpty()) {
      onUpdate(inMemoryPromoCodes.values.sortedByDescending { it.createdAt })
    }

    if (!isAuthenticated() || !isCurrentUserAdmin()) return null
    val db = firestore ?: return null
    return try {
      db.collection(COLLECTION_PROMO_CODES)
        .addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_PROMO_CODES)
            return@addSnapshotListener
          }
          if (snapshot != null) {
            val list = snapshot.documents.mapNotNull { doc ->
              try {
                @Suppress("UNCHECKED_CAST")
                val rawUsedBy = doc.get("usedBy") as? List<String> ?: emptyList()
                val promo = PromoCode(
                  code = doc.getString("code") ?: doc.id,
                  discountType = doc.getString("discountType") ?: "PERCENT",
                  discountValue = (doc.get("discountValue") as? Number)?.toDouble() ?: 0.0,
                  maxTotalUses = (doc.getLong("maxTotalUses") ?: 100L).toInt(),
                  currentUses = (doc.getLong("currentUses") ?: 0L).toInt(),
                  active = doc.getBoolean("active") ?: true,
                  usedBy = rawUsedBy,
                  createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                  expiresAt = doc.getLong("expiresAt") ?: 0L,
                )
                inMemoryPromoCodes[promo.code] = promo
                promo
              } catch (e: Exception) {
                Log.e(TAG, "Error mapping promo doc ${doc.id}: ${e.message}")
                null
              }
            }.sortedByDescending { it.createdAt }
            onUpdate(list)
          }
        }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_PROMO_CODES)
      null
    }
  }

  fun savePromoCode(promo: PromoCode, onComplete: (Boolean) -> Unit = {}) {
    savePromoCodeWithReason(promo) { success, _ -> onComplete(success) }
  }

  fun savePromoCodeWithReason(promo: PromoCode, onComplete: (Boolean, String?) -> Unit = { _, _ -> }) {
    val cleanCode = sanitizeDocId(promo.code.trim().uppercase())
    if (cleanCode.isBlank()) {
      onComplete(false, "Promo code name cannot be empty.")
      return
    }
    if (promo.discountValue <= 0.0) {
      onComplete(false, "Discount value must be greater than zero.")
      return
    }

    val updatedPromo = promo.copy(code = cleanCode)
    inMemoryPromoCodes[cleanCode] = updatedPromo
    promoListenerCallback?.invoke(inMemoryPromoCodes.values.sortedByDescending { it.createdAt })

    if (!isAuthenticated()) {
      onComplete(true, null)
      return
    }
    val db = firestore ?: run {
      onComplete(true, null)
      return
    }

    val path = "$COLLECTION_PROMO_CODES/$cleanCode"
    scope.launch {
      try {
        val map = hashMapOf(
          "code" to cleanCode,
          "discountType" to updatedPromo.discountType.uppercase(),
          "discountValue" to updatedPromo.discountValue,
          "maxTotalUses" to updatedPromo.maxTotalUses,
          "currentUses" to updatedPromo.currentUses,
          "active" to updatedPromo.active,
          "usedBy" to updatedPromo.usedBy,
          "createdAt" to updatedPromo.createdAt,
          "expiresAt" to updatedPromo.expiresAt,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_PROMO_CODES).document(cleanCode)
          .set(map, SetOptions.merge())
          .await()
        Log.d(TAG, "Promo code '$cleanCode' synchronized to Firestore")
        withContext(Dispatchers.Main) { onComplete(true, null) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, path)
        withContext(Dispatchers.Main) { onComplete(true, null) }
      }
    }
  }

  fun togglePromoCodeStatus(code: String, active: Boolean, onComplete: (Boolean) -> Unit = {}) {
    val cleanCode = sanitizeDocId(code.trim().uppercase())
    inMemoryPromoCodes[cleanCode]?.let {
      inMemoryPromoCodes[cleanCode] = it.copy(active = active)
      promoListenerCallback?.invoke(inMemoryPromoCodes.values.sortedByDescending { p -> p.createdAt })
    }

    if (!isAuthenticated()) {
      onComplete(true)
      return
    }
    val db = firestore ?: run { onComplete(true); return }
    val path = "$COLLECTION_PROMO_CODES/$cleanCode"
    scope.launch {
      try {
        db.collection(COLLECTION_PROMO_CODES).document(cleanCode)
          .update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp()))
          .await()
        withContext(Dispatchers.Main) { onComplete(true) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        withContext(Dispatchers.Main) { onComplete(true) }
      }
    }
  }

  fun deletePromoCode(code: String, onComplete: (Boolean) -> Unit = {}) {
    val cleanCode = sanitizeDocId(code.trim().uppercase())
    inMemoryPromoCodes.remove(cleanCode)
    promoListenerCallback?.invoke(inMemoryPromoCodes.values.sortedByDescending { it.createdAt })

    if (!isAuthenticated()) {
      onComplete(true)
      return
    }
    val db = firestore ?: run { onComplete(true); return }
    val path = "$COLLECTION_PROMO_CODES/$cleanCode"
    scope.launch {
      try {
        db.collection(COLLECTION_PROMO_CODES).document(cleanCode).delete().await()
        Log.d(TAG, "Promo code '$cleanCode' deleted")
        withContext(Dispatchers.Main) { onComplete(true) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, path)
        withContext(Dispatchers.Main) { onComplete(true) }
      }
    }
  }

  fun validatePromoCode(
    rawCode: String,
    userId: String,
    originalPriceText: String,
    onResult: (PromoValidationResult) -> Unit,
  ) {
    val cleanCode = sanitizeDocId(rawCode.trim().uppercase())
    if (cleanCode.isBlank()) {
      onResult(PromoValidationResult.Invalid("Please enter a promo code."))
      return
    }

    val db = firestore
    scope.launch {
      try {
        var promo: PromoCode? = inMemoryPromoCodes[cleanCode]

        if (db != null && isAuthenticated()) {
          val path = "$COLLECTION_PROMO_CODES/$cleanCode"
          try {
            val doc = db.collection(COLLECTION_PROMO_CODES).document(cleanCode).get().await()
            if (doc.exists()) {
              @Suppress("UNCHECKED_CAST")
              val usedBy = doc.get("usedBy") as? List<String> ?: emptyList()
              promo = PromoCode(
                code = cleanCode,
                discountType = doc.getString("discountType") ?: "PERCENT",
                discountValue = (doc.get("discountValue") as? Number)?.toDouble() ?: 0.0,
                maxTotalUses = (doc.getLong("maxTotalUses") ?: 100L).toInt(),
                currentUses = (doc.getLong("currentUses") ?: 0L).toInt(),
                active = doc.getBoolean("active") ?: true,
                usedBy = usedBy,
                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                expiresAt = doc.getLong("expiresAt") ?: 0L,
              )
              inMemoryPromoCodes[cleanCode] = promo
            }
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
          }
        }

        if (promo == null) {
          withContext(Dispatchers.Main) {
            onResult(PromoValidationResult.Invalid("Promo code '$cleanCode' does not exist."))
          }
          return@launch
        }

        if (!promo.active) {
          withContext(Dispatchers.Main) {
            onResult(PromoValidationResult.Invalid("Promo code '$cleanCode' is currently disabled."))
          }
          return@launch
        }

        if (promo.isExpired) {
          val expFormatted = promo.getExpirationFormatted()
          withContext(Dispatchers.Main) {
            onResult(PromoValidationResult.Invalid("Promo code '$cleanCode' expired on $expFormatted."))
          }
          return@launch
        }

        if (promo.currentUses >= promo.maxTotalUses) {
          withContext(Dispatchers.Main) {
            onResult(PromoValidationResult.Invalid("Promo code '$cleanCode' has reached its limit of ${promo.maxTotalUses} redemptions."))
          }
          return@launch
        }

        val userIdentifier = userId.trim()
        if (userIdentifier.isNotBlank() && promo.hasBeenUsedBy(userIdentifier)) {
          withContext(Dispatchers.Main) {
            onResult(PromoValidationResult.Invalid("You have already redeemed '$cleanCode'. Only 1 use allowed per account."))
          }
          return@launch
        }

        val (discountAmount, finalPrice) = promo.calculateDiscount(originalPriceText)
        val formattedDiscount = if (promo.discountType.equals("PERCENT", ignoreCase = true)) {
          "${promo.discountValue.toInt()}%"
        } else {
          "PKR %,.0f".format(promo.discountValue)
        }

        withContext(Dispatchers.Main) {
          onResult(
            PromoValidationResult.Valid(
              promo = promo,
              discountAmount = discountAmount,
              finalPrice = finalPrice,
              message = "Promo code '$cleanCode' applied! You saved $formattedDiscount",
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "validatePromoCode error: ${e.message}")
        withContext(Dispatchers.Main) {
          onResult(PromoValidationResult.Invalid("Failed to validate promo code: ${e.message ?: "Unknown error"}"))
        }
      }
    }
  }

  fun recordPromoCodeRedemption(code: String, userId: String, onComplete: (Boolean) -> Unit = {}) {
    val cleanCode = sanitizeDocId(code.trim().uppercase())
    val userIdentifier = userId.trim()
    if (cleanCode.isBlank()) {
      onComplete(false)
      return
    }

    inMemoryPromoCodes[cleanCode]?.let { existing ->
      val updated = existing.copy(
        currentUses = existing.currentUses + 1,
        usedBy = existing.usedBy + userIdentifier,
      )
      inMemoryPromoCodes[cleanCode] = updated
      promoListenerCallback?.invoke(inMemoryPromoCodes.values.sortedByDescending { it.createdAt })
    }

    if (!isAuthenticated()) {
      onComplete(true)
      return
    }
    val db = firestore ?: run { onComplete(true); return }
    val path = "$COLLECTION_PROMO_CODES/$cleanCode"
    scope.launch {
      try {
        db.collection(COLLECTION_PROMO_CODES).document(cleanCode)
          .update(
            "currentUses", FieldValue.increment(1),
            "usedBy", FieldValue.arrayUnion(userIdentifier),
          )
          .await()
        Log.d(TAG, "Promo code '$cleanCode' recorded redemption by '$userIdentifier'")
        withContext(Dispatchers.Main) { onComplete(true) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        withContext(Dispatchers.Main) { onComplete(true) }
      }
    }
  }

  // ==========================================
  // FORGOT PASSWORD & OTP CLOUD ENGINE
  // ==========================================

  private val brevoHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .build()
  }

  sealed class OtpSendResult {
    data class Success(
      val email: String,
      val username: String,
      val otpCode: String,
      val expiresAt: Long,
      val emailSentViaBrevo: Boolean = false,
      val deliveryNote: String = "",
    ) : OtpSendResult()
    data class UserNotFound(val email: String) : OtpSendResult()
    data class Error(val message: String) : OtpSendResult()
  }

  sealed class OtpVerifyResult {
    data class Success(val email: String, val username: String) : OtpVerifyResult()
    data class Expired(val message: String) : OtpVerifyResult()
    data class InvalidCode(val attemptsRemaining: Int) : OtpVerifyResult()
    data class MaxAttemptsExceeded(val message: String) : OtpVerifyResult()
    data class Error(val message: String) : OtpVerifyResult()
  }

  sealed class PasswordResetResult {
    data class Success(val message: String) : PasswordResetResult()
    data class Error(val message: String) : PasswordResetResult()
  }

  private fun sendOtpEmailViaBrevo(
    recipientEmail: String,
    recipientUsername: String,
    otpCode: String,
  ): Pair<Boolean, String> {
    val apiKey = BuildConfig.BREVO_API_KEY.trim()
    if (apiKey.isBlank() || apiKey == "YOUR_BREVO_API_KEY") {
      Log.w(TAG, "BREVO_API_KEY is not configured in Secrets panel yet.")
      return false to "BREVO_API_KEY not set in Secrets panel (using Firebase OTP preview)."
    }

    val senderEmail = BuildConfig.BREVO_SENDER_EMAIL.trim().ifBlank { "junaidallied6@gmail.com" }

    return try {
      val htmlBody = """
        <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 520px; margin: 0 auto; background-color: #0F172A; color: #F8FAFC; padding: 32px; border-radius: 16px; border: 1px solid #1E293B;">
          <h2 style="color: #38BDF8; margin-top: 0;">CourseHub Password Reset</h2>
          <p style="color: #CBD5E1; font-size: 15px; line-height: 1.6;">
            Hello <strong>@$recipientUsername</strong>,<br/>
            We received a request to reset the password for your CourseHub student account linked to <strong>$recipientEmail</strong>.
          </p>
          <div style="background-color: #1E293B; border: 1px solid #38BDF8; border-radius: 12px; padding: 20px; text-align: center; margin: 24px 0;">
            <div style="font-size: 12px; text-transform: uppercase; letter-spacing: 1.5px; color: #94A3B8; margin-bottom: 8px;">Your 6-Digit Verification Code</div>
            <div style="font-size: 32px; font-weight: bold; letter-spacing: 8px; color: #38BDF8; font-family: monospace;">$otpCode</div>
          </div>
          <p style="color: #94A3B8; font-size: 13px; line-height: 1.5;">
            This code is valid for <strong>10 minutes</strong> and allows up to 5 verification attempts. Do not share this code with anyone.
          </p>
        </div>
      """.trimIndent()

      val payload = JSONObject().apply {
        put("sender", JSONObject().apply {
          put("name", "CourseHub Security")
          put("email", senderEmail)
        })
        put("to", JSONArray().apply {
          put(JSONObject().apply {
            put("email", recipientEmail)
            put("name", recipientUsername)
          })
        })
        put("subject", "$otpCode is your CourseHub password reset code")
        put("htmlContent", htmlBody)
      }

      val requestBody = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
      val request = Request.Builder()
        .url(BREVO_SMTP_URL)
        .addHeader("accept", "application/json")
        .addHeader("api-key", apiKey)
        .addHeader("content-type", "application/json")
        .post(requestBody)
        .build()

      brevoHttpClient.newCall(request).execute().use { response ->
        val responseBody = response.body?.string().orEmpty()
        if (response.isSuccessful) {
          true to "6-digit verification code sent to $recipientEmail via Brevo."
        } else {
          Log.e(TAG, "Brevo API error (${response.code}): $responseBody")
          false to "Brevo API returned HTTP ${response.code}. Check BREVO_API_KEY and verified sender ($senderEmail)."
        }
      }
    } catch (e: Exception) {
      Log.e(TAG, "sendOtpEmailViaBrevo exception: ${e.message}", e)
      false to "Email dispatch error: ${e.message ?: "Network failure"}"
    }
  }

  suspend fun requestPasswordResetOtp(email: String, courseDao: CourseDao? = null): OtpSendResult = withContext(Dispatchers.IO) {
    val uid = currentUser()?.uid
      ?: return@withContext OtpSendResult.Error("Please sign in with Google first to manage your account.")
    val db = firestore ?: return@withContext OtpSendResult.Error("Firebase is currently unavailable.")
    val cleanEmail = email.trim().lowercase()
    if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
      return@withContext OtpSendResult.Error("Please enter a valid email address.")
    }

    val docId = sanitizeDocId(cleanEmail)
    val path = "$COLLECTION_PASSWORD_RESET_OTPS/$docId"
    try {
      val matchedUser = findUserOnFirestore(cleanEmail, courseDao)
        ?: courseDao?.getUserByEmail(cleanEmail)
        ?: CloudSyncService.PERMANENT_ACCOUNTS.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }

      if (matchedUser == null) {
        return@withContext OtpSendResult.UserNotFound(cleanEmail)
      }

      val otpCode = (100000..999999).random().toString()
      val now = System.currentTimeMillis()
      val expiresAt = now + (10 * 60 * 1000L)

      val (sentViaBrevo, deliveryMessage) = sendOtpEmailViaBrevo(
        recipientEmail = cleanEmail,
        recipientUsername = matchedUser.username,
        otpCode = otpCode,
      )

      val otpRecord = hashMapOf(
        "authUid" to uid,
        "email" to cleanEmail,
        "username" to matchedUser.username,
        "otpCode" to otpCode,
        "createdAt" to now,
        "expiresAt" to expiresAt,
        "verified" to false,
        "used" to false,
        "attempts" to 0,
        "sentViaBrevo" to sentViaBrevo,
      )

      db.collection(COLLECTION_PASSWORD_RESET_OTPS).document(docId)
        .set(otpRecord)
        .await()

      OtpSendResult.Success(
        email = cleanEmail,
        username = matchedUser.username,
        otpCode = otpCode,
        expiresAt = expiresAt,
        emailSentViaBrevo = sentViaBrevo,
        deliveryNote = deliveryMessage,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      OtpSendResult.Error("Failed to initiate password reset: ${e.message ?: "Unknown Firebase error"}")
    }
  }

  suspend fun verifyPasswordResetOtp(email: String, enteredOtp: String): OtpVerifyResult = withContext(Dispatchers.IO) {
    if (!isAuthenticated()) return@withContext OtpVerifyResult.Error("Please sign in with Google first.")
    val db = firestore ?: return@withContext OtpVerifyResult.Error("Firebase is unavailable.")
    val cleanEmail = email.trim().lowercase()
    val cleanOtp = enteredOtp.trim()

    if (cleanOtp.length != 6) {
      return@withContext OtpVerifyResult.InvalidCode(attemptsRemaining = 5)
    }

    val docId = sanitizeDocId(cleanEmail)
    val path = "$COLLECTION_PASSWORD_RESET_OTPS/$docId"
    try {
      val doc = db.collection(COLLECTION_PASSWORD_RESET_OTPS).document(docId).get().await()
      if (!doc.exists()) {
        return@withContext OtpVerifyResult.Error("No active verification code found for this email. Please request a new code.")
      }

      val used = doc.getBoolean("used") ?: false
      if (used) {
        return@withContext OtpVerifyResult.Error("This verification code has already been used. Please request a new code.")
      }

      val expiresAt = doc.getLong("expiresAt") ?: 0L
      if (System.currentTimeMillis() > expiresAt) {
        return@withContext OtpVerifyResult.Expired("This verification code has expired. Please request a new code.")
      }

      val attempts = (doc.getLong("attempts") ?: 0L).toInt()
      if (attempts >= 5) {
        return@withContext OtpVerifyResult.MaxAttemptsExceeded("Maximum verification attempts exceeded. Please request a new verification code.")
      }

      val storedCode = doc.getString("otpCode") ?: ""
      if (storedCode != cleanOtp) {
        val nextAttempts = attempts + 1
        doc.reference.update("attempts", nextAttempts).await()
        val remaining = (5 - nextAttempts).coerceAtLeast(0)
        return@withContext OtpVerifyResult.InvalidCode(attemptsRemaining = remaining)
      }

      doc.reference.update("verified", true).await()
      val username = doc.getString("username") ?: ""
      OtpVerifyResult.Success(cleanEmail, username)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      OtpVerifyResult.Error("Verification failed: ${e.message ?: "Firebase error"}")
    }
  }

  suspend fun updatePasswordInFirebase(
    email: String,
    username: String,
    newPassword: String,
    courseDao: CourseDao,
  ): PasswordResetResult = withContext(Dispatchers.IO) {
    val uid = currentUser()?.uid ?: return@withContext PasswordResetResult.Error("Please sign in with Google first.")
    val db = firestore ?: return@withContext PasswordResetResult.Error("Firebase is unavailable.")
    val cleanEmail = email.trim().lowercase()
    val cleanUser = sanitizeDocId(username.trim().lowercase())
    val cleanPass = newPassword.trim()

    if (cleanPass.length < 4) {
      return@withContext PasswordResetResult.Error("Password must be at least 4 characters long.")
    }

    val otpDocId = sanitizeDocId(cleanEmail)
    val path = "$COLLECTION_PASSWORD_RESET_OTPS/$otpDocId"
    try {
      val otpDoc = db.collection(COLLECTION_PASSWORD_RESET_OTPS).document(otpDocId).get().await()
      if (!otpDoc.exists() || otpDoc.getBoolean("verified") != true || otpDoc.getBoolean("used") == true) {
        return@withContext PasswordResetResult.Error("Security verification expired or invalid. Please verify your OTP again.")
      }

      val userDocRef = db.collection(COLLECTION_USERS).document(cleanUser)
      val userDoc = userDocRef.get().await()
      if (userDoc.exists()) {
        userDocRef.update(
          mapOf(
            "passwordHash" to cleanPass,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val snapshot = db.collection(COLLECTION_USERS).whereEqualTo("authUid", uid).get().await()
        if (!snapshot.isEmpty) {
          snapshot.documents.first().reference.update(
            mapOf(
              "passwordHash" to cleanPass,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }

      otpDoc.reference.update(
        mapOf(
          "used" to true,
          "usedAt" to System.currentTimeMillis(),
        )
      ).await()

      val localUser = courseDao.getUserByUsername(username)
        ?: courseDao.getUserByEmail(email)
      if (localUser != null) {
        courseDao.insertUser(localUser.copy(passwordHash = cleanPass))
      }

      PasswordResetResult.Success("Password updated successfully in Firebase Firestore!")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      PasswordResetResult.Error("Failed to update password in Firebase: ${e.message ?: "Unknown error"}")
    }
  }

  fun sendVerificationEmailViaBrevo(
    recipientEmail: String,
    recipientUsername: String,
    otpCode: String,
  ): Pair<Boolean, String> {
    val apiKey = BuildConfig.BREVO_API_KEY.trim()
    if (apiKey.isBlank() || apiKey == "YOUR_BREVO_API_KEY") {
      return false to "BREVO_API_KEY not set in Secrets panel (using code preview)."
    }

    val senderEmail = BuildConfig.BREVO_SENDER_EMAIL.trim().ifBlank { "junaidallied6@gmail.com" }

    return try {
      val htmlBody = """
        <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 520px; margin: 0 auto; background-color: #0F172A; color: #F8FAFC; padding: 32px; border-radius: 16px; border: 1px solid #1E293B;">
          <h2 style="color: #38BDF8; margin-top: 0;">CourseHub Email Verification</h2>
          <p style="color: #CBD5E1; font-size: 15px; line-height: 1.6;">
            Hello <strong>@$recipientUsername</strong>,<br/>
            Please verify your email address (<strong>$recipientEmail</strong>).
          </p>
          <div style="background-color: #1E293B; border: 1px solid #38BDF8; border-radius: 12px; padding: 20px; text-align: center; margin: 24px 0;">
            <div style="font-size: 32px; font-weight: bold; letter-spacing: 8px; color: #38BDF8; font-family: monospace;">$otpCode</div>
          </div>
        </div>
      """.trimIndent()

      val payload = JSONObject().apply {
        put("sender", JSONObject().apply {
          put("name", "CourseHub Security")
          put("email", senderEmail)
        })
        put("to", JSONArray().apply {
          put(JSONObject().apply {
            put("email", recipientEmail)
            put("name", recipientUsername)
          })
        })
        put("subject", "$otpCode is your CourseHub email verification code")
        put("htmlContent", htmlBody)
      }

      val requestBody = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
      val request = Request.Builder()
        .url(BREVO_SMTP_URL)
        .addHeader("accept", "application/json")
        .addHeader("api-key", apiKey)
        .addHeader("content-type", "application/json")
        .post(requestBody)
        .build()

      brevoHttpClient.newCall(request).execute().use { response ->
        val responseBody = response.body?.string().orEmpty()
        if (response.isSuccessful) {
          true to "6-digit verification code sent to $recipientEmail via Brevo."
        } else {
          Log.e(TAG, "Brevo verification API error (${response.code}): $responseBody")
          false to "Brevo API returned HTTP ${response.code}. Check BREVO_API_KEY and verified sender ($senderEmail)."
        }
      }
    } catch (e: Exception) {
      Log.e(TAG, "sendVerificationEmailViaBrevo exception: ${e.message}", e)
      false to "Email dispatch error: ${e.message ?: "Network failure"}"
    }
  }

  suspend fun requestEmailVerificationOtp(email: String, username: String): OtpSendResult = withContext(Dispatchers.IO) {
    val uid = currentUser()?.uid ?: return@withContext OtpSendResult.Error("Please sign in with Google first.")
    val db = firestore ?: return@withContext OtpSendResult.Error("Firebase is currently unavailable.")
    val cleanEmail = email.trim().lowercase()
    if (cleanEmail.isBlank() || !cleanEmail.contains("@") || cleanEmail.endsWith("@coursehub.edu")) {
      return@withContext OtpSendResult.Error("Please enter a valid personal or work email address.")
    }

    val docId = sanitizeDocId(cleanEmail)
    val path = "$COLLECTION_EMAIL_VERIFICATION_OTPS/$docId"
    try {
      val otpCode = (100000..999999).random().toString()
      val now = System.currentTimeMillis()
      val expiresAt = now + (15 * 60 * 1000L)

      val (sentViaBrevo, deliveryMessage) = sendVerificationEmailViaBrevo(
        recipientEmail = cleanEmail,
        recipientUsername = username,
        otpCode = otpCode,
      )

      val otpRecord = hashMapOf(
        "authUid" to uid,
        "email" to cleanEmail,
        "username" to username,
        "otpCode" to otpCode,
        "createdAt" to now,
        "expiresAt" to expiresAt,
        "verified" to false,
        "used" to false,
        "attempts" to 0,
        "sentViaBrevo" to sentViaBrevo,
      )

      db.collection(COLLECTION_EMAIL_VERIFICATION_OTPS).document(docId)
        .set(otpRecord)
        .await()

      OtpSendResult.Success(
        email = cleanEmail,
        username = username,
        otpCode = otpCode,
        expiresAt = expiresAt,
        emailSentViaBrevo = sentViaBrevo,
        deliveryNote = deliveryMessage,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      OtpSendResult.Error("Failed to initiate email verification: ${e.message ?: "Unknown error"}")
    }
  }

  suspend fun verifyEmailVerificationOtp(
    email: String,
    enteredOtp: String,
    username: String,
    courseDao: CourseDao,
  ): OtpVerifyResult = withContext(Dispatchers.IO) {
    if (!isAuthenticated()) return@withContext OtpVerifyResult.Error("Please sign in with Google first.")
    val db = firestore ?: return@withContext OtpVerifyResult.Error("Firebase is unavailable.")
    val cleanEmail = email.trim().lowercase()
    val cleanOtp = enteredOtp.trim()
    val cleanUser = username.trim()

    if (cleanOtp.length != 6) {
      return@withContext OtpVerifyResult.InvalidCode(attemptsRemaining = 5)
    }

    val docId = sanitizeDocId(cleanEmail)
    val path = "$COLLECTION_EMAIL_VERIFICATION_OTPS/$docId"
    try {
      val doc = db.collection(COLLECTION_EMAIL_VERIFICATION_OTPS).document(docId).get().await()
      if (!doc.exists()) {
        return@withContext OtpVerifyResult.Error("No active verification code found for this email. Please request a new code.")
      }

      val used = doc.getBoolean("used") ?: false
      if (used) {
        return@withContext OtpVerifyResult.Error("This verification code has already been used.")
      }

      val expiresAt = doc.getLong("expiresAt") ?: 0L
      if (System.currentTimeMillis() > expiresAt) {
        return@withContext OtpVerifyResult.Expired("This verification code has expired. Please request a new code.")
      }

      val attempts = (doc.getLong("attempts") ?: 0L).toInt()
      if (attempts >= 5) {
        return@withContext OtpVerifyResult.MaxAttemptsExceeded("Maximum verification attempts exceeded. Please request a new code.")
      }

      val storedCode = doc.getString("otpCode") ?: ""
      if (storedCode != cleanOtp) {
        val nextAttempts = attempts + 1
        doc.reference.update("attempts", nextAttempts).await()
        val remaining = (5 - nextAttempts).coerceAtLeast(0)
        return@withContext OtpVerifyResult.InvalidCode(attemptsRemaining = remaining)
      }

      doc.reference.update(
        mapOf(
          "verified" to true,
          "used" to true,
          "usedAt" to System.currentTimeMillis(),
        )
      ).await()

      val userDocId = sanitizeDocId(cleanUser.lowercase())
      db.collection(COLLECTION_USERS).document(userDocId).update(
        mapOf(
          "email" to cleanEmail,
          "email_lowercase" to cleanEmail,
          "isEmailVerified" to true,
          "isAccountDisabled" to false,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      val localUser = courseDao.getUserByUsername(cleanUser)
      if (localUser != null) {
        courseDao.insertUser(
          localUser.copy(
            email = cleanEmail,
            isEmailVerified = true,
            isAccountDisabled = false,
          )
        )
      }

      OtpVerifyResult.Success(cleanEmail, cleanUser)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      OtpVerifyResult.Error("Verification failed: ${e.message ?: "Firebase error"}")
    }
  }

  suspend fun dismissEmailReminder(username: String, courseDao: CourseDao) = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    val docId = sanitizeDocId(username.trim().lowercase())
    val path = "$COLLECTION_USERS/$docId"
    try {
      if (isAuthenticated()) {
        firestore?.collection(COLLECTION_USERS)?.document(docId)
          ?.update(mapOf("lastReminderAt" to now, "updatedAt" to FieldValue.serverTimestamp()))
          ?.await()
      }
      val local = courseDao.getUserByUsername(username.trim())
      if (local != null) {
        courseDao.insertUser(local.copy(lastReminderAt = now))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
    }
  }

  suspend fun disableAccount(username: String, courseDao: CourseDao) = withContext(Dispatchers.IO) {
    val cleanUsername = username.trim()
    val docId = sanitizeDocId(cleanUsername.lowercase())
    val path = "$COLLECTION_USERS/$docId"
    try {
      val local = courseDao.getUserByUsername(cleanUsername)
      if (local != null && local.isExemptFromAutoDisable()) {
        Log.d(TAG, "Blacklisted Google/Admin account '$cleanUsername' skipped from auto-disable.")
        if (!local.isEmailVerified || local.isAccountDisabled) {
          val healed = local.copy(isEmailVerified = true, isAccountDisabled = false)
          courseDao.insertUser(healed)
          if (isAuthenticated()) {
            firestore?.collection(COLLECTION_USERS)?.document(docId)
              ?.update(
                mapOf(
                  "isEmailVerified" to true,
                  "isAccountDisabled" to false,
                  "updatedAt" to FieldValue.serverTimestamp(),
                )
              )
              ?.await()
          }
        }
        return@withContext
      }

      if (isAuthenticated()) {
        val docRef = firestore?.collection(COLLECTION_USERS)?.document(docId)
        val cloudDoc = docRef?.get()?.await()
        if (cloudDoc != null && cloudDoc.exists()) {
          val cloudEntity = mapDocToUserEntity(cloudDoc)
          if (cloudEntity.isExemptFromAutoDisable()) {
            Log.d(TAG, "Blacklisted Google/Admin cloud account '$cleanUsername' skipped from auto-disable.")
            courseDao.insertUser(cloudEntity.copy(isEmailVerified = true, isAccountDisabled = false))
            return@withContext
          }
        }
        docRef?.update(mapOf("isAccountDisabled" to true, "updatedAt" to FieldValue.serverTimestamp()))?.await()
      }

      if (local != null) {
        courseDao.insertUser(local.copy(isAccountDisabled = true))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
    }
  }

  suspend fun reactivateAccount(username: String, courseDao: CourseDao) = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    val docId = sanitizeDocId(username.trim().lowercase())
    val path = "$COLLECTION_USERS/$docId"
    try {
      if (isAuthenticated()) {
        firestore?.collection(COLLECTION_USERS)?.document(docId)
          ?.update(
            mapOf(
              "isAccountDisabled" to false,
              "createdAt" to now,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          ?.await()
      }
      val local = courseDao.getUserByUsername(username.trim())
      if (local != null) {
        courseDao.insertUser(local.copy(isAccountDisabled = false, createdAt = now))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
    }
  }

  sealed class AccountDeletionActionResult {
    data class GraceScheduled(val username: String, val emailSent: Boolean, val note: String) : AccountDeletionActionResult()
    data class GraceWithdrawn(val username: String) : AccountDeletionActionResult()
    data class PermanentlyDeleted(val username: String, val emailSent: Boolean) : AccountDeletionActionResult()
    data class Error(val message: String) : AccountDeletionActionResult()
  }

  private val deletionProcessorMutex = Mutex()

  private suspend fun findMatchingUserDocRefs(
    db: FirebaseFirestore,
    user: UserEntity,
  ): List<com.google.firebase.firestore.DocumentReference> {
    val refs = linkedMapOf<String, com.google.firebase.firestore.DocumentReference>()
    val cleanUsername = user.username.trim()
    val candidates = listOf(
      sanitizeDocId(cleanUsername.lowercase()),
      sanitizeDocId(cleanUsername),
    ).distinct()

    for (docId in candidates) {
      val ref = db.collection(COLLECTION_USERS).document(docId)
      val snap = runCatching { ref.get().await() }.getOrNull()
      if (snap != null && snap.exists()) {
        refs[ref.path] = ref
      }
    }

    if (cleanUsername.isNotBlank()) {
      val byUsername = runCatching {
        db.collection(COLLECTION_USERS).whereEqualTo("username", cleanUsername).get().await()
      }.getOrNull()
      byUsername?.documents?.forEach { doc ->
        refs[doc.reference.path] = doc.reference
      }
    }

    if (user.userId.isNotBlank()) {
      val byUserId = runCatching {
        db.collection(COLLECTION_USERS).whereEqualTo("userId", user.userId).get().await()
      }.getOrNull()
      byUserId?.documents?.forEach { doc ->
        refs[doc.reference.path] = doc.reference
      }
    }

    return refs.values.toList()
  }

  fun sendAccountDeletionNoticeViaBrevo(
    recipientEmail: String,
    recipientUsername: String,
    dayNumber: Int,
    daysRemaining: Int,
    isFinalDeletion: Boolean = false,
  ): Pair<Boolean, String> {
    if (recipientEmail.isBlank() || !recipientEmail.contains("@") || recipientEmail.endsWith("@coursehub.edu", ignoreCase = true)) {
      return false to "No personal email linked to @$recipientUsername."
    }

    val apiKey = BuildConfig.BREVO_API_KEY.trim()
    if (apiKey.isBlank() || apiKey == "YOUR_BREVO_API_KEY") {
      Log.d(TAG, "Daily deletion email queued for @$recipientUsername ($recipientEmail) - BREVO_API_KEY not configured yet.")
      return false to "Daily email schedule active (configure BREVO_API_KEY in Secrets later to dispatch live emails)."
    }

    val senderEmail = BuildConfig.BREVO_SENDER_EMAIL.trim().ifBlank { "junaidallied6@gmail.com" }
    val subject = if (isFinalDeletion) {
      "CourseHub Notice: Your account @$recipientUsername has been deleted"
    } else {
      "CourseHub Warning (Day $dayNumber of ${UserEntity.DELETION_GRACE_PERIOD_DAYS}): Account @$recipientUsername deletion in $daysRemaining day(s)"
    }

    val htmlBody = if (isFinalDeletion) {
      """
      <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 520px; margin: 0 auto; background-color: #0F172A; color: #F8FAFC; padding: 32px; border-radius: 16px; border: 1px solid #334155;">
        <h2 style="color: #F87171; margin-top: 0;">Account Deleted</h2>
        <p style="color: #CBD5E1; font-size: 15px; line-height: 1.6;">
          Hello <strong>@$recipientUsername</strong>,<br/>
          The 3-day grace period has ended and your CourseHub account has been permanently deleted by an administrator.
        </p>
        <p style="color: #94A3B8; font-size: 13px;">
          If you believe this was in error, contact support at $senderEmail.
        </p>
      </div>
      """.trimIndent()
    } else {
      """
      <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 520px; margin: 0 auto; background-color: #0F172A; color: #F8FAFC; padding: 32px; border-radius: 16px; border: 1px solid #334155;">
        <h2 style="color: #FBBF24; margin-top: 0;">Scheduled Account Deletion Warning (Day $dayNumber of ${UserEntity.DELETION_GRACE_PERIOD_DAYS})</h2>
        <p style="color: #CBD5E1; font-size: 15px; line-height: 1.6;">
          Hello <strong>@$recipientUsername</strong>,<br/>
          An administrator has scheduled your CourseHub account for permanent deletion.
        </p>
        <div style="background-color: #1E293B; border: 1px solid #F59E0B; border-radius: 12px; padding: 18px; margin: 20px 0;">
          <div style="font-size: 18px; font-weight: bold; color: #FDE68A;">$daysRemaining day(s) remaining in grace period</div>
          <div style="font-size: 13px; color: #CBD5E1; margin-top: 6px;">You will receive a daily reminder email each day until the 3-day grace period expires.</div>
        </div>
        <p style="color: #94A3B8; font-size: 13px;">
          To appeal or request withdrawal of this deletion before it completes, please contact <strong>$senderEmail</strong>.
        </p>
      </div>
      """.trimIndent()
    }

    return try {
      val payload = JSONObject().apply {
        put("sender", JSONObject().apply {
          put("name", "CourseHub Security")
          put("email", senderEmail)
        })
        put("to", JSONArray().apply {
          put(JSONObject().apply {
            put("email", recipientEmail)
            put("name", recipientUsername)
          })
        })
        put("subject", subject)
        put("htmlContent", htmlBody)
      }

      val requestBody = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
      val request = Request.Builder()
        .url(BREVO_SMTP_URL)
        .addHeader("accept", "application/json")
        .addHeader("api-key", apiKey)
        .addHeader("content-type", "application/json")
        .post(requestBody)
        .build()

      brevoHttpClient.newCall(request).execute().use { response ->
        val responseBody = response.body?.string().orEmpty()
        if (response.isSuccessful) {
          true to "Daily warning email sent to $recipientEmail via Brevo."
        } else {
          Log.e(TAG, "Brevo deletion email API error (${response.code}): $responseBody")
          false to "Brevo returned HTTP ${response.code}; deletion grace period remains active."
        }
      }
    } catch (e: Exception) {
      Log.e(TAG, "sendAccountDeletionNoticeViaBrevo exception: ${e.message}", e)
      false to "Email dispatch deferred: ${e.message ?: "Network error"}"
    }
  }

  suspend fun scheduleAccountDeletionWithGracePeriod(
    user: UserEntity,
    courseDao: CourseDao,
  ): AccountDeletionActionResult = withContext(Dispatchers.IO) {
    if (!isCurrentUserMasterOwnerAdmin()) {
      return@withContext AccountDeletionActionResult.Error(
        "Only the Master Owner Admin (${UserEntity.MASTER_OWNER_ADMIN_EMAIL}) can schedule account deletion."
      )
    }
    if (user.isMasterOwnerAdmin()) {
      return@withContext AccountDeletionActionResult.Error(
        "Master Owner Admin account (${UserEntity.MASTER_OWNER_ADMIN_EMAIL}) is permanently protected and cannot be deleted."
      )
    }

    val now = System.currentTimeMillis()
    val graceEndsAt = now + UserEntity.DELETION_GRACE_PERIOD_MS
    val cleanEmail = if (user.hasValidRealEmail()) user.email.trim() else ""

    val (emailSent, emailNote) = if (cleanEmail.isNotBlank()) {
      sendAccountDeletionNoticeViaBrevo(
        recipientEmail = cleanEmail,
        recipientUsername = user.username,
        dayNumber = 1,
        daysRemaining = UserEntity.DELETION_GRACE_PERIOD_DAYS,
      )
    } else {
      false to "3-day deletion grace period started (account has no linked email)."
    }

    val emailsSentDays = if (cleanEmail.isNotBlank()) 1 else 0
    val lastSentAt = if (cleanEmail.isNotBlank()) now else 0L

    val updatedUser = user.copy(
      deletionRequestedAt = now,
      deletionGraceEndsAt = graceEndsAt,
      deletionEmailsSentDays = emailsSentDays,
      lastDeletionEmailSentAt = lastSentAt,
    )

    try {
      val db = firestore
      if (isAuthenticated() && db != null) {
        val refs = findMatchingUserDocRefs(db, user)
        val payload = mapOf(
          "deletionRequestedAt" to now,
          "deletionGraceEndsAt" to graceEndsAt,
          "deletionEmailsSentDays" to emailsSentDays,
          "lastDeletionEmailSentAt" to lastSentAt,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        for (ref in refs) {
          ref.update(payload).await()
        }
      }
      courseDao.insertUser(updatedUser)
      AccountDeletionActionResult.GraceScheduled(user.username, emailSent, emailNote)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_USERS/${sanitizeDocId(user.username.lowercase())}")
      courseDao.insertUser(updatedUser)
      AccountDeletionActionResult.Error("Failed to sync grace deletion to cloud: ${e.message ?: "Firestore error"}")
    }
  }

  suspend fun withdrawAccountDeletion(
    user: UserEntity,
    courseDao: CourseDao,
  ): AccountDeletionActionResult = withContext(Dispatchers.IO) {
    if (!isCurrentUserMasterOwnerAdmin()) {
      return@withContext AccountDeletionActionResult.Error(
        "Only the Master Owner Admin (${UserEntity.MASTER_OWNER_ADMIN_EMAIL}) can withdraw account deletion."
      )
    }
    val updatedUser = user.copy(
      deletionRequestedAt = 0L,
      deletionGraceEndsAt = 0L,
      deletionEmailsSentDays = 0,
      lastDeletionEmailSentAt = 0L,
    )
    try {
      val db = firestore
      if (isAuthenticated() && db != null) {
        val refs = findMatchingUserDocRefs(db, user)
        val payload = mapOf(
          "deletionRequestedAt" to 0L,
          "deletionGraceEndsAt" to 0L,
          "deletionEmailsSentDays" to 0,
          "lastDeletionEmailSentAt" to 0L,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        for (ref in refs) {
          ref.update(payload).await()
        }
      }
      courseDao.insertUser(updatedUser)
      AccountDeletionActionResult.GraceWithdrawn(user.username)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_USERS/${sanitizeDocId(user.username.lowercase())}")
      courseDao.insertUser(updatedUser)
      AccountDeletionActionResult.Error("Failed to withdraw deletion in cloud: ${e.message ?: "Firestore error"}")
    }
  }

  suspend fun permanentlyDeleteAccount(
    user: UserEntity,
    courseDao: CourseDao,
    sendFinalEmail: Boolean = false,
  ): AccountDeletionActionResult = withContext(Dispatchers.IO) {
    if (!isCurrentUserMasterOwnerAdmin()) {
      return@withContext AccountDeletionActionResult.Error(
        "Only the Master Owner Admin (${UserEntity.MASTER_OWNER_ADMIN_EMAIL}) can delete accounts."
      )
    }
    if (user.isMasterOwnerAdmin()) {
      return@withContext AccountDeletionActionResult.Error(
        "Master Owner Admin account (${UserEntity.MASTER_OWNER_ADMIN_EMAIL}) is permanently protected and cannot be deleted."
      )
    }

    val cleanEmail = if (user.hasValidRealEmail()) user.email.trim() else ""
    val emailSent = if (sendFinalEmail && cleanEmail.isNotBlank()) {
      sendAccountDeletionNoticeViaBrevo(
        recipientEmail = cleanEmail,
        recipientUsername = user.username,
        dayNumber = UserEntity.DELETION_GRACE_PERIOD_DAYS,
        daysRemaining = 0,
        isFinalDeletion = true,
      ).first
    } else {
      false
    }

    try {
      val db = firestore
      if (isAuthenticated() && db != null) {
        val refs = findMatchingUserDocRefs(db, user)
        for (ref in refs) {
          ref.delete().await()
        }
        val reqDocId = sanitizeDocId("req_${user.username.trim().lowercase()}")
        runCatching { db.collection(COLLECTION_COURSE_REQUESTS).document(reqDocId).delete().await() }
      }
      courseDao.deleteUserByUsername(user.username.trim())
      courseDao.deleteCourseRequestByUsername(user.username.trim())
      AccountDeletionActionResult.PermanentlyDeleted(user.username, emailSent)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_USERS/${sanitizeDocId(user.username.lowercase())}")
      AccountDeletionActionResult.Error("Failed to permanently delete account: ${e.message ?: "Firestore error"}")
    }
  }

  suspend fun processPendingAccountDeletions(courseDao: CourseDao): Int = withContext(Dispatchers.IO) {
    if (!isCurrentUserMasterOwnerAdmin()) return@withContext 0
    deletionProcessorMutex.withLock {
      val now = System.currentTimeMillis()
      val allUsers = courseDao.getAllUsers()
      var processedCount = 0

      for (user in allUsers) {
        if (user.isMasterOwnerAdmin()) continue
        if (!user.isPendingDeletion()) continue

        if (user.isDeletionGraceExpired(now)) {
          val res = permanentlyDeleteAccount(user, courseDao, sendFinalEmail = true)
          if (res is AccountDeletionActionResult.PermanentlyDeleted) {
            processedCount++
          }
        } else if (user.shouldSendDailyDeletionEmail(now)) {
          val dayNumber = user.currentDeletionDayNumber(now)
          val daysRemaining = user.deletionDaysRemaining(now)
          sendAccountDeletionNoticeViaBrevo(
            recipientEmail = user.email.trim(),
            recipientUsername = user.username,
            dayNumber = dayNumber,
            daysRemaining = daysRemaining,
          )
          val updated = user.copy(
            deletionEmailsSentDays = dayNumber,
            lastDeletionEmailSentAt = now,
          )
          val db = firestore
          if (db != null) {
            runCatching {
              val refs = findMatchingUserDocRefs(db, user)
              val payload = mapOf(
                "deletionEmailsSentDays" to dayNumber,
                "lastDeletionEmailSentAt" to now,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
              for (ref in refs) {
                ref.update(payload).await()
              }
            }
          }
          courseDao.insertUser(updated)
          processedCount++
        }
      }
      processedCount
    }
  }

  private fun mapDocToCourseRequest(doc: DocumentSnapshot): CourseRequestEntity {
    return CourseRequestEntity(
      id = doc.getString("id") ?: doc.id,
      username = doc.getString("username") ?: "",
      userId = doc.getString("userId") ?: "",
      userEmail = doc.getString("userEmail") ?: "",
      requestedTitle = doc.getString("requestedTitle") ?: "",
      details = doc.getString("details") ?: "",
      preferredLevel = doc.getString("preferredLevel") ?: "All Levels",
      status = doc.getString("status") ?: "Under Review",
      createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
      adminNotes = doc.getString("adminNotes") ?: "",
    )
  }

  fun submitCourseRequest(request: CourseRequestEntity, courseDao: CourseDao, onComplete: ((Boolean, String?) -> Unit)? = null) {
    scope.launch {
      try {
        courseDao.insertCourseRequest(request)
        if (!isAuthenticated()) {
          withContext(Dispatchers.Main) {
            onComplete?.invoke(true, null)
          }
          return@launch
        }
        submitCourseRequestSuspend(request, courseDao)
        withContext(Dispatchers.Main) {
          onComplete?.invoke(true, null)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        withContext(Dispatchers.Main) {
          onComplete?.invoke(false, e.localizedMessage)
        }
      }
    }
  }

  suspend fun submitCourseRequestSuspend(
    request: CourseRequestEntity,
    courseDao: CourseDao? = null,
    uidOverride: String? = null,
    dbOverride: FirebaseFirestore? = null,
  ) {
    val uid = uidOverride ?: requireUserId()
    val db = dbOverride ?: firestore ?: throw IllegalStateException("Firestore unavailable")
    courseDao?.insertCourseRequest(request)
    val docId = sanitizeDocId(request.id)
    val path = "$COLLECTION_COURSE_REQUESTS/$docId"
    val map = hashMapOf(
      "authUid" to uid,
      "id" to docId,
      "username" to request.username,
      "username_lowercase" to request.username.trim().lowercase(),
      "userId" to request.userId,
      "userEmail" to request.userEmail,
      "requestedTitle" to request.requestedTitle,
      "details" to request.details,
      "preferredLevel" to request.preferredLevel,
      "status" to request.status,
      "createdAt" to request.createdAt,
      "adminNotes" to request.adminNotes,
      "updatedAt" to FieldValue.serverTimestamp(),
    )
    try {
      db.collection(COLLECTION_COURSE_REQUESTS).document(docId)
        .set(map, SetOptions.merge())
        .await()
      Log.d(TAG, "Course request '${request.requestedTitle}' submitted to Firestore")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      throw e
    }
  }

  fun startCourseRequestSyncListener(courseDao: CourseDao): ListenerRegistration? {
    val uid = currentUser()?.uid ?: return null
    val db = firestore ?: return null
    return try {
      val query = if (isCurrentUserAdmin()) {
        db.collection(COLLECTION_COURSE_REQUESTS)
      } else {
        db.collection(COLLECTION_COURSE_REQUESTS).whereEqualTo("authUid", uid)
      }
      query.addSnapshotListener { snapshots, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, COLLECTION_COURSE_REQUESTS)
          return@addSnapshotListener
        }
        if (snapshots != null) {
          scope.launch {
            for (change in snapshots.documentChanges) {
              if (change.type == DocumentChange.Type.REMOVED) {
                val removedId = change.document.getString("id") ?: change.document.id
                courseDao.deleteCourseRequestById(removedId)
              }
            }
            val list = snapshots.documents.mapNotNull { doc ->
              try {
                mapDocToCourseRequest(doc)
              } catch (_: Exception) {
                null
              }
            }
            if (list.isNotEmpty()) {
              courseDao.insertCourseRequests(list)
            }
          }
        }
      }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_COURSE_REQUESTS)
      null
    }
  }

  suspend fun fetchAllCourseRequestsFromFirestore(courseDao: CourseDao) {
    val uid = currentUser()?.uid ?: return
    val db = firestore ?: return
    try {
      val query = if (isCurrentUserAdmin()) {
        db.collection(COLLECTION_COURSE_REQUESTS)
      } else {
        db.collection(COLLECTION_COURSE_REQUESTS).whereEqualTo("authUid", uid)
      }
      val snapshot = query.get().await()
      val list = snapshot.documents.mapNotNull { doc ->
        try {
          mapDocToCourseRequest(doc)
        } catch (_: Exception) {
          null
        }
      }
      if (list.isNotEmpty()) {
        courseDao.insertCourseRequests(list)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_COURSE_REQUESTS)
    }
  }

  fun updateCourseRequestStatus(id: String, newStatus: String, adminNotes: String = "", courseDao: CourseDao) {
    if (!isAuthenticated()) return
    val db = firestore ?: return
    val docId = sanitizeDocId(id)
    val path = "$COLLECTION_COURSE_REQUESTS/$docId"
    scope.launch {
      try {
        db.collection(COLLECTION_COURSE_REQUESTS).document(docId).update(
          mapOf(
            "status" to newStatus,
            "adminNotes" to adminNotes,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
        courseDao.updateCourseRequestStatus(id, newStatus, adminNotes)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
      }
    }
  }

  fun deleteCourseRequestFromCloud(requestId: String, courseDao: CourseDao) {
    scope.launch {
      try {
        courseDao.deleteCourseRequestById(requestId)
        if (!isAuthenticated()) return@launch
        val db = firestore ?: return@launch
        val docId = sanitizeDocId(requestId)
        val path = "$COLLECTION_COURSE_REQUESTS/$docId"
        try {
          db.collection(COLLECTION_COURSE_REQUESTS).document(docId).delete().await()
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          handleFirestoreError(e, OperationType.DELETE, path)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "deleteCourseRequestFromCloud failed: ${e.message}")
      }
    }
  }

  // ==========================================
  // AI STUDY COACH CHAT CLOUD SYNC ENGINE
  // ==========================================

  private fun mapDocToCoachMessage(doc: DocumentSnapshot, uid: String): CoachMessageEntity? {
    val docId = safeString(doc, "id", doc.id).trim().ifBlank { doc.id }
    val senderRaw = safeString(doc, "sender", "COACH").trim().uppercase()
    val sender = if (senderRaw == "USER") MessageSender.USER.name else MessageSender.COACH.name
    val text = safeString(doc, "text", "").trim()
    if (text.isBlank()) return null
    val timestamp = safeLong(doc, "timestamp", System.currentTimeMillis()).coerceAtLeast(0L)
    return CoachMessageEntity(
      id = docId,
      accountKey = uid,
      sender = sender,
      text = text,
      timestamp = timestamp,
      isSyncedToCloud = true,
    )
  }

  fun startCoachChatSyncListener(courseDao: CourseDao): ListenerRegistration? {
    val uid = currentUser()?.uid?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val db = firestore ?: return null
    val path = "$COLLECTION_COACH_CHATS/$uid/$SUBCOLLECTION_COACH_MESSAGES"
    return try {
      db.collection(COLLECTION_COACH_CHATS)
        .document(uid)
        .collection(SUBCOLLECTION_COACH_MESSAGES)
        .orderBy("timestamp", Query.Direction.ASCENDING)
        .addSnapshotListener { snapshots, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, path)
            return@addSnapshotListener
          }
          if (snapshots != null) {
            scope.launch {
              for (change in snapshots.documentChanges) {
                if (change.type == DocumentChange.Type.REMOVED) {
                  val removedId = safeString(change.document, "id", change.document.id)
                  courseDao.deleteCoachMessageById(removedId)
                }
              }
              val cloudMessages = snapshots.documents.mapNotNull { doc ->
                runCatching { mapDocToCoachMessage(doc, uid) }.getOrNull()
              }
              if (cloudMessages.isNotEmpty()) {
                courseDao.insertCoachMessages(cloudMessages)
                Log.d(TAG, "Synced ${cloudMessages.size} Coach messages from Firestore for $uid")
              }
            }
          }
        }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      null
    }
  }

  suspend fun saveCoachMessageToCloudSuspend(
    message: ChatMessage,
    courseDao: CourseDao? = null,
    uidOverride: String? = null,
    dbOverride: FirebaseFirestore? = null,
  ): Boolean {
    val uid = uidOverride ?: currentUser()?.uid ?: return false
    val db = dbOverride ?: firestore ?: return false
    val docId = sanitizeDocId(message.id)
    val cleanText = message.text.trim().take(49_000)
    if (cleanText.isBlank()) return false
    val senderStr = if (message.sender == MessageSender.USER) MessageSender.USER.name else MessageSender.COACH.name
    val path = "$COLLECTION_COACH_CHATS/$uid/$SUBCOLLECTION_COACH_MESSAGES/$docId"
    val docRef = db.collection(COLLECTION_COACH_CHATS)
      .document(uid)
      .collection(SUBCOLLECTION_COACH_MESSAGES)
      .document(docId)

    val createPayload = hashMapOf(
      "id" to docId,
      "authUid" to uid,
      "sender" to senderStr,
      "text" to cleanText,
      "timestamp" to message.timestamp.coerceAtLeast(0L),
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    )

    return try {
      val existingDoc = runCatching { docRef.get().await() }.getOrNull()
      if (existingDoc != null && existingDoc.exists()) {
        courseDao?.markCoachMessageSynced(message.id)
        true
      } else {
        docRef.set(createPayload).await()
        courseDao?.markCoachMessageSynced(message.id)
        true
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      false
    }
  }

  suspend fun syncCoachChatWithCloud(courseDao: CourseDao): Boolean = withContext(Dispatchers.IO) {
    val uid = currentUser()?.uid?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext false
    val db = firestore ?: return@withContext false
    val path = "$COLLECTION_COACH_CHATS/$uid/$SUBCOLLECTION_COACH_MESSAGES"

    coachSyncMutex.withLock {
      try {
        // 1. Push any locally stored messages created while offline or before sync ACK
        val unsyncedLocal = courseDao.getUnsyncedCoachMessages(uid)
        for (entity in unsyncedLocal) {
          saveCoachMessageToCloudSuspend(entity.toChatMessage(), courseDao, uidOverride = uid, dbOverride = db)
        }

        // 2. Pull remote chat history into local Room DB
        val snapshot = db.collection(COLLECTION_COACH_CHATS)
          .document(uid)
          .collection(SUBCOLLECTION_COACH_MESSAGES)
          .orderBy("timestamp", Query.Direction.ASCENDING)
          .get()
          .await()

        val cloudMessages = snapshot.documents.mapNotNull { doc ->
          runCatching { mapDocToCoachMessage(doc, uid) }.getOrNull()
        }
        if (cloudMessages.isNotEmpty()) {
          courseDao.insertCoachMessages(cloudMessages)
        }
        true
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, path)
        false
      }
    }
  }

  suspend fun clearCoachChatWithCloud(
    accountKey: String,
    courseDao: CourseDao,
  ): Boolean = withContext(Dispatchers.IO) {
    val path = "$COLLECTION_COACH_CHATS/$accountKey/$SUBCOLLECTION_COACH_MESSAGES"
    try {
      courseDao.deleteCoachMessagesForAccount(accountKey)
      val uid = currentUser()?.uid?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext true
      if (accountKey != uid) return@withContext true
      val db = firestore ?: return@withContext false

      val colRef = db.collection(COLLECTION_COACH_CHATS)
        .document(uid)
        .collection(SUBCOLLECTION_COACH_MESSAGES)
      val snapshot = colRef.get().await()
      val docs = snapshot.documents
      for (chunk in docs.chunked(450)) {
        val batch = db.batch()
        for (doc in chunk) {
          batch.delete(doc.reference)
        }
        batch.commit().await()
      }
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      false
    }
  }
}

data class AppUpdateInfo(
  val versionName: String = "",
  val versionCode: Int = 0,
  val title: String = "CourseHub Update Available",
  val releaseNotes: String = "",
  val releaseUrl: String = "https://github.com/muhammad-junaid-ags-developer/CourseHub/releases",
  val timestamp: Long = System.currentTimeMillis(),
)
