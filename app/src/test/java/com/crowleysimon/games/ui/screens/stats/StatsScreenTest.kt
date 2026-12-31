package com.crowleysimon.games.ui.screens.stats

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.data.StatsSerializer
import com.crowleysimon.games.testing.MainDispatcherRule
import java.io.File
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class StatsScreenTest {
    private val scheduler = kotlinx.coroutines.test.TestCoroutineScheduler()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(kotlinx.coroutines.test.UnconfinedTestDispatcher(scheduler))

    @get:Rule
    val composeRule = createComposeRule()

    private val viewModels = mutableListOf<StatsViewModel>()

    @After
    fun tearDown() {
        // Cancel the ViewModel scopes: each owns an Eagerly-started collector over
        // the Stats DataStore, and leaving them live keeps the Compose test
        // scheduler busy (the family's GameViewModel-timer hang).
        viewModels.forEach { it.viewModelScope.cancel() }
        viewModels.clear()
    }

    private fun show(stats: Stats = Stats()): StatsViewModel {
        val file = File.createTempFile("stats", ".json").apply { delete() }
        val dataStore: DataStore<Stats> = DataStoreFactory.create(
            serializer = StatsSerializer,
            produceFile = { file },
        )
        val repository = StatsRepository(dataStore)
        runBlocking {
            stats.completed.forEach { (difficulty, count) ->
                val best = stats.bestMs[difficulty] ?: 0L
                repeat(count) { repository.recordCompletion(com.crowleysimon.games.sudoku.game.Difficulty.valueOf(difficulty), best) }
            }
        }
        val vm = StatsViewModel(repository).also { viewModels += it }
        composeRule.setContent { StatsScreen(viewModel = vm, onBack = {}) }
        composeRule.waitForIdle()
        return vm
    }

    private fun awaitText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun rendersFourDifficultyRowsWithBestTimes() {
        show(
            Stats(
                bestMs = mapOf(
                    "EASY" to 83_000L,
                    "MEDIUM" to 125_000L,
                    "HARD" to 600_000L,
                    "EXPERT" to 3_661_000L,
                ),
                completed = mapOf("EASY" to 3, "MEDIUM" to 2, "HARD" to 1, "EXPERT" to 1),
            ),
        )

        awaitText("1 EASY · Best 1:23 · Completed 3")
        composeRule.onNodeWithText("2 MEDIUM · Best 2:05 · Completed 2").assertExists()
        composeRule.onNodeWithText("3 HARD · Best 10:00 · Completed 1").assertExists()
        composeRule.onNodeWithText("4 EXPERT · Best 1:01:01 · Completed 1").assertExists()
    }

    @Test
    fun showsEmptyStateWhenNoStats() {
        show()

        awaitText("No completed puzzles yet")
        composeRule.onNodeWithText("1 EASY · Best — · Completed 0").assertDoesNotExist()
    }

    @Test
    fun failedReadDoesNotPretendProgressIsEmpty() {
        val broken = object : DataStore<Stats> {
            override val data = kotlinx.coroutines.flow.flow<Stats> { throw java.io.IOException("injected read failure") }
            override suspend fun updateData(transform: suspend (Stats) -> Stats): Stats =
                error("not used by this read-only test")
        }
        val vm = StatsViewModel(StatsRepository(broken)).also { viewModels += it }
        composeRule.setContent { StatsScreen(viewModel = vm, onBack = {}) }
        repeat(3) {
            scheduler.advanceTimeBy(200L)
            scheduler.runCurrent()
            composeRule.waitForIdle()
        }
        awaitText("Statistics unavailable")
        composeRule.onNodeWithText("No completed puzzles yet").assertDoesNotExist()
        org.junit.Assert.assertEquals(true, vm.readFailed.value)
    }
}
