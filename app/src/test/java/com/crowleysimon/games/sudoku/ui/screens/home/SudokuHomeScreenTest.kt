package com.crowleysimon.games.sudoku.ui.screens.home

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.SavedGameSerializer
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.data.StatsSerializer
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.sudoku.SudokuHomeScreenRobot
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class SudokuHomeScreenTest {

    @get:Rule
    val composeRule = ScreenTestHarness()

    private val home = SudokuHomeScreenRobot(composeRule)

    private fun newRepos(): Pair<GameRepository, StatsRepository> {
        val gFile = File.createTempFile("saved", ".json").apply { delete() }
        val sFile = File.createTempFile("stats", ".json").apply { delete() }
        val gDs: DataStore<SavedGame?> = DataStoreFactory.create(
            serializer = SavedGameSerializer,
            produceFile = { gFile },
        )
        val sDs: DataStore<com.crowleysimon.games.sudoku.data.Stats> = DataStoreFactory.create(
            serializer = StatsSerializer,
            produceFile = { sFile },
        )
        return GameRepository(gDs) to StatsRepository(sDs)
    }

    companion object {
        @JvmStatic
        @BeforeClass
        fun setupMain() {
            Dispatchers.setMain(StandardTestDispatcher(TestCoroutineScheduler()))
        }
    }

    @Test
    fun rendersActionsAndEmptyState() {
        val (repo, _) = newRepos()
        val vm = SudokuHomeViewModel(repo)
        home.render(viewModel = vm)
        home.assertActionsAndEmptyState()
    }

    @Test
    fun savedGameShowsContinue() {
        val (repo, _) = newRepos()
        kotlinx.coroutines.runBlocking { repo.save(Difficulty.EASY, IntArray(81), IntArray(81), IntArray(81), 0L, 1000L, false) }
        val vm = SudokuHomeViewModel(repo)
        home.render(viewModel = vm)
        home.awaitContinue()
    }

    @Test
    fun callStartsNewGame() {
        val (repo, _) = newRepos()
        val vm = SudokuHomeViewModel(repo)
        var called = false
        home.render(viewModel = vm, onNewGame = { called = true })
        home.startNewGameWithCallKey()
        home.runOnIdle { assertTrue(called) }
    }
}
