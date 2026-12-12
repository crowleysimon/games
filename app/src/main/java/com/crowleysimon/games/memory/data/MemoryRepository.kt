package com.crowleysimon.games.memory.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class MemoryRepository @Inject constructor(
    private val dataStore: DataStore<SavedMemory?>,
) {
    val saved: Flow<SavedMemory?> = dataStore.data.catch { emit(null) }

    val hasSavedGame: Flow<Boolean> = saved.map { it != null && !it.won }

    suspend fun save(game: SavedMemory) {
        dataStore.updateData { game }
    }

    suspend fun clear() {
        dataStore.updateData { null }
    }
}
