package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.SoundEngine
import com.example.data.GameRepository
import com.example.engine.GameEngine
import com.example.model.AdDialogState
import com.example.model.AdRewardTarget
import com.example.model.BOARD_COLS
import com.example.model.BlockCell
import com.example.model.COST_HAMMER
import com.example.model.COST_SWAP
import com.example.model.COST_UNDO
import com.example.model.ComboPopup
import com.example.model.DAILY_REWARD_COOLDOWN_MS
import com.example.model.DAILY_REWARD_SLICES
import com.example.model.DailyRewardDialogState
import com.example.model.DailyRewardType
import com.example.model.FlyingCoin
import com.example.model.GameSnapshot
import com.example.model.GameUiState
import com.example.model.GridPos
import com.example.model.INFINITY_HINTS_DURATION_MS
import com.example.model.NewHighScoreBanner
import com.example.model.PraiseBanner
import com.example.model.ProjectileState
import com.example.model.ScorePopup
import com.example.model.SplashEffect
import com.example.model.StageUnlockDialog
import com.example.model.ToolMode
import com.example.model.TutorialStep
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)
    private val soundEngine = SoundEngine()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var nextBlockId = 5000L
    private var nextEffectId = 1L
    private var previousSnapshot: GameSnapshot? = null
    private var toastJob: Job? = null
    private var praiseJob: Job? = null
    private var highScoreJob: Job? = null
    private var adCountdownJob: Job? = null
    private var infinityTickerJob: Job? = null
    private var dailyCooldownJob: Job? = null
    private var shotsFiredCount = 0

    init {
        viewModelScope.launch {
            val saved = repository.loadGameData()
            soundEngine.enabled = saved.soundEnabled
            val maxExistingId = saved.savedBoard
                ?.flatten()
                ?.filterNotNull()
                ?.maxOfOrNull { it.id } ?: 1000L
            nextBlockId = maxOf(5000L, maxExistingId + 1L)

            val initialBoard = saved.savedBoard ?: GameEngine.emptyBoard()
            val hasBlocks = GameEngine.countBlocks(initialBoard) > 0
            val restoredScore = if (hasBlocks) saved.savedScore else 0L

            val nowMs = System.currentTimeMillis()
            val validInfinityUntil = if (saved.infinityHintsUntilMs > nowMs) saved.infinityHintsUntilMs else 0L
            val remainingSec = if (validInfinityUntil > nowMs) {
                ((validInfinityUntil - nowMs + 999L) / 1000L).toInt()
            } else 0
            val nextDailyAt = if (saved.nextDailyRewardAtMs > nowMs) saved.nextDailyRewardAtMs else 0L
            val dailyCooldownSec = if (nextDailyAt > nowMs) {
                ((nextDailyAt - nowMs + 999L) / 1000L).toInt()
            } else 0
            val dailyAvailable = dailyCooldownSec == 0

            _uiState.update {
                it.copy(
                    board = initialBoard,
                    score = restoredScore,
                    bestScore = saved.bestScore,
                    runStartingBestScore = saved.bestScore,
                    hasCelebratedHighScoreThisRun = hasBlocks && saved.bestScore > 0L && restoredScore >= saved.bestScore,
                    coins = saved.coins,
                    lockedTargetStage = saved.lockedTargetStage,
                    currentShootValue = if (hasBlocks && saved.savedCurrentShoot in listOf(2L, 4L, 8L, 16L, 32L)) {
                        saved.savedCurrentShoot
                    } else 2L,
                    nextShootValue = if (hasBlocks && saved.savedNextShoot in listOf(2L, 4L, 8L, 16L, 32L)) {
                        saved.savedNextShoot
                    } else 4L,
                    freeHammerCount = saved.freeHammerCount,
                    freeSwapCount = saved.freeSwapCount,
                    freeUndoCount = saved.freeUndoCount,
                    infinityHintsUntilMs = validInfinityUntil,
                    infinityHintsRemainingSec = remainingSec,
                    nextDailyRewardAtMs = nextDailyAt,
                    dailyRewardCooldownSec = dailyCooldownSec,
                    dailyRewardAvailableToday = dailyAvailable,
                    dailyRewardDialog = DailyRewardDialogState(
                        isOpen = dailyAvailable,
                        alreadyClaimedToday = !dailyAvailable
                    ),
                    soundEnabled = saved.soundEnabled,
                    vibrationEnabled = saved.vibrationEnabled,
                    tutorialStep = if (saved.tutorialCompleted || hasBlocks) {
                        TutorialStep.COMPLETED
                    } else {
                        TutorialStep.TAP_TO_SHOOT
                    }
                )
            }
            startInfinityTickerIfNeeded()
            startDailyCooldownTickerIfNeeded()
        }
    }

    private fun startDailyCooldownTickerIfNeeded() {
        dailyCooldownJob?.cancel()
        val nextAt = _uiState.value.nextDailyRewardAtMs
        if (nextAt <= System.currentTimeMillis()) {
            if (_uiState.value.dailyRewardCooldownSec != 0 || !_uiState.value.dailyRewardAvailableToday) {
                _uiState.update {
                    it.copy(
                        nextDailyRewardAtMs = 0L,
                        dailyRewardCooldownSec = 0,
                        dailyRewardAvailableToday = true,
                        dailyRewardDialog = if (it.dailyRewardDialog.isOpen && it.dailyRewardDialog.alreadyClaimedToday) {
                            it.dailyRewardDialog.copy(alreadyClaimedToday = false)
                        } else {
                            it.dailyRewardDialog
                        }
                    )
                }
            }
            return
        }
        dailyCooldownJob = viewModelScope.launch {
            while (true) {
                val targetMs = _uiState.value.nextDailyRewardAtMs
                val now = System.currentTimeMillis()
                if (targetMs <= now) {
                    _uiState.update {
                        it.copy(
                            nextDailyRewardAtMs = 0L,
                            dailyRewardCooldownSec = 0,
                            dailyRewardAvailableToday = true,
                            dailyRewardDialog = if (it.dailyRewardDialog.isOpen && it.dailyRewardDialog.alreadyClaimedToday) {
                                it.dailyRewardDialog.copy(alreadyClaimedToday = false)
                            } else {
                                it.dailyRewardDialog
                            }
                        )
                    }
                    repository.saveNextDailyRewardAt(0L)
                    break
                }
                val secLeft = ((targetMs - now + 999L) / 1000L).toInt()
                _uiState.update { it.copy(dailyRewardCooldownSec = secLeft) }
                delay(1000L)
            }
        }
    }

    private fun startInfinityTickerIfNeeded() {
        infinityTickerJob?.cancel()
        val untilMs = _uiState.value.infinityHintsUntilMs
        if (untilMs <= System.currentTimeMillis()) {
            if (_uiState.value.infinityHintsRemainingSec != 0 || _uiState.value.infinityHintsUntilMs != 0L) {
                _uiState.update { it.copy(infinityHintsUntilMs = 0L, infinityHintsRemainingSec = 0) }
            }
            return
        }
        infinityTickerJob = viewModelScope.launch {
            while (true) {
                val curUntil = _uiState.value.infinityHintsUntilMs
                val now = System.currentTimeMillis()
                if (curUntil <= now) {
                    _uiState.update { it.copy(infinityHintsUntilMs = 0L, infinityHintsRemainingSec = 0) }
                    persistCurrentState()
                    break
                }
                val secLeft = ((curUntil - now + 999L) / 1000L).toInt()
                _uiState.update { it.copy(infinityHintsRemainingSec = secLeft) }
                delay(1000L)
            }
        }
    }

    private fun isReducedMotion(): Boolean {
        val resolver = getApplication<Application>().contentResolver
        val scale = runCatching {
            Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        return scale == 0f
    }

    fun onLaneHover(col: Int?) {
        val state = _uiState.value
        if (state.isPaused || state.isGameOver || state.adDialog != null ||
            state.dailyRewardDialog.isOpen || state.toolMode != ToolMode.NONE
        ) {
            if (state.hoveredLane != null) {
                _uiState.update { it.copy(hoveredLane = null) }
            }
            return
        }
        _uiState.update { it.copy(hoveredLane = col?.coerceIn(0, BOARD_COLS - 1)) }
    }

    fun shootIntoLane(col: Int) {
        val state = _uiState.value
        if (state.isPaused || state.isGameOver || state.isResolving ||
            state.stageUnlockDialog != null || state.adDialog != null ||
            state.dailyRewardDialog.isOpen || state.collapsingForRestart
        ) {
            return
        }
        if (state.toolMode != ToolMode.NONE) {
            return
        }
        val targetCol = col.coerceIn(0, BOARD_COLS - 1)
        val landingRow = GameEngine.findLandingRow(state.board, targetCol, state.currentShootValue)
        if (landingRow == null) {
            // Do NOT fill a full column; only trigger Game Over if the entire board is full with no playable lane
            if (GameEngine.isBoardCompletelyFull(state.board) &&
                !GameEngine.hasAnyPlayableLane(state.board, state.currentShootValue)
            ) {
                triggerGameOver(targetCol)
            } else {
                soundEngine.playBlocked()
                vibrateLight()
                _uiState.update {
                    it.copy(
                        hoveredLane = null,
                        boardShakeTick = it.boardShakeTick + 1
                    )
                }
                showToast(getApplication<Application>().getString(R.string.lane_full_message), playClickSound = false)
            }
            return
        }

        val isFullColMatch = GameEngine.isFullColumnMatch(state.board, targetCol, state.currentShootValue)

        // Save snapshot for Undo
        previousSnapshot = GameSnapshot(
            board = state.board,
            score = state.score,
            currentShootValue = state.currentShootValue,
            nextShootValue = state.nextShootValue
        )

        val shotValue = state.currentShootValue
        val nextVal = state.nextShootValue
        val upcomingVal = GameEngine.generateNextShootValue(state.lockedTargetStage)

        shotsFiredCount++
        val nextTutorial = when (state.tutorialStep) {
            TutorialStep.TAP_TO_SHOOT -> TutorialStep.CREATE_COMBOS
            TutorialStep.CREATE_COMBOS -> if (shotsFiredCount >= 2) TutorialStep.USE_TOOLS else TutorialStep.CREATE_COMBOS
            TutorialStep.USE_TOOLS -> if (shotsFiredCount >= 3) TutorialStep.COMPLETED else TutorialStep.USE_TOOLS
            TutorialStep.COMPLETED -> TutorialStep.COMPLETED
        }

        soundEngine.playShoot()
        vibrateLight()

        viewModelScope.launch {
            val reduced = isReducedMotion()
            _uiState.update {
                it.copy(
                    activeLane = targetCol,
                    hoveredLane = null,
                    isResolving = true,
                    canUndo = true,
                    currentShootValue = nextVal,
                    nextShootValue = upcomingVal,
                    tutorialStep = nextTutorial,
                    projectile = ProjectileState(
                        value = shotValue,
                        col = targetCol,
                        targetRow = landingRow,
                        isMergingIntoFullCol = isFullColMatch
                    )
                )
            }

            delay(if (reduced) 65L else 370L)

            val placedCell = BlockCell(id = nextBlockId++, value = shotValue)
            var workingBoard = _uiState.value.board
            val priorityIds = mutableListOf<Long>()

            if (isFullColMatch) {
                // Directly merge with bottom-most block in that full column
                val bottomCell = workingBoard[landingRow][targetCol]!!
                val mergedVal = bottomCell.value * 2L
                val upgraded = BlockCell(
                    id = bottomCell.id,
                    value = mergedVal,
                    mergeGeneration = bottomCell.mergeGeneration + 1
                )
                workingBoard = GameEngine.placeBlock(workingBoard, landingRow, targetCol, upgraded)
                priorityIds += upgraded.id
                val scoreGain = mergedVal
                val newScore = _uiState.value.score + scoreGain
                val best = maxOf(_uiState.value.bestScore, newScore)
                soundEngine.playMerge(1)
                vibrateMedium()
                val splashId = nextEffectId++
                val scorePopupId = nextEffectId++
                _uiState.update {
                    it.copy(
                        projectile = null,
                        board = workingBoard,
                        score = newScore,
                        bestScore = best,
                        splashes = it.splashes + SplashEffect(
                            id = splashId,
                            row = landingRow,
                            col = targetCol,
                            value = mergedVal,
                            isVertical = true
                        ),
                        scorePopups = it.scorePopups + ScorePopup(
                            id = scorePopupId,
                            row = landingRow,
                            col = targetCol,
                            points = scoreGain
                        )
                    )
                }
                scheduleClearSplash(splashId, reduced)
                scheduleClearScorePopup(scorePopupId, reduced)
                checkAndCelebrateNewHighScore(newScore)
                delay(if (reduced) 65L else 440L)
                resolveChainMerges(workingBoard, priorityIds, initialCombo = 1)
            } else {
                // Placing without merging does NOT increase score or unlock levels
                workingBoard = GameEngine.placeBlock(workingBoard, landingRow, targetCol, placedCell)
                priorityIds += placedCell.id
                soundEngine.playLand()
                _uiState.update {
                    it.copy(
                        projectile = null,
                        board = workingBoard
                    )
                }
                delay(if (reduced) 45L else 270L)
                resolveChainMerges(workingBoard, priorityIds, initialCombo = 0)
            }
        }
    }

    private suspend fun resolveChainMerges(
        startBoard: List<List<BlockCell?>>,
        initialPriorityIds: List<Long>,
        initialCombo: Int
    ) {
        val reduced = isReducedMotion()
        var board = startBoard
        val priorityIds = initialPriorityIds.toMutableList()
        var combo = initialCombo

        while (true) {
            val step = GameEngine.findAndPerformSingleMerge(
                board = board,
                priorityIds = priorityIds,
                comboNumber = combo + 1,
                nextId = { nextBlockId++ }
            ) ?: break

            combo++
            board = step.nextBoard
            val mergedCell = board[step.mergedAt.row][step.mergedAt.col]
            if (mergedCell != null) {
                priorityIds.add(0, mergedCell.id)
            }

            soundEngine.playMerge(combo)
            vibrateMedium()

            val splashId = nextEffectId++
            val popupId = nextEffectId++
            val scorePopupId = nextEffectId++
            val coinEarned = when {
                combo >= 3 -> 2
                combo == 2 || step.mergedValue >= 64L -> 1
                else -> 0
            }

            val flyingCoin = if (coinEarned > 0) {
                FlyingCoin(
                    id = nextEffectId++,
                    startNormX = (step.mergedAt.col + 0.5f) / BOARD_COLS,
                    startNormY = (step.mergedAt.row + 0.5f) / 7f
                )
            } else null

            _uiState.update { current ->
                val updatedScore = current.score + step.scoreDelta
                val updatedBest = maxOf(current.bestScore, updatedScore)
                current.copy(
                    board = board,
                    score = updatedScore,
                    bestScore = updatedBest,
                    splashes = current.splashes + SplashEffect(
                        id = splashId,
                        row = step.mergedAt.row,
                        col = step.mergedAt.col,
                        value = step.mergedValue,
                        isHorizontal = step.horizontalMerge,
                        isVertical = step.verticalMerge
                    ),
                    comboPopups = if (combo >= 2) {
                        current.comboPopups + ComboPopup(
                            id = popupId,
                            row = step.mergedAt.row,
                            col = step.mergedAt.col,
                            comboCount = combo
                        )
                    } else current.comboPopups,
                    scorePopups = current.scorePopups + ScorePopup(
                        id = scorePopupId,
                        row = step.mergedAt.row,
                        col = step.mergedAt.col,
                        points = step.scoreDelta
                    ),
                    flyingCoins = if (flyingCoin != null) current.flyingCoins + flyingCoin else current.flyingCoins,
                    boardShakeTick = if (combo >= 3) current.boardShakeTick + 1 else current.boardShakeTick
                )
            }

            scheduleClearSplash(splashId, reduced)
            scheduleClearScorePopup(scorePopupId, reduced)
            checkAndCelebrateNewHighScore(_uiState.value.score)
            if (combo >= 2) {
                scheduleClearComboPopup(popupId, reduced)
            }
            if (flyingCoin != null) {
                awardFlyingCoin(flyingCoin.id, coinEarned, reduced)
            }

            delay(if (reduced) 75L else 480L)
        }

        if (combo >= 2) {
            showPraiseBanner(combo)
        }

        // Only unlock new level/stage when a merge actually happened
        val highest = GameEngine.highestValue(board)
        val targetStage = _uiState.value.lockedTargetStage
        if (combo > 0 && highest >= targetStage) {
            val reward = GameEngine.calculateStageReward(targetStage)
            soundEngine.playStageUnlock()
            vibrateStrong()
            _uiState.update {
                it.copy(
                    isResolving = false,
                    lockedTargetStage = targetStage * 2L,
                    stageUnlockDialog = StageUnlockDialog(
                        prevStage = targetStage / 2L,
                        unlockedStage = targetStage,
                        nextStage = targetStage * 2L,
                        coinReward = reward
                    )
                )
            }
        } else {
            _uiState.update { it.copy(isResolving = false) }
            if (GameEngine.isBoardCompletelyFull(board) &&
                !GameEngine.hasAnyPlayableLane(board, _uiState.value.currentShootValue)
            ) {
                triggerGameOver(_uiState.value.activeLane)
                return
            }
        }
        persistCurrentState()
    }

    private fun scheduleClearSplash(splashId: Long, reduced: Boolean) {
        viewModelScope.launch {
            delay(if (reduced) 180L else 700L)
            _uiState.update { state ->
                state.copy(splashes = state.splashes.filterNot { it.id == splashId })
            }
        }
    }

    private fun scheduleClearScorePopup(scorePopupId: Long, reduced: Boolean) {
        viewModelScope.launch {
            delay(if (reduced) 280L else 1020L)
            _uiState.update { state ->
                state.copy(scorePopups = state.scorePopups.filterNot { it.id == scorePopupId })
            }
        }
    }

    private fun scheduleClearComboPopup(popupId: Long, reduced: Boolean) {
        viewModelScope.launch {
            delay(if (reduced) 320L else 1120L)
            _uiState.update { state ->
                state.copy(comboPopups = state.comboPopups.filterNot { it.id == popupId })
            }
        }
    }

    private fun awardFlyingCoin(coinId: Long, amount: Int, reduced: Boolean) {
        viewModelScope.launch {
            delay(if (reduced) 140L else 600L)
            soundEngine.playCoin()
            _uiState.update { state ->
                state.copy(
                    coins = state.coins + amount,
                    coinPulseTick = state.coinPulseTick + 1,
                    flyingCoins = state.flyingCoins.filterNot { it.id == coinId }
                )
            }
            persistCurrentState()
        }
    }

    private fun showPraiseBanner(combo: Int) {
        praiseJob?.cancel()
        val bannerId = nextEffectId++
        soundEngine.playPraise(combo)
        _uiState.update { it.copy(praiseBanner = PraiseBanner(id = bannerId, comboCount = combo)) }
        praiseJob = viewModelScope.launch {
            delay(1150L)
            _uiState.update { state ->
                if (state.praiseBanner?.id == bannerId) state.copy(praiseBanner = null) else state
            }
        }
    }

    fun claimStageUnlockReward() {
        val dialog = _uiState.value.stageUnlockDialog ?: return
        val reward = dialog.coinReward
        soundEngine.playCoin()
        vibrateLight()

        val coinIds = List(5) { nextEffectId++ }
        val flying = coinIds.mapIndexed { idx, id ->
            FlyingCoin(
                id = id,
                startNormX = 0.42f + (idx - 2) * 0.04f,
                startNormY = 0.48f + (idx % 2) * 0.03f
            )
        }
        _uiState.update {
            it.copy(
                stageUnlockDialog = null,
                flyingCoins = it.flyingCoins + flying
            )
        }
        viewModelScope.launch {
            delay(580L)
            _uiState.update { state ->
                state.copy(
                    coins = state.coins + reward,
                    coinPulseTick = state.coinPulseTick + 1,
                    flyingCoins = state.flyingCoins.filterNot { it.id in coinIds }
                )
            }
            persistCurrentState()
        }
    }

    fun dismissStageUnlockWithoutClaim() {
        claimStageUnlockReward()
    }

    private fun checkAndCelebrateNewHighScore(newScore: Long) {
        val state = _uiState.value
        if (state.hasCelebratedHighScoreThisRun || state.runStartingBestScore <= 0L) return
        if (newScore <= state.runStartingBestScore) return

        val bonusCoins = 50
        val bannerId = nextEffectId++
        val coinIds = List(4) { nextEffectId++ }
        val flying = coinIds.mapIndexed { idx, id ->
            FlyingCoin(
                id = id,
                startNormX = 0.36f + idx * 0.08f,
                startNormY = 0.24f + (idx % 2) * 0.04f
            )
        }

        soundEngine.playNewHighScore()
        vibrateStrong()

        _uiState.update {
            it.copy(
                hasCelebratedHighScoreThisRun = true,
                newHighScoreBanner = NewHighScoreBanner(
                    id = bannerId,
                    score = newScore,
                    coinBonus = bonusCoins
                ),
                flyingCoins = it.flyingCoins + flying
            )
        }

        highScoreJob?.cancel()
        highScoreJob = viewModelScope.launch {
            delay(if (isReducedMotion()) 700L else 2100L)
            _uiState.update { current ->
                if (current.newHighScoreBanner?.id == bannerId) {
                    current.copy(newHighScoreBanner = null)
                } else {
                    current
                }
            }
        }

        viewModelScope.launch {
            delay(if (isReducedMotion()) 160L else 580L)
            soundEngine.playCoin()
            _uiState.update { current ->
                current.copy(
                    coins = current.coins + bonusCoins,
                    coinPulseTick = current.coinPulseTick + 1,
                    flyingCoins = current.flyingCoins.filterNot { it.id in coinIds }
                )
            }
            persistCurrentState()
        }
    }

    private fun isInfinityActiveNow(state: GameUiState = _uiState.value): Boolean =
        state.infinityHintsRemainingSec > 0 && state.infinityHintsUntilMs > System.currentTimeMillis()

    fun activateHammerTool() {
        val state = _uiState.value
        if (state.isResolving || state.isPaused || state.isGameOver ||
            state.adDialog != null || state.dailyRewardDialog.isOpen
        ) return
        if (state.toolMode == ToolMode.REMOVE) {
            cancelToolMode()
            return
        }
        if (GameEngine.countBlocks(state.board) == 0) {
            soundEngine.playBlocked()
            vibrateLight()
            showToast(getApplication<Application>().getString(R.string.no_blocks_to_remove), playClickSound = false)
            return
        }
        if (isInfinityActiveNow(state) || state.freeHammerCount > 0) {
            soundEngine.playHintHammerReady()
            vibrateLight()
            _uiState.update {
                it.copy(
                    toolMode = ToolMode.REMOVE,
                    activeToolIsFree = true,
                    swapFirstSelection = null
                )
            }
            return
        }
        if (state.coins < COST_HAMMER) {
            openToolAdPopup(AdRewardTarget.FREE_HAMMER)
            return
        }
        soundEngine.playHintHammerReady()
        vibrateLight()
        _uiState.update {
            it.copy(
                toolMode = ToolMode.REMOVE,
                activeToolIsFree = false,
                swapFirstSelection = null
            )
        }
    }

    fun activateSwapTool() {
        val state = _uiState.value
        if (state.isResolving || state.isPaused || state.isGameOver ||
            state.adDialog != null || state.dailyRewardDialog.isOpen
        ) return
        if (state.toolMode == ToolMode.SWAP) {
            cancelToolMode()
            return
        }
        if (GameEngine.countBlocks(state.board) < 2) {
            soundEngine.playBlocked()
            vibrateLight()
            showToast(getApplication<Application>().getString(R.string.need_two_blocks), playClickSound = false)
            return
        }
        if (isInfinityActiveNow(state) || state.freeSwapCount > 0) {
            soundEngine.playHintSwapReady()
            vibrateLight()
            _uiState.update {
                it.copy(
                    toolMode = ToolMode.SWAP,
                    activeToolIsFree = true,
                    swapFirstSelection = null
                )
            }
            return
        }
        if (state.coins < COST_SWAP) {
            openToolAdPopup(AdRewardTarget.FREE_SWAP)
            return
        }
        soundEngine.playHintSwapReady()
        vibrateLight()
        _uiState.update {
            it.copy(
                toolMode = ToolMode.SWAP,
                activeToolIsFree = false,
                swapFirstSelection = null
            )
        }
    }

    fun useUndoTool() {
        val state = _uiState.value
        if (state.isResolving || state.isPaused || state.isGameOver ||
            state.adDialog != null || state.dailyRewardDialog.isOpen
        ) return
        val snapshot = previousSnapshot
        if (snapshot == null || !state.canUndo) {
            soundEngine.playBlocked()
            vibrateLight()
            showToast(getApplication<Application>().getString(R.string.nothing_to_undo), playClickSound = false)
            return
        }
        if (isInfinityActiveNow(state)) {
            executeUndo(snapshot, isFree = true, consumeFreeCharge = false)
            return
        }
        if (state.freeUndoCount > 0) {
            executeUndo(snapshot, isFree = true, consumeFreeCharge = true)
            return
        }
        if (state.coins < COST_UNDO) {
            openToolAdPopup(AdRewardTarget.FREE_UNDO)
            return
        }
        executeUndo(snapshot, isFree = false, consumeFreeCharge = false)
    }

    private fun executeUndo(
        snapshot: GameSnapshot,
        isFree: Boolean,
        consumeFreeCharge: Boolean = isFree
    ) {
        soundEngine.playUndo()
        vibrateLight()
        previousSnapshot = null
        _uiState.update {
            it.copy(
                board = snapshot.board,
                score = snapshot.score,
                currentShootValue = snapshot.currentShootValue,
                nextShootValue = snapshot.nextShootValue,
                coins = if (isFree) it.coins else (it.coins - COST_UNDO).coerceAtLeast(0),
                freeUndoCount = if (consumeFreeCharge) (it.freeUndoCount - 1).coerceAtLeast(0) else it.freeUndoCount,
                canUndo = false,
                toolMode = ToolMode.NONE,
                activeToolIsFree = false,
                swapFirstSelection = null
            )
        }
        persistCurrentState()
    }

    fun cancelToolMode() {
        soundEngine.playCancel()
        _uiState.update {
            it.copy(
                toolMode = ToolMode.NONE,
                activeToolIsFree = false,
                swapFirstSelection = null
            )
        }
    }

    fun onBlockTappedInToolMode(pos: GridPos) {
        val state = _uiState.value
        val tappedCell = state.board[pos.row][pos.col] ?: return
        val infinityNow = isInfinityActiveNow(state)

        when (state.toolMode) {
            ToolMode.REMOVE -> {
                val updatedBoard = GameEngine.removeBlock(state.board, pos)
                val usedFree = infinityNow || state.activeToolIsFree || state.freeHammerCount > 0
                val consumeCharge = !infinityNow && (state.activeToolIsFree || state.freeHammerCount > 0)
                soundEngine.playHammer()
                vibrateStrong()
                val splashId = nextEffectId++
                _uiState.update {
                    it.copy(
                        board = updatedBoard,
                        coins = if (usedFree) it.coins else (it.coins - COST_HAMMER).coerceAtLeast(0),
                        freeHammerCount = if (consumeCharge) (it.freeHammerCount - 1).coerceAtLeast(0) else it.freeHammerCount,
                        toolMode = ToolMode.NONE,
                        activeToolIsFree = false,
                        isResolving = true,
                        canUndo = false,
                        boardShakeTick = it.boardShakeTick + 1,
                        splashes = it.splashes + SplashEffect(
                            id = splashId,
                            row = pos.row,
                            col = pos.col,
                            value = tappedCell.value,
                            isHorizontal = true,
                            isVertical = true
                        )
                    )
                }
                previousSnapshot = null
                val reduced = isReducedMotion()
                scheduleClearSplash(splashId, reduced)
                viewModelScope.launch {
                    delay(if (reduced) 60L else 360L)
                    val allIds = updatedBoard.flatten().filterNotNull().map { it.id }
                    resolveChainMerges(updatedBoard, allIds, initialCombo = 0)
                }
            }
            ToolMode.SWAP -> {
                val first = state.swapFirstSelection
                if (first == null) {
                    soundEngine.playSwapSelect()
                    vibrateLight()
                    _uiState.update { it.copy(swapFirstSelection = pos) }
                } else if (first == pos) {
                    soundEngine.playCancel()
                    _uiState.update { it.copy(swapFirstSelection = null) }
                } else {
                    val cellA = state.board[first.row][first.col]
                    val cellB = state.board[pos.row][pos.col]
                    val swapped = GameEngine.swapBlocks(state.board, first, pos)
                    val usedFree = infinityNow || state.activeToolIsFree || state.freeSwapCount > 0
                    val consumeCharge = !infinityNow && (state.activeToolIsFree || state.freeSwapCount > 0)
                    soundEngine.playSwap()
                    vibrateMedium()
                    _uiState.update {
                        it.copy(
                            board = swapped,
                            coins = if (usedFree) it.coins else (it.coins - COST_SWAP).coerceAtLeast(0),
                            freeSwapCount = if (consumeCharge) (it.freeSwapCount - 1).coerceAtLeast(0) else it.freeSwapCount,
                            toolMode = ToolMode.NONE,
                            activeToolIsFree = false,
                            swapFirstSelection = null,
                            isResolving = true,
                            canUndo = false
                        )
                    }
                    previousSnapshot = null
                    val reduced = isReducedMotion()
                    viewModelScope.launch {
                        delay(if (reduced) 70L else 440L)
                        val priority = listOfNotNull(cellA?.id, cellB?.id)
                        resolveChainMerges(swapped, priority, initialCombo = 0)
                    }
                }
            }
            ToolMode.NONE -> Unit
        }
    }

    fun openCoinsAdPopup() {
        val state = _uiState.value
        if (state.isResolving || state.isGameOver || state.stageUnlockDialog != null ||
            state.adDialog != null || state.dailyRewardDialog.isOpen
        ) return
        soundEngine.playAdPrompt()
        vibrateLight()
        _uiState.update {
            it.copy(
                adDialog = AdDialogState(
                    target = AdRewardTarget.COINS_200,
                    isWatching = false,
                    secondsRemaining = 3
                ),
                toolMode = ToolMode.NONE,
                activeToolIsFree = false,
                swapFirstSelection = null
            )
        }
    }

    private fun openToolAdPopup(target: AdRewardTarget) {
        soundEngine.playAdPrompt()
        vibrateLight()
        _uiState.update {
            it.copy(
                adDialog = AdDialogState(
                    target = target,
                    isWatching = false,
                    secondsRemaining = 3
                )
            )
        }
    }

    fun watchAdToContinue() {
        val state = _uiState.value
        if (!state.isGameOver || state.adDialog != null) return
        soundEngine.playAdPrompt()
        vibrateLight()
        _uiState.update {
            it.copy(
                adDialog = AdDialogState(
                    target = AdRewardTarget.CONTINUE_GAME,
                    isWatching = true,
                    secondsRemaining = 3
                )
            )
        }
        runAdCountdown(AdRewardTarget.CONTINUE_GAME)
    }

    fun startWatchingAd() {
        val dialog = _uiState.value.adDialog ?: return
        if (dialog.isWatching) return
        soundEngine.playClick()
        _uiState.update {
            it.copy(adDialog = dialog.copy(isWatching = true, secondsRemaining = 3))
        }
        runAdCountdown(dialog.target)
    }

    fun cancelAdDialog() {
        adCountdownJob?.cancel()
        soundEngine.playCancel()
        _uiState.update { it.copy(adDialog = null) }
    }

    private fun runAdCountdown(target: AdRewardTarget) {
        adCountdownJob?.cancel()
        adCountdownJob = viewModelScope.launch {
            val stepMs = if (isReducedMotion()) 320L else 880L
            for (sec in 3 downTo 1) {
                _uiState.update { cur ->
                    val active = cur.adDialog ?: return@launch
                    cur.copy(adDialog = active.copy(isWatching = true, secondsRemaining = sec))
                }
                delay(stepMs)
            }
            grantAdReward(target)
        }
    }

    private fun grantAdReward(target: AdRewardTarget) {
        soundEngine.playAdReward()
        when (target) {
            AdRewardTarget.COINS_200 -> {
                vibrateMedium()
                val coinIds = List(6) { nextEffectId++ }
                val flying = coinIds.mapIndexed { idx, id ->
                    FlyingCoin(
                        id = id,
                        startNormX = 0.35f + (idx % 3) * 0.12f,
                        startNormY = 0.45f + (idx / 3) * 0.06f
                    )
                }
                _uiState.update {
                    it.copy(
                        adDialog = null,
                        flyingCoins = it.flyingCoins + flying
                    )
                }
                viewModelScope.launch {
                    delay(if (isReducedMotion()) 150L else 520L)
                    soundEngine.playCoin()
                    _uiState.update { cur ->
                        cur.copy(
                            coins = cur.coins + 200,
                            coinPulseTick = cur.coinPulseTick + 1,
                            flyingCoins = cur.flyingCoins.filterNot { it.id in coinIds }
                        )
                    }
                    persistCurrentState()
                }
            }
            AdRewardTarget.FREE_HAMMER -> {
                vibrateMedium()
                _uiState.update {
                    it.copy(
                        adDialog = null,
                        freeHammerCount = it.freeHammerCount + 1,
                        toolMode = ToolMode.REMOVE,
                        activeToolIsFree = true,
                        swapFirstSelection = null
                    )
                }
            }
            AdRewardTarget.FREE_SWAP -> {
                vibrateMedium()
                _uiState.update {
                    it.copy(
                        adDialog = null,
                        freeSwapCount = it.freeSwapCount + 1,
                        toolMode = ToolMode.SWAP,
                        activeToolIsFree = true,
                        swapFirstSelection = null
                    )
                }
            }
            AdRewardTarget.FREE_UNDO -> {
                val snapshot = previousSnapshot
                if (snapshot != null && _uiState.value.canUndo) {
                    _uiState.update {
                        it.copy(
                            adDialog = null,
                            freeUndoCount = it.freeUndoCount + 1
                        )
                    }
                    executeUndo(snapshot, isFree = true)
                } else {
                    _uiState.update {
                        it.copy(
                            adDialog = null,
                            freeUndoCount = it.freeUndoCount + 1
                        )
                    }
                }
            }
            AdRewardTarget.CONTINUE_GAME -> {
                vibrateStrong()
                val clearedBoard = GameEngine.clearBottomRowsForContinue(
                    board = _uiState.value.board,
                    rowsToClear = 2
                )
                previousSnapshot = null
                _uiState.update {
                    it.copy(
                        adDialog = null,
                        isGameOver = false,
                        isNewRecord = false,
                        canUndo = false,
                        board = clearedBoard,
                        toolMode = ToolMode.NONE,
                        activeToolIsFree = false,
                        swapFirstSelection = null,
                        boardShakeTick = it.boardShakeTick + 1
                    )
                }
                persistCurrentState()
            }
        }
    }

    fun openDailyRewards() {
        val state = _uiState.value
        if (state.isGameOver || state.stageUnlockDialog != null || state.adDialog != null) return
        soundEngine.playClick()
        vibrateLight()
        _uiState.update {
            it.copy(
                isPaused = false,
                toolMode = ToolMode.NONE,
                activeToolIsFree = false,
                swapFirstSelection = null,
                dailyRewardDialog = DailyRewardDialogState(
                    isOpen = true,
                    alreadyClaimedToday = !it.dailyRewardAvailableToday
                )
            )
        }
    }

    fun closeDailyRewards() {
        val dialog = _uiState.value.dailyRewardDialog
        if (!dialog.isOpen || dialog.isSpinning) return
        soundEngine.playCancel()
        _uiState.update {
            it.copy(dailyRewardDialog = DailyRewardDialogState(isOpen = false))
        }
    }

    fun spinDailyRewardWheel() {
        val state = _uiState.value
        val dialog = state.dailyRewardDialog
        if (!dialog.isOpen || dialog.isSpinning || dialog.alreadyClaimedToday || dialog.wonReward != null) return
        val targetIdx = Random.nextInt(DAILY_REWARD_SLICES.size)
        soundEngine.playClick()
        vibrateLight()
        _uiState.update {
            it.copy(
                dailyRewardDialog = dialog.copy(
                    isSpinning = true,
                    targetSliceIndex = targetIdx,
                    wonReward = null
                )
            )
        }
    }

    fun onDailyWheelTick() {
        soundEngine.playWheelTick()
    }

    fun onDailyWheelFinished(sliceIndex: Int) {
        val reward = DAILY_REWARD_SLICES.getOrNull(sliceIndex)?.type ?: return
        soundEngine.playDailyRewardWin()
        vibrateStrong()
        _uiState.update {
            it.copy(
                dailyRewardDialog = it.dailyRewardDialog.copy(
                    isSpinning = false,
                    wonReward = reward
                )
            )
        }
    }

    fun claimDailyReward() {
        val state = _uiState.value
        val reward = state.dailyRewardDialog.wonReward ?: return
        val nowMs = System.currentTimeMillis()
        val nextRewardAt = nowMs + DAILY_REWARD_COOLDOWN_MS
        val cooldownSec = (DAILY_REWARD_COOLDOWN_MS / 1000L).toInt()
        soundEngine.playCoin()
        vibrateMedium()

        var coinGain = 0
        var addUndo = 0
        var addSwap = 0
        var addHammer = 0
        var newInfinityUntil = state.infinityHintsUntilMs

        when (reward) {
            DailyRewardType.COINS_100 -> coinGain = 100
            DailyRewardType.COINS_200 -> coinGain = 200
            DailyRewardType.COINS_300 -> coinGain = 300
            DailyRewardType.COINS_500 -> coinGain = 500
            DailyRewardType.FREE_UNDO_2 -> addUndo = 2
            DailyRewardType.FREE_SWAP_2 -> addSwap = 2
            DailyRewardType.FREE_HAMMER_2 -> addHammer = 2
            DailyRewardType.INFINITY_HINTS_15M -> {
                val base = maxOf(nowMs, state.infinityHintsUntilMs)
                newInfinityUntil = base + INFINITY_HINTS_DURATION_MS
            }
        }

        val coinIds = if (coinGain > 0) List(6) { nextEffectId++ } else emptyList()
        val flying = coinIds.mapIndexed { idx, id ->
            FlyingCoin(
                id = id,
                startNormX = 0.34f + (idx % 3) * 0.13f,
                startNormY = 0.44f + (idx / 3) * 0.06f
            )
        }
        val remSec = if (newInfinityUntil > nowMs) {
            ((newInfinityUntil - nowMs + 999L) / 1000L).toInt()
        } else 0

        _uiState.update {
            it.copy(
                dailyRewardAvailableToday = false,
                nextDailyRewardAtMs = nextRewardAt,
                dailyRewardCooldownSec = cooldownSec,
                dailyRewardDialog = DailyRewardDialogState(isOpen = false),
                freeHammerCount = it.freeHammerCount + addHammer,
                freeSwapCount = it.freeSwapCount + addSwap,
                freeUndoCount = it.freeUndoCount + addUndo,
                infinityHintsUntilMs = newInfinityUntil,
                infinityHintsRemainingSec = remSec,
                flyingCoins = it.flyingCoins + flying
            )
        }

        if (reward == DailyRewardType.INFINITY_HINTS_15M) {
            startInfinityTickerIfNeeded()
        }
        startDailyCooldownTickerIfNeeded()

        viewModelScope.launch {
            repository.saveNextDailyRewardAt(nextRewardAt)
            if (coinGain > 0) {
                delay(if (isReducedMotion()) 150L else 520L)
                soundEngine.playCoin()
                _uiState.update { cur ->
                    cur.copy(
                        coins = cur.coins + coinGain,
                        coinPulseTick = cur.coinPulseTick + 1,
                        flyingCoins = cur.flyingCoins.filterNot { it.id in coinIds }
                    )
                }
            }
            persistCurrentState()
        }
    }

    fun togglePause() {
        val state = _uiState.value
        if (state.isGameOver || state.stageUnlockDialog != null ||
            state.adDialog != null || state.dailyRewardDialog.isOpen
        ) return
        soundEngine.playClick()
        _uiState.update {
            it.copy(
                isPaused = !it.isPaused,
                toolMode = ToolMode.NONE,
                activeToolIsFree = false,
                swapFirstSelection = null
            )
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.enabled = next
        if (next) soundEngine.playClick()
        _uiState.update { it.copy(soundEnabled = next) }
        persistCurrentState()
    }

    fun toggleVibration() {
        val next = !_uiState.value.vibrationEnabled
        _uiState.update { it.copy(vibrationEnabled = next) }
        if (next) vibrateLight()
        persistCurrentState()
    }

    fun restartGame() {
        soundEngine.playClick()
        vibrateLight()
        previousSnapshot = null
        adCountdownJob?.cancel()
        highScoreJob?.cancel()
        val hadBlocks = GameEngine.countBlocks(_uiState.value.board) > 0
        if (hadBlocks) {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        isPaused = false,
                        isGameOver = false,
                        adDialog = null,
                        collapsingForRestart = true,
                        toolMode = ToolMode.NONE,
                        activeToolIsFree = false,
                        swapFirstSelection = null
                    )
                }
                delay(if (isReducedMotion()) 80L else 280L)
                resetToFreshBoard()
            }
        } else {
            resetToFreshBoard()
        }
    }

    private fun resetToFreshBoard() {
        _uiState.update {
            it.copy(
                board = GameEngine.emptyBoard(),
                score = 0L,
                runStartingBestScore = it.bestScore,
                hasCelebratedHighScoreThisRun = false,
                newHighScoreBanner = null,
                currentShootValue = 2L,
                nextShootValue = 4L,
                activeLane = 2,
                hoveredLane = null,
                projectile = null,
                isResolving = false,
                toolMode = ToolMode.NONE,
                activeToolIsFree = false,
                swapFirstSelection = null,
                canUndo = false,
                isPaused = false,
                isGameOver = false,
                isNewRecord = false,
                adDialog = null,
                stageUnlockDialog = null,
                splashes = emptyList(),
                comboPopups = emptyList(),
                scorePopups = emptyList(),
                praiseBanner = null,
                collapsingForRestart = false
            )
        }
        persistCurrentState()
    }

    private fun triggerGameOver(col: Int) {
        soundEngine.playGameOver()
        vibrateStrong()
        val state = _uiState.value
        val isNewRec = state.score > 0L && state.score >= state.bestScore
        _uiState.update {
            it.copy(
                activeLane = col,
                hoveredLane = null,
                isGameOver = true,
                isNewRecord = isNewRec,
                boardShakeTick = it.boardShakeTick + 1,
                toolMode = ToolMode.NONE,
                activeToolIsFree = false,
                swapFirstSelection = null
            )
        }
        persistCurrentState()
    }

    private fun showToast(message: String, playClickSound: Boolean = true) {
        toastJob?.cancel()
        if (playClickSound) soundEngine.playClick()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(1500L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun persistCurrentState() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveState(
                bestScore = state.bestScore,
                coins = state.coins,
                lockedTargetStage = state.lockedTargetStage,
                soundEnabled = state.soundEnabled,
                vibrationEnabled = state.vibrationEnabled,
                tutorialStep = state.tutorialStep,
                score = state.score,
                currentShoot = state.currentShootValue,
                nextShoot = state.nextShootValue,
                board = state.board,
                isGameOver = state.isGameOver,
                freeHammerCount = state.freeHammerCount,
                freeSwapCount = state.freeSwapCount,
                freeUndoCount = state.freeUndoCount,
                infinityHintsUntilMs = state.infinityHintsUntilMs
            )
        }
    }

    private fun vibrateLight() = triggerHaptic(18L, 80)
    private fun vibrateMedium() = triggerHaptic(28L, 140)
    private fun vibrateStrong() = triggerHaptic(48L, 220)

    @Suppress("DEPRECATION")
    private fun triggerHaptic(durationMs: Long, amplitude: Int) {
        if (!_uiState.value.vibrationEnabled) return
        val app = getApplication<Application>()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val vibrator = app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                val vibrator = app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                vibrator.vibrate(durationMs)
            }
        }
    }
}
