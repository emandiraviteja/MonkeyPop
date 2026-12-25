package com.ravlal.monkeypop.game

internal enum class RecoveryOffer {
    COIN_MOVES,
    AD_MOVES,
    COIN_TIME,
    AD_TIME,
    LOSS
}

/** Chooses one fair recovery step without changing the attempt's offer state. */
internal object RecoveryOfferPolicy {
    fun next(
        timerExpired: Boolean,
        coinOfferAvailable: Boolean,
        adOfferAvailable: Boolean,
        coinBalance: Int,
        coinPrice: Int
    ): RecoveryOffer {
        if (coinOfferAvailable && coinBalance.coerceAtLeast(0) >= coinPrice.coerceAtLeast(0)) {
            return if (timerExpired) RecoveryOffer.COIN_TIME else RecoveryOffer.COIN_MOVES
        }
        if (adOfferAvailable) return if (timerExpired) RecoveryOffer.AD_TIME else RecoveryOffer.AD_MOVES
        return RecoveryOffer.LOSS
    }
}

internal object GameOverPolicy {
    fun shouldIgnoreLoss(
        winStarted: Boolean,
        exitRequested: Boolean,
        lossAlreadyCommitted: Boolean,
        lossAnimationPending: Boolean,
        boardCleared: Boolean,
        isCollectLevel: Boolean
    ): Boolean = winStarted || exitRequested || lossAlreadyCommitted || lossAnimationPending ||
        (boardCleared && !isCollectLevel)
}
