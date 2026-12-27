package com.ravlal.monkeypop.game

/**
 * Pure policy rules for the opt-in Win dialog rewarded video 2x banana boost.
 * Watching the ad adds an extra [bonusAmount] equal to the base level reward
 * (e.g. +2 earned + +2 bonus = +4 total) and is only offered when base reward > 0.
 */
internal object WinBonusAdPolicy {
    fun bonusAmount(baseCoinReward: Int): Int = baseCoinReward.coerceAtLeast(0)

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
