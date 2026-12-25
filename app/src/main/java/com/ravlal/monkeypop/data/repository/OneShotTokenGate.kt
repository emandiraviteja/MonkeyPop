package com.ravlal.monkeypop.data.repository

/** Monotonic token guard for one-time UI completions such as animated wheel payouts. */
internal class OneShotTokenGate {
    private var lastClaimed = 0

    @Synchronized
    fun claim(token: Int): Boolean {
        if (token <= lastClaimed) return false
        lastClaimed = token
        return true
    }
}
