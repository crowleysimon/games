package com.crowleysimon.games

import android.view.KeyEvent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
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
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var lightsOutRepository: LightsOutRepository

    @Inject
    lateinit var fifteenRepository: FifteenRepository

    @Inject
    lateinit var mastermindRepository: MastermindRepository

    @Inject
    lateinit var minesweeperRepository: MinesweeperRepository

    private lateinit var driver: FlowTestDriver

    @Before
    fun setUp() {
        hiltRule.inject()
        driver = FlowTestDriver(composeRule)
    }

    @Test
    fun lightsOutPlaysSavesUndoesViaMoreAndOpensStats() {
        driver.awaitText(driver.str(R.string.game_lightsout_subtitle))

        // Hub row 6 = Lights Out.
        driver.press(KeyEvent.KEYCODE_6)
        driver.awaitText("${driver.str(R.string.lightsout_lit)}:", substring = true)

        val vm = ViewModelProvider(composeRule.activity)[LightsOutViewModel::class.java]
        assertTrue("Lights Out board generated", driver.pumpUntil { vm.state.value.litCount > 0 })

        // Move cursor and toggle a light with OK.
        val startCursor = vm.state.value.cursorIndex
        driver.press(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertTrue("cursor moved right", driver.pumpUntil { vm.state.value.cursorIndex != startCursor })
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue("move counted", driver.pumpUntil { vm.state.value.moves == 1 })
        assertTrue(
            "Lights Out persisted to disk",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { lightsOutRepository.saved.first() } != null
            },
        )

        // * opens More Lights Out -> OK triggers Undo (first row when canUndo=true).
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.more_action_undo), substring = true)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText("${driver.str(R.string.lightsout_moves)}: 0", substring = true)
        assertEquals(0, vm.state.value.moves)

        // Make another move so the game is in progress, then Back -> Hub -> # Stats.
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue("second move counted", driver.pumpUntil { vm.state.value.moves == 1 })
        driver.pressBack()
        driver.awaitText(driver.str(R.string.game_lightsout_subtitle))
        driver.awaitText(driver.str(R.string.hub_in_progress))

        // Hub remembers selection on Lights Out (row 6); # opens Lights Out stats.
        driver.press(KeyEvent.KEYCODE_POUND)
        driver.awaitText(driver.str(R.string.title_lightsout_stats))
    }

    @Test
    fun fifteenPuzzleSlidesSavesUndoesAndOpensStats() {
        driver.awaitText(driver.str(R.string.game_fifteen_subtitle))

        // Hub row 5 = 15-Puzzle.
        driver.press(KeyEvent.KEYCODE_5)
        driver.awaitText("${driver.str(R.string.fifteen_moves)}:", substring = true)

        val vm = ViewModelProvider(composeRule.activity)[FifteenViewModel::class.java]
        assertTrue(
            "15-Puzzle shuffled board loaded",
            driver.pumpUntil { vm.state.value.cells != FifteenRules.SOLVED },
        )

        // Try each D-pad direction until a legal tile slide occurs.
        for (dir in listOf(
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
        )) {
            driver.press(dir)
            if (vm.state.value.moves > 0) break
        }
        assertTrue("at least one slide succeeded", vm.state.value.moves == 1)
        assertTrue(
            "15-Puzzle persisted to disk",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { fifteenRepository.saved.first() } != null
            },
        )

        // # on 15-Puzzle screen undoes the last slide directly.
        driver.press(KeyEvent.KEYCODE_POUND)
        assertTrue("slide undone via #", driver.pumpUntil { vm.state.value.moves == 0 })

        // Back to Hub (remembers selection on 15-Puzzle) and open 15-Puzzle stats.
        driver.pressBack()
        driver.awaitText(driver.str(R.string.game_fifteen_subtitle))
        driver.press(KeyEvent.KEYCODE_POUND)
        driver.awaitText(driver.str(R.string.title_fifteen_stats))
    }

    @Test
    fun mastermindEntersBackspacesSubmitsGuessAndPersists() {
        driver.awaitText(driver.str(R.string.game_mastermind_subtitle))

        // Hub row 7 = Mastermind.
        driver.press(KeyEvent.KEYCODE_7)
        driver.awaitText(driver.str(R.string.mastermind_guesses, 0, 8))

        val vm = ViewModelProvider(composeRule.activity)[MastermindViewModel::class.java]
        assertTrue("secret generated", driver.pumpUntil { vm.state.value.secret.size == 4 })

        // Enter 1, 2, 3, 4; backspace 4 with 0; enter 5; submit with OK.
        driver.press(KeyEvent.KEYCODE_1)
        driver.press(KeyEvent.KEYCODE_2)
        driver.press(KeyEvent.KEYCODE_3)
        driver.press(KeyEvent.KEYCODE_4)
        assertEquals(listOf(1, 2, 3, 4), vm.state.value.currentInput)

        driver.press(KeyEvent.KEYCODE_0)
        assertEquals(listOf(1, 2, 3), vm.state.value.currentInput)

        driver.press(KeyEvent.KEYCODE_5)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)

        driver.awaitText(driver.str(R.string.mastermind_guesses, 1, 8))
        assertTrue(
            "Mastermind persisted to disk",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { mastermindRepository.saved.first()?.guesses?.size == 1 }
            },
        )

        // Back to Hub shows In progress (selection stays on Mastermind); # opens Mastermind stats.
        driver.pressBack()
        driver.awaitText(driver.str(R.string.game_mastermind_subtitle))
        driver.awaitText(driver.str(R.string.hub_in_progress))
        driver.press(KeyEvent.KEYCODE_POUND)
        driver.awaitText(driver.str(R.string.title_mastermind_stats))
    }

    @Test
    fun heldMastermindDigitAndBackspaceCollapseToSingleAction() {
        driver.awaitText(driver.str(R.string.game_mastermind_subtitle))

        // Hub row 7 = Mastermind.
        driver.press(KeyEvent.KEYCODE_7)
        driver.awaitText(driver.str(R.string.mastermind_guesses, 0, 8))

        val vm = ViewModelProvider(composeRule.activity)[MastermindViewModel::class.java]
        assertTrue("secret generated", driver.pumpUntil { vm.state.value.secret.size == 4 })

        driver.press(KeyEvent.KEYCODE_1)
        driver.press(KeyEvent.KEYCODE_2)
        assertEquals(listOf(1, 2), vm.state.value.currentInput)

        // Holding clear must delete exactly one digit, not the whole guess.
        driver.held(KeyEvent.KEYCODE_0, repeats = 3)
        assertEquals("held clear deleted exactly one digit", listOf(1), vm.state.value.currentInput)

        // Holding digit 3 must append it once, not fill the remaining slots.
        driver.held(KeyEvent.KEYCODE_3, repeats = 3)
        assertEquals("held digit 3 appended exactly once", listOf(1, 3), vm.state.value.currentInput)
    }

    @Test
    fun minesweeperFlagsRevealsPersistsAndOpensStats() {
        driver.awaitText(driver.str(R.string.game_minesweeper_subtitle))

        // Hub row 3 = Minesweeper.
        driver.press(KeyEvent.KEYCODE_3)
        driver.awaitText(driver.str(R.string.minesweeper_mines_left, 10))

        val vm = ViewModelProvider(composeRule.activity)[MinesweeperViewModel::class.java]
        val startCursor = vm.state.value.cursorIndex

        // Move cursor, flag with #, unflag with #, then reveal with OK.
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertTrue("cursor moved down", driver.pumpUntil { vm.state.value.cursorIndex != startCursor })

        driver.press(KeyEvent.KEYCODE_POUND)
        driver.awaitText(driver.str(R.string.minesweeper_mines_left, 9))

        driver.press(KeyEvent.KEYCODE_POUND)
        driver.awaitText(driver.str(R.string.minesweeper_mines_left, 10))

        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue(
            "reveal started and persisted Minesweeper board",
            driver.pumpUntil(timeoutMillis = 10_000) {
                vm.state.value.started && runBlocking { minesweeperRepository.saved.first() } != null
            },
        )

        // Back to Hub (selection stays on Minesweeper) and open Minesweeper stats via #.
        driver.pressBack()
        driver.awaitText(driver.str(R.string.game_minesweeper_subtitle))
        driver.press(KeyEvent.KEYCODE_POUND)
        driver.awaitText(driver.str(R.string.title_minesweeper_stats))
    }
}
