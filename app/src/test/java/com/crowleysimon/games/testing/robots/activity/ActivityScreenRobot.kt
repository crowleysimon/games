package com.crowleysimon.games.testing.robots.activity

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.crowleysimon.games.testing.FlowTestDriver
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** Non-hardware activity interactions shared internally by the per-screen robots. */
abstract class ActivityScreenRobot(
    protected val app: GamesAppRobot,
) {
    protected val driver: FlowTestDriver get() = app.driver

    protected fun clickText(text: String, substring: Boolean = false) {
        app.composeRule.onNodeWithText(text, substring = substring).performClick()
        driver.pump()
    }
}
