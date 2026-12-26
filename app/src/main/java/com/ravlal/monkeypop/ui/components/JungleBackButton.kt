package com.ravlal.monkeypop.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ravlal.monkeypop.ui.theme.MonkeyPopTheme
import kotlinx.coroutines.launch

/**
 * Shared animated jungle-themed Back button for Level Map and Gameplay screens.
 * Uses carved wood, golden gloss, leaf accents, entrance + press-bounce animations,
 * reduced-motion respect, light/dark theme contrast, and tap debouncing.
 */
@Composable
fun JungleBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = MonkeyPopTheme.dimens.button.round,
    contentDescription: String = "Back",
    enabled: Boolean = true,
    debounceMs: Long = 450L,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val reduceMotion = LocalReduceMotionEnabled.current
    val isPreview = LocalInspectionMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var lastClickMs by remember { mutableLongStateOf(0L) }

    val enterScale = remember { Animatable(if (isPreview || reduceMotion) 1f else 0.65f) }
    val enterAlpha = remember { Animatable(if (isPreview || reduceMotion) 1f else 0f) }
    val enterShiftX = remember { Animatable(if (isPreview || reduceMotion) 0f else -14f) }

    LaunchedEffect(reduceMotion, isPreview) {
        if (isPreview || reduceMotion) {
            enterScale.snapTo(1f)
            enterAlpha.snapTo(1f)
            enterShiftX.snapTo(0f)
        } else {
            launch {
                enterAlpha.animateTo(1f, animationSpec = tween(durationMillis = 180))
            }
            launch {
                enterShiftX.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                enterScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.86f else 1f,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = 60)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessHigh
            )
        },
        label = "jungleBackPressScale"
    )
    val arrowNudge by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) -0.045f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "jungleBackArrowNudge"
    )

    val touchSize = size.coerceAtLeast(48.dp)

    Box(
        modifier = modifier
            .size(touchSize)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null
            ) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastClickMs >= debounceMs) {
                    lastClickMs = now
                    onClick()
                }
            }
            .graphicsLayer {
                scaleX = enterScale.value * pressScale
                scaleY = enterScale.value * pressScale
                alpha = (if (enabled) enterAlpha.value else enterAlpha.value * 0.55f)
                translationX = enterShiftX.value.dp.toPx()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawJungleBackMedallion(
                size = this.size,
                arrowNudgeFraction = arrowNudge,
                darkTheme = darkTheme
            )
        }
    }
}

private fun DrawScope.drawJungleBackMedallion(
    size: Size,
    arrowNudgeFraction: Float,
    darkTheme: Boolean
) {
    val minDim = minOf(size.width, size.height)
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val outerR = minDim * 0.44f
    val innerR = outerR * 0.80f

    val shadowColor = if (darkTheme) Color.Black.copy(alpha = 0.52f) else Color.Black.copy(alpha = 0.34f)
    val woodTop = if (darkTheme) Color(0xFFB86E28) else Color(0xFFE08C34)
    val woodMid = if (darkTheme) Color(0xFF7D4311) else Color(0xFFA85A18)
    val woodBottom = if (darkTheme) Color(0xFF472006) else Color(0xFF6B3209)
    val outline = Color(0xFF2D1203)
    val goldTop = if (darkTheme) Color(0xFFFFD863) else Color(0xFFFFEA8A)
    val goldMid = if (darkTheme) Color(0xFFF29E1D) else Color(0xFFFFB92E)
    val goldBottom = if (darkTheme) Color(0xFFB66008) else Color(0xFFD9790B)
    val leafDark = Color(0xFF1F7A14)
    val leafBright = Color(0xFF55CC24)

    // Soft drop shadow beneath medallion
    drawCircle(
        color = shadowColor,
        radius = outerR * 1.02f,
        center = Offset(cx, cy + minDim * 0.06f)
    )

    // Tiny decorative leaf pair tucked behind top-left wood rim
    drawCornerLeaf(
        pivot = Offset(cx - outerR * 0.58f, cy - outerR * 0.58f),
        length = outerR * 0.52f,
        width = outerR * 0.25f,
        angleDeg = -132f,
        fill = leafBright,
        stroke = leafDark
    )
    drawCornerLeaf(
        pivot = Offset(cx - outerR * 0.32f, cy - outerR * 0.78f),
        length = outerR * 0.42f,
        width = outerR * 0.20f,
        angleDeg = -96f,
        fill = leafBright,
        stroke = leafDark
    )

    // Outer carved wooden rim + lower 3D lip
    drawCircle(
        color = woodBottom,
        radius = outerR,
        center = Offset(cx, cy + minDim * 0.035f)
    )
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(woodTop, woodMid, woodBottom),
            startY = cy - outerR,
            endY = cy + outerR
        ),
        radius = outerR,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = outline,
        radius = outerR,
        center = Offset(cx, cy),
        style = Stroke(width = minDim * 0.032f)
    )

    // Inner glossy golden button face
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(goldTop, goldMid, goldBottom),
            startY = cy - innerR,
            endY = cy + innerR
        ),
        radius = innerR,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color(0xFF7B3B05),
        radius = innerR,
        center = Offset(cx, cy),
        style = Stroke(width = minDim * 0.022f)
    )

    // Subtle upper specular gloss arc
    drawArc(
        color = Color.White.copy(alpha = 0.55f),
        startAngle = 212f,
        sweepAngle = 116f,
        useCenter = false,
        topLeft = Offset(cx - innerR * 0.78f, cy - innerR * 0.80f),
        size = Size(innerR * 1.56f, innerR * 0.96f),
        style = Stroke(width = minDim * 0.048f, cap = StrokeCap.Round)
    )

    // Bold left-pointing arrow with espresso outline + crisp cream fill
    val shift = minDim * arrowNudgeFraction
    val tipX = cx - innerR * 0.44f + shift
    val wingX = cx - innerR * 0.02f + shift
    val tailX = cx + innerR * 0.44f + shift
    val halfWingY = innerR * 0.36f
    val shaftY = innerR * 0.145f

    val arrow = Path().apply {
        moveTo(tipX, cy)
        lineTo(wingX, cy - halfWingY)
        lineTo(wingX, cy - shaftY)
        lineTo(tailX, cy - shaftY)
        lineTo(tailX, cy + shaftY)
        lineTo(wingX, cy + shaftY)
        lineTo(wingX, cy + halfWingY)
        close()
    }
    drawPath(
        path = arrow,
        color = outline,
        style = Stroke(
            width = minDim * 0.088f,
            join = StrokeJoin.Round,
            cap = StrokeCap.Round
        )
    )
    drawPath(
        path = arrow,
        color = Color(0xFFFFFBE8)
    )
}

private fun DrawScope.drawCornerLeaf(
    pivot: Offset,
    length: Float,
    width: Float,
    angleDeg: Float,
    fill: Color,
    stroke: Color
) {
    rotate(degrees = angleDeg, pivot = pivot) {
        val path = Path().apply {
            moveTo(pivot.x, pivot.y)
            quadraticTo(
                pivot.x + length * 0.45f,
                pivot.y - width,
                pivot.x + length,
                pivot.y
            )
            quadraticTo(
                pivot.x + length * 0.45f,
                pivot.y + width,
                pivot.x,
                pivot.y
            )
            close()
        }
        drawPath(path = path, color = fill)
        drawPath(
            path = path,
            color = stroke,
            style = Stroke(width = (length * 0.11f).coerceAtLeast(1.5f), join = StrokeJoin.Round)
        )
    }
}

@Preview(name = "Jungle Back Button Light & Dark")
@Composable
private fun JungleBackButtonPreview() {
    MonkeyPopTheme {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            JungleBackButton(onClick = {}, size = 50.dp, darkTheme = false)
            JungleBackButton(onClick = {}, size = 50.dp, darkTheme = true)
        }
    }
}
