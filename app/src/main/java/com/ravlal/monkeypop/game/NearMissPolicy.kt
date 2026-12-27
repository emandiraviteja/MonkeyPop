package com.ravlal.monkeypop.game

/**
 * Pure policy for the Near-Miss "Almost There!" save flow when a player runs out of moves/time.
 */
object NearMissPolicy {

    const val MAX_HIGHLIGHTED_TARGETS = 2
    const val POP_NEAR_MISS_THRESHOLD = 6
    const val COLLECT_OR_KEY_NEAR_MISS_THRESHOLD = 3

    fun isNearMiss(remainingTargets: Int, isCollectOrKey: Boolean): Boolean {
        if (remainingTargets <= 0) return false
        val threshold = if (isCollectOrKey) {
            COLLECT_OR_KEY_NEAR_MISS_THRESHOLD
        } else {
            POP_NEAR_MISS_THRESHOLD
        }
        return remainingTargets <= threshold
    }

    fun dialogTitle(isNearMiss: Boolean, extraTime: Boolean): String = when {
        isNearMiss -> "Almost There!"
        extraTime -> "Extra Time!"
        else -> "Extra Moves!"
    }

    fun badgeText(
        remainingTargets: Int,
        isCollect: Boolean,
        isKey: Boolean
    ): String? {
        if (!isNearMiss(remainingTargets, isCollect || isKey)) return null
        val noun = when {
            isCollect -> if (remainingTargets == 1) "banana" else "bananas"
            isKey -> if (remainingTargets == 1) "key" else "keys"
            else -> if (remainingTargets == 1) "bubble" else "bubbles"
        }
        return "Only $remainingTargets $noun left!"
    }

    fun watchAdButtonLabel(extraTime: Boolean, extraMovesCount: Int = 5): String =
        if (extraTime) "Watch Ad +5s" else "Watch Ad +$extraMovesCount"
}
