package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private val appCheckLock = Any()
@Volatile
private var isDebugProviderInstalled = false
@Volatile
private var isReleaseProviderInstalled = false

internal fun isAppCheckProviderConfigured(): Boolean =
  isDebugProviderInstalled || isReleaseProviderInstalled

fun configureAppCheck(context: Context, intent: Intent?) {
  synchronized(appCheckLock) {
    try {
      // 1. Ensure FirebaseApp is initialized
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }

      val appCheck = FirebaseAppCheck.getInstance()

      if (BuildConfig.DEBUG) {
        // 2. Debug: Read debug token from Intent extra
        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

        if (!debugToken.isNullOrEmpty()) {
          val persistenceKey = FirebaseApp.getInstance().persistenceKey
          val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
          )
          // CRITICAL: MUST use commit() instead of apply() so the secret is written
          // synchronously before DebugAppCheckProviderFactory reads it.
          prefs.edit()
            .putString(DEBUG_SECRET_KEY, debugToken)
            .commit()
          Log.d(TAG, "App Check debug secret configured successfully.")
        } else {
          Log.w(TAG, "No debug token found in Intent extra.")
        }

        if (!isDebugProviderInstalled || !debugToken.isNullOrEmpty()) {
          appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
          )
          isDebugProviderInstalled = true
          isReleaseProviderInstalled = false
          Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        }
      } else {
        // 3. Release: Install RecaptchaAppCheckProviderFactory once so background workers don't reset an in-flight init
        if (!isReleaseProviderInstalled) {
          val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
          if (resId != 0) {
            val siteKey = context.getString(resId)
            if (siteKey.isNotBlank()) {
              appCheck.installAppCheckProviderFactory(
                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
              )
              isReleaseProviderInstalled = true
              isDebugProviderInstalled = false
              Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
              // Warm up reCAPTCHA Enterprise client + token early so Firebase.ai's 10s App Check header timeout isn't exceeded on slow connections.
              appCheck.getAppCheckToken(false)
                .addOnFailureListener { err ->
                  Log.w(TAG, "Release App Check warm-up token fetch failed: ${err.message}", err)
                }
            } else {
              Log.e(TAG, "recaptcha_site_key resource string is blank.")
            }
          } else {
            Log.e(TAG, "recaptcha_site_key string resource not found in package.")
          }
        }
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
  }
}
