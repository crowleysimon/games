package com.crowleysimon.games

import androidx.datastore.core.DataStore
import com.crowleysimon.games.fifteen.data.FifteenRepository
import com.crowleysimon.games.fifteen.data.SavedFifteen
import com.crowleysimon.games.fifteen.data.StatsFifteen
import com.crowleysimon.games.fifteen.data.StatsFifteenRepository
import com.crowleysimon.games.fifteen.ui.FifteenViewModel
import com.crowleysimon.games.lightsout.data.LightsOutRepository
import com.crowleysimon.games.lightsout.data.SavedLightsOut
import com.crowleysimon.games.lightsout.data.StatsLightsOut
import com.crowleysimon.games.lightsout.data.StatsLightsOutRepository
import com.crowleysimon.games.lightsout.ui.LightsOutViewModel
import com.crowleysimon.games.mastermind.data.MastermindRepository
import com.crowleysimon.games.mastermind.data.SavedMastermind
import com.crowleysimon.games.mastermind.data.StatsMastermind
import com.crowleysimon.games.mastermind.data.StatsMastermindRepository
import com.crowleysimon.games.mastermind.ui.MastermindViewModel
import com.crowleysimon.games.memory.data.MemoryRepository
import com.crowleysimon.games.memory.data.SavedMemory
import com.crowleysimon.games.memory.data.StatsMemory
import com.crowleysimon.games.memory.data.StatsMemoryRepository
import com.crowleysimon.games.memory.ui.MemoryViewModel
import com.crowleysimon.games.minesweeper.data.MinesweeperRepository
import com.crowleysimon.games.minesweeper.data.SavedMinesweeper
import com.crowleysimon.games.minesweeper.data.StatsMinesweeper
import com.crowleysimon.games.minesweeper.data.StatsMinesweeperRepository
import com.crowleysimon.games.minesweeper.ui.MinesweeperViewModel
import com.crowleysimon.games.snake.data.SavedSnake
import com.crowleysimon.games.snake.data.SnakeRepository
import com.crowleysimon.games.snake.data.StatsSnake
import com.crowleysimon.games.snake.data.StatsSnakeRepository
import com.crowleysimon.games.snake.ui.SnakeViewModel
import com.crowleysimon.games.testing.MainDispatcherRule
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.layouts.FifteenLayoutRobot
import com.crowleysimon.games.testing.robots.layouts.GameLayoutRobot
import com.crowleysimon.games.testing.robots.layouts.LightsOutLayoutRobot
import com.crowleysimon.games.testing.robots.layouts.MastermindLayoutRobot
import com.crowleysimon.games.testing.robots.layouts.MemoryLayoutRobot
import com.crowleysimon.games.testing.robots.layouts.MinesweeperLayoutRobot
import com.crowleysimon.games.testing.robots.layouts.SnakeLayoutRobot
import com.crowleysimon.games.testing.robots.layouts.TowerDefenceLayoutRobot
import com.crowleysimon.games.towerdefence.data.SavedTowerDefence
import com.crowleysimon.games.towerdefence.data.StatsTowerDefence
import com.crowleysimon.games.towerdefence.data.StatsTowerDefenceRepository
import com.crowleysimon.games.towerdefence.data.TowerDefenceRepository
import com.crowleysimon.games.towerdefence.engine.TowerType
import com.crowleysimon.games.towerdefence.engine.WavePhase
import com.crowleysimon.games.towerdefence.ui.TowerDefenceViewModel
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Verifies all 4 new games fit the primary 270x360 dp form factor with square boards. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w270dp-h360dp")
class NewGamesLayoutTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val harness = ScreenTestHarness()

    private class MemoryStore<T>(initial: T) : DataStore<T> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<T> = state
        override suspend fun updateData(transform: suspend (t: T) -> T): T {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    private fun assertSquareBoard() = GameLayoutRobot(harness).assertSquareBoard()

    @Test
    fun minesweeperRendersSquareBoardAndHandlesKeys() {
        val game = MinesweeperLayoutRobot(harness)
        val vm = MinesweeperViewModel(
            MinesweeperRepository(MemoryStore<SavedMinesweeper?>(null)),
            StatsMinesweeperRepository(MemoryStore(StatsMinesweeper())),
            Random(5),
        )
        game.show(vm)
        assertSquareBoard()
        game.assertTitle("Minesweeper")
        game.revealToTheRight()
        harness.waitForIdle()
        assertTrue(vm.state.value.started)
    }

    @Test
    fun snakeRendersSquareBoardAndStartsOnDirectionKey() {
        val game = SnakeLayoutRobot(harness)
        val vm = SnakeViewModel(
            SnakeRepository(MemoryStore<SavedSnake?>(null)),
            StatsSnakeRepository(MemoryStore(StatsSnake())),
            Random(5),
        )
        game.show(vm)
        assertSquareBoard()
        game.assertTitle("Snake")
        game.moveUp()
        harness.waitForIdle()
        assertTrue(vm.state.value.started)
        vm.pause()
    }

    @Test
    fun fifteenPuzzleRendersSquareBoardAndHandlesUndo() {
        val game = FifteenLayoutRobot(harness)
        val vm = FifteenViewModel(
            FifteenRepository(MemoryStore<SavedFifteen?>(null)),
            StatsFifteenRepository(MemoryStore(StatsFifteen())),
            Random(5),
        )
        game.show(vm)
        assertSquareBoard()
        game.assertTitle("15-Puzzle")
        game.tryEveryDirection()
        harness.waitForIdle()
        assertTrue(vm.state.value.moves > 0)
    }

    @Test
    fun lightsOutRendersSquareBoardAndTogglesOnCenterKey() {
        val game = LightsOutLayoutRobot(harness)
        val vm = LightsOutViewModel(
            LightsOutRepository(MemoryStore<SavedLightsOut?>(null)),
            StatsLightsOutRepository(MemoryStore(StatsLightsOut())),
            Random(5),
        )
        game.show(vm)
        assertSquareBoard()
        game.assertTitle("Lights Out")
        game.toggle()
        harness.waitForIdle()
        assertEquals(1, vm.state.value.moves)
    }

    @Test
    fun mastermindRendersAndSubmitsCodeViaNumericKeys() {
        val game = MastermindLayoutRobot(harness)
        val vm = MastermindViewModel(
            MastermindRepository(MemoryStore<SavedMastermind?>(null)),
            StatsMastermindRepository(MemoryStore(StatsMastermind())),
            Random(5),
        )
        game.show(vm)
        game.assertTitle("Mastermind")
        game.assertBoardDisplayed()
        game.submitOneTwoThreeFour()
        harness.waitForIdle()
        assertEquals(1, vm.state.value.guesses.size)
    }

    @Test
    fun memoryRendersSquareBoardAndFlipsOnCenterKey() {
        val game = MemoryLayoutRobot(harness)
        val vm = MemoryViewModel(
            MemoryRepository(MemoryStore<SavedMemory?>(null)),
            StatsMemoryRepository(MemoryStore(StatsMemory())),
            Random(5),
        )
        game.show(vm)
        assertSquareBoard()
        game.assertTitle("Memory")
        game.reveal()
        harness.waitForIdle()
        assertEquals(1, vm.state.value.board.revealed.size)
    }

    @Test
    fun towerDefenceRendersSquareBoardAndHandlesBuildUpgradeWaveKeys() {
        val game = TowerDefenceLayoutRobot(harness)
        val vm = TowerDefenceViewModel(
            TowerDefenceRepository(MemoryStore<SavedTowerDefence?>(null)),
            StatsTowerDefenceRepository(MemoryStore(StatsTowerDefence())),
            Random(5),
        )
        game.show(vm)
        assertSquareBoard()
        game.assertTitle("Tower Defence")
        game.buildUpgradeAndStartWave()
        harness.waitForIdle()

        val cursor = vm.state.value.cursor
        assertEquals(TowerType.ARCHER, vm.state.value.board.towers[cursor]?.type)
        assertEquals(2, vm.state.value.board.towers[cursor]?.level)
        assertEquals(WavePhase.WAVE, vm.state.value.board.phase)
        assertEquals(1, vm.state.value.board.wave)
        vm.pause()
    }
}
