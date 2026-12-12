package com.crowleysimon.games.mastermind.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class MastermindRulesTest {

    @Test
    fun `evaluate counts exact and misplaced digits without double-counting`() {
        val result = MastermindRules.evaluate(
            secret = listOf(1, 1, 2, 3),
            guess = listOf(1, 2, 1, 1),
        )
        assertEquals(1, result.exact)
        assertEquals(2, result.misplaced)
    }

    @Test
    fun `evaluate returns 4 exact on matching code`() {
        val result = MastermindRules.evaluate(
            secret = listOf(6, 4, 2, 1),
            guess = listOf(6, 4, 2, 1),
        )
        assertEquals(4, result.exact)
        assertEquals(0, result.misplaced)
    }
}
