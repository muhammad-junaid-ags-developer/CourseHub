package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.CourseEntity
import com.example.data.GuestPersonalizationPreferences
import com.example.data.SessionManager
import com.example.data.UserEntity
import com.example.data.UserSession
import com.example.ui.LandingScreen
import com.example.ui.OnboardingSurveyDialog
import com.example.ui.theme.MyApplicationTheme
import com.example.util.CourseRecommendationHelper
import com.example.util.GoogleAuthHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersonalizationFlowTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var db: AppDatabase

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("coursehub_user_session_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("coursehub_device_onboarding_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun freshInstallFlagSurvivesSignOut() {
    val sessionManager = SessionManager(context)
    assertFalse("Fresh install must start unhandled", sessionManager.hasHandledFreshInstallPersonalization())

    sessionManager.saveGuestPreferences(
      interests = "AI & Machine Learning, Mobile App Development",
      grindField = "Mobile App Development",
      experienceLevel = "Beginner",
    )
    assertTrue("Completing guest setup marks fresh-install handled", sessionManager.hasHandledFreshInstallPersonalization())

    val session = UserSession(
      username = "student1",
      email = "student1@example.com",
      hasCompletedOnboarding = true,
      interests = "Mobile App Development",
      grindField = "Mobile App Development",
    )
    sessionManager.saveSession(session)
    sessionManager.clearSession()

    assertTrue(
      "Signing out must NOT reset fresh-install personalization flag",
      sessionManager.hasHandledFreshInstallPersonalization(),
    )
  }

  @Test
  fun googleSignInReconciliationPreservesExistingAccountPreferences() {
    val existingAccount = UserEntity(
      username = "Ali",
      passwordHash = "GOOGLE_AUTH_TOKEN",
      userId = "CH-G-12345",
      email = "ali@gmail.com",
      interests = "AI & Machine Learning, Cloud & DevOps",
      grindField = "AI & Machine Learning",
      experienceLevel = "Intermediate (2-4 years building projects)",
      hasCompletedOnboarding = true,
      createdAt = 1_700_000_000_000L,
    )

    val freshGoogleEntity = UserEntity(
      username = "Ali",
      passwordHash = "GOOGLE_AUTH_TOKEN",
      userId = "CH-G-12345",
      email = "ali@gmail.com",
      hasCompletedOnboarding = false,
    )
    val freshGoogleSession = UserSession(
      username = "Ali",
      email = "ali@gmail.com",
      userId = "CH-G-12345",
      hasCompletedOnboarding = false,
    )

    val (mergedEntity, mergedSession) = GoogleAuthHelper.reconcileUserPreferences(
      baseEntity = freshGoogleEntity,
      baseSession = freshGoogleSession,
      existingUser = existingAccount,
      guestPrefs = GuestPersonalizationPreferences(),
    )

    assertTrue(mergedEntity.hasCompletedOnboarding)
    assertTrue(mergedSession.hasCompletedOnboarding)
    assertEquals("AI & Machine Learning", mergedEntity.grindField)
    assertEquals("AI & Machine Learning", mergedSession.grindField)
    assertEquals("AI & Machine Learning, Cloud & DevOps", mergedSession.interests)
    assertEquals(1_700_000_000_000L, mergedEntity.createdAt)
  }

  @Test
  fun googleSignInCarriesOverGuestPrefsForBrandNewAccount() {
    val freshGoogleEntity = UserEntity(
      username = "NewUser",
      passwordHash = "GOOGLE_AUTH_TOKEN",
      userId = "CH-G-99999",
      email = "newuser@gmail.com",
    )
    val freshGoogleSession = UserSession(
      username = "NewUser",
      email = "newuser@gmail.com",
      userId = "CH-G-99999",
    )
    val guestPrefs = GuestPersonalizationPreferences(
      interests = "UI/UX & Design",
      grindField = "UI/UX & Design",
      experienceLevel = "Complete Beginner",
      hasConfigured = true,
    )

    val (mergedEntity, mergedSession) = GoogleAuthHelper.reconcileUserPreferences(
      baseEntity = freshGoogleEntity,
      baseSession = freshGoogleSession,
      existingUser = null,
      guestPrefs = guestPrefs,
    )

    assertTrue(mergedEntity.hasCompletedOnboarding)
    assertTrue(mergedSession.hasCompletedOnboarding)
    assertEquals("UI/UX & Design", mergedSession.grindField)
    assertEquals("Complete Beginner", mergedSession.experienceLevel)
  }

  @Test
  fun courseRecommendationHelperMatchesCategoryKeysAndAvoidsSubstringFalsePositives() {
    val androidCourse = CourseEntity(
      id = "android_1",
      title = "Android Jetpack Compose Mastery",
      category = "Mobile Development",
      subtitle = "Build modern Android apps",
      description = "Learn Kotlin and Jetpack Compose.",
      instructor = "Junaid",
      duration = "8 weeks",
      level = "Beginner",
      price = "$49",
      rating = 4.9,
      reviewCount = 12,
      enrolledStudents = "500",
      colorHex = 0xFF3B82F6,
      drawableName = "mobile",
    )
    val softSkillsCourse = CourseEntity(
      id = "soft_1",
      title = "Corporate Training & Presentation Skills",
      category = "Leadership",
      subtitle = "Speak confidently",
      description = "Maintain strong executive communication.",
      instructor = "Sarah",
      duration = "4 weeks",
      level = "All Levels",
      price = "$29",
      rating = 4.7,
      reviewCount = 8,
      enrolledStudents = "200",
      colorHex = 0xFF10B981,
      drawableName = "lead",
    )
    val aiCourse = CourseEntity(
      id = "ai_1",
      title = "Applied Deep Learning",
      category = "Artificial Intelligence",
      subtitle = "Neural nets & transformers",
      description = "Train production ML systems.",
      instructor = "Junaid",
      duration = "10 weeks",
      level = "Intermediate",
      price = "$79",
      rating = 5.0,
      reviewCount = 20,
      enrolledStudents = "1.1k",
      colorHex = 0xFF8B5CF6,
      drawableName = "ai",
    )

    val mobileMatches = CourseRecommendationHelper.recommendCourses(
      courses = listOf(androidCourse, softSkillsCourse, aiCourse),
      interests = listOf("Mobile App Development"),
      grindField = "Mobile App Development",
    )
    assertEquals(listOf("android_1"), mobileMatches.map { it.id })

    val aiMatches = CourseRecommendationHelper.recommendCourses(
      courses = listOf(androidCourse, softSkillsCourse, aiCourse),
      interests = listOf("AI & Machine Learning"),
      grindField = "AI & Machine Learning",
    )
    // "training" and "maintain" must NOT falsely match short token "ai"
    assertEquals(listOf("ai_1"), aiMatches.map { it.id })
  }

  @Test
  fun landingScreenShowsPopupOnceOnFreshInstallAndHidesForLoggedInAccount() {
    runBlocking {
      db.courseDao().insertCourse(
        CourseEntity(
          id = "c_mobile",
          title = "Kotlin & Compose",
          category = "Mobile Development",
          subtitle = "Build Android apps",
          description = "Hands-on mobile engineering.",
          instructor = "Junaid",
          duration = "6 weeks",
          level = "Beginner",
          price = "$39",
          rating = 4.9,
          reviewCount = 5,
          enrolledStudents = "100",
          colorHex = 0xFF3B82F6,
          drawableName = "mobile",
        ),
      )
    }

    composeTestRule.setContent {
      MyApplicationTheme {
        LandingScreen(
          userSession = null,
          courseDao = db.courseDao(),
          enableFirstLaunchSurveyPrompt = true,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("onboarding_survey_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("personalization_account_note_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("create an account", substring = true).assertIsDisplayed()
  }

  @Test
  fun loggedInUserNeverGetsAutoPersonalizationPopupEvenIfOnboardingIncomplete() {
    val loggedInSession = UserSession(
      username = "returning_user",
      email = "returning@example.com",
      hasCompletedOnboarding = false,
    )

    composeTestRule.setContent {
      MyApplicationTheme {
        LandingScreen(
          userSession = loggedInSession,
          courseDao = db.courseDao(),
          enableFirstLaunchSurveyPrompt = true,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("onboarding_survey_dialog").assertDoesNotExist()
  }

  @Test
  fun onboardingDialogRendersGuestNoteWhenEnabled() {
    composeTestRule.setContent {
      MyApplicationTheme {
        OnboardingSurveyDialog(
          showAccountRecommendationNote = true,
          onNavigateToLogin = {},
          onNavigateToCreateAccount = {},
          onDismiss = {},
          onComplete = { _, _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("personalization_account_note_text").assertIsDisplayed()
    composeTestRule.onNodeWithText("save your preferences permanently", substring = true).assertIsDisplayed()
  }
}
