package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.GameEngine
import com.example.model.BOARD_COLS
import com.example.model.BOARD_ROWS
import com.example.model.COST_HAMMER
import com.example.model.COST_SWAP
import com.example.model.COST_UNDO
import com.example.model.GameUiState
import com.example.model.GridPos
import com.example.model.ToolMode
import com.example.ui.GameViewModel
import com.example.ui.components.Block3D
import com.example.ui.components.CoinCounterPill
import com.example.ui.components.DailyRewardHudButton
import com.example.ui.components.HexCoinIcon
import com.example.ui.components.MergeSplashBurst
import com.example.ui.components.PowerUpToolButton
import com.example.ui.components.ToolIconKind
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentDanger
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BgObsidianBottom
import com.example.ui.theme.BgObsidianTop
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SurfaceHudPill
import com.example.ui.theme.SurfaceLaneActive
import com.example.ui.theme.SurfaceLaneBorder
import com.example.ui.theme.SurfaceLaneWell
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.styleForBlockValue

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(
        enabled = state.dailyRewardDialog.isOpen ||
            state.adDialog != null ||
            state.toolMode != ToolMode.NONE ||
            state.isPaused
    ) {
        val daily = state.dailyRewardDialog
        val ad = state.adDialog
        if (daily.isOpen) {
            if (!daily.isSpinning) viewModel.closeDailyRewards()
        } else if (ad != null) {
            if (!ad.isWatching) viewModel.cancelAdDialog()
        } else if (state.toolMode != ToolMode.NONE) {
            viewModel.cancelToolMode()
        } else if (state.isPaused) {
            viewModel.togglePause()
        }
    }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(state.boardShakeTick) {
        if (state.boardShakeTick > 0) {
            shakeOffset.snapTo(8f)
            shakeOffset.animateTo(0f, spring(dampingRatio = 0.25f, stiffness = Spring.StiffnessHigh))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BgObsidianTop, BgObsidianBottom)
                )
            )
            .drawBehind {
                // Subtle studio spotlight behind the 3D board for depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF282E52).copy(alpha = 0.50f),
                            Color(0xFF1A1E36).copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.46f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.5f, size.height * 0.46f)
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .widthIn(max = 640.dp)
                .align(Alignment.Center)
                .graphicsLayer { translationX = shakeOffset.value },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TopHudSection(
                state = state,
                onPauseClick = viewModel::togglePause,
                onDailyRewardsClick = viewModel::openDailyRewards,
                onSoundToggle = viewModel::toggleSound,
                onAddCoinsClick = viewModel::openCoinsAdPopup,
                onHammerClick = viewModel::activateHammerTool,
                onSwapClick = viewModel::activateSwapTool,
                onUndoClick = viewModel::useUndoTool
            )

            Spacer(Modifier.height(10.dp))

            BoardAndShooterSection(
                state = state,
                onLaneHover = viewModel::onLaneHover,
                onShootLane = viewModel::shootIntoLane,
                onBlockTapInToolMode = viewModel::onBlockTappedInToolMode,
                onCancelToolMode = viewModel::cancelToolMode,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }

        // Flying coin rewards arcing to top-left coin counter
        if (state.flyingCoins.isNotEmpty()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
                state.flyingCoins.forEach { coin ->
                    key(coin.id) {
                        val anim = remember { Animatable(0f) }
                        LaunchedEffect(coin.id) {
                            anim.animateTo(1f, tween(580, easing = FastOutSlowInEasing))
                        }
                        val t = anim.value
                        val startX = coin.startNormX * widthPx
                        val startY = heightPx * (0.28f + coin.startNormY * 0.55f)
                        val targetX = widthPx * 0.14f
                        val targetY = heightPx * 0.14f
                        val curX = startX + (targetX - startX) * t
                        val curY = startY + (targetY - startY) * t - (kotlin.math.sin(t * kotlin.math.PI).toFloat() * 48f)

                        HexCoinIcon(
                            size = 24.dp,
                            modifier = Modifier
                                .offset(
                                    x = with(LocalDensity.current) { curX.toDp() } - 12.dp,
                                    y = with(LocalDensity.current) { curY.toDp() } - 12.dp
                                )
                                .graphicsLayer {
                                    alpha = (1.15f - t * 0.35f).coerceIn(0f, 1f)
                                    scaleX = 1.15f - t * 0.3f
                                    scaleY = 1.15f - t * 0.3f
                                }
                        )
                    }
                }
            }
        }

        // Mid-game New High Score + 50 Coins celebration banner
        NewHighScoreOverlay(banner = state.newHighScoreBanner)

        if (state.isPaused) {
            PauseModal(
                soundEnabled = state.soundEnabled,
                vibrationEnabled = state.vibrationEnabled,
                onToggleSound = viewModel::toggleSound,
                onToggleVibration = viewModel::toggleVibration,
                onRestart = viewModel::restartGame,
                onContinue = viewModel::togglePause
            )
        }

        val unlockDialog = state.stageUnlockDialog
        if (unlockDialog != null) {
            StageUnlockModal(
                dialog = unlockDialog,
                onClaim = viewModel::claimStageUnlockReward,
                onDismiss = viewModel::dismissStageUnlockWithoutClaim
            )
        }

        if (state.isGameOver) {
            GameOverModal(
                score = state.score,
                bestScore = state.bestScore,
                isNewRecord = state.isNewRecord,
                onOnceMore = viewModel::restartGame,
                onWatchAdToContinue = viewModel::watchAdToContinue
            )
        }

        val adDialog = state.adDialog
        if (adDialog != null) {
            AdRewardModal(
                dialog = adDialog,
                onStartWatchAd = viewModel::startWatchingAd,
                onCancel = viewModel::cancelAdDialog
            )
        }

        if (state.dailyRewardDialog.isOpen) {
            DailyRewardModal(
                dialog = state.dailyRewardDialog,
                infinityRemainingSec = state.infinityHintsRemainingSec,
                dailyCooldownSec = state.dailyRewardCooldownSec,
                onSpin = viewModel::spinDailyRewardWheel,
                onWheelTick = viewModel::onDailyWheelTick,
                onSpinFinished = viewModel::onDailyWheelFinished,
                onClaim = viewModel::claimDailyReward,
                onDismiss = viewModel::closeDailyRewards
            )
        }
    }
}

@Composable
private fun TopHudSection(
    state: GameUiState,
    onPauseClick: () -> Unit,
    onDailyRewardsClick: () -> Unit,
    onSoundToggle: () -> Unit,
    onAddCoinsClick: () -> Unit,
    onHammerClick: () -> Unit,
    onSwapClick: () -> Unit,
    onUndoClick: () -> Unit
) {
    val animatedScore by animateIntAsState(
        targetValue = state.score.toInt(),
        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
        label = "score_counter"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Pause + Daily Rewards buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pause_button")
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceHudPill)
                        .border(1.dp, SurfaceLaneBorder, RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                DailyRewardHudButton(
                    availableToday = state.dailyRewardAvailableToday,
                    cooldownSec = state.dailyRewardCooldownSec,
                    onClick = onDailyRewardsClick
                )
            }

            // Score + Best Score centered
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = animatedScore.toString(),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    color = TextPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.testTag("score_value")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = state.bestScore.toString(),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TextSecondary,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            // Locked Target Stage + Sound toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Block3D(
                        value = state.lockedTargetStage,
                        isDimmed = true,
                        modifier = Modifier.size(34.dp),
                        cornerRadius = 8.dp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.locked_label),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }

                IconButton(
                    onClick = onSoundToggle,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sound_toggle_button")
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceHudPill)
                        .border(1.dp, SurfaceLaneBorder, RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = if (state.soundEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = if (state.soundEnabled) {
                            stringResource(R.string.cd_sound_on)
                        } else {
                            stringResource(R.string.cd_sound_off)
                        },
                        tint = if (state.soundEnabled) TextPrimary else TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (state.infinityHintsRemainingSec > 0) {
            Spacer(Modifier.height(6.dp))
            val mins = state.infinityHintsRemainingSec / 60
            val secs = state.infinityHintsRemainingSec % 60
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AccentCyan.copy(alpha = 0.16f))
                    .border(1.dp, AccentCyan.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("infinity_hints_timer_badge")
            ) {
                Text(
                    text = stringResource(R.string.infinity_active_badge, mins, secs),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = AccentCyan,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            Spacer(Modifier.height(6.dp))
        } else {
            Spacer(Modifier.height(10.dp))
        }

        // Second HUD Row: Coins + Next block preview + 3 Power-Up Tools
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoinCounterPill(
                    coins = state.coins,
                    pulseTick = state.coinPulseTick,
                    onAddCoinsClick = onAddCoinsClick,
                    modifier = Modifier.testTag("coins_pill")
                )

                // Compact Next Block pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceHudPill.copy(alpha = 0.72f))
                        .border(1.dp, SurfaceLaneBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.next_label),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                    Block3D(
                        value = state.nextShootValue,
                        modifier = Modifier.size(21.dp),
                        cornerRadius = 5.dp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isInfinity = state.infinityHintsRemainingSec > 0
                val hammerBlocksOk = GameEngine.countBlocks(state.board) > 0
                val swapBlocksOk = GameEngine.countBlocks(state.board) >= 2
                PowerUpToolButton(
                    kind = ToolIconKind.HAMMER,
                    cost = COST_HAMMER,
                    affordable = (isInfinity || state.coins >= COST_HAMMER || state.freeHammerCount > 0) && hammerBlocksOk,
                    showAdBadge = !isInfinity && state.coins < COST_HAMMER && state.freeHammerCount == 0,
                    freeCount = state.freeHammerCount,
                    isInfinityActive = isInfinity,
                    isActive = state.toolMode == ToolMode.REMOVE,
                    contentDesc = stringResource(R.string.cd_hammer_tool),
                    onClick = onHammerClick,
                    modifier = Modifier.testTag("tool_hammer")
                )
                PowerUpToolButton(
                    kind = ToolIconKind.SWAP,
                    cost = COST_SWAP,
                    affordable = (isInfinity || state.coins >= COST_SWAP || state.freeSwapCount > 0) && swapBlocksOk,
                    showAdBadge = !isInfinity && state.coins < COST_SWAP && state.freeSwapCount == 0,
                    freeCount = state.freeSwapCount,
                    isInfinityActive = isInfinity,
                    isActive = state.toolMode == ToolMode.SWAP,
                    contentDesc = stringResource(R.string.cd_swap_tool),
                    onClick = onSwapClick,
                    modifier = Modifier.testTag("tool_swap")
                )
                PowerUpToolButton(
                    kind = ToolIconKind.UNDO,
                    cost = COST_UNDO,
                    affordable = (isInfinity || state.coins >= COST_UNDO || state.freeUndoCount > 0) && state.canUndo,
                    showAdBadge = !isInfinity && state.coins < COST_UNDO && state.freeUndoCount == 0,
                    freeCount = state.freeUndoCount,
                    isInfinityActive = isInfinity,
                    isActive = false,
                    contentDesc = stringResource(R.string.cd_undo_tool),
                    onClick = onUndoClick,
                    modifier = Modifier.testTag("tool_undo")
                )
            }
        }
    }
}

@Composable
private fun BoardAndShooterSection(
    state: GameUiState,
    onLaneHover: (Int?) -> Unit,
    onShootLane: (Int) -> Unit,
    onBlockTapInToolMode: (GridPos) -> Unit,
    onCancelToolMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val prelimCell = minOf(maxWidth / BOARD_COLS, maxHeight / (BOARD_ROWS + 1))
        val gapDp = (prelimCell * 0.085f).coerceIn(5.dp, 12.dp)
        val dockSpacingDp = (prelimCell * 0.18f).coerceIn(10.dp, 20.dp)
        val maxCellW = (maxWidth - gapDp * (BOARD_COLS - 1)) / BOARD_COLS
        // Reserve 7 rows + 1 dock row + dockSpacingDp
        val maxCellH = (maxHeight - dockSpacingDp - gapDp * (BOARD_ROWS - 1)) / (BOARD_ROWS + 1)
        val cellSize: Dp = minOf(maxCellW, maxCellH).coerceAtLeast(36.dp)
        val blockCorner: Dp = (cellSize * 0.16f).coerceIn(8.dp, 18.dp)
        val gridWidth = cellSize * BOARD_COLS + gapDp * (BOARD_COLS - 1)
        val gridHeight = cellSize * BOARD_ROWS + gapDp * (BOARD_ROWS - 1)
        val stepPx = with(density) { (cellSize + gapDp).toPx() }
        val cellPx = with(density) { cellSize.toPx() }
        val gridWidthPx = with(density) { gridWidth.toPx() }

        val aimedCol = state.hoveredLane
        val previewLandingRow = if (aimedCol != null && state.toolMode == ToolMode.NONE) {
            GameEngine.findPreviewLandingRow(state.board, aimedCol)
        } else null
        val previewMatches = if (aimedCol != null && state.toolMode == ToolMode.NONE) {
            GameEngine.findMatchingPreviewNeighbors(state.board, aimedCol, state.currentShootValue)
        } else emptySet()

        val dangerInfinite = rememberInfiniteTransition(label = "danger_pulse")
        val dangerAlpha by dangerInfinite.animateFloat(
            initialValue = 0.20f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "danger_alpha"
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Main 5x7 recessed lane board
            Box(
                modifier = Modifier
                    .width(gridWidth)
                    .height(gridHeight)
                    .testTag("game_board")
                    .then(
                        if (state.toolMode == ToolMode.NONE) {
                            Modifier
                                .pointerInput(state.isResolving, state.isPaused, state.isGameOver) {
                                    detectTapGestures { offset ->
                                        val col = ((offset.x / gridWidthPx) * BOARD_COLS)
                                            .toInt()
                                            .coerceIn(0, BOARD_COLS - 1)
                                        onShootLane(col)
                                    }
                                }
                                .pointerInput(state.isResolving, state.isPaused, state.isGameOver) {
                                    var draggedCol = 0
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            draggedCol = ((offset.x / gridWidthPx) * BOARD_COLS)
                                                .toInt()
                                                .coerceIn(0, BOARD_COLS - 1)
                                            onLaneHover(draggedCol)
                                        },
                                        onHorizontalDrag = { change, _ ->
                                            change.consume()
                                            draggedCol = ((change.position.x / gridWidthPx) * BOARD_COLS)
                                                .toInt()
                                                .coerceIn(0, BOARD_COLS - 1)
                                            onLaneHover(draggedCol)
                                        },
                                        onDragEnd = {
                                            onShootLane(draggedCol)
                                        },
                                        onDragCancel = {
                                            onLaneHover(null)
                                        }
                                    )
                                }
                        } else Modifier
                    )
            ) {
                // 5 vertical recessed lane tracks
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(gapDp)
                ) {
                    for (col in 0 until BOARD_COLS) {
                        val colHeight = GameEngine.columnHeight(state.board, col)
                        val isDanger = colHeight >= BOARD_ROWS - 1
                        val isAimed = (aimedCol == col) || (state.projectile?.col == col)
                        val beamColor = if (isAimed) {
                            styleForBlockValue(state.currentShootValue).faceTop
                        } else Color.Transparent

                        val laneShape = RoundedCornerShape(blockCorner + 2.dp)
                        Box(
                            modifier = Modifier
                                .width(cellSize)
                                .fillMaxHeight()
                                .clip(laneShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (isAimed) {
                                            listOf(SurfaceLaneActive.copy(alpha = 0.85f), SurfaceLaneActive)
                                        } else {
                                            listOf(Color(0xFF17192A), SurfaceLaneWell, Color(0xFF23263E))
                                        }
                                    )
                                )
                                .border(
                                    width = if (isDanger) 1.5.dp else 1.dp,
                                    color = when {
                                        isAimed -> beamColor.copy(alpha = 0.62f)
                                        isDanger -> AccentDanger.copy(alpha = dangerAlpha)
                                        else -> SurfaceLaneBorder
                                    },
                                    shape = laneShape
                                )
                        ) {
                            // Subtle recessed top inner shadow for carved 3D lane depth
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent)
                                        )
                                    )
                            )
                            if (isAimed) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    beamColor.copy(alpha = 0.20f)
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    }
                }

                // Ghost landing target indicator when dragging across lanes
                if (aimedCol != null && previewLandingRow != null) {
                    val targetX = (cellSize + gapDp) * aimedCol
                    val targetY = (cellSize + gapDp) * previewLandingRow
                    val ghostColor = styleForBlockValue(state.currentShootValue).faceTop
                    Canvas(
                        modifier = Modifier
                            .offset(x = targetX, y = targetY)
                            .size(cellSize)
                    ) {
                        val r = blockCorner.toPx()
                        drawRoundRect(
                            color = ghostColor.copy(alpha = 0.72f),
                            size = Size(size.width, size.height - 4.dp.toPx()),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            )
                        )
                    }
                }

                // Active blocks on the board (animated smoothly by unique BlockCell.id)
                val collapseScale by animateFloatAsState(
                    targetValue = if (state.collapsingForRestart) 0f else 1f,
                    animationSpec = tween(240),
                    label = "collapse_scale"
                )

                for (r in 0 until BOARD_ROWS) {
                    for (c in 0 until BOARD_COLS) {
                        val cell = state.board[r][c] ?: continue
                        val pos = GridPos(r, c)
                        key(cell.id) {
                            val animX by animateDpAsState(
                                targetValue = (cellSize + gapDp) * c,
                                animationSpec = spring(
                                    dampingRatio = 0.80f,
                                    stiffness = 220f
                                ),
                                label = "block_x"
                            )
                            val animY by animateDpAsState(
                                targetValue = (cellSize + gapDp) * r,
                                animationSpec = spring(
                                    dampingRatio = 0.80f,
                                    stiffness = 220f
                                ),
                                label = "block_y"
                            )

                            val isSelectedSwap = state.swapFirstSelection == pos
                            val isMergeHint = pos in previewMatches

                            Block3D(
                                value = cell.value,
                                mergeGeneration = cell.mergeGeneration,
                                isSelectedForSwap = isSelectedSwap,
                                isMergeMatchHint = isMergeHint,
                                cornerRadius = blockCorner,
                                onClick = if (state.toolMode != ToolMode.NONE) {
                                    { onBlockTapInToolMode(pos) }
                                } else null,
                                modifier = Modifier
                                    .offset(x = animX, y = animY)
                                    .size(cellSize)
                                    .graphicsLayer {
                                        scaleX = collapseScale
                                        scaleY = collapseScale
                                    }
                                    .testTag("block_${r}_${c}")
                            )
                        }
                    }
                }

                // Flying projectile launching up the target lane
                val projectile = state.projectile
                if (projectile != null) {
                    key(projectile.col, projectile.targetRow, projectile.value) {
                        val flightY = remember { Animatable(gridHeight.value + cellSize.value * 0.45f) }
                        val destY = ((cellSize + gapDp) * projectile.targetRow).value
                        LaunchedEffect(projectile) {
                            flightY.animateTo(
                                targetValue = destY,
                                animationSpec = tween(
                                    durationMillis = 365,
                                    easing = CubicBezierEasing(0.18f, 0.90f, 0.30f, 1f)
                                )
                            )
                        }
                        Block3D(
                            value = projectile.value,
                            cornerRadius = blockCorner,
                            modifier = Modifier
                                .offset(
                                    x = (cellSize + gapDp) * projectile.col,
                                    y = flightY.value.dp
                                )
                                .size(cellSize)
                        )
                    }
                }

                // Liquid merge splash bursts
                state.splashes.forEach { splash ->
                    key(splash.id) {
                        val cx = splash.col * stepPx + cellPx * 0.5f
                        val cy = splash.row * stepPx + cellPx * 0.5f
                        MergeSplashBurst(
                            value = splash.value,
                            centerX = cx,
                            centerY = cy,
                            cellSize = cellPx
                        )
                    }
                }

                // Floating Combo x N popups
                state.comboPopups.forEach { popup ->
                    key(popup.id) {
                        val floatY = remember { Animatable(0f) }
                        val alphaAnim = remember { Animatable(1f) }
                        LaunchedEffect(popup.id) {
                            floatY.animateTo(-42f, tween(1050, easing = FastOutSlowInEasing))
                        }
                        LaunchedEffect(popup.id) {
                            alphaAnim.animateTo(0f, tween(1050, delayMillis = 320))
                        }
                        val targetX = (cellSize + gapDp) * popup.col
                        val targetY = (cellSize + gapDp) * popup.row
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = (targetX - 18.dp).coerceAtLeast(0.dp),
                                    y = targetY + floatY.value.dp
                                )
                                .graphicsLayer { alpha = alphaAnim.value }
                                .clip(RoundedCornerShape(10.dp))
                                .background(BgObsidianTop.copy(alpha = 0.78f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.combo_label, popup.comboCount),
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AccentGold
                            )
                        }
                    }
                }

                // Floating merge score popups (+points)
                state.scorePopups.forEach { scorePopup ->
                    key(scorePopup.id) {
                        val floatY = remember { Animatable(0f) }
                        val alphaAnim = remember { Animatable(1f) }
                        LaunchedEffect(scorePopup.id) {
                            floatY.animateTo(-32f, tween(960, easing = FastOutSlowInEasing))
                        }
                        LaunchedEffect(scorePopup.id) {
                            alphaAnim.animateTo(0f, tween(960, delayMillis = 300))
                        }
                        val targetX = (cellSize + gapDp) * scorePopup.col + cellSize * 0.12f
                        val targetY = (cellSize + gapDp) * scorePopup.row - 6.dp
                        Text(
                            text = stringResource(R.string.score_gain_popup, scorePopup.points),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AccentCyan,
                            modifier = Modifier
                                .offset(x = targetX, y = targetY + floatY.value.dp)
                                .graphicsLayer { alpha = alphaAnim.value }
                        )
                    }
                }

                // Praise banner ("Great!", "Awesome!", "So Good!")
                PraiseBannerOverlay(praise = state.praiseBanner)

                // Tutorial hints (first launch)
                if (state.toolMode == ToolMode.NONE && !state.isGameOver && !state.isPaused) {
                    TutorialHintOverlay(step = state.tutorialStep)
                }

                // Toast feedback (e.g., "Not enough coins!")
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.toastMessage != null,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(200)),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    state.toastMessage?.let { msg ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(BgObsidianTop.copy(alpha = 0.90f))
                                .border(1.dp, AccentDanger.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = msg,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = TextPrimary
                            )
                        }
                    }
                }

                // Tool mode contextual instruction overlay
                ToolModeInstructionBar(
                    toolMode = state.toolMode,
                    swapFirstSelection = state.swapFirstSelection,
                    onCancel = onCancelToolMode,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                )
            }

            Spacer(Modifier.height(dockSpacingDp))

            // Bottom 5-Lane Shooter Dock
            val shooterBob by dangerInfinite.animateFloat(
                initialValue = -1.8f,
                targetValue = 1.8f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1100, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "shooter_bob"
            )

            Row(
                modifier = Modifier.width(gridWidth),
                horizontalArrangement = Arrangement.spacedBy(gapDp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shooterLane = aimedCol ?: state.activeLane
                for (col in 0 until BOARD_COLS) {
                    val isActiveSlot = (col == shooterLane)
                    val dockShape = RoundedCornerShape(blockCorner + 2.dp)
                    Box(
                        modifier = Modifier
                            .size(cellSize)
                            .clip(dockShape)
                            .background(SurfaceLaneWell)
                            .border(
                                width = if (isActiveSlot) 1.4.dp else 1.dp,
                                color = if (isActiveSlot) AccentCyan.copy(alpha = 0.55f) else SurfaceLaneBorder,
                                shape = dockShape
                            )
                            .clickable(
                                enabled = state.toolMode == ToolMode.NONE && !state.isPaused && !state.isGameOver,
                                onClick = { onShootLane(col) }
                            )
                            .testTag("shooter_slot_$col"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isActiveSlot && state.projectile == null && !state.isGameOver) {
                            key(state.currentShootValue, col) {
                                Block3D(
                                    value = state.currentShootValue,
                                    cornerRadius = blockCorner,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .offset(y = shooterBob.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.cd_shoot_lane, col + 1),
                                tint = TextMuted.copy(alpha = 0.6f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
