package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.testing.robots.GamesAppRobot
import org.junit.Assert.assertTrue

/** Difficulty's selection choices and saved-game replacement confirmation. */
class SudokuDifficultyActivityRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun awaitSelection() {
        driver.awaitText(driver.str(R.string.title_difficulty))
    }

    fun awaitAllDifficulties() {
        awaitSelection()
        assertTrue("the difficulty picker lists EASY", driver.present(driver.str(R.string.difficulty_easy)))
        assertTrue("the difficulty picker lists MEDIUM", driver.present(driver.str(R.string.difficulty_medium)))
        assertTrue("the difficulty picker lists HARD", driver.present(driver.str(R.string.difficulty_hard)))
        assertTrue("the difficulty picker lists EXPERT", driver.present(driver.str(R.string.difficulty_expert)))
    }

    fun confirmSelected() {
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue("the game grid is up", driver.pumpUntil { driver.cellCount() == 81 })
    }

    fun chooseMedium() {
        driver.press(KeyEvent.KEYCODE_2)
        awaitNewGameConfirmation()
    }

    fun cancelNewGame() {
        clickText(driver.str(R.string.common_cancel))
        driver.awaitGone(driver.str(R.string.more_new_game_title))
        awaitSelection()
    }

    fun confirmNewGame() {
        clickText(driver.str(R.string.more_new_game_confirm))
    }

    private fun awaitNewGameConfirmation() {
        driver.awaitText(driver.str(R.string.more_new_game_title))
    }
}
