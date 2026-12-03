package com.crowleysimon.games.sudoku.ui.screens.complete

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.crowleysimon.games.sudoku.game.Difficulty
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CompleteScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersDifficultyTimeAndNewBest() {
        composeRule.setContent {
            CompleteScreen(
                elapsedMs = 83_000L,
                difficulty = Difficulty.EASY,
                isNewBest = true,
                onDone = {},
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("EASY").assertExists()
        composeRule.onNodeWithText("Time: 1:23").assertExists()
        composeRule.onNodeWithText("New best!").assertExists()
    }

    @Test
    fun hidesNewBestWhenNotABest() {
        composeRule.setContent {
            CompleteScreen(
                elapsedMs = 600_000L,
                difficulty = Difficulty.HARD,
                isNewBest = false,
                onDone = {},
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("HARD").assertExists()
        composeRule.onNodeWithText("Time: 10:00").assertExists()
        composeRule.onAllNodesWithText("New best!").assertCountEquals(0)
    }

    @Test
    fun okNavigatesHome() {
        var done = false
        composeRule.setContent {
            CompleteScreen(
                elapsedMs = 1_000L,
                difficulty = Difficulty.MEDIUM,
                isNewBest = false,
                onDone = { done = true },
            )
        }
        composeRule.waitForIdle()

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }

        assertTrue(done)
    }
}
