package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** Difficulty's numeric MEDIUM choice and saved-game replacement confirmation. */
class SudokuDifficultyActivityRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun awaitSelection() {
        driver.awaitText(driver.str(R.string.title_difficulty))
    }

    fun chooseMedium() {
        driver.press(KeyEvent.KEYCODE_2)
        awaitNewGameConfirmation()
    }

    fun cancelNewGame() {
        clickDialogText(driver.str(R.string.common_cancel))
        driver.awaitGone(driver.str(R.string.more_new_game_title))
        awaitSelection()
    }

    fun confirmNewGame() {
        clickDialogText(driver.str(R.string.more_new_game_confirm))
    }

    private fun awaitNewGameConfirmation() {
        driver.awaitText(driver.str(R.string.more_new_game_title))
    }
}
