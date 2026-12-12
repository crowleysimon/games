package com.crowleysimon.games.fifteen.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class FifteenRepository @Inject constructor(
    private val dataStore: DataStore<SavedFifteen?>,
) {
    val saved: Flow<SavedFifteen?> = dataStore.data.catch { emit(null) }

    val hasSavedGame: Flow<Boolean> = saved.map { it != null && !it.won }

    suspend fun save(game: SavedFifteen) {
        dataStore.updateData { game }
    }

    suspend fun clear() {
        dataStore.updateData { null }
    }
}
