package com.crowleysimon.games

import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.game2048.ui.Game2048ViewModel
import com.crowleysimon.games.sudoku.data.GameRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * End-to-end MainActivity flow tests for Games Hub, 2048 gameplay & More menu,
 * Settings, Stats, and destructive new-game confirmations.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h800dp")
class GamesHubAnd2048FlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    lateinit var game2048Repository: Game2048Repository

    private val activity get() = composeRule.activity

    private fun str(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    private fun pump(millis: Long = 50) {
        shadowOf(Looper.getMainLooper()).idleFor(millis, TimeUnit.MILLISECONDS)
        composeRule.mainClock.advanceTimeBy(millis)
        composeRule.waitForIdle()
    }

    private fun pumpUntil(timeoutMillis: Long = 5_000, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (!condition() && System.currentTimeMillis() < deadline) {
            pump()
            Thread.sleep(5)
        }
        return condition()
    }

    private fun present(text: String, substring: Boolean = false): Boolean =
        composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()

    private fun awaitText(text: String, substring: Boolean = false) {
        assertTrue("expected \"$text\" on screen", pumpUntil { present(text, substring) })
    }

    private fun press(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        composeRule.runOnUiThread {
            activity.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            activity.dispatchKeyEvent(KeyEvent(now, now + 10, KeyEvent.ACTION_UP, keyCode, 0))
        }
        pump()
    }

    private fun game2048ViewModel(): Game2048ViewModel =
        ViewModelProvider(activity)[Game2048ViewModel::class.java]

    private fun make2048MoveAndAwaitSave() {
        assertTrue("2048 is ready", pumpUntil { game2048ViewModel().state.value.ready })
        for (key in listOf(KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_UP)) {
            press(key)
            if (pumpUntil(timeoutMillis = 1_500) { runBlocking { game2048Repository.saved.first() } != null }) return
        }
        assertTrue("2048 saved board persisted", runBlocking { game2048Repository.saved.first() } != null)
    }

    @Test
    fun hubOpens2048SlidesTilesOpensMoreAndConfirmsNewGame() {
        awaitText(str(R.string.title_hub))
        press(KeyEvent.KEYCODE_2)
        awaitText(str(R.string.title_2048))

        make2048MoveAndAwaitSave()

        // * opens More2048 menu.
        press(KeyEvent.KEYCODE_STAR)
        awaitText(str(R.string.title_more))

        // New game shows ConfirmDialog with Cancel before wiping.
        composeRule.onNodeWithText(str(R.string.home_action_new_game), substring = true).performClick()
        pump()
        awaitText(str(R.string.game_2048_new_game_title))
        awaitText(str(R.string.common_cancel))
    }

    @Test
    fun hubCallOnInProgress2048RequiresConfirmationBeforeWiping() {
        awaitText(str(R.string.title_hub))
        // Start and make a move in 2048 so it is in progress on disk.
        press(KeyEvent.KEYCODE_2)
        awaitText(str(R.string.title_2048))
        make2048MoveAndAwaitSave()

        // Return to Hub (which keeps selection on 2048), wait for "In progress", and press Call -> ConfirmDialog.
        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.title_hub))
        assertTrue("2048 marked in progress", pumpUntil { present(str(R.string.hub_in_progress)) })
        press(KeyEvent.KEYCODE_CALL)
        awaitText(str(R.string.game_2048_new_game_title))

        // Cancel preserves the saved board and stays on Hub.
        composeRule.onNodeWithText(str(R.string.common_cancel)).performClick()
        pump()
        assertNotNull(runBlocking { game2048Repository.saved.first() })
        awaitText(str(R.string.title_hub))
    }

    @Test
    fun hubStarOpensSettingsAndPoundOpensStatsForBothGames() {
        awaitText(str(R.string.title_hub))

        // * opens Settings
        press(KeyEvent.KEYCODE_STAR)
        awaitText(str(R.string.title_settings))
        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.title_hub))

        // # on row 1 (Sudoku) opens Sudoku Stats
        press(KeyEvent.KEYCODE_POUND)
        awaitText(str(R.string.title_stats))
        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.title_hub))

        // Down to row 2 (2048) and # opens 2048 Stats
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_POUND)
        awaitText(str(R.string.title_2048_stats))
    }
}
