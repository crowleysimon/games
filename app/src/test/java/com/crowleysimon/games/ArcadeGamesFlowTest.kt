package com.crowleysimon.games

import com.crowleysimon.games.fifteen.data.FifteenRepository
import com.crowleysimon.games.fifteen.engine.FifteenRules
import com.crowleysimon.games.fifteen.ui.FifteenViewModel
import com.crowleysimon.games.lightsout.data.LightsOutRepository
import com.crowleysimon.games.lightsout.ui.LightsOutViewModel
import com.crowleysimon.games.mastermind.data.MastermindRepository
import com.crowleysimon.games.mastermind.ui.MastermindViewModel
import com.crowleysimon.games.minesweeper.data.MinesweeperRepository
import com.crowleysimon.games.minesweeper.ui.MinesweeperViewModel
import com.crowleysimon.games.testing.FlowTestDriver
import com.crowleysimon.games.testing.robots.GamesAppRobot
import com.crowleysimon.games.testing.robots.activity.FifteenPuzzleGameRobot
import com.crowleysimon.games.testing.robots.activity.GamesHubRobot
import com.crowleysimon.games.testing.robots.activity.LightsOutGameRobot
import com.crowleysimon.games.testing.robots.activity.MastermindGameRobot
import com.crowleysimon.games.testing.robots.activity.MinesweeperGameRobot
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Layer-4 integration tests for the other catalog games launched from the Hub:
 * Lights Out, 15-Puzzle, Mastermind, and Minesweeper — verifying real Hilt
 * wiring, keypad gameplay, More menus, DataStore persistence, Hub in-progress
 * markers, Stats screens, and Back navigation.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h800dp")
class ArcadeGamesFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val robot = GamesAppRobot()

    @Inject
    lateinit var lightsOutRepository: LightsOutRepository

    @Inject
    lateinit var fifteenRepository: FifteenRepository

    @Inject
    lateinit var mastermindRepository: MastermindRepository

    @Inject
    lateinit var minesweeperRepository: MinesweeperRepository

    private lateinit var driver: FlowTestDriver
    private lateinit var hub: GamesHubRobot
    private lateinit var lightsOut: LightsOutGameRobot
    private lateinit var fifteen: FifteenPuzzleGameRobot
    private lateinit var mastermind: MastermindGameRobot
    private lateinit var minesweeper: MinesweeperGameRobot

    @Before
    fun setUp() {
        hiltRule.inject()
        driver = robot.driver
        hub = GamesHubRobot(robot)
        lightsOut = LightsOutGameRobot(robot)
        fifteen = FifteenPuzzleGameRobot(robot)
        mastermind = MastermindGameRobot(robot)
        minesweeper = MinesweeperGameRobot(robot)
    }

    @Test
    fun lightsOutPlaysSavesUndoesViaMoreAndOpensStats() {
        hub.openLightsOut()
        lightsOut.awaitBoard()

        val vm: LightsOutViewModel = lightsOut.viewModel()
        assertTrue("Lights Out board generated", driver.pumpUntil { vm.state.value.litCount > 0 })

        // Move cursor and toggle a light with OK.
        val startCursor = vm.state.value.cursorIndex
        lightsOut.moveCursorRight()
        assertTrue("cursor moved right", driver.pumpUntil { vm.state.value.cursorIndex != startCursor })
        lightsOut.toggleCurrentLight()
        assertTrue("move counted", driver.pumpUntil { vm.state.value.moves == 1 })
        assertTrue(
            "Lights Out persisted to disk",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { lightsOutRepository.saved.first() } != null
            },
        )

        // * opens More Lights Out -> OK triggers Undo (first row when canUndo=true).
        lightsOut.undoFromMore()
        assertEquals(0, vm.state.value.moves)

        // Make another move so the game is in progress, then Back -> Hub -> # Stats.
        lightsOut.toggleCurrentLight()
        assertTrue("second move counted", driver.pumpUntil { vm.state.value.moves == 1 })
        lightsOut.backToHub()
        hub.awaitLightsOutSelected()
        hub.awaitInProgressMarker()

        // Hub remembers selection on Lights Out (row 6); # opens Lights Out stats.
        hub.openSelectedGameStats()
        lightsOut.awaitStats()
    }

    @Test
    fun fifteenPuzzleSlidesSavesUndoesAndOpensStats() {
        hub.openFifteen()
        fifteen.awaitBoard()

        val vm: FifteenViewModel = fifteen.viewModel()
        assertTrue(
            "15-Puzzle shuffled board loaded",
            driver.pumpUntil { vm.state.value.cells != FifteenRules.SOLVED },
        )

        // Try each D-pad direction until a legal tile slide occurs.
        fifteen.slideUntilOneMoveSucceeds()
        assertTrue("at least one slide succeeded", vm.state.value.moves == 1)
        assertTrue(
            "15-Puzzle persisted to disk",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { fifteenRepository.saved.first() } != null
            },
        )

        // # on 15-Puzzle screen undoes the last slide directly.
        fifteen.undoLastSlide()
        assertTrue("slide undone via #", driver.pumpUntil { vm.state.value.moves == 0 })

        // Back to Hub (remembers selection on 15-Puzzle) and open 15-Puzzle stats.
        fifteen.backToHub()
        hub.awaitFifteenSelected()
        hub.openSelectedGameStats()
        fifteen.awaitStats()
    }

    @Test
    fun mastermindEntersBackspacesSubmitsGuessAndPersists() {
        hub.openMastermind()
        mastermind.awaitGuesses(0)

        val vm: MastermindViewModel = mastermind.viewModel()
        assertTrue("secret generated", driver.pumpUntil { vm.state.value.secret.size == 4 })

        // Enter 1, 2, 3, 4; backspace 4 with 0; enter 5; submit with OK.
        mastermind.enterDigits(1, 2, 3, 4)
        assertEquals(listOf(1, 2, 3, 4), vm.state.value.currentInput)

        mastermind.backspace()
        assertEquals(listOf(1, 2, 3), vm.state.value.currentInput)

        mastermind.enterDigit(5)
        mastermind.submitGuess()

        mastermind.awaitGuesses(1)
        assertTrue(
            "Mastermind persisted to disk",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { mastermindRepository.saved.first()?.guesses?.size == 1 }
            },
        )

        // Back to Hub shows In progress (selection stays on Mastermind); # opens Mastermind stats.
        mastermind.backToHub()
        hub.awaitMastermindSelected()
        hub.awaitInProgressMarker()
        hub.openSelectedGameStats()
        mastermind.awaitStats()
    }

    @Test
    fun heldMastermindDigitAndBackspaceCollapseToSingleAction() {
        hub.openMastermind()
        mastermind.awaitGuesses(0)

        val vm: MastermindViewModel = mastermind.viewModel()
        assertTrue("secret generated", driver.pumpUntil { vm.state.value.secret.size == 4 })

        mastermind.enterDigits(1, 2)
        assertEquals(listOf(1, 2), vm.state.value.currentInput)

        // Holding clear must delete exactly one digit, not the whole guess.
        mastermind.holdBackspace(repeats = 3)
        assertEquals("held clear deleted exactly one digit", listOf(1), vm.state.value.currentInput)

        // Holding digit 3 must append it once, not fill the remaining slots.
        mastermind.holdDigit(3, repeats = 3)
        assertEquals("held digit 3 appended exactly once", listOf(1, 3), vm.state.value.currentInput)
    }

    @Test
    fun minesweeperFlagsRevealsPersistsAndOpensStats() {
        hub.openMinesweeper()
        minesweeper.awaitMinesLeft(10)

        val vm: MinesweeperViewModel = minesweeper.viewModel()
        val startCursor = vm.state.value.cursorIndex

        // Move cursor, flag with #, unflag with #, then reveal with OK.
        minesweeper.moveCursorDown()
        assertTrue("cursor moved down", driver.pumpUntil { vm.state.value.cursorIndex != startCursor })

        minesweeper.toggleFlag()
        minesweeper.awaitMinesLeft(9)

        minesweeper.toggleFlag()
        minesweeper.awaitMinesLeft(10)

        minesweeper.revealCurrentCell()
        assertTrue(
            "reveal started and persisted Minesweeper board",
            driver.pumpUntil(timeoutMillis = 10_000) {
                vm.state.value.started && runBlocking { minesweeperRepository.saved.first() } != null
            },
        )

        // Back to Hub (selection stays on Minesweeper) and open Minesweeper stats via #.
        minesweeper.backToHub()
        hub.awaitMinesweeperSelected()
        hub.openSelectedGameStats()
        minesweeper.awaitStats()
    }
}
