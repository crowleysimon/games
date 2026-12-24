package com.crowleysimon.games.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.crowleysimon.games.fifteen.ui.MoreFifteenScreen
import com.crowleysimon.games.lightsout.ui.MoreLightsOutScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MoreRestartConfirmationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun restartRequiresConfirmationOnFifteenAndLightsOut() {
        val showFifteen = mutableStateOf(true)
        var restarts = 0
        composeRule.setContent {
            if (showFifteen.value) {
                MoreFifteenScreen(
                    canUndo = false,
                    won = false,
                    started = true,
                    onUndo = {},
                    onRestart = { restarts++ },
                    onNewGame = {},
                    onStats = {},
                    onSettings = {},
                )
            } else {
                MoreLightsOutScreen(
                    canUndo = false,
                    won = false,
                    started = true,
                    onUndo = {},
                    onRestart = { restarts++ },
                    onNewGame = {},
                    onStats = {},
                    onSettings = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Fifteen: Restart opens dialog, Cancel does not restart.
        composeRule.onNodeWithText("Restart", substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restart puzzle?").assertExists()
        composeRule.runOnIdle { assertEquals(0, restarts) }
        composeRule.onNodeWithTag("confirm-cancel").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restart puzzle?").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(0, restarts) }

        // Fifteen: Restart + confirm invokes onRestart once.
        composeRule.onNodeWithText("Restart", substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm-action").performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { assertEquals(1, restarts) }

        // LightsOut: Restart opens dialog, Cancel does not restart.
        composeRule.runOnIdle { showFifteen.value = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restart", substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restart puzzle?").assertExists()
        composeRule.runOnIdle { assertEquals(1, restarts) }
        composeRule.onNodeWithTag("confirm-cancel").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Restart puzzle?").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, restarts) }

        // LightsOut: Restart + confirm invokes onRestart once.
        composeRule.onNodeWithText("Restart", substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm-action").performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { assertEquals(2, restarts) }
    }
}
