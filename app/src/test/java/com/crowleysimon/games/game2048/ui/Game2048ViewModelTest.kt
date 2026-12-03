package com.crowleysimon.games.game2048.ui

import androidx.datastore.core.DataStore
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Repository
import com.crowleysimon.games.game2048.engine.Direction
import com.crowleysimon.games.testing.MainDispatcherRule
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class Game2048ViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = mutableListOf<Game2048ViewModel>()

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
    }

    private class MemoryStore<T>(initial: T) : DataStore<T> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<T> = state
        override suspend fun updateData(transform: suspend (t: T) -> T): T {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    private fun newModel(
        saved: Saved2048? = null,
        seed: Int = 7,
    ): Triple<Game2048ViewModel, Game2048Repository, Stats2048Repository> {
        val repo = Game2048Repository(MemoryStore<Saved2048?>(saved))
        val stats = Stats2048Repository(MemoryStore(Stats2048()))
        val vm = Game2048ViewModel(repo, stats, Random(seed)).also { viewModels += it }
        return Triple(vm, repo, stats)
    }

    @Test
    fun `a fresh board has two tiles and is not started or saved`() = runTest {
        val (vm, repo, _) = newModel()

        assertEquals(2, vm.state.value.cells.count { it != 0 })
        assertFalse(vm.state.value.started)
        assertNull(repo.saved.first())
    }

    @Test
    fun `a move spawns, scores and marks the game started and saved`() = runTest {
        val (vm, repo, stats) = newModel()
        vm.ensureResumed(startNew = false)
        val before = vm.state.value.cells

        vm.move(Direction.DOWN)

        val moved = vm.state.first { it.started }
        assertTrue(moved.cells != before)
        assertTrue(moved.cells.count { it != 0 } in 2..3)
        assertTrue(moved.score >= 0)
        assertEquals(1, stats.stats.first().gamesPlayed)
        assertNotNull(repo.saved.first())
    }

    @Test
    fun `a direction that cannot slide leaves the board untouched`() = runTest {
        val immovableLeft = listOf(
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
            2, 4, 2, 4,
        )
        val (vm, _, _) = newModel(saved = Saved2048(cells = immovableLeft, score = 30))
        vm.ensureResumed(startNew = false)
        vm.state.first { it.started }

        vm.move(Direction.LEFT)

        assertEquals(immovableLeft, vm.state.value.cells)
        assertEquals(16, vm.state.value.cells.count { it != 0 })
    }

    @Test
    fun `undo restores the previous board and score`() = runTest {
        val (vm, _, _) = newModel()
        vm.ensureResumed(startNew = false)
        val before = vm.state.value.cells
        val beforeScore = vm.state.value.score

        vm.move(Direction.DOWN)
        vm.state.first { it.started }
        assertTrue(vm.state.value.canUndo)

        vm.undo()

        assertEquals(before, vm.state.value.cells)
        assertEquals(beforeScore, vm.state.value.score)
        assertFalse(vm.state.value.canUndo)
    }

    @Test
    fun `restores a saved game and marks it started`() = runTest {
        val saved = Saved2048(cells = List(16) { if (it == 0) 4 else 0 }, score = 20)
        val (vm, _, _) = newModel(saved = saved)
        vm.ensureResumed(startNew = false)

        val restored = vm.state.first { it.started }
        assertEquals(saved.cells, restored.cells)
        assertEquals(20, restored.score)
    }

    @Test
    fun `a restored locked board is over and its save is cleared`() = runTest {
        val locked = listOf(
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
            4, 2, 4, 2,
        )
        val (vm, repo, _) = newModel(saved = Saved2048(cells = locked, score = 50))
        vm.ensureResumed(startNew = false)

        val over = vm.state.first { it.gameOver }
        assertTrue(over.gameOver)
        assertTrue(repo.saved.first() == null)

        val before = over.cells
        vm.move(Direction.LEFT)
        assertEquals(before, vm.state.value.cells)
        vm.undo()
        assertEquals(before, vm.state.value.cells)
    }

    @Test
    fun `reaching 2048 records one win and shows it once`() = runTest {
        val nearWin = listOf(
            1024, 1024, 2, 4,
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
        )
        val (vm, _, stats) = newModel(saved = Saved2048(cells = nearWin, score = 100))
        vm.ensureResumed(startNew = false)
        vm.state.first { it.started }

        vm.move(Direction.LEFT)

        val won = vm.state.first { it.won }
        assertTrue(won.showWin)
        assertEquals(1, stats.stats.first().wins)

        vm.dismissWin()
        assertFalse(vm.state.value.showWin)

        // Undo reverts the board but keeps the recorded win.
        vm.undo()
        assertTrue(vm.state.value.won)
        assertFalse(vm.state.value.showWin)
        assertEquals(1, stats.stats.first().wins)
    }

    @Test
    fun `new game clears the save and starts an unstarted board`() = runTest {
        val (vm, repo, _) = newModel()
        vm.ensureResumed(startNew = false)
        vm.move(Direction.DOWN)
        vm.state.first { it.started }
        assertNotNull(repo.saved.first())

        vm.newGame()

        assertFalse(vm.state.value.started)
        assertFalse(vm.state.value.gameOver)
        assertEquals(0, vm.state.value.score)
        assertNull(repo.saved.first())
    }

    @Test
    fun `re-entering a dead board starts a fresh game`() = runTest {
        val locked = listOf(
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
            4, 2, 4, 2,
        )
        val (vm, _, _) = newModel(saved = Saved2048(cells = locked, score = 50))
        vm.ensureResumed(startNew = false)
        vm.state.first { it.gameOver }

        vm.ensureResumed(startNew = false)

        assertFalse(vm.state.value.gameOver)
        assertFalse(vm.state.value.started)
        assertEquals(2, vm.state.value.cells.count { it != 0 })
    }

    @Test
    fun `startNew from the hub discards a saved game`() = runTest {
        val saved = Saved2048(cells = List(16) { if (it == 0) 64 else 0 }, score = 500)
        val (vm, repo, _) = newModel(saved = saved)
        vm.ensureResumed(startNew = false)
        vm.state.first { it.started }
        assertEquals(500, vm.state.value.score)

        vm.ensureResumed(startNew = true)

        assertFalse(vm.state.value.started)
        assertEquals(0, vm.state.value.score)
        assertFalse(vm.state.value.gameOver)
        assertNull(repo.saved.first())
    }
}
