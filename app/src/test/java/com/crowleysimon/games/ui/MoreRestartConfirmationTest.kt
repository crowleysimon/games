package com.crowleysimon.games.ui

import androidx.compose.runtime.mutableStateOf
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.commonui.RestartConfirmationRobot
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
    val composeRule = ScreenTestHarness()

    private val restart = RestartConfirmationRobot(composeRule)

    @Test
    fun restartRequiresConfirmationOnFifteenAndLightsOut() {
        val showFifteen = mutableStateOf(true)
        var restarts = 0
        restart.show(
            showFifteen = showFifteen,
            canUndo = false,
            won = false,
            started = true,
            onUndo = {},
            onRestart = { restarts++ },
            onNewGame = {},
            onStats = {},
            onSettings = {},
        )

        // Fifteen: Restart opens dialog, Cancel does not restart.
        restart.requestRestart()
        restart.assertRestartConfirmationExists()
        restart.runOnIdle { assertEquals(0, restarts) }
        restart.cancelRestart()
        restart.assertRestartConfirmationAbsent()
        restart.runOnIdle { assertEquals(0, restarts) }

        // Fifteen: Restart + confirm invokes onRestart once.
        restart.requestRestart()
        restart.confirmRestart()
        restart.runOnIdle { assertEquals(1, restarts) }

        // LightsOut: Restart opens dialog, Cancel does not restart.
        restart.runOnIdle { showFifteen.value = false }
        restart.waitForIdle()
        restart.requestRestart()
        restart.assertRestartConfirmationExists()
        restart.runOnIdle { assertEquals(1, restarts) }
        restart.cancelRestart()
        restart.assertRestartConfirmationAbsent()
        restart.runOnIdle { assertEquals(1, restarts) }

        // LightsOut: Restart + confirm invokes onRestart once.
        restart.requestRestart()
        restart.confirmRestart()
        restart.runOnIdle { assertEquals(2, restarts) }
    }
}
