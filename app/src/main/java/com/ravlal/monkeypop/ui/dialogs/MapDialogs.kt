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
    onLoadCloud: () -> Unit,
    visible: Boolean = true
) {
    GameDialogOverlay(visible = visible, onDismissRequest = onNotNow) {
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
            contentTopPadding = cardWidth * 0.162f,
            contentBottomPadding = cardWidth * 0.085f,
            contentHorizontalPadding = cardWidth * 0.085f,
            modifier = Modifier.popInEntrance(delayIndex = 0)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(cardWidth * 0.032f)
            ) {
                when {
                    confirmingReset -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFFFEFEA), Color(0xFFFCDAD0))
                                    )
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = Color(0xFFD94A38).copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (resetting) "Resetting your cloud save…" else
                                    "Reset to Level 1? Your progress, bananas and boosters will be erased on all devices.",
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = progressTextSize,
                                color = JunglePalette.TextDark,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (!resetting) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.032f)
                            ) {
                                JungleGlossyPillButton(
                                    style = JungleButtonStyle.ORANGE,
                                    onClick = { confirmingReset = false },
                                    height = cardWidth * 0.145f,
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
                                    style = JungleButtonStyle.RED,
                                    onClick = onReset,
                                    height = cardWidth * 0.145f,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedBalooText(
                                        text = "Reset",
                                        fontSize = buttonTextSize,
                                        fillColor = JungleButtonStyle.RED.textColor,
                                        outlineColor = JungleButtonStyle.RED.textOutline,
                                        outlineWidthDp = 2.dp
                                    )
                                }
                            }
                        }
                    }

                    editingName -> {
                        val canSave = draftName.isNotEmpty()
                        val liveInitial = draftName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: initial
                        PlayerAvatarMedallion(
                            avatarBitmap = avatarBitmap,
                            initial = liveInitial,
                            size = cardWidth * 0.18f
                        )
                        Text(
                            text = "Up to ${UserProfileEntity.MAX_PLAYER_NAME_LENGTH} letters",
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = statLabelSize,
                            color = JunglePalette.WoodDark.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(cardWidth * 0.165f)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFEAD2A4), Color(0xFFFFF8E5))
                                    )
                                )
                                .border(
                                    width = 2.2.dp,
                                    color = if (canSave) JunglePalette.LeafMid else JunglePalette.WoodMid.copy(alpha = 0.7f),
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
                                    color = JunglePalette.TextDark.copy(alpha = 0.42f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(JunglePalette.WoodDark.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${draftName.length} / ${UserProfileEntity.MAX_PLAYER_NAME_LENGTH}",
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = statLabelSize,
                                color = JunglePalette.WoodDark
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.032f)
                        ) {
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.ORANGE,
                                onClick = {
                                    keyboardController?.hide()
                                    editingName = false
                                },
                                height = cardWidth * 0.148f,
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
                                height = cardWidth * 0.148f,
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
                        val maxPossibleStars = safeCompleted * 3
                        val safeTotalStars = totalStars.coerceIn(0, maxPossibleStars)
                        val safeThreeStar = threeStarLevels.coerceIn(0, safeCompleted)
                        val masteryFraction = if (safeCompleted > 0) {
                            (safeThreeStar.toFloat() / safeCompleted.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val rankTitle = PlayGamesStats.titleForCompletedLevels(safeCompleted)

                        // 1. Premium Hero Crest Banner: gold-rimmed avatar + name + rank badge + edit button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(JunglePalette.WoodDark.copy(alpha = 0.25f))
                                .padding(bottom = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFFFFDF8F),
                                                Color(0xFFF3B34C),
                                                Color(0xFFD98E2E)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.6.dp,
                                        color = JunglePalette.OutlineDark.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .padding(
                                        horizontal = cardWidth * 0.036f,
                                        vertical = cardWidth * 0.030f
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.032f)
                            ) {
                                PlayerAvatarMedallion(
                                    avatarBitmap = avatarBitmap,
                                    initial = initial,
                                    size = (cardWidth * 0.17f).coerceIn(50.dp, 62.dp)
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    OutlinedBalooText(
                                        text = playerName,
                                        fontSize = (cardWidth.value * 0.068f).coerceIn(18f, 24f).sp,
                                        fillColor = Color.White,
                                        outlineColor = JunglePalette.OutlineDark,
                                        outlineWidthDp = 2.dp
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(JunglePalette.OutlineDark.copy(alpha = 0.30f))
                                            .border(
                                                width = 1.dp,
                                                color = Color.White.copy(alpha = 0.32f),
                                                shape = RoundedCornerShape(percent = 50)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.star),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size((cardWidth * 0.036f).coerceIn(11.dp, 13.dp))
                                        )
                                        Text(
                                            text = rankTitle,
                                            style = TextStyle(
                                                fontFamily = BalooFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = (cardWidth.value * 0.034f).coerceIn(10f, 12f).sp,
                                                lineHeight = 12.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                color = JunglePalette.TitleCream
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Glossy circular Edit-Name button with crisp filled pencil icon
                                Box(
                                    modifier = Modifier
                                        .size((cardWidth * 0.112f).coerceIn(34.dp, 40.dp))
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFFFF8D6), Color(0xFFFFD864))
                                            )
                                        )
                                        .border(
                                            width = 1.8.dp,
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
                                    Canvas(modifier = Modifier.size((cardWidth * 0.056f).coerceIn(16.dp, 20.dp))) {
                                        val w = size.width
                                        val h = size.height
                                        val body = Path().apply {
                                            moveTo(w * 0.25f, h * 0.72f)
                                            lineTo(w * 0.68f, h * 0.22f)
                                            lineTo(w * 0.84f, h * 0.36f)
                                            lineTo(w * 0.41f, h * 0.86f)
                                            lineTo(w * 0.15f, h * 0.90f)
                                            close()
                                        }
                                        drawPath(body, color = Color(0xFFE67E22))
                                        drawPath(
                                            body,
                                            color = JunglePalette.OutlineDark,
                                            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        )
                                        // Crisp tip
                                        val tip = Path().apply {
                                            moveTo(w * 0.25f, h * 0.72f)
                                            lineTo(w * 0.41f, h * 0.86f)
                                            lineTo(w * 0.15f, h * 0.90f)
                                            close()
                                        }
                                        drawPath(tip, color = JunglePalette.OutlineDark)
                                        // Eraser collar line
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.85f),
                                            start = Offset(w * 0.59f, h * 0.33f),
                                            end = Offset(w * 0.74f, h * 0.46f),
                                            strokeWidth = w * 0.10f,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Clean 3D Stat Showcase Duo (no boxy nested pills!)
                        val statNumberSize = (cardWidth.value * 0.082f).coerceIn(22f, 28f).sp
                        val statKickerSize = (cardWidth.value * 0.032f).coerceIn(9.5f, 11.5f).sp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.030f)
                        ) {
                            PlayerStatCard(
                                kicker = "CURRENT LEVEL",
                                primaryValue = safeCurrent.toString(),
                                secondaryValue = null,
                                accentTop = JunglePalette.LeafBright,
                                accentBottom = JunglePalette.LeafDark,
                                lipColor = Color(0xFF145208),
                                numberSize = statNumberSize,
                                kickerSize = statKickerSize,
                                modifier = Modifier.weight(1f),
                                icon = {
                                    // Crisp glossy flag/map beacon dot
                                    Box(
                                        modifier = Modifier
                                            .size((cardWidth * 0.068f).coerceIn(20.dp, 24.dp))
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.24f))
                                            .border(1.2.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.size(11.dp)) {
                                            val w = size.width
                                            val h = size.height
                                            drawLine(
                                                color = Color.White,
                                                start = Offset(w * 0.25f, h * 0.14f),
                                                end = Offset(w * 0.25f, h * 0.90f),
                                                strokeWidth = w * 0.16f,
                                                cap = StrokeCap.Round
                                            )
                                            val flag = Path().apply {
                                                moveTo(w * 0.28f, h * 0.16f)
                                                lineTo(w * 0.88f, h * 0.36f)
                                                lineTo(w * 0.28f, h * 0.56f)
                                                close()
                                            }
                                            drawPath(flag, color = Color.White)
                                        }
                                    }
                                }
                            )

                            PlayerStatCard(
                                kicker = "TOTAL STARS",
                                primaryValue = safeTotalStars.toString(),
                                secondaryValue = if (safeCompleted > 0) "/ $maxPossibleStars" else null,
                                accentTop = Color(0xFFFFC933),
                                accentBottom = Color(0xFFE07A00),
                                lipColor = Color(0xFF9C4D00),
                                numberSize = statNumberSize,
                                kickerSize = statKickerSize,
                                modifier = Modifier.weight(1f),
                                icon = {
                                    Image(
                                        painter = painterResource(id = R.drawable.star),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size((cardWidth * 0.070f).coerceIn(21.dp, 25.dp))
                                    )
                                }
                            )
                        }

                        // 3. Unified Recessed Progress Panel (both glossy bars + Next Badge milestone)
                        val nextGoal = PlayGamesStats.nextStarGoal(
                            totalStars = safeTotalStars,
                            threeStarLevels = safeThreeStar
                        )
                        val barHeight = (cardWidth * 0.044f).coerceIn(13.dp, 15.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            JunglePalette.RecessedPillTopShadow.copy(alpha = 0.70f),
                                            JunglePalette.CreamTop.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.2.dp,
                                    color = JunglePalette.WoodHighlight.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .padding(
                                    horizontal = cardWidth * 0.040f,
                                    vertical = cardWidth * 0.032f
                                ),
                            verticalArrangement = Arrangement.spacedBy(cardWidth * 0.026f)
                        ) {
                            PlayerGlossyProgressRow(
                                label = "3-Star Levels",
                                valueText = "$safeThreeStar / $safeCompleted",
                                valueColor = Color(0xFFB55D00),
                                fraction = masteryFraction,
                                fillColors = listOf(
                                    JunglePalette.StarGoldTop,
                                    JunglePalette.StarGoldMid,
                                    JunglePalette.StarGoldBottom
                                ),
                                barHeight = barHeight,
                                labelSize = statLabelSize,
                                leadingIcon = {
                                    Image(
                                        painter = painterResource(id = R.drawable.star),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size((cardWidth * 0.046f).coerceIn(13.dp, 16.dp))
                                    )
                                }
                            )

                            PlayerGlossyProgressRow(
                                label = progressLabel,
                                valueText = progressValueText,
                                valueColor = JunglePalette.LeafDark,
                                fraction = progressFraction,
                                fillColors = listOf(
                                    JunglePalette.LeafHighlight,
                                    JunglePalette.LeafMid,
                                    JunglePalette.LeafDark
                                ),
                                barHeight = barHeight,
                                labelSize = statLabelSize,
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size((cardWidth * 0.036f).coerceIn(10.dp, 12.dp))
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(JunglePalette.LeafBright, JunglePalette.LeafDark)
                                                )
                                            )
                                            .border(1.dp, JunglePalette.OutlineDark.copy(alpha = 0.45f), CircleShape)
                                    )
                                }
                            )

                            // Integrated Next Badge Goal footer ribbon
                            val hintTextSize = (cardWidth.value * 0.035f).coerceIn(10.5f, 12.5f).sp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                JunglePalette.StarGoldTop.copy(alpha = 0.34f),
                                                JunglePalette.StarGoldMid.copy(alpha = 0.14f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = JunglePalette.StarGoldBottom.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.star),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size((cardWidth * 0.044f).coerceIn(13.dp, 15.dp))
                                    )
                                    Text(
                                        text = if (nextGoal != null) "Next: ${nextGoal.title}" else "All Star Badges Unlocked!",
                                        style = TextStyle(
                                            fontFamily = BalooFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = hintTextSize,
                                            lineHeight = (hintTextSize.value * 1.15f).sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            color = JunglePalette.TextDark
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (nextGoal != null) {
                                    val unit = if (nextGoal.isThreeStarGoal) "3★" else "★"
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(JunglePalette.WoodDark.copy(alpha = 0.14f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${nextGoal.current}/${nextGoal.target} $unit",
                                            style = TextStyle(
                                                fontFamily = BalooFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = (hintTextSize.value - 0.5f).sp,
                                                lineHeight = (hintTextSize.value * 1.1f).sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                color = Color(0xFF9C4D00)
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Balanced Action Row: Medals (Orange) | Scores (Green) | Share (Blue)
                        val actionBtnHeight = (cardWidth * 0.145f).coerceIn(42.dp, 48.dp)
                        val actionTextSize = (cardWidth.value * 0.048f).coerceIn(13f, 16f).sp
                        val actionIconSize = (cardWidth * 0.060f).coerceIn(18.dp, 21.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.028f)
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
                                style = JungleButtonStyle.BLUE,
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
                                    modifier = Modifier.size(actionBtnHeight * 0.48f)
                                )
                            }
                        }

                        if (showCloudSignIn) {
                            val retryDesc = stringResource(id = R.string.txt_cloud_signin_retry_desc)
                            JungleGlossyPillButton(
                                style = JungleButtonStyle.BLUE,
                                onClick = onCloudSignIn,
                                height = (cardWidth * 0.125f).coerceIn(38.dp, 44.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { contentDescription = retryDesc }
                            ) {
                                OutlinedBalooText(
                                    text = stringResource(id = R.string.txt_cloud_signin_retry),
                                    fontSize = progressTextSize,
                                    fillColor = JungleButtonStyle.BLUE.textColor,
                                    outlineColor = JungleButtonStyle.BLUE.textOutline,
                                    outlineWidthDp = 1.8.dp
                                )
                            }
                        }

                        // Subtle debug-only reset action so it doesn't overpower the profile layout
                        if (allowTestReset) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(Color(0xFFD94A38).copy(alpha = 0.12f))
                                    .border(
                                        width = 1.dp,
                                        color = Color(0xFFD94A38).copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(percent = 50)
                                    )
                                    .clickable(role = Role.Button, onClick = { confirmingReset = true })
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Reset Test Progress",
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = statLabelSize,
                                    color = Color(0xFFAA2E1E)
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
private fun PlayerAvatarMedallion(
    avatarBitmap: Bitmap?,
    initial: String,
    size: androidx.compose.ui.unit.Dp
) {
    val ringWidth = (size * 0.065f).coerceAtLeast(2.5.dp)
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Subtle grounding shadow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 2.dp)
                .clip(CircleShape)
                .background(JunglePalette.OutlineDark.copy(alpha = 0.30f))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(JunglePalette.StarGoldTop, JunglePalette.StarGoldBottom)
                    )
                )
                .border(1.5.dp, JunglePalette.OutlineDark.copy(alpha = 0.75f), CircleShape)
                .padding(ringWidth)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(JunglePalette.LeafBright, JunglePalette.LeafDark)
                    )
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.80f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null && !avatarBitmap.isRecycled) {
                val avatarImage = remember(avatarBitmap) { avatarBitmap.asImageBitmap() }
                Image(
                    bitmap = avatarImage,
                    contentDescription = "Player avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                OutlinedBalooText(
                    text = initial,
                    fontSize = (size.value * 0.44f).coerceIn(18f, 26f).sp,
                    fillColor = JunglePalette.TitleCream,
                    outlineColor = JunglePalette.LeafDark,
                    outlineWidthDp = 2.dp
                )
            }
        }
    }
}

@Composable
private fun PlayerStatCard(
    kicker: String,
    primaryValue: String,
    secondaryValue: String?,
    accentTop: Color,
    accentBottom: Color,
    lipColor: Color,
    numberSize: androidx.compose.ui.unit.TextUnit,
    kickerSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(lipColor)
            .padding(bottom = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(accentTop, accentBottom)))
                .border(
                    width = 1.6.dp,
                    color = JunglePalette.OutlineDark.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                icon()
                OutlinedBalooText(
                    text = primaryValue,
                    fontSize = numberSize,
                    fillColor = Color.White,
                    outlineColor = JunglePalette.OutlineDark,
                    outlineWidthDp = 2.dp
                )
                if (secondaryValue != null) {
                    Text(
                        text = secondaryValue,
                        style = TextStyle(
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (kickerSize.value + 1.5f).sp,
                            lineHeight = (kickerSize.value + 2f).sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            color = Color.White.copy(alpha = 0.90f)
                        ),
                        maxLines = 1
                    )
                }
            }
            Text(
                text = kicker,
                style = TextStyle(
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = kickerSize,
                    lineHeight = (kickerSize.value * 1.1f).sp,
                    letterSpacing = 0.6.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    color = Color.White.copy(alpha = 0.92f)
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PlayerGlossyProgressRow(
    label: String,
    valueText: String,
    valueColor: Color,
    fraction: Float,
    fillColors: List<Color>,
    barHeight: androidx.compose.ui.unit.Dp,
    labelSize: androidx.compose.ui.unit.TextUnit,
    leadingIcon: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                leadingIcon()
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = labelSize,
                        lineHeight = (labelSize.value * 1.1f).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        color = JunglePalette.TextDark
                    ),
                    maxLines = 1
                )
            }
            Text(
                text = valueText,
                style = TextStyle(
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = labelSize,
                    lineHeight = (labelSize.value * 1.1f).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    color = valueColor
                ),
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(percent = 50))
                .background(JunglePalette.WoodDark.copy(alpha = 0.28f))
                .border(
                    width = 1.2.dp,
                    color = JunglePalette.OutlineDark.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(percent = 50)
                )
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction.coerceAtLeast(0.05f))
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Brush.verticalGradient(fillColors))
                ) {
                    // Crisp top specular gloss highlight
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.38f)
                            .padding(horizontal = 3.dp, vertical = 1.5.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color.White.copy(alpha = 0.42f))
                    )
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
    coinBalance: Int = 0,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    GameDialogOverlay(visible = visible && product != null, onDismissRequest = onDismiss, dismissOnScrimClick = true) {
        if (product == null) return@GameDialogOverlay
        var quantity by remember(product.id, visible) { mutableIntStateOf(1) }
        val maxAffordable = if (product.price > 0) (coinBalance / product.price).coerceAtLeast(0) else 0
        val canAffordAny = maxAffordable >= 1
        val maxQty = maxAffordable.coerceIn(1, 999)
        if (quantity > maxQty) quantity = maxQty
        val totalPrice = product.price.toLong() * quantity.toLong()
        val dimens = MonkeyPopTheme.dimens
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            val cardWidth = compactDialogWidth(
                dimens.dialog.width,
                dimens.screenWidth, dimens.screenHeight
            )
            val iconSize = cardWidth * 0.25f
            val nameSize = (cardWidth.value * 0.060f).coerceIn(15f, 19.5f).sp
            val buttonHeight = cardWidth * 0.16f
            val stepBtnSize = (cardWidth * 0.115f).coerceIn(32.dp, 40.dp)
            JungleDialogCard(
                title = "Buy Item?",
                cardWidth = cardWidth,
                showCloseButton = true,
                onCloseClick = onDismiss,
                contentTopPadding = cardWidth * 0.168f,
                contentBottomPadding = cardWidth * 0.095f,
                contentHorizontalPadding = cardWidth * 0.105f,
                modifier = Modifier.popInEntrance(delayIndex = 0)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.032f)
                ) {
                    // Product showcase with matching clean icon + live quantity badge
                    val displayImageRes = cleanRewardDrawableRes(product.imageRes, stripBakedCount = quantity > 1)
                    Box(
                        modifier = Modifier.size(iconSize * 1.12f),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = displayImageRes),
                            contentDescription = product.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(iconSize)
                        )
                        if (quantity > 1) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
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
                                    .border(1.4.dp, Color(0xFF2B1404), CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedBalooText(
                                    text = "×$quantity",
                                    fontSize = (cardWidth.value * 0.044f).coerceIn(12f, 15f).sp,
                                    fillColor = Color.White,
                                    outlineColor = JungleButtonStyle.GREEN.textOutline,
                                    outlineWidthDp = 1.6.dp
                                )
                            }
                        }
                    }

                    Text(
                        text = product.name,
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = nameSize,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Cart quantity stepper (-  qty  +  MAX) capped by banana balance
                    if (product.price > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFFF5D9))
                                .border(1.5.dp, Color(0xFFD5A547), RoundedCornerShape(50))
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val canDec = quantity > 1
                            val canInc = canAffordAny && quantity < maxQty
                            val canMax = canAffordAny && quantity < maxQty

                            Box(
                                modifier = Modifier
                                    .size(stepBtnSize)
                                    .alpha(if (canDec) 1f else 0.38f)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                JungleButtonStyle.ORANGE.top,
                                                JungleButtonStyle.ORANGE.mid,
                                                JungleButtonStyle.ORANGE.bottom
                                            )
                                        )
                                    )
                                    .border(1.4.dp, JungleButtonStyle.ORANGE.border, CircleShape)
                                    .clickable(enabled = canDec, role = Role.Button) {
                                        quantity = (quantity - 1).coerceAtLeast(1)
                                    }
                                    .semantics { contentDescription = "Decrease quantity" },
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedBalooText(
                                    text = "−",
                                    fontSize = (stepBtnSize.value * 0.56f).coerceIn(16f, 22f).sp,
                                    fillColor = Color.White,
                                    outlineColor = JungleButtonStyle.ORANGE.textOutline,
                                    outlineWidthDp = 1.6.dp
                                )
                            }

                            Text(
                                text = "$quantity",
                                fontFamily = BalooFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (cardWidth.value * 0.068f).coerceIn(17f, 22f).sp,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                color = Color(0xFF3E1B06),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.width((cardWidth * 0.14f).coerceIn(36.dp, 50.dp))
                            )

                            Box(
                                modifier = Modifier
                                    .size(stepBtnSize)
                                    .alpha(if (canInc) 1f else 0.38f)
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
                                    .border(1.4.dp, JungleButtonStyle.GREEN.border, CircleShape)
                                    .clickable(enabled = canInc, role = Role.Button) {
                                        quantity = (quantity + 1).coerceAtMost(maxQty)
                                    }
                                    .semantics { contentDescription = "Increase quantity" },
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedBalooText(
                                    text = "+",
                                    fontSize = (stepBtnSize.value * 0.56f).coerceIn(16f, 22f).sp,
                                    fillColor = Color.White,
                                    outlineColor = JungleButtonStyle.GREEN.textOutline,
                                    outlineWidthDp = 1.6.dp
                                )
                            }

                            if (maxQty > 1) {
                                Box(
                                    modifier = Modifier
                                        .height(stepBtnSize * 0.84f)
                                        .alpha(if (canMax) 1f else 0.42f)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFFFF59D), Color(0xFFFFC107), Color(0xFFF57F17))
                                            )
                                        )
                                        .border(1.2.dp, Color(0xFF7A4100), RoundedCornerShape(50))
                                        .clickable(enabled = canMax, role = Role.Button) {
                                            quantity = maxQty
                                        }
                                        .padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "MAX",
                                        fontFamily = BalooFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = (cardWidth.value * 0.036f).coerceIn(10f, 12.5f).sp,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                        color = Color(0xFF4A2000),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Compact total vs balance summary strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x66F3CFA0))
                                .border(1.dp, Color(0x99CFA063), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Total",
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (cardWidth.value * 0.040f).coerceIn(11f, 13.5f).sp,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    color = Color(0xFF7B4A22)
                                )
                                Image(
                                    painter = painterResource(id = R.drawable.banana_coin),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (totalPrice < 10_000L) "$totalPrice" else compactCount(totalPrice.toInt()),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (cardWidth.value * 0.044f).coerceIn(12f, 15f).sp,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    color = if (canAffordAny) Color(0xFF3E1B06) else Color(0xFFB71C1C),
                                    maxLines = 1
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Have",
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (cardWidth.value * 0.040f).coerceIn(11f, 13.5f).sp,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    color = Color(0xFF7B4A22)
                                )
                                Image(
                                    painter = painterResource(id = R.drawable.banana_coin),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = compactCount(coinBalance),
                                    fontFamily = BalooFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (cardWidth.value * 0.044f).coerceIn(12f, 15f).sp,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    color = Color(0xFF3E1B06),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.036f),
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
                                fontSize = (cardWidth.value * 0.060f).coerceIn(15.5f, 20f).sp,
                                fillColor = JungleButtonStyle.ORANGE.textColor,
                                outlineColor = JungleButtonStyle.ORANGE.textOutline,
                                outlineWidthDp = 1.5.dp
                            )
                        }
                        JungleGlossyPillButton(
                            style = JungleButtonStyle.GREEN,
                            onClick = { onConfirm(quantity) },
                            height = buttonHeight,
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedBalooText(
                                text = if (quantity > 1) "Buy ×$quantity" else "Buy",
                                fontSize = (cardWidth.value * 0.060f).coerceIn(15.5f, 20f).sp,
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
                title = "More Bananas!",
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

            val trimmedAmount = amountLabel?.trim().orEmpty()
            val hasAmount = trimmedAmount.isNotEmpty()
            val showInlineBadge = hasAmount && trimmedAmount.length <= 6
            val cleanDrawableRes = cleanRewardDrawableRes(drawableRes, stripBakedCount = hasAmount)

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
                Box(
                    modifier = Modifier
                        .size(dimens.image.boosterPreview)
                        .popInEntrance(delayIndex = 1),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = cleanDrawableRes),
                        contentDescription = trimmedAmount.ifEmpty { title ?: "Reward" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (showInlineBadge) {
                        // Crisp native badge anchored right where the baked X1 used to sit
                        OutlinedBalooText(
                            text = trimmedAmount,
                            fontSize = (dimens.image.boosterPreview.value * 0.34f).coerceIn(28f, 44f).sp,
                            fillColor = Color.White,
                            outlineColor = Color(0xFF4A1F06),
                            outlineWidthDp = 3.5.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = (-4).dp, y = (-2).dp)
                        )
                    }
                }
            }

            if (hasAmount && !showInlineBadge) {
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
                        text = trimmedAmount,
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

private fun cleanRewardDrawableRes(
    @DrawableRes drawableRes: Int,
    stripBakedCount: Boolean
): Int {
    if (!stripBakedCount) return drawableRes
    return when (drawableRes) {
        R.drawable.product_color_ball -> R.drawable.color_bubble
        R.drawable.product_fireball -> R.drawable.fire_bubble
        R.drawable.product_bomb -> R.drawable.bomb_bubble
        R.drawable.product_coin_25 -> R.drawable.banana_coin
        else -> drawableRes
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
                ShopProductUi("coins", "25 Bananas", 0, R.drawable.product_coin_25),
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
            coinBalance = 500,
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
