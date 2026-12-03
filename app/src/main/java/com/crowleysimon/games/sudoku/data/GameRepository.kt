package com.crowleysimon.games.sudoku.data

import androidx.datastore.core.DataStore
import com.crowleysimon.games.sudoku.game.Difficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepository @Inject constructor(
    private val dataStore: DataStore<SavedGame?>,
) {
    val savedGame: Flow<SavedGame?> = dataStore.data

    /** True only for an in-progress save; a completed or unreadable save is not resumable. */
    val hasSavedGame: Flow<Boolean> = savedGame
        .catch { emit(null) }
        .map { it != null && !it.completed }

    suspend fun save(savedGame: SavedGame?) {
        dataStore.updateData { savedGame }
    }

    suspend fun save(
        difficulty: Difficulty,
        puzzle: IntArray,
        entries: IntArray,
        notes: IntArray,
        elapsedMs: Long,
        startedAtMs: Long,
        completed: Boolean = false,
        selected: Int = 0,
    ) {
        save(
            SavedGame(
                difficulty = difficulty,
                puzzle = puzzle.toList(),
                entries = entries.toList(),
                notes = notes.toList(),
                elapsedMs = elapsedMs,
                startedAtMs = startedAtMs,
                completed = completed,
                selected = selected,
            ),
        )
    }

    suspend fun clear() {
        dataStore.updateData { null }
    }
}
