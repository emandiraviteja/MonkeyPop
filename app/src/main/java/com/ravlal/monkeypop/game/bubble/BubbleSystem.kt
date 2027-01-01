package com.ravlal.monkeypop.game.bubble

import com.ravlal.monkeypop.game.bubble.type.DummyBubble
import com.ravlal.monkeypop.game.bubble.type.ItemBubble
import com.ravlal.monkeypop.game.bubble.type.LargeItemBubble
import com.ravlal.monkeypop.game.bubble.type.LargeObstacleBubble
import com.ravlal.monkeypop.game.bubble.type.LockedBubble
import com.ravlal.monkeypop.game.bubble.type.ObstacleBubble
import com.ravlal.monkeypop.game.bubble.type.KeyPieceBubble
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.monkeypop.game.player.BasicBubble
import com.ravlal.monkeypop.game.player.PlayerBubble
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.ravlal_gameengine.Game
import java.util.ArrayDeque
import java.util.LinkedList
import java.util.Queue

class BubbleSystem(private val mGame: Game) {

    private val mBubbleList: MutableList<MutableList<Bubble>> = ArrayList()
    private val mBubblePool: MutableList<Bubble> = ArrayList()
    private val mRemovedList: MutableList<Bubble> = ArrayList()
    private val gateCells: MutableList<ObstacleBubble> = ArrayList()
    private val keyGates = ArrayList<KeyPieceBubble>()
    private var keysRemaining = 0
    private var keyGateOpened = false

    private val gridWidth: Float = GRID_WIDTH * mGame.pixelFactor
    private val gridHeight: Float = GRID_HEIGHT * mGame.pixelFactor

    private var mTotalRow: Int
    private var mRoot: Int = 0
    private var rotateAfterPop = false
    private var hexRotationPausedLogged = false
    private val levelType = (mGame.level as MyLevel).mLevelType
    private val launcherMotion = com.ravlal.monkeypop.game.player.LauncherMotion(mGame.screenWidth.toFloat())
    val isMovingLauncher: Boolean get() = levelType?.hasMovingLauncher == true
    val launcherX: Float get() = launcherMotion.x
    val isLauncherMoving: Boolean get() = isMovingLauncher && launcherMotion.isMoving

    fun advanceLauncherTurn() {
        if (isMovingLauncher && !isCleared) launcherMotion.nextTurn()
    }

    fun animateLauncher(elapsedMillis: Long): Boolean =
        isMovingLauncher && launcherMotion.advance(elapsedMillis)
    private var mechanicShots = 0
    private var gravityMovesDown = true
    private var gravityOffset = 0f
    private var gateOpenIndex = -1
    private var relayOffset = 0
    private var sapConfig: SapConfig? = null
    private var sapNonPopStreak = 0
    private var sapLastShotPopped = false
    private var sapEverCleared = false
    private var sapRng = kotlin.random.Random(125L)
    private var iceEverCleared = false
    private var paintEverCleared = false
    @Volatile var isCleared = false
        private set
    // Keep one diameter between the lowest settled row and the loaded shot.
    private val visibleRows = ((mGame.screenHeight * 0.8f - 2.5f * gridWidth) /
        gridHeight).toInt().coerceIn(1, 16)
    private var mLastShotColorCacheCalculated = false
    private var mLastShotColorCache: BubbleColor? = null
    var onBoardBubbleCountChanged: ((Int) -> Unit)? = null
    var onBoardCleared: (() -> Unit)? = null
    var onBalanceResolved: ((Int, Int) -> Unit)? = null
    var onNearMiss: ((BubbleColor) -> Unit)? = null
    var onMovePenaltyApplied: ((Int) -> Unit)? = null

    /** Fixed grid columns keep the score stable while the board scrolls. */
    fun currentBalance(): Pair<Int, Int> {
        var left = 0
        var right = 0
        for (row in mBubbleList) for (cell in row) {
            if (cell.mBubbleColor == BubbleColor.BLANK || cell.mBubbleColor == BubbleColor.DUMMY) continue
            if (cell.mCol < 5) left++ else if (cell.mCol > 5) right++
        }
        return left to right
    }

    init {
        val level = mGame.level as MyLevel
        val bubbles = level.mBubble.replace(Regex("\\s+"), "") + "00000000000"
        mTotalRow = bubbles.length / TOTAL_COLUMN
        initBubble(get2DArray(bubbles.toCharArray(), mTotalRow, TOTAL_COLUMN))
        if (levelType == LevelType.KEY_COLLECTION) {
            val pieces = mBubbleList.asSequence().flatten().filterIsInstance<KeyPieceBubble>().toList()
            keyGates.addAll(pieces.filter { it.gate })
            keysRemaining = pieces.count { !it.gate }
            pieces.filter { !it.gate }.forEach { key ->
                key.onCollected = {
                    keysRemaining = (keysRemaining - 1).coerceAtLeast(0)
                    AnalyticsTracker.log(
                        Event.KEY_COLLECTED,
                        mapOf(
                            Parameter.LEVEL to level.mLevel,
                            Parameter.KEYS_REMAINING to keysRemaining,
                        )
                    )
                    (mGame as? MyGame)?.hudState?.let { hud ->
                        hud.postOnMain { hud.keysRemaining = keysRemaining }
                    }
                    if (keysRemaining == 0) {
                        keyGates.forEach { it.unlock() }
                        keyGateOpened = true
                        AnalyticsTracker.log(
                            Event.KEY_GATE_OPENED,
                            mapOf(Parameter.LEVEL to level.mLevel)
                        )
                    }
                }
            }
        }
        if (levelType == LevelType.MOVING_GATE || levelType == LevelType.DECOY_GATE_TIMED || levelType == LevelType.COLLECT_GATE_TIMED) {
            mBubbleList.asSequence().flatten().filterIsInstanceTo(gateCells)
        }
        repeat(11) {
            mBubblePool.add(Bubble(mGame, BubbleColor.BLANK))
        }
    }

    fun get2DArray(array: CharArray, row: Int, col: Int): Array<CharArray> {
        return Array(row) { i ->
            CharArray(col) { j ->
                array[j + i * col]
            }
        }
    }

    fun checkpoint(): BubbleSystemCheckpoint = BubbleSystemCheckpoint(
        rows = mBubbleList.map { row -> row.map { it.checkpointCell() } },
        root = mRoot, mechanicShots = mechanicShots, gravityMovesDown = gravityMovesDown,
        gravityOffset = gravityOffset, gateOpenIndex = gateOpenIndex, relayOffset = relayOffset,
        keysRemaining = keysRemaining, keyGateOpened = keyGateOpened,
        launcherStop = launcherMotion.checkpointStop(),
        sapNonPopStreak = sapNonPopStreak,
        sapLastShotPopped = sapLastShotPopped
    )

    fun restoreCheckpoint(state: BubbleSystemCheckpoint) {
        require(state.rows.isNotEmpty() && state.rows.all { it.size == TOTAL_COLUMN })
        require(state.root in -64..state.rows.size && state.mechanicShots >= 0 &&
            state.gateOpenIndex in -1..64 && state.relayOffset in 0..5 &&
            state.keysRemaining >= 0 && state.gravityOffset.isFinite() && state.launcherStop in 0..5 &&
            state.sapNonPopStreak >= 0)
        while (mTotalRow < state.rows.size) addRow()
        while (mTotalRow > state.rows.size) {
            if (mTotalRow >= 2) {
                for (i in 0 until TOTAL_COLUMN) {
                    val parent = mBubbleList[mTotalRow - 2][i]
                    parent.mEdges[4] = null
                    parent.mEdges[5] = null
                }
            }
            val last = mBubbleList.removeAt(mBubbleList.lastIndex)
            last.forEach { it.removeFromGame(); returnToPool(it) }
            mTotalRow--
        }
        val effectiveGravityOffset = com.ravlal.monkeypop.game.GravityFlipRules.clampToCeiling(state.root, state.gravityOffset)
        val effectiveGravityMovesDown = if (state.root <= 0) true else state.gravityMovesDown
        state.rows.forEachIndexed { row, cells ->
            cells.forEachIndexed { col, cell ->
                val bubble = mBubbleList[row][col]
                bubble.restoreCheckpointCell(cell)
                bubble.setPosition(cellX(row, col), (row - state.root) * gridHeight + effectiveGravityOffset, row, col)
                if (bubble.mBubbleColor == BubbleColor.BLANK) bubble.removeFromGame() else bubble.addToGame()
            }
        }
        mRoot = state.root
        mechanicShots = state.mechanicShots
        gravityMovesDown = effectiveGravityMovesDown
        gravityOffset = effectiveGravityOffset
        gateOpenIndex = state.gateOpenIndex
        relayOffset = state.relayOffset
        keysRemaining = state.keysRemaining
        keyGateOpened = state.keyGateOpened
        launcherMotion.restoreStop(state.launcherStop)
        if (levelType == LevelType.SPREADING_SAP) {
            val level = mGame.level as? MyLevel
            sapConfig = level?.let { SapRules.configForLevel(it.mLevel) }
            val maxStreak = sapConfig?.spreadInterval?.coerceAtLeast(1) ?: Int.MAX_VALUE
            sapNonPopStreak = state.sapNonPopStreak.coerceIn(0, maxStreak - 1)
            sapLastShotPopped = state.sapLastShotPopped
            sapEverCleared = countSapBubbles() == 0
            syncSapHud()
        }
        if (levelType == LevelType.ICE_SHELL) {
            iceEverCleared = countIceShells() == 0
            syncIceHud(allowToast = false)
        }
        if (levelType == LevelType.SPLASH_PAINT) {
            paintEverCleared = countPaintBubbles() == 0
            syncPaintHud(allowToast = false)
        }
        mLastShotColorCacheCalculated = false
        val remainingCount = remainingBubbleCount()
        onBoardBubbleCountChanged?.invoke(remainingCount)
        if (levelType?.isBalance == true && levelType.hasDoubleShooter) {
            val (left, right) = currentBalance()
            onBalanceResolved?.invoke(left, right)
        }
    }

    fun remainingBubbleCount(): Int = mBubbleList.asSequence().flatten()
        .count { it.mBubbleColor != BubbleColor.BLANK && it.mBubbleColor != BubbleColor.DUMMY }

    private fun cellX(row: Int, column: Int): Float {
        val left = (mGame.screenWidth - (TOTAL_COLUMN + 0.5f) * gridWidth) / 2f
        return left + (column + (row % 2) * 0.5f) * gridWidth
    }

    private fun initBubble(charArray: Array<CharArray>) {
        repeat(mTotalRow) {
            mBubbleList.add(ArrayList(TOTAL_COLUMN))
        }

        for (i in 0 until mTotalRow) {
            for (j in 0 until TOTAL_COLUMN) {
                val b = getBubbleType(charArray[i][j])
                val x = cellX(i, j)
                val y = i * gridHeight
                b.setPosition(x, y, i, j)
                mBubbleList[i].add(b)
            }
        }

        for (i in 0 until mTotalRow) {
            for (j in 0 until TOTAL_COLUMN) {
                addEdges(mBubbleList[i][j])
            }
        }

        val reducedMotion =
            com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.shouldReduceMotion(mGame)
        val introStart = if (reducedMotion) 0L else android.os.SystemClock.uptimeMillis()
        for (i in 0 until mTotalRow) {
            for (j in 0 until TOTAL_COLUMN) {
                // Empty grid cells do not need an update or draw pass. Register
                // only occupied bubbles; Bubble adds itself when it gets a color.
                if (mBubbleList[i][j].mBubbleColor != BubbleColor.BLANK) {
                    mBubbleList[i][j].introStartUptimeMs = introStart
                    mBubbleList[i][j].addToGame()
                }
            }
        }
        bombFailed = false
        assignSpecialMechanics()
    }

    private fun assignSpecialMechanics() {
        val level = mGame.level as? MyLevel ?: return
        if (levelType == LevelType.SPREADING_SAP) {
            assignSpreadingSap(level)
            return
        }
        if (levelType == LevelType.ICE_SHELL) {
            assignIceShells(level)
            return
        }
        if (levelType == LevelType.SPLASH_PAINT) {
            assignPaintSplash(level)
            return
        }
        val hasBombs = levelType == LevelType.TICKING_BOMB || levelType == LevelType.BOMB_CHAMELEON
        val hasChameleons = levelType == LevelType.CHAMELEON || levelType == LevelType.BOMB_CHAMELEON
        if (!hasBombs && !hasChameleons) return

        val num = level.mLevel
        val rng = java.util.Random(num * 31L + 7L)
        val minRow = 2
        val maxRow = (mTotalRow - 2).coerceAtLeast(minRow)
        val candidates = ArrayList<Bubble>()
        for (r in minRow..maxRow) {
            for (c in 0 until TOTAL_COLUMN) {
                val b = mBubbleList[r][c]
                if (isPlayerBubbleColor(b.mBubbleColor)) candidates.add(b)
            }
        }
        if (candidates.isEmpty()) return
        java.util.Collections.shuffle(candidates, rng)
        val used = HashSet<Bubble>()

        if (hasBombs) {
            val bombCount = when {
                num in 571..600 -> 2
                num == 500 -> 4
                num in 476..499 -> 3
                num in 463..475 -> 3
                num in 451..462 -> 2
                num in 413..425 -> 3
                num in 401..412 -> 2
                levelType == LevelType.BOMB_CHAMELEON && num >= 385 -> 4
                levelType == LevelType.BOMB_CHAMELEON -> 3
                num in 320..330 -> 4
                num in 310..319 -> 3
                else -> 2
            }
            val startTimer = when {
                num in 571..600 -> 9
                num in 416..425 -> 6
                num in 401..415 -> 7
                num in 451..500 -> 6
                levelType == LevelType.BOMB_CHAMELEON && (num == 390 || num == 400) -> 6
                levelType == LevelType.BOMB_CHAMELEON && num >= 381 -> 5
                levelType == LevelType.BOMB_CHAMELEON -> 6
                num == 330 -> 6
                num in 320..329 -> 5
                num in 310..319 -> 6
                else -> 7
            }
            // Prefer protected interior bubbles (shielded from below & away from side edges)
            // so bombs require strategy instead of easy edge shots.
            val maxPreferredRow = ((mTotalRow - 1) * 2 / 3).coerceAtLeast(minRow)
            val bombCandidates = candidates.sortedByDescending { b ->
                val shieldedBelow =
                    (b.mEdges[4]?.let { it.mBubbleColor != BubbleColor.BLANK } == true) &&
                        (b.mEdges[5]?.let { it.mBubbleColor != BubbleColor.BLANK } == true)
                val filledNeighbors = b.mEdges.count { it != null && it.mBubbleColor != BubbleColor.BLANK }
                val interiorCol = b.mCol in 2..8
                val upperMid = b.mRow in minRow..maxPreferredRow
                (if (shieldedBelow) 100 else 0) +
                    filledNeighbors * 10 +
                    (if (interiorCol) 20 else 0) +
                    (if (upperMid) 15 else 0)
            }
            val usedBombColors = HashSet<BubbleColor>()
            var placed = 0
            for (requireUniqueColor in booleanArrayOf(true, false)) {
                for (minDist in intArrayOf(3, 2)) {
                    for (b in bombCandidates) {
                        if (placed >= bombCount) break
                        if (b in used) continue
                        if (requireUniqueColor && b.mBubbleColor in usedBombColors) continue
                        val tooClose = used.any {
                            kotlin.math.abs(it.mRow - b.mRow) + kotlin.math.abs(it.mCol - b.mCol) < minDist
                        }
                        if (tooClose) continue
                        val rowBonus = if (num == 330) {
                            when {
                                b.mRow <= 3 -> 4
                                b.mRow <= 5 -> 2
                                else -> 0
                            }
                        } else {
                            0
                        }
                        b.setBombTimer(startTimer + (placed % 2) + rowBonus)
                        used.add(b)
                        usedBombColors.add(b.mBubbleColor)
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
                levelType == LevelType.BOMB_CHAMELEON && num >= 381 -> 6
                levelType == LevelType.BOMB_CHAMELEON -> 4
                num == 360 -> 6
                num >= 346 -> 5
                else -> 4
            }
            var placed = 0
            for (b in candidates) {
                if (placed >= chamCount) break
                if (b in used) continue
                b.setChameleon(true)
                used.add(b)
                placed++
            }
        }
    }

    private fun assignSpreadingSap(level: MyLevel) {
        val config = SapRules.configForLevel(level.mLevel)
        sapConfig = config
        sapNonPopStreak = 0
        sapLastShotPopped = false
        sapEverCleared = false
        sapRng = kotlin.random.Random(level.mLevel * 97L + 13L)

        val candidates = ArrayList<Bubble>()
        for (row in mBubbleList) {
            for (b in row) {
                if (isPlayerBubbleColor(b.mBubbleColor)) candidates.add(b)
            }
        }
        val seeds = SapRules.selectSeeds(
            candidates = candidates,
            config = config,
            seed = level.mLevel * 53L + 17L,
            rowOf = { it.mRow },
            colOf = { it.mCol },
            colorOf = { it.mBubbleColor },
            neighbors = { it.mEdges.filterNotNull() },
            nearObjective = { cell ->
                cell.mEdges.any {
                    it?.mBubbleColor == BubbleColor.ITEM || it?.mBubbleColor == BubbleColor.LARGE_ITEM
                }
            }
        )
        for (seed in seeds) {
            seed.applySap(animate = false)
        }
        syncSapHud()
    }

    private fun assignIceShells(level: MyLevel) {
        iceEverCleared = false
        val candidates = ArrayList<Bubble>()
        for (row in mBubbleList) {
            for (b in row) {
                if (isPlayerBubbleColor(b.mBubbleColor)) candidates.add(b)
            }
        }
        val selected = IceShellRules.selectShells(
            candidates = candidates,
            levelNumber = level.mLevel,
            rowOf = { it.mRow },
            colOf = { it.mCol }
        )
        for (cell in selected) {
            cell.applyIceShell()
        }
        syncIceHud(allowToast = false)
    }

    private fun countIceShells(): Int = mBubbleList.sumOf { row ->
        row.count { it.hasIceShell && it.mBubbleColor != BubbleColor.BLANK }
    }

    private fun syncIceHud(allowToast: Boolean = true) {
        if (levelType != LevelType.ICE_SHELL) return
        val remaining = countIceShells()
        val clearedNow = allowToast && remaining == 0 && !iceEverCleared
        if (clearedNow) iceEverCleared = true
        (mGame as? MyGame)?.hudState?.let { hud ->
            hud.postOnMain {
                hud.iceRemaining = remaining
                if (clearedNow) hud.iceClearedEventId++
            }
        }
    }

    private fun assignPaintSplash(level: MyLevel) {
        paintEverCleared = false
        val candidates = ArrayList<Bubble>()
        for (row in mBubbleList) {
            for (b in row) {
                if (isPlayerBubbleColor(b.mBubbleColor)) candidates.add(b)
            }
        }
        val selected = PaintSplashRules.selectPainters(
            candidates = candidates,
            levelNumber = level.mLevel,
            rowOf = { it.mRow },
            colOf = { it.mCol }
        )
        for (cell in selected) {
            cell.applyPaintSplash()
        }
        syncPaintHud(allowToast = false)
    }

    private fun countPaintBubbles(): Int = mBubbleList.sumOf { row ->
        row.count { it.hasPaintSplash && it.mBubbleColor != BubbleColor.BLANK }
    }

    private fun syncPaintHud(allowToast: Boolean = true) {
        if (levelType != LevelType.SPLASH_PAINT) return
        val remaining = countPaintBubbles()
        val clearedNow = allowToast && remaining == 0 && !paintEverCleared
        if (clearedNow) paintEverCleared = true
        (mGame as? MyGame)?.hudState?.let { hud ->
            hud.postOnMain {
                hud.paintRemaining = remaining
                if (clearedNow) hud.paintClearedEventId++
            }
        }
    }

    fun getBubbleType(type: Char): Bubble {
        return when (type) {
            'x' -> ItemBubble(mGame)
            'z' -> KeyPieceBubble(mGame, gate = false)
            'Z' -> KeyPieceBubble(mGame, gate = true)
            'X' -> LargeItemBubble(mGame)
            'o' -> ObstacleBubble(mGame)
            'O' -> LargeObstacleBubble(mGame)
            'B' -> LockedBubble(mGame, BubbleColor.BLUE)
            'R' -> LockedBubble(mGame, BubbleColor.RED)
            'Y' -> LockedBubble(mGame, BubbleColor.YELLOW)
            'G' -> LockedBubble(mGame, BubbleColor.GREEN)
            'P' -> LockedBubble(mGame, BubbleColor.PURPLE)
            'K' -> LockedBubble(mGame, BubbleColor.PINK)
            '+' -> DummyBubble(mGame)
            else -> Bubble(mGame, getBubbleColor(type))
        }
    }

    private fun getBubbleColor(color: Char): BubbleColor {
        return when (color) {
            'b' -> BubbleColor.BLUE
            'r' -> BubbleColor.RED
            'y' -> BubbleColor.YELLOW
            'g' -> BubbleColor.GREEN
            'p' -> BubbleColor.PURPLE
            'k' -> BubbleColor.PINK
            '0' -> BubbleColor.BLANK
            else -> BubbleColor.BLANK
        }
    }

    private fun addEdges(bubble: Bubble) {
        val row = bubble.mRow
        val col = bubble.mCol
        if (row % 2 == 0) {
            if (row > 0 && col > 0) {
                bubble.mEdges[0] = mBubbleList[row - 1][col - 1]
            }
            if (row > 0) {
                bubble.mEdges[1] = mBubbleList[row - 1][col]
            }
            if (row < mTotalRow - 1 && col > 0) {
                bubble.mEdges[4] = mBubbleList[row + 1][col - 1]
            }
            if (row < mTotalRow - 1) {
                bubble.mEdges[5] = mBubbleList[row + 1][col]
            }
        } else {
            if (row > 0) {
                bubble.mEdges[0] = mBubbleList[row - 1][col]
            }
            if (row > 0 && col < TOTAL_COLUMN - 1) {
                bubble.mEdges[1] = mBubbleList[row - 1][col + 1]
            }
            if (row < mTotalRow - 1) {
                bubble.mEdges[4] = mBubbleList[row + 1][col]
            }
            if (row < mTotalRow - 1 && col < TOTAL_COLUMN - 1) {
                bubble.mEdges[5] = mBubbleList[row + 1][col + 1]
            }
        }

        if (col > 0) {
            bubble.mEdges[2] = mBubbleList[row][col - 1]
        }
        if (col < TOTAL_COLUMN - 1) {
            bubble.mEdges[3] = mBubbleList[row][col + 1]
        }
    }

    private fun addRow() {
        val list = ArrayList<Bubble>(TOTAL_COLUMN)
        for (i in 0 until TOTAL_COLUMN) {
            val b = getFromPool()
            val x = cellX(mTotalRow, i)
            val y = (mTotalRow - mRoot) * gridHeight + gravityOffset
            b.setPosition(x, y, mTotalRow, i)
            // Keep empty grid cells out of the renderer. They are activated by
            // Bubble.setBubbleColor when a shot actually occupies the cell.
            list.add(b)
        }

        mBubbleList.add(list)
        mTotalRow++

        for (i in 0 until TOTAL_COLUMN) {
            addEdges(mBubbleList[mTotalRow - 1][i])
        }
        for (i in 0 until TOTAL_COLUMN) {
            addEdges(mBubbleList[mTotalRow - 2][i])
        }
    }

    private fun reduceRow() {
        val maxRow = getMaxRow() + 1
        while (mTotalRow > maxRow) {
            for (i in 0 until TOTAL_COLUMN) {
                val b = mBubbleList[mTotalRow - 2][i]
                b.mEdges[4] = null
                b.mEdges[5] = null
            }
            for (i in 0 until TOTAL_COLUMN) {
                val b = mBubbleList[mTotalRow - 1][i]
                b.removeFromGame()
                returnToPool(b)
            }
            mBubbleList.removeAt(mTotalRow - 1)
            mTotalRow--
        }
    }

    private fun getFromPool(): Bubble {
        return if (mBubblePool.isNotEmpty()) {
            mBubblePool.removeAt(0)
        } else {
            Bubble(mGame, BubbleColor.BLANK)
        }
    }

    private fun returnToPool(bubble: Bubble) {
        if (bubble.javaClass == Bubble::class.java) {
            bubble.resetPooledState()
            mBubblePool.add(bubble)
        }
    }

    // Sweep a shot center over a straight segment. The first circle entered
    // wins even if a slow frame carries the shot past the entire bubble.
    internal fun firstContact(
        x: Float, y: Float, dx: Float, dy: Float, length: Float, radius: Float,
        fire: Boolean = false
    ): Contact? {
        var nearest = length
        var hit: Bubble? = null
        // Most flight frames are below the board. Skip whole grid rows that
        // cannot touch this short movement segment, including large obstacles.
        val minSegY = minOf(y, y + dy * length)
        val maxSegY = maxOf(y, y + dy * length)
        for (row in mBubbleList) {
            // Do not cull by row[0].mY: an empty row[0] shifts immediately during
            // shiftBubble() while occupied bubbles in the same row wait 800ms, and
            // SHIFTING_HEX rotates bubbles across neighboring rows.
            for (bubble in row) {
                if (bubble.mBubbleColor == BubbleColor.BLANK || bubble.mBubbleColor == BubbleColor.DUMMY) continue
                val reach = radius + bubble.mWidth * 0.5f
                val centerY = bubble.mY + bubble.mHeight * 0.5f
                if (centerY < minSegY - reach || centerY > maxSegY + reach) continue
                val entry = ShotGeometry.entryDistance(
                    x.toDouble(), y.toDouble(), dx.toDouble(), dy.toDouble(), nearest.toDouble(),
                    (bubble.mX + bubble.mWidth * 0.5f).toDouble(),
                    centerY.toDouble(), reach.toDouble()
                ) ?: continue
                if (fire) {
                    val fx = bubble.mX + bubble.mWidth * 0.5f
                    val fy = centerY
                    bubble.popBubble()
                    (mGame as? MyGame)?.comboJuice?.onFirePop(fx, fy)
                } else {
                    nearest = entry.toFloat()
                    hit = bubble
                }
            }
        }
        return hit?.let { Contact(it, nearest) }
    }

    internal data class Contact(val bubble: Bubble, val distance: Float)

    private fun canAttach(cell: Bubble): Boolean =
        cell.mBubbleColor == BubbleColor.BLANK && cell.mX >= 0f &&
            cell.mX + gridWidth <= mGame.screenWidth + 0.5f

    private fun isVisibleCell(cell: Bubble): Boolean =
        cell.mY > -gridHeight * 0.5f

    private fun hasOccupiedNeighbor(cell: Bubble): Boolean =
        cell.mEdges.any { it != null && it.mBubbleColor != BubbleColor.BLANK }

    /** Finds the visible grid cell closest to a booster ceiling impact point `(x, y)`. */
    internal fun nearestCellForBooster(x: Float, y: Float): Bubble? {
        val visible = mBubbleList.asSequence().flatten().filter(::isVisibleCell)
        return visible.minByOrNull { cell ->
            val dx = (cell.mX + gridWidth / 2f) - x
            val dy = (cell.mY + gridHeight / 2f) - y
            dx * dx + dy * dy
        }
    }

    internal fun nearestSlot(bubble: Bubble, x: Float, y: Float): Bubble? {
        val candidates = if (bubble.mBubbleColor == BubbleColor.LARGE_ITEM) {
            // The six adjacent slots belong to the nut. Aim and attach on its perimeter.
            bubble.mEdges.filterNotNull().flatMap { it.mEdges.filterNotNull() }
        }
        else bubble.mEdges.filterNotNull()
        return BubbleResolution.nearestAvailable(
            candidates = candidates,
            x = x,
            y = y,
            isAvailable = ::canAttach,
            center = { it.mX + gridWidth / 2f to it.mY + gridWidth / 2f }
        )
    }

    fun getCollidedBubble(playerBubble: PlayerBubble, bubble: Bubble): Bubble? {
        val special = if (bubble is LargeObstacleBubble) {
            bubble.getCollidedBubble(playerBubble)?.takeIf(::canAttach)
        } else null
        val x = playerBubble.mX + playerBubble.mWidth / 2f
        val y = playerBubble.mY + playerBubble.mHeight / 2f
        val shotColor = (playerBubble as? BasicBubble)?.mBubbleColor
            ?.takeIf(::isPlayerBubbleColor)
        val newBubble = special ?: nearestSlot(bubble, x, y)
            ?: shotColor?.let { color ->
                BubbleResolution.matchingClusterAttachTarget(
                    hit = bubble,
                    shotColor = color,
                    neighbors = { it.mEdges.filterNotNull() },
                    colorOf = { if (it.hasSap) BubbleColor.BLANK else it.mBubbleColor },
                    x = x,
                    y = y,
                    isAvailable = ::canAttach,
                    isVisible = ::isVisibleCell,
                    center = { it.mX + gridWidth / 2f to it.mY + gridWidth / 2f }
                )
            }
            ?: mBubbleList.asSequence()
            .flatten()
            .filter { it.mBubbleColor != BubbleColor.BLANK && it.mBubbleColor != BubbleColor.DUMMY }
            .filter {
                val dx = it.mX + it.mWidth / 2f - x
                val dy = it.mY + it.mHeight / 2f - y
                val reach = (playerBubble.mWidth + it.mWidth) / 2f + 1f
                dx * dx + dy * dy <= reach * reach
            }
            .mapNotNull { nearestSlot(it, x, y) }
            .minByOrNull {
                val dx = it.mX + it.mWidth / 2f - x
                val dy = it.mY + it.mHeight / 2f - y
                dx * dx + dy * dy
            }
            ?: BubbleResolution.nearestAttachableFallback(
                allCells = mBubbleList.asSequence().flatten().asIterable(),
                x = x,
                y = y,
                isAvailable = ::canAttach,
                isVisible = ::isVisibleCell,
                hasOccupiedNeighbor = ::hasOccupiedNeighbor,
                center = { it.mX + gridWidth / 2f to it.mY + gridWidth / 2f }
            )
            ?: run {
                addRow()
                BubbleResolution.nearestAttachableFallback(
                    allCells = mBubbleList.last(),
                    x = x,
                    y = y,
                    isAvailable = ::canAttach,
                    isVisible = { true },
                    hasOccupiedNeighbor = ::hasOccupiedNeighbor,
                    center = { it.mX + gridWidth / 2f to it.mY + gridWidth / 2f }
                )
            }
        if (newBubble != null && newBubble.mRow == mTotalRow - 1) {
            addRow()
        }
        return newBubble
    }

    fun addCollidedBubble(
        basicBubble: BasicBubble,
        bubble: Bubble,
        onAttached: () -> Unit
    ): Boolean {
        val shotColor = basicBubble.mBubbleColor.takeIf(::isPlayerBubbleColor)
        val x = basicBubble.mX + basicBubble.mWidth / 2f
        val y = basicBubble.mY + basicBubble.mHeight / 2f
        if (shotColor != null &&
            !(bubble is LargeObstacleBubble) &&
            nearestSlot(bubble, x, y) == null &&
            BubbleResolution.matchingClusterAttachTarget(
                hit = bubble,
                shotColor = shotColor,
                neighbors = { it.mEdges.filterNotNull() },
                colorOf = { if (it.hasSap) BubbleColor.BLANK else it.mBubbleColor },
                x = x,
                y = y,
                isAvailable = ::canAttach,
                isVisible = ::isVisibleCell,
                center = { it.mX + gridWidth / 2f to it.mY + gridWidth / 2f }
            ) == null &&
            BubbleResolution.canPopSealedMatch(
                hit = bubble,
                shotColor = shotColor,
                neighbors = { it.mEdges.filterNotNull() },
                colorOf = { if (it.hasSap) BubbleColor.BLANK else it.mBubbleColor },
                isMatchColor = ::isPlayerBubbleColor
            )
        ) {
            onAttached()
            reduceRow()
            popBubble(bubble, playerShot = true, minGroupSize = 2)
            popFloater()
            shiftBubble()
            revealDecoysNear(bubble)
            applyLevelMechanicShot()
            return true
        }
        val newBubble = getCollidedBubble(basicBubble, bubble) ?: return false
        onAttached()
        attachBubble(basicBubble, newBubble)
        return true
    }

    /** Attach a regular shot to the nearest open cell in the ceiling row. */
    fun addCeilingBubble(basicBubble: BasicBubble, onAttached: () -> Unit): Boolean {
        val bubbleCenterX = basicBubble.mX + basicBubble.mWidth / 2f
        val bubbleCenterY = basicBubble.mY + basicBubble.mHeight / 2f
        val safeRoot = mRoot.coerceIn(0, (mTotalRow - 1).coerceAtLeast(0))
        val primaryCandidates = if (safeRoot <= 0) mBubbleList.first().asSequence() else
            mBubbleList.asSequence().drop(safeRoot).take(3).flatten()
                .filter(::hasOccupiedNeighbor)
        val target = BubbleResolution.ceilingAttachTarget(
            primaryCandidates = primaryCandidates.asIterable(),
            allCells = mBubbleList.asSequence().flatten().asIterable(),
            x = bubbleCenterX,
            y = bubbleCenterY,
            isAvailable = ::canAttach,
            isVisible = ::isVisibleCell,
            hasOccupiedNeighbor = ::hasOccupiedNeighbor,
            center = { it.mX + gridWidth / 2f to it.mY + gridWidth / 2f },
            maxPrimaryDistance = CEILING_PRIMARY_MAX_DISTANCE_CELLS * gridWidth
        ) ?: run {
            addRow()
            BubbleResolution.nearestAttachableFallback(
                allCells = mBubbleList.last(),
                x = bubbleCenterX,
                y = bubbleCenterY,
                isAvailable = ::canAttach,
                isVisible = { true },
                hasOccupiedNeighbor = ::hasOccupiedNeighbor,
                center = { it.mX + gridWidth / 2f to it.mY + gridWidth / 2f }
            )
        } ?: return false
        val shotColor = basicBubble.mBubbleColor.takeIf(::isPlayerBubbleColor)
        if (safeRoot <= 0 && shotColor != null) {
            val topCorners = listOfNotNull(
                mBubbleList.firstOrNull()?.firstOrNull(),
                mBubbleList.firstOrNull()?.lastOrNull()
            ).distinct()
            val cornerMatch = BubbleResolution.ceilingCornerSealedMatch(
                cornerCandidates = topCorners,
                shotColor = shotColor,
                x = bubbleCenterX,
                y = bubbleCenterY,
                maxDistance = CEILING_PRIMARY_MAX_DISTANCE_CELLS * gridWidth,
                neighbors = { it.mEdges.filterNotNull() },
                colorOf = { if (it.hasSap) BubbleColor.BLANK else it.mBubbleColor },
                isMatchColor = ::isPlayerBubbleColor,
                center = { it.mX + gridWidth / 2f to it.mY + gridWidth / 2f }
            )
            if (cornerMatch != null) {
                onAttached()
                reduceRow()
                popBubble(cornerMatch, playerShot = true, minGroupSize = 2)
                popFloater()
                shiftBubble()
                revealDecoysNear(cornerMatch)
                applyLevelMechanicShot()
                return true
            }
        }
        onAttached()
        if (target.mRow == mTotalRow - 1) addRow()
        attachBubble(basicBubble, target)
        return true
    }

    private fun attachBubble(basicBubble: BasicBubble, newBubble: Bubble) {
        newBubble.setBubbleColor(basicBubble.mBubbleColor)
        val rippleMag = mGame.pixelFactor * 36f
        val cx = newBubble.mX + newBubble.mWidth / 2f
        val cy = newBubble.mY + newBubble.mHeight / 2f
        for (edge in newBubble.mEdges) {
            if (edge != null && edge.mBubbleColor != BubbleColor.BLANK) {
                val dx = (edge.mX + edge.mWidth / 2f) - cx
                val dy = (edge.mY + edge.mHeight / 2f) - cy
                val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
                edge.triggerRipple((dx / len) * rippleMag, (dy / len) * rippleMag)
            }
        }
        reduceRow()
        popBubble(newBubble, playerShot = true)
        popFloater()
        shiftBubble()
        revealDecoysNear(newBubble)
        applyLevelMechanicShot()
    }

    private fun applyLevelMechanicShot() {
        // A winning clear can happen on the same shot that would trigger a
        // periodic mechanic. Resolve the win first and don't mutate the board.
        if (isCleared) return
        mechanicShots++
        when (levelType) {
            LevelType.GRAVITY_FLIP -> if (mechanicShots % 3 == 0) {
                val step = com.ravlal.monkeypop.game.GravityFlipRules.stepFlip(
                    root = mRoot,
                    currentOffset = gravityOffset,
                    movesDown = gravityMovesDown,
                    gridHeight = gridHeight
                )
                gravityOffset = step.nextOffset
                gravityMovesDown = step.nextMovesDown
                shift(step.delta)
            }
            LevelType.RISING_TIDE -> if (
                mechanicShots % 2 == 0 &&
                com.ravlal.monkeypop.game.RisingTideRules.canDropRow(
                    root = mRoot,
                    rowsOnScreen = getRowOnScreen(),
                    visibleRows = visibleRows
                )
            ) {
                mRoot--
                shift(gridHeight)
            }
            LevelType.MOVING_GATE -> moveGate()
            LevelType.DECOY_GATE_TIMED -> moveGate()
            LevelType.COLLECT_GATE_TIMED -> moveGate()
            LevelType.ECHO_SHOT -> if (mechanicShots % 3 == 0) echoPop()
            LevelType.COLOR_RELAY -> if (mechanicShots % 2 == 0) relayColors()
            LevelType.PULSE_WAVE -> if (mechanicShots % 4 == 0) pulseRow()
            LevelType.TICKING_BOMB -> tickBombs()
            LevelType.CHAMELEON -> shiftChameleons()
            LevelType.BOMB_CHAMELEON -> {
                tickBombs()
                shiftChameleons()
            }
            LevelType.SPREADING_SAP -> stepSpreadingSap()
            else -> Unit
        }
    }

    private fun countSapBubbles(): Int = mBubbleList.sumOf { row ->
        row.count { it.hasSap && it.mBubbleColor != BubbleColor.BLANK }
    }

    private fun syncSapHud() {
        if (levelType != LevelType.SPREADING_SAP) return
        val config = sapConfig ?: return
        var sapCount = 0
        var normalCount = 0
        for (row in mBubbleList) {
            for (cell in row) {
                if (isPlayerBubbleColor(cell.mBubbleColor)) {
                    normalCount++
                    if (cell.hasSap) sapCount++
                }
            }
        }
        val warning = SapRules.isWarning(sapCount, normalCount, sapNonPopStreak, config)
        for (row in mBubbleList) {
            for (cell in row) {
                cell.setSapWarning(warning && cell.hasSap)
            }
        }
        val wasClearedNow = sapCount == 0 && !sapEverCleared && mechanicShots > 0
        if (wasClearedNow) sapEverCleared = true
        (mGame as? MyGame)?.hudState?.let { hud ->
            hud.postOnMain {
                hud.sapRemaining = sapCount
                hud.sapInterval = config.spreadInterval
                hud.sapCountdown = (config.spreadInterval - sapNonPopStreak).coerceIn(0, config.spreadInterval)
                hud.sapWarning = warning
                if (wasClearedNow) hud.sapClearedEventId++
            }
        }
    }

    private fun stepSpreadingSap() {
        val config = sapConfig ?: return
        if (sapLastShotPopped) {
            sapNonPopStreak = 0
            sapLastShotPopped = false
            syncSapHud()
            return
        }
        val sapCells = ArrayList<Bubble>()
        val normalCells = ArrayList<Bubble>()
        for (row in mBubbleList) {
            for (cell in row) {
                if (isPlayerBubbleColor(cell.mBubbleColor)) {
                    normalCells.add(cell)
                    if (cell.hasSap) sapCells.add(cell)
                }
            }
        }
        if (sapCells.isEmpty()) {
            syncSapHud()
            return
        }
        sapNonPopStreak++
        if (sapNonPopStreak >= config.spreadInterval) {
            sapNonPopStreak = 0
            val pair = SapRules.pickSpreadTarget(
                sapCells = sapCells,
                normalCells = normalCells,
                config = config,
                rng = sapRng,
                isEligibleTarget = { !it.hasSap && isPlayerBubbleColor(it.mBubbleColor) },
                colorOf = { it.mBubbleColor },
                neighbors = { it.mEdges.filterNotNull() },
                rowOf = { it.mRow },
                nearObjective = { cell ->
                    cell.mEdges.any {
                        it?.mBubbleColor == BubbleColor.ITEM || it?.mBubbleColor == BubbleColor.LARGE_ITEM
                    }
                }
            )
            if (pair != null) {
                val (source, target) = pair
                target.applySap(
                    fromX = source.mX + source.mWidth * 0.5f,
                    fromY = source.mY + source.mHeight * 0.5f,
                    animate = true
                )
                mLastShotColorCacheCalculated = false
                (mGame as? MyGame)?.hudState?.let { hud ->
                    hud.postOnMain { hud.sapSpreadEventId++ }
                }
            }
        }
        syncSapHud()
    }

    @Volatile var bombFailed: Boolean = false
        private set

    private fun tickBombs() {
        var exploded = 0
        for (row in mBubbleList) {
            for (bubble in row) {
                if (bubble.tickBomb()) exploded++
            }
        }
        if (exploded > 0) {
            val level = mGame.level as? MyLevel ?: return
            if (level.mLevelType == LevelType.TICKING_BOMB && level.mLevel in 301..330) {
                bombFailed = true
            } else {
                val penalty = exploded * BOMB_MOVE_PENALTY
                level.mMove = (level.mMove - penalty).coerceAtLeast(0)
                onMovePenaltyApplied?.invoke(level.mMove)
                (mGame as? MyGame)?.hudState?.let { hud ->
                    hud.updateMoves(level.mMove)
                    hud.notifyMovePenalty(penalty)
                }
            }
        }
    }

    private fun shiftChameleons() {
        val palette = getAvailablePlayerColors().ifEmpty {
            listOf(
                BubbleColor.RED, BubbleColor.BLUE, BubbleColor.YELLOW,
                BubbleColor.GREEN, BubbleColor.PURPLE, BubbleColor.PINK
            )
        }
        if (palette.size < 2) return
        var shifted = false
        for (row in mBubbleList) {
            for (bubble in row) {
                if (bubble.isChameleon && bubble.mBubbleColor != BubbleColor.BLANK) {
                    bubble.shiftChameleon(palette)
                    shifted = true
                }
            }
        }
        if (shifted) mLastShotColorCacheCalculated = false
    }

    private fun moveGate() {
        val gate = gateCells.sortedWith(compareBy<Bubble> { it.mRow }.thenBy { it.mCol })
        if (gate.isEmpty()) return
        val next = BubbleResolution.nextGateOpenIndex(gate.size, gateOpenIndex) { index ->
            val cell = gate[index]
            !cell.mIsGateDestroyed &&
                (cell.mBubbleColor == BubbleColor.BLANK || cell.mBubbleColor == BubbleColor.OBSTACLE)
        } ?: return
        gateOpenIndex = next
        val openedClosedCell = gate[gateOpenIndex].mBubbleColor == BubbleColor.OBSTACLE
        gate.forEachIndexed { index, cell ->
            if (!cell.mIsGateDestroyed) {
                cell.setGateOpen(index == gateOpenIndex)
            }
        }
        // Opening a wood gate cell removes a potential support bridge after the shot's popFloater().
        // Immediately drop any bubbles that became disconnected so they never float in mid-air.
        if (openedClosedCell) {
            popFloater()
            shiftBubble()
        }
    }

    private fun echoPop() {
        val visited = HashSet<Bubble>()
        var bestGroup: List<Bubble>? = null
        for (row in mBubbleList) for (root in row) {
            if (!isPlayerBubbleColor(root.mBubbleColor) || !visited.add(root)) continue
            val group = ArrayList<Bubble>()
            val pending = ArrayDeque<Bubble>()
            pending.add(root)
            while (pending.isNotEmpty()) {
                val current = pending.removeFirst()
                group.add(current)
                current.mEdges.filterNotNull().forEach { neighbor ->
                    if (neighbor.mBubbleColor == root.mBubbleColor && visited.add(neighbor)) pending.addLast(neighbor)
                }
            }
            if (group.size >= 3 && (bestGroup == null || group.size < bestGroup.size)) bestGroup = group
        }
        val candidate = bestGroup?.firstOrNull() ?: return
        popBubble(candidate)
        popFloater()
        shiftBubble()
    }

    private fun relayColors() {
        val colors = listOf(
            BubbleColor.RED, BubbleColor.BLUE, BubbleColor.YELLOW,
            BubbleColor.GREEN, BubbleColor.PURPLE, BubbleColor.PINK
        )
        relayOffset = (relayOffset + 1) % colors.size
        for (row in mBubbleList) for (bubble in row) {
            val index = colors.indexOf(bubble.mBubbleColor)
            if (index >= 0) bubble.setBubbleColor(colors[(index + 1) % colors.size])
        }
        (mGame as? com.ravlal.monkeypop.game.MyGame)?.hudState?.let { state ->
            state.postOnMain { state.targetDrawableRes = colors[relayOffset].drawableId }
        }
        mLastShotColorCacheCalculated = false
    }

    private fun pulseRow() {
        val candidates = mBubbleList.withIndex()
            .filter { (_, row) -> row.any { it.mBubbleColor != BubbleColor.BLANK } }
        val rowIndex = BubbleResolution.pulseRowIndex(candidates.size, mechanicShots / 4 - 1) ?: return
        val row = candidates[rowIndex].value
        row.filter { it.mBubbleColor != BubbleColor.BLANK }.forEach { it.popBubble() }
        popFloater()
        shiftBubble()
    }

    private fun revealDecoysNear(center: Bubble) {
        if (levelType != LevelType.DECOY_BUBBLES && levelType != LevelType.DECOY_GATE_TIMED) return
        center.revealDecoy()
        center.mEdges.filterNotNull().forEach { neighbor ->
            neighbor.revealDecoy()
            neighbor.mEdges.filterNotNull().forEach(Bubble::revealDecoy)
        }
    }

    internal fun isShooterBlocked(x: Float, y: Float, radius: Float): Boolean =
        firstContact(x, y, 0f, -1f, 0f, radius) != null

    /** Returns the color of the largest connected group that one shot can pop. */
    fun getBestLastShotColor(): BubbleColor? {
        if (mLastShotColorCacheCalculated) return mLastShotColorCache

        val visited = HashSet<Bubble>()
        var bestColor: BubbleColor? = null
        var bestGroupSize = 1 // Two existing bubbles plus the shot make a pop of 3.

        for (row in mBubbleList) {
            for (root in row) {
                val color = root.mBubbleColor
                if (!isPlayerBubbleColor(color) || root.hasSap || !visited.add(root)) continue

                val queue = ArrayDeque<Bubble>()
                queue.add(root)
                var groupSize = 0
                while (queue.isNotEmpty()) {
                    val current = queue.removeFirst()
                    groupSize++
                    for (neighbor in current.mEdges) {
                        if (neighbor != null && !neighbor.hasSap && neighbor.mBubbleColor == color && visited.add(neighbor)) {
                            queue.addLast(neighbor)
                        }
                    }
                }

                if (groupSize > bestGroupSize) {
                    bestGroupSize = groupSize
                    bestColor = color
                }
            }
        }
        mLastShotColorCache = bestColor
        mLastShotColorCacheCalculated = true
        return mLastShotColorCache
    }

    /** Colors still present on the board (preferring un-sapped bubbles), for playable extra shots. */
    fun getAvailablePlayerColors(): List<BubbleColor> {
        val unsapped = mBubbleList.asSequence()
            .flatten()
            .filter { !it.hasSap }
            .map { it.mBubbleColor }
            .filter(::isPlayerBubbleColor)
            .distinct()
            .toList()
        if (unsapped.isNotEmpty()) return unsapped
        return mBubbleList.asSequence()
            .flatten()
            .map { it.mBubbleColor }
            .filter(::isPlayerBubbleColor)
            .distinct()
            .toList()
    }

    /** One linear board scan plus connected groups; never called from a frame update. */
    fun strategySnapshot(): BoardSnapshot {
        val counts = IntArray(6)
        val groups = IntArray(6)
        val exposed = IntArray(6)
        val objectives = IntArray(6)
        val seen = HashSet<Bubble>()
        val pending = ArrayDeque<Bubble>()
        var occupied = 0
        for (row in mBubbleList) for (cell in row) {
            if (cell.mBubbleColor != BubbleColor.BLANK && cell.mBubbleColor != BubbleColor.DUMMY) occupied++
            val color = cell.mBubbleColor.ordinal
            if (color !in 0..5 || cell.hasSap) continue
            counts[color]++
            if (cell.mEdges.any { it != null && it.mRow >= cell.mRow && it.mBubbleColor == BubbleColor.BLANK }) exposed[color]++
            if (cell.mEdges.any { it?.mBubbleColor == BubbleColor.ITEM || it?.mBubbleColor == BubbleColor.LARGE_ITEM || it is KeyPieceBubble }) objectives[color]++
            if (!seen.add(cell)) continue
            pending.addLast(cell)
            var size = 0
            while (pending.isNotEmpty()) {
                val current = pending.removeFirst()
                size++
                for (neighbor in current.mEdges) {
                    if (neighbor != null && !neighbor.hasSap && neighbor.mBubbleColor == cell.mBubbleColor && seen.add(neighbor)) pending.addLast(neighbor)
                }
            }
            groups[color] = maxOf(groups[color], size)
        }
        return BoardSnapshot(counts, groups, exposed, objectives, occupied, mBubbleList.size)
    }

    private fun isPlayerBubbleColor(color: BubbleColor): Boolean = when (color) {
        BubbleColor.BLUE, BubbleColor.RED, BubbleColor.YELLOW, BubbleColor.GREEN,
        BubbleColor.PURPLE, BubbleColor.PINK -> true
        else -> false
    }

    private fun popBubble(bubble: Bubble, playerShot: Boolean = false, minGroupSize: Int = 3) {
        mRemovedList.clear()
        if (levelType == LevelType.COLOR_CHAIN) {
            BubbleResolution.colorChainGroups(
                root = bubble,
                neighbors = { it.mEdges.filterNotNull() },
                colorOf = { if (it.hasSap) BubbleColor.BLANK else it.mBubbleColor },
                isMatchColor = ::isPlayerBubbleColor,
                minimumGroupSize = minGroupSize
            ).forEach { group ->
                group.forEach { (cell, depth) ->
                    cell.mDepth = depth
                    mRemovedList.add(cell)
                }
            }
        } else if (!bubble.hasSap) {
            bfs(bubble, bubble.mBubbleColor)
        }

        val size = mRemovedList.size
        if (playerShot && size == 2 && size < minGroupSize && isPlayerBubbleColor(bubble.mBubbleColor)) {
            onNearMiss?.invoke(bubble.mBubbleColor)
        }
        if (size >= minGroupSize) {
            rotateAfterPop = true
            if (playerShot && levelType == LevelType.SPREADING_SAP) {
                sapLastShotPopped = true
            }
            var sumX = 0f
            var sumY = 0f
            for (b in mRemovedList) {
                sumX += b.mX + b.mWidth * 0.5f
                sumY += b.mY + b.mHeight * 0.5f
            }
            (mGame as? MyGame)?.comboJuice?.onClusterPopped(size, sumX / size, sumY / size)
        }
        val adjacentKeys = if (size >= minGroupSize) mRemovedList.asSequence()
            .flatMap { it.mEdges.asSequence().filterNotNull() }
            .filterIsInstance<KeyPieceBubble>().filter { it.isActiveKey }.distinct().toList()
        else emptyList()
        val adjacentSap = if (size >= minGroupSize && levelType == LevelType.SPREADING_SAP) {
            mRemovedList.asSequence()
                .flatMap { it.mEdges.asSequence().filterNotNull() }
                .filter { it.hasSap && it !in mRemovedList }
                .distinct()
                .toList()
        } else emptyList()
        val adjacentIce = if (size >= minGroupSize && levelType == LevelType.ICE_SHELL) {
            mRemovedList.asSequence()
                .flatMap { it.mEdges.asSequence().filterNotNull() }
                .filter { it.hasIceShell && it !in mRemovedList }
                .distinct()
                .toList()
        } else emptyList()
        for (b in mRemovedList) {
            if (size >= minGroupSize) {
                if (b.hasIceShell && levelType == LevelType.ICE_SHELL) {
                    // Direct match cracks the shell instead of removing the bubble immediately.
                    b.crackIceShell(animate = true)
                    b.mDepth = -1
                } else {
                    b.popBubble()
                }
            } else {
                b.mDepth = -1
            }
        }
        mRemovedList.clear()
        adjacentKeys.forEach { it.popBubble() }
        adjacentSap.forEach { it.clearSap(animate = true) }
        adjacentIce.forEach { it.crackIceShell(animate = true) }
        if (levelType == LevelType.ICE_SHELL && size >= minGroupSize) syncIceHud(allowToast = true)
        if (levelType == LevelType.SPLASH_PAINT && size >= minGroupSize) syncPaintHud(allowToast = true)

        bubble.checkLockedBubble()
        bubble.checkObstacleBubble()
    }

    private fun bfs(root: Bubble, color: BubbleColor) {
        val queue: Queue<Bubble> = LinkedList()
        root.mDepth = 0
        queue.offer(root)

        while (queue.isNotEmpty()) {
            val currentBubble = queue.poll() ?: continue
            mRemovedList.add(currentBubble)
            for (b in currentBubble.mEdges) {
                if (b != null && b.mDepth == -1 && !b.hasSap && b.mBubbleColor == color) {
                    b.mDepth = currentBubble.mDepth + 1
                    queue.offer(b)
                }
            }
        }
    }

    fun popFloater() {
        if (rotateAfterPop && (mGame.level as MyLevel).mLevelType == com.ravlal.monkeypop.game.level.LevelType.SHIFTING_HEX) {
            // A fully occupied ring preserves connectivity and cannot create overlaps.
            val center = mBubbleList.asSequence().flatten().firstOrNull { cell ->
                cell.mBubbleColor != BubbleColor.BLANK &&
                    cell.mEdges.all { edge ->
                        edge != null &&
                            isPlayerBubbleColor(edge.mBubbleColor) &&
                            !edge.hasSap &&
                            !edge.hasIceShell &&
                            edge.bombTimer <= 0 &&
                            !edge.isChameleon
                    }
            }
            if (center != null) {
                val ring = listOf(0, 1, 3, 5, 4, 2).mapNotNull { center.mEdges.getOrNull(it) }
                if (ring.size == 6) {
                    hexRotationPausedLogged = false
                    val colors = ring.map { it.mBubbleColor }
                    val positions = ring.map {
                        cellX(it.mRow, it.mCol) to ((it.mRow - mRoot) * gridHeight + gravityOffset)
                    }
                    ring.forEachIndexed { index, cell ->
                        val target = positions[index]
                        val from = positions[(index + 5) % 6]
                        cell.setBubbleColor(colors[(index + 5) % 6])
                        cell.animateRingMove(from.first, from.second, target.first, target.second)
                    }
                }
            } else if (!hexRotationPausedLogged) {
                hexRotationPausedLogged = true
                android.util.Log.d(
                    "BubbleSystem",
                    "SHIFTING_HEX rotation paused on sparse board (no full 7-cell ring remaining)"
                )
            }
        }
        rotateAfterPop = false
        // Mark the complete ceiling-connected component before dropping anything.
        val connected = BubbleResolution.connectedFrom(
            mBubbleList.first(),
            neighbors = { cell -> cell.mEdges.filterNotNull() },
            isOccupied = { cell -> cell.mBubbleColor != BubbleColor.BLANK }
        )
        var dropCount = 0
        var dropSumX = 0f
        var dropSumY = 0f
        for (row in mBubbleList) {
            for (cell in row) {
                if (cell !in connected && cell.mBubbleColor != BubbleColor.BLANK) {
                    dropCount++
                    dropSumX += cell.mX + cell.mWidth * 0.5f
                    dropSumY += cell.mY + cell.mHeight * 0.5f
                    cell.popFloater()
                }
            }
        }
        if (dropCount > 0) {
            (mGame as? MyGame)?.comboJuice?.onBubblesDropped(
                dropCount,
                dropSumX / dropCount,
                dropSumY / dropCount
            )
        }
        if (keyGateOpened) {
            keyGateOpened = false
            popFloater()
            return
        }
        mLastShotColorCacheCalculated = false
        if (levelType == LevelType.SPREADING_SAP) syncSapHud()
        if (levelType == LevelType.ICE_SHELL) syncIceHud(allowToast = true)
        if (levelType == LevelType.SPLASH_PAINT) syncPaintHud(allowToast = true)
        // Reconcile the HUD with the actual board after every shot/booster.
        val remainingBubbles = remainingBubbleCount()
        onBoardBubbleCountChanged?.invoke(remainingBubbles)
        if (!isCleared && remainingBubbles == 0) {
            isCleared = true
            onBoardCleared?.invoke()
        }
        if (levelType?.isBalance == true && levelType?.hasDoubleShooter != true) {
            val (left, right) = currentBalance()
            onBalanceResolved?.invoke(left, right)
        }
    }

    /** Double Shooter resolves balance after the complete pair. */
    fun finishBalanceTurn() {
        if (levelType?.isBalance == true && levelType.hasDoubleShooter) {
            val (left, right) = currentBalance()
            onBalanceResolved?.invoke(left, right)
        }
    }

    /**
     * Highlights up to [maxTargets] remaining objective bubbles with a pulsing golden ring
     * and returns the total remaining target count for the "Almost There!" save flow.
     */
    fun highlightRemainingTargets(maxTargets: Int = com.ravlal.monkeypop.game.NearMissPolicy.MAX_HIGHLIGHTED_TARGETS): Int {
        clearTargetHighlights()
        val targets = collectRemainingTargetCells()
        // Sort lowest-on-screen first so highlighted targets are clearly visible above the dialog.
        targets.sortedByDescending { it.mY }
            .take(maxTargets.coerceAtLeast(0))
            .forEach { it.setTargetHighlight(true) }
        return targets.size
    }

    fun clearTargetHighlights() {
        for (row in mBubbleList) {
            for (cell in row) {
                cell.setTargetHighlight(false)
            }
        }
    }

    private fun collectRemainingTargetCells(): List<Bubble> {
        val isCollect = levelType?.isCollect == true
        val isKey = levelType == LevelType.KEY_COLLECTION
        return when {
            isCollect -> mBubbleList.asSequence().flatten()
                .filter { it.mBubbleColor == BubbleColor.ITEM || it.mBubbleColor == BubbleColor.LARGE_ITEM }
                .toList()
            isKey -> mBubbleList.asSequence().flatten()
                .filterIsInstance<KeyPieceBubble>()
                .filter { it.isActiveKey }
                .toList()
            else -> mBubbleList.asSequence().flatten()
                .filter { it.mBubbleColor != BubbleColor.BLANK && it.mBubbleColor != BubbleColor.DUMMY }
                .toList()
        }
    }

    fun shiftBubble() {
        val safeRoot = mRoot.coerceAtLeast(0)
        mRoot = safeRoot
        var rowAdd = visibleRows - getRowOnScreen()
        if (rowAdd > mRoot) {
            rowAdd = mRoot
        }
        mRoot -= rowAdd

        var shiftDistance = rowAdd * gridHeight
        if (mRoot <= 0 && gravityOffset != 0f) {
            shiftDistance -= gravityOffset
            gravityOffset = 0f
            gravityMovesDown = true
        }
        shift(shiftDistance)
    }

    private fun getMaxRow(): Int {
        for (i in mTotalRow - 1 downTo 0) {
            for (j in 0 until TOTAL_COLUMN) {
                if (mBubbleList[i][j].mBubbleColor != BubbleColor.BLANK) {
                    return i + 1
                }
            }
        }
        return 0
    }

    private fun getRowOnScreen(): Int = getMaxRow() - mRoot

    private fun shift(shiftDistance: Float) {
        if (shiftDistance == 0f) {
            return
        }
        for (i in 0 until mTotalRow) {
            for (j in 0 until TOTAL_COLUMN) {
                mBubbleList[i][j].shiftBubble(shiftDistance)
            }
        }
    }

    val isShifting: Boolean
        get() = mBubbleList.any { row -> row.any { it.isActive && it.isShifting } }

    fun finishPendingShifts() {
        for (row in mBubbleList) {
            for (bubble in row) {
                bubble.finishPendingShift()
            }
        }
    }

    fun clearBubble() {
        for (i in 0 until mTotalRow) {
            for (j in 0 until TOTAL_COLUMN) {
                val bubble = mBubbleList[i][j]
                if (bubble.mBubbleColor != BubbleColor.BLANK) {
                    // Finish the rescue celebration before bonus shots begin.
                    bubble.mDepth = (i - mRoot).coerceIn(0, 7)
                    bubble.popBubble()
                }
            }
        }
    }

    fun setBubbleHint(color: BubbleColor?) {
        for (row in mBubbleList) {
            for (bubble in row) {
                if (color != null && bubble.mBubbleColor == color) bubble.addHint()
                else bubble.removeHint()
            }
        }
    }

    companion object {
        private const val TOTAL_COLUMN = 11
        const val DESIGN_WIDTH = 4333f
        const val GRID_WIDTH = 300
        const val GRID_HEIGHT = 258
        private const val CEILING_PRIMARY_MAX_DISTANCE_CELLS = 2.25f
        private const val BOMB_MOVE_PENALTY = 3
    }
}
