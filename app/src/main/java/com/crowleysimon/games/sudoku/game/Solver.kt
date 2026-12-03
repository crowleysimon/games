package com.crowleysimon.games.sudoku.game

import kotlin.random.Random

object Solver {

    fun solve(grid: IntArray, rng: Random = Random.Default): IntArray? {
        if (grid.size != 81) return null
        val g = grid.copyOf()
        if (SudokuRules.conflicts(g).isNotEmpty()) return null
        // validate givens range
        for (v in g) if (v !in 0..9) return null
        return if (backtrack(g, rng)) g else null
    }

    fun hasUniqueSolution(grid: IntArray): Boolean {
        if (grid.size != 81) return false
        val g = grid.copyOf()
        if (SudokuRules.conflicts(g).isNotEmpty()) return false
        for (v in g) if (v !in 0..9) return false
        return countSolutions(g) == 1
    }

    private fun backtrack(g: IntArray, rng: Random): Boolean {
        val cell = selectEmpty(g, rng) ?: return true
        val idx = cell.first
        val cands = cell.second
        for (d in cands) {
            g[idx] = d
            if (backtrack(g, rng)) return true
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
                // A dead-end cell short-circuits: no other cell can be fewer
                // than zero candidates, and the caller must see it to fail fast.
                if (cands.isEmpty()) break
            }
        }
        if (bestIdx == -1) return null
        return bestIdx to (bestCands ?: emptyList())
    }

    private fun candidates(g: IntArray, index: Int, rng: Random = Random.Default): List<Int> {
        val result = mutableListOf<Int>()
        for (d in 1..9) {
            if (SudokuRules.isValid(g, index, d)) result.add(d)
        }
        result.shuffle(rng)
        return result
    }

    private fun countSolutions(g: IntArray): Int {
        var count = 0
        fun rec(): Boolean {
            val cell = selectEmpty(g) ?: run {
                count++
                return count >= 2
            }
            val idx = cell.first
            val cands = cell.second
            if (cands.isEmpty()) return false
            for (d in cands) {
                g[idx] = d
                if (rec()) {
                    g[idx] = 0
                    return true
                }
                g[idx] = 0
            }
            return false
        }
        rec()
        return count
    }
}
