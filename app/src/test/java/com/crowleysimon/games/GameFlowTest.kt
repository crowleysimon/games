package com.crowleysimon.games

import android.view.KeyEvent
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.settings.SettingsStore
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.testing.FlowTestDriver
import com.crowleysimon.games.testing.robots.GamesAppRobot
import com.crowleysimon.games.testing.robots.activity.Game2048ActivityRobot
import com.crowleysimon.games.testing.robots.activity.GamesHubRobot
import com.crowleysimon.games.testing.robots.activity.SudokuDifficultyActivityRobot
import com.crowleysimon.games.testing.robots.activity.SudokuGameRobot
import com.crowleysimon.games.testing.robots.activity.SudokuHomeActivityRobot
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The layer-4 integration flow for Sudoku: the REAL `MainActivity` over the
 * REAL Hilt graph, the real DataStore-backed repositories on per-graph
 * throwaway files, and the real D-pad/key path through
 * `Activity.dispatchKeyEvent`.
 *
 * The screen tests build their own view models over fake stores, so they cannot
 * catch the class of bug where Hilt fails to wire a production binding — the
 * `@HiltViewModel` omission that shipped before. This file launches the app the
 * way the launcher does, and every assertion reads state the real graph owns.
 *
 * The game view model's timer runs on `Dispatchers.Main`, so `waitForIdle`
 * alone is not enough to make real background DataStore writes land. The
 * robot's driver mirrors the family's Clock flow tests: drain the Robolectric
 * main looper, advance the Compose clock, and yield real CPU between spins.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h800dp")
class GameFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val robot = GamesAppRobot(keyReleaseDelayMillis = 0L)

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    lateinit var game2048Repository: Game2048Repository

    @Inject
    lateinit var settingsStore: SettingsStore

    private lateinit var driver: FlowTestDriver
    private lateinit var hub: GamesHubRobot
    private lateinit var sudokuHome: SudokuHomeActivityRobot
    private lateinit var sudokuDifficulty: SudokuDifficultyActivityRobot
    private lateinit var sudokuGame: SudokuGameRobot
    private lateinit var game2048: Game2048ActivityRobot

    @Before
    fun setUp() {
        hiltRule.inject()
        driver = robot.driver
        hub = GamesHubRobot(robot)
        sudokuHome = SudokuHomeActivityRobot(robot)
        sudokuDifficulty = SudokuDifficultyActivityRobot(robot)
        sudokuGame = SudokuGameRobot(robot)
        game2048 = Game2048ActivityRobot(robot)
    }

    private fun startEasySudokuWithCenter() {
        hub.openSudoku()
        sudokuHome.openNewGame()
        sudokuDifficulty.awaitAllDifficulties()
        sudokuDifficulty.confirmSelected()
    }

    /**
     * Verifies the board opens on the first editable cell, places its correct
     * solution digit with the real key path, and returns the cell and digit.
     */
    private fun placeCorrectDigitInTheFirstEmptyCell(): Pair<Int, Int> {
        val viewModel = sudokuGame.viewModel()
        val emptyIndex = viewModel.state.value.puzzle.indexOfFirst { it == 0 }
        assertTrue("the generated board has an empty cell", emptyIndex >= 0)
        assertEquals("the selection opens on the first empty cell", emptyIndex, viewModel.state.value.selected)

        val digit = viewModel.state.value.solution[emptyIndex]
        sudokuGame.enterDigit(digit)
        assertTrue(
            "the digit reached the real view model",
            driver.pumpUntil { viewModel.state.value.entries[emptyIndex] == digit },
        )
        return emptyIndex to digit
    }

    // -- tests -----------------------------------------------------------------

    @Test
    fun launchHubShowsSudokuAndItsActions() {
        hub.openSudoku()
        assertTrue("Stats is offered", driver.present(driver.str(R.string.home_action_stats)))
        assertTrue("Settings is offered", driver.present(driver.str(R.string.home_action_settings)))
        assertEquals(1, driver.textCount(driver.str(R.string.title_sudoku)))
    }

    @Test
    fun newGameFlow() {
        startEasySudokuWithCenter()

        val (emptyIndex, digit) = placeCorrectDigitInTheFirstEmptyCell()

        assertTrue("the board still holds 81 cells", driver.cellCount() == 81)
        assertTrue(
            "the placed digit renders inside a cell",
            driver.pumpUntil { driver.digitInsideCell(digit.toString()) },
        )
        // The real graph owns the value, not just the composition.
        assertEquals(digit, sudokuGame.viewModel().state.value.entries[emptyIndex])
    }

    @Test
    fun saveResumeFlow() {
        startEasySudokuWithCenter()
        val (emptyIndex, digit) = placeCorrectDigitInTheFirstEmptyCell()

        // The debounced autosave runs on Dispatchers.IO; wait for disk.
        assertTrue(
            "the game was autosaved",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { gameRepository.savedGame.first() }?.entries?.getOrNull(emptyIndex) == digit
            },
        )

        // Back pauses/pops the game and returns the Sudoku menu.
        driver.press(KeyEvent.KEYCODE_BACK)
        driver.awaitText(driver.str(R.string.home_action_new_game))
        assertTrue(
            "Continue offers the saved game",
            driver.pumpUntil { driver.present(driver.str(R.string.home_action_continue)) },
        )

        // A relaunch (configuration recreation) keeps the Sudoku menu current
        // because the navigator back stack is persisted, over the same real
        // singleton stores.
        robot.recreateActivity()
        robot.waitForIdle()
        driver.awaitText(driver.str(R.string.home_action_new_game))
        assertTrue(
            "Continue survives the relaunch",
            driver.pumpUntil { driver.present(driver.str(R.string.home_action_continue)) },
        )

        // Continue restores the board with the placed digit.
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue("the restored grid is up", driver.pumpUntil { driver.cellCount() == 81 })
        val viewModel = sudokuGame.viewModel()
        assertTrue(
            "the placed digit was restored onto the board",
            driver.pumpUntil { viewModel.state.value.entries[emptyIndex] == digit },
        )
        assertTrue(
            "the restored digit renders inside a cell",
            driver.pumpUntil { driver.digitInsideCell(digit.toString()) },
        )
    }

    @Test
    fun completionReturnsToTheHubAndClearsTheMarker() {
        startEasySudokuWithCenter()

        // Solve through the real view model via the hint engine: one correct
        // cell per call, no test-only board injection.
        val viewModel = sudokuGame.viewModel()
        repeat(81) {
            if (!viewModel.state.value.completed) {
                viewModel.hint()
                driver.pump()
            }
        }
        assertTrue(
            "the Complete screen is up",
            driver.pumpUntil { driver.present(driver.str(R.string.title_complete)) },
        )
        assertTrue(
            "the dismiss hint names the hub",
            driver.present(driver.str(R.string.complete_hint_label_games)),
        )

        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)

        hub.awaitReady()
        assertTrue("the board is gone", driver.cellCount() == 0)
        assertTrue(
            "the finished game no longer marks Sudoku as in progress",
            driver.pumpUntil { !driver.present(driver.str(R.string.hub_in_progress)) },
        )
    }

    @Test
    fun game2048SavesResumesAndOpensItsStats() {
        hub.awaitReady()
        hub.selectNextGame() // Sudoku -> 2048
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        game2048.awaitBoard()
        assertTrue("2048 is ready", driver.pumpUntil { game2048.viewModel().state.value.ready })

        for (move in listOf(
            game2048::slideRight,
            game2048::slideLeft,
            game2048::slideUp,
            game2048::slideDown,
        )) {
            move()
            if (game2048.viewModel().state.value.started) break
        }
        assertTrue(
            "the 2048 move was saved",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { game2048Repository.saved.first() } != null
            },
        )

        game2048.hardwareBackToHub()
        assertTrue(
            "2048 is marked in progress after a move",
            driver.pumpUntil { hub.hasInProgressMarker() },
        )

        // The hub keeps its selection, so OK reopens 2048, resuming the board.
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        game2048.awaitBoard()
        assertTrue("the saved board resumes started", driver.pumpUntil { game2048.viewModel().state.value.started })
        assertTrue("the saved tiles are back", game2048.viewModel().state.value.cells.any { it != 0 })

        game2048.hardwareBackToHub()
        hub.openSelectedGameStats()
        hub.await2048Stats()
    }

    @Test
    fun game2048SurvivesTheMoreRoundTrip() {
        hub.awaitReady()
        hub.selectNextGame()
        hub.requestNewGameForSelectedGame() // hub Call starts a fresh 2048 game
        game2048.awaitBoard()
        assertTrue("2048 is ready", driver.pumpUntil { game2048.viewModel().state.value.ready })

        game2048.slideRight()
        assertTrue(
            "the move was saved",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { game2048Repository.saved.first() } != null
            },
        )

        game2048.openMore()
        driver.press(KeyEvent.KEYCODE_BACK)
        game2048.awaitBoard()

        // Returning from More must not re-run the one-shot "start new game".
        assertTrue(
            "the live game survives the More round-trip",
            runBlocking { game2048Repository.saved.first() } != null,
        )
        game2048.hardwareBackToHub()
        assertTrue(
            "the hub still shows it in progress",
            driver.pumpUntil { hub.hasInProgressMarker() },
        )
    }

    @Test
    fun backNavigates() {
        startEasySudokuWithCenter()

        driver.press(KeyEvent.KEYCODE_BACK)

        driver.awaitText(driver.str(R.string.home_action_new_game))
        assertEquals(1, driver.textCount(driver.str(R.string.title_sudoku)))

        driver.press(KeyEvent.KEYCODE_BACK)
        hub.awaitReady()
        assertEquals(1, driver.textCount(driver.str(R.string.title_hub)))
    }

    @Test
    fun difficultyScreenPreselectsConfiguredDefaultDifficulty() {
        runBlocking { settingsStore.setDefaultDifficulty(Difficulty.HARD) }

        hub.openSudoku()
        sudokuHome.openNewGame()
        assertTrue(
            "configured default difficulty loaded",
            driver.pumpUntil { sudokuGame.viewModel().settings.value.defaultDifficulty == Difficulty.HARD },
        )
        driver.pump()

        sudokuDifficulty.confirmSelected()
        assertEquals(Difficulty.HARD, sudokuGame.viewModel().state.value.difficulty)
    }
}
