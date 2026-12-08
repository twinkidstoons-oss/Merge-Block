package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.styleForBlockValue

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun Block3D(
    value: Long,
    modifier: Modifier = Modifier,
    mergeGeneration: Int = 0,
    isSelectedForSwap: Boolean = false,
    isMergeMatchHint: Boolean = false,
    isDimmed: Boolean = false,
    cornerRadius: Dp = 10.dp,
    lipFraction: Float = 0.11f,
    onClick: (() -> Unit)? = null
) {
    val style = remember(value) { styleForBlockValue(value) }
    val scaleXAnim = remember { Animatable(1f) }
    val scaleYAnim = remember { Animatable(1f) }

    // Entry squash-and-stretch (atomic snap then parallel restore so scale never gets stuck)
    LaunchedEffect(Unit) {
        if (mergeGeneration == 0) {
            scaleXAnim.snapTo(1.06f)
            scaleYAnim.snapTo(0.92f)
            coroutineScope {
                launch {
                    scaleXAnim.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 260f))
                }
                launch {
                    scaleYAnim.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 260f))
                }
            }
        }
    }

    // Merge pop squash-and-stretch (atomic snap then parallel restore)
    LaunchedEffect(mergeGeneration) {
        if (mergeGeneration > 0) {
            scaleXAnim.snapTo(1.18f)
            scaleYAnim.snapTo(0.84f)
            coroutineScope {
                launch {
                    scaleXAnim.animateTo(1f, spring(dampingRatio = 0.54f, stiffness = 200f))
                }
                launch {
                    scaleYAnim.animateTo(1f, spring(dampingRatio = 0.54f, stiffness = 200f))
                }
            }
        }
    }

    val infinitePulse = rememberInfiniteTransition(label = "block_pulse")
    val pulseAlpha by infinitePulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                scaleX = scaleXAnim.value
                scaleY = scaleYAnim.value
                alpha = if (isDimmed) 0.55f else 1f
            }
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        val tileMinDim = minOf(maxWidth, maxHeight)
        val lipOffsetDp = (maxHeight * lipFraction).coerceIn(3.dp, 8.dp)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val radiusPx = cornerRadius.toPx().coerceAtMost(minDim * 0.24f)
            val lipPx = (size.height * lipFraction).coerceIn(minDim * 0.06f, minDim * 0.14f)
            val faceHeight = (size.height - lipPx).coerceAtLeast(1f)
            val strokeThin = (minDim * 0.022f).coerceAtLeast(1.dp.toPx())

            // High-tier milestone aura glow (512+)
            if (value >= 512L) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(style.faceTop.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = minDim * 0.72f
                    ),
                    topLeft = Offset(-minDim * 0.08f, -minDim * 0.08f),
                    size = Size(size.width + minDim * 0.16f, size.height + minDim * 0.16f),
                    cornerRadius = CornerRadius(radiusPx * 1.2f, radiusPx * 1.2f)
                )
            }

            // Multi-pass ambient + contact shadow for grounded 3D separation
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.26f),
                topLeft = Offset(0f, lipPx * 0.70f),
                size = Size(size.width, size.height + lipPx * 0.20f),
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.42f),
                topLeft = Offset(0f, lipPx * 0.40f),
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )

            // 3D extruded bottom lip with subtle side shading for true perspective depth
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        style.lipColor.copy(alpha = 0.92f),
                        style.lipColor,
                        style.lipColor.copy(alpha = 0.85f)
                    )
                ),
                topLeft = Offset(0f, lipPx),
                size = Size(size.width, faceHeight),
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
            // Subtle darker bottom lip base
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.26f)),
                    startY = faceHeight,
                    endY = size.height
                ),
                topLeft = Offset(0f, lipPx),
                size = Size(size.width, faceHeight),
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )

            // Main glossy 3D top face
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(style.faceTop, style.faceBottom),
                    start = Offset(size.width * 0.15f, 0f),
                    end = Offset(size.width * 0.85f, faceHeight)
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, faceHeight),
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )

            // Upper glass specular sheen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        style.highlight.copy(alpha = 0.40f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = faceHeight * 0.46f
                ),
                topLeft = Offset(strokeThin, strokeThin * 0.7f),
                size = Size((size.width - strokeThin * 2f).coerceAtLeast(1f), faceHeight * 0.46f),
                cornerRadius = CornerRadius((radiusPx - strokeThin).coerceAtLeast(2f), (radiusPx - strokeThin).coerceAtLeast(2f))
            )

            // Crisp top-left acrylic specular pill reflection
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.48f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                topLeft = Offset(size.width * 0.14f, faceHeight * 0.09f),
                size = Size(size.width * 0.44f, (faceHeight * 0.075f).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(minDim * 0.05f, minDim * 0.05f)
            )

            // Lower rim catch-light separating face from extruded 3D lip
            drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = Offset(radiusPx * 0.7f, faceHeight - strokeThin * 0.5f),
                end = Offset(size.width - radiusPx * 0.7f, faceHeight - strokeThin * 0.5f),
                strokeWidth = strokeThin * 0.8f
            )

            // Crisp outer bevel border
            drawRoundRect(
                color = style.highlight.copy(alpha = 0.36f),
                topLeft = Offset(strokeThin * 0.5f, strokeThin * 0.5f),
                size = Size((size.width - strokeThin).coerceAtLeast(1f), (faceHeight - strokeThin).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = strokeThin)
            )

            if (isSelectedForSwap) {
                drawRoundRect(
                    color = AccentGold.copy(alpha = pulseAlpha),
                    topLeft = Offset(-strokeThin, -strokeThin),
                    size = Size(size.width + strokeThin * 2f, faceHeight + strokeThin * 2f),
                    cornerRadius = CornerRadius(radiusPx + strokeThin, radiusPx + strokeThin),
                    style = Stroke(
                        width = strokeThin * 2.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(minDim * 0.16f, minDim * 0.10f), 0f)
                    )
                )
            } else if (isMergeMatchHint) {
                drawRoundRect(
                    color = AccentCyan.copy(alpha = pulseAlpha * 0.90f),
                    topLeft = Offset.Zero,
                    size = Size(size.width, faceHeight),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = strokeThin * 2.0f)
                )
            }
        }

        // Scale typography smoothly to fit 1 to 5+ digit numbers cleanly inside the 3D face
        val text = value.toString()
        val fontSizeSp = when (text.length) {
            1 -> (tileMinDim.value * 0.44f)
            2 -> (tileMinDim.value * 0.39f)
            3 -> (tileMinDim.value * 0.31f)
            4 -> (tileMinDim.value * 0.25f)
            else -> (tileMinDim.value * 0.21f)
        }.coerceIn(11f, 30f).sp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = lipOffsetDp, start = 3.dp, end = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                maxLines = 1,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSizeSp,
                    color = style.textColor,
                    fontFeatureSettings = "tnum",
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.35f),
                        offset = Offset(0f, 3f),
                        blurRadius = 4f
                    )
                ),
                modifier = Modifier.offset(y = (-0.5).dp)
            )
        }
    }
}
