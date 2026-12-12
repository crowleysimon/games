package com.crowleysimon.games.lightsout.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

@Singleton
class StatsLightsOutRepository @Inject constructor(
    private val dataStore: DataStore<StatsLightsOut>,
) {
    val stats: Flow<StatsLightsOut> = dataStore.data.catch { emit(StatsLightsOut()) }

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
