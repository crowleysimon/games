package com.crowleysimon.games.lightsout.data

import kotlinx.serialization.Serializable

@Serializable
data class SavedLightsOut(
    val cells: List<Boolean>,
    val initialCells: List<Boolean>,
    val moves: Int = 0,
    val won: Boolean = false,
)

@Serializable
data class StatsLightsOut(
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val bestMoves: Int? = null,
)
