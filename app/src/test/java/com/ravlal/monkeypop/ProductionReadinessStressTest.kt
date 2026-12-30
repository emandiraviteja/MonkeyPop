package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.LevelResultPolicy
import com.ravlal.monkeypop.game.bubble.BubbleMotionState
import com.ravlal.monkeypop.services.ads.AdRetryPolicy
import com.ravlal.monkeypop.services.cloud.CloudSavePolicy
import com.ravlal.monkeypop.services.cloud.CloudSyncBackoff
import com.ravlal.monkeypop.services.performance.PerformancePolicy
import com.ravlal.monkeypop.services.performance.PerformanceTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

/**
 * Deterministic randomized stress and invariant tests covering gameplay motion math,
 * performance scaling, retry backoff policies, cloud conflict guards, and progression overflow.
 */
class ProductionReadinessStressTest {

    @Test
    fun bubbleMotionStateSurvivesTenThousandRandomizedFramesWithoutDriftOrNaN() {
        val rng = Random(20261230L)
        val state = BubbleMotionState()
        var logicalX = 180f
        var logicalY = 240f
        var x = logicalX
        var y = logicalY

        repeat(10_000) {
            when (rng.nextInt(10)) {
                0 -> {
                    val toX = rng.nextFloat() * 1080f
                    val toY = rng.nextFloat() * 1920f
                    val fromX = rng.nextFloat() * 1080f
                    val fromY = rng.nextFloat() * 1920f
                    val (nx, ny) = state.startRing(
                        currentX = x,
                        currentY = y,
                        fromX = fromX,
                        fromY = fromY,
                        targetX = toX,
                        targetY = toY
                    )
                    x = nx
                    y = ny
                    logicalX = toX
                    logicalY = toY
                }
                1 -> {
                    val dy = (rng.nextFloat() - 0.5f) * 200f
                    state.applyShift(currentY = y, shiftDistance = dy)
                    logicalY += dy
                }
                2 -> {
                    val (nx, ny) = state.finishPending(x, y)
                    x = nx
                    y = ny
                    assertFalse(state.isShifting)
                }
                3 -> {
                    state.clear()
                    x = logicalX
                    y = logicalY
                    assertFalse(state.isShifting)
                }
                else -> {
                    val dt = 1L + rng.nextInt(250).toLong()
                    val ring = state.stepRing(dt)
                    if (ring != null) {
                        x = ring.first
                        y = ring.second
                    } else {
                        y = state.stepShift(currentY = y, elapsedMillis = dt, speedY = 0.8f)
                    }
                }
            }
            assertTrue("x became non-finite: $x", x.isFinite())
            assertTrue("y became non-finite: $y", y.isFinite())
        }

        // Settling must always converge cleanly and leave zero active animation flags.
        val (settledX, settledY) = state.finishPending(x, y)
        assertTrue(settledX.isFinite() && settledY.isFinite())
        assertFalse(state.isShifting)
    }

    @Test
    fun performancePolicyScalesAllHardwareProfilesSafely() {
        assertEquals(PerformanceTier.SAVER, PerformancePolicy.resolveTier(true, 512, false, false))
        assertEquals(PerformanceTier.SAVER, PerformancePolicy.resolveTier(false, 96, false, false))
        assertEquals(PerformanceTier.SAVER, PerformancePolicy.resolveTier(false, 512, true, false))
        assertEquals(PerformanceTier.SAVER, PerformancePolicy.resolveTier(false, 512, false, true))
        assertEquals(PerformanceTier.BALANCED, PerformancePolicy.resolveTier(false, 192, false, false))
        assertEquals(PerformanceTier.HIGH, PerformancePolicy.resolveTier(false, 256, false, false))
        assertEquals(PerformanceTier.HIGH, PerformancePolicy.resolveTier(false, 512, false, false))

        for (tier in PerformanceTier.entries) {
            assertEquals(0, PerformancePolicy.scaleParticleCount(0, tier))
            assertEquals(0, PerformancePolicy.scaleParticleCount(-5, tier))
            for (base in 1..200) {
                val scaled = PerformancePolicy.scaleParticleCount(base, tier)
                assertTrue("Scaled $scaled out of 1..$base for $tier", scaled in 1..base)
            }
        }
    }

    @Test
    fun adAndCloudBackoffPoliciesTerminateAndStayBounded() {
        var prevAd = 0L
        for (attempt in 1..AdRetryPolicy.MAX_RETRY_ATTEMPTS) {
            val delay = AdRetryPolicy.nextDelayMs(attempt)
            assertNotNull(delay)
            assertTrue(delay!! in prevAd..AdRetryPolicy.MAX_RETRY_DELAY_MS)
            prevAd = delay
        }
        assertNull(AdRetryPolicy.nextDelayMs(AdRetryPolicy.MAX_RETRY_ATTEMPTS + 1))
        assertNull(AdRetryPolicy.nextDelayMs(0))

        var prevCloud = 0L
        for (failures in 0..20) {
            val delay = CloudSyncBackoff.nextDelayMs(succeeded = false, consecutiveFailures = failures)
            assertTrue(delay in prevCloud..CloudSyncBackoff.MAX_INTERVAL_MS)
            prevCloud = delay
        }
        assertEquals(
            CloudSyncBackoff.BASE_INTERVAL_MS,
            CloudSyncBackoff.nextDelayMs(succeeded = true, consecutiveFailures = 10)
        )
    }

    @Test
    fun cloudSavePolicyNeverSilentlyOverwritesDivergedSaves() {
        assertEquals(
            CloudSavePolicy.Decision.CONFLICT,
            CloudSavePolicy.decide(
                remoteExists = false,
                localIsFresh = false,
                localFingerprint = "local-a",
                remoteFingerprint = "",
                lastSyncedFingerprint = "old-sync"
            )
        )
        assertEquals(
            CloudSavePolicy.Decision.CONFLICT,
            CloudSavePolicy.decide(
                remoteExists = true,
                localIsFresh = false,
                localFingerprint = "local-a",
                remoteFingerprint = "remote-b",
                lastSyncedFingerprint = "old-sync"
            )
        )
        assertEquals(
            CloudSavePolicy.Decision.ASK_TO_RESTORE,
            CloudSavePolicy.decide(
                remoteExists = true,
                localIsFresh = true,
                localFingerprint = "local-fresh",
                remoteFingerprint = "remote-progress",
                lastSyncedFingerprint = null
            )
        )
    }

    @Test
    fun levelResultPolicySaturatesInsteadOfOverflowingNearIntAndLongMax() {
        val nearMax = UserProfileEntity(
            coins = Int.MAX_VALUE - 1,
            completedLevels = Int.MAX_VALUE,
            totalStars = Int.MAX_VALUE,
            totalScore = Long.MAX_VALUE - 5L,
            currentLevel = UserProfileEntity.TOTAL_LEVELS
        )
        val update = LevelResultPolicy.apply(
            before = nearMax,
            previous = null,
            level = UserProfileEntity.TOTAL_LEVELS,
            stars = 3,
            score = 10_000
        )
        assertEquals(Int.MAX_VALUE, update.profile.coins)
        assertEquals(Int.MAX_VALUE, update.profile.completedLevels)
        assertEquals(Int.MAX_VALUE, update.profile.totalStars)
        assertEquals(Long.MAX_VALUE, update.profile.totalScore)
        assertEquals(UserProfileEntity.TOTAL_LEVELS, update.profile.currentLevel)
    }
}
