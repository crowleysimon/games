package com.crowleysimon.games.testing.robots.commonui

import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.ui.GamesRoot
import com.crowleysimon.games.ui.nav.AppController
import com.crowleysimon.games.ui.nav.Navigator

/** The root shell rendered with isolated content rather than an activity. */
class GamesRootRobot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    fun show(navigator: Navigator, controller: AppController) {
        setContent { GamesRoot(navigator = navigator, controller = controller) }
    }

    fun assertHubTitleExists() {
        assertTextExists("Games")
    }
}
