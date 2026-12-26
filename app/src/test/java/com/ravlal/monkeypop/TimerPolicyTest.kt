package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.timer.LivesTimerClock
import com.ravlal.monkeypop.services.timer.WheelTimerPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerPolicyTest {

    @Test
    fun livesTimerPreservesPartialProgressOnBackwardClockRollback() {
        val cooldown = 30 * 60_000L
        val savedLeft = 7 * 60_000L
        val now = 1_000_000_000L
        // Simulated backward jump of 1 hour -> endTime looks 67m in the future.
        val futureEndTime = now + 67 * 60_000L
        assertEquals(
            savedLeft,
            LivesTimerClock.resolveRemainingMillis(now, futureEndTime, savedLeft, cooldown)
        )
    }

    @Test
    fun livesTimerReturnsElapsedNegativeWhenCooldownExpired() {
        val cooldown = 30 * 60_000L
        val now = 1_000_000_000L
        val expiredEndTime = now - 5 * 60_000L
        assertEquals(
            -5 * 60_000L,
            LivesTimerClock.resolveRemainingMillis(now, expiredEndTime, cooldown, cooldown)
        )
    }

    @Test
    fun wheelTimerReanchorsInsteadOfGrantingFreeSpinOnClockRollback() {
        val cooldown = 24 * 3_600_000L
        val now = 1_000_000_000L
        val futureSpin = now + 5 * 60_000L // > 60s rollback
        assertEquals(
            WheelTimerPolicy.Evaluation.REANCHOR_CLOCK,
            WheelTimerPolicy.evaluate(now, futureSpin, cooldown)
        )
    }

    @Test
    fun wheelTimerReadyAndCooldownStatesWorkNormally() {
        val cooldown = 24 * 3_600_000L
        val now = 1_000_000_000L
        assertEquals(WheelTimerPolicy.Evaluation.READY, WheelTimerPolicy.evaluate(now, 0L, cooldown))
        assertEquals(WheelTimerPolicy.Evaluation.COOLDOWN, WheelTimerPolicy.evaluate(now, now - 3_600_000L, cooldown))
        assertEquals(WheelTimerPolicy.Evaluation.READY, WheelTimerPolicy.evaluate(now, now - cooldown, cooldown))
    }
}
