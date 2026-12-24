package com.ravlal.monkeypop.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.ravlal.monkeypop.R

/** Bundled game fonts matching res/font/baloo.ttf and res/font/supplycenter.ttf. */
val BalooFontFamily = FontFamily(
    Font(R.font.baloo, FontWeight.Normal),
    Font(R.font.baloo, FontWeight.Bold)
)

val SupplyCenterFontFamily = FontFamily(
    Font(R.font.supplycenter, FontWeight.Normal),
    Font(R.font.supplycenter, FontWeight.Bold)
)

@Composable
fun rememberMonkeyPopTypography(dimens: MonkeyPopDimens): Typography {
    return remember(dimens.textScale) {
        Typography(
            displayLarge = TextStyle(
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.dialogScore
            ),
            displayMedium = TextStyle(
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.dialogTitle
            ),
            displaySmall = TextStyle(
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.dialogSmall
            ),
            headlineMedium = TextStyle(
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.switchMove
            ),
            headlineSmall = TextStyle(
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.lives
            ),
            titleLarge = TextStyle(
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.level
            ),
            titleMedium = TextStyle(
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.tutorial
            ),
            bodyLarge = TextStyle(
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.state
            ),
            bodyMedium = TextStyle(
                fontFamily = BalooFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = dimens.text.booster
            ),
            labelLarge = TextStyle(
                fontFamily = SupplyCenterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.productName
            ),
            labelSmall = TextStyle(
                fontFamily = SupplyCenterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = dimens.text.version
            )
        )
    }
}
