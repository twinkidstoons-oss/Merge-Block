package com.example.engine

import com.example.model.BOARD_COLS
import com.example.model.BOARD_ROWS
import com.example.model.BlockCell
import com.example.model.GridPos
import kotlin.random.Random

data class MergeStepResult(
    val nextBoard: List<List<BlockCell?>>,
    val mergedAt: GridPos,
    val mergedValue: Long,
    val scoreDelta: Long,
    val horizontalMerge: Boolean,
    val verticalMerge: Boolean,
    val clearedNeighbors: List<GridPos>
)

object GameEngine {

    fun emptyBoard(): List<List<BlockCell?>> =
        List(BOARD_ROWS) { List(BOARD_COLS) { null } }

    fun findLandingRow(board: List<List<BlockCell?>>, col: Int, incomingValue: Long): Int? {
        if (col !in 0 until BOARD_COLS) return null
        for (r in 0 until BOARD_ROWS) {
            if (board[r][col] == null) {
                return r
            }
        }
        // Full column: allow if bottom-most cell matches incomingValue so it merges immediately
        val bottomCell = board[BOARD_ROWS - 1][col]
        return if (bottomCell != null && bottomCell.value == incomingValue) {
            BOARD_ROWS - 1
        } else {
            null
        }
    }

    fun isFullColumnMatch(board: List<List<BlockCell?>>, col: Int, incomingValue: Long): Boolean {
        if (col !in 0 until BOARD_COLS) return false
        val allFilled = (0 until BOARD_ROWS).all { board[it][col] != null }
        if (!allFilled) return false
        return board[BOARD_ROWS - 1][col]?.value == incomingValue
    }

    fun findPreviewLandingRow(board: List<List<BlockCell?>>, col: Int): Int? {
        if (col !in 0 until BOARD_COLS) return null
        for (r in 0 until BOARD_ROWS) {
            if (board[r][col] == null) return r
        }
        return null
    }

    /**
     * Returns positions of existing blocks orthogonal to the preview landing slot that match [incomingValue].
     */
    fun findMatchingPreviewNeighbors(
        board: List<List<BlockCell?>>,
        col: Int,
        incomingValue: Long
    ): Set<GridPos> {
        val landingRow = findLandingRow(board, col, incomingValue) ?: return emptySet()
        if (isFullColumnMatch(board, col, incomingValue)) {
            return setOf(GridPos(BOARD_ROWS - 1, col))
        }
        val matches = mutableSetOf<GridPos>()
        val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, dc) in dirs) {
            val nr = landingRow + dr
            val nc = col + dc
            if (nr in 0 until BOARD_ROWS && nc in 0 until BOARD_COLS) {
                if (board[nr][nc]?.value == incomingValue) {
                    matches += GridPos(nr, nc)
                }
            }
        }
        return matches
    }

    fun placeBlock(
        board: List<List<BlockCell?>>,
        row: Int,
        col: Int,
        block: BlockCell
    ): List<List<BlockCell?>> {
        val mutable = board.map { it.toMutableList() }
        mutable[row][col] = block
        return mutable.map { it.toList() }
    }

    fun applyUpwardGravity(board: List<List<BlockCell?>>): Pair<List<List<BlockCell?>>, Map<Long, GridPos>> {
        val mutable = MutableList(BOARD_ROWS) { MutableList<BlockCell?>(BOARD_COLS) { null } }
        val newPositions = mutableMapOf<Long, GridPos>()
        for (c in 0 until BOARD_COLS) {
            var writeRow = 0
            for (r in 0 until BOARD_ROWS) {
                val cell = board[r][c]
                if (cell != null) {
                    mutable[writeRow][c] = cell
                    newPositions[cell.id] = GridPos(writeRow, c)
                    writeRow++
                }
            }
        }
        return mutable.map { it.toList() } to newPositions
    }

    /**
     * Executes a single merge step prioritizing [priorityIds] (e.g., recently landed/merged blocks)
     * so chain reactions radiate outward from the active move just like X2 Blocks.
     */
    fun findAndPerformSingleMerge(
        board: List<List<BlockCell?>>,
        priorityIds: List<Long>,
        comboNumber: Int,
        nextId: () -> Long
    ): MergeStepResult? {
        val candidates = buildList {
            for (id in priorityIds) {
                findCellById(board, id)?.let { add(it) }
            }
            for (r in 0 until BOARD_ROWS) {
                for (c in 0 until BOARD_COLS) {
                    val pos = GridPos(r, c)
                    if (!contains(pos) && board[r][c] != null) {
                        add(pos)
                    }
                }
            }
        }

        val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for (pos in candidates) {
            val center = board[pos.row][pos.col] ?: continue
            val matching = mutableListOf<GridPos>()
            var hasHorizontal = false
            var hasVertical = false
            for ((dr, dc) in dirs) {
                val nr = pos.row + dr
                val nc = pos.col + dc
                if (nr in 0 until BOARD_ROWS && nc in 0 until BOARD_COLS) {
                    val neighbor = board[nr][nc]
                    if (neighbor != null && neighbor.value == center.value) {
                        matching += GridPos(nr, nc)
                        if (dr == 0) hasHorizontal = true else hasVertical = true
                    }
                }
            }
            if (matching.isNotEmpty()) {
                val newValue = center.value * (1L shl matching.size)
                val mutable = board.map { it.toMutableList() }
                for (m in matching) {
                    mutable[m.row][m.col] = null
                }
                val mergedCell = BlockCell(
                    id = center.id,
                    value = newValue,
                    mergeGeneration = center.mergeGeneration + 1
                )
                mutable[pos.row][pos.col] = mergedCell

                val (settledBoard, newPositions) = applyUpwardGravity(mutable.map { it.toList() })
                val finalPos = newPositions[mergedCell.id] ?: pos
                val scoreDelta = newValue * comboNumber.coerceAtLeast(1)

                return MergeStepResult(
                    nextBoard = settledBoard,
                    mergedAt = finalPos,
                    mergedValue = newValue,
                    scoreDelta = scoreDelta,
                    horizontalMerge = hasHorizontal,
                    verticalMerge = hasVertical,
                    clearedNeighbors = matching
                )
            }
        }
        return null
    }

    fun removeBlock(board: List<List<BlockCell?>>, pos: GridPos): List<List<BlockCell?>> {
        val mutable = board.map { it.toMutableList() }
        mutable[pos.row][pos.col] = null
        return applyUpwardGravity(mutable.map { it.toList() }).first
    }

    fun swapBlocks(board: List<List<BlockCell?>>, a: GridPos, b: GridPos): List<List<BlockCell?>> {
        val mutable = board.map { it.toMutableList() }
        val temp = mutable[a.row][a.col]
        mutable[a.row][a.col] = mutable[b.row][b.col]
        mutable[b.row][b.col] = temp
        return mutable.map { it.toList() }
    }

    fun countBlocks(board: List<List<BlockCell?>>): Int =
        board.sumOf { row -> row.count { it != null } }

    fun highestValue(board: List<List<BlockCell?>>): Long =
        board.flatten().filterNotNull().maxOfOrNull { it.value } ?: 0L

    fun columnHeight(board: List<List<BlockCell?>>, col: Int): Int =
        (0 until BOARD_ROWS).count { board[it][col] != null }

    fun isColumnFull(board: List<List<BlockCell?>>, col: Int): Boolean =
        columnHeight(board, col) >= BOARD_ROWS

    fun isBoardCompletelyFull(board: List<List<BlockCell?>>): Boolean =
        (0 until BOARD_COLS).all { col -> isColumnFull(board, col) }

    fun hasAnyPlayableLane(board: List<List<BlockCell?>>, incomingValue: Long): Boolean =
        (0 until BOARD_COLS).any { col -> findLandingRow(board, col, incomingValue) != null }

    fun clearBottomRowsForContinue(
        board: List<List<BlockCell?>>,
        rowsToClear: Int = 2
    ): List<List<BlockCell?>> {
        val mutable = board.map { it.toMutableList() }
        val startClear = (BOARD_ROWS - rowsToClear).coerceAtLeast(0)
        for (r in startClear until BOARD_ROWS) {
            for (c in 0 until BOARD_COLS) {
                mutable[r][c] = null
            }
        }
        return applyUpwardGravity(mutable.map { it.toList() }).first
    }

    fun generateNextShootValue(lockedTargetStage: Long, random: Random = Random): Long {
        val pool = listOf(
            2L, 2L, 2L, 2L,
            4L, 4L, 4L,
            8L, 8L, 8L,
            16L, 16L,
            32L
        )
        return pool[random.nextInt(pool.size)]
    }

    fun calculateStageReward(unlockedStage: Long): Int {
        var stage = unlockedStage
        var stepsFrom512 = 0
        while (stage > 512L) {
            stage /= 2L
            stepsFrom512++
        }
        return 50 + stepsFrom512 * 5
    }

    private fun findCellById(board: List<List<BlockCell?>>, id: Long): GridPos? {
        for (r in 0 until BOARD_ROWS) {
            for (c in 0 until BOARD_COLS) {
                if (board[r][c]?.id == id) return GridPos(r, c)
            }
        }
        return null
    }
}
