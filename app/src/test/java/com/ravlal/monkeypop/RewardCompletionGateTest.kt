package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.ads.RewardCompletionGate
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class RewardCompletionGateTest {
    @Test fun grantsOnceAfterEarnAndRejectsLateEarnAfterFinish() {
        val earned = RewardCompletionGate()
        assertTrue(earned.markEarned())
        assertFalse(earned.completeWithoutReward())
        assertFalse(earned.completeWithoutReward())
        assertFalse(earned.markEarned())

        val dismissed = RewardCompletionGate()
        assertTrue(dismissed.completeWithoutReward())
        assertFalse(dismissed.markEarned())
        assertFalse(dismissed.completeWithoutReward())
    }

    @Test fun concurrentCompletionAndRewardCallbackCanResolveOnlyOnce() {
        repeat(100) {
            val gate = RewardCompletionGate()
            val pool = Executors.newFixedThreadPool(2)
            val start = CountDownLatch(1)
            val outcomes = java.util.Collections.synchronizedList(mutableListOf<Boolean>())
            pool.submit { start.await(); outcomes += gate.markEarned() }
            pool.submit { start.await(); outcomes += gate.completeWithoutReward() }
            start.countDown()
            pool.shutdown()
            assertTrue(pool.awaitTermination(1, TimeUnit.SECONDS))
            assertEquals(1, outcomes.count { it })
            assertFalse(gate.markEarned())
            assertFalse(gate.completeWithoutReward())
        }
    }
}
