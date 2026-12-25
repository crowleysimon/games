package com.crowleysimon.games.testing.robots.sudoku

import androidx.compose.ui.input.key.Key
import com.crowleysimon.games.sudoku.ui.screens.difficulty.DifficultyScreen
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness

/** Owns numbered difficulty choices and the saved-game confirmation dialog. */
class DifficultyScreenRobot(
    harness: ScreenTestHarness,
) : ScreenRobot<ScreenTestHarness>(harness) {

    fun renderForNewGame(viewModel: GameViewModel) {
        setContent {
            DifficultyScreen(gameViewModel = viewModel, onStart = {})
        }
    }

    fun chooseHardByNumber() = pressKey(Key.Three)

    fun renderWithSavedGame() {
        setContent {
            DifficultyScreen(hasSavedGame = true, onStart = {})
        }
        waitForIdle()
    }

    fun chooseEasy() {
        clickText("EASY")
        waitForIdle()
    }

    fun cancelReplacement() {
        clickTag("confirm-cancel")
        waitForIdle()
    }
}
