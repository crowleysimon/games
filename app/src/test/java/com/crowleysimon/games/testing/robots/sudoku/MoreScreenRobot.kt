package com.crowleysimon.games.testing.robots.sudoku

import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.sudoku.ui.screens.more.MoreScreen
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness

/** Owns More row labels (whose shortcuts shift when Undo appears) and restart confirmation. */
class MoreScreenRobot(
    harness: ScreenTestHarness,
) : ScreenRobot<ScreenTestHarness>(harness) {

    fun render(gameViewModel: GameViewModel, onBack: () -> Unit = {}) {
        setContent {
            MoreScreen(
                gameViewModel = gameViewModel,
                onNewGame = {},
                onSettings = {},
                onBack = onBack,
            )
        }
        waitForIdle()
    }

    fun renderUsingViewModelAlias(viewModel: GameViewModel) {
        setContent {
            MoreScreen(viewModel = viewModel, onNewGame = {}, onSettings = {}, onBack = {})
        }
        waitForIdle()
    }

    fun assertInitialRows() {
        assertUndoMissing()
        assertTextExists("1 Erase cell")
        assertTextExists("2 Restart")
        assertTextExists("3 New game")
        assertTextExists("4 Settings")
    }

    fun assertUndoMissing() = assertTextAbsent("Undo", substring = true)

    fun assertUndoAvailable() = assertTextExists("1 Undo")

    fun awaitUndoAvailable() {
        waitForIdle()
        assertUndoAvailable()
    }

    fun undo() = clickText("1 Undo")

    fun eraseCell() = clickText("2 Erase cell")

    fun requestRestartWithUndoAvailable() {
        clickText("3 Restart")
        waitForIdle()
    }

    fun requestRestartFromInitialRows() {
        clickText("2 Restart")
        waitForIdle()
    }

    fun confirmRestart() = clickTag("confirm-action")

    fun cancelRestart() {
        clickTag("confirm-cancel")
        waitForIdle()
    }
}
