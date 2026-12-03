package com.crowleysimon.games.sudoku.data

import androidx.datastore.core.DataStore
import com.crowleysimon.games.sudoku.game.Difficulty
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StatsRepository @Inject constructor(
    private val dataStore: DataStore<Stats>,
) {
    val stats: Flow<Stats> = dataStore.data

    suspend fun recordCompletion(difficulty: Difficulty, elapsedMs: Long) {
        dataStore.updateData { current ->
            val key = difficulty.name
            val completed = current.completed.toMutableMap()
            completed[key] = (completed[key] ?: 0) + 1
            val bestMs = current.bestMs.toMutableMap()
            val previous = bestMs[key]
            if (previous == null || elapsedMs < previous) {
                bestMs[key] = elapsedMs
            }
            Stats(bestMs = bestMs, completed = completed)
        }
    }
}
