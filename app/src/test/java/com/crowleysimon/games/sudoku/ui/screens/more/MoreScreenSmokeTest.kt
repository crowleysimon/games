package com.crowleysimon.games.sudoku.ui.screens.more

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.datastore.core.DataStore
import com.crowleysimon.games.sudoku.data.GameRepository
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.Generator
import com.crowleysimon.games.sudoku.ui.screens.difficulty.DifficultyScreen
import com.crowleysimon.games.sudoku.ui.screens.game.GameLoadStatus
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.MainDispatcherRule
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class MoreScreenSmokeTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    @get:Rule
    val composeRule = createComposeRule()

    private val createdVms = mutableListOf<GameViewModel>()

    @After
    fun tearDown() {
        // Cancel the ViewModel scopes first: the game's 1 Hz timer loop keeps
        // the Compose test scheduler busy, so runTest hangs without this.
        createdVms.forEach { it.viewModelScope.cancel() }
        createdVms.clear()
    }

    private class MemoryStore<T>(initial: T) : DataStore<T> {
        private val value = MutableStateFlow(initial)
        override val data = value
        override suspend fun updateData(transform: suspend (T) -> T): T =
            transform(value.value).also { value.value = it }
    }

    private fun newVm(): GameViewModel {
        val generated = Generator.generate(Difficulty.EASY, Random(31))
        val vm = GameViewModel(
            GameRepository(MemoryStore<SavedGame?>(null)), StatsRepository(MemoryStore(Stats())),
            Clock.fixed(Instant.ofEpochMilli(1000L), ZoneOffset.UTC),
            monotonicClock = { 1000L }, workerDispatcher = Dispatchers.Main,
            engine = { _, _ -> generated.first.copyOf() to generated.second.copyOf() },
        )
        vm.startNew(Difficulty.EASY)
        createdVms += vm
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
        vm.onGameShown()
        return vm
    }

    @Test
    fun rendersRows() {
        val vm = newVm()
        composeRule.setContent { MoreScreen(gameViewModel = vm, onNewGame = {}, onSettings = {}, onBack = {}) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Undo", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("1 Erase cell").assertExists()
        composeRule.onNodeWithText("2 Restart").assertExists()
        composeRule.onNodeWithText("3 New game").assertExists()
        composeRule.onNodeWithText("4 Settings").assertExists()
    }

    @Test
    fun hidesUndoWhenUndoStackEmpty() {
        val vm = newVm()
        composeRule.setContent { MoreScreen(gameViewModel = vm, onNewGame = {}, onSettings = {}, onBack = {}) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Undo", substring = true).assertDoesNotExist()

        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        composeRule.runOnIdle {
            vm.selectCell(emptyIndex)
            vm.placeDigit(5)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 Undo").assertExists()
    }

    @Test
    fun undoCallsVm() {
        val vm = newVm()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(5)
        composeRule.setContent { MoreScreen(gameViewModel = vm, onNewGame = {}, onSettings = {}, onBack = {}) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 Undo").performClick()
        composeRule.runOnIdle { assertEquals(0, vm.state.value.entries[emptyIndex]) }
    }

    @Test
    fun viewModelParamAlias() {
        val vm = newVm()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(5)
        composeRule.setContent { MoreScreen(viewModel = vm, onNewGame = {}, onSettings = {}, onBack = {}) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 Undo").assertExists()
    }

    @Test
    fun undoCallsOnBack() {
        val vm = newVm()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(5)
        var backCalls = 0
        composeRule.setContent { MoreScreen(gameViewModel = vm, onNewGame = {}, onSettings = {}, onBack = { backCalls++ }) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 Undo").performClick()
        composeRule.runOnIdle {
            assertEquals(0, vm.state.value.entries[emptyIndex])
            assertEquals(1, backCalls)
        }
    }

    @Test
    fun eraseCellCallsVmAndOnBack() {
        val vm = newVm()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(5)
        var backCalls = 0
        composeRule.setContent { MoreScreen(gameViewModel = vm, onNewGame = {}, onSettings = {}, onBack = { backCalls++ }) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 Erase cell").performClick()
        composeRule.runOnIdle {
            assertEquals(0, vm.state.value.entries[emptyIndex])
            assertEquals(1, backCalls)
        }
    }

    @Test
    fun confirmRestartCallsVmAndOnBack() {
        val vm = newVm()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(5)
        var backCalls = 0
        composeRule.setContent { MoreScreen(gameViewModel = vm, onNewGame = {}, onSettings = {}, onBack = { backCalls++ }) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("3 Restart").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm-action").performClick()
        composeRule.runOnIdle {
            assertEquals(0, vm.state.value.entries[emptyIndex])
            assertEquals(1, backCalls)
        }
    }

    @Test
    fun suppressesRowSelectionWhileRestartDialogOpen() {
        val vm = newVm()
        composeRule.setContent { MoreScreen(gameViewModel = vm, onNewGame = {}, onSettings = {}, onBack = {}) }
        composeRule.waitForIdle()
        composeRule.onAllNodes(isSelected(), useUnmergedTree = true).assertCountEquals(1)

        composeRule.onNodeWithText("2 Restart").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(isSelected(), useUnmergedTree = true).assertCountEquals(0)

        composeRule.onNodeWithTag("confirm-cancel").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(isSelected(), useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun difficultyScreenSuppressesRowSelectionWhileConfirmDialogOpen() {
        composeRule.setContent { DifficultyScreen(hasSavedGame = true, onStart = {}) }
        composeRule.waitForIdle()
        composeRule.onAllNodes(isSelected(), useUnmergedTree = true).assertCountEquals(1)

        composeRule.onNodeWithText("EASY").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(isSelected(), useUnmergedTree = true).assertCountEquals(0)

        composeRule.onNodeWithTag("confirm-cancel").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(isSelected(), useUnmergedTree = true).assertCountEquals(1)
    }
}
