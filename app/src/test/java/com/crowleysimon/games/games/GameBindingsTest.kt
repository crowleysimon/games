package com.crowleysimon.games.games

import androidx.datastore.core.DataStore
import com.crowleysimon.games.R
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.game.Difficulty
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
