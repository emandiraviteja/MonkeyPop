package com.ravlal.monkeypop.game.player

/** Deterministic, bounded movement. Time advances only while gameplay is active. */
internal class LauncherMotion(private val width: Float) {
    private val stops = floatArrayOf(0.5f, 0.34f, 0.16f, 0.5f, 0.66f, 0.84f)
    private var stop = 0
    private var elapsed = 0L
    private var from = width * 0.5f
    private var to = from

    var x = from
        private set
    var isMoving = false
        private set

    fun checkpointStop(): Int = stop
    fun restoreStop(saved: Int) {
        require(saved in stops.indices)
        stop = saved
        elapsed = 0L
        from = width * stops[stop]
        to = from
        x = from
        isMoving = false
    }

    fun nextTurn() {
        if (isMoving) return
        stop = (stop + 1) % stops.size
        from = x
        to = width * stops[stop]
        elapsed = 0
        isMoving = from != to
    }

    /** Returns true exactly once when a movement finishes. */
    fun advance(deltaMillis: Long): Boolean {
        if (!isMoving) return false
        elapsed = (elapsed + deltaMillis.coerceAtLeast(0)).coerceAtMost(DURATION_MS)
        val t = elapsed.toFloat() / DURATION_MS
        val eased = t * t * (3f - 2f * t)
        x = from + (to - from) * eased
        if (elapsed < DURATION_MS) return false
        x = to
        isMoving = false
        return true
    }

    companion object {
        const val DURATION_MS = 350L
    }
}
