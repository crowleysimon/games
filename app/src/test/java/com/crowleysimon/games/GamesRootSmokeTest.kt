package com.crowleysimon.games

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.crowleysimon.games.ui.GamesRoot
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
    val composeRule = createComposeRule()

    @Test
    fun rendersTheHubWithoutCrash() {
        val navigator = Navigator()
        composeRule.setContent {
            GamesRoot(navigator = navigator, controller = AppController(navigator))
        }
        // Without Hilt the registry is absent, so only the shell chrome renders
        // here; the game rows are covered by HubScreenTest and GameFlowTest.
        composeRule.onNodeWithText("Games").assertExists()
    }
}
