package com.crowleysimon.games.testing.robots.game2048

import com.crowleysimon.games.game2048.ui.More2048Screen
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness

/** The numbered actions and new-game confirmation on the 2048 More screen. */
class More2048Robot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    private var canUndo = false

    fun show(
        canUndo: Boolean,
        started: Boolean,
        onUndo: () -> Unit = {},
        onNewGame: () -> Unit = {},
        onStats: () -> Unit = {},
        onSettings: () -> Unit = {},
    ) {
        this.canUndo = canUndo
        setContent {
            More2048Screen(
                canUndo = canUndo,
                started = started,
                onUndo = onUndo,
                onNewGame = onNewGame,
                onStats = onStats,
                onSettings = onSettings,
            )
        }
        waitForIdle()
    }

    fun assertUndoNewGameStatsAndSettingsShown() {
        assertTextExists("1 Undo")
        assertTextExists("2 New game")
        assertTextExists("3 Stats")
        assertTextExists("4 Settings")
    }

    fun assertUndoHiddenAndNewGameFirst() {
        assertTextAbsent("Undo")
        assertTextExists("1 New game")
    }

    fun requestNewGame() {
        clickText("${actionNumber(2)} New game")
    }

    fun assertNewGameConfirmationShown() {
        assertTextExists("New game?")
    }

    fun cancelNewGame() {
        clickText("Cancel")
    }

    fun openStats() {
        clickText("${actionNumber(3)} Stats")
    }

    fun openSettings() {
        clickText("${actionNumber(4)} Settings")
    }

    private fun actionNumber(numberWithUndo: Int): Int = if (canUndo) numberWithUndo else numberWithUndo - 1
}
