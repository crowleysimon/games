package com.crowleysimon.games.testing.robots.sudoku

import androidx.compose.ui.input.key.Key
import com.crowleysimon.games.sudoku.ui.screens.home.SudokuHomeScreen
import com.crowleysimon.games.sudoku.ui.screens.home.SudokuHomeViewModel
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import org.junit.Assert.assertEquals

/** Owns the home action list, saved-game state, and hardware-style Call shortcut. */
class SudokuHomeScreenRobot(
    harness: ScreenTestHarness,
) : ScreenRobot<ScreenTestHarness>(harness) {

    fun render(
        viewModel: SudokuHomeViewModel,
        onNewGame: () -> Unit = {},
        onStats: () -> Unit = {},
        onSettings: () -> Unit = {},
        onContinue: () -> Unit = {},
    ) {
        setContent {
            SudokuHomeScreen(
                viewModel = viewModel,
                onNewGame = onNewGame,
                onStats = onStats,
                onSettings = onSettings,
                onContinue = onContinue,
            )
        }
    }

    fun assertActionsAndEmptyState() {
        waitForIdle()
        assertEquals(2, textCount("New game"))
        assertEquals(2, textCount("Stats"))
        assertEquals(2, textCount("Settings"))
        assertTextExists("No saved game")
    }

    fun awaitContinue() {
        awaitText("Continue", timeoutMillis = 5_000)
        assertTextExists("Continue")
    }

    fun startNewGameWithCallKey() {
        waitForIdle()
        pressKey(Key.Call)
    }
}
