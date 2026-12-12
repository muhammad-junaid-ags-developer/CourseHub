package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Warning
import com.example.data.FirebaseFirestoreService
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CourseDao
import com.example.data.CourseEntity
import com.example.data.CourseRequestEntity
import com.example.data.EnrollmentEntity
import com.example.data.RecentSearchEntity
import com.example.data.SessionManager
import com.example.data.UserSession
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.GlassAccentBlue
import com.example.ui.theme.GlassAmber
import com.example.ui.theme.GlassBackground
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassEmeraldDot
import com.example.ui.theme.GlassEmeraldOrb
import com.example.ui.theme.GlassIndigoOrb
import com.example.ui.theme.GlassPrimaryBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassSurfaceHighlight
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.GlassVioletOrb
import com.example.util.AppImage
import com.example.util.ImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.LaunchedEffect

import com.example.util.CourseRecommendationHelper


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandingScreen(
  userSession: UserSession? = null,
  courseDao: CourseDao,
  enableFirstLaunchSurveyPrompt: Boolean = false,
  onOpenAuth: () -> Unit = {},
  onOpenCreateAccount: () -> Unit = onOpenAuth,
  onOpenAccount: () -> Unit = {},
  onOpenAdmin: () -> Unit = {},
  onSignOut: () -> Unit = {},
  onEnrollCourse: (CourseEntity) -> Unit = {},
  onContinueCourse: (CourseEntity) -> Unit = {},
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()
  var selectedFilter by remember { mutableStateOf("All Topics") }
  var searchQuery by remember { mutableStateOf("") }
  var selectedCourseForDetail by remember { mutableStateOf<CourseEntity?>(null) }
  var showCoachSheet by remember { mutableStateOf(false) }
  var isManualSyncing by remember { mutableStateOf(false) }
  var showEmailVerificationDialog by remember { mutableStateOf(false) }
  var isReminderDismissedForSession by remember { mutableStateOf(false) }
  val currentUsername = userSession?.username ?: ""

  // Automatically sync incoming courses, accounts, and user enrollments from cloud on screen appearance and poll periodically
  LaunchedEffect(currentUsername) {
    while (isActive) {
      withContext(Dispatchers.IO) {
        com.example.data.CloudSyncService.syncAllCoursesFromCloud(courseDao)
        com.example.data.CloudSyncService.syncAllEnrollmentsFromCloud(courseDao)
        com.example.data.CloudSyncService.syncAllUsersFromCloud(courseDao)
      }
      delay(5000) // Poll every 5 seconds so user sees course updates and approval changes
    }
  }

  val context = LocalContext.current
  val sessionManager = remember { SessionManager(context) }
  var currentUserSession by remember(userSession) { mutableStateOf(userSession) }
  var guestPrefs by remember { mutableStateOf(sessionManager.getGuestPreferences()) }

  val liveDbUser by remember(currentUsername) {
    if (currentUsername.isNotBlank()) {
      courseDao.observeUserByUsername(currentUsername)
    } else {
      kotlinx.coroutines.flow.flowOf(null)
    }
  }.collectAsState(initial = null)

  val effectiveSession = remember(currentUserSession, liveDbUser) {
    val base = currentUserSession ?: return@remember null
    val dbUser = liveDbUser ?: return@remember base
    val isGoogle = base.isGoogleAccount || dbUser.isGoogleAccount()
    val isProtected = base.isAdmin || dbUser.isAdmin || isGoogle
    base.copy(
      email = dbUser.email.ifBlank { base.email },
      isEmailVerified = if (isProtected) true else (base.isEmailVerified || dbUser.isEmailVerified),
      isAccountDisabled = if (isProtected) false else (base.isAccountDisabled || dbUser.isAccountDisabled),
      interests = dbUser.interests,
      grindField = dbUser.grindField,
      experienceLevel = dbUser.experienceLevel,
      hasCompletedOnboarding = base.hasCompletedOnboarding || dbUser.hasCompletedOnboarding,
      isGoogleAccount = isGoogle,
      deletionRequestedAt = dbUser.deletionRequestedAt,
      deletionGraceEndsAt = dbUser.deletionGraceEndsAt,
    )
  }

  val isExemptGoogleOrAdmin = effectiveSession != null && effectiveSession.isExemptFromAutoDisable()
  val isAccountDisabled = effectiveSession != null &&
    !isExemptGoogleOrAdmin &&
    !effectiveSession.isEmailVerified &&
    (effectiveSession.isAccountDisabled || (System.currentTimeMillis() - effectiveSession.createdAt > 30L * 24 * 60 * 60 * 1000L))

  var showOnboardingSurveyDialog by remember { mutableStateOf(false) }
  var onboardingInitialStep by remember { mutableStateOf(1) }
  var showFocusNotSetDialog by remember { mutableStateOf(false) }
  var switchToFocusFilterAfterSave by remember { mutableStateOf(false) }
  var showCourseRequestDialog by remember { mutableStateOf(false) }

  LaunchedEffect(
    effectiveSession?.username,
    effectiveSession?.isAdmin,
    effectiveSession?.deletionRequestedAt,
    effectiveSession?.deletionGraceEndsAt,
  ) {
    val session = effectiveSession ?: return@LaunchedEffect
    if (!session.isAdmin &&
      session.deletionRequestedAt > 0L &&
      session.deletionGraceEndsAt > session.deletionRequestedAt &&
      System.currentTimeMillis() >= session.deletionGraceEndsAt
    ) {
      snackbarHostState.showSnackbar("Account @${session.username} deletion grace period expired.")
      onSignOut()
    }
  }

  // Show the personalization popup ONLY once after a fresh install when no account is logged in.
  LaunchedEffect(enableFirstLaunchSurveyPrompt, effectiveSession?.username) {
    if (enableFirstLaunchSurveyPrompt &&
      effectiveSession == null &&
      !sessionManager.hasHandledFreshInstallPersonalization()
    ) {
      onboardingInitialStep = 1
      switchToFocusFilterAfterSave = false
      showOnboardingSurveyDialog = true
    } else if (effectiveSession != null) {
      sessionManager.markFreshInstallPersonalizationHandled()
    }
  }

  // Observe active course request for this account (Limit: 1 per account)
  val activeCourseRequest by courseDao.observeCourseRequestByUsername(currentUsername).collectAsState(initial = null)

  // Live Room Database Flows
  val dbCourses by courseDao.getAllCourses().collectAsState(initial = emptyList())
  val allReviewsList by courseDao.getAllReviews().collectAsState(initial = emptyList())
  val recentSearches by courseDao.getRecentSearches().collectAsState(initial = emptyList())
  val pendingCount by courseDao.getPendingEnrollmentsCount().collectAsState(initial = 0)

  // Calculate smart course recommendations from logged-in account OR guest fresh-install preferences
  val userGrind = effectiveSession?.grindField ?: if (guestPrefs.hasConfigured) guestPrefs.grindField else ""
  val rawInterests = effectiveSession?.interests ?: if (guestPrefs.hasConfigured) guestPrefs.interests else ""
  val userExperience = effectiveSession?.experienceLevel ?: if (guestPrefs.hasConfigured) guestPrefs.experienceLevel else ""
  val userInterests = remember(rawInterests) {
    rawInterests.split(",").map { it.trim() }.filter { it.isNotBlank() }
  }
  val hasPersonalizationConfigured = userGrind.isNotBlank() || userInterests.isNotEmpty()

  val recommendedGrindCourses: List<CourseEntity> = remember(dbCourses, userGrind, userInterests) {
    CourseRecommendationHelper.recommendCourses(
      courses = dbCourses,
      interests = userInterests,
      grindField = userGrind,
    )
  }

  // Map of course title / id -> enrollment status ("Accepted", "Pending", "Rejected")
  val currentUserId = userSession?.userId ?: ""
  val currentUserEmail = userSession?.email ?: ""
  val allEnrollmentsList by courseDao.getAllEnrollments().collectAsState(initial = emptyList())
  val userEnrollments = remember(allEnrollmentsList, currentUsername, currentUserId, currentUserEmail) {
    if (currentUsername.isNotBlank() || currentUserId.isNotBlank() || currentUserEmail.isNotBlank()) {
      val rawUserList = allEnrollmentsList.filter { enrollment ->
        (currentUsername.isNotBlank() && enrollment.username.equals(currentUsername, ignoreCase = true)) ||
          (currentUserId.isNotBlank() && enrollment.userId.equals(currentUserId, ignoreCase = true)) ||
          (currentUserEmail.isNotBlank() && enrollment.userEmail.isNotBlank() && enrollment.userEmail.equals(currentUserEmail, ignoreCase = true))
      }
      // Deduplicate by course title, giving priority to Accepted/Active over Pending
      rawUserList.groupBy { it.courseTitle.lowercase() }.values.map { courseEntries ->
        courseEntries.firstOrNull { it.status.equals("Accepted", ignoreCase = true) || it.status.equals("Active", ignoreCase = true) }
          ?: courseEntries.firstOrNull { it.status.equals("Pending", ignoreCase = true) }
          ?: courseEntries.first()
      }
    } else {
      emptyList()
    }
  }

  fun getEnrollmentStatusForCourse(course: CourseEntity): String? {
    val matched = userEnrollments.filter { enrollment ->
      enrollment.courseTitle.equals(course.title, ignoreCase = true) ||
        (enrollment.courseId != 0L && enrollment.courseId == course.id.hashCode().toLong())
    }
    if (matched.any { it.status.equals("Accepted", ignoreCase = true) || it.status.equals("Active", ignoreCase = true) }) {
      return "Accepted"
    }
    return matched.firstOrNull()?.status
  }

  val handleSearchSubmission = { term: String ->
    val clean = term.trim()
    if (clean.isNotBlank()) {
      coroutineScope.launch(Dispatchers.IO) {
        courseDao.insertRecentSearch(RecentSearchEntity(query = clean))
      }
      coroutineScope.launch {
        snackbarHostState.showSnackbar("Filtered courses by '$clean'")
      }
    }
    searchQuery = clean
  }

  val dynamicCategories = remember(dbCourses) {
    dbCourses.map { it.category.trim() }
      .filter { it.isNotBlank() }
      .distinct()
      .sorted()
  }
  val filterOptions = remember(dynamicCategories) {
    listOf("All Topics", "Your Focus") + dynamicCategories
  }
  val effectiveSelectedFilter = remember(selectedFilter, filterOptions) {
    if (selectedFilter in filterOptions) selectedFilter else "All Topics"
  }

  val onShowCoursesFromFocusClick: () -> Unit = {
    if (hasPersonalizationConfigured) {
      selectedFilter = "Your Focus"
      val focusLabel = userGrind.ifBlank { userInterests.joinToString(", ") }
      coroutineScope.launch {
        snackbarHostState.showSnackbar("Showing courses for your focus: $focusLabel")
      }
    } else {
      showFocusNotSetDialog = true
    }
  }

  val filteredCourses = remember(dbCourses, searchQuery, effectiveSelectedFilter, recommendedGrindCourses) {
    val baseList = if (effectiveSelectedFilter == "Your Focus") {
      recommendedGrindCourses
    } else {
      dbCourses
    }

    baseList.filter { course ->
      val matchesSearch =
        if (searchQuery.isBlank()) {
          true
        } else {
          course.title.contains(searchQuery, ignoreCase = true) ||
            course.subtitle.contains(searchQuery, ignoreCase = true) ||
            course.description.contains(searchQuery, ignoreCase = true) ||
            course.category.contains(searchQuery, ignoreCase = true) ||
            course.instructor.contains(searchQuery, ignoreCase = true)
        }

      val matchesFilter =
        when (effectiveSelectedFilter) {
          "All Topics", "Your Focus" -> true
          else -> course.category.trim().equals(effectiveSelectedFilter, ignoreCase = true)
        }

      matchesSearch && matchesFilter
    }
  }

  Scaffold(
    containerColor = GlassBackground,
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(
                    Brush.linearGradient(
                      listOf(GlassPrimaryBlue, Color(0xFF8B5CF6)),
                    ),
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Psychology,
                contentDescription = "Logo",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "CourseHub",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GlassTextPrimary,
              )
              Text(
                text = "Online Course Catalog",
                style = MaterialTheme.typography.labelSmall,
                color = GlassTextSecondary,
              )
            }
          }
        },
        actions = {
          // Admin shortcut button if admin
          if (userSession?.isAdmin == true) {
            IconButton(
              onClick = onOpenAdmin,
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(if (pendingCount > 0) Color(0x33F59E0B) else Color(0x333B82F6))
                  .border(BorderStroke(1.dp, if (pendingCount > 0) Color(0xFFF59E0B) else Color(0x6660A5FA)), CircleShape)
                  .testTag("admin_shortcut_btn"),
            ) {
              Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                  imageVector = if (pendingCount > 0) Icons.Default.Notifications else Icons.Default.AdminPanelSettings,
                  contentDescription = "Admin Panel",
                  tint = if (pendingCount > 0) Color(0xFFFBBF24) else Color(0xFF60A5FA),
                  modifier = Modifier.size(20.dp),
                )
                if (pendingCount > 0) {
                  Surface(
                    color = Color(0xFFEF4444),
                    shape = CircleShape,
                    modifier = Modifier.size(14.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = "$pendingCount",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                }
              }
            }
          }

          // Manual Cloud Sync Button
          IconButton(
            onClick = {
              if (!isManualSyncing) {
                isManualSyncing = true
                coroutineScope.launch {
                  val syncRes = withContext(Dispatchers.IO) {
                    com.example.data.CloudSyncService.syncAllCoursesFromCloud(courseDao)
                    com.example.data.CloudSyncService.syncAllEnrollmentsFromCloud(courseDao)
                  }
                  isManualSyncing = false
                  if (syncRes.isSuccess) {
                    snackbarHostState.showSnackbar("Synced with Cloud: ${syncRes.count} enrollments verified")
                  } else {
                    snackbarHostState.showSnackbar(syncRes.errorMessage ?: "Cloud sync failed")
                  }
                }
              }
            },
            modifier = Modifier.testTag("student_cloud_sync_btn"),
          ) {
            Icon(
              imageVector = Icons.Default.Sync,
              contentDescription = "Sync Cloud",
              tint = if (isManualSyncing) Color(0xFF38BDF8) else GlassTextSecondary,
              modifier = Modifier.size(20.dp),
            )
          }

          // Sign In / Profile Button
          if (userSession == null) {
            Surface(
              color = Color(0x403B82F6),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, Color(0x6660A5FA)),
              modifier =
                Modifier
                  .clickable { onOpenAuth() }
                  .padding(end = 4.dp)
                  .testTag("top_sign_in_btn"),
            ) {
              Text(
                text = "Sign In",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          } else {
            IconButton(
              onClick = onOpenAccount,
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(Color(0x26FFFFFF))
                  .testTag("user_avatar_btn"),
            ) {
              Icon(imageVector = Icons.Default.Person, contentDescription = "Profile", tint = GlassAccentBlue)
            }
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = Color(0x4D0F172A),
          ),
      )
    },
    bottomBar = {
      FrostedGlassBottomNav(
        userSession = userSession,
        onOpenAuth = onOpenAuth,
        onOpenAccount = onOpenAccount,
        onOpenCoach = { showCoachSheet = true },
        onTabSelect = { tab ->
          coroutineScope.launch {
            snackbarHostState.showSnackbar("Switched to $tab")
          }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showCoachSheet = true },
        containerColor = Color(0xFF6366F1),
        contentColor = Color.White,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("fab_study_coach"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = "Study Partner",
            tint = Color(0xFFFDE047),
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Coach",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }
    },
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { paddingValues ->
    LazyColumn(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(paddingValues),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      // 0. Top Frosted Glass Search Bar with Room-backed Recent Searches Dropdown
      item {
        FrostedSearchBar(
          query = searchQuery,
          recentSearches = recentSearches,
          suggestedTopics = dynamicCategories,
          onQueryChange = { searchQuery = it },
          onSearchTriggered = { query ->
            handleSearchSubmission(query)
          },
          onDeleteRecentSearch = { q ->
            coroutineScope.launch(Dispatchers.IO) {
              courseDao.deleteRecentSearch(q)
            }
          },
          onClearAllRecentSearches = {
            coroutineScope.launch(Dispatchers.IO) {
              courseDao.clearAllRecentSearches()
            }
          },
        )
      }

      // Admin Access Notification Banner if logged in as Admin
      if (userSession?.isAdmin == true) {
        item {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                  Brush.horizontalGradient(
                    listOf(Color(0x333B82F6), Color(0x338B5CF6)),
                  ),
                )
                .border(BorderStroke(1.dp, Color(0x6660A5FA)), RoundedCornerShape(18.dp))
                .clickable { onOpenAdmin() }
                .padding(14.dp)
                .testTag("admin_banner_cta"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.AdminPanelSettings,
                  contentDescription = null,
                  tint = Color(0xFF60A5FA),
                  modifier = Modifier.size(24.dp),
                )
                Column {
                  Text(
                    text = "Admin Access Active (${userSession.username})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                  Text(
                    text = "Tap to manage courses, enrollments, and requests",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF93C5FD),
                  )
                }
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color(0xFF60A5FA),
              )
            }
          }
        }
      }

      // Unverified Email Warning & Weekly Reminder Banner (never shown to Google-created or Admin accounts)
      if (effectiveSession != null && !isExemptGoogleOrAdmin && !effectiveSession.isEmailVerified && !isReminderDismissedForSession && !isAccountDisabled) {
        val msPassed = System.currentTimeMillis() - effectiveSession.createdAt
        val msTotal = 30L * 24 * 60 * 60 * 1000L
        val daysRemaining = ((msTotal - msPassed) / (24 * 60 * 60 * 1000L)).coerceAtLeast(0) + 1

        item {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp)
              .border(BorderStroke(1.dp, Color(0x66F59E0B)), RoundedCornerShape(18.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0x2BF59E0B)),
            shape = RoundedCornerShape(18.dp),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Warning,
                  contentDescription = null,
                  tint = Color(0xFFFBBF24),
                  modifier = Modifier.size(24.dp),
                )
                Column {
                  Text(
                    text = "Link Email Address ($daysRemaining days left)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFDE68A),
                  )
                  Text(
                    text = "No verified email is linked to @${effectiveSession.username}. To prevent automatic account disablement and recover courses if the app is deleted, please link a real email.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFEF3C7),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                androidx.compose.material3.TextButton(
                  onClick = {
                    isReminderDismissedForSession = true
                    coroutineScope.launch {
                      FirebaseFirestoreService.dismissEmailReminder(effectiveSession.username, courseDao)
                    }
                  },
                ) {
                  Text("Remind in 7 Days", color = Color(0xFFFDE68A), fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                  onClick = { showEmailVerificationDialog = true },
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                  Text("Verify Email Now", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
              }
            }
          }
        }
      }

      // Admin-Scheduled 3-Day Account Deletion Grace Warning Banner
      if (effectiveSession != null && !effectiveSession.isAdmin && effectiveSession.isPendingDeletion()) {
        val graceDaysRemaining = effectiveSession.deletionDaysRemaining()
        item {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp)
              .border(BorderStroke(1.dp, Color(0x88EF4444)), RoundedCornerShape(18.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0x2EEF4444)),
            shape = RoundedCornerShape(18.dp),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(24.dp),
              )
              Column {
                Text(
                  text = "Account Scheduled for Deletion ($graceDaysRemaining day(s) left)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFFFCA5A5),
                )
                Text(
                  text = "An administrator scheduled @${effectiveSession.username} for deletion. Daily email warnings are sent until the 3-day grace period ends. Contact junaidallied6@gmail.com to appeal.",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color(0xFFFEE2E2),
                )
              }
            }
          }
        }
      }


      // 1. Hero Section
      item {
        FrostedHeroSection(
          onExploreClick = {
            selectedFilter = "All Topics"
            searchQuery = ""
            coroutineScope.launch {
              snackbarHostState.showSnackbar("Showing all topics")
            }
          },
          onFocusClick = onShowCoursesFromFocusClick,
        )
      }

      // Helper to clear optional learning focus back to empty
      val clearOptionalFocus: () -> Unit = {
        if (selectedFilter == "Your Focus") {
          selectedFilter = "All Topics"
        }
        if (effectiveSession == null) {
          sessionManager.clearGuestPreferences()
          guestPrefs = sessionManager.getGuestPreferences()
        } else {
          val clearedSession = effectiveSession.copy(
            interests = "",
            grindField = "",
            experienceLevel = "",
            hasCompletedOnboarding = true,
          )
          currentUserSession = clearedSession
          sessionManager.saveSession(clearedSession)
          coroutineScope.launch(Dispatchers.IO) {
            runCatching {
              val user = courseDao.getUserByUsername(clearedSession.username)
              if (user != null) {
                val updatedUser = user.copy(
                  interests = "",
                  grindField = "",
                  experienceLevel = "",
                  hasCompletedOnboarding = true,
                )
                courseDao.insertUser(updatedUser)
                FirebaseFirestoreService.saveUserToCloud(updatedUser)
              }
            }
          }
        }
        coroutineScope.launch {
          snackbarHostState.showSnackbar("Focus cleared — showing all topics.")
        }
      }

      // 1.5. Learning Focus Card & "Show Courses From Your Focus" Action
      item {
        val focusDisplayLabel = userGrind.ifBlank { userInterests.joinToString(", ") }
        val isFocusFilterActive = selectedFilter == "Your Focus"
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(
              BorderStroke(
                1.dp,
                if (hasPersonalizationConfigured) GlassAccentBlue.copy(alpha = 0.5f) else Color(0x66A855F7)
              ),
              RoundedCornerShape(18.dp)
            ),
          colors = CardDefaults.cardColors(
            containerColor = if (hasPersonalizationConfigured) GlassSurface else Color(0x269333EA)
          ),
          shape = RoundedCornerShape(18.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                      if (hasPersonalizationConfigured) Brush.linearGradient(listOf(GlassPrimaryBlue, GlassAccentBlue))
                      else Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFFEC4899)))
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = if (hasPersonalizationConfigured) Icons.Default.RocketLaunch else Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                  )
                }

                Column {
                  if (hasPersonalizationConfigured) {
                    Text(
                      text = "Focus: $focusDisplayLabel",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                    )
                    Text(
                      text = if (isFocusFilterActive) {
                        "Showing courses matched to your focus"
                      } else if (userExperience.isNotBlank()) {
                        "Experience: $userExperience • All Topics shown below"
                      } else {
                        "All Topics shown below • Tap below to filter by focus"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = GlassAccentBlue,
                    )
                  } else {
                    Text(
                      text = "Learning Focus (Optional)",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                    )
                    Text(
                      text = "Browsing all synced topics • Set a focus anytime",
                      style = MaterialTheme.typography.bodySmall,
                      color = Color(0xFFD8B4FE),
                    )
                  }
                }
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (hasPersonalizationConfigured) {
                  OutlinedButton(
                    onClick = clearOptionalFocus,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("clear_focus_btn"),
                  ) {
                    Text(
                      text = "Clear",
                      color = GlassTextSecondary,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }

                Button(
                  onClick = {
                    onboardingInitialStep = 2
                    switchToFocusFilterAfterSave = false
                    showOnboardingSurveyDialog = true
                  },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasPersonalizationConfigured) GlassSurfaceHighlight else Color(0xFF9333EA)
                  ),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("retake_survey_btn"),
                ) {
                  Text(
                    text = if (hasPersonalizationConfigured) "Edit" else "Set Focus",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Button(
                onClick = onShowCoursesFromFocusClick,
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isFocusFilterActive) Color(0xFF10B981) else GlassPrimaryBlue
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("show_focus_courses_btn"),
              ) {
                Icon(
                  imageVector = Icons.Default.RocketLaunch,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isFocusFilterActive) "Showing Courses From Your Focus" else "Show Courses From Your Focus",
                  color = Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }

              if (isFocusFilterActive) {
                OutlinedButton(
                  onClick = { selectedFilter = "All Topics" },
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, GlassAccentBlue),
                  modifier = Modifier.testTag("switch_back_all_topics_btn"),
                ) {
                  Text(
                    text = "All Topics",
                    color = GlassAccentBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }

      // 1.7. Request a Course Banner (1 Request Limit per account)
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(
              BorderStroke(1.dp, Color(0x660EA5E9)),
              RoundedCornerShape(18.dp)
            ),
          colors = CardDefaults.cardColors(containerColor = Color(0x220284C7)),
          shape = RoundedCornerShape(18.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8)))),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Lightbulb,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }

              Column {
                if (activeCourseRequest != null) {
                  Text(
                    text = "Your Request: ${activeCourseRequest!!.requestedTitle}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                  )
                  Text(
                    text = "Status: ${activeCourseRequest!!.status} • Limit: 1 per account",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF7DD3FC),
                  )
                } else {
                  Text(
                    text = "Looking for a Specific Course?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                  Text(
                    text = "Request a course & shape our curriculum (Limit: 1)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFBAE6FD),
                  )
                }
              }
            }

            Button(
              onClick = {
                if (currentUserSession == null) {
                  onOpenAuth()
                } else {
                  showCourseRequestDialog = true
                }
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (activeCourseRequest != null) GlassSurfaceHighlight else Color(0xFF0284C7)
              ),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("request_course_cta_btn"),
            ) {
              Text(
                text = if (activeCourseRequest != null) "View Request" else "Request",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // 3. Filter Chips
      item {
        CourseFilterChips(
          filterOptions = filterOptions,
          selectedFilter = effectiveSelectedFilter,
          onFilterSelected = { filter ->
            if (filter == "Your Focus") {
              onShowCoursesFromFocusClick()
            } else {
              selectedFilter = filter
              if (filter == "All Topics") {
                searchQuery = ""
              }
            }
          },
        )
      }

      // 4. Section Heading for Live Catalog
      item {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = when (effectiveSelectedFilter) {
                "All Topics" -> "All Courses (${filteredCourses.size})"
                "Your Focus" -> "Courses From Your Focus (${filteredCourses.size})"
                else -> "$effectiveSelectedFilter Courses (${filteredCourses.size})"
              },
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = GlassTextPrimary,
            )
            Text(
              text = if (effectiveSelectedFilter == "Your Focus") {
                "Focus: ${userGrind.ifBlank { userInterests.joinToString(", ") }}"
              } else {
                "Live synced catalog"
              },
              style = MaterialTheme.typography.bodySmall,
              color = GlassAccentBlue,
            )
          }

          if (userSession?.isMasterOwnerAdmin() == true) {
            Surface(
              color = Color(0x333B82F6),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.clickable { onOpenAdmin() },
            ) {
              Text(
                text = "+ Add in Admin",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF93C5FD),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      // 5. Course Cards
      if (filteredCourses.isEmpty()) {
        item {
          Card(
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = GlassSurfaceDark),
            shape = RoundedCornerShape(16.dp),
          ) {
            Column(
              modifier = Modifier.padding(24.dp).fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (dbCourses.isEmpty()) {
                Text(
                  text = if (effectiveSession == null) "Sign in to load courses" else "No courses published yet",
                  style = MaterialTheme.typography.titleMedium,
                  color = GlassTextPrimary,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = if (effectiveSession == null) {
                    "Sign in with your account or Google to sync the live course catalog."
                  } else {
                    "Courses added by administrators will appear here automatically."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = GlassTextSecondary,
                  textAlign = TextAlign.Center,
                )
                if (effectiveSession == null) {
                  Button(
                    onClick = onOpenAuth,
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("Sign In to Sync Courses", color = Color.White, fontWeight = FontWeight.Bold)
                  }
                }
              } else if (selectedFilter == "Your Focus") {
                Text(
                  text = "No courses match your current focus yet",
                  style = MaterialTheme.typography.titleMedium,
                  color = GlassTextPrimary,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = "Switch to All Topics to browse all ${dbCourses.size} synced courses or edit your focus track.",
                  style = MaterialTheme.typography.bodySmall,
                  color = GlassTextSecondary,
                  textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Button(
                    onClick = {
                      selectedFilter = "All Topics"
                      searchQuery = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("Show All Topics", color = Color.White, fontWeight = FontWeight.Bold)
                  }
                  OutlinedButton(
                    onClick = {
                      onboardingInitialStep = 2
                      switchToFocusFilterAfterSave = true
                      showOnboardingSurveyDialog = true
                    },
                    border = BorderStroke(1.dp, GlassAccentBlue),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("Edit Focus", color = GlassAccentBlue, fontWeight = FontWeight.Bold)
                  }
                }
              } else {
                Text(
                  text = "No courses match the current filter",
                  style = MaterialTheme.typography.titleMedium,
                  color = GlassTextPrimary,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = "Try clearing your search or switching back to All Topics.",
                  style = MaterialTheme.typography.bodySmall,
                  color = GlassTextSecondary,
                  textAlign = TextAlign.Center,
                )
                Button(
                  onClick = {
                    selectedFilter = "All Topics"
                    searchQuery = ""
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("Show All Topics", color = Color.White, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      } else {
        items(filteredCourses, key = { it.id }) { course ->
          val status = getEnrollmentStatusForCourse(course)
          val courseReviews = allReviewsList.filter { it.courseId == course.id }
          val liveRating = if (courseReviews.isNotEmpty()) courseReviews.map { it.rating.toDouble() }.average() else 0.0
          val liveReviewCount = courseReviews.size

          CourseCategoryCard(
            course = course,
            rating = liveRating,
            reviewCount = liveReviewCount,
            enrollmentStatus = status,
            onCardClick = {
              selectedCourseForDetail = course
            },
            onEnrollClick = {
              if (status == "Accepted") {
                onContinueCourse(course)
              } else {
                onEnrollCourse(course)
              }
            },
          )
        }
      }

      // 6. Honest Sign-In Footer CTA (only shown when signed out)
      if (effectiveSession == null) {
        item {
          FrostedFooterCTA(
            onJoinNowClick = onOpenAuth,
          )
        }
      }
    }
  }

  // Course Detail BottomSheet
  if (selectedCourseForDetail != null) {
    val selectedCourse = selectedCourseForDetail!!
    val detailStatus = getEnrollmentStatusForCourse(selectedCourse)
    CourseDetailModalSheet(
      course = selectedCourse,
      courseDao = courseDao,
      enrollmentStatus = detailStatus,
      onDismiss = { selectedCourseForDetail = null },
      onEnroll = { course ->
        selectedCourseForDetail = null
        if (detailStatus == "Accepted") {
          onContinueCourse(course)
        } else {
          onEnrollCourse(course)
        }
      },
    )
  }

  // CourseHub AI Coach / Study Partner Sheet
  if (showCoachSheet) {
    StudyCoachSheet(
      courses = dbCourses,
      courseDao = courseDao,
      userSession = effectiveSession,
      onDismiss = { showCoachSheet = false },
      onSelectCourse = { course ->
        selectedCourseForDetail = course
      },
    )
  }

  // Account Disabled Alert
  if (isAccountDisabled) {
    userSession?.let { session ->
      AccountDisabledDialog(
        username = session.username,
        onDismiss = onSignOut,
      )
    }
  }

  // Email Verification Dialog
  if (showEmailVerificationDialog && userSession != null) {
    EmailVerificationDialog(
      username = userSession.username,
      initialEmail = userSession.email,
      courseDao = courseDao,
      onDismiss = { showEmailVerificationDialog = false },
      onVerified = { verifiedEmail ->
        showEmailVerificationDialog = false
        coroutineScope.launch {
          snackbarHostState.showSnackbar("Email $verifiedEmail linked and verified!")
        }
      },
    )
  }

  // Popup notifying user that they haven't set up their Focus yet, with a button to open the Focus panel
  if (showFocusNotSetDialog) {
    AlertDialog(
      onDismissRequest = { showFocusNotSetDialog = false },
      modifier = Modifier.testTag("focus_not_set_dialog"),
      icon = {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF8B5CF6), GlassPrimaryBlue))),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.RocketLaunch,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(26.dp),
          )
        }
      },
      title = {
        Text(
          text = "Learning Focus Not Set Yet",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = GlassTextPrimary,
        )
      },
      text = {
        Text(
          text = "You haven't set up your learning focus yet. Tap the button below to open the Focus Panel where you can choose, edit, or change your focus track.",
          style = MaterialTheme.typography.bodyMedium,
          color = GlassTextSecondary,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showFocusNotSetDialog = false
            onboardingInitialStep = 2
            switchToFocusFilterAfterSave = true
            showOnboardingSurveyDialog = true
          },
          colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("open_focus_panel_from_popup_btn"),
        ) {
          Text("Set or Edit Focus", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showFocusNotSetDialog = false }) {
          Text("Keep Viewing All Topics", color = GlassTextSecondary)
        }
      },
      containerColor = GlassSurfaceDark,
      titleContentColor = GlassTextPrimary,
      textContentColor = GlassTextSecondary,
    )
  }

  // Onboarding Interest & Grind Survey / Focus Panel Dialog (optional; opens to step 1 on first install or step 2 from Focus Panel)
  if (showOnboardingSurveyDialog) {
    val initialInterests = remember(userInterests) { userInterests }
    val isGuestMode = effectiveSession == null
    val availableCategories = remember(dbCourses) {
      dbCourses.map { it.category.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .sorted()
    }
    OnboardingSurveyDialog(
      initialInterests = initialInterests,
      initialGrind = userGrind,
      initialExperience = userExperience,
      initialStep = onboardingInitialStep,
      availableCategories = availableCategories,
      showAccountRecommendationNote = isGuestMode,
      onNavigateToLogin = {
        showOnboardingSurveyDialog = false
        switchToFocusFilterAfterSave = false
        sessionManager.markFreshInstallPersonalizationHandled()
        onOpenAuth()
      },
      onNavigateToCreateAccount = {
        showOnboardingSurveyDialog = false
        switchToFocusFilterAfterSave = false
        sessionManager.markFreshInstallPersonalizationHandled()
        onOpenCreateAccount()
      },
      onDismiss = {
        showOnboardingSurveyDialog = false
        switchToFocusFilterAfterSave = false
        if (isGuestMode) {
          sessionManager.markFreshInstallPersonalizationHandled()
        }
      },
      onComplete = { interestsList, grindField, experience ->
        showOnboardingSurveyDialog = false
        val shouldSwitchToFocus = switchToFocusFilterAfterSave && (grindField.isNotBlank() || interestsList.isNotEmpty())
        switchToFocusFilterAfterSave = false
        val interestsString = interestsList.joinToString(", ")

        if (effectiveSession == null) {
          if (interestsString.isBlank() && grindField.isBlank() && experience.isBlank()) {
            sessionManager.clearGuestPreferences()
          } else {
            sessionManager.saveGuestPreferences(
              interests = interestsString,
              grindField = grindField,
              experienceLevel = experience,
            )
          }
          guestPrefs = sessionManager.getGuestPreferences()
        } else {
          val updatedSession = effectiveSession.copy(
            interests = interestsString,
            grindField = grindField,
            experienceLevel = experience,
            hasCompletedOnboarding = true,
          )
          currentUserSession = updatedSession
          sessionManager.saveSession(updatedSession)

          coroutineScope.launch(Dispatchers.IO) {
            try {
              val user = courseDao.getUserByUsername(updatedSession.username)
              if (user != null) {
                val updatedUser = user.copy(
                  interests = interestsString,
                  grindField = grindField,
                  experienceLevel = experience,
                  hasCompletedOnboarding = true,
                )
                courseDao.insertUser(updatedUser)
                FirebaseFirestoreService.saveUserToCloud(updatedUser)
              }
            } catch (e: Exception) {
              e.printStackTrace()
            }
          }
        }

        if (shouldSwitchToFocus) {
          selectedFilter = "Your Focus"
        } else if (grindField.isBlank() && interestsList.isEmpty() && selectedFilter == "Your Focus") {
          selectedFilter = "All Topics"
        }

        coroutineScope.launch {
          val msg = if (grindField.isBlank() && interestsList.isEmpty()) {
            "No specific focus set — showing all topics."
          } else if (shouldSwitchToFocus) {
            "Focus saved! Showing courses for '${grindField.ifBlank { interestsString }}'."
          } else {
            "Preferences saved! Tap 'Show Courses From Your Focus' anytime to filter."
          }
          snackbarHostState.showSnackbar(msg)
        }
      },
    )
  }

  // Course Request Dialog (Strict limit: 1 request per account)
  if (showCourseRequestDialog && currentUserSession != null) {
    CourseRequestDialog(
      username = currentUserSession!!.username,
      userId = currentUserSession!!.userId,
      userEmail = currentUserSession!!.email,
      existingRequest = activeCourseRequest,
      onDismiss = { showCourseRequestDialog = false },
      onSubmit = { title, details, level ->
        showCourseRequestDialog = false
        val requestId = activeCourseRequest?.id ?: "req_${currentUserSession!!.username}_${System.currentTimeMillis()}"
        val newRequest = CourseRequestEntity(
          id = requestId,
          username = currentUserSession!!.username,
          userId = currentUserSession!!.userId,
          userEmail = currentUserSession!!.email,
          requestedTitle = title,
          details = details,
          preferredLevel = level,
          status = activeCourseRequest?.status ?: "Under Review",
          createdAt = activeCourseRequest?.createdAt ?: System.currentTimeMillis(),
          adminNotes = activeCourseRequest?.adminNotes ?: "",
        )

        FirebaseFirestoreService.submitCourseRequest(newRequest, courseDao) { success, error ->
          coroutineScope.launch {
            if (success) {
              snackbarHostState.showSnackbar("Course request submitted! Our curriculum team will review it.")
            } else {
              snackbarHostState.showSnackbar("Notice: ${error ?: "Request recorded."}")
            }
          }
        }
      },
      onDeleteExisting = { reqId ->
        FirebaseFirestoreService.deleteCourseRequestFromCloud(reqId, courseDao)
        coroutineScope.launch {
          snackbarHostState.showSnackbar("Course request cancelled.")
        }
      },
    )
  }
}

/**
 * Ambient background orbs providing soft atmospheric gradient glows
 */
@Composable
fun AmbientGlowBackground() {
  Box(modifier = Modifier.fillMaxSize()) {
    Box(
      modifier =
        Modifier
          .size(320.dp)
          .align(Alignment.TopEnd)
          .offset(x = 80.dp, y = (-40).dp)
          .background(
            Brush.radialGradient(
              colors = listOf(GlassIndigoOrb.copy(alpha = 0.45f), Color.Transparent),
            ),
            CircleShape,
          ),
    )

    Box(
      modifier =
        Modifier
          .size(260.dp)
          .align(Alignment.CenterStart)
          .offset(x = (-60).dp, y = (-80).dp)
          .background(
            Brush.radialGradient(
              colors = listOf(GlassAccentBlue.copy(alpha = 0.35f), Color.Transparent),
            ),
            CircleShape,
          ),
    )

    Box(
      modifier =
        Modifier
          .size(340.dp)
          .align(Alignment.BottomStart)
          .offset(x = (-80).dp, y = 60.dp)
          .background(
            Brush.radialGradient(
              colors = listOf(GlassEmeraldOrb.copy(alpha = 0.30f), Color.Transparent),
            ),
            CircleShape,
          ),
    )
  }
}

@Composable
fun FrostedHeroSection(
  onExploreClick: () -> Unit,
  onFocusClick: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.4f,
    targetValue = 1.0f,
    animationSpec =
      infiniteRepeatable(
        animation = tween(1200, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
    label = "pulseAlpha",
  )

  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
        .clip(RoundedCornerShape(24.dp))
        .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(24.dp)),
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_hero_courses),
      contentDescription = "CourseHub Course Catalog",
      modifier =
        Modifier
          .fillMaxWidth()
          .height(310.dp),
      contentScale = ContentScale.Crop,
    )

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(310.dp)
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  Color(0x600F172A),
                  Color(0xB30F172A),
                  Color(0xE60F172A),
                ),
            ),
          ),
    )

    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(310.dp)
          .padding(20.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        color = Color(0x333B82F6),
        shape = RoundedCornerShape(100.dp),
        border = BorderStroke(1.dp, Color(0x6660A5FA)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(GlassEmeraldDot.copy(alpha = pulseAlpha)),
          )
          Text(
            text = "LIVE COURSE CATALOG",
            style = MaterialTheme.typography.labelSmall,
            color = GlassAccentBlue,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
          )
        }
      }

      Column {
        Text(
          text =
            buildAnnotatedString {
              append("Learn Skills That Matter With ")
              withStyle(SpanStyle(color = GlassAccentBlue, fontWeight = FontWeight.ExtraBold)) {
                append("CourseHub")
              }
            },
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = GlassTextPrimary,
          lineHeight = 34.sp,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "Browse synced courses, filter by your learning focus, and ask your Study Partner anytime.",
          style = MaterialTheme.typography.bodyMedium,
          color = GlassTextSecondary,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onExploreClick,
            modifier =
              Modifier
                .weight(1f)
                .height(48.dp)
                .shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = GlassPrimaryBlue)
                .testTag("hero_explore_button"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = GlassPrimaryBlue,
                contentColor = Color.White,
              ),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(
              text = "Explore Courses",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }

          OutlinedButton(
            onClick = onFocusClick,
            modifier =
              Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("hero_browse_button"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(
              text = "Your Focus",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}


@Composable
fun CourseFilterChips(
  filterOptions: List<String>,
  selectedFilter: String,
  onFilterSelected: (String) -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    filterOptions.forEach { filter ->
      val isSelected = filter == selectedFilter
      FilterChip(
        selected = isSelected,
        onClick = { onFilterSelected(filter) },
        label = {
          Text(
            text = filter,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
          )
        },
        colors =
          FilterChipDefaults.filterChipColors(
            containerColor = GlassSurface,
            selectedContainerColor = GlassPrimaryBlue,
            labelColor = GlassTextSecondary,
            selectedLabelColor = Color.White,
          ),
        border =
          BorderStroke(
            width = 1.dp,
            color = if (isSelected) GlassAccentBlue else GlassBorder,
          ),
        shape = RoundedCornerShape(100.dp),
        modifier = Modifier.testTag("filter_chip_$filter"),
      )
    }
  }
}

@Composable
fun CourseCategoryCard(
  course: CourseEntity,
  rating: Double = 0.0,
  reviewCount: Int = 0,
  enrollmentStatus: String? = null,
  onCardClick: () -> Unit,
  onEnrollClick: (CourseEntity) -> Unit = {},
) {
  val imageRes =
    when (course.drawableName) {
      "img_course_tech" -> R.drawable.img_course_tech
      "img_course_design" -> R.drawable.img_course_design
      "img_course_business" -> R.drawable.img_course_business
      else -> R.drawable.img_course_tech
    }

  val primaryImageModel = remember(course.imageUrls, course.drawableName) {
    val tokens = ImageHelper.splitImageUrls(course.imageUrls)
    tokens.firstOrNull()?.ifBlank { null } ?: course.drawableName
  }

  val categoryIcon = remember(course.category) {
    val cat = course.category.lowercase()
    when {
      cat.contains("ai") || cat.contains("artificial") || cat.contains("machine") -> Icons.Default.Psychology
      cat.contains("design") || cat.contains("ui") || cat.contains("ux") -> Icons.Default.Palette
      cat.contains("lead") || cat.contains("business") || cat.contains("manage") -> Icons.Default.TrendingUp
      else -> Icons.Default.Category
    }
  }

  Card(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
        .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(20.dp))
        .clickable { onCardClick() }
        .testTag("course_card_${course.id}"),
    colors =
      CardDefaults.cardColors(
        containerColor = GlassSurface,
      ),
    shape = RoundedCornerShape(20.dp),
  ) {
    Column {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(150.dp),
      ) {
        AppImage(
          model = primaryImageModel,
          contentDescription = course.title,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
          fallbackResId = imageRes,
        )

        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, Color(0xCC0F172A)),
                ),
              ),
        )

        Surface(
          color = Color(0x990F172A),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, GlassBorder),
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(12.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Star,
              contentDescription = "Rating",
              tint = if (reviewCount > 0) GlassAmber else Color(0x88CBD5E1),
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (reviewCount > 0) String.format(java.util.Locale.US, "%.1f (%d)", rating, reviewCount) else "New",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
        }

        Surface(
          color = Color(course.colorHex).copy(alpha = 0.25f),
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, Color(course.colorHex).copy(alpha = 0.5f)),
          modifier =
            Modifier
              .align(Alignment.BottomStart)
              .padding(12.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = categoryIcon,
              contentDescription = null,
              tint = Color(course.colorHex),
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = course.category,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = Color(course.colorHex),
            )
          }
        }
      }

      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = course.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = GlassTextPrimary,
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
          text = course.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = GlassAccentBlue,
          fontWeight = FontWeight.Medium,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = course.description,
          style = MaterialTheme.typography.bodySmall,
          color = GlassTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "⏱ ${course.duration}",
              style = MaterialTheme.typography.labelSmall,
              color = GlassTextMuted,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              val discountPercent = course.calculateDiscountPercentage()
              if (discountPercent != null) {
                Surface(
                  color = Color(0x33EF4444),
                  shape = RoundedCornerShape(6.dp),
                  border = BorderStroke(1.dp, Color(0x66EF4444)),
                ) {
                  Text(
                    text = "$discountPercent% OFF",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF87171),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              if (course.originalPrice.isNotBlank() && course.originalPrice != course.price) {
                Text(
                  text = course.originalPrice,
                  style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                  color = GlassTextMuted,
                )
              }
              Surface(
                color = Color(0x3310B981),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0x6610B981)),
              ) {
                Text(
                  text = course.price,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF34D399),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }

          when (enrollmentStatus) {
            "Accepted" -> {
              Button(
                onClick = { onEnrollClick(course) },
                modifier = Modifier.height(36.dp).testTag("course_card_continue_btn_${course.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
              ) {
                Text(
                  text = "Continue Course ▶",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
              }
            }
            "Pending" -> {
              OutlinedButton(
                onClick = { onEnrollClick(course) },
                modifier = Modifier.height(36.dp).testTag("course_card_pending_btn_${course.id}"),
                border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0x22F59E0B)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
              ) {
                Text(
                  text = "Pending Approval ⏳",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = Color(0xFFFBBF24),
                )
              }
            }
            else -> {
              Button(
                onClick = { onEnrollClick(course) },
                modifier = Modifier.height(36.dp).testTag("course_card_enroll_btn_${course.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
              ) {
                Text(
                  text = "Enroll Now",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun FrostedFooterCTA(onJoinNowClick: () -> Unit) {
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 20.dp)
        .clip(RoundedCornerShape(24.dp))
        .background(
          Brush.verticalGradient(
            listOf(GlassSurfaceHighlight, GlassSurfaceDark),
          ),
        )
        .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(24.dp))
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "Sync Your Learning",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = GlassTextPrimary,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "Sign in to load synced courses, save your Study Partner history, and enroll in topics.",
        style = MaterialTheme.typography.bodyMedium,
        color = GlassTextSecondary,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(16.dp))

      Button(
        onClick = onJoinNowClick,
        modifier =
          Modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = GlassPrimaryBlue)
            .testTag("footer_join_now_button"),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = GlassPrimaryBlue,
            contentColor = Color.White,
          ),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(
          text = "Sign In / Create Account",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
fun FrostedSearchBar(
  query: String,
  recentSearches: List<RecentSearchEntity>,
  suggestedTopics: List<String> = emptyList(),
  onQueryChange: (String) -> Unit,
  onSearchTriggered: (String) -> Unit,
  onDeleteRecentSearch: (String) -> Unit,
  onClearAllRecentSearches: () -> Unit,
) {
  val focusManager = LocalFocusManager.current
  var isFocused by remember { mutableStateOf(false) }
  var showDropdown by remember { mutableStateOf(false) }

  val matchingRecentSearches = remember(recentSearches, query) {
    if (query.isBlank()) {
      recentSearches
    } else {
      recentSearches.filter { it.query.contains(query, ignoreCase = true) }
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = GlassSurfaceDark,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, if (isFocused) GlassAccentBlue else GlassBorder),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Default.Search,
          contentDescription = "Search",
          tint = if (isFocused) GlassAccentBlue else GlassTextMuted,
          modifier = Modifier.size(20.dp),
        )

        OutlinedTextField(
          value = query,
          onValueChange = {
            onQueryChange(it)
            showDropdown = true
          },
          placeholder = {
            Text(
              text = "Search courses by title, category, or instructor...",
              style = MaterialTheme.typography.bodyMedium,
              color = GlassTextMuted,
            )
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions =
            KeyboardActions(
              onSearch = {
                focusManager.clearFocus()
                showDropdown = false
                if (query.isNotBlank()) {
                  onSearchTriggered(query)
                }
              },
            ),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = Color.Transparent,
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
              cursorColor = GlassAccentBlue,
            ),
          modifier =
            Modifier
              .weight(1f)
              .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
                if (focusState.isFocused) {
                  showDropdown = true
                }
              }
              .testTag("landing_search_text_field"),
        )

        if (query.isNotEmpty()) {
          IconButton(
            onClick = {
              onQueryChange("")
              showDropdown = true
            },
            modifier = Modifier.size(28.dp).testTag("clear_search_input_btn"),
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Clear Search",
              tint = GlassTextMuted,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    // Recent Searches Dropdown Menu
    AnimatedVisibility(
      visible = showDropdown && (isFocused || matchingRecentSearches.isNotEmpty()),
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically(),
    ) {
      Card(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(16.dp))
            .testTag("recent_searches_dropdown"),
        colors = CardDefaults.cardColors(containerColor = GlassSurfaceDark),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(
          modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (matchingRecentSearches.isNotEmpty()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.History,
                  contentDescription = null,
                  tint = GlassAccentBlue,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "Recent Searches",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = GlassTextSecondary,
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                  Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                      onClearAllRecentSearches()
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("clear_recent_searches_btn"),
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteSweep,
                  contentDescription = "Clear all",
                  tint = Color(0xFFF87171),
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Clear all",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                  color = Color(0xFFF87171),
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }

            matchingRecentSearches.forEach { searchItem ->
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                      onQueryChange(searchItem.query)
                      onSearchTriggered(searchItem.query)
                      focusManager.clearFocus()
                      showDropdown = false
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("recent_search_item_${searchItem.query}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = GlassTextMuted,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = searchItem.query,
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                IconButton(
                  onClick = {
                    onDeleteRecentSearch(searchItem.query)
                  },
                  modifier =
                    Modifier
                      .size(28.dp)
                      .testTag("delete_recent_search_${searchItem.query}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove query",
                    tint = GlassTextMuted,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          } else if (query.isNotBlank()) {
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    onSearchTriggered(query)
                    focusManager.clearFocus()
                    showDropdown = false
                  }
                  .padding(horizontal = 8.dp, vertical = 8.dp)
                  .testTag("direct_search_prompt"),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = GlassAccentBlue,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Search for \"$query\"",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = GlassAccentBlue,
              )
            }
          } else if (suggestedTopics.isNotEmpty()) {
            // Dynamic category suggestions from live catalog
            Column(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "Available Categories",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = GlassTextMuted,
              )
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                suggestedTopics.forEach { topic ->
                  Surface(
                    color = Color(0x263B82F6),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0x333B82F6)),
                    modifier =
                      Modifier.clickable {
                        onQueryChange(topic)
                        onSearchTriggered(topic)
                        focusManager.clearFocus()
                        showDropdown = false
                      },
                  ) {
                    Text(
                      text = topic,
                      style = MaterialTheme.typography.labelSmall,
                      color = GlassAccentBlue,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }
          } else {
            Text(
              text = "Type a course title, category, or instructor to search.",
              style = MaterialTheme.typography.bodySmall,
              color = GlassTextMuted,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
          }

          // Close dropdown footer button
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.End,
          ) {
            Text(
              text = "Close",
              style = MaterialTheme.typography.labelSmall,
              color = GlassTextMuted,
              modifier =
                Modifier
                  .clickable {
                    focusManager.clearFocus()
                    showDropdown = false
                  }
                  .padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}

/**
 * Bottom Frosted Glass Navigation Bar
 */
@Composable
fun FrostedGlassBottomNav(
  userSession: UserSession? = null,
  onOpenAuth: () -> Unit,
  onOpenAccount: () -> Unit,
  onOpenCoach: () -> Unit = {},
  onTabSelect: (String) -> Unit,
) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .border(BorderStroke(1.dp, Color(0x26FFFFFF)))
        .navigationBarsPadding(),
    color = Color(0xEE0B1120),
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Home Tab
      BottomNavItem(
        title = "Home",
        icon = Icons.Default.Home,
        isSelected = true,
        onClick = { onTabSelect("Home") },
        modifier = Modifier.weight(1f),
      )

      // My Learning Tab
      BottomNavItem(
        title = "My Learning",
        icon = Icons.Default.MenuBook,
        isSelected = false,
        onClick = {
          if (userSession != null) {
            onOpenAccount()
          } else {
            onOpenAuth()
          }
        },
        modifier = Modifier.weight(1f),
      )

      // AI Study Coach Tab
      BottomNavItem(
        title = "Coach",
        icon = Icons.Default.AutoAwesome,
        isSelected = false,
        onClick = onOpenCoach,
        modifier = Modifier.weight(1f),
      )

      // Account Tab (Directly opens Account Profile if signed in, or Sign In page if signed out)
      BottomNavItem(
        title = if (userSession != null) (if (userSession.isMasterOwnerAdmin()) "Admin" else userSession.username) else "Account",
        icon = if (userSession?.isMasterOwnerAdmin() == true) Icons.Default.AdminPanelSettings else Icons.Default.Person,
        isSelected = false,
        onClick = {
          if (userSession != null) {
            onOpenAccount()
          } else {
            onOpenAuth()
          }
        },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
fun BottomNavItem(
  title: String,
  icon: ImageVector,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .height(56.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable { onClick() }
        .padding(vertical = 4.dp)
        .testTag("nav_item_$title"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      if (isSelected) {
        Box(
          modifier =
            Modifier
              .size(width = 44.dp, height = 26.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(Color(0x333B82F6)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = GlassAccentBlue,
            modifier = Modifier.size(18.dp),
          )
        }
      } else {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = GlassTextMuted,
          modifier = Modifier.size(20.dp),
        )
      }

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
        color = if (isSelected) GlassAccentBlue else GlassTextMuted,
        maxLines = 1,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailModalSheet(
  course: CourseEntity,
  courseDao: CourseDao,
  enrollmentStatus: String? = null,
  onDismiss: () -> Unit,
  onEnroll: (CourseEntity) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val reviews by courseDao.getReviewsForCourse(course.id).collectAsState(initial = emptyList())

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = GlassSurfaceDark,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color(course.colorHex).copy(alpha = 0.2f),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = course.category,
            style = MaterialTheme.typography.labelMedium,
            color = Color(course.colorHex),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }

        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = GlassTextMuted)
        }
      }

      val primaryDetailImage = remember(course.imageUrls, course.drawableName) {
        val tokens = ImageHelper.splitImageUrls(course.imageUrls)
        tokens.firstOrNull()?.ifBlank { null } ?: course.drawableName
      }
      val fallbackRes = when (course.drawableName) {
        "img_course_design" -> R.drawable.img_course_design
        "img_course_business" -> R.drawable.img_course_business
        else -> R.drawable.img_course_tech
      }

      Spacer(modifier = Modifier.height(10.dp))

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(160.dp)
          .clip(RoundedCornerShape(16.dp))
          .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(16.dp)),
      ) {
        AppImage(
          model = primaryDetailImage,
          contentDescription = course.title,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
          fallbackResId = fallbackRes,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = course.title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = GlassTextPrimary,
      )

      Text(
        text = course.subtitle,
        style = MaterialTheme.typography.titleSmall,
        color = GlassAccentBlue,
      )

      val dynamicRating = remember(reviews) {
        if (reviews.isNotEmpty()) reviews.map { it.rating.toDouble() }.average() else 0.0
      }
      val dynamicCount = reviews.size

      Spacer(modifier = Modifier.height(6.dp))

      if (dynamicCount > 0) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            repeat(5) { index ->
              val isFilled = (index + 1) <= kotlin.math.round(dynamicRating).toInt()
              Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = if (isFilled) GlassAmber else Color(0x44CBD5E1),
                modifier = Modifier.size(16.dp),
              )
            }
          }
          Text(
            text = String.format(java.util.Locale.US, "%.1f (%d %s)", dynamicRating, dynamicCount, if (dynamicCount == 1) "review" else "reviews"),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = GlassAmber,
          )
        }
      } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            repeat(5) {
              Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0x44CBD5E1),
                modifier = Modifier.size(16.dp),
              )
            }
          }
          Text(
            text = "No student reviews yet",
            style = MaterialTheme.typography.bodySmall,
            color = GlassTextMuted,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = course.description,
        style = MaterialTheme.typography.bodyMedium,
        color = GlassTextSecondary,
      )

      Spacer(modifier = Modifier.height(16.dp))

      // Instructor and Specs
      Card(
        modifier = Modifier.fillMaxWidth().border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = GlassSurface),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Instructor", style = MaterialTheme.typography.bodySmall, color = GlassTextMuted)
            Text(course.instructor, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Duration", style = MaterialTheme.typography.bodySmall, color = GlassTextMuted)
            Text(course.duration, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Level", style = MaterialTheme.typography.bodySmall, color = GlassTextMuted)
            Text(course.level, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Price", style = MaterialTheme.typography.bodySmall, color = GlassTextMuted)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              val discountPercent = course.calculateDiscountPercentage()
              if (discountPercent != null) {
                Surface(
                  color = Color(0x33EF4444),
                  shape = RoundedCornerShape(6.dp),
                  border = BorderStroke(1.dp, Color(0x66EF4444)),
                ) {
                  Text(
                    text = "$discountPercent% OFF",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF87171),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
              if (course.originalPrice.isNotBlank() && course.originalPrice != course.price) {
                Text(
                  text = course.originalPrice,
                  style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                  color = GlassTextMuted,
                )
              }
              Text(course.price, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
            }
          }
        }
      }

      // Reviews Section if available
      if (reviews.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Student Reviews (${reviews.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = GlassTextPrimary,
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        reviews.forEach { rev ->
          Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0x330F172A)),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(12.dp),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = rev.authorName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = GlassTextPrimary,
                  )
                  if (rev.role.isNotBlank()) {
                    Text(
                      text = rev.role,
                      style = MaterialTheme.typography.labelSmall,
                      color = GlassTextMuted,
                    )
                  }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  repeat(rev.rating.toInt().coerceIn(1, 5)) {
                    Icon(
                      imageVector = Icons.Default.Star,
                      contentDescription = null,
                      tint = GlassAmber,
                      modifier = Modifier.size(13.dp),
                    )
                  }
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = rev.comment,
                style = MaterialTheme.typography.bodySmall,
                color = GlassTextSecondary,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      when (enrollmentStatus) {
        "Accepted" -> {
          Button(
            onClick = { onEnroll(course) },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("continue_course_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("Continue Course ▶", fontWeight = FontWeight.Bold, color = Color.White)
          }
        }
        "Pending" -> {
          Button(
            onClick = { onEnroll(course) },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pending_approval_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("Pending Admin Approval ⏳", fontWeight = FontWeight.Bold, color = Color.Black)
          }
        }
        else -> {
          Button(
            onClick = { onEnroll(course) },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("enroll_now_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("Enroll in Course • ${course.price}", fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
