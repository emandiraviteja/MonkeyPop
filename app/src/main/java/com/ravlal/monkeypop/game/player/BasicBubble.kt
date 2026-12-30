package com.ravlal.monkeypop.game.player

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.monkeypop.game.bubble.Bubble
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.player.dot.DotSystem
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.services.haptics.GameHaptics
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem
import com.ravlal.ravlal_gameengine.entity.sprite.Sprite
import com.ravlal.ravlal_gameengine.event.GameEvent

class BasicBubble(bubbleSystem: BubbleSystem, game: Game) :
    PlayerBubble(bubbleSystem, game, BubbleColor.BLANK.drawableId) {

    private val strategy = SmartBallProvider(
        (game.level as MyLevel).mLevel,
        (game.level as MyLevel).mBubble.hashCode(),
        BubbleColor.entries.take(6)
    ) { bubbleSystem.strategySnapshot() }
    val bubbleQueue: BubbleQueue = BubbleQueue((game.level as MyLevel).mPlayer.toCharArray(), strategy)
    private var shotBoardCount = 0
    private var shotActive = false
    private var shotElapsedMillis = 0L
    private val mNextBubble: NextBubble = NextBubble(game)
    private val mCircleBg: CircleBg = CircleBg(game, bubbleSystem)
    private val mMonkeyShooter: MonkeyShooter = MonkeyShooter(game, bubbleSystem)
    private val mTrailParticleSystem: ParticleSystem =
        ParticleSystem(
            game,
            R.drawable.sparkle,
            com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(16, game)
        )
            .setDurationPerParticle(300)
            .setEmissionRate(ParticleSystem.RATE_HIGH)
            .setAccelerationX(-2f, 2f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f)
            .setScale(2f, 4f)
            .setLayer(mLayer - 1)
    private val mHintEnable: Boolean =
        UserProfileRepository.getInstance(game.gameActivity).isHintEnabled

    @JvmField
    var mBubbleColor: BubbleColor = BubbleColor.BLANK

    private var mDetectedCollision: Boolean = false
    private val doubleShooter = (game.level as MyLevel).mLevelType?.hasDoubleShooter == true
    private var pendingPair = false
    private var followUpFlying = false
    private var aimX = 0f
    private var aimY = 0f
    override val hasFollowUp: Boolean get() = pendingPair

    init {
        if ((game.level as MyLevel).mLevelType?.isCollect != true) {
            bubbleSystem.onBoardBubbleCountChanged = { remainingBubbles ->
                (mGame as? MyGame)?.hudState?.let { state ->
                    state.updateTarget(remainingBubbles.toString())
                }
            }
            bubbleSystem.onBoardCleared = { gameEvent(MyGameEvent.BOARD_CLEARED) }
        }
    }

    fun setBubbleColor(bubbleColor: BubbleColor) {
        mBubbleColor = bubbleColor
        setSpriteBitmap(bubbleColor.drawableId)
        mCircleBg.setBubbleColor(bubbleColor)
    }

    fun triggerMonkeyCheer(durationMs: Long = MonkeyShooter.CHEER_DURATION_MS) {
        mMonkeyShooter.triggerCheer(durationMs)
    }

    fun restoreQueueVisuals() {
        updateBubbleColor()
        enable = bubbleQueue.hasBubble()
    }

    fun trimQueueToMoves(remainingMoves: Int) {
        val cap = if (doubleShooter) remainingMoves.coerceAtLeast(0) * 2 else remainingMoves.coerceAtLeast(0)
        bubbleQueue.trimToMax(cap)
        updateBubbleColor()
        enable = bubbleQueue.hasBubble() && !pendingPair
    }

    override fun createDotSystem(): DotSystem = DotSystem(this, mGame)

    override fun onStart() {
        super.onStart()
        mCircleBg.addToGame()
        mMonkeyShooter.addToGame()
        mNextBubble.addToGame()
        mTrailParticleSystem.addToGame()
        (mGame as? MyGame)?.inputController?.isSwapTap = ::isSwapTapAt
        updateBubbleColor()
    }

    override fun onRemove() {
        super.onRemove()
        (mGame as? MyGame)?.inputController?.isSwapTap = null
        mCircleBg.removeFromGame()
        mMonkeyShooter.removeFromGame()
        mNextBubble.removeFromGame()
        mTrailParticleSystem.removeFromGame()
    }

    private fun isSwapTapAt(x: Float, y: Float): Boolean {
        if (!enable || !mIsVisible || isShotPendingOrInFlight) return false
        val ringCenterY = mGame.screenHeight * 4f / 5f
        val ringDx = x - mStartX
        val ringDy = y - ringCenterY
        val ringHitR = mPixelFactor * 520f
        if (ringDx * ringDx + ringDy * ringDy <= ringHitR * ringHitR) return true

        val loadedDx = x - mStartX
        val loadedDy = y - mStartY
        val bubbleHitR = mPixelFactor * 260f
        if (loadedDx * loadedDx + loadedDy * loadedDy <= bubbleHitR * bubbleHitR) return true

        if (mNextBubble.isVisible) {
            val nextCx = mNextBubble.mX + mNextBubble.mWidth / 2f
            val nextCy = mNextBubble.mY + mNextBubble.mHeight / 2f
            val nextDx = x - nextCx
            val nextDy = y - nextCy
            if (nextDx * nextDx + nextDy * nextDy <= bubbleHitR * bubbleHitR) return true
        }
        return false
    }

    private var swapArcMs = 0L

    override fun onUpdate(elapsedMillis: Long) {
        if (swapArcMs > 0L) swapArcMs = (swapArcMs - elapsedMillis).coerceAtLeast(0L)
        if (shotActive) shotElapsedMillis += elapsedMillis
        if (pendingPair && !isFlying && !mBubbleSystem.isShifting) {
            val myGame = mGame as? MyGame
            val paused = myGame?.hudState?.showPause == true
            val finishing = myGame?.gameController?.shouldBlockFollowUp == true
            if (!paused) {
                pendingPair = false
                if (com.ravlal.monkeypop.game.DoubleShooterRules.canFireFollowUp(
                        boardCleared = mBubbleSystem.isCleared,
                        hasQueuedBubble = bubbleQueue.hasBubble(),
                        paused = false,
                        finishing = finishing
                    )
                ) {
                    followUpFlying = true
                    launchShot(aimX, aimY)
                } else {
                    enable = false
                    gameEvent(MyGameEvent.BUBBLE_CONSUMED)
                }
            }
        }
        super.onUpdate(elapsedMillis)
        mTrailParticleSystem.setEmissionPosition(mX + mWidth / 2f, mY + mHeight / 2f)
    }

    override fun onBubbleShoot() {
        shotBoardCount = mBubbleSystem.strategySnapshot().occupied
        shotActive = true
        shotElapsedMillis = 0L
        if (!followUpFlying) {
            if (doubleShooter && bubbleQueue.getNextBubble() != null) {
                pendingPair = true
                aimX = mGame.touchController.mXUp
                aimY = mGame.touchController.mYUp
            }
            gameEvent(MyGameEvent.BUBBLE_SHOT)
        }
        bubbleQueue.popBubble()
        val shotTargetX = if (followUpFlying) aimX else mGame.touchController.mXUp
        val shotTargetY = if (followUpFlying) aimY else mGame.touchController.mYUp
        mMonkeyShooter.triggerThrow(shotTargetX, shotTargetY)
        mTrailParticleSystem.emit()
        GameHaptics.tick(mGame.gameActivity)
        mGame.soundManager.playSound(MySoundEvent.BUBBLE_SHOOT)
        mDetectedCollision = false
    }

    override fun onBubbleSwitch() {
        if (!bubbleQueue.switchBubble()) return
        val reducedMotion =
            com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.shouldReduceMotion(mGame)
        if (!reducedMotion) swapArcMs = SWAP_ARC_DURATION_MS
        updateBubbleColor()
        mMonkeyShooter.triggerSwap()
        GameHaptics.tick(mGame.gameActivity)
        mGame.soundManager.playSound(MySoundEvent.BUBBLE_SWITCH)
    }

    override fun draw(canvas: android.graphics.Canvas) {
        if (swapArcMs > 0L && !isFlying) {
            val t = 1f - swapArcMs / SWAP_ARC_DURATION_MS.toFloat()
            val arc = kotlin.math.sin(t * Math.PI).toFloat()
            val nextCx = mNextBubble.mX + mNextBubble.mWidth / 2f
            val curCx = mStartX
            val dx = (nextCx - curCx) * (1f - t) * 0.45f
            val dy = -arc * mPixelFactor * 140f
            canvas.save()
            canvas.translate(dx, dy)
            super.draw(canvas)
            canvas.restore()
            return
        }
        super.draw(canvas)
    }

    override fun onBubbleHit(bubble: Bubble) {
        if (!mDetectedCollision) {
            val attached = mBubbleSystem.addCollidedBubble(this, bubble) {
                gameEvent(MyGameEvent.BUBBLE_HIT)
            } || mBubbleSystem.addCeilingBubble(this) {
                gameEvent(MyGameEvent.BUBBLE_HIT)
            }
            if (!attached) {
                returnUnattachedShot()
                return
            }
            mDetectedCollision = true
            mGame.soundManager.playSound(MySoundEvent.BUBBLE_HIT)
            reset()
            gameEvent(MyGameEvent.BOARD_BLOCKED)
        }
    }

    override fun onBubbleReachCeiling() {
        if (!mDetectedCollision) {
            val attached = mBubbleSystem.addCeilingBubble(this) {
                gameEvent(MyGameEvent.BUBBLE_HIT)
                mDetectedCollision = true
                mGame.soundManager.playSound(MySoundEvent.BUBBLE_HIT)
            }
            if (!attached) {
                returnUnattachedShot()
                return
            }
        }
        reset()
    }

    private fun returnUnattachedShot() {
        android.util.Log.w(
            "BasicBubble",
            "Unattached shot returned: color=$mBubbleColor x=$mX y=$mY followUp=$followUpFlying"
        )
        shotActive = false
        val wasFollowUp = followUpFlying
        if (!wasFollowUp) {
            pendingPair = false
        }
        val refundMove = com.ravlal.monkeypop.game.DoubleShooterRules.shouldRefundMoveOnUnattached(wasFollowUp)
        if (mBubbleColor != BubbleColor.BLANK && refundMove) {
            bubbleQueue.returnBubble(mBubbleColor)
        }
        if (refundMove) {
            gameEvent(MyGameEvent.BUBBLE_RETURNED)
        }
        reset()
        gameEvent(MyGameEvent.BOARD_BLOCKED)
    }

    fun isLauncherBlocked(): Boolean =
        mBubbleSystem.isShooterBlocked(mStartX, mStartY, mWidth / 2f)

    override fun onBubbleReset() {
        mX = mStartX - mWidth / 2f
        mY = mStartY - mHeight / 2f
        mTrailParticleSystem.stopEmit()
        if (shotActive) {
            val remaining = mBubbleSystem.strategySnapshot().occupied
            strategy.recordShot((shotBoardCount + 1 - remaining).coerceAtLeast(0), shotElapsedMillis)
            shotActive = false
        }
        updateBubbleColor()
        // The last queued shot can land just before the loss transition is
        // processed. Keep taps in that frame from launching an empty bubble.
        if (pendingPair && mBubbleSystem.isCleared) pendingPair = false
        enable = bubbleQueue.hasBubble() && !pendingPair
        if (!pendingPair) {
            followUpFlying = false
            gameEvent(MyGameEvent.BUBBLE_CONSUMED)
        }
    }

    private fun updateBubbleColor() {
        // Newly exposed slots are selected after the previous shot resolves.
        if (!pendingPair) bubbleQueue.refreshLauncher()
        val nextBubbleColor = bubbleQueue.getNextBubble()
        val bubbleColor = bubbleQueue.getBubble()
        if (bubbleColor != null) {
            setBubbleColor(bubbleColor)
            mDotSystem.setDotColor(bubbleColor.aimingColor)
        } else {
            hide()
        }
        if (nextBubbleColor != null) {
            mNextBubble.show()
            mNextBubble.setBubbleColor(nextBubbleColor)
        } else {
            mNextBubble.hide()
        }
    }

    override fun onGameEvent(gameEvent: GameEvent) {
        super.onGameEvent(gameEvent)
        when (gameEvent as MyGameEvent) {
            MyGameEvent.BOOSTER_ADDED -> {
                mNextBubble.setBubbleColor(mBubbleColor)
                mNextBubble.show()
                hide()
                enable = false
            }
            MyGameEvent.BOOSTER_REMOVED,
            MyGameEvent.BOOSTER_CONSUMED -> {
                show()
                updateBubbleColor()
                enable = bubbleQueue.hasBubble()
            }
            MyGameEvent.ADD_EXTRA_MOVE -> addExtraBubble()
            else -> {}
        }
    }

    fun hideForBonus() {
        mIsVisible = false
        mPlayerBubbleBg.mIsVisible = false
        mNextBubble.hide()
    }

    private fun show() {
        mIsVisible = true
        mPlayerBubbleBg.mIsVisible = true
    }

    private fun hide() {
        mIsVisible = false
        mPlayerBubbleBg.mIsVisible = false
    }

    override fun showHint() {
        if (mHintEnable) {
            mBubbleSystem.setBubbleHint(mBubbleColor)
        }
    }

    override fun removeHint() {
        if (mHintEnable) {
            mBubbleSystem.setBubbleHint(null)
        }
    }

    private fun addExtraBubble() {
        bubbleQueue.initExtraBubble()
        if (doubleShooter) bubbleQueue.initExtraBubble()
        updateBubbleColor()
        show()
        mNextBubble.show()
    }

    fun completeLevel(won: Boolean, elapsedMillis: Long) {
        strategy.completeLevel(won, elapsedMillis)
    }

    fun noteNearMiss(color: BubbleColor) = strategy.noteNearMiss(color)

    private inner class NextBubble(game: Game) :
        Sprite(game, BubbleColor.BLANK.drawableId) {

        private val blackout = (game.level as MyLevel).mLevelType == LevelType.BLACKOUT_SHOTS
        private val maskPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

        override fun draw(canvas: android.graphics.Canvas) {
            val swapping = swapArcMs > 0L
            if (swapping) {
                val t = 1f - swapArcMs / SWAP_ARC_DURATION_MS.toFloat()
                val arc = kotlin.math.sin(t * Math.PI).toFloat()
                val curCx = mStartX
                val nextCx = mX + mWidth / 2f
                val dx = (curCx - nextCx) * (1f - t) * 0.45f
                val dy = arc * mPixelFactor * 140f
                canvas.save()
                canvas.translate(dx, dy)
            }
            if (!blackout) {
                super.draw(canvas)
                if (swapping) canvas.restore()
                return
            }
            if (!mIsVisible) {
                if (swapping) canvas.restore()
                return
            }
            val cx = mX + mWidth / 2f
            val cy = mY + mHeight / 2f
            val radius = minOf(mWidth, mHeight) * 0.4f
            maskPaint.style = android.graphics.Paint.Style.FILL
            maskPaint.color = 0xFF25334A.toInt()
            canvas.drawCircle(cx, cy, radius, maskPaint)
            maskPaint.style = android.graphics.Paint.Style.STROKE
            maskPaint.strokeWidth = radius * 0.09f
            maskPaint.color = android.graphics.Color.WHITE
            canvas.drawCircle(cx, cy, radius * 0.95f, maskPaint)
            maskPaint.style = android.graphics.Paint.Style.FILL
            maskPaint.textAlign = android.graphics.Paint.Align.CENTER
            maskPaint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            maskPaint.textSize = radius * 1.5f
            canvas.drawText("?", cx, cy - (maskPaint.ascent() + maskPaint.descent()) / 2f, maskPaint)
            if (swapping) canvas.restore()
        }

        init {
            mLayer = Layer.BUBBLE_LAYER
        }

        fun setBubbleColor(bubbleColor: BubbleColor) {
            setSpriteBitmap(bubbleColor.drawableId)
        }

        private fun previewX(distance: Float): Float {
            val right = mStartX + distance
            return if (mBubbleSystem.isMovingLauncher && right + mWidth / 2f > mGame.screenWidth) mStartX - distance else right
        }

        private var lastSyncedHeight = 0

        override fun onStart() {
            lastSyncedHeight = mGame.screenHeight
            val distance = mPixelFactor * 300f
            val paired = (mGame.level as MyLevel).mLevelType?.hasDoubleShooter == true
            mX = previewX(distance) - mWidth / 2f
            mY = mStartY + (if (paired) 0f else distance) - mHeight / 2f
            mScale = if (paired) 1f else 0.8f
        }

        override fun onUpdate(elapsedMillis: Long) {
            if (mBubbleSystem.isMovingLauncher || mGame.screenHeight != lastSyncedHeight) {
                lastSyncedHeight = mGame.screenHeight
                val distance = mPixelFactor * 300f
                val paired = (mGame.level as MyLevel).mLevelType?.hasDoubleShooter == true
                mX = previewX(distance) - mWidth / 2f
                mY = mStartY + (if (paired) 0f else distance) - mHeight / 2f
            }
        }

        fun show() {
            mIsVisible = true
        }

        fun hide() {
            mIsVisible = false
        }
    }

    private companion object {
        const val SWAP_ARC_DURATION_MS = 140L
    }
}
