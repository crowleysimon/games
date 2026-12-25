package com.crowleysimon.games

import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.commonui.GamesRootRobot
import com.crowleysimon.games.ui.nav.AppController
import com.crowleysimon.games.ui.nav.Navigator
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GamesRootSmokeTest {
    @get:Rule
    val composeRule = ScreenTestHarness()

    private val root = GamesRootRobot(composeRule)

    @Test
    fun rendersTheHubWithoutCrash() {
        val navigator = Navigator()
        root.show(navigator = navigator, controller = AppController(navigator))
        // Without Hilt the registry is absent, so only the shell chrome renders
        // here; the game rows are covered by HubScreenTest and GameFlowTest.
        root.assertHubTitleExists()
    }
}
