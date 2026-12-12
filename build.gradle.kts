// Top-level build file where you can add configuration options common to all sub-projects/modules.
// Workaround for upstream KSP 2.3.x race condition where BinaryFileTypeDecompilers invokes
// FileDocumentManager.getInstance() on AWT-EventQueue after ApplicationManager has been disposed.
run {
  val guardKey = "coursehub.kspAwtHandlerInstalled"
  fun isBenignKspDisposalNpe(thread: Thread, throwable: Throwable): Boolean {
    if (!thread.name.startsWith("AWT-EventQueue") || throwable !is NullPointerException) {
      return false
    }
    return throwable.stackTrace.any { frame ->
      frame.className.startsWith("ksp.com.intellij.openapi.fileTypes.BinaryFileTypeDecompilers")
    }
  }

  if (System.getProperty(guardKey) != "true") {
    System.setProperty(guardKey, "true")
    val previousDefault = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      if (!isBenignKspDisposalNpe(thread, throwable)) {
        if (previousDefault != null) {
          previousDefault.uncaughtException(thread, throwable)
        } else {
          System.err.println("Exception in thread \"${thread.name}\" $throwable")
          throwable.printStackTrace(System.err)
        }
      }
    }
  }

  val wrappedIdsProp = "coursehub.wrappedAwtThreadIds"
  val wrappedIds = (System.getProperty(wrappedIdsProp) ?: "")
    .split(",")
    .filter { it.isNotBlank() }
    .toMutableSet()
  var updatedWrappedIds = false
  Thread.getAllStackTraces().keys
    .filter { it.name.startsWith("AWT-EventQueue") && System.identityHashCode(it).toString() !in wrappedIds }
    .forEach { awtThread ->
      wrappedIds.add(System.identityHashCode(awtThread).toString())
      updatedWrappedIds = true
      val prevThreadHandler = awtThread.uncaughtExceptionHandler
      awtThread.uncaughtExceptionHandler = Thread.UncaughtExceptionHandler { thread, throwable ->
        if (!isBenignKspDisposalNpe(thread, throwable)) {
          if (prevThreadHandler != null) {
            prevThreadHandler.uncaughtException(thread, throwable)
          } else {
            Thread.getDefaultUncaughtExceptionHandler()?.uncaughtException(thread, throwable)
          }
        }
      }
    }
  if (updatedWrappedIds) {
    System.setProperty(wrappedIdsProp, wrappedIds.joinToString(","))
  }
}

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.roborazzi) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
}

