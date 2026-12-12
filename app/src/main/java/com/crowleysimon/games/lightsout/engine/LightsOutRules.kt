package com.crowleysimon.games.lightsout.engine

import kotlin.random.Random

object LightsOutRules {
    const val SIZE = 5
    const val CELL_COUNT = SIZE * SIZE

    fun isSolved(cells: List<Boolean>): Boolean = cells.none { it }

    fun litCount(cells: List<Boolean>): Int = cells.count { it }

    fun toggle(cells: List<Boolean>, index: Int): List<Boolean> {
        if (index !in 0 until CELL_COUNT) return cells
        val row = index / SIZE
        val col = index % SIZE
        val next = cells.toMutableList()
        flip(next, row, col)
        flip(next, row - 1, col)
        flip(next, row + 1, col)
        flip(next, row, col - 1)
        flip(next, row, col + 1)
        return next
    }

    fun newBoard(random: Random = Random.Default, taps: Int = 8): List<Boolean> {
        var board = List(CELL_COUNT) { false }
        val chosen = (0 until CELL_COUNT).shuffled(random).take(taps.coerceIn(1, CELL_COUNT))
        for (idx in chosen) {
            board = toggle(board, idx)
        }
        if (isSolved(board)) {
            board = toggle(board, random.nextInt(CELL_COUNT))
        }
        return board
    }

    private fun flip(cells: MutableList<Boolean>, row: Int, col: Int) {
        if (row in 0 until SIZE && col in 0 until SIZE) {
            val idx = row * SIZE + col
            cells[idx] = !cells[idx]
        }
    }
}
