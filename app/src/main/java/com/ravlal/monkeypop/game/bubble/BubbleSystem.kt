package com.ravlal.monkeypop.game.bubble

import com.ravlal.monkeypop.game.bubble.type.DummyBubble
import com.ravlal.monkeypop.game.bubble.type.ItemBubble
import com.ravlal.monkeypop.game.bubble.type.LargeItemBubble
import com.ravlal.monkeypop.game.bubble.type.LargeObstacleBubble
import com.ravlal.monkeypop.game.bubble.type.LockedBubble
import com.ravlal.monkeypop.game.bubble.type.ObstacleBubble
import com.ravlal.monkeypop.game.player.BasicBubble
import com.ravlal.monkeypop.game.player.PlayerBubble
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.ravlal_gameengine.Game
import java.util.ArrayDeque
import java.util.LinkedList
import java.util.Queue

class BubbleSystem(private val mGame: Game) {

    private val mBubbleList: MutableList<MutableList<Bubble>> = ArrayList()
    private val mBubblePool: MutableList<Bubble> = ArrayList()
    private val mRemovedList: MutableList<Bubble> = ArrayList()

    private val gridWidth: Float = GRID_WIDTH * mGame.pixelFactor
    private val gridHeight: Float = GRID_HEIGHT * mGame.pixelFactor

    private var mTotalRow: Int
    private var mRoot: Int = 0
    @Volatile var isCleared = false
        private set
    // Keep one diameter between the lowest settled row and the loaded shot.
    private val visibleRows = ((mGame.screenHeight * 0.8f - 2.5f * gridWidth) /
        gridHeight).toInt().coerceIn(1, 16)
    private var mLastShotColorCacheCalculated = false
    private var mLastShotColorCache: BubbleColor? = null
    var onBoardBubbleCountChanged: ((Int) -> Unit)? = null
    var onBoardCleared: (() -> Unit)? = null

    init {
        val level = mGame.level as MyLevel
        val bubbles = level.mBubble.replace(Regex("\\s+"), "") + "00000000000"
        mTotalRow = bubbles.length / TOTAL_COLUMN
        initBubble(get2DArray(bubbles.toCharArray(), mTotalRow, TOTAL_COLUMN))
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

        for (i in 0 until mTotalRow) {
            for (j in 0 until TOTAL_COLUMN) {
                // Empty grid cells do not need an update or draw pass. Register
                // only occupied bubbles; Bubble adds itself when it gets a color.
                if (mBubbleList[i][j].mBubbleColor != BubbleColor.BLANK) {
                    mBubbleList[i][j].addToGame()
                }
            }
        }
    }

    fun getBubbleType(type: Char): Bubble {
        return when (type) {
            'x' -> ItemBubble(mGame)
            'X' -> LargeItemBubble(mGame)
            'o' -> ObstacleBubble(mGame)
            'O' -> LargeObstacleBubble(mGame)
            'B' -> LockedBubble(mGame, BubbleColor.BLUE)
            'R' -> LockedBubble(mGame, BubbleColor.RED)
            'Y' -> LockedBubble(mGame, BubbleColor.YELLOW)
            'G' -> LockedBubble(mGame, BubbleColor.GREEN)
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
            val y = (mTotalRow - mRoot) * gridHeight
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
            bubble.setBubbleColor(BubbleColor.BLANK)
            bubble.mEdges.fill(null)
            bubble.mDiscover = false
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
        for (row in mBubbleList) {
            for (bubble in row) {
                if (bubble.mBubbleColor == BubbleColor.BLANK || bubble.mBubbleColor == BubbleColor.DUMMY) continue
                val by = bubble.mY + bubble.mHeight * 0.5f - y
                val reach = radius + bubble.mWidth * 0.5f
                if (by > reach || by < dy * length - reach) continue
                val bx = bubble.mX + bubble.mWidth * 0.5f - x
                val along = bx * dx + by * dy
                val across = bx * dy - by * dx
                val chord = reach * reach - across * across
                if (chord < 0f) continue
                val half = kotlin.math.sqrt(chord)
                if (along + half < 0f || along - half > nearest) continue
                if (fire) {
                    bubble.popBubble()
                } else {
                    nearest = (along - half).coerceAtLeast(0f)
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

    internal fun nearestSlot(bubble: Bubble, x: Float, y: Float): Bubble? =
        (if (bubble.mBubbleColor == BubbleColor.LARGE_ITEM) {
            // The six adjacent slots belong to the nut. Aim and attach on its perimeter.
            bubble.mEdges.filterNotNull().flatMap { it.mEdges.filterNotNull() }
        } else bubble.mEdges.filterNotNull()).filter(::canAttach).minByOrNull {
            val dx = it.mX + gridWidth / 2f - x
            val dy = it.mY + gridWidth / 2f - y
            dx * dx + dy * dy
        }

    fun getCollidedBubble(playerBubble: PlayerBubble, bubble: Bubble): Bubble? {
        val special = if (bubble is LargeObstacleBubble) {
            bubble.getCollidedBubble(playerBubble)?.takeIf(::canAttach)
        } else null
        val x = playerBubble.mX + playerBubble.mWidth / 2f
        val y = playerBubble.mY + playerBubble.mHeight / 2f
        val newBubble = special ?: nearestSlot(bubble, x, y) ?: mBubbleList.asSequence()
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
        val newBubble = getCollidedBubble(basicBubble, bubble) ?: return false
        onAttached()
        attachBubble(basicBubble, newBubble)
        return true
    }

    /** Attach a regular shot to the nearest open cell in the ceiling row. */
    fun addCeilingBubble(basicBubble: BasicBubble, onAttached: () -> Unit): Boolean {
        val bubbleCenterX = basicBubble.mX + basicBubble.mWidth / 2f
        val candidates = if (mRoot == 0) mBubbleList.first().asSequence() else
            mBubbleList.asSequence().drop(mRoot).take(3).flatten()
                .filter { candidate -> candidate.mEdges.any { it != null && it.mBubbleColor != BubbleColor.BLANK } }
        val target = candidates.filter(::canAttach).minByOrNull {
                val dx = it.mX + it.mWidth / 2f - bubbleCenterX
                val dy = it.mY + it.mHeight / 2f - (basicBubble.mY + basicBubble.mHeight / 2f)
                dx * dx + dy * dy
            }
            ?: return false
        onAttached()
        if (target.mRow == mTotalRow - 1) addRow()
        attachBubble(basicBubble, target)
        return true
    }

    private fun attachBubble(basicBubble: BasicBubble, newBubble: Bubble) {
        newBubble.setBubbleColor(basicBubble.mBubbleColor)
        reduceRow()
        popBubble(newBubble)
        popFloater()
        shiftBubble()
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
                if (!isPlayerBubbleColor(color) || !visited.add(root)) continue

                val queue = ArrayDeque<Bubble>()
                queue.add(root)
                var groupSize = 0
                while (queue.isNotEmpty()) {
                    val current = queue.removeFirst()
                    groupSize++
                    for (neighbor in current.mEdges) {
                        if (neighbor != null && neighbor.mBubbleColor == color && visited.add(neighbor)) {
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

    /** Colors still present on the board, for playable extra shots. */
    fun getAvailablePlayerColors(): List<BubbleColor> = mBubbleList.asSequence()
        .flatten()
        .map { it.mBubbleColor }
        .filter {
            it == BubbleColor.BLUE || it == BubbleColor.RED ||
                it == BubbleColor.YELLOW || it == BubbleColor.GREEN ||
                it == BubbleColor.PURPLE || it == BubbleColor.PINK
        }
        .distinct()
        .toList()

    private fun isPlayerBubbleColor(color: BubbleColor): Boolean = when (color) {
        BubbleColor.BLUE, BubbleColor.RED, BubbleColor.YELLOW, BubbleColor.GREEN,
        BubbleColor.PURPLE, BubbleColor.PINK -> true
        else -> false
    }

    private fun popBubble(bubble: Bubble) {
        bfs(bubble, bubble.mBubbleColor)

        val size = mRemovedList.size
        for (b in mRemovedList) {
            if (size >= 3) {
                b.popBubble()
            } else {
                b.mDepth = -1
            }
        }
        mRemovedList.clear()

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
                if (b != null && b.mDepth == -1 && b.mBubbleColor == color) {
                    b.mDepth = currentBubble.mDepth + 1
                    queue.offer(b)
                }
            }
        }
    }

    fun popFloater() {
        // Mark the complete ceiling-connected component before dropping anything.
        val connected = ArrayDeque<Bubble>()
        for (row in mBubbleList) for (cell in row) cell.mDiscover = false
        for (cell in mBubbleList.first()) {
            if (cell.mBubbleColor == BubbleColor.BLANK) continue
            cell.mDiscover = true
            connected.addLast(cell)
        }
        while (connected.isNotEmpty()) {
            for (neighbor in connected.removeFirst().mEdges) {
                if (neighbor == null || neighbor.mDiscover || neighbor.mBubbleColor == BubbleColor.BLANK) continue
                neighbor.mDiscover = true
                connected.addLast(neighbor)
            }
        }
        for (row in mBubbleList) {
            for (cell in row) {
                if (!cell.mDiscover && cell.mBubbleColor != BubbleColor.BLANK) cell.popFloater()
                cell.mDiscover = false
            }
        }
        mLastShotColorCacheCalculated = false
        // Reconcile the HUD with the actual board after every shot/booster.
        val remainingBubbles = mBubbleList.sumOf { row ->
            row.count { bubble -> bubble.mBubbleColor != BubbleColor.BLANK }
        }
        onBoardBubbleCountChanged?.invoke(remainingBubbles)
        if (!isCleared && remainingBubbles == 0) {
            isCleared = true
            onBoardCleared?.invoke()
        }
    }

    fun shiftBubble() {
        var rowAdd = visibleRows - getRowOnScreen()
        if (rowAdd > mRoot) {
            rowAdd = mRoot
        }
        mRoot -= rowAdd

        val shiftDistance = rowAdd * gridHeight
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
        const val DESIGN_WIDTH = 3900f
        const val GRID_WIDTH = 300
        const val GRID_HEIGHT = 258
    }
}
