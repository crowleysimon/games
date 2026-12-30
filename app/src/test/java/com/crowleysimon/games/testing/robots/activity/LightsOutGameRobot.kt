package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.lightsout.ui.LightsOutViewModel
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** Lights Out board cursor/cell controls and its More-menu Undo transition. */
class LightsOutGameRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun viewModel(): LightsOutViewModel = app.viewModel()

    fun awaitBoard() {
        driver.awaitText("${driver.str(R.string.lightsout_lit)}:", substring = true)
    }

    fun moveCursorRight() {
        driver.press(KeyEvent.KEYCODE_DPAD_RIGHT)
    }

    fun toggleCurrentLight() {
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
    }

    fun undoFromMore() {
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.more_action_undo), substring = true)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitMoves(0)
    }

    fun backToHub() {
        driver.pressBack()
    }

    fun awaitMoves(moves: Int) {
        driver.awaitText("${driver.str(R.string.lightsout_moves)}: $moves", substring = true)
    }

    fun awaitStats() {
        driver.awaitText(driver.str(R.string.title_lightsout_stats))
    }
}
