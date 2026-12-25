package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.game2048.ui.Game2048ViewModel
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** The activity-level 2048 board, directional slides, More transition, and hardware Back. */
class Game2048ActivityRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun viewModel(): Game2048ViewModel = app.viewModel()

    fun awaitBoard() {
        driver.awaitText(driver.str(R.string.title_2048))
    }

    fun slideLeft() = driver.press(KeyEvent.KEYCODE_DPAD_LEFT)

    fun slideDown() = driver.press(KeyEvent.KEYCODE_DPAD_DOWN)

    fun slideRight() = driver.press(KeyEvent.KEYCODE_DPAD_RIGHT)

    fun slideUp() = driver.press(KeyEvent.KEYCODE_DPAD_UP)

    fun openMore() {
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.title_more))
    }

    /** Preserve this suite's real BACK key DOWN/UP rather than swapping in dispatcher Back. */
    fun hardwareBackToHub() {
        driver.press(KeyEvent.KEYCODE_BACK)
        driver.awaitText(driver.str(R.string.title_hub))
    }
}
