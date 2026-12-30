package com.crowleysimon.games.sudoku.ui.screens.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.SavedGameSerializer
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.data.StatsSerializer
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.settings.Settings
import com.crowleysimon.games.sudoku.ui.screens.difficulty.DifficultyScreen
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.setMain
import androidx.lifecycle.viewModelScope
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class GameScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeClock(var now: Long = 1000L) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = Instant.ofEpochMilli(now)
        fun set(ms: Long) { now = ms }
    }

    private fun newRepos(): Pair<GameRepository, StatsRepository> {
        val gFile = File.createTempFile("saved", ".json").apply { delete() }
        val sFile = File.createTempFile("stats", ".json").apply { delete() }
        val gDs: DataStore<SavedGame?> = DataStoreFactory.create(
            serializer = SavedGameSerializer,
            produceFile = { gFile },
        )
        val sDs: DataStore<com.crowleysimon.games.sudoku.data.Stats> = DataStoreFactory.create(
            serializer = StatsSerializer,
            produceFile = { sFile },
        )
        return GameRepository(gDs) to StatsRepository(sDs)
    }

    private val createdVms = mutableListOf<GameViewModel>()

    private fun newVm(settings: Settings? = null, clock: FakeClock = FakeClock()): GameViewModel {
        val (repo, statsRepo) = newRepos()
        val vm = if (settings != null) {
            GameViewModel(repo, statsRepo, settings, clock, null)
        } else {
            GameViewModel(repo, statsRepo, clock, null)
        }
        vm.startNew(Difficulty.EASY)
        createdVms += vm
        return vm
    }

    @After
    fun tearDown() {
        createdVms.forEach { it.viewModelScope.cancel() }
        createdVms.clear()
    }

    companion object {
        @JvmStatic
        @BeforeClass
        fun setupMain() {
            Dispatchers.setMain(StandardTestDispatcher(TestCoroutineScheduler()))
        }
    }

    @Test
    fun renders81Cells() {
        val vm = newVm()
        composeRule.setContent { GameScreen(viewModel = vm, onMore = {}, onComplete = {}) }
        composeRule.onAllNodesWithContentDescription("Cell").assertCountEquals(81)
    }

    @Test
    fun dpadMovesSelection() {
        val vm = newVm()
        val initial = vm.state.value.selected
        val expected = (initial / 9) * 9 + (initial % 9 + 1) % 9
        composeRule.setContent { GameScreen(viewModel = vm, onMore = {}, onComplete = {}) }
        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.runOnIdle { assertEquals(expected, vm.state.value.selected) }
    }

    @Test
    fun touchSelectsNonOriginCell() {
        val vm = newVm()
        composeRule.setContent { GameScreen(viewModel = vm, onMore = {}, onComplete = {}) }
        // Cell 40 (row 4, col 4) is deliberately not the origin: the old
        // absolute-as-delta handler would have moved the selection by (4, 4)
        // from cell 0 instead of selecting cell 40.
        composeRule.onAllNodesWithContentDescription("Cell")[40].performClick()
        composeRule.runOnIdle { assertEquals(40, vm.state.value.selected) }
    }

    @Test
    fun candidateTapTogglesDigitOnThatCell() {
        val vm = newVm()
        // Seed a note on an empty cell so its candidate renders and can be tapped.
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        assertTrue("the generated board has an empty cell", emptyIndex >= 0)
        vm.selectCell(emptyIndex)
        vm.toggleNotesMode()
        vm.placeDigit(2)
        assertTrue((vm.state.value.notes[emptyIndex] and (1 shl 1)) != 0)

        composeRule.setContent { GameScreen(viewModel = vm, onMore = {}, onComplete = {}) }
        composeRule.onAllNodes(hasTestTag("candidate") and hasText("2"))[0].performClick()

        composeRule.runOnIdle {
            // The tap selected that cell and toggled its note off.
            assertEquals(emptyIndex, vm.state.value.selected)
            assertTrue((vm.state.value.notes[emptyIndex] and (1 shl 1)) == 0)
        }
    }

    @Test
    fun digitPlaces() {
        val vm = newVm()
        val emptyIndex = vm.state.value.selected
        assertEquals(0, vm.state.value.puzzle[emptyIndex])
        composeRule.setContent { GameScreen(viewModel = vm, onMore = {}, onComplete = {}) }
        composeRule.onNodeWithText("Hint").assertExists()
        composeRule.onNodeWithText("More").assertExists()
        composeRule.onNodeWithText("Notes").assertExists()
        composeRule.onRoot().performKeyInput { pressKey(Key.One) }
        composeRule.runOnIdle { assertEquals(1, vm.state.value.entries[emptyIndex]) }
    }

    @Test
    fun notesToggleShowsCandidates() {
        val vm = newVm()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.toggleNotesMode()
        composeRule.setContent { GameScreen(viewModel = vm, onMore = {}, onComplete = {}) }
        composeRule.onRoot().performKeyInput { pressKey(Key.Two) }
        composeRule.runOnIdle { assertTrue((vm.state.value.notes[emptyIndex] and (1 shl 1)) != 0) }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("2").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun showsTimerByDefault() {
        val vm = newVm()
        composeRule.setContent { GameScreen(viewModel = vm, onMore = {}, onComplete = {}) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("0:00").assertExists()
    }

    @Test
    fun hidesTimerWhenTheSettingIsOff() {
        val vm = newVm(Settings(showTimer = false))
        composeRule.setContent { GameScreen(viewModel = vm, onMore = {}, onComplete = {}) }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("0:00").assertCountEquals(0)
    }

    @Test
    fun leavingGameScreenPausesTimerAndReturningResumes() {
        val clock = FakeClock(1_000L)
        val vm = newVm(clock = clock)
        // Play for 4 s on the board before navigating away.
        clock.set(5_000L)

        var showGame by mutableStateOf(true)
        composeRule.setContent {
            if (showGame) {
                GameScreen(viewModel = vm, onMore = {}, onComplete = {})
            }
            // else: stand-in for Home after Back removes the board.
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { assertFalse(vm.state.value.paused) }

        // Back to Home: GameScreen leaves composition, which must pause the
        // activity-scoped timer even though the activity stays STARTED.
        showGame = false
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            assertTrue(vm.state.value.paused)
            assertEquals(4_000L, vm.state.value.elapsedMs)
        }

        // Spend 10 s away from the board, then re-open it.
        clock.set(15_000L)
        showGame = true
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            assertFalse(vm.state.value.paused)
            // The away time is not counted: the timer resumes at 4 s.
            assertEquals(4_000L, vm.state.value.elapsedMs)
        }

        // One more second of play then leave again: elapsed is 5 s, not 14 s.
        clock.set(16_000L)
        showGame = false
        composeRule.waitForIdle()
        composeRule.runOnIdle { assertEquals(5_000L, vm.state.value.elapsedMs) }
    }

    @Test
    fun difficultyPickStartsNewGame() {
        val vm = newVm() // starts Difficulty.EASY
        assertEquals(Difficulty.EASY, vm.state.value.difficulty)
        composeRule.setContent {
            DifficultyScreen(gameViewModel = vm, onStart = {})
        }
        // Rows are numbered 1..4; HARD is the third row.
        composeRule.onRoot().performKeyInput { pressKey(Key.Three) }
        composeRule.runOnIdle { assertEquals(Difficulty.HARD, vm.state.value.difficulty) }
    }

    @Test
    fun okKeyDoesNotToggleNotesMode() {
        val vm = newVm()
        composeRule.setContent { GameScreen(viewModel = vm, onMore = {}, onComplete = {}) }
        composeRule.waitForIdle()
        composeRule.runOnIdle { assertFalse(vm.state.value.notesMode) }

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.runOnIdle { assertFalse(vm.state.value.notesMode) }

        composeRule.onRoot().performKeyInput { pressKey(Key.Enter) }
        composeRule.runOnIdle { assertFalse(vm.state.value.notesMode) }

        composeRule.onRoot().performKeyInput { pressKey(Key.Pound) }
        composeRule.runOnIdle { assertTrue(vm.state.value.notesMode) }
    }
}
