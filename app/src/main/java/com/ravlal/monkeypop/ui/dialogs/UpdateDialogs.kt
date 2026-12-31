package com.ravlal.monkeypop.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.BuildConfig
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.services.update.AppUpdateUiState
import com.ravlal.monkeypop.services.update.ReleaseNoteIcon
import com.ravlal.monkeypop.services.update.ReleaseNoteItem
import com.ravlal.monkeypop.services.update.ReleaseNotes
import com.ravlal.monkeypop.services.update.ReleaseNotesCatalog
import com.ravlal.monkeypop.services.update.UpdatePromptPolicy
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import com.ravlal.monkeypop.ui.components.LocalReduceMotionEnabled
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import kotlin.math.roundToInt

/**
 * Friendly MonkeyPop-branded dialog shown when Google Play Store reports a Flexible update
 * is available or ready to restart & install. Never blocks the player from continuing.
 */
@Composable
fun InAppUpdateDialogOverlay(
    state: AppUpdateUiState,
    onUpdateNow: () -> Unit,
    onRestartToInstall: () -> Unit,
    onLater: () -> Unit,
    currentVersionCode: Int = BuildConfig.VERSION_CODE,
    currentVersionName: String = BuildConfig.VERSION_NAME
) {
    val isReady = state is AppUpdateUiState.ReadyToRestart
    val visible = state is AppUpdateUiState.UpdateAvailable || isReady
    val targetVersionCode: Int? = when (state) {
        is AppUpdateUiState.UpdateAvailable -> state.availableVersionCode.takeIf { it > 0 }
        is AppUpdateUiState.ReadyToRestart -> state.availableVersionCode?.takeIf { it > 0 }
        else -> null
    }

    GameDialogOverlay(
        visible = visible,
        onDismissRequest = onLater,
        dismissOnScrimClick = true
    ) {
        val dimens = MonkeyPopTheme.dimens
        val cardWidth = compactDialogWidth(
            dimens.dialog.width,
            dimens.screenWidth,
            dimens.screenHeight
        )
        val badgeText = if (isReady) "READY TO INSTALL" else "NEW UPDATE"
        val headline = if (isReady) "Almost Ready!" else "New Update Available"
        val body = if (isReady) {
            "The new version has finished downloading. Restart now to enjoy the latest levels and improvements."
        } else {
            "A newer version of Monkey Pop is ready on Google Play. It downloads quietly in the background while you play!"
        }
        val primaryLabel = if (isReady) "Restart & Update" else "Update Now"
        val primaryStyle = if (isReady) JungleButtonStyle.ORANGE else JungleButtonStyle.GREEN
        val buttonHeight = (cardWidth * 0.165f).coerceIn(48.dp, 54.dp)
        val primaryTextSize = (cardWidth.value * 0.056f).coerceIn(15f, 18f).sp
        val headlineSize = (cardWidth.value * 0.062f).coerceIn(17f, 21f).sp
        val bodySize = (cardWidth.value * 0.042f).coerceIn(12.5f, 14.5f).sp

        JungleDialogCard(
            title = if (isReady) "Update Ready" else "App Update",
            cardWidth = cardWidth,
            showCloseButton = true,
            onCloseClick = onLater,
            contentTopPadding = cardWidth * 0.19f,
            contentBottomPadding = cardWidth * 0.12f,
            contentHorizontalPadding = cardWidth * 0.105f,
            modifier = Modifier.popInEntrance()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(cardWidth * 0.038f)
            ) {
                MonkeyPopHeroBadge(
                    badgeText = badgeText,
                    badgeColors = if (isReady) {
                        listOf(JunglePalette.StarGoldTop, JunglePalette.StarGoldBottom)
                    } else {
                        listOf(Color(0xFF288C12), Color(0xFF145907))
                    },
                    badgeTextColor = if (isReady) JunglePalette.TextDark else Color.White,
                    iconSize = (cardWidth * 0.27f).coerceIn(78.dp, 96.dp),
                    showReadyGlow = isReady
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFFFFFBF0),
                                    JunglePalette.CreamTop
                                )
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            color = JunglePalette.WoodHighlight.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = headline,
                        style = TextStyle(
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = headlineSize,
                            lineHeight = (headlineSize.value * 1.15f).sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            color = JunglePalette.TextDark
                        ),
                        textAlign = TextAlign.Center
                    )
                    VersionTransitionBadge(
                        currentVersionCode = currentVersionCode,
                        currentVersionName = currentVersionName,
                        targetVersionCode = targetVersionCode,
                        isReady = isReady
                    )
                    Text(
                        text = body,
                        style = TextStyle(
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = bodySize,
                            lineHeight = (bodySize.value * 1.32f).sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            color = JunglePalette.WoodDark
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                // Primary action pill
                JungleGlossyPillButton(
                    style = primaryStyle,
                    onClick = if (isReady) onRestartToInstall else onUpdateNow,
                    height = buttonHeight,
                    modifier = Modifier.fillMaxWidth(0.96f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UpdateArrowIcon(
                            color = Color.White,
                            pointingUp = isReady,
                            modifier = Modifier.size(20.dp)
                        )
                        OutlinedBalooText(
                            text = primaryLabel,
                            fontSize = primaryTextSize,
                            fillColor = primaryStyle.textColor,
                            outlineColor = primaryStyle.textOutline,
                            outlineWidthDp = 1.8.dp
                        )
                    }
                }

                // Subtle non-blocking "Later" action
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(JunglePalette.RecessedPillBg.copy(alpha = 0.72f))
                        .border(
                            width = 1.dp,
                            color = JunglePalette.WoodHighlight.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(percent = 50)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onLater
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Maybe Later",
                        style = TextStyle(
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (bodySize.value + 0.5f).sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            color = JunglePalette.TextDark
                        )
                    )
                }
            }
        }
    }
}

/**
 * Slim non-blocking pill shown near the top while a Flexible update downloads in the background.
 */
@Composable
fun UpdateDownloadBanner(
    visible: Boolean,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotionEnabled.current
    val isPreview = LocalInspectionMode.current
    val pulse = if (reduceMotion || isPreview || progress != null) {
        0.55f
    } else {
        val transition = rememberInfiniteTransition(label = "updateDownloadPulse")
        val value by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "indeterminateShift"
        )
        value
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        val percentText = progress?.let { "${(it * 100f).roundToInt().coerceIn(0, 100)}%" } ?: "…"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(JunglePalette.CreamTop, JunglePalette.CreamBottom)
                    )
                )
                .border(
                    width = 2.dp,
                    color = JunglePalette.WoodDark,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 12.dp, vertical = 9.dp)
                .semantics { contentDescription = "Downloading update $percentText" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.monkey_pop_app_icon_round),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, JunglePalette.StarGoldBottom, CircleShape)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Downloading update…",
                        style = TextStyle(
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            color = JunglePalette.TextDark
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = percentText,
                        style = TextStyle(
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            color = JunglePalette.LeafDark
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(JunglePalette.WoodDark.copy(alpha = 0.24f))
                        .border(
                            width = 1.dp,
                            color = JunglePalette.OutlineDark.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(percent = 50)
                        )
                ) {
                    val fillWidth = progress?.coerceIn(0.05f, 1f) ?: pulse.coerceIn(0.20f, 0.85f)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillWidth)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(JunglePalette.LeafHighlight, JunglePalette.LeafMid)
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Local "What's New" release notes dialog displayed once after an app upgrade.
 * Shows the MonkeyPop icon, version pill, curated changelog cards, and a glossy OK button.
 */
@Composable
fun WhatsNewDialogOverlay(
    notes: ReleaseNotes?,
    onOk: () -> Unit
) {
    val visible = notes != null
    var lastNotes by remember { mutableStateOf(notes) }
    if (notes != null) {
        lastNotes = notes
    }
    val displayedNotes = lastNotes ?: return

    GameDialogOverlay(
        visible = visible,
        onDismissRequest = onOk,
        dismissOnScrimClick = false
    ) {
        val dimens = MonkeyPopTheme.dimens
        val cardWidth = compactDialogWidth(
            dimens.dialog.width,
            dimens.screenWidth,
            dimens.screenHeight
        )
        val itemTitleSize = (cardWidth.value * 0.044f).coerceIn(13f, 15.5f).sp
        val itemDescSize = (cardWidth.value * 0.036f).coerceIn(11f, 12.8f).sp
        val buttonHeight = (cardWidth * 0.165f).coerceIn(48.dp, 54.dp)
        val okTextSize = (cardWidth.value * 0.060f).coerceIn(16f, 20f).sp

        JungleDialogCard(
            title = "What's New",
            cardWidth = cardWidth,
            showCloseButton = true,
            onCloseClick = onOk,
            contentTopPadding = cardWidth * 0.185f,
            contentBottomPadding = cardWidth * 0.12f,
            contentHorizontalPadding = cardWidth * 0.105f,
            modifier = Modifier.popInEntrance()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(cardWidth * 0.03f)
            ) {
                MonkeyPopHeroBadge(
                    badgeText = "v${displayedNotes.versionName}",
                    badgeColors = listOf(JunglePalette.StarGoldTop, JunglePalette.StarGoldBottom),
                    badgeTextColor = JunglePalette.TextDark,
                    iconSize = (cardWidth * 0.21f).coerceIn(60.dp, 76.dp),
                    showReadyGlow = false
                )

                // Crisp stacked changelog cards
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    displayedNotes.items.forEach { item ->
                        ReleaseNoteRowCard(
                            item = item,
                            titleSize = itemTitleSize,
                            descSize = itemDescSize
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                JungleGlossyPillButton(
                    style = JungleButtonStyle.GREEN,
                    onClick = onOk,
                    height = buttonHeight,
                    modifier = Modifier.fillMaxWidth(0.90f)
                ) {
                    OutlinedBalooText(
                        text = "OK",
                        fontSize = okTextSize,
                        fillColor = JungleButtonStyle.GREEN.textColor,
                        outlineColor = JungleButtonStyle.GREEN.textOutline,
                        outlineWidthDp = 2.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun MonkeyPopHeroBadge(
    badgeText: String,
    badgeColors: List<Color>,
    badgeTextColor: Color,
    iconSize: Dp,
    showReadyGlow: Boolean
) {
    val reduceMotion = LocalReduceMotionEnabled.current
    val isPreview = LocalInspectionMode.current
    val haloScale = if (reduceMotion || isPreview || !showReadyGlow) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "heroHaloPulse")
        val value by transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "haloScale"
        )
        value
    }

    Box(
        contentAlignment = Alignment.TopCenter
    ) {
        // Warm glowing halo + subtle sparkles behind the circular MonkeyPop icon
        Box(
            modifier = Modifier
                .padding(bottom = 10.dp)
                .size(iconSize + 14.dp)
                .graphicsLayer {
                    scaleX = haloScale
                    scaleY = haloScale
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.48f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            JunglePalette.StarGoldTop.copy(alpha = if (showReadyGlow) 0.72f else 0.46f),
                            JunglePalette.StarGoldMid.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
                // Decorative side sparkles
                drawSparkleStar(Offset(size.width * 0.08f, size.height * 0.24f), size.minDimension * 0.07f)
                drawSparkleStar(Offset(size.width * 0.92f, size.height * 0.20f), size.minDimension * 0.06f)
                drawSparkleStar(Offset(size.width * 0.90f, size.height * 0.76f), size.minDimension * 0.05f)
            }

            Image(
                painter = painterResource(id = R.drawable.monkey_pop_app_icon_round),
                contentDescription = "Monkey Pop",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(iconSize)
                    .shadow(elevation = 6.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .border(
                        width = 3.dp,
                        brush = Brush.verticalGradient(
                            listOf(JunglePalette.StarGoldTop, JunglePalette.WoodDark)
                        ),
                        shape = CircleShape
                    )
            )
        }

        // Crisp pill badge overlapping the bottom rim cleanly inside parent bounds
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(percent = 50))
                .background(Brush.verticalGradient(badgeColors))
                .border(
                    width = 1.5.dp,
                    color = JunglePalette.OutlineDark.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(percent = 50)
                )
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeText,
                style = TextStyle(
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.4.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    color = badgeTextColor
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReleaseNoteRowCard(
    item: ReleaseNoteItem,
    titleSize: androidx.compose.ui.unit.TextUnit,
    descSize: androidx.compose.ui.unit.TextUnit
) {
    val (bgTop, bgBottom) = when (item.icon) {
        ReleaseNoteIcon.TROPHY -> Color(0xFF7BE046) to Color(0xFF289614)
        ReleaseNoteIcon.MEDAL -> Color(0xFFFFBC42) to Color(0xFFD96404)
        ReleaseNoteIcon.STAR -> Color(0xFF66CFFF) to Color(0xFF1472D6)
        ReleaseNoteIcon.UPDATE -> Color(0xFFB370FF) to Color(0xFF6521B8)
        ReleaseNoteIcon.SPARKLE -> Color(0xFFFFE45C) to Color(0xFFD98700)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFFBF0), JunglePalette.CreamTop)
                )
            )
            .border(
                width = 1.1.dp,
                color = JunglePalette.WoodHighlight.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                .border(
                    width = 1.2.dp,
                    color = JunglePalette.OutlineDark.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            when (item.icon) {
                ReleaseNoteIcon.TROPHY -> TrophyTabIcon(color = Color.White, modifier = Modifier.size(20.dp))
                ReleaseNoteIcon.MEDAL -> AwardTabIcon(color = Color.White, modifier = Modifier.size(20.dp))
                ReleaseNoteIcon.STAR -> Image(
                    painter = painterResource(id = R.drawable.star),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(21.dp)
                )
                ReleaseNoteIcon.UPDATE -> UpdateArrowIcon(
                    color = Color.White,
                    pointingUp = true,
                    modifier = Modifier.size(19.dp)
                )
                ReleaseNoteIcon.SPARKLE -> Canvas(modifier = Modifier.size(19.dp)) {
                    drawSparkleStar(center, size.minDimension * 0.44f, Color.White)
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = item.title,
                style = TextStyle(
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = titleSize,
                    lineHeight = (titleSize.value * 1.12f).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    color = JunglePalette.TextDark
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.description,
                style = TextStyle(
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = descSize,
                    lineHeight = (descSize.value * 1.22f).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    color = JunglePalette.WoodDark
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UpdateArrowIcon(
    color: Color,
    pointingUp: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.14f
        val path = Path().apply {
            if (pointingUp) {
                moveTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.50f, h * 0.78f)
                moveTo(w * 0.24f, h * 0.44f)
                lineTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.76f, h * 0.44f)
            } else {
                moveTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.50f, h * 0.68f)
                moveTo(w * 0.24f, h * 0.44f)
                lineTo(w * 0.50f, h * 0.70f)
                lineTo(w * 0.76f, h * 0.44f)
                moveTo(w * 0.20f, h * 0.86f)
                lineTo(w * 0.80f, h * 0.86f)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkleStar(
    origin: Offset,
    radius: Float,
    fill: Color = JunglePalette.SparkYellow
) {
    val path = Path().apply {
        moveTo(origin.x, origin.y - radius)
        quadraticTo(origin.x + radius * 0.18f, origin.y - radius * 0.18f, origin.x + radius, origin.y)
        quadraticTo(origin.x + radius * 0.18f, origin.y + radius * 0.18f, origin.x, origin.y + radius)
        quadraticTo(origin.x - radius * 0.18f, origin.y + radius * 0.18f, origin.x - radius, origin.y)
        quadraticTo(origin.x - radius * 0.18f, origin.y - radius * 0.18f, origin.x, origin.y - radius)
        close()
    }
    drawPath(path = path, color = fill)
}

@Composable
private fun VersionTransitionBadge(
    currentVersionCode: Int,
    currentVersionName: String,
    targetVersionCode: Int?,
    isReady: Boolean
) {
    val cleanVersionName = currentVersionName.trim().removePrefix("v").removePrefix("V")
    val hasTransition = currentVersionCode > 0 && targetVersionCode != null && targetVersionCode > currentVersionCode
    if (!hasTransition && cleanVersionName.isEmpty()) return

    val currentLabel = if (cleanVersionName.isNotEmpty()) "v$cleanVersionName" else "v$currentVersionCode"
    val targetLabel = if (hasTransition) {
        UpdatePromptPolicy.formatTargetVersionLabel(
            currentVersionName = cleanVersionName,
            currentVersionCode = currentVersionCode,
            targetVersionCode = targetVersionCode
        )
    } else {
        null
    }

    val targetChipColors = if (isReady) {
        listOf(JunglePalette.StarGoldTop, JunglePalette.StarGoldBottom)
    } else {
        listOf(Color(0xFF288C12), Color(0xFF145907))
    }
    val targetTextColor = if (isReady) JunglePalette.TextDark else Color.White
    val arrowColor = if (isReady) Color(0xFFA85C00) else Color(0xFF1B730B)
    val a11yText = if (targetLabel != null) {
        "Updating from $currentLabel to $targetLabel"
    } else {
        "Installed version $currentLabel"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = a11yText },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(JunglePalette.RecessedPillBg.copy(alpha = 0.72f))
                .border(
                    width = 1.dp,
                    color = JunglePalette.WoodHighlight.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(percent = 50)
                )
                .padding(horizontal = 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color(0xFFFFFBF0))
                    .border(
                        width = 1.dp,
                        color = JunglePalette.WoodHighlight.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(percent = 50)
                    )
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = currentLabel,
                    style = TextStyle(
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        color = JunglePalette.WoodDark
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (targetLabel != null) {
                Canvas(modifier = Modifier.size(width = 14.dp, height = 11.dp)) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(w * 0.10f, h * 0.50f)
                        lineTo(w * 0.88f, h * 0.50f)
                        moveTo(w * 0.56f, h * 0.14f)
                        lineTo(w * 0.90f, h * 0.50f)
                        lineTo(w * 0.56f, h * 0.86f)
                    }
                    drawPath(
                        path = path,
                        color = arrowColor,
                        style = Stroke(
                            width = h * 0.22f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Brush.verticalGradient(targetChipColors))
                        .border(
                            width = 1.dp,
                            color = JunglePalette.OutlineDark.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(percent = 50)
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = targetLabel,
                        style = TextStyle(
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            color = targetTextColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(name = "Update Available Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun UpdateAvailablePreview() {
    MonkeyPopTheme {
        InAppUpdateDialogOverlay(
            state = AppUpdateUiState.UpdateAvailable(availableVersionCode = 14),
            onUpdateNow = {},
            onRestartToInstall = {},
            onLater = {},
            currentVersionCode = 13,
            currentVersionName = "1.0.0.13"
        )
    }
}

@Preview(name = "Update Ready Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun UpdateReadyPreview() {
    MonkeyPopTheme {
        InAppUpdateDialogOverlay(
            state = AppUpdateUiState.ReadyToRestart(availableVersionCode = 14),
            onUpdateNow = {},
            onRestartToInstall = {},
            onLater = {},
            currentVersionCode = 13,
            currentVersionName = "1.0.0.13"
        )
    }
}

@Preview(name = "Download Progress Banner", widthDp = 360, heightDp = 120)
@Composable
private fun UpdateDownloadingBannerPreview() {
    MonkeyPopTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            UpdateDownloadBanner(visible = true, progress = 0.64f)
        }
    }
}

@Preview(name = "What's New Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun WhatsNewDialogPreview() {
    MonkeyPopTheme {
        WhatsNewDialogOverlay(
            notes = ReleaseNotesCatalog.forVersion(versionCode = 13, versionName = "1.0.0.13"),
            onOk = {}
        )
    }
}
