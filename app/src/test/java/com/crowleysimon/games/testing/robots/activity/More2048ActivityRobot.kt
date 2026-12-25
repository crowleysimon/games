package com.crowleysimon.games.testing.robots.activity

import com.crowleysimon.games.R
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** More2048's New game row and its destructive confirmation dialog. */
class More2048ActivityRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun requestNewGame() {
        clickActivityText(driver.str(R.string.home_action_new_game), substring = true)
    }

    fun awaitNewGameConfirmation() {
        driver.awaitText(driver.str(R.string.game_2048_new_game_title))
        driver.awaitText(driver.str(R.string.common_cancel))
    }
}
