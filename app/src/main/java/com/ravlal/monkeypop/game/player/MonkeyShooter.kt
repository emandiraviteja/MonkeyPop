package com.ravlal.monkeypop.game.player

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.Drawable
import com.ravlal.ravlal_gameengine.entity.GameObject
import com.ravlal.ravlal_gameengine.event.GameEvent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated gameplay mascot powered by MonkeyPop's real brand artwork (`monkey_sit.webp` and
 * `home_monkey_catch.webp`). Instead of sitting still in one spot, the monkey dances, hops,
 * leans into aims, leaps when throwing, flip-spins on bubble swaps, cheers on combos/wins,
 * shivers with a sweat drop when moves run low, and slumps with a teardrop on game over.
 */
class MonkeyShooter(
    game: Game,
    private val bubbleSystem: BubbleSystem,
) : GameObject(game), Drawable {

    enum class Mood { IDLE, AIMING, CHEER, WORRIED, SAD }

    var mIsVisible: Boolean = true
    private var mLayer: Int = Layer.BACKGROUND_LAYER
    private val artist = MonkeyShooterArtist()

    // Cached subsampled artwork loaded via game engine
    private var idleBitmap: Bitmap? = null
    private var actionBitmap: Bitmap? = null

    // Core geometry
    private var spriteSize = 0f
    private var anchorX = 0f
    private var anchorY = 0f
    private var currentSide = -1f // -1f = left of ring, +1f = right of ring
    private var targetSide = -1f

    // Continuous motion & timing
    private var animTimeMs = 0L
    private var popStreakInShot = 0
    private var moodOverride: Mood? = null
    private var cheerRemainingMs = 0L

    // Action animations
    private var throwElapsedMs = -1L
    private var throwAngleDeg = -60f
    private var swapElapsedMs = -1L

    // Aim tracking (smoothed)
    private var headTiltDeg = 0f
    private var targetHeadTiltDeg = 0f
    private var aimDirX = 0.4f
    private var isAiming = false

    override fun getLayer(): Int = mLayer

    override fun isVisible(): Boolean = mIsVisible

    override fun onStart() {
        mIsVisible = true
        moodOverride = null
        cheerRemainingMs = 0L
        throwElapsedMs = -1L
        swapElapsedMs = -1L
        popStreakInShot = 0
        if (idleBitmap == null || idleBitmap?.isRecycled == true) {
            idleBitmap = mGame.getBitmap(R.drawable.monkey_sit, MAX_BITMAP_PX)
        }
        if (actionBitmap == null || actionBitmap?.isRecycled == true) {
            actionBitmap = mGame.getBitmap(R.drawable.home_monkey_catch, MAX_BITMAP_PX)
        }
        recomputeGeometry(snap = true)
    }

    override fun onRemove() {
        mIsVisible = false
    }

    fun triggerThrow(targetX: Float, targetY: Float) {
        val loadedY = (mGame.screenHeight * 0.80f) - (mGame.pixelFactor * 300f)
        val dx = targetX - bubbleSystem.launcherX
        val dy = targetY - loadedY
        val safeDy = dy.coerceAtMost(-mGame.pixelFactor * 120f)
        throwAngleDeg = (atan2(safeDy, dx) * (180.0 / PI)).toFloat().coerceIn(-160f, -20f)
        throwElapsedMs = 0L
        popStreakInShot = 0
    }

    fun triggerSwap() {
        swapElapsedMs = 0L
    }

    fun triggerCheer(durationMs: Long = CHEER_DURATION_MS) {
        if (moodOverride == Mood.SAD) return
        cheerRemainingMs = maxOf(cheerRemainingMs, durationMs)
    }

    override fun onGameEvent(gameEvent: GameEvent) {
        when (gameEvent as? MyGameEvent) {
            MyGameEvent.BOOSTER_SHOT -> {
                val tc = mGame.touchController
                triggerThrow(tc.mXUp, tc.mYUp)
            }
            MyGameEvent.BUBBLE_POP -> {
                popStreakInShot++
                if (popStreakInShot == STREAK_CHEER_THRESHOLD) {
                    triggerCheer(CHEER_DURATION_MS)
                }
            }
            MyGameEvent.EMIT_CONFETTI -> triggerCheer(1500L)
            MyGameEvent.GAME_WIN -> {
                moodOverride = Mood.CHEER
                cheerRemainingMs = Long.MAX_VALUE / 2L
            }
            MyGameEvent.GAME_OVER -> {
                moodOverride = Mood.SAD
                cheerRemainingMs = 0L
            }
            MyGameEvent.ADD_EXTRA_MOVE -> {
                moodOverride = null
                triggerCheer(1000L)
            }
            else -> Unit
        }
    }

    override fun onUpdate(elapsedMillis: Long) {
        val dt = elapsedMillis.coerceIn(0L, 64L)
        animTimeMs += dt

        recomputeGeometry(snap = false)

        if (throwElapsedMs >= 0L) {
            throwElapsedMs += dt
            if (throwElapsedMs >= THROW_DURATION_MS) throwElapsedMs = -1L
        }

        if (swapElapsedMs >= 0L) {
            swapElapsedMs += dt
            if (swapElapsedMs >= SWAP_DURATION_MS) swapElapsedMs = -1L
        }

        if (moodOverride == null && cheerRemainingMs > 0L) {
            cheerRemainingMs = (cheerRemainingMs - dt).coerceAtLeast(0L)
        }

        val tc = mGame.touchController
        val ringY = mGame.screenHeight * 0.80f
        val loadedY = ringY - (mGame.pixelFactor * 300f)
        if (tc.mTouching && moodOverride == null) {
            isAiming = true
            val rawAimDeg = (atan2((tc.mYDown - loadedY).coerceAtMost(-spriteSize * 0.25f), tc.mXDown - bubbleSystem.launcherX) * (180.0 / PI)).toFloat()
            targetHeadTiltDeg = ((rawAimDeg + 90f) * 0.22f).coerceIn(-16f, 16f)
            aimDirX = ((tc.mXDown - bubbleSystem.launcherX) / (mGame.screenWidth * 0.35f)).coerceIn(-1f, 1f)
        } else {
            isAiming = false
            targetHeadTiltDeg = 0f
            aimDirX = 0f
        }

        val lerp = (dt * 0.015f).coerceIn(0f, 1f)
        headTiltDeg += (targetHeadTiltDeg - headTiltDeg) * lerp
    }

    private fun recomputeGeometry(snap: Boolean) {
        val pf = mGame.pixelFactor
        val screenW = mGame.screenWidth.toFloat()
        val screenH = mGame.screenHeight.toFloat()
        if (screenW <= 0f || screenH <= 0f) return

        spriteSize = computeSpriteSize(pf, screenH)

        // Flip gracefully to right side when NextBubble flips left or near the left edge
        val nextDist = pf * 300f
        val nextFlipLeft = bubbleSystem.isMovingLauncher &&
            (bubbleSystem.launcherX + nextDist + pf * 150f > screenW)
        val desiredRight = nextFlipLeft || (bubbleSystem.launcherX < spriteSize * 1.45f)
        targetSide = if (desiredRight) 1f else -1f

        if (snap) {
            currentSide = targetSide
        } else {
            currentSide += (targetSide - currentSide) * 0.14f
            if (abs(currentSide - targetSide) < 0.01f) currentSide = targetSide
        }

        val ringCenterY = screenH * 0.80f
        val desiredX = bubbleSystem.launcherX + currentSide * (spriteSize * SIDE_OFFSET_FACTOR)
        val margin = spriteSize * 0.56f
        anchorX = desiredX.coerceIn(margin, (screenW - margin).coerceAtLeast(margin))
        anchorY = ringCenterY + spriteSize * FEET_Y_OFFSET_FACTOR
    }

    private fun resolveMood(): Mood {
        moodOverride?.let { return it }
        if (cheerRemainingMs > 0L) return Mood.CHEER
        if (isAiming) return Mood.AIMING
        val moves = (mGame.level as? MyLevel)?.mMove ?: 99
        if (moves in 1..5) return Mood.WORRIED
        return Mood.IDLE
    }

    override fun draw(canvas: Canvas) {
        if (!mIsVisible || spriteSize <= 0f) return
        val mood = resolveMood()
        val isThrowing = throwElapsedMs >= 0L
        val throwP = if (isThrowing) (throwElapsedMs / THROW_DURATION_MS.toFloat()).coerceIn(0f, 1f) else 0f
        val swapP = if (swapElapsedMs >= 0L) (swapElapsedMs / SWAP_DURATION_MS.toFloat()).coerceIn(0f, 1f) else -1f

        artist.draw(
            canvas = canvas,
            idleBitmap = idleBitmap,
            actionBitmap = actionBitmap,
            feetX = anchorX,
            feetY = anchorY,
            size = spriteSize,
            currentSide = currentSide,
            mood = mood,
            tSec = animTimeMs / 1000f,
            isThrowing = isThrowing,
            throwP = throwP,
            throwAngleDeg = throwAngleDeg,
            swapP = swapP,
            aimTiltDeg = headTiltDeg,
            aimDirX = aimDirX,
        )
    }

    internal companion object {
        const val MAX_BITMAP_PX = 360
        const val THROW_DURATION_MS = 320L
        const val SWAP_DURATION_MS = 300L
        const val CHEER_DURATION_MS = 1100L
        const val STREAK_CHEER_THRESHOLD = 4
        const val SIDE_OFFSET_FACTOR = 1.24f
        const val FEET_Y_OFFSET_FACTOR = 0.50f

        fun computeSpriteSize(pixelFactor: Float, screenHeight: Float): Float =
            minOf(pixelFactor * 740f, screenHeight * 0.165f).coerceAtLeast(64f)
    }
}

/**
 * Shared dynamic sprite animator for both live gameplay (`MonkeyShooter`) and Compose `@Preview`s
 * in `GameScreen.kt`. Combines real brand artwork (`monkey_sit.webp` + `home_monkey_catch.webp`)
 * with rhythmic dance hops, lateral swaying, throw leaps, spin-flips, mood tints, sparks, sweat
 * drops, and teardrops.
 */
internal class MonkeyShooterArtist {

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val effectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val drawMatrix = Matrix()
    private val tempRect = RectF()
    private val dropPath = Path()
    private val sparkAnglesDeg = floatArrayOf(-52f, -16f, 18f, -132f)
    private val sparkLenFactors = floatArrayOf(0.88f, 1.0f, 0.72f, 0.76f)
    private val starColors = intArrayOf(0xFFFFE042.toInt(), 0xFFFF9F2E.toInt(), 0xFFFFF6B3.toInt())

    private val worriedFilter = ColorMatrixColorFilter(
        ColorMatrix().apply { setSaturation(0.86f) },
    )
    private val sadFilter = ColorMatrixColorFilter(
        ColorMatrix().apply {
            setSaturation(0.50f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.86f, 0f, 0f, 0f, 0f,
                        0f, 0.88f, 0f, 0f, 2f,
                        0f, 0f, 0.96f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        },
    )

    private val colSparkYellow = 0xFFFFD819.toInt()
    private val colSparkOutline = 0xFFD48800.toInt()
    private val colSweatFill = 0xFF56CCF2.toInt()
    private val colSweatHighlight = 0xFFE6F9FF.toInt()
    private val colSweatOutline = 0xFF1F6E96.toInt()
    private val colSwoosh = 0xFFFFF1A8.toInt()

    fun draw(
        canvas: Canvas,
        idleBitmap: Bitmap?,
        actionBitmap: Bitmap?,
        feetX: Float,
        feetY: Float,
        size: Float,
        currentSide: Float = -1f,
        mood: MonkeyShooter.Mood = MonkeyShooter.Mood.IDLE,
        tSec: Float = 0f,
        isThrowing: Boolean = false,
        throwP: Float = 0f,
        throwAngleDeg: Float = -60f,
        swapP: Float = -1f,
        aimTiltDeg: Float = 0f,
        aimDirX: Float = 0f,
    ) {
        if (size <= 0f) return
        val facing = if (currentSide >= 0f) -1f else 1f // +1 faces right (when left of ring)

        // Choose pose dynamically based on gameplay state so the monkey never looks stuck in one pose
        val useActionPose = when {
            isThrowing && throwP >= 0.22f && throwP < 0.84f -> true
            swapP >= 0.22f && swapP <= 0.78f -> true
            mood == MonkeyShooter.Mood.AIMING -> true
            mood == MonkeyShooter.Mood.CHEER -> ((tSec * 3.6f).toInt() % 2 == 1)
            else -> false
        }
        val activeBitmap = (if (useActionPose) actionBitmap else idleBitmap)
            ?: idleBitmap ?: actionBitmap ?: return
        if (activeBitmap.isRecycled) return

        // Base motion values
        var offsetX = 0f
        var hopY = 0f
        var scaleX = 1f
        var scaleY: Float
        var rotDeg = 0f
        var flipFactor = 1f // negative mirrors horizontally
        var drawSparks = false
        var sparkAlpha = 255
        var drawSwoosh = false
        var swooshAlpha = 0
        var drawConfetti = false
        var drawSweat = false
        var drawTear = false

        val isSwapping = swapP in 0f..1f
        when {
            isThrowing -> {
                val rad = throwAngleDeg * (PI / 180.0)
                when {
                    throwP < 0.24f -> {
                        // Deep anticipation wind-up away from shot
                        val w = sin((throwP / 0.24f) * PI * 0.5).toFloat()
                        offsetX = -facing * size * 0.14f * w
                        hopY = size * 0.04f * w
                        scaleX = 1f + 0.14f * w
                        scaleY = 1f - 0.15f * w
                        rotDeg = -facing * 11f * w
                    }
                    throwP < 0.74f -> {
                        // Energetic leap toward shot direction!
                        val w = (throwP - 0.24f) / 0.50f
                        val s = sin(w * PI).toFloat()
                        offsetX = (cos(rad) * size * 0.24f * s).toFloat() + facing * size * 0.14f * s
                        hopY = -size * 0.36f * s
                        scaleX = 1f - 0.11f * s
                        scaleY = 1f + 0.14f * s
                        rotDeg = facing * 14f * s + (cos(rad) * 10f * s).toFloat()
                        drawSparks = true
                        sparkAlpha = (s * 255).toInt().coerceIn(0, 255)
                        drawSwoosh = true
                        swooshAlpha = (s * 200).toInt().coerceIn(0, 200)
                    }
                    else -> {
                        // Springy landing settle
                        val w = (throwP - 0.74f) / 0.26f
                        val settle = (1f - w) * sin(w * PI * 2f).toFloat()
                        scaleX = 1f + 0.08f * settle
                        scaleY = 1f - 0.08f * settle
                        rotDeg = facing * 5f * settle
                    }
                }
            }
            isSwapping -> {
                // Playful hop + full horizontal spin-flip juggle!
                val s = sin(swapP * PI).toFloat()
                hopY = -size * 0.32f * s
                offsetX = facing * size * 0.12f * s
                val rawFlip = cos(swapP * PI * 2.0).toFloat()
                flipFactor = if (abs(rawFlip) < 0.18f) (if (rawFlip >= 0f) 0.18f else -0.18f) else rawFlip
                scaleY = 1f + 0.10f * s
                rotDeg = facing * 12f * s
                drawSparks = s > 0.35f
                sparkAlpha = (s * 235).toInt().coerceIn(0, 235)
            }
            mood == MonkeyShooter.Mood.CHEER -> {
                // Joyful full-body dance party: high hopping + sweeping side-to-side boogie!
                val beat = tSec * 7.6f
                val bounce = abs(sin(beat))
                val sway = sin(beat * 0.5f)
                offsetX = sway * size * 0.18f
                hopY = -bounce * size * 0.28f
                scaleX = 1f + (0.45f - bounce) * 0.14f
                scaleY = 1f - (0.45f - bounce) * 0.14f
                rotDeg = sway * 13f
                drawSparks = true
                sparkAlpha = 255
                drawConfetti = true
            }
            mood == MonkeyShooter.Mood.AIMING -> {
                // Dynamic ready crouch leaning straight into the player's aim!
                val pulse = sin(tSec * 9.5f) * 0.02f
                offsetX = aimDirX * size * 0.12f
                hopY = -size * 0.04f + abs(sin(tSec * 5f)) * size * 0.02f
                scaleX = 1.04f + pulse
                scaleY = 0.96f - pulse
                rotDeg = aimTiltDeg
            }
            mood == MonkeyShooter.Mood.WORRIED -> {
                // Nervous fast shiver + tight bounce
                val shiver = sin(tSec * 24f)
                offsetX = shiver * size * 0.025f
                hopY = -abs(sin(tSec * 6.5f)) * size * 0.05f
                scaleX = 1.02f
                scaleY = 0.97f
                rotDeg = shiver * 4.5f
                drawSweat = true
            }
            mood == MonkeyShooter.Mood.SAD -> {
                // Defeated slump & slow sad sway
                val sway = sin(tSec * 1.8f)
                offsetX = sway * size * 0.02f
                hopY = size * 0.05f
                scaleX = 1.05f
                scaleY = 0.88f
                rotDeg = -facing * 11f + sway * 2f
                drawTear = true
            }
            else -> {
                // IDLE: lively jungle dance groove so the monkey is always full of life!
                val beat = tSec * 3.8f
                val hop = abs(sin(beat))
                val sway = sin(beat * 0.5f)
                offsetX = sway * size * 0.12f
                hopY = -hop * size * 0.085f
                scaleX = 1f + (0.4f - hop) * 0.075f
                scaleY = 1f - (0.4f - hop) * 0.075f
                rotDeg = sway * 6.5f
            }
        }

        // Dynamic soft ground shadow shrinks smoothly as monkey leaps upward
        val heightFactor = ((-hopY) / (size * 0.40f)).coerceIn(0f, 1f)
        val shadowAlpha = ((1f - heightFactor * 0.55f) * 0x48).toInt().coerceIn(10, 0x55)
        effectPaint.color = (shadowAlpha shl 24) or 0x1A2E07
        val shadowHalfW = size * (0.34f - heightFactor * 0.10f)
        val shadowHalfH = size * (0.068f - heightFactor * 0.022f)
        tempRect.set(
            feetX + offsetX - shadowHalfW,
            feetY - shadowHalfH * 0.4f,
            feetX + offsetX + shadowHalfW,
            feetY + shadowHalfH * 1.4f,
        )
        canvas.drawOval(tempRect, effectPaint)

        // Motion swoosh arc behind leaping monkey during Throw
        if (drawSwoosh && swooshAlpha > 0) {
            strokePaint.color = (swooshAlpha shl 24) or (colSwoosh and 0x00FFFFFF)
            strokePaint.strokeWidth = size * 0.055f
            tempRect.set(
                feetX + offsetX - size * 0.52f,
                feetY + hopY - size * 0.72f,
                feetX + offsetX + size * 0.52f,
                feetY - size * 0.08f,
            )
            val startAng = if (facing >= 0f) 115f else 15f
            canvas.drawArc(tempRect, startAng, 55f, false, strokePaint)
        }

        // Apply mood color tint cleanly (zero allocation)
        bitmapPaint.colorFilter = when (mood) {
            MonkeyShooter.Mood.WORRIED -> worriedFilter
            MonkeyShooter.Mood.SAD -> sadFilter
            else -> null
        }

        // Fit bitmap cleanly preserving aspect ratio, anchored at bottom-center (feetX, feetY)
        val bw = activeBitmap.width.toFloat().coerceAtLeast(1f)
        val bh = activeBitmap.height.toFloat().coerceAtLeast(1f)
        val fitScale = size / maxOf(bw, bh)
        val drawW = bw * fitScale
        val drawH = bh * fitScale
        val finalScaleX = facing * flipFactor * scaleX

        canvas.save()
        canvas.translate(feetX + offsetX, feetY + hopY)
        canvas.rotate(rotDeg)
        canvas.scale(finalScaleX, scaleY)

        drawMatrix.reset()
        drawMatrix.postScale(fitScale, fitScale)
        drawMatrix.postTranslate(-drawW * 0.5f, -drawH)
        canvas.drawBitmap(activeBitmap, drawMatrix, bitmapPaint)
        canvas.restore()

        // Expressive VFX overlays (unmirrored screen orientation)
        val headTopX = feetX + offsetX + sin(rotDeg * (PI / 180.0)).toFloat() * size * 0.45f
        val headTopY = feetY + hopY - size * 0.78f

        if (drawSparks && sparkAlpha > 0) {
            drawYellowSparks(
                canvas = canvas,
                ox = headTopX + facing * size * 0.34f,
                oy = headTopY + size * 0.05f,
                length = size * 0.16f,
                facing = facing,
                alpha = sparkAlpha,
            )
        }

        if (drawConfetti) {
            drawDanceSparkles(canvas, feetX + offsetX, headTopY + size * 0.20f, size, tSec)
        }

        if (drawSweat) {
            val dropCycle = (tSec * 1.4f) % 1f
            val dropY = headTopY + size * 0.06f + dropCycle * size * 0.22f
            val dropAlpha = ((1f - dropCycle * dropCycle) * 255).toInt().coerceIn(0, 255)
            drawDroplet(canvas, headTopX - facing * size * 0.28f, dropY, size * 0.068f, dropAlpha)
        }

        if (drawTear) {
            val tearCycle = (tSec * 0.9f) % 1f
            val tearY = headTopY + size * 0.28f + tearCycle * size * 0.26f
            val tearAlpha = ((1f - tearCycle * tearCycle) * 255).toInt().coerceIn(0, 255)
            drawDroplet(canvas, headTopX + facing * size * 0.15f, tearY, size * 0.060f, tearAlpha)
        }
    }

    private fun drawYellowSparks(
        canvas: Canvas,
        ox: Float,
        oy: Float,
        length: Float,
        facing: Float,
        alpha: Int,
    ) {
        for (i in 0..2) {
            val deg = if (facing >= 0f) sparkAnglesDeg[i] else 180f - sparkAnglesDeg[i]
            val rad = deg * (PI / 180.0)
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            val sx = ox + length * 0.18f * cosA
            val sy = oy + length * 0.18f * sinA
            val ex = ox + length * sparkLenFactors[i] * cosA
            val ey = oy + length * sparkLenFactors[i] * sinA

            strokePaint.color = (alpha shl 24) or (colSparkOutline and 0x00FFFFFF)
            strokePaint.strokeWidth = length * 0.26f
            canvas.drawLine(sx, sy, ex, ey, strokePaint)

            strokePaint.color = (alpha shl 24) or (colSparkYellow and 0x00FFFFFF)
            strokePaint.strokeWidth = length * 0.18f
            canvas.drawLine(sx, sy, ex, ey, strokePaint)
        }
    }

    private fun drawDanceSparkles(canvas: Canvas, cx: Float, cy: Float, size: Float, tSec: Float) {
        for (i in 0..4) {
            val phase = tSec * 3.2f + i * 1.25f
            val px = cx + cos(phase) * size * (0.46f + (i % 2) * 0.10f)
            val py = cy + sin(phase * 1.4f) * size * 0.24f - size * 0.14f
            val r = size * (0.028f + 0.014f * abs(sin(phase * 2.1f)))
            effectPaint.color = starColors[i % starColors.size]
            canvas.drawCircle(px, py, r, effectPaint)
        }
    }

    private fun drawDroplet(canvas: Canvas, cx: Float, cy: Float, r: Float, alpha: Int) {
        dropPath.reset()
        dropPath.moveTo(cx, cy - r * 1.45f)
        dropPath.cubicTo(cx + r * 0.95f, cy - r * 0.15f, cx + r, cy + r * 0.95f, cx, cy + r)
        dropPath.cubicTo(cx - r, cy + r * 0.95f, cx - r * 0.95f, cy - r * 0.15f, cx, cy - r * 1.45f)
        dropPath.close()

        effectPaint.color = (alpha shl 24) or (colSweatFill and 0x00FFFFFF)
        canvas.drawPath(dropPath, effectPaint)

        strokePaint.color = (alpha shl 24) or (colSweatOutline and 0x00FFFFFF)
        strokePaint.strokeWidth = (r * 0.22f).coerceAtLeast(1.5f)
        canvas.drawPath(dropPath, strokePaint)

        effectPaint.color = (alpha shl 24) or (colSweatHighlight and 0x00FFFFFF)
        canvas.drawCircle(cx - r * 0.28f, cy + r * 0.10f, r * 0.26f, effectPaint)
    }
}
