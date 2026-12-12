package com.example.util

import android.content.Context
import com.example.BuildConfig
import com.example.data.AppUpdateInfo

/**
 * Pure decision logic for deduplicating app update push & background notifications.
 */
object UpdateNotificationDecision {
  fun isNewerThanInstalled(updateInfo: AppUpdateInfo?, installedVersionCode: Int): Boolean {
    if (updateInfo == null) return false
    return updateInfo.versionCode > installedVersionCode && updateInfo.versionName.isNotBlank()
  }

  fun shouldNotify(
    updateInfo: AppUpdateInfo?,
    installedVersionCode: Int,
    lastNotifiedVersionCode: Int,
    lastNotifiedTimestamp: Long,
  ): Boolean {
    if (!isNewerThanInstalled(updateInfo, installedVersionCode)) return false
    val info = updateInfo!!
    if (info.versionCode > lastNotifiedVersionCode) return true
    if (info.versionCode == lastNotifiedVersionCode && info.timestamp > lastNotifiedTimestamp) return true
    return false
  }
}

/**
 * Persists the latest notified app release so users receive exactly one notification
 * per unique admin release broadcast across foreground listeners, background sync, and FCM push.
 */
object UpdateNotificationPrefs {
  private const val PREFS_NAME = "coursehub_update_notification_prefs"
  private const val KEY_LAST_VERSION_CODE = "last_notified_version_code"
  private const val KEY_LAST_TIMESTAMP = "last_notified_timestamp"

  fun shouldNotify(
    context: Context,
    updateInfo: AppUpdateInfo?,
    installedVersionCode: Int = BuildConfig.VERSION_CODE,
  ): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val lastCode = prefs.getInt(KEY_LAST_VERSION_CODE, 0)
    val lastTimestamp = prefs.getLong(KEY_LAST_TIMESTAMP, 0L)
    return UpdateNotificationDecision.shouldNotify(
      updateInfo = updateInfo,
      installedVersionCode = installedVersionCode,
      lastNotifiedVersionCode = lastCode,
      lastNotifiedTimestamp = lastTimestamp,
    )
  }

  fun markNotified(context: Context, updateInfo: AppUpdateInfo) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val currentLastCode = prefs.getInt(KEY_LAST_VERSION_CODE, 0)
    val currentLastTs = prefs.getLong(KEY_LAST_TIMESTAMP, 0L)
    if (updateInfo.versionCode > currentLastCode ||
      (updateInfo.versionCode == currentLastCode && updateInfo.timestamp > currentLastTs)
    ) {
      prefs.edit()
        .putInt(KEY_LAST_VERSION_CODE, updateInfo.versionCode)
        .putLong(KEY_LAST_TIMESTAMP, updateInfo.timestamp)
        .apply()
    }
  }

  fun notifyIfNeeded(
    context: Context,
    updateInfo: AppUpdateInfo?,
    installedVersionCode: Int = BuildConfig.VERSION_CODE,
  ): Boolean {
    val info = updateInfo ?: return false
    if (!shouldNotify(context, info, installedVersionCode)) return false
    val shown = NotificationHelper.showAppUpdateNotification(
      context = context,
      versionName = info.versionName,
      releaseNotes = info.releaseNotes,
      releaseUrl = info.releaseUrl,
      title = info.title,
    )
    if (shown) {
      markNotified(context, info)
    }
    return shown
  }
}
