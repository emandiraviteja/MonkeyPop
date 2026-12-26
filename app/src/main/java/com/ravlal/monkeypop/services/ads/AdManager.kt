package com.ravlal.monkeypop.services.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.ravlal.monkeypop.BuildConfig
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.monkeypop.services.diagnostics.CrashReporter
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

internal object AdRetryPolicy {
    const val INITIAL_RETRY_DELAY_MS = 15_000L
    const val MAX_RETRY_DELAY_MS = 120_000L
    const val MAX_RETRY_ATTEMPTS = 5

    /** Returns backoff delay in ms for 1-based [attempt], or null once retries are exhausted. */
    fun nextDelayMs(attempt: Int): Long? {
        if (attempt < 1 || attempt > MAX_RETRY_ATTEMPTS) return null
        val shift = (attempt - 1).coerceIn(0, 4)
        return (INITIAL_RETRY_DELAY_MS shl shift).coerceAtMost(MAX_RETRY_DELAY_MS)
    }
}

class AdManager(private val activity: Activity) {
    companion object {
        private const val TAG = "AdManager"
        val ADS_ENABLED = BuildConfig.ADS_ENABLED
    }

    enum class Reward(val unit: Int) {
        MOVES(R.string.ad_reward_moves),
        BANANAS(R.string.ad_reward_bananas),
        SPIN(R.string.ad_reward_spin),
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val rewards = mutableMapOf<Reward, RewardedInterstitialAd>()
    private val loading = mutableSetOf<Reward>()
    private val rewardRetryAttempts = mutableMapOf<Reward, Int>()
    private val rewardRetryRunnables = mutableMapOf<Reward, Runnable>()
    private val reportedErrorKeys = ConcurrentHashMap.newKeySet<String>()
    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var interstitialRetryAttempts = 0
    private var interstitialRetryRunnable: Runnable? = null
    private var sdkInitialized = false
    private var destroyed = false
    private var showing = false
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private fun reportAdErrorOnce(key: String, message: String) {
        if (reportedErrorKeys.add(key)) {
            CrashReporter.recordNonFatalMessage("ad_error", message, mapOf("ad_key" to key))
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = activity.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun registerNetworkCallbackOnce() {
        if (networkCallback != null || !ADS_ENABLED) return
        val cm = activity.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mainHandler.post {
                    if (destroyed || !sdkInitialized) return@post
                    Reward.entries.forEach { kind ->
                        if (!rewards.containsKey(kind) && !loading.contains(kind)) {
                            rewardRetryAttempts[kind] = 0
                            requestAd(kind)
                        }
                    }
                    if (interstitial == null && !interstitialLoading) {
                        interstitialRetryAttempts = 0
                        requestInterstitial()
                    }
                }
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm.registerNetworkCallback(request, callback)
            connectivityManager = cm
            networkCallback = callback
        }
    }

    /** Call once MobileAds.initialize completes so ad requests never race SDK startup. */
    fun onMobileAdsInitialized() {
        if (destroyed || !ADS_ENABLED) return
        sdkInitialized = true
        registerNetworkCallbackOnce()
        Reward.entries.forEach(::requestAd)
        requestInterstitial()
    }

    fun requestAd(kind: Reward) {
        if (destroyed || !ADS_ENABLED || !sdkInitialized) return
        if (rewards.containsKey(kind) || !loading.add(kind)) return
        rewardRetryRunnables.remove(kind)?.let(mainHandler::removeCallbacks)
        val placement = kind.name.lowercase()
        AnalyticsTracker.log(
            Event.AD_REQUESTED,
            mapOf(Parameter.AD_FORMAT to "rewarded_interstitial", Parameter.AD_PLACEMENT to placement)
        )
        RewardedInterstitialAd.load(
            activity,
            activity.getString(kind.unit),
            AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) {
                    loading.remove(kind)
                    rewardRetryAttempts[kind] = 0
                    if (destroyed) return
                    rewards[kind] = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading.remove(kind)
                    val msg = "RewardedInterstitial($kind) failed to load: code=${error.code} domain=${error.domain} msg=${error.message}"
                    Log.w(TAG, msg)
                    AnalyticsTracker.log(
                        Event.AD_LOAD_FAILED,
                        mapOf(
                            Parameter.AD_FORMAT to "rewarded_interstitial",
                            Parameter.AD_PLACEMENT to placement,
                            Parameter.ERROR_CODE to error.code,
                        )
                    )
                    reportAdErrorOnce("reward_load_${kind.name}_${error.code}", msg)
                    scheduleRewardRetry(kind)
                }
            },
        )
    }

    private fun scheduleRewardRetry(kind: Reward) {
        if (destroyed || !ADS_ENABLED || activity.isFinishing || activity.isDestroyed) return
        if (!isNetworkAvailable()) return
        val attempt = (rewardRetryAttempts[kind] ?: 0) + 1
        rewardRetryAttempts[kind] = attempt
        val delay = AdRetryPolicy.nextDelayMs(attempt) ?: return
        val runnable = Runnable {
            rewardRetryRunnables.remove(kind)
            requestAd(kind)
        }
        rewardRetryRunnables.put(kind, runnable)?.let(mainHandler::removeCallbacks)
        mainHandler.postDelayed(runnable, delay)
    }

    fun hasRewardAd(kind: Reward): Boolean = !destroyed && ADS_ENABLED && rewards.containsKey(kind)

    fun showRewardAd(kind: Reward, listener: AdRewardListener): Boolean {
        if (destroyed || !ADS_ENABLED) return false
        if (showing || activity.isFinishing || activity.isDestroyed) return false
        val ad = rewards.remove(kind) ?: run {
            requestAd(kind)
            return false
        }
        showing = true
        val transactionId = UUID.randomUUID().toString()
        val completion = RewardCompletionGate()
        var finished = false
        fun finish() {
            if (finished) return
            finished = true
            val notEarned = completion.completeWithoutReward()
            showing = false
            try {
                if (notEarned) listener.onLossReward()
            } finally {
                requestAd(kind)
            }
        }
        val placement = kind.name.lowercase()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                AnalyticsTracker.log(
                    Event.AD_SHOWN,
                    mapOf(Parameter.AD_FORMAT to "rewarded_interstitial", Parameter.AD_PLACEMENT to placement)
                )
            }
            override fun onAdImpression() {
                AnalyticsTracker.log(
                    Event.AD_IMPRESSION,
                    mapOf(Parameter.AD_FORMAT to "rewarded_interstitial", Parameter.AD_PLACEMENT to placement)
                )
            }
            override fun onAdClicked() {
                AnalyticsTracker.log(
                    Event.AD_CLICKED,
                    mapOf(Parameter.AD_FORMAT to "rewarded_interstitial", Parameter.AD_PLACEMENT to placement)
                )
            }
            override fun onAdDismissedFullScreenContent() {
                AnalyticsTracker.log(
                    Event.AD_DISMISSED,
                    mapOf(Parameter.AD_FORMAT to "rewarded_interstitial", Parameter.AD_PLACEMENT to placement)
                )
                finish()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                val msg = "RewardedInterstitial($kind) failed to show: code=${error.code} msg=${error.message}"
                Log.w(TAG, msg)
                AnalyticsTracker.log(
                    Event.AD_FAILED_TO_SHOW,
                    mapOf(
                        Parameter.AD_FORMAT to "rewarded_interstitial",
                        Parameter.AD_PLACEMENT to placement,
                        Parameter.ERROR_CODE to error.code,
                    )
                )
                reportAdErrorOnce("reward_show_${kind.name}_${error.code}", msg)
                finish()
            }
        }
        try {
            ad.show(activity) {
                if (completion.markEarned()) {
                    AnalyticsTracker.log(
                        Event.AD_REWARD_GRANTED,
                        mapOf(Parameter.AD_FORMAT to "rewarded_interstitial", Parameter.AD_PLACEMENT to placement)
                    )
                    listener.onEarnReward(transactionId)
                }
            }
        } catch (e: RuntimeException) {
            Log.w(TAG, "RewardedInterstitial($kind) show threw", e)
            CrashReporter.recordNonFatal("reward_show_exception", e, mapOf("kind" to kind.name))
            finish()
        }
        return true
    }

    private fun requestInterstitial() {
        if (destroyed || !ADS_ENABLED || !sdkInitialized) return
        if (interstitial != null || interstitialLoading) return
        interstitialRetryRunnable?.let(mainHandler::removeCallbacks)
        interstitialRetryRunnable = null
        interstitialLoading = true
        AnalyticsTracker.log(
            Event.AD_REQUESTED,
            mapOf(Parameter.AD_FORMAT to "interstitial", Parameter.AD_PLACEMENT to "level_break")
        )
        InterstitialAd.load(
            activity,
            activity.getString(R.string.ad_level_interstitial),
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialLoading = false
                    interstitialRetryAttempts = 0
                    if (destroyed) return
                    interstitial = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialLoading = false
                    val msg = "Interstitial failed to load: code=${error.code} domain=${error.domain} msg=${error.message}"
                    Log.w(TAG, msg)
                    AnalyticsTracker.log(
                        Event.AD_LOAD_FAILED,
                        mapOf(
                            Parameter.AD_FORMAT to "interstitial",
                            Parameter.AD_PLACEMENT to "level_break",
                            Parameter.ERROR_CODE to error.code,
                        )
                    )
                    reportAdErrorOnce("interstitial_load_${error.code}", msg)
                    scheduleInterstitialRetry()
                }
            },
        )
    }

    private fun scheduleInterstitialRetry() {
        if (destroyed || !ADS_ENABLED || activity.isFinishing || activity.isDestroyed) return
        if (!isNetworkAvailable()) return
        interstitialRetryAttempts++
        val delay = AdRetryPolicy.nextDelayMs(interstitialRetryAttempts) ?: return
        val runnable = Runnable {
            interstitialRetryRunnable = null
            requestInterstitial()
        }
        interstitialRetryRunnable?.let(mainHandler::removeCallbacks)
        interstitialRetryRunnable = runnable
        mainHandler.postDelayed(runnable, delay)
    }

    /** Show only at a natural break, otherwise continue immediately. */
    fun showLevelInterstitial(onFinished: () -> Unit) {
        if (destroyed || !ADS_ENABLED) {
            onFinished()
            return
        }
        val ad = interstitial
        if (ad == null || showing || activity.isFinishing || activity.isDestroyed) {
            requestInterstitial()
            onFinished()
            return
        }
        interstitial = null
        showing = true
        var finished = false
        fun finish() {
            if (finished) return
            finished = true
            showing = false
            requestInterstitial()
            onFinished()
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                AnalyticsTracker.log(
                    Event.AD_SHOWN,
                    mapOf(Parameter.AD_FORMAT to "interstitial", Parameter.AD_PLACEMENT to "level_break")
                )
            }
            override fun onAdImpression() {
                AnalyticsTracker.log(
                    Event.AD_IMPRESSION,
                    mapOf(Parameter.AD_FORMAT to "interstitial", Parameter.AD_PLACEMENT to "level_break")
                )
            }
            override fun onAdClicked() {
                AnalyticsTracker.log(
                    Event.AD_CLICKED,
                    mapOf(Parameter.AD_FORMAT to "interstitial", Parameter.AD_PLACEMENT to "level_break")
                )
            }
            override fun onAdDismissedFullScreenContent() {
                AnalyticsTracker.log(
                    Event.AD_DISMISSED,
                    mapOf(Parameter.AD_FORMAT to "interstitial", Parameter.AD_PLACEMENT to "level_break")
                )
                finish()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                val msg = "Interstitial failed to show: code=${error.code} msg=${error.message}"
                Log.w(TAG, msg)
                AnalyticsTracker.log(
                    Event.AD_FAILED_TO_SHOW,
                    mapOf(
                        Parameter.AD_FORMAT to "interstitial",
                        Parameter.AD_PLACEMENT to "level_break",
                        Parameter.ERROR_CODE to error.code,
                    )
                )
                reportAdErrorOnce("interstitial_show_${error.code}", msg)
                finish()
            }
        }
        try {
            ad.show(activity)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Interstitial show threw", e)
            CrashReporter.recordNonFatal("interstitial_show_exception", e)
            finish()
        }
    }

    fun destroy() {
        destroyed = true
        networkCallback?.let { cb ->
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        connectivityManager = null
        rewardRetryRunnables.values.forEach(mainHandler::removeCallbacks)
        rewardRetryRunnables.clear()
        interstitialRetryRunnable?.let(mainHandler::removeCallbacks)
        interstitialRetryRunnable = null
        rewards.clear()
        loading.clear()
        interstitial = null
    }

    interface AdRewardListener {
        fun onEarnReward(transactionId: String)
        fun onLossReward()
    }
}
