package com.ravlal.monkeypop.game.bubble

/** Compact stable cell representation; kind preserves behavior for special cells. */
data class BubbleCheckpointCell(val kind: Int, val color: Int, val flags: Int, val discover: Boolean, val decoyRevealed: Boolean)

data class BubbleSystemCheckpoint(
    val rows: List<List<BubbleCheckpointCell>>,
    val root: Int,
    val mechanicShots: Int,
    val gravityMovesDown: Boolean,
    val gravityOffset: Float,
    val gateOpenIndex: Int,
    val relayOffset: Int,
    val keysRemaining: Int,
    val keyGateOpened: Boolean,
    val launcherStop: Int = 0,
    val sapNonPopStreak: Int = 0,
    val sapLastShotPopped: Boolean = false
)
