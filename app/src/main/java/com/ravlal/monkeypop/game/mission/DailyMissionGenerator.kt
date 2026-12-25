package com.ravlal.monkeypop.game.mission

import com.ravlal.monkeypop.game.bubble.BubbleColor

enum class DailyMissionKind {
    POP_BUBBLES,
    WIN_LEVELS,
    POP_COLOR_BUBBLES,
    TRIGGER_COMBOS,
    WIN_WITHOUT_BOOSTERS,
    WIN_WITHIN_SHOT_LIMIT,
    USE_BOOSTERS,
    COLLECT_BANANAS,
    PLAY_LEVELS,
    EARN_STARS
}

data class DailyMission(
    val id: String,
    val epochDay: Long,
    val kind: DailyMissionKind,
    val target: Int,
    val color: BubbleColor? = null
)

/** Generates the same five missions for a given day without storing a day-by-day catalog. */
object DailyMissionGenerator {
    const val MISSIONS_PER_DAY = 5

    private data class Template(val kind: DailyMissionKind, val targets: IntRange)

    private val templates = listOf(
        Template(DailyMissionKind.POP_BUBBLES, 30..90),
        Template(DailyMissionKind.WIN_LEVELS, 1..3),
        Template(DailyMissionKind.POP_COLOR_BUBBLES, 20..60),
        Template(DailyMissionKind.TRIGGER_COMBOS, 3..10),
        Template(DailyMissionKind.WIN_WITHOUT_BOOSTERS, 1..2),
        Template(DailyMissionKind.WIN_WITHIN_SHOT_LIMIT, 12..25),
        Template(DailyMissionKind.USE_BOOSTERS, 2..5),
        Template(DailyMissionKind.COLLECT_BANANAS, 5..20),
        Template(DailyMissionKind.PLAY_LEVELS, 2..5),
        Template(DailyMissionKind.EARN_STARS, 3..8)
    )

    private val gameplayColors = listOf(
        BubbleColor.BLUE, BubbleColor.RED, BubbleColor.YELLOW,
        BubbleColor.GREEN, BubbleColor.PURPLE, BubbleColor.PINK
    )

    /** [epochDay] is the player's local calendar day from a stable date source. */
    fun generate(epochDay: Long): List<DailyMission> {
        require(epochDay >= 0) { "epochDay must be non-negative" }

        val random = StableRandom(epochDay xor 0x4D4F4E4B4559504F)
        val available = templates.toMutableList()
        return List(MISSIONS_PER_DAY) {
            val template = available.removeAt(random.nextInt(available.size))
            val target = template.targets.first + random.nextInt(template.targets.last - template.targets.first + 1)
            val color = if (template.kind == DailyMissionKind.POP_COLOR_BUBBLES) {
                gameplayColors[random.nextInt(gameplayColors.size)]
            } else null
            DailyMission(
                id = "$epochDay-${template.kind.name.lowercase()}",
                epochDay = epochDay,
                kind = template.kind,
                target = target,
                color = color
            )
        }
    }

    /** Small fixed PRNG keeps mission selection stable across app launches and level counts. */
    private class StableRandom(seed: Long) {
        private var state = if (seed == 0L) -7046029254386353131L else seed

        fun nextInt(bound: Int): Int {
            require(bound > 0)
            state = state xor (state shl 13)
            state = state xor (state ushr 7)
            state = state xor (state shl 17)
            return ((state ushr 1) % bound).toInt()
        }
    }
}
