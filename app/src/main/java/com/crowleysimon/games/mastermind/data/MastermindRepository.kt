package com.crowleysimon.games.mastermind.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class MastermindRepository @Inject constructor(
    private val dataStore: DataStore<SavedMastermind?>,
) {
    val saved: Flow<SavedMastermind?> = dataStore.data.catch { emit(null) }

    val hasSavedGame: Flow<Boolean> = saved.map { it != null && !it.won && !it.lost }

    suspend fun save(game: SavedMastermind) {
        dataStore.updateData { game }
    }

    suspend fun clear() {
        dataStore.updateData { null }
    }
}
