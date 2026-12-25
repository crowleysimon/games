package com.crowleysimon.games.sudoku.ui.screens.more

import androidx.datastore.core.DataStore
import com.crowleysimon.games.sudoku.data.GameRepository
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.Generator
import com.crowleysimon.games.sudoku.ui.screens.game.GameLoadStatus
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.MainDispatcherRule
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.sudoku.DifficultyScreenRobot
import com.crowleysimon.games.testing.robots.sudoku.MoreScreenRobot
import com.crowleysimon.games.testing.robots.sudoku.SelectedRowsRobot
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
    val composeRule = ScreenTestHarness()

    private val more = MoreScreenRobot(composeRule)
    private val difficulty = DifficultyScreenRobot(composeRule)
    private val selectedRows = SelectedRowsRobot(composeRule)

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
        more.render(vm)
        more.assertInitialRows()
    }

    @Test
    fun hidesUndoWhenUndoStackEmpty() {
        val vm = newVm()
        more.render(vm)
        more.assertUndoMissing()

        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        more.runOnIdle {
            vm.selectCell(emptyIndex)
            vm.placeDigit(5)
        }
        more.awaitUndoAvailable()
    }

    @Test
    fun undoCallsVm() {
        val vm = newVm()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(5)
        more.render(vm)
        more.undo()
        more.runOnIdle { assertEquals(0, vm.state.value.entries[emptyIndex]) }
    }

    @Test
    fun viewModelParamAlias() {
        val vm = newVm()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(5)
        more.renderUsingViewModelAlias(vm)
        more.assertUndoAvailable()
    }

    @Test
    fun undoCallsOnBack() {
        val vm = newVm()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(5)
        var backCalls = 0
        more.render(vm, onBack = { backCalls++ })
        more.undo()
        more.runOnIdle {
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
        more.render(vm, onBack = { backCalls++ })
        more.eraseCell()
        more.runOnIdle {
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
        more.render(vm, onBack = { backCalls++ })
        more.requestRestartWithUndoAvailable()
        more.confirmRestart()
        more.runOnIdle {
            assertEquals(0, vm.state.value.entries[emptyIndex])
            assertEquals(1, backCalls)
        }
    }

    @Test
    fun suppressesRowSelectionWhileRestartDialogOpen() {
        val vm = newVm()
        more.render(vm)
        selectedRows.assertSelectedRowCount(1)

        more.requestRestartFromInitialRows()
        selectedRows.assertSelectedRowCount(0)

        more.cancelRestart()
        selectedRows.assertSelectedRowCount(1)
    }

    @Test
    fun difficultyScreenSuppressesRowSelectionWhileConfirmDialogOpen() {
        difficulty.renderWithSavedGame()
        selectedRows.assertSelectedRowCount(1)

        difficulty.chooseEasy()
        selectedRows.assertSelectedRowCount(0)

        difficulty.cancelReplacement()
        selectedRows.assertSelectedRowCount(1)
    }
}
