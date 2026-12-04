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
    is Screen.Complete -> "$COMPLETE_SAVE_KEY_PREFIX${this.difficulty.name}-${this.elapsedMs}"
    Screen.Difficulty -> "difficulty"
}

private const val COMPLETE_SAVE_KEY_PREFIX = "complete-"

private val fixedScreensBySaveKey: Map<String, Screen> = listOf(
    Screen.Hub,
    Screen.SudokuHome,
    Screen.Game2048(),
    Screen.More2048,
    Screen.Stats2048,
    Screen.Game,
    Screen.More,
    Screen.Settings,
    Screen.Stats,
    Screen.Difficulty,
).associateBy { it.saveKey() }

/**
 * Reverses [saveKey] for the persisted navigation stack. Route arguments that
 * are one-shot commands rather than screen identity (such as
 * [Screen.Game2048.startNew]) intentionally restore as their default so a
 * recreated activity does not re-run them.
 */
fun screenFromSaveKey(key: String): Screen? {
    fixedScreensBySaveKey[key]?.let { return it }

    if (!key.startsWith(COMPLETE_SAVE_KEY_PREFIX)) return null
    val remainder = key.removePrefix(COMPLETE_SAVE_KEY_PREFIX)
    val separator = remainder.lastIndexOf('-')
    if (separator <= 0) return null
    val difficulty = runCatching {
        GameDifficulty.valueOf(remainder.substring(0, separator))
    }.getOrNull() ?: return null
    val elapsedMs = remainder.substring(separator + 1).toLongOrNull() ?: return null
    return Screen.Complete(elapsedMs = elapsedMs, difficulty = difficulty)
}
