package com.crowleysimon.games.memory.engine

import kotlin.random.Random

data class MemoryBoard(
    val values: List<Int>,
    val matched: List<Boolean> = List(MemoryRules.CELL_COUNT) { false },
    val revealed: List<Int> = emptyList(),
) {
    val matchedPairs: Int get() = matched.count { it } / 2
    val won: Boolean get() = matched.all { it }
}

data class MemoryFlipResult(
    val board: MemoryBoard,
    val countedMove: Boolean,
)

object MemoryRules {
    const val SIZE = 4
    const val CELL_COUNT = SIZE * SIZE
    const val PAIR_COUNT = CELL_COUNT / 2

    fun newBoard(random: Random = Random.Default): MemoryBoard {
        val pairs = ((1..PAIR_COUNT) + (1..PAIR_COUNT)).shuffled(random)
        return MemoryBoard(values = pairs)
    }

    fun flip(board: MemoryBoard, index: Int): MemoryFlipResult {
        if (index !in 0 until CELL_COUNT || board.won || board.matched[index] || index in board.revealed) {
            return MemoryFlipResult(board, countedMove = false)
        }

        val baseRevealed = if (board.revealed.size >= 2) emptyList() else board.revealed
        if (baseRevealed.isEmpty()) {
            return MemoryFlipResult(board.copy(revealed = listOf(index)), countedMove = false)
        }

        val first = baseRevealed.first()
        return if (board.values[first] == board.values[index]) {
            val nextMatched = board.matched.toMutableList()
            nextMatched[first] = true
            nextMatched[index] = true
            MemoryFlipResult(
                board = board.copy(matched = nextMatched, revealed = emptyList()),
                countedMove = true,
            )
        } else {
            MemoryFlipResult(
                board = board.copy(revealed = listOf(first, index)),
                countedMove = true,
            )
        }
    }

    fun hideMismatched(board: MemoryBoard): MemoryBoard {
        if (board.revealed.size < 2) return board
        return board.copy(revealed = emptyList())
    }
}
