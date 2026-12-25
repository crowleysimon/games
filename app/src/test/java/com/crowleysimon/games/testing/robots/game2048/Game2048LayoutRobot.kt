package com.crowleysimon.games.testing.robots.game2048

import com.crowleysimon.games.testing.robots.ScreenTestHarness
import org.junit.Assert.assertEquals

/** Geometry and visible-status assertions for the small-screen 2048 layout. */
class Game2048LayoutRobot(harness: ScreenTestHarness) : Game2048Robot(harness) {
    fun assertSquareBoard() {
        val bounds = tagBounds("board")
        assertEquals((bounds.right - bounds.left).value, (bounds.bottom - bounds.top).value, 1.5f)
    }

    fun assertGameOverDisplayed(score: Int) {
        assertTextDisplayed("Game over")
        assertTextDisplayed("Score: $score")
    }

    fun assertWinBannerDisplayed() {
        assertTextDisplayed("You made 2048! Press OK to keep going.")
    }
}
