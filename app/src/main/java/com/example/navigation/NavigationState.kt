package com.example.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.CourseEntity
import com.example.data.UserSession
import com.example.ui.AuthMode

sealed class ScreenDestination {
  data object Landing : ScreenDestination()
  data class Auth(val initialMode: AuthMode = AuthMode.SIGN_IN) : ScreenDestination()
  data object Admin : ScreenDestination()
  data object Account : ScreenDestination()
  data class Payment(val course: CourseEntity? = null) : ScreenDestination()
  data class CourseLearning(val course: CourseEntity) : ScreenDestination()
}

@Stable
class AppNavigationState(
  initialDestination: ScreenDestination = ScreenDestination.Landing,
  initialSession: UserSession? = null,
) {
  var currentDestination by mutableStateOf(initialDestination)
    private set

  var userSession by mutableStateOf<UserSession?>(initialSession)
    private set

  var pendingEnrollmentCourse by mutableStateOf<CourseEntity?>(null)
    private set

  private val backStack = mutableStateListOf<ScreenDestination>()

  init {
    backStack.add(initialDestination)
  }

  fun navigateTo(destination: ScreenDestination) {
    if (destination != currentDestination) {
      backStack.add(destination)
      currentDestination = destination
    }
  }

  fun popBack(): Boolean {
    if (backStack.size > 1) {
      backStack.removeAt(backStack.lastIndex)
      currentDestination = backStack.last()
      return true
    }
    return false
  }

  fun navigateToAuth(initialMode: AuthMode = AuthMode.SIGN_IN) {
    navigateTo(ScreenDestination.Auth(initialMode))
  }

  fun navigateToPayment(course: CourseEntity? = null) {
    if (userSession == null) {
      // Require authentication before entering payment/checkout flow
      pendingEnrollmentCourse = course
      navigateTo(ScreenDestination.Auth(AuthMode.SIGN_IN))
    } else {
      pendingEnrollmentCourse = null
      navigateTo(ScreenDestination.Payment(course))
    }
  }

  fun navigateToCourseLearning(course: CourseEntity) {
    navigateTo(ScreenDestination.CourseLearning(course))
  }

  fun navigateToAdmin() {
    if (userSession?.isMasterOwnerAdmin() == true) {
      navigateTo(ScreenDestination.Admin)
    } else {
      navigateTo(ScreenDestination.Auth(AuthMode.SIGN_IN))
    }
  }

  fun navigateToAccount() {
    if (userSession != null) {
      navigateTo(ScreenDestination.Account)
    } else {
      navigateTo(ScreenDestination.Auth(AuthMode.SIGN_IN))
    }
  }

  fun navigateToLanding() {
    pendingEnrollmentCourse = null
    backStack.clear()
    backStack.add(ScreenDestination.Landing)
    currentDestination = ScreenDestination.Landing
  }

  fun onAuthSuccessful(session: UserSession) {
    userSession = session
    val pending = pendingEnrollmentCourse
    pendingEnrollmentCourse = null
    if (session.isMasterOwnerAdmin()) {
      backStack.clear()
      backStack.add(ScreenDestination.Landing)
      backStack.add(ScreenDestination.Admin)
      currentDestination = ScreenDestination.Admin
    } else if (pending != null) {
      // Seamlessly forward authenticated user directly into course checkout
      backStack.clear()
      backStack.add(ScreenDestination.Landing)
      backStack.add(ScreenDestination.Payment(pending))
      currentDestination = ScreenDestination.Payment(pending)
    } else {
      navigateToLanding()
    }
  }

  fun signOut() {
    userSession = null
    pendingEnrollmentCourse = null
    navigateToLanding()
  }
}

@Composable
fun rememberAppNavigationState(
  initialDestination: ScreenDestination = ScreenDestination.Landing,
  initialSession: UserSession? = null,
): AppNavigationState {
  return remember {
    AppNavigationState(initialDestination, initialSession)
  }
}
