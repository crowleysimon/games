package com.crowleysimon.games.mastermind.engine

import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
data class MastermindGuess(
    val digits: List<Int>,
    val exact: Int,
    val misplaced: Int,
)

object MastermindRules {
    const val CODE_LENGTH = 4
    const val MIN_DIGIT = 1
    const val MAX_DIGIT = 6
    const val MAX_GUESSES = 8

    fun newSecret(random: Random = Random.Default): List<Int> =
        List(CODE_LENGTH) { random.nextInt(MIN_DIGIT, MAX_DIGIT + 1) }

    fun evaluate(secret: List<Int>, guess: List<Int>): MastermindGuess {
        require(secret.size == CODE_LENGTH && guess.size == CODE_LENGTH)
        var exact = 0
        val secretRem = IntArray(MAX_DIGIT + 1)
        val guessRem = IntArray(MAX_DIGIT + 1)
        for (i in 0 until CODE_LENGTH) {
            if (secret[i] == guess[i]) {
                exact++
            } else {
                secretRem[secret[i]]++
                guessRem[guess[i]]++
            }
        }
        var misplaced = 0
        for (d in MIN_DIGIT..MAX_DIGIT) {
            misplaced += minOf(secretRem[d], guessRem[d])
        }
        return MastermindGuess(digits = guess, exact = exact, misplaced = misplaced)
    }
}
