package com.crowleysimon.games.sudoku.game

import androidx.annotation.StringRes
import com.crowleysimon.games.R
import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty(val givensTarget: IntRange) {
    EASY(36..40),
    MEDIUM(30..34),
    HARD(26..30),
    EXPERT(22..26);

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            EASY -> R.string.difficulty_easy
            MEDIUM -> R.string.difficulty_medium
            HARD -> R.string.difficulty_hard
            EXPERT -> R.string.difficulty_expert
        }
}
