package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.repository.OneShotTokenGate
import org.junit.Assert.*
import org.junit.Test

class OneShotTokenGateTest {
    @Test fun wheelCompletionTokenCanBeClaimedOnlyOnceAndOldTokensAreRejected() {
        val gate = OneShotTokenGate()
        assertFalse(gate.claim(0))
        assertTrue(gate.claim(1))
        assertFalse(gate.claim(1))
        assertFalse(gate.claim(0))
        assertTrue(gate.claim(2))
    }
}
