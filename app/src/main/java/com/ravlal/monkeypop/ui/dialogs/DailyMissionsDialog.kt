package com.ravlal.monkeypop.ui.dialogs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import com.ravlal.monkeypop.data.repository.DailyMissionChestReward
import com.ravlal.monkeypop.data.repository.DailyMissionEntry
import com.ravlal.monkeypop.data.repository.DailyMissionPolicy
import com.ravlal.monkeypop.data.repository.DailyMissionState
import com.ravlal.monkeypop.data.repository.DailyMissionStatus
import com.ravlal.monkeypop.data.repository.WeeklyStarChestPolicy
import com.ravlal.monkeypop.data.repository.WeeklyStarChestStatus
import com.ravlal.monkeypop.game.mission.DailyMissionGenerator
import com.ravlal.monkeypop.game.mission.DailyMissionKind
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import com.ravlal.monkeypop.ui.components.LocalReduceMotionEnabled
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration.Companion.seconds

private val MissionTightStyle = TextStyle(
    fontFamily = BalooFontFamily,
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)

@Composable
fun DailyMissionsDialogOverlay(
    visible: Boolean,
    status: DailyMissionStatus,
    claimInFlight: Boolean,
    onClaimMission: (String) -> Unit,
    onClaimChest: () -> Unit,
    onClaimChestBoosterAd: () -> Unit = {},
    weeklyStatus: WeeklyStarChestStatus = WeeklyStarChestStatus(
        weekKey = 1L,
        starsEarned = 0,
        claimed = false,
        millisUntilReset = 3L * 86_400_000L
    ),
    onClaimWeeklyChest: () -> Unit = {},
    onClaimWeeklyChestBoosterAd: () -> Unit = {},
    chestBoosterAdAvailable: Boolean = true,
    onCountdownFinished: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var remainingMs by remember(visible, status.effectiveDay, status.millisUntilReset) {
        mutableLongStateOf(status.millisUntilReset)
    }
    var selectedTab by remember(visible) { mutableIntStateOf(0) } // 0 = Daily, 1 = Weekly

    LaunchedEffect(visible, status.effectiveDay, status.millisUntilReset) {
        if (!visible) return@LaunchedEffect
        remainingMs = status.millisUntilReset
        while (remainingMs > 0L) {
            delay(1.seconds)
            remainingMs = (remainingMs - 1_000L).coerceAtLeast(0L)
        }
        onCountdownFinished()
    }

    GameDialogOverlay(visible = visible, onDismissRequest = onDismiss) {
        val dimens = MonkeyPopTheme.dimens
        val reduceMotion = LocalReduceMotionEnabled.current || LocalInspectionMode.current
        val pulseScale = if (reduceMotion || !status.hasClaimableReward) {
            1f
        } else {
            val infinite = rememberInfiniteTransition(label = "missionClaimPulse")
            val animated by infinite.animateFloat(
                initialValue = 1f,
                targetValue = 1.045f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "missionClaimScale"
            )
            animated
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.sm),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = maxWidth > maxHeight
            val cardWidth = compactDialogWidth(dimens.dialog.wideWidth, maxWidth, maxHeight)
            val scale = if (isLandscape) 0.85f else (cardWidth.value / 342f).coerceIn(0.84f, 1.12f)
            val plaqueHeight = if (isLandscape) 46.dp else (cardWidth * 0.20f).coerceAtMost(72.dp)
            val closeSize = if (isLandscape) 38.dp else (cardWidth * 0.132f).coerceAtMost(46.dp)
            val frameTopOffset = plaqueHeight * 0.42f

            // Match DailyLoginDialog wood bezel safe insets so no row ever touches the border.
            val innerPadH = if (isLandscape) 32.dp else cardWidth * 0.095f
            val innerPadTop = plaqueHeight * 0.58f + (if (isLandscape) 6.dp else (10f * scale).dp)
            val innerPadBottom = if (isLandscape) 26.dp else cardWidth * 0.096f
            val maxBodyHeight = (maxHeight * (if (isLandscape) 0.90f else 0.86f) - frameTopOffset)
                .coerceAtLeast(220.dp)

            // Shared column widths keep icon badges, progress bars, and right buttons aligned vertically.
            val badgeSlot = (36f * scale).coerceIn(32f, 40f).dp
            val actionSlot = (64f * scale).coerceIn(58f, 70f).dp
            val gapSm = (7f * scale).coerceIn(5f, 8f).dp

            JungleDialogCard(
                title = "Daily Missions",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDismiss,
                contentTopPadding = innerPadTop,
                contentBottomPadding = innerPadBottom,
                contentHorizontalPadding = innerPadH,
                scrollable = true,
                plaqueHeight = plaqueHeight,
                closeSize = closeSize,
                maxBodyHeight = maxBodyHeight,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                // Clean Daily | Weekly tab switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(JunglePalette.RecessedPillBg)
                        .border(1.3.dp, JunglePalette.CreamInnerShadow.copy(alpha = 0.8f), RoundedCornerShape(50))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Daily" to status.hasClaimableReward, "Weekly ★" to weeklyStatus.isReady).forEachIndexed { idx, (label, hasBadge) ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((30f * scale).coerceIn(26f, 34f).dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) Brush.verticalGradient(listOf(JungleButtonStyle.GREEN.top, JungleButtonStyle.GREEN.mid))
                                    else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable { selectedTab = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    style = MissionTightStyle.copy(
                                        color = if (active) Color.White else JunglePalette.TextDark,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = (11.2f * scale).coerceIn(10f, 12.6f).sp
                                    )
                                )
                                if (hasBadge) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFC107))
                                            .border(1.dp, Color(0xFFB26A00), CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(gapSm))

                if (selectedTab == 1) {
                    WeeklyStarChestTabContent(
                        status = weeklyStatus,
                        claiming = claimInFlight,
                        adAvailable = chestBoosterAdAvailable,
                        pulseScale = if (weeklyStatus.isReady) pulseScale else 1f,
                        scale = scale,
                        onClaimFree = onClaimWeeklyChest,
                        onClaimAd = onClaimWeeklyChestBoosterAd
                    )
                } else if (status.allDoneAndClaimed) {
                    AllMissionsDoneCard(
                        remainingMs = remainingMs,
                        scale = scale
                    )
                } else {
                    // Single clean recessed status pill (matches DailyLoginDialog rhythm)
                    MissionStatusBanner(
                        status = status,
                        remainingMs = remainingMs,
                        scale = scale
                    )

                    Spacer(modifier = Modifier.height(gapSm))

                    // 5/5 Bonus Chest Banner (strictly either 15 bananas free OR ad for 10 bananas + 1 random booster)
                    MissionBonusChestCard(
                        completedCount = status.claimedCount,
                        totalCount = status.entries.size.coerceAtLeast(1),
                        reward = status.chestReward,
                        chestReady = status.chestReady,
                        chestClaimed = status.chestClaimed,
                        chestBoosterAdAvailable = chestBoosterAdAvailable,
                        claimInFlight = claimInFlight,
                        badgeSlot = badgeSlot,
                        actionSlot = actionSlot,
                        pulseScale = if (status.chestReady) pulseScale else 1f,
                        scale = scale,
                        onClaimChest = onClaimChest,
                        onClaimChestBoosterAd = onClaimChestBoosterAd
                    )

                    Spacer(modifier = Modifier.height(gapSm))

                    // Recessed tray with 5 uniformly aligned mission cards
                    val trayShape = RoundedCornerShape((13f * scale).dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(trayShape)
                            .background(JunglePalette.RecessedPillBg.copy(alpha = 0.62f))
                            .border(
                                width = 1.4.dp,
                                color = JunglePalette.CreamInnerShadow.copy(alpha = 0.72f),
                                shape = trayShape
                            )
                            .padding((6f * scale).dp),
                        verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
                    ) {
                        status.entries.forEach { entry ->
                            DailyMissionRow(
                                entry = entry,
                                claimInFlight = claimInFlight,
                                badgeSlot = badgeSlot,
                                actionSlot = actionSlot,
                                pulseScale = if (entry.state == DailyMissionState.READY_TO_CLAIM) pulseScale else 1f,
                                scale = scale,
                                onClaim = { onClaimMission(entry.mission.id) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(gapSm))

                    // Compact legend aligned cleanly inside safe insets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy((12f * scale).dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(color = Color(0xFFD9B27A), border = Color(0xFFA8834E), label = "Active", scale = scale)
                        LegendDot(color = Color(0xFFFFC107), border = Color(0xFFB26A00), label = "Claim", scale = scale)
                        LegendDot(color = Color(0xFFC4B59A), border = Color(0xFF8F7F66), label = "Done", scale = scale)
                    }
                }
            }
        }
    }
}

@Composable
private fun AllMissionsDoneCard(
    remainingMs: Long,
    scale: Float
) {
    val cardShape = RoundedCornerShape((14f * scale).dp)
    val pillShape = RoundedCornerShape(50)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = (14f * scale).dp)
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFEAF7E4), Color(0xFFD5ECCA))))
            .border(1.6.dp, JungleButtonStyle.GREEN.mid, cardShape)
            .padding(horizontal = (16f * scale).dp, vertical = (22f * scale).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((10f * scale).dp)
    ) {
        Box(
            modifier = Modifier
                .size((52f * scale).coerceIn(46f, 58f).dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            JungleButtonStyle.GREEN.top,
                            JungleButtonStyle.GREEN.mid,
                            JungleButtonStyle.GREEN.bottom
                        )
                    )
                )
                .border(2.2.dp, JungleButtonStyle.GREEN.border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            CheckGlyph(
                color = Color.White,
                modifier = Modifier.size((28f * scale).coerceIn(24f, 32f).dp)
            )
        }
        Text(
            text = "All Done for Today!",
            textAlign = TextAlign.Center,
            style = MissionTightStyle.copy(
                color = JungleButtonStyle.GREEN.textOutline,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (16f * scale).coerceIn(14f, 18f).sp
            )
        )
        Text(
            text = "You claimed all missions and today's bonus chest. Come back tomorrow for new rewards!",
            textAlign = TextAlign.Center,
            style = MissionTightStyle.copy(
                color = JunglePalette.TextDark.copy(alpha = 0.85f),
                fontWeight = FontWeight.Medium,
                fontSize = (11.5f * scale).coerceIn(10.5f, 13f).sp,
                lineHeight = (15.5f * scale).coerceIn(14f, 17.5f).sp
            )
        )
        Box(
            modifier = Modifier
                .padding(top = (4f * scale).dp)
                .clip(pillShape)
                .background(JunglePalette.RecessedPillBg)
                .border(1.3.dp, JungleButtonStyle.GREEN.border.copy(alpha = 0.55f), pillShape)
                .padding(horizontal = (14f * scale).dp, vertical = (7f * scale).dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Next missions in ${DailyLoginPolicy.formatCountdown(remainingMs)}",
                maxLines = 1,
                style = MissionTightStyle.copy(
                    color = JunglePalette.TextDark,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (11.5f * scale).coerceIn(10.5f, 13f).sp
                )
            )
        }
    }
}

@Composable
private fun MissionStatusBanner(
    status: DailyMissionStatus,
    remainingMs: Long,
    scale: Float
) {
    val total = status.entries.size.coerceAtLeast(1)
    val bannerShape = RoundedCornerShape((13f * scale).dp)
    val timerShape = RoundedCornerShape(50)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(bannerShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFF8E6), Color(0xFFF4E1B8))
                )
            )
            .border(1.6.dp, Color(0xFFC89B54), bannerShape)
            .padding(horizontal = (10f * scale).dp, vertical = (7.5f * scale).dp),
        verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (status.hasClaimableReward) {
                    "★ ${status.totalClaimableCount} Reward Ready!"
                } else {
                    "${status.completedCount} / $total Completed"
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MissionTightStyle.copy(
                    color = if (status.hasClaimableReward) Color(0xFF9E5600) else JunglePalette.TextDark,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (12.5f * scale).coerceIn(11f, 14f).sp
                )
            )
            Box(
                modifier = Modifier
                    .clip(timerShape)
                    .background(Color(0xFF6F4B1E).copy(alpha = 0.14f))
                    .border(1.dp, Color(0xFF8B5A2B).copy(alpha = 0.30f), timerShape)
                    .padding(horizontal = (8f * scale).dp, vertical = (3f * scale).dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = DailyLoginPolicy.formatCountdown(remainingMs),
                    maxLines = 1,
                    style = MissionTightStyle.copy(
                        color = JunglePalette.TextDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (9.6f * scale).coerceIn(8.6f, 10.8f).sp
                    )
                )
            }
        }

        // Connected 5-step milestone bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy((4f * scale).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            status.entries.forEach { entry ->
                val segColor = when (entry.state) {
                    DailyMissionState.CLAIMED -> Color(0xFF66B344)
                    DailyMissionState.READY_TO_CLAIM -> Color(0xFFFFC107)
                    DailyMissionState.IN_PROGRESS -> Color(0xFF7B5728).copy(alpha = 0.18f)
                }
                val segBorder = when (entry.state) {
                    DailyMissionState.CLAIMED -> Color(0xFF3E7B24)
                    DailyMissionState.READY_TO_CLAIM -> Color(0xFFB26A00)
                    DailyMissionState.IN_PROGRESS -> Color(0xFF9B7948).copy(alpha = 0.35f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((9f * scale).coerceIn(7f, 11f).dp)
                        .clip(RoundedCornerShape(50))
                        .background(segColor)
                        .border(1.dp, segBorder, RoundedCornerShape(50))
                )
            }
        }
    }
}

@Composable
private fun MissionBonusChestCard(
    completedCount: Int,
    totalCount: Int,
    reward: DailyMissionChestReward,
    chestReady: Boolean,
    chestClaimed: Boolean,
    chestBoosterAdAvailable: Boolean,
    claimInFlight: Boolean,
    badgeSlot: Dp,
    actionSlot: Dp,
    pulseScale: Float,
    scale: Float,
    onClaimChest: () -> Unit,
    onClaimChestBoosterAd: () -> Unit
) {
    val shape = RoundedCornerShape((13f * scale).dp)
    val bgBrush = when {
        chestClaimed -> Brush.verticalGradient(listOf(Color(0xFFE7F4E1), Color(0xFFD3E9C9)))
        chestReady -> Brush.verticalGradient(listOf(Color(0xFFFFF0A6), Color(0xFFFFCA46)))
        else -> Brush.verticalGradient(listOf(Color(0xFFFFF5DE), Color(0xFFF3DEAF)))
    }
    val borderColor = when {
        chestClaimed -> Color(0xFF7CB368)
        chestReady -> Color(0xFFBA6E00)
        else -> Color(0xFFC69856)
    }
    val frac by animateFloatAsState(
        targetValue = (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "chestProgress"
    )
    val showDualActions = chestReady && chestBoosterAdAvailable

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (chestReady) {
                    scaleX = 1f + (pulseScale - 1f) * 0.20f
                    scaleY = 1f + (pulseScale - 1f) * 0.20f
                }
            }
            .clip(shape)
            .background(bgBrush)
            .border(width = if (chestReady) 2.dp else 1.4.dp, color = borderColor, shape = shape)
            .padding(horizontal = (8.5f * scale).dp, vertical = (8f * scale).dp),
        verticalArrangement = Arrangement.spacedBy((7f * scale).dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((8f * scale).dp)
        ) {
            // Left slot aligned with mission row icon badges
            Box(
                modifier = Modifier
                    .size(badgeSlot)
                    .clip(RoundedCornerShape((9f * scale).dp))
                    .background(if (chestReady) Color(0xFFFFFBE3) else Color.White.copy(alpha = 0.72f))
                    .border(1.2.dp, borderColor.copy(alpha = 0.72f), RoundedCornerShape((9f * scale).dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.banana_coin),
                    contentDescription = "Bonus Chest",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(badgeSlot * 0.72f)
                        .alpha(if (chestClaimed) 0.55f else 1f)
                )
                if (chestClaimed) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 2.dp, y = 2.dp)
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(JungleButtonStyle.GREEN.mid)
                            .border(1.3.dp, JungleButtonStyle.GREEN.border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CheckGlyph(color = Color.White, modifier = Modifier.size(8.dp))
                    }
                }
            }

            // Middle column aligned with mission row text/progress
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                Text(
                    text = when {
                        chestClaimed -> "5/5 Bonus Claimed"
                        chestReady -> "5/5 Bonus Ready!"
                        else -> "5/5 Bonus Chest"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MissionTightStyle.copy(
                        color = if (chestClaimed) Color(0xFF2E6B27) else JunglePalette.TextDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (12.2f * scale).coerceIn(10.8f, 14f).sp
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (!chestClaimed) {
                        Image(
                            painter = painterResource(R.drawable.banana_coin),
                            contentDescription = null,
                            modifier = Modifier.size((12f * scale).dp)
                        )
                    }
                    Text(
                        text = when {
                            chestClaimed -> "Claimed for today"
                            chestBoosterAdAvailable -> "Free +${reward.coins} or Ad: +${reward.adCoins} + 1 Booster"
                            else -> "+${reward.coins} Bananas"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MissionTightStyle.copy(
                            color = JunglePalette.TextDark.copy(alpha = if (chestClaimed) 0.65f else 0.85f),
                            fontWeight = FontWeight.Bold,
                            fontSize = (9.6f * scale).coerceIn(8.4f, 10.8f).sp
                        )
                    )
                }
                if (!chestClaimed) {
                    MissionProgressBar(
                        fraction = frac,
                        fillColor = if (chestReady) JungleButtonStyle.GREEN.mid else Color(0xFFF5A623),
                        trackColor = Color(0xFF6F4B1E).copy(alpha = 0.20f),
                        heightDp = (6.5f * scale).coerceIn(5.5f, 7.5f),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!showDualActions) {
                Box(
                    modifier = Modifier.width(actionSlot),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        chestClaimed -> StatusPill(
                            text = "Done",
                            textColor = Color(0xFF726149),
                            scale = scale,
                            modifier = Modifier.fillMaxWidth()
                        )
                        chestReady -> ClaimActionPill(
                            label = "+${reward.coins}",
                            subLabel = null,
                            enabled = !claimInFlight,
                            pulseScale = pulseScale,
                            scale = scale,
                            onClick = onClaimChest,
                            modifier = Modifier.fillMaxWidth()
                        )
                        else -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((28f * scale).coerceIn(25f, 32f).dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF8B5A2B).copy(alpha = 0.14f))
                                .border(1.dp, Color(0xFF8B5A2B).copy(alpha = 0.35f), RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$completedCount/$totalCount",
                                style = MissionTightStyle.copy(
                                    color = JunglePalette.TextDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (10.5f * scale).coerceIn(9.5f, 12f).sp
                                )
                            )
                        }
                    }
                }
            }
        }

        if (showDualActions) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy((7f * scale).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClaimActionPill(
                    label = "FREE",
                    subLabel = "+${reward.coins}",
                    enabled = !claimInFlight,
                    pulseScale = 1f,
                    scale = scale,
                    style = JungleButtonStyle.GREEN,
                    onClick = onClaimChest,
                    modifier = Modifier.weight(1f)
                )
                ClaimActionPill(
                    label = "WATCH AD",
                    subLabel = "+${reward.adCoins}",
                    bonusIconRes = R.drawable.color_bubble,
                    bonusCountLabel = "1",
                    enabled = !claimInFlight,
                    pulseScale = pulseScale,
                    scale = scale,
                    style = JungleButtonStyle.BLUE,
                    onClick = onClaimChestBoosterAd,
                    modifier = Modifier.weight(1.30f)
                )
            }
        }
    }
}

@Composable
private fun DailyMissionRow(
    entry: DailyMissionEntry,
    claimInFlight: Boolean,
    badgeSlot: Dp,
    actionSlot: Dp,
    pulseScale: Float,
    scale: Float,
    onClaim: () -> Unit
) {
    val shape = RoundedCornerShape((11f * scale).dp)
    val goal = DailyMissionPolicy.displayGoal(entry.mission)
    val isReady = entry.state == DailyMissionState.READY_TO_CLAIM
    val isClaimed = entry.state == DailyMissionState.CLAIMED

    val bgColor by animateColorAsState(
        targetValue = when (entry.state) {
            DailyMissionState.CLAIMED -> Color(0xFFEFE6D5)
            DailyMissionState.READY_TO_CLAIM -> Color(0xFFFFF0AE)
            DailyMissionState.IN_PROGRESS -> Color(0xFFFFFBF2)
        },
        animationSpec = tween(220),
        label = "missionBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when (entry.state) {
            DailyMissionState.CLAIMED -> Color(0xFFCFC0A6)
            DailyMissionState.READY_TO_CLAIM -> Color(0xFFD48800)
            DailyMissionState.IN_PROGRESS -> Color(0xFFD9BE94)
        },
        animationSpec = tween(220),
        label = "missionBorder"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = entry.fraction,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "missionBar"
    )

    val accentColor = when (entry.state) {
        DailyMissionState.CLAIMED -> Color(0xFFB4A389)
        DailyMissionState.READY_TO_CLAIM -> Color(0xFFF5A623)
        DailyMissionState.IN_PROGRESS -> Color(0xFFD5A664)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isClaimed) 0.76f else 1f)
            .clip(shape)
            .background(bgColor)
            .border(width = if (isReady) 2.dp else 1.2.dp, color = borderColor, shape = shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Bold left accent strip for instant scannability
        Box(
            modifier = Modifier
                .width((5f * scale).coerceIn(4f, 6f).dp)
                .height((56f * scale).coerceIn(48f, 64f).dp)
                .background(accentColor)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = (7.5f * scale).dp, vertical = (7.5f * scale).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((8f * scale).dp)
        ) {
        MissionKindBadge(entry = entry, sizeDp = badgeSlot)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entry.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MissionTightStyle.copy(
                    color = if (isClaimed) Color(0xFF7B6B54) else JunglePalette.TextDark,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (11.5f * scale).coerceIn(10.2f, 13f).sp,
                    textDecoration = if (isClaimed) TextDecoration.LineThrough else TextDecoration.None
                )
            )
            Text(
                text = when (entry.state) {
                    DailyMissionState.CLAIMED -> "Claimed"
                    DailyMissionState.READY_TO_CLAIM -> "Tap Claim!"
                    DailyMissionState.IN_PROGRESS -> entry.subtitle
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MissionTightStyle.copy(
                    color = when (entry.state) {
                        DailyMissionState.CLAIMED -> Color(0xFF8B7B62)
                        DailyMissionState.READY_TO_CLAIM -> Color(0xFF9A5B00)
                        DailyMissionState.IN_PROGRESS -> JunglePalette.TextDark.copy(alpha = 0.65f)
                    },
                    fontWeight = if (isReady) FontWeight.Bold else FontWeight.Medium,
                    fontSize = (9.2f * scale).coerceIn(8.2f, 10.5f).sp
                )
            )
            if (!isClaimed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    MissionProgressBar(
                        fraction = animatedProgress,
                        fillColor = if (isReady) JungleButtonStyle.GREEN.mid else Color(0xFFEF9A1E),
                        trackColor = Color(0xFF7B5728).copy(alpha = 0.16f),
                        heightDp = (6f * scale).coerceIn(5f, 7f),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (isReady) "$goal/$goal" else "${entry.progress}/$goal",
                        style = MissionTightStyle.copy(
                            color = if (isReady) JungleButtonStyle.GREEN.textOutline else JunglePalette.TextDark.copy(alpha = 0.80f),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (9.0f * scale).coerceIn(8f, 10.2f).sp
                        )
                    )
                }
            }
        }

        // Fixed-width right slot so every row's progress bar & edge aligns vertically.
        Box(
            modifier = Modifier.width(actionSlot),
            contentAlignment = Alignment.Center
        ) {
            when (entry.state) {
                DailyMissionState.IN_PROGRESS -> RewardCoinPill(
                    coins = entry.rewardCoins,
                    scale = scale,
                    modifier = Modifier.fillMaxWidth()
                )
                DailyMissionState.READY_TO_CLAIM -> ClaimActionPill(
                    label = "CLAIM",
                    subLabel = "+${entry.rewardCoins}",
                    enabled = !claimInFlight,
                    pulseScale = pulseScale,
                    scale = scale,
                    onClick = onClaim,
                    modifier = Modifier.fillMaxWidth()
                )
                DailyMissionState.CLAIMED -> StatusPill(
                    text = "Done",
                    textColor = Color(0xFF726149),
                    scale = scale,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        }
    }
}

@Composable
private fun MissionKindBadge(
    entry: DailyMissionEntry,
    sizeDp: Dp
) {
    if (entry.state == DailyMissionState.CLAIMED) {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(CircleShape)
                .background(Color(0xFFC9BA9F))
                .border(1.4.dp, Color(0xFF9E8E75), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            CheckGlyph(color = Color(0xFFFFFBF2), modifier = Modifier.size(sizeDp * 0.50f))
        }
        return
    }

    val isReady = entry.state == DailyMissionState.READY_TO_CLAIM
    val badgeBg = if (isReady) Color(0xFFFFF8D6) else Color(0xFFF3E4C6)
    val badgeBorder = if (isReady) Color(0xFFD98A00) else Color(0xFFC5A370)
    val kind = entry.mission.kind

    Box(
        modifier = Modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(if (isReady) 1.8.dp else 1.2.dp, badgeBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
        when (kind) {
            DailyMissionKind.POP_COLOR_BUBBLES -> Image(
                painter = painterResource(entry.mission.color?.drawableId ?: R.drawable.color_bubble),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(sizeDp * 0.68f)
            )
            DailyMissionKind.COLLECT_BANANAS -> Image(
                painter = painterResource(R.drawable.banana),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(sizeDp * 0.68f)
            )
            DailyMissionKind.USE_BOOSTERS -> Image(
                painter = painterResource(R.drawable.bomb_bubble),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(sizeDp * 0.68f)
            )
            DailyMissionKind.POP_BUBBLES -> Image(
                painter = painterResource(R.drawable.target_pop),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(sizeDp * 0.66f)
            )
            DailyMissionKind.WIN_LEVELS -> TrophyGlyph(
                color = Color(0xFFE09200),
                modifier = Modifier.size(sizeDp * 0.56f)
            )
            DailyMissionKind.EARN_STARS -> StarGlyph(
                color = Color(0xFFF5A623),
                modifier = Modifier.size(sizeDp * 0.58f)
            )
            DailyMissionKind.PLAY_LEVELS -> PlayGlyph(
                color = Color(0xFF4B8E2C),
                modifier = Modifier.size(sizeDp * 0.48f)
            )
            DailyMissionKind.WIN_WITHIN_SHOT_LIMIT -> TargetGlyph(
                modifier = Modifier.size(sizeDp * 0.58f)
            )
            DailyMissionKind.TRIGGER_COMBOS -> BoltGlyph(
                color = Color(0xFFE65100),
                modifier = Modifier.size(sizeDp * 0.54f)
            )
            DailyMissionKind.WIN_WITHOUT_BOOSTERS -> ShieldGlyph(
                color = JungleButtonStyle.GREEN.textOutline,
                modifier = Modifier.size(sizeDp * 0.54f)
            )
        }
        }

        if (isReady) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(JungleButtonStyle.GREEN.mid)
                    .border(1.2.dp, JungleButtonStyle.GREEN.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CheckGlyph(color = Color.White, modifier = Modifier.size(7.5.dp))
            }
        }
    }
}

@Composable
private fun MissionProgressBar(
    fraction: Float,
    fillColor: Color,
    trackColor: Color,
    heightDp: Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(shape)
            .background(trackColor)
            .border(0.6.dp, Color(0xFF6F4B1E).copy(alpha = 0.18f), shape)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.06f, 1f))
                    .fillMaxHeight()
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.32f),
                                fillColor,
                                fillColor.copy(alpha = 0.90f)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun RewardCoinPill(
    coins: Int,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .height((28f * scale).coerceIn(25f, 32f).dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF4D2), Color(0xFFF4D99A))))
            .border(1.2.dp, Color(0xFFD1A452), shape),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
    ) {
        Image(
            painter = painterResource(R.drawable.banana_coin),
            contentDescription = null,
            modifier = Modifier.size((13f * scale).dp)
        )
        Text(
            text = "+$coins",
            style = MissionTightStyle.copy(
                color = JunglePalette.TextDark,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (11f * scale).coerceIn(10f, 12.5f).sp
            )
        )
    }
}

@Composable
private fun ClaimActionPill(
    label: String,
    subLabel: String?,
    enabled: Boolean,
    pulseScale: Float,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: JungleButtonStyle = JungleButtonStyle.GREEN,
    bonusIconRes: Int? = null,
    bonusCountLabel: String? = null
) {
    Box(
        modifier = modifier
            .height((if (subLabel != null) 34f else 29f).times(scale).coerceIn(27f, 38f).dp)
            .graphicsLayer {
                if (enabled) {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
            }
            .semantics { contentDescription = label }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (enabled) {
            JunglePillFace(style)
        } else {
            val disabledShape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(disabledShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFBDBDBD), Color(0xFF9E9E9E))))
                    .border(1.5.dp, Color(0xFF616161), disabledShape)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = (1.5f * scale).dp)
        ) {
            OutlinedBalooText(
                text = label,
                fontSize = (10.2f * scale).coerceIn(9.2f, 11.5f).sp,
                fillColor = style.textColor,
                outlineColor = if (enabled) style.textOutline else Color(0xFF616161),
                outlineWidthDp = 1.dp
            )
            if (subLabel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.banana_coin),
                        contentDescription = null,
                        modifier = Modifier.size((9.5f * scale).dp)
                    )
                    Text(
                        text = subLabel,
                        style = MissionTightStyle.copy(
                            color = Color(0xFFFFF6B3),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (8.8f * scale).coerceIn(8f, 10f).sp
                        )
                    )
                    if (bonusIconRes != null && bonusCountLabel != null) {
                        Text(
                            text = "+",
                            style = MissionTightStyle.copy(
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (8.6f * scale).coerceIn(7.8f, 9.8f).sp
                            )
                        )
                        Image(
                            painter = painterResource(bonusIconRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size((10.5f * scale).dp)
                        )
                        Text(
                            text = bonusCountLabel,
                            style = MissionTightStyle.copy(
                                color = Color(0xFFFFF6B3),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (8.8f * scale).coerceIn(8f, 10f).sp
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    textColor: Color,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .height((28f * scale).coerceIn(25f, 32f).dp)
            .clip(pillShape)
            .background(Color(0xFFDDD2BE))
            .border(1.dp, Color(0xFFB8A98F), pillShape),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
        ) {
            CheckGlyph(color = textColor, modifier = Modifier.size((9.5f * scale).dp))
            Text(
                text = text,
                style = MissionTightStyle.copy(
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = (10f * scale).coerceIn(9f, 11.5f).sp
                )
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, border: Color, label: String, scale: Float) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size((8f * scale).dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, border, CircleShape)
        )
        Text(
            text = label,
            style = MissionTightStyle.copy(
                color = JunglePalette.TextDark.copy(alpha = 0.78f),
                fontWeight = FontWeight.Bold,
                fontSize = (9.5f * scale).coerceIn(8.5f, 10.8f).sp
            )
        )
    }
}

@Composable
private fun CheckGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.16f, h * 0.52f)
            lineTo(w * 0.41f, h * 0.77f)
            lineTo(w * 0.84f, h * 0.25f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = (minOf(w, h) * 0.22f).coerceAtLeast(1.6f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun StarGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outer = minOf(cx, cy) * 0.92f
        val inner = outer * 0.46f
        val path = Path()
        for (i in 0 until 10) {
            val angle = (-PI / 2.0) + i * (PI / 5.0)
            val r = if (i % 2 == 0) outer else inner
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color)
        drawPath(path, color = Color(0xFF9E6200), style = Stroke(width = 1.4f, join = StrokeJoin.Round))
    }
}

@Composable
private fun PlayGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.12f)
            lineTo(w * 0.88f, h * 0.50f)
            lineTo(w * 0.22f, h * 0.88f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
private fun BoltGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.56f, h * 0.06f)
            lineTo(w * 0.18f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.56f)
            lineTo(w * 0.40f, h * 0.94f)
            lineTo(w * 0.82f, h * 0.42f)
            lineTo(w * 0.50f, h * 0.42f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
private fun ShieldGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.82f, h * 0.58f)
            quadraticTo(w * 0.72f, h * 0.82f, w * 0.50f, h * 0.94f)
            quadraticTo(w * 0.28f, h * 0.82f, w * 0.18f, h * 0.58f)
            lineTo(w * 0.14f, h * 0.22f)
            close()
        }
        drawPath(path, color = color)
        drawPath(path, color = Color(0xFF1B5E20), style = Stroke(width = 1.4f))
    }
}

@Composable
private fun TargetGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy) * 0.90f
        drawCircle(color = Color(0xFFD32F2F), radius = r, center = Offset(cx, cy))
        drawCircle(color = Color.White, radius = r * 0.66f, center = Offset(cx, cy))
        drawCircle(color = Color(0xFFD32F2F), radius = r * 0.34f, center = Offset(cx, cy))
    }
}

@Composable
private fun TrophyGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cup = Path().apply {
            moveTo(w * 0.24f, h * 0.16f)
            lineTo(w * 0.76f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.54f)
            quadraticTo(w * 0.50f, h * 0.70f, w * 0.32f, h * 0.54f)
            close()
        }
        drawPath(cup, color = color)
        drawRect(color = color, topLeft = Offset(w * 0.44f, h * 0.62f), size = Size(w * 0.12f, h * 0.18f))
        drawRoundRect(
            color = Color(0xFF8D5400),
            topLeft = Offset(w * 0.28f, h * 0.76f),
            size = Size(w * 0.44f, h * 0.14f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

@Composable
private fun WeeklyStarChestTabContent(
    status: WeeklyStarChestStatus,
    claiming: Boolean,
    adAvailable: Boolean,
    pulseScale: Float,
    scale: Float,
    onClaimFree: () -> Unit,
    onClaimAd: () -> Unit
) {
    val cardShape = RoundedCornerShape((14f * scale).dp)
    val days = (status.millisUntilReset / 86_400_000L).coerceAtLeast(0L)
    val hours = ((status.millisUntilReset % 86_400_000L) / 3_600_000L).coerceAtLeast(0L)
    val countdownLabel = if (days > 0) "Resets in ${days}d ${hours}h" else "Resets in ${hours}h"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy((10f * scale).dp)
    ) {
        // Hero Weekly Progress Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFF8E6), Color(0xFFF4E1B8))))
                .border(1.6.dp, Color(0xFFC89B54), cardShape)
                .padding(horizontal = (12f * scale).dp, vertical = (10f * scale).dp),
            verticalArrangement = Arrangement.spacedBy((7f * scale).dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (status.isReady) "★ Chest Ready!" else "${status.starsEarned} / ${status.targetStars} • ${status.mission.title}",
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = (6f * scale).dp),
                    maxLines = 2,
                    style = MissionTightStyle.copy(
                        color = if (status.isReady) Color(0xFF9E5600) else JunglePalette.TextDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (12.8f * scale).coerceIn(11.2f, 14.5f).sp
                    )
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF6F4B1E).copy(alpha = 0.14f))
                        .border(1.dp, Color(0xFF8B5A2B).copy(alpha = 0.30f), RoundedCornerShape(50))
                        .padding(horizontal = (8f * scale).dp, vertical = (3f * scale).dp)
                ) {
                    Text(
                        text = countdownLabel,
                        maxLines = 1,
                        style = MissionTightStyle.copy(
                            color = JunglePalette.TextDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (9.5f * scale).coerceIn(8.5f, 11f).sp
                        )
                    )
                }
            }
            MissionProgressBar(
                fraction = status.fraction,
                fillColor = if (status.isReady) JungleButtonStyle.GREEN.mid else Color(0xFFF5A623),
                trackColor = Color(0xFF6F4B1E).copy(alpha = 0.18f),
                heightDp = (10f * scale).coerceIn(8f, 12f),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = when {
                    status.clockTamperDetected -> "Device date changed — restore automatic time"
                    status.claimed -> "You claimed this week's Jungle Star Chest!"
                    status.isReady -> "Choose your reward below:"
                    else -> status.mission.subtitle
                },
                style = MissionTightStyle.copy(
                    color = if (status.clockTamperDetected) Color(0xFF9C3A00) else JunglePalette.TextDark.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold,
                    fontSize = (10f * scale).coerceIn(9f, 11.5f).sp
                )
            )
        }

        // Reward Preview Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(
                    when {
                        status.claimed -> Brush.verticalGradient(listOf(Color(0xFFE7F4E1), Color(0xFFD3E9C9)))
                        status.isReady -> Brush.verticalGradient(listOf(Color(0xFFFFF0A6), Color(0xFFFFCA46)))
                        else -> Brush.verticalGradient(listOf(Color(0xFFFFFBF2), Color(0xFFF3E4C6)))
                    }
                )
                .border(
                    width = if (status.isReady) 2.dp else 1.4.dp,
                    color = when {
                        status.claimed -> Color(0xFF7CB368)
                        status.isReady -> Color(0xFFBA6E00)
                        else -> Color(0xFFC69856)
                    },
                    shape = cardShape
                )
                .padding(horizontal = (12f * scale).dp, vertical = (12f * scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((10f * scale).dp)
        ) {
            Text(
                text = if (status.claimed) "Weekly Chest Claimed" else "Jungle Star Chest",
                style = MissionTightStyle.copy(
                    color = JunglePalette.TextDark,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (14f * scale).coerceIn(12.5f, 16f).sp
                )
            )
            // Unambiguous reward summary: Free +30 Bananas OR Ad +30 Bananas + 1 Color Ball
            Row(
                horizontalArrangement = Arrangement.spacedBy((8f * scale).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.banana_coin),
                        contentDescription = null,
                        modifier = Modifier.size((22f * scale).dp)
                    )
                    Text(
                        text = "+${WeeklyStarChestPolicy.FREE_COIN_REWARD}",
                        style = MissionTightStyle.copy(
                            color = JunglePalette.TextDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (13f * scale).sp
                        )
                    )
                }
                if (adAvailable) {
                    Text(
                        text = "or AD:",
                        style = MissionTightStyle.copy(
                            color = JunglePalette.TextDark.copy(alpha = 0.65f),
                            fontWeight = FontWeight.Bold,
                            fontSize = (10f * scale).sp
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.banana_coin),
                            contentDescription = null,
                            modifier = Modifier.size((20f * scale).dp)
                        )
                        Text(
                            text = "+${WeeklyStarChestPolicy.AD_COIN_REWARD}",
                            style = MissionTightStyle.copy(
                                color = JunglePalette.TextDark,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (12.5f * scale).sp
                            )
                        )
                        Text(
                            text = "+",
                            style = MissionTightStyle.copy(
                                color = JunglePalette.TextDark.copy(alpha = 0.7f),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (12f * scale).sp
                            )
                        )
                        Image(
                            painter = painterResource(R.drawable.color_bubble),
                            contentDescription = null,
                            modifier = Modifier.size((22f * scale).dp)
                        )
                        Text(
                            text = "1",
                            style = MissionTightStyle.copy(
                                color = JunglePalette.TextDark,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (12.5f * scale).sp
                            )
                        )
                    }
                }
            }

            if (status.isReady) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy((8f * scale).dp)
                ) {
                    ClaimActionPill(
                        label = "FREE",
                        subLabel = "+${WeeklyStarChestPolicy.FREE_COIN_REWARD}",
                        enabled = !claiming,
                        pulseScale = 1f,
                        scale = scale,
                        style = JungleButtonStyle.GREEN,
                        onClick = onClaimFree,
                        modifier = Modifier.weight(1f)
                    )
                    if (adAvailable) {
                        ClaimActionPill(
                            label = "WATCH AD",
                            subLabel = "+${WeeklyStarChestPolicy.AD_COIN_REWARD}",
                            bonusIconRes = R.drawable.color_bubble,
                            bonusCountLabel = "1",
                            enabled = !claiming,
                            pulseScale = pulseScale,
                            scale = scale,
                            style = JungleButtonStyle.BLUE,
                            onClick = onClaimAd,
                            modifier = Modifier.weight(1.30f)
                        )
                    }
                }
            } else if (status.claimed) {
                StatusPill(
                    text = "Done for this week",
                    textColor = Color(0xFF3E7B24),
                    scale = scale,
                    modifier = Modifier.fillMaxWidth(0.7f)
                )
            }
        }
    }
}

@Preview(name = "Daily Missions", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun DailyMissionsDialogPreview() {
    val day = 20_100L
    val missions = DailyMissionGenerator.generate(day)
    val progress = mapOf(
        missions[0].id to DailyMissionPolicy.displayGoal(missions[0]),
        missions[1].id to DailyMissionPolicy.displayGoal(missions[1]),
        missions[2].id to (DailyMissionPolicy.displayGoal(missions[2]) / 2).coerceAtLeast(1),
        missions[3].id to (DailyMissionPolicy.displayGoal(missions[3]) / 3)
    )
    val status = DailyMissionPolicy.evaluate(
        effectiveDay = day,
        progressById = progress,
        claimedIds = setOf(missions[0].id),
        chestClaimed = false,
        nowMillis = day * 86_400_000L
    )
    MonkeyPopTheme {
        DailyMissionsDialogOverlay(
            visible = true,
            status = status,
            claimInFlight = false,
            onClaimMission = {},
            onClaimChest = {},
            onDismiss = {}
        )
    }
}
