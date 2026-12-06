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
import com.example.model.BOARD_COLS
import com.example.model.BlockCell
import com.example.model.COST_HAMMER
import com.example.model.COST_SWAP
import com.example.model.COST_UNDO
import com.example.model.ComboPopup
import com.example.model.FlyingCoin
import com.example.model.GameSnapshot
import com.example.model.GameUiState
import com.example.model.GridPos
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
            _uiState.update {
                it.copy(
                    board = initialBoard,
                    score = if (hasBlocks) saved.savedScore else 0L,
                    bestScore = saved.bestScore,
                    coins = saved.coins,
                    lockedTargetStage = saved.lockedTargetStage,
                    currentShootValue = if (hasBlocks && saved.savedCurrentShoot in listOf(2L, 4L, 8L, 16L, 32L)) {
                        saved.savedCurrentShoot
                    } else 2L,
                    nextShootValue = if (hasBlocks && saved.savedNextShoot in listOf(2L, 4L, 8L, 16L, 32L)) {
                        saved.savedNextShoot
                    } else 4L,
                    soundEnabled = saved.soundEnabled,
                    vibrationEnabled = saved.vibrationEnabled,
                    tutorialStep = if (saved.tutorialCompleted || hasBlocks) {
                        TutorialStep.COMPLETED
                    } else {
                        TutorialStep.TAP_TO_SHOOT
                    }
                )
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
        if (state.isPaused || state.isGameOver || state.toolMode != ToolMode.NONE) {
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
            state.stageUnlockDialog != null || state.collapsingForRestart
        ) {
            return
        }
        if (state.toolMode != ToolMode.NONE) {
            return
        }
        val targetCol = col.coerceIn(0, BOARD_COLS - 1)
        val landingRow = GameEngine.findLandingRow(state.board, targetCol, state.currentShootValue)
        if (landingRow == null) {
            // Column full and bottom doesn't match -> Game Over
            triggerGameOver(targetCol)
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

            delay(if (reduced) 55L else 220L)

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
                delay(if (reduced) 55L else 240L)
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
                delay(if (reduced) 35L else 120L)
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
            if (combo >= 2) {
                scheduleClearComboPopup(popupId, reduced)
            }
            if (flyingCoin != null) {
                awardFlyingCoin(flyingCoin.id, coinEarned, reduced)
            }

            delay(if (reduced) 65L else 270L)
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
        }
        persistCurrentState()
    }

    private fun scheduleClearSplash(splashId: Long, reduced: Boolean) {
        viewModelScope.launch {
            delay(if (reduced) 160L else 520L)
            _uiState.update { state ->
                state.copy(splashes = state.splashes.filterNot { it.id == splashId })
            }
        }
    }

    private fun scheduleClearScorePopup(scorePopupId: Long, reduced: Boolean) {
        viewModelScope.launch {
            delay(if (reduced) 260L else 820L)
            _uiState.update { state ->
                state.copy(scorePopups = state.scorePopups.filterNot { it.id == scorePopupId })
            }
        }
    }

    private fun scheduleClearComboPopup(popupId: Long, reduced: Boolean) {
        viewModelScope.launch {
            delay(if (reduced) 300L else 900L)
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

    fun activateHammerTool() {
        val state = _uiState.value
        if (state.isResolving || state.isPaused || state.isGameOver) return
        if (state.toolMode == ToolMode.REMOVE) {
            cancelToolMode()
            return
        }
        if (state.coins < COST_HAMMER) {
            showToast(getApplication<Application>().getString(R.string.not_enough_coins))
            return
        }
        if (GameEngine.countBlocks(state.board) == 0) return
        soundEngine.playClick()
        _uiState.update { it.copy(toolMode = ToolMode.REMOVE, swapFirstSelection = null) }
    }

    fun activateSwapTool() {
        val state = _uiState.value
        if (state.isResolving || state.isPaused || state.isGameOver) return
        if (state.toolMode == ToolMode.SWAP) {
            cancelToolMode()
            return
        }
        if (state.coins < COST_SWAP) {
            showToast(getApplication<Application>().getString(R.string.not_enough_coins))
            return
        }
        if (GameEngine.countBlocks(state.board) < 2) {
            showToast(getApplication<Application>().getString(R.string.need_two_blocks))
            return
        }
        soundEngine.playClick()
        _uiState.update { it.copy(toolMode = ToolMode.SWAP, swapFirstSelection = null) }
    }

    fun useUndoTool() {
        val state = _uiState.value
        if (state.isResolving || state.isPaused || state.isGameOver) return
        val snapshot = previousSnapshot
        if (snapshot == null || !state.canUndo) {
            showToast(getApplication<Application>().getString(R.string.nothing_to_undo))
            return
        }
        if (state.coins < COST_UNDO) {
            showToast(getApplication<Application>().getString(R.string.not_enough_coins))
            return
        }
        soundEngine.playClick()
        vibrateLight()
        previousSnapshot = null
        _uiState.update {
            it.copy(
                board = snapshot.board,
                score = snapshot.score,
                currentShootValue = snapshot.currentShootValue,
                nextShootValue = snapshot.nextShootValue,
                coins = it.coins - COST_UNDO,
                canUndo = false,
                toolMode = ToolMode.NONE,
                swapFirstSelection = null
            )
        }
        persistCurrentState()
    }

    fun cancelToolMode() {
        soundEngine.playClick()
        _uiState.update { it.copy(toolMode = ToolMode.NONE, swapFirstSelection = null) }
    }

    fun onBlockTappedInToolMode(pos: GridPos) {
        val state = _uiState.value
        val tappedCell = state.board[pos.row][pos.col] ?: return

        when (state.toolMode) {
            ToolMode.REMOVE -> {
                val updatedBoard = GameEngine.removeBlock(state.board, pos)
                soundEngine.playHammer()
                vibrateStrong()
                val splashId = nextEffectId++
                _uiState.update {
                    it.copy(
                        board = updatedBoard,
                        coins = (it.coins - COST_HAMMER).coerceAtLeast(0),
                        toolMode = ToolMode.NONE,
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
                scheduleClearSplash(splashId, isReducedMotion())
                viewModelScope.launch {
                    delay(200L)
                    val allIds = updatedBoard.flatten().filterNotNull().map { it.id }
                    resolveChainMerges(updatedBoard, allIds, initialCombo = 0)
                }
            }
            ToolMode.SWAP -> {
                val first = state.swapFirstSelection
                if (first == null) {
                    soundEngine.playClick()
                    vibrateLight()
                    _uiState.update { it.copy(swapFirstSelection = pos) }
                } else if (first == pos) {
                    soundEngine.playClick()
                    _uiState.update { it.copy(swapFirstSelection = null) }
                } else {
                    val cellA = state.board[first.row][first.col]
                    val cellB = state.board[pos.row][pos.col]
                    val swapped = GameEngine.swapBlocks(state.board, first, pos)
                    soundEngine.playMerge(1)
                    vibrateMedium()
                    _uiState.update {
                        it.copy(
                            board = swapped,
                            coins = (it.coins - COST_SWAP).coerceAtLeast(0),
                            toolMode = ToolMode.NONE,
                            swapFirstSelection = null,
                            isResolving = true,
                            canUndo = false
                        )
                    }
                    previousSnapshot = null
                    viewModelScope.launch {
                        delay(260L)
                        val priority = listOfNotNull(cellA?.id, cellB?.id)
                        resolveChainMerges(swapped, priority, initialCombo = 0)
                    }
                }
            }
            ToolMode.NONE -> Unit
        }
    }

    fun togglePause() {
        val state = _uiState.value
        if (state.isGameOver || state.stageUnlockDialog != null) return
        soundEngine.playClick()
        _uiState.update { it.copy(isPaused = !it.isPaused, toolMode = ToolMode.NONE, swapFirstSelection = null) }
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
        val hadBlocks = GameEngine.countBlocks(_uiState.value.board) > 0
        if (hadBlocks) {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        isPaused = false,
                        isGameOver = false,
                        collapsingForRestart = true,
                        toolMode = ToolMode.NONE,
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
                currentShootValue = 2L,
                nextShootValue = 4L,
                activeLane = 2,
                hoveredLane = null,
                projectile = null,
                isResolving = false,
                toolMode = ToolMode.NONE,
                swapFirstSelection = null,
                canUndo = false,
                isPaused = false,
                isGameOver = false,
                isNewRecord = false,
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
                swapFirstSelection = null
            )
        }
        persistCurrentState()
    }

    private fun showToast(message: String) {
        toastJob?.cancel()
        soundEngine.playClick()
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
                isGameOver = state.isGameOver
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
