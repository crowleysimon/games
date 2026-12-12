package com.crowleysimon.games.mastermind.data

import com.crowleysimon.games.mastermind.engine.MastermindGuess
import kotlinx.serialization.Serializable

@Serializable
data class SavedMastermind(
    val secret: List<Int>,
    val guesses: List<MastermindGuess>,
    val won: Boolean = false,
    val lost: Boolean = false,
)

@Serializable
data class StatsMastermind(
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val bestGuesses: Int? = null,
)
