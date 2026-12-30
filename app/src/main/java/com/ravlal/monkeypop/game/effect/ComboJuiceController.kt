package com.ravlal.monkeypop.game.effect

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.animation.OvershootInterpolator
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.Layer
import com.ravlal.monkeypop.game.effect.ComboFeedbackRules.PraiseKind
import com.ravlal.monkeypop.services.haptics.GameHaptics
import com.ravlal.monkeypop.services.sound.MySoundManager
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.GameView
import com.ravlal.ravlal_gameengine.entity.Drawable
import com.ravlal.ravlal_gameengine.entity.GameObject
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.sin

/**
 * Coordinates Combo / Cascade Feedback ("Juice") using native 3D extruded WebP sprites:
 * 1. Floating score sprites (reuses existing bonus_score_* for 30, 3D digit WebPs for others)
 *    and sunburst praise callout WebPs (text_great, text_amazing, text_poptastic)
 * 2. Subtle micro screen-shake on big drops (5+) and Bomb/Fireball blasts
 * 3. Golden sparkle starburst on big combos / drops / blasts
 * 4. Staggered escalating pop sound cascade for falling bubbles
 * 5. Triggers monkey cheer bounce callback on big combos
 */
class ComboJuiceController(
    game: Game,
    private val gameView: GameView
) : GameObject(game), Drawable {

    private enum class PopupMode {
        BONUS_30_SPRITE,
        SCORE_DIGITS,
        PRAISE_SPRITE
    }

    private class PopupItem(
        var mode: PopupMode = PopupMode.SCORE_DIGITS,
        var scoreValue: Int = 0,
        var praiseKind: PraiseKind = PraiseKind.GREAT,
        var bonusVariant: Int = 0,
        var x: Float = 0f,
        var y: Float = 0f,
        var targetHeightPx: Float = 64f,
        var elapsedMs: Long = 0L,
        var durationMs: Long = SCORE_DURATION_MS,
        var riseSpeedPxPerMs: Float = 0.08f,
        var active: Boolean = false
    )

    private val density: Float = game.gameActivity.resources.displayMetrics.density.coerceAtLeast(1f)
    private val scaleOvershoot = OvershootInterpolator(2.1f)
    private val popupsLock = Any()
    private val popups = Array(MAX_POPUPS) { PopupItem() }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val dstRect = RectF()
    private var bonusVariantCursor = 0

    // Cached 3D sprite assets loaded via game engine bitmap cache
    private val bonus30Bitmaps = arrayOfNulls<Bitmap>(4)
    private val digitBitmaps = arrayOfNulls<Bitmap>(10)
    private var plusBitmap: Bitmap? = null
    private var greatBitmap: Bitmap? = null
    private var amazingBitmap: Bitmap? = null
    private var poptasticBitmap: Bitmap? = null

    private val sparklePoolSize: Int =
        com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(48, game)
    private val sparkleBurst: ParticleSystem = ParticleSystem(game, R.drawable.sparkle, sparklePoolSize)
        .setDurationPerParticle(520)
        .setSpeedAngle(-1800f, 1800f)
        .setAccelerationY(1.2f)
        .setInitialRotation(0, 360)
        .setRotationSpeed(-720f, 720f)
        .setAlpha(255f, 0f, 160)
        .setScale(1.8f, 0.2f, 140)
        .setLayer(Layer.EFFECT_LAYER)

    // Screen-shake state (updated on game loop, applied to gameView on main thread)
    private val shakeLock = Any()
    private var shakeIntensityPx = 0f
    private var shakeDurationMs = 0L
    private var shakeElapsedMs = 0L
    private var shakeWasApplied = false
    private var lastFireShakeAtMs = 0L
    private var lastFirePopupAtMs = 0L
    private var pendingFireCount = 0

    // Staggered escalating cascade sound queue for dropped bubbles
    private val pendingCascadeSounds = AtomicInteger(0)
    private var cascadeSoundTimerMs = 0L

    var onBigComboCheer: (() -> Unit)? = null

    override fun getLayer(): Int = Layer.TEXT_LAYER

    override fun isVisible(): Boolean = true

    private fun isReducedMotion(): Boolean =
        com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.shouldReduceMotion(mGame)

    private fun ensureBitmapsLoaded() {
        val bonusIds = intArrayOf(
            R.drawable.bonus_score_yellow,
            R.drawable.bonus_score_green,
            R.drawable.bonus_score_red,
            R.drawable.bonus_score_blue
        )
        for (i in bonusIds.indices) {
            if (bonus30Bitmaps[i]?.isRecycled != false) {
                bonus30Bitmaps[i] = mGame.getBitmap(bonusIds[i], SCORE_SPRITE_MAX_PX)
            }
        }
        val digitIds = intArrayOf(
            R.drawable.score_d_0,
            R.drawable.score_d_1,
            R.drawable.score_d_2,
            R.drawable.score_d_3,
            R.drawable.score_d_4,
            R.drawable.score_d_5,
            R.drawable.score_d_6,
            R.drawable.score_d_7,
            R.drawable.score_d_8,
            R.drawable.score_d_9
        )
        for (i in digitIds.indices) {
            if (digitBitmaps[i]?.isRecycled != false) {
                digitBitmaps[i] = mGame.getBitmap(digitIds[i], DIGIT_SPRITE_MAX_PX)
            }
        }
        if (plusBitmap?.isRecycled != false) {
            plusBitmap = mGame.getBitmap(R.drawable.score_d_plus, DIGIT_SPRITE_MAX_PX)
        }
        if (greatBitmap?.isRecycled != false) {
            greatBitmap = mGame.getBitmap(R.drawable.text_great, PRAISE_SPRITE_MAX_PX)
        }
        if (amazingBitmap?.isRecycled != false) {
            amazingBitmap = mGame.getBitmap(R.drawable.text_amazing, PRAISE_SPRITE_MAX_PX)
        }
        if (poptasticBitmap?.isRecycled != false) {
            poptasticBitmap = mGame.getBitmap(R.drawable.text_poptastic, PRAISE_SPRITE_MAX_PX)
        }
    }

    override fun onStart() {
        ensureBitmapsLoaded()
        sparkleBurst.addToGame()
        resetShake()
    }

    override fun onRemove() {
        sparkleBurst.removeFromGame()
        synchronized(popupsLock) {
            popups.forEach { it.active = false }
        }
        pendingCascadeSounds.set(0)
        resetShake()
    }

    /** Called when a player shot matches and pops a cluster of bubbles. */
    fun onClusterPopped(count: Int, centerX: Float, centerY: Float) {
        if (count < ComboFeedbackRules.MIN_FLOAT_SCORE_CLUSTER) return
        val safeX = clampPopupX(centerX)
        val safeY = clampPopupY(centerY)
        spawnScorePopup(
            points = ComboFeedbackRules.scorePoints(count),
            x = safeX,
            y = safeY,
            heightDp = if (count >= ComboFeedbackRules.BIG_COMBO_THRESHOLD) 44f else 38f
        )
        GameHaptics.pop(mGame.gameActivity)
        val praise = ComboFeedbackRules.praiseForCluster(count)
        if (praise != null) {
            spawnPraisePopup(
                kind = praise,
                x = safeX,
                y = clampPopupY(safeY - (48f * density)),
                heightDp = praiseHeightDp(praise)
            )
            emitSparkleBurst(safeX, safeY, count)
            onBigComboCheer?.invoke()
        }
    }

    /** Called when disconnected bubbles fall after a pop/blast. */
    fun onBubblesDropped(dropCount: Int, centerX: Float, centerY: Float) {
        if (dropCount <= 0) return
        val sounds = ComboFeedbackRules.cascadeSoundCount(dropCount)
        if (sounds > 0) {
            pendingCascadeSounds.addAndGet(sounds)
            cascadeSoundTimerMs = 0L
        }
        if (dropCount >= ComboFeedbackRules.MIN_FLOAT_SCORE_CLUSTER) {
            val safeX = clampPopupX(centerX)
            val safeY = clampPopupY(centerY)
            spawnScorePopup(
                points = ComboFeedbackRules.scorePoints(dropCount),
                x = safeX,
                y = safeY,
                heightDp = if (dropCount >= ComboFeedbackRules.BIG_DROP_SHAKE_THRESHOLD) 46f else 38f
            )
            ComboFeedbackRules.praiseForDrop(dropCount)?.let { praise ->
                spawnPraisePopup(
                    kind = praise,
                    x = safeX,
                    y = clampPopupY(safeY - (50f * density)),
                    heightDp = praiseHeightDp(praise)
                )
            }
        }
        ComboFeedbackRules.shakeSpecForDrop(dropCount)?.let {
            triggerShake(it)
            GameHaptics.strong(mGame.gameActivity)
        }
        if (ComboFeedbackRules.isBigCombo(dropCount)) {
            emitSparkleBurst(centerX, centerY, dropCount)
            onBigComboCheer?.invoke()
        }
    }

    /** Called when a Bomb booster detonates. */
    fun onBombBlast(blastCount: Int, centerX: Float, centerY: Float) {
        triggerShake(ComboFeedbackRules.shakeSpecForBomb())
        GameHaptics.strong(mGame.gameActivity)
        emitSparkleBurst(centerX, centerY, maxOf(blastCount, 8))
        if (blastCount > 0) {
            val safeX = clampPopupX(centerX)
            val safeY = clampPopupY(centerY)
            spawnScorePopup(
                points = ComboFeedbackRules.scorePoints(blastCount),
                x = safeX,
                y = safeY,
                heightDp = 46f
            )
            ComboFeedbackRules.praiseForCluster(blastCount)?.let { praise ->
                spawnPraisePopup(
                    kind = praise,
                    x = safeX,
                    y = clampPopupY(safeY - (52f * density)),
                    heightDp = praiseHeightDp(praise)
                )
            }
            if (ComboFeedbackRules.isBigCombo(blastCount)) {
                onBigComboCheer?.invoke()
            }
        }
    }

    /** Called when a piercing Fireball pops bubbles along its path. */
    fun onFirePop(x: Float, y: Float) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastFireShakeAtMs >= FIRE_SHAKE_COOLDOWN_MS) {
            lastFireShakeAtMs = now
            triggerShake(ComboFeedbackRules.shakeSpecForFire())
            GameHaptics.pop(mGame.gameActivity)
        }
        pendingFireCount++
        if (now - lastFirePopupAtMs >= FIRE_POPUP_INTERVAL_MS && pendingFireCount >= 2) {
            lastFirePopupAtMs = now
            val burst = pendingFireCount
            pendingFireCount = 0
            spawnScorePopup(
                points = ComboFeedbackRules.scorePoints(burst),
                x = clampPopupX(x),
                y = clampPopupY(y),
                heightDp = 36f
            )
        }
    }

    /** Reset pitch climb and transient fire burst counter at shot start. */
    fun onNewShot() {
        pendingFireCount = 0
        (mGame.soundManager as? MySoundManager)?.resetPopPitch()
    }

    private fun praiseHeightDp(kind: PraiseKind): Float = when (kind) {
        PraiseKind.GREAT -> 68f
        PraiseKind.AMAZING -> 74f
        PraiseKind.POPTASTIC -> 78f
    }

    fun triggerShake(spec: ComboFeedbackRules.ShakeSpec) {
        if (isReducedMotion()) return
        val px = spec.intensityDp * density
        synchronized(shakeLock) {
            val currentRemaining = if (shakeDurationMs > 0L) {
                (1f - shakeElapsedMs.toFloat() / shakeDurationMs).coerceIn(0f, 1f) * shakeIntensityPx
            } else 0f
            if (px >= currentRemaining) {
                shakeIntensityPx = px
                shakeDurationMs = spec.durationMs.coerceAtLeast(1L)
                shakeElapsedMs = 0L
            }
        }
    }

    private fun emitSparkleBurst(x: Float, y: Float, count: Int) {
        if (isReducedMotion()) return
        val particles = com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(
            (count * 2).coerceIn(10, 24),
            mGame
        ).coerceAtMost(sparklePoolSize)
        sparkleBurst.oneShot(x, y, particles)
    }

    private fun nextPopupSlot(): PopupItem {
        return popups.firstOrNull { !it.active }
            ?: popups.maxByOrNull { it.elapsedMs }
            ?: popups[0]
    }

    private fun spawnScorePopup(points: Int, x: Float, y: Float, heightDp: Float) {
        synchronized(popupsLock) {
            val target = nextPopupSlot()
            // Reuse the app's existing 30 bonus sprite directly when score is 30.
            if (points == 30) {
                target.mode = PopupMode.BONUS_30_SPRITE
                target.bonusVariant = bonusVariantCursor % bonus30Bitmaps.size
                bonusVariantCursor++
            } else {
                target.mode = PopupMode.SCORE_DIGITS
            }
            target.scoreValue = points
            target.x = x
            target.y = y
            target.targetHeightPx = heightDp * density
            target.elapsedMs = 0L
            target.durationMs = SCORE_DURATION_MS
            target.riseSpeedPxPerMs = (54f * density) / SCORE_DURATION_MS.toFloat()
            target.active = true
        }
    }

    private fun spawnPraisePopup(kind: PraiseKind, x: Float, y: Float, heightDp: Float) {
        synchronized(popupsLock) {
            val target = nextPopupSlot()
            target.mode = PopupMode.PRAISE_SPRITE
            target.praiseKind = kind
            target.x = x
            target.y = y
            target.targetHeightPx = heightDp * density
            target.elapsedMs = 0L
            target.durationMs = PRAISE_DURATION_MS
            target.riseSpeedPxPerMs = (38f * density) / PRAISE_DURATION_MS.toFloat()
            target.active = true
        }
    }

    private fun clampPopupX(x: Float): Float {
        val pad = 74f * density
        val max = (mGame.screenWidth - pad).coerceAtLeast(pad)
        return x.coerceIn(pad, max)
    }

    private fun clampPopupY(y: Float): Float {
        val min = 78f * density
        val max = (mGame.screenHeight * 0.72f).coerceAtLeast(min)
        return y.coerceIn(min, max)
    }

    override fun onUpdate(elapsedMillis: Long) {
        val dt = elapsedMillis.coerceIn(0L, 64L)

        // 1. Update floating sprite popups
        synchronized(popupsLock) {
            for (item in popups) {
                if (!item.active) continue
                item.elapsedMs += dt
                if (item.elapsedMs >= item.durationMs) {
                    item.active = false
                } else {
                    item.y -= item.riseSpeedPxPerMs * dt
                }
            }
        }

        // 2. Drain staggered ascending pop sounds for falling bubbles
        if (pendingCascadeSounds.get() > 0) {
            cascadeSoundTimerMs -= dt
            if (cascadeSoundTimerMs <= 0L) {
                val left = pendingCascadeSounds.decrementAndGet()
                if (left >= 0) {
                    (mGame.soundManager as? MySoundManager)?.playEscalatingPop(volume = 0.85f)
                    cascadeSoundTimerMs = ComboFeedbackRules.CASCADE_SOUND_INTERVAL_MS
                } else {
                    pendingCascadeSounds.set(0)
                }
            }
        }

        // 3. Update micro screen-shake
        var applyOffset = false
        var offsetX = 0f
        var offsetY = 0f
        var shouldReset = false
        synchronized(shakeLock) {
            if (shakeDurationMs > 0L) {
                shakeElapsedMs += dt
                if (shakeElapsedMs >= shakeDurationMs) {
                    shakeDurationMs = 0L
                    shakeElapsedMs = 0L
                    shakeIntensityPx = 0f
                    if (shakeWasApplied) {
                        shakeWasApplied = false
                        shouldReset = true
                    }
                } else {
                    val progress = shakeElapsedMs.toFloat() / shakeDurationMs.toFloat()
                    val decay = (1f - progress) * (1f - progress)
                    val amp = shakeIntensityPx * decay
                    val phase = shakeElapsedMs * SHAKE_FREQ_RAD_PER_MS
                    offsetX = sin(phase) * amp
                    offsetY = sin(phase * 1.37f + (PI * 0.35).toFloat()) * amp * 0.72f
                    shakeWasApplied = true
                    applyOffset = true
                }
            }
        }
        if (applyOffset) {
            val tx = offsetX
            val ty = offsetY
            gameView.post {
                gameView.translationX = tx
                gameView.translationY = ty
            }
        } else if (shouldReset) {
            gameView.post {
                gameView.translationX = 0f
                gameView.translationY = 0f
            }
        }
    }

    private fun resetShake() {
        synchronized(shakeLock) {
            shakeDurationMs = 0L
            shakeElapsedMs = 0L
            shakeIntensityPx = 0f
            shakeWasApplied = false
        }
        gameView.post {
            gameView.translationX = 0f
            gameView.translationY = 0f
        }
    }

    override fun draw(canvas: Canvas) {
        synchronized(popupsLock) {
            for (item in popups) {
                if (!item.active) continue
                val t = (item.elapsedMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                val scale = if (t < SCALE_IN_FRACTION) {
                    scaleOvershoot.getInterpolation(t / SCALE_IN_FRACTION).coerceAtLeast(0.1f)
                } else {
                    1.0f + (t - SCALE_IN_FRACTION) * 0.08f
                }
                val alpha = if (t > FADE_START_FRACTION) {
                    val fadeT = (t - FADE_START_FRACTION) / (1f - FADE_START_FRACTION)
                    ((1f - fadeT) * 255f).toInt().coerceIn(0, 255)
                } else {
                    255
                }
                if (alpha <= 0) continue
                bitmapPaint.alpha = alpha

                when (item.mode) {
                    PopupMode.BONUS_30_SPRITE -> {
                        val bmp = bonus30Bitmaps[item.bonusVariant] ?: continue
                        if (!bmp.isRecycled) drawCenteredBitmap(canvas, bmp, item.x, item.y, item.targetHeightPx * 1.45f * scale)
                    }
                    PopupMode.PRAISE_SPRITE -> {
                        val bmp = when (item.praiseKind) {
                            PraiseKind.GREAT -> greatBitmap
                            PraiseKind.AMAZING -> amazingBitmap
                            PraiseKind.POPTASTIC -> poptasticBitmap
                        } ?: continue
                        if (!bmp.isRecycled) {
                            val maxWidth = mGame.screenWidth * 0.62f * scale
                            drawCenteredBitmap(
                                canvas = canvas,
                                bitmap = bmp,
                                cx = item.x,
                                cy = item.y,
                                drawHeight = item.targetHeightPx * scale,
                                maxWidth = maxWidth
                            )
                        }
                    }
                    PopupMode.SCORE_DIGITS -> {
                        drawScoreDigits(canvas, item.scoreValue, item.x, item.y, item.targetHeightPx * scale)
                    }
                }
            }
        }
    }

    private fun drawCenteredBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        cx: Float,
        cy: Float,
        drawHeight: Float,
        maxWidth: Float = Float.POSITIVE_INFINITY
    ) {
        if (bitmap.height <= 0 || bitmap.width <= 0) return
        val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
        var h = drawHeight
        var w = h * aspect
        if (w > maxWidth) {
            val k = maxWidth / w
            w *= k
            h *= k
        }
        dstRect.set(cx - w * 0.5f, cy - h * 0.5f, cx + w * 0.5f, cy + h * 0.5f)
        canvas.drawBitmap(bitmap, null, dstRect, bitmapPaint)
    }

    private fun drawScoreDigits(
        canvas: Canvas,
        value: Int,
        cx: Float,
        cy: Float,
        glyphHeight: Float
    ) {
        val text = value.coerceAtLeast(0).toString()
        val plus = plusBitmap
        val stepOverlap = glyphHeight * 0.14f
        var totalWidth = 0f

        val glyphs = ArrayList<Bitmap>(text.length + 1)
        if (plus != null && !plus.isRecycled) glyphs.add(plus)
        for (ch in text) {
            val d = ch - '0'
            val bmp = if (d in 0..9) digitBitmaps[d] else null
            if (bmp != null && !bmp.isRecycled) glyphs.add(bmp)
        }
        if (glyphs.isEmpty()) return

        for (i in glyphs.indices) {
            val bmp = glyphs[i]
            val h = if (i == 0 && bmp === plus) glyphHeight * 0.78f else glyphHeight
            val w = h * (bmp.width.toFloat() / bmp.height.toFloat())
            totalWidth += w
            if (i < glyphs.lastIndex) totalWidth -= stepOverlap
        }

        var cursorX = cx - totalWidth * 0.5f
        for (i in glyphs.indices) {
            val bmp = glyphs[i]
            val isPlus = (i == 0 && bmp === plus)
            val h = if (isPlus) glyphHeight * 0.78f else glyphHeight
            val w = h * (bmp.width.toFloat() / bmp.height.toFloat())
            val yShift = if (isPlus) glyphHeight * 0.04f else 0f
            dstRect.set(cursorX, cy - h * 0.5f + yShift, cursorX + w, cy + h * 0.5f + yShift)
            canvas.drawBitmap(bmp, null, dstRect, bitmapPaint)
            cursorX += w - stepOverlap
        }
    }

    companion object {
        private const val MAX_POPUPS = 12
        private const val SCORE_SPRITE_MAX_PX = 200
        private const val DIGIT_SPRITE_MAX_PX = 160
        private const val PRAISE_SPRITE_MAX_PX = 512
        private const val SCORE_DURATION_MS = 860L
        private const val PRAISE_DURATION_MS = 1200L
        private const val SCALE_IN_FRACTION = 0.24f
        private const val FADE_START_FRACTION = 0.58f
        private const val SHAKE_FREQ_RAD_PER_MS = 0.068f
        private const val FIRE_SHAKE_COOLDOWN_MS = 140L
        private const val FIRE_POPUP_INTERVAL_MS = 180L
    }
}
