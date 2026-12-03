package com.crowleysimon.games.sudoku.game

object HintEngine {

    /**
     * Returns the index of a non-given cell a hint should reveal, or null when
     * every non-given cell already matches the solution.
     *
     * [preferred] (usually the current selection) wins when it is a non-given
     * cell whose entry is empty or wrong, so Call-hint acts where the player is
     * looking. Otherwise the first cell whose entry differs from the solution
     * is chosen, falling back to the first empty non-given cell.
     */
    fun nextHint(
        puzzle: IntArray,
        entries: IntArray,
        solution: IntArray,
        preferred: Int? = null,
    ): Int? {
        if (puzzle.size != 81 || entries.size != 81 || solution.size != 81) return null
        if (preferred != null && preferred in 0 until 81) {
            val given = puzzle.getOrElse(preferred) { 0 } != 0
            val entry = entries.getOrElse(preferred) { 0 }
            val answer = solution.getOrElse(preferred) { 0 }
            if (!given && answer in 1..9 && entry != answer) return preferred
        }
        // First non-given cell whose current entry differs from the solution.
        for (i in 0 until 81) {
            if (puzzle.getOrElse(i) { 0 } != 0) continue // given cell
            val e = entries.getOrElse(i) { 0 }
            val s = solution.getOrElse(i) { 0 }
            if (s !in 1..9) continue
            if (e != s) return i
        }
        return null
    }
}
