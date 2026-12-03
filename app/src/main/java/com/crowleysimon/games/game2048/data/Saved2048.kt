package com.crowleysimon.games.game2048.data

import kotlinx.serialization.Serializable

/** An in-progress 2048 board. A save only exists once the player has moved. */
@Serializable
data class Saved2048(
    val cells: List<Int> = List(16) { 0 },
    val score: Int = 0,
    /** True once the 2048 win has been recorded; prevents a second award. */
    val won: Boolean = false,
)

/** Career record for 2048. "Games played" counts games that were actually moved. */
@Serializable
data class Stats2048(
    val bestScore: Int = 0,
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val bestTile: Int = 0,
)
