package com.crowleysimon.games.sudoku.game

object SudokuRules {

    fun isValid(grid: IntArray, index: Int, digit: Int): Boolean {
        if (grid.size != 81) return false
        if (index !in 0 until 81) return false
        if (digit !in 0..9) return false
        if (digit == 0) return true
        val row = index / 9
        val col = index % 9
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (r in 0..8) {
            val i = r * 9 + col
            if (i != index && grid.getOrElse(i) { 0 } == digit) return false
        }
        for (c in 0..8) {
            val i = row * 9 + c
            if (i != index && grid.getOrElse(i) { 0 } == digit) return false
        }
        for (r in boxRow until boxRow + 3) {
            for (c in boxCol until boxCol + 3) {
                val i = r * 9 + c
                if (i != index && grid.getOrElse(i) { 0 } == digit) return false
            }
        }
        return true
    }

    fun conflicts(grid: IntArray): Set<Int> {
        if (grid.size != 81) return emptySet()
        val result = mutableSetOf<Int>()
        // rows
        for (r in 0..8) {
            val counts = mutableMapOf<Int, MutableList<Int>>()
            for (c in 0..8) {
                val i = r * 9 + c
                val d = grid.getOrElse(i) { 0 }
                if (d != 0) counts.getOrPut(d) { mutableListOf() }.add(i)
            }
            for ((_, idxs) in counts) if (idxs.size > 1) result.addAll(idxs)
        }
        // cols
        for (c in 0..8) {
            val counts = mutableMapOf<Int, MutableList<Int>>()
            for (r in 0..8) {
                val i = r * 9 + c
                val d = grid.getOrElse(i) { 0 }
                if (d != 0) counts.getOrPut(d) { mutableListOf() }.add(i)
            }
            for ((_, idxs) in counts) if (idxs.size > 1) result.addAll(idxs)
        }
        // boxes
        for (br in 0..2) for (bc in 0..2) {
            val counts = mutableMapOf<Int, MutableList<Int>>()
            for (r in br * 3 until br * 3 + 3) {
                for (c in bc * 3 until bc * 3 + 3) {
                    val i = r * 9 + c
                    val d = grid.getOrElse(i) { 0 }
                    if (d != 0) counts.getOrPut(d) { mutableListOf() }.add(i)
                }
            }
            for ((_, idxs) in counts) if (idxs.size > 1) result.addAll(idxs)
        }
        return result
    }

    fun isComplete(grid: IntArray): Boolean {
        if (grid.size != 81) return false
        for (i in 0 until 81) if (grid[i] !in 1..9) return false
        return conflicts(grid).isEmpty()
    }

    fun isSolved(grid: IntArray, solution: IntArray): Boolean {
        if (grid.size != 81 || solution.size != 81) return false
        if (!isComplete(grid)) return false
        // The reference solution itself must be a legal completed board;
        // otherwise a malformed saved game could declare a wrong grid solved.
        if (!isComplete(solution)) return false
        for (i in 0 until 81) if (grid[i] != solution[i]) return false
        return true
    }
}
