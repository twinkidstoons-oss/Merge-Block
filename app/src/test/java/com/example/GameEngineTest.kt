package com.example

import com.example.engine.GameEngine
import com.example.model.BOARD_ROWS
import com.example.model.BlockCell
import com.example.model.GridPos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun verticalChainMergeCollapsesUpward() {
        var nextId = 1L
        var board = GameEngine.emptyBoard()
        board = GameEngine.placeBlock(board, 0, 2, BlockCell(nextId++, 16L))
        board = GameEngine.placeBlock(board, 1, 2, BlockCell(nextId++, 8L))
        board = GameEngine.placeBlock(board, 2, 2, BlockCell(nextId++, 4L))

        val landingRow = GameEngine.findLandingRow(board, 2, 4L)
        assertEquals(3, landingRow)

        val shotBlock = BlockCell(nextId++, 4L)
        board = GameEngine.placeBlock(board, 3, 2, shotBlock)

        val priority = mutableListOf(shotBlock.id)
        var combo = 0
        while (true) {
            val step = GameEngine.findAndPerformSingleMerge(board, priority, combo + 1) { nextId++ } ?: break
            combo++
            board = step.nextBoard
            board[step.mergedAt.row][step.mergedAt.col]?.id?.let { priority.add(0, it) }
        }

        assertEquals(3, combo)
        assertEquals(32L, board[0][2]?.value)
        assertNull(board[1][2])
        assertNull(board[2][2])
        assertNull(board[3][2])
    }

    @Test
    fun threeWayHorizontalMergeProducesQuadrupleValue() {
        var nextId = 1L
        var board = GameEngine.emptyBoard()
        board = GameEngine.placeBlock(board, 0, 1, BlockCell(nextId++, 32L))
        board = GameEngine.placeBlock(board, 0, 3, BlockCell(nextId++, 32L))
        val center = BlockCell(nextId++, 32L)
        board = GameEngine.placeBlock(board, 0, 2, center)

        val step = GameEngine.findAndPerformSingleMerge(board, listOf(center.id), 1) { nextId++ }
        assertNotNull(step)
        assertEquals(128L, step!!.mergedValue)
        assertEquals(GridPos(0, 2), step.mergedAt)
        assertNull(step.nextBoard[0][1])
        assertNull(step.nextBoard[0][3])
    }

    @Test
    fun fullColumnAcceptsMatchingBottomBlockAndRejectsMismatch() {
        var nextId = 1L
        var board = GameEngine.emptyBoard()
        for (r in 0 until BOARD_ROWS) {
            val value = if (r == BOARD_ROWS - 1) 8L else (1L shl (r + 1))
            board = GameEngine.placeBlock(board, r, 0, BlockCell(nextId++, value))
        }

        assertNull(GameEngine.findLandingRow(board, 0, 16L))
        assertEquals(BOARD_ROWS - 1, GameEngine.findLandingRow(board, 0, 8L))
        assertTrue(GameEngine.isFullColumnMatch(board, 0, 8L))
    }

    @Test
    fun removeBlockAppliesUpwardGravityAndSwapWorks() {
        var nextId = 1L
        var board = GameEngine.emptyBoard()
        board = GameEngine.placeBlock(board, 0, 1, BlockCell(nextId++, 16L))
        board = GameEngine.placeBlock(board, 1, 1, BlockCell(nextId++, 8L))
        board = GameEngine.placeBlock(board, 0, 3, BlockCell(nextId++, 64L))

        val afterRemove = GameEngine.removeBlock(board, GridPos(0, 1))
        assertEquals(8L, afterRemove[0][1]?.value)
        assertNull(afterRemove[1][1])

        val afterSwap = GameEngine.swapBlocks(afterRemove, GridPos(0, 1), GridPos(0, 3))
        assertEquals(64L, afterSwap[0][1]?.value)
        assertEquals(8L, afterSwap[0][3]?.value)
    }

    @Test
    fun stageRewardScalesByFiveCoinsPerStage() {
        assertEquals(50, GameEngine.calculateStageReward(512L))
        assertEquals(55, GameEngine.calculateStageReward(1024L))
        assertEquals(60, GameEngine.calculateStageReward(2048L))
    }

    @Test
    fun shooterValueNeverExceeds32AcrossStages() {
        val allowed = setOf(2L, 4L, 8L, 16L, 32L)
        for (stage in listOf(512L, 1024L, 2048L, 4096L, 8192L)) {
            repeat(200) {
                val spawned = GameEngine.generateNextShootValue(stage)
                assertTrue("Unexpected spawn $spawned at stage $stage", spawned in allowed)
            }
        }
    }

    @Test
    fun nonMatchingPlacementProducesNoMerge() {
        var nextId = 1L
        var board = GameEngine.emptyBoard()
        board = GameEngine.placeBlock(board, 0, 0, BlockCell(nextId++, 2L))
        val placed = BlockCell(nextId++, 4L)
        board = GameEngine.placeBlock(board, 1, 0, placed)

        val step = GameEngine.findAndPerformSingleMerge(board, listOf(placed.id), 1) { nextId++ }
        assertNull(step)
    }

    @Test
    fun singleFullColumnDoesNotMeanBoardCompletelyFull() {
        var nextId = 1L
        var board = GameEngine.emptyBoard()
        for (r in 0 until BOARD_ROWS) {
            board = GameEngine.placeBlock(board, r, 0, BlockCell(nextId++, if (r % 2 == 0) 2L else 4L))
        }

        assertTrue(GameEngine.isColumnFull(board, 0))
        org.junit.Assert.assertFalse(GameEngine.isBoardCompletelyFull(board))
        assertTrue(GameEngine.hasAnyPlayableLane(board, 8L))
    }

    @Test
    fun completelyFullBoardDetectsStuckVsPlayableAndClearsBottomRowsOnContinue() {
        var nextId = 1L
        var board = GameEngine.emptyBoard()
        for (c in 0 until com.example.model.BOARD_COLS) {
            for (r in 0 until BOARD_ROWS) {
                val valChoice = if ((r + c) % 2 == 0) 4L else 8L
                board = GameEngine.placeBlock(board, r, c, BlockCell(nextId++, valChoice))
            }
        }

        assertTrue(GameEngine.isBoardCompletelyFull(board))
        org.junit.Assert.assertFalse(GameEngine.hasAnyPlayableLane(board, 16L))
        assertTrue(GameEngine.hasAnyPlayableLane(board, 8L))

        val resumed = GameEngine.clearBottomRowsForContinue(board, rowsToClear = 2)
        org.junit.Assert.assertFalse(GameEngine.isBoardCompletelyFull(resumed))
        for (c in 0 until com.example.model.BOARD_COLS) {
            assertEquals(BOARD_ROWS - 2, GameEngine.columnHeight(resumed, c))
        }
    }

    @Test
    fun dailyRewardsWheelContainsAllRequestedRewards() {
        val types = com.example.model.DAILY_REWARD_SLICES.map { it.type }.toSet()
        assertEquals(8, com.example.model.DAILY_REWARD_SLICES.size)
        assertTrue(com.example.model.DailyRewardType.COINS_100 in types)
        assertTrue(com.example.model.DailyRewardType.COINS_200 in types)
        assertTrue(com.example.model.DailyRewardType.COINS_300 in types)
        assertTrue(com.example.model.DailyRewardType.COINS_500 in types)
        assertTrue(com.example.model.DailyRewardType.INFINITY_HINTS_15M in types)
        assertTrue(com.example.model.DailyRewardType.FREE_SWAP_2 in types)
        assertTrue(com.example.model.DailyRewardType.FREE_UNDO_2 in types)
        assertTrue(com.example.model.DailyRewardType.FREE_HAMMER_2 in types)
        assertEquals(15L * 60L * 1000L, com.example.model.INFINITY_HINTS_DURATION_MS)
        assertEquals(6L * 60L * 60L * 1000L, com.example.model.DAILY_REWARD_COOLDOWN_MS)
    }
}
