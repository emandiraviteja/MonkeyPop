package com.ravlal.monkeypop.data.repository

import com.ravlal.monkeypop.data.local.LevelProgress
import com.ravlal.monkeypop.data.local.UserProfileEntity

internal data class LevelResultUpdate(
    val profile: UserProfileEntity,
    val progress: LevelProgress,
    val coinReward: Int,
    val firstClear: Boolean,
    val milestoneReached: Boolean
)

/** Pure progression rules, applied inside the repository's Room transaction. */
internal object LevelResultPolicy {
    fun apply(
        before: UserProfileEntity,
        previous: LevelProgress?,
        level: Int,
        stars: Int,
        score: Int
    ): LevelResultUpdate {
        val firstClear = previous == null
        val previousStars = previous?.stars ?: 0
        val previousScore = previous?.score ?: 0
        val bestStars = maxOf(previousStars, stars.coerceIn(0, 3))
        val bestScore = maxOf(previousScore, score.coerceAtLeast(0))
        val milestoneReached = firstClear && level % MILESTONE_INTERVAL == 0
        val reward = if (firstClear) {
            UserProfileEntity.LEVEL_WIN_REWARD +
                if (milestoneReached) UserProfileEntity.LEVEL_MILESTONE_BONUS else 0
        } else 0
        val scoreIncrease = (bestScore - previousScore).toLong()
        val updated = before.copy(
            updatedAt = System.currentTimeMillis(),
            coins = (before.coins.toLong() + reward).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            currentLevel = maxOf(
                before.currentLevel,
                (level.toLong() + 1).coerceAtMost(UserProfileEntity.TOTAL_LEVELS.toLong()).toInt()
            ),
            completedLevels = if (firstClear) {
                (before.completedLevels.toLong() + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            } else before.completedLevels,
            totalStars = (before.totalStars.toLong() + bestStars - previousStars)
                .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
            totalScore = if (before.totalScore > Long.MAX_VALUE - scoreIncrease) {
                Long.MAX_VALUE
            } else before.totalScore + scoreIncrease
        )
        return LevelResultUpdate(
            profile = updated,
            progress = LevelProgress(level, bestStars, bestScore),
            coinReward = reward,
            firstClear = firstClear,
            milestoneReached = milestoneReached
        )
    }

    private const val MILESTONE_INTERVAL = 10
}
