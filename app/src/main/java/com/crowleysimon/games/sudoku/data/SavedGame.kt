package com.crowleysimon.games.sudoku.data

import com.crowleysimon.games.sudoku.game.Difficulty
import kotlinx.serialization.Serializable

@Serializable
data class SavedGame(
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val puzzle: List<Int> = emptyList(),
    val entries: List<Int> = emptyList(),
    val notes: List<Int> = emptyList(),
    val elapsedMs: Long = 0L,
    val startedAtMs: Long = 0L,
    val completed: Boolean = false,
    val selected: Int = 0,
)
