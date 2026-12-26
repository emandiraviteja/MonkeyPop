package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.repository.CheckpointWriteGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckpointWriteGateTest {
    @Test
    fun invalidatedAttemptCannotWriteAfterRestartOrWinClear() {
        val gate = CheckpointWriteGate()
        val previousAttempt = gate.invalidate()
        val currentAttempt = gate.invalidate()
        val writes = mutableListOf<String>()

        assertFalse(gate.runIfCurrent(previousAttempt) { writes += "stale" })
        assertTrue(gate.runIfCurrent(currentAttempt) { writes += "current" })
        assertEquals(listOf("current"), writes)
    }

    @Test
    fun writeAndInvalidationKeepDatabaseOrdering() {
        val gate = CheckpointWriteGate()
        val attempt = gate.invalidate()
        val writes = mutableListOf<String>()

        assertTrue(gate.runIfCurrent(attempt) { writes += "save" })
        val clearedAttempt = gate.invalidate()
        assertFalse(gate.runIfCurrent(attempt) { writes += "late-save" })
        assertTrue(gate.runIfCurrent(clearedAttempt) { writes += "clear" })
        assertEquals(listOf("save", "clear"), writes)
    }
}
