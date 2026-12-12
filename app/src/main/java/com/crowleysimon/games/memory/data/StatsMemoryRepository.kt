package com.crowleysimon.games.memory.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

@Singleton
class StatsMemoryRepository @Inject constructor(
    private val dataStore: DataStore<StatsMemory>,
) {
    val stats: Flow<StatsMemory> = dataStore.data.catch { emit(StatsMemory()) }

    suspend fun recordStarted() {
        dataStore.updateData { it.copy(gamesPlayed = it.gamesPlayed + 1) }
    }

    suspend fun recordWin(moves: Int) {
        dataStore.updateData { current ->
            val best = current.bestMoves?.let { minOf(it, moves) } ?: moves
            current.copy(wins = current.wins + 1, bestMoves = best)
        }
    }
}
