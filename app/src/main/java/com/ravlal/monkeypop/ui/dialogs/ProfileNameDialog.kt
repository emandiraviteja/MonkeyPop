package com.ravlal.monkeypop.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.services.ads.ConsentManager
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
    var acceptedPrivacy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val privacyPolicyCopied = stringResource(id = R.string.txt_privacy_policy_copied_fallback)
    val privacyPolicyError = stringResource(id = R.string.txt_privacy_policy_open_error)
    val valid = name.isNotEmpty() && acceptedPrivacy
    val openPrivacyPolicy = {
        when (ConsentManager.openPrivacyPolicyWithFallback(context)) {
            ConsentManager.PrivacyPolicyOpenResult.OPENED -> Unit
            ConsentManager.PrivacyPolicyOpenResult.COPIED_FALLBACK ->
                Toast.makeText(context, privacyPolicyCopied, Toast.LENGTH_LONG).show()
            ConsentManager.PrivacyPolicyOpenResult.FAILED ->
                Toast.makeText(context, privacyPolicyError, Toast.LENGTH_SHORT).show()
        }
    }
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
            dimens.dialog.width,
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

                val noticeSize = (cardWidth.value * 0.043f).coerceIn(12f, 14f).sp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (acceptedPrivacy) JunglePalette.LeafDark else Color.White.copy(alpha = 0.85f)
                            )
                            .border(
                                width = 2.dp,
                                color = if (acceptedPrivacy) JunglePalette.LeafDark else JunglePalette.TextDark.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable(role = Role.Checkbox) { acceptedPrivacy = !acceptedPrivacy },
                        contentAlignment = Alignment.Center
                    ) {
                        if (acceptedPrivacy) {
                            Text(
                                text = "✓",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                    Text(
                        text = "  I agree to the ",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = noticeSize,
                        color = JunglePalette.TextDark.copy(alpha = 0.85f),
                        modifier = Modifier.clickable { acceptedPrivacy = !acceptedPrivacy }
                    )
                    Text(
                        text = "Privacy Policy",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = noticeSize,
                        color = JunglePalette.LeafDark,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(role = Role.Button, onClick = openPrivacyPolicy)
                            .padding(vertical = 2.dp)
                    )
                }

                JungleGlossyPillButton(
                    style = JungleButtonStyle.GREEN,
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
                        fillColor = JungleButtonStyle.GREEN.textColor,
                        outlineColor = JungleButtonStyle.GREEN.textOutline,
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
