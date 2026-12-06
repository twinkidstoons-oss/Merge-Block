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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.Block3D
import com.example.ui.components.MergeSplashBurst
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

    val approachProgress = remember { Animatable(0f) }
    val loadingProgress = remember { Animatable(0f) }
    val heroScale = remember { Animatable(0.85f) }
    var merged by remember { mutableStateOf(false) }
    var mergeGen by remember { mutableIntStateOf(0) }
    var showTitle by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (reducedMotion) {
            merged = true
            mergeGen = 1
            showTitle = true
            heroScale.snapTo(1f)
            loadingProgress.snapTo(1f)
            delay(320L)
            onFinished()
            return@LaunchedEffect
        }

        // Start progress bar & title reveal smoothly in parallel
        launch {
            loadingProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 1850,
                    easing = CubicBezierEasing(0.25f, 0.8f, 0.35f, 1f)
                )
            )
        }
        launch {
            delay(180L)
            showTitle = true
        }

        // Phase 1: Two 3D [2] blocks glide toward center
        approachProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 560,
                easing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f)
            )
        )

        // Phase 2: Collide & merge into glowing 3D [4] cube
        merged = true
        mergeGen = 1
        heroScale.snapTo(1.18f)
        heroScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
        )

        // Wait for loading bar completion + crisp hold
        delay(850L)
        onFinished()
    }

    val shimmerTransition = rememberInfiniteTransition(label = "intro_shimmer")
    val shimmerFraction by shimmerTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val floatBob by shimmerTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_bob"
    )

    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgObsidianTop, BgObsidianBottom)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("intro_loading_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient studio spotlight + sunburst rays
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF28315E).copy(alpha = 0.55f),
                        Color(0xFF191E38).copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.maxDimension * 0.50f
                ),
                radius = size.maxDimension * 0.50f,
                center = Offset(size.width * 0.5f, size.height * 0.44f)
            )
        }

        SunburstRays(
            modifier = Modifier
                .size(280.dp)
                .offset(y = (-44).dp)
                .graphicsLayer { alpha = if (merged) 0.72f else 0.28f },
            color = if (merged) AccentGold else AccentCyan
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated 3D Cube Fusion Stage
            val stageSize = 180.dp
            val stagePx = with(density) { stageSize.toPx() }
            val heroPx = with(density) { 92.dp.toPx() }

            Box(
                modifier = Modifier
                    .size(stageSize)
                    .offset(y = if (merged) floatBob.dp else 0.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!merged) {
                    val spread = 66.dp * (1f - approachProgress.value)
                    val enterAlpha = (0.25f + approachProgress.value * 0.75f).coerceIn(0f, 1f)
                    val enterScale = 0.76f + approachProgress.value * 0.24f

                    Block3D(
                        value = 2L,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .offset(x = -spread)
                            .size(74.dp)
                            .graphicsLayer {
                                alpha = enterAlpha
                                scaleX = enterScale
                                scaleY = enterScale
                                rotationZ = -8f * (1f - approachProgress.value)
                            }
                    )
                    Block3D(
                        value = 2L,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .offset(x = spread)
                            .size(74.dp)
                            .graphicsLayer {
                                alpha = enterAlpha
                                scaleX = enterScale
                                scaleY = enterScale
                                rotationZ = 8f * (1f - approachProgress.value)
                            }
                    )
                } else {
                    MergeSplashBurst(
                        value = 512L,
                        centerX = stagePx * 0.5f,
                        centerY = stagePx * 0.5f,
                        cellSize = heroPx
                    )
                    Block3D(
                        value = 4L,
                        mergeGeneration = mergeGen,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .size(92.dp)
                            .graphicsLayer {
                                scaleX = heroScale.value
                                scaleY = heroScale.value
                            }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Staggered Title Reveal: "Merge & Block"
            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(tween(380)) + slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.intro_title),
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            letterSpacing = 0.8.sp,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White, Color(0xFFBAE6FD))
                            ),
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.55f),
                                offset = Offset(0f, 5f),
                                blurRadius = 10f
                            )
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.intro_loading),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // Sleek 3D Progress Bar with Shimmer & Tabular Percentage
            val pct = (loadingProgress.value * 100).toInt().coerceIn(0, 100)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 240.dp).fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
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
                                    colors = listOf(AccentIndigo, AccentCyan, Color(0xFF7DD3FC))
                                )
                            )
                    ) {
                        // Moving glossy specular highlight
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val xCenter = size.width * shimmerFraction
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.45f),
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
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = AccentCyan
                )
            }
        }
    }
}
