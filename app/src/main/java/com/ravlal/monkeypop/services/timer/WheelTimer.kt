package com.ravlal.monkeypop.services.timer

import android.app.Activity
import com.ravlal.monkeypop.data.repository.UserProfileRepository

internal object WheelTimerPolicy {
    const val MAX_CLOCK_SKEW_MS = 60_000L

    enum class Evaluation { READY, COOLDOWN, REANCHOR_CLOCK }

    /**
     * Prevents both permanent lockouts (e.g. a future timestamp after clock reset)
     * and infinite free spins from toggling the device date backward and forward.
     */
    fun evaluate(nowMillis: Long, lastSpinMillis: Long, cooldownMs: Long): Evaluation {
        if (lastSpinMillis <= 0L) return Evaluation.READY
        // Backward clock jump beyond normal NTP skew: re-anchor to now instead of granting a free spin.
        if (lastSpinMillis > nowMillis + MAX_CLOCK_SKEW_MS) return Evaluation.REANCHOR_CLOCK
        return if (nowMillis - lastSpinMillis >= cooldownMs) Evaluation.READY else Evaluation.COOLDOWN
    }
}

/**
 * Backed by the encrypted Room `user_profile` table via [UserProfileRepository].
 */
class WheelTimer(activity: Activity) {

    private val profileRepo: UserProfileRepository = UserProfileRepository.getInstance(activity)

    val isWheelReady: Boolean
        get() = profileRepo.getWheelStatus().freeSpinAvailable

    fun setWheelTime(time: Long) {
        profileRepo.setWheelLastSpinTime(time)
    }
}
