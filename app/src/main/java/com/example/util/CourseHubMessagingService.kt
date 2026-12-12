package com.example.util

import android.util.Log
import com.example.data.AppUpdateInfo
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives real-time Firebase Cloud Messaging (FCM) push notifications for app releases
 * and general announcements even when the app is backgrounded or closed.
 */
class CourseHubMessagingService : FirebaseMessagingService() {

  override fun onNewToken(token: String) {
    super.onNewToken(token)
    Log.d(TAG, "FCM registration token refreshed")
    AppUpdateScheduler.subscribeToAppUpdatesTopic()
  }

  override fun onMessageReceived(remoteMessage: RemoteMessage) {
    super.onMessageReceived(remoteMessage)
    val data = remoteMessage.data
    val notification = remoteMessage.notification

    val versionName = data["versionName"].orEmpty().trim()
    val versionCode = data["versionCode"]?.trim()?.toIntOrNull() ?: 0
    val title = data["title"]?.trim()?.ifBlank { null }
      ?: notification?.title?.trim()?.ifBlank { null }
      ?: "CourseHub Update Available"
    val releaseNotes = data["releaseNotes"]?.trim()?.ifBlank { null }
      ?: notification?.body?.trim().orEmpty()
    val releaseUrl = data["releaseUrl"]?.trim()?.ifBlank { null }
      ?: DEFAULT_RELEASES_URL
    val timestamp = data["timestamp"]?.trim()?.toLongOrNull() ?: System.currentTimeMillis()

    val isUpdatePayload =
      data["type"] == "app_update" || (versionCode > 0 && versionName.isNotBlank())

    if (isUpdatePayload && versionCode > 0 && versionName.isNotBlank()) {
      val updateInfo = AppUpdateInfo(
        versionName = versionName,
        versionCode = versionCode,
        title = title,
        releaseNotes = releaseNotes,
        releaseUrl = releaseUrl,
        timestamp = timestamp,
      )
      UpdateNotificationPrefs.notifyIfNeeded(applicationContext, updateInfo)
      return
    }

    if (notification != null || releaseNotes.isNotBlank()) {
      NotificationHelper.showAppUpdateNotification(
        context = applicationContext,
        versionName = versionName.ifBlank { "Latest" },
        releaseNotes = releaseNotes,
        releaseUrl = releaseUrl,
        title = title,
      )
    }
  }

  companion object {
    private const val TAG = "CourseHubMessaging"
    private const val DEFAULT_RELEASES_URL =
      "https://github.com/muhammad-junaid-ags-developer/CourseHub/releases"
  }
}
