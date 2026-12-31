package com.ravlal.monkeypop.game

internal data class RecoveryOfferOptions(
    val timerExpired: Boolean,
    val canBuyWithCoins: Boolean,
    val canWatchAd: Boolean,
    val coinBalance: Int
) {
    val hasAnyOption: Boolean get() = canBuyWithCoins || canWatchAd

    val analyticsPaymentMethod: String
        get() = when {
            canBuyWithCoins && canWatchAd -> "coins_or_ad"
            canBuyWithCoins -> "coins"
            canWatchAd -> "ad"
            else -> "none"
        }
}

/** Computes available fair recovery options without changing the attempt's offer state. */
internal object RecoveryOfferPolicy {
    fun available(
        timerExpired: Boolean,
        coinOfferAvailable: Boolean,
        adOfferAvailable: Boolean,
        coinBalance: Int,
        coinPrice: Int
    ): RecoveryOfferOptions {
        val safeBalance = coinBalance.coerceAtLeast(0)
        val canBuyWithCoins = coinOfferAvailable && safeBalance >= coinPrice.coerceAtLeast(0)
        return RecoveryOfferOptions(
            timerExpired = timerExpired,
            canBuyWithCoins = canBuyWithCoins,
            canWatchAd = adOfferAvailable,
            coinBalance = safeBalance
        )
    }
}

/** Prevents extra-time recovery from leaving the player stuck at 0 moves with seconds ticking. */
internal object ExtraTimeRecoveryPolicy {
    fun shouldAlsoGrantMoves(remainingMoves: Int, hasQueuedBubble: Boolean): Boolean =
        remainingMoves <= 0 || !hasQueuedBubble
}

/** Keeps double-shooter move accounting accurate when a follow-up shot fails to attach. */
internal object DoubleShooterRules {
    fun shouldRefundMoveOnUnattached(followUpFlying: Boolean): Boolean = !followUpFlying

    fun canFireFollowUp(
        boardCleared: Boolean,
        hasQueuedBubble: Boolean,
        paused: Boolean,
        finishing: Boolean
    ): Boolean = !boardCleared && hasQueuedBubble && !paused && !finishing
}

/** Allows rising-tide pressure without crushing the board onto the launcher. */
internal object RisingTideRules {
    fun canDropRow(root: Int, rowsOnScreen: Int, visibleRows: Int): Boolean =
        root > 0 && rowsOnScreen <= visibleRows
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

internal enum class WatchdogAction {
    NONE,
    TRIGGER_GAME_OVER,
    OFFER_AD_RECOVERY,
    FORCE_LOSS_DIALOG
}

/**
 * Safety net so a finished attempt (0 moves left / empty queue, no shot in flight,
 * no dialog visible) can never remain stuck silently in limbo.
 */
internal class OutOfMovesWatchdog(
    private val triggerAfterMillis: Long = DEFAULT_TRIGGER_MS
) {
    var stuckMillis: Long = 0L
        private set

    fun reset() {
        stuckMillis = 0L
    }

    fun step(
        elapsedMillis: Long,
        shouldMonitor: Boolean,
        awaitingMoves: Boolean,
        adOfferAvailable: Boolean,
        immediateLoss: Boolean
    ): WatchdogAction {
        if (!shouldMonitor) {
            stuckMillis = 0L
            return WatchdogAction.NONE
        }
        stuckMillis += elapsedMillis.coerceAtLeast(0L)
        if (stuckMillis < triggerAfterMillis) return WatchdogAction.NONE
        stuckMillis = 0L
        return when {
            !awaitingMoves -> WatchdogAction.TRIGGER_GAME_OVER
            immediateLoss || !adOfferAvailable -> WatchdogAction.FORCE_LOSS_DIALOG
            else -> WatchdogAction.OFFER_AD_RECOVERY
        }
    }

    companion object {
        const val DEFAULT_TRIGGER_MS = 1_500L
    }
}

/** Keeps row 0 flush with the ceiling bar whenever no hidden rows remain above screen. */
internal object GravityFlipRules {
    data class Step(val nextOffset: Float, val delta: Float, val nextMovesDown: Boolean)

    const val MAX_OFFSET_FRACTION = 0.45f

    fun stepFlip(
        root: Int,
        currentOffset: Float,
        movesDown: Boolean,
        gridHeight: Float
    ): Step {
        if (root <= 0) {
            return Step(nextOffset = 0f, delta = -currentOffset, nextMovesDown = true)
        }
        val maxOffset = gridHeight * MAX_OFFSET_FRACTION
        val raw = currentOffset + if (movesDown) maxOffset else -maxOffset
        val next = raw.coerceIn(0f, maxOffset)
        return Step(nextOffset = next, delta = next - currentOffset, nextMovesDown = !movesDown)
    }

    fun clampToCeiling(root: Int, offset: Float): Float =
        if (root <= 0) 0f else offset
}
