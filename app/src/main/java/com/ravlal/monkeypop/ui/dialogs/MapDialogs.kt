package com.ravlal.monkeypop.ui.dialogs

import android.graphics.Bitmap
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import com.ravlal.monkeypop.data.repository.WheelDailyPolicy
import com.ravlal.monkeypop.data.repository.WheelStatus
import com.ravlal.monkeypop.services.ads.findActivity
import com.ravlal.monkeypop.services.cloud.PlayGamesStats
import com.ravlal.monkeypop.services.share.ShareChallenge
import com.ravlal.monkeypop.shop.PrizeManager
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import kotlin.math.pow
import com.ravlal.monkeypop.ui.components.ShopNativeAd
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.compactCount
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.Brown
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import com.ravlal.monkeypop.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

data class ShopProductUi(
    val id: String,
    val name: String,
    val price: Int,
    @DrawableRes val imageRes: Int
)

@Composable
fun CloudRestoreDialogOverlay(
    localLevel: Int,
    localCoins: Int,
    cloudLevel: Int,
    cloudCoins: Int,
    onNotNow: () -> Unit,
    onLoadCloud: () -> Unit
) {
    GameDialogOverlay(visible = true, onDismissRequest = onNotNow) {
        val dimens = MonkeyPopTheme.dimens
        val cardWidth = compactDialogWidth(
            dimens.dialog.wideWidth, dimens.screenWidth, dimens.screenHeight
        )
        val bodySize = (cardWidth.value * 0.060f).coerceIn(16f, 20f).sp
        val buttonSize = (cardWidth.value * 0.056f).coerceIn(15f, 19f).sp
        val buttonHeight = (cardWidth * 0.17f).coerceAtLeast(48.dp)

        JungleDialogCard(
            title = "Cloud Save Found",
            cardWidth = cardWidth,
            contentTopPadding = cardWidth * 0.18f,
            contentBottomPadding = cardWidth * 0.10f,
            contentHorizontalPadding = cardWidth * 0.075f,
            modifier = Modifier.popInEntrance(delayIndex = 0)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(cardWidth * 0.045f)
            ) {
                CloudProgressRow("This device", localLevel, localCoins, bodySize)
                CloudProgressRow("Cloud save", cloudLevel, cloudCoins, bodySize)
                Text(
                    text = "Load cloud progress on this device?",
                    modifier = Modifier.fillMaxWidth().padding(top = cardWidth * 0.015f),
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = bodySize,
                    color = JunglePalette.TextDark,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.035f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.ORANGE,
                        onClick = onNotNow,
                        height = buttonHeight,
                        modifier = Modifier.weight(1f).popInEntrance(delayIndex = 0)
                    ) {
                        OutlinedBalooText(
                            text = "Not Now",
                            fontSize = buttonSize,
                            fillColor = JungleButtonStyle.ORANGE.textColor,
                            outlineColor = JungleButtonStyle.ORANGE.textOutline,
                            outlineWidthDp = 2.dp
                        )
                    }
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.GREEN,
                        onClick = onLoadCloud,
                        height = buttonHeight,
                        modifier = Modifier.weight(1f).popInEntrance(delayIndex = 1)
                    ) {
                        OutlinedBalooText(
                            text = "Load Cloud",
                            fontSize = buttonSize,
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

@Composable
private fun CloudProgressRow(label: String, level: Int, coins: Int, fontSize: androidx.compose.ui.unit.TextUnit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            fontFamily = BalooFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (fontSize.value * 0.92f).sp,
            color = JunglePalette.TextDark,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Level ${level.coerceAtLeast(1)}\n${compactCount(coins.coerceAtLeast(0))} bananas",
            modifier = Modifier.fillMaxWidth(),
            fontFamily = BalooFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            color = JunglePalette.TextDark,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun PlayerNameDialogOverlay(
    visible: Boolean,
    playerName: String,
    completedLevels: Int,
    currentLevel: Int,
    totalLevels: Int,
    onDismiss: () -> Unit,
    totalStars: Int = 0,
    threeStarLevels: Int = 0,
    avatarBitmap: Bitmap? = null,
    allowTestReset: Boolean = false,
    resetting: Boolean = false,
    onReset: () -> Unit = {},
    showCloudSignIn: Boolean = false,
    onCloudSignIn: () -> Unit = {},
    onOpenMedals: (() -> Unit)? = null,
    onOpenHighScores: (() -> Unit)? = null,
    onSaveName: (String) -> Boolean = { false }
) {
    val context = LocalContext.current
    var confirmingReset by remember(visible) { mutableStateOf(false) }
    var editingName by remember(visible) { mutableStateOf(false) }
    var draftName by remember(visible, playerName) { mutableStateOf(playerName) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(editingName) {
        if (editingName) {
            draftName = playerName
            delay(80.milliseconds)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val handleClose: () -> Unit = {
        if (!resetting) {
            keyboardController?.hide()
            when {
                confirmingReset -> confirmingReset = false
                editingName -> editingName = false
                else -> onDismiss()
            }
        }
    }

    val submitName: () -> Unit = {
        val cleaned = draftName.filter { it.isLetter() }.take(UserProfileEntity.MAX_PLAYER_NAME_LENGTH)
        if (cleaned.isNotEmpty()) {
            if (cleaned == playerName || onSaveName(cleaned)) {
                keyboardController?.hide()
                editingName = false
            }
        }
    }

    GameDialogOverlay(
        visible = visible,
        onDismissRequest = handleClose,
        dismissOnScrimClick = !resetting
    ) {
        val dimens = MonkeyPopTheme.dimens
        val cardWidth = compactDialogWidth(
            dimens.dialog.width,
            dimens.screenWidth, dimens.screenHeight
        )
        val nameTextSize = (cardWidth.value * 0.072f).coerceIn(19f, 25f).sp
        val statValueSize = (cardWidth.value * 0.076f).coerceIn(20f, 26f).sp
        val statLabelSize = (cardWidth.value * 0.038f).coerceIn(11f, 13f).sp
        val progressTextSize = (cardWidth.value * 0.049f).coerceIn(13f, 16f).sp
        val buttonTextSize = (cardWidth.value * 0.064f).coerceIn(16f, 21f).sp
        val safeCurrent = currentLevel.coerceIn(1, totalLevels.coerceAtLeast(1))
        val isEndless = totalLevels >= 1_000_000
        val safeCompleted = if (isEndless) completedLevels.coerceAtLeast(0)
            else completedLevels.coerceIn(0, totalLevels)
        val chapterSize = 50
        val chapterNumber = (safeCompleted / chapterSize) + 1
        val chapterCompleted = safeCompleted % chapterSize
        val progressLabel = if (isEndless) "Chapter $chapterNumber" else "Jungle Journey"
        val progressFraction = if (isEndless) {
            (chapterCompleted.toFloat() / chapterSize.toFloat()).coerceIn(0f, 1f)
        } else if (totalLevels > 0) {
            (safeCompleted.toFloat() / totalLevels.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val progressValueText = if (isEndless) "$chapterCompleted / $chapterSize"
            else "${(progressFraction * 100f).toInt()}%"
        val initial = playerName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"

        JungleDialogCard(
            title = when {
                confirmingReset -> "Reset Progress?"
                editingName -> "Edit Name"
                else -> "Player"
            },
            monkeyMood = MonkeyMood.NONE,
            showCloseButton = !resetting,
            onCloseClick = handleClose,
            cardWidth = cardWidth,
            contentTopPadding = cardWidth * 0.175f,
            contentBottomPadding = cardWidth * 0.105f,
            contentHorizontalPadding = cardWidth * 0.105f,
            modifier = Modifier.popInEntrance(delayIndex = 0)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(cardWidth * 0.038f)
            ) {
                when {
                    confirmingReset -> {
                        Text(
                            text = if (resetting) "Resetting your cloud save…" else
                                "Reset to Level 1? Your progress, bananas and boosters will be erased on all devices.",
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = progressTextSize,
                            color = JunglePalette.TextDark,
                            textAlign = TextAlign.Center
                        )
                        if (!resetting) {
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.RED,
                                onClick = onReset,
                                height = cardWidth * 0.145f,
                                modifier = Modifier.fillMaxWidth(0.84f)
                            ) {
                                OutlinedBalooText(
                                    text = "Reset",
                                    fontSize = buttonTextSize,
                                    fillColor = JungleButtonStyle.RED.textColor,
                                    outlineColor = JungleButtonStyle.RED.textOutline,
                                    outlineWidthDp = 2.5.dp
                                )
                            }
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.ORANGE,
                                onClick = { confirmingReset = false },
                                height = cardWidth * 0.145f,
                                modifier = Modifier.fillMaxWidth(0.84f)
                            ) {
                                OutlinedBalooText(
                                    text = "Cancel",
                                    fontSize = buttonTextSize,
                                    fillColor = JungleButtonStyle.ORANGE.textColor,
                                    outlineColor = JungleButtonStyle.ORANGE.textOutline,
                                    outlineWidthDp = 2.5.dp
                                )
                            }
                        }
                    }

                    editingName -> {
                        val canSave = draftName.isNotEmpty()
                        Text(
                            text = "Up to ${UserProfileEntity.MAX_PLAYER_NAME_LENGTH} letters",
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = progressTextSize,
                            color = JunglePalette.TextDark.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(cardWidth * 0.165f)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            JunglePalette.RecessedPillTopShadow,
                                            JunglePalette.RecessedPillBg
                                        )
                                    )
                                )
                                .border(
                                    width = 2.dp,
                                    color = JunglePalette.WoodMid.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(percent = 50)
                                )
                                .padding(horizontal = cardWidth * 0.065f),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = draftName,
                                onValueChange = { input ->
                                    draftName = input.filter { it.isLetter() }
                                        .take(UserProfileEntity.MAX_PLAYER_NAME_LENGTH)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = JunglePalette.TextDark,
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = nameTextSize,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(JunglePalette.LeafDark),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitName() })
                            )
                            if (draftName.isEmpty()) {
                                Text(
                                    text = "Your name",
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = nameTextSize,
                                    color = JunglePalette.TextDark.copy(alpha = 0.45f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        Text(
                            text = "${draftName.length}/${UserProfileEntity.MAX_PLAYER_NAME_LENGTH}",
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = statLabelSize,
                            color = JunglePalette.TextDark.copy(alpha = 0.68f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.035f)
                        ) {
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.ORANGE,
                                onClick = {
                                    keyboardController?.hide()
                                    editingName = false
                                },
                                height = cardWidth * 0.15f,
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedBalooText(
                                    text = "Cancel",
                                    fontSize = buttonTextSize,
                                    fillColor = JungleButtonStyle.ORANGE.textColor,
                                    outlineColor = JungleButtonStyle.ORANGE.textOutline,
                                    outlineWidthDp = 2.dp
                                )
                            }
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.GREEN,
                                onClick = { if (canSave) submitName() },
                                enabled = canSave,
                                height = cardWidth * 0.15f,
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (canSave) 1f else 0.55f)
                            ) {
                                OutlinedBalooText(
                                    text = "Save",
                                    fontSize = buttonTextSize,
                                    fillColor = JungleButtonStyle.GREEN.textColor,
                                    outlineColor = JungleButtonStyle.GREEN.textOutline,
                                    outlineWidthDp = 2.dp
                                )
                            }
                        }
                    }

                    else -> {
                        // Hero Identity Card: Avatar initial + Player name + inline Edit pencil
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            JunglePalette.RecessedPillTopShadow.copy(alpha = 0.85f),
                                            JunglePalette.RecessedPillBg
                                        )
                                    )
                                )
                                .border(
                                    width = 1.2.dp,
                                    color = JunglePalette.WoodHighlight.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .padding(
                                    horizontal = cardWidth * 0.038f,
                                    vertical = cardWidth * 0.028f
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.03f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(cardWidth * 0.132f)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(JunglePalette.LeafBright, JunglePalette.LeafDark)
                                        )
                                    )
                                    .border(
                                        width = 2.dp,
                                        color = JunglePalette.StarGoldMid,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBitmap != null && !avatarBitmap.isRecycled) {
                                    val avatarImage = remember(avatarBitmap) { avatarBitmap.asImageBitmap() }
                                    Image(
                                        bitmap = avatarImage,
                                        contentDescription = "Player avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    OutlinedBalooText(
                                        text = initial,
                                        fontSize = (cardWidth.value * 0.075f).coerceIn(20f, 26f).sp,
                                        fillColor = JunglePalette.TitleCream,
                                        outlineColor = JunglePalette.LeafDark,
                                        outlineWidthDp = 1.8.dp
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy((-7).dp)
                            ) {
                                Text(
                                    text = playerName,
                                    style = TextStyle(
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = nameTextSize,
                                        lineHeight = (nameTextSize.value * 0.95f).sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        color = JunglePalette.TextDark
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = PlayGamesStats.titleForCompletedLevels(safeCompleted),
                                    style = TextStyle(
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = statLabelSize,
                                        lineHeight = (statLabelSize.value * 1.0f).sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        color = JunglePalette.WoodDark.copy(alpha = 0.85f)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Circular edit-name pencil button
                            Box(
                                modifier = Modifier
                                    .size((cardWidth * 0.108f).coerceIn(34.dp, 40.dp))
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(JunglePalette.StarGoldTop, JunglePalette.StarGoldBottom)
                                        )
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = JunglePalette.OutlineDark,
                                        shape = CircleShape
                                    )
                                    .clickable(
                                        role = Role.Button,
                                        onClick = { editingName = true }
                                    )
                                    .semantics { contentDescription = "Edit player name" },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size((cardWidth * 0.056f).coerceIn(17.dp, 22.dp))) {
                                    val w = size.width
                                    val h = size.height
                                    val stroke = Stroke(
                                        width = w * 0.14f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                    val body = Path().apply {
                                        moveTo(w * 0.24f, h * 0.76f)
                                        lineTo(w * 0.72f, h * 0.28f)
                                        lineTo(w * 0.84f, h * 0.40f)
                                        lineTo(w * 0.36f, h * 0.88f)
                                        lineTo(w * 0.16f, h * 0.90f)
                                        close()
                                    }
                                    drawPath(body, color = JunglePalette.OutlineDark, style = stroke)
                                    drawLine(
                                        color = JunglePalette.OutlineDark,
                                        start = Offset(w * 0.62f, h * 0.38f),
                                        end = Offset(w * 0.74f, h * 0.50f),
                                        strokeWidth = w * 0.12f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }

                        // Compact 2-tile stat row: Current Level + Total Stars (earned / max)
                        val maxPossibleStars = safeCompleted * 3
                        val safeTotalStars = totalStars.coerceIn(0, maxPossibleStars)
                        val safeThreeStar = threeStarLevels.coerceIn(0, safeCompleted)
                        val masteryFraction = if (safeCompleted > 0) {
                            (safeThreeStar.toFloat() / safeCompleted.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        val statPillHeight = (cardWidth * 0.092f).coerceIn(28.dp, 32.dp)
                        val statPillTextSize = (cardWidth.value * 0.045f).coerceIn(13f, 16f).sp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.03f)
                        ) {
                            // Current Level tile
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                JunglePalette.CreamTop,
                                                JunglePalette.RecessedPillBg.copy(alpha = 0.88f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        color = JunglePalette.WoodHighlight.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .padding(
                                        horizontal = cardWidth * 0.03f,
                                        vertical = cardWidth * 0.026f
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "Current Level",
                                    style = TextStyle(
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = statLabelSize,
                                        lineHeight = (statLabelSize.value * 1.05f).sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        color = JunglePalette.WoodDark
                                    ),
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .height(statPillHeight)
                                        .clip(RoundedCornerShape(percent = 50))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(JunglePalette.LeafBright, JunglePalette.LeafDark)
                                            )
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = JunglePalette.OutlineDark.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(percent = 50)
                                        )
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedBalooText(
                                        text = "$safeCurrent",
                                        fontSize = statPillTextSize,
                                        fillColor = JunglePalette.TitleCream,
                                        outlineColor = JunglePalette.LeafDark,
                                        outlineWidthDp = 1.5.dp
                                    )
                                }
                            }

                            // Total Stars tile (earned / max for completed levels)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                JunglePalette.CreamTop,
                                                JunglePalette.RecessedPillBg.copy(alpha = 0.88f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        color = JunglePalette.WoodHighlight.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .padding(
                                        horizontal = cardWidth * 0.03f,
                                        vertical = cardWidth * 0.026f
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "Total Stars",
                                    style = TextStyle(
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = statLabelSize,
                                        lineHeight = (statLabelSize.value * 1.05f).sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        color = JunglePalette.WoodDark
                                    ),
                                    maxLines = 1
                                )
                                Row(
                                    modifier = Modifier
                                        .height(statPillHeight)
                                        .clip(RoundedCornerShape(percent = 50))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(JunglePalette.StarGoldTop, JunglePalette.StarGoldBottom)
                                            )
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = JunglePalette.OutlineDark.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(percent = 50)
                                        )
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.star),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size((cardWidth * 0.048f).coerceIn(14.dp, 17.dp))
                                    )
                                    OutlinedBalooText(
                                        text = if (safeCompleted > 0) "$safeTotalStars/$maxPossibleStars" else "0",
                                        fontSize = statPillTextSize,
                                        fillColor = JunglePalette.TitleCream,
                                        outlineColor = JunglePalette.OutlineDark,
                                        outlineWidthDp = 1.4.dp
                                    )
                                }
                            }
                        }

                        // 3-Star Mastery bar (e.g., 26 / 30 -> 30 / 30 on replay)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.star),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size((cardWidth * 0.044f).coerceIn(13.dp, 16.dp))
                                    )
                                    Text(
                                        text = "3-Star Levels",
                                        style = TextStyle(
                                            fontFamily = BalooFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = statLabelSize,
                                            lineHeight = (statLabelSize.value * 1.1f).sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            color = JunglePalette.WoodDark
                                        )
                                    )
                                }
                                Text(
                                    text = "$safeThreeStar / $safeCompleted",
                                    style = TextStyle(
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = statLabelSize,
                                        lineHeight = (statLabelSize.value * 1.1f).sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        color = JunglePalette.StarGoldBottom
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((cardWidth * 0.040f).coerceIn(11.dp, 14.dp))
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(JunglePalette.WoodDark.copy(alpha = 0.28f))
                                    .border(
                                        width = 1.2.dp,
                                        color = JunglePalette.OutlineDark.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(percent = 50)
                                    )
                            ) {
                                if (masteryFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(masteryFraction.coerceAtLeast(0.04f))
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        JunglePalette.StarGoldTop,
                                                        JunglePalette.StarGoldMid,
                                                        JunglePalette.StarGoldBottom
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }

                        // Chapter / Journey progress bar (always visible)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = progressLabel,
                                    style = TextStyle(
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = statLabelSize,
                                        lineHeight = (statLabelSize.value * 1.1f).sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        color = JunglePalette.WoodDark
                                    )
                                )
                                Text(
                                    text = progressValueText,
                                    style = TextStyle(
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = statLabelSize,
                                        lineHeight = (statLabelSize.value * 1.1f).sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        color = JunglePalette.LeafDark
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((cardWidth * 0.040f).coerceIn(11.dp, 14.dp))
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(JunglePalette.WoodDark.copy(alpha = 0.28f))
                                    .border(
                                        width = 1.2.dp,
                                        color = JunglePalette.OutlineDark.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(percent = 50)
                                    )
                            ) {
                                if (progressFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(progressFraction.coerceAtLeast(0.04f))
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        JunglePalette.LeafHighlight,
                                                        JunglePalette.LeafMid,
                                                        JunglePalette.LeafDark
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }

                        // Next Star / 3-Star badge mini-goal right above Medals button
                        val nextGoal = PlayGamesStats.nextStarGoal(
                            totalStars = safeTotalStars,
                            threeStarLevels = safeThreeStar
                        )
                        val hintTextSize = (cardWidth.value * 0.036f).coerceIn(10.5f, 12.5f).sp
                        val hintText = if (nextGoal != null) {
                            val unit = if (nextGoal.isThreeStarGoal) "3★" else "★"
                            "Next: ${nextGoal.title} (${nextGoal.current}/${nextGoal.target} $unit)"
                        } else {
                            "All Star Badges Unlocked!"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            JunglePalette.StarGoldTop.copy(alpha = 0.24f),
                                            JunglePalette.CreamTop
                                        )
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = JunglePalette.StarGoldBottom.copy(alpha = 0.48f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.star),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size((cardWidth * 0.044f).coerceIn(13.dp, 16.dp))
                            )
                            Text(
                                text = hintText,
                                style = TextStyle(
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = hintTextSize,
                                    lineHeight = (hintTextSize.value * 1.15f).sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    color = JunglePalette.WoodDark
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Quick access to Play Games Medals & Leaderboards right from Profile
                        val actionBtnHeight = (cardWidth * 0.145f).coerceIn(42.dp, 48.dp)
                        val actionTextSize = (cardWidth.value * 0.048f).coerceIn(13f, 16f).sp
                        val actionIconSize = (cardWidth * 0.062f).coerceIn(18.dp, 21.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.03f)
                        ) {
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.ORANGE,
                                onClick = {
                                    if (onOpenMedals != null) {
                                        onOpenMedals()
                                    } else {
                                        val activity = context.findActivity()
                                        if (activity != null) {
                                            PlayGamesStats.openAchievements(activity)
                                        } else {
                                            Toast.makeText(context, "Medals unavailable", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                height = actionBtnHeight,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AwardTabIcon(color = Color.White, modifier = Modifier.size(actionIconSize))
                                    OutlinedBalooText(
                                        text = "Medals",
                                        fontSize = actionTextSize,
                                        fillColor = JungleButtonStyle.ORANGE.textColor,
                                        outlineColor = JungleButtonStyle.ORANGE.textOutline,
                                        outlineWidthDp = 1.6.dp
                                    )
                                }
                            }

                            JungleGlossyPillButton(
                                style = JungleButtonStyle.GREEN,
                                onClick = {
                                    if (onOpenHighScores != null) {
                                        onOpenHighScores()
                                    } else {
                                        val activity = context.findActivity()
                                        if (activity != null) {
                                            PlayGamesStats.openLeaderboard(activity)
                                        } else {
                                            Toast.makeText(context, "High Scores unavailable", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                height = actionBtnHeight,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TrophyTabIcon(color = Color.White, modifier = Modifier.size(actionIconSize))
                                    OutlinedBalooText(
                                        text = "Scores",
                                        fontSize = actionTextSize,
                                        fillColor = JungleButtonStyle.GREEN.textColor,
                                        outlineColor = JungleButtonStyle.GREEN.textOutline,
                                        outlineWidthDp = 1.6.dp
                                    )
                                }
                            }

                            JungleGlossyCircleButton(
                                style = JungleButtonStyle.ORANGE,
                                size = actionBtnHeight,
                                onClick = {
                                    ShareChallenge.shareProfile(
                                        context = context,
                                        completedLevels = completedLevels,
                                        totalStars = totalStars,
                                        threeStarLevels = threeStarLevels
                                    )
                                }
                            ) {
                                JungleShareIcon(
                                    color = Color.White,
                                    modifier = Modifier.size(actionBtnHeight * 0.50f)
                                )
                            }
                        }

                        if (showCloudSignIn) {
                            val retryDesc = stringResource(id = R.string.txt_cloud_signin_retry_desc)
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.ORANGE,
                                onClick = onCloudSignIn,
                                height = cardWidth * 0.145f,
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .semantics { contentDescription = retryDesc }
                            ) {
                                OutlinedBalooText(
                                    text = stringResource(id = R.string.txt_cloud_signin_retry),
                                    fontSize = progressTextSize,
                                    fillColor = JungleButtonStyle.ORANGE.textColor,
                                    outlineColor = JungleButtonStyle.ORANGE.textOutline,
                                    outlineWidthDp = 2.dp
                                )
                            }
                        }

                        if (allowTestReset) {
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.RED,
                                onClick = { confirmingReset = true },
                                height = cardWidth * 0.145f,
                                modifier = Modifier.fillMaxWidth(0.86f)
                            ) {
                                OutlinedBalooText(
                                    text = "Reset Test Progress",
                                    fontSize = progressTextSize,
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
    }
}

@Composable
fun LevelDialogOverlay(
    visible: Boolean,
    level: Int,
    stars: Int,
    @StringRes targetTextRes: Int,
    @DrawableRes monkeyRes: Int,
    onPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    var lastLevel by remember { mutableIntStateOf(level) }
    var lastStars by remember { mutableIntStateOf(stars) }
    var lastTargetTextRes by remember { mutableIntStateOf(targetTextRes) }
    LaunchedEffect(visible, level, stars, targetTextRes) {
        if (visible) {
            lastLevel = level
            lastStars = stars
            lastTargetTextRes = targetTextRes
        }
    }
    val displayedLevel = if (visible) level else lastLevel
    val displayedStars = if (visible) stars else lastStars
    val displayedTargetTextRes = if (visible) targetTextRes else lastTargetTextRes
    GameDialogOverlay(visible = visible, onDismissRequest = onDismiss, dismissOnScrimClick = true) {
        val dimens = MonkeyPopTheme.dimens
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                dimens.screenWidth, dimens.screenHeight
            )
            val starSize = cardWidth * 0.17f
            val playHeight = cardWidth * 0.18f
            val objectiveSize = (cardWidth.value * 0.068f).coerceIn(17f, 22f).sp

            JungleDialogCard(
                title = "Level $displayedLevel",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDismiss,
                contentTopPadding = cardWidth * 0.17f,
                contentBottomPadding = cardWidth * 0.11f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.045f)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.025f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(3) { index ->
                            Image(
                                painter = painterResource(
                                    id = if (index < displayedStars.coerceIn(0, 3)) R.drawable.star else R.drawable.star_bg
                                ),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(starSize)
                            )
                        }
                    }
                    Text(
                        text = stringResource(id = displayedTargetTextRes),
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = objectiveSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center,
                        maxLines = 3
                    )
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.GREEN,
                        onClick = onPlay,
                        height = playHeight,
                        modifier = Modifier.fillMaxWidth(0.70f).popInEntrance(delayIndex = 1)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.025f)
                        ) {
                            OutlinedBalooText(
                                text = "Play",
                                fontSize = (cardWidth.value * 0.078f).coerceIn(19f, 25f).sp,
                                fillColor = JungleButtonStyle.GREEN.textColor,
                                outlineColor = JungleButtonStyle.GREEN.textOutline,
                                outlineWidthDp = 2.5.dp
                            )
                            JunglePlayIcon(
                                color = JungleButtonStyle.GREEN.textColor,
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
fun ShopDialogOverlay(
    visible: Boolean,
    products: List<ShopProductUi>,
    onProductClick: (ShopProductUi) -> Unit,
    onDismiss: () -> Unit
) {
    GameDialogOverlay(visible = visible, onDismissRequest = onDismiss, dismissOnScrimClick = true) {
        val dimens = MonkeyPopTheme.dimens
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.wideWidth,
                dimens.screenWidth, dimens.screenHeight
            )
            JungleDialogCard(
                title = "Shop",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDismiss,
                contentTopPadding = cardWidth * 0.17f,
                contentBottomPadding = cardWidth * 0.10f,
                contentHorizontalPadding = cardWidth * 0.075f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.025f)
                ) {
                    products.forEachIndexed { index, product ->
                        ShopProductRow(
                            product = product,
                            onClick = { onProductClick(product) },
                            cardWidth = cardWidth,
                            modifier = Modifier.popInEntrance(delayIndex = index + 1)
                        )
                    }
                    if (visible) ShopNativeAd()
                }
            }
        }
    }
}

@Composable
private fun ShopProductRow(
    product: ShopProductUi,
    onClick: () -> Unit,
    cardWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val rowHeight = (cardWidth * 0.17f).coerceAtLeast(48.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight)
            .clip(RoundedCornerShape(percent = 50))
            .background(Brush.verticalGradient(listOf(JunglePalette.RecessedPillTopShadow, JunglePalette.RecessedPillBg)))
            .border(1.5.dp, JunglePalette.CreamInnerShadow, RoundedCornerShape(percent = 50))
            .padding(horizontal = cardWidth * 0.035f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.025f)
    ) {
        Image(
            painter = painterResource(id = product.imageRes),
            contentDescription = product.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(rowHeight * 0.78f)
        )
        Text(
            text = product.name,
            fontFamily = BalooFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (cardWidth.value * 0.048f).coerceIn(13f, 17f).sp,
            color = JunglePalette.TextDark,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (product.price <= 0) {
            JungleWatchAdButton(
                onClick = onClick,
                height = rowHeight * 0.68f,
                modifier = Modifier.width(cardWidth * 0.32f),
                fontSize = (cardWidth.value * 0.05f).coerceIn(14f, 18f).sp
            )
        } else {
            JungleGlossyPillButton(
                style = JungleButtonStyle.ORANGE,
                onClick = onClick,
                height = rowHeight * 0.68f,
                modifier = Modifier.width(cardWidth * 0.32f)
            ) {
                OutlinedBalooText(
                    text = "${product.price}",
                    fontSize = (cardWidth.value * 0.05f).coerceIn(14f, 18f).sp,
                    fillColor = JungleButtonStyle.ORANGE.textColor,
                    outlineColor = JungleButtonStyle.ORANGE.textOutline,
                    outlineWidthDp = 1.5.dp
                )
            }
        }
    }
}

@Composable
fun ConfirmDialogOverlay(
    visible: Boolean,
    product: ShopProductUi?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    GameDialogOverlay(visible = visible && product != null, onDismissRequest = onDismiss, dismissOnScrimClick = true) {
        if (product == null) return@GameDialogOverlay
        val dimens = MonkeyPopTheme.dimens
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                dimens.screenWidth, dimens.screenHeight
            )
            val iconSize = cardWidth * 0.31f
            val textSize = (cardWidth.value * 0.068f).coerceIn(17f, 22f).sp
            val buttonHeight = cardWidth * 0.17f
            JungleDialogCard(
                title = "Buy Item?",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDismiss,
                contentTopPadding = cardWidth * 0.17f,
                contentBottomPadding = cardWidth * 0.11f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.045f)
                ) {
                    Image(
                        painter = painterResource(id = product.imageRes),
                        contentDescription = product.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = stringResource(id = R.string.txt_confirm),
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = textSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.04f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        JungleGlossyPillButton(
                            style = JungleButtonStyle.ORANGE,
                            onClick = onDismiss,
                            height = buttonHeight,
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedBalooText(
                                text = "Cancel",
                                fontSize = (cardWidth.value * 0.068f).coerceIn(17f, 22f).sp,
                                fillColor = JungleButtonStyle.ORANGE.textColor,
                                outlineColor = JungleButtonStyle.ORANGE.textOutline,
                                outlineWidthDp = 1.5.dp
                            )
                        }
                        JungleGlossyPillButton(
                            style = JungleButtonStyle.GREEN,
                            onClick = onConfirm,
                            height = buttonHeight,
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedBalooText(
                                text = "Buy",
                                fontSize = (cardWidth.value * 0.068f).coerceIn(17f, 22f).sp,
                                fillColor = JungleButtonStyle.GREEN.textColor,
                                outlineColor = JungleButtonStyle.GREEN.textOutline,
                                outlineWidthDp = 1.5.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdCoinDialogOverlay(
    visible: Boolean,
    onWatchAd: () -> Unit,
    onDismiss: () -> Unit
) {
    GameDialogOverlay(visible = visible, onDismissRequest = onDismiss, dismissOnScrimClick = true) {
        val dimens = MonkeyPopTheme.dimens
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                dimens.screenWidth, dimens.screenHeight
            )
            val iconSize = cardWidth * 0.30f
            val textSize = (cardWidth.value * 0.065f).coerceIn(16f, 21f).sp
            val buttonHeight = cardWidth * 0.18f
            JungleDialogCard(
                title = "More Coins!",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDismiss,
                contentTopPadding = cardWidth * 0.17f,
                contentBottomPadding = cardWidth * 0.11f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.045f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.product_coin_25),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = stringResource(id = R.string.txt_ad_more_coins),
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = textSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center
                    )
                    JungleWatchAdButton(
                        onClick = onWatchAd,
                        height = buttonHeight,
                        modifier = Modifier.fillMaxWidth(0.72f),
                        fontSize = (cardWidth.value * 0.075f).coerceIn(18f, 24f).sp
                    )
                }
            }
        }
    }
}

@Composable
fun AdLivesDialogOverlay(
    visible: Boolean,
    onWatchAd: () -> Unit,
    onDismiss: () -> Unit
) {
    GameDialogOverlay(visible = visible, onDismissRequest = onDismiss, dismissOnScrimClick = true) {
        val dimens = MonkeyPopTheme.dimens
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                dimens.screenWidth, dimens.screenHeight
            )
            val iconSize = cardWidth * 0.30f
            val textSize = (cardWidth.value * 0.065f).coerceIn(16f, 21f).sp
            val buttonHeight = cardWidth * 0.18f
            JungleDialogCard(
                title = "More Lives!",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDismiss,
                contentTopPadding = cardWidth * 0.17f,
                contentBottomPadding = cardWidth * 0.11f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.045f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.lives1),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                    Text(
                        text = stringResource(id = R.string.txt_ad_move_lives),
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = textSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center
                    )
                    JungleWatchAdButton(
                        onClick = onWatchAd,
                        height = buttonHeight,
                        modifier = Modifier.fillMaxWidth(0.72f),
                        fontSize = (cardWidth.value * 0.075f).coerceIn(18f, 24f).sp
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorDialogOverlay(
    visible: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    GameDialogOverlay(visible = visible, onDismissRequest = onDismiss) {
        val dimens = MonkeyPopTheme.dimens
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                dimens.screenWidth, dimens.screenHeight
            )
            val textSize = (cardWidth.value * 0.068f).coerceIn(17f, 22f).sp
            val buttonHeight = cardWidth * 0.18f
            JungleDialogCard(
                title = "Connection Error",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDismiss,
                contentTopPadding = cardWidth * 0.17f,
                contentBottomPadding = cardWidth * 0.11f,
                contentHorizontalPadding = cardWidth * 0.09f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.05f)
                ) {
                    Text(
                        text = stringResource(id = R.string.txt_error),
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = textSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center
                    )
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.GREEN,
                        onClick = onRetry,
                        height = buttonHeight,
                        modifier = Modifier.fillMaxWidth(0.70f).popInEntrance(delayIndex = 1)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.025f)
                        ) {
                            OutlinedBalooText(
                                text = "Retry",
                                fontSize = (cardWidth.value * 0.075f).coerceIn(18f, 24f).sp,
                                fillColor = JungleButtonStyle.GREEN.textColor,
                                outlineColor = JungleButtonStyle.GREEN.textOutline,
                                outlineWidthDp = 2.dp
                            )
                            JungleRetryIcon(
                                color = JungleButtonStyle.GREEN.textColor,
                                modifier = Modifier.size(buttonHeight * 0.42f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NewBoosterDialogOverlay(
    visible: Boolean,
    @DrawableRes drawableRes: Int,
    onNext: () -> Unit,
    title: String? = null,
    amountLabel: String? = null,
) {
    GameDialogOverlay(visible = visible, onDismissRequest = onNext) {
        val dimens = MonkeyPopTheme.dimens
        val infinite = rememberInfiniteTransition(label = "boosterRays")
        val raysRotation by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
            label = "boosterRaysRot"
        )
        val cardWidth = compactDialogWidth(
            dimens.dialog.width,
            dimens.screenWidth, dimens.screenHeight
        )
        val nextButtonHeight = cardWidth * 0.17f
        val nextTextSize = (cardWidth.value * 0.075f).coerceIn(19f, 24f).sp
        val titleTextSize = (cardWidth.value * 0.088f).coerceIn(22f, 30f).sp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimens.spacing.sm),
            modifier = Modifier.padding(dimens.spacing.md)
        ) {
            if (!title.isNullOrBlank()) {
                OutlinedBalooText(
                    text = title,
                    fontSize = titleTextSize,
                    fillColor = JunglePalette.TitleCream,
                    outlineColor = JunglePalette.TitleOutline,
                    outlineWidthDp = 3.5.dp,
                    modifier = Modifier.popInEntrance(delayIndex = 0)
                )
            }

            Box(
                modifier = Modifier
                    .size(cardWidth * 0.86f)
                    .popInEntrance(delayIndex = 0),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.light_bg),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = raysRotation }
                )
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = amountLabel ?: title ?: "Reward",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(dimens.image.boosterPreview)
                        .popInEntrance(delayIndex = 1)
                )
            }

            if (!amountLabel.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .popInEntrance(delayIndex = 1)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFFFF4D2))
                        .border(2.dp, Color(0xFF7D4814), RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = amountLabel,
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (cardWidth.value * 0.056f).coerceIn(15f, 20f).sp,
                        color = Color(0xFF4A1F06),
                        textAlign = TextAlign.Center
                    )
                }
            }

            JungleGlossyPillButton(
                style = JungleButtonStyle.GREEN,
                onClick = onNext,
                height = nextButtonHeight,
                modifier = Modifier
                    .width(dimens.button.width)
                    .popInEntrance(delayIndex = 2)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.025f)
                ) {
                    OutlinedBalooText(
                        text = "Next",
                        fontSize = nextTextSize,
                        fillColor = JungleButtonStyle.GREEN.textColor,
                        outlineColor = JungleButtonStyle.GREEN.textOutline,
                        outlineWidthDp = 2.5.dp
                    )
                    JunglePlayIcon(
                        color = Color.White,
                        modifier = Modifier.size(nextButtonHeight * 0.42f)
                    )
                }
            }
        }
    }
}

@Composable
fun WheelDialogOverlay(
    visible: Boolean,
    wheelStatus: WheelStatus,
    spinPending: Boolean = false,
    spinTriggerToken: Int,
    targetDegree: Int,
    onSpinSound: () -> Unit,
    onPlayFree: () -> Unit,
    onWatchAd: () -> Unit,
    onCountdownFinished: () -> Unit = {},
    onSpinComplete: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = MonkeyPopTheme.dimens
    val wheelRotation = remember { Animatable(0f) }
    var pointerAngle by remember { mutableFloatStateOf(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var remainingMs by remember(visible, wheelStatus.effectiveToday, wheelStatus.millisUntilReset) {
        mutableLongStateOf(wheelStatus.millisUntilReset)
    }

    LaunchedEffect(
        visible,
        wheelStatus.isDailyLimitReached,
        wheelStatus.effectiveToday,
        wheelStatus.millisUntilReset
    ) {
        if (!visible || !wheelStatus.isDailyLimitReached) return@LaunchedEffect
        remainingMs = wheelStatus.millisUntilReset
        while (remainingMs > 0L) {
            delay(1.seconds)
            remainingMs = (remainingMs - 1_000L).coerceAtLeast(0L)
        }
        onCountdownFinished()
    }

    LaunchedEffect(spinTriggerToken) {
        if (spinTriggerToken == 0 || !visible) return@LaunchedEffect
        isSpinning = true
        onSpinSound()

        // Normalize current angle (no visual jump on repeat spins) and always spin >= 10 full rounds.
        val currentMod = ((wheelRotation.value % 360f) + 360f) % 360f
        val desiredMod = ((targetDegree % 360) + 360) % 360
        val forwardRemainder = (desiredMod.toFloat() - currentMod + 360f) % 360f
        val extraRounds = maxOf(PrizeManager.WHEEL_MIN_SPIN_ROUNDS, targetDegree / 360)
        val endDegree = currentMod + extraRounds * 360f + forwardRemainder
        val segmentDeg = UserProfileEntity.WHEEL_REWARD_SEGMENT_DEGREES.toFloat()
        val wheelEaseOut = Easing { fraction -> 1f - (1f - fraction).pow(3.2f) }

        wheelRotation.snapTo(currentMod)
        pointerAngle = 0f
        wheelRotation.animateTo(
            targetValue = endDegree,
            animationSpec = tween(durationMillis = 4200, easing = wheelEaseOut)
        ) {
            // Peg-synced flapper deflection: bends as each divider nears 0° and snaps back right past it.
            val posInSeg = ((value % segmentDeg) + segmentDeg) % segmentDeg
            pointerAngle = when {
                posInSeg >= segmentDeg - 14f -> -28f * ((posInSeg - (segmentDeg - 14f)) / 14f)
                posInSeg <= 7f -> -28f * (1f - posInSeg / 7f)
                else -> 0f
            }
        }
        pointerAngle = 0f
        isSpinning = false
        onSpinComplete(desiredMod)
    }

    GameDialogOverlay(
        visible = visible,
        onDismissRequest = { if (!isSpinning && !spinPending) onDismiss() }
    ) {
        val wheelSize = dimens.image.wheel.coerceAtMost(dimens.screenHeight * 0.48f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            if (!isSpinning && !spinPending) {
                JungleCloseButton(
                    size = dimens.button.round,
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(dimens.spacing.md)
                )
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(dimens.spacing.md)
            ) {
                Text(
                    text = stringResource(id = R.string.txt_bonus),
                    style = MaterialTheme.typography.displayMedium,
                    color = White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.popInEntrance(delayIndex = 1)
                )

                Box(
                    modifier = Modifier.size(wheelSize),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.wheel),
                        contentDescription = "Daily bonus wheel",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationZ = wheelRotation.value }
                    )
                    val hubOuterSize = wheelSize * 0.24f
                    val hubRimWidth = (wheelSize * 0.012f).coerceAtLeast(3.dp)
                    val hubInnerSize = hubOuterSize - hubRimWidth * 2f
                    val monkeyBoxSize = hubInnerSize * 0.80f
                    Box(
                        modifier = Modifier.size(hubOuterSize),
                        contentAlignment = Alignment.Center
                    ) {
                        // Soft contact shadow so the center hub floats crisply above the wheel.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .offset(y = 2.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.24f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFFFFFFF),
                                            Color(0xFFFFF4D2),
                                            Color(0xFFFFDE92)
                                        )
                                    )
                                )
                                .border(
                                    width = hubRimWidth,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color(0xFFFFE585), Color(0xFFC9780E))
                                    ),
                                    shape = CircleShape
                                )
                                .padding(hubRimWidth)
                                .border(
                                    width = 1.5.dp,
                                    color = White.copy(alpha = 0.85f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Centered using monkey_sit's enclosing-circle center so ears, tail, and feet
                            // share even clearance from the rim instead of touching the bottom edge.
                            Image(
                                painter = painterResource(id = R.drawable.monkey_sit),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(monkeyBoxSize)
                                    .offset(
                                        x = monkeyBoxSize * 0.025f,
                                        y = -monkeyBoxSize * 0.017f
                                    )
                            )
                        }
                    }
                    Image(
                        painter = painterResource(id = R.drawable.wheel_pointer),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(dimens.image.wheelPointer)
                            .aspectRatio(2f / 3f)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 0.35f)
                                rotationZ = pointerAngle
                            }
                    )
                }

                if (!isSpinning) {
                    val actionHeight = dimens.button.width * 0.40f
                    val actionFontSize = (dimens.button.width.value * 0.16f).coerceIn(18f, 24f).sp
                    when {
                        wheelStatus.freeSpinAvailable -> {
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.GREEN,
                                enabled = !spinPending,
                                onClick = onPlayFree,
                                height = actionHeight,
                                modifier = Modifier
                                    .width(dimens.button.width)
                                    .popInEntrance(delayIndex = 2)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(dimens.spacing.xs)
                                ) {
                                    OutlinedBalooText(
                                        text = "Spin",
                                        fontSize = actionFontSize,
                                        fillColor = if (!spinPending) JungleButtonStyle.GREEN.textColor else JungleButtonStyle.DISABLED.textColor,
                                        outlineColor = if (!spinPending) JungleButtonStyle.GREEN.textOutline else JungleButtonStyle.DISABLED.textOutline,
                                        outlineWidthDp = 2.dp
                                    )
                                    JunglePlayIcon(
                                        color = if (!spinPending) JungleButtonStyle.GREEN.textColor else JungleButtonStyle.DISABLED.textColor,
                                        modifier = Modifier.size(actionHeight * 0.40f)
                                    )
                                }
                            }
                        }

                        wheelStatus.canWatchAd -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(dimens.spacing.xs)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.txt_wheel_watch_ad_prompt),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = White,
                                    textAlign = TextAlign.Center
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(percent = 50))
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .border(1.dp, White.copy(alpha = 0.45f), RoundedCornerShape(percent = 50))
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            id = R.string.txt_wheel_ads_remaining,
                                            wheelStatus.adSpinsRemaining,
                                            wheelStatus.maxAdSpinsPerDay
                                        ),
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = White,
                                        maxLines = 1
                                    )
                                }
                            }
                            JungleWatchAdButton(
                                onClick = onWatchAd,
                                enabled = !spinPending,
                                height = actionHeight,
                                modifier = Modifier
                                    .width(dimens.button.width)
                                    .popInEntrance(delayIndex = 2),
                                fontSize = actionFontSize
                            )
                        }

                        else -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(dimens.spacing.xs)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.txt_wheel_all_used),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = White,
                                    textAlign = TextAlign.Center
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(percent = 50))
                                        .background(Color.Black.copy(alpha = 0.40f))
                                        .border(1.dp, White.copy(alpha = 0.45f), RoundedCornerShape(percent = 50))
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            id = R.string.txt_wheel_next_spin_in,
                                            DailyLoginPolicy.formatCountdown(remainingMs)
                                        ),
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = White,
                                        maxLines = 1
                                    )
                                }
                            }
                            JungleWatchAdButton(
                                onClick = {},
                                enabled = false,
                                height = actionHeight,
                                modifier = Modifier
                                    .width(dimens.button.width)
                                    .popInEntrance(delayIndex = 2),
                                fontSize = actionFontSize
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(dimens.button.width * 0.4f))
                }
            }
        }
    }
}

@Preview(name = "Shop Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun ShopDialogPreview() {
    MonkeyPopTheme {
        ShopDialogOverlay(
            visible = true,
            products = listOf(
                ShopProductUi("coins", "25 Coins", 0, R.drawable.product_coin_25),
                ShopProductUi("color", "Color Bubble", UserProfileEntity.COLOR_BALL_PRICE, R.drawable.product_color_ball),
                ShopProductUi("fire", "Fire Bubble", UserProfileEntity.FIREBALL_PRICE, R.drawable.product_fireball),
                ShopProductUi("bomb", "Bomb Bubble", UserProfileEntity.BOMB_PRICE, R.drawable.product_bomb)
            ),
            onProductClick = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "More Lives Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun MoreLivesDialogPreview() {
    MonkeyPopTheme {
        AdLivesDialogOverlay(
            visible = true,
            onWatchAd = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Buy Item Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun BuyItemDialogPreview() {
    MonkeyPopTheme {
        ConfirmDialogOverlay(
            visible = true,
            product = ShopProductUi(
                id = "color",
                name = "Color Bubble",
                price = UserProfileEntity.COLOR_BALL_PRICE,
                imageRes = R.drawable.product_color_ball
            ),
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Map Level Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun MapLevelDialogPreview() {
    MonkeyPopTheme {
        LevelDialogOverlay(
            visible = true,
            level = 7,
            stars = 2,
            targetTextRes = R.string.txt_level_type_pop,
            monkeyRes = R.drawable.monkey_target_pop,
            onPlay = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Wheel Free Ready", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun WheelFreeReadyPreview() {
    MonkeyPopTheme {
        WheelDialogOverlay(
            visible = true,
            wheelStatus = WheelStatus(
                effectiveToday = 100L,
                freeSpinAvailable = true,
                adSpinsUsedToday = 0,
                maxAdSpinsPerDay = WheelDailyPolicy.MAX_AD_SPINS_PER_DAY,
                millisUntilReset = 6L * 3_600_000L
            ),
            spinTriggerToken = 0,
            targetDegree = 0,
            onSpinSound = {},
            onPlayFree = {},
            onWatchAd = {},
            onSpinComplete = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Wheel 3 of 5 Left", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun WheelAdRemainingPreview() {
    MonkeyPopTheme {
        WheelDialogOverlay(
            visible = true,
            wheelStatus = WheelStatus(
                effectiveToday = 100L,
                freeSpinAvailable = false,
                adSpinsUsedToday = 2,
                maxAdSpinsPerDay = WheelDailyPolicy.MAX_AD_SPINS_PER_DAY,
                millisUntilReset = 6L * 3_600_000L
            ),
            spinTriggerToken = 0,
            targetDegree = 0,
            onSpinSound = {},
            onPlayFree = {},
            onWatchAd = {},
            onSpinComplete = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Wheel Limit Reached", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun WheelLimitReachedPreview() {
    MonkeyPopTheme {
        WheelDialogOverlay(
            visible = true,
            wheelStatus = WheelStatus(
                effectiveToday = 100L,
                freeSpinAvailable = false,
                adSpinsUsedToday = WheelDailyPolicy.MAX_AD_SPINS_PER_DAY,
                maxAdSpinsPerDay = WheelDailyPolicy.MAX_AD_SPINS_PER_DAY,
                millisUntilReset = (5L * 3_600L + 42L * 60L + 18L) * 1_000L
            ),
            spinTriggerToken = 0,
            targetDegree = 0,
            onSpinSound = {},
            onPlayFree = {},
            onWatchAd = {},
            onSpinComplete = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Player Profile Dialog", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun PlayerNameDialogPreview() {
    MonkeyPopTheme {
        PlayerNameDialogOverlay(
            visible = true,
            playerName = "Sree",
            completedLevels = 194,
            totalStars = 532,
            threeStarLevels = 156,
            currentLevel = 195,
            totalLevels = UserProfileEntity.TOTAL_LEVELS,
            onDismiss = {}
        )
    }
}
