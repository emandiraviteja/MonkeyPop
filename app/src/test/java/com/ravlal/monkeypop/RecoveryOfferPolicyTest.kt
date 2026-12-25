package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.RecoveryOffer
import com.ravlal.monkeypop.game.RecoveryOfferPolicy
import com.ravlal.monkeypop.game.GameOverPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class RecoveryOfferPolicyTest {
    @Test fun movesOfferUsesCoinsAtExactPriceThenAdThenLoss() {
        assertEquals(RecoveryOffer.COIN_MOVES, RecoveryOfferPolicy.next(false, true, true, 50, 50))
        assertEquals(RecoveryOffer.AD_MOVES, RecoveryOfferPolicy.next(false, true, true, 49, 50))
        assertEquals(RecoveryOffer.LOSS, RecoveryOfferPolicy.next(false, false, false, 100, 50))
    }

    @Test fun timerExpiryKeepsBothRecoveryChoicesAsTime() {
        assertEquals(RecoveryOffer.COIN_TIME, RecoveryOfferPolicy.next(true, true, true, 50, 50))
        assertEquals(RecoveryOffer.AD_TIME, RecoveryOfferPolicy.next(true, false, true, 100, 50))
        assertEquals(RecoveryOffer.AD_TIME, RecoveryOfferPolicy.next(true, true, true, 49, 50))
        assertEquals(RecoveryOffer.LOSS, RecoveryOfferPolicy.next(true, false, false, 100, 50))
    }

    @Test fun negativeWalletCannotQualifyForCoinRecovery() {
        assertEquals(RecoveryOffer.AD_MOVES, RecoveryOfferPolicy.next(false, true, true, -1, 50))
    }

    @Test fun winAndResolvedPopBoardTakePrecedenceOverLoss() {
        assertEquals(true, GameOverPolicy.shouldIgnoreLoss(true, false, false, false, false, false))
        assertEquals(true, GameOverPolicy.shouldIgnoreLoss(false, false, false, false, true, false))
        assertEquals(false, GameOverPolicy.shouldIgnoreLoss(false, false, false, false, true, true))
        assertEquals(true, GameOverPolicy.shouldIgnoreLoss(false, false, false, true, false, false))
    }
}
