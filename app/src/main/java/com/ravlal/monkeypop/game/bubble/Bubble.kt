package com.ravlal.monkeypop.game.bubble

import android.graphics.Canvas
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.type.DummyBubble
import com.ravlal.monkeypop.game.bubble.type.LargeObstacleBubble
import com.ravlal.monkeypop.game.bubble.type.LockedBubble
import com.ravlal.monkeypop.game.bubble.type.ObstacleBubble
import com.ravlal.monkeypop.game.effect.FloaterEffect
import com.ravlal.monkeypop.game.effect.HintEffect
import com.ravlal.monkeypop.game.effect.ScoreEffect
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.collision.CollisionType
import com.ravlal.ravlal_gameengine.collision.shape.CircleCollisionShape
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem
import com.ravlal.ravlal_gameengine.entity.sprite.CollidableSprite

open class Bubble(game: Game, bubbleColor: BubbleColor, maxDimensionPx: Int = 0) :
    CollidableSprite(game, bubbleColor.drawableId, maxDimensionPx) {

    @JvmField
    var mRow: Int = 0

    @JvmField
    var mCol: Int = 0

    @JvmField
    var mBubbleColor: BubbleColor = bubbleColor

    @JvmField
    var mDepth: Int = -1

    @JvmField
    var mDiscover: Boolean = false

    @JvmField
    val mEdges: Array<Bubble?> = arrayOfNulls(6)

    private val scaledExplosionParticles: Int by lazy {
        com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(
            EXPLOSION_PARTICLES,
            mGame
        )
    }
    private val mExplosionParticleSystem by lazy {
        ParticleSystem(game, R.drawable.sparkle, scaledExplosionParticles)
            .setDurationPerParticle(800)
            .setSpeedX(-600f, 600f)
            .setSpeedY(-600f, 600f)
            .setAccelerationY(1f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f, 400)
            .setScale(1f, 0f, 400)
            .setLayer(Layer.EFFECT_LAYER)
    }
    private val mLightParticleSystem by lazy {
        ParticleSystem(game, R.drawable.circle_light, 1)
            .setDurationPerParticle(180)
            .setAlpha(150f, 0f, 140)
            .setScale(0f, 1.05f)
            .setLayer(Layer.EFFECT_LAYER)
    }
    private var lastBubbleColor = bubbleColor
    private val mScoreEffect by lazy { ScoreEffect(game, lastBubbleColor.scoreDrawableId) }
    private val mFloaterEffect by lazy { FloaterEffect(game, mBubbleColor.drawableId) }
    @Volatile private var hinted = false
    @Volatile private var targetHighlighted = false
    @Volatile private var decoyRevealed = false
    @Volatile var bombTimer: Int = -1
        private set
    @Volatile var isChameleon: Boolean = false
        private set
    @Volatile var hasSap: Boolean = false
        private set
    @Volatile var sapWarning: Boolean = false
        private set
    private var sapSpreadMillis = 0L
    private var sapClearMillis = 0L
    private var sapFromX = 0f
    private var sapFromY = 0f
    private var sapHasSource = false
    @Volatile var hasIceShell: Boolean = false
        private set
    private var iceShatterMillis = 0L
    private val icePath by lazy { android.graphics.Path() }
    @Volatile var hasPaintSplash: Boolean = false
        private set
    private var paintBurstMillis = 0L
    private var paintBurstColor = 0xFFFF4081.toInt()
    private var paintReceiveMillis = 0L
    private var paintReceiveColor = 0xFFFF4081.toInt()
    private val decoyBubble = (game.level as? MyLevel)?.mLevelType in
        setOf(LevelType.DECOY_BUBBLES, LevelType.DECOY_GATE_TIMED)
    private val decoyPaint by lazy { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    private val mechanicPaint by lazy { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    private val sapPath by lazy { android.graphics.Path() }
    private val arcRect by lazy { android.graphics.RectF() }

    private val mSpeedY: Float = mPixelFactor * 3000f / 1000f
    private var mScaleSpeed: Float = 0f
    private var mAlphaSpeed: Float = 0f
    private var mPopTotalTime: Long = 0L

    private var mPop: Boolean = false
    private val motion = BubbleMotionState()

    fun animateRingMove(
        fromX: Float,
        fromY: Float,
        targetX: Float? = null,
        targetY: Float? = null
    ) {
        val (x, y) = motion.startRing(mX, mY, fromX, fromY, targetX, targetY)
        mX = x
        mY = y
    }

    init {
        setCollisionShape(CircleCollisionShape(mWidth, mHeight))
        setCollisionTypeForColor(bubbleColor)

    }

    fun setBubbleColor(bubbleColor: BubbleColor) {
        if (bubbleColor != BubbleColor.BLANK) lastBubbleColor = bubbleColor
        hinted = false
        targetHighlighted = false
        val wasBlank = mBubbleColor == BubbleColor.BLANK
        // A rapid shot can occupy a cell while the old pop is still shrinking.
        if (wasBlank) {
            decoyRevealed = false
            mPop = false
            mDepth = -1
            mScaleSpeed = 0f
            mAlphaSpeed = 0f
            mScale = 1f
            mAlpha = 255f
        }
        mBubbleColor = bubbleColor
        setSpriteBitmap(bubbleColor.drawableId)
        setCollisionTypeForColor(bubbleColor)
        if (bubbleColor == BubbleColor.BLANK) {
            bombTimer = -1
            isChameleon = false
            hasSap = false
            sapWarning = false
            sapSpreadMillis = 0L
            sapClearMillis = 0L
            sapHasSource = false
            hasIceShell = false
            iceShatterMillis = 0L
            hasPaintSplash = false
            paintBurstMillis = 0L
            paintReceiveMillis = 0L
            // A popped cell stops receiving updates before a delayed shift or ring ends.
            finishPendingShift()
            if (isActive) removeFromGame()
        } else if (wasBlank && !isActive) {
            addToGame()
        }
    }

    private fun setCollisionTypeForColor(bubbleColor: BubbleColor) {
        if (bubbleColor == BubbleColor.BLANK || bubbleColor == BubbleColor.DUMMY) {
            setCollisionType(CollisionType.NONE)
        } else {
            setCollisionType(CollisionType.PASSIVE)
        }
    }

    open fun setPosition(x: Float, y: Float, row: Int, col: Int) {
        motion.clear()
        mX = x
        mY = y
        mRow = row
        mCol = col
    }

    private var rippleMs = 0L
    private var rippleDx = 0f
    private var rippleDy = 0f
    @Volatile var introStartUptimeMs = 0L

    fun triggerRipple(dx: Float, dy: Float) {
        if (com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.shouldReduceMotion(mGame)) return
        rippleDx = dx
        rippleDy = dy
        rippleMs = RIPPLE_DURATION_MS
    }

    override fun draw(canvas: Canvas) {
        // Hide rows parked above the ceiling so their bottom rim doesn't appear cut under the HUD bar.
        if (!isShifting && mY <= -mHeight * 0.72f) return
        var offsetX = 0f
        var offsetY = 0f
        if (rippleMs > 0L) {
            val t = rippleMs / RIPPLE_DURATION_MS.toFloat()
            val amp = kotlin.math.sin(t * Math.PI).toFloat()
            offsetX += rippleDx * amp
            offsetY += rippleDy * amp
        }
        val introStart = introStartUptimeMs
        if (introStart > 0L) {
            val elapsed = android.os.SystemClock.uptimeMillis() - introStart - mRow * INTRO_STAGGER_MS
            val total = INTRO_DROP_MS
            if (elapsed < total) {
                val p = (elapsed.coerceAtLeast(0L).toFloat() / total).coerceIn(0f, 1f)
                val inv = 1f - p
                offsetY -= (inv * inv) * mHeight * 0.45f
            } else if (elapsed > total + 100L) {
                introStartUptimeMs = 0L
            }
        }
        val hasOffset = offsetX != 0f || offsetY != 0f
        if (hasOffset) {
            canvas.save()
            canvas.translate(offsetX, offsetY)
        }
        super.draw(canvas)
        if ((mGame as? com.ravlal.monkeypop.game.MyGame)?.hudState?.colorAssistEnabled == true &&
            mBubbleColor.ordinal in 0..5 && mBubbleColor != BubbleColor.BLANK && !decoyBubble) {
            val label = charArrayOf('B', 'R', 'Y', 'G', 'P', 'K')[mBubbleColor.ordinal].toString()
            colorAssistPaint.textAlign = android.graphics.Paint.Align.CENTER
            colorAssistPaint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            colorAssistPaint.textSize = minOf(mWidth, mHeight) * 0.40f
            val cx = mX + mWidth / 2f
            val cy = mY + mHeight / 2f - (colorAssistPaint.ascent() + colorAssistPaint.descent()) / 2f
            colorAssistPaint.style = android.graphics.Paint.Style.STROKE
            colorAssistPaint.strokeWidth = minOf(mWidth, mHeight) * 0.07f
            colorAssistPaint.color = android.graphics.Color.BLACK
            canvas.drawText(label, cx, cy, colorAssistPaint)
            colorAssistPaint.style = android.graphics.Paint.Style.FILL
            colorAssistPaint.color = android.graphics.Color.WHITE
            canvas.drawText(label, cx, cy, colorAssistPaint)
        }
        if (decoyBubble && !decoyRevealed && mBubbleColor != BubbleColor.BLANK) {
            val radius = minOf(mWidth, mHeight) * 0.48f
            val cx = mX + mWidth / 2f
            val cy = mY + mHeight / 2f
            decoyPaint.color = 0xFF263B55.toInt()
            canvas.drawCircle(cx, cy, radius, decoyPaint)
            decoyPaint.color = android.graphics.Color.WHITE
            decoyPaint.textAlign = android.graphics.Paint.Align.CENTER
            decoyPaint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            decoyPaint.textSize = radius * 1.25f
            canvas.drawText("?", cx, cy - (decoyPaint.ascent() + decoyPaint.descent()) / 2f, decoyPaint)
        }
        if (isChameleon && mBubbleColor != BubbleColor.BLANK) {
            val r = minOf(mWidth, mHeight) * 0.49f
            val cx = mX + mWidth / 2f
            val cy = mY + mHeight / 2f
            val spin = ((android.os.SystemClock.uptimeMillis() / 18L) % 360L).toFloat()
            arcRect.set(cx - r, cy - r, cx + r, cy + r)
            mechanicPaint.style = android.graphics.Paint.Style.STROKE
            mechanicPaint.strokeCap = android.graphics.Paint.Cap.ROUND
            mechanicPaint.strokeWidth = r * 0.16f
            mechanicPaint.color = 0xFF00E5FF.toInt()
            canvas.drawArc(arcRect, spin, 110f, false, mechanicPaint)
            mechanicPaint.color = 0xFFFF4081.toInt()
            canvas.drawArc(arcRect, spin + 180f, 110f, false, mechanicPaint)
            mechanicPaint.style = android.graphics.Paint.Style.FILL
            mechanicPaint.color = 0xFFFFF176.toInt()
            val rad = Math.toRadians((spin + 135f).toDouble())
            canvas.drawCircle(
                cx + (kotlin.math.cos(rad) * r).toFloat(),
                cy + (kotlin.math.sin(rad) * r).toFloat(),
                r * 0.13f,
                mechanicPaint
            )
        }
        if (bombTimer > 0 && mBubbleColor != BubbleColor.BLANK) {
            val r = minOf(mWidth, mHeight) * 0.46f
            val cx = mX + mWidth / 2f
            val cy = mY + mHeight / 2f
            val now = android.os.SystemClock.uptimeMillis()
            val urgent = bombTimer <= 2
            val pulse = if (urgent) (0.5f + 0.5f * kotlin.math.sin(now / 110.0)).toFloat() else 0f
            val accentColor = when {
                urgent -> 0xFFFF5252.toInt()
                bombTimer <= 4 -> 0xFFFFEE58.toInt()
                else -> android.graphics.Color.WHITE
            }

            // No heavy outer ring so the bubble's full color stays unmistakable.
            // Subtle danger pulse ring only when about to blast (timer <= 2).
            if (urgent) {
                mechanicPaint.style = android.graphics.Paint.Style.STROKE
                mechanicPaint.strokeWidth = r * (0.09f + 0.05f * pulse)
                mechanicPaint.color = accentColor
                canvas.drawCircle(cx, cy, r * (1.0f + 0.04f * pulse), mechanicPaint)
            }

            // Compact center dark countdown badge with crisp thin rim
            mechanicPaint.style = android.graphics.Paint.Style.FILL
            mechanicPaint.color = 0xCC1E1B18.toInt()
            canvas.drawCircle(cx, cy, r * 0.52f, mechanicPaint)
            mechanicPaint.style = android.graphics.Paint.Style.STROKE
            mechanicPaint.strokeWidth = r * 0.06f
            mechanicPaint.color = accentColor
            canvas.drawCircle(cx, cy, r * 0.52f, mechanicPaint)

            // Countdown digit (white -> yellow -> red as timer drops)
            mechanicPaint.style = android.graphics.Paint.Style.FILL
            mechanicPaint.color = accentColor
            mechanicPaint.textAlign = android.graphics.Paint.Align.CENTER
            mechanicPaint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            mechanicPaint.textSize = r * 0.72f
            canvas.drawText(
                bombTimer.toString(),
                cx,
                cy - (mechanicPaint.ascent() + mechanicPaint.descent()) / 2f,
                mechanicPaint
            )
        }
        if (hasSap && mBubbleColor != BubbleColor.BLANK) {
            drawSapOverlay(canvas)
        }
        if (sapClearMillis > 0L) {
            drawSapSplatter(canvas)
        }
        if (hasIceShell && mBubbleColor != BubbleColor.BLANK) {
            drawIceShell(canvas)
        }
        if (iceShatterMillis > 0L) {
            drawIceShatter(canvas)
        }
        if (hasPaintSplash && mBubbleColor != BubbleColor.BLANK) {
            drawPaintBadge(canvas)
        }
        if (paintReceiveMillis > 0L && mBubbleColor != BubbleColor.BLANK) {
            drawPaintWash(canvas)
        }
        if (paintBurstMillis > 0L) {
            drawPaintBurst(canvas)
        }
        if (hinted && mBubbleColor != BubbleColor.BLANK) {
            HintEffect.draw(canvas, mX, mY, mWidth.toFloat())
        }
        if (targetHighlighted && mBubbleColor != BubbleColor.BLANK) {
            HintEffect.drawTargetHighlight(canvas, mX, mY, mWidth.toFloat())
        }
        if (hasOffset) {
            canvas.restore()
        }
    }

    private fun drawSapOverlay(canvas: Canvas) {
        val baseR = minOf(mWidth, mHeight) * 0.49f
        val cx = mX + mWidth / 2f
        val cy = mY + mHeight / 2f
        val now = android.os.SystemClock.uptimeMillis()

        // Smooth elastic scale-in when sap spreads onto this bubble
        val spreadScale = if (sapSpreadMillis > 0L) {
            val t = (1f - sapSpreadMillis / SAP_SPREAD_DURATION_MS.toFloat()).coerceIn(0f, 1f)
            // Back-out overshoot: rises quickly to ~1.22 then settles softly at 1.0
            val c1 = 1.9f
            val c3 = c1 + 1f
            val p = t - 1f
            (1f + c3 * p * p * p + c1 * p * p).coerceIn(0.15f, 1.28f)
        } else 1f

        // Flying golden tether droplet from source bubble during spread
        if (sapSpreadMillis > 0L && sapHasSource) {
            val t = (1f - sapSpreadMillis / SAP_SPREAD_DURATION_MS.toFloat()).coerceIn(0f, 1f)
            if (t < 0.72f) {
                val u = t / 0.72f
                val arc = -kotlin.math.sin(u * Math.PI).toFloat() * baseR * 0.9f
                val dx = sapFromX + (cx - sapFromX) * u
                val dy = sapFromY + (cy - sapFromY) * u + arc
                mechanicPaint.style = android.graphics.Paint.Style.STROKE
                mechanicPaint.strokeCap = android.graphics.Paint.Cap.ROUND
                mechanicPaint.strokeWidth = baseR * 0.22f * (1f - u * 0.45f)
                mechanicPaint.color = 0xAAFFAB00.toInt()
                canvas.drawLine(sapFromX, sapFromY, dx, dy, mechanicPaint)
                mechanicPaint.style = android.graphics.Paint.Style.FILL
                mechanicPaint.color = 0xFFFFD54F.toInt()
                canvas.drawCircle(dx, dy, baseR * 0.24f * (1f - u * 0.25f), mechanicPaint)
            }
        }

        val phase = (mRow * 1.7 + mCol * 2.3)
        val warnPulse = if (sapWarning) (0.5f + 0.5f * kotlin.math.sin(now / 120.0 + phase)).toFloat() else 0f
        val wobble = if (sapWarning) kotlin.math.sin(now / 95.0 + phase).toFloat() * baseR * 0.035f else 0f
        val r = baseR * spreadScale * (1f + warnPulse * 0.055f)
        val drawCx = cx + wobble
        val drawCy = cy

        // Pulsing danger halo when spread is 1 non-popping shot away
        if (sapWarning) {
            mechanicPaint.style = android.graphics.Paint.Style.STROKE
            mechanicPaint.strokeWidth = r * (0.09f + 0.08f * warnPulse)
            mechanicPaint.color = 0xFFFFEA00.toInt()
            mechanicPaint.alpha = (115 + 125 * warnPulse).toInt().coerceIn(0, 255)
            canvas.drawCircle(drawCx, drawCy, r * (1.06f + 0.08f * warnPulse), mechanicPaint)
            mechanicPaint.alpha = 255
        }

        // Translucent amber honey glaze (bubble color underneath stays visible)
        mechanicPaint.style = android.graphics.Paint.Style.FILL
        mechanicPaint.color = 0x5EFFB300.toInt()
        canvas.drawCircle(drawCx, drawCy, r * 0.94f, mechanicPaint)

        // Organic thick honey rim
        mechanicPaint.style = android.graphics.Paint.Style.STROKE
        mechanicPaint.strokeWidth = r * 0.17f
        mechanicPaint.color = 0xFFD97706.toInt()
        canvas.drawCircle(drawCx, drawCy, r * 0.90f, mechanicPaint)
        mechanicPaint.strokeWidth = r * 0.08f
        mechanicPaint.color = 0xFFFFD54F.toInt()
        canvas.drawCircle(drawCx, drawCy, r * 0.87f, mechanicPaint)

        // Three gently bobbing hanging honey drips along the bottom edge
        mechanicPaint.style = android.graphics.Paint.Style.FILL
        val drip1 = (0.5f + 0.5f * kotlin.math.sin(now / 360.0 + phase)).toFloat()
        val drip2 = (0.5f + 0.5f * kotlin.math.sin(now / 290.0 + phase + 2.1)).toFloat()
        val drip3 = (0.5f + 0.5f * kotlin.math.sin(now / 410.0 + phase + 4.0)).toFloat()
        val dripOffsets = floatArrayOf(-0.46f, 0.02f, 0.44f)
        val dripLens = floatArrayOf(0.28f + 0.14f * drip1, 0.36f + 0.18f * drip2, 0.25f + 0.13f * drip3)
        val dripWidths = floatArrayOf(0.15f, 0.18f, 0.14f)
        for (i in 0..2) {
            val dx = drawCx + r * dripOffsets[i]
            val topY = drawCy + r * 0.62f
            val tipY = drawCy + r * (0.86f + dripLens[i])
            val dw = r * dripWidths[i]
            sapPath.reset()
            sapPath.moveTo(dx - dw, topY)
            sapPath.quadTo(dx - dw * 0.6f, tipY, dx, tipY)
            sapPath.quadTo(dx + dw * 0.6f, tipY, dx + dw, topY)
            sapPath.close()
            mechanicPaint.color = 0xFFE68A00.toInt()
            canvas.drawPath(sapPath, mechanicPaint)
            mechanicPaint.color = 0xFFFFD54F.toInt()
            canvas.drawCircle(dx, tipY - dw * 0.22f, dw * 0.62f, mechanicPaint)
            // Specular highlight dot on each drip
            mechanicPaint.color = 0xDDFFF9C4.toInt()
            canvas.drawCircle(dx - dw * 0.22f, tipY - dw * 0.34f, dw * 0.20f, mechanicPaint)
        }

        // Glossy curved top-left honey sheen
        arcRect.set(drawCx - r * 0.72f, drawCy - r * 0.72f, drawCx + r * 0.72f, drawCy + r * 0.72f)
        mechanicPaint.style = android.graphics.Paint.Style.STROKE
        mechanicPaint.strokeCap = android.graphics.Paint.Cap.ROUND
        mechanicPaint.strokeWidth = r * 0.14f
        mechanicPaint.color = 0xCCFFF8E1.toInt()
        canvas.drawArc(arcRect, 206f, 58f, false, mechanicPaint)
        mechanicPaint.style = android.graphics.Paint.Style.FILL
    }

    private fun drawSapSplatter(canvas: Canvas) {
        val t = (1f - sapClearMillis / SAP_CLEAR_DURATION_MS.toFloat()).coerceIn(0f, 1f)
        val cx = mX + mWidth / 2f
        val cy = mY + mHeight / 2f
        val baseR = minOf(mWidth, mHeight) * 0.46f
        val alpha = ((1f - t) * 255f).toInt().coerceIn(0, 255)
        mechanicPaint.style = android.graphics.Paint.Style.FILL
        // Expanding golden splash ring
        mechanicPaint.style = android.graphics.Paint.Style.STROKE
        mechanicPaint.strokeWidth = baseR * 0.14f * (1f - t)
        mechanicPaint.color = 0xFFFFCA28.toInt()
        mechanicPaint.alpha = (alpha * 0.8f).toInt()
        canvas.drawCircle(cx, cy, baseR * (0.7f + t * 0.9f), mechanicPaint)
        // Eight arcing honey droplets with gravity
        mechanicPaint.style = android.graphics.Paint.Style.FILL
        for (i in 0 until 8) {
            val angle = i * (Math.PI * 2.0 / 8.0) + (mRow + mCol) * 0.25
            val dist = baseR * (0.35f + t * (1.15f + (i % 2) * 0.28f))
            val gravity = baseR * t * t * 0.95f
            val px = cx + (kotlin.math.cos(angle) * dist).toFloat()
            val py = cy + (kotlin.math.sin(angle) * dist).toFloat() + gravity
            mechanicPaint.color = if (i % 2 == 0) 0xFFFFC107.toInt() else 0xFFFF8F00.toInt()
            mechanicPaint.alpha = alpha
            canvas.drawCircle(px, py, baseR * (0.17f * (1f - t * 0.65f)), mechanicPaint)
        }
        mechanicPaint.alpha = 255
    }

    private fun drawIceShell(canvas: Canvas) {
        val r = minOf(mWidth, mHeight) * 0.49f
        val cx = mX + mWidth / 2f
        val cy = mY + mHeight / 2f
        val now = android.os.SystemClock.uptimeMillis()
        val shimmer = (0.5f + 0.5f * kotlin.math.sin(now / 420.0 + mRow * 1.1 + mCol * 1.9)).toFloat()

        // Hexagonal frost silhouette so it immediately reads as crystalline ice (distinct from round honey!)
        icePath.reset()
        for (i in 0 until 6) {
            val ang = Math.toRadians((i * 60 - 30).toDouble())
            val px = cx + (kotlin.math.cos(ang) * r * 0.96f).toFloat()
            val py = cy + (kotlin.math.sin(ang) * r * 0.96f).toFloat()
            if (i == 0) icePath.moveTo(px, py) else icePath.lineTo(px, py)
        }
        icePath.close()

        // Translucent frost-cyan glass tint (keeps inner bubble color unmistakable)
        mechanicPaint.style = android.graphics.Paint.Style.FILL
        mechanicPaint.color = 0x52B3E5FC.toInt()
        canvas.drawPath(icePath, mechanicPaint)

        // Subtle inner diagonal crystal facets
        mechanicPaint.style = android.graphics.Paint.Style.STROKE
        mechanicPaint.strokeCap = android.graphics.Paint.Cap.ROUND
        mechanicPaint.strokeWidth = r * 0.08f
        mechanicPaint.color = 0xAAFFFFFF.toInt()
        canvas.drawLine(cx - r * 0.42f, cy - r * 0.12f, cx - r * 0.04f, cy - r * 0.54f, mechanicPaint)
        canvas.drawLine(cx + r * 0.08f, cy + r * 0.52f, cx + r * 0.46f, cy + r * 0.12f, mechanicPaint)

        // Crisp double hexagonal ice rim
        mechanicPaint.strokeWidth = r * 0.16f
        mechanicPaint.color = 0xFF0288D1.toInt()
        canvas.drawPath(icePath, mechanicPaint)
        mechanicPaint.strokeWidth = r * 0.08f
        mechanicPaint.color = 0xFFE1F5FE.toInt()
        canvas.drawPath(icePath, mechanicPaint)

        // Two gently twinkling frost glint sparkles
        mechanicPaint.style = android.graphics.Paint.Style.FILL
        mechanicPaint.color = android.graphics.Color.WHITE
        mechanicPaint.alpha = (150 + 105 * shimmer).toInt().coerceIn(0, 255)
        canvas.drawCircle(cx - r * 0.44f, cy - r * 0.36f, r * (0.09f + 0.04f * shimmer), mechanicPaint)
        mechanicPaint.alpha = (130 + 110 * (1f - shimmer)).toInt().coerceIn(0, 255)
        canvas.drawCircle(cx + r * 0.42f, cy + r * 0.30f, r * (0.07f + 0.03f * (1f - shimmer)), mechanicPaint)
        mechanicPaint.alpha = 255
    }

    private fun drawIceShatter(canvas: Canvas) {
        val t = (1f - iceShatterMillis / ICE_SHATTER_DURATION_MS.toFloat()).coerceIn(0f, 1f)
        val cx = mX + mWidth / 2f
        val cy = mY + mHeight / 2f
        val baseR = minOf(mWidth, mHeight) * 0.48f
        val alpha = ((1f - t) * 255f).toInt().coerceIn(0, 255)

        // Expanding crisp frost shockwave ring
        mechanicPaint.style = android.graphics.Paint.Style.STROKE
        mechanicPaint.strokeWidth = baseR * 0.12f * (1f - t)
        mechanicPaint.color = 0xFF81D4FA.toInt()
        mechanicPaint.alpha = (alpha * 0.85f).toInt()
        canvas.drawCircle(cx, cy, baseR * (0.65f + t * 1.05f), mechanicPaint)

        // Eight rotating diamond ice shards bursting outward with gravity
        mechanicPaint.style = android.graphics.Paint.Style.FILL
        for (i in 0 until 8) {
            val ang = i * (Math.PI * 2.0 / 8.0) + (mRow * 0.3 + mCol * 0.2)
            val dist = baseR * (0.30f + t * (1.28f + (i % 2) * 0.30f))
            val gravity = baseR * t * t * 0.85f
            val px = cx + (kotlin.math.cos(ang) * dist).toFloat()
            val py = cy + (kotlin.math.sin(ang) * dist).toFloat() + gravity
            val s = baseR * (0.20f * (1f - t * 0.55f))
            icePath.reset()
            icePath.moveTo(px, py - s)
            icePath.lineTo(px + s * 0.65f, py)
            icePath.lineTo(px, py + s)
            icePath.lineTo(px - s * 0.65f, py)
            icePath.close()
            mechanicPaint.color = if (i % 2 == 0) 0xFFE1F5FE.toInt() else 0xFF29B6F6.toInt()
            mechanicPaint.alpha = alpha
            canvas.drawPath(icePath, mechanicPaint)
        }
        mechanicPaint.alpha = 255
    }

    private fun drawPaintBadge(canvas: Canvas) {
        val r = minOf(mWidth, mHeight) * 0.49f
        val cx = mX + mWidth / 2f
        val cy = mY + mHeight / 2f
        val now = android.os.SystemClock.uptimeMillis()
        val pulse = (0.5f + 0.5f * kotlin.math.sin(now / 360.0 + mRow * 0.9 + mCol * 1.4)).toFloat()

        // Crisp white artist ring so Paint bubbles pop visually against any color
        mechanicPaint.style = android.graphics.Paint.Style.STROKE
        mechanicPaint.strokeWidth = r * (0.11f + 0.03f * pulse)
        mechanicPaint.color = android.graphics.Color.WHITE
        mechanicPaint.alpha = 225
        canvas.drawCircle(cx, cy, r * 0.87f, mechanicPaint)

        // Subtle outer ink ring colored with this bubble's paint
        mechanicPaint.strokeWidth = r * 0.07f
        mechanicPaint.color = mBubbleColor.aimingColor
        mechanicPaint.alpha = 210
        canvas.drawCircle(cx, cy, r * 0.97f, mechanicPaint)

        // 6 orbiting paint droplets signifying "splashes all 6 neighbors"
        val phase = (now / 1400.0) + mRow * 0.5 + mCol * 0.7
        mechanicPaint.style = android.graphics.Paint.Style.FILL
        for (i in 0 until 6) {
            val ang = phase + i * (Math.PI * 2.0 / 6.0)
            val dist = r * (0.86f + 0.08f * pulse)
            val dx = cx + (kotlin.math.cos(ang) * dist).toFloat()
            val dy = cy + (kotlin.math.sin(ang) * dist).toFloat()
            val dotR = r * (0.105f + 0.02f * pulse)
            mechanicPaint.color = android.graphics.Color.WHITE
            mechanicPaint.alpha = 240
            canvas.drawCircle(dx, dy, dotR * 1.25f, mechanicPaint)
            mechanicPaint.color = mBubbleColor.aimingColor
            mechanicPaint.alpha = 255
            canvas.drawCircle(dx, dy, dotR * 0.85f, mechanicPaint)
        }
        mechanicPaint.alpha = 255
    }

    private fun drawPaintWash(canvas: Canvas) {
        val t = (1f - paintReceiveMillis / PAINT_RECEIVE_DURATION_MS.toFloat()).coerceIn(0f, 1f)
        val cx = mX + mWidth / 2f
        val cy = mY + mHeight / 2f
        val r = minOf(mWidth, mHeight) * 0.50f
        val alpha = ((1f - t) * 200f).toInt().coerceIn(0, 255)
        mechanicPaint.style = android.graphics.Paint.Style.STROKE
        mechanicPaint.strokeWidth = r * 0.22f * (1f - t)
        mechanicPaint.color = paintReceiveColor
        mechanicPaint.alpha = alpha
        canvas.drawCircle(cx, cy, r * (0.55f + 0.60f * t), mechanicPaint)
        mechanicPaint.alpha = 255
    }

    private fun drawPaintBurst(canvas: Canvas) {
        val t = (1f - paintBurstMillis / PAINT_BURST_DURATION_MS.toFloat()).coerceIn(0f, 1f)
        val cx = mX + mWidth / 2f
        val cy = mY + mHeight / 2f
        val baseR = minOf(mWidth, mHeight) * 0.50f
        val alpha = ((1f - t) * 255f).toInt().coerceIn(0, 255)

        // Expanding paint splash ring
        mechanicPaint.style = android.graphics.Paint.Style.STROKE
        mechanicPaint.strokeWidth = baseR * 0.16f * (1f - t)
        mechanicPaint.color = paintBurstColor
        mechanicPaint.alpha = (alpha * 0.9f).toInt()
        canvas.drawCircle(cx, cy, baseR * (0.55f + t * 1.45f), mechanicPaint)

        // 6 bold paint globs flying outward toward all 6 hex neighbors
        mechanicPaint.style = android.graphics.Paint.Style.FILL
        for (i in 0 until 6) {
            val ang = i * (Math.PI * 2.0 / 6.0)
            val dist = baseR * (0.35f + t * 1.55f)
            val px = cx + (kotlin.math.cos(ang) * dist).toFloat()
            val py = cy + (kotlin.math.sin(ang) * dist).toFloat()
            val blobR = baseR * (0.24f * (1f - t * 0.5f))
            mechanicPaint.color = android.graphics.Color.WHITE
            mechanicPaint.alpha = (alpha * 0.8f).toInt()
            canvas.drawCircle(px, py, blobR * 1.18f, mechanicPaint)
            mechanicPaint.color = paintBurstColor
            mechanicPaint.alpha = alpha
            canvas.drawCircle(px, py, blobR, mechanicPaint)
        }
        mechanicPaint.alpha = 255
    }

    override fun onRemove() {
        hinted = false
        targetHighlighted = false
        bombTimer = -1
        isChameleon = false
        hasSap = false
        sapWarning = false
        sapSpreadMillis = 0L
        sapClearMillis = 0L
        sapHasSource = false
        hasIceShell = false
        iceShatterMillis = 0L
        hasPaintSplash = false
        paintBurstMillis = 0L
        paintReceiveMillis = 0L
    }

    override fun onUpdate(elapsedMillis: Long) {
        if (rippleMs > 0L) {
            rippleMs = (rippleMs - elapsedMillis).coerceAtLeast(0L)
        }
        if (sapSpreadMillis > 0L) {
            sapSpreadMillis = (sapSpreadMillis - elapsedMillis).coerceAtLeast(0L)
            if (sapSpreadMillis == 0L) sapHasSource = false
        }
        if (sapClearMillis > 0L) {
            sapClearMillis = (sapClearMillis - elapsedMillis).coerceAtLeast(0L)
        }
        if (iceShatterMillis > 0L) {
            iceShatterMillis = (iceShatterMillis - elapsedMillis).coerceAtLeast(0L)
        }
        if (paintBurstMillis > 0L) {
            paintBurstMillis = (paintBurstMillis - elapsedMillis).coerceAtLeast(0L)
        }
        if (paintReceiveMillis > 0L) {
            paintReceiveMillis = (paintReceiveMillis - elapsedMillis).coerceAtLeast(0L)
        }
        val ringPosition = motion.stepRing(elapsedMillis)
        if (ringPosition != null) {
            mX = ringPosition.first
            mY = ringPosition.second
            return
        }
        checkPopBubble(elapsedMillis)
        updatePosition(elapsedMillis)
        updateShape(elapsedMillis)
    }

    private fun checkPopBubble(elapsedTimeMillis: Long) {
        if (mPop) {
            mPopTotalTime += elapsedTimeMillis
            if (mPopTotalTime > BubbleResolution.popDelayMillis(mDepth)) {
                mExplosionParticleSystem.oneShot(
                    mX + mWidth / 2f,
                    mY + mHeight / 2f,
                    scaledExplosionParticles
                )
                mLightParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, 1)
                mScoreEffect.setSpriteBitmap(lastBubbleColor.scoreDrawableId)
                mScoreEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f)
                checkLockedBubble()
                mScaleSpeed = -2f / 1000f
                mAlphaSpeed = -500f / 1000f
                mGame.soundManager.playSound(MySoundEvent.BUBBLE_POP)
                mDepth = -1
                mPop = false
            }
        }
    }

    private fun updatePosition(elapsedTimeMillis: Long) {
        mY = motion.stepShift(mY, elapsedTimeMillis, mSpeedY)
    }

    private fun updateShape(elapsedTimeMillis: Long) {
        mScale += mScaleSpeed * elapsedTimeMillis
        mAlpha += mAlphaSpeed * elapsedTimeMillis
        if (mScale <= 0f) {
            setBubbleColor(BubbleColor.BLANK)
            mScaleSpeed = 0f
            mAlphaSpeed = 0f
            mScale = 1f
            mAlpha = 255f
        }
    }

    open fun popBubble() {
        if (mBubbleColor == BubbleColor.BLANK) {
            return
        }
        hinted = false
        bombTimer = -1
        isChameleon = false
        if (hasSap) {
            hasSap = false
            sapWarning = false
            sapClearMillis = SAP_CLEAR_DURATION_MS
        }
        if (hasIceShell) {
            hasIceShell = false
            iceShatterMillis = ICE_SHATTER_DURATION_MS
        }
        if (hasPaintSplash) {
            val splashColor = mBubbleColor
            hasPaintSplash = false
            paintBurstColor = splashColor.aimingColor
            paintBurstMillis = PAINT_BURST_DURATION_MS
            for (edge in mEdges) {
                if (edge != null &&
                    edge.mBubbleColor != BubbleColor.BLANK &&
                    !edge.hasPaintSplash &&
                    !edge.hasIceShell &&
                    !edge.hasSap &&
                    isPlayerColor(edge.mBubbleColor) &&
                    edge.mBubbleColor != splashColor
                ) {
                    edge.receivePaintSplash(splashColor)
                }
            }
        }
        lastBubbleColor = mBubbleColor
        mBubbleColor = BubbleColor.BLANK
        setCollisionTypeForColor(BubbleColor.BLANK)
        (mGame as? com.ravlal.monkeypop.game.MyGame)?.gameController?.recordMissionColorPop(lastBubbleColor)
        gameEvent(MyGameEvent.BUBBLE_POP)
        mPopTotalTime = 0L
        mPop = true
    }

    open fun popFloater() {
        if (mBubbleColor == BubbleColor.BLANK) {
            return
        }
        val poppedColor = mBubbleColor
        mFloaterEffect.setSpriteBitmap(poppedColor.drawableId)
        mFloaterEffect.activate(mX + mWidth / 2f, mY + mHeight / 2f)
        (mGame as? com.ravlal.monkeypop.game.MyGame)?.gameController?.recordMissionColorPop(poppedColor)
        gameEvent(MyGameEvent.BUBBLE_POP)
        // FloaterEffect is its own Sprite, so clear and deactivate this cell immediately.
        hinted = false
        targetHighlighted = false
        bombTimer = -1
        isChameleon = false
        if (hasSap) {
            hasSap = false
            sapWarning = false
            mExplosionParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, scaledExplosionParticles)
        }
        if (hasIceShell) {
            hasIceShell = false
            mExplosionParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, scaledExplosionParticles)
        }
        if (hasPaintSplash) {
            hasPaintSplash = false
            mExplosionParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, scaledExplosionParticles)
        }
        mPop = false
        mDepth = -1
        mScaleSpeed = 0f
        mAlphaSpeed = 0f
        mScale = 1f
        mAlpha = 255f
        setBubbleColor(BubbleColor.BLANK)
    }

    fun checkLockedBubble() {
        for (b in mEdges) {
            if (b is LockedBubble && b.mIsLocked) {
                b.popBubble()
            }
        }
    }

    fun checkObstacleBubble() {
        for (b in mEdges) {
            when (b) {
                is ObstacleBubble -> {
                    if (b.mIsObstacle) {
                        b.popBubble()
                        popBubble()
                    }
                }
                is LargeObstacleBubble -> {
                    if (b.mIsObstacle) {
                        b.popBubble()
                        popBubble()
                    }
                }
                is DummyBubble -> {
                    val targetBubble = b.mTargetBubble
                    if (targetBubble is LargeObstacleBubble && !mEdges.contains(targetBubble)) {
                        b.popBubble()
                        popBubble()
                    }
                }
            }
        }
    }

    open fun getCollidedBubble(collidableSprite: CollidableSprite): Bubble? {
        return if (collidableSprite.mY > mY + mHeight / 2f) {
            if (collidableSprite.mX > mX) mEdges[5] else mEdges[4]
        } else {
            if (collidableSprite.mX > mX) mEdges[3] else mEdges[2]
        }
    }

    fun shiftBubble(shiftDistance: Float) {
        if (!isActive || (mBubbleColor == BubbleColor.BLANK && !mPop && mScaleSpeed == 0f)) {
            mY += shiftDistance
            motion.clear()
            return
        }
        motion.applyShift(mY, shiftDistance)
    }

    val isShifting: Boolean
        get() = motion.isShifting

    fun finishPendingShift() {
        val (x, y) = motion.finishPending(mX, mY)
        mX = x
        mY = y
    }

    fun addHint() {
        hinted = mBubbleColor != BubbleColor.BLANK
    }

    fun setTargetHighlight(highlighted: Boolean) {
        targetHighlighted = highlighted && mBubbleColor != BubbleColor.BLANK
    }

    fun revealDecoy() {
        decoyRevealed = true
    }

    fun setBombTimer(turns: Int) {
        bombTimer = if (mBubbleColor != BubbleColor.BLANK && turns > 0) turns else -1
    }

    fun setChameleon(enabled: Boolean) {
        isChameleon = enabled && mBubbleColor != BubbleColor.BLANK
    }

    fun applySap(fromX: Float? = null, fromY: Float? = null, animate: Boolean = false) {
        if (mBubbleColor == BubbleColor.BLANK) return
        hasSap = true
        sapWarning = false
        if (animate) {
            sapSpreadMillis = SAP_SPREAD_DURATION_MS
            sapClearMillis = 0L
            if (fromX != null && fromY != null) {
                sapFromX = fromX
                sapFromY = fromY
                sapHasSource = true
            } else {
                sapHasSource = false
            }
            mLightParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, 1)
        } else {
            sapSpreadMillis = 0L
            sapHasSource = false
        }
    }

    fun clearSap(animate: Boolean = true) {
        if (!hasSap) return
        hasSap = false
        sapWarning = false
        sapSpreadMillis = 0L
        sapHasSource = false
        if (animate) {
            sapClearMillis = SAP_CLEAR_DURATION_MS
            mLightParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, 2)
            mGame.soundManager.playSound(MySoundEvent.BUBBLE_POP)
        }
    }

    fun setSapWarning(warning: Boolean) {
        sapWarning = warning && hasSap && mBubbleColor != BubbleColor.BLANK
    }

    fun applyIceShell() {
        if (mBubbleColor == BubbleColor.BLANK) return
        hasIceShell = true
        iceShatterMillis = 0L
    }

    fun crackIceShell(animate: Boolean = true) {
        if (!hasIceShell) return
        hasIceShell = false
        if (animate) {
            iceShatterMillis = ICE_SHATTER_DURATION_MS
            mLightParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, 2)
            mGame.soundManager.playSound(MySoundEvent.BUBBLE_POP)
        }
    }

    fun applyPaintSplash() {
        if (mBubbleColor == BubbleColor.BLANK || !isPlayerColor(mBubbleColor)) return
        hasPaintSplash = true
        paintBurstMillis = 0L
    }

    fun clearPaintSplash() {
        hasPaintSplash = false
    }

    private fun receivePaintSplash(newColor: BubbleColor) {
        if (mBubbleColor == BubbleColor.BLANK || !isPlayerColor(newColor)) return
        setBubbleColor(newColor)
        paintReceiveColor = newColor.aimingColor
        paintReceiveMillis = PAINT_RECEIVE_DURATION_MS
        rippleMs = RIPPLE_DURATION_MS
        mLightParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, 1)
    }

    fun tickBomb(): Boolean {
        if (bombTimer <= 0 || mBubbleColor == BubbleColor.BLANK) return false
        bombTimer -= 1
        if (bombTimer == 0) {
            bombTimer = -1
            mExplosionParticleSystem.oneShot(
                mX + mWidth / 2f,
                mY + mHeight / 2f,
                scaledExplosionParticles
            )
            mLightParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, 2)
            mGame.soundManager.playSound(MySoundEvent.BUBBLE_POP)
            return true
        }
        return false
    }

    fun shiftChameleon(palette: List<BubbleColor>) {
        if (!isChameleon || !isPlayerColor(mBubbleColor) || palette.size < 2) return
        val idx = palette.indexOf(mBubbleColor)
        val next = palette[(idx + 1) % palette.size]
        setBubbleColor(next)
        mLightParticleSystem.oneShot(mX + mWidth / 2f, mY + mHeight / 2f, 1)
    }

    private fun isPlayerColor(color: BubbleColor): Boolean = when (color) {
        BubbleColor.BLUE, BubbleColor.RED, BubbleColor.YELLOW,
        BubbleColor.GREEN, BubbleColor.PURPLE, BubbleColor.PINK -> true
        else -> false
    }

    internal fun restoreCheckpointCell(state: BubbleCheckpointCell) {
        require(state.color in BubbleColor.entries.indices)
        val expectedKind = when (this) {
            is com.ravlal.monkeypop.game.bubble.type.KeyPieceBubble -> 6
            is com.ravlal.monkeypop.game.bubble.type.LockedBubble -> 5
            is com.ravlal.monkeypop.game.bubble.type.ObstacleBubble -> 3
            is com.ravlal.monkeypop.game.bubble.type.LargeObstacleBubble -> 4
            is com.ravlal.monkeypop.game.bubble.type.LargeItemBubble -> 2
            is com.ravlal.monkeypop.game.bubble.type.ItemBubble -> 1
            is DummyBubble -> 7
            else -> 0
        }
        require(expectedKind == state.kind)
        setBubbleColor(BubbleColor.entries[state.color])
        mDiscover = state.discover
        decoyRevealed = state.decoyRevealed
        when (this) {
            is com.ravlal.monkeypop.game.bubble.type.KeyPieceBubble -> restoreCheckpoint(state.flags and 1 != 0)
            is com.ravlal.monkeypop.game.bubble.type.LockedBubble -> restoreCheckpoint(state.flags and 1 != 0)
            is com.ravlal.monkeypop.game.bubble.type.ObstacleBubble -> restoreCheckpoint(
                obstacle = state.flags and 1 != 0,
                destroyed = state.flags and 2 != 0
            )
            is com.ravlal.monkeypop.game.bubble.type.LargeObstacleBubble -> restoreCheckpoint(state.flags)
            is com.ravlal.monkeypop.game.bubble.type.LargeItemBubble -> restoreCheckpoint(state.flags)
            is com.ravlal.monkeypop.game.bubble.type.ItemBubble -> restoreCheckpoint(state.flags and 1 != 0)
            else -> {
                if (state.flags and SAP_CHECKPOINT_FLAG != 0) applySap(animate = false) else clearSap(animate = false)
                if (state.flags and ICE_CHECKPOINT_FLAG != 0) applyIceShell() else crackIceShell(animate = false)
                if (state.flags and PAINT_CHECKPOINT_FLAG != 0) applyPaintSplash() else clearPaintSplash()
                setChameleon(decodeChameleonCheckpointFlag(state.flags))
                setBombTimer(decodeBombTimerCheckpointFlag(state.flags))
            }
        }
    }

    internal fun checkpointCell(): BubbleCheckpointCell {
        val kind: Int
        val flags: Int
        when (this) {
            is com.ravlal.monkeypop.game.bubble.type.KeyPieceBubble -> { kind = 6; flags = (if (checkpointActive()) 1 else 0) or (if (gate) 2 else 0) }
            is com.ravlal.monkeypop.game.bubble.type.LockedBubble -> { kind = 5; flags = if (mIsLocked) 1 else 0 }
            is com.ravlal.monkeypop.game.bubble.type.ObstacleBubble -> {
                kind = 3
                flags = (if (mIsObstacle) 1 else 0) or (if (mIsGateDestroyed) 2 else 0)
            }
            is com.ravlal.monkeypop.game.bubble.type.LargeObstacleBubble -> { kind = 4; flags = checkpointFlags() }
            is com.ravlal.monkeypop.game.bubble.type.LargeItemBubble -> { kind = 2; flags = checkpointFlags() }
            is com.ravlal.monkeypop.game.bubble.type.ItemBubble -> { kind = 1; flags = if (checkpointIsItem()) 1 else 0 }
            is DummyBubble -> { kind = 7; flags = 0 }
            else -> {
                kind = 0
                flags = encodeNormalCheckpointFlags(
                    hasSap = hasSap,
                    hasIceShell = hasIceShell,
                    isChameleon = isChameleon,
                    bombTimer = bombTimer,
                    hasPaintSplash = hasPaintSplash
                )
            }
        }
        return BubbleCheckpointCell(kind, mBubbleColor.ordinal, flags, mDiscover, decoyRevealed)
    }

    fun removeHint() {
        hinted = false
    }

    internal fun resetPooledState() {
        setBubbleColor(BubbleColor.BLANK)
        mEdges.fill(null)
        mDiscover = false
        hinted = false
        targetHighlighted = false
        decoyRevealed = false
        clearSap(animate = false)
        crackIceShell(animate = false)
        clearPaintSplash()
        setBombTimer(-1)
        setChameleon(false)
    }

    companion object {
        private const val EXPLOSION_PARTICLES = 6
        private const val SAP_SPREAD_DURATION_MS = 380L
        private const val SAP_CLEAR_DURATION_MS = 420L
        private const val ICE_SHATTER_DURATION_MS = 420L
        private const val PAINT_BURST_DURATION_MS = 460L
        private const val PAINT_RECEIVE_DURATION_MS = 380L
        private const val RIPPLE_DURATION_MS = 120L
        private const val INTRO_DROP_MS = 220L
        private const val INTRO_STAGGER_MS = 12L
        internal const val SAP_CHECKPOINT_FLAG = 0x100
        internal const val ICE_CHECKPOINT_FLAG = 0x200
        internal const val CHAMELEON_CHECKPOINT_FLAG = 0x400
        internal const val PAINT_CHECKPOINT_FLAG = 0x800
        private const val BOMB_CHECKPOINT_SHIFT = 16
        private const val BOMB_CHECKPOINT_MASK = 0xFF
        private val colorAssistPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

        internal fun encodeNormalCheckpointFlags(
            hasSap: Boolean,
            hasIceShell: Boolean,
            isChameleon: Boolean,
            bombTimer: Int,
            hasPaintSplash: Boolean = false
        ): Int {
            val bombBits = if (bombTimer > 0) (bombTimer.coerceAtMost(BOMB_CHECKPOINT_MASK) shl BOMB_CHECKPOINT_SHIFT) else 0
            return (if (hasSap) SAP_CHECKPOINT_FLAG else 0) or
                (if (hasIceShell) ICE_CHECKPOINT_FLAG else 0) or
                (if (isChameleon) CHAMELEON_CHECKPOINT_FLAG else 0) or
                (if (hasPaintSplash) PAINT_CHECKPOINT_FLAG else 0) or
                bombBits
        }

        internal fun decodeChameleonCheckpointFlag(flags: Int): Boolean =
            flags and CHAMELEON_CHECKPOINT_FLAG != 0

        internal fun decodeBombTimerCheckpointFlag(flags: Int): Int {
            val saved = (flags ushr BOMB_CHECKPOINT_SHIFT) and BOMB_CHECKPOINT_MASK
            return if (saved > 0) saved else -1
        }
    }
}
