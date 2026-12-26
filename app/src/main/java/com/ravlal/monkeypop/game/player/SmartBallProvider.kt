package com.ravlal.monkeypop.game.player

import com.ravlal.monkeypop.game.bubble.BoardSnapshot
import com.ravlal.monkeypop.game.bubble.BubbleColor
import java.util.ArrayDeque
import kotlin.math.log10

/** Runtime selection only. The level generator and its seed remain independent. */
class SmartBallProvider(
    level: Int,
    boardSeed: Int,
    private val fallback: List<BubbleColor>,
    private val config: StrategyConfiguration = StrategyConfiguration(),
    private val board: () -> BoardSnapshot
) {
    private var randomState = (level.toLong() * 0x5DEECE66DL + boardSeed.toLong()).let {
        if (it == 0L) 0x6A09E667F3BCC909L else it
    }
    private val tier = (log10(level.coerceAtLeast(1).toDouble()) / 6.0).coerceIn(0.0, 1.0)
    private val recent = ArrayDeque<BubbleColor>(4)
    private val lastSelected = IntArray(6)
    private var selections = 0
    private var shots = 0
    private var successful = 0
    private var successStreak = 0
    private var missStreak = 0
    private var totalShotMillis = 0L
    private var initialOccupied = -1
    private val priorSkill = SessionPerformance.skill()
    private var nearMissColor: BubbleColor? = null
    private var nearMissSelections = 0

    fun checkpoint(): SmartBallProviderCheckpoint {
        return SmartBallProviderCheckpoint(
            recent.map { it.ordinal }, lastSelected.copyOf(), selections, shots, successful,
            successStreak, missStreak, totalShotMillis, initialOccupied,
            nearMissColor?.ordinal ?: -1, nearMissSelections, randomState
        )
    }

    fun tryRestore(state: SmartBallProviderCheckpoint): Boolean {
        val entries = BubbleColor.entries
        val valid = state.recent.size <= 4 &&
            state.recent.all { it in 0..5 && it < entries.size } &&
            state.lastSelected.size == 6 &&
            state.selections >= 0 &&
            state.shots >= 0 &&
            state.successful in 0..state.shots &&
            state.successStreak >= 0 &&
            state.missStreak >= 0 &&
            state.totalShotMillis >= 0 &&
            state.nearMissColor in -1..5 &&
            (state.nearMissColor < 0 || state.nearMissColor < entries.size) &&
            state.nearMissSelections >= 0 &&
            state.randomState != 0L
        if (!valid) return false

        val restoredRecent = state.recent.mapNotNull { entries.getOrNull(it) }
        val restoredNearMiss = state.nearMissColor.takeIf { it >= 0 }?.let { entries.getOrNull(it) }
        if (restoredRecent.size != state.recent.size || (state.nearMissColor >= 0 && restoredNearMiss == null)) {
            return false
        }

        randomState = state.randomState
        recent.clear()
        restoredRecent.forEach(recent::addLast)
        state.lastSelected.copyInto(lastSelected)
        selections = state.selections
        shots = state.shots
        successful = state.successful
        successStreak = state.successStreak
        missStreak = state.missStreak
        totalShotMillis = state.totalShotMillis
        initialOccupied = state.initialOccupied
        nearMissColor = restoredNearMiss
        nearMissSelections = state.nearMissSelections
        return true
    }

    fun restore(state: SmartBallProviderCheckpoint) {
        require(tryRestore(state)) { "Invalid SmartBallProvider checkpoint state" }
    }

    /** Returns true if [color] is still present on the board (or if no colored bubbles remain). */
    fun hasBoardColor(color: BubbleColor): Boolean {
        val snapshot = board()
        if (snapshot.counts.all { it == 0 }) return true
        return color.ordinal in 0..5 && snapshot.counts[color.ordinal] > 0
    }

    fun select(remaining: Int, avoid: Set<BubbleColor> = emptySet()): BubbleColor {
        val snapshot = board()
        if (initialOccupied < 0) initialOccupied = snapshot.occupied
        val weights = weights(snapshot, remaining)
        val available = weights.indices.filter { weights[it] > 0.0 }
        val avoidable = avoid.filter { it.ordinal in available }
        // Preserve a usable supply when the board only has colors that must be avoided.
        if (avoidable.size < available.size) avoidable.forEach { weights[it.ordinal] = 0.0 }
        val total = weights.sum()
        if (total <= 0.0) {
            val onBoard = (0..5).firstOrNull { snapshot.counts.getOrElse(it) { 0 } > 0 }
                ?.let { BubbleColor.entries.getOrNull(it) }
            return (onBoard ?: fallback.firstOrNull { it.ordinal in 0..5 } ?: BubbleColor.RED)
                .also(::remember)
        }
        var roll = nextDouble() * total
        for (i in 0..5) {
            roll -= weights[i]
            if (roll < 0.0) return BubbleColor.entries[i].also(::remember)
        }
        return BubbleColor.entries.take(6).last { weights[it.ordinal] > 0.0 }.also(::remember)
    }

    /** Exposed for deterministic and distribution tests; zero means absent from the board. */
    fun weights(snapshot: BoardSnapshot, remaining: Int): DoubleArray {
        val result = DoubleArray(6)
        val colors = snapshot.counts.count { it > 0 }
        if (colors == 0) {
            for (color in fallback) if (color.ordinal in 0..5) result[color.ordinal] = 1.0
            return result
        }
        val accuracy = if (shots == 0) 0.5 else successful.toDouble() / shots
        val struggling = (missStreak / 3.0 + (0.45 - accuracy).coerceAtLeast(0.0) +
            (0.4 - priorSkill).coerceAtLeast(0.0)).coerceIn(0.0, 1.0)
        val skilled = (successStreak / 4.0 + (accuracy - 0.65).coerceAtLeast(0.0) +
            (priorSkill - 0.6).coerceAtLeast(0.0)).coerceIn(0.0, 1.0)
        val pace = if (shots == 0) 0.0 else (6000.0 / (totalShotMillis / shots + 6000.0)).coerceIn(0.0, 1.0)
        val progress = if (initialOccupied <= 0) 0.0 else
            (1.0 - snapshot.occupied.toDouble() / initialOccupied).coerceIn(0.0, 1.0)
        val scarcity = (8.0 / remaining.coerceAtLeast(1)).coerceIn(0.0, 1.0)
        val congestion = (snapshot.occupied.toDouble() / (snapshot.rows.coerceAtLeast(1) * 11)).coerceIn(0.0, 1.0)
        for (i in 0..5) {
            val count = snapshot.counts[i]
            if (count == 0) continue
            val group = snapshot.largestGroups[i]
            val access = snapshot.exposed[i].toDouble() / count
            val opportunity = (if (group >= 2) config.matchWeight else 0.0) + access * config.accessWeight +
                snapshot.nearObjectives[i].coerceAtMost(3) * config.objectiveWeight
            val difficulty = tier * (0.55 + congestion * 0.25) + skilled * 0.2 + pace * 0.1
            var weight = 1.0 + count.toDouble() / snapshot.occupied.coerceAtLeast(1) +
                opportunity * (1.2 - difficulty + struggling * 0.5 + scarcity * 0.2)
            if (group >= 5) weight *= 1.0 - difficulty * 0.25
            if (group == 1) weight *= 1.0 + difficulty * 0.25
            if (progress > 0.8) weight *= 1.0 + opportunity * 0.1
            val color = BubbleColor.entries[i]
            val repeats = recent.count { it == color }
            weight *= (1.0 - repeats * config.repeatPenalty).coerceAtLeast(0.45)
            if (recent.size >= 2 && recent.peekLast() == color && recent.elementAt(recent.size - 2) == color) weight *= 0.55
            if (recent.size == 4 && recent.elementAt(0) == recent.elementAt(2) &&
                recent.elementAt(1) == recent.elementAt(3) && recent.peekLast() != color &&
                recent.elementAt(2) == color) weight *= 0.65
            if (selections - lastSelected[i] > 6) weight *= config.starvationBoost
            if (nearMissSelections > 0 && nearMissColor == color) weight *= config.nearMissBoost
            result[i] = weight.coerceIn(config.minWeight, config.maxWeight)
        }
        if (colors > 1 && recent.size >= 3) {
            val last = recent.peekLast()
            if (recent.elementAt(recent.size - 2) == last && recent.elementAt(recent.size - 3) == last) {
                result[last.ordinal] = 0.0
            }
        }
        return result
    }

    fun recordShot(popped: Int, elapsedMillis: Long) {
        shots++
        totalShotMillis += elapsedMillis.coerceIn(0L, 120_000L)
        if (popped > 0) {
            successful++
            successStreak++
            missStreak = 0
        } else {
            missStreak++
            successStreak = 0
        }
    }

    fun noteNearMiss(color: BubbleColor) {
        if (color.ordinal !in 0..5) return
        nearMissColor = color
        nearMissSelections = 2
    }

    fun completeLevel(won: Boolean, elapsedMillis: Long) {
        if (shots == 0) return
        SessionPerformance.record(successful.toDouble() / shots, won, elapsedMillis)
    }

    private fun remember(color: BubbleColor) {
        if (nearMissSelections > 0) nearMissSelections--
        selections++
        lastSelected[color.ordinal] = selections
        recent.addLast(color)
        if (recent.size > 4) recent.removeFirst()
    }

    private fun nextDouble(): Double {
        randomState = randomState xor (randomState ushr 12)
        randomState = randomState xor (randomState shl 25)
        randomState = randomState xor (randomState ushr 27)
        val value = randomState * 0x2545F4914F6CDD1DL
        return (value ushr 11).toDouble() / 9_007_199_254_740_992.0
    }
}

data class SmartBallProviderCheckpoint(
    val recent: List<Int>, val lastSelected: IntArray, val selections: Int, val shots: Int,
    val successful: Int, val successStreak: Int, val missStreak: Int, val totalShotMillis: Long,
    val initialOccupied: Int, val nearMissColor: Int, val nearMissSelections: Int, val randomState: Long
)

data class StrategyConfiguration(
    val matchWeight: Double = 0.8,
    val accessWeight: Double = 0.9,
    val objectiveWeight: Double = 0.15,
    val repeatPenalty: Double = 0.17,
    val starvationBoost: Double = 1.3,
    val nearMissBoost: Double = 1.5,
    val minWeight: Double = 0.35,
    val maxWeight: Double = 4.0
)

/** Rolling skill estimate for later levels in this offline play session. */
private object SessionPerformance {
    private var estimate = 0.5

    @Synchronized fun skill(): Double = estimate

    @Synchronized fun record(accuracy: Double, won: Boolean, elapsedMillis: Long) {
        val pace = (120_000.0 / (elapsedMillis.coerceAtLeast(0L) + 120_000.0)).coerceIn(0.0, 1.0)
        val result = accuracy * 0.65 + pace * 0.15 + (if (won) 0.2 else 0.0)
        estimate = (estimate * 0.8 + result * 0.2).coerceIn(0.0, 1.0)
    }
}
