package com.ravlal.monkeypop.game.bubble

/**
 * Coordinates ring-rotation animations (SHIFTING_HEX) and vertical board shifts so
 * temporary visual positions during a ring rotation never corrupt settled grid coordinates.
 */
internal class BubbleMotionState {
    var shiftPosition: Float = 0f
        private set
    var shiftTotalTime: Long = 0L
        private set
    var shiftDown: Boolean = false
        private set
    var shiftUp: Boolean = false
        private set

    var ringMillis: Long = 0L
        private set
    var ringFromX: Float = 0f
        private set
    var ringFromY: Float = 0f
        private set
    var ringToX: Float = 0f
        private set
    var ringToY: Float = 0f
        private set

    val isShifting: Boolean
        get() = shiftUp || shiftDown || ringMillis > 0L

    fun clear() {
        shiftDown = false
        shiftUp = false
        shiftPosition = 0f
        shiftTotalTime = 0L
        ringMillis = 0L
        ringFromX = 0f
        ringFromY = 0f
        ringToX = 0f
        ringToY = 0f
    }

    /**
     * Begins a ring rotation moving visually from `(fromX, fromY)` to `(targetX, targetY)`.
     * When explicit target coordinates are omitted, any in-flight ring/shift is settled first
     * so mid-animation positions are never captured as the destination.
     */
    fun startRing(
        currentX: Float,
        currentY: Float,
        fromX: Float,
        fromY: Float,
        targetX: Float? = null,
        targetY: Float? = null
    ): Pair<Float, Float> {
        val settled = if (targetX != null && targetY != null) {
            clear()
            targetX to targetY
        } else {
            finishPending(currentX, currentY)
        }
        ringToX = settled.first
        ringToY = settled.second
        ringFromX = fromX
        ringFromY = fromY
        ringMillis = RING_DURATION_MS
        return fromX to fromY
    }

    /**
     * Queues or accumulates a vertical board shift by [shiftDistance].
     * While a ring rotation is active, shifts are anchored to [ringToY] rather than the
     * temporarily interpolated `currentY`.
     */
    fun applyShift(currentY: Float, shiftDistance: Float) {
        val settledY = if (ringMillis > 0L) ringToY else currentY
        val basePosition = if (shiftDown || shiftUp) shiftPosition else settledY
        val targetPosition = basePosition + shiftDistance
        shiftPosition = targetPosition
        shiftDown = targetPosition > settledY
        shiftUp = targetPosition < settledY
        if (!shiftDown && !shiftUp) shiftPosition = 0f
        shiftTotalTime = 0L
    }

    /**
     * Immediately settles any pending ring rotation and vertical shift.
     * Ring state is settled before shift state so a shift queued during a ring rotation wins.
     */
    fun finishPending(currentX: Float, currentY: Float): Pair<Float, Float> {
        var x = currentX
        var y = currentY
        if (ringMillis > 0L) {
            x = ringToX
            y = ringToY
            ringMillis = 0L
        }
        if (shiftDown || shiftUp) {
            y = shiftPosition
            shiftDown = false
            shiftUp = false
            shiftPosition = 0f
            shiftTotalTime = 0L
        }
        return x to y
    }

    /**
     * Advances an active ring animation by [elapsedMillis]. Returns the new `(x, y)` if a
     * ring animation was active, or `null` if normal updates should proceed.
     */
    fun stepRing(elapsedMillis: Long): Pair<Float, Float>? {
        if (ringMillis <= 0L) return null
        ringMillis = (ringMillis - elapsedMillis).coerceAtLeast(0L)
        val t = 1f - ringMillis / RING_DURATION_MS.toFloat()
        val x = ringFromX + (ringToX - ringFromX) * t
        val y = ringFromY + (ringToY - ringFromY) * t
        return x to y
    }

    /**
     * Advances an active vertical shift by [elapsedMillis] at [speedY], returning the new `y`.
     */
    fun stepShift(currentY: Float, elapsedMillis: Long, speedY: Float): Float {
        var y = currentY
        if (shiftDown) {
            shiftTotalTime += elapsedMillis
            if (shiftTotalTime > SHIFT_DOWN_DELAY_MS) {
                y += speedY * elapsedMillis
                if (y >= shiftPosition) {
                    y = shiftPosition
                    shiftPosition = 0f
                    shiftDown = false
                }
            }
        }
        if (shiftUp) {
            y -= speedY * elapsedMillis
            if (y <= shiftPosition) {
                y = shiftPosition
                shiftPosition = 0f
                shiftUp = false
            }
        }
        return y
    }

    companion object {
        const val RING_DURATION_MS = 300L
        const val SHIFT_DOWN_DELAY_MS = 800L
    }
}
