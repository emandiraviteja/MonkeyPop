package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.performance.PerformancePolicy
import com.ravlal.monkeypop.services.performance.PerformanceTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceTierTest {

    @Test
    fun resolvesHighTierForStandardHealthyDevice() {
        val tier = PerformancePolicy.resolveTier(
            isLowRamDevice = false,
            memoryClassMb = 256,
            isPowerSaveMode = false,
            isThermalThrottled = false
        )
        assertEquals(PerformanceTier.HIGH, tier)
        assertFalse(tier.disableDecorativeMotion)
    }

    @Test
    fun resolvesHighTierWhenMemoryClassUnknownAndDeviceHealthy() {
        val tier = PerformancePolicy.resolveTier(
            isLowRamDevice = false,
            memoryClassMb = 0,
            isPowerSaveMode = false,
            isThermalThrottled = false
        )
        assertEquals(PerformanceTier.HIGH, tier)
    }

    @Test
    fun resolvesBalancedTierForMidRangeMemory() {
        assertEquals(
            PerformanceTier.BALANCED,
            PerformancePolicy.resolveTier(
                isLowRamDevice = false,
                memoryClassMb = 192,
                isPowerSaveMode = false,
                isThermalThrottled = false
            )
        )
        assertEquals(
            PerformanceTier.BALANCED,
            PerformancePolicy.resolveTier(
                isLowRamDevice = false,
                memoryClassMb = PerformancePolicy.LOW_MEMORY_CLASS_MB,
                isPowerSaveMode = false,
                isThermalThrottled = false
            )
        )
    }

    @Test
    fun resolvesSaverTierForLowRamPowerSaveThermalOrLowMemory() {
        assertEquals(
            PerformanceTier.SAVER,
            PerformancePolicy.resolveTier(true, 512, false, false)
        )
        assertEquals(
            PerformanceTier.SAVER,
            PerformancePolicy.resolveTier(false, 512, true, false)
        )
        assertEquals(
            PerformanceTier.SAVER,
            PerformancePolicy.resolveTier(false, 512, false, true)
        )
        assertEquals(
            PerformanceTier.SAVER,
            PerformancePolicy.resolveTier(false, 96, false, false)
        )
        assertTrue(PerformanceTier.SAVER.disableDecorativeMotion)
    }

    @Test
    fun scalesParticleCountsSafelyWithinBounds() {
        assertEquals(0, PerformancePolicy.scaleParticleCount(0, PerformanceTier.HIGH))
        assertEquals(0, PerformancePolicy.scaleParticleCount(-5, PerformanceTier.SAVER))
        assertEquals(1, PerformancePolicy.scaleParticleCount(1, PerformanceTier.SAVER))

        assertEquals(50, PerformancePolicy.scaleParticleCount(50, PerformanceTier.HIGH))
        assertEquals(30, PerformancePolicy.scaleParticleCount(50, PerformanceTier.BALANCED))
        assertEquals(18, PerformancePolicy.scaleParticleCount(50, PerformanceTier.SAVER))

        assertEquals(6, PerformancePolicy.scaleParticleCount(6, PerformanceTier.HIGH))
        assertEquals(4, PerformancePolicy.scaleParticleCount(6, PerformanceTier.BALANCED))
        assertEquals(2, PerformancePolicy.scaleParticleCount(6, PerformanceTier.SAVER))
    }
}
