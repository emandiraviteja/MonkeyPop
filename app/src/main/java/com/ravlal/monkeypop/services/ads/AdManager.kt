package com.ravlal.monkeypop.services.ads

import android.app.Activity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.BuildConfig
import java.util.UUID

class AdManager(private val activity: Activity) {
    companion object {
        val ADS_ENABLED = BuildConfig.ADS_ENABLED
    }

    enum class Reward(val unit: Int) {
        MOVES(R.string.ad_reward_moves), BANANAS(R.string.ad_reward_bananas), SPIN(R.string.ad_reward_spin)
    }

    private val rewards = mutableMapOf<Reward, RewardedInterstitialAd>()
    private val loading = mutableSetOf<Reward>()
    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var showing = false

    init {
        Reward.entries.forEach(::requestAd)
        requestInterstitial()
    }

    fun requestAd(kind: Reward) {
        if (!ADS_ENABLED) return
        if (rewards.containsKey(kind) || !loading.add(kind)) return
        RewardedInterstitialAd.load(activity, activity.getString(kind.unit), AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) {
                    loading.remove(kind)
                    rewards[kind] = ad
                }
                override fun onAdFailedToLoad(error: LoadAdError) { loading.remove(kind) }
            })
    }

    fun showRewardAd(kind: Reward, listener: AdRewardListener): Boolean {
        if (!ADS_ENABLED) return false
        if (showing || activity.isFinishing || activity.isDestroyed) return false
        val ad = rewards.remove(kind) ?: run { requestAd(kind); return false }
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
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = finish()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = finish()
        }
        try {
            ad.show(activity) {
                if (completion.markEarned()) listener.onEarnReward(transactionId)
            }
        } catch (_: RuntimeException) {
            finish()
        }
        return true
    }

    private fun requestInterstitial() {
        if (!ADS_ENABLED) return
        if (interstitial != null || interstitialLoading) return
        interstitialLoading = true
        InterstitialAd.load(activity, activity.getString(R.string.ad_level_interstitial),
            AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitialLoading = false; interstitial = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { interstitialLoading = false }
            })
    }

    /** Show only at a natural break, otherwise continue immediately. */
    fun showLevelInterstitial(onFinished: () -> Unit) {
        if (!ADS_ENABLED) {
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
            override fun onAdDismissedFullScreenContent() = finish()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = finish()
        }
        try { ad.show(activity) } catch (_: RuntimeException) { finish() }
    }

    interface AdRewardListener {
        fun onEarnReward(transactionId: String)
        fun onLossReward()
    }
}
