package com.ravlal.monkeypop.ui.dialogs

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.DailyDayEntry
import com.ravlal.monkeypop.data.repository.DailyDayState
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import com.ravlal.monkeypop.data.repository.DailyLoginStatus
import com.ravlal.monkeypop.shop.Item
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

private val TightTextStyle = TextStyle(
    fontFamily = BalooFontFamily,
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)

@Composable
fun DailyLoginDialogOverlay(
    visible: Boolean,
    status: DailyLoginStatus,
    claimInFlight: Boolean,
    onClaimToday: () -> Unit,
    onClaimToday2xAd: () -> Unit,
    onRecoverMissedAd: (Int) -> Unit,
    onCountdownFinished: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var selectedMissedDay by remember(visible, status.claimedMask, status.recoveriesUsed) {
        mutableStateOf<DailyDayEntry?>(null)
    }
    var remainingMs by remember(visible, status.effectiveToday, status.millisUntilNextUnlock) {
        mutableLongStateOf(status.millisUntilNextUnlock)
    }

    LaunchedEffect(visible, status.canClaimToday, status.effectiveToday, status.millisUntilNextUnlock) {
        if (!visible || status.canClaimToday) return@LaunchedEffect
        remainingMs = status.millisUntilNextUnlock
        while (remainingMs > 0L) {
            delay(1.seconds)
            remainingMs = (remainingMs - 1_000L).coerceAtLeast(0L)
        }
        onCountdownFinished()
    }

    GameDialogOverlay(visible = visible, onDismissRequest = onDismiss) {
        val dimens = MonkeyPopTheme.dimens
        val isPreview = LocalInspectionMode.current
        val todayPulse = if (isPreview || !status.canClaimToday) {
            1f
        } else {
            val infinite = rememberInfiniteTransition(label = "dailyTodayPulse")
            val animated by infinite.animateFloat(
                initialValue = 1f,
                targetValue = 1.045f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dailyTodayScale"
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
            val isCompactHeight = maxHeight < 640.dp && !isLandscape

            // Balanced card width aligned with shared responsive dialog sizing.
            val cardWidth = compactDialogWidth(
                dimens.dialog.wideWidth,
                maxWidth,
                maxHeight
            )

            val scale = if (isLandscape) {
                0.84f
            } else {
                (cardWidth.value / 342f).coerceIn(0.84f, 1.15f)
            }

            // Cap plaque & close button on short landscape viewports.
            val plaqueHeight = if (isLandscape) 46.dp else (cardWidth * 0.20f).coerceAtMost(72.dp)
            val closeSize = if (isLandscape) 38.dp else (cardWidth * 0.132f).coerceAtMost(46.dp)
            val frameTopOffset = plaqueHeight * 0.42f

            // Safe insets clearing wood bezel and plaque overhang.
            val innerPadH = if (isLandscape) 32.dp else cardWidth * 0.095f
            val innerPadTop = plaqueHeight * 0.58f + (if (isLandscape) 6.dp else (10f * scale).dp)
            val innerPadBottom = if (isLandscape) 26.dp else cardWidth * 0.096f
            val maxBodyHeight = (maxHeight * (if (isLandscape) 0.88f else 0.84f) - frameTopOffset)
                .coerceAtLeast(180.dp)

            val chipHeight = if (isLandscape) 21.dp else (24f * scale).dp
            val chipFont = (if (isLandscape) 9.5f else (11f * scale).coerceIn(9.5f, 13f)).sp
            val gapAfterChips = if (isLandscape) 5.dp else (8f * scale).dp
            val gapBeforeCta = if (isLandscape) 6.dp else (10f * scale).dp
            val ctaHeight = if (isLandscape) 36.dp else if (isCompactHeight) 42.dp else (46f * scale).dp
            val ctaFont = (if (isLandscape) 13.5f else (15.5f * scale).coerceIn(13.5f, 18.5f)).sp

            val missed = selectedMissedDay
            val footerReserve = if (missed != null && missed.state == DailyDayState.MISSED_RECOVERABLE) {
                ctaHeight + 36.dp
            } else {
                ctaHeight
            }
            val tileGap = if (isLandscape) 6.dp else (8f * scale).dp
            val trayPad = if (isLandscape) 6.dp else (8f * scale).dp
            val availableTrayHeight = (
                maxBodyHeight - innerPadTop - innerPadBottom -
                    chipHeight - gapAfterChips - gapBeforeCta - footerReserve
                ).coerceAtLeast(120.dp)
            // Compute plump 3 + 3 + wide Day 7 height guaranteed to fit ALL 7 days with zero scrolling.
            val idealTileHeight = if (isLandscape) 52.dp else if (isCompactHeight) 74.dp else (86f * scale).dp
            val idealJackpotHeight = if (isLandscape) 50.dp else if (isCompactHeight) 66.dp else (78f * scale).dp
            val rawRegularHeight = ((availableTrayHeight - trayPad * 2 - tileGap * 2) * 0.355f)
            val tileHeight = rawRegularHeight.coerceAtMost(idealTileHeight).coerceAtLeast(44.dp)
            val jackpotHeight = (availableTrayHeight - trayPad * 2 - tileGap * 2 - tileHeight * 2)
                .coerceAtMost(idealJackpotHeight)
                .coerceAtLeast(44.dp)
            val trayShape = RoundedCornerShape((14f * scale).dp)

            JungleDialogCard(
                title = "Daily Login",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDismiss,
                contentTopPadding = innerPadTop,
                contentBottomPadding = innerPadBottom,
                contentHorizontalPadding = innerPadH,
                scrollable = false,
                plaqueHeight = plaqueHeight,
                closeSize = closeSize,
                maxBodyHeight = maxBodyHeight,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                // Hero streak banner matching DailyMissionsDialog (shows status + 7-segment progress)
                val bannerShape = RoundedCornerShape((13f * scale).dp)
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
                        .padding(horizontal = (10f * scale).dp, vertical = (6.5f * scale).dp),
                    verticalArrangement = Arrangement.spacedBy((5f * scale).dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val headerStatusText = when {
                            status.canClaimToday -> "★ Day ${status.todayIndex + 1} Gift Ready!"
                            status.daySevenRequiresRecovery -> {
                                val reqDay = status.recoverableDayForDaySeven?.reward?.day
                                if (reqDay != null) "Recover Day $reqDay to Unlock Day 7!"
                                else "Day 7 Locked • ${status.claimedCount} Claimed"
                            }
                            status.todayIndex == 6 && status.daySevenStreakBroken ->
                                "Day 7 Locked • ${status.claimedCount} Claimed"
                            else -> "Day ${status.todayIndex + 1} of ${DailyLoginPolicy.TOTAL_DAYS} • ${status.claimedCount} Claimed"
                        }
                        val headerHighlighted = status.canClaimToday || status.daySevenRequiresRecovery
                        Text(
                            text = headerStatusText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TightTextStyle.copy(
                                color = if (headerHighlighted) Color(0xFF9E5600) else JunglePalette.TextDark,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (11.8f * scale).coerceIn(10.2f, 13.5f).sp
                            )
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF6F4B1E).copy(alpha = 0.14f))
                                .border(1.dp, Color(0xFF8B5A2B).copy(alpha = 0.30f), RoundedCornerShape(50))
                                .padding(horizontal = (7f * scale).dp, vertical = (2.5f * scale).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Week ${status.cycle}",
                                maxLines = 1,
                                style = TightTextStyle.copy(
                                    color = JunglePalette.TextDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (9.2f * scale).coerceIn(8.2f, 10.5f).sp
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy((3.5f * scale).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        status.entries.forEach { entry ->
                            val segColor = when (entry.state) {
                                DailyDayState.CLAIMED -> Color(0xFF66B344)
                                DailyDayState.TODAY -> Color(0xFFFFC107)
                                DailyDayState.MISSED_RECOVERABLE -> Color(0xFFE67E22)
                                DailyDayState.MISSED_LOCKED -> Color(0xFFB4A389)
                                DailyDayState.UPCOMING -> Color(0xFF7B5728).copy(alpha = 0.18f)
                            }
                            val segBorder = when (entry.state) {
                                DailyDayState.CLAIMED -> Color(0xFF3E7B24)
                                DailyDayState.TODAY -> Color(0xFFB26A00)
                                DailyDayState.MISSED_RECOVERABLE -> Color(0xFF9C4D00)
                                DailyDayState.MISSED_LOCKED -> Color(0xFF84745C)
                                DailyDayState.UPCOMING -> Color(0xFF9B7948).copy(alpha = 0.35f)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((8f * scale).coerceIn(6f, 10f).dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(segColor)
                                    .border(1.dp, segBorder, RoundedCornerShape(50))
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(gapAfterChips))

                // Recessed 3 + 3 + featured Day 7 calendar tray (all 7 days always visible, zero scrolling)
                val firstSix = status.entries.take(6)
                val daySeven = status.entries.getOrNull(6)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(trayShape)
                        .background(JunglePalette.RecessedPillBg.copy(alpha = 0.62f))
                        .border(
                            width = 1.5.dp,
                            color = JunglePalette.CreamInnerShadow.copy(alpha = 0.7f),
                            shape = trayShape
                        )
                        .padding(trayPad),
                    verticalArrangement = Arrangement.spacedBy(tileGap)
                ) {
                    firstSix.chunked(3).forEach { rowEntries ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(tileGap)
                        ) {
                            rowEntries.forEach { entry ->
                                DailyDayTile(
                                    entry = entry,
                                    isToday = entry.dayIndex == status.todayIndex,
                                    selected = selectedMissedDay?.dayIndex == entry.dayIndex,
                                    height = tileHeight,
                                    scale = scale,
                                    compact = isLandscape,
                                    pulseScale = if (entry.state == DailyDayState.TODAY && !status.clockTamperDetected) todayPulse else 1f,
                                    onClick = {
                                        if (entry.state == DailyDayState.MISSED_RECOVERABLE && !claimInFlight && !status.clockTamperDetected) {
                                            selectedMissedDay = entry
                                        } else if (entry.state == DailyDayState.TODAY) {
                                            selectedMissedDay = null
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (daySeven != null) {
                        val recoverableForDay7 = status.recoverableDayForDaySeven
                        DailyJackpotTile(
                            entry = daySeven,
                            isToday = daySeven.dayIndex == status.todayIndex,
                            selected = selectedMissedDay?.dayIndex == daySeven.dayIndex,
                            requiresRecovery = status.daySevenRequiresRecovery,
                            streakBroken = status.daySevenStreakBroken,
                            recoverableDayNumber = recoverableForDay7?.reward?.day,
                            height = jackpotHeight,
                            scale = scale,
                            compact = isLandscape,
                            pulseScale = if (daySeven.state == DailyDayState.TODAY && !status.clockTamperDetected) todayPulse else 1f,
                            onClick = {
                                if (recoverableForDay7 != null && !claimInFlight && !status.clockTamperDetected) {
                                    selectedMissedDay = recoverableForDay7
                                } else if (daySeven.state == DailyDayState.MISSED_RECOVERABLE && !claimInFlight && !status.clockTamperDetected) {
                                    selectedMissedDay = daySeven
                                } else if (daySeven.state == DailyDayState.TODAY) {
                                    selectedMissedDay = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(gapBeforeCta))

                // Footer action zone
                when {
                    status.clockTamperDetected -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(percent = 50))
                                .background(Color(0xFFFFE5D0))
                                .border(1.4.dp, Color(0xFFD86C00), RoundedCornerShape(percent = 50))
                                .padding(vertical = 8.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Device date changed — restore automatic time",
                                style = TightTextStyle.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (11f * scale).coerceIn(9.5f, 13f).sp,
                                    color = Color(0xFF7D2E00),
                                    textAlign = TextAlign.Center
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    missed != null && missed.state == DailyDayState.MISSED_RECOVERABLE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape((12f * scale).dp))
                                .background(JunglePalette.RecessedPillBg)
                                .border(1.5.dp, Color(0xFFD86C00), RoundedCornerShape((12f * scale).dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Recover Day ${missed.reward.day} with Ad? (1 max/cycle)",
                                style = TightTextStyle.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (11f * scale).coerceIn(9.5f, 13f).sp,
                                    color = JunglePalette.TextDark,
                                    textAlign = TextAlign.Center
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                JungleGlossyPillButton(
                                    style = JungleButtonStyle.ORANGE,
                                    height = (ctaHeight - 4.dp).coerceAtLeast(34.dp),
                                    onClick = { selectedMissedDay = null },
                                    modifier = Modifier.weight(0.9f)
                                ) {
                                    OutlinedBalooText(
                                        text = "Cancel",
                                        fontSize = (ctaFont.value * 0.88f).sp,
                                        fillColor = JungleButtonStyle.ORANGE.textColor,
                                        outlineColor = JungleButtonStyle.ORANGE.textOutline,
                                        outlineWidthDp = 1.5.dp
                                    )
                                }
                                JungleGlossyPillButton(
                                    style = JungleButtonStyle.BLUE,
                                    height = (ctaHeight - 4.dp).coerceAtLeast(34.dp),
                                    onClick = {
                                        if (!claimInFlight) {
                                            selectedMissedDay = null
                                            onRecoverMissedAd(missed.dayIndex)
                                        }
                                    },
                                    modifier = Modifier.weight(1.3f)
                                ) {
                                    OutlinedBalooText(
                                        text = if (claimInFlight) "..." else "Watch Ad",
                                        fontSize = (ctaFont.value * 0.88f).sp,
                                        fillColor = JungleButtonStyle.BLUE.textColor,
                                        outlineColor = JungleButtonStyle.BLUE.textOutline,
                                        outlineWidthDp = 2.dp
                                    )
                                }
                            }
                        }
                    }

                    status.canClaimToday -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy((8f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.GREEN,
                                height = ctaHeight,
                                onClick = { if (!claimInFlight) onClaimToday() },
                                modifier = Modifier.weight(0.95f)
                            ) {
                                OutlinedBalooText(
                                    text = if (claimInFlight) "..." else "Claim",
                                    fontSize = ctaFont,
                                    fillColor = Color.White,
                                    outlineColor = JungleButtonStyle.GREEN.textOutline,
                                    outlineWidthDp = 2.2.dp
                                )
                            }
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.BLUE,
                                height = ctaHeight,
                                onClick = { if (!claimInFlight) onClaimToday2xAd() },
                                modifier = Modifier.weight(1.25f)
                            ) {
                                OutlinedBalooText(
                                    text = if (claimInFlight) "..." else "Watch Ad 2×",
                                    fontSize = (ctaFont.value * 0.88f).sp,
                                    fillColor = JungleButtonStyle.BLUE.textColor,
                                    outlineColor = JungleButtonStyle.BLUE.textOutline,
                                    outlineWidthDp = 2.2.dp
                                )
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(percent = 50))
                                .background(JunglePalette.RecessedPillBg)
                                .border(1.2.dp, JunglePalette.CreamInnerShadow, RoundedCornerShape(percent = 50))
                                .padding(vertical = 6.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val reqDayForDay7 = status.recoverableDayForDaySeven?.reward?.day
                            val hasRecoverable = status.entries.any { it.state == DailyDayState.MISSED_RECOVERABLE }
                            when {
                                status.daySevenRequiresRecovery && reqDayForDay7 != null -> {
                                    Text(
                                        text = "Recover Day $reqDayForDay7 with Ad to unlock Day 7!",
                                        style = TightTextStyle.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = (11f * scale).coerceIn(9.5f, 13f).sp,
                                            color = Color(0xFFB35300)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "New week in ${DailyLoginPolicy.formatCountdown(remainingMs)}",
                                        style = TightTextStyle.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (9.5f * scale).coerceIn(8.5f, 11f).sp,
                                            color = JunglePalette.TextDark.copy(alpha = 0.8f)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                status.todayIndex == 6 && status.daySevenStreakBroken -> {
                                    Text(
                                        text = "Day 7 locked — 2+ days missed",
                                        style = TightTextStyle.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = (11f * scale).coerceIn(9.5f, 13f).sp,
                                            color = Color(0xFF6B5D4D)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "New week in ${DailyLoginPolicy.formatCountdown(remainingMs)}",
                                        style = TightTextStyle.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (9.5f * scale).coerceIn(8.5f, 11f).sp,
                                            color = JunglePalette.TextDark.copy(alpha = 0.8f)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                else -> {
                                    Text(
                                        text = "Next reward in ${DailyLoginPolicy.formatCountdown(remainingMs)}",
                                        style = TightTextStyle.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = (12.5f * scale).coerceIn(10.5f, 15f).sp,
                                            color = JunglePalette.TextDark
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (hasRecoverable) {
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = "Tap an AD day to recover (1 max)",
                                            style = TightTextStyle.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = (9.5f * scale).coerceIn(8.5f, 11f).sp,
                                                color = Color(0xFFB35300)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    text: String,
    textColor: Color,
    bgColor: Color,
    borderColor: Color,
    fontSize: TextUnit,
    height: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(percent = 50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(percent = 50))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TightTextStyle.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                color = textColor,
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DailyDayTile(
    entry: DailyDayEntry,
    isToday: Boolean,
    selected: Boolean,
    height: Dp,
    scale: Float,
    compact: Boolean,
    pulseScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMilestone = entry.reward.isMilestone

    val bgBrush = when (entry.state) {
        DailyDayState.TODAY -> Brush.verticalGradient(listOf(Color(0xFFFFF8B0), Color(0xFFFFB800)))
        DailyDayState.CLAIMED -> Brush.verticalGradient(listOf(Color(0xFFD6F7C2), Color(0xFF8CD964)))
        DailyDayState.MISSED_RECOVERABLE -> Brush.verticalGradient(listOf(Color(0xFFFFDFC2), Color(0xFFFFA764)))
        DailyDayState.MISSED_LOCKED -> Brush.verticalGradient(listOf(Color(0xFFE0D7CA), Color(0xFFC0B19D)))
        DailyDayState.UPCOMING -> if (isMilestone) {
            Brush.verticalGradient(listOf(Color(0xFFFFF5D0), Color(0xFFFFDC7A)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFFAF0), Color(0xFFF3DAA9)))
        }
    }
    val borderColor = when {
        selected -> Color(0xFFB83B00)
        entry.state == DailyDayState.TODAY -> Color(0xFFD86C00)
        entry.state == DailyDayState.CLAIMED -> Color(0xFF1B7A0D)
        entry.state == DailyDayState.MISSED_RECOVERABLE -> Color(0xFFB83B00)
        entry.state == DailyDayState.MISSED_LOCKED -> Color(0xFF8B7D6B)
        isMilestone -> Color(0xFFD48806)
        else -> Color(0xFFC69C62)
    }
    val headerBg = when (entry.state) {
        DailyDayState.TODAY -> Color(0xFFD86C00)
        DailyDayState.CLAIMED -> Color(0xFF1B7A0D)
        DailyDayState.MISSED_RECOVERABLE -> Color(0xFFB83B00)
        DailyDayState.MISSED_LOCKED -> Color(0xFF8B7D6B)
        DailyDayState.UPCOMING -> if (isMilestone) Color(0xFFC47A00) else Color(0xFF9C7240)
    }
    val labelText = if (isToday) "Today" else "Day ${entry.reward.day}"
    val amountText = "+${entry.reward.amount}"
    val amountColor = when (entry.state) {
        DailyDayState.TODAY -> Color(0xFF6B2B00)
        DailyDayState.CLAIMED -> Color(0xFF145C08)
        else -> JunglePalette.TextDark
    }

    val fontScaleClamp = LocalDensity.current.fontScale.let { if (it > 1.25f) 1.25f / it else 1f }
    val corner = (if (compact) 9f else 12f * scale).dp
    val headerFont = ((if (compact) 8f else (10.5f * scale).coerceIn(9f, 12.5f)) * fontScaleClamp).sp
    val amtFont = ((if (compact) 10f else (12.5f * scale).coerceIn(10.5f, 15f)) * fontScaleClamp).sp
    val iconSize = (height.value * (if (compact) 0.42f else 0.46f)).coerceIn(20f, 44f).dp
    val headerHeight = (if (compact) 14f else 19f * scale).dp

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .clip(RoundedCornerShape(corner))
            .background(bgBrush)
            .border(
                width = if (entry.state == DailyDayState.TODAY || selected || isMilestone) 2.2.dp else 1.6.dp,
                color = borderColor,
                shape = RoundedCornerShape(corner)
            )
            .clickable(
                enabled = entry.state == DailyDayState.MISSED_RECOVERABLE || entry.state == DailyDayState.TODAY,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .alpha(if (entry.state == DailyDayState.MISSED_LOCKED) 0.60f else 1f)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
                    .background(headerBg)
                    .padding(horizontal = 5.dp)
            ) {
                Text(
                    text = labelText,
                    style = TightTextStyle.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = headerFont,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center)
                )
                when {
                    entry.state == DailyDayState.CLAIMED -> {
                        Text(
                            text = "✓",
                            style = TightTextStyle.copy(
                                fontSize = headerFont,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }

                    entry.state == DailyDayState.MISSED_RECOVERABLE -> {
                        Text(
                            text = "AD",
                            style = TightTextStyle.copy(
                                fontSize = (headerFont.value * 0.84f).sp,
                                color = Color(0xFFFFF2B8),
                                fontWeight = FontWeight.ExtraBold
                            ),
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }

                    isMilestone -> {
                        Text(
                            text = "★",
                            style = TightTextStyle.copy(
                                fontSize = headerFont,
                                color = Color(0xFFFFF099),
                                fontWeight = FontWeight.ExtraBold
                            ),
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }

            Image(
                painter = painterResource(id = rewardDrawableRes(entry.reward.item)),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(iconSize)
            )

            Text(
                text = amountText,
                style = TightTextStyle.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = amtFont,
                    color = amountColor
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = if (compact) 1.dp else 3.dp)
            )
        }
    }
}

@Composable
private fun DailyJackpotTile(
    entry: DailyDayEntry,
    isToday: Boolean,
    selected: Boolean,
    requiresRecovery: Boolean,
    streakBroken: Boolean,
    recoverableDayNumber: Int?,
    height: Dp,
    scale: Float,
    compact: Boolean,
    pulseScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuallyLocked = entry.state == DailyDayState.MISSED_LOCKED || streakBroken
    val bgBrush = when {
        entry.state == DailyDayState.TODAY -> Brush.horizontalGradient(listOf(Color(0xFFFFF4A3), Color(0xFFFFB703), Color(0xFFFFE57F)))
        entry.state == DailyDayState.CLAIMED -> Brush.horizontalGradient(listOf(Color(0xFFD6F7C2), Color(0xFF8CD964)))
        requiresRecovery || entry.state == DailyDayState.MISSED_RECOVERABLE -> Brush.horizontalGradient(listOf(Color(0xFFFFDFC2), Color(0xFFFFA764)))
        visuallyLocked -> Brush.horizontalGradient(listOf(Color(0xFFE0D7CA), Color(0xFFC0B19D)))
        else -> Brush.horizontalGradient(listOf(Color(0xFFFFF2B8), Color(0xFFFFD166), Color(0xFFFFE8A3)))
    }
    val borderColor = when {
        selected -> Color(0xFFB83B00)
        entry.state == DailyDayState.TODAY -> Color(0xFFD86C00)
        entry.state == DailyDayState.CLAIMED -> Color(0xFF1B7A0D)
        requiresRecovery || entry.state == DailyDayState.MISSED_RECOVERABLE -> Color(0xFFB83B00)
        visuallyLocked -> Color(0xFF8B7D6B)
        else -> Color(0xFFCC7A00)
    }
    val headerBg = when {
        entry.state == DailyDayState.TODAY -> Color(0xFFD86C00)
        entry.state == DailyDayState.CLAIMED -> Color(0xFF1B7A0D)
        requiresRecovery || entry.state == DailyDayState.MISSED_RECOVERABLE -> Color(0xFFB83B00)
        visuallyLocked -> Color(0xFF8B7D6B)
        else -> Color(0xFFB86B00)
    }
    val fontScaleClamp = LocalDensity.current.fontScale.let { if (it > 1.25f) 1.25f / it else 1f }
    val corner = (if (compact) 10f else 13f * scale).dp
    val headerHeight = (if (compact) 15f else 20f * scale).dp
    val headerFont = ((if (compact) 8.5f else (11f * scale).coerceIn(9.5f, 13f)) * fontScaleClamp).sp
    val amtFont = ((if (compact) 12f else (15f * scale).coerceIn(12f, 18f)) * fontScaleClamp).sp
    val iconSize = (height.value * (if (compact) 0.48f else 0.54f)).coerceIn(24f, 44f).dp
    val ribbonText = when {
        entry.state == DailyDayState.CLAIMED -> "DAY 7 ★ CLAIMED ✓"
        requiresRecovery && recoverableDayNumber != null -> "DAY 7 ★ RECOVER DAY $recoverableDayNumber"
        streakBroken -> "DAY 7 ★ LOCKED (2+ MISSED)"
        entry.state == DailyDayState.MISSED_RECOVERABLE -> "DAY 7 ★ TAP AD"
        isToday -> "TODAY ★ GRAND REWARD"
        else -> "DAY 7 ★ GRAND REWARD"
    }
    val bonusItem = entry.reward.bonusItem

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .clip(RoundedCornerShape(corner))
            .background(bgBrush)
            .border(
                width = if (entry.state == DailyDayState.TODAY || selected) 2.6.dp else 2.2.dp,
                color = borderColor,
                shape = RoundedCornerShape(corner)
            )
            .clickable(
                enabled = requiresRecovery || entry.state == DailyDayState.MISSED_RECOVERABLE || entry.state == DailyDayState.TODAY,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .alpha(
                when {
                    requiresRecovery -> 0.85f
                    visuallyLocked -> 0.60f
                    else -> 1f
                }
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
                    .background(headerBg)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ribbonText,
                    style = TightTextStyle.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = headerFont,
                        color = Color(0xFFFFF8D6),
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = rewardDrawableRes(entry.reward.item)),
                    contentDescription = "Bananas",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = " +${entry.reward.amount}",
                    style = TightTextStyle.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = amtFont,
                        color = if (entry.state == DailyDayState.CLAIMED) Color(0xFF145C08) else Color(0xFF5D2600)
                    ),
                    maxLines = 1
                )
                if (bonusItem != null && entry.reward.bonusAmount > 0) {
                    Text(
                        text = "  +  ",
                        style = TightTextStyle.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = amtFont,
                            color = Color(0xFF8C4A00)
                        )
                    )
                    Image(
                        painter = painterResource(id = rewardDrawableRes(bonusItem)),
                        contentDescription = "Bomb",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = " ×${entry.reward.bonusAmount}",
                        style = TightTextStyle.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = amtFont,
                            color = if (entry.state == DailyDayState.CLAIMED) Color(0xFF145C08) else Color(0xFF5D2600)
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun rewardDrawableRes(item: String): Int = when (item) {
    Item.COIN -> R.drawable.banana_coin
    Item.COLOR_BALL -> R.drawable.product_color_ball
    Item.FIREBALL -> R.drawable.product_fireball
    Item.BOMB -> R.drawable.product_bomb
    else -> R.drawable.banana_coin
}

private fun sampleDailyStatus(): DailyLoginStatus {
    val startDay = 20_000L
    val nowMs = (startDay + 3) * DailyLoginPolicy.MILLIS_PER_DAY
    val sampleProfile = UserProfileEntity(
        dailyCycle = 1,
        dailyStartDay = startDay,
        dailyClaimedMask = 0b0011, // Days 1 & 2 claimed; Day 3 ★ missed (AD); Day 4 TODAY
        dailyRecoveriesUsed = 0,
        dailyLastSeenDay = startDay + 3
    )
    return DailyLoginPolicy.evaluate(sampleProfile, nowMs)
}

@Preview(name = "Daily Login - Phone", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun DailyLoginDialogPreview() {
    MonkeyPopTheme {
        DailyLoginDialogOverlay(
            visible = true,
            status = sampleDailyStatus(),
            claimInFlight = false,
            onClaimToday = {},
            onClaimToday2xAd = {},
            onRecoverMissedAd = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Daily Login - Small Phone", device = "spec:width=320dp,height=568dp,dpi=320")
@Composable
private fun DailyLoginSmallPhonePreview() {
    MonkeyPopTheme {
        DailyLoginDialogOverlay(
            visible = true,
            status = sampleDailyStatus(),
            claimInFlight = false,
            onClaimToday = {},
            onClaimToday2xAd = {},
            onRecoverMissedAd = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Daily Login - Tablet", device = "spec:width=800dp,height=1280dp,dpi=240")
@Composable
private fun DailyLoginTabletPreview() {
    MonkeyPopTheme {
        DailyLoginDialogOverlay(
            visible = true,
            status = sampleDailyStatus(),
            claimInFlight = false,
            onClaimToday = {},
            onClaimToday2xAd = {},
            onRecoverMissedAd = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Daily Login - Landscape", device = "spec:width=800dp,height=360dp,dpi=320")
@Composable
private fun DailyLoginLandscapePreview() {
    MonkeyPopTheme {
        DailyLoginDialogOverlay(
            visible = true,
            status = sampleDailyStatus(),
            claimInFlight = false,
            onClaimToday = {},
            onClaimToday2xAd = {},
            onRecoverMissedAd = {},
            onDismiss = {}
        )
    }
}
