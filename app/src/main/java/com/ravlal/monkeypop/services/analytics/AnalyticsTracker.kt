package com.ravlal.monkeypop.services.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.FirebaseAnalytics.ConsentStatus
import com.google.firebase.analytics.FirebaseAnalytics.ConsentType
import com.ravlal.monkeypop.BuildConfig

/**
 * Centralized, zero-PII Firebase Analytics dispatcher.
 *
 * Collection stays disabled in AndroidManifest.xml by default and is enabled dynamically only when
 * [BuildConfig.ANALYTICS_ENABLED] is true (disabled in debug by default, enabled in release by
 * default). All SDK calls are guarded so JVM unit tests and early startup paths never fail.
 */
object AnalyticsTracker {
    private const val TAG = "AnalyticsTracker"
    private const val MAX_KEY_LENGTH = 40
    private const val MAX_STRING_VALUE_LENGTH = 100

    private val KEY_REGEX = Regex("^[a-z][a-z0-9_]{0,${MAX_KEY_LENGTH - 1}}$")
    private val RESERVED_PREFIXES = listOf("firebase_", "google_", "ga_")

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var analytics: FirebaseAnalytics? = null

    val isEnabled: Boolean
        get() = BuildConfig.ANALYTICS_ENABLED

    /** Initializes Firebase Analytics collection state from [BuildConfig.ANALYTICS_ENABLED]. */
    fun initialize(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        runCatching {
            val instance = FirebaseAnalytics.getInstance(ctx)
            analytics = instance
            instance.setAnalyticsCollectionEnabled(BuildConfig.ANALYTICS_ENABLED)
            if (BuildConfig.ANALYTICS_ENABLED) {
                val defaults = Bundle().apply {
                    putString(
                        FirebaseAnalyticsEvents.Parameter.APP_VERSION.key,
                        BuildConfig.VERSION_NAME.take(MAX_STRING_VALUE_LENGTH),
                    )
                }
                instance.setDefaultEventParameters(defaults)
                Log.i(TAG, "Firebase Analytics enabled (v${BuildConfig.VERSION_NAME})")
            } else {
                Log.i(TAG, "Firebase Analytics disabled for this build")
            }
        }.onFailure { err ->
            Log.w(TAG, "Analytics init skipped: ${err.message}")
        }
    }

    /** Updates Google Consent Mode v2 flags from UMP evaluation result. */
    fun updateConsent(granted: Boolean) {
        if (!BuildConfig.ANALYTICS_ENABLED) return
        val instance = resolveInstance() ?: return
        val status = if (granted) ConsentStatus.GRANTED else ConsentStatus.DENIED
        runCatching {
            instance.setConsent(
                mapOf(
                    ConsentType.ANALYTICS_STORAGE to status,
                    ConsentType.AD_STORAGE to status,
                    ConsentType.AD_USER_DATA to status,
                    ConsentType.AD_PERSONALIZATION to status,
                )
            )
        }.onFailure { err ->
            Log.w(TAG, "Analytics consent update failed: ${err.message}")
        }
    }

    /** Logs a typed [FirebaseAnalyticsEvents.Event] with sanitized non-PII parameters. */
    fun log(
        event: FirebaseAnalyticsEvents.Event,
        params: Map<FirebaseAnalyticsEvents.Parameter, Any?> = emptyMap(),
    ) {
        if (!BuildConfig.ANALYTICS_ENABLED) return
        val instance = resolveInstance() ?: return
        runCatching {
            val bundle = if (params.isEmpty()) null else Bundle().apply {
                params.forEach { (param, rawValue) ->
                    when (val sanitized = sanitizeParamValue(rawValue)) {
                        is Long -> putLong(param.key, sanitized)
                        is Double -> putDouble(param.key, sanitized)
                        is String -> putString(param.key, sanitized)
                        null -> Unit
                    }
                }
            }
            instance.logEvent(event.key, bundle)
        }.onFailure { err ->
            Log.w(TAG, "logEvent(${event.key}) failed: ${err.message}")
        }
    }

    /** Logs a screen navigation event using the project's canonical screen_viewed event. */
    fun logScreen(screenName: String, source: String? = null) {
        if (screenName.isBlank()) return
        val params = buildMap<FirebaseAnalyticsEvents.Parameter, Any?> {
            put(FirebaseAnalyticsEvents.Parameter.SCREEN_NAME, screenName)
            if (!source.isNullOrBlank()) {
                put(FirebaseAnalyticsEvents.Parameter.SOURCE, source)
            }
        }
        log(FirebaseAnalyticsEvents.Event.SCREEN_VIEWED, params)
    }

    /**
     * Pure helper normalizing event parameter values to Firebase-compatible types (Long, Double,
     * truncated String) and dropping null or blank strings.
     */
    internal fun sanitizeParamValue(value: Any?): Any? = when (value) {
        null -> null
        is Int -> value.toLong()
        is Long -> value
        is Short -> value.toLong()
        is Byte -> value.toLong()
        is Float -> if (value.isFinite()) value.toDouble() else null
        is Double -> if (value.isFinite()) value else null
        is Boolean -> value.toString()
        is Enum<*> -> value.name.lowercase().take(MAX_STRING_VALUE_LENGTH)
        is String -> value.trim().takeIf { it.isNotEmpty() }?.take(MAX_STRING_VALUE_LENGTH)
        else -> value.toString().trim().takeIf { it.isNotEmpty() }?.take(MAX_STRING_VALUE_LENGTH)
    }

    /** Pure helper validating Firebase event/parameter key naming constraints. */
    internal fun isValidFirebaseKey(key: String): Boolean {
        if (!KEY_REGEX.matches(key)) return false
        return RESERVED_PREFIXES.none { key.startsWith(it) }
    }

    private fun resolveInstance(): FirebaseAnalytics? {
        analytics?.let { return it }
        val ctx = appContext ?: return null
        return runCatching {
            FirebaseAnalytics.getInstance(ctx).also { analytics = it }
        }.getOrNull()
    }
}
