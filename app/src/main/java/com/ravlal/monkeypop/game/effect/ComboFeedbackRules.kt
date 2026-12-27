package com.ravlal.monkeypop.game.effect

/**
 * Pure gameplay rules for Combo / Cascade Feedback ("Juice").
 * Kept free of Android framework dependencies so every threshold and curve is unit-testable.
 */
object ComboFeedbackRules {

    const val POINTS_PER_BUBBLE = 10
    const val MIN_FLOAT_SCORE_CLUSTER = 3
    const val BIG_COMBO_THRESHOLD = 5
    const val BIG_DROP_SHAKE_THRESHOLD = 5
    const val MAX_PITCH_STEPS = 12
    const val MAX_CASCADE_SOUNDS = 6
    const val CASCADE_SOUND_INTERVAL_MS = 60L
    const val POP_PITCH_RESET_GAP_MS = 700L

    enum class PraiseKind {
        GREAT,
        AMAZING,
        POPTASTIC
    }

    data class ShakeSpec(
        val intensityDp: Float,
        val durationMs: Long
    )

    /** Smoothly ascending pitch multiplier (1.0x..1.6x) for consecutive pops/cascades. */
    fun popPitchRate(streakIndex: Int): Float {
        val clamped = streakIndex.coerceIn(0, MAX_PITCH_STEPS)
        return 1.0f + clamped * 0.05f
    }

    /** Optional praise callout sprite for larger match clusters or blasts. */
    fun praiseForCluster(count: Int): PraiseKind? = when {
        count >= 10 -> PraiseKind.POPTASTIC
        count >= 7 -> PraiseKind.AMAZING
        count >= BIG_COMBO_THRESHOLD -> PraiseKind.GREAT
        else -> null
    }

    /** Optional praise callout sprite for disconnected bubble drops (slightly higher top tier). */
    fun praiseForDrop(dropCount: Int): PraiseKind? = when {
        dropCount >= 12 -> PraiseKind.POPTASTIC
        dropCount >= 8 -> PraiseKind.AMAZING
        dropCount >= BIG_DROP_SHAKE_THRESHOLD -> PraiseKind.GREAT
        else -> null
    }

    fun scorePoints(count: Int): Int = count.coerceAtLeast(1) * POINTS_PER_BUBBLE

    fun isBigCombo(count: Int): Boolean = count >= BIG_COMBO_THRESHOLD

    fun shakeSpecForDrop(dropCount: Int): ShakeSpec? = when {
        dropCount >= 10 -> ShakeSpec(intensityDp = 8.5f, durationMs = 280L)
        dropCount >= 7 -> ShakeSpec(intensityDp = 6.5f, durationMs = 230L)
        dropCount >= BIG_DROP_SHAKE_THRESHOLD -> ShakeSpec(intensityDp = 4.5f, durationMs = 190L)
        else -> null
    }

    fun shakeSpecForBomb(): ShakeSpec = ShakeSpec(intensityDp = 9.5f, durationMs = 260L)

    fun shakeSpecForFire(): ShakeSpec = ShakeSpec(intensityDp = 4.0f, durationMs = 150L)

    fun cascadeSoundCount(dropCount: Int): Int =
        dropCount.coerceIn(0, MAX_CASCADE_SOUNDS)
}
