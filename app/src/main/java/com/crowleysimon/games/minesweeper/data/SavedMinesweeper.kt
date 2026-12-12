package com.crowleysimon.games.minesweeper.data

import kotlinx.serialization.Serializable

@Serializable
data class SavedMinesweeper(
    val mines: List<Boolean>,
    val revealed: List<Boolean>,
    val flagged: List<Boolean>,
    val adjacent: List<Int>,
    val generated: Boolean,
    val won: Boolean = false,
    val lost: Boolean = false,
    val elapsedMs: Long = 0L,
)

@Serializable
data class StatsMinesweeper(
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val bestTimeMs: Long? = null,
)
