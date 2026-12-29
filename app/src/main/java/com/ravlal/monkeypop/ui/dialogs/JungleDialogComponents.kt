package com.ravlal.monkeypop.ui.dialogs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ravlal.monkeypop.ui.theme.BalooFontFamily
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal object JunglePalette {
    val OutlineDark = Color(0xFF4A1F06)
    val TextDark = Color(0xFF3E1B06)
    val TitleCream = Color(0xFFFFF4D2)
    val TitleOutline = Color(0xFF4E1F05)

    val WoodHighlight = Color(0xFFDF943E)
    val WoodMid = Color(0xFFB56620)
    val WoodDark = Color(0xFF813E10)
    val WoodGrain = Color(0xFF6E3209)
    val WoodPlaqueTop = Color(0xFFBD6B22)
    val WoodPlaqueMid = Color(0xFFA05118)
    val WoodPlaqueBottom = Color(0xFF7D3B0E)

    val CreamTop = Color(0xFFFFF5D6)
    val CreamMid = Color(0xFFFFE7B5)
    val CreamBottom = Color(0xFFFBD58F)
    val CreamInnerShadow = Color(0xFFDDA156)
    val RecessedPillBg = Color(0xFFF2D296)
    val RecessedPillTopShadow = Color(0xFFDFB878)

    val LeafDark = Color(0xFF1E6E0E)
    val LeafMid = Color(0xFF39AD17)
    val LeafBright = Color(0xFF74DF24)
    val LeafHighlight = Color(0xFFA8F34C)
    val LeafVein = Color(0xFF207510)

    val SparkYellow = Color(0xFFFFD819)
    val SparkOutline = Color(0xFFD48800)

    val FurMid = Color(0xFF934E21)
    val FurLight = Color(0xFFB96B33)
    val FurDark = Color(0xFF6A3210)
    val SkinLight = Color(0xFFF8D6AB)
    val SkinMid = Color(0xFFEBBC88)
    val CheekPink = Color(0xFFF28B7B)
    val MouthDark = Color(0xFF6D1D1D)
    val TonguePink = Color(0xFFE86A6A)

    val StarGoldTop = Color(0xFFFFF57A)
    val StarGoldMid = Color(0xFFFFC914)
    val StarGoldBottom = Color(0xFFEA8800)
    val StarStroke = Color(0xFFB05400)
    val StarGlow = Color(0x66FFD94A)
    val StarEmptyFill = Color(0xFFE4C38A)
    val StarEmptyStroke = Color(0xFFC09454)
}

internal enum class MonkeyMood {
    NONE,
    HAPPY_THUMBS_UP,
    SURPRISED
}

/** Keep every dialog proportional and legible across small phones, landscape, and tablets. */
internal fun compactDialogWidth(preferred: Dp, screenWidth: Dp, screenHeight: Dp): Dp {
    val isLandscape = screenWidth > screenHeight
    val smallest = minOf(screenWidth, screenHeight)
    val isTablet = smallest >= 600.dp
    return when {
        isTablet -> minOf(maxOf(preferred, 380.dp), screenWidth * 0.68f, 460.dp)
        isLandscape && screenHeight < 520.dp -> minOf(screenWidth * 0.56f, 400.dp)
            .coerceAtLeast(minOf(272.dp, screenWidth * 0.90f))
        isLandscape -> minOf(maxOf(preferred, 340.dp), screenWidth * 0.58f, 420.dp)
        else -> {
            val maxPhone = minOf(screenWidth * 0.89f, 400.dp)
            maxOf(preferred, 300.dp)
                .coerceAtMost(maxPhone)
                .coerceAtLeast(minOf(272.dp, screenWidth * 0.92f))
        }
    }
}

internal enum class JungleButtonStyle(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val lip: Color,
    val border: Color,
    val textColor: Color,
    val textOutline: Color
) {
    GREEN(
        top = Color(0xFF83F020),
        mid = Color(0xFF38B800),
        bottom = Color(0xFF1E8400),
        lip = Color(0xFF146100),
        border = Color(0xFF124D00),
        textColor = Color.White,
        textOutline = Color(0xFF165B00)
    ),
    BLUE(
        top = Color(0xFF5AC8FF),
        mid = Color(0xFF1689F5),
        bottom = Color(0xFF0A5CC4),
        lip = Color(0xFF074291),
        border = Color(0xFF053370),
        textColor = Color.White,
        textOutline = Color(0xFF063D85)
    ),
    ORANGE(
        top = Color(0xFFFFB83D),
        mid = Color(0xFFF77100),
        bottom = Color(0xFFC44200),
        lip = Color(0xFF942D00),
        border = Color(0xFF701E00),
        textColor = Color.White,
        textOutline = Color(0xFF802600)
    ),
    RED(
        top = Color(0xFFFF7263),
        mid = Color(0xFFE4251B),
        bottom = Color(0xFFB50E0E),
        lip = Color(0xFF850707),
        border = Color(0xFF680505),
        textColor = Color.White,
        textOutline = Color(0xFF750707)
    ),
    CREAM(
        top = Color(0xFFFFF4D5),
        mid = Color(0xFFF1CA89),
        bottom = Color(0xFFDEA65D),
        lip = Color(0xFFB97D38),
        border = Color(0xFF7D4814),
        textColor = Color(0xFF3E1B06),
        textOutline = Color.Transparent
    ),
    DISABLED(
        top = Color(0xFFB5BEC4),
        mid = Color(0xFF8C979E),
        bottom = Color(0xFF6B757B),
        lip = Color(0xFF4F575C),
        border = Color(0xFF3E4549),
        textColor = Color(0xFFEAECEF),
        textOutline = Color(0xFF4A5257)
    )
}

@Composable
internal fun OutlinedBalooText(
    text: String,
    fontSize: TextUnit,
    fillColor: Color,
    outlineColor: Color,
    outlineWidthDp: Dp = 3.dp,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    maxLines: Int = 1,
    letterSpacing: TextUnit = 0.sp
) {
    val strokePx = with(LocalDensity.current) { outlineWidthDp.toPx() }
    val baseStyle = TextStyle(
        fontFamily = BalooFontFamily,
        fontWeight = fontWeight,
        fontSize = fontSize,
        textAlign = textAlign,
        letterSpacing = letterSpacing,
        lineHeight = fontSize * 1.12f
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (outlineColor != Color.Transparent && strokePx > 0f) {
            // Subtle drop shadow under stroke (decorative only)
            Text(
                text = text,
                style = baseStyle.copy(
                    color = outlineColor.copy(alpha = 0.35f),
                    drawStyle = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                ),
                maxLines = maxLines,
                softWrap = maxLines > 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .offset(y = 2.dp)
                    .clearAndSetSemantics {}
            )
            Text(
                text = text,
                style = baseStyle.copy(
                    color = outlineColor,
                    drawStyle = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                ),
                maxLines = maxLines,
                softWrap = maxLines > 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
        Text(
            text = text,
            style = baseStyle.copy(color = fillColor),
            maxLines = maxLines,
            softWrap = maxLines > 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Reusable jungle-themed wooden cartoon dialog matching the reference image.
 */
@Composable
internal fun JungleDialogCard(
    title: String,
    cardWidth: Dp,
    monkeyMood: MonkeyMood = MonkeyMood.NONE,
    showCloseButton: Boolean = false,
    onCloseClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    contentTopPadding: Dp = cardWidth * 0.14f,
    contentBottomPadding: Dp = cardWidth * 0.08f,
    contentHorizontalPadding: Dp = cardWidth * 0.085f,
    scrollable: Boolean = true,
    plaqueHeight: Dp = (cardWidth * 0.195f).coerceIn(44.dp, 74.dp),
    closeSize: Dp = (cardWidth * 0.135f).coerceIn(40.dp, 52.dp),
    maxBodyHeight: Dp? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val monkeyHeight = if (monkeyMood != MonkeyMood.NONE) cardWidth * 0.34f else 0.dp
    val plaqueWidth = (cardWidth * 0.84f).coerceAtMost(plaqueHeight * 5.2f)
    val plaqueTopOffset = if (monkeyMood != MonkeyMood.NONE) monkeyHeight * 0.62f else 0.dp
    val frameTopOffset = plaqueTopOffset + plaqueHeight * 0.42f
    val bodyMaxHeight = maxBodyHeight
        ?: (MonkeyPopTheme.dimens.screenHeight * 0.82f - frameTopOffset).coerceAtLeast(100.dp)
    val titleFontSize = minOf(
        cardWidth.value * (if (title.length > 11) 0.074f else 0.088f),
        plaqueHeight.value * 0.44f
    ).coerceIn(15f, 30f).sp

    Box(
        modifier = modifier.width(cardWidth),
        contentAlignment = Alignment.TopCenter
    ) {
        // Wooden frame + cream interior + bottom corner leaves
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = frameTopOffset)
        ) {
            // Frame canvas drawn behind content matching content height automatically
            Canvas(modifier = Modifier.matchParentSize()) {
                drawWoodenCardFrame(size)
            }

            // Inner dialog body content
            val scrollModifier = if (scrollable) {
                Modifier.verticalScroll(rememberScrollState())
            } else {
                Modifier
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = bodyMaxHeight)
                    .then(scrollModifier)
                    .padding(
                        top = contentTopPadding,
                        bottom = contentBottomPadding,
                        start = contentHorizontalPadding,
                        end = contentHorizontalPadding
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )

            // Bottom-left & bottom-right decorative leaf tufts
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(1f)
            ) {
                drawBottomCornerLeaves(size)
            }
        }

        // Leaf fan behind wooden header plaque
        Canvas(
            modifier = Modifier
                .padding(top = plaqueTopOffset)
                .offset(y = -plaqueHeight * 0.24f)
                .width(cardWidth * 1.02f)
                .height(plaqueHeight * 1.65f)
                .zIndex(1.5f)
        ) {
            drawPlaqueLeaves(size)
        }

        // Curved wooden header plaque
        Box(
            modifier = Modifier
                .padding(top = plaqueTopOffset)
                .width(plaqueWidth)
                .height(plaqueHeight)
                .zIndex(3f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawWoodenHeaderPlaque(size)
            }
            OutlinedBalooText(
                text = title,
                fontSize = titleFontSize,
                fillColor = JunglePalette.TitleCream,
                outlineColor = JunglePalette.TitleOutline,
                outlineWidthDp = 3.dp,
                maxLines = 1,
                modifier = Modifier
                    .padding(horizontal = plaqueWidth * 0.08f)
                    .offset(y = (-2).dp)
            )
        }

        // Peeking monkey mascot (head behind plaque top, paws gripping top edge of plaque)
        if (monkeyMood != MonkeyMood.NONE) {
            Canvas(
                modifier = Modifier
                    .width(cardWidth * 0.72f)
                    .height(monkeyHeight + plaqueHeight * 0.30f)
                    .zIndex(4f)
            ) {
                drawPeekingMonkey(size, monkeyMood, plaqueTopOffset = plaqueTopOffset.toPx())
            }
        }

        // Glossy red circular close button overlapping top-right corner
        if (showCloseButton && onCloseClick != null) {
            JungleCloseButton(
                size = closeSize,
                onClick = onCloseClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = cardWidth * 0.03f, y = plaqueTopOffset + plaqueHeight * 0.06f)
                    .zIndex(5f)
            )
        }
    }
}

private fun DrawScope.drawWoodenCardFrame(size: Size) {
    val w = size.width
    val h = size.height
    // Keep border thickness balanced on wide landscape cards without affecting portrait cards.
    val dim = minOf(w, h * 1.15f)
    val inset = dim * 0.025f
    val borderThick = dim * 0.048f

    // Soft drop shadow beneath frame
    val shadowPath = buildOrganicCardPath(
        left = inset + 2f,
        top = inset + h * 0.022f,
        right = w - inset + 2f,
        bottom = h - inset + h * 0.022f,
        cornerRadius = dim * 0.13f,
        bulge = dim * 0.014f
    )
    drawPath(shadowPath, color = Color.Black.copy(alpha = 0.28f))

    // Outer wooden silhouette
    val outerPath = buildOrganicCardPath(
        left = inset,
        top = inset,
        right = w - inset,
        bottom = h - inset,
        cornerRadius = dim * 0.13f,
        bulge = dim * 0.014f
    )
    drawPath(
        path = outerPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                JunglePalette.WoodHighlight,
                JunglePalette.WoodMid,
                JunglePalette.WoodDark
            ),
            startY = 0f,
            endY = h
        )
    )

    // Top-left bevel highlight band on wood border
    val highlightStroke = Stroke(width = borderThick * 0.30f, join = StrokeJoin.Round)
    drawPath(
        path = outerPath,
        color = Color(0xFFF3B75E).copy(alpha = 0.35f),
        style = highlightStroke
    )

    // Subtle wood grain strokes along sides and bottom
    val grainStroke = Stroke(width = 2.2f, cap = StrokeCap.Round)
    drawLine(
        color = JunglePalette.WoodGrain.copy(alpha = 0.35f),
        start = Offset(inset + borderThick * 0.4f, h * 0.25f),
        end = Offset(inset + borderThick * 0.3f, h * 0.72f),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = JunglePalette.WoodGrain.copy(alpha = 0.35f),
        start = Offset(w - inset - borderThick * 0.38f, h * 0.30f),
        end = Offset(w - inset - borderThick * 0.3f, h * 0.76f),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
    drawPath(
        path = Path().apply {
            moveTo(w * 0.26f, h - inset - borderThick * 0.35f)
            quadraticTo(w * 0.50f, h - inset - borderThick * 0.50f, w * 0.74f, h - inset - borderThick * 0.30f)
        },
        color = JunglePalette.WoodGrain.copy(alpha = 0.32f),
        style = grainStroke
    )

    // Outer dark espresso ink outline
    drawPath(
        path = outerPath,
        color = JunglePalette.OutlineDark,
        style = Stroke(width = dim * 0.014f, join = StrokeJoin.Round)
    )

    // Inner cream parchment panel
    val innerPath = buildOrganicCardPath(
        left = inset + borderThick,
        top = inset + borderThick * 0.85f,
        right = w - inset - borderThick,
        bottom = h - inset - borderThick * 0.95f,
        cornerRadius = dim * 0.095f,
        bulge = dim * 0.010f
    )
    drawPath(
        path = innerPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                JunglePalette.CreamTop,
                JunglePalette.CreamMid,
                JunglePalette.CreamBottom
            ),
            startY = inset + borderThick,
            endY = h - inset - borderThick
        )
    )
    // Inner warm recessed border stroke
    drawPath(
        path = innerPath,
        color = JunglePalette.CreamInnerShadow.copy(alpha = 0.75f),
        style = Stroke(width = dim * 0.016f, join = StrokeJoin.Round)
    )
    drawPath(
        path = innerPath,
        color = JunglePalette.OutlineDark.copy(alpha = 0.7f),
        style = Stroke(width = dim * 0.008f, join = StrokeJoin.Round)
    )
}

private fun buildOrganicCardPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    cornerRadius: Float,
    bulge: Float
): Path {
    val cx = (left + right) * 0.5f
    val cy = (top + bottom) * 0.5f
    val r = cornerRadius.coerceAtMost((right - left) * 0.25f).coerceAtMost((bottom - top) * 0.25f)
    return Path().apply {
        moveTo(left + r, top)
        quadraticTo(cx, top - bulge * 0.6f, right - r, top)
        quadraticTo(right, top, right, top + r)
        quadraticTo(right + bulge * 0.55f, cy, right, bottom - r)
        quadraticTo(right, bottom, right - r, bottom)
        quadraticTo(cx, bottom + bulge * 0.7f, left + r, bottom)
        quadraticTo(left, bottom, left, bottom - r)
        quadraticTo(left - bulge * 0.55f, cy, left, top + r)
        quadraticTo(left, top, left + r, top)
        close()
    }
}

private fun DrawScope.drawWoodenHeaderPlaque(size: Size) {
    val w = size.width
    val h = size.height
    val padX = w * 0.03f
    val padY = h * 0.08f

    // Arched wooden plank path
    val plaquePath = Path().apply {
        moveTo(padX + w * 0.06f, padY + h * 0.14f)
        cubicTo(
            w * 0.30f, padY - h * 0.10f,
            w * 0.70f, padY - h * 0.10f,
            w - padX - w * 0.06f, padY + h * 0.14f
        )
        quadraticTo(w - padX * 0.3f, h * 0.50f, w - padX - w * 0.05f, h - padY - h * 0.08f)
        cubicTo(
            w * 0.70f, h - padY - h * 0.20f,
            w * 0.30f, h - padY - h * 0.20f,
            padX + w * 0.05f, h - padY - h * 0.08f
        )
        quadraticTo(padX * 0.3f, h * 0.50f, padX + w * 0.06f, padY + h * 0.14f)
        close()
    }

    // Drop shadow onto card
    drawPath(
        path = Path().apply {
            addPath(plaquePath, Offset(0f, h * 0.08f))
        },
        color = Color(0xFF4A1F06).copy(alpha = 0.38f)
    )

    // Wood fill gradient
    drawPath(
        path = plaquePath,
        brush = Brush.verticalGradient(
            colors = listOf(
                JunglePalette.WoodPlaqueTop,
                JunglePalette.WoodPlaqueMid,
                JunglePalette.WoodPlaqueBottom
            ),
            startY = padY,
            endY = h - padY
        )
    )

    // Top inner rim highlight
    drawPath(
        path = Path().apply {
            moveTo(w * 0.14f, padY + h * 0.16f)
            cubicTo(
                w * 0.35f, padY + h * 0.02f,
                w * 0.65f, padY + h * 0.02f,
                w * 0.86f, padY + h * 0.16f
            )
        },
        color = Color(0xFFE9A050).copy(alpha = 0.55f),
        style = Stroke(width = h * 0.05f, cap = StrokeCap.Round)
    )

    // Wood grain lines
    val grainColor = Color(0xFF5E2908).copy(alpha = 0.32f)
    drawPath(
        path = Path().apply {
            moveTo(w * 0.12f, h * 0.42f)
            quadraticTo(w * 0.32f, h * 0.34f, w * 0.48f, h * 0.40f)
        },
        color = grainColor,
        style = Stroke(width = 2.4f, cap = StrokeCap.Round)
    )
    drawPath(
        path = Path().apply {
            moveTo(w * 0.56f, h * 0.64f)
            quadraticTo(w * 0.74f, h * 0.58f, w * 0.88f, h * 0.65f)
        },
        color = grainColor,
        style = Stroke(width = 2.2f, cap = StrokeCap.Round)
    )

    // Thick dark outline
    drawPath(
        path = plaquePath,
        color = JunglePalette.OutlineDark,
        style = Stroke(width = w * 0.016f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawJungleLeaf(
    origin: Offset,
    length: Float,
    width: Float,
    angleDeg: Float
) {
    rotate(degrees = angleDeg, pivot = origin) {
        val leafPath = Path().apply {
            moveTo(origin.x, origin.y)
            cubicTo(
                origin.x + length * 0.25f, origin.y - width * 0.65f,
                origin.x + length * 0.72f, origin.y - width * 0.55f,
                origin.x + length, origin.y
            )
            cubicTo(
                origin.x + length * 0.72f, origin.y + width * 0.55f,
                origin.x + length * 0.25f, origin.y + width * 0.65f,
                origin.x, origin.y
            )
            close()
        }
        drawPath(
            path = leafPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    JunglePalette.LeafDark,
                    JunglePalette.LeafMid,
                    JunglePalette.LeafBright
                ),
                start = origin,
                end = Offset(origin.x + length, origin.y - width * 0.25f)
            )
        )
        // Bright highlight edge
        drawPath(
            path = Path().apply {
                moveTo(origin.x + length * 0.20f, origin.y - width * 0.16f)
                quadraticTo(
                    origin.x + length * 0.55f, origin.y - width * 0.34f,
                    origin.x + length * 0.84f, origin.y - width * 0.06f
                )
            },
            color = JunglePalette.LeafHighlight.copy(alpha = 0.55f),
            style = Stroke(width = width * 0.10f, cap = StrokeCap.Round)
        )
        // Center vein
        drawLine(
            color = JunglePalette.LeafVein,
            start = Offset(origin.x + length * 0.08f, origin.y),
            end = Offset(origin.x + length * 0.84f, origin.y),
            strokeWidth = (width * 0.065f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
        // Crisp dark outline
        drawPath(
            path = leafPath,
            color = JunglePalette.OutlineDark,
            style = Stroke(width = (width * 0.095f).coerceAtLeast(2.2f), join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawPlaqueLeaves(size: Size) {
    val w = size.width
    val h = size.height
    val base = w * 0.17f

    // Left cluster fanning behind plaque
    drawJungleLeaf(Offset(w * 0.14f, h * 0.52f), base * 1.15f, base * 0.48f, -128f)
    drawJungleLeaf(Offset(w * 0.12f, h * 0.56f), base * 1.05f, base * 0.44f, -158f)
    drawJungleLeaf(Offset(w * 0.11f, h * 0.62f), base * 1.10f, base * 0.46f, 162f)
    drawJungleLeaf(Offset(w * 0.12f, h * 0.66f), base * 0.90f, base * 0.38f, 118f)

    // Right cluster fanning behind plaque
    drawJungleLeaf(Offset(w * 0.86f, h * 0.52f), base * 1.12f, base * 0.46f, -52f)
    drawJungleLeaf(Offset(w * 0.88f, h * 0.56f), base * 1.04f, base * 0.44f, -22f)
    drawJungleLeaf(Offset(w * 0.89f, h * 0.62f), base * 1.06f, base * 0.45f, 18f)
    drawJungleLeaf(Offset(w * 0.88f, h * 0.66f), base * 0.88f, base * 0.36f, 62f)
}

private fun DrawScope.drawBottomCornerLeaves(size: Size) {
    val w = size.width
    val h = size.height
    val dim = minOf(w, h * 1.15f)
    val len = dim * 0.125f

    // Bottom-left tuft hugging outer wood corner (keeps inner cream area clear)
    drawJungleLeaf(Offset(dim * 0.06f, h - dim * 0.05f), len * 0.92f, len * 0.38f, 168f)
    drawJungleLeaf(Offset(dim * 0.065f, h - dim * 0.055f), len * 0.95f, len * 0.38f, -148f)
    drawJungleLeaf(Offset(dim * 0.07f, h - dim * 0.06f), len * 0.82f, len * 0.34f, -112f)

    // Bottom-right tuft hugging outer wood corner (keeps inner cream area clear)
    drawJungleLeaf(Offset(w - dim * 0.06f, h - dim * 0.05f), len * 0.92f, len * 0.38f, 12f)
    drawJungleLeaf(Offset(w - dim * 0.065f, h - dim * 0.055f), len * 0.95f, len * 0.38f, -32f)
    drawJungleLeaf(Offset(w - dim * 0.07f, h - dim * 0.06f), len * 0.82f, len * 0.34f, -68f)
}

private fun DrawScope.drawPeekingMonkey(
    size: Size,
    mood: MonkeyMood,
    plaqueTopOffset: Float
) {
    val w = size.width
    val cx = w * 0.46f
    val headR = w * 0.21f
    val headCy = plaqueTopOffset - headR * 0.34f
    val outlineW = w * 0.017f

    // Ears
    val earOffsetX = headR * 0.96f
    val earY = headCy + headR * 0.04f
    val earR = headR * 0.36f
    listOf(-earOffsetX, earOffsetX).forEach { dx ->
        drawCircle(
            color = JunglePalette.FurMid,
            radius = earR,
            center = Offset(cx + dx, earY)
        )
        drawCircle(
            color = JunglePalette.SkinMid,
            radius = earR * 0.62f,
            center = Offset(cx + dx * 0.98f, earY + earR * 0.04f)
        )
        drawCircle(
            color = JunglePalette.OutlineDark,
            radius = earR,
            center = Offset(cx + dx, earY),
            style = Stroke(width = outlineW)
        )
    }

    // Little spiky hair tuft on top of head
    val tuftPath = Path().apply {
        moveTo(cx - headR * 0.18f, headCy - headR * 0.92f)
        quadraticTo(cx - headR * 0.06f, headCy - headR * 1.24f, cx + headR * 0.14f, headCy - headR * 1.18f)
        quadraticTo(cx + headR * 0.08f, headCy - headR * 1.00f, cx + headR * 0.24f, headCy - headR * 1.02f)
        quadraticTo(cx + headR * 0.20f, headCy - headR * 0.88f, cx + headR * 0.12f, headCy - headR * 0.92f)
        close()
    }
    drawPath(tuftPath, color = JunglePalette.FurMid)
    drawPath(tuftPath, color = JunglePalette.OutlineDark, style = Stroke(width = outlineW, join = StrokeJoin.Round))

    // Main round head fur
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(JunglePalette.FurLight, JunglePalette.FurMid, JunglePalette.FurDark),
            center = Offset(cx - headR * 0.25f, headCy - headR * 0.35f),
            radius = headR * 1.55f
        ),
        topLeft = Offset(cx - headR * 1.06f, headCy - headR * 0.96f),
        size = Size(headR * 2.12f, headR * 1.92f)
    )
    drawOval(
        color = JunglePalette.OutlineDark,
        topLeft = Offset(cx - headR * 1.06f, headCy - headR * 0.96f),
        size = Size(headR * 2.12f, headR * 1.92f),
        style = Stroke(width = outlineW)
    )

    // Heart-shaped peach face mask
    val faceMask = Path().apply {
        moveTo(cx, headCy - headR * 0.42f)
        cubicTo(cx - headR * 0.35f, headCy - headR * 0.82f, cx - headR * 0.90f, headCy - headR * 0.35f, cx - headR * 0.78f, headCy + headR * 0.18f)
        cubicTo(cx - headR * 0.72f, headCy + headR * 0.76f, cx - headR * 0.22f, headCy + headR * 0.88f, cx, headCy + headR * 0.88f)
        cubicTo(cx + headR * 0.22f, headCy + headR * 0.88f, cx + headR * 0.72f, headCy + headR * 0.76f, cx + headR * 0.78f, headCy + headR * 0.18f)
        cubicTo(cx + headR * 0.90f, headCy - headR * 0.35f, cx + headR * 0.35f, headCy - headR * 0.82f, cx, headCy - headR * 0.42f)
        close()
    }
    drawPath(
        path = faceMask,
        brush = Brush.verticalGradient(
            colors = listOf(JunglePalette.SkinLight, JunglePalette.SkinMid),
            startY = headCy - headR * 0.55f,
            endY = headCy + headR * 0.88f
        )
    )

    // Soft rosy cheeks
    drawOval(
        color = JunglePalette.CheekPink.copy(alpha = 0.48f),
        topLeft = Offset(cx - headR * 0.64f, headCy + headR * 0.14f),
        size = Size(headR * 0.30f, headR * 0.17f)
    )
    drawOval(
        color = JunglePalette.CheekPink.copy(alpha = 0.48f),
        topLeft = Offset(cx + headR * 0.34f, headCy + headR * 0.14f),
        size = Size(headR * 0.30f, headR * 0.17f)
    )

    when (mood) {
        MonkeyMood.HAPPY_THUMBS_UP -> {
            // Happy closed squinting curved eyes
            val eyeStroke = Stroke(width = outlineW * 1.15f, cap = StrokeCap.Round)
            drawArc(
                color = JunglePalette.OutlineDark,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - headR * 0.52f, headCy - headR * 0.14f),
                size = Size(headR * 0.32f, headR * 0.28f),
                style = eyeStroke
            )
            drawArc(
                color = JunglePalette.OutlineDark,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx + headR * 0.20f, headCy - headR * 0.14f),
                size = Size(headR * 0.32f, headR * 0.28f),
                style = eyeStroke
            )
            // Nose
            drawOval(
                color = JunglePalette.OutlineDark,
                topLeft = Offset(cx - headR * 0.08f, headCy + headR * 0.08f),
                size = Size(headR * 0.16f, headR * 0.09f)
            )
            // Joyful open smile
            val mouthPath = Path().apply {
                moveTo(cx - headR * 0.34f, headCy + headR * 0.24f)
                quadraticTo(cx, headCy + headR * 0.32f, cx + headR * 0.34f, headCy + headR * 0.24f)
                cubicTo(cx + headR * 0.28f, headCy + headR * 0.68f, cx - headR * 0.28f, headCy + headR * 0.68f, cx - headR * 0.34f, headCy + headR * 0.24f)
                close()
            }
            drawPath(mouthPath, color = JunglePalette.MouthDark)
            drawOval(
                color = JunglePalette.TonguePink,
                topLeft = Offset(cx - headR * 0.18f, headCy + headR * 0.42f),
                size = Size(headR * 0.36f, headR * 0.18f)
            )
            drawPath(mouthPath, color = JunglePalette.OutlineDark, style = Stroke(width = outlineW * 0.85f, join = StrokeJoin.Round))

            // Left gripping paw on top of plaque
            drawGrippingPaw(Offset(cx - headR * 0.46f, plaqueTopOffset + headR * 0.14f), headR * 0.38f, outlineW)

            // Right hand giving thumbs up!
            drawThumbsUpHand(Offset(cx + headR * 1.18f, plaqueTopOffset - headR * 0.14f), headR * 0.42f, outlineW)

            // 3 yellow spark rays top-right
            drawYellowSparks(Offset(cx + headR * 1.56f, headCy - headR * 0.20f), headR * 0.46f)
        }

        MonkeyMood.SURPRISED -> {
            // Raised surprised eyebrows
            val browStroke = Stroke(width = outlineW * 0.9f, cap = StrokeCap.Round)
            drawArc(
                color = JunglePalette.OutlineDark,
                startAngle = 205f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(cx - headR * 0.56f, headCy - headR * 0.40f),
                size = Size(headR * 0.34f, headR * 0.22f),
                style = browStroke
            )
            drawArc(
                color = JunglePalette.OutlineDark,
                startAngle = 210f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(cx + headR * 0.22f, headCy - headR * 0.40f),
                size = Size(headR * 0.34f, headR * 0.22f),
                style = browStroke
            )
            // Wide glossy dark eyes
            val eyeR = headR * 0.16f
            listOf(-headR * 0.32f, headR * 0.32f).forEach { dx ->
                val eCenter = Offset(cx + dx, headCy - headR * 0.04f)
                drawCircle(color = Color(0xFF281004), radius = eyeR, center = eCenter)
                drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(eCenter.x - eyeR * 0.32f, eCenter.y - eyeR * 0.30f))
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = eyeR * 0.16f, center = Offset(eCenter.x + eyeR * 0.24f, eCenter.y + eyeR * 0.26f))
            }
            // Cute tiny nose dots
            drawCircle(color = JunglePalette.OutlineDark, radius = outlineW * 0.55f, center = Offset(cx - headR * 0.06f, headCy + headR * 0.16f))
            drawCircle(color = JunglePalette.OutlineDark, radius = outlineW * 0.55f, center = Offset(cx + headR * 0.06f, headCy + headR * 0.16f))
            // Surprised open O mouth
            drawOval(
                color = JunglePalette.MouthDark,
                topLeft = Offset(cx - headR * 0.17f, headCy + headR * 0.30f),
                size = Size(headR * 0.34f, headR * 0.36f)
            )
            drawOval(
                color = JunglePalette.TonguePink,
                topLeft = Offset(cx - headR * 0.11f, headCy + headR * 0.49f),
                size = Size(headR * 0.22f, headR * 0.13f)
            )
            drawOval(
                color = JunglePalette.OutlineDark,
                topLeft = Offset(cx - headR * 0.17f, headCy + headR * 0.30f),
                size = Size(headR * 0.34f, headR * 0.36f),
                style = Stroke(width = outlineW * 0.85f)
            )

            // Both paws gripping top edge of plaque
            drawGrippingPaw(Offset(cx - headR * 0.64f, plaqueTopOffset + headR * 0.12f), headR * 0.38f, outlineW)
            drawGrippingPaw(Offset(cx + headR * 0.64f, plaqueTopOffset + headR * 0.12f), headR * 0.38f, outlineW)

            // 3 yellow spark rays right side
            drawYellowSparks(Offset(cx + headR * 1.42f, headCy - headR * 0.10f), headR * 0.44f)
        }

        MonkeyMood.NONE -> Unit
    }
}

private fun DrawScope.drawGrippingPaw(center: Offset, pawW: Float, outlineW: Float) {
    val pawH = pawW * 0.72f
    val fingerW = pawW / 3f
    // Draw 3 rounded gripping toes resting over top edge
    for (i in 0..2) {
        val left = center.x - pawW * 0.5f + i * fingerW
        drawRoundRect(
            color = JunglePalette.SkinMid,
            topLeft = Offset(left, center.y - pawH * 0.5f),
            size = Size(fingerW * 1.04f, pawH),
            cornerRadius = CornerRadius(fingerW * 0.48f, fingerW * 0.48f)
        )
        drawRoundRect(
            color = JunglePalette.OutlineDark,
            topLeft = Offset(left, center.y - pawH * 0.5f),
            size = Size(fingerW * 1.04f, pawH),
            cornerRadius = CornerRadius(fingerW * 0.48f, fingerW * 0.48f),
            style = Stroke(width = outlineW * 0.82f)
        )
    }
}

private fun DrawScope.drawThumbsUpHand(center: Offset, handSize: Float, outlineW: Float) {
    // Arm stub
    drawRoundRect(
        color = JunglePalette.FurMid,
        topLeft = Offset(center.x - handSize * 0.68f, center.y + handSize * 0.05f),
        size = Size(handSize * 0.55f, handSize * 0.36f),
        cornerRadius = CornerRadius(handSize * 0.18f, handSize * 0.18f)
    )
    // Thumb pointing up
    rotate(degrees = -12f, pivot = Offset(center.x - handSize * 0.05f, center.y - handSize * 0.25f)) {
        drawRoundRect(
            color = JunglePalette.SkinLight,
            topLeft = Offset(center.x - handSize * 0.20f, center.y - handSize * 0.76f),
            size = Size(handSize * 0.32f, handSize * 0.62f),
            cornerRadius = CornerRadius(handSize * 0.16f, handSize * 0.16f)
        )
        drawRoundRect(
            color = JunglePalette.OutlineDark,
            topLeft = Offset(center.x - handSize * 0.20f, center.y - handSize * 0.76f),
            size = Size(handSize * 0.32f, handSize * 0.62f),
            cornerRadius = CornerRadius(handSize * 0.16f, handSize * 0.16f),
            style = Stroke(width = outlineW * 0.82f)
        )
    }
    // Fist palm
    drawRoundRect(
        color = JunglePalette.SkinMid,
        topLeft = Offset(center.x - handSize * 0.28f, center.y - handSize * 0.18f),
        size = Size(handSize * 0.72f, handSize * 0.66f),
        cornerRadius = CornerRadius(handSize * 0.26f, handSize * 0.26f)
    )
    drawRoundRect(
        color = JunglePalette.OutlineDark,
        topLeft = Offset(center.x - handSize * 0.28f, center.y - handSize * 0.18f),
        size = Size(handSize * 0.72f, handSize * 0.66f),
        cornerRadius = CornerRadius(handSize * 0.26f, handSize * 0.26f),
        style = Stroke(width = outlineW * 0.82f)
    )
}

private fun DrawScope.drawYellowSparks(origin: Offset, length: Float) {
    val angles = listOf(-46f, -12f, 20f)
    val lens = listOf(length * 0.76f, length * 1.0f, length * 0.72f)
    angles.forEachIndexed { idx, deg ->
        val rad = deg * (PI / 180.0)
        val start = Offset(
            origin.x + (length * 0.15f * cos(rad)).toFloat(),
            origin.y + (length * 0.15f * sin(rad)).toFloat()
        )
        val end = Offset(
            origin.x + (lens[idx] * cos(rad)).toFloat(),
            origin.y + (lens[idx] * sin(rad)).toFloat()
        )
        drawLine(
            color = JunglePalette.SparkOutline,
            start = start,
            end = end,
            strokeWidth = length * 0.24f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = JunglePalette.SparkYellow,
            start = start,
            end = end,
            strokeWidth = length * 0.17f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun JungleCloseButton(
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "closeScale"
    )

    Box(
        modifier = modifier
            .size(size.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = "Close",
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val r = this.size.minDimension * 0.46f
            val c = center
            // Shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.28f),
                radius = r,
                center = Offset(c.x, c.y + r * 0.12f)
            )
            // Outer red lip
            drawCircle(
                color = JungleButtonStyle.RED.border,
                radius = r,
                center = c
            )
            // Vivid glossy red gradient circle
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        JungleButtonStyle.RED.top,
                        JungleButtonStyle.RED.mid,
                        JungleButtonStyle.RED.bottom
                    ),
                    startY = c.y - r,
                    endY = c.y + r
                ),
                radius = r * 0.90f,
                center = c
            )
            // Glossy upper highlight oval
            drawOval(
                color = Color.White.copy(alpha = 0.34f),
                topLeft = Offset(c.x - r * 0.52f, c.y - r * 0.72f),
                size = Size(r * 1.04f, r * 0.44f)
            )
            // Bold white X with subtle dark drop shadow
            val xOff = r * 0.34f
            val strokeW = r * 0.26f
            val shadowOff = r * 0.06f
            drawLine(Color(0xFF7D0909).copy(alpha = 0.5f), Offset(c.x - xOff, c.y - xOff + shadowOff), Offset(c.x + xOff, c.y + xOff + shadowOff), strokeW, StrokeCap.Round)
            drawLine(Color(0xFF7D0909).copy(alpha = 0.5f), Offset(c.x + xOff, c.y - xOff + shadowOff), Offset(c.x - xOff, c.y + xOff + shadowOff), strokeW, StrokeCap.Round)
            drawLine(Color.White, Offset(c.x - xOff, c.y - xOff), Offset(c.x + xOff, c.y + xOff), strokeW, StrokeCap.Round)
            drawLine(Color.White, Offset(c.x + xOff, c.y - xOff), Offset(c.x - xOff, c.y + xOff), strokeW, StrokeCap.Round)
        }
    }
}

@Composable
internal fun JungleGlossyPillButton(
    style: JungleButtonStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "pillScale"
    )

    val faceHeight = height.coerceAtLeast(44.dp)
    Box(
        modifier = modifier
            .height(height.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(faceHeight),
            contentAlignment = Alignment.Center
        ) {
            JunglePillFace(if (enabled) style else JungleButtonStyle.DISABLED)
            Box(modifier = Modifier.fillMaxSize().padding(bottom = faceHeight * 0.07f),
                contentAlignment = Alignment.Center, content = content)
        }
    }
}

@Composable
internal fun JunglePillFace(style: JungleButtonStyle) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rad = h * 0.5f
        val borderW = (h * 0.055f).coerceAtLeast(2.2f)
        val lipOffset = h * 0.08f

        // Ground shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.24f),
            topLeft = Offset(0f, lipOffset * 0.9f),
            size = Size(w, h - lipOffset * 0.5f),
            cornerRadius = CornerRadius(rad, rad)
        )
        // Bottom 3D lip
        drawRoundRect(
            color = style.lip,
            topLeft = Offset(borderW * 0.5f, borderW * 0.5f),
            size = Size(w - borderW, h - borderW),
            cornerRadius = CornerRadius(rad, rad)
        )
        // Main glossy face
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(style.top, style.mid, style.bottom),
                startY = borderW * 0.5f,
                endY = h - lipOffset
            ),
            topLeft = Offset(borderW * 0.5f, borderW * 0.5f),
            size = Size(w - borderW, h - lipOffset - borderW * 0.2f),
            cornerRadius = CornerRadius(rad, rad)
        )
        // Bright specular gloss strip along upper edge
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.52f),
                    Color.White.copy(alpha = 0.12f)
                ),
                startY = h * 0.08f,
                endY = h * 0.42f
            ),
            topLeft = Offset(w * 0.08f, h * 0.08f),
            size = Size(w * 0.84f, h * 0.30f),
            cornerRadius = CornerRadius(rad * 0.6f, rad * 0.6f)
        )
        // Crisp dark border
        drawRoundRect(
            color = style.border,
            topLeft = Offset(borderW * 0.5f, borderW * 0.5f),
            size = Size(w - borderW, h - borderW),
            cornerRadius = CornerRadius(rad, rad),
            style = Stroke(width = borderW)
        )
    }
}

@Composable
internal fun JungleWatchAdButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
    fontSize: TextUnit = 20.sp,
    enabled: Boolean = true,
    label: String = "Watch Ad"
) {
    val buttonStyle = if (enabled) JungleButtonStyle.BLUE else JungleButtonStyle.DISABLED
    JungleGlossyPillButton(
        style = buttonStyle,
        onClick = onClick,
        height = height,
        enabled = enabled,
        modifier = modifier
    ) {
        OutlinedBalooText(
            text = label,
            fontSize = fontSize,
            fillColor = buttonStyle.textColor,
            outlineColor = buttonStyle.textOutline,
            outlineWidthDp = 2.dp
        )
    }
}

@Composable
internal fun JungleGlossyCircleButton(
    style: JungleButtonStyle,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 500f),
        label = "circleScale"
    )

    Box(
        modifier = modifier
            .size(size.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val r = this.size.minDimension * 0.47f
            val c = center
            val lip = r * 0.14f
            val borderW = (r * 0.095f).coerceAtLeast(2.2f)

            // Shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.25f),
                radius = r,
                center = Offset(c.x, c.y + lip * 0.9f)
            )
            // Lower lip
            drawCircle(
                color = style.lip,
                radius = r,
                center = c
            )
            // Main face gradient
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(style.top, style.mid, style.bottom),
                    startY = c.y - r,
                    endY = c.y + r - lip
                ),
                radius = r * 0.92f,
                center = Offset(c.x, c.y - lip * 0.30f)
            )
            // Glossy upper specular lobe
            drawOval(
                color = Color.White.copy(alpha = 0.42f),
                topLeft = Offset(c.x - r * 0.52f, c.y - r * 0.78f),
                size = Size(r * 1.04f, r * 0.42f)
            )
            // Crisp outer border
            drawCircle(
                color = style.border,
                radius = r,
                center = c,
                style = Stroke(width = borderW)
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .padding(bottom = size * 0.06f),
            contentAlignment = Alignment.Center,
            content = icon
        )
    }
}

@Composable
internal fun JungleToggleSwitch(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    width: Dp = 64.dp,
    height: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val trackTop by animateColorAsState(
        targetValue = if (checked) Color(0xFF66DC1E) else Color(0xFFABA59B),
        animationSpec = tween(180),
        label = "switchTop"
    )
    val trackBottom by animateColorAsState(
        targetValue = if (checked) Color(0xFF289600) else Color(0xFF7D776D),
        animationSpec = tween(180),
        label = "switchBottom"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF176100) else Color(0xFF4D4840),
        animationSpec = tween(180),
        label = "switchBorder"
    )
    val thumbSize = height - 6.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) width - thumbSize - 4.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "thumbOffset"
    )

    Box(
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(percent = 50))
            .background(Brush.verticalGradient(listOf(trackTop, trackBottom)))
            .border(width = 2.dp, color = borderColor, shape = RoundedCornerShape(percent = 50))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCheckedChange
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .shadow(2.dp, CircleShape)
                .background(
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE7F0E4))),
                    shape = CircleShape
                )
                .border(1.5.dp, Color(0xFF2A5E18).copy(alpha = if (checked) 0.55f else 0.25f), CircleShape)
        )
    }
}

@Composable
internal fun JungleStarShape(
    filled: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.52f
        val outerR = w * 0.45f
        val innerR = w * 0.21f
        val starPath = buildStarPath(cx, cy, outerR, innerR)

        if (filled) {
            // Soft outer warm glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(JunglePalette.StarGlow, Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.58f
                ),
                radius = w * 0.58f,
                center = Offset(cx, cy)
            )
            // 3D golden fill
            drawPath(
                path = starPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        JunglePalette.StarGoldTop,
                        JunglePalette.StarGoldMid,
                        JunglePalette.StarGoldBottom
                    ),
                    startY = cy - outerR,
                    endY = cy + outerR
                )
            )
            // Bright glossy highlight patch top-left
            drawOval(
                color = Color.White.copy(alpha = 0.50f),
                topLeft = Offset(cx - outerR * 0.26f, cy - outerR * 0.62f),
                size = Size(outerR * 0.34f, outerR * 0.18f)
            )
            // Warm thick golden-brown outline
            drawPath(
                path = starPath,
                color = JunglePalette.StarStroke,
                style = Stroke(width = w * 0.055f, join = StrokeJoin.Round)
            )
        } else {
            drawPath(path = starPath, color = JunglePalette.StarEmptyFill)
            drawPath(
                path = starPath,
                color = JunglePalette.StarEmptyStroke,
                style = Stroke(width = w * 0.045f, join = StrokeJoin.Round)
            )
        }
    }
}

private fun buildStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float): Path {
    return Path().apply {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (-90.0 + i * 36.0) * (PI / 180.0)
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

@Composable
internal fun JungleHomeIcon(
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val roof = Path().apply {
            moveTo(w * 0.10f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.90f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.48f)
            lineTo(w * 0.78f, h * 0.86f)
            lineTo(w * 0.58f, h * 0.86f)
            lineTo(w * 0.58f, h * 0.62f)
            lineTo(w * 0.42f, h * 0.62f)
            lineTo(w * 0.42f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.48f)
            close()
        }
        drawPath(roof, color = color)
        drawPath(roof, color = color, style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
    }
}

@Composable
internal fun JungleShareIcon(
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.135f
        val left = Offset(w * 0.24f, h * 0.50f)
        val topRight = Offset(w * 0.74f, h * 0.22f)
        val bottomRight = Offset(w * 0.74f, h * 0.78f)
        val stroke = w * 0.095f
        drawLine(color = color, start = left, end = topRight, strokeWidth = stroke)
        drawLine(color = color, start = left, end = bottomRight, strokeWidth = stroke)
        drawCircle(color = color, radius = r, center = left)
        drawCircle(color = color, radius = r, center = topRight)
        drawCircle(color = color, radius = r, center = bottomRight)
    }
}

@Composable
internal fun JunglePlayIcon(
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tri = Path().apply {
            moveTo(w * 0.22f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.50f)
            lineTo(w * 0.22f, h * 0.86f)
            close()
        }
        drawPath(tri, color = color)
        drawPath(tri, color = color, style = Stroke(width = w * 0.10f, join = StrokeJoin.Round))
    }
}

@Composable
internal fun JungleRetryIcon(
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val strokeW = w * 0.18f
        drawArc(
            color = color,
            startAngle = -35f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(w * 0.18f, w * 0.18f),
            size = Size(w * 0.64f, w * 0.64f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        val arrow = Path().apply {
            moveTo(w * 0.68f, w * 0.04f)
            lineTo(w * 0.94f, w * 0.36f)
            lineTo(w * 0.58f, w * 0.38f)
            close()
        }
        drawPath(arrow, color = color)
        drawPath(arrow, color = color, style = Stroke(width = w * 0.05f, join = StrokeJoin.Round))
    }
}

@Composable
internal fun JungleMusicNoteIcon(
    color: Color = JunglePalette.TextDark,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Left & right note heads
        drawOval(
            color = color,
            topLeft = Offset(w * 0.08f, h * 0.66f),
            size = Size(w * 0.30f, h * 0.24f)
        )
        drawOval(
            color = color,
            topLeft = Offset(w * 0.58f, h * 0.56f),
            size = Size(w * 0.30f, h * 0.24f)
        )
        // Stems
        val stemW = w * 0.10f
        drawLine(color, Offset(w * 0.33f, h * 0.74f), Offset(w * 0.33f, h * 0.20f), stemW, StrokeCap.Round)
        drawLine(color, Offset(w * 0.83f, h * 0.64f), Offset(w * 0.83f, h * 0.10f), stemW, StrokeCap.Round)
        // Top connecting beam
        val beam = Path().apply {
            moveTo(w * 0.30f, h * 0.18f)
            lineTo(w * 0.86f, h * 0.06f)
            lineTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.30f, h * 0.34f)
            close()
        }
        drawPath(beam, color = color)
    }
}

@Composable
internal fun JungleSpeakerIcon(
    color: Color = JunglePalette.TextDark,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val speaker = Path().apply {
            moveTo(w * 0.08f, h * 0.36f)
            lineTo(w * 0.28f, h * 0.36f)
            lineTo(w * 0.52f, h * 0.16f)
            lineTo(w * 0.52f, h * 0.84f)
            lineTo(w * 0.28f, h * 0.64f)
            lineTo(w * 0.08f, h * 0.64f)
            close()
        }
        drawPath(speaker, color = color)
        drawPath(speaker, color = color, style = Stroke(width = w * 0.05f, join = StrokeJoin.Round))
        // Sound waves
        val waveStroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        drawArc(
            color = color,
            startAngle = -50f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w * 0.44f, h * 0.30f),
            size = Size(w * 0.28f, h * 0.40f),
            style = waveStroke
        )
        drawArc(
            color = color,
            startAngle = -52f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = Offset(w * 0.44f, h * 0.14f),
            size = Size(w * 0.48f, h * 0.72f),
            style = waveStroke
        )
    }
}

@Composable
internal fun JungleBananaIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Back banana
        val b1 = Path().apply {
            moveTo(w * 0.30f, h * 0.16f)
            cubicTo(w * 0.20f, h * 0.48f, w * 0.42f, h * 0.82f, w * 0.86f, h * 0.78f)
            cubicTo(w * 0.62f, h * 0.90f, w * 0.18f, h * 0.76f, w * 0.18f, h * 0.32f)
            close()
        }
        drawPath(b1, color = Color(0xFFF5B800))
        drawPath(b1, color = JunglePalette.OutlineDark, style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
        // Front banana
        val b2 = Path().apply {
            moveTo(w * 0.34f, h * 0.18f)
            cubicTo(w * 0.28f, h * 0.48f, w * 0.56f, h * 0.68f, w * 0.90f, h * 0.62f)
            cubicTo(w * 0.84f, h * 0.84f, w * 0.32f, h * 0.82f, w * 0.20f, h * 0.42f)
            close()
        }
        drawPath(
            b2,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFEE4A), Color(0xFFFFCA08)),
                start = Offset(w * 0.20f, h * 0.20f),
                end = Offset(w * 0.90f, h * 0.75f)
            )
        )
        drawPath(b2, color = JunglePalette.OutlineDark, style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
        // Stem
        drawRoundRect(
            color = Color(0xFF7B4817),
            topLeft = Offset(w * 0.24f, h * 0.08f),
            size = Size(w * 0.16f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
    }
}

@Composable
internal fun JungleTokenIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val cx = w * 0.5f
        val cy = w * 0.5f
        val outerR = w * 0.44f
        val innerR = w * 0.35f
        val lobes = 10
        val badgePath = Path().apply {
            for (i in 0 until lobes * 2) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = (i * 18.0 - 90.0) * (PI / 180.0)
                val x = cx + (r * cos(a)).toFloat()
                val y = cy + (r * sin(a)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(
            badgePath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE1963E), Color(0xFFA65B1C))
            )
        )
        drawPath(
            badgePath,
            color = JunglePalette.OutlineDark,
            style = Stroke(width = w * 0.06f, join = StrokeJoin.Round)
        )
        // Bright green center gem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFB5FF4D), Color(0xFF42BD15), Color(0xFF1F7A09)),
                center = Offset(cx - w * 0.05f, cy - w * 0.06f),
                radius = w * 0.24f
            ),
            radius = w * 0.19f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF1D5E08),
            radius = w * 0.19f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.045f)
        )
    }
}

@Preview(name = "Jungle Dialog Card", device = "spec:width=360dp,height=800dp,dpi=420")
@Composable
private fun JungleDialogCardPreview() {
    MonkeyPopTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF8ACB58))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            JungleDialogCard(
                title = "Level Complete!",
                cardWidth = 312.dp,
                contentTopPadding = 54.dp,
                contentBottomPadding = 26.dp,
                contentHorizontalPadding = 28.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Great job!",
                        fontFamily = BalooFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = JunglePalette.TextDark,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    JungleGlossyPillButton(
                        style = JungleButtonStyle.GREEN,
                        onClick = {},
                        height = 54.dp,
                        modifier = Modifier.fillMaxWidth(0.72f)
                    ) {
                        OutlinedBalooText(
                            text = "Next",
                            fontSize = 23.sp,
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
