package com.crowleysimon.games.sudoku.data

import kotlinx.serialization.Serializable

@Serializable
data class Stats(
    val bestMs: Map<String, Long> = emptyMap(),
    val completed: Map<String, Int> = emptyMap(),
)
