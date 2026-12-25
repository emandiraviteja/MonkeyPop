package com.ravlal.monkeypop.game

/** Small per-attempt accumulator; persisted only when an attempt reaches a final result. */
internal class OfflineAttemptMetrics {
    data class Finished(val won: Boolean, val shots: Long, val successfulShots: Long, val bubblesPopped: Long)

    private var started = false
    private var finished = false
    private var shotPending = false
    private var shotPoppedBubble = false
    private var shots = 0L
    private var successfulShots = 0L
    private var bubblesPopped = 0L

    fun start(): Boolean {
        if (started || finished) return false
        started = true
        return true
    }

    fun shotStarted(): Boolean {
        if (!started || finished || shotPending) return false
        shotPending = true
        shotPoppedBubble = false
        shots++
        return true
    }

    fun bubblePopped(): Boolean {
        if (!started || finished) return false
        bubblesPopped++
        if (shotPending) shotPoppedBubble = true
        return true
    }

    fun shotSettled(): Boolean {
        if (!shotPending || finished) return false
        if (shotPoppedBubble) successfulShots++
        shotPending = false
        shotPoppedBubble = false
        return true
    }

    fun finish(won: Boolean): Finished? {
        if (!started || finished) return null
        if (shotPending) shotSettled()
        finished = true
        return Finished(won, shots, successfulShots, bubblesPopped)
    }
}
