package com.crowleysimon.games.sudoku.game

import kotlin.random.Random

/** MRV backtracking Sudoku solver. The synchronous overload is retained for pure rules tests. */
object Solver {
    /** Budget exhaustion is distinct from an unsolvable puzzle. */
    class BudgetExceeded : Exception("Sudoku solver work budget exceeded")

    /** Node/deadline bounds plus a read-only cancellation checkpoint supplied by the worker. */
    class WorkBudget(
        private val maxNodes: Long = 3_000_000L,
        timeBudgetMs: Long = 15_000L,
        private val nowMs: () -> Long = { System.nanoTime() / 1_000_000L },
        private val deadlineMs: Long = nowMs() + timeBudgetMs,
        private val checkpoint: () -> Unit = {},
    ) {
        private var nodes = 0L

        /** Read-only checkpoint: the worker's callback can throw cancellation, never mutate the grid. */
        fun ensureActive() = checkpoint()

        fun tick() {
            nodes++
            if (nodes > maxNodes || nowMs() >= deadlineMs) {
                throw BudgetExceeded()
            }
            if (nodes % 128L == 0L) checkpoint()
        }
    }

    fun solve(grid: IntArray, rng: Random = Random.Default): IntArray? = solve(grid, rng, null)

    fun solve(grid: IntArray, rng: Random = Random.Default, budget: WorkBudget?): IntArray? {
        if (grid.size != 81 || SudokuRules.conflicts(grid).isNotEmpty() || grid.any { it !in 0..9 }) return null
        val g = grid.copyOf()
        return if (backtrack(g, rng, budget)) g else null
    }

    fun hasUniqueSolution(grid: IntArray): Boolean = hasUniqueSolution(grid, null)

    fun hasUniqueSolution(grid: IntArray, budget: WorkBudget?): Boolean {
        if (grid.size != 81 || SudokuRules.conflicts(grid).isNotEmpty() || grid.any { it !in 0..9 }) return false
        return countSolutions(grid, budget) == 1
    }

    private fun backtrack(g: IntArray, rng: Random, budget: WorkBudget?): Boolean {
        budget?.tick()
        val cell = selectEmpty(g, rng) ?: return true
        val idx = cell.first
        for (d in cell.second) {
            g[idx] = d
            if (backtrack(g, rng, budget)) return true
            g[idx] = 0
        }
        return false
    }

    private fun selectEmpty(g: IntArray, rng: Random = Random.Default): Pair<Int, List<Int>>? {
        var bestIdx = -1
        var bestCands: List<Int>? = null
        for (i in 0 until 81) {
            if (g[i] != 0) continue
            val cands = candidates(g, i, rng)
            if (bestCands == null || cands.size < bestCands.size) {
                bestIdx = i
                bestCands = cands
                if (cands.isEmpty()) break
            }
        }
        if (bestIdx == -1) return null
        return bestIdx to (bestCands ?: emptyList())
    }

    private fun candidates(g: IntArray, index: Int, rng: Random = Random.Default): List<Int> =
        (1..9).filter { SudokuRules.isValid(g, index, it) }.shuffled(rng)

    private fun countSolutions(g: IntArray, budget: WorkBudget?): Int {
        var count = 0
        fun rec(): Boolean {
            budget?.tick()
            val cell = selectEmpty(g) ?: run {
                count++
                return count >= 2
            }
            for (d in cell.second) {
                g[cell.first] = d
                if (rec()) {
                    g[cell.first] = 0
                    return true
                }
                g[cell.first] = 0
            }
            return false
        }
        rec()
        return count
    }
}
