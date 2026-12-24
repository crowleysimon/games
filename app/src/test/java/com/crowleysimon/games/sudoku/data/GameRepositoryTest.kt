package com.crowleysimon.games.sudoku.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.sudoku.game.Difficulty
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRepositoryTest {
    private fun newRepo(): Pair<GameRepository, File> {
        val file = File.createTempFile("saved", ".json")
        file.delete()
        val dataStore: DataStore<SavedGame?> = DataStoreFactory.create(
            serializer = SavedGameSerializer,
            produceFile = { file },
        )
        return GameRepository(dataStore) to file
    }

    @Test
    fun saveThenFlowEmits() = runTest {
        val (repo, _) = newRepo()
        val puzzle = IntArray(81)
        val entries = IntArray(81)
        val notes = IntArray(81)
        repo.save(Difficulty.EASY, puzzle, entries, notes, 123L, 456L, false)
        val saved = repo.savedGame.first()
        assertEquals(Difficulty.EASY, saved?.difficulty)
        assertEquals(123L, saved?.elapsedMs)
        assertEquals(456L, saved?.startedAtMs)
    }

    @Test
    fun clearEmitsNull() = runTest {
        val (repo, _) = newRepo()
        repo.save(Difficulty.EASY, IntArray(81), IntArray(81), IntArray(81), 1L, 2L, false)
        repo.clear()
        assertNull(repo.savedGame.first())
    }

    @Test
    fun roundTripNotesMasks() = runTest {
        val (repo, _) = newRepo()
        val notes = IntArray(81) { if (it == 0) 0b000000001 else 0 }
        repo.save(Difficulty.MEDIUM, IntArray(81), IntArray(81), notes, 0L, 0L, false)
        assertEquals(notes.toList(), repo.savedGame.first()?.notes)
    }

    @Test
    fun saveObjectRoundTrip() = runTest {
        val (repo, _) = newRepo()
        val saved = SavedGame(Difficulty.HARD, List(81) { 1 }, List(81) { 2 }, List(81) { 3 }, 9L, 10L, true)
        repo.save(saved)
        assertEquals(saved, repo.savedGame.first())
    }

    @Test
    fun hasSavedGameIsFalseWithNoSave() = runTest {
        assertFalse(newRepo().first.hasSavedGame.first())
    }

    @Test
    fun hasSavedGameIsTrueForAnInProgressSave() = runTest {
        val (repo, _) = newRepo()
        repo.save(Difficulty.EASY, IntArray(81), IntArray(81), IntArray(81), 1L, 2L, completed = false)
        assertTrue(repo.hasSavedGame.first())
    }

    @Test
    fun hasSavedGameIsFalseForACompletedSave() = runTest {
        val (repo, _) = newRepo()
        repo.save(SavedGame(Difficulty.EASY, completed = true))
        assertFalse(repo.hasSavedGame.first())
    }

    @Test
    fun hasSavedGameStaysUndecidedWhenTheReadFails() = runTest {
        val repo = GameRepository(
            object : DataStore<SavedGame?> {
                override val data: Flow<SavedGame?> = flow { throw IOException("corrupt") }

                override suspend fun updateData(
                    transform: suspend (t: SavedGame?) -> SavedGame?,
                ): SavedGame? = throw IOException("corrupt")
            },
        )
        assertNull(repo.hasSavedGame.firstOrNull())
    }
}
