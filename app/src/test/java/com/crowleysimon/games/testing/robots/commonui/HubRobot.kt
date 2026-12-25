package com.crowleysimon.games.testing.robots.commonui

import androidx.compose.ui.input.key.Key
import com.crowleysimon.games.games.GameId
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.ui.screens.hub.HubScreen
import com.crowleysimon.games.ui.screens.hub.HubViewModel
import org.junit.Assert.assertTrue

/** The registered games and hardware-key actions on the isolated hub screen. */
class HubRobot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    fun show(
        viewModel: HubViewModel,
        onOpen: (GameId) -> Unit,
        onNewGame: (GameId) -> Unit,
        onSettings: () -> Unit,
        onStats: (GameId) -> Unit,
    ) {
        setContent {
            HubScreen(
                viewModel = viewModel,
                onOpen = onOpen,
                onNewGame = onNewGame,
                onSettings = onSettings,
                onStats = onStats,
            )
        }
        waitForIdle()
    }

    fun assertSudokuRegistrationExists() {
        assertTextExists("Games")
        assertTextExists("Sudoku")
        assertTextExists("9×9 · Easy–Expert")
    }

    fun assertInProgressMarkerPresent() {
        assertTrue(textExists("In progress"))
    }

    fun pressOk() {
        pressKey(Key.DirectionCenter)
    }

    fun pressNewGame() {
        pressKey(Key.Call)
    }

    fun pressSettings() {
        pressKey(Key.Multiply)
    }

    fun pressStats() {
        pressKey(Key.Pound)
    }

    fun assertBothGameRegistrationsExist() {
        assertTextExists("Sudoku")
        assertTextExists("2048")
        assertTextExists("4×4 · slide to merge")
    }
}
