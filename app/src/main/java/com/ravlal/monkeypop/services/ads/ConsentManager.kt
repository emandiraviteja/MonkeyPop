package com.ravlal.monkeypop.services.ads

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.diagnostics.CrashReporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Wraps Google's User Messaging Platform (UMP) SDK so ads only load after consent evaluation
 * and players in applicable regions can reopen Google's official privacy options form.
 */
object ConsentManager {
    private const val TAG = "ConsentManager"

    /** Hosted HTTPS Privacy Policy URL opened from Settings and Privacy & Consent dialogs. */
    const val PRIVACY_POLICY_URL: String =
        "https://ravitejaemandi.blogspot.com/2026/12/privacy-policy-for-monkey-pop.html"

    enum class PrivacyPolicyOpenResult { OPENED, COPIED_FALLBACK, FAILED }

    private val _adsConsentGranted = MutableStateFlow(false)
    val adsConsentGranted: StateFlow<Boolean> = _adsConsentGranted.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private const val ERROR_CODE_MISCONFIGURATION = 3

    @Volatile
    private var lastUpdateSucceeded = false

    @Volatile
    private var misconfiguredThisSession = false

    @Volatile
    private var loggedInfoUpdateFailureCodes: Set<Int> = emptySet()

    @Volatile
    private var updateInFlight = false

    /** Syncs exposed consent flags from cached UMP state without making a network call. */
    fun refresh(context: Context) {
        if (!AdManager.ADS_ENABLED) {
            _adsConsentGranted.value = false
            _privacyOptionsRequired.value = false
            return
        }
        val info = UserMessagingPlatform.getConsentInformation(context.applicationContext)
        updateState(info)
    }

    /** Retries consent evaluation on resume if an earlier startup attempt failed offline. */
    fun retryConsentIfNeeded(activity: Activity, onAdsAllowed: () -> Unit = {}) {
        if (!AdManager.ADS_ENABLED || activity.isFinishing || activity.isDestroyed) return
        if (lastUpdateSucceeded || misconfiguredThisSession) {
            if (_adsConsentGranted.value) onAdsAllowed()
            return
        }
        if (updateInFlight || !isNetworkAvailable(activity)) return
        gatherConsent(activity) { canRequestAds ->
            if (canRequestAds) onAdsAllowed()
        }
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Requests updated consent info from Google UMP and displays the consent form if required.
     * Calls [onComplete] with whether ad requests are permitted.
     */
    fun gatherConsent(activity: Activity, onComplete: (canRequestAds: Boolean) -> Unit) {
        if (!AdManager.ADS_ENABLED || activity.isFinishing || activity.isDestroyed) {
            _adsConsentGranted.value = false
            _privacyOptionsRequired.value = false
            onComplete(false)
            return
        }
        if (updateInFlight) {
            refresh(activity)
            onComplete(_adsConsentGranted.value)
            return
        }
        updateInFlight = true

        val info = UserMessagingPlatform.getConsentInformation(activity.applicationContext)
        val params = ConsentRequestParameters.Builder().build()

        info.requestConsentInfoUpdate(
            activity,
            params,
            {
                if (activity.isFinishing || activity.isDestroyed) {
                    updateInFlight = false
                    lastUpdateSucceeded = true
                    misconfiguredThisSession = false
                    updateState(info)
                    onComplete(info.canRequestAds())
                    return@requestConsentInfoUpdate
                }
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    updateInFlight = false
                    lastUpdateSucceeded = true
                    misconfiguredThisSession = false
                    if (formError != null) {
                        Log.w(TAG, "UMP consent form error (${formError.errorCode}): ${formError.message}")
                        CrashReporter.recordNonFatalMessage(
                            "ump_consent_form_error",
                            "code=${formError.errorCode} msg=${formError.message}"
                        )
                    }
                    updateState(info)
                    onComplete(info.canRequestAds())
                }
            },
            { requestError ->
                updateInFlight = false
                lastUpdateSucceeded = false
                val code = requestError.errorCode
                if (code == ERROR_CODE_MISCONFIGURATION) {
                    misconfiguredThisSession = true
                }
                if (code !in loggedInfoUpdateFailureCodes) {
                    loggedInfoUpdateFailureCodes = loggedInfoUpdateFailureCodes + code
                    Log.w(TAG, "UMP consent info update failed ($code): ${requestError.message}")
                    CrashReporter.recordNonFatalMessage(
                        "ump_info_update_failed",
                        "code=$code msg=${requestError.message}"
                    )
                }
                updateState(info)
                onComplete(info.canRequestAds())
            },
        )
    }

    /**
     * Opens Google's official privacy options form for users whose region requires it.
     * Calls [onDismissed] with null on success or an error code marker if unavailable/failed.
     */
    fun showPrivacyOptionsForm(activity: Activity, onDismissed: (errorMessage: String?) -> Unit) {
        if (!AdManager.ADS_ENABLED || activity.isFinishing || activity.isDestroyed) {
            onDismissed("ump_unavailable")
            return
        }
        val info = UserMessagingPlatform.getConsentInformation(activity.applicationContext)
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            if (formError != null) {
                Log.w(TAG, "UMP privacy options form error (${formError.errorCode}): ${formError.message}")
                CrashReporter.recordNonFatalMessage(
                    "ump_privacy_options_error",
                    "code=${formError.errorCode} msg=${formError.message}"
                )
            }
            updateState(info)
            onDismissed(formError?.let { "ump_error_${it.errorCode}" })
        }
    }

    /** Opens [PRIVACY_POLICY_URL] in an external browser, copying the URL if no browser is available. */
    fun openPrivacyPolicyWithFallback(context: Context): PrivacyPolicyOpenResult {
        val url = PRIVACY_POLICY_URL.trim()
        if (url.isEmpty()) return PrivacyPolicyOpenResult.FAILED
        val opened = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (opened) return PrivacyPolicyOpenResult.OPENED

        val copied = runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return@runCatching false
            cm.setPrimaryClip(ClipData.newPlainText("Privacy Policy", url))
            true
        }.getOrDefault(false)
        return if (copied) PrivacyPolicyOpenResult.COPIED_FALLBACK else PrivacyPolicyOpenResult.FAILED
    }

    /** Opens [PRIVACY_POLICY_URL] in an external browser if configured. Returns true if launched. */
    fun openPrivacyPolicy(context: Context): Boolean =
        openPrivacyPolicyWithFallback(context) == PrivacyPolicyOpenResult.OPENED

    private fun updateState(info: ConsentInformation) {
        val canRequestAds = info.canRequestAds()
        _adsConsentGranted.value = AdManager.ADS_ENABLED && canRequestAds
        _privacyOptionsRequired.value = AdManager.ADS_ENABLED &&
            info.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        AnalyticsTracker.updateConsent(canRequestAds)
    }
}

/** Walks a [ContextWrapper] chain to find the hosting [Activity], or null in previews/services. */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
