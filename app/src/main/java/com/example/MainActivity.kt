package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.data.AppDatabase
import com.example.data.AppUpdateInfo
import com.example.data.CloudSyncService
import com.example.data.FirebaseFirestoreService
import com.example.data.SessionManager
import com.example.navigation.ScreenDestination
import com.example.navigation.rememberAppNavigationState
import com.example.ui.AccountScreen
import com.example.ui.AdminScreen
import com.example.ui.AuthMode
import com.example.ui.AuthScreen
import com.example.ui.CourseLearningScreen
import com.example.ui.LandingScreen
import com.example.ui.PaymentScreen
import com.example.ui.components.StartupSplashScreen
import com.example.ui.theme.GlassBackground
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AppUpdateScheduler
import com.example.util.GoogleAuthHelper
import com.example.util.GoogleAuthResult
import com.example.util.NotificationHelper
import com.example.util.UpdateNotificationPrefs
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

  private val notificationPermissionLauncher =
    registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
      if (isGranted) {
        AppUpdateScheduler.enqueueConnectedUpdateCheck(applicationContext, replaceExisting = true)
      }
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Configure Firebase App Check and named Firestore database before any Firebase operations
    com.example.util.configureAppCheck(this, intent)
    FirebaseFirestoreService.init(applicationContext)

    // Initialize notification channels
    NotificationHelper.createNotificationChannels(applicationContext)

    // Subscribe to FCM update topic & schedule network-aware background sync (works even when app is closed)
    AppUpdateScheduler.scheduleAll(applicationContext)

    // Request notification permission on first launch (Android 13+)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }

    setContent {
      MyApplicationTheme {
        val scope = rememberCoroutineScope()
        val database = remember { AppDatabase.getDatabase(applicationContext, scope) }
        val courseDao = database.courseDao()
        val sessionManager = remember { SessionManager(applicationContext) }
        val navigationState = rememberAppNavigationState(
          initialSession = remember { sessionManager.getCachedSession() }
        )

        var availableUpdate by remember {
          mutableStateOf<AppUpdateInfo?>(null)
        }

        var firebaseUser by remember {
          mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull())
        }

        var hasFinishedStartupAuthCheck by remember {
          mutableStateOf(firebaseUser != null || navigationState.userSession != null)
        }

        var hasCompletedSplashMinimum by remember {
          mutableStateOf(false)
        }

        LaunchedEffect(Unit) {
          delay(1400L)
          hasCompletedSplashMinimum = true
        }

        DisposableEffect(Unit) {
          val auth = runCatching { Firebase.auth }.getOrNull()
          val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            firebaseUser = firebaseAuth.currentUser
          }
          auth?.addAuthStateListener(authListener)
          onDispose {
            auth?.removeAuthStateListener(authListener)
          }
        }

        LaunchedEffect(Unit) {
          try {
            if (firebaseUser == null && navigationState.userSession == null) {
              val result = GoogleAuthHelper.attemptAutoSignIn(applicationContext)
              if (result is GoogleAuthResult.Success) {
                val (reconciledEntity, reconciledSession) = withContext(Dispatchers.IO) {
                  val reconciled = GoogleAuthHelper.reconcileWithLocalAndCloud(
                    context = applicationContext,
                    baseEntity = result.userEntity,
                    baseSession = result.session,
                    courseDao = courseDao,
                  )
                  if (reconciled.first.isMasterOwnerAdmin() || !reconciled.first.isDeletionGraceExpired()) {
                    courseDao.insertUser(reconciled.first)
                    FirebaseFirestoreService.saveUserToCloud(reconciled.first)
                  }
                  reconciled
                }
                if (!reconciledEntity.isMasterOwnerAdmin() && reconciledEntity.isDeletionGraceExpired()) {
                  GoogleAuthHelper.signOut(applicationContext, scope)
                  sessionManager.clearSession()
                } else {
                  sessionManager.saveSession(reconciledSession)
                  sessionManager.markFreshInstallPersonalizationHandled()
                  if (navigationState.userSession == null) {
                    navigationState.onAuthSuccessful(reconciledSession)
                  }
                }
              }
            }
          } finally {
            hasFinishedStartupAuthCheck = true
          }
        }

        val activeFirebaseUid = firebaseUser?.uid
        DisposableEffect(activeFirebaseUid) {
          val unregisterNetwork = AppUpdateScheduler.registerNetworkReconnectCallback(applicationContext) {
            if (activeFirebaseUid != null) {
              scope.launch(Dispatchers.IO) {
                val latest = FirebaseFirestoreService.fetchLatestAppUpdate()
                if (latest != null && latest.versionCode > BuildConfig.VERSION_CODE) {
                  UpdateNotificationPrefs.notifyIfNeeded(applicationContext, latest)
                  withContext(Dispatchers.Main) {
                    availableUpdate = latest
                  }
                }
              }
            }
          }
          if (activeFirebaseUid == null) {
            return@DisposableEffect onDispose {
              unregisterNetwork()
            }
          }
          val registrations = listOfNotNull(
            FirebaseFirestoreService.startUserSyncListener(courseDao),
            FirebaseFirestoreService.startCourseSyncListener(courseDao),
            FirebaseFirestoreService.startEnrollmentSyncListener(applicationContext, courseDao),
            FirebaseFirestoreService.startReviewSyncListener(courseDao),
            FirebaseFirestoreService.startCourseRequestSyncListener(courseDao),
            FirebaseFirestoreService.startCoachChatSyncListener(courseDao),
            FirebaseFirestoreService.listenToLatestAppUpdate { updateInfo ->
              if (updateInfo != null && updateInfo.versionCode > BuildConfig.VERSION_CODE) {
                availableUpdate = updateInfo
                UpdateNotificationPrefs.notifyIfNeeded(applicationContext, updateInfo)
              }
            },
          )
          onDispose {
            unregisterNetwork()
            registrations.forEach { it.remove() }
          }
        }

        // Start real-time Firestore synchronization for Users, Courses, Enrollments & Reviews across all phones worldwide
        LaunchedEffect(activeFirebaseUid) {
          withContext(Dispatchers.IO) {
            if (activeFirebaseUid != null) {
              FirebaseFirestoreService.fetchAllUsersFromFirestore(courseDao)
              FirebaseFirestoreService.fetchAllCoursesFromFirestore(courseDao)
              FirebaseFirestoreService.fetchAllEnrollmentsFromFirestore(courseDao)
              FirebaseFirestoreService.fetchAllCourseRequestsFromFirestore(courseDao)
              FirebaseFirestoreService.syncCoachChatWithCloud(courseDao)
              FirebaseFirestoreService.processPendingAccountDeletions(courseDao)
            }
            // Secondary fallback sync
            CloudSyncService.syncAllUsersFromCloud(courseDao)
            CloudSyncService.syncAllCoursesFromCloud(courseDao)
            CloudSyncService.syncAllEnrollmentsFromCloud(courseDao)
          }
        }

        // Gracefully handle hardware/system back gestures
        BackHandler(enabled = navigationState.currentDestination != ScreenDestination.Landing) {
          if (!navigationState.popBack()) {
            navigationState.navigateToLanding()
          }
        }

        Surface(
          modifier = Modifier.fillMaxSize(),
          color = GlassBackground,
        ) {
          val isShowingSplash = !hasFinishedStartupAuthCheck || !hasCompletedSplashMinimum
          Crossfade(
            targetState = isShowingSplash,
            label = "startup_splash_transition",
          ) { showSplash ->
            if (showSplash) {
              StartupSplashScreen()
            } else {
              Crossfade(
                targetState = navigationState.currentDestination,
                label = "screen_transition",
              ) { destination ->
                when (destination) {
              is ScreenDestination.Landing -> {
                LandingScreen(
                  userSession = navigationState.userSession,
                  courseDao = courseDao,
                  enableFirstLaunchSurveyPrompt = hasFinishedStartupAuthCheck,
                  onOpenAuth = { navigationState.navigateToAuth(AuthMode.SIGN_IN) },
                  onOpenCreateAccount = { navigationState.navigateToAuth(AuthMode.SIGN_UP) },
                  onOpenAccount = { navigationState.navigateToAccount() },
                  onOpenAdmin = { navigationState.navigateToAdmin() },
                  onSignOut = {
                    GoogleAuthHelper.signOut(applicationContext, scope)
                    sessionManager.clearSession()
                    navigationState.signOut()
                  },
                  onEnrollCourse = { course ->
                    navigationState.navigateToPayment(course)
                  },
                  onContinueCourse = { course ->
                    navigationState.navigateToCourseLearning(course)
                  },
                )
              }
              is ScreenDestination.Account -> {
                val session = navigationState.userSession
                if (session != null) {
                  AccountScreen(
                    userSession = session,
                    courseDao = courseDao,
                    onBack = {
                      if (!navigationState.popBack()) {
                        navigationState.navigateToLanding()
                      }
                    },
                    onSignOut = {
                      GoogleAuthHelper.signOut(applicationContext, scope)
                      sessionManager.clearSession()
                      navigationState.signOut()
                    },
                    onOpenAdmin = { navigationState.navigateToAdmin() },
                    onBrowseCourses = { navigationState.navigateToLanding() },
                    onContinueCourse = { course ->
                      navigationState.navigateToCourseLearning(course)
                    },
                  )
                } else {
                  LaunchedEffect(Unit) {
                    navigationState.navigateToAuth()
                  }
                }
              }
              is ScreenDestination.Payment -> {
                PaymentScreen(
                  initialCourse = destination.course,
                  userSession = navigationState.userSession,
                  courseDao = courseDao,
                  onBack = {
                    if (!navigationState.popBack()) {
                      navigationState.navigateToLanding()
                    }
                  },
                  onOpenAuth = { navigationState.navigateToAuth() },
                  onSubmittedSuccess = {
                    navigationState.navigateToLanding()
                  },
                )
              }
              is ScreenDestination.Auth -> {
                AuthScreen(
                  courseDao = courseDao,
                  pendingCourseTitle = navigationState.pendingEnrollmentCourse?.title,
                  initialAuthMode = destination.initialMode,
                  onAuthSuccess = { session ->
                    sessionManager.saveSession(session)
                    navigationState.onAuthSuccessful(session)
                  },
                  onBackToLanding = {
                    if (!navigationState.popBack()) {
                      navigationState.navigateToLanding()
                    }
                  },
                )
              }
              is ScreenDestination.Admin -> {
                val userSession = navigationState.userSession
                if (userSession?.isMasterOwnerAdmin() == true) {
                  AdminScreen(
                    userSession = userSession,
                    courseDao = courseDao,
                    onExitAdmin = { navigationState.navigateToLanding() },
                  )
                } else {
                  LaunchedEffect(Unit) {
                    navigationState.navigateToAuth()
                  }
                }
              }
              is ScreenDestination.CourseLearning -> {
                CourseLearningScreen(
                  course = destination.course,
                  courseDao = courseDao,
                  userSession = navigationState.userSession,
                  onBack = {
                    if (!navigationState.popBack()) {
                      navigationState.navigateToLanding()
                    }
                  },
                )
              }
            }
          }
            }
          }
        }

        // Show update popup dialog if a newer version has been published
        availableUpdate?.let { updateInfo ->
          com.example.ui.components.UpdateDialog(
            updateInfo = updateInfo,
            onDismiss = { availableUpdate = null },
          )
        }
      }
    }
  }
}
