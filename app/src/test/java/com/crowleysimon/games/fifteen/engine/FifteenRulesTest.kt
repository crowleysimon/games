package com.crowleysimon.games.fifteen.engine

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FifteenRulesTest {

    @Test
    fun `newBoard is not solved and contains all 16 values`() {
        val board = FifteenRules.newBoard(Random(123))

        assertFalse(FifteenRules.isSolved(board))
        assertEquals((0 until FifteenRules.CELL_COUNT).toSet(), board.toSet())
    }

    @Test
    fun `slide moves adjacent tile into empty space and reverses back to solved`() {
        val movedUp = FifteenRules.slide(FifteenRules.SOLVED, FifteenDirection.UP)
        // Empty was at bottom-right (15), so UP cannot pull from row 4.
        assertEquals(FifteenRules.SOLVED, movedUp)

        val movedRight = FifteenRules.slide(FifteenRules.SOLVED, FifteenDirection.RIGHT)
        assertEquals(14, movedRight.indexOf(0))
        assertEquals(15, movedRight[15])

        val restored = FifteenRules.slide(movedRight, FifteenDirection.LEFT)
        assertTrue(FifteenRules.isSolved(restored))
    }

    @Test
    fun `slideTileAt only moves orthogonally adjacent tiles`() {
        val nonAdjacent = FifteenRules.slideTileAt(FifteenRules.SOLVED, 0)
        assertEquals(FifteenRules.SOLVED, nonAdjacent)

        val adjacent = FifteenRules.slideTileAt(FifteenRules.SOLVED, 11)
        assertEquals(11, adjacent.indexOf(0))
        assertEquals(12, adjacent[15])
    }
}
