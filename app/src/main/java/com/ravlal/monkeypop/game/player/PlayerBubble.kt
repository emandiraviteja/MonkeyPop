package com.ravlal.monkeypop.game.player

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.player.dot.DotSystem
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.collision.CollisionType
import com.ravlal.ravlal_gameengine.collision.shape.CircleCollisionShape
import com.ravlal.ravlal_gameengine.entity.sprite.CollidableSprite
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite
import com.ravlal.ravlal_gameengine.event.GameEvent
import com.ravlal.ravlal_gameengine.input.TouchController
import kotlin.math.abs
import kotlin.math.hypot

abstract class PlayerBubble protected constructor(
    protected val mBubbleSystem: BubbleSystem,
    game: Game,
    drawableId: Int
) : CollidableSprite(game, drawableId) {

    protected val mDotSystem: DotSystem
    protected val mPlayerBubbleBg: PlayerBubbleBg
    protected val mStartX: Float
    protected val mStartY: Float
    private val mSpeed: Float

    private var flight: ShotPath? = null
    private var traveled = 0f
    protected open val piercing = false
    private var mRotationSpeed: Float = 0f
    private var mShoot: Boolean = false
    private var mSwitch: Boolean = false
    @Volatile private var mEnable: Boolean = false

    init {
        setCollisionShape(CircleCollisionShape(mWidth, mHeight))
        setCollisionType(CollisionType.NONE)
        mDotSystem = createDotSystem()
        mPlayerBubbleBg = PlayerBubbleBg(game, R.drawable.bubble_bg)
        mStartX = game.screenWidth / 2f
        mStartY = game.screenHeight * 4f / 5f - mPixelFactor * 300f
        mSpeed = mPixelFactor * 8000f / 1000f
        mLayer = Layer.BUBBLE_LAYER
    }

    var enable: Boolean
        get() = mEnable && !mBubbleSystem.isShifting && !mBubbleSystem.isCleared
        set(value) {
            mEnable = value
        }

    val isShotPendingOrInFlight: Boolean
        get() = mShoot || flight != null

    override fun onStart() {
        mX = mStartX - mWidth / 2f
        mY = mStartY - mHeight / 2f
        mDotSystem.addToGame()
        mPlayerBubbleBg.addToGame()
    }

    override fun onRemove() {
        mDotSystem.removeFromGame()
        mPlayerBubbleBg.removeFromGame()
    }

    override fun onUpdate(elapsedMillis: Long) {
        checkShooting(mGame.touchController)
        checkSwitching()
        updatePosition(elapsedMillis)
        mRotation += mRotationSpeed * elapsedMillis
        mPlayerBubbleBg.setPosition(mX + mWidth / 2f, mY + mHeight / 2f)
    }

    private fun checkShooting(touchController: TouchController) {
        if (mShoot && !enable) mShoot = false
        if (mShoot) {
            flight = trace(touchController.mXUp, touchController.mYUp)
            traveled = 0f
            mRotationSpeed = 360f / 1000f

            enable = false
            onBubbleShoot()
            mShoot = false
        }
    }

    private fun checkSwitching() {
        if (mSwitch) {
            if (enable && !isShotPendingOrInFlight) onBubbleSwitch()
            mSwitch = false
        }
    }

    internal class ShotPath(
        val startX: Float, val startY: Float, val dx: Float, val dy: Float,
        val halfSpan: Float, val length: Float, val hit: Bubble?
    ) {
        fun xAt(distance: Float): Float {
            val phase = (abs(dx) * distance + halfSpan) % (4f * halfSpan)
            val offset = halfSpan - abs(phase - 2f * halfSpan)
            return startX + if (dx < 0f) -offset else offset
        }

        fun yAt(distance: Float) = startY + dy * distance
    }

    // Both aiming and firing use the loaded ball's radius and the same wall folds.
    internal fun trace(x: Float, y: Float): ShotPath {
        val radius = mWidth / 2f
        val span = (mStartX - radius).coerceAtLeast(1f)
        val rise = (mStartY - y).coerceAtLeast(mPixelFactor * 200f)
        val run = x - mStartX
        val distance = hypot(run, rise)
        val dx = run / distance
        val dy = -rise / distance
        val ceiling = ((mStartY - mHeight / 2f) / -dy).coerceAtLeast(0f)
        var wallX = mStartX
        var vx = dx
        var done = 0f
        while (done < ceiling) {
            val edge = mStartX + if (vx < 0f) -span else span
            val wall = if (vx == 0f) Float.POSITIVE_INFINITY else (edge - wallX) / vx
            val leg = minOf(wall, ceiling - done)
            if (piercing) return ShotPath(mStartX, mStartY, dx, dy, span, leg, null)
            val contact = mBubbleSystem.firstContact(wallX, mStartY + done * dy, vx, dy, leg, radius)
            if (contact != null) {
                return ShotPath(mStartX, mStartY, dx, dy, span, done + contact.distance, contact.bubble)
            }
            if (wall >= ceiling - done || leg <= 0f) break
            done += leg
            wallX = edge
            vx = -vx
        }
        return ShotPath(mStartX, mStartY, dx, dy, span, ceiling, null)
    }

    internal fun previewSlot(path: ShotPath): Bubble? = path.hit?.let {
        mBubbleSystem.nearestSlot(it, path.xAt(path.length), path.yAt(path.length))
    }

    private fun updatePosition(elapsedMillis: Long) {
        val path = flight ?: return
        val next = minOf(traveled + mSpeed * elapsedMillis, path.length)
        if (piercing) {
            mBubbleSystem.firstContact(path.xAt(traveled), path.yAt(traveled),
                path.dx, path.dy, next - traveled, mWidth / 2f, fire = true)
        }
        traveled = next
        mX = path.xAt(next) - mWidth / 2f
        mY = path.yAt(next) - mHeight / 2f
        if (next < path.length) return
        if (path.hit != null) onBubbleHit(path.hit)
        // A packed contact with no free neighbor must still settle exactly once.
        if (flight != null) onBubbleReachCeiling()
    }

    protected abstract fun createDotSystem(): DotSystem

    protected abstract fun onBubbleShoot()

    protected abstract fun onBubbleSwitch()

    protected abstract fun onBubbleHit(bubble: Bubble)

    protected abstract fun onBubbleReset()

    protected open fun onBubbleReachCeiling() {
        reset()
    }

    fun reset() {
        flight = null
        mRotation = 0f
        mRotationSpeed = 0f
        enable = true
        onBubbleReset()
    }

    open fun showHint() {}

    open fun removeHint() {}

    override fun onGameEvent(gameEvent: GameEvent) {
        when (gameEvent as MyGameEvent) {
            MyGameEvent.SHOOT_BUBBLE -> {
                if (isActive && enable && !mSwitch && !isShotPendingOrInFlight) {
                    mShoot = true
                }
            }
            MyGameEvent.SWITCH_BUBBLE -> {
                if (isActive && enable && !mSwitch && !isShotPendingOrInFlight) {
                    mSwitch = true
                }
            }
            else -> {}
        }
    }

    protected class PlayerBubbleBg(game: Game, drawableResId: Int) : Sprite(game, drawableResId) {

        fun setPosition(x: Float, y: Float) {
            mX = x - mWidth / 2f
            mY = y - mHeight / 2f
        }

        override fun onStart() {
            mLayer = Layer.BACKGROUND_LAYER
        }

        override fun onUpdate(elapsedMillis: Long) {}
    }
}
