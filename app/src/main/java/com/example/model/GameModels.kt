package com.example.model

import androidx.compose.runtime.Immutable

const val BOARD_COLS = 5
const val BOARD_ROWS = 7

const val COST_HAMMER = 200
const val COST_SWAP = 225
const val COST_UNDO = 20
const val INITIAL_COINS = 300

@Immutable
data class BlockCell(
    val id: Long,
    val value: Long,
    val mergeGeneration: Int = 0
)

@Immutable
data class GridPos(val row: Int, val col: Int)

enum class ToolMode {
    NONE,
    REMOVE,
    SWAP
}

@Immutable
data class ProjectileState(
    val value: Long,
    val col: Int,
    val targetRow: Int,
    val isMergingIntoFullCol: Boolean = false
)

@Immutable
data class SplashEffect(
    val id: Long,
    val row: Int,
    val col: Int,
    val value: Long,
    val isHorizontal: Boolean = false,
    val isVertical: Boolean = false
)

@Immutable
data class ComboPopup(
    val id: Long,
    val row: Int,
    val col: Int,
    val comboCount: Int
)

@Immutable
data class ScorePopup(
    val id: Long,
    val row: Int,
    val col: Int,
    val points: Long
)

@Immutable
data class PraiseBanner(
    val id: Long,
    val comboCount: Int
)

@Immutable
data class FlyingCoin(
    val id: Long,
    val startNormX: Float,
    val startNormY: Float
)

@Immutable
data class StageUnlockDialog(
    val prevStage: Long,
    val unlockedStage: Long,
    val nextStage: Long,
    val coinReward: Int
)

@Immutable
data class GameSnapshot(
    val board: List<List<BlockCell?>>,
    val score: Long,
    val currentShootValue: Long,
    val nextShootValue: Long
)

enum class TutorialStep {
    TAP_TO_SHOOT,
    CREATE_COMBOS,
    USE_TOOLS,
    COMPLETED
}

enum class AdRewardTarget {
    COINS_200,
    FREE_HAMMER,
    FREE_SWAP,
    FREE_UNDO,
    CONTINUE_GAME
}

@Immutable
data class AdDialogState(
    val target: AdRewardTarget,
    val isWatching: Boolean = false,
    val secondsRemaining: Int = 3
)

@Immutable
data class NewHighScoreBanner(
    val id: Long,
    val score: Long,
    val coinBonus: Int = 50
)

@Immutable
data class GameUiState(
    val board: List<List<BlockCell?>> = List(BOARD_ROWS) { List(BOARD_COLS) { null } },
    val score: Long = 0L,
    val bestScore: Long = 0L,
    val coins: Int = INITIAL_COINS,
    val lockedTargetStage: Long = 512L,
    val currentShootValue: Long = 2L,
    val nextShootValue: Long = 4L,
    val activeLane: Int = 2,
    val hoveredLane: Int? = null,
    val projectile: ProjectileState? = null,
    val isResolving: Boolean = false,
    val toolMode: ToolMode = ToolMode.NONE,
    val swapFirstSelection: GridPos? = null,
    val canUndo: Boolean = false,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val isNewRecord: Boolean = false,
    val runStartingBestScore: Long = 0L,
    val hasCelebratedHighScoreThisRun: Boolean = false,
    val newHighScoreBanner: NewHighScoreBanner? = null,
    val activeToolIsFree: Boolean = false,
    val freeHammerCount: Int = 0,
    val freeSwapCount: Int = 0,
    val freeUndoCount: Int = 0,
    val adDialog: AdDialogState? = null,
    val stageUnlockDialog: StageUnlockDialog? = null,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val tutorialStep: TutorialStep = TutorialStep.TAP_TO_SHOOT,
    val splashes: List<SplashEffect> = emptyList(),
    val comboPopups: List<ComboPopup> = emptyList(),
    val scorePopups: List<ScorePopup> = emptyList(),
    val praiseBanner: PraiseBanner? = null,
    val flyingCoins: List<FlyingCoin> = emptyList(),
    val toastMessage: String? = null,
    val boardShakeTick: Int = 0,
    val coinPulseTick: Int = 0,
    val collapsingForRestart: Boolean = false
)
