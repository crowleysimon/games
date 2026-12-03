package com.crowleysimon.games.sudoku.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuRulesTest {

    private val empty = IntArray(81)

    @Test
    fun isValid_emptyGrid_allDigitsValid() {
        for (d in 1..9) {
            assertTrue(SudokuRules.isValid(empty, 0, d))
        }
    }

    @Test
    fun isValid_rejectsDuplicateInRow() {
        val g = IntArray(81)
        g[0] = 5
        assertFalse(SudokuRules.isValid(g, 1, 5))
        assertTrue(SudokuRules.isValid(g, 1, 6))
    }

    @Test
    fun isValid_rejectsDuplicateInColumn() {
        val g = IntArray(81)
        g[0] = 5
        assertFalse(SudokuRules.isValid(g, 9, 5))
        assertTrue(SudokuRules.isValid(g, 9, 6))
    }

    @Test
    fun isValid_rejectsDuplicateInBox() {
        val g = IntArray(81)
        g[0] = 5
        assertFalse(SudokuRules.isValid(g, 10, 5))
        assertTrue(SudokuRules.isValid(g, 10, 6))
    }

    @Test
    fun isValid_ignoresCellItself() {
        val g = IntArray(81)
        g[5] = 7
        assertTrue(SudokuRules.isValid(g, 5, 7))
    }

    @Test
    fun isValid_rejectsOutOfRange() {
        assertFalse(SudokuRules.isValid(empty, -1, 1))
        assertFalse(SudokuRules.isValid(empty, 81, 1))
        assertFalse(SudokuRules.isValid(empty, 0, 10))
        assertFalse(SudokuRules.isValid(empty, 0, -1))
    }

    @Test
    fun conflicts_emptyGrid_none() {
        assertTrue(SudokuRules.conflicts(empty).isEmpty())
    }

    @Test
    fun conflicts_detectsRowDuplicate() {
        val g = IntArray(81)
        g[0] = 3
        g[5] = 3
        val c = SudokuRules.conflicts(g)
        assertTrue(0 in c)
        assertTrue(5 in c)
        assertEquals(2, c.size)
    }

    @Test
    fun conflicts_detectsColumnDuplicate() {
        val g = IntArray(81)
        g[0] = 4
        g[27] = 4
        val c = SudokuRules.conflicts(g)
        assertTrue(0 in c)
        assertTrue(27 in c)
    }

    @Test
    fun conflicts_detectsBoxDuplicate() {
        val g = IntArray(81)
        g[0] = 9
        g[11] = 9
        val c = SudokuRules.conflicts(g)
        assertTrue(0 in c)
        assertTrue(11 in c)
    }

    @Test
    fun conflicts_ignoresZeros() {
        val g = IntArray(81)
        assertTrue(SudokuRules.conflicts(g).isEmpty())
    }

    @Test
    fun isComplete_falseIfEmpty() {
        assertFalse(SudokuRules.isComplete(empty))
    }

    @Test
    fun isComplete_falseIfConflict() {
        val g = IntArray(81)
        for (i in g.indices) g[i] = 1
        assertFalse(SudokuRules.isComplete(g))
    }

    @Test
    fun isComplete_trueForValidFull() {
        val sol = solvedGrid()
        assertTrue(SudokuRules.isComplete(sol))
    }

    @Test
    fun isSolved_matchesSolution() {
        val sol = solvedGrid()
        val grid = sol.copyOf()
        assertTrue(SudokuRules.isSolved(grid, sol))
        grid[0] = if (sol[0] == 1) 2 else 1
        assertFalse(SudokuRules.isSolved(grid, sol))
    }

    @Test
    fun isSolved_falseIfIncomplete() {
        val sol = solvedGrid()
        val grid = IntArray(81)
        assertFalse(SudokuRules.isSolved(grid, sol))
    }

    @Test
    fun isSolved_falseIfSolutionItselfIsMalformed() {
        val sol = solvedGrid()
        val grid = sol.copyOf()
        // A corrupt save could pair a complete grid with an illegal solution.
        val malformed = sol.copyOf().also { it[0] = it[1] }
        assertFalse(SudokuRules.isSolved(grid, malformed))
        val zeros = IntArray(81)
        assertFalse(SudokuRules.isSolved(grid, zeros))
    }

    private fun solvedGrid(): IntArray {
        return intArrayOf(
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
    }
}
