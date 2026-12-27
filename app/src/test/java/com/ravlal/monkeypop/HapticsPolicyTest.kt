package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.haptics.HapticsPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticsPolicyTest {

    @Test
    fun shouldTrigger_respectsEnabledAndCooldown() {
        assertFalse(HapticsPolicy.shouldTrigger(enabled = false, nowMs = 1000L, lastTriggeredMs = 0L, cooldownMs = 50L))
        assertTrue(HapticsPolicy.shouldTrigger(enabled = true, nowMs = 1000L, lastTriggeredMs = 0L, cooldownMs = 50L))
        assertFalse(HapticsPolicy.shouldTrigger(enabled = true, nowMs = 1030L, lastTriggeredMs = 1000L, cooldownMs = 50L))
        assertTrue(HapticsPolicy.shouldTrigger(enabled = true, nowMs = 1050L, lastTriggeredMs = 1000L, cooldownMs = 50L))
    }
}
