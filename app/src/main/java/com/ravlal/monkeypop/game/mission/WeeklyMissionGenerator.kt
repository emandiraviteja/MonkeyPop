package com.ravlal.monkeypop.game.mission

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.game.bubble.BubbleColor

enum class WeeklyMissionKind {
    EARN_STARS,
    POP_BUBBLES,
    WIN_LEVELS,
    TRIGGER_COMBOS,
    THREE_STAR_WINS,
    REACH_NEXT_LEVELS,
    USE_BOOSTERS,
    POP_COLOR_BUBBLES
}

data class WeeklyMission(
    val weekKey: Long,
    val slotIndex: Int, // 0..7 (8-week / 2-month rotation)
    val kind: WeeklyMissionKind,
    val title: String,
    val subtitle: String,
    val target: Int,
    val color: BubbleColor? = null
)

/**
 * Deterministic 8-week (2-month) rotating Weekly Mission generator.
 * One mission per week (Monday 00:00 -> Sunday 23:59), cycling automatically forever.
 */
object WeeklyMissionGenerator {
    const val ROTATION_WEEKS = 8
    const val REACH_LEVEL_OFFSET = 12

    private val rotatingColors = listOf(
        BubbleColor.RED,
        BubbleColor.BLUE,
        BubbleColor.GREEN,
        BubbleColor.YELLOW,
        BubbleColor.PURPLE,
        BubbleColor.PINK
    )

    private data class Template(
        val kind: WeeklyMissionKind,
        val title: String,
        val subtitle: String,
        val target: Int
    )

    private val templates = listOf(
        Template(WeeklyMissionKind.EARN_STARS, "Earn 45 Stars", "Collect stars on levels this week", 45),
        Template(WeeklyMissionKind.POP_BUBBLES, "Pop 780 Bubbles", "Pop bubbles in any level play", 780),
        Template(WeeklyMissionKind.WIN_LEVELS, "Win 20 Levels", "Clear 20 levels this week", 20),
        Template(WeeklyMissionKind.TRIGGER_COMBOS, "Trigger 100 Combos", "Chain big pops in a single shot", 100),
        Template(WeeklyMissionKind.THREE_STAR_WINS, "Earn 20 Three-Star Wins", "Finish 20 wins with 3 stars", 20),
        Template(WeeklyMissionKind.REACH_NEXT_LEVELS, "Reach +12 Levels", "Advance 12 levels ahead this week", REACH_LEVEL_OFFSET),
        Template(WeeklyMissionKind.USE_BOOSTERS, "Use 10 Boosters", "Use a Color Ball, Fireball, or Bomb", 10),
        Template(WeeklyMissionKind.POP_COLOR_BUBBLES, "Pop 250 Bubbles", "Pop matching color bubbles", 250)
    )

    fun forWeek(
        weekKey: Long,
        currentLevel: Int = 1,
        progressAlreadyMade: Int = 0
    ): WeeklyMission {
        val safeSlot = (((weekKey % ROTATION_WEEKS) + ROTATION_WEEKS) % ROTATION_WEEKS).toInt()
        val template = templates[safeSlot]
        return when (template.kind) {
            WeeklyMissionKind.REACH_NEXT_LEVELS -> {
                val safeProgress = progressAlreadyMade.coerceIn(0, template.target)
                val startLevel = (currentLevel.coerceAtLeast(1) - safeProgress).coerceAtLeast(1)
                val targetLevel = startLevel + REACH_LEVEL_OFFSET
                if (targetLevel > UserProfileEntity.TOTAL_LEVELS) {
                    WeeklyMission(
                        weekKey = weekKey,
                        slotIndex = safeSlot,
                        kind = WeeklyMissionKind.WIN_LEVELS,
                        title = "Win ${template.target} Levels",
                        subtitle = "Clear ${template.target} levels this week",
                        target = template.target
                    )
                } else {
                    WeeklyMission(
                        weekKey = weekKey,
                        slotIndex = safeSlot,
                        kind = template.kind,
                        title = "Reach Level $targetLevel",
                        subtitle = "Advance $REACH_LEVEL_OFFSET new levels this week",
                        target = template.target
                    )
                }
            }
            WeeklyMissionKind.POP_COLOR_BUBBLES -> {
                val colorIdx = ((((weekKey / ROTATION_WEEKS) % rotatingColors.size) + rotatingColors.size) % rotatingColors.size).toInt()
                val color = rotatingColors[colorIdx]
                val colorName = color.name.lowercase().replaceFirstChar { it.uppercase() }
                WeeklyMission(
                    weekKey = weekKey,
                    slotIndex = safeSlot,
                    kind = template.kind,
                    title = "Pop 250 $colorName Bubbles",
                    subtitle = "Pop $colorName bubbles in any level play",
                    target = template.target,
                    color = color
                )
            }
            else -> WeeklyMission(
                weekKey = weekKey,
                slotIndex = safeSlot,
                kind = template.kind,
                title = template.title,
                subtitle = template.subtitle,
                target = template.target
            )
        }
    }
}
