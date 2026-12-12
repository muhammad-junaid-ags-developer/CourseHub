package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CloudSyncService
import com.example.data.CourseDao
import com.example.data.FirebaseFirestoreService
import com.example.data.SessionManager
import com.example.data.UserEntity
import com.example.data.UserSession
import com.example.ui.theme.GlassAccentBlue
import com.example.ui.theme.GlassBackground
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPrimaryBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.foundation.Image
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.util.GoogleAuthHelper
import com.example.util.GoogleAuthResult

enum class AuthMode {
  SIGN_IN,
  SIGN_UP,
}

@Composable
fun AuthScreen(
  courseDao: CourseDao,
  pendingCourseTitle: String? = null,
  initialAuthMode: AuthMode = AuthMode.SIGN_IN,
  onAuthSuccess: (UserSession) -> Unit,
  onBackToLanding: () -> Unit,
) {
  val context = LocalContext.current
  val sessionManager = remember { SessionManager(context) }
  var authMode by remember(initialAuthMode) { mutableStateOf(initialAuthMode) }
  var username by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var successMessage by remember { mutableStateOf<String?>(null) }
  var isLoading by remember { mutableStateOf(false) }
  var showForgotPasswordSheet by remember { mutableStateOf(false) }
  val focusManager = LocalFocusManager.current
  val coroutineScope = rememberCoroutineScope()

  // Proactively synchronize all registered accounts from cloud server on screen launch
  var cloudSyncCount by remember { mutableStateOf<Int?>(null) }
  var isSyncingCloud by remember { mutableStateOf(false) }

  val handleGoogleSignIn: () -> Unit = {
    errorMessage = null
    isLoading = true
    coroutineScope.launch {
      val result = GoogleAuthHelper.signInWithGoogle(context)
      when (result) {
        is GoogleAuthResult.Success -> {
          val (reconciledEntity, reconciledSession) = withContext(Dispatchers.IO) {
            try {
              val reconciled = GoogleAuthHelper.reconcileWithLocalAndCloud(
                context = context,
                baseEntity = result.userEntity,
                baseSession = result.session,
                courseDao = courseDao,
              )
              if (reconciled.first.isMasterOwnerAdmin() || !reconciled.first.isDeletionGraceExpired()) {
                courseDao.insertUser(reconciled.first)
                com.example.data.FirebaseFirestoreService.saveUserToCloud(reconciled.first)
              }
              reconciled
            } catch (e: Exception) {
              e.printStackTrace()
              result.userEntity to result.session
            }
          }
          if (!reconciledEntity.isMasterOwnerAdmin() && reconciledEntity.isDeletionGraceExpired()) {
            GoogleAuthHelper.signOut(context, coroutineScope)
            withContext(Dispatchers.Main) {
              isLoading = false
              errorMessage = "Account '@${reconciledEntity.username}' has been permanently deleted after its 3-day grace period expired."
            }
          } else {
            withContext(Dispatchers.Main) {
              sessionManager.markFreshInstallPersonalizationHandled()
              isLoading = false
              onAuthSuccess(reconciledSession)
            }
          }
        }
        is GoogleAuthResult.Cancelled -> {
          withContext(Dispatchers.Main) {
            isLoading = false
          }
        }
        is GoogleAuthResult.Error -> {
          withContext(Dispatchers.Main) {
            isLoading = false
            errorMessage = result.message
          }
        }
      }
    }
  }

  val syncCloudNow: () -> Unit = {
    isSyncingCloud = true
    coroutineScope.launch(Dispatchers.IO) {
      try {
        val synced = CloudSyncService.syncAllUsersFromCloud(courseDao)
        withContext(Dispatchers.Main) {
          cloudSyncCount = synced.size
          isSyncingCloud = false
        }
      } catch (e: Exception) {
        withContext(Dispatchers.Main) {
          isSyncingCloud = false
        }
      }
    }
  }

  LaunchedEffect(Unit) {
    syncCloudNow()
  }

  var showNoEmailConfirmationDialog by remember { mutableStateOf(false) }
  var showDisabledAccountDialog by remember { mutableStateOf(false) }
  var disabledAccountUsername by remember { mutableStateOf("") }

  val performRegistration: (Boolean) -> Unit = { skipEmailWarning ->
    val cleanUser = username.trim()
    val cleanPass = password.trim()
    val cleanEmail = email.trim()

    if (cleanEmail.isBlank() && !skipEmailWarning) {
      showNoEmailConfirmationDialog = true
    } else {
      errorMessage = null
      isLoading = true
      coroutineScope.launch(Dispatchers.IO) {
        try {
          val existingCount = courseDao.countUsersWithUsername(cleanUser)
          val existingLocalUser = courseDao.getUserByUsername(cleanUser)
          val matchedPermanent = CloudSyncService.PERMANENT_ACCOUNTS.firstOrNull {
            it.username.equals(cleanUser, ignoreCase = true) ||
              (cleanEmail.isNotBlank() && it.email.equals(cleanEmail, ignoreCase = true))
          }
          val existingEmailUser = if (cleanEmail.isNotBlank()) courseDao.getUserByEmail(cleanEmail) else null
          val existingCloudUser = if (existingCount == 0 && existingLocalUser == null && matchedPermanent == null) {
            CloudSyncService.findUserOnCloud(cleanUser, courseDao)
          } else null

          if (cleanEmail.equals(UserEntity.MASTER_OWNER_ADMIN_EMAIL, ignoreCase = true)) {
            withContext(Dispatchers.Main) {
              isLoading = false
              errorMessage = "The master administrator account ($cleanEmail) can only sign in via Continue with Google."
            }
          } else if (existingCount > 0 || existingLocalUser != null || matchedPermanent != null || existingCloudUser != null) {
            withContext(Dispatchers.Main) {
              isLoading = false
              errorMessage = "Username '$cleanUser' is already taken. Please select another username or sign in."
            }
          } else if (existingEmailUser != null) {
            withContext(Dispatchers.Main) {
              isLoading = false
              errorMessage = "The email '$cleanEmail' is already registered as '${existingEmailUser.username}'. Sign in with that account or use Continue with Google."
            }
          } else {
            val assignedUserId = "CH-${(10000..99999).random()}"
            val isAdmin = false
            val guestPrefs = sessionManager.getGuestPreferences()
            val hasGuestPrefs = guestPrefs.hasConfigured
            val newUser =
              UserEntity(
                username = cleanUser,
                passwordHash = cleanPass,
                userId = assignedUserId,
                email = cleanEmail, // REAL email or empty, NEVER fake coursehub.edu!
                isAdmin = isAdmin,
                createdAt = System.currentTimeMillis(),
                isEmailVerified = false,
                isAccountDisabled = false,
                lastReminderAt = System.currentTimeMillis(),
                interests = if (hasGuestPrefs) guestPrefs.interests else "",
                grindField = if (hasGuestPrefs) guestPrefs.grindField else "",
                experienceLevel = if (hasGuestPrefs) guestPrefs.experienceLevel else "",
                hasCompletedOnboarding = hasGuestPrefs,
              )
            courseDao.insertUser(newUser)

            // Broadcast to cloud server
            CloudSyncService.syncScope.launch {
              try {
                CloudSyncService.registerUserToCloud(newUser, courseDao)
              } catch (e: Exception) {
                e.printStackTrace()
              }
            }

            try {
              withTimeoutOrNull(2000) {
                CloudSyncService.registerUserToCloud(newUser, courseDao)
              }
            } catch (e: Exception) {
              e.printStackTrace()
            }

            val session =
              UserSession(
                username = newUser.username,
                userId = newUser.userId,
                isAdmin = false,
                email = newUser.email,
                role = "Student",
                createdAt = newUser.createdAt,
                isEmailVerified = newUser.isEmailVerified,
                isAccountDisabled = false,
                lastReminderAt = newUser.lastReminderAt,
                interests = newUser.interests,
                grindField = newUser.grindField,
                experienceLevel = newUser.experienceLevel,
                hasCompletedOnboarding = newUser.hasCompletedOnboarding,
              )

            withContext(Dispatchers.Main) {
              sessionManager.markFreshInstallPersonalizationHandled()
              isLoading = false
              onAuthSuccess(session)
            }
          }
        } catch (e: Exception) {
          withContext(Dispatchers.Main) {
            isLoading = false
            errorMessage = "Registration error: ${e.localizedMessage ?: "Unknown error"}"
          }
        }
      }
    }
  }

  val handleAuth: () -> Unit = {
    val cleanUser = username.trim()
    val cleanPass = password.trim()

    if (cleanUser.isBlank()) {
      errorMessage = "Please enter a valid username."
      successMessage = null
    } else if (cleanPass.isBlank()) {
      errorMessage = "Please enter your password."
      successMessage = null
    } else if (authMode == AuthMode.SIGN_UP && cleanPass.length < 4) {
      errorMessage = "Password must be at least 4 characters long."
      successMessage = null
    } else if (authMode == AuthMode.SIGN_UP && cleanPass != confirmPassword.trim()) {
      errorMessage = "Passwords do not match."
      successMessage = null
    } else {
      if (authMode == AuthMode.SIGN_UP) {
        performRegistration(false)
      } else {
        errorMessage = null
        isLoading = true

        coroutineScope.launch(Dispatchers.IO) {
          try {
            // SIGN IN FLOW (entered identifier may be username OR email)
            if (cleanUser.equals(UserEntity.MASTER_OWNER_ADMIN_EMAIL, ignoreCase = true)) {
              withContext(Dispatchers.Main) {
                isLoading = false
                errorMessage =
                  "Master Administrator ($cleanUser) uses Google Sign-In. Please tap Continue with Google below."
              }
              return@launch
            }

            var existingUser = courseDao.getUserByUsername(cleanUser)
              ?: courseDao.getUserByEmail(cleanUser)

            if (existingUser == null) {
              existingUser = CloudSyncService.findUserOnCloud(cleanUser, courseDao)
            }

            if (existingUser == null) {
              withContext(Dispatchers.Main) {
                isLoading = false
                errorMessage =
                  "No account found for '$cleanUser'. You can sign in with your username or email, " +
                    "or tap Continue with Google with the matching Gmail account."
              }
            } else if (existingUser.isGoogleAccount()) {
              withContext(Dispatchers.Main) {
                isLoading = false
                errorMessage =
                  "Account '${existingUser.username}' uses Google Sign-In. Please tap Continue with Google below."
              }
            } else if (existingUser.passwordHash != cleanPass) {
              withContext(Dispatchers.Main) {
                isLoading = false
                errorMessage = "Incorrect password for '${existingUser.username}'. Please try again."
              }
            } else {
              // Check if admin-scheduled 3-day deletion grace period has expired
              if (!existingUser.isMasterOwnerAdmin() && existingUser.isDeletionGraceExpired()) {
                withContext(Dispatchers.Main) {
                  isLoading = false
                  errorMessage = "Account '@${existingUser.username}' has been permanently deleted after its 3-day grace period expired."
                }
              } else {
                // Check if account is disabled or 30-day grace period expired without verified email
                // Google-created accounts and Master Owner Admin are strictly blacklisted from auto-disablement.
                val isExemptAccount = existingUser.isExemptFromAutoDisable()
                val isExpired = !isExemptAccount && !existingUser.isEmailVerified && (System.currentTimeMillis() - existingUser.createdAt > 30L * 24 * 60 * 60 * 1000L)
                if (!isExemptAccount && (existingUser.isAccountDisabled || isExpired)) {
                  if (isExpired && !existingUser.isAccountDisabled) {
                    FirebaseFirestoreService.disableAccount(existingUser.username, courseDao)
                  }
                  withContext(Dispatchers.Main) {
                    isLoading = false
                    disabledAccountUsername = existingUser.username
                    showDisabledAccountDialog = true
                  }
                } else {
                  val guestPrefs = sessionManager.getGuestPreferences()
                  val accountAlreadyHasPrefs = existingUser.hasCompletedOnboarding ||
                    existingUser.interests.isNotBlank() ||
                    existingUser.grindField.isNotBlank()

                  val resolvedUser = if (!accountAlreadyHasPrefs && guestPrefs.hasConfigured) {
                    existingUser.copy(
                      isAdmin = existingUser.isMasterOwnerAdmin(),
                      interests = guestPrefs.interests,
                      grindField = guestPrefs.grindField,
                      experienceLevel = guestPrefs.experienceLevel,
                      hasCompletedOnboarding = true,
                    ).also { updated ->
                      courseDao.insertUser(updated)
                      com.example.data.FirebaseFirestoreService.saveUserToCloud(updated)
                    }
                  } else {
                    existingUser.copy(isAdmin = existingUser.isMasterOwnerAdmin())
                  }

                  val session =
                    UserSession(
                      username = resolvedUser.username,
                      userId = resolvedUser.userId,
                      isAdmin = resolvedUser.isMasterOwnerAdmin(),
                      email = resolvedUser.email,
                      role = if (resolvedUser.isMasterOwnerAdmin()) "Administrator" else "Student",
                      createdAt = resolvedUser.createdAt,
                      isEmailVerified = if (resolvedUser.isExemptFromAutoDisable()) true else resolvedUser.isEmailVerified,
                      isAccountDisabled = false,
                      lastReminderAt = resolvedUser.lastReminderAt,
                      interests = resolvedUser.interests,
                      grindField = resolvedUser.grindField,
                      experienceLevel = resolvedUser.experienceLevel,
                      hasCompletedOnboarding = resolvedUser.hasCompletedOnboarding,
                      isGoogleAccount = resolvedUser.isGoogleAccount(),
                      deletionRequestedAt = resolvedUser.deletionRequestedAt,
                      deletionGraceEndsAt = resolvedUser.deletionGraceEndsAt,
                    )
                  withContext(Dispatchers.Main) {
                    sessionManager.markFreshInstallPersonalizationHandled()
                    isLoading = false
                    onAuthSuccess(session)
                  }
                }
              }
            }
          } catch (e: Exception) {
            withContext(Dispatchers.Main) {
              isLoading = false
              errorMessage = "Authentication error: ${e.localizedMessage ?: "Unknown error"}"
            }
          }
        }
      }
    }
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(GlassBackground),
  ) {
    AmbientGlowBackground()

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Navigation Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onBackToLanding,
          modifier =
            Modifier
              .clip(CircleShape)
              .background(Color(0x1AFFFFFF))
              .border(BorderStroke(1.dp, Color(0x33FFFFFF)), CircleShape)
              .testTag("auth_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
          )
        }

        Text(
          text = if (authMode == AuthMode.SIGN_IN) "Sign In" else "Create Account",
          style = MaterialTheme.typography.titleMedium,
          color = GlassTextPrimary,
          fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.size(40.dp))
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Logo & Brand Header
      Box(
        modifier =
          Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.linearGradient(
                listOf(GlassPrimaryBlue, Color(0xFF8B5CF6)),
              ),
            )
            .border(BorderStroke(1.dp, Color(0x40FFFFFF)), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.School,
          contentDescription = "CourseHub",
          tint = Color.White,
          modifier = Modifier.size(30.dp),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = if (authMode == AuthMode.SIGN_IN) "Welcome Back" else "Join CourseHub",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = GlassTextPrimary,
      )

      Text(
        text =
          if (authMode == AuthMode.SIGN_IN) {
            "Sign in with your account credentials to access your courses"
          } else {
            "Create an account to enroll in courses and save your progress"
          },
        style = MaterialTheme.typography.bodyMedium,
        color = GlassTextSecondary,
        textAlign = TextAlign.Center,
      )

      if (!pendingCourseTitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          color = Color(0x330284C7),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color(0x6638BDF8)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = Color(0xFF38BDF8),
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "Sign in or create an account to complete enrollment in \"$pendingCourseTitle\".",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Mode Switcher Tabs
      Surface(
        color = GlassSurfaceDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(4.dp),
        ) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (authMode == AuthMode.SIGN_IN) GlassPrimaryBlue else Color.Transparent)
                .clickable {
                  authMode = AuthMode.SIGN_IN
                  errorMessage = null
                  successMessage = null
                }
                .padding(vertical = 10.dp)
                .testTag("tab_sign_in"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Sign In",
              style = MaterialTheme.typography.labelLarge,
              color = if (authMode == AuthMode.SIGN_IN) Color.White else GlassTextMuted,
              fontWeight = FontWeight.Bold,
            )
          }

          Box(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (authMode == AuthMode.SIGN_UP) GlassPrimaryBlue else Color.Transparent)
                .clickable {
                  authMode = AuthMode.SIGN_UP
                  errorMessage = null
                  successMessage = null
                }
                .padding(vertical = 10.dp)
                .testTag("tab_sign_up"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Create Account",
              style = MaterialTheme.typography.labelLarge,
              color = if (authMode == AuthMode.SIGN_UP) Color.White else GlassTextMuted,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Form Card
      Card(
        modifier =
          Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, GlassBorder), RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = GlassSurface),
        shape = RoundedCornerShape(24.dp),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          // Official Google Sign-In (Genuine Google login flow)
          Button(
            onClick = handleGoogleSignIn,
            enabled = !isLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = Color(0xFF1F1F1F),
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Image(
                painter = painterResource(id = R.drawable.ic_google_logo),
                contentDescription = "Google Logo",
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.size(12.dp))
              Text(
                text = "Sign in with Google",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1F1F1F),
              )
            }
          }

          // Divider
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(GlassBorder)
            )
            Text(
              text = if (authMode == AuthMode.SIGN_IN) "OR SIGN IN WITH PASSWORD" else "OR REGISTER WITH EMAIL",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
              color = GlassTextMuted,
              fontWeight = FontWeight.Bold,
            )
            Box(
              modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(GlassBorder)
            )
          }

          // Username
          OutlinedTextField(
            value = username,
            onValueChange = {
              username = it
              errorMessage = null
            },
            label = { Text("Username or Email") },
            placeholder = { Text(if (authMode == AuthMode.SIGN_IN) "Username or email@example.com" else "Choose a unique username") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = GlassAccentBlue,
              )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("auth_username_field"),
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassSurfaceDark,
                unfocusedContainerColor = Color(0x330F172A),
                focusedBorderColor = GlassAccentBlue,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = GlassTextPrimary,
                unfocusedTextColor = GlassTextPrimary,
                focusedLabelColor = GlassAccentBlue,
                unfocusedLabelColor = GlassTextMuted,
                cursorColor = GlassAccentBlue,
              ),
          )

          // Email (Sign Up only)
          if (authMode == AuthMode.SIGN_UP) {
            OutlinedTextField(
              value = email,
              onValueChange = {
                email = it
                errorMessage = null
              },
              label = { Text("Email (Optional)") },
              placeholder = { Text("your.email@example.com") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Default.Email,
                  contentDescription = null,
                  tint = GlassAccentBlue,
                )
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
              modifier = Modifier.fillMaxWidth().testTag("auth_email_field"),
              shape = RoundedCornerShape(14.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = GlassSurfaceDark,
                  unfocusedContainerColor = Color(0x330F172A),
                  focusedBorderColor = GlassAccentBlue,
                  unfocusedBorderColor = GlassBorder,
                  focusedTextColor = GlassTextPrimary,
                  unfocusedTextColor = GlassTextPrimary,
                  focusedLabelColor = GlassAccentBlue,
                  unfocusedLabelColor = GlassTextMuted,
                  cursorColor = GlassAccentBlue,
                ),
            )
          }

          // Password
          OutlinedTextField(
            value = password,
            onValueChange = {
              password = it
              errorMessage = null
            },
            label = { Text("Password") },
            placeholder = { Text("Enter password") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = GlassAccentBlue,
              )
            },
            trailingIcon = {
              IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                  imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                  contentDescription = "Toggle password",
                  tint = GlassTextMuted,
                )
              }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (authMode == AuthMode.SIGN_IN) ImeAction.Done else ImeAction.Next),
            keyboardActions = KeyboardActions(onDone = {
              focusManager.clearFocus()
              handleAuth()
            }),
            modifier = Modifier.fillMaxWidth().testTag("auth_password_field"),
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassSurfaceDark,
                unfocusedContainerColor = Color(0x330F172A),
                focusedBorderColor = GlassAccentBlue,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = GlassTextPrimary,
                unfocusedTextColor = GlassTextPrimary,
                focusedLabelColor = GlassAccentBlue,
                unfocusedLabelColor = GlassTextMuted,
                cursorColor = GlassAccentBlue,
              ),
          )

          // Forgot Password button (Sign In mode)
          if (authMode == AuthMode.SIGN_IN) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp),
              horizontalArrangement = Arrangement.End,
            ) {
              Text(
                text = "Forgot Password?",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = GlassAccentBlue,
                modifier = Modifier
                  .clickable {
                    showForgotPasswordSheet = true
                    errorMessage = null
                  }
                  .padding(vertical = 4.dp, horizontal = 2.dp)
                  .testTag("forgot_password_button"),
              )
            }
          }

          // Confirm Password (Sign Up)
          if (authMode == AuthMode.SIGN_UP) {
            OutlinedTextField(
              value = confirmPassword,
              onValueChange = {
                confirmPassword = it
                errorMessage = null
              },
              label = { Text("Confirm Password") },
              placeholder = { Text("Repeat password") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Default.Lock,
                  contentDescription = null,
                  tint = GlassAccentBlue,
                )
              },
              visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                handleAuth()
              }),
              modifier = Modifier.fillMaxWidth().testTag("auth_confirm_password_field"),
              shape = RoundedCornerShape(14.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = GlassSurfaceDark,
                  unfocusedContainerColor = Color(0x330F172A),
                  focusedBorderColor = GlassAccentBlue,
                  unfocusedBorderColor = GlassBorder,
                  focusedTextColor = GlassTextPrimary,
                  unfocusedTextColor = GlassTextPrimary,
                  focusedLabelColor = GlassAccentBlue,
                  unfocusedLabelColor = GlassTextMuted,
                  cursorColor = GlassAccentBlue,
                ),
            )
          }

          // Error Message Box
          if (errorMessage != null) {
            Surface(
              color = Color(0x33EF4444),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, Color(0x66EF4444)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  Icons.Default.Warning,
                  contentDescription = null,
                  tint = Color(0xFFEF4444),
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = errorMessage!!,
                  color = Color(0xFFFCA5A5),
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          // Submit Button
          Button(
            onClick = handleAuth,
            enabled = !isLoading,
            modifier =
              Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                  elevation = 10.dp,
                  shape = RoundedCornerShape(16.dp),
                  ambientColor = GlassPrimaryBlue,
                  spotColor = GlassPrimaryBlue,
                )
                .testTag("submit_auth_button"),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = GlassPrimaryBlue,
                contentColor = Color.White,
              ),
            shape = RoundedCornerShape(16.dp),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
              )
            } else {
              Text(
                text = if (authMode == AuthMode.SIGN_IN) "Sign In to Account" else "Sign Up & Create Account",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Switch mode text
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = if (authMode == AuthMode.SIGN_IN) "Don't have an account? " else "Already have an account? ",
          style = MaterialTheme.typography.bodyMedium,
          color = GlassTextSecondary,
        )
        Text(
          text = if (authMode == AuthMode.SIGN_IN) "Create One" else "Sign In",
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
          color = GlassAccentBlue,
          modifier =
            Modifier
              .clickable {
                authMode = if (authMode == AuthMode.SIGN_IN) AuthMode.SIGN_UP else AuthMode.SIGN_IN
                errorMessage = null
                successMessage = null
              }
              .padding(4.dp)
              .testTag("switch_auth_mode_btn"),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Cloud Synchronization Indicator & Manual Sync Trigger
      Surface(
        color = GlassSurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0x3310B981)),
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .clickable { syncCloudNow() }
          .padding(horizontal = 4.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (isSyncingCloud) {
            CircularProgressIndicator(
              color = Color(0xFF10B981),
              modifier = Modifier.size(14.dp),
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = Icons.Default.CloudDone,
              contentDescription = "Cloud Connected",
              tint = Color(0xFF10B981),
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = if (isSyncingCloud) {
              "Checking cloud sync..."
            } else {
              "Cloud Sync Ready • Tap to refresh"
            },
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF6EE7B7),
          )
        }
      }
    }
  }

  // Forgot Password Flow Modal Sheet
  if (showForgotPasswordSheet) {
    ForgotPasswordSheet(
      courseDao = courseDao,
      initialEmail = if (username.contains("@")) username else email,
      onDismiss = { showForgotPasswordSheet = false },
      onPasswordResetSuccess = { resetUsername ->
        authMode = AuthMode.SIGN_IN
        username = resetUsername
        password = ""
        successMessage = "Password reset successfully! Please sign in with your new password."
      },
    )
  }

  // Grace Period Warning Dialog when signing up without an email
  if (showNoEmailConfirmationDialog) {
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { showNoEmailConfirmationDialog = false },
      title = {
        Text("No Email Address Provided", fontWeight = FontWeight.Bold, color = GlassTextPrimary)
      },
      text = {
        Text(
          "Without a verified email, you won't be able to recover your account or enrolled courses if you delete the app or clear cache.\n\nYou will have a 30-day grace period with weekly reminders to add an email before your account is automatically disabled.",
          color = GlassTextSecondary,
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showNoEmailConfirmationDialog = false
            performRegistration(true)
          },
          colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
        ) {
          Text("Continue (30-day Grace)")
        }
      },
      dismissButton = {
        androidx.compose.material3.TextButton(onClick = { showNoEmailConfirmationDialog = false }) {
          Text("Add Email Now", color = GlassAccentBlue)
        }
      },
      containerColor = GlassSurface,
      shape = RoundedCornerShape(20.dp),
    )
  }

  // Disabled Account Notice Dialog
  if (showDisabledAccountDialog) {
    AccountDisabledDialog(
      username = disabledAccountUsername,
      onDismiss = { showDisabledAccountDialog = false },
    )
  }
}
