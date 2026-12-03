package com.crowleysimon.games.game2048.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

@Singleton
class Stats2048Repository @Inject constructor(
    private val dataStore: DataStore<Stats2048>,
) {
    val stats: Flow<Stats2048> = dataStore.data.catch { emit(Stats2048()) }

    suspend fun recordStarted() {
        dataStore.updateData { it.copy(gamesPlayed = it.gamesPlayed + 1) }
    }

    suspend fun recordProgress(score: Int, bestTile: Int) {
        dataStore.updateData {
            it.copy(
                bestScore = maxOf(it.bestScore, score),
                bestTile = maxOf(it.bestTile, bestTile),
            )
        }
    }

    suspend fun recordWin() {
        dataStore.updateData { it.copy(wins = it.wins + 1) }
    }
}
