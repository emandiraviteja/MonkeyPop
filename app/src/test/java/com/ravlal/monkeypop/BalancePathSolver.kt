package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.BalanceRules
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.player.LauncherMotion
import com.ravlal.monkeypop.game.player.SmartBallProvider
import com.ravlal.monkeypop.game.player.BubbleQueue
import com.ravlal.monkeypop.game.bubble.BoardSnapshot
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.bubble.ShotGeometry
import kotlin.math.sqrt

/**
 * Bounded headless search for ordinary Balance boards. Uses the game's staggered
 * grid, circle contacts, match/fall rules and two-bubble swap. Searches direct
 * shots only at a 20:9 reference viewport. A missing path rejects a test board.
 */
internal object BalancePathSolver {
    private const val WIDTH = 11
    private const val ROWS = 40
    private const val LAUNCH_X = 6.5
    private const val LAUNCH_Y = 22.11
    private const val DY = 0.86
    private val colors = "rybgpk"
    private val neighbors = Array(WIDTH * ROWS) { n ->
        val r = n / WIDTH
        val c = n % WIDTH
        val adjacent = mutableListOf<Int>()
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = r + dr
            val nc = c + dc
            if (nr !in 0 until ROWS || nc !in 0 until WIDTH || (nr % 2 == 1 && nc == 10)) continue
            val dx = (nc + nr % 2 * 0.5) - (c + r % 2 * 0.5)
            if (kotlin.math.abs(dx) <= 0.5 && dr != 0 || dr == 0 && kotlin.math.abs(dx) == 1.0) {
                adjacent.add(nr * WIDTH + nc)
            }
        }
        adjacent.toIntArray()
    }
    private fun x(n: Int) = 1.25 + n % WIDTH + (n / WIDTH % 2) * 0.5
    private fun y(n: Int) = 0.5 + n / WIDTH * DY
    private fun valid(n: Int) = n >= 0 && n < WIDTH * ROWS && (n / WIDTH % 2 == 0 || n % WIDTH != 10)

    private data class State(val board: String, val queue: String, val last: Char, val path: List<Pair<Int, Boolean>>)

    private data class AdaptiveState(val board: String, val current: BubbleColor?, val next: BubbleColor?)

    /** Bounded reference search, branching on the same adaptive two-slot queue as gameplay. */
    fun solveAdaptive(level: MyLevel, beamWidth: Int = 12, maxCandidates: Int = 20_000): List<Pair<Int, Boolean>>? {
        var frontier = listOf(emptyList<Pair<Int, Boolean>>())
        var examined = 0
        repeat(level.mMove) {
            val next = HashMap<String, Pair<List<Pair<Int, Boolean>>, AdaptiveState>>()
            for (path in frontier) {
                val state = simulateAdaptive(level, path) ?: continue
                if (won(level, state.board)) return path
                if (state.current == null) continue
                val occupied = state.board.indices.filter { state.board[it] != '0' }
                val aims = (occupied.flatMap { neighbors[it].toList() } + (0 until WIDTH))
                    .distinct().filter { valid(it) && state.board[it] == '0' && y(it) < LAUNCH_Y - 1 }
                for (aim in aims) for (swap in 0..if (state.next != null && state.next != state.current) 1 else 0) {
                    if (++examined > maxCandidates) return null
                    val child = path + (aim to (swap == 1))
                    val result = simulateAdaptive(level, child) ?: continue
                    if (won(level, result.board)) return child
                    val key = result.board + result.current?.ordinal + result.next?.ordinal
                    next.putIfAbsent(key, child to result)
                }
            }
            if (next.isEmpty()) return null
            frontier = next.values.sortedBy { (_, state) -> state.board.count { it != '0' } }
                .take(beamWidth).map { it.first }
        }
        return null
    }

    /** Replay a reference-grid route with the same adaptive two-slot queue as gameplay. */
    fun replayAdaptive(level: MyLevel, path: List<Pair<Int, Boolean>>): Boolean =
        simulateAdaptive(level, path)?.board?.let { won(level, it) } == true

    private fun won(level: MyLevel, board: String): Boolean =
        if (level.mLevelType?.isCollect == true) board.none { it == 'x' || it == 'X' }
        else board.all { it == '0' }

    private fun simulateAdaptive(level: MyLevel, path: List<Pair<Int, Boolean>>): AdaptiveState? {
        var board = level.mBubble.filterNot(Char::isWhitespace).padEnd(WIDTH * ROWS, '0')
        if (board.length != WIDTH * ROWS || path.size > level.mMove) return null
        var rows = level.mBubble.filterNot(Char::isWhitespace).length / WIDTH + 1
        val provider = SmartBallProvider(level.mLevel, level.mBubble.hashCode(),
            BubbleColor.entries.take(6)) { snapshot(board, rows) }
        val queue = BubbleQueue(level.mPlayer.toCharArray(), provider)
        for ((aim, swap) in path) {
            if (won(level, board)) break
            if (swap) queue.switchBubble()
            val color = queue.popBubble() ?: return null
            val symbol = when (color) {
                BubbleColor.BLUE -> 'b'
                BubbleColor.RED -> 'r'
                BubbleColor.YELLOW -> 'y'
                BubbleColor.GREEN -> 'g'
                BubbleColor.PURPLE -> 'p'
                BubbleColor.PINK -> 'k'
                else -> return null
            }
            val before = board.count { it != '0' }
            val occupied = board.indices.filter { board[it] != '0' }
            val hit = landing(aim, occupied, board, LAUNCH_X) ?: return null
            val withShot = board.toCharArray().also { it[hit] = symbol }
            if (flood(listOf(hit), withShot) { it == symbol }.size == 2) {
                provider.noteNearMiss(color)
            }
            board = shoot(board, aim, symbol, LAUNCH_X) ?: return null
            rows = board.indexOfLast { it != '0' } / WIDTH + 2
            provider.recordShot((before + 1 - board.count { it != '0' }).coerceAtLeast(0), 1_000L)
            queue.refreshLauncher()
        }
        return AdaptiveState(board, queue.getBubble(), queue.getNextBubble())
    }

    private fun snapshot(board: String, rows: Int): BoardSnapshot {
        val counts = IntArray(6)
        val groups = IntArray(6)
        val exposed = IntArray(6)
        val objectives = IntArray(6)
        val seen = BooleanArray(board.length)
        val order = "brygpk"
        for (n in board.indices) {
            val color = order.indexOf(board[n])
            if (color < 0) continue
            counts[color]++
            if (neighbors[n].any { it / WIDTH >= n / WIDTH && board[it] == '0' }) exposed[color]++
            if (neighbors[n].any { board[it] == 'x' || board[it] == 'X' }) objectives[color]++
            if (seen[n]) continue
            val pending = ArrayDeque<Int>()
            pending.add(n)
            seen[n] = true
            var size = 0
            while (pending.isNotEmpty()) {
                size++
                for (next in neighbors[pending.removeFirst()]) {
                    if (!seen[next] && board[next] == board[n]) {
                        seen[next] = true
                        pending.add(next)
                    }
                }
            }
            groups[color] = maxOf(groups[color], size)
        }
        val occupied = board.count { it != '0' }
        return BoardSnapshot(counts, groups, exposed, objectives, occupied, rows)
    }

    fun solve(level: MyLevel, beamWidth: Int = 64): List<Pair<Int, Boolean>>? {
        val initial = level.mBubble.filterNot(Char::isWhitespace).padEnd(WIDTH * ROWS, '0')
        require(initial.length == WIDTH * ROWS)
        var frontier = listOf(State(initial, level.mPlayer, '0', emptyList()))
        val launcher = LauncherMotion(13f)
        repeat(level.mMove) {
            val next = mutableMapOf<String, State>()
            for (state in frontier) {
                if (state.queue.isEmpty()) continue
                val queue = state.queue.toCharArray()
                val available = state.board.filter { it in colors }.toSet().toList()
                if (available.isEmpty()) return state.path
                val first = if (state.last == '0') null else state.last
                if (queue[0] !in available) queue[0] = available.firstOrNull { it != first } ?: available.first()
                if (queue.size > 1 && (queue[1] !in available || queue[1] == queue[0])) {
                    queue[1] = available.firstOrNull { it != queue[0] } ?: available.first()
                }
                val occupied = state.board.indices.filter { state.board[it] != '0' }
                // Existing balance fixtures use a narrower aim subset to keep this beam search bounded.
                val slots = (occupied.flatMap { neighbors[it].toList() } + (0 until WIDTH))
                    .distinct().filter { valid(it) && state.board[it] == '0' && y(it) < LAUNCH_Y - 1 &&
                        (it / WIDTH % 2 == 0 || it % WIDTH != WIDTH - 1) }
                for (aim in slots) {
                    val hit = landing(aim, occupied, state.board, launcher.x.toDouble()) ?: continue
                    for (swap in 0..if (queue.size > 1 && queue[0] != queue[1]) 1 else 0) {
                        val color = queue[swap]
                        val board = state.board.toCharArray()
                        board[hit] = color
                        val group = flood(listOf(hit), board) { it == color }
                        if (group.size >= 3) group.forEach { board[it] = '0' }
                        val ceiling = (0 until WIDTH).filter { board[it] != '0' }
                        val attached = flood(ceiling, board) { it != '0' }
                        for (n in occupied + hit) if (n !in attached) board[n] = '0'
                        val left = board.indices.count { board[it] != '0' && it % WIDTH < 5 }
                        val right = board.indices.count { board[it] != '0' && it % WIDTH > 5 }
                        if (level.mLevelType?.isBalance == true && BalanceRules.isLost(left, right, level.mLevelType!!.balanceLimit)) continue
                        val path = state.path + (aim to (swap == 1))
                        if (board.all { it == '0' }) return path
                        val remaining = if (swap == 1) {
                            queue[0] + queue.concatToString(2, queue.size)
                        } else queue.concatToString(1, queue.size)
                        val b = board.concatToString()
                        val candidate = State(b, remaining, color, path)
                        next.putIfAbsent(b + remaining.take(3) + color, candidate)
                    }
                }
            }
            if (next.isEmpty()) return null
            frontier = next.values.sortedBy { state ->
                val left = state.board.indices.count { state.board[it] != '0' && it % WIDTH < 5 }
                val right = state.board.indices.count { state.board[it] != '0' && it % WIDTH > 5 }
                state.board.count { c -> c != '0' } * 2 + kotlin.math.abs(left - right) * 3
            }.take(beamWidth)
            if (level.mLevelType?.hasMovingLauncher == true) {
                launcher.nextTurn()
                launcher.advance(LauncherMotion.DURATION_MS)
            }
        }
        return null
    }

    // A Double Shooter pair follows the same aim. Balance is checked after both land.
    fun solveDouble(level: MyLevel, beamWidth: Int = 12): List<Pair<Int, Boolean>>? {
        val initial = level.mBubble.filterNot(Char::isWhitespace).padEnd(WIDTH * ROWS, '0')
        require(initial.length == WIDTH * ROWS && level.mPlayer.length % 2 == 0)
        var frontier = listOf(State(initial, level.mPlayer, '0', emptyList()))
        val launcher = LauncherMotion(13f)
        repeat(level.mMove) {
            val next = mutableMapOf<String, State>()
            for (state in frontier) {
                if (state.queue.length < 2) continue
                val queue = state.queue.toCharArray()
                val available = state.board.filter { it in colors }.toSet().toList()
                if (available.isEmpty()) return state.path
                if (queue[0] !in available) queue[0] = available.firstOrNull { it != state.last } ?: available.first()
                if (queue[1] !in available || queue[1] == queue[0]) {
                    queue[1] = available.firstOrNull { it != queue[0] } ?: available.first()
                }
                val occupied = state.board.indices.filter { state.board[it] != '0' }
                val aims = (occupied + occupied.flatMap { neighbors[it].toList() } + (0 until WIDTH))
                    .distinct().filter { valid(it) && y(it) < LAUNCH_Y - 1 &&
                        (it / WIDTH % 2 == 0 || it % WIDTH != WIDTH - 1) }
                for (aim in aims) for (swap in 0..if (queue[0] != queue[1]) 1 else 0) {
                    val first = shoot(state.board, aim, queue[swap], launcher.x.toDouble()) ?: continue
                    val second = if (first.all { it == '0' }) first else
                        shoot(first, aim, queue[1 - swap], launcher.x.toDouble()) ?: continue
                    val left = second.indices.count { second[it] != '0' && it % WIDTH < 5 }
                    val right = second.indices.count { second[it] != '0' && it % WIDTH > 5 }
                    if (BalanceRules.isLost(left, right, level.mLevelType!!.balanceLimit)) continue
                    val path = state.path + (aim to (swap == 1))
                    if (second.all { it == '0' }) return path
                    val remaining = queue.concatToString(2, queue.size)
                    val candidate = State(second, remaining, queue[1 - swap], path)
                    next.putIfAbsent(second + remaining.take(4), candidate)
                }
            }
            if (next.isEmpty()) return null
            frontier = next.values.sortedBy { state ->
                val left = state.board.indices.count { state.board[it] != '0' && it % WIDTH < 5 }
                val right = state.board.indices.count { state.board[it] != '0' && it % WIDTH > 5 }
                state.board.count { it != '0' } * 2 + kotlin.math.abs(left - right) * 3
            }.take(beamWidth)
            if (level.mLevelType?.hasMovingLauncher == true) {
                launcher.nextTurn()
                launcher.advance(LauncherMotion.DURATION_MS)
            }
        }
        return null
    }

    private fun shoot(board: String, aim: Int, color: Char, launchX: Double): String? {
        val occupied = board.indices.filter { board[it] != '0' }
        val hit = landing(aim, occupied, board, launchX) ?: return null
        val cells = board.toCharArray()
        cells[hit] = color
        val group = flood(listOf(hit), cells) { it == color }
        if (group.size >= 3) group.forEach { cells[it] = '0' }
        val ceiling = (0 until WIDTH).filter { cells[it] != '0' }
        val attached = flood(ceiling, cells) { it != '0' }
        for (n in occupied + hit) if (n !in attached) cells[n] = '0'
        return cells.concatToString()
    }

    private fun flood(seeds: List<Int>, board: CharArray, allowed: (Char) -> Boolean): Set<Int> {
        val seen = seeds.toMutableSet()
        val todo = ArrayDeque(seeds)
        while (todo.isNotEmpty()) {
            for (n in neighbors[todo.removeFirst()]) {
                if (allowed(board[n]) && seen.add(n)) todo.addLast(n)
            }
        }
        return seen
    }

    // Sweep the ray to its first circle contact, then select the nearest free neighbor.
    private fun landing(aim: Int, occupied: List<Int>, board: String, launchX: Double = LAUNCH_X): Int? {
        val ax = x(aim) - launchX
        val ay = y(aim) - LAUNCH_Y
        val norm = sqrt(ax * ax + ay * ay)
        val dx = ax / norm
        val dy = ay / norm
        if (dy >= 0) return null
        var distance = (0.5 - LAUNCH_Y) / dy
        var contact = -1
        for (n in occupied) {
            val entry = ShotGeometry.entryDistance(
                launchX, LAUNCH_Y, dx, dy, distance, x(n), y(n), 1.0
            )
            if (entry != null && entry <= distance) {
                distance = entry
                contact = n
            }
        }
        val px = launchX + dx * distance
        val py = LAUNCH_Y + dy * distance
        if (px !in 0.5..12.5) return null
        val candidates = if (contact < 0) (0 until WIDTH).toList() else neighbors[contact].toList()
        return candidates.filter { valid(it) && board[it] == '0' }
            .minByOrNull { val a = x(it) - px; val b = y(it) - py; a * a + b * b }
    }
}
