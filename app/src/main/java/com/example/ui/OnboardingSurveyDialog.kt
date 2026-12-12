package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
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

data class FieldOption(
  val label: String,
  val iconEmoji: String,
  val categoryKey: String,
)

val POPULAR_FIELDS = listOf(
  FieldOption("AI & Machine Learning", "🤖", "Artificial Intelligence"),
  FieldOption("Mobile App Development", "📱", "Mobile Development"),
  FieldOption("Full-Stack Web Dev", "💻", "Web Development"),
  FieldOption("UI/UX & Design", "🎨", "Design & UX"),
  FieldOption("Cloud & DevOps", "☁️", "Cloud & DevOps"),
  FieldOption("Cybersecurity & Hacking", "🛡️", "Cybersecurity"),
  FieldOption("Data Science & Analytics", "📊", "Data Science"),
  FieldOption("Game Dev & 3D Engines", "🎮", "Game Development"),
  FieldOption("Blockchain & Web3", "🔗", "Blockchain"),
)

val POPULAR_EXPERIENCES = listOf(
  "Beginner (Just starting out)",
  "Student / Hobbyist",
  "Intermediate (Building projects)",
  "Advanced",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingSurveyDialog(
  initialInterests: List<String> = emptyList(),
  initialGrind: String = "",
  initialExperience: String = "",
  initialStep: Int = 1,
  availableCategories: List<String> = emptyList(),
  showAccountRecommendationNote: Boolean = false,
  onNavigateToLogin: (() -> Unit)? = null,
  onNavigateToCreateAccount: (() -> Unit)? = null,
  onDismiss: () -> Unit,
  onComplete: (interests: List<String>, grindField: String, experience: String) -> Unit,
) {
  var currentStep by remember(initialStep) { mutableStateOf(initialStep.coerceIn(1, 3)) } // 1: Interests, 2: Grind, 3: Experience

  // Step 1: Interests
  val selectedInterests = remember {
    mutableStateListOf<String>().apply {
      if (initialInterests.isNotEmpty()) addAll(initialInterests)
    }
  }
  var customInterestText by remember { mutableStateOf("") }
  var isCustomInterestActive by remember(availableCategories) { mutableStateOf(availableCategories.isEmpty()) }

  // Step 2: Grind Focus
  val focusOptions = remember(availableCategories, selectedInterests.size) {
    (selectedInterests.toList() + availableCategories)
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .distinct()
  }
  val isPresetGrind = remember(initialGrind, focusOptions) {
    initialGrind.isBlank() || focusOptions.any { it.equals(initialGrind, ignoreCase = true) }
  }
  var selectedGrind by remember { mutableStateOf(if (isPresetGrind) initialGrind else "") }
  var customGrindText by remember { mutableStateOf(if (isPresetGrind) "" else initialGrind) }
  var isCustomGrindActive by remember { mutableStateOf(!isPresetGrind) }

  // Step 3: Experience
  var selectedExperience by remember { mutableStateOf(initialExperience) }
  var customExperienceText by remember { mutableStateOf("") }
  var isCustomExperienceActive by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .padding(vertical = 24.dp)
        .testTag("onboarding_survey_dialog"),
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
                  Brush.linearGradient(listOf(GlassPrimaryBlue, GlassIndigoOrb))
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Flare,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Personalize Your Learning",
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = GlassTextPrimary,
                  fontSize = 18.sp,
                ),
              )
              Text(
                text = "Step $currentStep of 3 • Optional",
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

        Spacer(modifier = Modifier.height(14.dp))

        // Progress bar
        LinearProgressIndicator(
          progress = { currentStep / 3f },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp)),
          color = GlassAccentBlue,
          trackColor = GlassSurfaceHighlight,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Step Content Animated
        AnimatedContent(
          targetState = currentStep,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "survey_step_transition",
        ) { step ->
          when (step) {
            1 -> {
              // STEP 1: Fields of Interest
              Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = "Which field(s) are you interested in? (Optional)",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = GlassTextPrimary,
                    fontSize = 16.sp,
                  ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Select any that spark your passion, or skip to browse all available topics.",
                  style = MaterialTheme.typography.bodySmall.copy(color = GlassTextSecondary),
                )
                Spacer(modifier = Modifier.height(14.dp))

                val step1Topics = remember(availableCategories, selectedInterests.size) {
                  (availableCategories + selectedInterests.toList())
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                }
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  step1Topics.forEach { topicLabel ->
                    val isSelected = selectedInterests.contains(topicLabel)
                    FilterChip(
                      selected = isSelected,
                      onClick = {
                        if (isSelected) {
                          selectedInterests.remove(topicLabel)
                        } else {
                          selectedInterests.add(topicLabel)
                        }
                      },
                      label = {
                        Text(topicLabel)
                      },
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
                      shape = RoundedCornerShape(12.dp),
                    )
                  }

                  // "Other" Custom Chip
                  FilterChip(
                    selected = isCustomInterestActive,
                    onClick = {
                      isCustomInterestActive = !isCustomInterestActive
                    },
                    label = {
                      Text("Custom Topic")
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = GlassIndigoOrb.copy(alpha = 0.3f),
                      selectedLabelColor = Color.White,
                      containerColor = GlassSurface,
                      labelColor = GlassTextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      enabled = true,
                      selected = isCustomInterestActive,
                      borderColor = if (isCustomInterestActive) GlassIndigoOrb else GlassBorder,
                    ),
                    shape = RoundedCornerShape(12.dp),
                  )
                }

                AnimatedVisibility(visible = isCustomInterestActive) {
                  Column(modifier = Modifier.padding(top = 12.dp)) {
                    OutlinedTextField(
                      value = customInterestText,
                      onValueChange = { customInterestText = it },
                      label = { Text("Specify your custom field / niche") },
                      placeholder = { Text("e.g. Embedded Rust, Quantum Computing, Robotics") },
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_custom_interest_input"),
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
                  }
                }
              }
            }

            2 -> {
              // STEP 2: Grind Focus
              Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = "Choose a focus track (Optional)",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = GlassTextPrimary,
                    fontSize = 16.sp,
                  ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Optionally highlight one field, or keep \"No Specific Focus\" to browse all topics freely.",
                  style = MaterialTheme.typography.bodySmall.copy(color = GlassTextSecondary),
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Build candidate options from Step 1 selections and live catalog categories
                val candidates = focusOptions

                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  val isNoFocusSelected = selectedGrind.isBlank() && !isCustomGrindActive
                  Card(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .clickable {
                        selectedGrind = ""
                        isCustomGrindActive = false
                        customGrindText = ""
                      }
                      .testTag("survey_no_focus_option"),
                    colors = CardDefaults.cardColors(
                      containerColor = if (isNoFocusSelected) GlassPrimaryBlue.copy(alpha = 0.22f) else GlassSurface,
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                      1.dp,
                      if (isNoFocusSelected) GlassAccentBlue else GlassBorder,
                    ),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Default.School,
                          contentDescription = null,
                          tint = if (isNoFocusSelected) GlassAccentBlue else GlassTextMuted,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                          text = "No Specific Focus (Show All Topics)",
                          style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isNoFocusSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isNoFocusSelected) Color.White else GlassTextPrimary,
                          ),
                        )
                      }
                      if (isNoFocusSelected) {
                        Icon(
                          imageVector = Icons.Default.CheckCircle,
                          contentDescription = "Selected",
                          tint = GlassAccentBlue,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                  }

                  candidates.forEach { fieldName ->
                    val isSelected = selectedGrind == fieldName && !isCustomGrindActive
                    Card(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                          if (isSelected) {
                            selectedGrind = ""
                          } else {
                            selectedGrind = fieldName
                            isCustomGrindActive = false
                          }
                        },
                      colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) GlassPrimaryBlue.copy(alpha = 0.22f) else GlassSurface,
                      ),
                      border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isSelected) GlassAccentBlue else GlassBorder,
                      ),
                      shape = RoundedCornerShape(14.dp),
                    ) {
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          Icon(
                            imageVector = Icons.Default.RocketLaunch,
                            contentDescription = null,
                            tint = if (isSelected) GlassAccentBlue else GlassTextMuted,
                            modifier = Modifier.size(18.dp),
                          )
                          Spacer(modifier = Modifier.width(10.dp))
                          Text(
                            text = fieldName,
                            style = MaterialTheme.typography.bodyMedium.copy(
                              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                              color = if (isSelected) Color.White else GlassTextPrimary,
                            ),
                          )
                        }
                        if (isSelected) {
                          Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Selected",
                            tint = GlassAccentBlue,
                            modifier = Modifier.size(20.dp),
                          )
                        }
                      }
                    }
                  }

                  // "Other / Custom Grind" option
                  val isOtherSelected = isCustomGrindActive
                  Card(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .clickable {
                        isCustomGrindActive = true
                        selectedGrind = ""
                      },
                    colors = CardDefaults.cardColors(
                      containerColor = if (isOtherSelected) GlassIndigoOrb.copy(alpha = 0.25f) else GlassSurface,
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                      1.dp,
                      if (isOtherSelected) GlassIndigoOrb else GlassBorder,
                    ),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Default.Edit,
                          contentDescription = null,
                          tint = if (isOtherSelected) GlassIndigoOrb else GlassTextMuted,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                          text = "Other / Custom Grind Focus",
                          style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isOtherSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isOtherSelected) Color.White else GlassTextPrimary,
                          ),
                        )
                      }
                      if (isOtherSelected) {
                        Icon(
                          imageVector = Icons.Default.CheckCircle,
                          contentDescription = "Selected",
                          tint = GlassIndigoOrb,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                  }

                  AnimatedVisibility(visible = isCustomGrindActive) {
                    OutlinedTextField(
                      value = customGrindText,
                      onValueChange = { customGrindText = it },
                      label = { Text("What specifically are you grinding?") },
                      placeholder = { Text("e.g. Competitive Programming, LLM Fine-Tuning") },
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("survey_custom_grind_input"),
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
                  }
                }
              }
            }

            3 -> {
              // STEP 3: Past Experiences
              Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = "What past experience do you have? (Optional)",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = GlassTextPrimary,
                    fontSize = 16.sp,
                  ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Optionally share your background, or skip directly to explore all courses.",
                  style = MaterialTheme.typography.bodySmall.copy(color = GlassTextSecondary),
                )
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  POPULAR_EXPERIENCES.forEach { exp ->
                    val isSelected = selectedExperience == exp && !isCustomExperienceActive
                    Card(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                          if (isSelected) {
                            selectedExperience = ""
                          } else {
                            selectedExperience = exp
                            isCustomExperienceActive = false
                          }
                        },
                      colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) GlassEmeraldOrb.copy(alpha = 0.22f) else GlassSurface,
                      ),
                      border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isSelected) GlassEmeraldOrb else GlassBorder,
                      ),
                      shape = RoundedCornerShape(14.dp),
                    ) {
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = exp,
                          style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else GlassTextPrimary,
                          ),
                          modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                          Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Selected",
                            tint = GlassEmeraldOrb,
                            modifier = Modifier.size(20.dp),
                          )
                        }
                      }
                    }
                  }

                  // "Other" Experience
                  val isOtherExpSelected = isCustomExperienceActive
                  Card(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .clickable {
                        isCustomExperienceActive = true
                        selectedExperience = ""
                      },
                    colors = CardDefaults.cardColors(
                      containerColor = if (isOtherExpSelected) GlassIndigoOrb.copy(alpha = 0.25f) else GlassSurface,
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                      1.dp,
                      if (isOtherExpSelected) GlassIndigoOrb else GlassBorder,
                    ),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "✏️ Other (Describe your unique background)",
                        style = MaterialTheme.typography.bodyMedium.copy(
                          fontWeight = if (isOtherExpSelected) FontWeight.Bold else FontWeight.Normal,
                          color = if (isOtherExpSelected) Color.White else GlassTextPrimary,
                        ),
                        modifier = Modifier.weight(1f),
                      )
                      if (isOtherExpSelected) {
                        Icon(
                          imageVector = Icons.Default.CheckCircle,
                          contentDescription = "Selected",
                          tint = GlassIndigoOrb,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                  }

                  AnimatedVisibility(visible = isCustomExperienceActive) {
                    OutlinedTextField(
                      value = customExperienceText,
                      onValueChange = { customExperienceText = it },
                      label = { Text("Describe your previous technical background") },
                      placeholder = { Text("e.g. Switched from Physics/Math, 2 years Python data analysis") },
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("survey_custom_experience_input"),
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
                  }
                }
              }
            }
          }
        }

        if (showAccountRecommendationNote) {
          Spacer(modifier = Modifier.height(16.dp))
          val notePrefix = stringResource(R.string.personalization_account_note_prefix)
          val noteLogin = stringResource(R.string.personalization_account_note_login)
          val noteMiddle = stringResource(R.string.personalization_account_note_middle)
          val noteSignup = stringResource(R.string.personalization_account_note_signup)
          val noteSuffix = stringResource(R.string.personalization_account_note_suffix)

          val linkStyles = TextLinkStyles(
            style = SpanStyle(
              color = GlassAccentBlue,
              fontWeight = FontWeight.Bold,
              textDecoration = TextDecoration.Underline,
            ),
          )

          val annotatedNote = buildAnnotatedString {
            append(notePrefix)
            withLink(
              LinkAnnotation.Clickable(
                tag = "login_link",
                styles = linkStyles,
                linkInteractionListener = {
                  onNavigateToLogin?.invoke()
                },
              ),
            ) {
              append(noteLogin)
            }
            append(noteMiddle)
            withLink(
              LinkAnnotation.Clickable(
                tag = "create_account_link",
                styles = linkStyles,
                linkInteractionListener = {
                  onNavigateToCreateAccount?.invoke()
                },
              ),
            ) {
              append(noteSignup)
            }
            append(noteSuffix)
          }

          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("personalization_account_note_card"),
            color = GlassPrimaryBlue.copy(alpha = 0.14f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GlassAccentBlue.copy(alpha = 0.4f)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Account recommendation",
                tint = GlassAccentBlue,
                modifier = Modifier
                  .padding(top = 2.dp)
                  .size(18.dp),
              )
              Text(
                text = annotatedNote,
                style = MaterialTheme.typography.bodySmall.copy(
                  color = GlassTextSecondary,
                  lineHeight = 18.sp,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("personalization_account_note_text"),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Navigation Footer Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (currentStep > 1) {
            OutlinedButton(
              onClick = { currentStep -= 1 },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = GlassTextSecondary),
              border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Back")
            }
          } else {
            OutlinedButton(
              onClick = { onComplete(emptyList(), "", "") },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = GlassTextSecondary),
              border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
              modifier = Modifier.testTag("survey_skip_optional_button"),
            ) {
              Text("Skip (Optional)")
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (currentStep > 1) {
              OutlinedButton(
                onClick = { onComplete(emptyList(), "", "") },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GlassTextSecondary),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.testTag("survey_skip_optional_button"),
              ) {
                Text("Skip")
              }
            }

            val saveCurrentFocusAndPreferences = {
              val finalInterests = selectedInterests.toMutableList()
              if (isCustomInterestActive && customInterestText.isNotBlank() && !finalInterests.contains(customInterestText.trim())) {
                finalInterests.add(customInterestText.trim())
              }

              val finalGrind = if (isCustomGrindActive && customGrindText.isNotBlank()) {
                customGrindText.trim()
              } else {
                selectedGrind.trim()
              }

              val finalExperience = if (isCustomExperienceActive && customExperienceText.isNotBlank()) {
                customExperienceText.trim()
              } else {
                selectedExperience.trim()
              }

              onComplete(finalInterests, finalGrind, finalExperience)
            }

            if (currentStep == 2 && initialStep == 2) {
              Button(
                onClick = saveCurrentFocusAndPreferences,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = GlassEmeraldOrb,
                  contentColor = Color.White,
                ),
                modifier = Modifier.testTag("survey_save_focus_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = "Save Focus",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Focus", fontWeight = FontWeight.Bold)
              }
            } else if (currentStep < 3) {
              Button(
                onClick = {
                  // If on step 1, add custom text if typed
                  if (currentStep == 1 && isCustomInterestActive && customInterestText.isNotBlank()) {
                    if (!selectedInterests.contains(customInterestText.trim())) {
                      selectedInterests.add(customInterestText.trim())
                    }
                  }
                  currentStep += 1
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = GlassAccentBlue,
                  contentColor = Color.White,
                ),
                modifier = Modifier.testTag("survey_next_button"),
              ) {
                Text("Next")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = "Next",
                  modifier = Modifier.size(16.dp),
                )
              }
            } else {
              // Final Step - Save Optional Preferences without forcing defaults
              Button(
                onClick = saveCurrentFocusAndPreferences,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = GlassEmeraldOrb,
                  contentColor = Color.White,
                ),
                modifier = Modifier.testTag("survey_complete_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = "Finish",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Preferences", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}
