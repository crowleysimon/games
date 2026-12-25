package com.crowleysimon.games.sudoku.ui.screens.complete

import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.sudoku.CompleteScreenRobot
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
    val composeRule = ScreenTestHarness()

    private val complete = CompleteScreenRobot(composeRule)

    @Test
    fun rendersDifficultyTimeAndNewBest() {
        complete.render(
            elapsedMs = 83_000L,
            difficulty = Difficulty.EASY,
            isNewBest = true,
            onDone = {},
        )

        complete.assertResult(difficulty = "EASY", elapsedTime = "1:23")
        complete.assertNewBestExists()
    }

    @Test
    fun hidesNewBestWhenNotABest() {
        complete.render(
            elapsedMs = 600_000L,
            difficulty = Difficulty.HARD,
            isNewBest = false,
            onDone = {},
        )

        complete.assertResult(difficulty = "HARD", elapsedTime = "10:00")
        complete.assertNewBestMissing()
    }

    @Test
    fun okNavigatesHome() {
        var done = false
        complete.render(
            elapsedMs = 1_000L,
            difficulty = Difficulty.MEDIUM,
            isNewBest = false,
            onDone = { done = true },
        )

        complete.finishWithDpadCenter()

        assertTrue(done)
    }
}
