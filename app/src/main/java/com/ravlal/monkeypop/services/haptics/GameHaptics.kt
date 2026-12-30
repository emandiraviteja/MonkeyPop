package com.ravlal.monkeypop.services.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.ravlal.monkeypop.MainActivity
import java.util.concurrent.atomic.AtomicLong

/** Pure gating and throttling rules for gameplay micro-vibrations. */
internal object HapticsPolicy {
    const val TICK_COOLDOWN_MS = 45L
    const val POP_COOLDOWN_MS = 55L
    const val STRONG_COOLDOWN_MS = 120L

    fun shouldTrigger(
        enabled: Boolean,
        nowMs: Long,
        lastTriggeredMs: Long,
        cooldownMs: Long
    ): Boolean = enabled && (lastTriggeredMs == 0L || nowMs - lastTriggeredMs >= cooldownMs)
}

/**
 * Lightweight, throttled gameplay haptics helper.
 * Always checks [com.ravlal.monkeypop.data.repository.UserProfileRepository.isHapticsEnabled]
 * (`DEFAULT_HAPTICS_ENABLED = false` for fresh installs/cloud fallback; `MIGRATION_4_5` and
 * `@ColumnInfo` default upgraded rows to `1` / `true`) and fails silently on devices without
 * a vibrator.
 */
object GameHaptics {
    private val lastTickMs = AtomicLong(0L)
    private val lastPopMs = AtomicLong(0L)
    private val lastStrongMs = AtomicLong(0L)

    fun tick(context: Context?) = trigger(context, durationMs = 10L, amplitude = 70, HapticsPolicy.TICK_COOLDOWN_MS, lastTickMs)

    fun pop(context: Context?) = trigger(context, durationMs = 18L, amplitude = 125, HapticsPolicy.POP_COOLDOWN_MS, lastPopMs)

    fun strong(context: Context?) = trigger(context, durationMs = 30L, amplitude = 200, HapticsPolicy.STRONG_COOLDOWN_MS, lastStrongMs)

    private fun trigger(
        context: Context?,
        durationMs: Long,
        amplitude: Int,
        cooldownMs: Long,
        lastRef: AtomicLong
    ) {
        val activity = context as? MainActivity ?: return
        val enabled = activity.userProfileRepository.isHapticsEnabled
        val now = SystemClock.elapsedRealtime()
        val prev = lastRef.get()
        if (!HapticsPolicy.shouldTrigger(enabled, now, prev, cooldownMs)) return
        if (!lastRef.compareAndSet(prev, now)) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                activity.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                activity.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val safeAmp = if (vibrator.hasAmplitudeControl()) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, safeAmp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: SecurityException) {
        } catch (_: RuntimeException) {
        }
    }
}
