package com.crowleysimon.games.snake.engine

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnakeRulesTest {

    @Test
    fun `step moves head forward and drops tail when not eating`() {
        val board = SnakeBoard(
            snake = listOf(112, 111, 110),
            direction = SnakeDirection.RIGHT,
            food = 0,
        )
        val next = SnakeRules.step(board, null, Random(1))

        assertEquals(listOf(113, 112, 111), next.snake)
        assertEquals(0, next.score)
        assertFalse(next.gameOver)
    }

    @Test
    fun `opposite direction request is ignored`() {
        val board = SnakeBoard(
            snake = listOf(112, 111, 110),
            direction = SnakeDirection.RIGHT,
            food = 0,
        )
        val next = SnakeRules.step(board, SnakeDirection.LEFT, Random(1))

        assertEquals(SnakeDirection.RIGHT, next.direction)
        assertEquals(listOf(113, 112, 111), next.snake)
    }

    @Test
    fun `eating food grows snake and increments score`() {
        val board = SnakeBoard(
            snake = listOf(112, 111, 110),
            direction = SnakeDirection.RIGHT,
            food = 113,
        )
        val next = SnakeRules.step(board, null, Random(1))

        assertEquals(listOf(113, 112, 111, 110), next.snake)
        assertEquals(SnakeRules.POINTS_PER_FOOD, next.score)
        assertTrue(next.food !in next.snake)
    }

    @Test
    fun `hitting wall triggers game over`() {
        val board = SnakeBoard(
            snake = listOf(14, 13, 12),
            direction = SnakeDirection.RIGHT,
            food = 0,
        )
        val next = SnakeRules.step(board, null, Random(1))

        assertTrue(next.gameOver)
    }
}
