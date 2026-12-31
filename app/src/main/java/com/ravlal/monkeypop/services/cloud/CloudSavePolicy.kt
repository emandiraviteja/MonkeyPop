package com.ravlal.monkeypop.services.cloud

import com.ravlal.monkeypop.data.local.UserProfileEntity

/** Decides sync direction without mutating either profile. */
internal object CloudSavePolicy {
    enum class Decision { UPLOAD_LOCAL, RESTORE_REMOTE, ASK_TO_RESTORE, CONFLICT, SYNCHRONIZED }

    fun decide(
        remoteExists: Boolean,
        localIsFresh: Boolean,
        localFingerprint: String,
        remoteFingerprint: String,
        lastSyncedFingerprint: String?
    ): Decision {
        if (remoteExists && localFingerprint == remoteFingerprint) return Decision.SYNCHRONIZED
        if (!remoteExists) {
            return if (!lastSyncedFingerprint.isNullOrEmpty()) Decision.CONFLICT else Decision.UPLOAD_LOCAL
        }
        if (lastSyncedFingerprint == null) {
            return if (localIsFresh) Decision.ASK_TO_RESTORE else Decision.CONFLICT
        }
        if (localFingerprint == lastSyncedFingerprint && remoteFingerprint != lastSyncedFingerprint) {
            return Decision.RESTORE_REMOTE
        }
        if (remoteFingerprint != lastSyncedFingerprint) return Decision.CONFLICT
        return Decision.UPLOAD_LOCAL
    }
}

/**
 * Pure guards for deciding whether a local profile is still fresh on reinstall and
 * whether an open cloud-restore prompt is still safe to apply.
 */
internal object CloudRestoreGuard {
    /**
     * Ignores name entry, audio/accessibility toggles, and tutorial flags so early
     * onboarding or opening Level 1 before sign-in finishes does not block restore.
     */
    fun isFresh(p: UserProfileEntity): Boolean =
        p.currentLevel == UserProfileEntity.STARTING_LEVEL &&
            p.coins == UserProfileEntity.INITIAL_COINS &&
            p.colorBalls == UserProfileEntity.STARTING_COLOR_BALLS &&
            p.fireballs == UserProfileEntity.STARTING_FIREBALLS &&
            p.bombs == UserProfileEntity.STARTING_BOMBS &&
            p.completedLevels == 0 &&
            p.levelStarsJson == "{}" &&
            p.highScoresJson == "{}" &&
            p.wheelLastSpinTime == 0L &&
            p.wheelAdSpinsUsed == 0 &&
            p.wheelAdSpinsDay == 0L &&
            p.dailyClaimedMask == 0 &&
            p.dailyStartDay == 0L &&
            p.missionActiveDay == 0L &&
            p.missionClaimedMask == 0 &&
            p.missionProgressJson == "{}" &&
            p.weeklyStarWeekKey == 0L &&
            p.weeklyStarsEarned == 0 &&
            !p.weeklyChestClaimed &&
            p.weeklyStarLastSeenWeek == 0L

    /**
     * Protects against overwriting concurrent progression, currency, daily login, or
     * wheel changes while ignoring unrelated metadata/preference writes (`updatedAt`,
     * player name, sound/music toggles, lives timer ticks, tutorial flags).
     */
    fun hasSameRestoreState(expected: UserProfileEntity, current: UserProfileEntity): Boolean =
        expected.currentLevel == current.currentLevel &&
            expected.completedLevels == current.completedLevels &&
            expected.coins == current.coins &&
            expected.colorBalls == current.colorBalls &&
            expected.fireballs == current.fireballs &&
            expected.bombs == current.bombs &&
            expected.totalStars == current.totalStars &&
            expected.totalScore == current.totalScore &&
            expected.wheelLastSpinTime == current.wheelLastSpinTime &&
            expected.wheelAdSpinsUsed == current.wheelAdSpinsUsed &&
            expected.wheelAdSpinsDay == current.wheelAdSpinsDay &&
            expected.dailyCycle == current.dailyCycle &&
            expected.dailyStartDay == current.dailyStartDay &&
            expected.dailyClaimedMask == current.dailyClaimedMask &&
            expected.dailyRecoveriesUsed == current.dailyRecoveriesUsed &&
            expected.dailyLastSeenDay == current.dailyLastSeenDay &&
            expected.missionActiveDay == current.missionActiveDay &&
            expected.missionLastSeenDay == current.missionLastSeenDay &&
            expected.missionProgressJson == current.missionProgressJson &&
            expected.missionClaimedMask == current.missionClaimedMask &&
            expected.weeklyStarWeekKey == current.weeklyStarWeekKey &&
            expected.weeklyStarsEarned == current.weeklyStarsEarned &&
            expected.weeklyChestClaimed == current.weeklyChestClaimed &&
            expected.weeklyStarLastSeenWeek == current.weeklyStarLastSeenWeek
}

/** Computes exponential backoff intervals for background cloud sync polling. */
internal object CloudSyncBackoff {
    const val BASE_INTERVAL_MS = 60_000L
    const val MAX_INTERVAL_MS = 10 * 60_000L

    fun nextDelayMs(succeeded: Boolean, consecutiveFailures: Int): Long {
        if (succeeded) return BASE_INTERVAL_MS
        val shift = consecutiveFailures.coerceIn(0, 4)
        return (BASE_INTERVAL_MS shl shift).coerceAtMost(MAX_INTERVAL_MS)
    }
}

/**
 * Pure monotonic merge helpers for non-currency progress fields.
 * Coin/booster balances are intentionally excluded so offline spends are never guessed.
 */
internal object CloudProgressMerger {
    fun mergeMaxIntMap(primary: Map<String, Int>, secondary: Map<String, Int>): Map<String, Int> {
        val merged = LinkedHashMap<String, Int>(primary)
        for ((key, value) in secondary) {
            val existing = merged[key]
            if (existing == null || value > existing) {
                merged[key] = value
            }
        }
        return merged
    }

    fun mergeSeenTutorials(primary: Collection<Int>, secondary: Collection<Int>): List<Int> =
        (primary + secondary).distinct().sorted()
}
