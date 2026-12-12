package com.crowleysimon.games.memory.data

import kotlinx.serialization.Serializable

@Serializable
data class SavedMemory(
    val values: List<Int>,
    val matched: List<Boolean>,
    val moves: Int = 0,
    val won: Boolean = false,
)

@Serializable
data class StatsMemory(
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val bestMoves: Int? = null,
)
