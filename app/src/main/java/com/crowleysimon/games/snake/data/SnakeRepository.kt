package com.crowleysimon.games.snake.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class SnakeRepository @Inject constructor(
    private val dataStore: DataStore<SavedSnake?>,
) {
    val saved: Flow<SavedSnake?> = dataStore.data.catch { emit(null) }

    val hasSavedGame: Flow<Boolean> = saved.map { it != null && !it.gameOver }

    suspend fun save(game: SavedSnake) {
        dataStore.updateData { game }
    }

    suspend fun clear() {
        dataStore.updateData { null }
    }
}
