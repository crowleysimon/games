package com.crowleysimon.games.ui.nav

import com.crowleysimon.games.sudoku.game.Difficulty as GameDifficulty

sealed interface Screen {
    data object Hub : Screen
    data object SudokuHome : Screen
    data class Game2048(val startNew: Boolean = false) : Screen
    data object More2048 : Screen
    data object Stats2048 : Screen
    data class Minesweeper(val startNew: Boolean = false) : Screen
    data object MoreMinesweeper : Screen
    data object StatsMinesweeper : Screen
    data class Snake(val startNew: Boolean = false) : Screen
    data object MoreSnake : Screen
    data object StatsSnake : Screen
    data class Fifteen(val startNew: Boolean = false) : Screen
    data object MoreFifteen : Screen
    data object StatsFifteen : Screen
    data class LightsOut(val startNew: Boolean = false) : Screen
    data object MoreLightsOut : Screen
    data object StatsLightsOut : Screen
    data class Mastermind(val startNew: Boolean = false) : Screen
    data object MoreMastermind : Screen
    data object StatsMastermind : Screen
    data class Memory(val startNew: Boolean = false) : Screen
    data object MoreMemory : Screen
    data object StatsMemory : Screen
    data class TowerDefence(val startNew: Boolean = false) : Screen
    data object MoreTowerDefence : Screen
    data object StatsTowerDefence : Screen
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
    is Screen.Minesweeper -> "minesweeper-game"
    Screen.MoreMinesweeper -> "minesweeper-more"
    Screen.StatsMinesweeper -> "minesweeper-stats"
    is Screen.Snake -> "snake-game"
    Screen.MoreSnake -> "snake-more"
    Screen.StatsSnake -> "snake-stats"
    is Screen.Fifteen -> "fifteen-game"
    Screen.MoreFifteen -> "fifteen-more"
    Screen.StatsFifteen -> "fifteen-stats"
    is Screen.LightsOut -> "lightsout-game"
    Screen.MoreLightsOut -> "lightsout-more"
    Screen.StatsLightsOut -> "lightsout-stats"
    is Screen.Mastermind -> "mastermind-game"
    Screen.MoreMastermind -> "mastermind-more"
    Screen.StatsMastermind -> "mastermind-stats"
    is Screen.Memory -> "memory-game"
    Screen.MoreMemory -> "memory-more"
    Screen.StatsMemory -> "memory-stats"
    is Screen.TowerDefence -> "towerdefence-game"
    Screen.MoreTowerDefence -> "towerdefence-more"
    Screen.StatsTowerDefence -> "towerdefence-stats"
    Screen.Game -> "game"
    Screen.More -> "more"
    Screen.Settings -> "settings"
    Screen.Stats -> "stats"
    is Screen.Complete -> "$COMPLETE_SAVE_KEY_PREFIX${this.difficulty.name}-${this.elapsedMs}-${if (this.isNewBest) 1 else 0}"
    Screen.Difficulty -> "difficulty"
}

private const val COMPLETE_SAVE_KEY_PREFIX = "complete-"

private val fixedScreensBySaveKey: Map<String, Screen> = listOf(
    Screen.Hub,
    Screen.SudokuHome,
    Screen.Game2048(),
    Screen.More2048,
    Screen.Stats2048,
    Screen.Minesweeper(),
    Screen.MoreMinesweeper,
    Screen.StatsMinesweeper,
    Screen.Snake(),
    Screen.MoreSnake,
    Screen.StatsSnake,
    Screen.Fifteen(),
    Screen.MoreFifteen,
    Screen.StatsFifteen,
    Screen.LightsOut(),
    Screen.MoreLightsOut,
    Screen.StatsLightsOut,
    Screen.Mastermind(),
    Screen.MoreMastermind,
    Screen.StatsMastermind,
    Screen.Memory(),
    Screen.MoreMemory,
    Screen.StatsMemory,
    Screen.TowerDefence(),
    Screen.MoreTowerDefence,
    Screen.StatsTowerDefence,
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
    val bestSeparator = remainder.lastIndexOf('-', separator - 1)
    if (bestSeparator <= 0) return null
    val difficulty = runCatching {
        GameDifficulty.valueOf(remainder.substring(0, bestSeparator))
    }.getOrNull() ?: return null
    val elapsedMs = remainder.substring(bestSeparator + 1, separator).toLongOrNull() ?: return null
    val isNewBest = when (remainder.substring(separator + 1)) {
        "1" -> true
        "0" -> false
        else -> return null
    }
    return Screen.Complete(elapsedMs = elapsedMs, difficulty = difficulty, isNewBest = isNewBest)
}
