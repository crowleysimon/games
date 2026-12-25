package com.crowleysimon.games

import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.commonui.ProposalRegressionRobot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProposalRegressionTests {
    @get:Rule
    val composeRule = ScreenTestHarness()

    private val proposal = ProposalRegressionRobot(composeRule)

    @Test
    fun more2048HidesUndoOnceBoardIsGameOver() {
        proposal.showMore2048(canUndo = true, gameOver = true)
        proposal.assertUndoAbsent()
    }

    @Test
    fun difficultyScreenConfirmsBeforeReplacingSavedGame() {
        var started = false
        proposal.showDifficulty(hasSavedGame = true, onStart = { started = true })
        proposal.chooseEasyDifficulty()
        assertFalse(started)
        proposal.assertNewGameConfirmationDisplayed()

        proposal.confirmNewGame()
        assertTrue(started)
    }
}
