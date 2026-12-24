package com.ravlal.monkeypop.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.ui.components.GameDialogOverlay
import com.ravlal.monkeypop.ui.components.popInEntrance
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme

@Composable
fun ProfileNameDialogOverlay(
    visible: Boolean,
    onSaveName: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    val valid = name.isNotEmpty()
    val submit = {
        if (valid) {
            keyboardController?.hide()
            onSaveName(name)
        }
    }

    GameDialogOverlay(
        visible = visible,
        onDismissRequest = {},
        dismissOnScrimClick = false
    ) {
        val dimens = MonkeyPopTheme.dimens
        val cardWidth = compactDialogWidth(
            dimens.dialog.width.coerceAtMost(356.dp),
            dimens.screenWidth, dimens.screenHeight
        )
        val buttonHeight = cardWidth * 0.17f
        val buttonTextSize = (cardWidth.value * 0.064f).coerceIn(16f, 21f).sp

        JungleDialogCard(
            title = "Enter Your Name",
            cardWidth = cardWidth,
            contentTopPadding = cardWidth * 0.18f,
            contentBottomPadding = cardWidth * 0.11f,
            contentHorizontalPadding = cardWidth * 0.09f,
            modifier = Modifier.popInEntrance(delayIndex = 0)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(cardWidth * 0.045f)
            ) {
                Text(
                    text = "Enter up to ${UserProfileEntity.MAX_PLAYER_NAME_LENGTH} letters to begin.",
                    fontFamily = BalooFontFamily,
                    fontSize = (cardWidth.value * 0.057f).coerceIn(15f, 19f).sp,
                    fontWeight = FontWeight.Bold,
                    color = JunglePalette.TextDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardWidth * 0.17f)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(JunglePalette.RecessedPillTopShadow, JunglePalette.RecessedPillBg)
                            )
                        )
                        .padding(horizontal = cardWidth * 0.07f),
                    contentAlignment = Alignment.Center
                ) {
                    BasicTextField(
                        value = name,
                        onValueChange = { input ->
                            name = input.filter { it.isLetter() }
                                .take(UserProfileEntity.MAX_PLAYER_NAME_LENGTH)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(
                            color = JunglePalette.TextDark,
                            fontFamily = BalooFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (cardWidth.value * 0.067f).coerceIn(18f, 23f).sp,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(JunglePalette.LeafDark),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() })
                    )
                    if (name.isEmpty()) {
                        Text(
                            text = "Your name",
                            fontFamily = BalooFontFamily,
                            fontSize = (cardWidth.value * 0.067f).coerceIn(18f, 23f).sp,
                            color = JunglePalette.TextDark.copy(alpha = 0.52f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Text(
                    text = "${name.length}/${UserProfileEntity.MAX_PLAYER_NAME_LENGTH}",
                    fontFamily = BalooFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (cardWidth.value * 0.045f).coerceIn(13f, 16f).sp,
                    color = JunglePalette.TextDark.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )

                JungleGlossyPillButton(
                    style = JungleButtonStyle.RED,
                    onClick = { submit() },
                    height = buttonHeight,
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .alpha(if (valid) 1f else 0.5f)
                        .popInEntrance(delayIndex = 1)
                ) {
                    OutlinedBalooText(
                        text = "ENTER",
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

@Preview(name = "Profile Name Dialog")
@Composable
private fun ProfileNameDialogPreview() {
    MonkeyPopTheme {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ProfileNameDialogOverlay(visible = true, onSaveName = {})
        }
    }
}
