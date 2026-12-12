package com.example.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CourseRequestEntity
import com.example.ui.theme.GlassAccentBlue
import com.example.ui.theme.GlassAmber
import com.example.ui.theme.GlassBackground
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassEmeraldOrb
import com.example.ui.theme.GlassIndigoOrb
import com.example.ui.theme.GlassPrimaryBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassSurfaceHighlight
import com.example.ui.theme.GlassTextMuted
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CourseRequestDialog(
  username: String,
  userId: String,
  userEmail: String,
  existingRequest: CourseRequestEntity?,
  onDismiss: () -> Unit,
  onSubmit: (title: String, description: String, level: String) -> Unit,
  onDeleteExisting: (String) -> Unit,
) {
  var isEditingExisting by remember { mutableStateOf(false) }

  var requestedTitle by remember {
    mutableStateOf(existingRequest?.requestedTitle ?: "")
  }
  var requestedDetails by remember {
    mutableStateOf(existingRequest?.details ?: "")
  }
  var preferredLevel by remember {
    mutableStateOf(existingRequest?.preferredLevel ?: "All Levels")
  }

  var isSubmitting by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val levels = listOf("Beginner", "Intermediate", "Advanced", "All Levels")

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .padding(vertical = 24.dp)
        .testTag("course_request_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = GlassSurfaceDark,
      tonalElevation = 12.dp,
      border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
          .verticalScroll(rememberScrollState()),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(listOf(GlassAmber, GlassIndigoOrb))
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Lightbulb,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Request a Course",
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = GlassTextPrimary,
                  fontSize = 18.sp,
                ),
              )
              Text(
                text = "Shape the CourseHub Catalog",
                style = MaterialTheme.typography.bodySmall.copy(color = GlassAccentBlue),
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

        Spacer(modifier = Modifier.height(16.dp))

        // Check if user has an existing request and NOT in editing mode
        if (existingRequest != null && !isEditingExisting) {
          // ACTIVE REQUEST CARD (1-request limit enforcement)
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = GlassSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassAccentBlue.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Your Active Request (Limit: 1)",
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = GlassAccentBlue,
                  ),
                )

                val statusColor = when (existingRequest.status) {
                  "Approved" -> GlassEmeraldOrb
                  "In Production" -> GlassPrimaryBlue
                  "Declined" -> Color(0xFFFF5252)
                  else -> GlassAmber
                }

                Surface(
                  shape = RoundedCornerShape(20.dp),
                  color = statusColor.copy(alpha = 0.2f),
                  border = androidx.compose.foundation.BorderStroke(1.dp, statusColor),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = when (existingRequest.status) {
                        "Approved" -> Icons.Default.CheckCircle
                        "In Production" -> Icons.Default.HourglassTop
                        else -> Icons.Default.HourglassTop
                      },
                      contentDescription = null,
                      tint = statusColor,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = existingRequest.status,
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                      ),
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = existingRequest.requestedTitle,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = GlassTextPrimary,
                  fontSize = 17.sp,
                ),
              )

              Spacer(modifier = Modifier.height(6.dp))

              Text(
                text = existingRequest.details,
                style = MaterialTheme.typography.bodyMedium.copy(
                  color = GlassTextSecondary,
                  lineHeight = 20.sp,
                ),
              )

              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Level: ${existingRequest.preferredLevel}",
                  style = MaterialTheme.typography.bodySmall.copy(color = GlassTextMuted),
                )

                val formattedDate = remember(existingRequest.createdAt) {
                  try {
                    SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(existingRequest.createdAt))
                  } catch (e: Exception) {
                    ""
                  }
                }
                Text(
                  text = "Submitted $formattedDate",
                  style = MaterialTheme.typography.bodySmall.copy(color = GlassTextMuted),
                )
              }

              if (existingRequest.adminNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = GlassSurfaceHighlight,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                      text = "Admin Response:",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = GlassEmeraldOrb,
                      ),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = existingRequest.adminNotes,
                      style = MaterialTheme.typography.bodySmall.copy(color = GlassTextPrimary),
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(16.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    onDeleteExisting(existingRequest.id)
                    onDismiss()
                  },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252)),
                  border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f)),
                ) {
                  Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete",
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Cancel Request", fontSize = 13.sp)
                }

                Button(
                  onClick = { isEditingExisting = true },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = GlassPrimaryBlue,
                    contentColor = Color.White,
                  ),
                ) {
                  Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit",
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Edit Details", fontSize = 13.sp)
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Information Note
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = GlassSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = GlassAmber,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Each account can have 1 active course request at a time. If you wish to request another topic, please edit or cancel your current request.",
                style = MaterialTheme.typography.bodySmall.copy(color = GlassTextSecondary),
              )
            }
          }
        } else {
          // NEW REQUEST / EDIT FORM
          // Explanatory Banner
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = GlassSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = GlassAccentBlue,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "Can't find a course on the specific framework, stack, or problem you want to solve? Tell us what you want to learn! (Limit: 1 request per account)",
                style = MaterialTheme.typography.bodySmall.copy(color = GlassTextSecondary),
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Title Field
          OutlinedTextField(
            value = requestedTitle,
            onValueChange = {
              requestedTitle = it
              validationError = null
            },
            label = { Text("Course Topic / Title *") },
            placeholder = { Text("e.g. Mastering Rust for High-Throughput Microservices") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("course_request_title_input"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedLabelColor = GlassAccentBlue,
              unfocusedLabelColor = GlassTextSecondary,
            ),
            singleLine = true,
          )

          Spacer(modifier = Modifier.height(14.dp))

          // Open-ended Description
          OutlinedTextField(
            value = requestedDetails,
            onValueChange = {
              requestedDetails = it
              validationError = null
            },
            label = { Text("Description & Topics To Cover *") },
            placeholder = {
              Text("Feel free to type whatever you want! List libraries, hands-on projects, challenges, or depth you'd love to see...")
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp)
              .testTag("course_request_details_input"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = GlassTextPrimary,
              unfocusedTextColor = GlassTextPrimary,
              focusedBorderColor = GlassAccentBlue,
              unfocusedBorderColor = GlassBorder,
              focusedLabelColor = GlassAccentBlue,
              unfocusedLabelColor = GlassTextSecondary,
            ),
            maxLines = 6,
          )

          Spacer(modifier = Modifier.height(14.dp))

          // Preferred Difficulty Level
          Text(
            text = "Preferred Difficulty Level",
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.Bold,
              color = GlassTextSecondary,
            ),
          )
          Spacer(modifier = Modifier.height(6.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            levels.forEach { level ->
              val isSelected = preferredLevel == level
              FilterChip(
                selected = isSelected,
                onClick = { preferredLevel = level },
                label = { Text(level, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = GlassPrimaryBlue.copy(alpha = 0.25f),
                  selectedLabelColor = Color.White,
                  containerColor = GlassSurface,
                  labelColor = GlassTextSecondary,
                ),
                border = FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = isSelected,
                  borderColor = if (isSelected) GlassAccentBlue else GlassBorder,
                ),
                shape = RoundedCornerShape(10.dp),
              )
            }
          }

          if (validationError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = validationError ?: "",
              color = Color(0xFFFF5252),
              style = MaterialTheme.typography.bodySmall,
            )
          }

          Spacer(modifier = Modifier.height(20.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (isEditingExisting) {
              OutlinedButton(
                onClick = { isEditingExisting = false },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GlassTextSecondary),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
              ) {
                Text("Cancel")
              }
            }

            Button(
              onClick = {
                if (requestedTitle.trim().length < 3) {
                  validationError = "Please enter a descriptive course title."
                  return@Button
                }
                if (requestedDetails.trim().length < 10) {
                  validationError = "Please explain what topics or projects you'd like covered (min 10 characters)."
                  return@Button
                }
                isSubmitting = true
                onSubmit(requestedTitle.trim(), requestedDetails.trim(), preferredLevel)
              },
              modifier = Modifier
                .weight(1f)
                .testTag("course_request_submit_button"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = GlassAccentBlue,
                contentColor = Color.White,
              ),
              enabled = !isSubmitting,
            ) {
              if (isSubmitting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  color = Color.White,
                  strokeWidth = 2.dp,
                )
              } else {
                Icon(
                  imageVector = Icons.Default.Send,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isEditingExisting) "Update Request" else "Submit Course Request",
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
