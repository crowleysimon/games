package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.robots.GamesAppRobot
import org.junit.Assert.assertTrue

/** Real-activity Sudoku board operations backed by the existing hardware driver. */
class GameplayRobot(private val app: GamesAppRobot) {
    val driver get() = app.driver

    fun startEasyGame() = driver.startEasySudoku()

    fun viewModel(): GameViewModel = app.viewModel()

    fun enterDigit(digit: Int) = driver.press(KeyEvent.KEYCODE_0 + digit)
    fun clearCell() = driver.press(KeyEvent.KEYCODE_0)
    fun toggleNotes() = driver.press(KeyEvent.KEYCODE_POUND)
    fun hint() = driver.press(KeyEvent.KEYCODE_CALL)
    fun move(keyCode: Int) = driver.press(keyCode)

    /** D-pad movement and wait assertion are the same as the original flow. */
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
}
