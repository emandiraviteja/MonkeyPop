package com.ravlal.monkeypop.ui.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.ImageView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.ui.theme.DialogScrim
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

val LocalGameHapticsEnabled = compositionLocalOf { false }
val LocalReduceMotionEnabled = compositionLocalOf { false }

/**
 * Staggered spring overshoot entrance matching (and smoothing) UIEffect.createPopUpEffect.
 */
fun Modifier.popInEntrance(
    delayIndex: Int = 0,
    initialDelayMs: Long = 0L,
    stepDelayMs: Long = 70L,
    initialScale: Float = 0.25f
): Modifier = composed {
    if (LocalReduceMotionEnabled.current) return@composed this
    if (androidx.compose.ui.platform.LocalInspectionMode.current) {
        return@composed this
    }
    val scale = remember { Animatable(initialScale) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val totalDelay = initialDelayMs + delayIndex * stepDelayMs
        if (totalDelay > 0L) delay(totalDelay)
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
        }
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        this.alpha = alpha.value
    }
}

/**
 * Tactile game button using a drawable image with spring bounce, optional idle pulse, and haptics.
 */
@Composable
fun BounceImageButton(
    @DrawableRes drawableRes: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enablePulse: Boolean = false,
    contentScale: ContentScale = ContentScale.Fit,
    enabled: Boolean = true,
    maxSizePx: Int = 300
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val reduceMotion = LocalReduceMotionEnabled.current

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btnPressScale"
    )

    val pulseScaleX: Float
    val pulseScaleY: Float
    if (enablePulse && enabled && !reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "btnPulse")
        val sx by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "btnPulseX"
        )
        val sy by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "btnPulseY"
        )
        pulseScaleX = sx
        pulseScaleY = sy
    } else {
        pulseScaleX = 1f
        pulseScaleY = 1f
    }

    SampledImage(
        drawableRes = drawableRes,
        contentDescription = contentDescription,
        contentScale = contentScale,
        maxWidthPx = maxSizePx,
        maxHeightPx = maxSizePx,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = pressScale * pulseScaleX
                scaleY = pressScale * pulseScaleY
                alpha = if (enabled) 1f else 0.55f
            }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    )
}

/**
 * Tactile animated GIF button with spring press bounce and haptics.
 * Uses [AnimatedImageDrawable] on API 28+ and [Movie] fallback on API 24–27.
 */
@Composable
fun BounceGifButton(
    @DrawableRes gifRes: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalGameHapticsEnabled.current

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "gifBtnPressScale"
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (enabled) 1f else 0.55f
            }
            .semantics {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        if (androidx.compose.ui.platform.LocalInspectionMode.current) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            @Suppress("ResourceType")
            val previewBitmap = remember(gifRes) {
                runCatching {
                    val bytes = ctx.resources.openRawResource(gifRes).use { it.readBytes() }
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }.getOrNull()
            }
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        try {
                            val source = ImageDecoder.createSource(ctx.resources, gifRes)
                            val drawable = ImageDecoder.decodeDrawable(source)
                            setImageDrawable(drawable)
                            if (drawable is AnimatedImageDrawable) {
                                drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                                drawable.start()
                            }
                        } catch (error: Exception) {
                            com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                                "gif_decode_failed",
                                error,
                                mapOf("res_id" to gifRes.toString(), "api" to Build.VERSION.SDK_INT.toString())
                            )
                        }
                    }
                },
                onRelease = { view ->
                    (view.drawable as? AnimatedImageDrawable)?.stop()
                }
            )
        } else {
            @Suppress("DEPRECATION")
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    object : View(ctx) {
                        @Suppress("ResourceType")
                        private val movie: Movie? = try {
                            ctx.resources.openRawResource(gifRes).use { Movie.decodeStream(it) }
                        } catch (error: Exception) {
                            com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                                "gif_decode_failed",
                                error,
                                mapOf("res_id" to gifRes.toString(), "api" to Build.VERSION.SDK_INT.toString())
                            )
                            null
                        }
                        private var movieStart = 0L

                        init {
                            setLayerType(LAYER_TYPE_SOFTWARE, null)
                            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                        }

                        override fun onDraw(canvas: android.graphics.Canvas) {
                            val m = movie ?: return
                            val duration = m.duration().takeIf { it > 0 } ?: 1000
                            val now = SystemClock.uptimeMillis()
                            if (movieStart == 0L) movieStart = now
                            m.setTime(((now - movieStart) % duration).toInt())
                            val mw = m.width().takeIf { it > 0 } ?: return
                            val mh = m.height().takeIf { it > 0 } ?: return
                            val scale = minOf(width.toFloat() / mw, height.toFloat() / mh)
                            val dx = (width - mw * scale) / 2f
                            val dy = (height - mh * scale) / 2f
                            canvas.save()
                            canvas.translate(dx, dy)
                            canvas.scale(scale, scale)
                            m.draw(canvas, 0f, 0f)
                            canvas.restore()
                            postInvalidateOnAnimation()
                        }
                    }
                }
            )
        }
    }
}

/**
 * Shared animated in-app modal overlay matching the game's pop-in/out feel and scrim behavior.
 */
@Composable
fun GameDialogOverlay(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    dismissOnScrimClick: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    BackHandler(enabled = visible) {
        onDismissRequest()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 180)),
        exit = fadeOut(animationSpec = tween(durationMillis = 150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DialogScrim)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (dismissOnScrimClick) onDismissRequest()
                },
            contentAlignment = Alignment.Center
        ) {
            val baseDensity = LocalDensity.current
            val dialogDensity = remember(baseDensity.density, baseDensity.fontScale) {
                Density(
                    density = baseDensity.density,
                    fontScale = baseDensity.fontScale.coerceAtMost(1.25f)
                )
            }
            CompositionLocalProvider(LocalDensity provides dialogDensity) {
                Box(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.72f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(animationSpec = tween(160)),
                            exit = scaleOut(
                                targetScale = 0.80f,
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(120))
                        )
                        // Consume taps inside the dialog container so scrim click never fires accidentally.
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    contentAlignment = Alignment.Center,
                    content = content
                )
            }
        }
    }
}

/**
 * Full-screen MonkeyPop jungle bubble-iris transition replacing the legacy left/right curtains.
 * Uses a GPU-friendly radial gradient + EvenOdd circular iris wipe, drifting glossy bubbles,
 * and a bouncy centered logo reveal so it scales crisply across phones, tablets, and landscape.
 */
@Composable
fun CurtainTransitionOverlay(
    active: Boolean,
    onMidpoint: () -> Unit,
    onFinished: () -> Unit
) {
    val coverProgress = remember { Animatable(0f) } // 0 = open, 1 = fully covered
    val logoScale = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    var isVisible by remember { mutableStateOf(false) }

    val transitionBubbles = remember {
        listOf(
            Triple(0.14f, 0.22f, Color(0xFFFF5A5A)),
            Triple(0.84f, 0.18f, Color(0xFFFFD83D)),
            Triple(0.24f, 0.78f, Color(0xFF39B5FF)),
            Triple(0.78f, 0.74f, Color(0xFF7BE82E)),
            Triple(0.10f, 0.52f, Color(0xFFFF8F26)),
            Triple(0.90f, 0.48f, Color(0xFFC56CFF)),
            Triple(0.38f, 0.14f, Color(0xFF3FE0C5)),
            Triple(0.64f, 0.86f, Color(0xFFFF66B2)),
            Triple(0.50f, 0.26f, Color(0xFFFFE566)),
            Triple(0.52f, 0.70f, Color(0xFF66C2FF))
        )
    }

    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        isVisible = true
        coverProgress.snapTo(0f)
        logoScale.snapTo(0.6f)
        logoAlpha.snapTo(0f)

        // Phase 1: close jungle iris & bounce logo in
        coverProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 120))
        }
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )

        // Swap underlying screen while fully covered
        onMidpoint()
        delay(90L)

        // Phase 2: pop logo out & open iris to reveal new screen
        launch {
            logoAlpha.animateTo(0f, tween(durationMillis = 160))
        }
        launch {
            logoScale.animateTo(1.22f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
        }
        delay(70L)
        coverProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
        )
        isVisible = false
        onFinished()
    }

    if (isVisible || active) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Block touches while transition plays
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = coverProgress.value.coerceIn(0f, 1f)
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val maxRadius = hypot(cx, cy) * 1.06f
                val holeRadius = maxRadius * (1f - p)

                val irisPath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(0f, 0f, size.width, size.height))
                    if (holeRadius > 1f) {
                        addOval(
                            Rect(
                                left = cx - holeRadius,
                                top = cy - holeRadius,
                                right = cx + holeRadius,
                                bottom = cy + holeRadius
                            )
                        )
                    }
                }

                // Lush emerald jungle radial veil
                drawPath(
                    path = irisPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF47CE20),
                            Color(0xFF219612),
                            Color(0xFF0E5A0C)
                        ),
                        center = Offset(cx, cy),
                        radius = maxRadius
                    )
                )

                // Soft decorative translucent jungle bubbles inside the veil
                if (p > 0.25f) {
                    val bAlpha = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    val baseR = size.minDimension * 0.055f
                    transitionBubbles.forEachIndexed { idx, (fx, fy, tint) ->
                        val bob = (1f - p) * (if (idx % 2 == 0) -48f else 48f)
                        val r = baseR * (0.65f + (idx % 4) * 0.22f)
                        val bx = size.width * fx
                        val by = size.height * fy + bob
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f * bAlpha),
                                    tint.copy(alpha = 0.34f * bAlpha),
                                    tint.copy(alpha = 0.14f * bAlpha)
                                ),
                                center = Offset(bx - r * 0.3f, by - r * 0.3f),
                                radius = r * 1.1f
                            ),
                            radius = r,
                            center = Offset(bx, by)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.45f * bAlpha),
                            radius = r * 0.22f,
                            center = Offset(bx - r * 0.34f, by - r * 0.34f)
                        )
                    }
                }

                // Glossy golden-lime rim framing the iris cutout
                if (holeRadius > 2f && holeRadius < maxRadius * 0.99f) {
                    drawCircle(
                        color = Color(0xFFA7F84E).copy(alpha = 0.85f),
                        radius = holeRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = (size.minDimension * 0.018f).coerceAtLeast(6f))
                    )
                    drawCircle(
                        color = Color(0xFFFFE566).copy(alpha = 0.65f),
                        radius = holeRadius + (size.minDimension * 0.012f),
                        center = Offset(cx, cy),
                        style = Stroke(width = (size.minDimension * 0.008f).coerceAtLeast(3f))
                    )
                }

                // Warm golden center burst behind logo at midpoint
                if (logoAlpha.value > 0.01f) {
                    val glowR = size.minDimension * 0.46f * logoScale.value
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF39C).copy(alpha = 0.55f * logoAlpha.value),
                                Color(0xFFFFC914).copy(alpha = 0.22f * logoAlpha.value),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = glowR
                        ),
                        radius = glowR,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Crisp centered Monkey Pop logo badge during midpoint swap
            if (logoAlpha.value > 0.01f) {
                SampledImage(
                    drawableRes = R.drawable.logo,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    maxWidthPx = 768,
                    maxHeightPx = 512,
                    modifier = Modifier
                        .fillMaxWidth(0.56f)
                        .sizeIn(maxWidth = 300.dp)
                        .aspectRatio(2f / 1f)
                        .graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        }
                )
            }
        }
    }
}

/**
 * Decodes oversized drawable assets (e.g., 4K JPEGs in res/drawable/) at display-appropriate
 * resolution without density upscaling, preventing HWUI GPU cache thrashing on high-DPI devices.
 */
@Composable
fun SampledImage(
    @DrawableRes drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    useRgb565: Boolean = false,
    maxWidthPx: Int = 0,
    maxHeightPx: Int = 0
) {
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            modifier = modifier
        )
        return
    }
    val context = LocalContext.current
    val bitmap = remember(drawableRes, useRgb565, maxWidthPx, maxHeightPx) {
        val dm = context.resources.displayMetrics
        val targetW = if (maxWidthPx > 0) maxWidthPx else dm.widthPixels
        val targetH = if (maxHeightPx > 0) maxHeightPx else dm.heightPixels
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
        }
        BitmapFactory.decodeResource(context.resources, drawableRes, bounds)
        val outW = bounds.outWidth
        val outH = bounds.outHeight
        if (outW <= 0 || outH <= 0) {
            null
        } else {
            var sampleSize = 1
            while ((outW / (sampleSize * 2)) >= targetW && (outH / (sampleSize * 2)) >= targetH) {
                sampleSize *= 2
            }
            // Also guard very wide/short banners (e.g. board_state 4308x408) where only one axis is huge.
            while ((outW / sampleSize) > targetW * 2 || (outH / sampleSize) > targetH * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inScaled = false
                if (useRgb565) {
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
            }
            BitmapFactory.decodeResource(context.resources, drawableRes, opts)?.asImageBitmap()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            modifier = modifier
        )
    }
}

private data class AmbientParticle(
    val xFraction: Float,
    val yOffset: Float,
    val radiusFraction: Float,
    val speed: Float,
    val swayAmplitude: Float,
    val phase: Float,
    val color: Color,
    val alpha: Float
)

/**
 * Lightweight ambient floating bubbles/sparkles giving the menu screen a lively game feel.
 */
@Composable
fun FloatingAmbientParticles(
    modifier: Modifier = Modifier,
    count: Int = 18
) {
    val particles = remember(count) {
        val palette = listOf(
            Color(0xFFFFFFFF),
            Color(0xFFFFF59D),
            Color(0xFFB3E5FC),
            Color(0xFFFFCCBC),
            Color(0xFFC8E6C9)
        )
        List(count) { idx ->
            val seed = (idx + 1) * 37
            AmbientParticle(
                xFraction = ((seed * 29) % 100) / 100f,
                yOffset = ((seed * 53) % 100) / 100f,
                radiusFraction = 0.008f + ((seed * 13) % 14) / 1000f,
                speed = 0.45f + ((seed * 17) % 10) / 14f,
                swayAmplitude = 10f + ((seed * 19) % 18),
                phase = ((seed * 41) % 360) * (PI.toFloat() / 180f),
                color = palette[idx % palette.size],
                alpha = 0.22f + ((seed * 11) % 28) / 100f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "ambientParticles")
    val time by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientTime"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        particles.forEach { p ->
            val yProgress = (p.yOffset - time * p.speed + 10f) % 1f
            val x = w * p.xFraction + sin(time * 2f * PI.toFloat() + p.phase) * p.swayAmplitude
            val y = h * yProgress
            val radius = (minOf(w, h) * p.radiusFraction).coerceIn(3f, 18f)
            val edgeFade = sin(yProgress * PI.toFloat()).coerceIn(0f, 1f)
            val alpha = p.alpha * edgeFade

            // Outer soft bubble glow
            drawCircle(
                color = p.color.copy(alpha = alpha * 0.45f),
                radius = radius * 1.45f,
                center = Offset(x, y)
            )
            // Inner crisp bubble highlight
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )
            // Specular gleam
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.9f),
                radius = radius * 0.32f,
                center = Offset(x - radius * 0.28f, y - radius * 0.28f)
            )
        }
    }
}
