package com.crowleysimon.games

import android.view.KeyEvent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.crowleysimon.games.settings.HintBarStyle
import com.crowleysimon.games.settings.SettingsStore
import com.crowleysimon.games.settings.ThemeMode
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import com.crowleysimon.games.testing.FlowTestDriver
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Layer-4 integration tests for Settings adjustments & persistence across
 * recreation, live setting effects on Sudoku gameplay, Stats recording & display
 * after puzzle completion, and Sudoku Home hardware shortcuts.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h800dp")
class SettingsAndStatsFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var settingsStore: SettingsStore

    @Inject
    lateinit var statsRepository: StatsRepository

    private lateinit var driver: FlowTestDriver

    private fun gameViewModel(): GameViewModel =
        ViewModelProvider(composeRule.activity, composeRule.activity.defaultViewModelProviderFactory)
            .get(GameViewModel::class.java)

    @Before
    fun setUp() {
        hiltRule.inject()
        driver = FlowTestDriver(composeRule)
    }

    @Test
    fun settingsAdjustmentsPersistAcrossActivityRecreation() {
        driver.awaitText(driver.str(R.string.game_sudoku_subtitle))

        // * from Hub opens Settings.
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(
            driver.str(R.string.settings_hint_bar, driver.str(R.string.settings_hint_style_default)),
            substring = true,
        )

        // Row 0: Hint bar style DEFAULT -> Right -> COMPACT.
        driver.press(KeyEvent.KEYCODE_DPAD_RIGHT)
        driver.awaitText(
            driver.str(R.string.settings_hint_bar, driver.str(R.string.settings_hint_style_compact)),
            substring = true,
        )

        // Row 1: Default difficulty MEDIUM -> Right -> HARD.
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_RIGHT)
        driver.awaitText(
            driver.str(R.string.settings_default_difficulty, driver.str(R.string.difficulty_hard)),
            substring = true,
        )

        // Row 2: Show timer On -> OK -> Off.
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText(
            driver.str(R.string.settings_show_timer, driver.str(R.string.common_off)),
            substring = true,
        )

        // Row 3: Theme System -> Right -> Light.
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_RIGHT)
        driver.awaitText(
            driver.str(R.string.settings_theme, driver.str(R.string.settings_theme_light)),
            substring = true,
        )

        // Verify persisted in the real DataStore.
        assertTrue(
            "all four settings persisted to SettingsStore",
            driver.pumpUntil(timeoutMillis = 10_000) {
                val s = runBlocking { settingsStore.settings.first() }
                s.hintBarStyle == HintBarStyle.COMPACT &&
                    s.defaultDifficulty == Difficulty.HARD &&
                    !s.showTimer &&
                    s.themeMode == ThemeMode.LIGHT
            },
        )

        // Recreate Activity and verify Settings screen retains updated values.
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        driver.awaitText(
            driver.str(R.string.settings_hint_bar, driver.str(R.string.settings_hint_style_compact)),
            substring = true,
        )
        driver.awaitText(
            driver.str(R.string.settings_default_difficulty, driver.str(R.string.difficulty_hard)),
            substring = true,
        )
        driver.awaitText(
            driver.str(R.string.settings_show_timer, driver.str(R.string.common_off)),
            substring = true,
        )
        driver.awaitText(
            driver.str(R.string.settings_theme, driver.str(R.string.settings_theme_light)),
            substring = true,
        )
    }

    @Test
    fun showTimerSettingHidesAndShowsTimerOnSudokuBoard() {
        driver.awaitText(driver.str(R.string.game_sudoku_subtitle))

        // Open Settings and disable Show timer.
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(
            driver.str(R.string.settings_show_timer, driver.str(R.string.common_on)),
            substring = true,
        )
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN) // Default difficulty
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN) // Show timer
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER) // Toggle Off
        driver.awaitText(
            driver.str(R.string.settings_show_timer, driver.str(R.string.common_off)),
            substring = true,
        )

        // Return to Hub and start an Easy Sudoku game.
        driver.pressBack()
        driver.awaitText(driver.str(R.string.game_sudoku_subtitle))
        driver.startEasySudoku()

        // Timer text ("0:00") must not be rendered when showTimer is false.
        assertTrue(
            "GameViewModel observed showTimer=false",
            driver.pumpUntil { !gameViewModel().settings.value.showTimer },
        )
        assertFalse("timer hidden on board", driver.present("0:", substring = true))

        // Re-enable Show timer via More -> Settings and return to the board.
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText(driver.str(R.string.more_action_erase), substring = true)
        repeat(3) { driver.press(KeyEvent.KEYCODE_DPAD_DOWN) } // Settings
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText(
            driver.str(R.string.settings_show_timer, driver.str(R.string.common_off)),
            substring = true,
        )
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_DOWN)
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER) // Toggle On
        driver.awaitText(
            driver.str(R.string.settings_show_timer, driver.str(R.string.common_on)),
            substring = true,
        )

        driver.pressBack() // Settings -> More
        driver.awaitText(driver.str(R.string.more_action_erase), substring = true)
        driver.pressBack() // More -> Board
        assertTrue("board back up", driver.pumpUntil { driver.cellCount() == 81 })
        driver.awaitText("0:", substring = true)
    }

    @Test
    fun completingSudokuRecordsStatsAndDisplaysOnStatsScreen() {
        driver.startEasySudoku()
        val vm = gameViewModel()

        // Solve the puzzle via the real hint engine.
        repeat(81) {
            if (!vm.state.value.completed) {
                vm.hint()
                driver.pump()
            }
        }
        driver.awaitText(driver.str(R.string.title_complete))
        driver.awaitText(driver.str(R.string.complete_new_best))

        // Verify stats persisted to real StatsRepository.
        assertTrue(
            "EASY completion recorded in StatsRepository",
            driver.pumpUntil(timeoutMillis = 10_000) {
                runBlocking { statsRepository.stats.first().completed[Difficulty.EASY.name] == 1 }
            },
        )

        // Dismiss Complete screen to Hub (await hub-only subtitle, not "Games" which is on Complete HintBar).
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
        driver.awaitText(driver.str(R.string.game_sudoku_subtitle))

        // Open Sudoku Stats via # on Hub's first row (Sudoku).
        driver.press(KeyEvent.KEYCODE_POUND)
        driver.awaitText("EASY · Best", substring = true)
        assertTrue("shows 1 completed EASY puzzle", driver.present("Completed 1", substring = true))
        assertFalse("empty state replaced by stats rows", driver.present(driver.str(R.string.stats_empty)))
    }

    @Test
    fun sudokuHomeHardwareShortcutsOpenDifficultySettingsAndStats() {
        driver.openSudokuHome(expectSaved = false)

        // * opens Settings; Back returns to Sudoku Home.
        driver.press(KeyEvent.KEYCODE_STAR)
        driver.awaitText("Default difficulty:", substring = true)
        driver.pressBack()
        driver.awaitText(driver.str(R.string.home_no_saved_game))

        // # opens Stats (empty initially); Back returns to Sudoku Home.
        driver.press(KeyEvent.KEYCODE_POUND)
        driver.awaitText(driver.str(R.string.stats_empty))
        driver.pressBack()
        driver.awaitText(driver.str(R.string.home_no_saved_game))

        // Call opens Difficulty; Back returns to Sudoku Home; Back returns to Hub.
        driver.press(KeyEvent.KEYCODE_CALL)
        driver.awaitText(driver.str(R.string.title_difficulty))
        driver.pressBack()
        driver.awaitText(driver.str(R.string.home_no_saved_game))
        driver.pressBack()
        driver.awaitText(driver.str(R.string.game_2048_title))
    }
}
