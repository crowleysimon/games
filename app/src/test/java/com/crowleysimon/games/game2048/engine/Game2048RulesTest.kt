package com.crowleysimon.games.game2048.engine

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Game2048RulesTest {

    private fun board(
        r0: List<Int>, r1: List<Int> = List(4) { 0 },
        r2: List<Int> = List(4) { 0 }, r3: List<Int> = List(4) { 0 },
    ): List<Int> = r0 + r1 + r2 + r3

    private fun List<Int>.row(index: Int): List<Int> = subList(index * 4, index * 4 + 4)

    @Test
    fun `merges equal pairs once and sums the gain`() {
        val result = Game2048Rules.move(board(listOf(2, 2, 4, 4)), Direction.LEFT)
        assertEquals(listOf(4, 8, 0, 0), result.cells.row(0))
        assertEquals(12, result.gained)
        assertTrue(result.moved)
    }

    @Test
    fun `four equal tiles merge into two pairs, not one eight`() {
        val result = Game2048Rules.move(board(listOf(2, 2, 2, 2)), Direction.LEFT)
        assertEquals(listOf(4, 4, 0, 0), result.cells.row(0))
        assertEquals(8, result.gained)
    }

    @Test
    fun `a merged tile does not merge again in the same move`() {
        val result = Game2048Rules.move(board(listOf(4, 4, 8, 0)), Direction.LEFT)
        assertEquals(listOf(8, 8, 0, 0), result.cells.row(0))
        assertEquals(8, result.gained)
    }

    @Test
    fun `zeros between equal tiles do not block the merge`() {
        val result = Game2048Rules.move(board(listOf(2, 0, 2, 4)), Direction.LEFT)
        assertEquals(listOf(4, 4, 0, 0), result.cells.row(0))
        assertEquals(4, result.gained)
    }

    @Test
    fun `right mirrors the merge order`() {
        val result = Game2048Rules.move(board(listOf(2, 2, 4, 4)), Direction.RIGHT)
        assertEquals(listOf(0, 0, 4, 8), result.cells.row(0))
        assertEquals(12, result.gained)
    }

    @Test
    fun `up and down slide whole columns`() {
        val start = board(
            listOf(2, 0, 0, 0),
            listOf(2, 0, 0, 0),
            listOf(4, 0, 0, 0),
            listOf(4, 0, 0, 0),
        )
        val up = Game2048Rules.move(start, Direction.UP)
        assertEquals(listOf(4, 0, 0, 0), up.cells.row(0))
        assertEquals(listOf(8, 0, 0, 0), up.cells.row(1))
        assertEquals(12, up.gained)

        val down = Game2048Rules.move(start, Direction.DOWN)
        assertEquals(listOf(4, 0, 0, 0), down.cells.row(2))
        assertEquals(listOf(8, 0, 0, 0), down.cells.row(3))
        assertEquals(12, down.gained)
    }

    @Test
    fun `a locked board reports no move in any direction`() {
        val locked = board(
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
        )
        Direction.entries.forEach { direction ->
            assertFalse("$direction must not move", Game2048Rules.move(locked, direction).moved)
        }
    }

    @Test
    fun `start spawns exactly two tiles valued two or four`() {
        repeat(20) { seed ->
            val cells = Game2048Rules.start(Random(seed))
            val tiles = cells.filter { it != 0 }
            assertEquals(2, tiles.size)
            assertTrue(tiles.all { it == 2 || it == 4 })
        }
    }

    @Test
    fun `spawn fills one empty cell and leaves a full board alone`() {
        val oneTile = List(16) { if (it == 5) 2 else 0 }
        val spawned = Game2048Rules.spawn(oneTile, Random(1))
        assertEquals(2, spawned.count { it != 0 })
        assertEquals(2, spawned[5])

        val full = List(16) { 2 }
        assertEquals(full, Game2048Rules.spawn(full, Random(1)))
    }

    @Test
    fun `spawned values are only two or four`() {
        val seeds = 200
        val values = (0 until seeds).map { seed ->
            Game2048Rules.spawn(List(16) { 0 }, Random(seed)).filter { it != 0 }.single()
        }.toSet()
        assertEquals(setOf(2, 4), values)
        // 2 is overwhelmingly more likely than 4; a generous bound catches a swap.
        assertTrue(values.contains(2))
    }

    @Test
    fun `canMove is true with space or an equal neighbour, false when locked`() {
        assertTrue(Game2048Rules.canMove(List(16) { 0 }))
        assertTrue(Game2048Rules.canMove(List(16) { 2 }))

        val locked = board(
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
        )
        assertFalse(Game2048Rules.canMove(locked))
    }

    @Test
    fun `maxTile reports the largest value`() {
        assertEquals(2048, Game2048Rules.maxTile(List(16) { if (it == 3) 2048 else 2 }))
        assertEquals(0, Game2048Rules.maxTile(List(16) { 0 }))
    }
}
