package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
  private const val CHANNEL_ADMIN_ID = "admin_enrollment_requests"
  private const val CHANNEL_ADMIN_NAME = "Enrollment Requests"
  private const val CHANNEL_ADMIN_DESC = "Notifications for admin regarding new course enrollment applications"

  private const val CHANNEL_USER_ID = "user_enrollment_status"
  private const val CHANNEL_USER_NAME = "Enrollment Status Updates"
  private const val CHANNEL_USER_DESC = "Notifications regarding approval or rejection of your course enrollment"

  private const val CHANNEL_UPDATE_ID = "app_updates_channel"
  private const val CHANNEL_UPDATE_NAME = "App Releases & Updates"
  private const val CHANNEL_UPDATE_DESC = "Notifications when a new CourseHub release is available for download"

  fun createNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

      // Admin Channel
      val adminChannel =
        NotificationChannel(
          CHANNEL_ADMIN_ID,
          CHANNEL_ADMIN_NAME,
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = CHANNEL_ADMIN_DESC
          enableVibration(true)
        }

      // User Status Channel
      val userChannel =
        NotificationChannel(
          CHANNEL_USER_ID,
          CHANNEL_USER_NAME,
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = CHANNEL_USER_DESC
          enableVibration(true)
        }

      // App Update Channel
      val updateChannel =
        NotificationChannel(
          CHANNEL_UPDATE_ID,
          CHANNEL_UPDATE_NAME,
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = CHANNEL_UPDATE_DESC
          enableVibration(true)
        }

      notificationManager.createNotificationChannel(adminChannel)
      notificationManager.createNotificationChannel(userChannel)
      notificationManager.createNotificationChannel(updateChannel)
    }
  }

  fun showNewEnrollmentAdminNotification(
    context: Context,
    username: String,
    userId: String,
    courseTitle: String,
    amount: String,
    enrollmentId: Long,
  ) {
    createNotificationChannels(context)

    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
      }

    val pendingIntent =
      PendingIntent.getActivity(
        context,
        enrollmentId.toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ADMIN_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("🔔 New Enrollment: $username ($userId)")
        .setContentText("Course: $courseTitle | Amount: $amount")
        .setStyle(
          NotificationCompat.BigTextStyle()
            .bigText(
              "Student '$username' (Account ID: $userId) submitted payment details for course '$courseTitle'. Total Fees: $amount. Open Admin panel to accept or reject this application."
            ),
        )
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .build()

    try {
      NotificationManagerCompat.from(context).notify(enrollmentId.toInt() + 1000, notification)
    } catch (e: SecurityException) {
      // Permission not granted yet
      e.printStackTrace()
    }
  }

  fun showEnrollmentStatusUserNotification(
    context: Context,
    username: String,
    courseTitle: String,
    isAccepted: Boolean,
    enrollmentId: Long,
  ) {
    createNotificationChannels(context)

    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
      }

    val pendingIntent =
      PendingIntent.getActivity(
        context,
        (enrollmentId + 5000).toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val title = if (isAccepted) "🎉 Enrollment Approved!" else "⚠️ Enrollment Update"
    val content =
      if (isAccepted) {
        "Congratulations $username! Your application for '$courseTitle' has been approved. You now have full access."
      } else {
        "Dear $username, your enrollment application for '$courseTitle' was not approved. Please contact support."
      }

    val notification =
      NotificationCompat.Builder(context, CHANNEL_USER_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(content)
        .setStyle(NotificationCompat.BigTextStyle().bigText(content))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .build()

    try {
      NotificationManagerCompat.from(context).notify(enrollmentId.toInt() + 2000, notification)
    } catch (e: SecurityException) {
      e.printStackTrace()
    }
  }

  fun showAppUpdateNotification(
    context: Context,
    versionName: String,
    releaseNotes: String,
    releaseUrl: String = "https://github.com/muhammad-junaid-ags-developer/CourseHub/releases",
    title: String = "",
  ): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.POST_NOTIFICATIONS,
      ) != android.content.pm.PackageManager.PERMISSION_GRANTED
    ) {
      return false
    }

    createNotificationChannels(context)

    val cleanUrl = releaseUrl.ifBlank { "https://github.com/muhammad-junaid-ags-developer/CourseHub/releases" }
    val browserIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(cleanUrl)).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    val pendingIntent =
      PendingIntent.getActivity(
        context,
        9901,
        browserIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val cleanTitle = title.trim()
    val notificationTitle = when {
      cleanTitle.isBlank() || cleanTitle.equals("CourseHub Update Available", ignoreCase = true) ->
        "🚀 New Update Available: $versionName"
      cleanTitle.contains(versionName, ignoreCase = true) ->
        "🚀 $cleanTitle"
      else ->
        "🚀 $cleanTitle ($versionName)"
    }
    val content = releaseNotes.ifBlank {
      "A new version of CourseHub has been released! Tap to download the latest APK from GitHub Releases."
    }

    val notification =
      NotificationCompat.Builder(context, CHANNEL_UPDATE_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(notificationTitle)
        .setContentText(content)
        .setStyle(NotificationCompat.BigTextStyle().bigText(content))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .addAction(
          android.R.drawable.stat_sys_download,
          "Download Update",
          pendingIntent,
        )
        .build()

    return try {
      NotificationManagerCompat.from(context).notify(8888, notification)
      true
    } catch (e: SecurityException) {
      e.printStackTrace()
      false
    }
  }
}
