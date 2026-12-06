package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AdDialogState
import com.example.model.AdRewardTarget
import com.example.model.GridPos
import com.example.model.NewHighScoreBanner
import com.example.model.PraiseBanner
import com.example.model.StageUnlockDialog
import com.example.model.ToolMode
import com.example.model.TutorialStep
import com.example.ui.components.Block3D
import com.example.ui.components.HammerArtwork
import com.example.ui.components.HexCoinIcon
import com.example.ui.components.SunburstRays
import com.example.ui.components.SwapArtwork
import com.example.ui.components.TactileButton3D
import com.example.ui.components.UndoArtwork
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentCyanDark
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDeep
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoDark
import com.example.ui.theme.AccentTealOn
import com.example.ui.theme.BgObsidianTop
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SurfaceHudPill
import com.example.ui.theme.SurfaceLaneBorder
import com.example.ui.theme.SurfaceModal
import com.example.ui.theme.SurfaceModalBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TutorialHintOverlay(
    step: TutorialStep,
    modifier: Modifier = Modifier
) {
    if (step == TutorialStep.COMPLETED) return

    val infinite = rememberInfiniteTransition(label = "tutorial_pulse")
    val bobY by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tutorial_bob"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = step != TutorialStep.COMPLETED,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(180))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(BgObsidianTop.copy(alpha = 0.65f))
                    .border(1.dp, SurfaceModalBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                when (step) {
                    TutorialStep.TAP_TO_SHOOT -> {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier
                                .size(38.dp)
                                .offset(y = bobY.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.tutorial_tap_to_shoot),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = TextPrimary
                        )
                    }
                    TutorialStep.CREATE_COMBOS -> {
                        Text(
                            text = stringResource(R.string.tutorial_create_combos),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            color = AccentCyan
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.tutorial_create_combos_sub),
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    TutorialStep.USE_TOOLS -> {
                        Text(
                            text = stringResource(R.string.tutorial_use_tools),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = AccentGold
                        )
                    }
                    TutorialStep.COMPLETED -> Unit
                }
            }
        }
    }
}

@Composable
fun PraiseBannerOverlay(
    praise: PraiseBanner?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = praise != null,
            enter = scaleIn(
                initialScale = 0.5f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(tween(120)),
            exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.15f)
        ) {
            if (praise != null) {
                val textRes = when {
                    praise.comboCount <= 2 -> R.string.praise_nice
                    praise.comboCount == 3 -> R.string.praise_great
                    praise.comboCount == 4 -> R.string.praise_awesome
                    praise.comboCount == 5 -> R.string.praise_so_good
                    else -> R.string.praise_unbelievable
                }
                Text(
                    text = stringResource(textRes),
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFF3B0), AccentGold, AccentGoldDeep)
                        ),
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.75f),
                            offset = Offset(0f, 6f),
                            blurRadius = 12f
                        )
                    )
                )
            }
        }
    }
}

@Composable
fun NewHighScoreOverlay(
    banner: NewHighScoreBanner?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 86.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = banner != null,
            enter = scaleIn(
                initialScale = 0.6f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(tween(150)),
            exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.08f)
        ) {
            if (banner != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF2C2358), Color(0xFF1A173B))
                            )
                        )
                        .border(1.8.dp, AccentGold, RoundedCornerShape(20.dp))
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                        .testTag("new_high_score_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = AccentGold,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = stringResource(R.string.new_high_score_title),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = AccentGold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceHudPill)
                            .border(1.dp, AccentGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        HexCoinIcon(size = 18.dp)
                        Text(
                            text = stringResource(R.string.new_high_score_coins),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AccentGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ToolModeInstructionBar(
    toolMode: ToolMode,
    swapFirstSelection: GridPos?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toolMode != ToolMode.NONE,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f),
        exit = fadeOut(tween(140)),
        modifier = modifier
    ) {
        val prompt = when (toolMode) {
            ToolMode.REMOVE -> stringResource(R.string.tool_remove_prompt)
            ToolMode.SWAP -> if (swapFirstSelection == null) {
                stringResource(R.string.tool_swap_prompt)
            } else {
                stringResource(R.string.tool_swap_second_prompt)
            }
            ToolMode.NONE -> ""
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceModal.copy(alpha = 0.94f))
                .border(1.4.dp, AccentCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (toolMode == ToolMode.REMOVE) {
                    HammerArtwork(Modifier.size(30.dp))
                } else {
                    SwapArtwork(Modifier.size(30.dp))
                }
                Text(
                    text = prompt,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TextPrimary
                )
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cancel_tool_button")
                    .clip(CircleShape)
                    .background(SurfaceHudPill)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
fun PauseModal(
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onRestart: () -> Unit,
    onContinue: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onContinue
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(SurfaceModal)
                .border(1.5.dp, SurfaceModalBorder, RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.paused_title),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 1.2.sp,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.paused_subtitle),
                fontFamily = BodyFontFamily,
                fontSize = 12.sp,
                color = TextSecondary
            )

            Spacer(Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularSettingToggle(
                    active = soundEnabled,
                    onClick = onToggleSound,
                    contentDesc = if (soundEnabled) {
                        stringResource(R.string.cd_sound_on)
                    } else {
                        stringResource(R.string.cd_sound_off)
                    },
                    modifier = Modifier.testTag("pause_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                CircularSettingToggle(
                    active = vibrationEnabled,
                    onClick = onToggleVibration,
                    contentDesc = "Toggle vibration",
                    modifier = Modifier.testTag("pause_vibration_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            TactileButton3D(
                label = stringResource(R.string.action_restart),
                topColor = Color(0xFF7C83FF),
                bottomColor = AccentIndigo,
                lipColor = AccentIndigoDark,
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pause_restart_button")
            )

            Spacer(Modifier.height(12.dp))

            TactileButton3D(
                label = stringResource(R.string.action_continue),
                topColor = Color(0xFF38E2FF),
                bottomColor = Color(0xFF0EA5E9),
                lipColor = AccentCyanDark,
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pause_continue_button")
            )
        }
    }
}

@Composable
private fun CircularSettingToggle(
    active: Boolean,
    onClick: () -> Unit,
    contentDesc: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val bgBrush = if (active) {
        Brush.verticalGradient(listOf(Color(0xFF34D399), AccentTealOn))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF334155)))
    }
    val ringColor = if (active) AccentTealOn.copy(alpha = 0.40f) else SurfaceLaneBorder

    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(ringColor)
            .padding(6.dp)
            .clip(CircleShape)
            .background(bgBrush)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

@Composable
fun StageUnlockModal(
    dialog: StageUnlockDialog,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val popScale = remember { Animatable(0.84f) }
    LaunchedEffect(dialog.unlockedStage) {
        popScale.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.76f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                }
                .clip(RoundedCornerShape(24.dp))
                .background(SurfaceModal)
                .border(1.5.dp, SurfaceModalBorder, RoundedCornerShape(24.dp))
        ) {
            SunburstRays(
                modifier = Modifier
                    .size(260.dp)
                    .align(Alignment.Center)
                    .offset(y = (-16).dp),
                color = AccentGold
            )

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("stage_unlock_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = TextSecondary
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.new_stage_unlocked),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(22.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Block3D(
                        value = dialog.prevStage,
                        isDimmed = true,
                        modifier = Modifier.size(56.dp),
                        cornerRadius = 10.dp
                    )
                    Block3D(
                        value = dialog.unlockedStage,
                        modifier = Modifier.size(84.dp),
                        cornerRadius = 14.dp
                    )
                    Block3D(
                        value = dialog.nextStage,
                        isDimmed = true,
                        modifier = Modifier.size(56.dp),
                        cornerRadius = 10.dp
                    )
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceHudPill)
                        .border(1.dp, AccentGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    HexCoinIcon(size = 24.dp)
                    Text(
                        text = "+${dialog.coinReward}",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = AccentGold
                    )
                }

                Spacer(Modifier.height(22.dp))

                TactileButton3D(
                    label = stringResource(R.string.action_claim),
                    topColor = Color(0xFF7C83FF),
                    bottomColor = AccentIndigo,
                    lipColor = AccentIndigoDark,
                    onClick = onClaim,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_stage_button")
                )
            }
        }
    }
}

@Composable
fun GameOverModal(
    score: Long,
    bestScore: Long,
    isNewRecord: Boolean,
    onOnceMore: () -> Unit,
    onWatchAdToContinue: () -> Unit
) {
    val popScale = remember { Animatable(0.86f) }
    LaunchedEffect(Unit) {
        popScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .widthIn(max = 350.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                }
                .clip(RoundedCornerShape(26.dp))
                .background(SurfaceModal)
                .border(1.5.dp, SurfaceModalBorder, RoundedCornerShape(26.dp))
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.game_over_title),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                letterSpacing = 1.5.sp,
                color = TextSecondary
            )

            Spacer(Modifier.height(16.dp))

            if (isNewRecord) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFFEA70), AccentGold, AccentGoldDeep)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFF7C2D12),
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.new_record_label),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = AccentGold
                )
                Spacer(Modifier.height(12.dp))
            }

            Box(
                modifier = Modifier
                    .size(156.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF3E457A), Color(0xFF282C4E))
                        )
                    )
                    .border(2.dp, SurfaceModalBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.score_label),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    Text(
                        text = score.toString(),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.best_label),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = bestScore.toString(),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = AccentGold
                        )
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = AccentGold,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            TactileButton3D(
                label = stringResource(R.string.action_once_more),
                topColor = Color(0xFF38E2FF),
                bottomColor = Color(0xFF0EA5E9),
                lipColor = AccentCyanDark,
                onClick = onOnceMore,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("once_more_button")
            )

            Spacer(Modifier.height(12.dp))

            TactileButton3D(
                label = stringResource(R.string.action_watch_ad_continue),
                topColor = Color(0xFF34D399),
                bottomColor = AccentTealOn,
                lipColor = Color(0xFF047857),
                onClick = onWatchAdToContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("watch_ad_continue_button")
            )
        }
    }
}

@Composable
fun AdRewardModal(
    dialog: AdDialogState,
    onStartWatchAd: () -> Unit,
    onCancel: () -> Unit
) {
    val popScale = remember { Animatable(0.86f) }
    LaunchedEffect(dialog.target) {
        popScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
    }

    val offerTitle = when (dialog.target) {
        AdRewardTarget.COINS_200 -> stringResource(R.string.ad_coins_title)
        AdRewardTarget.FREE_HAMMER -> stringResource(R.string.ad_watching_for_hammer)
        AdRewardTarget.FREE_SWAP -> stringResource(R.string.ad_watching_for_swap)
        AdRewardTarget.FREE_UNDO -> stringResource(R.string.ad_watching_for_undo)
        AdRewardTarget.CONTINUE_GAME -> stringResource(R.string.action_watch_ad_continue)
    }

    val watchingDetail = when (dialog.target) {
        AdRewardTarget.COINS_200 -> stringResource(R.string.ad_watching_for_coins)
        AdRewardTarget.FREE_HAMMER -> stringResource(R.string.ad_watching_for_hammer)
        AdRewardTarget.FREE_SWAP -> stringResource(R.string.ad_watching_for_swap)
        AdRewardTarget.FREE_UNDO -> stringResource(R.string.ad_watching_for_undo)
        AdRewardTarget.CONTINUE_GAME -> stringResource(R.string.ad_watching_for_continue)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .widthIn(max = 350.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                }
                .clip(RoundedCornerShape(26.dp))
                .background(SurfaceModal)
                .border(1.5.dp, SurfaceModalBorder, RoundedCornerShape(26.dp))
        ) {
            if (!dialog.isWatching) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("ad_modal_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = TextSecondary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!dialog.isWatching) {
                    Text(
                        text = offerTitle,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(SurfaceHudPill)
                            .border(1.5.dp, AccentGold.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        when (dialog.target) {
                            AdRewardTarget.COINS_200 -> HexCoinIcon(size = 48.dp)
                            AdRewardTarget.FREE_HAMMER -> HammerArtwork(Modifier.size(48.dp))
                            AdRewardTarget.FREE_SWAP -> SwapArtwork(Modifier.size(48.dp))
                            AdRewardTarget.FREE_UNDO -> UndoArtwork(Modifier.size(48.dp))
                            AdRewardTarget.CONTINUE_GAME -> Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                tint = AccentTealOn,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (dialog.target == AdRewardTarget.COINS_200) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceHudPill)
                                .border(1.dp, AccentGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 16.dp, vertical = 7.dp)
                        ) {
                            HexCoinIcon(size = 20.dp)
                            Text(
                                text = "+200",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = AccentGold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.ad_coins_subtitle),
                            fontFamily = BodyFontFamily,
                            fontSize = 13.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.ad_tool_subtitle),
                            fontFamily = BodyFontFamily,
                            fontSize = 13.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    TactileButton3D(
                        label = stringResource(R.string.action_watch_ad),
                        topColor = Color(0xFF34D399),
                        bottomColor = AccentTealOn,
                        lipColor = Color(0xFF047857),
                        onClick = onStartWatchAd,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watch_ad_button")
                    )
                } else {
                    Text(
                        text = stringResource(R.string.ad_watching_title),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        color = AccentGold
                    )
                    Spacer(Modifier.height(18.dp))
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = Color(0xFF34D399),
                            trackColor = SurfaceHudPill,
                            strokeWidth = 5.dp,
                            modifier = Modifier.size(74.dp)
                        )
                        Text(
                            text = dialog.secondsRemaining.toString(),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = watchingDetail,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.ad_seconds_left, dialog.secondsRemaining),
                        fontFamily = BodyFontFamily,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
