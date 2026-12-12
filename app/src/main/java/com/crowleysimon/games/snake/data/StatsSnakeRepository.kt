package com.crowleysimon.games.snake.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

@Singleton
class StatsSnakeRepository @Inject constructor(
    private val dataStore: DataStore<StatsSnake>,
) {
    val stats: Flow<StatsSnake> = dataStore.data.catch { emit(StatsSnake()) }

    suspend fun recordStarted() {
        dataStore.updateData { it.copy(gamesPlayed = it.gamesPlayed + 1) }
    }

    suspend fun recordProgress(score: Int, length: Int) {
        dataStore.updateData {
            it.copy(
                highScore = maxOf(it.highScore, score),
                bestLength = maxOf(it.bestLength, length),
            )
        }
    }
}
