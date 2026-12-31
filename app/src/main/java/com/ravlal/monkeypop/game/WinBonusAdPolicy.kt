package com.ravlal.monkeypop.game

import com.ravlal.monkeypop.data.local.UserProfileEntity

/**
 * Pure policy rules for the opt-in Win dialog rewarded video bonus banana boost.
 * Watching the ad adds a flat [UserProfileEntity.WIN_BONUS_AD_REWARD] bonus (+7)
 * on first-clear wins (e.g. 3 base + 7 bonus = 10 total) when base reward > 0.
 */
internal object WinBonusAdPolicy {
    fun bonusAmount(baseCoinReward: Int): Int =
        if (baseCoinReward > 0) UserProfileEntity.WIN_BONUS_AD_REWARD else 0

    fun canShowOffer(
        adsEnabled: Boolean,
        adLoaded: Boolean,
        alreadyClaimed: Boolean,
        baseCoinReward: Int
    ): Boolean = adsEnabled && adLoaded && !alreadyClaimed && baseCoinReward > 0

    fun canTriggerClaim(
        adsEnabled: Boolean,
        alreadyClaimed: Boolean,
        inFlight: Boolean,
        leaving: Boolean
    ): Boolean = adsEnabled && !alreadyClaimed && !inFlight && !leaving
}
