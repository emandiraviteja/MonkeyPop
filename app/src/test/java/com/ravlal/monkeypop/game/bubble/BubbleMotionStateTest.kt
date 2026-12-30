package com.ravlal.monkeypop.game.bubble

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleMotionStateTest {

    @Test
    fun sameFrameRingMoveAndShiftDown_finishesAtShiftedTarget() {
        val state = BubbleMotionState()
        var (x, y) = state.startRing(
            currentX = 100f,
            currentY = 200f,
            fromX = 50f,
            fromY = 120f,
            targetX = 100f,
            targetY = 200f
        )
        assertEquals(50f, x, 0.001f)
        assertEquals(120f, y, 0.001f)

        state.applyShift(currentY = y, shiftDistance = 80f)
        assertTrue(state.isShifting)

        // Advance through ring animation (300ms).
        val mid = state.stepRing(150L)!!
        x = mid.first
        y = mid.second
        assertEquals(75f, x, 0.001f)
        assertEquals(160f, y, 0.001f)

        val end = state.stepRing(150L)!!
        x = end.first
        y = end.second
        assertEquals(100f, x, 0.001f)
        assertEquals(200f, y, 0.001f)

        // Advance past shift-down delay and complete shift.
        y = state.stepShift(y, elapsedMillis = 900L, speedY = 3f)
        assertEquals(280f, y, 0.001f)
        assertFalse(state.isShifting)
    }

    @Test
    fun ringMoveUpWithEqualDownShift_isNotDropped() {
        val state = BubbleMotionState()
        val (startX, startY) = state.startRing(
            currentX = 100f,
            currentY = 200f,
            fromX = 150f,
            fromY = 280f,
            targetX = 100f,
            targetY = 200f
        )
        state.applyShift(currentY = startY, shiftDistance = 80f)

        val (settledX, settledY) = state.finishPending(startX, startY)
        assertEquals(100f, settledX, 0.001f)
        assertEquals(280f, settledY, 0.001f)
        assertFalse(state.isShifting)
    }

    @Test
    fun ringMoveDownWithEqualUpShift_isNotDropped() {
        val state = BubbleMotionState()
        val (startX, startY) = state.startRing(
            currentX = 100f,
            currentY = 200f,
            fromX = 50f,
            fromY = 120f,
            targetX = 100f,
            targetY = 200f
        )
        state.applyShift(currentY = startY, shiftDistance = -80f)

        val (settledX, settledY) = state.finishPending(startX, startY)
        assertEquals(100f, settledX, 0.001f)
        assertEquals(120f, settledY, 0.001f)
        assertFalse(state.isShifting)
    }

    @Test
    fun consecutiveRingMoveWithoutTarget_settlesPreviousRingAndShiftFirst() {
        val state = BubbleMotionState()
        state.startRing(
            currentX = 100f,
            currentY = 200f,
            fromX = 50f,
            fromY = 120f
        )
        state.applyShift(currentY = 120f, shiftDistance = 80f)
        val mid = state.stepRing(150L)!!

        // Start a second ring rotation mid-animation without explicit targets.
        val (x2, y2) = state.startRing(
            currentX = mid.first,
            currentY = mid.second,
            fromX = 150f,
            fromY = 280f
        )
        val (settledX, settledY) = state.finishPending(x2, y2)
        assertEquals(100f, settledX, 0.001f)
        assertEquals(280f, settledY, 0.001f)
    }

    @Test
    fun cancellingShiftsDuringRing_returnsToOriginalRingTarget() {
        val state = BubbleMotionState()
        val (startX, startY) = state.startRing(
            currentX = 100f,
            currentY = 200f,
            fromX = 50f,
            fromY = 120f,
            targetX = 100f,
            targetY = 200f
        )
        state.applyShift(currentY = startY, shiftDistance = 80f)
        state.applyShift(currentY = startY, shiftDistance = -80f)

        val (settledX, settledY) = state.finishPending(startX, startY)
        assertEquals(100f, settledX, 0.001f)
        assertEquals(200f, settledY, 0.001f)
        assertFalse(state.isShifting)
    }

    @Test
    fun explicitTargetOverridesStalePendingShift() {
        val state = BubbleMotionState()
        state.applyShift(currentY = 120f, shiftDistance = 80f)

        val (startX, startY) = state.startRing(
            currentX = 100f,
            currentY = 120f,
            fromX = 160f,
            fromY = 280f,
            targetX = 100f,
            targetY = 200f
        )
        val (settledX, settledY) = state.finishPending(startX, startY)
        assertEquals(100f, settledX, 0.001f)
        assertEquals(200f, settledY, 0.001f)
        assertFalse(state.isShifting)
    }

    @Test
    fun finishPending_settlesRingBeforeShift() {
        val state = BubbleMotionState()
        val (startX, startY) = state.startRing(
            currentX = 220f,
            currentY = 300f,
            fromX = 170f,
            fromY = 220f,
            targetX = 220f,
            targetY = 300f
        )
        state.applyShift(currentY = startY, shiftDistance = 60f)

        val (settledX, settledY) = state.finishPending(startX, startY)
        assertEquals(220f, settledX, 0.001f)
        assertEquals(360f, settledY, 0.001f)
    }
}
