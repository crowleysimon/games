package com.crowleysimon.games.testing.robots.commonui

import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.ui.screens.stats.StatsScreen
import com.crowleysimon.games.ui.screens.stats.StatsViewModel

/** The isolated Sudoku statistics rows and their empty and failure states. */
class StatsRobot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    fun render(viewModel: StatsViewModel, onBack: () -> Unit) {
        setContent { StatsScreen(viewModel = viewModel, onBack = onBack) }
    }

    fun show(viewModel: StatsViewModel, onBack: () -> Unit) {
        render(viewModel, onBack)
        waitForIdle()
    }

    fun awaitRow(difficulty: Difficulty, best: String, completed: Int) {
        awaitText(row(difficulty, best, completed))
    }

    fun assertRowExists(difficulty: Difficulty, best: String, completed: Int) {
        assertTextExists(row(difficulty, best, completed))
    }

    fun assertRowAbsent(difficulty: Difficulty, best: String, completed: Int) {
        assertTextAbsent(row(difficulty, best, completed))
    }

    fun awaitEmptyState() {
        awaitText(EMPTY_STATE)
    }

    fun assertEmptyStateAbsent() {
        assertTextAbsent(EMPTY_STATE)
    }

    fun awaitUnavailableState() {
        awaitText("Statistics unavailable")
    }

    private fun row(difficulty: Difficulty, best: String, completed: Int): String {
        val numberedDifficulty = when (difficulty) {
            Difficulty.EASY -> "1 EASY"
            Difficulty.MEDIUM -> "2 MEDIUM"
            Difficulty.HARD -> "3 HARD"
            Difficulty.EXPERT -> "4 EXPERT"
        }
        return "$numberedDifficulty · Best $best · Completed $completed"
    }

    private companion object {
        const val EMPTY_STATE = "No completed puzzles yet"
    }
}
