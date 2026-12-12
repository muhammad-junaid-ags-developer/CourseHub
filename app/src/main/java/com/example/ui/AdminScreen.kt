package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyRow
import coil.compose.AsyncImage
import com.example.util.AppImage
import com.example.util.ImageHelper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Tab
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.example.data.UserEntity
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppDatabase
import com.example.data.CourseDao
import com.example.data.CourseEntity
import com.example.data.EnrollmentEntity
import com.example.data.UserSession
import com.example.ui.theme.GlassAccentBlue
import com.example.ui.theme.GlassBackground
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPrimaryBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassSurfaceHighlight
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

import com.example.data.CourseRequestEntity
import androidx.compose.material.icons.filled.Lightbulb

enum class AdminTab(val title: String) {
  NOTIFICATIONS("Notifications"),
  COURSES("Course Catalog"),
  REQUESTS("Course Requests"),
  PROMO_CODES("Promo Codes"),
  USERS("Accounts"),
  RELEASES("App Releases"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
  userSession: UserSession,
  courseDao: CourseDao,
  onExitAdmin: () -> Unit,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  // Real-time Room database Flows
  val courses by courseDao.getAllCourses().collectAsState(initial = emptyList())
  val allEnrollments by courseDao.getAllEnrollments().collectAsState(initial = emptyList())
  val pendingCount by courseDao.getPendingEnrollmentsCount().collectAsState(initial = 0)
  val allUsers by courseDao.observeAllUsers().collectAsState(initial = emptyList())
  val allCourseRequests by courseDao.observeAllCourseRequests().collectAsState(initial = emptyList())

  var selectedTab by remember { mutableStateOf(AdminTab.NOTIFICATIONS) }
  var notifFilter by remember { mutableStateOf("All") } // "All", "Pending", "Accepted", "Rejected"

  var searchQuery by remember { mutableStateOf("") }
  var showAddBottomSheet by remember { mutableStateOf(false) }
  var showAddPromoDialog by remember { mutableStateOf(false) }
  var courseToEdit by remember { mutableStateOf<CourseEntity?>(null) }
  var courseToDelete by remember { mutableStateOf<CourseEntity?>(null) }
  var isCloudSyncing by remember { mutableStateOf(false) }
  var lastSyncedTime by remember { mutableStateOf("Just now") }

  // Auto-sync incoming enrollments, users, courses, and requests from cloud on opening Admin Screen and poll periodically
  LaunchedEffect(Unit) {
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    while (isActive) {
      withContext(Dispatchers.IO) {
        com.example.data.CloudSyncService.syncAllUsersFromCloud(courseDao)
        com.example.data.CloudSyncService.syncAllEnrollmentsFromCloud(courseDao)
        com.example.data.CloudSyncService.syncAllCoursesFromCloud(courseDao)
        com.example.data.FirebaseFirestoreService.fetchAllCourseRequestsFromFirestore(courseDao)
      }
      lastSyncedTime = timeFormat.format(Date())
      delay(4000) // Poll every 4 seconds so admin sees incoming applications & accounts automatically
    }
  }

  val filteredCourses = remember(courses, searchQuery) {
    if (searchQuery.isBlank()) {
      courses
    } else {
      courses.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
          it.category.contains(searchQuery, ignoreCase = true) ||
          it.instructor.contains(searchQuery, ignoreCase = true)
      }
    }
  }

  val filteredEnrollments = remember(allEnrollments, notifFilter) {
    // Deduplicate so Admin does not see duplicate entries for the same student + course
    val deduped = allEnrollments.groupBy {
      val userKey = if (it.userId.isNotBlank()) it.userId.lowercase() else it.username.lowercase()
      "$userKey|${it.courseTitle.lowercase()}"
    }.values.map { list ->
      list.firstOrNull { it.status.equals("Pending", ignoreCase = true) } ?: list.first()
    }

    when (notifFilter) {
      "Pending" -> deduped.filter { it.status.equals("Pending", ignoreCase = true) }
      "Accepted" -> deduped.filter { it.status.equals("Accepted", ignoreCase = true) || it.status.equals("Active", ignoreCase = true) }
      "Rejected" -> deduped.filter { it.status.equals("Rejected", ignoreCase = true) }
      else -> deduped
    }
  }

  val handleStatusUpdate = { enrollment: EnrollmentEntity, newStatus: String ->
    coroutineScope.launch {
      withContext(Dispatchers.IO) {
        courseDao.updateEnrollmentStatus(enrollment.id, newStatus)
        // Also update any matching local rows in case of multiple submissions
        val allLocal = courseDao.getAllEnrollmentsList()
        for (local in allLocal) {
          if (com.example.data.CloudSyncService.isSameEnrollment(local, enrollment)) {
            courseDao.updateEnrollmentStatus(local.id, newStatus)
          }
        }
        // Sync status to Firestore cloud so student's phone receives the update
        com.example.data.FirebaseFirestoreService.updateEnrollmentStatusInCloud(enrollment, newStatus)
        // Also update Universal Cloud status
        com.example.data.CloudSyncService.updateEnrollmentStatusInUniversalCloud(enrollment, newStatus)
      }

      val isAccepted = newStatus.equals("Accepted", ignoreCase = true)
      val actionMsg = if (isAccepted) "ACCEPTED & Enrolled" else "REJECTED"
      snackbarHostState.showSnackbar("Enrollment $actionMsg for ${enrollment.username} (ID: ${enrollment.userId})")
    }
    Unit
  }

  Scaffold(
    containerColor = GlassBackground,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "Admin Control Center",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = GlassTextPrimary,
            )
            Text(
              text = "${pendingCount} Pending • ${courses.size} Courses • Cloud: $lastSyncedTime",
              style = MaterialTheme.typography.labelSmall,
              color = if (pendingCount > 0) Color(0xFFFBBF24) else Color(0xFF34D399),
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onExitAdmin,
            modifier = Modifier.testTag("admin_back_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back to Hub",
              tint = Color.White,
            )
          }
        },
        actions = {
          IconButton(
            onClick = {
              if (!isCloudSyncing) {
                isCloudSyncing = true
                coroutineScope.launch {
                  val syncResult = withContext(Dispatchers.IO) {
                    com.example.data.CloudSyncService.syncAllUsersFromCloud(courseDao)
                    val res = com.example.data.CloudSyncService.syncAllEnrollmentsFromCloud(courseDao)
                    com.example.data.CloudSyncService.syncAllCoursesFromCloud(courseDao)
                    com.example.data.FirebaseFirestoreService.fetchAllCourseRequestsFromFirestore(courseDao)
                    res
                  }
                  isCloudSyncing = false
                  if (syncResult.isSuccess) {
                    snackbarHostState.showSnackbar("Synced with Cloud: ${syncResult.count} applications & ${allUsers.size} accounts")
                  } else {
                    snackbarHostState.showSnackbar(syncResult.errorMessage ?: "Cloud sync failed")
                  }
                }
              }
            },
            modifier = Modifier.testTag("admin_cloud_sync_btn"),
          ) {
            Icon(
              imageVector = Icons.Default.Sync,
              contentDescription = "Sync Cloud Now",
              tint = if (isCloudSyncing) Color(0xFF38BDF8) else GlassTextPrimary,
            )
          }

          IconButton(
            onClick = {
              coroutineScope.launch(Dispatchers.IO) {
                AppDatabase.populateInitialData(courseDao)
                com.example.data.CloudSyncService.syncAllUsersFromCloud(courseDao)
                com.example.data.CloudSyncService.syncAllEnrollmentsFromCloud(courseDao)
                com.example.data.CloudSyncService.syncAllCoursesFromCloud(courseDao)
                com.example.data.FirebaseFirestoreService.fetchAllCourseRequestsFromFirestore(courseDao)
                snackbarHostState.showSnackbar("Synced all accounts, applications & courses from cloud")
              }
            },
            modifier = Modifier.testTag("admin_reset_seed_btn"),
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = "Refresh Cloud Data",
              tint = GlassTextSecondary,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = GlassSurfaceDark),
      )
    },
    floatingActionButton = {
      if (selectedTab == AdminTab.COURSES) {
        FloatingActionButton(
          onClick = { showAddBottomSheet = true },
          containerColor = GlassPrimaryBlue,
          contentColor = Color.White,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.testTag("fab_add_course"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.Add, contentDescription = "Add Course")
            Text("Add Course", fontWeight = FontWeight.Bold)
          }
        }
      } else if (selectedTab == AdminTab.PROMO_CODES) {
        FloatingActionButton(
          onClick = { showAddPromoDialog = true },
          containerColor = Color(0xFF10B981),
          contentColor = Color.White,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.testTag("fab_add_promo"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.Add, contentDescription = "Add Promo Code")
            Text("New Promo", fontWeight = FontWeight.Bold)
          }
        }
      }
    },
  ) { paddingValues ->
    Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
      AmbientGlowBackground()

      Column(modifier = Modifier.fillMaxSize()) {
        // Tab Navigation for Admin Screen
        Surface(
          color = GlassSurfaceDark,
          modifier = Modifier.fillMaxWidth(),
        ) {
          ScrollableTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = Color.Transparent,
            contentColor = Color.White,
            edgePadding = 12.dp,
            indicator = { tabPositions ->
              TabRowDefaults.SecondaryIndicator(
                Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                color = GlassAccentBlue,
                height = 3.dp,
              )
            },
          ) {
            Tab(
              selected = selectedTab == AdminTab.NOTIFICATIONS,
              onClick = { selectedTab = AdminTab.NOTIFICATIONS },
              text = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = if (selectedTab == AdminTab.NOTIFICATIONS) {
                      if (pendingCount > 0) Color(0xFFFBBF24) else GlassAccentBlue
                    } else GlassTextMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Enrollment Requests",
                    fontWeight = if (selectedTab == AdminTab.NOTIFICATIONS) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedTab == AdminTab.NOTIFICATIONS) GlassTextPrimary else GlassTextMuted,
                  )
                  if (pendingCount > 0) {
                    Surface(
                      color = Color(0xFFEF4444),
                      shape = CircleShape,
                    ) {
                      Text(
                        text = "$pendingCount",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
              },
            )

            Tab(
              selected = selectedTab == AdminTab.COURSES,
              onClick = { selectedTab = AdminTab.COURSES },
              text = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = if (selectedTab == AdminTab.COURSES) GlassAccentBlue else GlassTextMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Courses",
                    fontWeight = if (selectedTab == AdminTab.COURSES) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedTab == AdminTab.COURSES) GlassTextPrimary else GlassTextMuted,
                  )
                }
              },
            )

            Tab(
              selected = selectedTab == AdminTab.REQUESTS,
              onClick = { selectedTab = AdminTab.REQUESTS },
              text = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = if (selectedTab == AdminTab.REQUESTS) Color(0xFFF59E0B) else GlassTextMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Requests (${allCourseRequests.size})",
                    fontWeight = if (selectedTab == AdminTab.REQUESTS) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedTab == AdminTab.REQUESTS) GlassTextPrimary else GlassTextMuted,
                  )
                }
              },
            )

            Tab(
              selected = selectedTab == AdminTab.PROMO_CODES,
              onClick = { selectedTab = AdminTab.PROMO_CODES },
              text = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.ReceiptLong,
                    contentDescription = null,
                    tint = if (selectedTab == AdminTab.PROMO_CODES) Color(0xFF34D399) else GlassTextMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Coupons",
                    fontWeight = if (selectedTab == AdminTab.PROMO_CODES) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedTab == AdminTab.PROMO_CODES) GlassTextPrimary else GlassTextMuted,
                  )
                }
              },
            )

            Tab(
              selected = selectedTab == AdminTab.USERS,
              onClick = { selectedTab = AdminTab.USERS },
              text = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Group,
                    contentDescription = null,
                    tint = if (selectedTab == AdminTab.USERS) Color(0xFF60A5FA) else GlassTextMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Accounts (${allUsers.size})",
                    fontWeight = if (selectedTab == AdminTab.USERS) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedTab == AdminTab.USERS) GlassTextPrimary else GlassTextMuted,
                  )
                }
              },
            )

            Tab(
              selected = selectedTab == AdminTab.RELEASES,
              onClick = { selectedTab = AdminTab.RELEASES },
              text = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = null,
                    tint = if (selectedTab == AdminTab.RELEASES) Color(0xFF38BDF8) else GlassTextMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "App Updates",
                    fontWeight = if (selectedTab == AdminTab.RELEASES) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedTab == AdminTab.RELEASES) GlassTextPrimary else GlassTextMuted,
                  )
                }
              },
            )
          }
        }

        // Body Content based on Tab
        when (selectedTab) {
          AdminTab.NOTIFICATIONS -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              // Notification Summary Header
              item {
                Card(
                  modifier = Modifier.fillMaxWidth().border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(20.dp)),
                  colors = CardDefaults.cardColors(containerColor = GlassSurface),
                  shape = RoundedCornerShape(20.dp),
                ) {
                  Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        Box(
                          modifier =
                            Modifier
                              .size(40.dp)
                              .clip(CircleShape)
                              .background(if (pendingCount > 0) Color(0x33F59E0B) else Color(0x3310B981)),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = if (pendingCount > 0) Icons.Default.Notifications else Icons.Default.Check,
                            contentDescription = null,
                            tint = if (pendingCount > 0) Color(0xFFFBBF24) else Color(0xFF34D399),
                            modifier = Modifier.size(22.dp),
                          )
                        }
                        Column {
                          Text(
                            text = "Enrollment Approvals",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = GlassTextPrimary,
                          )
                          Text(
                            text = if (pendingCount > 0) "$pendingCount user applications awaiting your review" else "All student applications processed",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pendingCount > 0) Color(0xFFFDE68A) else GlassTextSecondary,
                          )
                        }
                      }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      AdminStatMetric(
                        label = "Pending",
                        value = pendingCount.toString(),
                        icon = Icons.Default.Notifications,
                        modifier = Modifier.weight(1f),
                      )
                      AdminStatMetric(
                        label = "Accepted",
                        value = allEnrollments.count { it.status.equals("Accepted", ignoreCase = true) || it.status.equals("Active", ignoreCase = true) }.toString(),
                        icon = Icons.Default.Check,
                        modifier = Modifier.weight(1f),
                      )
                      AdminStatMetric(
                        label = "Total Apps",
                        value = allEnrollments.size.toString(),
                        icon = Icons.Default.ReceiptLong,
                        modifier = Modifier.weight(1f),
                      )
                    }
                  }
                }
              }

              // Filter Chips
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilterChip(
                    selected = notifFilter == "All",
                    onClick = { notifFilter = "All" },
                    label = { Text("All (${allEnrollments.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = GlassPrimaryBlue,
                      selectedLabelColor = Color.White,
                      containerColor = Color(0x330F172A),
                      labelColor = GlassTextMuted,
                    ),
                  )

                  FilterChip(
                    selected = notifFilter == "Pending",
                    onClick = { notifFilter = "Pending" },
                    label = { Text("Pending ($pendingCount)") },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = Color(0xFFF59E0B),
                      selectedLabelColor = Color.White,
                      containerColor = Color(0x330F172A),
                      labelColor = GlassTextMuted,
                    ),
                  )

                  FilterChip(
                    selected = notifFilter == "Accepted",
                    onClick = { notifFilter = "Accepted" },
                    label = { Text("Accepted") },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = Color(0xFF10B981),
                      selectedLabelColor = Color.White,
                      containerColor = Color(0x330F172A),
                      labelColor = GlassTextMuted,
                    ),
                  )

                  FilterChip(
                    selected = notifFilter == "Rejected",
                    onClick = { notifFilter = "Rejected" },
                    label = { Text("Rejected") },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = Color(0xFFEF4444),
                      selectedLabelColor = Color.White,
                      containerColor = Color(0x330F172A),
                      labelColor = GlassTextMuted,
                    ),
                  )
                }
              }

              if (filteredEnrollments.isEmpty()) {
                item {
                  Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp).border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = GlassSurface),
                  ) {
                    Column(
                      modifier = Modifier.padding(32.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Default.NotificationsOff,
                        contentDescription = null,
                        tint = GlassTextMuted,
                        modifier = Modifier.size(48.dp),
                      )
                      Text(
                        text = "No Enrollment Requests Found",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GlassTextPrimary,
                      )
                      Text(
                        text = "When students select a course and submit the fees via EasyPaisa/JazzCash, their detailed enrollment requests with User ID and amount will appear here for your approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTextMuted,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }
              } else {
                items(filteredEnrollments, key = { it.id }) { enrollment ->
                  AdminEnrollmentNotificationCard(
                    enrollment = enrollment,
                    onAccept = { handleStatusUpdate(enrollment, "Accepted") },
                    onReject = { handleStatusUpdate(enrollment, "Rejected") },
                  )
                }
              }
            }
          }

          AdminTab.COURSES -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              // Search Bar inside Admin
              item {
                OutlinedTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it },
                  placeholder = { Text("Filter courses in Room DB...") },
                  leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = GlassTextMuted)
                  },
                  trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                      IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = GlassTextMuted)
                      }
                    }
                  },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("admin_search_field"),
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedContainerColor = GlassSurfaceDark,
                      unfocusedContainerColor = Color(0x400F172A),
                      focusedBorderColor = GlassAccentBlue,
                      unfocusedBorderColor = GlassBorder,
                      focusedTextColor = GlassTextPrimary,
                      unfocusedTextColor = GlassTextPrimary,
                      cursorColor = GlassAccentBlue,
                    ),
                )
              }

              // Cached Course Upload Draft Banner (if an unfinished course upload is stored in memory)
              item {
                val draftPrefs = remember {
                  context.getSharedPreferences("coursehub_course_upload_draft", Context.MODE_PRIVATE)
                }
                var hasSavedDraft by remember(showAddBottomSheet, courseToEdit) {
                  val savedTitle = draftPrefs.getString("new_course_title", "").orEmpty()
                  val savedSubtitle = draftPrefs.getString("new_course_subtitle", "").orEmpty()
                  val savedDesc = draftPrefs.getString("new_course_description", "").orEmpty()
                  mutableStateOf(savedTitle.isNotBlank() || savedSubtitle.isNotBlank() || savedDesc.isNotBlank())
                }
                val savedDraftTitle = remember(showAddBottomSheet, courseToEdit, hasSavedDraft) {
                  draftPrefs.getString("new_course_title", "").orEmpty().ifBlank { "Untitled Course Draft" }
                }

                if (hasSavedDraft) {
                  Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0x2610B981)),
                    border = BorderStroke(1.dp, Color(0x8010B981)),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(14.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                          text = "⚡ Cached Course Draft Saved",
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          color = Color(0xFF34D399),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                          text = savedDraftTitle,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = GlassTextPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "Your typed course details are safely cached in memory.",
                          style = MaterialTheme.typography.labelSmall,
                          color = GlassTextSecondary,
                        )
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                          onClick = {
                            courseToEdit = null
                            showAddBottomSheet = true
                          },
                          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                          shape = RoundedCornerShape(10.dp),
                          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                          Text("Resume", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                          onClick = {
                            draftPrefs.edit().clear().apply()
                            hasSavedDraft = false
                          },
                          modifier = Modifier.size(36.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Discard Draft",
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(18.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }

              // Course List Header
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Catalog Inventory (${filteredCourses.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = GlassTextPrimary,
                  )
                  Button(
                    onClick = {
                      courseToEdit = null
                      showAddBottomSheet = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Upload Course", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }

              if (filteredCourses.isEmpty()) {
                item {
                  Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    colors = CardDefaults.cardColors(containerColor = GlassSurfaceDark),
                    shape = RoundedCornerShape(16.dp),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(32.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = GlassTextMuted,
                        modifier = Modifier.size(48.dp),
                      )
                      Spacer(modifier = Modifier.height(12.dp))
                      Text(
                        text = "No courses found",
                        style = MaterialTheme.typography.titleMedium,
                        color = GlassTextPrimary,
                        fontWeight = FontWeight.Bold,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = "Tap '+ Add Course' below to insert a new course into Room Database.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTextSecondary,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }
              } else {
                items(filteredCourses, key = { it.id }) { course ->
                  AdminCourseItemCard(
                    course = course,
                    onEdit = { courseToEdit = course },
                    onDelete = { courseToDelete = course },
                  )
                }
              }

              item {
                Spacer(modifier = Modifier.height(72.dp)) // Fab padding
              }
            }
          }

          AdminTab.PROMO_CODES -> {
            AdminPromoCodesSection(
              snackbarHostState = snackbarHostState,
              onOpenCreateDialog = { showAddPromoDialog = true },
            )
          }

          AdminTab.REQUESTS -> {
            AdminCourseRequestsSection(
              requests = allCourseRequests,
              courseDao = courseDao,
              snackbarHostState = snackbarHostState,
              onCreateCourseFromRequest = { req ->
                courseToEdit = CourseEntity(
                  id = "course_${System.currentTimeMillis()}",
                  title = req.requestedTitle,
                  category = "",
                  subtitle = "",
                  description = req.details,
                  instructor = "",
                  duration = "",
                  level = req.preferredLevel,
                  price = "",
                  rating = 0.0,
                  reviewCount = 0,
                  enrolledStudents = "",
                  colorHex = 0xFF6366F1,
                  drawableName = "img_course_tech",
                  createdAt = System.currentTimeMillis(),
                )
                showAddBottomSheet = true
              },
            )
          }

          AdminTab.USERS -> {
            AdminUsersSection(
              users = allUsers,
              courseDao = courseDao,
              snackbarHostState = snackbarHostState,
              isMasterOwnerViewer = userSession.isMasterOwnerAdmin(),
            )
          }

          AdminTab.RELEASES -> {
            AdminAppReleasesSection(
              snackbarHostState = snackbarHostState,
            )
          }
        }
      }
    }
  }

  // Create Promo Code Dialog
  if (showAddPromoDialog) {
    AdminAddPromoDialog(
      snackbarHostState = snackbarHostState,
      onDismiss = { showAddPromoDialog = false },
    )
  }

  // Add / Edit Course BottomSheet
  if (showAddBottomSheet || courseToEdit != null) {
    CourseFormBottomSheet(
      initialCourse = courseToEdit,
      courseDao = courseDao,
      snackbarHostState = snackbarHostState,
      onDismiss = {
        showAddBottomSheet = false
        courseToEdit = null
      },
      onSaveCourse = { course ->
        coroutineScope.launch(Dispatchers.IO) {
          courseDao.insertCourse(course)
          // Sync course to Google Cloud Firestore so it becomes available worldwide
          com.example.data.FirebaseFirestoreService.saveCourseToCloud(course)
          // Also sync course to Universal Cloud
          com.example.data.CloudSyncService.syncCourseToUniversalCloud(course)
          snackbarHostState.showSnackbar(
            if (courseToEdit != null) "Course updated & synced worldwide" else "Course saved & synced worldwide",
          )
        }
        showAddBottomSheet = false
        courseToEdit = null
      },
    )
  }

  // Delete Confirmation Dialog
  if (courseToDelete != null) {
    AlertDialog(
      onDismissRequest = { courseToDelete = null },
      confirmButton = {
        Button(
          onClick = {
            val course = courseToDelete
            if (course != null) {
              coroutineScope.launch(Dispatchers.IO) {
                courseDao.updateCourse(course.copy(isActive = false))
                courseDao.deleteCourse(course)
                // Deactivate and delete from Google Cloud Firestore so sync never re-inserts it
                com.example.data.FirebaseFirestoreService.deleteCourseFromCloud(course.id)
                snackbarHostState.showSnackbar("Course '${course.title}' deleted worldwide")
              }
            }
            courseToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { courseToDelete = null }) {
          Text("Cancel", color = GlassTextSecondary)
        }
      },
      title = { Text("Delete Course?") },
      text = { Text("Are you sure you want to permanently delete '${courseToDelete?.title}' from the Room database? This cannot be undone.") },
      containerColor = GlassSurfaceDark,
      titleContentColor = GlassTextPrimary,
      textContentColor = GlassTextSecondary,
    )
  }
}

@Composable
fun AdminEnrollmentNotificationCard(
  enrollment: EnrollmentEntity,
  onAccept: () -> Unit,
  onReject: () -> Unit,
) {
  val context = LocalContext.current
  val sdf = remember { SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()) }
  val formattedDate = remember(enrollment.enrolledAt) { sdf.format(Date(enrollment.enrolledAt)) }

  val isPending = enrollment.status.equals("Pending", ignoreCase = true)
  val isAccepted = enrollment.status.equals("Accepted", ignoreCase = true) || enrollment.status.equals("Active", ignoreCase = true)
  val isRejected = enrollment.status.equals("Rejected", ignoreCase = true)
  var showFullReceiptDialog by remember { mutableStateOf(false) }

  val borderStrokeColor = when {
    isPending -> Color(0xFFF59E0B)
    isAccepted -> Color(0x6610B981)
    else -> Color(0x66EF4444)
  }

  Card(
    modifier =
      Modifier
        .fillMaxWidth()
        .border(BorderStroke(if (isPending) 1.5.dp else 1.dp, borderStrokeColor), RoundedCornerShape(20.dp)),
    colors = CardDefaults.cardColors(containerColor = GlassSurface),
    shape = RoundedCornerShape(20.dp),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header: Status badge & timestamp
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = when {
            isPending -> Color(0x33F59E0B)
            isAccepted -> Color(0x3310B981)
            else -> Color(0x33EF4444)
          },
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(
            1.dp,
            when {
              isPending -> Color(0x80F59E0B)
              isAccepted -> Color(0x8010B981)
              else -> Color(0x80EF4444)
            },
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = when {
                isPending -> Icons.Default.Notifications
                isAccepted -> Icons.Default.Check
                else -> Icons.Default.Close
              },
              contentDescription = null,
              tint = when {
                isPending -> Color(0xFFFBBF24)
                isAccepted -> Color(0xFF34D399)
                else -> Color(0xFFF87171)
              },
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (isPending) "PENDING APPROVAL" else enrollment.status.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = when {
                isPending -> Color(0xFFFBBF24)
                isAccepted -> Color(0xFF34D399)
                else -> Color(0xFFF87171)
              },
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(Icons.Default.CalendarToday, contentDescription = null, tint = GlassTextMuted, modifier = Modifier.size(13.dp))
          Text(
            text = formattedDate,
            style = MaterialTheme.typography.labelSmall,
            color = GlassTextMuted,
          )
        }
      }

      // Selected Course Title
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Default.School, contentDescription = null, tint = GlassAccentBlue, modifier = Modifier.size(20.dp))
        Text(
          text = enrollment.courseTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = GlassTextPrimary,
        )
      }

      // Verification Details Box
      Surface(
        color = Color(0x2B0F172A),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // User Name & Account ID (Number)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF93C5FD), modifier = Modifier.size(15.dp))
              Text(
                text = "Student: ${enrollment.username}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
              )
            }

            val displayId = enrollment.userId.ifBlank { "CH-${enrollment.username.hashCode().let { if (it < 0) -it else it }.toString().take(5)}" }
            Surface(
              color = Color(0x333B82F6),
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, Color(0x663B82F6)),
            ) {
              Text(
                text = "ID: $displayId",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = GlassAccentBlue,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }

          // Total Fees Details & Payment Method
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(15.dp))
              Text(
                text = "Total Fees: ${enrollment.price.ifBlank { "PKR 0" }}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF34D399),
              )
            }

            Text(
              text = "Via ${enrollment.paymentMethod.ifBlank { "EasyPaisa / JazzCash" }}",
              style = MaterialTheme.typography.labelSmall,
              color = GlassTextSecondary,
            )
          }

          // Receipt / Transaction ID
          if (enrollment.transactionId.isNotBlank()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(15.dp))
                Text(
                  text = "Receipt / TID: ${enrollment.transactionId}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFFFDE68A),
                )
              }

              IconButton(
                onClick = {
                  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                  val clip = ClipData.newPlainText("Transaction ID", enrollment.transactionId)
                  clipboard.setPrimaryClip(clip)
                  Toast.makeText(context, "Copied TID: ${enrollment.transactionId}", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.size(26.dp),
              ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy TID", tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
              }
            }
          }

          // Uploaded Payment Receipt Screenshot Preview
          if (enrollment.receiptImage.isNotBlank()) {
            Surface(
              color = Color(0x2210B981),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, Color(0x6610B981)),
              modifier = Modifier.fillMaxWidth().clickable { showFullReceiptDialog = true },
            ) {
              Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(width = 50.dp, height = 40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(BorderStroke(1.dp, Color(0x6610B981)), RoundedCornerShape(6.dp)),
                ) {
                  AppImage(
                    model = enrollment.receiptImage,
                    contentDescription = "Uploaded Receipt",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Payment Screenshot Attached",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF34D399),
                  )
                  Text(
                    text = "Tap to view full receipt screenshot",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextSecondary,
                    fontSize = 11.sp,
                  )
                }

                Icon(
                  imageVector = Icons.Default.PhotoLibrary,
                  contentDescription = null,
                  tint = Color(0xFF34D399),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }

      if (showFullReceiptDialog && enrollment.receiptImage.isNotBlank()) {
        AlertDialog(
          onDismissRequest = { showFullReceiptDialog = false },
          title = {
            Text(
              "Payment Receipt Screenshot",
              style = MaterialTheme.typography.titleMedium,
              color = GlassTextPrimary,
            )
          },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                "Uploaded by: ${enrollment.username} (ID: ${enrollment.userId})",
                style = MaterialTheme.typography.bodySmall,
                color = GlassTextSecondary,
              )
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(350.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(12.dp))
                  .background(GlassSurfaceDark),
              ) {
                AppImage(
                  model = enrollment.receiptImage,
                  contentDescription = "Full payment receipt",
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Fit,
                )
              }
            }
          },
          confirmButton = {
            Button(
              onClick = { showFullReceiptDialog = false },
              colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
            ) {
              Text("Close")
            }
          },
          containerColor = GlassSurfaceDark,
        )
      }

      // Actions: Accept / Reject Buttons
      if (isPending) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onAccept,
            modifier = Modifier.weight(1f).height(44.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Accept Enrollment", fontWeight = FontWeight.Bold)
          }

          OutlinedButton(
            onClick = onReject,
            modifier = Modifier.weight(1f).height(44.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171)),
            border = BorderStroke(1.dp, Color(0x66EF4444)),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reject", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun AdminStatMetric(
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color(0x330F172A),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, GlassBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = GlassAccentBlue,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = GlassTextPrimary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = GlassTextMuted,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun AdminCourseItemCard(
  course: CourseEntity,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    modifier =
      Modifier
        .fillMaxWidth()
        .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(16.dp))
        .testTag("admin_course_item_${course.id}"),
    colors = CardDefaults.cardColors(containerColor = GlassSurface),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Surface(
            color = Color(course.colorHex).copy(alpha = 0.2f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, Color(course.colorHex).copy(alpha = 0.5f)),
          ) {
            Text(
              text = course.category,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = Color(course.colorHex),
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = course.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GlassTextPrimary,
          )

          Text(
            text = course.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = GlassTextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row {
          IconButton(
            onClick = onEdit,
            modifier =
              Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0x263B82F6))
                .testTag("edit_course_${course.id}"),
          ) {
            Icon(
              imageVector = Icons.Default.Edit,
              contentDescription = "Edit Course",
              tint = GlassAccentBlue,
              modifier = Modifier.size(18.dp),
            )
          }

          Spacer(modifier = Modifier.width(6.dp))

          IconButton(
            onClick = onDelete,
            modifier =
              Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0x26EF4444))
                .testTag("delete_course_${course.id}"),
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete Course",
              tint = Color(0xFFEF4444),
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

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
            text = "👨‍🏫 ${course.instructor}",
            style = MaterialTheme.typography.labelSmall,
            color = GlassTextMuted,
          )
          Text(
            text = "⏱ ${course.duration}",
            style = MaterialTheme.typography.labelSmall,
            color = GlassTextMuted,
          )
        }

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
            color = Color(0x333B82F6),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Color(0x663B82F6)),
          ) {
            Text(
              text = course.price,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = GlassAccentBlue,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseFormBottomSheet(
  initialCourse: CourseEntity?,
  courseDao: CourseDao,
  snackbarHostState: SnackbarHostState,
  onDismiss: () -> Unit,
  onSaveCourse: (CourseEntity) -> Unit,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val draftPrefs = remember {
    context.getSharedPreferences("coursehub_course_upload_draft", Context.MODE_PRIVATE)
  }
  val draftPrefix = remember(initialCourse?.id) {
    if (initialCourse != null) "edit_${initialCourse.id}_" else "new_course_"
  }
  val hasCachedDraft = remember(draftPrefix) {
    draftPrefs.getBoolean("${draftPrefix}has_draft", false)
  }

  var title by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}title", initialCourse?.title ?: "") ?: ""
      else initialCourse?.title ?: ""
    )
  }
  var subtitle by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}subtitle", initialCourse?.subtitle ?: "") ?: ""
      else initialCourse?.subtitle ?: ""
    )
  }
  var category by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}category", initialCourse?.category ?: "") ?: ""
      else initialCourse?.category ?: ""
    )
  }
  var instructor by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}instructor", initialCourse?.instructor ?: "") ?: ""
      else initialCourse?.instructor ?: ""
    )
  }
  var duration by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}duration", initialCourse?.duration ?: "") ?: ""
      else initialCourse?.duration ?: ""
    )
  }
  var level by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}level", initialCourse?.level ?: "All Levels") ?: "All Levels"
      else initialCourse?.level ?: "All Levels"
    )
  }
  var price by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}price", initialCourse?.price ?: "") ?: ""
      else initialCourse?.price ?: ""
    )
  }
  var originalPrice by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}originalPrice", initialCourse?.originalPrice ?: "") ?: ""
      else initialCourse?.originalPrice ?: ""
    )
  }
  var rating by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}rating", initialCourse?.rating?.toString() ?: "0.0") ?: "0.0"
      else initialCourse?.rating?.toString() ?: "0.0"
    )
  }
  var studentsCount by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}studentsCount", initialCourse?.enrolledStudents ?: "") ?: ""
      else initialCourse?.enrolledStudents ?: ""
    )
  }
  var description by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}description", initialCourse?.description ?: "") ?: ""
      else initialCourse?.description ?: ""
    )
  }
  var accessUrl by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}accessUrl", initialCourse?.accessUrl ?: "") ?: ""
      else initialCourse?.accessUrl ?: ""
    )
  }
  var summary by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}summary", initialCourse?.summary ?: "") ?: ""
      else initialCourse?.summary ?: ""
    )
  }
  var objectives by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}objectives", initialCourse?.objectives ?: "") ?: ""
      else initialCourse?.objectives ?: ""
    )
  }
  var whatYouWillLearn by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}whatYouWillLearn", initialCourse?.whatYouWillLearn ?: "") ?: ""
      else initialCourse?.whatYouWillLearn ?: ""
    )
  }
  var imageUrls by remember(draftPrefix) {
    mutableStateOf(
      if (hasCachedDraft) draftPrefs.getString("${draftPrefix}imageUrls", initialCourse?.imageUrls ?: "") ?: ""
      else initialCourse?.imageUrls ?: ""
    )
  }
  var validationError by remember { mutableStateOf<String?>(null) }
  var showClearConfirmDialog by remember { mutableStateOf(false) }

  // Real-time persistent caching: automatically saves every typed character and uploaded image
  LaunchedEffect(
    title,
    subtitle,
    category,
    instructor,
    duration,
    level,
    price,
    rating,
    studentsCount,
    description,
    accessUrl,
    summary,
    objectives,
    whatYouWillLearn,
    imageUrls,
  ) {
    val hasAnyContent = title.isNotBlank() || subtitle.isNotBlank() || description.isNotBlank() ||
      summary.isNotBlank() || objectives.isNotBlank() || whatYouWillLearn.isNotBlank()
    draftPrefs.edit()
      .putBoolean("${draftPrefix}has_draft", hasAnyContent || initialCourse != null)
      .putString("${draftPrefix}title", title)
      .putString("${draftPrefix}subtitle", subtitle)
      .putString("${draftPrefix}category", category)
      .putString("${draftPrefix}instructor", instructor)
      .putString("${draftPrefix}duration", duration)
      .putString("${draftPrefix}level", level)
      .putString("${draftPrefix}price", price)
      .putString("${draftPrefix}originalPrice", originalPrice)
      .putString("${draftPrefix}rating", rating)
      .putString("${draftPrefix}studentsCount", studentsCount)
      .putString("${draftPrefix}description", description)
      .putString("${draftPrefix}accessUrl", accessUrl)
      .putString("${draftPrefix}summary", summary)
      .putString("${draftPrefix}objectives", objectives)
      .putString("${draftPrefix}whatYouWillLearn", whatYouWillLearn)
      .putString("${draftPrefix}imageUrls", imageUrls)
      .apply()
  }

  fun clearCurrentDraft() {
    draftPrefs.edit()
      .remove("${draftPrefix}has_draft")
      .remove("${draftPrefix}title")
      .remove("${draftPrefix}subtitle")
      .remove("${draftPrefix}category")
      .remove("${draftPrefix}instructor")
      .remove("${draftPrefix}duration")
      .remove("${draftPrefix}level")
      .remove("${draftPrefix}price")
      .remove("${draftPrefix}originalPrice")
      .remove("${draftPrefix}rating")
      .remove("${draftPrefix}studentsCount")
      .remove("${draftPrefix}description")
      .remove("${draftPrefix}accessUrl")
      .remove("${draftPrefix}summary")
      .remove("${draftPrefix}objectives")
      .remove("${draftPrefix}whatYouWillLearn")
      .remove("${draftPrefix}imageUrls")
      .apply()
  }

  var isCompressingImage by remember { mutableStateOf(false) }
  var showCustomUrlField by remember { mutableStateOf(false) }
  var manualImageUrlInput by remember { mutableStateOf("") }

  val currentImages = remember(imageUrls) {
    ImageHelper.splitImageUrls(imageUrls)
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
  ) { uris ->
    if (uris.isNotEmpty()) {
      isCompressingImage = true
      coroutineScope.launch(Dispatchers.IO) {
        val newImages = uris.mapNotNull { uri ->
          ImageHelper.compressUriToBase64(context, uri)
        }
        if (newImages.isNotEmpty()) {
          val updated = currentImages.toMutableList().apply { addAll(newImages) }
          imageUrls = ImageHelper.joinImageUrls(updated)
        }
        isCompressingImage = false
      }
    }
  }

  if (showClearConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showClearConfirmDialog = false },
      title = { Text("Reset Course Form?", color = GlassTextPrimary, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "This will clear the current draft fields from cached memory and reset to default values.",
          color = GlassTextSecondary,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            clearCurrentDraft()
            title = initialCourse?.title ?: ""
            subtitle = initialCourse?.subtitle ?: ""
            category = initialCourse?.category ?: ""
            instructor = initialCourse?.instructor ?: ""
            duration = initialCourse?.duration ?: ""
            level = initialCourse?.level ?: "All Levels"
            price = initialCourse?.price ?: ""
            originalPrice = initialCourse?.originalPrice ?: ""
            rating = initialCourse?.rating?.toString() ?: "0.0"
            studentsCount = initialCourse?.enrolledStudents ?: ""
            description = initialCourse?.description ?: ""
            accessUrl = initialCourse?.accessUrl ?: ""
            summary = initialCourse?.summary ?: ""
            objectives = initialCourse?.objectives ?: ""
            whatYouWillLearn = initialCourse?.whatYouWillLearn ?: ""
            imageUrls = initialCourse?.imageUrls ?: ""
            showClearConfirmDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
        ) {
          Text("Reset Form")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirmDialog = false }) {
          Text("Cancel", color = GlassTextSecondary)
        }
      },
      containerColor = GlassSurfaceDark,
    )
  }

  // Locked full-screen Dialog: never closes on accidental scroll, drag, outside touch, or back gesture
  Dialog(
    onDismissRequest = { /* Ignored intentionally: only explicit buttons close the panel */ },
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = false,
      dismissOnClickOutside = false,
    ),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = GlassSurfaceDark,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding(),
      ) {
        // Pinned Top Bar: Cannot be scrolled away or swipe-dismissed
        Surface(
          color = Color(0xFF0F172A),
          border = BorderStroke(1.dp, GlassBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (initialCourse != null) "Edit Course" else "Upload New Course",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GlassTextPrimary,
              )
              Text(
                text = "Draft auto-saved",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF34D399),
              )
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = { showClearConfirmDialog = true },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0x66EF4444)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }

              OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, GlassBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GlassTextPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp),
              ) {
                Icon(Icons.Default.Close, contentDescription = "Close Panel", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Minimize", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        // Scrollable Form Body
        Column(
          modifier =
            Modifier
              .weight(1f)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 20.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (validationError != null) {
            Surface(
              color = Color(0x33EF4444),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, Color(0x66EF4444)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = validationError ?: "",
                color = Color(0xFFFCA5A5),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Course Title *") },
            modifier = Modifier.fillMaxWidth().testTag("input_course_title"),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          OutlinedTextField(
            value = subtitle,
            onValueChange = { subtitle = it },
            label = { Text("Tagline / Short Summary *") },
            modifier = Modifier.fillMaxWidth().testTag("input_course_subtitle"),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text("Category") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = price,
              onValueChange = { price = it },
              label = { Text("Sale Price (e.g. PKR 12,000)") },
              modifier = Modifier.weight(1f),
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassSurface,
                unfocusedContainerColor = GlassSurface,
                focusedBorderColor = GlassAccentBlue,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = GlassTextPrimary,
                unfocusedTextColor = GlassTextPrimary,
              ),
            )
            OutlinedTextField(
              value = originalPrice,
              onValueChange = { originalPrice = it },
              label = { Text("Original Price (Strikethrough)") },
              modifier = Modifier.weight(1f),
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassSurface,
                unfocusedContainerColor = GlassSurface,
                focusedBorderColor = GlassAccentBlue,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = GlassTextPrimary,
                unfocusedTextColor = GlassTextPrimary,
              ),
            )
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = instructor,
              onValueChange = { instructor = it },
              label = { Text("Instructor") },
              modifier = Modifier.weight(1f),
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassSurface,
                unfocusedContainerColor = GlassSurface,
                focusedBorderColor = GlassAccentBlue,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = GlassTextPrimary,
                unfocusedTextColor = GlassTextPrimary,
              ),
            )
            OutlinedTextField(
              value = duration,
              onValueChange = { duration = it },
              label = { Text("Duration") },
              modifier = Modifier.weight(1f),
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassSurface,
                unfocusedContainerColor = GlassSurface,
                focusedBorderColor = GlassAccentBlue,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = GlassTextPrimary,
                unfocusedTextColor = GlassTextPrimary,
              ),
            )
          }

          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Full Description") },
            modifier = Modifier.fillMaxWidth().height(110.dp),
            maxLines = 5,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          OutlinedTextField(
            value = accessUrl,
            onValueChange = { accessUrl = it },
            label = { Text("Course Access Link (e.g. Telegram, Google Drive)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          OutlinedTextField(
            value = summary,
            onValueChange = { summary = it },
            label = { Text("Course Summary (Key Highlights)") },
            modifier = Modifier.fillMaxWidth().height(100.dp),
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          OutlinedTextField(
            value = objectives,
            onValueChange = { objectives = it },
            label = { Text("Course Objectives") },
            modifier = Modifier.fillMaxWidth().height(100.dp),
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          OutlinedTextField(
            value = whatYouWillLearn,
            onValueChange = { whatYouWillLearn = it },
            label = { Text("What You'll Learn (Takeaways)") },
            modifier = Modifier.fillMaxWidth().height(100.dp),
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          // Course Visuals & Media Picker Section (for Access Course Page)
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = GlassSurface),
            border = BorderStroke(1.dp, GlassBorder),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = "Course Visuals & Media Picker",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = GlassTextPrimary,
                  )
                  Text(
                    text = "Photos & materials shown when students access this course",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTextSecondary,
                  )
                }
              }

              // Live Thumbnails Preview
              if (currentImages.isNotEmpty()) {
                LazyRow(
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                  items(currentImages) { imgToken ->
                    Box(
                      modifier = Modifier
                        .size(width = 110.dp, height = 80.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(10.dp))
                        .background(GlassSurfaceDark),
                    ) {
                      AppImage(
                        model = imgToken,
                        contentDescription = "Course preview image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                      )

                      // Remove Button
                      IconButton(
                        onClick = {
                          val updated = currentImages.toMutableList().apply { remove(imgToken) }
                          imageUrls = ImageHelper.joinImageUrls(updated)
                        },
                        modifier = Modifier
                          .align(Alignment.TopEnd)
                          .size(24.dp)
                          .background(Color(0xDDEF4444), CircleShape),
                      ) {
                        Icon(
                          imageVector = Icons.Default.Close,
                          contentDescription = "Remove image",
                          tint = Color.White,
                          modifier = Modifier.size(14.dp),
                        )
                      }
                    }
                  }
                }
              }

              // Pick from Device Media Gallery
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Button(
                  onClick = {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  enabled = !isCompressingImage,
                  modifier = Modifier.weight(1f).height(46.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = GlassAccentBlue),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  if (isCompressingImage) {
                    androidx.compose.material3.CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      color = Color.White,
                      strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Optimizing...", fontSize = 12.sp)
                  } else {
                    Icon(
                      imageVector = Icons.Default.Add,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload Image (Gallery)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                  }
                }

                OutlinedButton(
                  onClick = { showCustomUrlField = !showCustomUrlField },
                  modifier = Modifier.height(46.dp),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, GlassBorder),
                ) {
                  Text(
                    if (showCustomUrlField) "Hide URL" else "Add URL",
                    fontSize = 12.sp,
                    color = GlassTextSecondary,
                  )
                }
              }

              if (showCustomUrlField) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedTextField(
                    value = manualImageUrlInput,
                    onValueChange = { manualImageUrlInput = it },
                    label = { Text("Image URL or Preset Drawable") },
                    placeholder = { Text("https://... or img_course_tech") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedContainerColor = GlassSurfaceDark,
                      unfocusedContainerColor = GlassSurfaceDark,
                      focusedBorderColor = GlassAccentBlue,
                      unfocusedBorderColor = GlassBorder,
                      focusedTextColor = GlassTextPrimary,
                      unfocusedTextColor = GlassTextPrimary,
                    ),
                  )
                  Button(
                    onClick = {
                      if (manualImageUrlInput.isNotBlank()) {
                        val updated = currentImages.toMutableList().apply { add(manualImageUrlInput.trim()) }
                        imageUrls = ImageHelper.joinImageUrls(updated)
                        manualImageUrlInput = ""
                      }
                    },
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                  ) {
                    Text("Add")
                  }
                }
              }
            }
          }

          // Review Management Section
          if (initialCourse != null) {
            val reviewsByCourse by courseDao.getReviewsForCourse(initialCourse.id).collectAsState(initial = emptyList())
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = GlassSurface),
              border = BorderStroke(1.dp, GlassBorder),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "Reviews (${reviewsByCourse.size})",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = GlassTextPrimary,
                )

                if (reviewsByCourse.isNotEmpty()) {
                  reviewsByCourse.forEach { review ->
                    Card(
                      modifier = Modifier.fillMaxWidth(),
                      colors = CardDefaults.cardColors(containerColor = GlassSurfaceDark),
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(1.dp, GlassBorder),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(
                          modifier = Modifier.weight(1f).padding(end = 8.dp),
                          verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                          Text(
                            text = "${review.authorName} (${review.role})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = GlassTextPrimary,
                          )
                          Text(
                            text = "Rating: ${review.rating.toInt()}/5",
                            style = MaterialTheme.typography.labelSmall,
                            color = GlassAccentBlue,
                          )
                          Text(
                            text = review.comment,
                            style = MaterialTheme.typography.bodySmall,
                            color = GlassTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        OutlinedButton(
                          onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                              courseDao.deleteReview(review)
                              com.example.data.FirebaseFirestoreService.deleteReviewFromCloud(
                                courseId = initialCourse.id,
                                reviewAuthor = review.authorName,
                                timestamp = review.timestamp,
                              )
                              snackbarHostState.showSnackbar("Review deleted")
                            }
                          },
                          shape = RoundedCornerShape(8.dp),
                          colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                          border = BorderStroke(1.dp, Color(0x66EF4444)),
                          modifier = Modifier.height(34.dp),
                        ) {
                          Text(
                            text = "Delete",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                      }
                    }
                  }
                } else {
                  Text(
                    text = "No reviews yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextMuted,
                  )
                }
              }
            }
          }
        }

        // Pinned Bottom Action Bar (Always accessible, never accidentally dismissed)
        Surface(
          color = Color(0xFF0F172A),
          border = BorderStroke(1.dp, GlassBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onDismiss,
              modifier = Modifier.weight(1f).height(48.dp),
              border = BorderStroke(1.dp, GlassBorder),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("Close (Keep Draft)", color = GlassTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
              onClick = {
                if (title.isBlank() || subtitle.isBlank()) {
                  validationError = "Please enter both Title and Tagline."
                  return@Button
                }

                val courseColor =
                  when (category.lowercase()) {
                    "artificial intelligence" -> 0xFF3B82F6
                    "cloud computing" -> 0xFF06B6D4
                    "full stack web" -> 0xFF10B981
                    "cybersecurity" -> 0xFFF59E0B
                    "mobile development" -> 0xFF8B5CF6
                    else -> 0xFF6366F1
                  }

                val savedCourse =
                  CourseEntity(
                    id = initialCourse?.id ?: UUID.randomUUID().toString(),
                    title = title.trim(),
                    subtitle = subtitle.trim(),
                    category = category.trim(),
                    instructor = instructor.trim(),
                    duration = duration.trim(),
                    level = level.trim(),
                    price = price.trim(),
                    originalPrice = originalPrice.trim(),
                    rating = rating.toDoubleOrNull() ?: (initialCourse?.rating ?: 0.0),
                    reviewCount = initialCourse?.reviewCount ?: 0,
                    enrolledStudents = studentsCount.trim(),
                    description = description.trim().ifBlank { subtitle.trim() },
                    colorHex = courseColor,
                    drawableName = initialCourse?.drawableName ?: "img_course_tech",
                    accessUrl = accessUrl.trim(),
                    summary = summary.trim(),
                    objectives = objectives.trim(),
                    whatYouWillLearn = whatYouWillLearn.trim(),
                    imageUrls = imageUrls.trim(),
                  )

                clearCurrentDraft()
                onSaveCourse(savedCourse)
              },
              modifier = Modifier.weight(1f).height(48.dp).testTag("btn_save_course"),
              colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text(if (initialCourse != null) "Update Course" else "Save Course", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminAppReleasesSection(
  snackbarHostState: SnackbarHostState,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  val suggestedNextCode = com.example.BuildConfig.VERSION_CODE + 1
  val suggestedNextTag = remember {
    val parts = com.example.BuildConfig.VERSION_NAME.trim().removePrefix("v").split(".")
    if (parts.size == 3 && parts[2].toIntOrNull() != null) {
      "v${parts[0]}.${parts[1]}.${parts[2].toInt() + 1}"
    } else {
      "v${com.example.BuildConfig.VERSION_NAME}"
    }
  }

  var versionTag by remember { mutableStateOf(suggestedNextTag) }
  var versionCodeStr by remember { mutableStateOf(suggestedNextCode.toString()) }
  var releaseTitle by remember { mutableStateOf("CourseHub Update Available") }
  var releaseNotes by remember {
    mutableStateOf("• Stability and performance improvements")
  }
  var releaseUrl by remember {
    mutableStateOf("https://github.com/muhammad-junaid-ags-developer/CourseHub/releases")
  }
  var isBroadcasting by remember { mutableStateOf(false) }
  var latestBroadcast by remember { mutableStateOf<com.example.data.AppUpdateInfo?>(null) }

  // Load current active broadcast from Firestore
  LaunchedEffect(Unit) {
    latestBroadcast = com.example.data.FirebaseFirestoreService.fetchLatestAppUpdate()
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Current App & Target Repo Header Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth().border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = GlassSurface),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0x3338BDF8)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Sync,
                  contentDescription = null,
                  tint = Color(0xFF38BDF8),
                  modifier = Modifier.size(24.dp),
                )
              }
              Column {
                Text(
                  text = "App Update Dispatcher",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = GlassTextPrimary,
                )
                Text(
                  text = "Installed App: v${com.example.BuildConfig.VERSION_NAME} (Build ${com.example.BuildConfig.VERSION_CODE})",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF34D399),
                )
              }
            }

            Surface(
              color = Color(0x3310B981),
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, Color(0x6610B981)),
            ) {
              Text(
                text = "Cloud Ready",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF34D399),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          Text(
            text = "Broadcast a new APK release with a higher build code than users currently have installed. Connected users get real-time alerts immediately, background sync notifies closed apps when internet reconnects, and FCM topic 'app_updates' handles instant wake-up push when triggered from Firebase Cloud Messaging.",
            style = MaterialTheme.typography.bodySmall,
            color = GlassTextSecondary,
            lineHeight = 18.sp,
          )
        }
      }
    }

    // Broadcast Form Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth().border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = GlassSurface),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "📢 Broadcast New Release",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GlassTextPrimary,
          )

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = versionTag,
              onValueChange = { versionTag = it },
              label = { Text("Version Tag (e.g. $suggestedNextTag)") },
              modifier = Modifier.weight(1.3f).testTag("input_release_version_tag"),
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassSurfaceDark,
                unfocusedContainerColor = GlassSurfaceDark,
                focusedBorderColor = GlassAccentBlue,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = GlassTextPrimary,
                unfocusedTextColor = GlassTextPrimary,
              ),
            )

            OutlinedTextField(
              value = versionCodeStr,
              onValueChange = { versionCodeStr = it.filter { ch -> ch.isDigit() } },
              label = { Text("Code (e.g. $suggestedNextCode)") },
              modifier = Modifier.weight(0.7f).testTag("input_release_version_code"),
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassSurfaceDark,
                unfocusedContainerColor = GlassSurfaceDark,
                focusedBorderColor = GlassAccentBlue,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = GlassTextPrimary,
                unfocusedTextColor = GlassTextPrimary,
              ),
            )
          }

          OutlinedTextField(
            value = releaseTitle,
            onValueChange = { releaseTitle = it },
            label = { Text("Notification Title") },
            modifier = Modifier.fillMaxWidth().testTag("input_release_title"),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurfaceDark,
              unfocusedContainerColor = GlassSurfaceDark,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          OutlinedTextField(
            value = releaseNotes,
            onValueChange = { releaseNotes = it },
            label = { Text("What's New / Release Notes") },
            modifier = Modifier.fillMaxWidth().height(120.dp).testTag("input_release_notes"),
            maxLines = 6,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurfaceDark,
              unfocusedContainerColor = GlassSurfaceDark,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          OutlinedTextField(
            value = releaseUrl,
            onValueChange = { releaseUrl = it },
            label = { Text("Direct Releases Link") },
            modifier = Modifier.fillMaxWidth().testTag("input_release_url"),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurfaceDark,
              unfocusedContainerColor = GlassSurfaceDark,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          Button(
            onClick = {
              if (versionTag.isBlank() || releaseUrl.isBlank()) {
                coroutineScope.launch {
                  snackbarHostState.showSnackbar("Please enter a valid version tag and download URL")
                }
                return@Button
              }

              isBroadcasting = true
              val targetCode = versionCodeStr.toIntOrNull() ?: suggestedNextCode
              coroutineScope.launch {
                val ok = com.example.data.FirebaseFirestoreService.broadcastAppUpdate(
                  versionName = versionTag.trim(),
                  versionCode = targetCode,
                  title = releaseTitle.trim().ifBlank { "CourseHub Update Available" },
                  releaseNotes = releaseNotes.trim(),
                  releaseUrl = releaseUrl.trim(),
                )
                isBroadcasting = false
                if (ok) {
                  latestBroadcast = com.example.data.AppUpdateInfo(
                    versionName = versionTag.trim(),
                    versionCode = targetCode,
                    title = releaseTitle.trim().ifBlank { "CourseHub Update Available" },
                    releaseNotes = releaseNotes.trim(),
                    releaseUrl = releaseUrl.trim(),
                    timestamp = System.currentTimeMillis(),
                  )
                  // Trigger local push notification preview
                  com.example.util.NotificationHelper.showAppUpdateNotification(
                    context = context,
                    versionName = versionTag.trim(),
                    releaseNotes = releaseNotes.trim(),
                    releaseUrl = releaseUrl.trim(),
                    title = releaseTitle.trim(),
                  )
                  snackbarHostState.showSnackbar("🚀 Update $versionTag broadcasted to all users successfully!")
                } else {
                  snackbarHostState.showSnackbar("Failed to broadcast update to cloud.")
                }
              }
            },
            enabled = !isBroadcasting,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_broadcast_update"),
            colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
            shape = RoundedCornerShape(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Default.Sync, contentDescription = null, tint = Color.White)
              Text(
                text = if (isBroadcasting) "Broadcasting to Users..." else "Notify Users of New Release",
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }
        }
      }
    }

    // Active Broadcast Display Card
    item {
      Card(
        modifier = Modifier.fillMaxWidth().border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = GlassSurface),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "📡 Live Active Broadcast",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = GlassTextPrimary,
            )
            IconButton(
              onClick = {
                coroutineScope.launch {
                  latestBroadcast = com.example.data.FirebaseFirestoreService.fetchLatestAppUpdate()
                  snackbarHostState.showSnackbar("Refreshed broadcast status from cloud")
                }
              },
              modifier = Modifier.size(32.dp),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = GlassTextMuted, modifier = Modifier.size(18.dp))
            }
          }

          val current = latestBroadcast
          if (current != null && current.versionName.isNotBlank()) {
            Surface(
              color = Color(0x330F172A),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "${current.versionName} (Build ${current.versionCode})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF38BDF8),
                )
                Text(
                  text = current.title,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = GlassTextPrimary,
                )
                if (current.releaseNotes.isNotBlank()) {
                  Text(
                    text = current.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextSecondary,
                  )
                }
                Text(
                  text = "Download URL: ${current.releaseUrl}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF34D399),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          } else {
            Text(
              text = "No update broadcast has been published yet.",
              style = MaterialTheme.typography.bodySmall,
              color = GlassTextMuted,
            )
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(32.dp))
    }
  }
}

@Composable
fun AdminPromoCodesSection(
  snackbarHostState: SnackbarHostState,
  onOpenCreateDialog: () -> Unit,
) {
  val coroutineScope = rememberCoroutineScope()
  var promoCodes by remember { mutableStateOf<List<com.example.data.PromoCode>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var promoToDelete by remember { mutableStateOf<com.example.data.PromoCode?>(null) }
  var promoSearch by remember { mutableStateOf("") }

  DisposableEffect(Unit) {
    val registration = com.example.data.FirebaseFirestoreService.listenToPromoCodes { list ->
      promoCodes = list
      isLoading = false
    }
    onDispose {
      registration?.remove()
    }
  }

  val filteredPromos = remember(promoCodes, promoSearch) {
    if (promoSearch.isBlank()) promoCodes
    else promoCodes.filter { it.code.contains(promoSearch.trim(), ignoreCase = true) }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Active Cloud Coupons",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GlassTextPrimary,
          )
          Text(
            text = "${promoCodes.size} promotional codes in cloud database",
            style = MaterialTheme.typography.bodySmall,
            color = GlassTextSecondary,
          )
        }

        Button(
          onClick = onOpenCreateDialog,
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("New Code", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        }
      }
    }

    item {
      OutlinedTextField(
        value = promoSearch,
        onValueChange = { promoSearch = it },
        placeholder = { Text("Search promo codes...", style = MaterialTheme.typography.bodySmall) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GlassTextMuted) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = GlassSurface,
          unfocusedContainerColor = GlassSurface,
          focusedBorderColor = GlassAccentBlue,
          unfocusedBorderColor = GlassBorder,
          focusedTextColor = GlassTextPrimary,
          unfocusedTextColor = GlassTextPrimary,
        ),
      )
    }

    if (isLoading) {
      item {
        Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = GlassAccentBlue)
        }
      }
    } else if (filteredPromos.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = GlassSurface),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, GlassBorder),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.ReceiptLong,
              contentDescription = null,
              tint = GlassTextMuted,
              modifier = Modifier.size(48.dp),
            )
            Text(
              text = if (promoSearch.isBlank()) "No promo codes created yet." else "No promo codes matching '$promoSearch'",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = GlassTextPrimary,
            )
            Text(
              text = "Tap 'New Code' to launch a discount campaign.",
              style = MaterialTheme.typography.bodySmall,
              color = GlassTextSecondary,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      items(filteredPromos, key = { it.code }) { promo ->
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = GlassSurface),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, if (promo.active) Color(0x4410B981) else GlassBorder),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false),
              ) {
                  Surface(
                    color = if (promo.active && !promo.isExpired) Color(0x3310B981) else Color(0x22EF4444),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (promo.active && !promo.isExpired) Color(0x6610B981) else Color(0x44EF4444)),
                  ) {
                    Text(
                      text = promo.code,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.ExtraBold,
                      color = if (promo.active && !promo.isExpired) Color(0xFF34D399) else Color(0xFFF87171),
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }

                  Surface(
                    color = Color(0x333B82F6),
                    shape = RoundedCornerShape(6.dp),
                  ) {
                    val discountLabel = if (promo.discountType.equals("PERCENT", ignoreCase = true)) {
                      "${promo.discountValue.toInt()}% OFF"
                    } else {
                      "PKR %,.0f FLAT OFF".format(promo.discountValue)
                    }
                    Text(
                      text = discountLabel,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = GlassAccentBlue,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }

                  if (promo.isExpired) {
                    Surface(
                      color = Color(0x33EF4444),
                      shape = RoundedCornerShape(6.dp),
                      border = BorderStroke(1.dp, Color(0x66EF4444)),
                    ) {
                      Text(
                        text = "EXPIRED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFEF4444),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  } else if (promo.expiresAt > 0L) {
                    Surface(
                      color = Color(0x33F59E0B),
                      shape = RoundedCornerShape(6.dp),
                      border = BorderStroke(1.dp, Color(0x66F59E0B)),
                    ) {
                      Text(
                        text = promo.getExpirationSummary(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Switch(
                    checked = promo.active,
                    onCheckedChange = { newStatus ->
                      com.example.data.FirebaseFirestoreService.togglePromoCodeStatus(promo.code, newStatus) { success ->
                        if (success) {
                          coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                              if (newStatus) "Promo code '${promo.code}' enabled" else "Promo code '${promo.code}' disabled"
                            )
                          }
                        }
                      }
                    },
                    colors = SwitchDefaults.colors(
                      checkedThumbColor = Color.White,
                      checkedTrackColor = Color(0xFF10B981),
                    ),
                  )

                  IconButton(
                    onClick = { promoToDelete = promo },
                    modifier = Modifier.size(36.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Delete,
                      contentDescription = "Delete Promo Code",
                      tint = Color(0xFFEF4444),
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }

              // Usage & Expiration Progress Bar
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = if (promo.isExpired) {
                      "Expired on ${promo.getExpirationFormatted()} • ${promo.currentUses} redemptions"
                    } else if (promo.expiresAt > 0L) {
                      "Redemptions: ${promo.currentUses}/${promo.maxTotalUses} • Valid until ${promo.getExpirationFormatted()}"
                    } else {
                      "Redemptions: ${promo.currentUses} of ${promo.maxTotalUses} max uses (No expiry)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (promo.isExpired) Color(0xFFF87171) else GlassTextSecondary,
                  )
                  Text(
                    text = "${promo.usedBy.size} unique users",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTextMuted,
                  )
                }

                val usageFraction = if (promo.maxTotalUses > 0) {
                  (promo.currentUses.toFloat() / promo.maxTotalUses.toFloat()).coerceIn(0f, 1f)
                } else 0f

                LinearProgressIndicator(
                  progress = { usageFraction },
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                  color = if (promo.isExpired || usageFraction >= 1f) Color(0xFFEF4444) else Color(0xFF34D399),
                  trackColor = Color(0x33334155),
                )
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(72.dp))
      }
    }

    // Delete Confirmation Dialog
    promoToDelete?.let { promo ->
      AlertDialog(
        onDismissRequest = { promoToDelete = null },
        title = { Text("Delete Promo Code?") },
        text = { Text("Are you sure you want to delete '${promo.code}'? Users will no longer be able to redeem this coupon.") },
        confirmButton = {
          Button(
            onClick = {
              com.example.data.FirebaseFirestoreService.deletePromoCode(promo.code) { success ->
                promoToDelete = null
                if (success) {
                  coroutineScope.launch {
                    snackbarHostState.showSnackbar("Promo code '${promo.code}' deleted")
                  }
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
          ) {
            Text("Delete")
          }
        },
        dismissButton = {
          TextButton(onClick = { promoToDelete = null }) {
            Text("Cancel", color = GlassTextSecondary)
          }
        },
        containerColor = GlassSurfaceDark,
        titleContentColor = GlassTextPrimary,
        textContentColor = GlassTextSecondary,
      )
    }
  }

@Composable
fun AdminAddPromoDialog(
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit,
  ) {
    val coroutineScope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var discountType by remember { mutableStateOf("PERCENT") } // "PERCENT" or "FLAT"
    var discountValueText by remember { mutableStateOf("20") }
    var maxUsesText by remember { mutableStateOf("100") }
    var expiryPreset by remember { mutableStateOf("NEVER") } // "NEVER", "1_DAY", "3_DAYS", "7_DAYS", "14_DAYS", "30_DAYS", "CUSTOM"
    var customDaysText by remember { mutableStateOf("7") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val calculatedExpiresAt: Long = remember(expiryPreset, customDaysText) {
      when (expiryPreset) {
        "1_DAY" -> System.currentTimeMillis() + 1L * 24 * 60 * 60 * 1000L
        "3_DAYS" -> System.currentTimeMillis() + 3L * 24 * 60 * 60 * 1000L
        "7_DAYS" -> System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000L
        "14_DAYS" -> System.currentTimeMillis() + 14L * 24 * 60 * 60 * 1000L
        "30_DAYS" -> System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000L
        "CUSTOM" -> {
          val days = customDaysText.toLongOrNull() ?: 7L
          System.currentTimeMillis() + days.coerceAtLeast(1L) * 24 * 60 * 60 * 1000L
        }
        else -> 0L // NEVER
      }
    }

    AlertDialog(
      onDismissRequest = onDismiss,
      title = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Color(0xFF34D399))
          Text("Create New Promo Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = code,
            onValueChange = {
              code = it.uppercase().replace(Regex("[^A-Z0-9_]"), "")
              errorMessage = null
            },
            label = { Text("Code (e.g. FLASH50)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { discountType = "PERCENT" },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (discountType == "PERCENT") GlassAccentBlue else Color(0x33334155),
              ),
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text("Percentage %", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
              onClick = { discountType = "FLAT" },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (discountType == "FLAT") GlassAccentBlue else Color(0x33334155),
              ),
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text("Flat PKR", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }

          OutlinedTextField(
            value = discountValueText,
            onValueChange = { discountValueText = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text(if (discountType == "PERCENT") "Discount Percentage (e.g. 20 for 20%)" else "Flat Amount in PKR (e.g. 2000)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          OutlinedTextField(
            value = maxUsesText,
            onValueChange = { maxUsesText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Max Redemptions Limit (e.g. 100)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurface,
              unfocusedContainerColor = GlassSurface,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          // Expiration Date Section
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.CalendarToday, contentDescription = null, tint = GlassAccentBlue, modifier = Modifier.size(16.dp))
              Text("Expiration Date Option", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
            }
            Text(
              text = "Set an expiration date so the promo automatically expires even if the voucher limit is not reached.",
              style = MaterialTheme.typography.bodySmall,
              color = GlassTextSecondary,
              fontSize = 11.sp,
            )

            // Preset Chips Row
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              listOf(
                "NEVER" to "No Expiry",
                "1_DAY" to "24 Hours",
                "3_DAYS" to "3 Days",
                "7_DAYS" to "7 Days",
                "14_DAYS" to "14 Days",
                "30_DAYS" to "30 Days",
                "CUSTOM" to "Custom Days",
              ).forEach { (key, label) ->
                val isSelected = expiryPreset == key
                FilterChip(
                  selected = isSelected,
                  onClick = { expiryPreset = key },
                  label = { Text(label, fontSize = 11.sp) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GlassAccentBlue,
                    selectedLabelColor = Color.White,
                    containerColor = Color(0x331E293B),
                    labelColor = GlassTextSecondary,
                  ),
                )
              }
            }

            if (expiryPreset == "CUSTOM") {
              OutlinedTextField(
                value = customDaysText,
                onValueChange = { customDaysText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Valid for how many days? (e.g. 15, 60)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = GlassSurface,
                  unfocusedContainerColor = GlassSurface,
                  focusedBorderColor = GlassAccentBlue,
                  unfocusedBorderColor = GlassBorder,
                  focusedTextColor = GlassTextPrimary,
                  unfocusedTextColor = GlassTextPrimary,
                ),
              )
            }

            // Expiration Preview Banner
            Surface(
              color = if (calculatedExpiresAt > 0L) Color(0x22F59E0B) else Color(0x223B82F6),
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, if (calculatedExpiresAt > 0L) Color(0x55F59E0B) else Color(0x443B82F6)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.CalendarToday,
                  contentDescription = null,
                  tint = if (calculatedExpiresAt > 0L) Color(0xFFFBBF24) else GlassAccentBlue,
                  modifier = Modifier.size(18.dp),
                )
                Column {
                  Text(
                    text = if (calculatedExpiresAt > 0L) "Auto-Expires On Specified Date" else "Never Expires Automatically",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = GlassTextPrimary,
                  )
                  Text(
                    text = if (calculatedExpiresAt > 0L) {
                      val sdf = SimpleDateFormat("MMM dd, yyyy (hh:mm a)", Locale.getDefault())
                      "Expires: ${sdf.format(Date(calculatedExpiresAt))} (will lock redemptions on this date)"
                    } else {
                      "Remains active indefinitely until max redemptions limit is exhausted."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextSecondary,
                    fontSize = 11.sp,
                  )
                }
              }
            }
          }

          errorMessage?.let { err ->
            Text(text = err, color = Color(0xFFEF4444), style = MaterialTheme.typography.bodySmall)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val cleanCode = code.trim().uppercase()
            if (cleanCode.isBlank()) {
              errorMessage = "Please enter a promo code name."
              return@Button
            }
            val discountVal = discountValueText.toDoubleOrNull() ?: 0.0
            if (discountVal <= 0.0) {
              errorMessage = "Please enter a valid positive discount value."
              return@Button
            }
            if (discountType == "PERCENT" && discountVal > 100.0) {
              errorMessage = "Percentage cannot exceed 100%."
              return@Button
            }
            val maxUses = maxUsesText.toIntOrNull() ?: 100

            isSaving = true
            val promo = com.example.data.PromoCode(
              code = cleanCode,
              discountType = discountType,
              discountValue = discountVal,
              maxTotalUses = maxUses,
              currentUses = 0,
              active = true,
              usedBy = emptyList(),
              createdAt = System.currentTimeMillis(),
              expiresAt = calculatedExpiresAt,
            )

            com.example.data.FirebaseFirestoreService.savePromoCodeWithReason(promo) { success, reason ->
              isSaving = false
              if (success) {
                onDismiss()
                coroutineScope.launch {
                  val expiryNotice = if (calculatedExpiresAt > 0L) " (expires ${promo.getExpirationFormatted()})" else ""
                  snackbarHostState.showSnackbar("Promo code '$cleanCode' created & active$expiryNotice")
                }
              } else {
                errorMessage = reason ?: "Failed to create promo code. Please try again."
              }
            }
          },
          enabled = !isSaving,
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
        ) {
          if (isSaving) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
          } else {
            Text("Create Promo", fontWeight = FontWeight.Bold)
          }
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) {
          Text("Cancel", color = GlassTextSecondary)
        }
      },
      containerColor = GlassSurfaceDark,
      titleContentColor = GlassTextPrimary,
    )
  }

/**
 * Section displaying all registered accounts synced from Firebase Cloud.
 */
@Composable
fun AdminUsersSection(
  users: List<UserEntity>,
  courseDao: CourseDao,
  snackbarHostState: SnackbarHostState,
  isMasterOwnerViewer: Boolean = true,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var searchQuery by remember { mutableStateOf("") }
  var isSyncing by remember { mutableStateOf(false) }
  var selectedUserForDeletion by remember { mutableStateOf<UserEntity?>(null) }
  var isProcessingDeletion by remember { mutableStateOf(false) }

  // Automatically process daily deletion warning emails and expired 3-day grace periods
  LaunchedEffect(Unit) {
    while (isActive) {
      withContext(Dispatchers.IO) {
        com.example.data.FirebaseFirestoreService.processPendingAccountDeletions(courseDao)
      }
      delay(60_000)
    }
  }

  val filteredUsers = remember(users, searchQuery) {
    if (searchQuery.isBlank()) {
      users
    } else {
      users.filter { u ->
        u.username.contains(searchQuery, ignoreCase = true) ||
          u.email.contains(searchQuery, ignoreCase = true) ||
          u.userId.contains(searchQuery, ignoreCase = true)
      }
    }
  }

  val handleSyncFromCloud: () -> Unit = {
    isSyncing = true
    coroutineScope.launch(Dispatchers.IO) {
      val synced = com.example.data.CloudSyncService.syncAllUsersFromCloud(courseDao)
      com.example.data.FirebaseFirestoreService.processPendingAccountDeletions(courseDao)
      withContext(Dispatchers.Main) {
        isSyncing = false
        snackbarHostState.showSnackbar("Synced ${synced.size} registered accounts from Firebase Cloud")
      }
    }
  }

  val copyToClipboard: (String, String) -> Unit = { label, text ->
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard?.setPrimaryClip(clip)
    Toast.makeText(context, "$label copied to clipboard", Toast.LENGTH_SHORT).show()
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header Overview Card
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = GlassSurface),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(42.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF60A5FA)))),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Group,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(24.dp),
                )
              }
              Column {
                Text(
                  text = "Registered Accounts",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = GlassTextPrimary,
                )
                Text(
                  text = "Synced directly from Firebase Firestore",
                  style = MaterialTheme.typography.bodySmall,
                  color = GlassAccentBlue,
                )
              }
            }

            OutlinedButton(
              onClick = handleSyncFromCloud,
              enabled = !isSyncing,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, GlassBorder),
              colors = ButtonDefaults.outlinedButtonColors(
                contentColor = GlassAccentBlue,
              ),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
              if (isSyncing) {
                CircularProgressIndicator(
                  color = GlassAccentBlue,
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Syncing...", fontSize = 12.sp)
              } else {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sync Cloud", fontSize = 12.sp)
              }
            }
          }

          // Stats row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Card(
              modifier = Modifier.weight(1f),
              colors = CardDefaults.cardColors(containerColor = GlassSurfaceDark),
              border = BorderStroke(1.dp, GlassBorder),
              shape = RoundedCornerShape(12.dp),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("Total Accounts", style = MaterialTheme.typography.labelSmall, color = GlassTextMuted)
                Text("${users.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = GlassTextPrimary)
              }
            }

            Card(
              modifier = Modifier.weight(1f),
              colors = CardDefaults.cardColors(containerColor = GlassSurfaceDark),
              border = BorderStroke(1.dp, GlassBorder),
              shape = RoundedCornerShape(12.dp),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("Admins", style = MaterialTheme.typography.labelSmall, color = GlassTextMuted)
                Text("${users.count { it.isMasterOwnerAdmin() }}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24))
              }
            }

            Card(
              modifier = Modifier.weight(1f),
              colors = CardDefaults.cardColors(containerColor = GlassSurfaceDark),
              border = BorderStroke(1.dp, GlassBorder),
              shape = RoundedCornerShape(12.dp),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("Students", style = MaterialTheme.typography.labelSmall, color = GlassTextMuted)
                Text("${users.count { !it.isMasterOwnerAdmin() }}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
              }
            }
          }

          // Search Field
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by username, email, or Student ID...") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = GlassTextMuted,
              )
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear",
                    tint = GlassTextMuted,
                  )
                }
              }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_users_search"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurfaceDark,
              unfocusedContainerColor = GlassSurfaceDark,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
              cursorColor = GlassAccentBlue,
            ),
          )
        }
      }
    }

    if (filteredUsers.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = GlassSurface),
          border = BorderStroke(1.dp, GlassBorder),
          shape = RoundedCornerShape(16.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Group,
              contentDescription = null,
              tint = GlassTextMuted,
              modifier = Modifier.size(44.dp),
            )
            Text(
              text = if (searchQuery.isNotBlank()) "No accounts matched '$searchQuery'" else "No accounts found in local storage",
              color = GlassTextSecondary,
              textAlign = TextAlign.Center,
            )
            Button(
              onClick = handleSyncFromCloud,
              colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
            ) {
              Text("Fetch All Accounts from Firebase")
            }
          }
        }
      }
    } else {
      items(filteredUsers, key = { it.username }) { user ->
        var showPassword by remember { mutableStateOf(false) }
        val dateStr = remember(user.createdAt) {
          try {
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(user.createdAt))
          } catch (e: Exception) {
            "Active"
          }
        }

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(16.dp)),
          colors = CardDefaults.cardColors(containerColor = GlassSurface),
          shape = RoundedCornerShape(16.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                      if (user.isMasterOwnerAdmin()) {
                        Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706)))
                      } else if (user.isAdmin) {
                        Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C)))
                      } else {
                        Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))
                      }
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = user.username.take(2).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                  )
                }

                Column {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = user.username,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = GlassTextPrimary,
                    )
                    val isMasterOwner = user.isMasterOwnerAdmin()
                    val isGoogleAccount = user.isGoogleAccount()
                    Surface(
                      color = if (isMasterOwner) Color(0x33F59E0B) else if (user.isAdmin) Color(0x33EF4444) else Color(0x333B82F6),
                      border = BorderStroke(1.dp, if (isMasterOwner) Color(0x66F59E0B) else if (user.isAdmin) Color(0x66EF4444) else Color(0x663B82F6)),
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = if (isMasterOwner) "MASTER OWNER" else if (user.isAdmin) "LEGACY ADMIN" else "STUDENT",
                        color = if (isMasterOwner) Color(0xFFFCD34D) else if (user.isAdmin) Color(0xFFFCA5A5) else Color(0xFF93C5FD),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }

                    val isVerifiedOrProtected = isMasterOwner || user.isEmailVerified || isGoogleAccount
                    val isUserDisabled = !user.isExemptFromAutoDisable() && (user.isAccountDisabled || (!user.isEmailVerified && (System.currentTimeMillis() - user.createdAt > 30L * 24 * 60 * 60 * 1000L)))
                    val daysLeft = (((30L * 24 * 60 * 60 * 1000L) - (System.currentTimeMillis() - user.createdAt)) / (24 * 60 * 60 * 1000L)).coerceAtLeast(0) + 1
                    val isPendingDeletion = user.isPendingDeletion()
                    val deletionDaysLeft = user.deletionDaysRemaining()

                    Surface(
                      color = when {
                        isPendingDeletion -> Color(0x33EF4444)
                        isVerifiedOrProtected -> Color(0x3310B981)
                        isUserDisabled -> Color(0x33EF4444)
                        else -> Color(0x33F59E0B)
                      },
                      border = BorderStroke(1.dp, when {
                        isPendingDeletion -> Color(0x66EF4444)
                        isVerifiedOrProtected -> Color(0x6610B981)
                        isUserDisabled -> Color(0x66EF4444)
                        else -> Color(0x66F59E0B)
                      }),
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = when {
                          isPendingDeletion -> "DELETION (${deletionDaysLeft}D GRACE)"
                          isMasterOwner -> "OWNER VERIFIED"
                          isGoogleAccount -> "GOOGLE VERIFIED"
                          user.isEmailVerified -> "VERIFIED"
                          isUserDisabled -> "DISABLED (NO EMAIL)"
                          else -> "GRACE (${daysLeft}D LEFT)"
                        },
                        color = when {
                          isPendingDeletion -> Color(0xFFFCA5A5)
                          isVerifiedOrProtected -> Color(0xFF34D399)
                          isUserDisabled -> Color(0xFFFCA5A5)
                          else -> Color(0xFFFDE68A)
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                      )
                    }
                  }

                  Text(
                    text = "ID: ${user.userId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassAccentBlue,
                  )
                }
              }

              // Copy ID button
              IconButton(onClick = { copyToClipboard("User ID", user.userId) }) {
                Icon(
                  imageVector = Icons.Default.ContentCopy,
                  contentDescription = "Copy User ID",
                  tint = GlassTextMuted,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            // Details row (Email & Password)
            Surface(
              color = GlassSurfaceDark,
              border = BorderStroke(1.dp, GlassBorder),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Email
                val cleanEmail = if (user.email.endsWith("@coursehub.edu", ignoreCase = true)) "" else user.email
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    val isGoogleAccount = user.isGoogleAccount()
                    val isVerifiedOrProtected = user.isEmailVerified || user.isMasterOwnerAdmin() || isGoogleAccount
                    Icon(
                      imageVector = Icons.Default.Email,
                      contentDescription = null,
                      tint = if (isVerifiedOrProtected) Color(0xFF34D399) else Color(0xFFF59E0B),
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = cleanEmail.ifBlank {
                        if (isGoogleAccount) "Google Sign-In Account (Protected)" else "No email linked (Unverified)"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = if (cleanEmail.isNotBlank() || isGoogleAccount) GlassTextPrimary else Color(0xFFFDE68A),
                    )
                  }

                  if (cleanEmail.isNotBlank()) {
                    IconButton(
                      onClick = { copyToClipboard("Email", cleanEmail) },
                      modifier = Modifier.size(24.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Email",
                        tint = GlassTextMuted,
                        modifier = Modifier.size(14.dp),
                      )
                    }
                  }
                }

                val isUserDisabled = !user.isExemptFromAutoDisable() && (user.isAccountDisabled || (!user.isEmailVerified && (System.currentTimeMillis() - user.createdAt > 30L * 24 * 60 * 60 * 1000L)))
                if (isUserDisabled) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Account Disabled (30d elapsed without email)",
                      fontSize = 11.sp,
                      color = Color(0xFFF87171),
                      fontWeight = FontWeight.SemiBold,
                    )
                    Button(
                      onClick = {
                        coroutineScope.launch {
                          com.example.data.FirebaseFirestoreService.reactivateAccount(user.username, courseDao)
                          snackbarHostState.showSnackbar("Reactivated @${user.username} with 30-day grace period.")
                        }
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                      modifier = Modifier.height(26.dp),
                    ) {
                      Text("Reactivate", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                  }
                }

                // Password (for testing convenience)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Lock,
                      contentDescription = null,
                      tint = GlassTextMuted,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = if (showPassword) "Password: ${user.passwordHash}" else "Password: ••••••••",
                      style = MaterialTheme.typography.bodySmall,
                      color = if (showPassword) Color(0xFFFBBF24) else GlassTextSecondary,
                    )
                  }

                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                      onClick = { showPassword = !showPassword },
                      modifier = Modifier.size(24.dp),
                    ) {
                      Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle Password",
                        tint = GlassTextMuted,
                        modifier = Modifier.size(14.dp),
                      )
                    }
                    IconButton(
                      onClick = { copyToClipboard("Password", user.passwordHash) },
                      modifier = Modifier.size(24.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Password",
                        tint = GlassTextMuted,
                        modifier = Modifier.size(14.dp),
                      )
                    }
                  }
                }
              }
            }

            // Pending 3-Day Deletion Grace Banner on User Tile
            if (user.isPendingDeletion()) {
              Surface(
                color = Color(0x26EF4444),
                border = BorderStroke(1.dp, Color(0x66EF4444)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = Color(0xFFFCA5A5),
                    modifier = Modifier.size(18.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Deletion Grace Protection • ${user.deletionDaysRemaining()} day(s) remaining",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = Color(0xFFFCA5A5),
                    )
                    Text(
                      text = if (user.hasValidRealEmail()) {
                        "Daily Brevo warning emails: ${user.deletionEmailsSentDays}/3 dispatched to ${user.email}"
                      } else {
                        "No verified email on file; daily email skipped while 3-day grace runs"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = Color(0xFFFEE2E2),
                    )
                  }
                }
              }
            }

            // Footer + Delete Account Action Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (user.isPendingDeletion()) Color(0xFFF59E0B) else Color(0xFF10B981))
                )
                Text(
                  text = if (user.isPendingDeletion()) "Grace Deletion Active" else "Firebase Cloud Synced",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (user.isPendingDeletion()) Color(0xFFFDE68A) else Color(0xFF6EE7B7),
                )
              }

              Text(
                text = "Registered: $dateStr",
                style = MaterialTheme.typography.labelSmall,
                color = GlassTextMuted,
              )
            }

            // Delete Account Action sitting on every user tile (all accounts, new & old)
            val isMasterOwner = user.isMasterOwnerAdmin()
            OutlinedButton(
              onClick = {
                if (isMasterOwner) {
                  coroutineScope.launch {
                    snackbarHostState.showSnackbar("Master Owner account (${UserEntity.MASTER_OWNER_ADMIN_EMAIL}) is permanently protected and cannot be deleted.")
                  }
                } else if (!isMasterOwnerViewer) {
                  coroutineScope.launch {
                    snackbarHostState.showSnackbar("Only the Master Owner Admin (${UserEntity.MASTER_OWNER_ADMIN_EMAIL}) has permission to delete accounts.")
                  }
                } else {
                  selectedUserForDeletion = user
                }
              },
              colors = ButtonDefaults.outlinedButtonColors(
                contentColor = when {
                  isMasterOwner -> Color(0xFFFBBF24)
                  user.isPendingDeletion() -> Color(0xFF34D399)
                  else -> Color(0xFFF87171)
                },
                containerColor = when {
                  isMasterOwner -> Color(0x14F59E0B)
                  user.isPendingDeletion() -> Color(0x1410B981)
                  else -> Color(0x14EF4444)
                },
              ),
              border = BorderStroke(
                1.dp,
                when {
                  isMasterOwner -> Color(0x66F59E0B)
                  user.isPendingDeletion() -> Color(0x6610B981)
                  else -> Color(0x66EF4444)
                },
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_delete_user_btn_${user.username}"),
            ) {
              Icon(
                imageVector = when {
                  isMasterOwner -> Icons.Default.AdminPanelSettings
                  user.isPendingDeletion() -> Icons.Default.Undo
                  else -> Icons.Default.DeleteOutline
                },
                contentDescription = when {
                  isMasterOwner -> "Master Owner Protected"
                  user.isPendingDeletion() -> "Manage or Withdraw Deletion"
                  else -> "Delete Account"
                },
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = when {
                  isMasterOwner -> "Master Owner Account • Protected (Owner Only)"
                  user.isPendingDeletion() -> "Delete Account (Under Grace • Tap to Withdraw / Delete)"
                  else -> "Delete Account"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(32.dp))
      }
    }
  }

  selectedUserForDeletion?.let { targetUser ->
    val liveTarget = users.firstOrNull { it.username.equals(targetUser.username, ignoreCase = true) } ?: targetUser
    val isUnderGrace = liveTarget.isPendingDeletion()

    AlertDialog(
      onDismissRequest = { if (!isProcessingDeletion) selectedUserForDeletion = null },
      icon = {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (isUnderGrace) Color(0x33F59E0B) else Color(0x33EF4444)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isUnderGrace) Icons.Default.Schedule else Icons.Default.Warning,
            contentDescription = null,
            tint = if (isUnderGrace) Color(0xFFFBBF24) else Color(0xFFF87171),
            modifier = Modifier.size(26.dp),
          )
        }
      },
      title = {
        Text(
          text = if (isUnderGrace) "Manage Deletion for @${liveTarget.username}" else "Delete @${liveTarget.username}?",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = GlassTextPrimary,
          textAlign = TextAlign.Center,
        )
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = if (isUnderGrace) {
              "This account is currently under a 3-day deletion grace period (${liveTarget.deletionDaysRemaining()} day(s) left, ${liveTarget.deletionEmailsSentDays}/3 daily email notices sent). Choose an action below:"
            } else {
              "Choose how you want to delete @${liveTarget.username} (ID: ${liveTarget.userId}):"
            },
            style = MaterialTheme.typography.bodySmall,
            color = GlassTextSecondary,
          )

          // Option 1: Delete with 3-Day Grace Period OR Withdraw Deletion if already under grace protection
          Button(
            onClick = {
              isProcessingDeletion = true
              coroutineScope.launch {
                val res = if (isUnderGrace) {
                  com.example.data.FirebaseFirestoreService.withdrawAccountDeletion(liveTarget, courseDao)
                } else {
                  com.example.data.FirebaseFirestoreService.scheduleAccountDeletionWithGracePeriod(liveTarget, courseDao)
                }
                isProcessingDeletion = false
                selectedUserForDeletion = null
                when (res) {
                  is com.example.data.FirebaseFirestoreService.AccountDeletionActionResult.GraceScheduled -> {
                    snackbarHostState.showSnackbar("3-day deletion grace started for @${res.username}. ${res.note}")
                  }
                  is com.example.data.FirebaseFirestoreService.AccountDeletionActionResult.GraceWithdrawn -> {
                    snackbarHostState.showSnackbar("Deletion withdrawn for @${res.username}. Account stays active.")
                  }
                  is com.example.data.FirebaseFirestoreService.AccountDeletionActionResult.Error -> {
                    snackbarHostState.showSnackbar(res.message)
                  }
                  else -> Unit
                }
              }
            },
            enabled = !isProcessingDeletion,
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isUnderGrace) Color(0xFF10B981) else Color(0xFFF59E0B),
              contentColor = if (isUnderGrace) Color.White else Color.Black,
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag(if (isUnderGrace) "withdraw_deletion_option_btn" else "delete_with_grace_option_btn"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = if (isUnderGrace) Icons.Default.Undo else Icons.Default.Schedule,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = if (isUnderGrace) "Withdraw Deletion" else "Delete with 3-Day Grace Period",
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                )
              }
              Text(
                text = if (isUnderGrace) {
                  "Removes the delete request and stops all daily warning emails."
                } else {
                  "Sends a warning email every day for 3 days before permanent deletion."
                },
                fontSize = 11.sp,
                color = if (isUnderGrace) Color(0xFFD1FAE5) else Color(0xFF1E293B),
              )
            }
          }

          // Option 2: Permanently Delete Immediately (No Grace Period)
          Button(
            onClick = {
              isProcessingDeletion = true
              coroutineScope.launch {
                val res = com.example.data.FirebaseFirestoreService.permanentlyDeleteAccount(
                  user = liveTarget,
                  courseDao = courseDao,
                  sendFinalEmail = true,
                )
                isProcessingDeletion = false
                selectedUserForDeletion = null
                when (res) {
                  is com.example.data.FirebaseFirestoreService.AccountDeletionActionResult.PermanentlyDeleted -> {
                    snackbarHostState.showSnackbar("Permanently deleted @${res.username}.")
                  }
                  is com.example.data.FirebaseFirestoreService.AccountDeletionActionResult.Error -> {
                    snackbarHostState.showSnackbar(res.message)
                  }
                  else -> Unit
                }
              }
            },
            enabled = !isProcessingDeletion,
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFFDC2626),
              contentColor = Color.White,
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("permanently_delete_option_btn"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteForever,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Permanently Delete (No Grace Period)",
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                )
              }
              Text(
                text = "Immediately deletes the account from Firebase and local records.",
                fontSize = 11.sp,
                color = Color(0xFFFEE2E2),
              )
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(
          onClick = { selectedUserForDeletion = null },
          enabled = !isProcessingDeletion,
        ) {
          Text("Cancel", color = GlassTextMuted)
        }
      },
      containerColor = GlassSurface,
      shape = RoundedCornerShape(20.dp),
    )
  }
}

@Composable
fun AdminCourseRequestsSection(
  requests: List<CourseRequestEntity>,
  courseDao: CourseDao,
  snackbarHostState: SnackbarHostState,
  onCreateCourseFromRequest: (CourseRequestEntity) -> Unit,
) {
  val coroutineScope = rememberCoroutineScope()
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf("All") } // "All", "Under Review", "Approved", "In Production", "Declined"

  val filteredRequests = remember(requests, searchQuery, statusFilter) {
    requests.filter { req ->
      val matchesSearch = searchQuery.isBlank() ||
        req.requestedTitle.contains(searchQuery, ignoreCase = true) ||
        req.username.contains(searchQuery, ignoreCase = true) ||
        req.details.contains(searchQuery, ignoreCase = true)

      val matchesStatus = statusFilter == "All" || req.status.equals(statusFilter, ignoreCase = true)
      matchesSearch && matchesStatus
    }
  }

  Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
    // Header Stats Card
    Card(
      modifier = Modifier.fillMaxWidth().border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(20.dp)),
      colors = CardDefaults.cardColors(containerColor = GlassSurface),
      shape = RoundedCornerShape(20.dp),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x33F59E0B)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Lightbulb,
                contentDescription = null,
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "Student Course Requests",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GlassTextPrimary,
              )
              Text(
                text = "${requests.size} total proposals (Limit: 1 active per account)",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFDE68A),
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Search Box
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      modifier = Modifier.fillMaxWidth(),
      placeholder = { Text("Search by topic, student, or keywords...", color = GlassTextMuted) },
      leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GlassAccentBlue) },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = { searchQuery = "" }) {
            Icon(Icons.Default.Close, contentDescription = "Clear", tint = GlassTextMuted)
          }
        }
      },
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = GlassTextPrimary,
        unfocusedTextColor = GlassTextPrimary,
        focusedBorderColor = GlassAccentBlue,
        unfocusedBorderColor = GlassBorder,
      ),
      singleLine = true,
    )

    Spacer(modifier = Modifier.height(10.dp))

    // Status Filter Chips
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf("All", "Under Review", "Approved", "In Production", "Declined").forEach { filter ->
        FilterChip(
          selected = statusFilter == filter,
          onClick = { statusFilter = filter },
          label = { Text(filter, fontSize = 12.sp) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Color(0xFF0284C7).copy(alpha = 0.3f),
            selectedLabelColor = Color.White,
            containerColor = GlassSurface,
            labelColor = GlassTextSecondary,
          ),
          border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = statusFilter == filter,
            borderColor = if (statusFilter == filter) Color(0xFF0284C7) else GlassBorder,
          ),
          shape = RoundedCornerShape(10.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (filteredRequests.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(top = 40.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(Icons.Default.Lightbulb, contentDescription = null, tint = GlassTextMuted, modifier = Modifier.size(48.dp))
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "No course requests found",
            style = MaterialTheme.typography.titleMedium,
            color = GlassTextPrimary,
          )
          Text(
            text = "Students can submit 1 request each from the course catalog.",
            style = MaterialTheme.typography.bodySmall,
            color = GlassTextSecondary,
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(filteredRequests, key = { it.id }) { req ->
          Card(
            modifier = Modifier.fillMaxWidth().border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = GlassSurface),
            shape = RoundedCornerShape(16.dp),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(Icons.Default.Person, contentDescription = null, tint = GlassAccentBlue, modifier = Modifier.size(16.dp))
                  Text(
                    text = "${req.username} (${req.userId.ifBlank { "Student" }})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color.White),
                  )
                }

                val statusColor = when (req.status) {
                  "Approved" -> Color(0xFF10B981)
                  "In Production" -> Color(0xFF38BDF8)
                  "Declined" -> Color(0xFFEF4444)
                  else -> Color(0xFFF59E0B)
                }

                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = statusColor.copy(alpha = 0.2f),
                  border = BorderStroke(1.dp, statusColor),
                ) {
                  Text(
                    text = req.status,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = statusColor),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }

              Text(
                text = req.requestedTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = GlassTextPrimary),
              )

              Text(
                text = req.details,
                style = MaterialTheme.typography.bodyMedium.copy(color = GlassTextSecondary),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Level: ${req.preferredLevel}",
                  style = MaterialTheme.typography.bodySmall.copy(color = GlassTextMuted),
                )

                val dateStr = remember(req.createdAt) {
                  try {
                    SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(req.createdAt))
                  } catch (e: Exception) {
                    ""
                  }
                }
                Text(
                  text = dateStr,
                  style = MaterialTheme.typography.bodySmall.copy(color = GlassTextMuted),
                )
              }

              // Admin Action Buttons
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    com.example.data.FirebaseFirestoreService.updateCourseRequestStatus(
                      id = req.id,
                      newStatus = "Approved",
                      adminNotes = "Approved by Admin - Adding to roadmap",
                      courseDao = courseDao,
                    )
                    coroutineScope.launch {
                      snackbarHostState.showSnackbar("Request for '${req.requestedTitle}' marked Approved!")
                    }
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  modifier = Modifier.height(30.dp),
                ) {
                  Text("Approve", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Button(
                  onClick = {
                    com.example.data.FirebaseFirestoreService.updateCourseRequestStatus(
                      id = req.id,
                      newStatus = "In Production",
                      adminNotes = "Curriculum currently in recording/development",
                      courseDao = courseDao,
                    )
                    coroutineScope.launch {
                      snackbarHostState.showSnackbar("Request marked In Production!")
                    }
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  modifier = Modifier.height(30.dp),
                ) {
                  Text("In Production", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                OutlinedButton(
                  onClick = { onCreateCourseFromRequest(req) },
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  border = BorderStroke(1.dp, GlassAccentBlue),
                  modifier = Modifier.height(30.dp),
                ) {
                  Text("Create Course", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GlassAccentBlue)
                }

                IconButton(
                  onClick = {
                    com.example.data.FirebaseFirestoreService.deleteCourseRequestFromCloud(req.id, courseDao)
                    coroutineScope.launch {
                      snackbarHostState.showSnackbar("Request removed.")
                    }
                  },
                  modifier = Modifier.size(30.dp),
                ) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }
      }
    }
  }
}


