package com.example

import com.example.data.AppUpdateInfo
import com.example.util.UpdateNotificationDecision
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateNotificationTest {

  @Test
  fun ignoresNullOrInstalledOrOlderVersion() {
    assertFalse(
      UpdateNotificationDecision.shouldNotify(
        updateInfo = null,
        installedVersionCode = 3,
        lastNotifiedVersionCode = 0,
        lastNotifiedTimestamp = 0L,
      )
    )

    val sameVersion = AppUpdateInfo(
      versionName = "v1.0.2",
      versionCode = 3,
      timestamp = 1000L,
    )
    assertFalse(
      UpdateNotificationDecision.shouldNotify(
        updateInfo = sameVersion,
        installedVersionCode = 3,
        lastNotifiedVersionCode = 0,
        lastNotifiedTimestamp = 0L,
      )
    )

    val olderVersion = AppUpdateInfo(
      versionName = "v1.0.1",
      versionCode = 2,
      timestamp = 5000L,
    )
    assertFalse(
      UpdateNotificationDecision.shouldNotify(
        updateInfo = olderVersion,
        installedVersionCode = 3,
        lastNotifiedVersionCode = 0,
        lastNotifiedTimestamp = 0L,
      )
    )
  }

  @Test
  fun notifiesOncePerReleaseAndAllowsRebroadcastWithNewerTimestamp() {
    val firstRelease = AppUpdateInfo(
      versionName = "v1.0.3",
      versionCode = 4,
      timestamp = 1000L,
    )

    // First time seeing v1.0.3 -> should notify
    assertTrue(
      UpdateNotificationDecision.shouldNotify(
        updateInfo = firstRelease,
        installedVersionCode = 3,
        lastNotifiedVersionCode = 0,
        lastNotifiedTimestamp = 0L,
      )
    )

    // Duplicate delivery from WorkManager / Listener / FCM for same versionCode & timestamp -> suppressed
    assertFalse(
      UpdateNotificationDecision.shouldNotify(
        updateInfo = firstRelease,
        installedVersionCode = 3,
        lastNotifiedVersionCode = 4,
        lastNotifiedTimestamp = 1000L,
      )
    )

    // Admin rebroadcasts same versionCode with updated timestamp -> should notify again
    val rebroadcast = firstRelease.copy(timestamp = 2000L)
    assertTrue(
      UpdateNotificationDecision.shouldNotify(
        updateInfo = rebroadcast,
        installedVersionCode = 3,
        lastNotifiedVersionCode = 4,
        lastNotifiedTimestamp = 1000L,
      )
    )

    // Newer versionCode always notifies even if timestamp were smaller or equal
    val nextRelease = AppUpdateInfo(
      versionName = "v1.0.4",
      versionCode = 5,
      timestamp = 1500L,
    )
    assertTrue(
      UpdateNotificationDecision.shouldNotify(
        updateInfo = nextRelease,
        installedVersionCode = 3,
        lastNotifiedVersionCode = 4,
        lastNotifiedTimestamp = 2000L,
      )
    )
  }

  @Test
  fun rejectsBlankVersionName() {
    val blankName = AppUpdateInfo(
      versionName = "",
      versionCode = 99,
      timestamp = 9999L,
    )
    assertFalse(UpdateNotificationDecision.isNewerThanInstalled(blankName, installedVersionCode = 3))
    assertFalse(
      UpdateNotificationDecision.shouldNotify(
        updateInfo = blankName,
        installedVersionCode = 3,
        lastNotifiedVersionCode = 0,
        lastNotifiedTimestamp = 0L,
      )
    )
  }
}
