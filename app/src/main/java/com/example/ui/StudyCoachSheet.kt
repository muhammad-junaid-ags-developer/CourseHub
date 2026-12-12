package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.data.ChatMessage
import com.example.data.CloudSyncService
import com.example.data.CoachMessageEntity
import com.example.data.CourseDao
import com.example.data.CourseEntity
import com.example.data.FirebaseFirestoreService
import com.example.data.MessageSender
import com.example.data.StudyCoachService
import com.example.data.UserSession
import com.example.ui.theme.GlassAccentBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPrimaryBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val COACH_WELCOME_TEXT =
  "Hello! 👋 I'm your CourseHub Study Partner. I have full knowledge of all our courses, instructors, tracks, and enrollment steps. How can I help guide your learning journey today?"

@Composable
fun StudyCoachSheet(
  courses: List<CourseEntity>,
  courseDao: CourseDao? = null,
  userSession: UserSession? = null,
  onDismiss: () -> Unit,
  onSelectCourse: (CourseEntity) -> Unit = {},
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val listState = rememberLazyListState()

  val accountKey = remember(userSession?.userId, userSession?.username, FirebaseFirestoreService.isAuthenticated()) {
    StudyCoachService.resolveAccountKey(userSession)
  }
  val isCloudAccount = FirebaseFirestoreService.isAuthenticated()

  // Live catalog, student enrollments, and course request from Room so Coach always has complete app context
  val allDbCourses by remember(courseDao) {
    courseDao?.getAllCourses() ?: flowOf(emptyList())
  }.collectAsState(initial = emptyList())

  val effectiveCourses = remember(courses, allDbCourses) {
    if (allDbCourses.isNotEmpty()) {
      (courses + allDbCourses).distinctBy { it.id }
    } else {
      courses
    }
  }

  val allEnrollments by remember(courseDao) {
    courseDao?.getAllEnrollments() ?: flowOf(emptyList())
  }.collectAsState(initial = emptyList())

  val userEnrollments = remember(allEnrollments, userSession) {
    val session = userSession ?: return@remember emptyList()
    allEnrollments.filter { e ->
      e.username.equals(session.username, ignoreCase = true) ||
        (session.userId.isNotBlank() && e.userId.equals(session.userId, ignoreCase = true)) ||
        (session.email.isNotBlank() && e.userEmail.isNotBlank() && e.userEmail.equals(session.email, ignoreCase = true))
    }
  }

  val activeCourseRequest by remember(courseDao, userSession?.username) {
    val username = userSession?.username.orEmpty()
    if (courseDao != null && username.isNotBlank()) {
      courseDao.observeCourseRequestByUsername(username)
    } else {
      flowOf(null)
    }
  }.collectAsState(initial = null)

  // Local Room reactive stream scoped strictly to the current account
  val persistedEntities by remember(courseDao, accountKey) {
    courseDao?.observeCoachMessages(accountKey) ?: flowOf(emptyList())
  }.collectAsState(initial = emptyList())

  // Fallback in-memory messages only when Room DAO is omitted (e.g., previews)
  val fallbackMessages = remember { mutableStateListOf<ChatMessage>() }

  val persistedMessages = remember(persistedEntities, courseDao, fallbackMessages.size) {
    if (courseDao != null) {
      persistedEntities.map { it.toChatMessage() }
    } else {
      fallbackMessages.toList()
    }
  }

  val welcomeMessage = remember(accountKey) {
    ChatMessage(
      id = "welcome_$accountKey",
      sender = MessageSender.COACH,
      text = COACH_WELCOME_TEXT,
    )
  }

  val displayedMessages = remember(persistedMessages, welcomeMessage) {
    if (persistedMessages.isEmpty()) listOf(welcomeMessage) else persistedMessages
  }

  var inputText by remember { mutableStateOf("") }
  var isSending by remember { mutableStateOf(false) }
  var streamingReplyText by remember { mutableStateOf<String?>(null) }
  var coachErrorText by remember { mutableStateOf<String?>(null) }
  var failedPrompt by remember { mutableStateOf<String?>(null) }
  var isSyncingCloud by remember { mutableStateOf(false) }
  var showClearConfirmDialog by remember { mutableStateOf(false) }

  // Sync local unsynced messages up & cloud history down whenever the chat opens or account changes
  LaunchedEffect(courseDao, accountKey, isCloudAccount) {
    if (courseDao != null && isCloudAccount) {
      isSyncingCloud = true
      try {
        FirebaseFirestoreService.syncCoachChatWithCloud(courseDao)
      } finally {
        isSyncingCloud = false
      }
    }
  }

  // Keep scrolled to latest message, streaming reply, or error banner
  LaunchedEffect(displayedMessages.size, streamingReplyText, coachErrorText) {
    val targetIndex = displayedMessages.lastIndex.coerceAtLeast(0)
    if (displayedMessages.isNotEmpty()) {
      listState.animateScrollToItem(targetIndex)
    }
  }

  val quickPrompts = remember {
    listOf(
      "Which available course should I start with?",
      "How does enrollment and Easypaisa payment work?",
      "What courses match my learning focus?",
      "How do promo code discounts work in checkout?",
      "Tell me about the instructors and course details.",
    )
  }

  val sendMessage: (String, Boolean) -> Unit = { query, appendUserMessage ->
    val clean = query.trim()
    if (clean.isNotBlank() && !isSending) {
      val now = System.currentTimeMillis()
      val userMsg = ChatMessage(
        sender = MessageSender.USER,
        text = clean,
        timestamp = now,
      )
      val historyBeforePrompt = if (appendUserMessage) {
        persistedMessages.toList()
      } else {
        persistedMessages.dropLastWhile { it.sender == MessageSender.USER && it.text == clean }.toList()
      }

      if (appendUserMessage) {
        inputText = ""
      }
      coachErrorText = null
      failedPrompt = null
      streamingReplyText = null
      isSending = true

      if (appendUserMessage && courseDao == null) {
        fallbackMessages.add(userMsg)
      }

      coroutineScope.launch {
        try {
          if (appendUserMessage && courseDao != null) {
            withContext(Dispatchers.IO) {
              courseDao.insertCoachMessage(
                CoachMessageEntity.fromChatMessage(
                  message = userMsg,
                  accountKey = accountKey,
                  isSyncedToCloud = false,
                )
              )
            }
          }

          if (appendUserMessage) {
            // Persist and generate reply using process-wide scope so responses finish saving even if closed early
            CloudSyncService.syncScope.launch {
              if (courseDao != null && isCloudAccount) {
                FirebaseFirestoreService.saveCoachMessageToCloudSuspend(userMsg, courseDao)
              }
            }
          }

          val reply = StudyCoachService.askCoach(
            prompt = clean,
            history = historyBeforePrompt,
            courses = effectiveCourses,
            userSession = userSession,
            enrollments = userEnrollments,
            courseRequest = activeCourseRequest,
            onPartialText = { partial ->
              streamingReplyText = partial
            },
          )

          val coachMsg = ChatMessage(
            sender = MessageSender.COACH,
            text = reply,
            timestamp = System.currentTimeMillis().coerceAtLeast(userMsg.timestamp + 1L),
          )

          streamingReplyText = null

          if (courseDao != null) {
            withContext(Dispatchers.IO) {
              courseDao.insertCoachMessage(
                CoachMessageEntity.fromChatMessage(
                  message = coachMsg,
                  accountKey = accountKey,
                  isSyncedToCloud = false,
                )
              )
              if (isCloudAccount) {
                FirebaseFirestoreService.saveCoachMessageToCloudSuspend(coachMsg, courseDao)
              }
            }
          } else {
            fallbackMessages.add(coachMsg)
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          streamingReplyText = null
          coachErrorText = StudyCoachService.formatCoachErrorMessage(e)
          failedPrompt = clean
        } finally {
          isSending = false
        }
      }
    }
  }

  // Non-draggable full-screen edge-to-edge Dialog: only closes via the Close button
  Dialog(
    onDismissRequest = { /* Intentionally ignored so back presses, taps outside, or drags never dismiss */ },
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
      dismissOnBackPress = false,
      dismissOnClickOutside = false,
    ),
  ) {
    val view = LocalView.current
    SideEffect {
      val dialogWindow = (view.parent as? DialogWindowProvider)?.window
      if (dialogWindow != null) {
        WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
        @Suppress("DEPRECATION")
        dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        WindowCompat.getInsetsController(dialogWindow, view).apply {
          isAppearanceLightStatusBars = false
          isAppearanceLightNavigationBars = false
        }
      }
    }

    Surface(
      color = Color(0xFF0F172A),
      modifier = Modifier
        .fillMaxSize()
        .testTag("coach_dialog_root"),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Header extending seamlessly under the status bar while padding content strictly below notch/cutouts
        Surface(
          color = GlassSurfaceDark,
          border = BorderStroke(1.dp, GlassBorder),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("coach_header"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .windowInsetsPadding(
                WindowInsets.statusBars
                  .union(WindowInsets.displayCutout)
                  .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
              )
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier = Modifier
                  .size(42.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.linearGradient(
                      listOf(GlassPrimaryBlue, Color(0xFF8B5CF6))
                    )
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(22.dp),
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "CourseHub Coach",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = GlassTextPrimary,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(7.dp)
                      .clip(CircleShape)
                      .background(Color(0xFF34D399))
                  )
                  Text(
                    text = when {
                      isSyncingCloud -> "Syncing chat..."
                      isCloudAccount -> "Cloud & Local Synced"
                      else -> "Saved Locally on Device"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF34D399),
                  )
                  if (isCloudAccount && !isSyncingCloud) {
                    Icon(
                      imageVector = Icons.Default.CloudDone,
                      contentDescription = "Synced to cloud",
                      tint = Color(0xFF34D399),
                      modifier = Modifier.size(13.dp),
                    )
                  }
                }
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              IconButton(
                onClick = { showClearConfirmDialog = true },
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(Color(0x14FFFFFF))
                  .testTag("coach_refresh_btn"),
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = "Restart Chat",
                  tint = GlassTextMuted,
                  modifier = Modifier.size(20.dp),
                )
              }

              IconButton(
                onClick = onDismiss,
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(Color(0x26FFFFFF))
                  .border(1.dp, Color(0x33FFFFFF), CircleShape)
                  .testTag("coach_close_btn"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Close Coach",
                  tint = GlassTextPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }

        // Quick Suggestion Chips (horizontal scroll)
        LazyRow(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x221E293B))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(vertical = 8.dp),
          contentPadding = PaddingValues(horizontal = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(quickPrompts) { prompt ->
            Surface(
              color = Color(0x333B82F6),
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, Color(0x4460A5FA)),
              modifier = Modifier.clickable(enabled = !isSending) {
                sendMessage(prompt, true)
              },
            ) {
              Text(
                text = prompt,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF93C5FD),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
        }

        // Chat Messages List
        LazyColumn(
          state = listState,
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          contentPadding = PaddingValues(vertical = 12.dp),
        ) {
          items(displayedMessages, key = { it.id }) { msg ->
            ChatBubble(message = msg, onCopy = { text ->
              val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
              clipboard.setPrimaryClip(ClipData.newPlainText("Coach Advice", text))
              Toast.makeText(context, "Copied advice to clipboard", Toast.LENGTH_SHORT).show()
            })
          }

          val activeStream = streamingReplyText
          if (isSending && !activeStream.isNullOrBlank()) {
            item(key = "streaming_reply") {
              ChatBubble(
                message = ChatMessage(
                  id = "streaming_reply",
                  sender = MessageSender.COACH,
                  text = activeStream,
                ),
                onCopy = {},
              )
            }
          } else if (isSending) {
            item(key = "coach_loading") {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 8.dp),
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  color = Color(0xFF38BDF8),
                  strokeWidth = 2.dp,
                )
                Text(
                  text = "Coach is thinking...",
                  style = MaterialTheme.typography.labelSmall,
                  color = GlassTextSecondary,
                )
              }
            }
          }

          val errText = coachErrorText
          if (!isSending && !errText.isNullOrBlank()) {
            item(key = "coach_error_card") {
              Surface(
                color = Color(0x2AEF4444),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0x66F87171)),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("coach_error_card"),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = errText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFCA5A5),
                    lineHeight = 18.sp,
                  )
                  val retryPrompt = failedPrompt
                  if (!retryPrompt.isNullOrBlank()) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.End,
                    ) {
                      Button(
                        onClick = { sendMessage(retryPrompt, false) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("coach_retry_btn"),
                      ) {
                        Text("Retry", color = Color.White, style = MaterialTheme.typography.labelMedium)
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Bottom Message Input Row respecting IME + Navigation Bar without pushing header into notch
        Surface(
          color = GlassSurfaceDark,
          border = BorderStroke(1.dp, GlassBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .windowInsetsPadding(
                WindowInsets.ime
                  .union(WindowInsets.navigationBars)
                  .union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
              )
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = inputText,
              onValueChange = { inputText = it },
              placeholder = {
                Text("Ask Coach anything about courses...", style = MaterialTheme.typography.bodySmall)
              },
              modifier = Modifier
                .weight(1f)
                .testTag("coach_input_field"),
              singleLine = false,
              maxLines = 3,
              keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Send),
              keyboardActions = KeyboardActions(onSend = { sendMessage(inputText, true) }),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassSurface,
                unfocusedContainerColor = GlassSurface,
                focusedBorderColor = GlassAccentBlue,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = GlassTextPrimary,
                unfocusedTextColor = GlassTextPrimary,
              ),
            )

            IconButton(
              onClick = { sendMessage(inputText, true) },
              enabled = inputText.isNotBlank() && !isSending,
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                  if (inputText.isNotBlank() && !isSending) GlassPrimaryBlue else Color(0x33334155)
                )
                .testTag("coach_send_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send Message",
                tint = if (inputText.isNotBlank() && !isSending) Color.White else GlassTextMuted,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }

    if (showClearConfirmDialog) {
      AlertDialog(
        onDismissRequest = { showClearConfirmDialog = false },
        containerColor = Color(0xFF1E293B),
        titleContentColor = GlassTextPrimary,
        textContentColor = GlassTextSecondary,
        title = { Text("Start a Fresh Chat?") },
        text = {
          Text("This will clear your saved Coach conversation for this account from this device and the cloud.")
        },
        dismissButton = {
          TextButton(onClick = { showClearConfirmDialog = false }) {
            Text("Keep History", color = GlassTextSecondary)
          }
        },
        confirmButton = {
          Button(
            onClick = {
              showClearConfirmDialog = false
              fallbackMessages.clear()
              streamingReplyText = null
              coachErrorText = null
              failedPrompt = null
              if (courseDao != null) {
                coroutineScope.launch {
                  FirebaseFirestoreService.clearCoachChatWithCloud(accountKey, courseDao)
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
          ) {
            Text("Clear & Restart", color = Color.White)
          }
        },
      )
    }
  }
}

@Composable
fun ChatBubble(message: ChatMessage, onCopy: (String) -> Unit) {
  val isUser = message.sender == MessageSender.USER
  val timeString = remember(message.timestamp) {
    SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.timestamp))
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
  ) {
    Column(
      horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
      modifier = Modifier.fillMaxWidth(0.88f),
    ) {
      Surface(
        color = if (isUser) Color(0xFF1E3A8A) else Color(0xFF1E293B),
        shape = RoundedCornerShape(
          topStart = 16.dp,
          topEnd = 16.dp,
          bottomStart = if (isUser) 16.dp else 4.dp,
          bottomEnd = if (isUser) 4.dp else 16.dp,
        ),
        border = BorderStroke(
          1.dp,
          if (isUser) Color(0x663B82F6) else Color(0x3364748B),
        ),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (!isUser) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "CourseHub Coach",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF38BDF8),
              )
            }
          }

          Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = GlassTextPrimary,
            lineHeight = 20.sp,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = timeString,
              style = MaterialTheme.typography.labelSmall,
              color = GlassTextMuted,
              fontSize = 10.sp,
            )

            if (!isUser) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy text",
                tint = GlassTextMuted,
                modifier = Modifier
                  .size(18.dp)
                  .clickable { onCopy(message.text) },
              )
            }
          }
        }
      }
    }
  }
}
