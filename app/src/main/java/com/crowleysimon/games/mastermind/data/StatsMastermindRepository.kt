package com.crowleysimon.games.mastermind.data

import androidx.datastore.core.DataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

@Singleton
class StatsMastermindRepository @Inject constructor(
    private val dataStore: DataStore<StatsMastermind>,
) {
    val stats: Flow<StatsMastermind> = dataStore.data.catch { emit(StatsMastermind()) }

    suspend fun recordStarted() {
        dataStore.updateData { it.copy(gamesPlayed = it.gamesPlayed + 1) }
    }

    suspend fun recordWin(guesses: Int) {
        dataStore.updateData { current ->
            val best = current.bestGuesses?.let { minOf(it, guesses) } ?: guesses
            current.copy(wins = current.wins + 1, bestGuesses = best)
        }
    }
}
