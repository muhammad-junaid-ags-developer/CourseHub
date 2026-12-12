package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.FirebaseFirestoreService
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager worker that checks Firestore `app_updates/latest` whenever
 * the device has an active internet connection (even while the app is closed or after reboot).
 */
class AppUpdateSyncWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
    try {
      configureAppCheck(applicationContext, null)
      FirebaseFirestoreService.init(applicationContext)

      if (!FirebaseFirestoreService.isAuthenticated()) {
        return@withContext Result.success()
      }

      val latestUpdate = FirebaseFirestoreService.fetchLatestAppUpdate()
      if (latestUpdate != null) {
        UpdateNotificationPrefs.notifyIfNeeded(applicationContext, latestUpdate)
      }
      Result.success()
    } catch (e: Exception) {
      Log.w(TAG, "Background app update sync failed, scheduling retry: ${e.message}")
      if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
    }
  }

  companion object {
    private const val TAG = "AppUpdateSyncWorker"
    private const val MAX_RETRY_ATTEMPTS = 3
  }
}

/**
 * Coordinates FCM topic subscription, WorkManager periodic/connectivity-gated background checks,
 * and active network-reconnection callbacks.
 */
object AppUpdateScheduler {
  private const val TAG = "AppUpdateScheduler"
  const val TOPIC_APP_UPDATES = "app_updates"
  private const val PERIODIC_WORK_NAME = "coursehub_app_update_periodic_sync"
  private const val CONNECTED_CHECK_WORK_NAME = "coursehub_app_update_connected_check"

  private fun connectedConstraints(): Constraints =
    Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()

  fun scheduleAll(context: Context) {
    val appContext = context.applicationContext
    subscribeToAppUpdatesTopic()

    runCatching {
      val workManager = WorkManager.getInstance(appContext)

      val periodicRequest =
        PeriodicWorkRequestBuilder<AppUpdateSyncWorker>(15, TimeUnit.MINUTES)
          .setConstraints(connectedConstraints())
          .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
          .build()

      workManager.enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        periodicRequest,
      )

      val connectedOneTime =
        OneTimeWorkRequestBuilder<AppUpdateSyncWorker>()
          .setConstraints(connectedConstraints())
          .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
          .build()

      workManager.enqueueUniqueWork(
        CONNECTED_CHECK_WORK_NAME,
        ExistingWorkPolicy.KEEP,
        connectedOneTime,
      )
    }.onFailure { err ->
      Log.e(TAG, "Failed to schedule update sync workers: ${err.message}")
    }
  }

  fun enqueueConnectedUpdateCheck(context: Context, replaceExisting: Boolean = false) {
    runCatching {
      val request =
        OneTimeWorkRequestBuilder<AppUpdateSyncWorker>()
          .setConstraints(connectedConstraints())
          .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
          .build()

      WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
        CONNECTED_CHECK_WORK_NAME,
        if (replaceExisting) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
        request,
      )
    }.onFailure { err ->
      Log.w(TAG, "Unable to enqueue connected update check: ${err.message}")
    }
  }

  fun subscribeToAppUpdatesTopic() {
    runCatching {
      Firebase.messaging.subscribeToTopic(TOPIC_APP_UPDATES)
        .addOnCompleteListener { task ->
          if (task.isSuccessful) {
            Log.d(TAG, "Subscribed to FCM topic '$TOPIC_APP_UPDATES'")
          } else {
            Log.w(TAG, "FCM topic subscription pending/failed: ${task.exception?.message}")
          }
        }
    }.onFailure { err ->
      Log.w(TAG, "FCM messaging unavailable: ${err.message}")
    }
  }

  fun registerNetworkReconnectCallback(
    context: Context,
    onNetworkAvailable: () -> Unit,
  ): (() -> Unit) {
    val connectivityManager =
      context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return {}

    val networkRequest =
      NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .build()

    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        subscribeToAppUpdatesTopic()
        enqueueConnectedUpdateCheck(context.applicationContext, replaceExisting = true)
        onNetworkAvailable()
      }
    }

    return try {
      connectivityManager.registerNetworkCallback(networkRequest, callback)
      val unregister: () -> Unit = {
        runCatching { connectivityManager.unregisterNetworkCallback(callback) }
      }
      unregister
    } catch (e: Exception) {
      Log.w(TAG, "Unable to register NetworkCallback: ${e.message}")
      val noop: () -> Unit = {}
      noop
    }
  }
}
