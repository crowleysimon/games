package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.robots.GamesAppRobot
import org.junit.Assert.assertTrue

/** Real-activity Sudoku board controls, cursor navigation, and Home Back transitions. */
class SudokuGameRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun viewModel(): GameViewModel = app.viewModel()

    fun startEasy() {
        // FlowTestDriver deliberately uses KEYCODE_1 here: default selection is MEDIUM.
        driver.startEasySudoku()
    }

    fun enterDigit(digit: Int) {
        require(digit in 1..9) { "Sudoku board digits are 1 through 9" }
        driver.press(KeyEvent.KEYCODE_0 + digit)
    }

    fun clearCell() = driver.press(KeyEvent.KEYCODE_0)

    fun toggleNotes() = driver.press(KeyEvent.KEYCODE_POUND)

    fun hint() = driver.press(KeyEvent.KEYCODE_CALL)

    fun move(keyCode: Int) = driver.press(keyCode)

    /** D-pad movement and wait assertion matching the original flow. */
    fun moveCursorTo(targetIndex: Int) {
        val vm = viewModel()
        val current = vm.state.value.selected
        val rowDelta = targetIndex / 9 - current / 9
        val columnDelta = targetIndex % 9 - current % 9
        if (rowDelta > 0) repeat(rowDelta) { driver.press(KeyEvent.KEYCODE_DPAD_DOWN) }
        if (rowDelta < 0) repeat(-rowDelta) { driver.press(KeyEvent.KEYCODE_DPAD_UP) }
        if (columnDelta > 0) repeat(columnDelta) { driver.press(KeyEvent.KEYCODE_DPAD_RIGHT) }
        if (columnDelta < 0) repeat(-columnDelta) { driver.press(KeyEvent.KEYCODE_DPAD_LEFT) }
        assertTrue(
            "cursor reached cell $targetIndex",
            driver.pumpUntil { vm.state.value.selected == targetIndex },
        )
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
