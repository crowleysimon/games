package com.crowleysimon.games.game2048.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
    val composeRule = createComposeRule()

    @Test
    fun rendersUndoNewGameStatsAndSettings() {
        composeRule.setContent {
            More2048Screen(canUndo = true, started = true, onUndo = {}, onNewGame = {}, onStats = {}, onSettings = {})
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 Undo").assertExists()
        composeRule.onNodeWithText("2 New game").assertExists()
        composeRule.onNodeWithText("3 Stats").assertExists()
        composeRule.onNodeWithText("4 Settings").assertExists()
    }

    @Test
    fun hidesUndoWhenThereIsNothingToUndo() {
        composeRule.setContent {
            More2048Screen(canUndo = false, started = false, onUndo = {}, onNewGame = {}, onStats = {}, onSettings = {})
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Undo").assertDoesNotExist()
        composeRule.onNodeWithText("1 New game").assertExists()
    }

    @Test
    fun newGameConfirmsWhenPlayed() {
        var newGames = 0
        composeRule.setContent {
            More2048Screen(canUndo = true, started = true, onUndo = {}, onNewGame = { newGames++ }, onStats = {}, onSettings = {})
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 New game").performClick()
        composeRule.onNodeWithText("New game?").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.runOnIdle { assertEquals(0, newGames) }
    }

    @Test
    fun newGameStartsImmediatelyWhenNothingWasPlayed() {
        var newGames = 0
        composeRule.setContent {
            More2048Screen(canUndo = false, started = false, onUndo = {}, onNewGame = { newGames++ }, onStats = {}, onSettings = {})
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 New game").performClick()
        composeRule.runOnIdle { assertEquals(1, newGames) }
    }

    @Test
    fun statsAndSettingsCallbacksFire() {
        var stats = false
        var settings = false
        composeRule.setContent {
            More2048Screen(canUndo = false, started = false, onUndo = {}, onNewGame = {}, onStats = { stats = true }, onSettings = { settings = true })
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 Stats").performClick()
        composeRule.onNodeWithText("3 Settings").performClick()
        composeRule.runOnIdle {
            assertTrue(stats)
            assertTrue(settings)
        }
    }
}
