package com.ravlal.monkeypop.game.player.dot

import com.ravlal.monkeypop.game.player.PlayerBubble
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.GameObject
import com.ravlal.ravlal_gameengine.input.TouchController

open class DotSystem(protected val mParent: PlayerBubble, game: Game) : GameObject(game) {

    private var lastX = Float.NaN
    private var lastY = Float.NaN
    internal var preview: PlayerBubble.ShotPath? = null
        private set
    protected val mInterval: Float = game.pixelFactor * 200f

    protected val mDotPool: MutableList<Dot> = ArrayList(MAX_DOT)
    protected var mIsAddToScreen: Boolean = false

    init {
        repeat(MAX_DOT) {
            mDotPool.add(Dot(game))
        }
    }

    fun setDotColor(color: Int) {
        for (dot in mDotPool) dot.aimingColor = color
    }

    fun setDotBitmap(drawableId: Int) {
        for (i in 0 until MAX_DOT) {
            mDotPool[i].aimingColor = null
            mDotPool[i].setSpriteBitmap(drawableId)
        }
    }

    override fun onRemove() {
        if (mIsAddToScreen) {
            removeDot()
            mIsAddToScreen = false
        }
    }

    override fun onUpdate(elapsedMillis: Long) {
        checkAiming(mGame.touchController)
    }

    private fun checkAiming(touchController: TouchController) {
        if (touchController.mTouching && mParent.enable) {
            if (!mIsAddToScreen) {
                addDot()
                mIsAddToScreen = true
            }

            val x = touchController.mXDown
            val y = touchController.mYDown
            if (preview != null && lastX == x && lastY == y) return
            lastX = x
            lastY = y
            val path = mParent.trace(x, y)
            preview = path
            val spacing = maxOf(mInterval, path.length / MAX_DOT)
            for (i in mDotPool.indices) {
                val dot = mDotPool[i]
                val distance = (i + 1) * spacing
                dot.mIsVisible = distance < path.length
                if (dot.mIsVisible) {
                    dot.mX = path.xAt(distance) - dot.mWidth / 2f
                    dot.mY = path.yAt(distance) - dot.mHeight / 2f
                }
            }
        } else {
            if (mIsAddToScreen) {
                removeDot()
                mIsAddToScreen = false
            }
        }
    }

    protected open fun addDot() {
        for (i in 0 until MAX_DOT) {
            mDotPool[i].addToGame()
        }
        mParent.showHint()
    }

    protected open fun removeDot() {
        preview = null
        for (i in 0 until MAX_DOT) {
            mDotPool[i].removeFromGame()
        }
        mParent.removeHint()
    }

    companion object {
        // Keep enough aim dots to show a full direction guide across the board
        // on every level; the preview still ends at the first bubble collision.
        protected const val MAX_DOT = 30
    }
}
