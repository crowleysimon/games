package com.crowleysimon.games.game2048.ui

import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.game2048.More2048Robot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class More2048ScreenTest {
    @get:Rule
    val composeRule = ScreenTestHarness()

    private val more = More2048Robot(composeRule)

    @Test
    fun rendersUndoNewGameStatsAndSettings() {
        more.show(
            canUndo = true,
            started = true,
            onUndo = {},
            onNewGame = {},
            onStats = {},
            onSettings = {},
        )

        more.assertUndoNewGameStatsAndSettingsShown()
    }

    @Test
    fun hidesUndoWhenThereIsNothingToUndo() {
        more.show(
            canUndo = false,
            started = false,
            onUndo = {},
            onNewGame = {},
            onStats = {},
            onSettings = {},
        )

        more.assertUndoHiddenAndNewGameFirst()
    }

    @Test
    fun newGameConfirmsWhenPlayed() {
        var newGames = 0
        more.show(
            canUndo = true,
            started = true,
            onUndo = {},
            onNewGame = { newGames++ },
            onStats = {},
            onSettings = {},
        )

        more.requestNewGame()
        more.assertNewGameConfirmationShown()
        more.cancelNewGame()
        more.runOnIdle { assertEquals(0, newGames) }
    }

    @Test
    fun newGameStartsImmediatelyWhenNothingWasPlayed() {
        var newGames = 0
        more.show(
            canUndo = false,
            started = false,
            onUndo = {},
            onNewGame = { newGames++ },
            onStats = {},
            onSettings = {},
        )

        more.requestNewGame()
        more.runOnIdle { assertEquals(1, newGames) }
    }

    @Test
    fun statsAndSettingsCallbacksFire() {
        var stats = false
        var settings = false
        more.show(
            canUndo = false,
            started = false,
            onUndo = {},
            onNewGame = {},
            onStats = { stats = true },
            onSettings = { settings = true },
        )

        more.openStats()
        more.openSettings()
        more.runOnIdle {
            assertTrue(stats)
            assertTrue(settings)
        }
    }
}
