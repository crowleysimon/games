package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** Sudoku More rows, Undo/Erase, Settings, and one-shot Restart confirmation actions. */
class SudokuMoreActivityRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun open() {
        driver.press(KeyEvent.KEYCODE_STAR)
        awaitActions()
    }

    fun awaitActions() {
        driver.awaitText(driver.str(R.string.more_action_erase), substring = true)
    }

    fun awaitUndo() {
        driver.awaitText(driver.str(R.string.more_action_undo), substring = true)
    }

    fun isUndoVisible(): Boolean = driver.present(driver.str(R.string.more_action_undo), substring = true)

    fun closeWithBack() {
        driver.pressBack()
    }

    fun undo() {
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
    }

    fun eraseWhenUndoIsFirstRow() {
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
    }

    fun requestRestartWhenUndoIsFirstRow() {
        awaitRestartAction()
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitRestartConfirmation()
    }

    fun cancelRestart() {
        clickDialogText(driver.str(R.string.common_cancel))
        driver.awaitGone(driver.str(R.string.more_restart_title))
    }

    fun reopenRestartWithClick() {
        clickActivityText(driver.str(R.string.more_action_restart), substring = true)
        awaitRestartConfirmation()
    }

    fun confirmRestart() {
        clickDialogText(driver.str(R.string.more_restart_confirm))
    }

    fun openSettingsWithoutMoves() {
        // Erase (0), Restart (1), New game (2), Settings (3).
        repeat(3) { driver.press(KeyEvent.KEYCODE_DPAD_DOWN) }
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText("Default difficulty:", substring = true)
    }

    fun awaitRestartAction() {
        driver.awaitText(driver.str(R.string.more_action_restart), substring = true)
    }

    private fun awaitRestartConfirmation() {
        driver.awaitText(driver.str(R.string.more_restart_title))
    }
}
