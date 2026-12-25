package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.minesweeper.ui.MinesweeperViewModel
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** Minesweeper cursor movement, cell reveal, and #-flag controls. */
class MinesweeperGameRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun viewModel(): MinesweeperViewModel = app.viewModel()

    fun awaitMinesLeft(count: Int) {
        driver.awaitText(driver.str(R.string.minesweeper_mines_left, count))
    }

    fun moveCursorDown() {
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
    }

    fun toggleFlag() {
        driver.press(KeyEvent.KEYCODE_POUND)
    }

    fun revealCurrentCell() {
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
    }

    fun backToHub() {
        driver.pressBack()
    }

    fun awaitStats() {
        driver.awaitText(driver.str(R.string.title_minesweeper_stats))
    }
}
