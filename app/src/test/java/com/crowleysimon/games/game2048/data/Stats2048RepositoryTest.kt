package com.crowleysimon.games.game2048.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class Stats2048RepositoryTest {

    private suspend fun newRepo(): Stats2048Repository {
        val file = File.createTempFile("2048-stats", ".json").apply { delete() }
        val dataStore: DataStore<Stats2048> = DataStoreFactory.create(
            serializer = Stats2048Serializer,
            produceFile = { file },
        )
        return Stats2048Repository(dataStore)
    }

    @Test
    fun `starts empty`() = runTest {
        assertEquals(Stats2048(), newRepo().stats.first())
    }

    @Test
    fun `recording a start increments games played`() = runTest {
        val repo = newRepo()
        repo.recordStarted()
        repo.recordStarted()
        assertEquals(2, repo.stats.first().gamesPlayed)
    }

    @Test
    fun `progress raises best score and tile but never lowers them`() = runTest {
        val repo = newRepo()
        repo.recordProgress(score = 100, bestTile = 64)
        repo.recordProgress(score = 40, bestTile = 32)
        val stats = repo.stats.first()
        assertEquals(100, stats.bestScore)
        assertEquals(64, stats.bestTile)
    }

    @Test
    fun `recording a win increments wins`() = runTest {
        val repo = newRepo()
        repo.recordWin()
        assertEquals(1, repo.stats.first().wins)
    }
}
