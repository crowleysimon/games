package com.crowleysimon.games

import android.view.KeyEvent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.FlowTestDriver
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Layer-4 integration tests for Sudoku's More menu, Undo/Erase actions,
 * Restart & New-game confirmation dialogs, and Back navigation stacks.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h800dp")
class SudokuMoreAndDialogsFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var gameRepository: GameRepository

    private lateinit var driver: FlowTestDriver

    private fun gameViewModel(): GameViewModel =
        ViewModelProvider(composeRule.activity, composeRule.activity.defaultViewModelProviderFactory)
            .get(GameViewModel::class.java)

    @Before
    fun setUp() {
        hiltRule.inject()
        driver = FlowTestDriver(composeRule)
    }

    @Test
    fun moreMenuUndoAndEraseModifyBoardAndReturnToGame() {
        driver.startEasySudoku()
        val vm = gameViewModel()
        val cell = vm.state.value.selected

        // Before any move, More hides Undo and starts on "Erase cell".
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.more_action_erase), substring = true)
        assertFalse(
            "Undo hidden before any move",
            driver.present(driver.str(R.string.more_action_undo), substring = true),
        )
        driver.pressBack()
        assertTrue("back to board", driver.pumpUntil { driver.cellCount() == 81 })

        // Place digit 6, then open More and select Undo (now first row).
        driver.press(KeyEvent.KEYCODE_6)
        assertTrue("placed 6", driver.pumpUntil { vm.state.value.entries[cell] == 6 })

        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.more_action_undo), substring = true)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER) // Undo
        assertTrue("returned to board after Undo", driver.pumpUntil { driver.cellCount() == 81 })
        assertEquals("Undo reverted digit", 0, vm.state.value.entries[cell])

        // Place digit 8, open More, move Down to Erase cell, press OK.
        driver.press(KeyEvent.KEYCODE_8)
        assertTrue("placed 8", driver.pumpUntil { vm.state.value.entries[cell] == 8 })

        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.more_action_erase), substring = true)
        // Row 0 = Undo, Row 1 = Erase cell.
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue("returned to board after Erase", driver.pumpUntil { driver.cellCount() == 81 })
        assertEquals("Erase cleared cell", 0, vm.state.value.entries[cell])
    }

    @Test
    fun restartConfirmDialogCancelPreservesProgressAndConfirmResetsBoard() {
        driver.startEasySudoku()
        val vm = gameViewModel()
        val puzzleBefore = vm.state.value.puzzle.toList()
        val cell = vm.state.value.selected

        driver.press(KeyEvent.KEYCODE_4)
        assertTrue("placed 4", driver.pumpUntil { vm.state.value.entries[cell] == 4 })

        // Open More: rows are Undo (0), Erase cell (1), Restart (2).
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.more_action_restart), substring = true)
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText(driver.str(R.string.more_restart_title))

        // Cancel preserves board state and stays on More.
        composeRule.onNodeWithText(driver.str(R.string.common_cancel)).performClick()
        driver.pump()
        driver.awaitGone(driver.str(R.string.more_restart_title))
        assertEquals("Cancel kept placed digit", 4, vm.state.value.entries[cell])
        driver.awaitText(driver.str(R.string.more_action_restart), substring = true)

        // Re-open Restart and confirm -> resets entries on the same puzzle and returns to board.
        composeRule.onNodeWithText(driver.str(R.string.more_action_restart), substring = true).performClick()
        driver.pump()
        driver.awaitText(driver.str(R.string.more_restart_title))
        composeRule.onNodeWithText(driver.str(R.string.more_restart_confirm)).performClick()
        driver.pump()

        assertTrue("returned to board after Restart", driver.pumpUntil { driver.cellCount() == 81 })
        assertEquals("same puzzle kept on restart", puzzleBefore, vm.state.value.puzzle.toList())
        assertTrue("all player entries cleared", vm.state.value.entries.all { it == 0 })
        assertTrue("undo stack cleared", vm.state.value.undoStack.isEmpty())
    }

    @Test
    fun difficultyConfirmDialogGuardsOverwritingSavedGame() {
        driver.startEasySudoku()
        val vm = gameViewModel()
        val cell = vm.state.value.selected

        val digit = vm.state.value.solution[cell]
        driver.press(KeyEvent.KEYCODE_0 + digit)
        assertTrue(
            "game autosaved to disk",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { gameRepository.savedGame.first()?.entries?.getOrNull(cell) == digit }
            },
        )

        // Back to Sudoku Home, then choose New game -> Difficulty.
        driver.pressBack()
        driver.awaitText(driver.str(R.string.home_action_continue))
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN) // Continue -> New game
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText(driver.str(R.string.title_difficulty))

        // Choose MEDIUM (2) -> ConfirmDialog appears because a saved game exists.
        driver.press(KeyEvent.KEYCODE_2)
        driver.awaitText(driver.str(R.string.more_new_game_title))

        // Cancel stays on Difficulty and keeps the saved EASY game intact.
        composeRule.onNodeWithText(driver.str(R.string.common_cancel)).performClick()
        driver.pump()
        driver.awaitGone(driver.str(R.string.more_new_game_title))
        assertEquals(Difficulty.EASY, runBlocking { gameRepository.savedGame.first()?.difficulty })

        // Confirm replaces with a fresh MEDIUM game.
        driver.press(KeyEvent.KEYCODE_2)
        driver.awaitText(driver.str(R.string.more_new_game_title))
        composeRule.onNodeWithText(driver.str(R.string.more_new_game_confirm)).performClick()
        driver.pump()

        assertTrue("fresh MEDIUM board opened", driver.pumpUntil { driver.cellCount() == 81 })
        assertEquals(Difficulty.MEDIUM, vm.state.value.difficulty)

        // Back from the new board returns to Sudoku Home (stack rebuilt as Hub -> SudokuHome -> Game).
        driver.pressBack()
        driver.awaitText(driver.str(R.string.home_action_new_game))
        assertTrue("on Sudoku Home", driver.present(driver.str(R.string.title_sudoku)))
    }

    @Test
    fun moreToSettingsAndBackUnwindsCleanlyToBoard() {
        driver.startEasySudoku()

        // Board -> More -> Settings
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.more_action_erase), substring = true)
        // Without moves: Erase (0), Restart (1), New game (2), Settings (3)
        repeat(3) { driver.press(KeyEvent.KEYCODE_DPAD_DOWN) }
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText("Default difficulty:", substring = true)

        // Back -> More -> Back -> Board
        driver.pressBack()
        driver.awaitText(driver.str(R.string.more_action_erase), substring = true)
        driver.pressBack()
        assertTrue("returned to Sudoku board", driver.pumpUntil { driver.cellCount() == 81 })
    }
}
