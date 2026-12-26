package com.ravlal.monkeypop.data.repository

/** Serializes checkpoint writes against invalidation so an old write cannot resurrect a cleared attempt. */
internal class CheckpointWriteGate {
    private val lock = Any()
    private var generation = 0L

    fun invalidate(): Long = synchronized(lock) {
        generation = if (generation == Long.MAX_VALUE) 1L else generation + 1L
        generation
    }

    fun invalidateAndRun(action: () -> Unit): Long = synchronized(lock) {
        generation = if (generation == Long.MAX_VALUE) 1L else generation + 1L
        action()
        generation
    }

    fun runIfCurrent(token: Long, write: () -> Unit): Boolean = synchronized(lock) {
        if (token != generation) return@synchronized false
        write()
        true
    }
}
