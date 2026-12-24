package com.crowleysimon.games

import android.view.KeyEvent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.crowleysimon.games.sudoku.game.Notes
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.FlowTestDriver
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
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
 * Layer-4 integration tests for Sudoku board gameplay through the real
 * `MainActivity` + Hilt graph + `Activity.dispatchKeyEvent`:
 * D-pad navigation & wrapping, digit entry/overwrite/clear, given-cell
 * protection, notes mode & auto-clean, Call hint, and held-key repeat guards.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h800dp")
class SudokuGameplayFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var driver: FlowTestDriver

    private fun gameViewModel(): GameViewModel =
        ViewModelProvider(composeRule.activity, composeRule.activity.defaultViewModelProviderFactory)
            .get(GameViewModel::class.java)

    @Before
    fun setUp() {
        hiltRule.inject()
        driver = FlowTestDriver(composeRule)
    }

    /** Moves the board cursor from its current cell to [targetIndex] using D-pad keys. */
    private fun moveCursorTo(targetIndex: Int) {
        val vm = gameViewModel()
        val cur = vm.state.value.selected
        val dRow = (targetIndex / 9) - (cur / 9)
        val dCol = (targetIndex % 9) - (cur % 9)
        if (dRow > 0) repeat(dRow) { driver.press(KeyEvent.KEYCODE_DPAD_DOWN) }
        if (dRow < 0) repeat(-dRow) { driver.press(KeyEvent.KEYCODE_DPAD_UP) }
        if (dCol > 0) repeat(dCol) { driver.press(KeyEvent.KEYCODE_DPAD_RIGHT) }
        if (dCol < 0) repeat(-dCol) { driver.press(KeyEvent.KEYCODE_DPAD_LEFT) }
        assertTrue(
            "cursor reached cell $targetIndex",
            driver.pumpUntil { vm.state.value.selected == targetIndex },
        )
    }

    @Test
    fun dpadNavigationMovesAndWrapsAcrossGridEdges() {
        driver.startEasySudoku()
        val vm = gameViewModel()

        moveCursorTo(0)
        // Up from row 0 wraps to row 8, col 0 (index 72).
        driver.press(KeyEvent.KEYCODE_DPAD_UP)
        assertTrue("up wraps to row 8", driver.pumpUntil { vm.state.value.selected == 72 })

        // Left from col 0 wraps to row 8, col 8 (index 80).
        driver.press(KeyEvent.KEYCODE_DPAD_LEFT)
        assertTrue("left wraps to col 8", driver.pumpUntil { vm.state.value.selected == 80 })

        // Right from col 8 wraps back to row 8, col 0 (index 72).
        driver.press(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertTrue("right wraps to col 0", driver.pumpUntil { vm.state.value.selected == 72 })

        // Down from row 8 wraps back to row 0, col 0 (index 0).
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertTrue("down wraps to row 0", driver.pumpUntil { vm.state.value.selected == 0 })
    }

    @Test
    fun digitEntryOverwriteClearAndGivenCellProtection() {
        driver.startEasySudoku()
        val vm = gameViewModel()

        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        val givenIndex = vm.state.value.puzzle.indexOfFirst { it != 0 }
        assertTrue("board has empty cell", emptyIndex >= 0)
        assertTrue("board has given cell", givenIndex >= 0)

        // Initial selection is on the first empty cell; place 4, overwrite with 7, clear with 0.
        assertEquals(emptyIndex, vm.state.value.selected)
        driver.press(KeyEvent.KEYCODE_4)
        assertTrue("placed 4", driver.pumpUntil { vm.state.value.entries[emptyIndex] == 4 })

        driver.press(KeyEvent.KEYCODE_7)
        assertTrue("overwrote with 7", driver.pumpUntil { vm.state.value.entries[emptyIndex] == 7 })

        driver.press(KeyEvent.KEYCODE_0)
        assertTrue("cleared cell with 0", driver.pumpUntil { vm.state.value.entries[emptyIndex] == 0 })

        // Navigate to a given cell: digits and 0 must not alter it.
        moveCursorTo(givenIndex)
        val givenValue = vm.state.value.puzzle[givenIndex]
        driver.press(KeyEvent.KEYCODE_9)
        driver.press(KeyEvent.KEYCODE_0)
        assertEquals("given puzzle digit unchanged", givenValue, vm.state.value.puzzle[givenIndex])
        assertEquals("given cell entry stays 0", 0, vm.state.value.entries[givenIndex])
    }

    @Test
    fun notesModeTogglesCandidatesAndAutoCleansPeersOnFinalPlacement() {
        driver.startEasySudoku()
        val vm = gameViewModel()

        // Find two empty cells in the same row so auto-clean can be verified.
        var cellA = -1
        var cellB = -1
        for (r in 0 until 9) {
            val empties = (0 until 9).map { c -> r * 9 + c }.filter { vm.state.value.puzzle[it] == 0 }
            if (empties.size >= 2) {
                cellA = empties[0]
                cellB = empties[1]
                break
            }
        }
        assertTrue("found two empty cells in the same row", cellA >= 0 && cellB >= 0)

        moveCursorTo(cellA)
        // Enter Notes mode with #.
        driver.press(KeyEvent.KEYCODE_POUND)
        assertTrue("notes mode enabled", driver.pumpUntil { vm.state.value.notesMode })
        driver.awaitText(driver.str(R.string.game_status_notes))

        // Add candidates 2 and 5 to cellA, then toggle 5 back off.
        driver.press(KeyEvent.KEYCODE_2)
        driver.press(KeyEvent.KEYCODE_5)
        assertTrue(
            "candidates 2 and 5 set",
            driver.pumpUntil {
                val cands = Notes.candidates(vm.state.value.notes[cellA])
                2 in cands && 5 in cands
            },
        )
        driver.press(KeyEvent.KEYCODE_5)
        assertTrue(
            "candidate 5 toggled off",
            driver.pumpUntil {
                val cands = Notes.candidates(vm.state.value.notes[cellA])
                2 in cands && 5 !in cands
            },
        )

        // Also add candidate 2 to peer cellB.
        moveCursorTo(cellB)
        driver.press(KeyEvent.KEYCODE_2)
        assertTrue(
            "peer cellB has candidate 2",
            driver.pumpUntil { 2 in Notes.candidates(vm.state.value.notes[cellB]) },
        )

        // Exit Notes mode with # and place final digit 2 in cellA.
        moveCursorTo(cellA)
        driver.press(KeyEvent.KEYCODE_POUND)
        assertTrue("notes mode disabled", driver.pumpUntil { !vm.state.value.notesMode })

        driver.press(KeyEvent.KEYCODE_2)
        assertTrue("cellA filled with 2", driver.pumpUntil { vm.state.value.entries[cellA] == 2 })
        assertEquals("cellA notes cleared on placement", 0, vm.state.value.notes[cellA])
        assertFalse(
            "peer cellB candidate 2 auto-cleaned",
            2 in Notes.candidates(vm.state.value.notes[cellB]),
        )
    }

    @Test
    fun callKeyFillsOneHintCellFromSolution() {
        driver.startEasySudoku()
        val vm = gameViewModel()
        val selectedBefore = vm.state.value.selected
        assertEquals(0, vm.state.value.entries[selectedBefore])

        driver.press(KeyEvent.KEYCODE_CALL)
        assertTrue(
            "Call hint filled the selected cell with its solution digit",
            driver.pumpUntil {
                vm.state.value.entries[selectedBefore] == vm.state.value.solution[selectedBefore] &&
                    vm.state.value.entries[selectedBefore] in 1..9
            },
        )
    }

    @Test
    fun heldKeysCollapseToSingleActionForNotesHintAndDigit() {
        driver.startEasySudoku()
        val vm = gameViewModel()
        val emptyIndex = vm.state.value.selected

        // Holding # must toggle Notes mode once (false -> true), not 4 times.
        assertFalse(vm.state.value.notesMode)
        driver.held(KeyEvent.KEYCODE_POUND, repeats = 3)
        assertTrue("held # toggled notes mode exactly once", vm.state.value.notesMode)

        // Holding digit 3 in Notes mode must toggle candidate 3 once (stays on).
        driver.held(KeyEvent.KEYCODE_3, repeats = 3)
        assertTrue(
            "held digit 3 kept candidate 3 enabled",
            3 in Notes.candidates(vm.state.value.notes[emptyIndex]),
        )
        // Holding Call must fill exactly one hint cell, not 4.
        val filledBefore = vm.state.value.entries.count { it != 0 }
        driver.held(KeyEvent.KEYCODE_CALL, repeats = 3)
        val filledAfter = vm.state.value.entries.count { it != 0 }
        assertEquals("held Call filled exactly one cell", filledBefore + 1, filledAfter)
    }

    @Test
    fun hardwareOkAndPoundToggleNotesWithoutChangingOtherKeyContracts() {
        driver.startEasySudoku()
        val vm = gameViewModel()
        val selected = vm.state.value.selected
        assertFalse(vm.state.value.notesMode)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue("real Activity OK dispatch enabled notes", driver.pumpUntil { vm.state.value.notesMode })
        val digit = vm.state.value.solution[selected]
        driver.press(KeyEvent.KEYCODE_1 + digit - 1)
        assertTrue(digit in Notes.candidates(vm.state.value.notes[selected]))
        driver.press(KeyEvent.KEYCODE_POUND)
        assertTrue(driver.pumpUntil { !vm.state.value.notesMode })
        driver.press(KeyEvent.KEYCODE_DPAD_RIGHT)
        val expected = selected / 9 * 9 + (selected % 9 + 1) % 9
        assertTrue(driver.pumpUntil { vm.state.value.selected == expected })
        driver.press(KeyEvent.KEYCODE_CALL)
        assertTrue(driver.pumpUntil { vm.state.value.entries.count { it != 0 } == 1 })
    }
}
