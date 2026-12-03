package com.crowleysimon.games.sudoku.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.sudoku.game.Difficulty
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class StatsRepositoryTest {
    private fun newRepo(): Pair<StatsRepository, File> {
        val file = File.createTempFile("stats", ".json")
        file.delete()
        val dataStore: DataStore<Stats> = DataStoreFactory.create(
            serializer = StatsSerializer,
            produceFile = { file },
        )
        return StatsRepository(dataStore) to file
    }

    @Test
    fun defaultsEmpty() = runTest {
        val (repo, _) = newRepo()
        assertEquals(Stats(), repo.stats.first())
    }

    @Test
    fun recordCompletionIncrementsCount() = runTest {
        val (repo, _) = newRepo()
        repo.recordCompletion(Difficulty.EASY, 1000L)
        repo.recordCompletion(Difficulty.EASY, 2000L)
        assertEquals(2, repo.stats.first().completed["EASY"])
    }

    @Test
    fun bestTimeOnlyIfFaster() = runTest {
        val (repo, _) = newRepo()
        repo.recordCompletion(Difficulty.EASY, 1000L)
        repo.recordCompletion(Difficulty.EASY, 2000L)
        assertEquals(1000L, repo.stats.first().bestMs["EASY"])
        repo.recordCompletion(Difficulty.EASY, 500L)
        assertEquals(500L, repo.stats.first().bestMs["EASY"])
    }
}
