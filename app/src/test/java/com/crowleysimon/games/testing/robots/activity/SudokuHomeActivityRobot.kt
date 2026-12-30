package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** Sudoku Home's Continue/New game selection and rebuilt-Back-stack destination. */
class SudokuHomeActivityRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun openNewGame() {
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText(driver.str(R.string.title_difficulty))
    }

    fun chooseNewGameBelowContinue() {
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
    }

    fun awaitHome() {
        driver.awaitText(driver.str(R.string.home_action_new_game))
    }

    fun hasSudokuTitle(): Boolean = driver.present(driver.str(R.string.title_sudoku))
}
