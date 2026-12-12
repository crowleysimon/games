package com.crowleysimon.games.towerdefence.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class TowerDefenceRepository @Inject constructor(
    private val dataStore: DataStore<SavedTowerDefence?>,
) {
    val saved: Flow<SavedTowerDefence?> = dataStore.data.catch { emit(null) }

    val hasSavedGame: Flow<Boolean> = saved.map { it != null && !it.gameOver }

    suspend fun save(game: SavedTowerDefence) {
        dataStore.updateData { game }
    }

    suspend fun clear() {
        dataStore.updateData { null }
    }
}
