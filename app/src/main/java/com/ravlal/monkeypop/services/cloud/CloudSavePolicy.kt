package com.ravlal.monkeypop.services.cloud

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
