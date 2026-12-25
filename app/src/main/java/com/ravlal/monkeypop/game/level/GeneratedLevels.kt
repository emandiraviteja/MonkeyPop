package com.ravlal.monkeypop.game.level

import java.util.Collections
import java.util.Random

/** Deterministic, bounded boards based on the validated authored mechanics. */
internal object GeneratedLevels {
    private const val WIDTH = 11
    private const val COLORS = "rybgpk"

    fun create(level: Int, template: MyLevel, random: Random): MyLevel {
        // Preserve the locked-bubble color when remapping the board.
        val core = "rybg".toMutableList().also { Collections.shuffle(it, random) }
        val extras = "pk".toMutableList().also { Collections.shuffle(it, random) }
        val mapping = (COLORS.zip(core.joinToString("") + extras.joinToString(""))).toMap()
        fun remap(c: Char): Char = when {
            c in COLORS -> mapping.getValue(c)
            c in "RYBGPK" -> mapping.getValue(c.lowercaseChar()).uppercaseChar()
            else -> c
        }
        val original = template.mBubble.filterNot(Char::isWhitespace).map(::remap).joinToString("")
        val colors = original.filter { it in COLORS }.toSet().toList()
        require(colors.isNotEmpty())
        val extraRows = 2 * (1 + random.nextInt(3))
        // Vary the occupied outline, not just the colors. Keep broad overlaps
        // between neighboring rows and a full final row to support the template.
        var left = random.nextInt(4)
        val added = buildString {
            repeat(extraRows) { row ->
                val usable = if (row % 2 == 0) WIDTH else WIDTH - 1
                val width = if (row == extraRows - 1) usable else 7 + random.nextInt(usable - 6)
                left = if (row == extraRows - 1) 0 else
                    (left + random.nextInt(3) - 1).coerceIn(0, usable - width)
                repeat(left) { append('0') }
                var column = left
                while (column < left + width) {
                    val color = colors[(random.nextInt(colors.size) + row) % colors.size]
                    val remaining = left + width - column
                    val proposed = minOf(3 + random.nextInt(3), remaining)
                    val run = if (remaining - proposed in 1..2) remaining else proposed
                    repeat(run) { append(color) }
                    column += run
                }
                repeat(WIDTH - left - width) { append('0') }
            }
        }
        val repaired = BoardConnectivity.repair(added + original)
        val board = repaired.board
        val queue = buildString {
            append(template.mPlayer.map(::remap).joinToString(""))
            val extraShots = added.length / 3 + repaired.added
            val count = if (template.mLevelType?.hasDoubleShooter == true) (extraShots + 1) / 2 * 2 else extraShots
            repeat(count) { append(colors[random.nextInt(colors.size)]) }
        }
        return MyLevel(level).apply {
            mLevelType = template.mLevelType
            mLevelTutorial = null
            // Added rows must also grant enough clock time to reach the old board.
            mTimeLimitSeconds = if (template.isTimed) {
                (template.mTimeLimitSeconds + extraRows * 10).coerceAtMost(180)
            } else 0
            mAimPercent = template.mAimPercent
            mBubble = board
            mPlayer = queue
            mMove = if (mLevelType?.hasDoubleShooter == true) queue.length / 2 else queue.length
            mTarget = template.mTarget + if (template.mLevelType?.isCollect == true) 0 else
                added.count { it in COLORS } + repaired.added
        }
    }
}
