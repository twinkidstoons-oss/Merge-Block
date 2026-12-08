package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.Block3D
import com.example.ui.components.SunburstRays
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.BgObsidianBottom
import com.example.ui.theme.BgObsidianTop
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SurfaceLaneBorder
import com.example.ui.theme.SurfaceLaneWell
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IntroLoadingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reducedMotion = remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val logoScale = remember { Animatable(0.68f) }
    val logoAlpha = remember { Animatable(0f) }
    val loadingProgress = remember { Animatable(0f) }
    var showTitle by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (reducedMotion) {
            logoScale.snapTo(1f)
            logoAlpha.snapTo(1f)
            showTitle = true
            loadingProgress.snapTo(1f)
            delay(300L)
            onFinished()
            return@LaunchedEffect
        }

        launch {
            logoAlpha.animateTo(1f, tween(340))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.54f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(220L)
            showTitle = true
        }
        loadingProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 2000,
                easing = CubicBezierEasing(0.22f, 0.85f, 0.32f, 1f)
            )
        )
        delay(260L)
        onFinished()
    }

    val infinite = rememberInfiniteTransition(label = "intro_fx")
    val shimmerFraction by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val floatBob by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_bob"
    )
    val ringOrbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_orbit"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1226), BgObsidianTop, BgObsidianBottom)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("intro_loading_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Studio radial lighting backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF28356E).copy(alpha = 0.58f),
                        Color(0xFF171E40).copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.41f),
                    radius = size.maxDimension * 0.52f
                ),
                radius = size.maxDimension * 0.52f,
                center = Offset(size.width * 0.5f, size.height * 0.41f)
            )
        }

        SunburstRays(
            modifier = Modifier
                .size(320.dp)
                .offset(y = (-54).dp)
                .graphicsLayer { alpha = 0.55f },
            color = AccentGold
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Premium 3D Logo Crest + Orbital Halo + Floating Accent Blocks
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .offset(y = if (reducedMotion) 0.dp else floatBob.dp),
                contentAlignment = Alignment.Center
            ) {
                // Rotating dual-tone luminous arc ring around crest
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val arcR = size.minDimension * 0.42f
                    rotate(degrees = ringOrbit, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    AccentCyan.copy(alpha = 0.85f),
                                    AccentGold.copy(alpha = 0.90f),
                                    Color.Transparent
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(center.x - arcR, center.y - arcR),
                            size = androidx.compose.ui.geometry.Size(arcR * 2f, arcR * 2f),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Floating ambient mini 3D blocks for depth
                Block3D(
                    value = 2L,
                    cornerRadius = 7.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 12.dp, y = 26.dp - (floatBob * 0.6f).dp)
                        .size(34.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value * 0.92f
                            rotationZ = -14f
                        }
                )
                Block3D(
                    value = 8L,
                    cornerRadius = 7.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-10).dp, y = (-20).dp + (floatBob * 0.6f).dp)
                        .size(36.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value * 0.92f
                            rotationZ = 12f
                        }
                )

                // Premium 3D Logo Badge Frame
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        }
                        .clip(RoundedCornerShape(34.dp))
                        .background(Color(0xFF10162E))
                        .border(
                            width = 2.2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(AccentGold, AccentCyan, AccentIndigo)
                            ),
                            shape = RoundedCornerShape(34.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_merge_block_logo_1796701963310),
                        contentDescription = stringResource(R.string.intro_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Sweeping specular glass reflection
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val xCenter = size.width * shimmerFraction
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                start = Offset(xCenter - 40f, 0f),
                                end = Offset(xCenter + 40f, size.height)
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Staggered Title Reveal: "Merge & Block"
            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(tween(400)) + slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.intro_title),
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 38.sp,
                            letterSpacing = 1.0.sp,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White, Color(0xFFBAE6FD), AccentCyan)
                            ),
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.65f),
                                offset = Offset(0f, 6f),
                                blurRadius = 12f
                            )
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(2.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(Color.Transparent, AccentGold))
                                )
                        )
                        Text(
                            text = stringResource(R.string.intro_subtitle),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 2.6.sp,
                            color = AccentGold
                        )
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(2.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(AccentGold, Color.Transparent))
                                )
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.intro_loading),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Sleek 3D Progress Bar with Shimmer & Tabular Percentage
            val pct = (loadingProgress.value * 100).toInt().coerceIn(0, 100)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 248.dp)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(13.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceLaneWell)
                        .border(1.dp, SurfaceLaneBorder, RoundedCornerShape(8.dp))
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(loadingProgress.value.coerceIn(0.03f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(AccentIndigo, AccentCyan, AccentGold)
                                )
                            )
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val xCenter = size.width * shimmerFraction
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.50f),
                                        Color.Transparent
                                    ),
                                    startX = xCenter - size.height * 2f,
                                    endX = xCenter + size.height * 2f
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "$pct%",
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = AccentCyan,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}
