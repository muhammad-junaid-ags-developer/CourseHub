package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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

/**
 * Dialog enabling a student to link and verify their actual email address using
 * Brevo OTP delivery, securing their account against deletion/uninstallation.
 */
@Composable
fun EmailVerificationDialog(
  username: String,
  initialEmail: String = "",
  courseDao: CourseDao,
  onDismiss: () -> Unit,
  onVerified: (String) -> Unit,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  var cleanInitial = initialEmail.trim()
  if (cleanInitial.endsWith("@coursehub.edu", ignoreCase = true)) {
    cleanInitial = ""
  }

  var emailInput by remember { mutableStateOf(cleanInitial) }
  var otpInput by remember { mutableStateOf("") }
  var isCodeSent by remember { mutableStateOf(false) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  val sendOtpCode = {
    val targetEmail = emailInput.trim()
    if (targetEmail.isBlank() || !targetEmail.contains("@") || targetEmail.endsWith("@coursehub.edu")) {
      errorMessage = "Please enter a valid personal or work email address."
    } else {
      errorMessage = null
      isLoading = true
      coroutineScope.launch {
        val result = FirebaseFirestoreService.requestEmailVerificationOtp(targetEmail, username)
        isLoading = false
        when (result) {
          is FirebaseFirestoreService.OtpSendResult.Success -> {
            isCodeSent = true
            statusMessage = "6-digit code sent to $targetEmail. Check your inbox or spam folder."
          }
          is FirebaseFirestoreService.OtpSendResult.UserNotFound -> {
            errorMessage = "User not found."
          }
          is FirebaseFirestoreService.OtpSendResult.Error -> {
            errorMessage = result.message
          }
        }
      }
    }
  }

  val verifyOtpCode = {
    val targetEmail = emailInput.trim()
    val code = otpInput.trim()
    if (code.length != 6) {
      errorMessage = "Please enter the complete 6-digit verification code."
    } else {
      errorMessage = null
      isLoading = true
      coroutineScope.launch {
        val result = FirebaseFirestoreService.verifyEmailVerificationOtp(targetEmail, code, username, courseDao)
        isLoading = false
        when (result) {
          is FirebaseFirestoreService.OtpVerifyResult.Success -> {
            Toast.makeText(context, "Email verified successfully!", Toast.LENGTH_SHORT).show()
            onVerified(targetEmail)
          }
          is FirebaseFirestoreService.OtpVerifyResult.InvalidCode -> {
            errorMessage = "Invalid verification code. ${result.attemptsRemaining} attempts remaining."
          }
          is FirebaseFirestoreService.OtpVerifyResult.Expired -> {
            errorMessage = "Verification code expired. Please request a new one."
          }
          is FirebaseFirestoreService.OtpVerifyResult.MaxAttemptsExceeded -> {
            errorMessage = "Maximum attempts exceeded. Please request a new code."
          }
          is FirebaseFirestoreService.OtpVerifyResult.Error -> {
            errorMessage = result.message
          }
        }
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      if (!isCodeSent) {
        Button(
          onClick = { sendOtpCode() },
          enabled = !isLoading && emailInput.isNotBlank(),
          colors = ButtonDefaults.buttonColors(containerColor = GlassPrimaryBlue),
          modifier = Modifier.testTag("send_email_otp_btn"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Text("Send Verification Code")
          }
        }
      } else {
        Button(
          onClick = { verifyOtpCode() },
          enabled = !isLoading && otpInput.length == 6,
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
          modifier = Modifier.testTag("confirm_email_otp_btn"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Text("Verify & Link Email")
          }
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = GlassTextMuted)
      }
    },
    icon = {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6)))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isCodeSent) Icons.Default.MarkEmailRead else Icons.Default.Email,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(26.dp),
        )
      }
    },
    title = {
      Text(
        text = if (!isCodeSent) "Verify Your Email Address" else "Enter 6-Digit Code",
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
          text = if (!isCodeSent) {
            "Link a real email to '@$username' to protect your enrolled courses and prevent account loss if the app is uninstalled. Unverified accounts are disabled after 30 days."
          } else {
            "We dispatched a 6-digit confirmation code via Brevo to '${emailInput.trim()}'. Please enter it below:"
          },
          style = MaterialTheme.typography.bodySmall,
          color = GlassTextSecondary,
        )

        if (!isCodeSent) {
          OutlinedTextField(
            value = emailInput,
            onValueChange = {
              emailInput = it
              errorMessage = null
            },
            label = { Text("Your Real Email") },
            placeholder = { Text("e.g. name@gmail.com") },
            leadingIcon = {
              Icon(imageVector = Icons.Default.Email, contentDescription = null, tint = GlassAccentBlue)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth().testTag("verify_email_input"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurfaceDark,
              unfocusedContainerColor = GlassSurfaceDark,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )
        } else {
          OutlinedTextField(
            value = otpInput,
            onValueChange = {
              if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                otpInput = it
                errorMessage = null
              }
            },
            label = { Text("6-Digit OTP Code") },
            placeholder = { Text("123456") },
            leadingIcon = {
              Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = GlassAccentBlue)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("verify_otp_input"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassSurfaceDark,
              unfocusedContainerColor = GlassSurfaceDark,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
            ),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = {
                isCodeSent = false
                otpInput = ""
                errorMessage = null
              },
            ) {
              Text("Change Email", fontSize = 12.sp, color = GlassAccentBlue)
            }

            TextButton(
              onClick = { sendOtpCode() },
              enabled = !isLoading,
            ) {
              Text("Resend Code", fontSize = 12.sp, color = GlassAccentBlue)
            }
          }
        }

        if (statusMessage != null) {
          Text(
            text = statusMessage.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF34D399),
          )
        }

        if (errorMessage != null) {
          Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFF87171),
          )
        }
      }
    },
    containerColor = GlassSurface,
    shape = RoundedCornerShape(20.dp),
  )
}

/**
 * Modal shown when an account has been disabled after the 30-day grace period
 * without an email, instructing the user to contact support at junaidallied6@gmail.com.
 */
@Composable
fun AccountDisabledDialog(
  username: String,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val supportEmail = "junaidallied6@gmail.com"

  val contactSupport = {
    try {
      val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$supportEmail")
        putExtra(Intent.EXTRA_SUBJECT, "CourseHub Account Reactivation Request - @$username")
        putExtra(
          Intent.EXTRA_TEXT,
          "Hello CourseHub Support,\n\nMy account (@$username) was disabled because no verified email was linked within the 30-day grace period. I would like to link my email address and reactivate my account.\n\nThank you,\n$username",
        )
      }
      context.startActivity(intent)
    } catch (e: Exception) {
      Toast.makeText(context, "Support contact: $supportEmail", Toast.LENGTH_LONG).show()
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      Button(
        onClick = contactSupport,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
        modifier = Modifier.testTag("contact_support_btn"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
          Text("Contact Support")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = GlassTextMuted)
      }
    },
    icon = {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(Color(0x33EF4444))
          .border(BorderStroke(1.dp, Color(0x66EF4444)), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Warning,
          contentDescription = null,
          tint = Color(0xFFEF4444),
          modifier = Modifier.size(28.dp),
        )
      }
    },
    title = {
      Text(
        text = "Account Disabled",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color(0xFFFCA5A5),
        textAlign = TextAlign.Center,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "The account '@$username' has been disabled because a verified email address was not linked within the 30-day grace period.",
          style = MaterialTheme.typography.bodyMedium,
          color = GlassTextPrimary,
        )
        Text(
          text = "To protect student safety and restore your access, please contact support at $supportEmail.",
          style = MaterialTheme.typography.bodySmall,
          color = GlassTextSecondary,
        )
        Surface(
          color = GlassSurfaceDark,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, GlassBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.Email, contentDescription = null, tint = GlassAccentBlue, modifier = Modifier.size(16.dp))
            Text(
              text = supportEmail,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Bold,
              color = GlassAccentBlue,
            )
          }
        }
      }
    },
    containerColor = GlassSurface,
    shape = RoundedCornerShape(20.dp),
  )
}
