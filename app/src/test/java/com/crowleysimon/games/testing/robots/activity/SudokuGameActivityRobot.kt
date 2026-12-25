package com.crowleysimon.games.testing.robots.activity

import com.crowleysimon.games.R
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** Sudoku activity startup, real board-cell presence, digit entry, and Home Back transitions. */
class SudokuGameActivityRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun viewModel(): GameViewModel = app.viewModel()

    fun startEasy() {
        // FlowTestDriver deliberately uses KEYCODE_1 here: default selection is MEDIUM.
        driver.startEasySudoku()
    }

    fun enterDigit(digit: Int) {
        require(digit in 1..9) { "Sudoku board digits are 1 through 9" }
        driver.press(android.view.KeyEvent.KEYCODE_0 + digit)
    }

    fun boardCellCount(): Int = driver.cellCount()

    fun backToSavedHome() {
        driver.pressBack()
        driver.awaitText(driver.str(R.string.home_action_continue))
    }

    fun backToHome() {
        driver.pressBack()
    }
}
