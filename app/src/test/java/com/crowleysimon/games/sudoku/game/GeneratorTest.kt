package com.crowleysimon.games.sudoku.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GeneratorTest {

    @Test
    fun generate_puzzleHasZeros_solutionComplete_unique() {
        val (puzzle, solution) = Generator.generate(Difficulty.EASY, Random(1))
        assertTrue(puzzle.contains(0))
        assertTrue(SudokuRules.isComplete(solution))
        assertTrue(Solver.hasUniqueSolution(puzzle))
        val solved = Solver.solve(puzzle)
        assertNotNull(solved)
        assertArrayEquals(solution, solved)
    }

    @Test
    fun generate_givensWithinBand_sampled() {
        for (d in Difficulty.values()) {
            repeat(20) { i ->
                val (puzzle, _) = Generator.generate(d, Random(i * 1000 + d.ordinal))
                val givens = puzzle.count { it != 0 }
                val band = (d.givensTarget.first - 2)..(d.givensTarget.last + 2)
                assertTrue("difficulty=$d givens=$givens", givens in band)
            }
        }
    }

    @Test
    fun generate_differsAcrossSeeds() {
        val (p1, _) = Generator.generate(Difficulty.MEDIUM, Random(1))
        val (p2, _) = Generator.generate(Difficulty.MEDIUM, Random(2))
        assertFalse(p1.contentEquals(p2))
    }

    @Test
    fun generate_defaultRng() {
        val (puzzle, solution) = Generator.generate(Difficulty.HARD)
        assertTrue(SudokuRules.isComplete(solution))
        assertTrue(Solver.hasUniqueSolution(puzzle))
    }
}
