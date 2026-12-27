package com.ravlal.monkeypop.ui.dialogs

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import com.ravlal.monkeypop.ui.components.ShopNativeAd
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.compactCount
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.Brown
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import com.ravlal.monkeypop.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    allowTestReset: Boolean = false,
    resetting: Boolean = false,
    onReset: () -> Unit = {},
    showCloudSignIn: Boolean = false,
    onCloudSignIn: () -> Unit = {}
) {
    var confirmingReset by remember(visible) { mutableStateOf(false) }
    GameDialogOverlay(
        visible = visible,
        onDismissRequest = { if (!resetting) { if (confirmingReset) confirmingReset = false else onDismiss() } },
        dismissOnScrimClick = !resetting
    ) {
        val dimens = MonkeyPopTheme.dimens
        val cardWidth = compactDialogWidth(
            dimens.dialog.width,
            dimens.screenWidth, dimens.screenHeight
        )
        val nameTextSize = (cardWidth.value * 0.085f).coerceIn(22f, 30f).sp
        val progressTextSize = (cardWidth.value * 0.057f).coerceIn(15f, 19f).sp
        val buttonTextSize = (cardWidth.value * 0.075f).coerceIn(19f, 24f).sp

        JungleDialogCard(
            title = if (confirmingReset) "Reset Progress?" else "Player",
            cardWidth = cardWidth,
            contentTopPadding = cardWidth * 0.17f,
            contentBottomPadding = cardWidth * 0.10f,
            contentHorizontalPadding = cardWidth * 0.09f,
            modifier = Modifier.popInEntrance(delayIndex = 0)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(cardWidth * 0.055f)
            ) {
                if (confirmingReset) {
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
                        JungleGlossyPillButton(style = JungleButtonStyle.RED, onClick = onReset,
                            height = cardWidth * 0.15f, modifier = Modifier.fillMaxWidth(0.82f)) {
                            OutlinedBalooText(text = "Reset", fontSize = buttonTextSize,
                                fillColor = JungleButtonStyle.RED.textColor,
                                outlineColor = JungleButtonStyle.RED.textOutline, outlineWidthDp = 2.5.dp)
                        }
                        JungleGlossyPillButton(style = JungleButtonStyle.ORANGE,
                            onClick = { confirmingReset = false }, height = cardWidth * 0.15f,
                            modifier = Modifier.fillMaxWidth(0.82f)) {
                            OutlinedBalooText(text = "Cancel", fontSize = buttonTextSize,
                                fillColor = JungleButtonStyle.ORANGE.textColor,
                                outlineColor = JungleButtonStyle.ORANGE.textOutline, outlineWidthDp = 2.5.dp)
                        }
                    }
                } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            Brush.verticalGradient(
                                listOf(JunglePalette.RecessedPillTopShadow, JunglePalette.RecessedPillBg)
                            )
                        )
                        .padding(horizontal = cardWidth * 0.06f, vertical = cardWidth * 0.045f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = playerName,
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = nameTextSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardWidth * 0.012f)
                ) {
                    Text(
                        text = if (totalLevels >= 1_000_000) "Levels completed: $completedLevels"
                            else "Levels completed: ${completedLevels.coerceIn(0, totalLevels)} / $totalLevels",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = progressTextSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Current level: ${currentLevel.coerceIn(1, totalLevels)}",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = progressTextSize,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center
                    )
                }

                JungleGlossyPillButton(
                    style = JungleButtonStyle.GREEN,
                    onClick = onDismiss,
                    height = cardWidth * 0.17f,
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .popInEntrance(delayIndex = 1)
                ) {
                    OutlinedBalooText(
                        text = "OK",
                        fontSize = buttonTextSize,
                        fillColor = JungleButtonStyle.GREEN.textColor,
                        outlineColor = JungleButtonStyle.GREEN.textOutline,
                        outlineWidthDp = 2.5.dp
                    )
                }
                if (showCloudSignIn) {
                    val retryDesc = stringResource(id = R.string.txt_cloud_signin_retry_desc)
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.ORANGE,
                        onClick = onCloudSignIn,
                        height = cardWidth * 0.15f,
                        modifier = Modifier
                            .fillMaxWidth(0.82f)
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
                    JungleGlossyPillButton(style = JungleButtonStyle.RED,
                        onClick = { confirmingReset = true }, height = cardWidth * 0.15f,
                        modifier = Modifier.fillMaxWidth(0.82f)) {
                        OutlinedBalooText(text = "Reset Test Progress", fontSize = progressTextSize,
                            fillColor = JungleButtonStyle.RED.textColor,
                            outlineColor = JungleButtonStyle.RED.textOutline, outlineWidthDp = 2.dp)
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
                        maxLines = 2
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
                        painter = painterResource(id = R.drawable.product_coin_50),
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
    val pointerRotation = remember { Animatable(0f) }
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
        wheelRotation.snapTo(0f)
        val pointerJob = launch {
            repeat(16) {
                pointerRotation.animateTo(-28f, tween(110, easing = FastOutSlowInEasing))
                pointerRotation.animateTo(0f, tween(110, easing = FastOutSlowInEasing))
            }
        }
        wheelRotation.animateTo(
            targetValue = targetDegree.toFloat(),
            animationSpec = tween(durationMillis = 3800, easing = LinearOutSlowInEasing)
        )
        pointerJob.cancel()
        pointerRotation.animateTo(0f, tween(120))
        isSpinning = false
        onSpinComplete(targetDegree % 360)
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
                    Image(
                        painter = painterResource(id = R.drawable.wheel_axis),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(dimens.image.wheelAxis)
                    )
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
                                rotationZ = pointerRotation.value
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
                ShopProductUi("coins", "50 Coins", 0, R.drawable.product_coin_50),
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
