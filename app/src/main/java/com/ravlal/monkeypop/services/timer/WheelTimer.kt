package com.ravlal.monkeypop.services.timer

import android.app.Activity
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.UserProfileRepository

/**
 * Backed by the encrypted Room `user_profile` table via [UserProfileRepository].
 */
class WheelTimer(activity: Activity) {

    private val profileRepo: UserProfileRepository = UserProfileRepository.getInstance(activity)

    val isWheelReady: Boolean
        get() {
            val now = System.currentTimeMillis()
            val lastTime = profileRepo.wheelLastSpinTime
            if (lastTime == 0L) return true
            // Clock rolled backward past a future timestamp: avoid permanent lockout.
            if (lastTime > now + MAX_CLOCK_SKEW_MS) return true
            return now - lastTime > WHEEL_CD_TIME
        }

    fun setWheelTime(time: Long) {
        profileRepo.setWheelLastSpinTime(time)
    }

    companion object {
        private const val WHEEL_CD_TIME = UserProfileEntity.WHEEL_COOLDOWN_MS
        private const val MAX_CLOCK_SKEW_MS = 60_000L
    }
}
