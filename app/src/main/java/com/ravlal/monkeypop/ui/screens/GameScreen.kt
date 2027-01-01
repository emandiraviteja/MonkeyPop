package com.ravlal.monkeypop.ui.screens

import com.ravlal.monkeypop.game.bubble.BubbleSystem
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import com.ravlal.monkeypop.game.player.MonkeyShooter
import com.ravlal.monkeypop.game.player.MonkeyShooterArtist
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import android.graphics.BitmapFactory
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.doOnLayout
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.ui.components.rememberIsNight
import com.ravlal.monkeypop.ui.components.BannerAd
import com.ravlal.monkeypop.ui.state.ActiveBooster
import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.ui.compactCount
import com.ravlal.monkeypop.ui.components.BounceImageButton
import com.ravlal.monkeypop.ui.components.JungleBackButton
import com.ravlal.monkeypop.ui.components.SampledImage
import com.ravlal.monkeypop.ui.dialogs.ExtraMoveDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.ErrorDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.LossDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.PauseDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.QuitGameDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.StartDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.TutorialDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.WinDialogOverlay
import com.ravlal.monkeypop.ui.dialogs.WinSaveFailedDialogOverlay
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.Brown
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import com.ravlal.monkeypop.ui.theme.TabletSidePanelOverlay
import com.ravlal.monkeypop.ui.theme.White
import com.ravlal.ravlal_gameengine.GameView

interface GameScreenActions {
    fun onGameViewReady(gameView: GameView)
    fun onBackClick() = onPauseClick()
    fun onPauseClick()
    fun onResumeGame()
    fun onQuitGame()
    fun onQuitRequest() {}
    fun onQuitCancel() {}
    fun onRestartGame() {}
    fun onSwitchBubble()
    fun onBoosterClick(booster: ActiveBooster)
    fun onToggleMusic()
    fun onToggleSound()
    fun onToggleHaptics() {}
    fun onStartDialogShown()
    fun onStartDialogDismissed()
    fun onTutorialPlayClick()
    fun onExtraMoveBuyWithCoins()
    fun onExtraMoveWatchAd()
    fun onExtraMoveQuit()
    fun onRetryAd()
    fun onErrorQuit()
    fun onWinStarPop()
    fun onWinScoreStart()
    fun onWinBonusAdClick() {}
    fun onWinNext()
    fun onWinHome() = onWinNext()
    fun onWinSaveRetry() {}
    fun onWinSaveExit() {}
    fun onLossDialogShown()
    fun onLossDialogDismissed()
}

@Composable
fun GameScreen(
    state: GameHudState,
    actions: GameScreenActions
) {
    val dimens = MonkeyPopTheme.dimens
    val useCenteredBoard = dimens.isTablet || dimens.isLandscape
    val isPreview = LocalInspectionMode.current
    val isNight = rememberIsNight()
    val view = LocalView.current

    if (!isPreview) {
        DisposableEffect(view) {
            val window = (view.context as? android.app.Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val previousLight = controller?.isAppearanceLightStatusBars
            controller?.isAppearanceLightStatusBars = false
            onDispose {
                if (previousLight != null) controller.isAppearanceLightStatusBars = previousLight
            }
        }
    }

    BackHandler(enabled = true) {
        when {
            state.showQuitConfirm -> actions.onQuitCancel()
            state.tutorialDialog != null -> actions.onTutorialPlayClick()
            state.extraOfferDialog != null -> actions.onExtraMoveQuit()
            state.showError -> actions.onErrorQuit()
            state.showWinSaveFailed -> actions.onWinSaveRetry()
            state.showPause -> if (!state.requiresResumeTap) actions.onResumeGame()
            state.showLoss -> actions.onLossDialogDismissed()
            state.startDialog != null || state.winDialog != null -> Unit
            else -> actions.onBackClick()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
        // Adaptive full-bleed background
        if (useCenteredBoard) {
            SampledImage(
                drawableRes = if (isNight) R.drawable.menu_home_night else R.drawable.menu_home_day,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                useRgb565 = true,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer()
            )
            Image(
                painter = painterResource(id = R.drawable.bg_front),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer()
            )
        }

        // Main game area (full width on phones, centered 1:2 board framed on tablet/landscape)
        Row(modifier = Modifier.fillMaxSize()) {
            if (useCenteredBoard) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(TabletSidePanelOverlay)
                )
            }

            Box(
                modifier = if (useCenteredBoard) {
                    Modifier
                        .width(dimens.gameBoardWidth)
                        .fillMaxHeight()
                } else {
                    Modifier.fillMaxSize()
                }
            ) {
                // Board day backdrop (downsampled from 4313x5152 and cached in its own RenderNode)
                SampledImage(
                    drawableRes = if (isNight) R.drawable.gameplay_bg_night else R.drawable.gameplay_bg_day,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    useRgb565 = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer()
                )

                // RavLal-GameEngine canvas hosted inside Compose AndroidView in an isolated layer
                val topCutoutInsets = WindowInsets.statusBars
                    .union(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                val baseHudBarHeight = (dimens.image.stateBarHeight * 0.70f).coerceIn(44.dp, 52.dp)
                val hudBarHeight = baseHudBarHeight + computeExtraHudHeight(
                    isTimedLevel = state.isTimedLevel,
                    showBalance = state.balanceLeft >= 0
                )
                val boardModifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(topCutoutInsets)
                    .padding(top = hudBarHeight)
                if (!isPreview) {
                    AndroidView(
                        factory = { context ->
                            GameView(context).also { view ->
                                view.doOnLayout {
                                    if (it.width > 0 && it.height > 0) {
                                        actions.onGameViewReady(view)
                                    }
                                }
                            }
                        },
                        modifier = boardModifier.graphicsLayer()
                    )
                } else {
                    GameBoardPreviewOverlay(
                        level = state.level,
                        keyCollection = state.keysRemaining >= 0,
                        modifier = boardModifier
                    )
                }

                if (state.hasMagnetZone) {
                    BoxWithConstraints(modifier = boardModifier) {
                        Box(
                            Modifier.fillMaxWidth()
                                .offset(y = maxHeight * 0.28f)
                                .height(maxHeight * 0.25f)
                                .background(Color(0x1833CCFF))
                        ) {
                            Text(
                                text = "Magnet →",
                                color = Color.White,
                                fontSize = dimens.text.state * 0.8f,
                                modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp)
                            )
                        }
                    }
                }
                if (state.hasPortalPair) {
                    BoxWithConstraints(modifier = boardModifier) {
                        val portalSize = dimens.button.switchBubble * 0.78f
                        Box(
                            Modifier
                                .offset(x = maxWidth * 0.12f, y = maxHeight * 0.49f)
                                .size(portalSize)
                                .border(3.dp, Color(0xFF66E6FF), CircleShape)
                        )
                        Box(
                            Modifier
                                .offset(x = maxWidth * 0.78f, y = maxHeight * 0.49f)
                                .size(portalSize)
                                .border(3.dp, Color(0xFFFFD45C), CircleShape)
                        )
                    }
                }
                // Moves / switch-bubble tap target at ~80% board height below the HUD bar
                if (state.showMoves) {
                    BoxWithConstraints(modifier = boardModifier) {
                        val switchSize = dimens.button.switchBubble
                        val topOffset = maxHeight * 0.80f - switchSize / 2f
                        val penaltyProgress = remember { Animatable(1f) }
                        var showPenalty by remember { mutableStateOf(false) }
                        LaunchedEffect(state.movePenaltyEventId) {
                            if (state.movePenaltyEventId > 0 && state.movePenaltyAmount > 0) {
                                showPenalty = true
                                penaltyProgress.snapTo(0f)
                                penaltyProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
                                )
                                showPenalty = false
                            }
                        }
                        val lowMoves = state.moves in 1..3
                        val lowMovePulse = if (lowMoves && !state.effectiveReducedMotion) {
                            val transition = rememberInfiniteTransition(label = "lowMovePulse")
                            val animated by transition.animateFloat(
                                initialValue = 1f,
                                targetValue = 1.12f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(480, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "lowMoveScale"
                            )
                            animated
                        } else {
                            1f
                        }
                        val movePulse = if (showPenalty && penaltyProgress.value < 0.35f) {
                            1f + 0.28f * kotlin.math.sin((penaltyProgress.value / 0.35f) * Math.PI).toFloat()
                        } else {
                            lowMovePulse
                        }
                        val moveColor = when {
                            showPenalty && penaltyProgress.value < 0.45f -> Color(0xFFFF5252)
                            lowMoves -> Color(0xFFFF6E60)
                            else -> White
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = topOffset.coerceAtLeast(0.dp))
                                .size(switchSize)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = actions::onSwitchBubble
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.moves.toString(),
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = dimens.text.switchMove,
                                style = if (lowMoves || showPenalty) {
                                    TextStyle(
                                        shadow = Shadow(
                                            color = Color(0xE63E0A00),
                                            offset = Offset(0f, 2f),
                                            blurRadius = 6f
                                        )
                                    )
                                } else {
                                    TextStyle.Default
                                },
                                color = moveColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = movePulse
                                    scaleY = movePulse
                                }
                            )
                        }
                        if (showPenalty && state.movePenaltyAmount > 0) {
                            val p = penaltyProgress.value
                            val riseDp = (-14f - 56f * p).dp
                            val alpha = when {
                                p < 0.15f -> p / 0.15f
                                p > 0.65f -> ((1f - p) / 0.35f).coerceIn(0f, 1f)
                                else -> 1f
                            }
                            val popScale = when {
                                p < 0.16f -> 0.65f + 0.65f * (p / 0.16f)
                                p < 0.28f -> 1.30f - 0.30f * ((p - 0.16f) / 0.12f)
                                else -> 1.0f
                            }
                            val shakeX = if (p < 0.25f) kotlin.math.sin(p * 60f) * 8f * (1f - p / 0.25f) else 0f
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = topOffset.coerceAtLeast(0.dp))
                                    .offset(y = riseDp)
                                    .graphicsLayer {
                                        this.alpha = alpha
                                        scaleX = popScale
                                        scaleY = popScale
                                        translationX = shakeX
                                    }
                                    .background(Color(0xFFE53935), RoundedCornerShape(999.dp))
                                    .border(2.dp, Color(0xFFFFEB3B), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "-${state.movePenaltyAmount}",
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = dimens.text.switchMove * 0.9f,
                                    color = White
                                )
                            }
                        }
                    }
                }

                // Top HUD state bar
                if (state.showStateBar) {
                    GameStateBar(
                        level = state.level,
                        score = state.score,
                        personalBest = state.personalBest,
                        progress = state.progress,
                        star1 = state.star1Achieved,
                        star2 = state.star2Achieved,
                        star3 = state.star3Achieved,
                        targetDrawableRes = state.targetDrawableRes,
                        targetText = state.targetText,
                        isTimedLevel = state.isTimedLevel,
                        timeSeconds = state.timeSeconds,
                        balanceLeft = state.balanceLeft,
                        balanceRight = state.balanceRight,
                        balanceLimit = state.balanceLimit,
                        keysRemaining = state.keysRemaining,
                        contentInsets = topCutoutInsets,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .graphicsLayer()
                    )
                }

                val prompt = state.nearMissText ?: state.challengeText
                if (prompt != null && state.keysRemaining < 0 && state.showStateBar) {
                    Text(
                        text = prompt,
                        color = Brown,
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = dimens.text.state * 0.68f,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.TopCenter)
                            .windowInsetsPadding(topCutoutInsets)
                            .padding(top = hudBarHeight + 4.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFE4A1))
                            .padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }

                // Compact live Honey Sap indicator pill + spread/clear feedback
                if (state.showStateBar && (state.sapRemaining > 0 || state.sapClearedEventId > 0)) {
                    var showSapCleared by remember { mutableStateOf(false) }
                    var showSapSpread by remember { mutableStateOf(false) }
                    val sapPulse = remember { Animatable(1f) }
                    LaunchedEffect(state.sapClearedEventId) {
                        if (state.sapClearedEventId > 0) {
                            showSapCleared = true
                            kotlinx.coroutines.delay(1800)
                            showSapCleared = false
                        }
                    }
                    LaunchedEffect(state.sapSpreadEventId) {
                        if (state.sapSpreadEventId > 0) {
                            showSapSpread = true
                            sapPulse.snapTo(1.22f)
                            sapPulse.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
                            kotlinx.coroutines.delay(800)
                            showSapSpread = false
                        }
                    }
                    when {
                        showSapCleared -> {
                            Text(
                                text = "Honey Cleared!",
                                color = Color(0xFF4E2600),
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = dimens.text.state * 0.72f,
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .windowInsetsPadding(topCutoutInsets)
                                    .padding(top = hudBarHeight + 6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFD54F))
                                    .border(1.5.dp, Color(0xFFD97706), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 3.dp)
                            )
                        }
                        state.sapRemaining > 0 -> {
                            val bg = when {
                                showSapSpread -> Color(0xFFFFB300)
                                state.sapWarning -> Color(0xFFFFE082)
                                else -> Color(0xEEFFF3CD)
                            }
                            val borderColor = if (state.sapWarning || showSapSpread) Color(0xFFC2410C) else Color(0xFFD97706)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .windowInsetsPadding(topCutoutInsets)
                                    .padding(top = hudBarHeight + 5.dp, end = 10.dp)
                                    .graphicsLayer {
                                        scaleX = sapPulse.value
                                        scaleY = sapPulse.value
                                    }
                                    .clip(CircleShape)
                                    .background(bg)
                                    .border(1.5.dp, borderColor, CircleShape)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD97706))
                                )
                                Text(
                                    text = if (showSapSpread) "${state.sapRemaining} +1" else "${state.sapRemaining}",
                                    color = Color(0xFF4E2600),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = dimens.text.state * 0.66f,
                                    maxLines = 1
                                )
                                val totalDots = state.sapInterval.coerceIn(1, 3)
                                val filledDots = (totalDots - state.sapCountdown).coerceIn(0, totalDots)
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    repeat(totalDots) { idx ->
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (idx < filledDots) Color(0xFFD97706)
                                                    else Color(0x448A5A00)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact live Ice Shell indicator pill + shattered celebration
                if (state.showStateBar && (state.iceRemaining > 0 || state.iceClearedEventId > 0)) {
                    var showIceCleared by remember { mutableStateOf(false) }
                    LaunchedEffect(state.iceClearedEventId) {
                        if (state.iceClearedEventId > 0) {
                            showIceCleared = true
                            kotlinx.coroutines.delay(1600)
                            showIceCleared = false
                        }
                    }
                    when {
                        showIceCleared -> {
                            Text(
                                text = "Ice Shattered!",
                                color = Color(0xFF014361),
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = dimens.text.state * 0.72f,
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .windowInsetsPadding(topCutoutInsets)
                                    .padding(top = hudBarHeight + 6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFB3E5FC))
                                    .border(1.5.dp, Color(0xFF0288D1), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 3.dp)
                            )
                        }
                        state.iceRemaining > 0 -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .windowInsetsPadding(topCutoutInsets)
                                    .padding(top = hudBarHeight + 5.dp, end = 10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xEEE1F5FE))
                                    .border(1.5.dp, Color(0xFF0288D1), CircleShape)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0288D1))
                                )
                                Text(
                                    text = "${state.iceRemaining}",
                                    color = Color(0xFF014361),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = dimens.text.state * 0.66f,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Compact live Paint Splash indicator pill + celebration
                if (state.showStateBar && (state.paintRemaining > 0 || state.paintClearedEventId > 0)) {
                    var showPaintCleared by remember { mutableStateOf(false) }
                    LaunchedEffect(state.paintClearedEventId) {
                        if (state.paintClearedEventId > 0) {
                            showPaintCleared = true
                            kotlinx.coroutines.delay(1600)
                            showPaintCleared = false
                        }
                    }
                    when {
                        showPaintCleared -> {
                            Text(
                                text = "Paint Splashed!",
                                color = Color(0xFF4A148C),
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = dimens.text.state * 0.72f,
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .windowInsetsPadding(topCutoutInsets)
                                    .padding(top = hudBarHeight + 6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF8BBD0))
                                    .border(1.5.dp, Color(0xFFE91E63), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 3.dp)
                            )
                        }
                        state.paintRemaining > 0 -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .windowInsetsPadding(topCutoutInsets)
                                    .padding(top = hudBarHeight + 5.dp, end = 10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xEEFCE4EC))
                                    .border(1.5.dp, Color(0xFFE91E63), CircleShape)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE91E63))
                                )
                                Text(
                                    text = "${state.paintRemaining}",
                                    color = Color(0xFF4A148C),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = dimens.text.state * 0.66f,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Bottom pause + boosters bar
                if (state.showBoosterBar) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = dimens.spacing.sm, vertical = dimens.spacing.sm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.activeBooster != ActiveBooster.NONE) {
                            Text(
                                text = "Aim & shoot · Tap booster to cancel",
                                color = Color(0xFF4E2600),
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = dimens.text.state * 0.68f,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xF0FFF3CD))
                                    .border(1.5.dp, Color(0xFFD97706), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 3.dp)
                            )
                        }
                        GameBoosterBar(
                            colorCount = state.colorBubbleCount,
                            fireCount = state.fireBubbleCount,
                            bombCount = state.bombBubbleCount,
                            activeBooster = state.activeBooster,
                            boostersEnabled = state.boostersEnabled,
                            onBackClick = actions::onBackClick,
                            onPauseClick = actions::onPauseClick,
                            onBoosterClick = actions::onBoosterClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer()
                        )
                    }
                }
            }

            if (useCenteredBoard) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(TabletSidePanelOverlay)
                )
            }
        }

        }
        BannerAd(
            unit = R.string.ad_game_banner,
            modifier = Modifier
                .background(Color(0xFF263238))
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                ),
            reserveSpace = true,
        )
        }

        // Game dialogs
        StartDialogOverlay(
            data = state.startDialog,
            onShow = actions::onStartDialogShown,
            onDismissed = actions::onStartDialogDismissed
        )
        TutorialDialogOverlay(
            data = state.tutorialDialog,
            onPlayClick = actions::onTutorialPlayClick
        )
        PauseDialogOverlay(
            visible = state.showPause && !state.showQuitConfirm,
            requiresResumeTap = state.requiresResumeTap,
            level = state.level,
            musicEnabled = state.musicEnabled,
            soundEnabled = state.soundEnabled,
            onToggleMusic = actions::onToggleMusic,
            onToggleSound = actions::onToggleSound,
            hapticsEnabled = state.hapticsEnabled,
            onToggleHaptics = actions::onToggleHaptics,
            onResume = actions::onResumeGame,
            onQuit = actions::onQuitRequest,
            onRestart = actions::onRestartGame
        )
        QuitGameDialogOverlay(
            visible = state.showQuitConfirm,
            onCancel = actions::onQuitCancel,
            onConfirmQuit = actions::onQuitGame
        )
        var lastExtraOffer by remember { mutableStateOf(state.extraOfferDialog) }
        if (state.extraOfferDialog != null) {
            lastExtraOffer = state.extraOfferDialog
        }
        val displayedOffer = lastExtraOffer
        ExtraMoveDialogOverlay(
            visible = state.extraOfferDialog != null,
            coinBalance = displayedOffer?.coinBalance,
            canWatchAd = displayedOffer?.canWatchAd ?: false,
            extraTime = displayedOffer?.extraTime ?: false,
            isNearMiss = displayedOffer?.isNearMiss ?: false,
            targetBadgeText = displayedOffer?.targetBadgeText,
            onBuyWithCoins = actions::onExtraMoveBuyWithCoins,
            onWatchAd = actions::onExtraMoveWatchAd,
            onDecline = actions::onExtraMoveQuit
        )
        ErrorDialogOverlay(
            visible = state.showError,
            onRetry = actions::onRetryAd,
            onDismiss = actions::onErrorQuit
        )
        WinSaveFailedDialogOverlay(
            visible = state.showWinSaveFailed,
            onRetry = actions::onWinSaveRetry,
            onExitToMap = actions::onWinSaveExit
        )
        WinDialogOverlay(
            data = state.winDialog,
            onStarPop = actions::onWinStarPop,
            onScoreTickStart = actions::onWinScoreStart,
            onNextClick = actions::onWinNext,
            onHomeClick = actions::onWinHome,
            onBonusAdClick = actions::onWinBonusAdClick
        )
        LossDialogOverlay(
            visible = state.showLoss,
            boardBlocked = state.lossBoardBlocked,
            balanceLost = state.lossBalance,
            bombBlasted = state.lossBombBlasted,
            onShow = actions::onLossDialogShown,
            onDismissed = actions::onLossDialogDismissed,
            onRetry = actions::onRestartGame
        )
    }
}

@Composable
private fun GameStateBar(
    level: Int = 1,
    score: Int,
    personalBest: Int = 0,
    progress: Float,
    star1: Boolean,
    star2: Boolean,
    star3: Boolean,
    @DrawableRes targetDrawableRes: Int,
    targetText: String,
    isTimedLevel: Boolean,
    timeSeconds: Int,
    balanceLeft: Int = -1,
    balanceRight: Int = -1,
    balanceLimit: Int = 4,
    keysRemaining: Int = -1,
    modifier: Modifier = Modifier,
    contentInsets: WindowInsets = WindowInsets(0)
) {
    val dimens = MonkeyPopTheme.dimens
    val showBalance = balanceLeft >= 0
    val showKeys = keysRemaining >= 0
    val baseHudBarHeight = (dimens.image.stateBarHeight * 0.70f).coerceIn(44.dp, 52.dp)
    val extraHudHeight = computeExtraHudHeight(
        isTimedLevel = isTimedLevel,
        showBalance = showBalance
    )
    val totalHudHeight = baseHudBarHeight + extraHudHeight
    val boardHeight = when {
        showBalance -> (baseHudBarHeight * 0.68f).coerceIn(29.dp, 34.dp)
        showKeys -> (baseHudBarHeight * 0.70f).coerceIn(30.dp, 36.dp)
        else -> (baseHudBarHeight * 0.72f).coerceIn(31.dp, 37.dp)
    }
    val hudTextSize = when {
        showBalance -> (boardHeight.value * 0.40f).coerceIn(11.5f, 14f).sp
        showKeys -> (boardHeight.value * 0.42f).coerceIn(12f, 15f).sp
        else -> (boardHeight.value * 0.43f).coerceIn(12.5f, 15.5f).sp
    }
    val starMarkerSize = (boardHeight * 0.46f).coerceIn(14.dp, 18.dp)
    val trackHeight = (boardHeight * 0.28f).coerceIn(8.dp, 11.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180),
        label = "gameProgress"
    )

    Column(modifier = modifier) {
        // Dark espresso-walnut cap behind status bar / cutout for crisp icon contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF240E03), Color(0xFF3E1805))
                    )
                )
                .windowInsetsPadding(contentInsets)
        )
        // Slim carved horizontal jungle timber HUD rail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHudHeight)
        ) {
            Image(
                painter = painterResource(id = R.drawable.bg_hud_topbar),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize()
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(baseHudBarHeight)
                    .padding(horizontal = dimens.spacing.sm * 1.0f)
            ) {
                val maxScoreW = maxWidth * when {
                    showKeys -> 0.34f
                    level >= 100 -> 0.36f
                    else -> 0.38f
                }
                val maxTargetW = maxWidth * 0.26f
                val scoreWidth = (boardHeight * 3.65f).coerceAtMost(maxScoreW)
                val targetWidth = (boardHeight * 2.15f).coerceAtMost(maxTargetW)
                val capsuleHeight = (targetWidth / 2.15f).coerceAtMost(boardHeight)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Score & glossy star-progress capsule
                    HudRecessedCapsule(
                        modifier = Modifier.size(width = scoreWidth, height = capsuleHeight)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = dimens.spacing.sm * 0.65f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(0.43f)
                                    .padding(end = dimens.spacing.xs * 0.8f),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = compactCount(score),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = hudTextSize * 0.86f,
                                    lineHeight = hudTextSize * 0.90f,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    color = Color(0xFF3E1B06),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (personalBest > 0) Text(
                                    text = "Best ${compactCount(personalBest)}",
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = hudTextSize * 0.50f,
                                    lineHeight = hudTextSize * 0.56f,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    color = Color(0xFF8C4E1C),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            // Recessed walnut track with glossy animated gold fill + popping stars
                            Box(
                                modifier = Modifier
                                    .weight(0.57f)
                                    .height(starMarkerSize),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(trackHeight)
                                        .clip(CircleShape)
                                        .background(Color(0xFF53270A))
                                        .border(1.dp, Color(0xFF3A1804), CircleShape)
                                        .padding(1.dp)
                                ) {
                                    if (animatedProgress > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(animatedProgress)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            Color(0xFFFFF375),
                                                            Color(0xFFFFBF14),
                                                            Color(0xFFE87A00)
                                                        )
                                                    )
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(0.38f)
                                                    .padding(horizontal = 2.dp, vertical = 1.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0x88FFFFFF))
                                            )
                                        }
                                    }
                                }
                                ProgressStarMarker(
                                    achieved = star1,
                                    size = starMarkerSize,
                                    bias = 0.28f
                                )
                                ProgressStarMarker(
                                    achieved = star2,
                                    size = starMarkerSize,
                                    bias = 0.72f
                                )
                                ProgressStarMarker(
                                    achieved = star3,
                                    size = starMarkerSize,
                                    bias = 1f
                                )
                            }
                        }
                    }

                    // Target icon & remaining count capsule
                    HudRecessedCapsule(
                        modifier = Modifier.size(width = targetWidth, height = capsuleHeight)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = dimens.spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = targetDrawableRes),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(boardHeight * 0.68f)
                                    .padding(end = dimens.spacing.xs)
                            )
                            Text(
                                text = targetText,
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = hudTextSize,
                                color = Color(0xFF3E1B06),
                                maxLines = 1
                            )
                        }
                    }
                }
                // Exact horizontal & vertical center of the top HUD row
                if (showKeys) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LevelHudBadge(
                            level = level,
                            fontSize = hudTextSize * 0.68f,
                            modifier = Modifier.height(boardHeight * 0.78f)
                        )
                        HudRecessedCapsule(
                            modifier = Modifier.height(boardHeight * 0.90f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = dimens.spacing.xs * 1.4f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Image(
                                    painterResource(R.drawable.key_icon),
                                    contentDescription = "Keys remaining",
                                    modifier = Modifier.size(boardHeight * 0.56f)
                                )
                                Text(
                                    text = "$keysRemaining",
                                    color = Color(0xFF3E1B06),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = hudTextSize * 0.88f,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                } else {
                    LevelHudBadge(
                        level = level,
                        fontSize = hudTextSize * 0.78f,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .height(boardHeight * 0.80f)
                    )
                }
            }
            if (isTimedLevel || showBalance) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .height(extraHudHeight)
                        .padding(top = 1.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isTimedLevel) {
                        TimedHudBadge(
                            timeSeconds = timeSeconds,
                            fontSize = hudTextSize * 0.84f,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                    if (showBalance) {
                        BalanceHud(
                            left = balanceLeft,
                            right = balanceRight,
                            limit = balanceLimit,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                }
            }
        }
        // Soft drop shadow falling onto the gameplay sky
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x661C0902), Color(0x001C0902))
                    )
                )
        )
    }
}

@Composable
private fun LevelHudBadge(
    level: Int,
    fontSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    personalBest: Int = 0
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF5D2A0C), Color(0xFF3B1805))
                )
            )
            .border(1.4.dp, Color(0xFFD8A458), CircleShape)
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "LV $level",
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                color = Color(0xFFFFF4D2),
                maxLines = 1,
                softWrap = false,
                lineHeight = fontSize
            )
            if (personalBest > 0) {
                Text(
                    text = "Best ${compactCount(personalBest)}",
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize * 0.62f,
                    color = Color(0xFFFFD47D),
                    maxLines = 1,
                    softWrap = false,
                    lineHeight = fontSize * 0.68f
                )
            }
        }
    }
}

@Composable
private fun HudRecessedCapsule(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFD8AE6E), Color(0xFFFFF7DE), Color(0xFFF3D396))
                )
            )
            .border(1.6.dp, Color(0xFF4E2208), CircleShape)
            .padding(1.dp)
            .border(0.9.dp, Color(0xAAFFEEC2), CircleShape),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun TimedHudBadge(
    timeSeconds: Int,
    fontSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    val pulsing = timeSeconds in 1..10
    val urgent = timeSeconds in 0..10
    val pulse = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "timerPulse")
        val animated by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(420, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "timerScale"
        )
        animated
    } else 1f
    val ringBrush = if (urgent) {
        Brush.verticalGradient(listOf(Color(0xFFFF9A7A), Color(0xFFE53935), Color(0xFF9C1616)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFF0A0), Color(0xFFFFC226), Color(0xFFC96D08)))
    }
    val tint = if (urgent) Color(0xFFB71C1C) else Color(0xFF3E1B06)
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
            .widthIn(min = 78.dp)
            .clip(CircleShape)
            .background(ringBrush)
            .border(1.4.dp, Color(0xFF4E2208), CircleShape)
            .padding(1.5.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFFCF0), Color(0xFFFFEAB8), Color(0xFFEFBD6B))
                )
            )
            .border(0.9.dp, if (urgent) Color(0xFFC62828) else Color(0x88C78234), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val r = size.minDimension * 0.40f
                val c = Offset(size.width * 0.5f, size.height * 0.56f)
                val strokeW = (size.minDimension * 0.13f).coerceAtLeast(1.2.dp.toPx())
                val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                // Stopwatch crown button
                drawLine(
                    color = tint,
                    start = Offset(c.x - r * 0.30f, c.y - r * 1.32f),
                    end = Offset(c.x + r * 0.30f, c.y - r * 1.32f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(c.x, c.y - r * 1.32f),
                    end = Offset(c.x, c.y - r * 0.98f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawCircle(color = tint, radius = r, center = c, style = stroke)
                drawLine(
                    color = tint,
                    start = c,
                    end = Offset(c.x, c.y - r * 0.54f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = c,
                    end = Offset(c.x + r * 0.44f, c.y - r * 0.10f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            Text(
                text = "${timeSeconds}s",
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                lineHeight = fontSize * 1.15f,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                color = tint,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun computeExtraHudHeight(isTimedLevel: Boolean, showBalance: Boolean): Dp = when {
    isTimedLevel -> 30.dp
    showBalance -> 22.dp
    else -> 0.dp
}

@Composable
private fun BalanceHud(left: Int, right: Int, limit: Int, modifier: Modifier = Modifier) {
    val dimens = MonkeyPopTheme.dimens
    val warning = com.ravlal.monkeypop.game.level.BalanceRules.isWarning(left, right, limit)
    val tilt by animateFloatAsState(
        targetValue = ((right - left) / limit.toFloat()).coerceIn(-1f, 1f),
        animationSpec = tween(220),
        label = "balanceBeam"
    )
    val accent = if (warning) Color(0xFFFFA64D) else Color(0xFF9DCD78)
    Row(
        modifier = modifier.clip(CircleShape)
            .background(Color(0xFF694021))
            .border(1.dp, Color(0xFFDBA65F), CircleShape)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text("L $left", color = Color(0xFFFFE9B9), fontFamily = BalooFontFamily,
            fontWeight = FontWeight.Bold, fontSize = dimens.text.state * 0.72f, maxLines = 1)
        Canvas(Modifier.size(24.dp, 18.dp)) {
            val w = size.width
            val h = size.height
            val center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.32f)
            val slope = tilt * h * 0.16f
            val a = androidx.compose.ui.geometry.Offset(w * 0.14f, center.y - slope)
            val b = androidx.compose.ui.geometry.Offset(w * 0.86f, center.y + slope)
            val gold = Color(0xFFFFD77D)
            val stroke = h * 0.09f
            drawLine(gold, a, b, stroke)
            drawLine(gold, center, androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.92f), stroke)
            drawLine(gold, androidx.compose.ui.geometry.Offset(w * 0.32f, h * 0.92f),
                androidx.compose.ui.geometry.Offset(w * 0.68f, h * 0.92f), stroke)
            for (end in listOf(a, b)) {
                val panY = end.y + h * 0.39f
                drawLine(gold, end, androidx.compose.ui.geometry.Offset(end.x, panY), stroke * 0.65f)
                drawLine(accent, androidx.compose.ui.geometry.Offset(end.x - w * 0.12f, panY),
                    androidx.compose.ui.geometry.Offset(end.x + w * 0.12f, panY), stroke * 1.4f)
            }
            drawCircle(accent, h * 0.09f, center)
        }
        Text("R $right", color = Color(0xFFFFE9B9), fontFamily = BalooFontFamily,
            fontWeight = FontWeight.Bold, fontSize = dimens.text.state * 0.72f, maxLines = 1)
        Text("Diff < $limit", color = accent, fontFamily = BalooFontFamily,
            fontWeight = FontWeight.Bold, fontSize = dimens.text.state * 0.60f, maxLines = 1)
    }
}

@Composable
private fun ProgressStarMarker(
    achieved: Boolean,
    size: androidx.compose.ui.unit.Dp,
    bias: Float
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        val xOffset = (maxWidth - size) * bias
        val starScale by animateFloatAsState(
            targetValue = if (achieved) 1.12f else 0.94f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "starAchievedScale"
        )
        Image(
            painter = painterResource(id = if (achieved) R.drawable.star else R.drawable.star_bg),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(start = xOffset.coerceAtLeast(0.dp))
                .size(size)
                .graphicsLayer {
                    scaleX = starScale
                    scaleY = starScale
                }
        )
    }
}

@Composable
private fun GameBoosterBar(
    colorCount: Int,
    fireCount: Int,
    bombCount: Int,
    activeBooster: ActiveBooster,
    boostersEnabled: Boolean,
    onBackClick: () -> Unit = {},
    onPauseClick: () -> Unit,
    onBoosterClick: (ActiveBooster) -> Unit,
    modifier: Modifier = Modifier
) {
    val dimens = MonkeyPopTheme.dimens
    BoxWithConstraints(modifier = modifier) {
        val compact = maxWidth < 340.dp
        val controlSize = if (compact) 48.dp else dimens.button.round
        val controlGap = if (compact) 4.dp else dimens.spacing.sm
        val boosterGap = if (compact) 4.dp else dimens.spacing.sm
        val boosterScale = if (compact) 0.88f else 1f
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(controlGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                JungleBackButton(
                    onClick = onBackClick,
                    size = controlSize,
                    contentDescription = "Back to level map"
                )
                BounceImageButton(
                    drawableRes = R.drawable.btn_setting,
                    contentDescription = "Pause",
                    onClick = onPauseClick,
                    modifier = Modifier.size(controlSize)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(boosterGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoosterButton(
                    drawableRes = R.drawable.btn_color_bubble,
                    label = "Color booster",
                    count = colorCount,
                    isActive = activeBooster == ActiveBooster.COLOR_BUBBLE,
                    lockedByOther = activeBooster != ActiveBooster.NONE && activeBooster != ActiveBooster.COLOR_BUBBLE,
                    enabled = boostersEnabled,
                    buttonSize = dimens.button.booster * boosterScale,
                    onClick = { onBoosterClick(ActiveBooster.COLOR_BUBBLE) }
                )
                BoosterButton(
                    drawableRes = R.drawable.btn_fire_bubble,
                    label = "Fire booster",
                    count = fireCount,
                    isActive = activeBooster == ActiveBooster.FIRE_BUBBLE,
                    lockedByOther = activeBooster != ActiveBooster.NONE && activeBooster != ActiveBooster.FIRE_BUBBLE,
                    enabled = boostersEnabled,
                    buttonSize = dimens.button.booster * boosterScale,
                    onClick = { onBoosterClick(ActiveBooster.FIRE_BUBBLE) }
                )
                BoosterButton(
                    drawableRes = R.drawable.btn_bomb_bubble,
                    label = "Bomb booster",
                    count = bombCount,
                    isActive = activeBooster == ActiveBooster.BOMB_BUBBLE,
                    lockedByOther = activeBooster != ActiveBooster.NONE && activeBooster != ActiveBooster.BOMB_BUBBLE,
                    enabled = boostersEnabled,
                    buttonSize = dimens.button.booster * boosterScale,
                    onClick = { onBoosterClick(ActiveBooster.BOMB_BUBBLE) }
                )
            }
        }
    }
}

@Composable
private fun BoosterButton(
    @DrawableRes drawableRes: Int,
    label: String,
    count: Int,
    isActive: Boolean,
    lockedByOther: Boolean,
    enabled: Boolean,
    buttonSize: androidx.compose.ui.unit.Dp = MonkeyPopTheme.dimens.button.booster,
    onClick: () -> Unit
) {
    val dimens = MonkeyPopTheme.dimens
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val shakeOffset = remember { Animatable(0f) }
    val grayscale = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val interactive = enabled && !lockedByOther && count > 0

    Box(
        modifier = Modifier
            .size(buttonSize)
            .graphicsLayer { translationX = shakeOffset.value }
            .alpha(
                when {
                    lockedByOther -> 0.5f
                    count <= 0 && !isActive -> 0.6f
                    else -> 1f
                }
            )
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(3.dp, Color(0xFFFFD54F), CircleShape)
            )
        }
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "$label, $count available${if (isActive) ", selected" else ""}${if (!interactive && !isActive) ", unavailable" else ""}",
            contentScale = ContentScale.Fit,
            colorFilter = if (lockedByOther) grayscale else null,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    enabled = enabled,
                    role = androidx.compose.ui.semantics.Role.Button,
                    onClickLabel = if (isActive) "Cancel $label" else "Use $label",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (interactive || isActive) {
                            onClick()
                        } else {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                shakeOffset.snapTo(0f)
                                shakeOffset.animateTo(
                                    targetValue = 0f,
                                    animationSpec = keyframes {
                                        durationMillis = 220
                                        (-10f) at 40
                                        10f at 90
                                        (-6f) at 140
                                        4f at 180
                                        0f at 220
                                    }
                                )
                            }
                            if (count <= 0) {
                                Toast.makeText(
                                    context,
                                    "No ${label.lowercase()}s left",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(dimens.button.boosterBadge),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.item_field),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                colorFilter = if (lockedByOther) grayscale else null,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = count.toString(),
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.booster,
                color = White,
                textAlign = TextAlign.Center
            )
        }
    }
}

private val PREVIEW_LEVEL_GRIDS = mapOf(
    1 to listOf(
        "00yrrbbyyr0",
        "00yrrbbyyr0",
        "0bbyyrrbb00",
        "ybbyyrrb000"
    ),
    2 to listOf(
        "yybbrryybb0",
        "00bbrryybb0",
        "000ybbrryyb",
        "00yybbrryy0"
    ),
    3 to listOf(
        "ybbyybbrr00",
        "ybbyybbrr00",
        "0yyrryybby0",
        "0yyrryybby0"
    ),
    4 to listOf(
        "00000ybbrry",
        "00rryybbrr0",
        "rryyrryy000",
        "rryyrryy000",
        "000yybbyybb"
    ),
    5 to listOf(
        "ybbyybbr000",
        "ybbyybbr000",
        "00rbbyybby0",
        "00rbbyybby0",
        "000byyrryyb"
    )
)

@Composable
private fun GameBoardPreviewOverlay(
    level: Int,
    keyCollection: Boolean = false,
    modifier: Modifier = Modifier
) {
    val rows = if (keyCollection) listOf(
        "rrryyyrrr00", "rrryyyrrr00", "ZZZZZZZZZZZ",
        "bbbrrrbbb00", "bbbzrrrbb00", "000rrr00000"
    ) else PREVIEW_LEVEL_GRIDS[level] ?: PREVIEW_LEVEL_GRIDS.getValue(1)
    BoxWithConstraints(modifier = modifier) {
        val gridWidth = maxWidth * (BubbleSystem.GRID_WIDTH / BubbleSystem.DESIGN_WIDTH)
        val gridLeft = (maxWidth - gridWidth * 11.5f) / 2f
        val gridHeight = gridWidth * (258f / 300f)

        Image(
            painter = painterResource(id = R.drawable.bg_front),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        )

        rows.forEachIndexed { rowIndex, rowChars ->
            val xRowOffset = if (rowIndex % 2 != 0) gridWidth / 2f else 0.dp
            rowChars.forEachIndexed { colIndex, ch ->
                if (ch == 'z' || ch == 'Z') {
                    KeyPiecePreview(
                        gate = ch == 'Z',
                        modifier = Modifier
                            .offset(
                                x = gridLeft + gridWidth * colIndex + xRowOffset,
                                y = gridHeight * rowIndex
                            )
                            .size(gridWidth)
                    )
                    return@forEachIndexed
                }
                val drawableRes = when (ch) {
                    'b' -> R.drawable.bubble_blue
                    'r' -> R.drawable.bubble_red
                    'y' -> R.drawable.bubble_yellow
                    'g' -> R.drawable.bubble_green
                    'x' -> R.drawable.bubble_banana
                    else -> null
                }
                if (drawableRes != null) {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .offset(
                                x = gridLeft + gridWidth * colIndex + xRowOffset,
                                y = gridHeight * rowIndex
                            )
                            .size(gridWidth)
                    )
                }
            }
        }

        // Shooter ring, loaded bubble, next bubble, and exact MonkeyShooter mascot preview
        val pf = maxWidth / BubbleSystem.DESIGN_WIDTH
        val ringSize = pf * 900f
        val bubbleSize = pf * 300f
        val ringCenterX = maxWidth / 2f
        val ringCenterY = maxHeight * 0.80f
        val loadedCenterY = ringCenterY - pf * 300f
        val nextSize = bubbleSize * 0.8f
        val nextCenterX = ringCenterX + pf * 300f

        Image(
            painter = painterResource(id = R.drawable.player_circle),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(x = ringCenterX - ringSize / 2f, y = ringCenterY - ringSize / 2f)
                .size(ringSize)
        )

        val context = LocalContext.current
        val monkeyArtist = remember { MonkeyShooterArtist() }
        val idleMonkey = remember(context) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4; inScaled = false }
            BitmapFactory.decodeResource(context.resources, R.drawable.monkey_sit, opts)
        }
        val actionMonkey = remember(context) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4; inScaled = false }
            BitmapFactory.decodeResource(context.resources, R.drawable.home_monkey_catch, opts)
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasPf = size.width / BubbleSystem.DESIGN_WIDTH
            val spriteSize = MonkeyShooter.computeSpriteSize(canvasPf, size.height)
            val feetX = (size.width * 0.5f - spriteSize * MonkeyShooter.SIDE_OFFSET_FACTOR)
                .coerceIn(spriteSize * 0.56f, (size.width - spriteSize * 0.56f).coerceAtLeast(spriteSize * 0.56f))
            val feetY = size.height * 0.80f + spriteSize * MonkeyShooter.FEET_Y_OFFSET_FACTOR
            drawIntoCanvas { canvas ->
                monkeyArtist.draw(
                    canvas = canvas.nativeCanvas,
                    idleBitmap = idleMonkey,
                    actionBitmap = actionMonkey,
                    feetX = feetX,
                    feetY = feetY,
                    size = spriteSize,
                    currentSide = -1f,
                    mood = MonkeyShooter.Mood.IDLE,
                    tSec = 0.25f,
                )
            }
        }

        Image(
            painter = painterResource(id = R.drawable.bubble_red),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(x = ringCenterX - bubbleSize / 2f, y = loadedCenterY - bubbleSize / 2f)
                .size(bubbleSize)
        )

        Image(
            painter = painterResource(id = R.drawable.bubble_yellow),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(x = nextCenterX - nextSize / 2f, y = ringCenterY - nextSize / 2f)
                .size(nextSize)
        )
    }
}

@Composable
private fun KeyPiecePreview(gate: Boolean, modifier: Modifier = Modifier) {
    val ring = if (gate) {
        Brush.linearGradient(listOf(Color(0xFFD99A4E), Color(0xFF9C5E22), Color(0xFF5A3010)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFFFF0A0), Color(0xFFFFC226), Color(0xFFC96D08)))
    }
    val fill = if (gate) {
        Brush.radialGradient(listOf(Color(0xFF6B4326), Color(0xFF472814), Color(0xFF281308)))
    } else {
        Brush.radialGradient(listOf(Color(0xFFFFFCF0), Color(0xFFFFEAB8), Color(0xFFEFBD6B)))
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (gate) Image(painterResource(R.drawable.bubble_wood), null, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize(if (gate) 0.82f else 0.92f)
                .clip(CircleShape)
                .background(ring)
                .border(2.dp, Color(0xFF4A1F06), CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(fill)
                .border(1.2.dp, if (gate) Color(0x55000000) else Color(0x80C78234), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painterResource(if (gate) R.drawable.key_lock_icon else R.drawable.key_icon),
                contentDescription = if (gate) "Locked gate" else "Key",
                modifier = Modifier.fillMaxSize(if (gate) 0.78f else 0.84f)
            )
        }
    }
}

@Preview(name = "Key pieces")
@Composable
private fun KeyPiecesPreview() {
    Row(
        modifier = Modifier.background(Color(0xFF64C8DF)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KeyPiecePreview(gate = false, modifier = Modifier.size(56.dp))
        KeyPiecePreview(gate = true, modifier = Modifier.size(56.dp))
    }
}

private fun createPreviewGameState(
    level: Int,
    score: Int,
    progress: Float,
    targetText: String,
    moves: Int,
    @DrawableRes targetDrawableRes: Int = R.drawable.target_pop,
    colorCount: Int = 1,
    fireCount: Int = 2,
    bombCount: Int = 1
) = GameHudState(initialLevel = level).apply {
    this.score = score
    this.progress = progress
    this.star1Achieved = progress >= 0.28f
    this.star2Achieved = progress >= 0.72f
    this.star3Achieved = progress >= 1f
    this.targetDrawableRes = targetDrawableRes
    this.targetText = targetText
    this.moves = moves
    this.showMoves = true
    this.showStateBar = true
    this.showBoosterBar = true
    this.boostersEnabled = true
    this.colorBubbleCount = colorCount
    this.fireBubbleCount = fireCount
    this.bombBubbleCount = bombCount
}

private val PreviewGameActions = object : GameScreenActions {
    override fun onGameViewReady(gameView: GameView) {}
    override fun onPauseClick() {}
    override fun onResumeGame() {}
    override fun onQuitGame() {}
    override fun onSwitchBubble() {}
    override fun onBoosterClick(booster: ActiveBooster) {}
    override fun onToggleMusic() {}
    override fun onToggleSound() {}
    override fun onStartDialogShown() {}
    override fun onStartDialogDismissed() {}
    override fun onTutorialPlayClick() {}
    override fun onExtraMoveBuyWithCoins() {}
    override fun onExtraMoveWatchAd() {}
    override fun onExtraMoveQuit() {}
    override fun onRetryAd() {}
    override fun onErrorQuit() {}
    override fun onWinStarPop() {}
    override fun onWinScoreStart() {}
    override fun onWinNext() {}
    override fun onLossDialogShown() {}
    override fun onLossDialogDismissed() {}
}

@Preview(name = "Level 1 - Phone", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun GameLevel1PhonePreview() {
    MonkeyPopTheme {
        GameScreen(
            state = remember {
                createPreviewGameState(level = 1, score = 0, progress = 0f, targetText = "32", moves = 12)
            },
            actions = PreviewGameActions
        )
    }
}

@Preview(name = "Timed Level 205 - Countdown UI", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun TimedGameScreenPreview() {
    MonkeyPopTheme {
        GameScreen(
            state = remember {
                createPreviewGameState(
                    level = 205,
                    score = 3420,
                    progress = 0.68f,
                    targetText = "87",
                    moves = 24
                ).apply {
                    personalBest = 4200
                    star1Achieved = true
                    star2Achieved = true
                    isTimedLevel = true
                    timeSeconds = 58
                }
            },
            actions = PreviewGameActions
        )
    }
}

@Preview(name = "Key Collection - Game UI", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun KeyCollectionGameScreenPreview() {
    MonkeyPopTheme {
        GameScreen(
            state = remember {
                createPreviewGameState(
                    level = 1,
                    score = 0,
                    progress = 0f,
                    targetText = "50",
                    moves = 25
                ).apply { keysRemaining = 1 }
            },
            actions = PreviewGameActions
        )
    }
}

@Preview(name = "Level 2 - Small Phone", device = "spec:width=320dp,height=568dp,dpi=320")
@Composable
private fun GameLevel2SmallPhonePreview() {
    MonkeyPopTheme {
        GameScreen(
            state = remember {
                createPreviewGameState(level = 2, score = 0, progress = 0f, targetText = "34", moves = 12)
            },
            actions = PreviewGameActions
        )
    }
}

@Preview(name = "Level 3 - Large Phone", device = "spec:width=412dp,height=915dp,dpi=420")
@Composable
private fun GameLevel3LargePhonePreview() {
    MonkeyPopTheme {
        GameScreen(
            state = remember {
                createPreviewGameState(level = 3, score = 0, progress = 0f, targetText = "36", moves = 12)
            },
            actions = PreviewGameActions
        )
    }
}

@Preview(name = "Level 4 - Tablet", device = "spec:width=800dp,height=1280dp,dpi=240")
@Composable
private fun GameLevel4TabletPreview() {
    MonkeyPopTheme {
        GameScreen(
            state = remember {
                createPreviewGameState(level = 4, score = 0, progress = 0f, targetText = "38", moves = 12)
            },
            actions = PreviewGameActions
        )
    }
}

@Preview(name = "Level 5 - Landscape", device = "spec:width=800dp,height=360dp,dpi=320")
@Composable
private fun GameLevel5LandscapePreview() {
    MonkeyPopTheme {
        GameScreen(
            state = remember {
                createPreviewGameState(level = 5, score = 0, progress = 0f, targetText = "40", moves = 12)
            },
            actions = PreviewGameActions
        )
    }
}

@Preview(name = "Balance HUD - Small", device = "spec:width=320dp,height=568dp,dpi=320")
@Composable
private fun BalanceHudSmallPreview() {
    MonkeyPopTheme {
        Column {
            GameStateBar(
                score = 520, progress = 0.55f, star1 = true, star2 = false, star3 = false,
                targetDrawableRes = R.drawable.target_pop, targetText = "46",
                isTimedLevel = false, timeSeconds = 0, balanceLeft = 23, balanceRight = 23,
                modifier = Modifier.fillMaxWidth()
            )
            GameStateBar(
                score = 760, progress = 0.75f, star1 = true, star2 = true, star3 = false,
                targetDrawableRes = R.drawable.target_pop, targetText = "39",
                isTimedLevel = false, timeSeconds = 0, balanceLeft = 16, balanceRight = 23,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MonkeyShooterStateTile(
    label: String,
    mood: MonkeyShooter.Mood,
    isThrowing: Boolean = false,
    throwP: Float = 0f,
    swapP: Float = -1f,
    aimTiltDeg: Float = 0f,
    aimDirX: Float = 0f,
    tSec: Float = 0.25f,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val artist = remember { MonkeyShooterArtist() }
    val idleMonkey = remember(context) {
        val opts = BitmapFactory.Options().apply { inSampleSize = 4; inScaled = false }
        BitmapFactory.decodeResource(context.resources, R.drawable.monkey_sit, opts)
    }
    val actionMonkey = remember(context) {
        val opts = BitmapFactory.Options().apply { inSampleSize = 4; inScaled = false }
        BitmapFactory.decodeResource(context.resources, R.drawable.home_monkey_catch, opts)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF3E8C2E))
            .border(1.5.dp, Color(0xFF235A18), RoundedCornerShape(14.dp))
            .padding(6.dp),
    ) {
        Canvas(
            modifier = Modifier
                .size(80.dp)
        ) {
            val spriteSize = size.minDimension * 0.78f
            drawIntoCanvas { canvas ->
                artist.draw(
                    canvas = canvas.nativeCanvas,
                    idleBitmap = idleMonkey,
                    actionBitmap = actionMonkey,
                    feetX = size.width * 0.5f,
                    feetY = size.height * 0.90f,
                    size = spriteSize,
                    currentSide = -1f,
                    mood = mood,
                    tSec = tSec,
                    isThrowing = isThrowing,
                    throwP = throwP,
                    swapP = swapP,
                    aimTiltDeg = aimTiltDeg,
                    aimDirX = aimDirX,
                )
            }
        }
        Text(
            text = label,
            fontFamily = BalooFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Color(0xFFFFF4D2),
            maxLines = 1,
        )
    }
}

@Preview(name = "Monkey Shooter - All States", device = "spec:width=412dp,height=280dp,dpi=420")
@Composable
private fun MonkeyShooterStatesPreview() {
    MonkeyPopTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF265C1C))
                .padding(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MonkeyShooterStateTile(label = "Idle", mood = MonkeyShooter.Mood.IDLE, tSec = 0.42f)
                MonkeyShooterStateTile(
                    label = "Aiming",
                    mood = MonkeyShooter.Mood.AIMING,
                    aimTiltDeg = 12f,
                    aimDirX = 0.45f,
                )
                MonkeyShooterStateTile(
                    label = "Throw",
                    mood = MonkeyShooter.Mood.AIMING,
                    isThrowing = true,
                    throwP = 0.48f,
                )
                MonkeyShooterStateTile(
                    label = "Swap",
                    mood = MonkeyShooter.Mood.IDLE,
                    swapP = 0.40f,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MonkeyShooterStateTile(label = "Cheer", mood = MonkeyShooter.Mood.CHEER, tSec = 0.34f)
                MonkeyShooterStateTile(label = "Worried", mood = MonkeyShooter.Mood.WORRIED, tSec = 0.35f)
                MonkeyShooterStateTile(label = "Sad", mood = MonkeyShooter.Mood.SAD, tSec = 0.35f)
            }
        }
    }
}

