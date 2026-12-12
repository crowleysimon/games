package com.crowleysimon.games.minesweeper.engine

import kotlin.random.Random

/**
 * Pure 9x9 Minesweeper rules (10 mines, first-tap safety, flood fill, and chording).
 */
data class MinesweeperBoard(
    val mines: List<Boolean> = List(MinesweeperRules.CELL_COUNT) { false },
    val revealed: List<Boolean> = List(MinesweeperRules.CELL_COUNT) { false },
    val flagged: List<Boolean> = List(MinesweeperRules.CELL_COUNT) { false },
    val adjacent: List<Int> = List(MinesweeperRules.CELL_COUNT) { 0 },
    val generated: Boolean = false,
    val won: Boolean = false,
    val lost: Boolean = false,
) {
    val gameOver: Boolean get() = won || lost
    val flagsRemaining: Int get() = MinesweeperRules.MINE_COUNT - flagged.count { it }
}

object MinesweeperRules {
    const val SIZE = 9
    const val CELL_COUNT = SIZE * SIZE
    const val MINE_COUNT = 10

    fun newBoard(): MinesweeperBoard = MinesweeperBoard()

    fun neighbors(index: Int): List<Int> {
        val row = index / SIZE
        val col = index % SIZE
        val result = ArrayList<Int>(8)
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = row + dr
                val nc = col + dc
                if (nr in 0 until SIZE && nc in 0 until SIZE) {
                    result.add(nr * SIZE + nc)
                }
            }
        }
        return result
    }

    fun reveal(board: MinesweeperBoard, index: Int, random: Random = Random.Default): MinesweeperBoard {
        if (index !in 0 until CELL_COUNT || board.gameOver || board.flagged[index]) return board

        val seeded = if (!board.generated) placeMines(board, safeCenter = index, random = random) else board

        if (seeded.revealed[index]) {
            return chord(seeded, index)
        }

        if (seeded.mines[index]) {
            return triggerLoss(seeded)
        }

        val nextRevealed = seeded.revealed.toMutableList()
        floodReveal(seeded, index, nextRevealed)
        return finalizeReveal(seeded, nextRevealed)
    }

    fun toggleFlag(board: MinesweeperBoard, index: Int): MinesweeperBoard {
        if (index !in 0 until CELL_COUNT || board.gameOver || board.revealed[index]) return board
        val nextFlagged = board.flagged.toMutableList()
        nextFlagged[index] = !nextFlagged[index]
        return board.copy(flagged = nextFlagged)
    }

    private fun chord(board: MinesweeperBoard, index: Int): MinesweeperBoard {
        val count = board.adjacent[index]
        if (count <= 0) return board
        val nbrs = neighbors(index)
        if (nbrs.count { board.flagged[it] } != count) return board

        val toOpen = nbrs.filter { !board.revealed[it] && !board.flagged[it] }
        if (toOpen.isEmpty()) return board
        if (toOpen.any { board.mines[it] }) {
            return triggerLoss(board)
        }

        val nextRevealed = board.revealed.toMutableList()
        for (cell in toOpen) {
            floodReveal(board, cell, nextRevealed)
        }
        return finalizeReveal(board, nextRevealed)
    }

    private fun floodReveal(board: MinesweeperBoard, start: Int, revealed: MutableList<Boolean>) {
        val queue = ArrayDeque<Int>()
        if (!revealed[start] && !board.flagged[start]) {
            revealed[start] = true
            if (board.adjacent[start] == 0) queue.add(start)
        }
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (nbr in neighbors(current)) {
                if (!revealed[nbr] && !board.flagged[nbr] && !board.mines[nbr]) {
                    revealed[nbr] = true
                    if (board.adjacent[nbr] == 0) queue.add(nbr)
                }
            }
        }
    }

    private fun triggerLoss(board: MinesweeperBoard): MinesweeperBoard {
        val allMinesShown = board.revealed.indices.map { i -> board.revealed[i] || board.mines[i] }
        return board.copy(revealed = allMinesShown, lost = true)
    }

    private fun finalizeReveal(board: MinesweeperBoard, nextRevealed: List<Boolean>): MinesweeperBoard {
        val won = (0 until CELL_COUNT).all { i -> board.mines[i] || nextRevealed[i] }
        val nextFlagged = if (won) {
            board.flagged.indices.map { i -> board.flagged[i] || board.mines[i] }
        } else {
            board.flagged
        }
        return board.copy(revealed = nextRevealed, flagged = nextFlagged, won = won)
    }

    private fun placeMines(board: MinesweeperBoard, safeCenter: Int, random: Random): MinesweeperBoard {
        val safeZone = (neighbors(safeCenter) + safeCenter).toSet()
        val candidates = (0 until CELL_COUNT).filter { it !in safeZone }.shuffled(random)
        val minePositions = candidates.take(MINE_COUNT).toSet()
        val mines = List(CELL_COUNT) { it in minePositions }
        val adjacent = List(CELL_COUNT) { i ->
            if (mines[i]) 0 else neighbors(i).count { mines[it] }
        }
        return board.copy(mines = mines, adjacent = adjacent, generated = true)
    }
}
