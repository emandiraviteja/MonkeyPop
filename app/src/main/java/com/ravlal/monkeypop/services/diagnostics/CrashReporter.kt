package com.ravlal.monkeypop.services.diagnostics

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter

/**
 * Safe wrapper around Firebase Crashlytics for non-fatal error reporting and custom keys.
 * All SDK calls are guarded so JVM unit tests and early startup paths never fail if Firebase
 * is not initialized.
 */
object CrashReporter {
    private const val TAG = "CrashReporter"

    fun setCustomKey(key: String, value: String) {
        runCatching {
            FirebaseCrashlytics.getInstance().setCustomKey(key, value)
        }
    }

    fun setCustomKey(key: String, value: Boolean) {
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
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.setCustomKey("error_tag", tag)
            metadata.forEach { (k, v) -> crashlytics.setCustomKey(k, v) }
            crashlytics.recordException(throwable)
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
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.setCustomKey("error_tag", tag)
            metadata.forEach { (k, v) -> crashlytics.setCustomKey(k, v) }
            crashlytics.log("[$tag] $message")
            crashlytics.recordException(IllegalStateException("[$tag] $message"))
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
