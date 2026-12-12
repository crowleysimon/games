package com.crowleysimon.games.games

import androidx.datastore.core.DataStore
import com.crowleysimon.games.R
import com.crowleysimon.games.fifteen.data.FifteenRepository
import com.crowleysimon.games.fifteen.data.SavedFifteen
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.lightsout.data.LightsOutRepository
import com.crowleysimon.games.lightsout.data.SavedLightsOut
import com.crowleysimon.games.mastermind.data.MastermindRepository
import com.crowleysimon.games.mastermind.data.SavedMastermind
import com.crowleysimon.games.memory.data.MemoryRepository
import com.crowleysimon.games.memory.data.SavedMemory
import com.crowleysimon.games.minesweeper.data.MinesweeperRepository
import com.crowleysimon.games.minesweeper.data.SavedMinesweeper
import com.crowleysimon.games.snake.data.SavedSnake
import com.crowleysimon.games.snake.data.SnakeRepository
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.towerdefence.data.SavedTowerDefence
import com.crowleysimon.games.towerdefence.data.TowerDefenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameBindingsTest {
    @Test
    fun `sudoku info carries identity and the repository status`() = runTest {
        val repo = GameRepository(InMemorySavedGameStore())
        val info = GameBindings.sudokuGameInfo(repo)

        assertEquals(GameId.SUDOKU, info.id)
        assertEquals(R.string.game_sudoku_title, info.titleRes)
        assertEquals(R.string.game_sudoku_subtitle, info.subtitleRes)
        assertFalse(info.hasSavedGame.first())

        repo.save(Difficulty.EASY, IntArray(81), IntArray(81), IntArray(81), 1L, 2L)

        assertTrue(info.hasSavedGame.first())
    }

    @Test
    fun `new game bindings carry expected identities and titles`() = runTest {
        val ms = GameBindings.minesweeperGameInfo(MinesweeperRepository(MemoryStore<SavedMinesweeper?>(null)))
        assertEquals(GameId.MINESWEEPER, ms.id)
        assertEquals(R.string.game_minesweeper_title, ms.titleRes)
        assertFalse(ms.hasSavedGame.first())

        val snake = GameBindings.snakeGameInfo(SnakeRepository(MemoryStore<SavedSnake?>(null)))
        assertEquals(GameId.SNAKE, snake.id)
        assertEquals(R.string.game_snake_title, snake.titleRes)
        assertFalse(snake.hasSavedGame.first())

        val fifteen = GameBindings.fifteenGameInfo(FifteenRepository(MemoryStore<SavedFifteen?>(null)))
        assertEquals(GameId.FIFTEEN, fifteen.id)
        assertEquals(R.string.game_fifteen_title, fifteen.titleRes)
        assertFalse(fifteen.hasSavedGame.first())

        val lightsOut = GameBindings.lightsOutGameInfo(LightsOutRepository(MemoryStore<SavedLightsOut?>(null)))
        assertEquals(GameId.LIGHTS_OUT, lightsOut.id)
        assertEquals(R.string.game_lightsout_title, lightsOut.titleRes)
        assertFalse(lightsOut.hasSavedGame.first())

        val mastermind = GameBindings.mastermindGameInfo(MastermindRepository(MemoryStore<SavedMastermind?>(null)))
        assertEquals(GameId.MASTERMIND, mastermind.id)
        assertEquals(R.string.game_mastermind_title, mastermind.titleRes)
        assertFalse(mastermind.hasSavedGame.first())

        val memory = GameBindings.memoryGameInfo(MemoryRepository(MemoryStore<SavedMemory?>(null)))
        assertEquals(GameId.MEMORY, memory.id)
        assertEquals(R.string.game_memory_title, memory.titleRes)
        assertFalse(memory.hasSavedGame.first())

        val td = GameBindings.towerDefenceGameInfo(TowerDefenceRepository(MemoryStore<SavedTowerDefence?>(null)))
        assertEquals(GameId.TOWER_DEFENCE, td.id)
        assertEquals(R.string.game_towerdefence_title, td.titleRes)
        assertFalse(td.hasSavedGame.first())
    }

    private class MemoryStore<T>(initial: T) : DataStore<T> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<T> = state
        override suspend fun updateData(transform: suspend (t: T) -> T): T {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    @Test
    fun `2048 info carries identity and its saved status`() = runTest {
        val repo = Game2048Repository(InMemorySaved2048Store())
        val info = GameBindings.game2048Info(repo)

        assertEquals(GameId.GAME_2048, info.id)
        assertEquals(R.string.game_2048_title, info.titleRes)
        assertEquals(R.string.game_2048_subtitle, info.subtitleRes)
        assertFalse(info.hasSavedGame.first())

        repo.save(Saved2048(cells = List(16) { if (it == 0) 2 else 0 }, score = 0))

        assertTrue(info.hasSavedGame.first())
    }

    private class InMemorySaved2048Store : DataStore<Saved2048?> {
        private val state = MutableStateFlow<Saved2048?>(null)

        override val data: Flow<Saved2048?> = state

        override suspend fun updateData(
            transform: suspend (t: Saved2048?) -> Saved2048?,
        ): Saved2048? {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    private class InMemorySavedGameStore : DataStore<SavedGame?> {
        private val state = MutableStateFlow<SavedGame?>(null)

        override val data: Flow<SavedGame?> = state

        override suspend fun updateData(
            transform: suspend (t: SavedGame?) -> SavedGame?,
        ): SavedGame? {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }
}
