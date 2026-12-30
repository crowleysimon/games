package com.crowleysimon.games.testing

import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.crowleysimon.games.MainActivity
import com.crowleysimon.games.R
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf

typealias MainComposeRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

/**
 * Shared helpers for layer-4 MainActivity integration tests.
 *
 * All key input flows through the real `Activity.dispatchKeyEvent` path, Back
 * uses `onBackPressedDispatcher.onBackPressed()`, and held keys dispatch a real
 * `DOWN(0), DOWN(1), …, UP(last)` stream one event per frame.
 */
class FlowTestDriver(
    private val composeRule: MainComposeRule,
    private val keyReleaseDelayMillis: Long = 10L,
) {
    val activity: MainActivity get() = composeRule.activity

    fun str(id: Int, vararg args: Any): String {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        return if (args.isEmpty()) ctx.getString(id) else ctx.getString(id, *args)
    }

    fun pump(millis: Long = 50) {
        shadowOf(Looper.getMainLooper()).idleFor(millis, TimeUnit.MILLISECONDS)
        composeRule.mainClock.advanceTimeBy(millis)
        composeRule.waitForIdle()
    }

    /**
     * Polls [condition] until true or [timeoutMillis] elapses, draining the
     * Robolectric main looper and yielding CPU for background DataStore IO.
     */
    fun pumpUntil(timeoutMillis: Long = 5_000, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (!condition() && System.currentTimeMillis() < deadline) {
            pump()
            Thread.sleep(5)
        }
        return condition()
    }

    fun present(text: String, substring: Boolean = false): Boolean =
        composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()

    fun textCount(text: String, substring: Boolean = false): Int =
        composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().size

    fun digitInsideCell(digit: String): Boolean = composeRule.onAllNodes(
        hasText(digit) and hasAnyAncestor(hasTestTag("cell")),
        useUnmergedTree = true,
    ).fetchSemanticsNodes().isNotEmpty()

    fun awaitText(text: String, substring: Boolean = false, timeoutMillis: Long = 5_000) {
        assertTrue(
            "expected \"$text\" (substring=$substring) on screen",
            pumpUntil(timeoutMillis) { present(text, substring) },
        )
    }

    fun awaitGone(text: String, substring: Boolean = false, timeoutMillis: Long = 5_000) {
        assertTrue(
            "expected \"$text\" (substring=$substring) to disappear",
            pumpUntil(timeoutMillis) { !present(text, substring) },
        )
    }

    fun cellCount(): Int =
        composeRule.onAllNodesWithContentDescription(str(R.string.game_cell_content_description))
            .fetchSemanticsNodes().size

    /** Single initial hardware key press (`DOWN(0)` followed by `UP(0)`). */
    fun press(keyCode: Int) {
        composeRule.runOnUiThread {
            val downTime = SystemClock.uptimeMillis()
            activity.dispatchKeyEvent(
                KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, keyCode, 0),
            )
            activity.dispatchKeyEvent(
                KeyEvent(downTime, downTime + keyReleaseDelayMillis, KeyEvent.ACTION_UP, keyCode, 0),
            )
        }
        pump()
    }

    /**
     * Real held-key stream: `DOWN(0), DOWN(1), …, DOWN(repeats), UP(repeats)`
     * with one event per frame and no `UP` between repeats.
     */
    fun held(keyCode: Int, repeats: Int = 3) {
        val downTime = SystemClock.uptimeMillis()
        for (repeat in 0..repeats) {
            val eventTime = downTime + repeat * 50L
            composeRule.runOnUiThread {
                activity.dispatchKeyEvent(
                    KeyEvent(downTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, repeat),
                )
            }
            pump(16)
        }
        composeRule.runOnUiThread {
            activity.dispatchKeyEvent(
                KeyEvent(downTime, downTime + (repeats + 1) * 50L, KeyEvent.ACTION_UP, keyCode, repeats),
            )
        }
        pump()
    }

    /** Dispatches Back via `onBackPressedDispatcher` without requiring Espresso. */
    fun pressBack() {
        composeRule.activityRule.scenario.onActivity {
            it.onBackPressedDispatcher.onBackPressed()
        }
        pump()
    }

    /** Hub -> Sudoku home screen (awaits text unique to Sudoku home). */
    fun openSudokuHome(expectSaved: Boolean = false) {
        awaitText(str(R.string.game_sudoku_subtitle))
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        if (expectSaved) {
            awaitText(str(R.string.home_action_continue))
        } else {
            awaitText(str(R.string.home_no_saved_game))
        }
    }

    /** Hub -> Sudoku home -> New game -> Difficulty -> Easy -> 81-cell board. */
    fun startEasySudoku() {
        openSudokuHome(expectSaved = false)
        press(KeyEvent.KEYCODE_DPAD_CENTER) // New game
        awaitText(str(R.string.title_difficulty))
        awaitText(str(R.string.difficulty_easy))
        press(KeyEvent.KEYCODE_1) // 1 = EASY (default selection is MEDIUM)
        assertTrue("Sudoku board is up", pumpUntil { cellCount() == 81 })
    }
}
