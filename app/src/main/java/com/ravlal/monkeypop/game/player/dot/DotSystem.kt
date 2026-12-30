package com.ravlal.monkeypop.game.player.dot

import com.ravlal.monkeypop.game.player.PlayerBubble
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.GameObject
import com.ravlal.ravlal_gameengine.input.TouchController

open class DotSystem(protected val mParent: PlayerBubble, game: Game) : GameObject(game) {

    private var lastX = Float.NaN
    private var lastY = Float.NaN
    internal var preview: PlayerBubble.ShotPath? = null
        private set
    protected val mInterval: Float = game.pixelFactor * 200f
    private val aimFraction = ((game.level as? MyLevel)?.mAimPercent ?: 100) / 100f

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

    private var shimmerMs = 0L

    override fun onUpdate(elapsedMillis: Long) {
        val reducedMotion =
            com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.shouldReduceMotion(mGame)
        if (!reducedMotion && mGame.touchController.mTouching && mParent.enable) {
            shimmerMs = (shimmerMs + elapsedMillis) % SHIMMER_CYCLE_MS
        } else {
            shimmerMs = 0L
        }
        checkAiming(mGame.touchController, reducedMotion)
    }

    private fun checkAiming(touchController: TouchController, reducedMotion: Boolean) {
        if (touchController.mTouching && mParent.enable) {
            if (!mIsAddToScreen) {
                addDot()
                mIsAddToScreen = true
            }

            val x = touchController.mXDown
            val y = touchController.mYDown
            val path = if (preview != null && lastX == x && lastY == y) {
                if (reducedMotion) return
                preview!!
            } else {
                lastX = x
                lastY = y
                mParent.trace(x, y).also { preview = it }
            }
            val guideLength = path.length * aimFraction
            val spacing = minOf(maxOf(mInterval, path.length / MAX_DOT), guideLength / 4f)
            val phase = if (reducedMotion || spacing <= 0f) 0f else shimmerMs / SHIMMER_CYCLE_MS.toFloat()
            for (i in mDotPool.indices) {
                val dot = mDotPool[i]
                val distance = (i + 1 + phase) * spacing
                dot.mIsVisible = guideLength > 0f && distance < guideLength
                if (dot.mIsVisible) {
                    val (pathX, pathY) = path.positionAt(distance)
                    dot.mX = pathX - dot.mWidth / 2f
                    dot.mY = pathY - dot.mHeight / 2f
                    if (!reducedMotion) {
                        val edgeFade = (1f - (distance / guideLength) * 0.35f).coerceIn(0.6f, 1f)
                        val wave = 0.85f + 0.15f * kotlin.math.sin((phase * Math.PI * 2.0) - i * 0.55).toFloat()
                        dot.mAlpha = (255f * edgeFade * wave).coerceIn(110f, 255f)
                    } else {
                        dot.mAlpha = 255f
                    }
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
        protected const val MAX_DOT = 30
        private const val SHIMMER_CYCLE_MS = 650L
    }
}
