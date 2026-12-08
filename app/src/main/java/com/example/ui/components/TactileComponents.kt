package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDeep
import com.example.ui.theme.AccentTealOn
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SurfaceHudPill
import com.example.ui.theme.SurfaceLaneBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.styleForBlockValue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TactileButton3D(
    label: String,
    topColor: Color,
    bottomColor: Color,
    lipColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) 3.5.dp else 0.dp,
        animationSpec = tween(75),
        label = "button_press"
    )

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = 14.dp.toPx()
            val lipPx = 5.dp.toPx()
            val faceH = size.height - lipPx

            // Extruded 3D base lip
            drawRoundRect(
                color = if (enabled) lipColor else Color(0xFF282B3E),
                topLeft = Offset(0f, lipPx),
                size = Size(size.width, faceH),
                cornerRadius = CornerRadius(radius, radius)
            )

            // Movable top face
            val yOff = pressOffset.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (enabled) listOf(topColor, bottomColor) else listOf(Color(0xFF474C6B), Color(0xFF3A3F5B)),
                    startY = yOff,
                    endY = yOff + faceH
                ),
                topLeft = Offset(0f, yOff),
                size = Size(size.width, faceH),
                cornerRadius = CornerRadius(radius, radius)
            )

            // Specular rim
            drawRoundRect(
                color = Color.White.copy(alpha = 0.30f),
                topLeft = Offset(1.dp.toPx(), yOff + 1.dp.toPx()),
                size = Size(size.width - 2.dp.toPx(), faceH - 2.dp.toPx()),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 5.dp)
                .offset(y = pressOffset),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                letterSpacing = 0.8.sp,
                color = Color.White
            )
        }
    }
}

@Composable
fun HexCoinIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = this.size.minDimension * 0.48f
        val innerR = outerR * 0.66f

        fun hexPath(r: Float, yShift: Float = 0f): Path {
            val path = Path()
            for (i in 0 until 6) {
                val angle = (PI / 3.0 * i - PI / 2.0)
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + yShift + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            return path
        }

        // 3D depth rim
        drawPath(
            path = hexPath(outerR, yShift = this.size.minDimension * 0.08f),
            color = Color(0xFF9A5000)
        )
        // Outer golden bevel
        drawPath(
            path = hexPath(outerR),
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFEA70), AccentGold, AccentGoldDeep),
                start = Offset(0f, 0f),
                end = Offset(this.size.width, this.size.height)
            )
        )
        // Inner embossed facet
        drawPath(
            path = hexPath(innerR),
            brush = Brush.linearGradient(
                colors = listOf(AccentGoldDeep, Color(0xFFFFDF5D)),
                start = Offset(0f, 0f),
                end = Offset(this.size.width, this.size.height)
            )
        )
    }
}

@Composable
fun CoinCounterPill(
    coins: Int,
    pulseTick: Int,
    onAddCoinsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0) {
            scale.snapTo(1.22f)
            scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
    }

    val addDesc = stringResource(R.string.cd_add_coins)
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .then(
                if (onAddCoinsClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onAddCoinsClick)
                        .semantics { contentDescription = addDesc }
                } else {
                    Modifier.clip(RoundedCornerShape(14.dp))
                }
            )
            .background(SurfaceHudPill.copy(alpha = 0.88f))
            .border(1.dp, SurfaceLaneBorder, RoundedCornerShape(14.dp))
            .padding(start = 9.dp, end = if (onAddCoinsClick != null) 5.dp else 9.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        HexCoinIcon(size = 19.dp)
        Text(
            text = coins.toString(),
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = TextPrimary,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
        )
        if (onAddCoinsClick != null) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF34D399), AccentTealOn)
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    .testTag("add_coins_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

enum class ToolIconKind { HAMMER, SWAP, UNDO }

@Composable
fun DailyRewardHudButton(
    availableToday: Boolean,
    cooldownSec: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "daily_reward_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (availableToday) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "daily_reward_scale"
    )
    val dotScale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "daily_dot_scale"
    )

    Box(
        modifier = modifier.size(width = 50.dp, height = 46.dp),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("daily_rewards_button")
                .size(44.dp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (availableToday) AccentGold.copy(alpha = 0.16f) else SurfaceHudPill
                )
                .border(
                    width = if (availableToday) 1.5.dp else 1.dp,
                    color = if (availableToday) AccentGold.copy(alpha = 0.82f) else SurfaceLaneBorder,
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            Icon(
                imageVector = Icons.Rounded.CardGiftcard,
                contentDescription = stringResource(R.string.cd_daily_rewards),
                tint = if (availableToday) AccentGold else TextMuted,
                modifier = Modifier.size(22.dp)
            )
        }
        if (availableToday) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-1).dp, y = 1.dp)
                    .size(10.dp)
                    .graphicsLayer {
                        scaleX = dotScale
                        scaleY = dotScale
                    }
                    .clip(CircleShape)
                    .background(AccentGold)
                    .border(1.2.dp, Color.White, CircleShape)
            )
        } else if (cooldownSec > 0) {
            val hrs = cooldownSec / 3600
            val mins = (cooldownSec % 3600) / 60
            val secs = cooldownSec % 60
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(SurfaceHudPill.copy(alpha = 0.98f))
                    .border(0.8.dp, AccentGold.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
                    .testTag("daily_reward_hud_timer")
            ) {
                Text(
                    text = stringResource(R.string.daily_reward_countdown_hms, hrs, mins, secs),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    color = AccentGold,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
fun PowerUpToolButton(
    kind: ToolIconKind,
    cost: Int,
    affordable: Boolean,
    showAdBadge: Boolean,
    freeCount: Int,
    isInfinityActive: Boolean = false,
    isActive: Boolean,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.90f
            isActive -> 1.08f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "tool_scale"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (isInfinityActive || affordable || showAdBadge || freeCount > 0 || isActive) 1f else 0.52f
            }
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .semantics { contentDescription = contentDesc }
            .padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(46.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        when {
                            isActive -> AccentCyan.copy(alpha = 0.24f)
                            isInfinityActive -> AccentCyan.copy(alpha = 0.16f)
                            freeCount > 0 -> AccentTealOn.copy(alpha = 0.20f)
                            else -> SurfaceHudPill
                        }
                    )
                    .border(
                        width = if (isActive || isInfinityActive || freeCount > 0) 1.8.dp else 1.dp,
                        color = when {
                            isActive -> AccentCyan
                            isInfinityActive -> AccentCyan.copy(alpha = 0.85f)
                            freeCount > 0 -> AccentTealOn
                            else -> SurfaceLaneBorder
                        },
                        shape = RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                when (kind) {
                    ToolIconKind.HAMMER -> HammerArtwork(Modifier.size(30.dp))
                    ToolIconKind.SWAP -> SwapArtwork(Modifier.size(30.dp))
                    ToolIconKind.UNDO -> UndoArtwork(Modifier.size(30.dp))
                }
            }

            if (isInfinityActive && !isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF38E2FF), Color(0xFF0284C7))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.infinity_symbol),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = Color.White
                    )
                }
            } else if (showAdBadge && !isActive && freeCount == 0) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF34D399), Color(0xFF059669))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(9.dp)
                    )
                    Text(
                        text = stringResource(R.string.ad_badge),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        color = Color.White
                    )
                }
            } else if (freeCount > 0 && !isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AccentTealOn)
                        .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = freeCount.toString(),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        color = Color.White
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            when {
                isInfinityActive -> {
                    Text(
                        text = "${stringResource(R.string.infinity_symbol)} ${stringResource(R.string.free_badge)}",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = AccentCyan
                    )
                }
                freeCount > 0 -> {
                    Text(
                        text = stringResource(R.string.free_badge),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color(0xFF34D399)
                    )
                }
                showAdBadge -> {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.ad_badge),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color(0xFF34D399)
                    )
                }
                else -> {
                    HexCoinIcon(size = 11.dp)
                    Text(
                        text = cost.toString(),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (affordable) AccentGold else TextMuted
                    )
                }
            }
        }
    }
}

@Composable
fun HammerArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -32f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            // Wooden handle
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFF59E0B), Color(0xFFB45309))
                ),
                topLeft = Offset(w * 0.43f, h * 0.42f),
                size = Size(w * 0.14f, h * 0.48f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // Purple-orange 3D mallet head
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFA855F7), Color(0xFF6B21A8))
                ),
                topLeft = Offset(w * 0.18f, h * 0.16f),
                size = Size(w * 0.64f, h * 0.30f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            // Gold strike cap
            drawRoundRect(
                color = Color(0xFFFBBF24),
                topLeft = Offset(w * 0.15f, h * 0.18f),
                size = Size(w * 0.13f, h * 0.26f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFFBBF24),
                topLeft = Offset(w * 0.72f, h * 0.18f),
                size = Size(w * 0.13f, h * 0.26f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
    }
}

@Composable
fun SwapArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Back orange block
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFA726), Color(0xFFEA6C00))),
            topLeft = Offset(w * 0.42f, h * 0.38f),
            size = Size(w * 0.44f, h * 0.44f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        // Front red-coral block
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFE11D48))),
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.44f, h * 0.44f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        // Curved swap arrows
        val arrowPath = Path().apply {
            moveTo(w * 0.64f, h * 0.20f)
            cubicTo(w * 0.78f, h * 0.18f, w * 0.84f, h * 0.26f, w * 0.84f, h * 0.34f)
        }
        drawPath(
            path = arrowPath,
            color = Color.White,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        val arrowBack = Path().apply {
            moveTo(w * 0.36f, h * 0.80f)
            cubicTo(w * 0.22f, h * 0.82f, w * 0.16f, h * 0.74f, w * 0.16f, h * 0.66f)
        }
        drawPath(
            path = arrowBack,
            color = Color.White,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun UndoArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Cyan mini block
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB))),
            topLeft = Offset(w * 0.18f, h * 0.22f),
            size = Size(w * 0.64f, h * 0.60f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        // Curved undo arrow
        val path = Path().apply {
            moveTo(w * 0.34f, h * 0.46f)
            lineTo(w * 0.60f, h * 0.46f)
            cubicTo(w * 0.72f, h * 0.46f, w * 0.72f, h * 0.66f, w * 0.56f, h * 0.66f)
            lineTo(w * 0.42f, h * 0.66f)
        }
        drawPath(
            path = path,
            color = Color.White,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Arrow head
        val head = Path().apply {
            moveTo(w * 0.40f, h * 0.36f)
            lineTo(w * 0.29f, h * 0.46f)
            lineTo(w * 0.40f, h * 0.56f)
        }
        drawPath(
            path = head,
            color = Color.White,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun MergeSplashBurst(
    value: Long,
    centerX: Float,
    centerY: Float,
    cellSize: Float,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val style = remember(value) { styleForBlockValue(value) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 660, easing = FastOutSlowInEasing)
        )
    }

    val dropletAngles = remember {
        listOf(0f, 34f, 72f, 110f, 148f, 184f, 222f, 258f, 294f, 328f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        val alpha = (1f - p).coerceIn(0f, 1f)

        // Bright core flash
        if (p < 0.45f) {
            val coreAlpha = ((0.45f - p) / 0.45f) * 0.55f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = coreAlpha), style.faceTop.copy(alpha = coreAlpha * 0.5f), Color.Transparent),
                    center = Offset(centerX, centerY),
                    radius = cellSize * (0.6f + p * 0.6f)
                ),
                radius = cellSize * (0.6f + p * 0.6f),
                center = Offset(centerX, centerY)
            )
        }

        // Expanding shockwave ring
        val ringRadius = cellSize * (0.42f + p * 0.92f)
        drawCircle(
            color = style.faceTop.copy(alpha = alpha * 0.72f),
            radius = ringRadius,
            center = Offset(centerX, centerY),
            style = Stroke(width = (cellSize * 0.08f * (1f - p * 0.7f)).coerceAtLeast(1.5f))
        )

        // Liquid splash droplets & bright micro-sparks radiating outward
        dropletAngles.forEachIndexed { idx, deg ->
            val rad = deg * (PI / 180.0)
            val dist = cellSize * (0.26f + p * (0.78f + (idx % 3) * 0.16f))
            val dx = centerX + (dist * cos(rad)).toFloat()
            val dy = centerY + (dist * sin(rad)).toFloat() + (p * p * cellSize * 0.20f)
            val r = cellSize * (0.13f - p * 0.095f).coerceAtLeast(0.02f)

            drawCircle(
                color = when (idx % 3) {
                    0 -> style.faceTop.copy(alpha = alpha)
                    1 -> style.faceBottom.copy(alpha = alpha)
                    else -> Color.White.copy(alpha = alpha * 0.85f)
                },
                radius = if (idx % 3 == 2) r * 0.65f else r,
                center = Offset(dx, dy)
            )
        }
    }
}

@Composable
fun SunburstRays(
    modifier: Modifier = Modifier,
    color: Color = AccentGold
) {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            angle.animateTo(
                targetValue = 360f,
                animationSpec = tween(durationMillis = 9000, easing = LinearEasing)
            )
            angle.snapTo(0f)
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.5f
        rotate(degrees = angle.value, pivot = Offset(cx, cy)) {
            val rayCount = 12
            val sweep = 14f
            for (i in 0 until rayCount) {
                val baseDeg = i * (360f / rayCount)
                val path = Path().apply {
                    moveTo(cx, cy)
                    val a1 = (baseDeg - sweep / 2f) * (PI / 180.0)
                    val a2 = (baseDeg + sweep / 2f) * (PI / 180.0)
                    lineTo(cx + (radius * cos(a1)).toFloat(), cy + (radius * sin(a1)).toFloat())
                    lineTo(cx + (radius * cos(a2)).toFloat(), cy + (radius * sin(a2)).toFloat())
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = radius
                    )
                )
            }
        }
    }
}
