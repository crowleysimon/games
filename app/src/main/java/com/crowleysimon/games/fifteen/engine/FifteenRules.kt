package com.crowleysimon.games.fifteen.engine

import kotlin.math.abs
import kotlin.random.Random

enum class FifteenDirection(val dRow: Int, val dCol: Int) {
    UP(-1, 0),
    DOWN(1, 0),
    LEFT(0, -1),
    RIGHT(0, 1);

    fun opposite(): FifteenDirection = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
    }
}

object FifteenRules {
    const val SIZE = 4
    const val CELL_COUNT = SIZE * SIZE
    val SOLVED: List<Int> = List(CELL_COUNT) { if (it == CELL_COUNT - 1) 0 else it + 1 }

    fun isSolved(cells: List<Int>): Boolean = cells == SOLVED

    fun slide(cells: List<Int>, direction: FifteenDirection): List<Int> {
        val emptyIdx = cells.indexOf(0)
        if (emptyIdx < 0) return cells
        val emptyRow = emptyIdx / SIZE
        val emptyCol = emptyIdx % SIZE
        // Tile moves in `direction` into the empty space, so it comes from -direction.
        val tileRow = emptyRow - direction.dRow
        val tileCol = emptyCol - direction.dCol
        if (tileRow !in 0 until SIZE || tileCol !in 0 until SIZE) return cells
        val tileIdx = tileRow * SIZE + tileCol
        return swap(cells, emptyIdx, tileIdx)
    }

    fun slideTileAt(cells: List<Int>, tileIdx: Int): List<Int> {
        if (tileIdx !in 0 until CELL_COUNT) return cells
        val emptyIdx = cells.indexOf(0)
        if (emptyIdx < 0 || tileIdx == emptyIdx) return cells
        val dr = abs(tileIdx / SIZE - emptyIdx / SIZE)
        val dc = abs(tileIdx % SIZE - emptyIdx % SIZE)
        if (dr + dc != 1) return cells
        return swap(cells, emptyIdx, tileIdx)
    }

    fun newBoard(random: Random = Random.Default, shuffleMoves: Int = 80): List<Int> {
        var board = SOLVED
        var lastDir: FifteenDirection? = null
        var done = 0
        while (done < shuffleMoves) {
            val candidates = FifteenDirection.entries.filter { dir ->
                dir != lastDir?.opposite() && slide(board, dir) !== board
            }
            val pick = candidates[random.nextInt(candidates.size)]
            board = slide(board, pick)
            lastDir = pick
            done++
        }
        if (isSolved(board)) {
            val fallback = FifteenDirection.entries.first { slide(board, it) !== board }
            board = slide(board, fallback)
        }
        return board
    }

    private fun swap(cells: List<Int>, a: Int, b: Int): List<Int> {
        val next = cells.toMutableList()
        val tmp = next[a]
        next[a] = next[b]
        next[b] = tmp
        return next
    }
}
