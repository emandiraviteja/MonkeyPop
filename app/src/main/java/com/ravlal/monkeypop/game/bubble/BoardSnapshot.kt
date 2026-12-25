package com.ravlal.monkeypop.game.bubble

/** A small, immutable view of the live board, sampled only when a shot is queued. */
data class BoardSnapshot(
    val counts: IntArray,
    val largestGroups: IntArray,
    val exposed: IntArray,
    val nearObjectives: IntArray,
    val occupied: Int,
    val rows: Int
)
