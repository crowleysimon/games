package com.crowleysimon.games.snake.data

import com.crowleysimon.games.snake.engine.SnakeDirection
import kotlinx.serialization.Serializable

@Serializable
data class SavedSnake(
    val snake: List<Int>,
    val direction: SnakeDirection,
    val food: Int,
    val score: Int = 0,
    val gameOver: Boolean = false,
)

@Serializable
data class StatsSnake(
    val highScore: Int = 0,
    val gamesPlayed: Int = 0,
    val bestLength: Int = 0,
)
