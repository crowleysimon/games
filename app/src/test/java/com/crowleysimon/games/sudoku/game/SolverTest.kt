package com.crowleysimon.games.sudoku.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SolverTest {

    private val puzzleStr = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    private fun parse(s: String): IntArray = IntArray(81) { s[it] - '0' }

    @Test
    fun solve_knownPuzzle_returnsSolution() {
        val p = parse(puzzleStr)
        val sol = Solver.solve(p)
        assertNotNull(sol)
        assertTrue(SudokuRules.isComplete(sol!!))
        // solution consistent with givens
        for (i in p.indices) if (p[i] != 0) assertEquals(p[i], sol[i])
    }

    @Test
    fun solve_doesNotMutateInput() {
        val p = parse(puzzleStr)
        val copy = p.copyOf()
        Solver.solve(p)
        assertArrayEquals(copy, p)
    }

    @Test
    fun solve_returnsCopy() {
        val p = parse(puzzleStr)
        val sol = Solver.solve(p)!!
        sol[0] = 999
        val sol2 = Solver.solve(p)!!
        assertTrue(sol2[0] != 999)
    }

    @Test
    fun solve_unsolvable_returnsNull() {
        val g = IntArray(81)
        // force conflict: two 1s in first row
        g[0] = 1
        g[1] = 1
        assertNull(Solver.solve(g))
    }

    @Test
    fun solve_emptyGrid_returnsSolution() {
        val sol = Solver.solve(IntArray(81))
        assertNotNull(sol)
        assertTrue(SudokuRules.isComplete(sol!!))
    }

    @Test
    fun solve_completeGrid_returnsCopy() {
        val sol0 = parse(puzzleStr)
        val full = Solver.solve(sol0)!!
        val out = Solver.solve(full)
        assertNotNull(out)
        assertArrayEquals(full, out)
    }

    @Test
    fun hasUniqueSolution_trueForPuzzle() {
        assertTrue(Solver.hasUniqueSolution(parse(puzzleStr)))
    }

    @Test
    fun hasUniqueSolution_falseForEmpty() {
        assertFalse(Solver.hasUniqueSolution(IntArray(81)))
    }

    @Test
    fun hasUniqueSolution_falseForUnsolvable() {
        val g = IntArray(81)
        g[0] = 1; g[1] = 1
        assertFalse(Solver.hasUniqueSolution(g))
    }

    @Test
    fun hasUniqueSolution_doesNotMutateInput() {
        val p = parse(puzzleStr)
        val copy = p.copyOf()
        Solver.hasUniqueSolution(p)
        assertArrayEquals(copy, p)
    }
}
