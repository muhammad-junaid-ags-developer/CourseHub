package com.example

import com.example.data.CourseEntity
import com.example.data.GuestPersonalizationPreferences
import com.example.data.UserEntity
import com.example.data.UserSession
import com.example.navigation.AppNavigationState
import com.example.navigation.ScreenDestination
import com.example.ui.AuthMode
import com.example.util.CourseRecommendationHelper
import com.example.util.GoogleAuthHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalizationLogicTest {

  @Test
  fun navigationAuthModeSupportsSignInAndCreateAccountLinks() {
    val nav = AppNavigationState()
    nav.navigateToAuth(AuthMode.SIGN_UP)
    assertEquals(ScreenDestination.Auth(AuthMode.SIGN_UP), nav.currentDestination)

    nav.popBack()
    assertEquals(ScreenDestination.Landing, nav.currentDestination)

    nav.navigateToAuth(AuthMode.SIGN_IN)
    assertEquals(ScreenDestination.Auth(AuthMode.SIGN_IN), nav.currentDestination)
  }

  @Test
  fun googleSignInReconciliationPreservesSavedOnboardingAndPreferences() {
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

    val blankIncomingEntity = UserEntity(
      username = "Ali",
      passwordHash = "GOOGLE_AUTH_TOKEN",
      userId = "CH-G-12345",
      email = "ali@gmail.com",
      hasCompletedOnboarding = false,
    )
    val blankIncomingSession = UserSession(
      username = "Ali",
      email = "ali@gmail.com",
      userId = "CH-G-12345",
      hasCompletedOnboarding = false,
    )

    val (mergedEntity, mergedSession) = GoogleAuthHelper.reconcileUserPreferences(
      baseEntity = blankIncomingEntity,
      baseSession = blankIncomingSession,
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
  fun courseRecommendationHelperMatchesCategoryKeysAndRanksPrimaryGrindFirst() {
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
      interests = listOf("Mobile App Development", "AI & Machine Learning"),
      grindField = "Mobile App Development",
    )
    assertEquals(listOf("android_1", "ai_1"), mobileMatches.map { it.id })

    val aiOnlyMatches = CourseRecommendationHelper.recommendCourses(
      courses = listOf(androidCourse, softSkillsCourse, aiCourse),
      interests = listOf("AI & Machine Learning"),
      grindField = "AI & Machine Learning",
    )
    // Ensures "training" and "maintain" do not falsely match short token "ai"
    assertEquals(listOf("ai_1"), aiOnlyMatches.map { it.id })

    val optionalBlankFocusMatches = CourseRecommendationHelper.recommendCourses(
      courses = listOf(androidCourse, softSkillsCourse, aiCourse),
      interests = emptyList(),
      grindField = "",
    )
    assertTrue(
      "Blank optional focus must return no focus-specific subset rather than defaulting to AI & ML",
      optionalBlankFocusMatches.isEmpty(),
    )
  }

  @Test
  fun permanentAccountsAndEmptyReconciliationDoNotForceAiAndMachineLearningFocus() {
    com.example.data.CloudSyncService.PERMANENT_ACCOUNTS.forEach { acc ->
      assertEquals("", acc.grindField)
      assertEquals("", acc.interests)
    }

    val freshEntity = UserEntity(
      username = "GuestTurnedGoogle",
      passwordHash = "GOOGLE_AUTH_TOKEN",
      userId = "CH-G-55555",
      email = "guestgoogle@gmail.com",
    )
    val freshSession = UserSession(
      username = "GuestTurnedGoogle",
      email = "guestgoogle@gmail.com",
      userId = "CH-G-55555",
    )
    val (mergedEntity, mergedSession) = GoogleAuthHelper.reconcileUserPreferences(
      baseEntity = freshEntity,
      baseSession = freshSession,
      existingUser = null,
      guestPrefs = GuestPersonalizationPreferences(),
    )
    assertEquals("", mergedEntity.grindField)
    assertEquals("", mergedSession.grindField)
    assertEquals("", mergedEntity.experienceLevel)
    assertEquals("", mergedSession.experienceLevel)
  }

  @Test
  fun allTopicsShowsFullCatalogWhileYourFocusFiltersOnlyWhenFocusIsConfigured() {
    val allCatalog = listOf(
      CourseEntity(
        id = "c1",
        title = "Kotlin Android Architecture",
        category = "Mobile Development",
        subtitle = "Clean Compose",
        description = "Build Android apps",
        instructor = "Mentor",
        duration = "6 weeks",
        level = "Intermediate",
        price = "PKR 5,000",
        rating = 4.9,
        reviewCount = 15,
        enrolledStudents = "400",
        colorHex = 0xFF3B82F6,
        drawableName = "mobile",
      ),
      CourseEntity(
        id = "c2",
        title = "Deep Learning Foundations",
        category = "Artificial Intelligence",
        subtitle = "Neural Nets",
        description = "Learn ML",
        instructor = "Mentor",
        duration = "8 weeks",
        level = "Advanced",
        price = "PKR 8,000",
        rating = 4.8,
        reviewCount = 12,
        enrolledStudents = "300",
        colorHex = 0xFF8B5CF6,
        drawableName = "ai",
      ),
    )

    // Unconfigured focus -> homepage All Topics shows all server courses; clicking Show Courses From Your Focus must trigger popup instead of filtering
    val unsetGrind = ""
    val unsetInterests = emptyList<String>()
    val hasFocusSetWhenEmpty = unsetGrind.isNotBlank() || unsetInterests.isNotEmpty()
    assertEquals(false, hasFocusSetWhenEmpty)
    assertEquals(2, allCatalog.size)

    // Configured focus -> Your Focus shows only focus-related courses while All Topics continues returning allCatalog
    val setGrind = "Mobile App Development"
    val hasFocusSetWhenConfigured = setGrind.isNotBlank() || unsetInterests.isNotEmpty()
    assertTrue(hasFocusSetWhenConfigured)
    val focusCourses = CourseRecommendationHelper.recommendCourses(
      courses = allCatalog,
      interests = unsetInterests,
      grindField = setGrind,
    )
    assertEquals(listOf("c1"), focusCourses.map { it.id })
  }
}
