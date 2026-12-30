package com.crowleysimon.games

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.crowleysimon.games.game2048.ui.More2048Screen
import com.crowleysimon.games.sudoku.ui.screens.difficulty.DifficultyScreen
import com.crowleysimon.games.ui.theme.GamesTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProposalRegressionTests {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun more2048HidesUndoOnceBoardIsGameOver() {
        rule.setContent {
            GamesTheme {
                More2048Screen(canUndo = true, gameOver = true)
            }
        }
        rule.onNodeWithText("Undo").assertDoesNotExist()
    }

    @Test
    fun difficultyScreenConfirmsBeforeReplacingSavedGame() {
        var started = false
        rule.setContent {
            GamesTheme {
                DifficultyScreen(
                    hasSavedGame = true,
                    onStart = { started = true },
                )
            }
        }
        rule.onNodeWithText("EASY", substring = true).performClick()
        rule.waitForIdle()
        assertFalse(started)
        rule.onNodeWithText("New game?").assertIsDisplayed()

        rule.onNodeWithText("New game").performClick()
        rule.waitForIdle()
        assertTrue(started)
    }
}
