package com.crowleysimon.games

import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.game2048.ui.Game2048ViewModel
import com.crowleysimon.games.settings.SettingsStore
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.util.concurrent.TimeUnit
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
import org.robolectric.Shadows.shadowOf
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
 * alone is not enough to make real background DataStore writes land. The pump
 * helpers below mirror the family's Clock flow tests: drain the Robolectric
 * main looper, advance the Compose clock, and yield real CPU between spins.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h800dp")
class GameFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    lateinit var game2048Repository: Game2048Repository

    @Inject
    lateinit var settingsStore: SettingsStore

    private val activity get() = composeRule.activity

    private fun str(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    // -- pumping ---------------------------------------------------------------

    private fun pump(millis: Long = 50) {
        shadowOf(Looper.getMainLooper()).idleFor(millis, TimeUnit.MILLISECONDS)
        composeRule.mainClock.advanceTimeBy(millis)
        composeRule.waitForIdle()
    }

    /**
     * Polls a condition, pumping the looper between spins and yielding real CPU.
     *
     * The yield matters: the autosave goes through a DataStore on
     * `Dispatchers.IO`, a real background thread, so advancing the looper and
     * the compose clock alone never lets the write land.
     */
    private fun pumpUntil(timeoutMillis: Long = 5_000, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (!condition() && System.currentTimeMillis() < deadline) {
            pump()
            Thread.sleep(5)
        }
        return condition()
    }

    // -- observation -----------------------------------------------------------

    private fun present(text: String, substring: Boolean = false): Boolean =
        composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()

    private fun cellCount(): Int =
        composeRule.onAllNodesWithContentDescription(str(R.string.game_cell_content_description))
            .fetchSemanticsNodes().size

    private fun awaitText(text: String) {
        assertTrue("expected \"$text\" on screen", pumpUntil { present(text) })
    }

    /**
     * The exact [GameViewModel] the composition created: Hilt resolves it into
     * the activity's default `ViewModelStore`, so reading it back through the
     * same store is the real instance, not a stand-in.
     */
    private fun gameViewModel(): GameViewModel =
        ViewModelProvider(activity, activity.defaultViewModelProviderFactory)
            .get(GameViewModel::class.java)

    private fun game2048ViewModel(): Game2048ViewModel =
        ViewModelProvider(activity, activity.defaultViewModelProviderFactory)
            .get(Game2048ViewModel::class.java)

    private fun savedEntries(): List<Int>? =
        runBlocking { gameRepository.savedGame.first()?.entries }

    // -- input -----------------------------------------------------------------

    /** One press through the real `Activity.dispatchKeyEvent` path. */
    private fun press(keyCode: Int) {
        composeRule.runOnUiThread {
            val downTime = SystemClock.uptimeMillis()
            activity.dispatchKeyEvent(
                KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, keyCode, 0),
            )
            activity.dispatchKeyEvent(
                KeyEvent(downTime, downTime, KeyEvent.ACTION_UP, keyCode, 0),
            )
        }
        pump()
    }

    /** Hub -> Sudoku menu. Sudoku is the hub's first row. */
    private fun openSudoku() {
        awaitText(str(R.string.title_hub))
        assertTrue("the hub lists Sudoku", present(str(R.string.game_sudoku_title)))
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitText(str(R.string.home_action_new_game))
    }

    /** Hub -> Sudoku -> New game -> Difficulty (four rows) -> Easy -> the board. */
    private fun startEasyGame() {
        openSudoku()
        press(KeyEvent.KEYCODE_DPAD_CENTER) // New game
        awaitText(str(R.string.title_difficulty))
        assertTrue("the difficulty picker lists EASY", present(str(R.string.difficulty_easy)))
        assertTrue("the difficulty picker lists MEDIUM", present(str(R.string.difficulty_medium)))
        assertTrue("the difficulty picker lists HARD", present(str(R.string.difficulty_hard)))
        assertTrue("the difficulty picker lists EXPERT", present(str(R.string.difficulty_expert)))
        press(KeyEvent.KEYCODE_DPAD_CENTER) // Easy, the first row
        assertTrue("the game grid is up", pumpUntil { cellCount() == 81 })
    }

    /**
     * Verifies the board opens on the first editable cell, places its correct
     * solution digit with the real key path, and returns the cell and digit.
     */
    private fun placeCorrectDigitInTheFirstEmptyCell(): Pair<Int, Int> {
        val viewModel = gameViewModel()
        val emptyIndex = viewModel.state.value.puzzle.indexOfFirst { it == 0 }
        assertTrue("the generated board has an empty cell", emptyIndex >= 0)
        assertEquals("the selection opens on the first empty cell", emptyIndex, viewModel.state.value.selected)

        val digit = viewModel.state.value.solution[emptyIndex]
        press(KeyEvent.KEYCODE_0 + digit)
        assertTrue("the digit reached the real view model", pumpUntil { viewModel.state.value.entries[emptyIndex] == digit })
        return emptyIndex to digit
    }

    private fun digitRenderedInACell(digit: String): Boolean =
        composeRule.onAllNodes(
            hasText(digit) and hasAnyAncestor(hasTestTag("cell")),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().isNotEmpty()

    // -- tests -----------------------------------------------------------------

    @Test
    fun launchHubShowsSudokuAndItsActions() {
        openSudoku()
        assertTrue("Stats is offered", present(str(R.string.home_action_stats)))
        assertTrue("Settings is offered", present(str(R.string.home_action_settings)))
        composeRule.onAllNodesWithText(str(R.string.title_sudoku)).assertCountEquals(1)
    }

    @Test
    fun newGameFlow() {
        startEasyGame()

        val (emptyIndex, digit) = placeCorrectDigitInTheFirstEmptyCell()

        assertTrue("the board still holds 81 cells", cellCount() == 81)
        assertTrue(
            "the placed digit renders inside a cell",
            pumpUntil { digitRenderedInACell(digit.toString()) },
        )
        // The real graph owns the value, not just the composition.
        assertEquals(digit, gameViewModel().state.value.entries[emptyIndex])
    }

    @Test
    fun saveResumeFlow() {
        startEasyGame()
        val (emptyIndex, digit) = placeCorrectDigitInTheFirstEmptyCell()

        // The debounced autosave runs on Dispatchers.IO; wait for disk.
        assertTrue(
            "the game was autosaved",
            pumpUntil(timeoutMillis = 10_000) { savedEntries()?.getOrNull(emptyIndex) == digit },
        )

        // Back pauses/pops the game and returns the Sudoku menu.
        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.home_action_new_game))
        assertTrue("Continue offers the saved game", pumpUntil { present(str(R.string.home_action_continue)) })

        // A relaunch (configuration recreation) keeps the Sudoku menu current
        // because the navigator back stack is persisted, over the same real
        // singleton stores.
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        awaitText(str(R.string.home_action_new_game))
        assertTrue(
            "Continue survives the relaunch",
            pumpUntil { present(str(R.string.home_action_continue)) },
        )

        // Continue restores the board with the placed digit.
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue("the restored grid is up", pumpUntil { cellCount() == 81 })
        val viewModel = gameViewModel()
        assertTrue(
            "the placed digit was restored onto the board",
            pumpUntil { viewModel.state.value.entries[emptyIndex] == digit },
        )
        assertTrue(
            "the restored digit renders inside a cell",
            pumpUntil { digitRenderedInACell(digit.toString()) },
        )
    }

    @Test
    fun completionReturnsToTheHubAndClearsTheMarker() {
        startEasyGame()

        // Solve through the real view model via the hint engine: one correct
        // cell per call, no test-only board injection.
        val viewModel = gameViewModel()
        repeat(81) {
            if (!viewModel.state.value.completed) {
                viewModel.hint()
                pump()
            }
        }
        assertTrue("the Complete screen is up", pumpUntil { present(str(R.string.title_complete)) })
        composeRule.onAllNodesWithText(str(R.string.complete_hint_label_games)).fetchSemanticsNodes().let {
            assertTrue("the dismiss hint names the hub", it.isNotEmpty())
        }

        press(KeyEvent.KEYCODE_DPAD_CENTER)

        awaitText(str(R.string.title_hub))
        assertTrue("the board is gone", cellCount() == 0)
        assertTrue(
            "the finished game no longer marks Sudoku as in progress",
            pumpUntil { !present(str(R.string.hub_in_progress)) },
        )
    }

    @Test
    fun game2048SavesResumesAndOpensItsStats() {
        awaitText(str(R.string.title_hub))
        press(KeyEvent.KEYCODE_DPAD_DOWN) // Sudoku -> 2048
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitText(str(R.string.title_2048))
        assertTrue("2048 is ready", pumpUntil { game2048ViewModel().state.value.ready })

        for (dir in listOf(
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
        )) {
            press(dir)
            if (game2048ViewModel().state.value.started) break
        }
        assertTrue(
            "the 2048 move was saved",
            pumpUntil(timeoutMillis = 10_000) { runBlocking { game2048Repository.saved.first() } != null },
        )

        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.title_hub))
        assertTrue(
            "2048 is marked in progress after a move",
            pumpUntil { present(str(R.string.hub_in_progress)) },
        )

        // The hub keeps its selection, so OK reopens 2048, resuming the board.
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitText(str(R.string.title_2048))
        assertTrue("the saved board resumes started", pumpUntil { game2048ViewModel().state.value.started })
        assertTrue("the saved tiles are back", game2048ViewModel().state.value.cells.any { it != 0 })

        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.title_hub))
        press(KeyEvent.KEYCODE_POUND)
        awaitText(str(R.string.title_2048_stats))
    }

    @Test
    fun game2048SurvivesTheMoreRoundTrip() {
        awaitText(str(R.string.title_hub))
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_CALL) // hub Call starts a fresh 2048 game
        awaitText(str(R.string.title_2048))
        assertTrue("2048 is ready", pumpUntil { game2048ViewModel().state.value.ready })

        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertTrue(
            "the move was saved",
            pumpUntil(timeoutMillis = 10_000) { runBlocking { game2048Repository.saved.first() } != null },
        )

        press(KeyEvent.KEYCODE_STAR) // More
        awaitText(str(R.string.title_more))
        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.title_2048))

        // Returning from More must not re-run the one-shot "start new game".
        assertTrue(
            "the live game survives the More round-trip",
            runBlocking { game2048Repository.saved.first() } != null,
        )
        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.title_hub))
        assertTrue("the hub still shows it in progress", pumpUntil { present(str(R.string.hub_in_progress)) })
    }

    @Test
    fun backNavigates() {
        startEasyGame()

        press(KeyEvent.KEYCODE_BACK)

        awaitText(str(R.string.home_action_new_game))
        composeRule.onAllNodesWithText(str(R.string.title_sudoku)).assertCountEquals(1)

        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.title_hub))
        composeRule.onAllNodesWithText(str(R.string.title_hub)).assertCountEquals(1)
    }

    @Test
    fun difficultyScreenPreselectsConfiguredDefaultDifficulty() {
        runBlocking { settingsStore.setDefaultDifficulty(Difficulty.HARD) }

        openSudoku()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitText(str(R.string.title_difficulty))
        assertTrue(
            "configured default difficulty loaded",
            pumpUntil { gameViewModel().settings.value.defaultDifficulty == Difficulty.HARD },
        )
        pump()

        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue("the game grid is up", pumpUntil { cellCount() == 81 })
        assertEquals(Difficulty.HARD, gameViewModel().state.value.difficulty)
    }
}
