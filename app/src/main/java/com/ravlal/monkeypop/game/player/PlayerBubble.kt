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
    protected val mStartX: Float get() = mBubbleSystem.launcherX
    protected val mStartY: Float get() = mGame.screenHeight * 4f / 5f - mPixelFactor * 300f
    private var lastSyncedScreenHeight: Int = game.screenHeight
    private val mSpeed: Float

    protected open val hasFollowUp: Boolean get() = false
    protected val isFlying: Boolean get() = flight != null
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
        mSpeed = mPixelFactor * 8000f / 1000f
        mLayer = Layer.BUBBLE_LAYER
    }

    var enable: Boolean
        get() = mEnable && !mBubbleSystem.isShifting && !mBubbleSystem.isCleared && !mBubbleSystem.isLauncherMoving
        set(value) {
            mEnable = value
        }

    val isShotPendingOrInFlight: Boolean
        get() = mShoot || flight != null || hasFollowUp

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
        val heightChanged = mGame.screenHeight != lastSyncedScreenHeight
        if (!isFlying && (mBubbleSystem.isMovingLauncher || heightChanged)) {
            lastSyncedScreenHeight = mGame.screenHeight
            mX = mStartX - mWidth / 2f
            mY = mStartY - mHeight / 2f
        }
        mRotation += mRotationSpeed * elapsedMillis
        mPlayerBubbleBg.setPosition(mX + mWidth / 2f, mY + mHeight / 2f)
        if (bounceSquashMs > 0L) {
            bounceSquashMs = (bounceSquashMs - elapsedMillis).coerceAtLeast(0L)
        }
    }

    private var bounceSquashMs = 0L
    private var prevFlightDx = 0f

    override fun draw(canvas: android.graphics.Canvas) {
        if (bounceSquashMs > 0L) {
            val t = bounceSquashMs / 90f
            val amt = kotlin.math.sin(t * Math.PI).toFloat()
            val sx = 1f - 0.22f * amt
            val sy = 1f + 0.20f * amt
            val cx = mX + mWidth / 2f
            val cy = mY + mHeight / 2f
            canvas.save()
            canvas.scale(sx, sy, cx, cy)
            super.draw(canvas)
            canvas.restore()
            return
        }
        super.draw(canvas)
    }

    private fun checkShooting(touchController: TouchController) {
        if (mShoot && !enable) mShoot = false
        if (mShoot) {
            launchShot(touchController.mXUp, touchController.mYUp)
            mShoot = false
        }
    }

    protected fun launchShot(x: Float, y: Float) {
        flight = trace(x, y)
        traveled = 0f
        mRotationSpeed = 360f / 1000f
        enable = false
        onBubbleShoot()
    }

    private fun checkSwitching() {
        if (mSwitch) {
            if (enable && !isShotPendingOrInFlight) onBubbleSwitch()
            mSwitch = false
        }
    }

    internal class ShotPath(
        val startX: Float, val startY: Float, val dx: Float, val dy: Float,
        val halfSpan: Float, val length: Float, val hit: Bubble?,
        val samples: List<Pair<Float, Float>>? = null,
        val step: Float = 1f,
        val wallLeft: Float = startX - halfSpan,
        val sampleDistances: FloatArray? = null
    ) {
        fun positionAt(distance: Float): Pair<Float, Float> =
            samples?.let { sample(it, distance) } ?: (xAt(distance) to yAt(distance))

        fun xAt(distance: Float): Float {
            samples?.let { return sample(it, distance).first }
            val period = 4f * halfSpan
            val phase = ((startX - wallLeft + dx * distance) % period + period) % period
            return wallLeft + if (phase <= 2f * halfSpan) phase else period - phase
        }

        fun yAt(distance: Float) = samples?.let { sample(it, distance).second } ?: (startY + dy * distance)

        private fun sample(points: List<Pair<Float, Float>>, distance: Float): Pair<Float, Float> {
            val cum = sampleDistances
            if (cum != null && cum.size == points.size && points.size >= 2) {
                val target = distance.coerceIn(0f, cum[cum.lastIndex])
                var lo = 0
                var hi = cum.lastIndex - 1
                while (lo < hi) {
                    val mid = (lo + hi + 1) ushr 1
                    if (cum[mid] <= target) lo = mid else hi = mid - 1
                }
                val segLen = (cum[lo + 1] - cum[lo]).coerceAtLeast(1e-4f)
                val fraction = ((target - cum[lo]) / segLen).coerceIn(0f, 1f)
                val a = points[lo]
                val b = points[lo + 1]
                return (a.first + (b.first - a.first) * fraction) to (a.second + (b.second - a.second) * fraction)
            }
            val position = (distance / step).coerceIn(0f, (points.size - 1).toFloat())
            val index = position.toInt()
            val a = points[index]
            val b = points[minOf(index + 1, points.lastIndex)]
            val fraction = position - index
            return (a.first + (b.first - a.first) * fraction) to (a.second + (b.second - a.second) * fraction)
        }
    }

    // Both aiming and firing use the loaded ball's radius and the same wall folds.
    internal fun trace(x: Float, y: Float): ShotPath {
        val radius = mWidth / 2f
        val maxWallX = (mGame.screenWidth - radius).coerceAtLeast(radius)
        val span = (mGame.screenWidth / 2f - radius).coerceAtLeast(1f)
        val clampedStartX = mStartX.coerceIn(radius, maxWallX)
        val rise = (mStartY - y).coerceAtLeast(mPixelFactor * 200f)
        val run = x - clampedStartX
        val distance = hypot(run, rise)
        val dx = run / distance
        val dy = -rise / distance
        val levelType = (mGame.level as? com.ravlal.monkeypop.game.level.MyLevel)?.mLevelType
        if (!piercing && levelType in setOf(
                com.ravlal.monkeypop.game.level.LevelType.MAGNET_ZONES,
                com.ravlal.monkeypop.game.level.LevelType.PORTAL_PAIR
            )
        ) {
            val step = (radius * 0.2f).coerceAtLeast(1f)
            val points = mutableListOf(clampedStartX to mStartY)
            val cumDist = mutableListOf(0f)
            var totalDist = 0f
            var px = clampedStartX
            var py = mStartY
            var vx = dx
            var vy = dy
            var portalUsed = false
            repeat(4096) {
                if (levelType == com.ravlal.monkeypop.game.level.LevelType.PORTAL_PAIR &&
                    !portalUsed && py <= mStartY * 0.68f && py >= mStartY * 0.62f
                ) {
                    px = (mGame.screenWidth - px).coerceIn(radius, maxWallX)
                    vx = -vx
                    portalUsed = true
                    points.add(px to py)
                    cumDist.add(totalDist)
                } else if (levelType == com.ravlal.monkeypop.game.level.LevelType.MAGNET_ZONES &&
                    py in mStartY * 0.35f..mStartY * 0.7f
                ) {
                    val anchor = clampedStartX.coerceAtLeast(1f)
                    vx += (anchor * 1.5f - px) / anchor * 0.012f
                    // Keep an upward component so magnet pull can never stall or flip a shot downward.
                    vy = vy.coerceAtMost(-0.18f)
                    val norm = hypot(vx, vy).coerceAtLeast(1e-4f)
                    vx /= norm
                    vy /= norm
                }
                if (px + vx * step < radius || px + vx * step > maxWallX) vx = -vx
                val contact = mBubbleSystem.firstContact(px, py, vx, vy, step, radius)
                val toCeiling = if (vy < -1e-4f) ((py - radius) / -vy).coerceAtLeast(0f) else step
                val travel = minOf(contact?.distance ?: step, toCeiling)
                px = (px + vx * travel).coerceIn(radius, maxWallX)
                py += vy * travel
                totalDist += travel
                points.add(px to py)
                cumDist.add(totalDist)
                if (contact != null || py <= radius) {
                    return ShotPath(
                        clampedStartX, mStartY, dx, dy, span, totalDist,
                        contact?.bubble, points, step, radius, cumDist.toFloatArray()
                    )
                }
            }
        }
        val ceiling = ((mStartY - mHeight / 2f) / -dy).coerceAtLeast(0f)
        if (piercing) {
            return ShotPath(clampedStartX, mStartY, dx, dy, span, ceiling, null, wallLeft = radius)
        }
        var wallX = clampedStartX
        var vx = dx
        var done = 0f
        var bounces = 0
        while (done < ceiling && bounces < 64) {
            val edge = if (vx < 0f) radius else maxWallX
            val wall = if (vx == 0f) Float.POSITIVE_INFINITY else ((edge - wallX) / vx)
            if (wall <= 0.001f) {
                // Already touching this wall: reflect inward cleanly instead of skipping collisions.
                wallX = edge
                vx = -vx
                bounces++
                continue
            }
            val leg = minOf(wall, ceiling - done)
            val contact = mBubbleSystem.firstContact(wallX, mStartY + done * dy, vx, dy, leg, radius)
            if (contact != null) {
                return ShotPath(clampedStartX, mStartY, dx, dy, span, done + contact.distance, contact.bubble, wallLeft = radius)
            }
            if (wall >= ceiling - done) break
            done += leg
            wallX = edge
            vx = -vx
            bounces++
        }
        return ShotPath(clampedStartX, mStartY, dx, dy, span, ceiling, null, wallLeft = radius)
    }

    internal fun previewSlot(path: ShotPath): Bubble? = path.hit?.let {
        val (x, y) = path.positionAt(path.length)
        mBubbleSystem.nearestSlot(it, x, y)
    }

    private fun updatePosition(elapsedMillis: Long) {
        val path = flight ?: return
        val next = minOf(traveled + mSpeed * elapsedMillis, path.length)
        if (piercing) {
            // Walk sub-steps when a frame spans a wall bounce so Fireball pierces every leg.
            val step = (mWidth * 0.4f).coerceAtLeast(1f)
            var d = traveled
            while (d < next) {
                val dNext = minOf(d + step, next)
                val p0 = path.positionAt(d)
                val p1 = path.positionAt(dNext)
                val sdx = p1.first - p0.first
                val sdy = p1.second - p0.second
                val segLen = hypot(sdx, sdy)
                if (segLen > 0.001f) {
                    mBubbleSystem.firstContact(
                        p0.first, p0.second, sdx / segLen, sdy / segLen, segLen, mWidth / 2f, fire = true
                    )
                }
                d = dNext
            }
        }
        val pPrev = path.positionAt(traveled)
        traveled = next
        val (x, y) = path.positionAt(next)
        val stepDx = x - pPrev.first
        if (kotlin.math.abs(stepDx) > 0.01f) {
            val reducedMotion =
                com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.shouldReduceMotion(mGame)
            if (!reducedMotion && prevFlightDx != 0f && (prevFlightDx > 0f) != (stepDx > 0f)) {
                bounceSquashMs = 90L
            }
            prevFlightDx = stepDx
        }
        mX = x - mWidth / 2f
        mY = y - mHeight / 2f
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
        prevFlightDx = 0f
        bounceSquashMs = 0L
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
