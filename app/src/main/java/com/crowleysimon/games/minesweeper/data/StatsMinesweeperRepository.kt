package com.crowleysimon.games.minesweeper.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

@Singleton
class StatsMinesweeperRepository @Inject constructor(
    private val dataStore: DataStore<StatsMinesweeper>,
) {
    val stats: Flow<StatsMinesweeper> = dataStore.data.catch { emit(StatsMinesweeper()) }

    suspend fun recordStarted() {
        dataStore.updateData { it.copy(gamesPlayed = it.gamesPlayed + 1) }
    }

    suspend fun recordWin(elapsedMs: Long) {
        dataStore.updateData { current ->
            val best = current.bestTimeMs?.let { minOf(it, elapsedMs) } ?: elapsedMs
            current.copy(wins = current.wins + 1, bestTimeMs = best)
        }
    }
}
