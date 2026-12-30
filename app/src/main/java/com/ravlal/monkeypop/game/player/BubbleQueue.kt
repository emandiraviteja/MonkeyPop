package com.ravlal.monkeypop.game.player

import com.ravlal.monkeypop.game.bubble.BubbleColor

class BubbleQueue(
    private val mBubbleChars: CharArray,
    private val provider: SmartBallProvider? = null
) {

    private val mBubbleList: MutableList<BubbleColor?> = ArrayList()
    private var lastPoppedColor: BubbleColor? = null
    private var remaining = mBubbleChars.size

    init {
        if (provider == null) for (color in mBubbleChars) mBubbleList.add(getBubbleColor(color))
        else fillVisible()
    }

    private fun getBubbleColor(color: Char): BubbleColor? {
        return when (color) {
            'r' -> BubbleColor.RED
            'b' -> BubbleColor.BLUE
            'y' -> BubbleColor.YELLOW
            'g' -> BubbleColor.GREEN
            'p' -> BubbleColor.PURPLE
            'k' -> BubbleColor.PINK
            else -> null
        }
    }

    fun popBubble(): BubbleColor? {
        fillVisible(1)
        if (!hasBubble()) return null
        if (provider != null) remaining--
        return mBubbleList.removeAt(0).also { color ->
            if (color != null) lastPoppedColor = color
        }
    }

    fun returnBubble(color: BubbleColor) {
        if (provider != null) remaining++
        mBubbleList.add(0, color)
    }

    fun getBubble(): BubbleColor? {
        fillVisible(1)
        return if (hasBubble()) mBubbleList[0] else null
    }

    fun getNextBubble(): BubbleColor? {
        fillVisible()
        return if (mBubbleList.size >= 2) mBubbleList[1] else null
    }

    /**
     * Fills missing preview slots and replaces any displayed color that no longer exists
     * on the board so the player is never stuck with an unplayable color.
     */
    fun refreshLauncher() {
        val strategy = provider ?: return
        val visibleCount = minOf(2, mBubbleList.size)
        for (i in 0 until visibleCount) {
            val current = mBubbleList[i] ?: continue
            if (!strategy.hasBoardColor(current)) {
                val adjacent = (0 until visibleCount)
                    .firstOrNull { it != i }
                    ?.let { mBubbleList[it] }
                    ?.takeIf { strategy.hasBoardColor(it) }
                val recent = lastPoppedColor?.takeIf { strategy.hasBoardColor(it) }
                mBubbleList[i] = selectNextColor(strategy, (remaining - i).coerceAtLeast(1), adjacent, recent)
            }
        }
        fillVisible()
    }

    /**
     * Replaces visible slots absent from [availableBoardColors] even for static queues
     * (when [provider] is null). No-op if [availableBoardColors] is empty.
     */
    fun refreshLauncher(availableBoardColors: Set<BubbleColor>) {
        if (provider != null) {
            refreshLauncher()
            return
        }
        if (availableBoardColors.isEmpty()) return
        val ordered = availableBoardColors.filter { it.ordinal in 0..5 }
        if (ordered.isEmpty()) return
        val visibleCount = minOf(2, mBubbleList.size)
        for (i in 0 until visibleCount) {
            val current = mBubbleList[i] ?: continue
            if (current !in availableBoardColors) {
                val adjacent = (0 until visibleCount).firstOrNull { it != i }?.let { mBubbleList[it] }
                val replacement = ordered.firstOrNull { it != adjacent && it != lastPoppedColor }
                    ?: ordered.firstOrNull { it != adjacent }
                    ?: ordered.first()
                mBubbleList[i] = replacement
            }
        }
    }

    fun switchBubble(): Boolean {
        fillVisible()
        if (mBubbleList.size < 2) {
            return false
        }
        val temp = mBubbleList[0]
        mBubbleList[0] = mBubbleList[1]
        mBubbleList[1] = temp
        return true
    }

    fun hasBubble(): Boolean = if (provider == null) mBubbleList.isNotEmpty() else remaining > 0

    fun remainingCount(): Int = if (provider == null) mBubbleList.size else remaining

    /** Keeps queued shots aligned when a level mechanic (e.g. bomb penalty) deducts moves. */
    fun trimToMax(maxRemaining: Int) {
        val cap = maxRemaining.coerceAtLeast(0)
        if (provider != null) {
            if (remaining > cap) remaining = cap
            while (mBubbleList.size > remaining) {
                mBubbleList.removeAt(mBubbleList.lastIndex)
            }
        } else {
            while (mBubbleList.size > cap) {
                mBubbleList.removeAt(mBubbleList.lastIndex)
            }
        }
    }

    fun checkpoint(): BubbleQueueCheckpoint = BubbleQueueCheckpoint(
        colors = mBubbleList.map { it?.ordinal ?: -1 },
        remaining = remaining,
        lastPoppedColor = lastPoppedColor?.ordinal ?: -1,
        strategyState = requireNotNull(provider) { "Attempt recovery requires a runtime ball provider" }.checkpoint()
    )

    fun tryRestore(state: BubbleQueueCheckpoint): Boolean {
        val strategy = provider ?: return false
        val entries = BubbleColor.entries
        val valid = state.colors.size <= 3 &&
            state.remaining >= state.colors.size &&
            state.colors.all { it in 0..5 && it < entries.size } &&
            state.lastPoppedColor in -1..5 &&
            (state.lastPoppedColor < 0 || state.lastPoppedColor < entries.size)
        if (!valid) return false
        val restoredColors = state.colors.mapNotNull { entries.getOrNull(it) }
        val restoredLast = state.lastPoppedColor.takeIf { it >= 0 }?.let { entries.getOrNull(it) }
        if (restoredColors.size != state.colors.size || (state.lastPoppedColor >= 0 && restoredLast == null)) {
            return false
        }
        if (!strategy.tryRestore(state.strategyState)) return false
        mBubbleList.clear()
        mBubbleList.addAll(restoredColors)
        remaining = state.remaining
        lastPoppedColor = restoredLast
        return true
    }

    fun restore(state: BubbleQueueCheckpoint) {
        require(tryRestore(state)) { "Invalid BubbleQueue checkpoint state" }
    }

    private fun fillVisible(slots: Int = 2) {
        val strategy = provider ?: return
        while (mBubbleList.size < slots && mBubbleList.size < remaining) {
            val adjacent = mBubbleList.lastOrNull()?.takeIf { strategy.hasBoardColor(it) }
            val recent = lastPoppedColor?.takeIf { strategy.hasBoardColor(it) }
            mBubbleList.add(selectNextColor(strategy, remaining - mBubbleList.size, adjacent, recent))
        }
    }

    private fun selectNextColor(
        strategy: SmartBallProvider,
        remainingForSlot: Int,
        adjacent: BubbleColor?,
        lastPopped: BubbleColor?
    ): BubbleColor {
        val avoid = buildSet {
            adjacent?.let(::add)
            lastPopped?.let(::add)
        }
        val picked = strategy.select(remainingForSlot, avoid)
        // On 2-color boards, avoiding both adjacent and lastPopped blocks every color so
        // select() drops all exclusions. Retry avoiding only adjacent to keep slots distinct.
        if (adjacent != null && picked == adjacent && lastPopped != null && lastPopped != adjacent) {
            return strategy.select(remainingForSlot, setOf(adjacent))
        }
        return picked
    }

    fun initExtraBubble(availableColors: List<BubbleColor> = emptyList()) {
        if (provider != null) {
            remaining += EXTRA_MOVES
            fillVisible()
            return
        }
        val levelColors = availableColors.ifEmpty {
            mBubbleChars.toList().mapNotNull { getBubbleColor(it) }.distinct()
        }
        if (levelColors.isEmpty()) return

        var previousColor = mBubbleList.lastOrNull() ?: lastPoppedColor
        repeat(EXTRA_MOVES) {
            val choices = levelColors.filter { it != previousColor }.ifEmpty { levelColors }
            val nextColor = choices[(mBubbleList.size + it) % choices.size]
            mBubbleList.add(nextColor)
            previousColor = nextColor
        }
    }

    companion object {
        private const val EXTRA_MOVES = com.ravlal.monkeypop.data.local.UserProfileEntity.EXTRA_MOVES_COUNT
    }
}

data class BubbleQueueCheckpoint(
    val colors: List<Int>,
    val remaining: Int,
    val lastPoppedColor: Int,
    val strategyState: SmartBallProviderCheckpoint
)
