package com.crowleysimon.games

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.datastore.core.DataStore
import com.crowleysimon.games.fifteen.data.FifteenRepository
import com.crowleysimon.games.fifteen.data.SavedFifteen
import com.crowleysimon.games.fifteen.data.StatsFifteen
import com.crowleysimon.games.fifteen.data.StatsFifteenRepository
import com.crowleysimon.games.fifteen.ui.FifteenScreen
import com.crowleysimon.games.fifteen.ui.FifteenViewModel
import com.crowleysimon.games.lightsout.data.LightsOutRepository
import com.crowleysimon.games.lightsout.data.SavedLightsOut
import com.crowleysimon.games.lightsout.data.StatsLightsOut
import com.crowleysimon.games.lightsout.data.StatsLightsOutRepository
import com.crowleysimon.games.lightsout.ui.LightsOutScreen
import com.crowleysimon.games.lightsout.ui.LightsOutViewModel
import com.crowleysimon.games.mastermind.data.MastermindRepository
import com.crowleysimon.games.mastermind.data.SavedMastermind
import com.crowleysimon.games.mastermind.data.StatsMastermind
import com.crowleysimon.games.mastermind.data.StatsMastermindRepository
import com.crowleysimon.games.mastermind.ui.MastermindScreen
import com.crowleysimon.games.mastermind.ui.MastermindViewModel
import com.crowleysimon.games.memory.data.MemoryRepository
import com.crowleysimon.games.memory.data.SavedMemory
import com.crowleysimon.games.memory.data.StatsMemory
import com.crowleysimon.games.memory.data.StatsMemoryRepository
import com.crowleysimon.games.memory.ui.MemoryScreen
import com.crowleysimon.games.memory.ui.MemoryViewModel
import com.crowleysimon.games.minesweeper.data.MinesweeperRepository
import com.crowleysimon.games.minesweeper.data.SavedMinesweeper
import com.crowleysimon.games.minesweeper.data.StatsMinesweeper
import com.crowleysimon.games.minesweeper.data.StatsMinesweeperRepository
import com.crowleysimon.games.minesweeper.ui.MinesweeperScreen
import com.crowleysimon.games.minesweeper.ui.MinesweeperViewModel
import com.crowleysimon.games.snake.data.SavedSnake
import com.crowleysimon.games.snake.data.SnakeRepository
import com.crowleysimon.games.snake.data.StatsSnake
import com.crowleysimon.games.snake.data.StatsSnakeRepository
import com.crowleysimon.games.snake.ui.SnakeScreen
import com.crowleysimon.games.snake.ui.SnakeViewModel
import com.crowleysimon.games.testing.MainDispatcherRule
import com.crowleysimon.games.towerdefence.data.SavedTowerDefence
import com.crowleysimon.games.towerdefence.data.StatsTowerDefence
import com.crowleysimon.games.towerdefence.data.StatsTowerDefenceRepository
import com.crowleysimon.games.towerdefence.data.TowerDefenceRepository
import com.crowleysimon.games.towerdefence.engine.TowerType
import com.crowleysimon.games.towerdefence.engine.WavePhase
import com.crowleysimon.games.towerdefence.ui.TowerDefenceScreen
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
    val composeRule = createComposeRule()

    private class MemoryStore<T>(initial: T) : DataStore<T> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<T> = state
        override suspend fun updateData(transform: suspend (t: T) -> T): T {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    private fun assertSquareBoard() {
        val bounds = composeRule.onNodeWithTag("board").getUnclippedBoundsInRoot()
        assertEquals((bounds.right - bounds.left).value, (bounds.bottom - bounds.top).value, 1.5f)
    }

    @Test
    fun minesweeperRendersSquareBoardAndHandlesKeys() {
        val vm = MinesweeperViewModel(
            MinesweeperRepository(MemoryStore<SavedMinesweeper?>(null)),
            StatsMinesweeperRepository(MemoryStore(StatsMinesweeper())),
            Random(5),
        )
        composeRule.setContent { MinesweeperScreen(viewModel = vm) }
        composeRule.waitForIdle()

        assertSquareBoard()
        composeRule.onNodeWithText("Minesweeper").assertIsDisplayed()

        composeRule.onRoot().performKeyInput {
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionCenter)
        }
        composeRule.waitForIdle()
        assertTrue(vm.state.value.started)
    }

    @Test
    fun snakeRendersSquareBoardAndStartsOnDirectionKey() {
        val vm = SnakeViewModel(
            SnakeRepository(MemoryStore<SavedSnake?>(null)),
            StatsSnakeRepository(MemoryStore(StatsSnake())),
            Random(5),
        )
        composeRule.setContent { SnakeScreen(viewModel = vm) }
        composeRule.waitForIdle()

        assertSquareBoard()
        composeRule.onNodeWithText("Snake").assertIsDisplayed()

        composeRule.onRoot().performKeyInput {
            pressKey(Key.DirectionUp)
        }
        composeRule.waitForIdle()
        assertTrue(vm.state.value.started)
        vm.pause()
    }

    @Test
    fun fifteenPuzzleRendersSquareBoardAndHandlesUndo() {
        val vm = FifteenViewModel(
            FifteenRepository(MemoryStore<SavedFifteen?>(null)),
            StatsFifteenRepository(MemoryStore(StatsFifteen())),
            Random(5),
        )
        composeRule.setContent { FifteenScreen(viewModel = vm) }
        composeRule.waitForIdle()

        assertSquareBoard()
        composeRule.onNodeWithText("15-Puzzle").assertIsDisplayed()

        composeRule.onRoot().performKeyInput {
            pressKey(Key.DirectionUp)
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionLeft)
            pressKey(Key.DirectionRight)
        }
        composeRule.waitForIdle()
        assertTrue(vm.state.value.moves > 0)
    }

    @Test
    fun lightsOutRendersSquareBoardAndTogglesOnCenterKey() {
        val vm = LightsOutViewModel(
            LightsOutRepository(MemoryStore<SavedLightsOut?>(null)),
            StatsLightsOutRepository(MemoryStore(StatsLightsOut())),
            Random(5),
        )
        composeRule.setContent { LightsOutScreen(viewModel = vm) }
        composeRule.waitForIdle()

        assertSquareBoard()
        composeRule.onNodeWithText("Lights Out").assertIsDisplayed()

        composeRule.onRoot().performKeyInput {
            pressKey(Key.DirectionCenter)
        }
        composeRule.waitForIdle()
        assertEquals(1, vm.state.value.moves)
    }

    @Test
    fun mastermindRendersAndSubmitsCodeViaNumericKeys() {
        val vm = MastermindViewModel(
            MastermindRepository(MemoryStore<SavedMastermind?>(null)),
            StatsMastermindRepository(MemoryStore(StatsMastermind())),
            Random(5),
        )
        composeRule.setContent { MastermindScreen(viewModel = vm) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Mastermind").assertIsDisplayed()
        composeRule.onNodeWithTag("board").assertIsDisplayed()

        composeRule.onRoot().performKeyInput {
            pressKey(Key.One)
            pressKey(Key.Two)
            pressKey(Key.Three)
            pressKey(Key.Four)
            pressKey(Key.DirectionCenter)
        }
        composeRule.waitForIdle()
        assertEquals(1, vm.state.value.guesses.size)
    }

    @Test
    fun memoryRendersSquareBoardAndFlipsOnCenterKey() {
        val vm = MemoryViewModel(
            MemoryRepository(MemoryStore<SavedMemory?>(null)),
            StatsMemoryRepository(MemoryStore(StatsMemory())),
            Random(5),
        )
        composeRule.setContent { MemoryScreen(viewModel = vm) }
        composeRule.waitForIdle()

        assertSquareBoard()
        composeRule.onNodeWithText("Memory").assertIsDisplayed()

        composeRule.onRoot().performKeyInput {
            pressKey(Key.DirectionCenter)
        }
        composeRule.waitForIdle()
        assertEquals(1, vm.state.value.board.revealed.size)
    }

    @Test
    fun towerDefenceRendersSquareBoardAndHandlesBuildUpgradeWaveKeys() {
        val vm = TowerDefenceViewModel(
            TowerDefenceRepository(MemoryStore<SavedTowerDefence?>(null)),
            StatsTowerDefenceRepository(MemoryStore(StatsTowerDefence())),
            Random(5),
        )
        composeRule.setContent { TowerDefenceScreen(viewModel = vm) }
        composeRule.waitForIdle()

        assertSquareBoard()
        composeRule.onNodeWithText("Tower Defence").assertIsDisplayed()

        // Press 1 to build Archer at default cursor, OK to upgrade, # to send wave
        composeRule.onRoot().performKeyInput {
            pressKey(Key.One)
            pressKey(Key.DirectionCenter)
            pressKey(Key.Pound)
        }
        composeRule.waitForIdle()

        val cursor = vm.state.value.cursor
        assertEquals(TowerType.ARCHER, vm.state.value.board.towers[cursor]?.type)
        assertEquals(2, vm.state.value.board.towers[cursor]?.level)
        assertEquals(WavePhase.WAVE, vm.state.value.board.phase)
        assertEquals(1, vm.state.value.board.wave)
        vm.pause()
    }
}
