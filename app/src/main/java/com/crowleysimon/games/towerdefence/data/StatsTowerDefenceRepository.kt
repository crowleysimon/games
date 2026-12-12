package com.crowleysimon.games.towerdefence.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

@Singleton
class StatsTowerDefenceRepository @Inject constructor(
    private val dataStore: DataStore<StatsTowerDefence>,
) {
    val stats: Flow<StatsTowerDefence> = dataStore.data.catch { emit(StatsTowerDefence()) }

    suspend fun recordStarted() {
        dataStore.updateData { it.copy(gamesPlayed = it.gamesPlayed + 1) }
    }

    suspend fun recordProgress(score: Int, wave: Int, won: Boolean) {
        dataStore.updateData {
            it.copy(
                highScore = maxOf(it.highScore, score),
                bestWave = maxOf(it.bestWave, wave),
                wins = it.wins + if (won) 1 else 0,
            )
        }
    }
}
