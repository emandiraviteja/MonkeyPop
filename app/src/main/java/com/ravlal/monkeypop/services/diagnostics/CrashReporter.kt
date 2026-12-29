package com.ravlal.monkeypop.services.diagnostics

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.ravlal.monkeypop.BuildConfig
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter

/**
 * Safe wrapper around Firebase Crashlytics for non-fatal error reporting and custom keys.
 * Disabled in debug builds by default and enabled in release builds by default via
 * [BuildConfig.CRASHLYTICS_ENABLED]. All SDK calls are guarded so JVM unit tests and early startup
 * paths never fail if Firebase is not initialized.
 */
object CrashReporter {
    private const val TAG = "CrashReporter"

    fun initialize() {
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.setCrashlyticsCollectionEnabled(BuildConfig.CRASHLYTICS_ENABLED)
            if (BuildConfig.CRASHLYTICS_ENABLED) {
                Log.i(TAG, "Firebase Crashlytics enabled (v${BuildConfig.VERSION_NAME})")
            } else {
                Log.i(TAG, "Firebase Crashlytics disabled for this build")
            }
        }.onFailure { err ->
            Log.w(TAG, "Crashlytics init skipped: ${err.message}")
        }
    }

    fun setCustomKey(key: String, value: String) {
        if (!BuildConfig.CRASHLYTICS_ENABLED) return
        runCatching {
            FirebaseCrashlytics.getInstance().setCustomKey(key, value)
        }
    }

    fun setCustomKey(key: String, value: Boolean) {
        if (!BuildConfig.CRASHLYTICS_ENABLED) return
        runCatching {
            FirebaseCrashlytics.getInstance().setCustomKey(key, value)
        }
    }

    fun recordNonFatal(
        tag: String,
        throwable: Throwable,
        metadata: Map<String, String> = emptyMap()
    ) {
        Log.e(TAG, "[$tag] ${throwable.message}", throwable)
        if (BuildConfig.CRASHLYTICS_ENABLED) {
            runCatching {
                val crashlytics = FirebaseCrashlytics.getInstance()
                crashlytics.setCustomKey("error_tag", tag)
                metadata.forEach { (k, v) -> crashlytics.setCustomKey(k, v) }
                crashlytics.recordException(throwable)
            }
        }
        AnalyticsTracker.log(
            Event.NON_FATAL_ERROR,
            mapOf(
                Parameter.ERROR_CODE to tag.take(40),
                Parameter.ERROR_MESSAGE to (throwable.message ?: throwable.javaClass.simpleName),
            )
        )
    }

    fun recordNonFatalMessage(
        tag: String,
        message: String,
        metadata: Map<String, String> = emptyMap()
    ) {
        Log.w(TAG, "[$tag] $message")
        if (BuildConfig.CRASHLYTICS_ENABLED) {
            runCatching {
                val crashlytics = FirebaseCrashlytics.getInstance()
                crashlytics.setCustomKey("error_tag", tag)
                metadata.forEach { (k, v) -> crashlytics.setCustomKey(k, v) }
                crashlytics.log("[$tag] $message")
                crashlytics.recordException(IllegalStateException("[$tag] $message"))
            }
        }
        AnalyticsTracker.log(
            Event.NON_FATAL_ERROR,
            mapOf(
                Parameter.ERROR_CODE to tag.take(40),
                Parameter.ERROR_MESSAGE to message,
            )
        )
    }
}
