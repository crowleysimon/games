package com.crowleysimon.games.ui.nav

import com.crowleysimon.games.sudoku.game.Difficulty as GameDifficulty

sealed interface Screen {
    data object Hub : Screen
    data object SudokuHome : Screen
    data class Game2048(val startNew: Boolean = false) : Screen
    data object More2048 : Screen
    data object Stats2048 : Screen
    data object Game : Screen
    data object More : Screen
    data object Settings : Screen
    data object Stats : Screen
    data class Complete(
        val elapsedMs: Long = 0L,
        val difficulty: GameDifficulty = GameDifficulty.EASY,
        val isNewBest: Boolean = false,
    ) : Screen
    data object Difficulty : Screen
}

/**
 * Stable key for per-entry saveable state (focus/selection memory).
 */
fun Screen.saveKey(): String = when (this) {
    Screen.Hub -> "hub"
    Screen.SudokuHome -> "sudoku-home"
    is Screen.Game2048 -> "2048-game"
    Screen.More2048 -> "2048-more"
    Screen.Stats2048 -> "2048-stats"
    Screen.Game -> "game"
    Screen.More -> "more"
    Screen.Settings -> "settings"
    Screen.Stats -> "stats"
    is Screen.Complete -> "complete-${this.difficulty.name}-${this.elapsedMs}"
    Screen.Difficulty -> "difficulty"
}
