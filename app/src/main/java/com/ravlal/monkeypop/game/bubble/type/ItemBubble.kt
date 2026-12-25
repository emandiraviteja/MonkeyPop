package com.ravlal.monkeypop.game.bubble.type

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.effect.BubblePopEffect
import com.ravlal.monkeypop.game.effect.ItemEffect
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game

class ItemBubble(game: Game) : Bubble(game, BubbleColor.ITEM) {

    private val mItemEffect: ItemEffect = ItemEffect(game, R.drawable.bubble_banana)
    private val mBubblePopEffect: BubblePopEffect = BubblePopEffect(game)
    private var mIsItem: Boolean = true
    fun checkpointIsItem(): Boolean = mIsItem
    fun restoreCheckpoint(isItem: Boolean) { mIsItem = isItem }

    init {
        mLayer++
    }

    override fun onStart() {
        super.onStart()
        if (!mIsItem) return
        mScale = ITEM_SCALE
        mBubblePopEffect.mScale = ITEM_SCALE
    }

    override fun popBubble() {
        if (mIsItem) {
            popItem()
        } else {
            super.popBubble()
        }
    }

    override fun popFloater() {
        if (mIsItem) {
            popItem()
        } else {
            super.popFloater()
        }
    }

    private fun popItem() {
        mItemEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f)
        mBubblePopEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f)
        setBubbleColor(BubbleColor.BLANK)
        gameEvent(MyGameEvent.COLLECT_ITEM)
        mGame.soundManager.playSound(MySoundEvent.COLLECT_ITEM)
        mScale = 1f
        mIsItem = false
    }

    companion object {
        private const val ITEM_SCALE = 1.1f
    }
}
