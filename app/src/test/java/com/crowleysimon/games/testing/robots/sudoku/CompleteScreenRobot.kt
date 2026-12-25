package com.crowleysimon.games.testing.robots.sudoku

import androidx.compose.ui.input.key.Key
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.ui.screens.complete.CompleteScreen
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import org.junit.Assert.assertEquals

/** Owns rendering and remote input for the puzzle-completion screen. */
class CompleteScreenRobot(
    harness: ScreenTestHarness,
) : ScreenRobot<ScreenTestHarness>(harness) {

    fun render(
        elapsedMs: Long,
        difficulty: Difficulty,
        isNewBest: Boolean,
        onDone: () -> Unit,
    ) {
        setContent {
            CompleteScreen(
                elapsedMs = elapsedMs,
                difficulty = difficulty,
                isNewBest = isNewBest,
                onDone = onDone,
            )
        }
        waitForIdle()
    }

    fun assertResult(difficulty: String, elapsedTime: String) {
        assertTextExists(difficulty)
        assertTextExists("Time: $elapsedTime")
    }

    fun assertNewBestExists() = assertTextExists("New best!")

    fun assertNewBestMissing() {
        assertEquals(0, textCount("New best!"))
    }

    fun finishWithDpadCenter() = pressKey(Key.DirectionCenter)
}
