package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.testing.robots.GamesAppRobot
import org.junit.Assert.assertTrue

/** Numeric catalog selection, remembered game selection, Settings, and Stats on the Hub. */
class GamesHubRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun awaitReady() {
        driver.awaitText(driver.str(R.string.title_hub))
    }

    fun awaitLightsOutSelected() = awaitGame(R.string.game_lightsout_subtitle)

    fun awaitFifteenSelected() = awaitGame(R.string.game_fifteen_subtitle)

    fun awaitMastermindSelected() = awaitGame(R.string.game_mastermind_subtitle)

    fun awaitMinesweeperSelected() = awaitGame(R.string.game_minesweeper_subtitle)

    fun openLightsOut() = openGame(R.string.game_lightsout_subtitle, KeyEvent.KEYCODE_6)

    fun openFifteen() = openGame(R.string.game_fifteen_subtitle, KeyEvent.KEYCODE_5)

    fun openMastermind() = openGame(R.string.game_mastermind_subtitle, KeyEvent.KEYCODE_7)

    fun openMinesweeper() = openGame(R.string.game_minesweeper_subtitle, KeyEvent.KEYCODE_3)

    fun open2048() {
        awaitReady()
        driver.press(KeyEvent.KEYCODE_2)
    }

    fun openSudoku() {
        awaitReady()
        assertTrue("the hub lists Sudoku", driver.present(driver.str(R.string.game_sudoku_title)))
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText(driver.str(R.string.home_action_new_game))
    }

    fun selectNextGame() {
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
    }

    fun openSelectedGameStats() {
        driver.press(KeyEvent.KEYCODE_POUND)
    }

    fun openSettings() {
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.title_settings))
    }

    fun requestNewGameForSelectedGame() {
        driver.press(KeyEvent.KEYCODE_CALL)
    }

    fun await2048NewGameConfirmation() {
        driver.awaitText(driver.str(R.string.game_2048_new_game_title))
    }

    fun cancel2048NewGame() {
        clickText(driver.str(R.string.common_cancel))
    }

    fun hasInProgressMarker(): Boolean = driver.present(driver.str(R.string.hub_in_progress))

    fun awaitInProgressMarker() {
        driver.awaitText(driver.str(R.string.hub_in_progress))
    }

    fun awaitSudokuStats() {
        driver.awaitText(driver.str(R.string.title_stats))
    }

    fun await2048Stats() {
        driver.awaitText(driver.str(R.string.title_2048_stats))
    }

    /** These flows originally used a real BACK key DOWN/UP rather than the dispatcher helper. */
    fun hardwareBackToHub() {
        driver.press(KeyEvent.KEYCODE_BACK)
        awaitReady()
    }

    private fun awaitGame(subtitle: Int) {
        driver.awaitText(driver.str(subtitle))
    }

    private fun openGame(subtitle: Int, numericShortcut: Int) {
        awaitGame(subtitle)
        driver.press(numericShortcut)
    }
}
