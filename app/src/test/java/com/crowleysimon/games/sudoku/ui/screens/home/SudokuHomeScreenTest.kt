package com.crowleysimon.games.sudoku.ui.screens.home

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.SavedGameSerializer
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.data.StatsSerializer
import com.crowleysimon.games.sudoku.game.Difficulty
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
    val composeRule = createComposeRule()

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
        composeRule.setContent {
            SudokuHomeScreen(viewModel = vm, onNewGame = {}, onStats = {}, onSettings = {}, onContinue = {})
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("New game").assertCountEquals(2)
        composeRule.onAllNodesWithText("Stats").assertCountEquals(2)
        composeRule.onAllNodesWithText("Settings").assertCountEquals(2)
        composeRule.onNodeWithText("No saved game").assertExists()
    }

    @Test
    fun savedGameShowsContinue() {
        val (repo, _) = newRepos()
        kotlinx.coroutines.runBlocking { repo.save(Difficulty.EASY, IntArray(81), IntArray(81), IntArray(81), 0L, 1000L, false) }
        val vm = SudokuHomeViewModel(repo)
        composeRule.setContent {
            SudokuHomeScreen(viewModel = vm, onNewGame = {}, onStats = {}, onSettings = {}, onContinue = {})
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Continue").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Continue").assertExists()
    }

    @Test
    fun callStartsNewGame() {
        val (repo, _) = newRepos()
        val vm = SudokuHomeViewModel(repo)
        var called = false
        composeRule.setContent {
            SudokuHomeScreen(viewModel = vm, onNewGame = { called = true }, onStats = {}, onSettings = {}, onContinue = {})
        }
        composeRule.waitForIdle()
        composeRule.onRoot().performKeyInput { pressKey(Key.Call) }
        composeRule.runOnIdle { assertTrue(called) }
    }
}
