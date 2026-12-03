package com.crowleysimon.games.settings

import com.crowleysimon.games.sudoku.game.Difficulty

data class Settings(
    val hintBarStyle: HintBarStyle = HintBarStyle.DEFAULT,
    val defaultDifficulty: Difficulty = Difficulty.MEDIUM,
    val showTimer: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)
