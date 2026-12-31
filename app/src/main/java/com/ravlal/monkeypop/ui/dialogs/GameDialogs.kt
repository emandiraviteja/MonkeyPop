package com.ravlal.monkeypop.ui.dialogs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ravlal.monkeypop.R
import androidx.compose.ui.platform.LocalContext
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.services.share.ShareChallenge
import com.ravlal.monkeypop.game.level.LevelTutorial
import com.ravlal.monkeypop.ui.state.StartDialogData
import com.ravlal.monkeypop.ui.state.TutorialDialogData
import com.ravlal.monkeypop.ui.state.WinDialogData
import com.ravlal.monkeypop.ui.compactCount
import com.ravlal.monkeypop.ui.components.BounceImageButton
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.Brown
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private const val BANNER_AUTO_DISMISS_MS = 1500L

@Composable
private fun ObjectiveImage(imageRes: Int, modifier: Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(painterResource(imageRes), contentDescription = null, modifier = Modifier.fillMaxSize())
        if (imageRes == R.drawable.tutorial_collect_items) {
            // Center of the six-ball ring in the 700px tutorial artwork.
            Image(
                painterResource(R.drawable.bubble_banana),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(0.215f).graphicsLayer {
                    translationY = -size.height * 0.09f
                }
            )
        }
    }
}

@Composable
fun StartDialogOverlay(
    data: StartDialogData?,
    onShow: () -> Unit,
    onDismissed: () -> Unit
) {
    val visible = data != null
    LaunchedEffect(data) {
        if (data != null) {
            onShow()
            delay(if (data.challenge != null) 2500L else BANNER_AUTO_DISMISS_MS)
            onDismissed()
        }
    }

    GameDialogOverlay(visible = visible, onDismissRequest = {}) {
        if (data == null) return@GameDialogOverlay
        val dimens = MonkeyPopTheme.dimens
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                maxWidth, maxHeight
            )
            val targetIconSize = cardWidth * 0.22f
            val countSize = (cardWidth.value * 0.115f).coerceIn(24f, 36f).sp
            val objectiveSize = (cardWidth.value * 0.058f).coerceIn(14f, 19f).sp

            JungleDialogCard(
                title = "Level ${data.level}",
                cardWidth = cardWidth,
                contentTopPadding = cardWidth * 0.16f,
                contentBottomPadding = cardWidth * 0.11f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .popInEntrance(delayIndex = 1),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.045f)
                ) {
                    Text(
                        text = stringResource(id = data.titleRes),
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = objectiveSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center,
                        maxLines = 4
                    )
                    if (data.personality.isNotEmpty()) {
                        Text(
                            text = data.personality,
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = objectiveSize * 0.82f,
                            color = JunglePalette.TextDark,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                    data.challenge?.let { challenge ->
                        Text(
                            text = challenge,
                            fontFamily = BalooFontFamily,
                            fontSize = objectiveSize * 0.76f,
                            color = JunglePalette.TextDark,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                    data.mechanicDescriptionRes?.let { description ->
                        Text(
                            text = stringResource(description),
                            modifier = Modifier.fillMaxWidth(),
                            fontFamily = BalooFontFamily,
                            fontSize = countSize * 0.72f,
                            color = JunglePalette.TextDark,
                            textAlign = TextAlign.Center
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(percent = 50))
                            .background(
                                Brush.verticalGradient(
                                    listOf(JunglePalette.RecessedPillTopShadow, JunglePalette.RecessedPillBg)
                                )
                            )
                            .border(2.dp, JunglePalette.CreamInnerShadow, RoundedCornerShape(percent = 50))
                            .padding(horizontal = cardWidth * 0.08f, vertical = cardWidth * 0.025f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.045f, Alignment.CenterHorizontally)
                    ) {
                        if (data.showTimedObjective) {
                            ObjectiveImage(
                                imageRes = data.targetDrawableRes,
                                modifier = Modifier.size(targetIconSize)
                            )
                            Text(
                                text = data.targetCount.toString(),
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = countSize,
                                color = JunglePalette.TextDark,
                                maxLines = 1
                            )
                        }
                        if (data.isTimed) {
                            Text(
                                text = "${data.timeSeconds}s",
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = countSize,
                                color = JunglePalette.TextDark,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false
                            )
                        } else {
                            ObjectiveImage(
                                imageRes = data.targetDrawableRes,
                                modifier = Modifier.size(targetIconSize)
                            )
                        }
                        if (!data.isTimed) {
                            Text(
                                text = data.targetCount.toString(),
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = countSize,
                                color = JunglePalette.TextDark,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TutorialDialogOverlay(
    data: TutorialDialogData?,
    onPlayClick: () -> Unit
) {
    GameDialogOverlay(
        visible = data != null,
        onDismissRequest = onPlayClick
    ) {
        if (data == null) return@GameDialogOverlay
        val dimens = MonkeyPopTheme.dimens
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                maxWidth, maxHeight
            )
            val tutorialTextSize = (cardWidth.value * 0.064f).coerceIn(15f, 22f).sp
            val tutorialImageSize = cardWidth * 0.54f
            val playHeight = cardWidth * 0.17f
            val playTextSize = (cardWidth.value * 0.078f).coerceIn(19f, 25f).sp

            JungleDialogCard(
                title = "How to Play",
                cardWidth = cardWidth,
                contentTopPadding = cardWidth * 0.16f,
                contentBottomPadding = cardWidth * 0.10f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.035f)
                ) {
                    Text(
                        text = stringResource(id = data.textRes),
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = tutorialTextSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center,
                        lineHeight = tutorialTextSize * 1.22f,
                        maxLines = 3
                    )
                    ObjectiveImage(
                        imageRes = data.imageRes,
                        modifier = Modifier
                            .size(tutorialImageSize)
                            .popInEntrance(delayIndex = 0)
                    )
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.GREEN,
                        onClick = onPlayClick,
                        height = playHeight,
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .popInEntrance(delayIndex = 1)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.025f)
                        ) {
                            OutlinedBalooText(
                                text = "Play",
                                fontSize = playTextSize,
                                fillColor = JungleButtonStyle.GREEN.textColor,
                                outlineColor = JungleButtonStyle.GREEN.textOutline,
                                outlineWidthDp = 2.5.dp
                            )
                            JunglePlayIcon(
                                color = Color.White,
                                modifier = Modifier.size(playHeight * 0.42f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PauseDialogOverlay(
    visible: Boolean,
    level: Int,
    musicEnabled: Boolean,
    soundEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit,
    onResume: () -> Unit,
    onQuit: () -> Unit,
    onRestart: () -> Unit = {},
    requiresResumeTap: Boolean = false,
    hapticsEnabled: Boolean = false,
    onToggleHaptics: () -> Unit = {}
) {
    GameDialogOverlay(visible = visible, onDismissRequest = { if (!requiresResumeTap) onResume() }) {
        val dimens = MonkeyPopTheme.dimens
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                maxWidth, maxHeight
            )
            val stateImageSize = cardWidth * 0.25f
            val resumeHeight = cardWidth * 0.18f
            val resumeTextSize = (cardWidth.value * 0.078f).coerceIn(19f, 25f).sp
            val roundBtnSize = cardWidth * 0.205f

            JungleDialogCard(
                title = "Paused",
                cardWidth = cardWidth,
                showCloseButton = !requiresResumeTap,
                onCloseClick = onResume,
                contentTopPadding = cardWidth * 0.18f,
                contentBottomPadding = cardWidth * 0.11f,
                contentHorizontalPadding = cardWidth * 0.105f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                // Match Settings: show the music and sound state artwork without labels.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = cardWidth * 0.025f),
                    horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.06f, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BounceImageButton(
                        drawableRes = if (musicEnabled) R.drawable.btn_music_on else R.drawable.btn_music_off,
                        contentDescription = "Music ${if (musicEnabled) "on" else "off"}",
                        onClick = onToggleMusic,
                        modifier = Modifier.size(stateImageSize * 0.85f)
                    )
                    BounceImageButton(
                        drawableRes = if (soundEnabled) R.drawable.btn_sound_on else R.drawable.btn_sound_off,
                        contentDescription = "Sound ${if (soundEnabled) "on" else "off"}",
                        onClick = onToggleSound,
                        modifier = Modifier.size(stateImageSize * 0.85f)
                    )
                    BounceImageButton(
                        drawableRes = if (hapticsEnabled) R.drawable.btn_haptic_on else R.drawable.btn_haptic_off,
                        contentDescription = "Haptics ${if (hapticsEnabled) "on" else "off"}",
                        onClick = onToggleHaptics,
                        modifier = Modifier.size(stateImageSize * 0.85f)
                    )
                }

                Spacer(modifier = Modifier.height(cardWidth * 0.055f))

                // Resume ▶ glossy green pill
                JungleGlossyPillButton(
                    style = JungleButtonStyle.GREEN,
                    onClick = onResume,
                    height = resumeHeight,
                    modifier = Modifier.fillMaxWidth(0.92f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.025f)
                    ) {
                        OutlinedBalooText(
                            text = "Resume",
                            fontSize = resumeTextSize,
                            fillColor = JungleButtonStyle.GREEN.textColor,
                            outlineColor = JungleButtonStyle.GREEN.textOutline,
                            outlineWidthDp = 2.5.dp
                        )
                        JunglePlayIcon(
                            color = Color.White,
                            modifier = Modifier.size(resumeHeight * 0.42f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(cardWidth * 0.06f))

                // Home + Restart round buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        cardWidth * 0.14f,
                        Alignment.CenterHorizontally
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JungleGlossyCircleButton(
                        style = JungleButtonStyle.BLUE,
                        size = roundBtnSize,
                        onClick = onQuit
                    ) {
                        JungleHomeIcon(
                            color = Color.White,
                            modifier = Modifier.size(roundBtnSize * 0.56f)
                        )
                    }
                    JungleGlossyCircleButton(
                        style = JungleButtonStyle.GREEN,
                        size = roundBtnSize,
                        onClick = onRestart
                    ) {
                        JungleRetryIcon(
                            color = Color.White,
                            modifier = Modifier.size(roundBtnSize * 0.58f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExtraMoveDialogOverlay(
    visible: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    coinBalance: Int? = null,
    extraTime: Boolean = false,
    isNearMiss: Boolean = false,
    targetBadgeText: String? = null
) {
    GameDialogOverlay(visible = visible, onDismissRequest = onDecline) {
        val dimens = MonkeyPopTheme.dimens
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                maxWidth, maxHeight
            )
            val bodyTextSize = (cardWidth.value * 0.068f).coerceIn(16f, 22f).sp
            val badgeTextSize = (cardWidth.value * 0.056f).coerceIn(13f, 17f).sp
            val actionHeight = cardWidth * 0.17f
            val actionTextSize = (cardWidth.value * 0.062f).coerceIn(15f, 20f).sp

            JungleDialogCard(
                title = com.ravlal.monkeypop.game.NearMissPolicy.dialogTitle(isNearMiss, extraTime),
                cardWidth = cardWidth,
                contentTopPadding = cardWidth * 0.17f,
                contentBottomPadding = cardWidth * 0.10f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.032f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.extra_move),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(cardWidth * (if (isNearMiss && targetBadgeText != null) 0.30f else 0.36f))
                            .popInEntrance(delayIndex = 0)
                    )
                    if (isNearMiss && !targetBadgeText.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFFFF176), Color(0xFFFFB300))
                                    )
                                )
                                .border(
                                    width = 2.dp,
                                    color = Color(0xFF9E5100),
                                    shape = RoundedCornerShape(50)
                                )
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                                .popInEntrance(delayIndex = 1),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = targetBadgeText,
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = badgeTextSize,
                                color = Color(0xFF4E2300),
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = if (extraTime && coinBalance != null) {
                            "Get 5 more seconds?\nBalance: ${compactCount(coinBalance)} coins"
                        } else if (extraTime) {
                            "Keep going with +5 seconds!"
                        } else if (coinBalance != null) {
                            "Keep going with +${UserProfileEntity.EXTRA_MOVES_COUNT} moves!\nBalance: ${compactCount(coinBalance)} coins"
                        } else {
                            stringResource(id = R.string.txt_ad_extra_moves)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = bodyTextSize,
                        lineHeight = bodyTextSize * 1.18f,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    val primary = Modifier.fillMaxWidth(0.80f).popInEntrance(delayIndex = 1)
                    if (coinBalance != null) {
                        JungleGlossyPillButton(
                            style = JungleButtonStyle.GREEN,
                            onClick = onAccept,
                            height = actionHeight,
                            modifier = primary
                        ) {
                            OutlinedBalooText(
                                text = if (extraTime) {
                                    "+5s • ${UserProfileEntity.EXTRA_MOVES_PRICE} coins"
                                } else {
                                    "+${UserProfileEntity.EXTRA_MOVES_COUNT} Moves • ${UserProfileEntity.EXTRA_MOVES_PRICE} coins"
                                },
                                fontSize = actionTextSize,
                                fillColor = JungleButtonStyle.GREEN.textColor,
                                outlineColor = JungleButtonStyle.GREEN.textOutline,
                                outlineWidthDp = 2.dp
                            )
                        }
                    } else {
                        JungleWatchAdButton(
                            onClick = onAccept,
                            height = actionHeight,
                            modifier = primary,
                            fontSize = actionTextSize,
                            label = com.ravlal.monkeypop.game.NearMissPolicy.watchAdButtonLabel(
                                extraTime = extraTime,
                                extraMovesCount = UserProfileEntity.EXTRA_MOVES_COUNT
                            )
                        )
                    }
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.RED,
                        onClick = onDecline,
                        height = actionHeight,
                        modifier = Modifier
                            .fillMaxWidth(0.80f)
                            .popInEntrance(delayIndex = 2)
                    ) {
                        OutlinedBalooText(
                            text = if (coinBalance != null) "Skip" else "Quit",
                            fontSize = actionTextSize,
                            fillColor = JungleButtonStyle.RED.textColor,
                            outlineColor = JungleButtonStyle.RED.textOutline,
                            outlineWidthDp = 2.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WinDialogOverlay(
    data: WinDialogData?,
    onStarPop: () -> Unit,
    onScoreTickStart: () -> Unit,
    onNextClick: () -> Unit,
    onHomeClick: () -> Unit = onNextClick,
    onBonusAdClick: () -> Unit = {}
) {
    GameDialogOverlay(visible = data != null, onDismissRequest = {}) {
        if (data == null) return@GameDialogOverlay
        val dimens = MonkeyPopTheme.dimens
        val context = LocalContext.current

        val isPreview = LocalInspectionMode.current
        val animatedScore = remember(data, isPreview) {
            Animatable(if (isPreview) data.score.toFloat() else (data.score - 150).coerceAtLeast(0).toFloat())
        }
        val star1 = remember(data, isPreview) { Animatable(if (isPreview && data.stars >= 1) 1f else 0f) }
        val star2 = remember(data, isPreview) { Animatable(if (isPreview && data.stars >= 2) 1f else 0f) }
        val star3 = remember(data, isPreview) { Animatable(if (isPreview && data.stars >= 3) 1f else 0f) }
        val burst1 = remember(data) { Animatable(0f) }
        val burst2 = remember(data) { Animatable(0f) }
        val burst3 = remember(data) { Animatable(0f) }
        val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }

        LaunchedEffect(data) {
            launch {
                delay(500L)
                onScoreTickStart()
                animatedScore.animateTo(
                    targetValue = data.score.toFloat(),
                    animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
                )
            }
            if (data.stars >= 1) {
                launch {
                    delay(700L)
                    onStarPop()
                    launch { burst1.animateTo(1f, tween(380)) }
                    star1.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                    )
                }
            }
            if (data.stars >= 2) {
                launch {
                    delay(1000L)
                    onStarPop()
                    launch { burst2.animateTo(1f, tween(380)) }
                    star2.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                    )
                }
            }
            if (data.stars >= 3) {
                launch {
                    delay(1300L)
                    onStarPop()
                    launch { burst3.animateTo(1f, tween(380)) }
                    star3.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                    )
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.wideWidth,
                maxWidth, maxHeight
            )
            val smallStarSize = cardWidth * 0.23f
            val bigStarSize = cardWidth * 0.295f
            val scoreLabelSize = (cardWidth.value * 0.068f).coerceIn(16f, 22f).sp
            val scoreValueSize = (cardWidth.value * 0.118f).coerceIn(28f, 40f).sp
            val rewardTextSize = (cardWidth.value * 0.062f).coerceIn(15f, 20f).sp
            val rewardIconSize = cardWidth * 0.115f
            val homeBtnSize = cardWidth * 0.19f
            val nextBtnHeight = cardWidth * 0.175f
            val nextTextSize = (cardWidth.value * 0.082f).coerceIn(20f, 27f).sp

            JungleDialogCard(
                title = "Level ${data.level} Cleared!",
                cardWidth = cardWidth,
                contentTopPadding = cardWidth * 0.165f,
                contentBottomPadding = cardWidth * 0.095f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                // 3 glossy golden stars (center largest and slightly raised)
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(top = cardWidth * 0.02f)
                ) {
                    WinStarSlot(
                        size = smallStarSize,
                        starProgress = star1.value,
                        burstProgress = burst1.value
                    )
                    WinStarSlot(
                        size = bigStarSize,
                        starProgress = star2.value,
                        burstProgress = burst2.value,
                        modifier = Modifier
                            .offset(y = -bigStarSize * 0.14f)
                            .padding(horizontal = 2.dp)
                    )
                    WinStarSlot(
                        size = smallStarSize,
                        starProgress = star3.value,
                        burstProgress = burst3.value
                    )
                }

                Spacer(modifier = Modifier.height(cardWidth * 0.025f))

                // Score pill card
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .clip(RoundedCornerShape(cardWidth * 0.06f))
                        .background(
                            Brush.verticalGradient(
                                listOf(JunglePalette.RecessedPillTopShadow.copy(alpha = 0.7f), JunglePalette.RecessedPillBg)
                            )
                        )
                        .padding(vertical = cardWidth * 0.03f, horizontal = cardWidth * 0.04f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(id = R.string.txt_score),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = scoreLabelSize,
                        color = JunglePalette.TextDark,
                        maxLines = 1
                    )
                    Text(
                        text = numberFormat.format(animatedScore.value.toInt()),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = scoreValueSize,
                        color = JunglePalette.TextDark,
                        maxLines = 1,
                        softWrap = false,
                        lineHeight = scoreValueSize * 1.0f
                    )
                }

                Spacer(modifier = Modifier.height(cardWidth * 0.04f))

                // Coin reward, shown with the game's banana art.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.035f, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (data.coinReward > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(JunglePalette.RecessedPillBg)
                                .padding(
                                    start = cardWidth * 0.028f,
                                    end = cardWidth * 0.042f,
                                    top = cardWidth * 0.015f,
                                    bottom = cardWidth * 0.015f
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.018f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.banana_coin),
                                contentDescription = "Coins earned",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(rewardIconSize)
                            )
                            Text(
                                text = "+${data.coinReward}",
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = rewardTextSize,
                                color = JunglePalette.TextDark,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(cardWidth * if (data.bonusAdAvailable || data.bonusAdClaimed) 0.036f else 0.055f))

                if (data.bonusAdAvailable && !data.bonusAdClaimed && data.bonusAdAmount > 0) {
                    val bonusBtnHeight = cardWidth * 0.145f
                    val bonusTextSize = (cardWidth.value * 0.062f).coerceIn(15f, 20f).sp
                    val adButtonStyle = if (!data.bonusAdLoading) JungleButtonStyle.BLUE else JungleButtonStyle.DISABLED
                    JungleGlossyPillButton(
                        style = adButtonStyle,
                        onClick = onBonusAdClick,
                        height = bonusBtnHeight,
                        enabled = !data.bonusAdLoading,
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .popInEntrance(delayIndex = 2, initialDelayMs = 150L)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.02f)
                        ) {
                            JunglePlayIcon(
                                color = Color.White,
                                modifier = Modifier.size(bonusBtnHeight * 0.36f)
                            )
                            OutlinedBalooText(
                                text = if (data.bonusAdLoading) "Loading…" else "Watch Ad",
                                fontSize = bonusTextSize,
                                fillColor = adButtonStyle.textColor,
                                outlineColor = adButtonStyle.textOutline,
                                outlineWidthDp = 2.dp
                            )
                            if (!data.bonusAdLoading) {
                                Image(
                                    painter = painterResource(id = R.drawable.banana_coin),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(cardWidth * 0.082f)
                                )
                                OutlinedBalooText(
                                    text = "+${data.bonusAdAmount}",
                                    fontSize = bonusTextSize,
                                    fillColor = Color(0xFFFFF59D),
                                    outlineColor = adButtonStyle.textOutline,
                                    outlineWidthDp = 2.dp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(cardWidth * 0.032f))
                } else if (data.bonusAdClaimed && data.bonusAdAmount > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color(0xFFE5F6D3))
                            .border(1.5.dp, Color(0xFF4CA81D), RoundedCornerShape(percent = 50))
                            .padding(
                                horizontal = cardWidth * 0.045f,
                                vertical = cardWidth * 0.016f
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.018f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.banana_coin),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(cardWidth * 0.075f)
                        )
                        Text(
                            text = "+${data.bonusAdAmount} Bonus Added!",
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (cardWidth.value * 0.052f).coerceIn(13f, 17f).sp,
                            color = Color(0xFF1F6E08),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(cardWidth * 0.032f))
                }

                val isFinalLevel = data.level >= UserProfileEntity.TOTAL_LEVELS
                if (isFinalLevel) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color(0xFFFFF3C4))
                            .border(1.5.dp, Color(0xFFD99A00), RoundedCornerShape(percent = 50))
                            .padding(
                                horizontal = cardWidth * 0.045f,
                                vertical = cardWidth * 0.016f
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "More levels coming soon!",
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (cardWidth.value * 0.05f).coerceIn(13f, 16f).sp,
                            color = Color(0xFF7A4B00),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(cardWidth * 0.032f))
                }

                // Bottom buttons: blue Home + orange Share + green Next ▶ (or Done on final level)
                Row(
                    modifier = Modifier.fillMaxWidth(0.95f),
                    horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.032f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JungleGlossyCircleButton(
                        style = JungleButtonStyle.BLUE,
                        size = homeBtnSize,
                        onClick = onHomeClick
                    ) {
                        JungleHomeIcon(
                            color = Color.White,
                            modifier = Modifier.size(homeBtnSize * 0.56f)
                        )
                    }
                    JungleGlossyCircleButton(
                        style = JungleButtonStyle.ORANGE,
                        size = homeBtnSize,
                        onClick = { ShareChallenge.shareLevelWin(context, data.level, data.score, data.stars) }
                    ) {
                        JungleShareIcon(
                            color = Color.White,
                            modifier = Modifier.size(homeBtnSize * 0.54f)
                        )
                    }
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.GREEN,
                        onClick = onNextClick,
                        height = nextBtnHeight,
                        modifier = Modifier
                            .weight(1f)
                            .popInEntrance(delayIndex = 3, initialDelayMs = 200L)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.025f)
                        ) {
                            OutlinedBalooText(
                                text = if (isFinalLevel) "Done" else "Next",
                                fontSize = nextTextSize,
                                fillColor = JungleButtonStyle.GREEN.textColor,
                                outlineColor = JungleButtonStyle.GREEN.textOutline,
                                outlineWidthDp = 2.5.dp
                            )
                            if (!isFinalLevel) {
                                JunglePlayIcon(
                                    color = Color.White,
                                    modifier = Modifier.size(nextBtnHeight * 0.42f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WinStarSlot(
    size: Dp,
    starProgress: Float,
    burstProgress: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.star_bg),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        // Sparkle burst ring when star lands
        if (burstProgress > 0.01f && burstProgress < 0.99f) {
            repeat(8) { idx ->
                val angleRad = Math.toRadians(idx * 45.0)
                val dist = size * (0.28f + burstProgress * 0.72f)
                Image(
                    painter = painterResource(id = R.drawable.sparkle),
                    contentDescription = null,
                    modifier = Modifier
                        .size(size * 0.28f)
                        .offset(
                            x = dist * cos(angleRad).toFloat(),
                            y = dist * sin(angleRad).toFloat()
                        )
                        .graphicsLayer {
                            alpha = (1f - burstProgress).coerceIn(0f, 1f)
                            scaleX = 0.6f + burstProgress * 1.3f
                            scaleY = 0.6f + burstProgress * 1.3f
                            rotationZ = burstProgress * 180f
                        }
                )
            }
        }
        if (starProgress > 0.01f) {
            Image(
                painter = painterResource(id = R.drawable.star),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = starProgress
                        scaleY = starProgress
                        alpha = starProgress.coerceIn(0f, 1f)
                    }
            )
        }
    }
}

@Composable
fun LossDialogOverlay(
    visible: Boolean,
    onShow: () -> Unit,
    onDismissed: () -> Unit,
    onRetry: () -> Unit = onDismissed,
    boardBlocked: Boolean = false,
    balanceLost: Boolean = false,
    bombBlasted: Boolean = false
) {
    LaunchedEffect(visible) {
        if (visible) {
            onShow()
        }
    }

    GameDialogOverlay(visible = visible, onDismissRequest = {}) {
        val dimens = MonkeyPopTheme.dimens
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                maxWidth, maxHeight
            )
            val bodySize = (cardWidth.value * 0.068f).coerceIn(17f, 22f).sp
            val roundBtnSize = cardWidth * 0.205f

            JungleDialogCard(
                title = if (balanceLost) "Balance Lost!" else if (boardBlocked) "Board Blocked!" else "Out of Moves!",
                cardWidth = cardWidth,
                contentTopPadding = cardWidth * 0.17f,
                contentBottomPadding = cardWidth * 0.10f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Text(
                    text = when {
                        bombBlasted -> "A bomb exploded!\nTry again?"
                        balanceLost -> "The sides exceeded the balance limit.\nTry again?"
                        boardBlocked -> "The bubbles reached the shooter!\nTry again?"
                        else -> "No more moves!\nKeep playing?"
                    },
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = bodySize,
                    lineHeight = bodySize * 1.24f,
                    color = JunglePalette.TextDark,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(cardWidth * 0.075f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.14f, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JungleGlossyCircleButton(
                        style = JungleButtonStyle.BLUE,
                        size = roundBtnSize,
                        onClick = onDismissed
                    ) {
                        JungleHomeIcon(
                            color = Color.White,
                            modifier = Modifier.size(roundBtnSize * 0.56f)
                        )
                    }

                    JungleGlossyCircleButton(
                        style = JungleButtonStyle.GREEN,
                        size = roundBtnSize,
                        onClick = onRetry
                    ) {
                        JungleRetryIcon(
                            color = Color.White,
                            modifier = Modifier.size(roundBtnSize * 0.58f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuitGameDialogOverlay(
    visible: Boolean,
    onCancel: () -> Unit,
    onConfirmQuit: () -> Unit
) {
    GameDialogOverlay(visible = visible, onDismissRequest = onCancel) {
        val dimens = MonkeyPopTheme.dimens
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                maxWidth, maxHeight
            )
            val bodySize = (cardWidth.value * 0.064f).coerceIn(16f, 21f).sp
            val pillHeight = cardWidth * 0.165f
            val btnTextSize = (cardWidth.value * 0.068f).coerceIn(17f, 22f).sp

            JungleDialogCard(
                title = "Quit Game?",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onCancel,
                contentTopPadding = cardWidth * 0.19f,
                contentBottomPadding = cardWidth * 0.105f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Text(
                    text = "Your progress will be lost.",
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = bodySize,
                    color = JunglePalette.TextDark,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(cardWidth * 0.085f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.045f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.ORANGE,
                        onClick = onCancel,
                        height = pillHeight,
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedBalooText(
                            text = "Cancel",
                            fontSize = btnTextSize,
                            fillColor = JungleButtonStyle.ORANGE.textColor,
                            outlineColor = JungleButtonStyle.ORANGE.textOutline,
                            outlineWidthDp = 1.5.dp
                        )
                    }

                    JungleGlossyPillButton(
                        style = JungleButtonStyle.RED,
                        onClick = onConfirmQuit,
                        height = pillHeight,
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedBalooText(
                            text = "Quit",
                            fontSize = btnTextSize,
                            fillColor = JungleButtonStyle.RED.textColor,
                            outlineColor = JungleButtonStyle.RED.textOutline,
                            outlineWidthDp = 2.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WinSaveFailedDialogOverlay(
    visible: Boolean,
    onRetry: () -> Unit,
    onExitToMap: () -> Unit
) {
    GameDialogOverlay(visible = visible, onDismissRequest = {}) {
        val dimens = MonkeyPopTheme.dimens
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                maxWidth, maxHeight
            )
            val bodySize = (cardWidth.value * 0.056f).coerceIn(14f, 18f).sp
            val pillHeight = cardWidth * 0.165f
            val btnTextSize = (cardWidth.value * 0.064f).coerceIn(16f, 21f).sp

            JungleDialogCard(
                title = stringResource(id = R.string.txt_win_save_failed_title),
                cardWidth = cardWidth,
                showCloseButton = false,
                contentTopPadding = cardWidth * 0.18f,
                contentBottomPadding = cardWidth * 0.105f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Text(
                    text = stringResource(id = R.string.txt_win_save_failed_message),
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = bodySize,
                    lineHeight = bodySize * 1.25f,
                    color = JunglePalette.TextDark,
                    textAlign = TextAlign.Center,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(cardWidth * 0.08f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.045f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.ORANGE,
                        onClick = onExitToMap,
                        height = pillHeight,
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedBalooText(
                            text = stringResource(id = R.string.txt_map),
                            fontSize = btnTextSize,
                            fillColor = JungleButtonStyle.ORANGE.textColor,
                            outlineColor = JungleButtonStyle.ORANGE.textOutline,
                            outlineWidthDp = 1.5.dp
                        )
                    }

                    JungleGlossyPillButton(
                        style = JungleButtonStyle.GREEN,
                        onClick = onRetry,
                        height = pillHeight,
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedBalooText(
                            text = stringResource(id = R.string.txt_retry),
                            fontSize = btnTextSize,
                            fillColor = JungleButtonStyle.GREEN.textColor,
                            outlineColor = JungleButtonStyle.GREEN.textOutline,
                            outlineWidthDp = 2.dp
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Start Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun StartDialogPreview() {
    MonkeyPopTheme {
        StartDialogOverlay(
            data = StartDialogData(
                level = 1,
                titleRes = R.string.txt_level_type_pop,
                targetDrawableRes = R.drawable.target_pop,
                targetCount = 45,
                monkeyDrawableRes = R.drawable.monkey_target_pop
            ),
            onShow = {},
            onDismissed = {}
        )
    }
}

@Preview(name = "Tutorial Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun TutorialDialogPreview() {
    MonkeyPopTheme {
        TutorialDialogOverlay(
            data = TutorialDialogData(
                tutorial = LevelTutorial.SHOOT_BUBBLE,
                textRes = R.string.txt_tutorial_shoot,
                imageRes = R.drawable.tutorial_shoot
            ),
            onPlayClick = {}
        )
    }
}

@Preview(name = "Pause Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun PauseDialogPreview() {
    MonkeyPopTheme {
        PauseDialogOverlay(
            visible = true,
            level = 5,
            musicEnabled = true,
            soundEnabled = true,
            onToggleMusic = {},
            onToggleSound = {},
            onResume = {},
            onQuit = {},
            onRestart = {}
        )
    }
}

@Preview(name = "Ad Extra Move Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun AdExtraMoveDialogPreview() {
    MonkeyPopTheme {
        ExtraMoveDialogOverlay(
            visible = true,
            onAccept = {},
            onDecline = {}
        )
    }
}

@Preview(name = "Win Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun WinDialogPreview() {
    MonkeyPopTheme {
        WinDialogOverlay(
            data = WinDialogData(
                level = 5,
                score = 12450,
                stars = 3
            ),
            onStarPop = {},
            onScoreTickStart = {},
            onNextClick = {},
            onHomeClick = {}
        )
    }
}

@Preview(name = "Win Dialog (Bonus Ad)", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun WinDialogBonusAdPreview() {
    MonkeyPopTheme {
        WinDialogOverlay(
            data = WinDialogData(
                level = 5,
                score = 12450,
                stars = 3,
                coinReward = 3,
                bonusAdAmount = 7,
                bonusAdAvailable = true
            ),
            onStarPop = {},
            onScoreTickStart = {},
            onNextClick = {},
            onHomeClick = {},
            onBonusAdClick = {}
        )
    }
}

@Preview(name = "Win Dialog (Bonus Claimed)", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun WinDialogBonusClaimedPreview() {
    MonkeyPopTheme {
        WinDialogOverlay(
            data = WinDialogData(
                level = 5,
                score = 12450,
                stars = 3,
                coinReward = 10,
                bonusAdAmount = 7,
                bonusAdAvailable = false,
                bonusAdClaimed = true
            ),
            onStarPop = {},
            onScoreTickStart = {},
            onNextClick = {},
            onHomeClick = {},
            onBonusAdClick = {}
        )
    }
}

@Preview(name = "Loss Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun LossDialogPreview() {
    MonkeyPopTheme {
        LossDialogOverlay(
            visible = true,
            onShow = {},
            onDismissed = {},
            onRetry = {}
        )
    }
}

@Preview(name = "Quit Game Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun QuitGameDialogPreview() {
    MonkeyPopTheme {
        QuitGameDialogOverlay(
            visible = true,
            onCancel = {},
            onConfirmQuit = {}
        )
    }
}
