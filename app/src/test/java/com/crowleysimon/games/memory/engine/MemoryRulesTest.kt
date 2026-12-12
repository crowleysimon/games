package com.crowleysimon.games.memory.engine

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryRulesTest {

    @Test
    fun `newBoard has 16 cards with 2 of each value 1 to 8`() {
        val board = MemoryRules.newBoard(Random(10))
        assertEquals(MemoryRules.CELL_COUNT, board.values.size)
        for (v in 1..MemoryRules.PAIR_COUNT) {
            assertEquals(2, board.values.count { it == v })
        }
    }

    @Test
    fun `matching pair marks both matched and counts one move`() {
        val board = MemoryBoard(values = listOf(1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8))
        val first = MemoryRules.flip(board, 0)
        assertFalse(first.countedMove)
        assertEquals(listOf(0), first.board.revealed)

        val second = MemoryRules.flip(first.board, 1)
        assertTrue(second.countedMove)
        assertTrue(second.board.matched[0])
        assertTrue(second.board.matched[1])
        assertTrue(second.board.revealed.isEmpty())
    }

    @Test
    fun `mismatched pair leaves both revealed until next flip or hide`() {
        val board = MemoryBoard(values = listOf(1, 2, 1, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8))
        val first = MemoryRules.flip(board, 0)
        val second = MemoryRules.flip(first.board, 1)
        assertTrue(second.countedMove)
        assertEquals(listOf(0, 1), second.board.revealed)
        assertFalse(second.board.matched[0])

        val third = MemoryRules.flip(second.board, 2)
        assertFalse(third.countedMove)
        assertEquals(listOf(2), third.board.revealed)
    }
}
