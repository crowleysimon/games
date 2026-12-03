package com.crowleysimon.games.sudoku.ui.screens.game

import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.NoteMask

data class GameStateSnapshot(
    val entries: IntArray,
    val notes: Array<NoteMask>,
    val selected: Int,
    val notesMode: Boolean,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GameStateSnapshot) return false
        return entries.contentEquals(other.entries) &&
            notes.contentEquals(other.notes) &&
            selected == other.selected &&
            notesMode == other.notesMode
    }

    override fun hashCode(): Int {
        var result = entries.contentHashCode()
        result = 31 * result + notes.contentHashCode()
        result = 31 * result + selected
        result = 31 * result + notesMode.hashCode()
        return result
    }
}

data class GameState(
    val difficulty: Difficulty,
    val puzzle: IntArray,
    val entries: IntArray,
    val notes: Array<NoteMask>,
    val solution: IntArray,
    val selected: Int = 0,
    val notesMode: Boolean = false,
    val elapsedMs: Long = 0L,
    val startedAtMs: Long = 0L,
    val paused: Boolean = false,
    val undoStack: List<GameStateSnapshot> = emptyList(),
    val completed: Boolean = false,
    val isNewBest: Boolean = false,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GameState) return false
        return difficulty == other.difficulty &&
            puzzle.contentEquals(other.puzzle) &&
            entries.contentEquals(other.entries) &&
            notes.contentEquals(other.notes) &&
            solution.contentEquals(other.solution) &&
            selected == other.selected &&
            notesMode == other.notesMode &&
            elapsedMs == other.elapsedMs &&
            startedAtMs == other.startedAtMs &&
            paused == other.paused &&
            undoStack == other.undoStack &&
            completed == other.completed &&
            isNewBest == other.isNewBest
    }

    override fun hashCode(): Int {
        var result = difficulty.hashCode()
        result = 31 * result + puzzle.contentHashCode()
        result = 31 * result + entries.contentHashCode()
        result = 31 * result + notes.contentHashCode()
        result = 31 * result + solution.contentHashCode()
        result = 31 * result + selected
        result = 31 * result + notesMode.hashCode()
        result = 31 * result + elapsedMs.hashCode()
        result = 31 * result + startedAtMs.hashCode()
        result = 31 * result + paused.hashCode()
        result = 31 * result + undoStack.hashCode()
        result = 31 * result + completed.hashCode()
        result = 31 * result + isNewBest.hashCode()
        return result
    }
}
