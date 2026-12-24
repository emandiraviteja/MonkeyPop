package com.ravlal.monkeypop.game.player

import com.ravlal.monkeypop.game.bubble.BubbleColor
import java.util.concurrent.ThreadLocalRandom

class BubbleQueue(private val mBubbleChars: CharArray) {

    private val mBubbleList: MutableList<BubbleColor?> = ArrayList()
    private var lastPoppedColor: BubbleColor? = null

    init {
        for (color in mBubbleChars) {
            mBubbleList.add(getBubbleColor(color))
        }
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
        if (!hasBubble()) return null
        return mBubbleList.removeAt(0).also { color ->
            if (color != null) lastPoppedColor = color
        }
    }

    fun returnBubble(color: BubbleColor) {
        mBubbleList.add(0, color)
    }

    fun getBubble(): BubbleColor? {
        return if (hasBubble()) mBubbleList[0] else null
    }

    fun getNextBubble(): BubbleColor? {
        return if (mBubbleList.size >= 2) mBubbleList[1] else null
    }

    // Commit replacements to the queue so switching always fires the previewed color.
    fun refreshLauncher(colors: List<BubbleColor>, finalColor: BubbleColor?) {
        if (colors.isEmpty()) return
        for (i in 0 until minOf(2, mBubbleList.size)) {
            val previous = if (i == 0) lastPoppedColor else mBubbleList[0]
            if (mBubbleList.size == 1 && finalColor != null && finalColor in colors) {
                mBubbleList[i] = finalColor
            } else if (mBubbleList[i] !in colors || (i == 1 && mBubbleList[i] == previous)) {
                mBubbleList[i] = colors.firstOrNull { it != previous } ?: colors.first()
            }
        }
    }

    fun switchBubble() {
        if (mBubbleList.size < 2) {
            return
        }
        val temp = mBubbleList[0]
        mBubbleList[0] = mBubbleList[1]
        mBubbleList[1] = temp
    }

    fun hasBubble(): Boolean = mBubbleList.isNotEmpty()

    fun initExtraBubble(availableColors: List<BubbleColor> = emptyList()) {
        val levelColors = availableColors.ifEmpty {
            mBubbleChars.toList().mapNotNull { getBubbleColor(it) }.distinct()
        }
        if (levelColors.isEmpty()) return

        var previousColor = mBubbleList.lastOrNull() ?: lastPoppedColor
        repeat(EXTRA_MOVES) {
            val choices = levelColors.filter { it != previousColor }.ifEmpty { levelColors }
            val nextColor = choices[ThreadLocalRandom.current().nextInt(choices.size)]
            mBubbleList.add(nextColor)
            previousColor = nextColor
        }
    }

    companion object {
        private const val EXTRA_MOVES = com.ravlal.monkeypop.data.local.UserProfileEntity.EXTRA_MOVES_COUNT
    }
}
