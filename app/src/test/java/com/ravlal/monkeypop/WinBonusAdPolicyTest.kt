package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.WinBonusAdPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WinBonusAdPolicyTest {

    @Test
    fun bonusAmount_returnsConfiguredFlatBonusForPositiveBaseReward() {
        assertEquals(0, WinBonusAdPolicy.bonusAmount(0))
        assertEquals(0, WinBonusAdPolicy.bonusAmount(-5))
        assertEquals(7, WinBonusAdPolicy.bonusAmount(3))
        assertEquals(7, WinBonusAdPolicy.bonusAmount(13))
    }

    @Test
    fun canShowOffer_requiresAdsEnabledLoadedUnclaimedAndPositiveReward() {
        assertTrue(
            WinBonusAdPolicy.canShowOffer(
                adsEnabled = true,
                adLoaded = true,
                alreadyClaimed = false,
                baseCoinReward = 2
            )
        )
        assertFalse(
            WinBonusAdPolicy.canShowOffer(
                adsEnabled = true,
                adLoaded = true,
                alreadyClaimed = false,
                baseCoinReward = 0
            )
        )
        assertFalse(
            WinBonusAdPolicy.canShowOffer(
                adsEnabled = false,
                adLoaded = true,
                alreadyClaimed = false,
                baseCoinReward = 2
            )
        )
        assertFalse(
            WinBonusAdPolicy.canShowOffer(
                adsEnabled = true,
                adLoaded = false,
                alreadyClaimed = false,
                baseCoinReward = 2
            )
        )
        assertFalse(
            WinBonusAdPolicy.canShowOffer(
                adsEnabled = true,
                adLoaded = true,
                alreadyClaimed = true,
                baseCoinReward = 2
            )
        )
    }

    @Test
    fun canTriggerClaim_blocksDuplicateInFlightOrLeavingTaps() {
        assertTrue(
            WinBonusAdPolicy.canTriggerClaim(
                adsEnabled = true,
                alreadyClaimed = false,
                inFlight = false,
                leaving = false
            )
        )
        assertFalse(
            WinBonusAdPolicy.canTriggerClaim(
                adsEnabled = false,
                alreadyClaimed = false,
                inFlight = false,
                leaving = false
            )
        )
        assertFalse(
            WinBonusAdPolicy.canTriggerClaim(
                adsEnabled = true,
                alreadyClaimed = true,
                inFlight = false,
                leaving = false
            )
        )
        assertFalse(
            WinBonusAdPolicy.canTriggerClaim(
                adsEnabled = true,
                alreadyClaimed = false,
                inFlight = true,
                leaving = false
            )
        )
        assertFalse(
            WinBonusAdPolicy.canTriggerClaim(
                adsEnabled = true,
                alreadyClaimed = false,
                inFlight = false,
                leaving = true
            )
        )
    }
}
