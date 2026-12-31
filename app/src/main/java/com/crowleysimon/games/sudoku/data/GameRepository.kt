package com.crowleysimon.games.sudoku.data

import androidx.datastore.core.DataStore
import com.crowleysimon.games.sudoku.game.Difficulty
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retry
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepository @Inject constructor(private val dataStore: DataStore<SavedGame?>) {
    val savedGame: Flow<SavedGame?> = dataStore.data.retry(2) { cause ->
        if (cause is CancellationException) throw cause
        delay(200)
        true
    }

    val hasSavedGame: Flow<Boolean> = savedGame
        .map { it != null && !it.completed && SavedGameValidator.isShapeValid(it) }
        .catch {
            // Unreadable storage is not evidence that no resumable game exists.
        }

    suspend fun save(savedGame: SavedGame?) { dataStore.updateData { savedGame } }

    suspend fun save(
        difficulty: Difficulty, puzzle: IntArray, entries: IntArray, notes: IntArray,
        elapsedMs: Long, startedAtMs: Long, completed: Boolean = false, selected: Int = 0,
        gameId: String = "", notesMode: Boolean = false, undoHistory: List<UndoDelta> = emptyList(),
    ) = save(SavedGame(difficulty, puzzle.toList(), entries.toList(), notes.toList(), elapsedMs,
        startedAtMs, completed, selected, gameId, notesMode, undoHistory))

    suspend fun clear() { dataStore.updateData { null } }

    /** A late completion can never clear a newer game's save. */
    suspend fun clearFor(gameId: String) {
        dataStore.updateData { current -> if (current?.gameId == gameId) null else current }
    }
}
