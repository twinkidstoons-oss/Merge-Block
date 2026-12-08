package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BOARD_COLS
import com.example.model.BOARD_ROWS
import com.example.model.BlockCell
import com.example.model.INITIAL_COINS
import com.example.model.TutorialStep
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "block_shot_prefs")

data class PersistedGameData(
    val bestScore: Long = 0L,
    val coins: Int = INITIAL_COINS,
    val lockedTargetStage: Long = 512L,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val tutorialCompleted: Boolean = false,
    val savedScore: Long = 0L,
    val savedCurrentShoot: Long = 2L,
    val savedNextShoot: Long = 4L,
    val savedBoard: List<List<BlockCell?>>? = null,
    val nextDailyRewardAtMs: Long = 0L,
    val infinityHintsUntilMs: Long = 0L,
    val freeHammerCount: Int = 0,
    val freeSwapCount: Int = 0,
    val freeUndoCount: Int = 0
)

class GameRepository(private val context: Context) {

    private object Keys {
        val BEST_SCORE = longPreferencesKey("best_score")
        val COINS = intPreferencesKey("coins")
        val LOCKED_STAGE = longPreferencesKey("locked_stage")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val TUTORIAL_DONE = booleanPreferencesKey("tutorial_done")
        val SAVED_SCORE = longPreferencesKey("saved_score")
        val SAVED_CURRENT_SHOOT = longPreferencesKey("saved_current_shoot")
        val SAVED_NEXT_SHOOT = longPreferencesKey("saved_next_shoot")
        val SAVED_BOARD = stringPreferencesKey("saved_board")
        val NEXT_DAILY_REWARD_AT_MS = longPreferencesKey("next_daily_reward_at_ms")
        val INFINITY_HINTS_UNTIL_MS = longPreferencesKey("infinity_hints_until_ms")
        val FREE_HAMMER_COUNT = intPreferencesKey("free_hammer_count")
        val FREE_SWAP_COUNT = intPreferencesKey("free_swap_count")
        val FREE_UNDO_COUNT = intPreferencesKey("free_undo_count")
    }

    suspend fun loadGameData(): PersistedGameData {
        val prefs = context.gameDataStore.data.map { it }.first()
        val encodedBoard = prefs[Keys.SAVED_BOARD]
        val parsedBoard = encodedBoard?.let { decodeBoard(it) }
        return PersistedGameData(
            bestScore = prefs[Keys.BEST_SCORE] ?: 0L,
            coins = prefs[Keys.COINS] ?: INITIAL_COINS,
            lockedTargetStage = prefs[Keys.LOCKED_STAGE] ?: 512L,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            tutorialCompleted = prefs[Keys.TUTORIAL_DONE] ?: false,
            savedScore = prefs[Keys.SAVED_SCORE] ?: 0L,
            savedCurrentShoot = prefs[Keys.SAVED_CURRENT_SHOOT] ?: 2L,
            savedNextShoot = prefs[Keys.SAVED_NEXT_SHOOT] ?: 4L,
            savedBoard = parsedBoard,
            nextDailyRewardAtMs = prefs[Keys.NEXT_DAILY_REWARD_AT_MS] ?: 0L,
            infinityHintsUntilMs = prefs[Keys.INFINITY_HINTS_UNTIL_MS] ?: 0L,
            freeHammerCount = prefs[Keys.FREE_HAMMER_COUNT] ?: 0,
            freeSwapCount = prefs[Keys.FREE_SWAP_COUNT] ?: 0,
            freeUndoCount = prefs[Keys.FREE_UNDO_COUNT] ?: 0
        )
    }

    suspend fun saveState(
        bestScore: Long,
        coins: Int,
        lockedTargetStage: Long,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        tutorialStep: TutorialStep,
        score: Long,
        currentShoot: Long,
        nextShoot: Long,
        board: List<List<BlockCell?>>,
        isGameOver: Boolean,
        freeHammerCount: Int,
        freeSwapCount: Int,
        freeUndoCount: Int,
        infinityHintsUntilMs: Long
    ) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.BEST_SCORE] = bestScore
            prefs[Keys.COINS] = coins
            prefs[Keys.LOCKED_STAGE] = lockedTargetStage
            prefs[Keys.SOUND_ENABLED] = soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = vibrationEnabled
            prefs[Keys.TUTORIAL_DONE] = (tutorialStep == TutorialStep.COMPLETED)
            prefs[Keys.FREE_HAMMER_COUNT] = freeHammerCount
            prefs[Keys.FREE_SWAP_COUNT] = freeSwapCount
            prefs[Keys.FREE_UNDO_COUNT] = freeUndoCount
            prefs[Keys.INFINITY_HINTS_UNTIL_MS] = infinityHintsUntilMs
            if (isGameOver) {
                prefs.remove(Keys.SAVED_BOARD)
                prefs[Keys.SAVED_SCORE] = 0L
            } else {
                prefs[Keys.SAVED_SCORE] = score
                prefs[Keys.SAVED_CURRENT_SHOOT] = currentShoot
                prefs[Keys.SAVED_NEXT_SHOOT] = nextShoot
                prefs[Keys.SAVED_BOARD] = encodeBoard(board)
            }
        }
    }

    suspend fun saveNextDailyRewardAt(nextAtMs: Long) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.NEXT_DAILY_REWARD_AT_MS] = nextAtMs
        }
    }

    private fun encodeBoard(board: List<List<BlockCell?>>): String =
        board.joinToString(";") { row ->
            row.joinToString(",") { cell -> cell?.value?.toString() ?: "0" }
        }

    private fun decodeBoard(encoded: String): List<List<BlockCell?>>? {
        if (encoded.isBlank()) return null
        val rows = encoded.split(";")
        if (rows.size != BOARD_ROWS) return null
        var idGen = 1000L
        return rows.map { rowStr ->
            val cols = rowStr.split(",")
            if (cols.size != BOARD_COLS) return null
            cols.map { token ->
                val value = token.toLongOrNull() ?: 0L
                if (value > 0L) BlockCell(id = idGen++, value = value) else null
            }
        }
    }
}
