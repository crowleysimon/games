package com.crowleysimon.games.testing.robots.game2048

import androidx.compose.ui.input.key.Key
import com.crowleysimon.games.game2048.ui.Game2048Screen
import com.crowleysimon.games.game2048.ui.Game2048ViewModel
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/** The 2048 board's rendering, keyboard controls, and status dialogs. */
open class Game2048Robot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    fun show(
        viewModel: Game2048ViewModel,
        startNew: Boolean = false,
        onMore: () -> Unit = {},
    ) {
        setContent { Game2048Screen(viewModel = viewModel, startNew = startNew, onMore = onMore) }
        waitForIdle()
    }

    fun awaitStarted(viewModel: Game2048ViewModel) {
        waitUntil { viewModel.state.value.started }
    }

    fun awaitGameOver(viewModel: Game2048ViewModel) {
        waitUntil { viewModel.state.value.gameOver }
    }

    fun awaitWin(viewModel: Game2048ViewModel) {
        waitUntil { viewModel.state.value.showWin }
    }

    fun assertBoardAndScoresShown() {
        assertTrue(textCount("2048") > 0)
        assertTextExists("Score")
        assertTextExists("Best")
        assertEquals(16, tagCount("tile"))
    }

    fun slideRight() {
        pressKey(Key.DirectionRight)
    }

    fun slideLeft() {
        pressKey(Key.DirectionLeft)
    }

    fun undo() {
        pressKey(Key.Pound)
    }

    fun requestNewGame() {
        pressKey(Key.Call)
    }

    fun pressOk() {
        pressKey(Key.DirectionCenter)
    }

    fun openMore() {
        pressKey(Key.Multiply)
    }

    fun assertNewGameConfirmationShown() {
        assertTextExists("New game?")
    }

    fun assertNewGameConfirmationAbsent() {
        assertEquals(0, textCount("New game?"))
    }

    fun assertGameOverShown(score: Int) {
        assertGameOverTitleShown()
        assertTextExists("Score: $score")
    }

    fun assertGameOverTitleShown() {
        assertTextExists("Game over")
    }

    fun assertGameOverHidden() {
        assertTextAbsent("Game over")
    }

    fun assertWinBannerShown() {
        assertTextExists("You made 2048! Press OK to keep going.")
    }
}
