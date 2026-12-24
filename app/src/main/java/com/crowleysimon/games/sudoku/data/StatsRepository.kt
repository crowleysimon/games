package com.crowleysimon.games.sudoku.data

import androidx.datastore.core.DataStore
import com.crowleysimon.games.sudoku.game.Difficulty
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retry
import java.util.UUID

@Singleton
class StatsRepository @Inject constructor(private val dataStore: DataStore<Stats>) {
    val stats: Flow<Stats> = dataStore.data.retry(2) { cause ->
        if (cause is CancellationException) throw cause
        delay(200)
        true
    }

    /** The comparison and committed result share one serialized DataStore transaction. */
    suspend fun recordCompletion(completionId: String, difficulty: Difficulty, elapsedMs: Long): CompletionOutcome {
        require(completionId.isNotBlank()) { "A stable game ID is required" }
        require(elapsedMs >= 0) { "Elapsed time cannot be negative" }
        var already = false
        var newBest = false
        dataStore.updateData { current ->
            already = completionId in current.completedGameIds
            val key = difficulty.name
            if (already) {
                newBest = completionId in current.newBestGameIds
                return@updateData current
            }
            val previous = current.bestMs[key]
            newBest = previous == null || elapsedMs < previous
            current.copy(
                bestMs = current.bestMs + (key to if (newBest) elapsedMs else previous!!),
                completed = current.completed + (key to ((current.completed[key] ?: 0) + 1)),
                completedGameIds = current.completedGameIds + completionId,
                newBestGameIds = if (newBest) current.newBestGameIds + completionId else current.newBestGameIds,
            )
        }
        return CompletionOutcome(completionId, newBest, already)
    }

    /** Compatibility for basic repository callers; ViewModel always supplies its stable game ID. */
    suspend fun recordCompletion(difficulty: Difficulty, elapsedMs: Long): CompletionOutcome =
        recordCompletion(UUID.randomUUID().toString(), difficulty, elapsedMs)
}
