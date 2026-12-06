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
    val savedBoard: List<List<BlockCell?>>? = null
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
            savedBoard = parsedBoard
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
        isGameOver: Boolean
    ) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.BEST_SCORE] = bestScore
            prefs[Keys.COINS] = coins
            prefs[Keys.LOCKED_STAGE] = lockedTargetStage
            prefs[Keys.SOUND_ENABLED] = soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = vibrationEnabled
            prefs[Keys.TUTORIAL_DONE] = (tutorialStep == TutorialStep.COMPLETED)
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
