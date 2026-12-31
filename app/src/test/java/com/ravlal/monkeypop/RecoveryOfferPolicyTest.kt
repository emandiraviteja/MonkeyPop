package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.DoubleShooterRules
import com.ravlal.monkeypop.game.ExtraTimeRecoveryPolicy
import com.ravlal.monkeypop.game.GravityFlipRules
import com.ravlal.monkeypop.game.OutOfMovesWatchdog
import com.ravlal.monkeypop.game.RecoveryOfferOptions
import com.ravlal.monkeypop.game.RecoveryOfferPolicy
import com.ravlal.monkeypop.game.GameOverPolicy
import com.ravlal.monkeypop.game.RisingTideRules
import com.ravlal.monkeypop.game.WatchdogAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecoveryOfferPolicyTest {
    @Test fun movesOfferShowsBothOptionsWhenAffordableAndBothAvailable() {
        val both = RecoveryOfferPolicy.available(false, true, true, 60, 60)
        assertEquals(RecoveryOfferOptions(false, true, true, 60), both)
        assertTrue(both.hasAnyOption)
        assertEquals("coins_or_ad", both.analyticsPaymentMethod)

        val adOnlyLowCoins = RecoveryOfferPolicy.available(false, true, true, 59, 60)
        assertEquals(RecoveryOfferOptions(false, false, true, 59), adOnlyLowCoins)
        assertTrue(adOnlyLowCoins.hasAnyOption)
        assertEquals("ad", adOnlyLowCoins.analyticsPaymentMethod)

        val coinsOnlyAfterAd = RecoveryOfferPolicy.available(false, true, false, 100, 60)
        assertEquals(RecoveryOfferOptions(false, true, false, 100), coinsOnlyAfterAd)
        assertTrue(coinsOnlyAfterAd.hasAnyOption)
        assertEquals("coins", coinsOnlyAfterAd.analyticsPaymentMethod)

        val adOnlyAfterCoins = RecoveryOfferPolicy.available(false, false, true, 100, 60)
        assertEquals(RecoveryOfferOptions(false, false, true, 100), adOnlyAfterCoins)
        assertTrue(adOnlyAfterCoins.hasAnyOption)
        assertEquals("ad", adOnlyAfterCoins.analyticsPaymentMethod)

        val noneLeft = RecoveryOfferPolicy.available(false, false, false, 100, 60)
        assertFalse(noneLeft.hasAnyOption)
        assertEquals("none", noneLeft.analyticsPaymentMethod)

        val noneAffordableNoAd = RecoveryOfferPolicy.available(false, true, false, 59, 60)
        assertFalse(noneAffordableNoAd.hasAnyOption)
        assertEquals("none", noneAffordableNoAd.analyticsPaymentMethod)
    }

    @Test fun timerExpiryKeepsBothRecoveryChoicesAsTime() {
        val both = RecoveryOfferPolicy.available(true, true, true, 60, 60)
        assertEquals(RecoveryOfferOptions(true, true, true, 60), both)
        assertEquals("coins_or_ad", both.analyticsPaymentMethod)

        val adOnlyAfterCoins = RecoveryOfferPolicy.available(true, false, true, 100, 60)
        assertEquals(RecoveryOfferOptions(true, false, true, 100), adOnlyAfterCoins)

        val coinsOnlyAfterAd = RecoveryOfferPolicy.available(true, true, false, 100, 60)
        assertEquals(RecoveryOfferOptions(true, true, false, 100), coinsOnlyAfterAd)

        val adOnlyLowCoins = RecoveryOfferPolicy.available(true, true, true, 59, 60)
        assertEquals(RecoveryOfferOptions(true, false, true, 59), adOnlyLowCoins)

        val noneLeft = RecoveryOfferPolicy.available(true, false, false, 100, 60)
        assertFalse(noneLeft.hasAnyOption)
    }

    @Test fun negativeWalletCannotQualifyForCoinRecovery() {
        val result = RecoveryOfferPolicy.available(false, true, true, -1, 60)
        assertEquals(RecoveryOfferOptions(false, false, true, 0), result)
        assertFalse(result.canBuyWithCoins)
        assertTrue(result.canWatchAd)
    }

    @Test fun winAndResolvedPopBoardTakePrecedenceOverLoss() {
        assertEquals(true, GameOverPolicy.shouldIgnoreLoss(true, false, false, false, false, false))
        assertEquals(true, GameOverPolicy.shouldIgnoreLoss(false, false, false, false, true, false))
        assertEquals(false, GameOverPolicy.shouldIgnoreLoss(false, false, false, false, true, true))
        assertEquals(true, GameOverPolicy.shouldIgnoreLoss(false, false, false, true, false, false))
    }

    @Test fun watchdogTriggersGameOverWhenNotAwaitingMoves() {
        val watchdog = OutOfMovesWatchdog(triggerAfterMillis = 1_500L)
        assertEquals(WatchdogAction.NONE, watchdog.step(1_000L, true, false, true, false))
        assertEquals(WatchdogAction.TRIGGER_GAME_OVER, watchdog.step(500L, true, false, true, false))
        assertEquals(0L, watchdog.stuckMillis)
    }

    @Test fun watchdogOffersAdThenForcesLossWhenAwaitingMoves() {
        val watchdog = OutOfMovesWatchdog(triggerAfterMillis = 1_500L)
        assertEquals(WatchdogAction.OFFER_AD_RECOVERY, watchdog.step(1_500L, true, true, true, false))
        assertEquals(WatchdogAction.FORCE_LOSS_DIALOG, watchdog.step(1_500L, true, true, false, false))
        assertEquals(WatchdogAction.FORCE_LOSS_DIALOG, watchdog.step(1_500L, true, true, true, true))
    }

    @Test fun watchdogResetsWhenConditionClears() {
        val watchdog = OutOfMovesWatchdog(triggerAfterMillis = 1_500L)
        assertEquals(WatchdogAction.NONE, watchdog.step(1_200L, true, true, false, false))
        assertEquals(WatchdogAction.NONE, watchdog.step(100L, false, true, false, false))
        assertEquals(0L, watchdog.stuckMillis)
    }

    @Test fun gravityFlipNeverCreatesCeilingGapAtRootZero() {
        val gridHeight = 100f
        val fromZero = GravityFlipRules.stepFlip(root = 0, currentOffset = 0f, movesDown = true, gridHeight = gridHeight)
        assertEquals(0f, fromZero.nextOffset, 0.001f)
        assertEquals(0f, fromZero.delta, 0.001f)
        assertEquals(true, fromZero.nextMovesDown)

        val pullBack = GravityFlipRules.stepFlip(root = 0, currentOffset = 45f, movesDown = true, gridHeight = gridHeight)
        assertEquals(0f, pullBack.nextOffset, 0.001f)
        assertEquals(-45f, pullBack.delta, 0.001f)
        assertEquals(true, pullBack.nextMovesDown)

        assertEquals(0f, GravityFlipRules.clampToCeiling(root = 0, offset = 45f), 0.001f)
        assertEquals(45f, GravityFlipRules.clampToCeiling(root = 2, offset = 45f), 0.001f)
    }

    @Test fun gravityFlipOscillatesWhenHiddenRowsExistAboveScreen() {
        val gridHeight = 100f
        val down = GravityFlipRules.stepFlip(root = 3, currentOffset = 0f, movesDown = true, gridHeight = gridHeight)
        assertEquals(45f, down.nextOffset, 0.001f)
        assertEquals(45f, down.delta, 0.001f)
        assertEquals(false, down.nextMovesDown)

        val up = GravityFlipRules.stepFlip(root = 3, currentOffset = down.nextOffset, movesDown = down.nextMovesDown, gridHeight = gridHeight)
        assertEquals(0f, up.nextOffset, 0.001f)
        assertEquals(-45f, up.delta, 0.001f)
        assertEquals(true, up.nextMovesDown)
    }

    @Test fun extraTimeRecoveryGrantsMovesWhenMovesOrQueueAreEmpty() {
        assertEquals(true, ExtraTimeRecoveryPolicy.shouldAlsoGrantMoves(remainingMoves = 0, hasQueuedBubble = true))
        assertEquals(true, ExtraTimeRecoveryPolicy.shouldAlsoGrantMoves(remainingMoves = -1, hasQueuedBubble = true))
        assertEquals(true, ExtraTimeRecoveryPolicy.shouldAlsoGrantMoves(remainingMoves = 2, hasQueuedBubble = false))
        assertEquals(false, ExtraTimeRecoveryPolicy.shouldAlsoGrantMoves(remainingMoves = 2, hasQueuedBubble = true))
    }

    @Test fun doubleShooterRulesGuardFollowUpAndPreventFreeRefund() {
        assertEquals(true, DoubleShooterRules.shouldRefundMoveOnUnattached(followUpFlying = false))
        assertEquals(false, DoubleShooterRules.shouldRefundMoveOnUnattached(followUpFlying = true))

        assertEquals(
            true,
            DoubleShooterRules.canFireFollowUp(boardCleared = false, hasQueuedBubble = true, paused = false, finishing = false)
        )
        assertEquals(
            false,
            DoubleShooterRules.canFireFollowUp(boardCleared = true, hasQueuedBubble = true, paused = false, finishing = false)
        )
        assertEquals(
            false,
            DoubleShooterRules.canFireFollowUp(boardCleared = false, hasQueuedBubble = true, paused = true, finishing = false)
        )
        assertEquals(
            false,
            DoubleShooterRules.canFireFollowUp(boardCleared = false, hasQueuedBubble = true, paused = false, finishing = true)
        )
        assertEquals(
            false,
            DoubleShooterRules.canFireFollowUp(boardCleared = false, hasQueuedBubble = false, paused = false, finishing = false)
        )
    }

    @Test fun risingTideClampsDropPastVisibleRows() {
        assertEquals(true, RisingTideRules.canDropRow(root = 3, rowsOnScreen = 10, visibleRows = 11))
        assertEquals(true, RisingTideRules.canDropRow(root = 3, rowsOnScreen = 11, visibleRows = 11))
        assertEquals(false, RisingTideRules.canDropRow(root = 3, rowsOnScreen = 12, visibleRows = 11))
        assertEquals(false, RisingTideRules.canDropRow(root = 0, rowsOnScreen = 8, visibleRows = 11))
    }
}
