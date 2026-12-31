package com.crowleysimon.games.ui.screens.stats

import androidx.datastore.core.DataStore
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.testing.MainDispatcherRule
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private class BoundedFailureStore : DataStore<Stats> {
        var reads = 0
        private val contents = MutableStateFlow(Stats())

        override val data: Flow<Stats> = kotlinx.coroutines.flow.flow {
            error("Injected read failure")
        }

        override suspend fun updateData(transform: suspend (Stats) -> Stats): Stats {
            val next = transform(contents.value)
            contents.value = next
            return next
        }
    }

    @Test
    fun readFailureIsBoundedAndExposedInsteadOfReportingEmptyStats() = runTest {
        val store = BoundedFailureStore()
        var reads = 0
        val repository = StatsRepository(object : DataStore<Stats> {
            override val data = kotlinx.coroutines.flow.flow<Stats> {
                reads++
                throw IOException("Injected read failure")
            }
            override suspend fun updateData(transform: suspend (Stats) -> Stats): Stats = store.updateData(transform)
        })
        val vm = StatsViewModel(repository)

        advanceUntilIdle()

        assertEquals(3, reads)
        assertTrue(vm.readFailed.value)
    }
}
