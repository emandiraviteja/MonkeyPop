package com.ravlal.monkeypop

import com.ravlal.monkeypop.game.level.BalanceRules
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.player.LauncherMotion
import com.ravlal.monkeypop.game.player.SmartBallProvider
import com.ravlal.monkeypop.game.player.BubbleQueue
import com.ravlal.monkeypop.game.bubble.BoardSnapshot
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.bubble.BubbleResolution
import com.ravlal.monkeypop.game.bubble.IceShellRules
import com.ravlal.monkeypop.game.bubble.ShotGeometry
import java.util.Random
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Bounded headless search for Balance and extended mechanic boards. Uses the game's
 * staggered grid, circle contacts, match/fall rules, two-bubble swap, and production
 * rules for ticking bombs, chameleons, key/gate collection, portals, moving gates,
 * and ice shells. A missing path rejects a test board within the search budget.
 */
internal object BalancePathSolver {
    private const val WIDTH = 11
    private const val ROWS = 40
    private const val LAUNCH_X = 6.5
    private const val LAUNCH_Y = 22.11
    private const val SCREEN_WIDTH = 13.0
    private const val DY = 0.86
    private const val BOMB_MOVE_PENALTY = 3
    private val colors = "rybgpk"
    private val lockedColors = "RYBGPK"
    private val extendedTypes = setOf(
        LevelType.TICKING_BOMB,
        LevelType.CHAMELEON,
        LevelType.BOMB_CHAMELEON,
        LevelType.KEY_COLLECTION,
        LevelType.PORTAL_PAIR,
        LevelType.MOVING_GATE,
        LevelType.ICE_SHELL
    )

    fun isExtendedType(type: LevelType?): Boolean = type in extendedTypes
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
            if (abs(dx) <= 0.5 && dr != 0 || dr == 0 && abs(dx) == 1.0) {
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
        if (isExtendedType(level.mLevelType)) return solveExtended(level, beamWidth, maxCandidates)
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
        if (isExtendedType(level.mLevelType)) replayExtended(level, path)
        else simulateAdaptive(level, path)?.board?.let { won(level, it) } == true

    /**
     * Bounded search supporting extended mechanics:
     * ticking_bomb, chameleon, bomb_chameleon, key_collection, portal_pair, moving_gate, ice_shell.
     */
    fun solveExtended(
        level: MyLevel,
        beamWidth: Int = 12,
        maxCandidates: Int = 20_000
    ): List<Pair<Int, Boolean>>? {
        var frontier = listOf(emptyList<Pair<Int, Boolean>>())
        var examined = 0
        repeat(level.mMove) {
            val next = HashMap<String, Pair<List<Pair<Int, Boolean>>, ExtendedState>>()
            for (path in frontier) {
                val state = simulateExtended(level, path) ?: continue
                if (state.lost) continue
                if (wonExtended(level, state)) return path
                if (state.remainingMoves <= 0 || state.current == null) continue
                val aims = candidateAims(level.mLevelType, state.board)
                val swapLimit = if (state.next != null && state.next != state.current) 1 else 0
                for (aim in aims) for (swap in 0..swapLimit) {
                    if (++examined > maxCandidates) return null
                    val child = path + (aim to (swap == 1))
                    val result = simulateExtended(level, child) ?: continue
                    if (result.lost) continue
                    if (wonExtended(level, result)) return child
                    val key = stateKey(result)
                    val prev = next[key]
                    if (prev == null || result.remainingMoves > prev.second.remainingMoves) {
                        next[key] = child to result
                    }
                }
            }
            if (next.isEmpty()) return null
            frontier = next.values
                .sortedBy { (_, st) -> heuristicScore(level, st) }
                .take(beamWidth)
                .map { it.first }
        }
        return null
    }

    /** Replay a reference-grid route using the extended mechanic simulator. */
    fun replayExtended(level: MyLevel, path: List<Pair<Int, Boolean>>): Boolean {
        val state = simulateExtended(level, path) ?: return false
        return !state.lost && wonExtended(level, state)
    }

    /** Exposed for targeted unit tests verifying per-turn mechanic state transitions. */
    internal fun inspectExtended(level: MyLevel, path: List<Pair<Int, Boolean>>): ExtendedSnapshot? {
        val state = simulateExtended(level, path) ?: return null
        return ExtendedSnapshot(
            board = state.board,
            remainingMoves = state.remainingMoves,
            keysRemaining = state.keysRemaining,
            iceRemaining = state.ice.count { it },
            activeBombs = state.board.indices.count { state.board[it] != '0' && state.bombTimers[it] > 0 },
            minBombTimer = state.board.indices
                .filter { state.board[it] != '0' && state.bombTimers[it] > 0 }
                .minOfOrNull { state.bombTimers[it] } ?: -1,
            chameleons = state.board.indices.count { state.board[it] != '0' && state.chameleon[it] },
            gateOpenIndex = state.gateOpenIndex,
            lost = state.lost,
            won = !state.lost && wonExtended(level, state)
        )
    }

    internal data class ExtendedSnapshot(
        val board: String,
        val remainingMoves: Int,
        val keysRemaining: Int,
        val iceRemaining: Int,
        val activeBombs: Int,
        val minBombTimer: Int,
        val chameleons: Int,
        val gateOpenIndex: Int,
        val lost: Boolean,
        val won: Boolean
    )

    private class ExtendedState(
        val board: String,
        val bombTimers: IntArray,
        val chameleon: BooleanArray,
        val ice: BooleanArray,
        val gateOpenIndex: Int,
        val keysRemaining: Int,
        val remainingMoves: Int,
        val lost: Boolean,
        val current: BubbleColor?,
        val next: BubbleColor?
    )

    private fun wonExtended(level: MyLevel, state: ExtendedState): Boolean = when (level.mLevelType) {
        LevelType.COLLECT_ITEM -> state.board.none { it == 'x' || it == 'X' }
        LevelType.KEY_COLLECTION -> state.keysRemaining == 0
        else -> state.board.all { it == '0' }
    }

    private fun heuristicScore(level: MyLevel, st: ExtendedState): Int {
        val occ = st.board.count { it != '0' }
        val iceCnt = st.ice.count { it }
        val obsCnt = st.board.count { it == 'o' }
        val minBomb = st.board.indices
            .filter { st.board[it] != '0' && st.bombTimers[it] > 0 }
            .minOfOrNull { st.bombTimers[it] } ?: 99
        val bombPenalty = if (minBomb <= 2) (3 - minBomb) * 20 else 0
        val keyWeight = if (level.mLevelType == LevelType.KEY_COLLECTION) st.keysRemaining * 25 else 0
        val moveBonus = -st.remainingMoves * 2
        return occ * 2 + iceCnt * 4 + obsCnt * 2 + keyWeight + bombPenalty + moveBonus
    }

    private fun stateKey(st: ExtendedState): String = buildString(st.board.length + 32) {
        append(st.board)
        append('|').append(st.keysRemaining)
        append('|').append(st.gateOpenIndex)
        append('|').append(st.current?.ordinal ?: -1)
        append('|').append(st.next?.ordinal ?: -1)
        for (i in st.board.indices) {
            if (st.board[i] == '0') continue
            if (st.bombTimers[i] > 0) append('B').append(i).append(':').append(st.bombTimers[i])
            if (st.chameleon[i]) append('C').append(i)
            if (st.ice[i]) append('I').append(i)
        }
    }

    private fun candidateAims(levelType: LevelType?, board: String): List<Int> {
        val occupied = board.indices.filter { board[it] != '0' }
        val base = (occupied.flatMap { neighbors[it].toList() } + (0 until WIDTH))
            .distinct()
            .filter { valid(it) && board[it] == '0' && y(it) < LAUNCH_Y - 1 }
        if (levelType == LevelType.PORTAL_PAIR) {
            // Also expose mirror-wall side slots so portal shots can target opposite flanks.
            val portalExtras = (0 until minOf(ROWS, 14)).flatMap { r ->
                listOf(r * WIDTH, r * WIDTH + if (r % 2 == 1) WIDTH - 2 else WIDTH - 1)
            }.filter { valid(it) && board[it] == '0' && y(it) < LAUNCH_Y - 1 }
            return (base + portalExtras).distinct()
        }
        return base
    }

    private fun simulateExtended(level: MyLevel, path: List<Pair<Int, Boolean>>): ExtendedState? {
        val raw = level.mBubble.filterNot(Char::isWhitespace)
        if (raw.isEmpty() || raw.length % WIDTH != 0 || raw.length > WIDTH * ROWS) return null
        val board = raw.padEnd(WIDTH * ROWS, '0').toCharArray()
        val rawRows = raw.length / WIDTH
        val totalRows = rawRows + 1
        val bombTimers = IntArray(WIDTH * ROWS)
        val chameleon = BooleanArray(WIDTH * ROWS)
        val ice = BooleanArray(WIDTH * ROWS)
        val type = level.mLevelType

        val gateCells = if (type == LevelType.MOVING_GATE) {
            board.indices.filter { board[it] == 'o' }.sorted().toIntArray()
        } else IntArray(0)
        val gateDestroyed = BooleanArray(gateCells.size)
        var gateOpenIndex = -1
        var keysRemaining = if (type == LevelType.KEY_COLLECTION) board.count { it == 'z' } else 0

        // Setup initial special mechanics matching BubbleSystem.assignSpecialMechanics().
        when (type) {
            LevelType.ICE_SHELL -> {
                val candidates = board.indices.filter { board[it] in colors }
                val shells = IceShellRules.selectShells(
                    candidates = candidates,
                    levelNumber = level.mLevel,
                    rowOf = { it / WIDTH },
                    colOf = { it % WIDTH }
                )
                shells.forEach { ice[it] = true }
            }
            LevelType.TICKING_BOMB, LevelType.CHAMELEON, LevelType.BOMB_CHAMELEON -> {
                assignBombsAndChameleons(level, board, totalRows, bombTimers, chameleon)
            }
            else -> Unit
        }

        var rows = rawRows + 1
        var remainingMoves = level.mMove
        var lost = false

        val provider = SmartBallProvider(
            level.mLevel,
            level.mBubble.hashCode(),
            BubbleColor.entries.take(6)
        ) { snapshot(board.concatToString(), rows) }
        val queue = BubbleQueue(level.mPlayer.toCharArray(), provider)

        fun clearCell(idx: Int) {
            board[idx] = '0'
            bombTimers[idx] = 0
            chameleon[idx] = false
            ice[idx] = false
        }

        fun dropFloaters() {
            val ceiling = (0 until WIDTH).filter { board[it] != '0' }
            val connected = BubbleResolution.connectedFrom(
                roots = ceiling,
                neighbors = { idx -> neighbors[idx].asIterable() },
                isOccupied = { idx -> board[idx] != '0' }
            )
            var keyOpened = false
            for (i in board.indices) {
                if (board[i] != '0' && i !in connected) {
                    if (type == LevelType.KEY_COLLECTION && board[i] == 'z') {
                        keysRemaining = (keysRemaining - 1).coerceAtLeast(0)
                        if (keysRemaining == 0) keyOpened = true
                    }
                    clearCell(i)
                }
            }
            if (keyOpened) {
                for (i in board.indices) if (board[i] == 'Z') clearCell(i)
                dropFloaters()
            }
        }

        fun markGateDestroyed(idx: Int) {
            if (type != LevelType.MOVING_GATE) return
            val gi = gateCells.indexOf(idx)
            if (gi >= 0) gateDestroyed[gi] = true
        }

        for ((aim, swap) in path) {
            val tempState = ExtendedState(
                board.concatToString(), bombTimers, chameleon, ice,
                gateOpenIndex, keysRemaining,
                remainingMoves, lost, queue.getBubble(), queue.getNextBubble()
            )
            if (lost || wonExtended(level, tempState)) break
            if (remainingMoves <= 0) return null
            if (swap) queue.switchBubble()
            val color = queue.popBubble() ?: return null
            val symbol = bubbleColorToChar(color) ?: return null
            val beforeOcc = board.count { it != '0' }
            val occupied = board.indices.filter { board[it] != '0' }
            val hit = if (type == LevelType.PORTAL_PAIR) {
                landingPortal(aim, occupied, board)
            } else {
                landing(aim, occupied, board.concatToString(), LAUNCH_X)
            } ?: return null

            board[hit] = symbol
            val group = flood(listOf(hit), board) { it == symbol }
            if (group.size == 2) provider.noteNearMiss(color)

            if (group.size >= 3) {
                val adjKeys = if (type == LevelType.KEY_COLLECTION) {
                    group.flatMap { neighbors[it].toList() }.filter { board[it] == 'z' }.distinct()
                } else emptyList()
                val adjIce = if (type == LevelType.ICE_SHELL) {
                    group.flatMap { neighbors[it].toList() }
                        .filter { ice[it] && it !in group }
                        .distinct()
                } else emptyList()
                for (cell in group) {
                    if (type == LevelType.ICE_SHELL && ice[cell]) {
                        // Direct match cracks the shell instead of popping immediately.
                        ice[cell] = false
                    } else {
                        clearCell(cell)
                    }
                }
                for (k in adjKeys) {
                    if (board[k] == 'z') {
                        clearCell(k)
                        keysRemaining = (keysRemaining - 1).coerceAtLeast(0)
                    }
                }
                for (ic in adjIce) ice[ic] = false
                if (type == LevelType.KEY_COLLECTION && keysRemaining == 0) {
                    for (i in board.indices) if (board[i] == 'Z') clearCell(i)
                }
            }

            // checkLockedBubble() + checkObstacleBubble() on the landed shot cell.
            for (nb in neighbors[hit]) {
                val ch = board[nb]
                if (ch in lockedColors) {
                    board[nb] = ch.lowercaseChar()
                }
                if (ch == 'o') {
                    markGateDestroyed(nb)
                    clearCell(nb)
                    clearCell(hit)
                }
            }

            dropFloaters()
            remainingMoves -= 1

            // After-shot periodic mechanic.
            when (type) {
                LevelType.MOVING_GATE -> {
                    val nextOpen = BubbleResolution.nextGateOpenIndex(gateCells.size, gateOpenIndex) { gi ->
                        val cell = gateCells[gi]
                        !gateDestroyed[gi] && (board[cell] == '0' || board[cell] == 'o')
                    }
                    if (nextOpen != null) {
                        gateOpenIndex = nextOpen
                        val openedClosedCell = board[gateCells[gateOpenIndex]] == 'o'
                        for (gi in gateCells.indices) {
                            if (gateDestroyed[gi]) continue
                            val cell = gateCells[gi]
                            if (board[cell] != '0' && board[cell] != 'o') continue
                            board[cell] = if (gi == gateOpenIndex) '0' else 'o'
                        }
                        if (openedClosedCell) dropFloaters()
                    }
                }
                LevelType.TICKING_BOMB, LevelType.BOMB_CHAMELEON -> {
                    var exploded = 0
                    for (i in board.indices) {
                        if (board[i] != '0' && bombTimers[i] > 0) {
                            bombTimers[i] -= 1
                            if (bombTimers[i] == 0) {
                                bombTimers[i] = -1
                                exploded++
                            }
                        }
                    }
                    if (exploded > 0) {
                        if (type == LevelType.TICKING_BOMB && level.mLevel in 301..330) {
                            lost = true
                        } else {
                            remainingMoves = (remainingMoves - exploded * BOMB_MOVE_PENALTY).coerceAtLeast(0)
                        }
                    }
                    if (type == LevelType.BOMB_CHAMELEON) {
                        shiftChameleons(board, chameleon)
                    }
                }
                LevelType.CHAMELEON -> shiftChameleons(board, chameleon)
                else -> Unit
            }

            val lastOcc = board.indexOfLast { it != '0' }
            rows = if (lastOcc < 0) 1 else lastOcc / WIDTH + 2
            provider.recordShot((beforeOcc + 1 - board.count { it != '0' }).coerceAtLeast(0), 1_000L)
            queue.refreshLauncher()
        }

        return ExtendedState(
            board = board.concatToString(),
            bombTimers = bombTimers,
            chameleon = chameleon,
            ice = ice,
            gateOpenIndex = gateOpenIndex,
            keysRemaining = keysRemaining,
            remainingMoves = remainingMoves,
            lost = lost,
            current = queue.getBubble(),
            next = queue.getNextBubble()
        )
    }

    private fun assignBombsAndChameleons(
        level: MyLevel,
        board: CharArray,
        totalRows: Int,
        bombTimers: IntArray,
        chameleon: BooleanArray
    ) {
        val type = level.mLevelType ?: return
        val hasBombs = type == LevelType.TICKING_BOMB || type == LevelType.BOMB_CHAMELEON
        val hasChameleons = type == LevelType.CHAMELEON || type == LevelType.BOMB_CHAMELEON
        if (!hasBombs && !hasChameleons) return

        val num = level.mLevel
        val rng = Random(num * 31L + 7L)
        val minRow = 2
        val maxRow = (totalRows - 2).coerceAtLeast(minRow)
        val candidates = ArrayList<Int>()
        for (r in minRow..maxRow) {
            for (c in 0 until WIDTH) {
                val idx = r * WIDTH + c
                if (idx < board.size && board[idx] in colors) candidates.add(idx)
            }
        }
        if (candidates.isEmpty()) return
        java.util.Collections.shuffle(candidates, rng)
        val used = HashSet<Int>()

        if (hasBombs) {
            val bombCount = when {
                num in 571..600 -> 2
                num == 500 -> 4
                num in 476..499 -> 3
                num in 463..475 -> 3
                num in 451..462 -> 2
                num in 413..425 -> 3
                num in 401..412 -> 2
                type == LevelType.BOMB_CHAMELEON && num >= 385 -> 4
                type == LevelType.BOMB_CHAMELEON -> 3
                num in 320..330 -> 4
                num in 310..319 -> 3
                else -> 2
            }
            val startTimer = when {
                num in 571..600 -> 9
                num in 416..425 -> 6
                num in 401..415 -> 7
                num in 451..500 -> 6
                type == LevelType.BOMB_CHAMELEON && (num == 390 || num == 400) -> 6
                type == LevelType.BOMB_CHAMELEON && num >= 381 -> 5
                type == LevelType.BOMB_CHAMELEON -> 6
                num == 330 -> 6
                num in 320..329 -> 5
                num in 310..319 -> 6
                else -> 7
            }
            val maxPreferredRow = ((totalRows - 1) * 2 / 3).coerceAtLeast(minRow)
            val bombCandidates = candidates.sortedByDescending { idx ->
                val r = idx / WIDTH
                val c = idx % WIDTH
                val lowerNbs = neighbors[idx].filter { it / WIDTH == r + 1 }
                val shieldedBelow = lowerNbs.size == 2 && lowerNbs.all { board[it] != '0' }
                val filledNeighbors = neighbors[idx].count { board[it] != '0' }
                val interiorCol = c in 2..8
                val upperMid = r in minRow..maxPreferredRow
                (if (shieldedBelow) 100 else 0) +
                    filledNeighbors * 10 +
                    (if (interiorCol) 20 else 0) +
                    (if (upperMid) 15 else 0)
            }
            val usedColors = HashSet<Char>()
            var placed = 0
            for (requireUnique in booleanArrayOf(true, false)) {
                for (minDist in intArrayOf(3, 2)) {
                    for (idx in bombCandidates) {
                        if (placed >= bombCount) break
                        if (idx in used) continue
                        if (requireUnique && board[idx] in usedColors) continue
                        val r = idx / WIDTH
                        val c = idx % WIDTH
                        val tooClose = used.any { abs(it / WIDTH - r) + abs(it % WIDTH - c) < minDist }
                        if (tooClose) continue
                        val rowBonus = if (num == 330) {
                            when {
                                r <= 3 -> 4
                                r <= 5 -> 2
                                else -> 0
                            }
                        } else 0
                        bombTimers[idx] = startTimer + (placed % 2) + rowBonus
                        used.add(idx)
                        usedColors.add(board[idx])
                        placed++
                    }
                }
            }
        }

        if (hasChameleons) {
            val chamCount = when {
                num == 500 -> 6
                num in 476..499 -> 5
                num in 451..475 -> if (num >= 463) 5 else 4
                num in 426..450 -> if (num >= 440) 5 else 4
                type == LevelType.BOMB_CHAMELEON && num >= 381 -> 6
                type == LevelType.BOMB_CHAMELEON -> 4
                num == 360 -> 6
                num >= 346 -> 5
                else -> 4
            }
            var placed = 0
            for (idx in candidates) {
                if (placed >= chamCount) break
                if (idx in used) continue
                chameleon[idx] = true
                used.add(idx)
                placed++
            }
        }
    }

    private fun shiftChameleons(board: CharArray, chameleon: BooleanArray) {
        val palette = ArrayList<Char>(6)
        for (ch in board) {
            if (ch in colors && ch !in palette) palette.add(ch)
        }
        if (palette.size < 2) return
        for (i in board.indices) {
            if (chameleon[i] && board[i] in colors) {
                val idx = palette.indexOf(board[i])
                if (idx >= 0) board[i] = palette[(idx + 1) % palette.size]
            }
        }
    }

    private fun bubbleColorToChar(color: BubbleColor): Char? = when (color) {
        BubbleColor.BLUE -> 'b'
        BubbleColor.RED -> 'r'
        BubbleColor.YELLOW -> 'y'
        BubbleColor.GREEN -> 'g'
        BubbleColor.PURPLE -> 'p'
        BubbleColor.PINK -> 'k'
        else -> null
    }

    /** Matches PlayerBubble portal pair raycast: mirrors across center line once inside y band. */
    private fun landingPortal(aim: Int, occupied: List<Int>, board: CharArray): Int? {
        val ax = x(aim) - LAUNCH_X
        val ay = y(aim) - LAUNCH_Y
        val norm = hypot(ax, ay)
        if (norm < 1e-6 || ay >= 0.0) return null
        var vx = ax / norm
        val vy = ay / norm
        var px = LAUNCH_X
        var py = LAUNCH_Y
        val step = 0.1
        var portalUsed = false
        repeat(4096) {
            if (!portalUsed && py <= LAUNCH_Y * 0.68 && py >= LAUNCH_Y * 0.62) {
                px = (SCREEN_WIDTH - px).coerceIn(0.5, 12.5)
                vx = -vx
                portalUsed = true
            }
            if (px + vx * step < 0.5 || px + vx * step > 12.5) vx = -vx
            var travel = step
            var hitIdx = -1
            for (n in occupied) {
                val entry = ShotGeometry.entryDistance(px, py, vx, vy, travel, x(n), y(n), 1.0)
                if (entry != null && entry <= travel) {
                    travel = entry
                    hitIdx = n
                }
            }
            val toCeiling = if (vy < -1e-4) ((py - 0.5) / -vy).coerceAtLeast(0.0) else step
            if (toCeiling < travel) {
                travel = toCeiling
                hitIdx = -1
            }
            px = (px + vx * travel).coerceIn(0.5, 12.5)
            py += vy * travel
            if (hitIdx >= 0 || py <= 0.5) {
                val candidates = if (hitIdx < 0) (0 until WIDTH).toList() else neighbors[hitIdx].toList()
                return candidates.filter { valid(it) && board[it] == '0' }
                    .minByOrNull { val a = x(it) - px; val b = y(it) - py; a * a + b * b }
            }
        }
        return null
    }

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
