package com.crowleysimon.games.sudoku.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HintEngineTest {

    private fun solved(): IntArray = intArrayOf(
        5,3,4,6,7,8,9,1,2,
        6,7,2,1,9,5,3,4,8,
        1,9,8,3,4,2,5,6,7,
        8,5,9,7,6,1,4,2,3,
        4,2,6,8,5,3,7,9,1,
        7,1,3,9,2,4,8,5,6,
        9,6,1,5,3,7,2,8,4,
        2,8,7,4,1,9,6,3,5,
        3,4,5,2,8,6,1,7,9
    )

    @Test
    fun nextHint_emptyGrid_returns0() {
        val sol = solved()
        val puzzle = IntArray(81)
        val entries = IntArray(81)
        assertEquals(0, HintEngine.nextHint(puzzle, entries, sol))
    }

    @Test
    fun nextHint_skipsCorrectlyFilled() {
        val sol = solved()
        val puzzle = IntArray(81)
        val entries = IntArray(81)
        entries[0] = sol[0]
        assertEquals(1, HintEngine.nextHint(puzzle, entries, sol))
    }

    @Test
    fun nextHint_returnsWrongCell() {
        val sol = solved()
        val puzzle = IntArray(81)
        val entries = IntArray(81)
        entries[0] = if (sol[0] == 1) 2 else 1
        assertEquals(0, HintEngine.nextHint(puzzle, entries, sol))
    }

    @Test
    fun nextHint_complete_returnsNull() {
        val sol = solved()
        val puzzle = IntArray(81)
        val entries = sol.copyOf()
        assertNull(HintEngine.nextHint(puzzle, entries, sol))
    }

    @Test
    fun nextHint_skipsGivens() {
        val sol = solved()
        val puzzle = sol.copyOf()
        val entries = IntArray(81)
        // all givens; no empty non-given -> null
        assertNull(HintEngine.nextHint(puzzle, entries, sol))
    }

    @Test
    fun nextHint_invalidSize_returnsNull() {
        assertNull(HintEngine.nextHint(IntArray(5), IntArray(81), IntArray(81)))
    }

    @Test
    fun nextHint_preferredEmptyCellWins() {
        val sol = solved()
        val puzzle = IntArray(81)
        val entries = IntArray(81)
        assertEquals(40, HintEngine.nextHint(puzzle, entries, sol, preferred = 40))
    }

    @Test
    fun nextHint_preferredWrongCellIsCorrected() {
        val sol = solved()
        val puzzle = IntArray(81)
        val entries = IntArray(81)
        entries[40] = if (sol[40] == 1) 2 else 1
        assertEquals(40, HintEngine.nextHint(puzzle, entries, sol, preferred = 40))
    }

    @Test
    fun nextHint_preferredGivenFallsThrough() {
        val sol = solved()
        val puzzle = sol.copyOf()
        val entries = IntArray(81)
        puzzle[0] = 0 // index 0 no longer given, but its entry is already right
        entries[0] = sol[0]
        // Every other non-given cell matches too, and index 1 is a given.
        assertNull(HintEngine.nextHint(puzzle, entries, sol, preferred = 1))
    }
}
