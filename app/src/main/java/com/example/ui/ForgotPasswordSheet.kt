package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CourseDao
import com.example.data.FirebaseFirestoreService
import com.example.ui.theme.GlassAccentBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPrimaryBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import kotlinx.coroutines.launch

private enum class ForgotPasswordStep {
  ENTER_EMAIL,
  ENTER_OTP,
  SET_NEW_PASSWORD,
  SUCCESS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordSheet(
  courseDao: CourseDao,
  initialEmail: String = "",
  onDismiss: () -> Unit,
  onPasswordResetSuccess: (username: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val coroutineScope = rememberCoroutineScope()
  val focusManager = LocalFocusManager.current

  var currentStep by remember { mutableStateOf(ForgotPasswordStep.ENTER_EMAIL) }
  var emailInput by remember { mutableStateOf(initialEmail.trim()) }
  var otpInput by remember { mutableStateOf("") }
  var newPasswordInput by remember { mutableStateOf("") }
  var confirmPasswordInput by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }

  var verifiedUsername by remember { mutableStateOf("") }
  var generatedOtpForTest by remember { mutableStateOf<String?>(null) }
  var attemptsLeft by remember { mutableIntStateOf(5) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var infoNotice by remember { mutableStateOf<String?>(null) }

  val maskEmail: (String) -> String = { raw ->
    val parts = raw.split("@")
    if (parts.size == 2 && parts[0].length > 2) {
      val name = parts[0]
      val maskedName = name.first() + "***" + name.last()
      "$maskedName@${parts[1]}"
    } else raw
  }

  // 1. Request OTP Flow
  val handleSendOtp: () -> Unit = {
    val clean = emailInput.trim().lowercase()
    if (clean.isBlank() || !clean.contains("@")) {
      errorMessage = "Please enter a valid email address."
    } else {
      errorMessage = null
      infoNotice = null
      isLoading = true
      focusManager.clearFocus()

      coroutineScope.launch {
        when (val result = FirebaseFirestoreService.requestPasswordResetOtp(clean, courseDao)) {
          is FirebaseFirestoreService.OtpSendResult.Success -> {
            isLoading = false
            verifiedUsername = result.username
            // Only show on-screen test OTP if Brevo API key is not configured yet
            generatedOtpForTest = if (result.emailSentViaBrevo) null else result.otpCode
            currentStep = ForgotPasswordStep.ENTER_OTP
            errorMessage = null
            infoNotice = if (result.emailSentViaBrevo) {
              "6-digit verification code sent to $clean via Brevo. Valid for 10 minutes."
            } else {
              result.deliveryNote.ifBlank { "6-digit verification code generated. Valid for 10 minutes." }
            }
          }
          is FirebaseFirestoreService.OtpSendResult.UserNotFound -> {
            isLoading = false
            errorMessage = "No registered account found with email '$clean'. Please check spelling or create an account."
          }
          is FirebaseFirestoreService.OtpSendResult.Error -> {
            isLoading = false
            errorMessage = result.message
          }
        }
      }
    }
  }

  // 2. Verify OTP Flow
  val handleVerifyOtp: () -> Unit = {
    val cleanOtp = otpInput.trim()
    if (cleanOtp.length != 6) {
      errorMessage = "Please enter the complete 6-digit verification code."
    } else {
      errorMessage = null
      isLoading = true
      focusManager.clearFocus()

      coroutineScope.launch {
        when (val result = FirebaseFirestoreService.verifyPasswordResetOtp(emailInput, cleanOtp)) {
          is FirebaseFirestoreService.OtpVerifyResult.Success -> {
            isLoading = false
            verifiedUsername = result.username
            currentStep = ForgotPasswordStep.SET_NEW_PASSWORD
            errorMessage = null
            infoNotice = null
          }
          is FirebaseFirestoreService.OtpVerifyResult.InvalidCode -> {
            isLoading = false
            attemptsLeft = result.attemptsRemaining
            errorMessage = "Incorrect verification code. $attemptsLeft attempt(s) remaining."
          }
          is FirebaseFirestoreService.OtpVerifyResult.Expired -> {
            isLoading = false
            errorMessage = result.message
          }
          is FirebaseFirestoreService.OtpVerifyResult.MaxAttemptsExceeded -> {
            isLoading = false
            errorMessage = result.message
          }
          is FirebaseFirestoreService.OtpVerifyResult.Error -> {
            isLoading = false
            errorMessage = result.message
          }
        }
      }
    }
  }

  // 3. Set New Password Flow
  val handleResetPassword: () -> Unit = {
    val cleanPass = newPasswordInput.trim()
    val cleanConfirm = confirmPasswordInput.trim()

    if (cleanPass.length < 4) {
      errorMessage = "New password must be at least 4 characters long."
    } else if (cleanPass != cleanConfirm) {
      errorMessage = "Passwords do not match. Please verify."
    } else {
      errorMessage = null
      isLoading = true
      focusManager.clearFocus()

      coroutineScope.launch {
        when (val result = FirebaseFirestoreService.updatePasswordInFirebase(
          email = emailInput,
          username = verifiedUsername,
          newPassword = cleanPass,
          courseDao = courseDao,
        )) {
          is FirebaseFirestoreService.PasswordResetResult.Success -> {
            isLoading = false
            currentStep = ForgotPasswordStep.SUCCESS
            errorMessage = null
          }
          is FirebaseFirestoreService.PasswordResetResult.Error -> {
            isLoading = false
            errorMessage = result.message
          }
        }
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color(0xFF0F172A),
    dragHandle = null,
    modifier = Modifier.fillMaxHeight(0.92f),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding()
        .imePadding()
    ) {
      // Header
      Surface(
        color = GlassSurfaceDark,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    colors = listOf(GlassPrimaryBlue, GlassAccentBlue)
                  )
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.LockReset,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }

            Column {
              Text(
                text = "Forgot Password",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GlassTextPrimary,
              )
              Text(
                text = "Verified via Firebase Cloud",
                style = MaterialTheme.typography.bodySmall,
                color = GlassAccentBlue,
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(36.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close",
              tint = GlassTextMuted,
            )
          }
        }
      }

      // Step Contents
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        // Step Indicator Dots
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          listOf(
            ForgotPasswordStep.ENTER_EMAIL,
            ForgotPasswordStep.ENTER_OTP,
            ForgotPasswordStep.SET_NEW_PASSWORD,
            ForgotPasswordStep.SUCCESS,
          ).forEachIndexed { index, step ->
            val isActive = currentStep == step
            val isPassed = currentStep.ordinal > step.ordinal
            Box(
              modifier = Modifier
                .size(if (isActive) 12.dp else 8.dp)
                .clip(CircleShape)
                .background(
                  when {
                    isActive -> GlassAccentBlue
                    isPassed -> Color(0xFF10B981)
                    else -> GlassBorder
                  }
                )
            )
            if (index < 3) {
              Box(
                modifier = Modifier
                  .width(28.dp)
                  .height(2.dp)
                  .background(if (isPassed) Color(0xFF10B981) else GlassBorder)
              )
            }
          }
        }

        // Error message banner
        AnimatedVisibility(visible = errorMessage != null, enter = fadeIn(), exit = fadeOut()) {
          Card(
            colors = CardDefaults.cardColors(containerColor = Color(0x33EF4444)),
            border = BorderStroke(1.dp, Color(0x66EF4444)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Color(0xFFF87171),
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = errorMessage ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFCA5A5),
              )
            }
          }
        }

        // Info notice banner
        AnimatedVisibility(visible = infoNotice != null, enter = fadeIn(), exit = fadeOut()) {
          Card(
            colors = CardDefaults.cardColors(containerColor = Color(0x2238BDF8)),
            border = BorderStroke(1.dp, Color(0x4438BDF8)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = GlassAccentBlue,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = infoNotice ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFBAE6FD),
              )
            }
          }
        }

        // STEP 1: ENTER EMAIL
        if (currentStep == ForgotPasswordStep.ENTER_EMAIL) {
          Text(
            text = "Enter Your Registered Email",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GlassTextPrimary,
          )

          Text(
            text = "Please enter the email address linked to your CourseHub student account. We will verify it strictly against Firebase Firestore and dispatch a secure 6-digit OTP.",
            style = MaterialTheme.typography.bodyMedium,
            color = GlassTextSecondary,
            lineHeight = 20.sp,
          )

          OutlinedTextField(
            value = emailInput,
            onValueChange = {
              emailInput = it
              errorMessage = null
            },
            label = { Text("Registered Email Address") },
            placeholder = { Text("e.g. junaidallied6@gmail.com") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Email,
                contentDescription = null,
                tint = GlassAccentBlue,
              )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { handleSendOtp() }),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("forgot_password_email_field"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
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

          Button(
            onClick = handleSendOtp,
            enabled = !isLoading && emailInput.isNotBlank(),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("send_otp_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GlassPrimaryBlue,
              contentColor = Color.White,
            ),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text("Verifying with Firebase...")
            } else {
              Icon(
                imageVector = Icons.Default.Key,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Send 6-Digit OTP Code", fontWeight = FontWeight.Bold)
            }
          }
        }

        // STEP 2: ENTER OTP
        if (currentStep == ForgotPasswordStep.ENTER_OTP) {
          Text(
            text = "Enter Verification Code",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GlassTextPrimary,
          )

          Text(
            text = "Enter the 6-digit security code dispatched to ${maskEmail(emailInput)}. The code expires in 10 minutes.",
            style = MaterialTheme.typography.bodyMedium,
            color = GlassTextSecondary,
          )

          // Commercial Grade Test Helper Card (shows generated OTP for testing in emulator)
          if (!generatedOtpForTest.isNullOrBlank()) {
            Card(
              colors = CardDefaults.cardColors(containerColor = Color(0x2210B981)),
              border = BorderStroke(1.dp, Color(0x5510B981)),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Firebase OTP Recorded:",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF6EE7B7),
                  )
                  Text(
                    text = generatedOtpForTest ?: "",
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontFamily = FontFamily.Monospace,
                      letterSpacing = 4.sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                }

                Surface(
                  color = Color(0xFF10B981),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.clickable {
                    otpInput = generatedOtpForTest ?: ""
                    errorMessage = null
                  },
                ) {
                  Text(
                    text = "Auto-Fill",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }

          // OTP input field
          OutlinedTextField(
            value = otpInput,
            onValueChange = {
              if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                otpInput = it
                errorMessage = null
              }
            },
            label = { Text("6-Digit OTP") },
            placeholder = { Text("• • • • • •") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = GlassAccentBlue,
              )
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(
              fontFamily = FontFamily.Monospace,
              letterSpacing = 6.sp,
              textAlign = TextAlign.Center,
              fontWeight = FontWeight.Bold,
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { handleVerifyOtp() }),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("otp_code_field"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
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

          Button(
            onClick = handleVerifyOtp,
            enabled = !isLoading && otpInput.length == 6,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("verify_otp_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GlassPrimaryBlue,
              contentColor = Color.White,
            ),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text("Verifying Code...")
            } else {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Verify Code & Proceed", fontWeight = FontWeight.Bold)
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Resend Code",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
              color = GlassAccentBlue,
              modifier = Modifier
                .clickable { handleSendOtp() }
                .padding(vertical = 4.dp),
            )

            Text(
              text = "Change Email",
              style = MaterialTheme.typography.bodySmall,
              color = GlassTextMuted,
              modifier = Modifier
                .clickable {
                  currentStep = ForgotPasswordStep.ENTER_EMAIL
                  errorMessage = null
                  otpInput = ""
                }
                .padding(vertical = 4.dp),
            )
          }
        }

        // STEP 3: SET NEW PASSWORD
        if (currentStep == ForgotPasswordStep.SET_NEW_PASSWORD) {
          Text(
            text = "Create New Password",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GlassTextPrimary,
          )

          Text(
            text = "Identity confirmed for student account @$verifiedUsername ($emailInput). Enter and confirm your new password below.",
            style = MaterialTheme.typography.bodyMedium,
            color = GlassTextSecondary,
          )

          // New Password
          OutlinedTextField(
            value = newPasswordInput,
            onValueChange = {
              newPasswordInput = it
              errorMessage = null
            },
            label = { Text("New Password") },
            placeholder = { Text("At least 4 characters") },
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
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("new_password_field"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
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

          // Confirm New Password
          OutlinedTextField(
            value = confirmPasswordInput,
            onValueChange = {
              confirmPasswordInput = it
              errorMessage = null
            },
            label = { Text("Confirm New Password") },
            placeholder = { Text("Repeat new password") },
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
            keyboardActions = KeyboardActions(onDone = { handleResetPassword() }),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("confirm_new_password_field"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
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

          Button(
            onClick = handleResetPassword,
            enabled = !isLoading && newPasswordInput.isNotBlank() && confirmPasswordInput.isNotBlank(),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("submit_new_password_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GlassPrimaryBlue,
              contentColor = Color.White,
            ),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text("Updating Password in Firebase...")
            } else {
              Icon(
                imageVector = Icons.Default.LockReset,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Update Password in Firebase", fontWeight = FontWeight.Bold)
            }
          }
        }

        // STEP 4: SUCCESS
        if (currentStep == ForgotPasswordStep.SUCCESS) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Box(
              modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color(0x2210B981)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Success",
                tint = Color(0xFF10B981),
                modifier = Modifier.size(48.dp),
              )
            }

            Text(
              text = "Password Reset Complete!",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = GlassTextPrimary,
              textAlign = TextAlign.Center,
            )

            Text(
              text = "Your password has been securely updated in Firebase Firestore for user '@$verifiedUsername'. You can now sign in immediately with your new password.",
              style = MaterialTheme.typography.bodyMedium,
              color = GlassTextSecondary,
              textAlign = TextAlign.Center,
              lineHeight = 22.sp,
            )

            Button(
              onClick = {
                onPasswordResetSuccess(verifiedUsername)
                onDismiss()
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("back_to_sign_in_button"),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF10B981),
                contentColor = Color.White,
              ),
            ) {
              Text("Back to Sign In", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
          }
        }
      }
    }
  }
}
