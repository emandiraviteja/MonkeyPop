package com.ravlal.monkeypop.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme

/**
 * Compose replacement for legacy ExitDialog (dialog_exit.xml).
 */
@Composable
fun ExitDialogOverlay(
    visible: Boolean,
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit
) {
    GameDialogOverlay(
        visible = visible,
        onDismissRequest = onDismiss,
        dismissOnScrimClick = true
    ) {
        ExitDialogContent(
            onConfirmExit = onConfirmExit,
            onDismiss = onDismiss
        )
    }
}

@Composable
internal fun ExitDialogContent(
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = MonkeyPopTheme.dimens
    val cardWidth = compactDialogWidth(
        dimens.dialog.width.coerceAtMost(356.dp),
        dimens.screenWidth, dimens.screenHeight
    )
    val messageSize = (cardWidth.value * 0.068f).coerceIn(17f, 22f).sp
    val buttonHeight = cardWidth * 0.17f
    val buttonTextSize = (cardWidth.value * 0.064f).coerceIn(16f, 21f).sp

    JungleDialogCard(
        title = "Exit Game?",
        cardWidth = cardWidth,
        contentTopPadding = cardWidth * 0.18f,
        contentBottomPadding = cardWidth * 0.11f,
        contentHorizontalPadding = cardWidth * 0.09f,
        modifier = Modifier.popInEntrance(delayIndex = 0)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(cardWidth * 0.07f)
        ) {
            Text(
                text = "Are you sure you want to exit?",
                fontFamily = BalooFontFamily,
                fontSize = messageSize,
                color = JunglePalette.TextDark,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.04f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                JungleGlossyPillButton(
                    style = JungleButtonStyle.BLUE,
                    onClick = onDismiss,
                    height = buttonHeight,
                    modifier = Modifier
                        .weight(1f)
                        .popInEntrance(delayIndex = 0)
                ) {
                    OutlinedBalooText(
                        text = "Stay",
                        fontSize = buttonTextSize,
                        fillColor = JungleButtonStyle.BLUE.textColor,
                        outlineColor = JungleButtonStyle.BLUE.textOutline,
                        outlineWidthDp = 2.dp
                    )
                }
                JungleGlossyPillButton(
                    style = JungleButtonStyle.RED,
                    onClick = onConfirmExit,
                    height = buttonHeight,
                    modifier = Modifier
                        .weight(1f)
                        .popInEntrance(delayIndex = 1)
                ) {
                    OutlinedBalooText(
                        text = "Exit",
                        fontSize = buttonTextSize,
                        fillColor = JungleButtonStyle.RED.textColor,
                        outlineColor = JungleButtonStyle.RED.textOutline,
                        outlineWidthDp = 2.dp
                    )
                }
            }
        }
    }
}

@Preview(name = "Exit Dialog")
@Composable
private fun ExitDialogPreview() {
    MonkeyPopTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            ExitDialogContent(
                onConfirmExit = {},
                onDismiss = {}
            )
        }
    }
}
