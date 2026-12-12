package com.crowleysimon.games.snake.engine

import kotlin.random.Random

enum class SnakeDirection(val dRow: Int, val dCol: Int) {
    UP(-1, 0),
    DOWN(1, 0),
    LEFT(0, -1),
    RIGHT(0, 1);

    fun isOpposite(other: SnakeDirection): Boolean =
        dRow + other.dRow == 0 && dCol + other.dCol == 0
}

data class SnakeBoard(
    val snake: List<Int>,
    val direction: SnakeDirection,
    val food: Int,
    val score: Int = 0,
    val gameOver: Boolean = false,
)

object SnakeRules {
    const val SIZE = 15
    const val CELL_COUNT = SIZE * SIZE
    const val POINTS_PER_FOOD = 10

    fun newBoard(random: Random = Random.Default): SnakeBoard {
        val centerRow = SIZE / 2
        val centerCol = SIZE / 2
        val snake = listOf(
            centerRow * SIZE + centerCol,
            centerRow * SIZE + (centerCol - 1),
            centerRow * SIZE + (centerCol - 2),
        )
        val food = spawnFood(snake, random)
        return SnakeBoard(
            snake = snake,
            direction = SnakeDirection.RIGHT,
            food = food,
            score = 0,
            gameOver = false,
        )
    }

    fun step(
        board: SnakeBoard,
        requestedDirection: SnakeDirection?,
        random: Random = Random.Default,
    ): SnakeBoard {
        if (board.gameOver) return board

        val nextDir = if (requestedDirection != null && !requestedDirection.isOpposite(board.direction)) {
            requestedDirection
        } else {
            board.direction
        }

        val head = board.snake.first()
        val nextRow = head / SIZE + nextDir.dRow
        val nextCol = head % SIZE + nextDir.dCol
        if (nextRow !in 0 until SIZE || nextCol !in 0 until SIZE) {
            return board.copy(direction = nextDir, gameOver = true)
        }

        val nextHead = nextRow * SIZE + nextCol
        val eating = nextHead == board.food
        val bodyToCheck = if (eating) board.snake else board.snake.dropLast(1)
        if (nextHead in bodyToCheck) {
            return board.copy(direction = nextDir, gameOver = true)
        }

        val nextSnake = if (eating) {
            listOf(nextHead) + board.snake
        } else {
            listOf(nextHead) + board.snake.dropLast(1)
        }
        val nextScore = if (eating) board.score + POINTS_PER_FOOD else board.score
        val nextFood = if (eating) spawnFood(nextSnake, random) else board.food
        val filledBoard = eating && nextFood < 0

        return board.copy(
            snake = nextSnake,
            direction = nextDir,
            food = if (nextFood >= 0) nextFood else board.food,
            score = nextScore,
            gameOver = filledBoard,
        )
    }

    private fun spawnFood(snake: List<Int>, random: Random): Int {
        val occupied = snake.toHashSet()
        val open = (0 until CELL_COUNT).filter { it !in occupied }
        if (open.isEmpty()) return -1
        return open[random.nextInt(open.size)]
    }
}
