package com.crowleysimon.games.minesweeper.engine

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MinesweeperRulesTest {

    @Test
    fun `first reveal is always safe and places exact mine count`() {
        val board = MinesweeperRules.reveal(MinesweeperRules.newBoard(), 40, Random(42))

        assertTrue(board.generated)
        assertFalse(board.lost)
        assertTrue(board.revealed[40])
        assertEquals(MinesweeperRules.MINE_COUNT, board.mines.count { it })
        assertFalse(board.mines[40])
    }

    @Test
    fun `flagging prevents reveal and decrements remaining count`() {
        val initial = MinesweeperRules.reveal(MinesweeperRules.newBoard(), 0, Random(7))
        val target = (0 until MinesweeperRules.CELL_COUNT).first { !initial.revealed[it] }

        val flagged = MinesweeperRules.toggleFlag(initial, target)
        assertTrue(flagged.flagged[target])
        assertEquals(MinesweeperRules.MINE_COUNT - 1, flagged.flagsRemaining)

        val afterRevealAttempt = MinesweeperRules.reveal(flagged, target)
        assertFalse(afterRevealAttempt.revealed[target])
    }

    @Test
    fun `revealing all non-mine cells wins and auto-flags mines`() {
        val mines = List(MinesweeperRules.CELL_COUNT) { it < MinesweeperRules.MINE_COUNT }
        val adjacent = List(MinesweeperRules.CELL_COUNT) { i ->
            if (mines[i]) 0 else MinesweeperRules.neighbors(i).count { mines[it] }
        }
        var board = MinesweeperBoard(mines = mines, adjacent = adjacent, generated = true)

        for (i in MinesweeperRules.MINE_COUNT until MinesweeperRules.CELL_COUNT) {
            if (!board.revealed[i]) {
                board = MinesweeperRules.reveal(board, i)
            }
        }

        assertTrue(board.won)
        assertFalse(board.lost)
        assertEquals(0, board.flagsRemaining)
    }

    @Test
    fun `chording reveals unflagged neighbors when adjacent flags match`() {
        val mines = List(MinesweeperRules.CELL_COUNT) { it == 0 }
        val adjacent = List(MinesweeperRules.CELL_COUNT) { i ->
            if (mines[i]) 0 else MinesweeperRules.neighbors(i).count { mines[it] }
        }
        var board = MinesweeperBoard(mines = mines, adjacent = adjacent, generated = true)
        board = MinesweeperRules.reveal(board, 1) // adjacent[1] == 1
        board = MinesweeperRules.toggleFlag(board, 0)
        board = MinesweeperRules.reveal(board, 1) // chord

        assertTrue(board.revealed[2])
        assertTrue(board.revealed[10])
        assertFalse(board.lost)
    }
}
