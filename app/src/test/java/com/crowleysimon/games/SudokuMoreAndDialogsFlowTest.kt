package com.crowleysimon.games

import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.FlowTestDriver
import com.crowleysimon.games.testing.robots.GamesAppRobot
import com.crowleysimon.games.testing.robots.activity.SudokuDifficultyActivityRobot
import com.crowleysimon.games.testing.robots.activity.SudokuGameActivityRobot
import com.crowleysimon.games.testing.robots.activity.SudokuHomeActivityRobot
import com.crowleysimon.games.testing.robots.activity.SudokuMoreActivityRobot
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
    val robot = GamesAppRobot()

    @Inject
    lateinit var gameRepository: GameRepository

    private lateinit var driver: FlowTestDriver
    private lateinit var game: SudokuGameActivityRobot
    private lateinit var more: SudokuMoreActivityRobot
    private lateinit var home: SudokuHomeActivityRobot
    private lateinit var difficulty: SudokuDifficultyActivityRobot

    @Before
    fun setUp() {
        hiltRule.inject()
        driver = robot.driver
        game = SudokuGameActivityRobot(robot)
        more = SudokuMoreActivityRobot(robot)
        home = SudokuHomeActivityRobot(robot)
        difficulty = SudokuDifficultyActivityRobot(robot)
    }

    @Test
    fun moreMenuUndoAndEraseModifyBoardAndReturnToGame() {
        game.startEasy()
        val vm: GameViewModel = game.viewModel()
        val cell = vm.state.value.selected

        // Before any move, More hides Undo and starts on "Erase cell".
        more.open()
        assertFalse("Undo hidden before any move", more.isUndoVisible())
        more.closeWithBack()
        assertTrue("back to board", driver.pumpUntil { game.boardCellCount() == 81 })

        // Place digit 6, then open More and select Undo (now first row).
        game.enterDigit(6)
        assertTrue("placed 6", driver.pumpUntil { vm.state.value.entries[cell] == 6 })

        more.open()
        more.awaitUndo()
        more.undo()
        assertTrue("returned to board after Undo", driver.pumpUntil { game.boardCellCount() == 81 })
        assertEquals("Undo reverted digit", 0, vm.state.value.entries[cell])

        // Place digit 8, open More, move Down to Erase cell, press OK.
        game.enterDigit(8)
        assertTrue("placed 8", driver.pumpUntil { vm.state.value.entries[cell] == 8 })

        more.open()
        // Row 0 = Undo, Row 1 = Erase cell.
        more.eraseWhenUndoIsFirstRow()
        assertTrue("returned to board after Erase", driver.pumpUntil { game.boardCellCount() == 81 })
        assertEquals("Erase cleared cell", 0, vm.state.value.entries[cell])
    }

    @Test
    fun restartConfirmDialogCancelPreservesProgressAndConfirmResetsBoard() {
        game.startEasy()
        val vm: GameViewModel = game.viewModel()
        val puzzleBefore = vm.state.value.puzzle.toList()
        val cell = vm.state.value.selected

        game.enterDigit(4)
        assertTrue("placed 4", driver.pumpUntil { vm.state.value.entries[cell] == 4 })

        // Open More: rows are Undo (0), Erase cell (1), Restart (2).
        more.open()
        more.requestRestartWhenUndoIsFirstRow()

        // Cancel preserves board state and stays on More.
        more.cancelRestart()
        assertEquals("Cancel kept placed digit", 4, vm.state.value.entries[cell])
        more.awaitRestartAction()

        // Re-open Restart and confirm -> resets entries on the same puzzle and returns to board.
        more.reopenRestartWithClick()
        more.confirmRestart()

        assertTrue("returned to board after Restart", driver.pumpUntil { game.boardCellCount() == 81 })
        assertEquals("same puzzle kept on restart", puzzleBefore, vm.state.value.puzzle.toList())
        assertTrue("all player entries cleared", vm.state.value.entries.all { it == 0 })
        assertTrue("undo stack cleared", vm.state.value.undoStack.isEmpty())
    }

    @Test
    fun difficultyConfirmDialogGuardsOverwritingSavedGame() {
        game.startEasy()
        val vm: GameViewModel = game.viewModel()
        val cell = vm.state.value.selected

        val digit = vm.state.value.solution[cell]
        game.enterDigit(digit)
        assertTrue(
            "game autosaved to disk",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { gameRepository.savedGame.first()?.entries?.getOrNull(cell) == digit }
            },
        )

        // Back to Sudoku Home, then choose New game -> Difficulty.
        game.backToSavedHome()
        home.chooseNewGameBelowContinue()
        difficulty.awaitSelection()

        // Choose MEDIUM (2) -> ConfirmDialog appears because a saved game exists.
        difficulty.chooseMedium()

        // Cancel stays on Difficulty and keeps the saved EASY game intact.
        difficulty.cancelNewGame()
        assertEquals(Difficulty.EASY, runBlocking { gameRepository.savedGame.first()?.difficulty })

        // Confirm replaces with a fresh MEDIUM game.
        difficulty.chooseMedium()
        difficulty.confirmNewGame()

        assertTrue("fresh MEDIUM board opened", driver.pumpUntil { game.boardCellCount() == 81 })
        assertEquals(Difficulty.MEDIUM, vm.state.value.difficulty)

        // Back from the new board returns to Sudoku Home (stack rebuilt as Hub -> SudokuHome -> Game).
        game.backToHome()
        home.awaitHome()
        assertTrue("on Sudoku Home", home.hasSudokuTitle())
    }

    @Test
    fun moreToSettingsAndBackUnwindsCleanlyToBoard() {
        game.startEasy()

        // Board -> More -> Settings
        more.open()
        more.openSettingsWithoutMoves()

        // Back -> More -> Back -> Board
        more.closeWithBack()
        more.awaitActions()
        more.closeWithBack()
        assertTrue("returned to Sudoku board", driver.pumpUntil { game.boardCellCount() == 81 })
    }
}
