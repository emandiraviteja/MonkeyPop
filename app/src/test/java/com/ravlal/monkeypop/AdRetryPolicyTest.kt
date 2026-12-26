package com.ravlal.monkeypop

import com.ravlal.monkeypop.services.ads.AdRetryPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdRetryPolicyTest {

    @Test
    fun nonPositiveAttemptReturnsNull() {
        assertNull(AdRetryPolicy.nextDelayMs(0))
        assertNull(AdRetryPolicy.nextDelayMs(-1))
        assertNull(AdRetryPolicy.nextDelayMs(Int.MIN_VALUE))
    }

    @Test
    fun exponentialBackoffCapsAtMaxDelay() {
        assertEquals(15_000L, AdRetryPolicy.nextDelayMs(1))
        assertEquals(30_000L, AdRetryPolicy.nextDelayMs(2))
        assertEquals(60_000L, AdRetryPolicy.nextDelayMs(3))
        assertEquals(120_000L, AdRetryPolicy.nextDelayMs(4))
        assertEquals(120_000L, AdRetryPolicy.nextDelayMs(5))
    }

    @Test
    fun attemptBeyondMaxRetriesReturnsNull() {
        assertNull(AdRetryPolicy.nextDelayMs(AdRetryPolicy.MAX_RETRY_ATTEMPTS + 1))
        assertNull(AdRetryPolicy.nextDelayMs(100))
    }
}
