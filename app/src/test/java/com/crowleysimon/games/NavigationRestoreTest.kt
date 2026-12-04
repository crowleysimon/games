package com.crowleysimon.games

import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Proves the navigator's back stack is persisted, not just the screen widgets:
 * a configuration change on a deep screen must leave that screen current and
 * keep its parent beneath it so Back still returns to the hub.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h800dp")
class NavigationRestoreTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val activity get() = composeRule.activity

    private fun str(id: Int): String =
        ApplicationProvider.getApplicationContext<Context>().getString(id)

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

    private fun present(text: String): Boolean =
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun awaitText(text: String) {
        assertTrue("expected \"$text\" on screen", pumpUntil { present(text) })
    }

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

    @Test
    fun deepScreenAndBackStackSurviveRecreation() {
        awaitText(str(R.string.title_hub))
        assertTrue(
            "the hub lists 2048",
            pumpUntil { present(str(R.string.game_2048_title)) },
        )

        press(KeyEvent.KEYCODE_DPAD_DOWN) // Sudoku -> 2048
        press(KeyEvent.KEYCODE_POUND) // 2048 stats for the selected row
        awaitText(str(R.string.title_2048_stats))

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        assertTrue(
            "the 2048 stats screen is still current after recreation",
            pumpUntil { present(str(R.string.title_2048_stats)) },
        )
        assertFalse("recreation did not fall back to the hub", present(str(R.string.title_hub)))

        press(KeyEvent.KEYCODE_BACK)
        awaitText(str(R.string.title_hub))
    }
}
