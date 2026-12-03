package com.crowleysimon.games.game2048.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

class Game2048RepositoryTest {

    private fun newRepo(): Pair<Game2048Repository, File> {
        val file = File.createTempFile("2048-saved", ".json").apply { delete() }
        val dataStore: DataStore<Saved2048?> = DataStoreFactory.create(
            serializer = Saved2048Serializer,
            produceFile = { file },
        )
        return Game2048Repository(dataStore) to file
    }

    @Test
    fun `save then clear round-trips`() = runTest {
        val (repo, _) = newRepo()
        val saved = Saved2048(cells = List(16) { if (it < 2) 2 else 0 }, score = 12, won = false)

        repo.save(saved)
        assertEquals(saved, repo.saved.first())
        assertTrue(repo.hasSavedGame.first())

        repo.clear()
        assertNull(repo.saved.first())
        assertFalse(repo.hasSavedGame.first())
    }

    @Test
    fun `a corrupt store reads as no saved game`() = runTest {
        val repo = Game2048Repository(
            object : DataStore<Saved2048?> {
                override val data: Flow<Saved2048?> = flow { throw IOException("corrupt") }
                override suspend fun updateData(
                    transform: suspend (t: Saved2048?) -> Saved2048?,
                ): Saved2048? = throw IOException("corrupt")
            },
        )
        assertNull(repo.saved.first())
        assertFalse(repo.hasSavedGame.first())
    }
}
