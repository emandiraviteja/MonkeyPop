package com.ravlal.monkeypop.services.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.ravlal_gameengine.Game
import kotlin.math.roundToInt

/**
 * Lightweight device performance & battery tier used to scale particle budgets
 * and non-essential decorative motion without altering gameplay or saved preferences.
 */
enum class PerformanceTier(
    val particleScale: Float,
    val disableDecorativeMotion: Boolean
) {
    HIGH(particleScale = 1f, disableDecorativeMotion = false),
    BALANCED(particleScale = 0.6f, disableDecorativeMotion = false),
    SAVER(particleScale = 0.35f, disableDecorativeMotion = true)
}

/** Pure, unit-testable rules for tier selection and particle scaling. */
object PerformancePolicy {
    const val LOW_MEMORY_CLASS_MB = 128
    const val MID_MEMORY_CLASS_MB = 256

    fun resolveTier(
        isLowRamDevice: Boolean,
        memoryClassMb: Int,
        isPowerSaveMode: Boolean,
        isThermalThrottled: Boolean
    ): PerformanceTier = when {
        isLowRamDevice || isPowerSaveMode || isThermalThrottled -> PerformanceTier.SAVER
        memoryClassMb in 1 until LOW_MEMORY_CLASS_MB -> PerformanceTier.SAVER
        memoryClassMb in LOW_MEMORY_CLASS_MB until MID_MEMORY_CLASS_MB -> PerformanceTier.BALANCED
        else -> PerformanceTier.HIGH
    }

    /** Scales a positive particle count for [tier], always preserving at least 1 particle. */
    fun scaleParticleCount(baseCount: Int, tier: PerformanceTier): Int {
        if (baseCount <= 0) return 0
        return (baseCount * tier.particleScale).roundToInt().coerceIn(1, baseCount)
    }
}

/**
 * Stateless snapshot reader refreshed on Activity/game resume and level start.
 * Avoids registering global listeners that could leak across Activity lifecycles.
 */
object DevicePerformanceMonitor {
    @Volatile
    var currentTier: PerformanceTier = PerformanceTier.HIGH
        private set

    fun refresh(context: Context): PerformanceTier {
        val appContext = context.applicationContext ?: context
        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isLowRam = activityManager?.isLowRamDevice == true
        val memoryClassMb = activityManager?.memoryClass ?: 0
        val isPowerSave = powerManager?.isPowerSaveMode == true
        val isThermalThrottled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (powerManager?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE) >=
                PowerManager.THERMAL_STATUS_MODERATE
        } else {
            false
        }
        return PerformancePolicy.resolveTier(
            isLowRamDevice = isLowRam,
            memoryClassMb = memoryClassMb,
            isPowerSaveMode = isPowerSave,
            isThermalThrottled = isThermalThrottled
        ).also { currentTier = it }
    }

    /** Effective reduced-motion flag combining user setting with device saver/thermal state. */
    fun shouldReduceMotion(game: Game?): Boolean {
        val hud = (game as? MyGame)?.hudState
        return hud?.effectiveReducedMotion ?: currentTier.disableDecorativeMotion
    }

    /** Scales a particle pool or burst count for the active game's performance tier. */
    fun scaleParticles(baseCount: Int, game: Game?): Int {
        val tier = (game as? MyGame)?.hudState?.performanceTier ?: currentTier
        return PerformancePolicy.scaleParticleCount(baseCount, tier)
    }
}
