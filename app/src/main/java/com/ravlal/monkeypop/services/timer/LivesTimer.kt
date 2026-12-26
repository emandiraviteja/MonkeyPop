package com.ravlal.monkeypop.services.timer

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.CountDownTimer
import android.os.SystemClock
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import java.util.Locale

internal object LivesTimerClock {
    const val MAX_CLOCK_SKEW_MS = 60_000L

    /**
     * Resolves remaining cooldown millis safely across restarts and backward clock jumps.
     * - If wall clock rolled backward (`endTime - now > cooldownMs + skew`), preserves
     *   [savedMillisLeft] instead of resetting the player's partial progress.
     */
    fun resolveRemainingMillis(
        nowMillis: Long,
        endTimeMillis: Long,
        savedMillisLeft: Long,
        cooldownMs: Long
    ): Long {
        if (endTimeMillis <= 0L) {
            return savedMillisLeft.takeIf { it > 0L }?.coerceAtMost(cooldownMs) ?: cooldownMs
        }
        val remaining = endTimeMillis - nowMillis
        if (remaining > cooldownMs + MAX_CLOCK_SKEW_MS) {
            return savedMillisLeft.takeIf { it > 0L }?.coerceAtMost(cooldownMs) ?: cooldownMs
        }
        return remaining.coerceAtMost(cooldownMs)
    }
}

/**
 * Backed by the encrypted Room `user_profile` table via [UserProfileRepository].
 */
class LivesTimer(private val activity: Activity) {

    private val profileRepo: UserProfileRepository = UserProfileRepository.getInstance(activity)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var countDownTimer: CountDownTimer? = null
    private var timerGeneration: Long = 0L
    private var listener: OnLivesChangedListener? = null

    var livesNum: Int = profileRepo.lives.coerceIn(0, LIVES_MAX)
        private set
    private var timeLeftInMillis: Long = 0L
    private var endTime: Long = 0L
    private var monotonicEndElapsedMs: Long = 0L

    fun interface OnLivesChangedListener {
        fun onLivesChanged(lives: Int, timeText: String, isFull: Boolean)
    }

    fun setListener(listener: OnLivesChangedListener?) {
        this.listener = listener
    }

    fun start() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { start() }
            return
        }
        livesNum = profileRepo.lives.coerceIn(0, LIVES_MAX)
        if (livesNum == LIVES_MAX) {
            cancelTimer()
            timeLeftInMillis = 0L
            endTime = 0L
            notifyListener()
            return
        }

        endTime = profileRepo.livesEndTime
        timeLeftInMillis = if (monotonicEndElapsedMs > 0L) {
            (monotonicEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtMost(LIVES_CD)
        } else {
            LivesTimerClock.resolveRemainingMillis(
                nowMillis = System.currentTimeMillis(),
                endTimeMillis = endTime,
                savedMillisLeft = profileRepo.livesMillisLeft,
                cooldownMs = LIVES_CD
            )
        }

        if (timeLeftInMillis < 0L) {
            val timePass = -timeLeftInMillis
            val timeRemaining = timePass % LIVES_CD
            val livesPass = 1 + (timePass / LIVES_CD).toInt()

            livesNum += livesPass
            timeLeftInMillis = LIVES_CD - timeRemaining

            if (livesNum >= LIVES_MAX) {
                livesNum = LIVES_MAX
                timeLeftInMillis = 0L
                endTime = 0L
            } else {
                startTimer()
            }
        } else {
            startTimer()
        }
        persist()
        notifyListener()
    }

    fun stop() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { stop() }
            return
        }
        persist()
        cancelTimer()
    }

    fun addLive() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { addLive() }
            return
        }
        if (livesNum < LIVES_MAX) {
            livesNum++
            if (livesNum == LIVES_MAX) {
                timeLeftInMillis = 0L
                endTime = 0L
                monotonicEndElapsedMs = 0L
                cancelTimer()
            }
        }
        persist()
        notifyListener()
    }

    fun reduceLive() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { reduceLive() }
            return
        }
        if (livesNum > 0) {
            livesNum--
        }
        if (timeLeftInMillis == 0L) {
            timeLeftInMillis = LIVES_CD
            endTime = System.currentTimeMillis() + timeLeftInMillis
            startTimer()
        }
        persist()
        notifyListener()
    }

    private fun persist() {
        profileRepo.updateLives(livesNum, timeLeftInMillis, endTime)
    }

    val isEnoughLives: Boolean
        get() = livesNum > 0

    val isLivesFull: Boolean
        get() = livesNum == LIVES_MAX

    private fun formatTime(): String {
        if (livesNum >= LIVES_MAX) {
            return activity.resources.getString(R.string.txt_lives_full)
        }
        val minutes = (timeLeftInMillis / 1000).toInt() / 60
        val seconds = (timeLeftInMillis / 1000).toInt() % 60
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    private fun notifyListener() {
        listener?.onLivesChanged(livesNum, formatTime(), livesNum >= LIVES_MAX)
    }

    private fun startTimer() {
        val generation = ++timerGeneration
        val safeDuration = timeLeftInMillis.coerceIn(1L, LIVES_CD)
        timeLeftInMillis = safeDuration
        endTime = System.currentTimeMillis() + safeDuration
        monotonicEndElapsedMs = SystemClock.elapsedRealtime() + safeDuration
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(safeDuration, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                if (generation != timerGeneration) return
                timeLeftInMillis = millisUntilFinished
                notifyListener()
            }

            override fun onFinish() {
                if (generation != timerGeneration) return
                if (livesNum < LIVES_MAX) {
                    livesNum++
                    if (livesNum != LIVES_MAX) {
                        timeLeftInMillis = LIVES_CD
                        startTimer()
                    } else {
                        timeLeftInMillis = 0L
                        endTime = 0L
                        monotonicEndElapsedMs = 0L
                    }
                }
                persist()
                notifyListener()
            }
        }.start()
    }

    private fun cancelTimer() {
        timerGeneration++
        countDownTimer?.cancel()
        countDownTimer = null
    }

    companion object {
        private const val LIVES_CD = UserProfileEntity.LIVES_RECHARGE_INTERVAL_MS
        private const val LIVES_MAX = UserProfileEntity.MAX_LIVES
    }
}
