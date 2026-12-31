package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.fifteen.ui.FifteenViewModel
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** The 15-Puzzle board's directional slides and direct #-Undo shortcut. */
class FifteenPuzzleGameRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun viewModel(): FifteenViewModel = app.viewModel()

    fun awaitBoard() {
        driver.awaitText("${driver.str(R.string.fifteen_moves)}:", substring = true)
    }

    fun slideUntilOneMoveSucceeds() {
        val directions = listOf(
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
        )
        for (direction in directions) {
            driver.press(direction)
            if (viewModel().state.value.moves > 0) break
        }
    }

    fun undoLastSlide() {
        driver.press(KeyEvent.KEYCODE_POUND)
    }

    fun backToHub() {
        driver.pressBack()
    }

    fun awaitStats() {
        driver.awaitText(driver.str(R.string.title_fifteen_stats))
    }
}
