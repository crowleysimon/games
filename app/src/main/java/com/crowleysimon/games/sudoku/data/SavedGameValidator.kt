package com.crowleysimon.games.sudoku.data

import com.crowleysimon.games.sudoku.game.Solver
import com.crowleysimon.games.sudoku.game.SudokuRules
import java.util.UUID

/** Restored saves are untrusted input: never pad, truncate, or invent a fallback solution. */
object SavedGameValidator {
    const val MAX_ELAPSED_MS: Long = 366L * 24 * 60 * 60 * 1000
    const val MAX_UNDO_DELTAS = 512

    class InvalidSavedGame(message: String) : IllegalArgumentException(message)

    /** Cheap structural check for Home; full solving belongs on the Game worker. */
    fun isShapeValid(saved: SavedGame): Boolean {
        if (saved.undoHistory.size > MAX_UNDO_DELTAS) return false
        return runCatching { validateShape(saved) }.isSuccess
    }

    data class ValidatedGame(val saved: SavedGame, val solution: IntArray)

    fun validate(saved: SavedGame, budget: Solver.WorkBudget? = null): SavedGame =
        validateWithSolution(saved, budget).saved

    fun validateWithSolution(saved: SavedGame, budget: Solver.WorkBudget? = null): ValidatedGame {
        validateShape(saved)
        val puzzle = saved.puzzle.toIntArray()
        val solution = Solver.solve(puzzle, kotlin.random.Random(0), budget)
            ?: throw InvalidSavedGame("puzzle has no valid solution")
        if (!Solver.hasUniqueSolution(puzzle, budget)) throw InvalidSavedGame("puzzle is not unique")
        val merged = IntArray(81) { if (puzzle[it] != 0) puzzle[it] else saved.entries[it] }
        // A nonzero given which prevents the solution from being installed is not a player guess.
        if (solution.indices.any { puzzle[it] != 0 && puzzle[it] != solution[it] }) {
            throw InvalidSavedGame("immutable givens disagree with the unique solution")
        }
        val actuallyComplete = SudokuRules.isSolved(merged, solution)
        if (saved.completed && !actuallyComplete) throw InvalidSavedGame("incomplete game marked complete")
        val gameId = saved.gameId.ifBlank {
            UUID.nameUUIDFromBytes(puzzle.joinToString(",").toByteArray(Charsets.UTF_8)).toString()
        }
        return ValidatedGame(saved.copy(gameId = gameId, completed = actuallyComplete), solution)
    }

    private fun validateShape(saved: SavedGame) {
        fun exact(values: List<Int>, name: String): IntArray {
            if (values.size != 81) throw InvalidSavedGame("$name must contain exactly 81 cells")
            return values.toIntArray()
        }
        val puzzle = exact(saved.puzzle, "puzzle")
        val entries = exact(saved.entries, "entries")
        val notes = exact(saved.notes, "notes")
        if (puzzle.any { it !in 0..9 } || entries.any { it !in 0..9 }) {
            throw InvalidSavedGame("cell digits must be in 0..9")
        }
        if (notes.any { it !in 0..0x1ff }) throw InvalidSavedGame("invalid notes mask")
        if (SudokuRules.conflicts(puzzle).isNotEmpty()) throw InvalidSavedGame("conflicting givens")
        if (puzzle.indices.any { puzzle[it] != 0 && entries[it] != 0 }) {
            throw InvalidSavedGame("a given cell also has a player entry")
        }
        val merged = IntArray(81) { if (puzzle[it] != 0) puzzle[it] else entries[it] }
        // Player guesses may be wrong or contradict each other; the board highlights those conflicts.
        // A conflicting merged grid is unfinished, not a forged save to discard.
        if (saved.selected !in 0..80) throw InvalidSavedGame("selected cell out of bounds")
        if (saved.elapsedMs !in 0..MAX_ELAPSED_MS) throw InvalidSavedGame("implausible elapsed time")
        if (saved.gameId.length > 100) throw InvalidSavedGame("invalid game identifier")
        if (saved.undoHistory.size > MAX_UNDO_DELTAS) throw InvalidSavedGame("undo history exceeds bound")
        saved.undoHistory.forEach { delta ->
            if (delta.index !in 0..80 || delta.previousValue !in 0..9 || delta.value !in 0..9 ||
                delta.previousSelected !in 0..80 || delta.selected !in 0..80 ||
                delta.previousNotes.size != 81 || delta.notes.size != 81 ||
                delta.previousNotes.any { it !in 0..0x1ff } || delta.notes.any { it !in 0..0x1ff }
            ) throw InvalidSavedGame("invalid undo delta")
        }
    }
}
