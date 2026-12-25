package com.crowleysimon.games.testing.robots.sudoku

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import com.crowleysimon.games.sudoku.ui.screens.game.GameScreen
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/** Board-specific composition, touch, and native Compose key input. */
class GameScreenRobot(
    harness: ScreenTestHarness,
) : ScreenRobot<ScreenTestHarness>(harness) {
    private var gameVisible by mutableStateOf(true)

    fun render(viewModel: GameViewModel) {
        setContent {
            GameScreen(viewModel = viewModel, onMore = {}, onComplete = {})
        }
    }

    fun renderSettled(viewModel: GameViewModel) {
        render(viewModel)
        waitForIdle()
    }

    /** Renders the same conditional board/Home stand-in used by the lifecycle test. */
    fun renderGameRemovalLifecycle(viewModel: GameViewModel) {
        gameVisible = true
        setContent {
            if (gameVisible) {
                GameScreen(viewModel = viewModel, onMore = {}, onComplete = {})
            }
            // An empty composition stands in for Home after Back removes the board.
        }
        waitForIdle()
    }

    fun removeGameFromComposition() {
        gameVisible = false
        waitForIdle()
    }

    fun restoreGameToComposition() {
        gameVisible = true
        waitForIdle()
    }

    fun assertCellCount(expected: Int) {
        assertEquals(expected, descriptionCount(CELL_DESCRIPTION))
    }

    fun moveSelectionRight() = pressKey(Key.DirectionRight)

    fun selectCell(index: Int) = clickDescription(CELL_DESCRIPTION, index)

    fun toggleCandidate(digit: Int) = clickCandidate(digit.toString())

    fun assertDigitEntryControls() {
        assertTextExists("1-9")
        assertTextExists("Fill")
    }

    fun placeOneWithKeyboard() = pressKey(Key.One)

    fun chooseTwoAsNote() = pressKey(Key.Two)

    fun assertCandidatePresent(digit: Int) {
        waitForIdle()
        assertTrue(textCount(digit.toString()) > 0)
    }

    fun assertTimerExists(value: String) = assertTextExists(value)

    fun assertTimerMissing(value: String) {
        assertEquals(0, textCount(value))
    }

    fun toggleNotesModeWithDpadCenter() = pressKey(Key.DirectionCenter)

    fun confirmWithEnter() = pressKey(Key.Enter)

    fun toggleNotesModeWithPound() = pressKey(Key.Pound)

    private companion object {
        const val CELL_DESCRIPTION = "Cell"
    }
}
