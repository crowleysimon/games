package com.crowleysimon.games.sudoku.game

import kotlin.random.Random

object Generator {
    fun generate(difficulty: Difficulty, rng: Random = Random.Default): Pair<IntArray, IntArray> =
        generate(difficulty, rng, null)

    /** Optional bounds cover the complete generation, including all uniqueness checks. */
    fun generate(
        difficulty: Difficulty,
        rng: Random = Random.Default,
        budget: Solver.WorkBudget?,
    ): Pair<IntArray, IntArray> {
        val solution = Solver.solve(IntArray(81), rng, budget)
            ?: error("generator produced an unsolvable puzzle")
        val puzzle = solution.copyOf()
        val target = rng.nextInt(difficulty.givensTarget.first, difficulty.givensTarget.last + 1)
        val order = (0 until 81).shuffled(rng)
        var givens = 81
        for (idx in order) {
            if (givens <= target) break
            val backup = puzzle[idx]
            puzzle[idx] = 0
            if (Solver.hasUniqueSolution(puzzle, budget)) givens-- else puzzle[idx] = backup
        }
        return puzzle to solution
    }
}
