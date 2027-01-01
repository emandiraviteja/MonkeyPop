package com.ravlal.monkeypop.ui.dialogs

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
    onDecline: () -> Unit,
    onBuyWithCoins: () -> Unit = {},
    onWatchAd: () -> Unit = {},
    coinBalance: Int? = null,
    canWatchAd: Boolean = false,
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
            val hasBothOffers = coinBalance != null && canWatchAd
            val hasNearMissBadge = isNearMiss && !targetBadgeText.isNullOrBlank()
            val offerHeadline = if (extraTime) {
                "Add 5 More Seconds!"
            } else {
                "Add ${UserProfileEntity.EXTRA_MOVES_COUNT} More Moves!"
            }
            val offerSubtitle = when {
                isNearMiss -> "So close — keep your streak alive!"
                extraTime -> "Beat the clock and claim victory!"
                else -> "Finish the board and claim victory!"
            }
            val headlineSize = (cardWidth.value * 0.057f).coerceIn(14.5f, 19.5f).sp
            val subtitleSize = (cardWidth.value * 0.039f).coerceIn(11f, 13f).sp
            val badgeTextSize = (cardWidth.value * 0.042f).coerceIn(11f, 13.5f).sp
            val balanceTextSize = (cardWidth.value * 0.044f).coerceIn(12f, 14.5f).sp
            val heroSize = cardWidth * (if (hasNearMissBadge) 0.28f else 0.33f)
            val tileHeight = cardWidth * 0.175f
            val singleButtonHeight = cardWidth * 0.16f
            val priceTextSize = (cardWidth.value * 0.066f).coerceIn(17f, 22f).sp
            val singleLabelSize = (cardWidth.value * 0.056f).coerceIn(15f, 18.5f).sp

            JungleDialogCard(
                title = com.ravlal.monkeypop.game.NearMissPolicy.dialogTitle(isNearMiss, extraTime),
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDecline,
                contentTopPadding = cardWidth * 0.168f,
                contentBottomPadding = cardWidth * 0.095f,
                contentHorizontalPadding = cardWidth * 0.108f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.028f)
                ) {
                    // Premium inset offer showcase card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFFFFFEF8),
                                        Color(0xFFFFF4D6),
                                        Color(0xFFFDE3A8)
                                    )
                                )
                            )
                            .border(
                                width = 1.6.dp,
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xFFF0C97B), Color(0xFFD09742))
                                ),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(
                                top = cardWidth * 0.032f,
                                bottom = cardWidth * 0.038f,
                                start = cardWidth * 0.036f,
                                end = cardWidth * 0.036f
                            )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(cardWidth * 0.018f)
                        ) {
                            if (extraTime) {
                                ExtraTimeHeroMedallion(
                                    size = heroSize,
                                    bonusLabel = "+5s",
                                    modifier = Modifier.popInEntrance(delayIndex = 0)
                                )
                            } else {
                                ExtraMovesHeroShowcase(
                                    size = heroSize,
                                    modifier = Modifier.popInEntrance(delayIndex = 0)
                                )
                            }

                            if (hasNearMissBadge) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFFFFF176), Color(0xFFFFB300))
                                            )
                                        )
                                        .border(
                                            width = 1.6.dp,
                                            color = Color(0xFF9E5100),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 3.dp)
                                        .popInEntrance(delayIndex = 1),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = targetBadgeText,
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = badgeTextSize,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        color = Color(0xFF4E2300),
                                        maxLines = 1
                                    )
                                }
                            }

                            Text(
                                text = offerHeadline,
                                modifier = Modifier.fillMaxWidth(),
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = headlineSize,
                                lineHeight = headlineSize * 1.1f,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                color = JunglePalette.TextDark,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            Text(
                                text = offerSubtitle,
                                modifier = Modifier.fillMaxWidth(),
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = subtitleSize,
                                lineHeight = subtitleSize * 1.15f,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                color = Color(0xFF8C5A2B),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }

                    // Anchored balance bar
                    if (coinBalance != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x66F3CFA0))
                                .border(
                                    width = 1.dp,
                                    color = Color(0x99CFA063),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Your balance",
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = subtitleSize,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                color = Color(0xFF7B4A22),
                                maxLines = 1
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFFFFFCF0), Color(0xFFFFEAB5))
                                        )
                                    )
                                    .border(
                                        width = 1.4.dp,
                                        color = Color(0xFFC9933B),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 9.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.banana_coin),
                                    contentDescription = "Bananas",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size((cardWidth * 0.052f).coerceIn(15.dp, 19.dp))
                                )
                                Text(
                                    text = compactCount(coinBalance),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = balanceTextSize,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    color = Color(0xFF4E2300),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (hasBothOffers) {
                        // Side-by-side glossy 3D choice cards with BEST badge on free ad option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .popInEntrance(delayIndex = 1),
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.030f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ContinueChoiceTile(
                                style = JungleButtonStyle.GREEN,
                                height = tileHeight,
                                onClick = onBuyWithCoins,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.banana_coin),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size((cardWidth * 0.068f).coerceIn(20.dp, 26.dp))
                                    )
                                    OutlinedBalooText(
                                        text = "${UserProfileEntity.EXTRA_MOVES_PRICE}",
                                        fontSize = priceTextSize,
                                        fillColor = JungleButtonStyle.GREEN.textColor,
                                        outlineColor = JungleButtonStyle.GREEN.textOutline,
                                        outlineWidthDp = 2.dp
                                    )
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                ContinueChoiceTile(
                                    style = JungleButtonStyle.BLUE,
                                    height = tileHeight,
                                    onClick = onWatchAd,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AdPlayBadgeIcon(
                                            size = (cardWidth * 0.060f).coerceIn(18.dp, 23.dp)
                                        )
                                        OutlinedBalooText(
                                            text = "FREE",
                                            fontSize = priceTextSize,
                                            fillColor = Color(0xFFFFF59D),
                                            outlineColor = JungleButtonStyle.BLUE.textOutline,
                                            outlineWidthDp = 2.dp
                                        )
                                    }
                                }
                                // Floating golden BEST badge tucked onto the top lip of the free option
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .offset(y = (-8).dp)
                                        .zIndex(1f)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFFFF59D), Color(0xFFFFC107), Color(0xFFF57F17))
                                            )
                                        )
                                        .border(1.2.dp, Color(0xFF5A2A00), RoundedCornerShape(50))
                                        .padding(horizontal = 8.dp, vertical = 1.5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "BEST",
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = (cardWidth.value * 0.032f).coerceIn(9f, 11f).sp,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        color = Color(0xFF4A2000),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else if (coinBalance != null) {
                        JungleGlossyPillButton(
                            style = JungleButtonStyle.GREEN,
                            onClick = onBuyWithCoins,
                            height = singleButtonHeight,
                            modifier = Modifier
                                .fillMaxWidth(0.90f)
                                .popInEntrance(delayIndex = 1)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.banana_coin),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size((cardWidth * 0.066f).coerceIn(20.dp, 25.dp))
                                )
                                OutlinedBalooText(
                                    text = "${UserProfileEntity.EXTRA_MOVES_PRICE}",
                                    fontSize = singleLabelSize,
                                    fillColor = JungleButtonStyle.GREEN.textColor,
                                    outlineColor = JungleButtonStyle.GREEN.textOutline,
                                    outlineWidthDp = 2.dp
                                )
                            }
                        }
                    } else if (canWatchAd) {
                        JungleGlossyPillButton(
                            style = JungleButtonStyle.BLUE,
                            onClick = onWatchAd,
                            height = singleButtonHeight,
                            modifier = Modifier
                                .fillMaxWidth(0.90f)
                                .popInEntrance(delayIndex = 1)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                AdPlayBadgeIcon(
                                    size = (cardWidth * 0.064f).coerceIn(19.dp, 24.dp)
                                )
                                OutlinedBalooText(
                                    text = "FREE",
                                    fontSize = singleLabelSize,
                                    fillColor = Color(0xFFFFF59D),
                                    outlineColor = JungleButtonStyle.BLUE.textOutline,
                                    outlineWidthDp = 2.dp
                                )
                            }
                        }
                    }

                    // Compact glossy red Quit pill (same size as before)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        JungleButtonStyle.RED.top,
                                        JungleButtonStyle.RED.mid,
                                        JungleButtonStyle.RED.bottom
                                    )
                                )
                            )
                            .border(1.4.dp, JungleButtonStyle.RED.border, RoundedCornerShape(50))
                            .clickable(
                                role = Role.Button,
                                onClick = onDecline
                            )
                            .padding(horizontal = 28.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedBalooText(
                            text = "Quit",
                            fontSize = (cardWidth.value * 0.044f).coerceIn(12.5f, 15f).sp,
                            fillColor = JungleButtonStyle.RED.textColor,
                            outlineColor = JungleButtonStyle.RED.textOutline,
                            outlineWidthDp = 1.6.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtraMovesHeroShowcase(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "extraMovesGlow")
    val rayAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "movesRayRotation"
    )
    Box(
        modifier = modifier.size(size * 1.18f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawHeroSunburst(rayAngle = rayAngle, accent = Color(0xFFFFD54F))
        }
        Image(
            painter = painterResource(id = R.drawable.extra_move),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size)
        )
    }
}

@Composable
private fun ExtraTimeHeroMedallion(
    size: Dp,
    bonusLabel: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "extraTimeHero")
    val rayAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "timeRayRotation"
    )
    val badgePulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bonusBadgePulse"
    )
    Box(
        modifier = modifier.size(size * 1.18f),
        contentAlignment = Alignment.Center
    ) {
        // Rotating sunburst rays + warm golden halo + custom vector stopwatch
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawHeroSunburst(rayAngle = rayAngle, accent = Color(0xFFFFCA28))

            val cx = this.size.width * 0.48f
            val cy = this.size.height * 0.54f
            val r = this.size.minDimension * 0.34f
            val center = Offset(cx, cy)
            val outline = Color(0xFF4A2006)
            val outlineW = (r * 0.085f).coerceAtLeast(2.2.dp.toPx())

            // Soft ground shadow under medallion
            drawCircle(
                color = Color(0x38502404),
                radius = r * 1.02f,
                center = Offset(cx, cy + r * 0.13f)
            )

            // Side angled pusher ears
            for (angleDeg in listOf(-42f, 42f)) {
                rotate(degrees = angleDeg, pivot = center) {
                    val earW = r * 0.30f
                    val earH = r * 0.22f
                    val earLeft = cx - earW * 0.5f
                    val earTop = cy - r * 1.18f
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(earLeft - outlineW * 0.5f, earTop - outlineW * 0.5f),
                        size = Size(earW + outlineW, earH + outlineW),
                        cornerRadius = CornerRadius(earH * 0.45f, earH * 0.45f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFFFF4A3), Color(0xFFFFB300), Color(0xFFC86A00)),
                            startY = earTop,
                            endY = earTop + earH
                        ),
                        topLeft = Offset(earLeft, earTop),
                        size = Size(earW, earH),
                        cornerRadius = CornerRadius(earH * 0.42f, earH * 0.42f)
                    )
                }
            }

            // Top crown stem & gold loop ring
            val ringCenter = Offset(cx, cy - r * 1.24f)
            drawCircle(
                color = outline,
                radius = r * 0.19f,
                center = ringCenter,
                style = Stroke(width = r * 0.12f + outlineW * 0.7f)
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFF7B2), Color(0xFFFFC107), Color(0xFFB85E00))
                ),
                radius = r * 0.19f,
                center = ringCenter,
                style = Stroke(width = r * 0.105f)
            )
            val stemW = r * 0.24f
            val stemH = r * 0.24f
            val stemTop = cy - r * 1.15f
            drawRoundRect(
                color = outline,
                topLeft = Offset(cx - stemW * 0.5f - outlineW * 0.4f, stemTop - outlineW * 0.3f),
                size = Size(stemW + outlineW * 0.8f, stemH + outlineW * 0.6f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFFC86A00), Color(0xFFFFF4A3), Color(0xFFE08800)),
                    startX = cx - stemW * 0.5f,
                    endX = cx + stemW * 0.5f
                ),
                topLeft = Offset(cx - stemW * 0.5f, stemTop),
                size = Size(stemW, stemH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            // Outer dark espresso outline + 3D beveled gold bezel
            drawCircle(color = outline, radius = r * 1.04f, center = center)
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFF8B8), Color(0xFFFFC61E), Color(0xFFB85D00)),
                    startY = cy - r,
                    endY = cy + r
                ),
                radius = r * 0.98f,
                center = center
            )
            // Metallic top specular arc on gold bezel
            drawArc(
                color = Color.White.copy(alpha = 0.65f),
                startAngle = -148f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.90f, cy - r * 0.90f),
                size = Size(r * 1.80f, r * 1.80f),
                style = Stroke(width = r * 0.08f, cap = StrokeCap.Round)
            )

            // Inner espresso groove + crisp ivory clock dial
            val faceR = r * 0.78f
            drawCircle(color = Color(0xFF7B3E07), radius = faceR * 1.045f, center = center)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFF9E6), Color(0xFFF6DFAB)),
                    center = Offset(cx - faceR * 0.18f, cy - faceR * 0.22f),
                    radius = faceR * 1.35f
                ),
                radius = faceR,
                center = center
            )

            // Active emerald countdown sweep wedge (+5s energy)
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0x4481C784),
                        Color(0x9943A047),
                        Color(0xCC2E7D32),
                        Color(0x4481C784)
                    ),
                    center = center
                ),
                startAngle = -90f,
                sweepAngle = 240f,
                useCenter = true,
                topLeft = Offset(cx - faceR * 0.92f, cy - faceR * 0.92f),
                size = Size(faceR * 1.84f, faceR * 1.84f)
            )
            // Bright emerald outer arc rim
            drawArc(
                color = Color(0xFF2E9E1E),
                startAngle = -90f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(cx - faceR * 0.89f, cy - faceR * 0.89f),
                size = Size(faceR * 1.78f, faceR * 1.78f),
                style = Stroke(width = faceR * 0.085f, cap = StrokeCap.Round)
            )

            // Crisp 12-hour dial ticks
            for (i in 0 until 12) {
                val rad = Math.toRadians((i * 30 - 90).toDouble())
                val cardinal = i % 3 == 0
                val inner = faceR * if (cardinal) 0.72f else 0.81f
                val outer = faceR * 0.92f
                drawLine(
                    color = if (cardinal) Color(0xFF4A2006) else Color(0xFF9C6B37),
                    start = Offset(
                        cx + (cos(rad) * inner).toFloat(),
                        cy + (sin(rad) * inner).toFloat()
                    ),
                    end = Offset(
                        cx + (cos(rad) * outer).toFloat(),
                        cy + (sin(rad) * outer).toFloat()
                    ),
                    strokeWidth = if (cardinal) faceR * 0.085f else faceR * 0.045f,
                    cap = StrokeCap.Round
                )
            }

            // Stopwatch hands
            drawLine(
                color = Color(0xFF4A2006),
                start = center,
                end = Offset(cx, cy - faceR * 0.56f),
                strokeWidth = faceR * 0.105f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFC62828),
                start = center,
                end = Offset(cx + faceR * 0.44f, cy - faceR * 0.18f),
                strokeWidth = faceR * 0.085f,
                cap = StrokeCap.Round
            )

            // Glossy ruby center cap
            drawCircle(color = outline, radius = faceR * 0.135f, center = center)
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFFFF8A80), Color(0xFFD32F2F))),
                radius = faceR * 0.105f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = faceR * 0.036f,
                center = Offset(cx - faceR * 0.03f, cy - faceR * 0.035f)
            )

            // Curved glass sheen highlight over dial
            drawArc(
                color = Color.White.copy(alpha = 0.34f),
                startAngle = -155f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(cx - faceR * 0.72f, cy - faceR * 0.76f),
                size = Size(faceR * 1.44f, faceR * 1.25f),
                style = Stroke(width = faceR * 0.12f, cap = StrokeCap.Round)
            )

            // Crisp 4-point sparkle stars around top-left and top-right
            drawFourPointSparkle(
                center = Offset(cx - r * 1.12f, cy - r * 0.68f),
                radius = r * 0.21f,
                color = Color(0xFFFFF59D)
            )
            drawFourPointSparkle(
                center = Offset(cx + r * 1.08f, cy - r * 0.76f),
                radius = r * 0.16f,
                color = Color(0xFFFFFFFF)
            )
        }

        // Floating glossy emerald "+5s" badge anchored at bottom-right rim
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = size * 0.02f, bottom = size * 0.08f)
                .graphicsLayer {
                    scaleX = badgePulse
                    scaleY = badgePulse
                    rotationZ = -7f
                }
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFA6F038), Color(0xFF39B500), Color(0xFF1D7A00))
                    )
                )
                .border(2.dp, Color(0xFF2B1404), CircleShape)
                .padding(1.5.dp)
                .border(1.dp, Color(0xCCFFFFFF), CircleShape)
                .padding(horizontal = 9.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            OutlinedBalooText(
                text = bonusLabel,
                fontSize = (size.value * 0.18f).coerceIn(13f, 19f).sp,
                fillColor = Color.White,
                outlineColor = Color(0xFF145200),
                outlineWidthDp = 2.dp
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeroSunburst(
    rayAngle: Float,
    accent: Color
) {
    val c = Offset(size.width * 0.5f, size.height * 0.52f)
    val maxR = size.minDimension * 0.52f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = 0.52f),
                accent.copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = c,
            radius = maxR
        ),
        radius = maxR,
        center = c
    )
    rotate(degrees = rayAngle, pivot = c) {
        val rayCount = 12
        val step = 360f / rayCount
        for (i in 0 until rayCount) {
            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                    center = c,
                    radius = maxR * 0.96f
                ),
                startAngle = i * step,
                sweepAngle = step * 0.42f,
                useCenter = true,
                topLeft = Offset(c.x - maxR * 0.96f, c.y - maxR * 0.96f),
                size = Size(maxR * 1.92f, maxR * 1.92f)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = Color(0x55B86E00))
    drawPath(path = path, color = color)
}

@Composable
private fun ContinueChoiceTile(
    style: JungleButtonStyle,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "choiceTileScale"
    )
    Box(
        modifier = modifier
            .height(height.coerceAtLeast(52.dp))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val rad = h * 0.48f
            val borderW = (h * 0.052f).coerceAtLeast(2.4f)
            val lipOffset = h * 0.095f

            // Ground shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.24f),
                topLeft = Offset(0f, lipOffset * 0.9f),
                size = Size(w, h - lipOffset * 0.5f),
                cornerRadius = CornerRadius(rad, rad)
            )
            // Bottom 3D lip
            drawRoundRect(
                color = style.lip,
                topLeft = Offset(borderW * 0.5f, borderW * 0.5f),
                size = Size(w - borderW, h - borderW),
                cornerRadius = CornerRadius(rad, rad)
            )
            // Glossy face
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(style.top, style.mid, style.bottom),
                    startY = borderW * 0.5f,
                    endY = h - lipOffset
                ),
                topLeft = Offset(borderW * 0.5f, borderW * 0.5f),
                size = Size(w - borderW, h - lipOffset - borderW * 0.2f),
                cornerRadius = CornerRadius(rad, rad)
            )
            // Upper specular highlight
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.48f),
                        Color.White.copy(alpha = 0.08f)
                    ),
                    startY = h * 0.08f,
                    endY = h * 0.38f
                ),
                topLeft = Offset(w * 0.10f, h * 0.08f),
                size = Size(w * 0.80f, h * 0.28f),
                cornerRadius = CornerRadius(rad * 0.85f, rad * 0.85f)
            )
            // Crisp dark border
            drawRoundRect(
                color = style.border,
                topLeft = Offset(borderW * 0.5f, borderW * 0.5f),
                size = Size(w - borderW, h - borderW),
                cornerRadius = CornerRadius(rad, rad),
                style = Stroke(width = borderW)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
                .padding(bottom = height * 0.08f),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
private fun AdPlayBadgeIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = h * 0.24f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(0f, h * 0.12f),
            size = Size(w, h * 0.76f),
            cornerRadius = CornerRadius(r, r)
        )
        drawRoundRect(
            color = Color(0xFF0A4A7E),
            topLeft = Offset(0f, h * 0.12f),
            size = Size(w, h * 0.76f),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = (w * 0.08f).coerceAtLeast(1.5f))
        )
        val triangle = Path().apply {
            moveTo(w * 0.39f, h * 0.31f)
            lineTo(w * 0.71f, h * 0.50f)
            lineTo(w * 0.39f, h * 0.69f)
            close()
        }
        drawPath(path = triangle, color = Color(0xFF1565C0))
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
                                contentDescription = "Bananas earned",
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

    GameDialogOverlay(visible = visible, onDismissRequest = onDismissed) {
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

@Preview(name = "Extra Move Dialog (Bananas + Ad)", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun ExtraMoveBothOffersPreview() {
    MonkeyPopTheme {
        ExtraMoveDialogOverlay(
            visible = true,
            coinBalance = 120,
            canWatchAd = true,
            isNearMiss = true,
            targetBadgeText = "Only 2 bananas left!",
            onBuyWithCoins = {},
            onWatchAd = {},
            onDecline = {}
        )
    }
}

@Preview(name = "Extra Time Dialog (Premium)", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun ExtraTimeBothOffersPreview() {
    MonkeyPopTheme {
        ExtraMoveDialogOverlay(
            visible = true,
            coinBalance = 95000,
            canWatchAd = true,
            extraTime = true,
            onBuyWithCoins = {},
            onWatchAd = {},
            onDecline = {}
        )
    }
}

@Preview(name = "Ad Extra Move Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun AdExtraMoveDialogPreview() {
    MonkeyPopTheme {
        ExtraMoveDialogOverlay(
            visible = true,
            canWatchAd = true,
            onWatchAd = {},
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
