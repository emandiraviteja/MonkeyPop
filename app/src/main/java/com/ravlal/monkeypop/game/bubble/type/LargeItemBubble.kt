package com.ravlal.monkeypop.game.bubble.type

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.effect.BubblePopEffect
import com.ravlal.monkeypop.game.effect.ItemEffect
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.collision.shape.CircleCollisionShape
import com.ravlal.ravlal_gameengine.entity.sprite.CollidableSprite

class LargeItemBubble(game: Game) : CompositeBubble(game, BubbleColor.LARGE_ITEM, 512) {

    private val mBubblePopEffect: BubblePopEffect = BubblePopEffect(game)
    private val mItemEffectsPool: MutableList<ItemEffect> = ArrayList(ITEMS_PER_BUBBLE)

    private var mTotalTime: Long = 0L
    private var mIsItem: Boolean = true
    private var mCollected: Boolean = false
    private var visualOffsetApplied: Boolean = false

    fun checkpointFlags(): Int = (if (mIsItem) 1 else 0) or (if (mCollected) 2 else 0)
    fun restoreCheckpoint(flags: Int) {
        val wasItem = mIsItem
        mIsItem = flags and 1 != 0
        mCollected = flags and 2 != 0
        if (!mIsItem) {
            setCollisionShape(CircleCollisionShape(mWidth, mHeight))
            clearDummyBubble()
            if (wasItem) mLayer--
        }
    }

    init {
        repeat(ITEMS_PER_BUBBLE) {
            mItemEffectsPool.add(ItemEffect(game, R.drawable.banana))
        }
        mLayer++
    }

    override fun setPosition(x: Float, y: Float, row: Int, col: Int) {
        super.setPosition(x, y, row, col)
        visualOffsetApplied = false
        applyVisualOffsetIfNeeded()
    }

    private fun applyVisualOffsetIfNeeded() {
        if (!mIsItem || visualOffsetApplied) return
        mX -= mWidth / 3f
        mY -= mHeight / 3f
        visualOffsetApplied = true
    }

    override fun onStart() {
        super.onStart()
        if (!mIsItem) return
        applyVisualOffsetIfNeeded()
        mBubblePopEffect.mScale = 3f
        for (b in mEdges) {
            // Large items can be placed without a complete dummy-bubble frame
            // (for example in level 17). Only register the placeholder cells
            // that are actually present; casting every neighbor crashes when
            // a normal bubble borders the large item.
            if (b is DummyBubble) {
                addDummyBubble(b)
            }
        }
    }

    override fun onUpdate(elapsedMillis: Long) {
        super.onUpdate(elapsedMillis)
        if (mCollected) {
            mTotalTime += elapsedMillis
            if (mTotalTime >= 150L) {
                if (mItemEffectsPool.isNotEmpty()) {
                    activateItemEffect()
                } else {
                    mCollected = false
                }
                mTotalTime = 0L
            }
        }
    }

    override fun popBubble() {
        if (mIsItem) {
            popLargeItem()
        } else {
            super.popBubble()
        }
    }

    override fun popFloater() {
        if (mIsItem) {
            popLargeItem()
        } else {
            super.popFloater()
        }
    }

    private fun popLargeItem() {
        mBubblePopEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f)
        activateItemEffect()
        setBubbleColor(BubbleColor.BLANK)
        setCollisionShape(CircleCollisionShape(mWidth, mHeight))
        clearDummyBubble()
        repeat(ITEMS_PER_BUBBLE) {
            gameEvent(MyGameEvent.COLLECT_ITEM)
        }
        mGame.soundManager.playSound(MySoundEvent.COLLECT_ITEM)
        if (visualOffsetApplied) {
            mX += mWidth
            mY += mHeight
            visualOffsetApplied = false
        }
        mLayer--
        mCollected = true
        mIsItem = false
    }

    private fun activateItemEffect() {
        mItemEffectsPool.removeAt(0).activate(mX + mWidth / 2f, mY + mHeight / 2f)
    }

    override fun getCollidedBubble(collidableSprite: CollidableSprite): Bubble? {
        return if (mIsItem) {
            when {
                collidableSprite.mY > mY + mHeight * 3f / 4f -> when {
                    collidableSprite.mX > mX + mWidth * 2f / 3f -> mEdges[5]?.mEdges?.get(5)
                    collidableSprite.mX > mX + mWidth / 3f -> mEdges[5]?.mEdges?.get(4)
                    else -> mEdges[4]?.mEdges?.get(4)
                }
                collidableSprite.mY > mY + mHeight / 2f -> {
                    if (collidableSprite.mX > mX + mWidth / 2f) mEdges[3]?.mEdges?.get(5)
                    else mEdges[2]?.mEdges?.get(4)
                }
                else -> {
                    if (collidableSprite.mX > mX + mWidth / 2f) mEdges[3]?.mEdges?.get(3)
                    else mEdges[2]?.mEdges?.get(2)
                }
            }
        } else {
            super.getCollidedBubble(collidableSprite)
        }
    }

    companion object {
        const val ITEMS_PER_BUBBLE = 5
    }
}
