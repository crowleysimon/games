package com.crowleysimon.games.game2048.engine

import kotlin.random.Random

enum class Direction { LEFT, RIGHT, UP, DOWN }

/** The board after a slide; [gained] is the sum of this move's merges. */
data class MoveResult(
    val cells: List<Int>,
    val gained: Int,
    val moved: Boolean,
)

/**
 * Pure 4×4 2048 rules.
 *
 * The board is row-major, 16 cells, 0 empty, otherwise a power of two. A move
 * compacts and merges each line once in the direction of travel; spawning is
 * separate so the view model can decide when a new tile appears.
 */
object Game2048Rules {
    const val SIZE = 4
    const val CELLS = SIZE * SIZE

    fun start(random: Random): List<Int> {
        val empty = List(CELLS) { 0 }
        return spawn(spawn(empty, random), random)
    }

    fun move(cells: List<Int>, direction: Direction): MoveResult {
        val out = IntArray(CELLS)
        var gained = 0
        var moved = false

        for (line in 0 until SIZE) {
            val indices = lineIndices(line, direction)
            val before = indices.map { cells[it] }
            val merged = mergeLine(before)
            gained += merged.gained
            if (merged.values != before) moved = true
            indices.forEachIndexed { position, index -> out[index] = merged.values[position] }
        }
        return MoveResult(out.toList(), gained, moved)
    }

    fun spawn(cells: List<Int>, random: Random): List<Int> {
        val empty = cells.indices.filter { cells[it] == 0 }
        if (empty.isEmpty()) return cells
        val target = empty[random.nextInt(empty.size)]
        val value = if (random.nextInt(10) == 0) 4 else 2
        return cells.toMutableList().also { it[target] = value }
    }

    fun canMove(cells: List<Int>): Boolean {
        if (cells.any { it == 0 }) return true
        for (row in 0 until SIZE) {
            for (column in 0 until SIZE) {
                val value = cells[row * SIZE + column]
                if (column + 1 < SIZE && cells[row * SIZE + column + 1] == value) return true
                if (row + 1 < SIZE && cells[(row + 1) * SIZE + column] == value) return true
            }
        }
        return false
    }

    fun maxTile(cells: List<Int>): Int = cells.maxOrNull() ?: 0

    /** Cell indices for one line, ordered from the edge being slid toward. */
    private fun lineIndices(line: Int, direction: Direction): List<Int> = when (direction) {
        Direction.LEFT -> (0 until SIZE).map { line * SIZE + it }
        Direction.RIGHT -> (SIZE - 1 downTo 0).map { line * SIZE + it }
        Direction.UP -> (0 until SIZE).map { it * SIZE + line }
        Direction.DOWN -> (SIZE - 1 downTo 0).map { it * SIZE + line }
    }

    private data class Merged(val values: List<Int>, val gained: Int)

    /** Compact, merge equal neighbours once, pad with zeros. */
    private fun mergeLine(line: List<Int>): Merged {
        val compact = line.filter { it != 0 }
        val values = mutableListOf<Int>()
        var gained = 0
        var index = 0
        while (index < compact.size) {
            val next = compact.getOrNull(index + 1)
            if (next != null && next == compact[index]) {
                val merged = compact[index] * 2
                values += merged
                gained += merged
                index += 2
            } else {
                values += compact[index]
                index += 1
            }
        }
        while (values.size < SIZE) values += 0
        return Merged(values, gained)
    }
}
