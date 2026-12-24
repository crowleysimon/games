package com.crowleysimon.games.sudoku.data

import com.crowleysimon.games.sudoku.game.Difficulty
import kotlinx.serialization.Serializable

@Serializable
data class Stats(
    val bestMs: Map<String, Long> = emptyMap(),
    val completed: Map<String, Int> = emptyMap(),
    /** Stable game IDs make the completion ledger idempotent across process death. */
    val completedGameIds: Set<String> = emptySet(),
    /** Preserves the committed result for a completed game if its save still needs recovery. */
    val newBestGameIds: Set<String> = emptySet(),
)

data class CompletionOutcome(
    val completionId: String,
    val isNewBest: Boolean,
    val alreadyRecorded: Boolean,
)
