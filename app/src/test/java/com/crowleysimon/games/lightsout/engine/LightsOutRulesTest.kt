package com.crowleysimon.games.lightsout.engine

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LightsOutRulesTest {

    @Test
    fun `toggle flips center and four orthogonal neighbors`() {
        val empty = List(LightsOutRules.CELL_COUNT) { false }
        val toggled = LightsOutRules.toggle(empty, 12) // (2, 2)

        assertTrue(toggled[12])
        assertTrue(toggled[7])
        assertTrue(toggled[17])
        assertTrue(toggled[11])
        assertTrue(toggled[13])
        assertEquals(5, LightsOutRules.litCount(toggled))
    }

    @Test
    fun `toggle on corner flips three cells`() {
        val empty = List(LightsOutRules.CELL_COUNT) { false }
        val toggled = LightsOutRules.toggle(empty, 0)

        assertTrue(toggled[0])
        assertTrue(toggled[1])
        assertTrue(toggled[5])
        assertEquals(3, LightsOutRules.litCount(toggled))
    }

    @Test
    fun `toggling same cell twice restores board`() {
        val board = LightsOutRules.newBoard(Random(99))
        assertFalse(LightsOutRules.isSolved(board))

        val once = LightsOutRules.toggle(board, 6)
        val twice = LightsOutRules.toggle(once, 6)
        assertEquals(board, twice)
    }
}
