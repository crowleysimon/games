package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.testing.FlowTestDriver
import com.crowleysimon.games.testing.robots.GamesAppRobot
import org.junit.Assert.assertTrue

/** The specific hub-to-Sudoku flow from MainActivity, including its D-pad choice. */
class SudokuMenuRobot(private val app: GamesAppRobot) {
    private val driver get() = app.driver

    fun openMenu() {
        driver.awaitText(driver.str(R.string.title_hub))
        assertTrue("the hub lists Sudoku", driver.present(driver.str(R.string.game_sudoku_title)))
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText(driver.str(R.string.home_action_new_game))
    }

    fun startEasyWithCenter() {
        openMenu()
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText(driver.str(R.string.title_difficulty))
        assertTrue("the difficulty picker lists EASY", driver.present(driver.str(R.string.difficulty_easy)))
        assertTrue("the difficulty picker lists MEDIUM", driver.present(driver.str(R.string.difficulty_medium)))
        assertTrue("the difficulty picker lists HARD", driver.present(driver.str(R.string.difficulty_hard)))
        assertTrue("the difficulty picker lists EXPERT", driver.present(driver.str(R.string.difficulty_expert)))
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue("the game grid is up", driver.pumpUntil { driver.cellCount() == 81 })
    }
}
