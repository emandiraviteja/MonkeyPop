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

    // A displayed slot is never rewritten, including after a board color disappears.
    fun refreshLauncher() = fillVisible()

    fun switchBubble() {
        fillVisible()
        if (mBubbleList.size < 2) {
            return
        }
        // A swap must not put the just-fired color back in the launcher.
        if (provider != null && mBubbleList[1] == lastPoppedColor) return
        val temp = mBubbleList[0]
        mBubbleList[0] = mBubbleList[1]
        mBubbleList[1] = temp
    }

    fun hasBubble(): Boolean = if (provider == null) mBubbleList.isNotEmpty() else remaining > 0

    fun checkpoint(): BubbleQueueCheckpoint = BubbleQueueCheckpoint(
        colors = mBubbleList.map { it?.ordinal ?: -1 },
        remaining = remaining,
        lastPoppedColor = lastPoppedColor?.ordinal ?: -1,
        strategyState = requireNotNull(provider) { "Attempt recovery requires a runtime ball provider" }.checkpoint()
    )

    fun restore(state: BubbleQueueCheckpoint) {
        require(provider != null && state.colors.size <= 3 && state.remaining >= state.colors.size)
        require(state.colors.all { it in 0..5 } && state.lastPoppedColor in -1..5)
        provider.restore(state.strategyState)
        mBubbleList.clear()
        state.colors.forEach { mBubbleList.add(BubbleColor.entries[it]) }
        remaining = state.remaining
        lastPoppedColor = state.lastPoppedColor.takeIf { it >= 0 }?.let { BubbleColor.entries[it] }
    }

    private fun fillVisible(slots: Int = 2) {
        val strategy = provider ?: return
        while (mBubbleList.size < slots && mBubbleList.size < remaining) {
            val previousQueued = mBubbleList.lastOrNull()
            val avoid = (previousQueued ?: lastPoppedColor)?.let { setOf(it) } ?: emptySet()
            mBubbleList.add(strategy.select(remaining - mBubbleList.size, avoid))
        }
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
