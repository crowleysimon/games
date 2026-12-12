package com.crowleysimon.games.fifteen.data

import kotlinx.serialization.Serializable

@Serializable
data class SavedFifteen(
    val cells: List<Int>,
    val initialCells: List<Int>,
    val moves: Int = 0,
    val won: Boolean = false,
)

@Serializable
data class StatsFifteen(
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val bestMoves: Int? = null,
)
