package com.crowleysimon.games.game2048.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class Game2048Repository @Inject constructor(
    private val dataStore: DataStore<Saved2048?>,
) {
    val saved: Flow<Saved2048?> = dataStore.data.catch { emit(null) }

    val hasSavedGame: Flow<Boolean> = saved.map { it != null }

    suspend fun save(game: Saved2048) {
        dataStore.updateData { game }
    }

    suspend fun clear() {
        dataStore.updateData { null }
    }
}
