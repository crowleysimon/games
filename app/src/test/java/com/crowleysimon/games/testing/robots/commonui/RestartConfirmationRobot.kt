package com.crowleysimon.games.testing.robots.commonui

import androidx.compose.runtime.State
import com.crowleysimon.games.fifteen.ui.MoreFifteenScreen
import com.crowleysimon.games.lightsout.ui.MoreLightsOutScreen
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness

/** The shared restart-confirmation flow on the Fifteen and Lights Out More screens. */
class RestartConfirmationRobot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    fun show(
        showFifteen: State<Boolean>,
        canUndo: Boolean,
        won: Boolean,
        started: Boolean,
        onUndo: () -> Unit,
        onRestart: () -> Unit,
        onNewGame: () -> Unit,
        onStats: () -> Unit,
        onSettings: () -> Unit,
    ) {
        setContent {
            if (showFifteen.value) {
                MoreFifteenScreen(
                    canUndo = canUndo,
                    won = won,
                    started = started,
                    onUndo = onUndo,
                    onRestart = onRestart,
                    onNewGame = onNewGame,
                    onStats = onStats,
                    onSettings = onSettings,
                )
            } else {
                MoreLightsOutScreen(
                    canUndo = canUndo,
                    won = won,
                    started = started,
                    onUndo = onUndo,
                    onRestart = onRestart,
                    onNewGame = onNewGame,
                    onStats = onStats,
                    onSettings = onSettings,
                )
            }
        }
        waitForIdle()
    }

    fun requestRestart() {
        clickText("Restart", substring = true)
        waitForIdle()
    }

    fun assertRestartConfirmationExists() {
        assertTextExists("Restart puzzle?")
    }

    fun assertRestartConfirmationAbsent() {
        assertTextAbsent("Restart puzzle?")
    }

    fun cancelRestart() {
        clickTag("confirm-cancel")
        waitForIdle()
    }

    fun confirmRestart() {
        clickTag("confirm-action")
        waitForIdle()
    }
}
