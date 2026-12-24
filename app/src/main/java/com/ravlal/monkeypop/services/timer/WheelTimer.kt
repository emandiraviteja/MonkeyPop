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
            val lastTime = profileRepo.wheelLastSpinTime
            return lastTime == 0L || (System.currentTimeMillis() - lastTime > WHEEL_CD_TIME)
        }

    fun setWheelTime(time: Long) {
        profileRepo.setWheelLastSpinTime(time)
    }

    companion object {
        private const val WHEEL_CD_TIME = UserProfileEntity.WHEEL_COOLDOWN_MS
    }
}
