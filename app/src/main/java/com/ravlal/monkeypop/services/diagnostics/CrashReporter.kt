package com.ravlal.monkeypop.services.diagnostics

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics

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
    }
}
