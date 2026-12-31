package com.crowleysimon.games.sudoku.data

import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.NoteMask
import kotlinx.serialization.Serializable

/** One changed cell; peer-note changes remain whole masks so undo is exact. */
@Serializable
data class UndoDelta(
    val index: Int,
    val previousValue: Int,
    val value: Int,
    val previousNotes: List<Int> = emptyList(),
    val notes: List<Int> = emptyList(),
    val previousSelected: Int = 0,
    val selected: Int = 0,
    val previousNotesMode: Boolean = false,
    val notesMode: Boolean = false,
    /** Mode-only edits have no board index/value change. */
    val modeOnly: Boolean = false,
)

@Serializable
data class SavedGame(
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val puzzle: List<Int> = emptyList(),
    val entries: List<Int> = emptyList(),
    val notes: List<NoteMask> = emptyList(),
    val elapsedMs: Long = 0L,
    // Legacy wall-clock field; never used for elapsed playback.
    val startedAtMs: Long = 0L,
    val completed: Boolean = false,
    val selected: Int = 0,
    val gameId: String = "",
    val notesMode: Boolean = false,
    val undoHistory: List<UndoDelta> = emptyList(),
)
