package com.crowleysimon.games.sudoku.ui.screens.game

import com.crowleysimon.games.sudoku.data.UndoDelta
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.NoteMask

/** No board is installed until the persisted game or an explicit new game has resolved. */
enum class GameLoadStatus { Loading, Ready, GenerationFailed }
enum class PersistenceStatus { Clean, Retrying, Unsaved }

data class GameState(
    val difficulty: Difficulty,
    val puzzle: IntArray,
    val entries: IntArray,
    val notes: Array<NoteMask>,
    val solution: IntArray,
    val selected: Int = 0,
    val notesMode: Boolean = false,
    val elapsedMs: Long = 0L,
    /** Monotonic active-segment anchor, not an adjustable wall-clock timestamp. */
    val startedAtMs: Long = 0L,
    val paused: Boolean = false,
    val undoStack: List<UndoDelta> = emptyList(),
    val completed: Boolean = false,
    /** True only after the exact-once stats transaction has selected this game's result. */
    val completionCommitted: Boolean = false,
    val isNewBest: Boolean = false,
    val gameId: String = "",
    val loadStatus: GameLoadStatus = GameLoadStatus.Ready,
    val persistenceStatus: PersistenceStatus = PersistenceStatus.Clean,
    val recoveredInvalidSave: Boolean = false,
) {
    val isInteractive: Boolean
        get() = loadStatus == GameLoadStatus.Ready && !completed
    val hasInProgressGame: Boolean
        get() = loadStatus != GameLoadStatus.Loading && gameId.isNotBlank() && !completed

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GameState) return false
        return difficulty == other.difficulty && puzzle.contentEquals(other.puzzle) &&
            entries.contentEquals(other.entries) && notes.contentEquals(other.notes) &&
            solution.contentEquals(other.solution) && selected == other.selected &&
            notesMode == other.notesMode && elapsedMs == other.elapsedMs &&
            startedAtMs == other.startedAtMs && paused == other.paused &&
            undoStack == other.undoStack && completed == other.completed &&
            completionCommitted == other.completionCommitted && isNewBest == other.isNewBest &&
            gameId == other.gameId && loadStatus == other.loadStatus &&
            persistenceStatus == other.persistenceStatus && recoveredInvalidSave == other.recoveredInvalidSave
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
        result = 31 * result + completionCommitted.hashCode()
        result = 31 * result + isNewBest.hashCode()
        result = 31 * result + gameId.hashCode()
        result = 31 * result + loadStatus.hashCode()
        result = 31 * result + persistenceStatus.hashCode()
        result = 31 * result + recoveredInvalidSave.hashCode()
        return result
    }
}
