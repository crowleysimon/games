package com.crowleysimon.games

import android.view.KeyEvent
import com.crowleysimon.games.testing.FlowTestDriver
import com.crowleysimon.games.testing.robots.GamesAppRobot
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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
    val robot = GamesAppRobot(keyReleaseDelayMillis = 0L)

    private lateinit var driver: FlowTestDriver

    @Before
    fun setUp() {
        hiltRule.inject()
        driver = robot.driver
    }

    @Test
    fun deepScreenAndBackStackSurviveRecreation() {
        driver.awaitText(driver.str(R.string.title_hub))
        assertTrue(
            "the hub lists 2048",
            driver.pumpUntil { driver.present(driver.str(R.string.game_2048_title)) },
        )

        driver.press(KeyEvent.KEYCODE_DPAD_DOWN) // Sudoku -> 2048
        driver.press(KeyEvent.KEYCODE_POUND) // 2048 stats for the selected row
        driver.awaitText(driver.str(R.string.title_2048_stats))

        robot.recreateActivity()
        robot.waitForIdle()

        assertTrue(
            "the 2048 stats screen is still current after recreation",
            driver.pumpUntil { driver.present(driver.str(R.string.title_2048_stats)) },
        )
        assertFalse("recreation did not fall back to the hub", driver.present(driver.str(R.string.title_hub)))

        // The original flow consumes a real BACK key event, not BackDispatcher.
        driver.press(KeyEvent.KEYCODE_BACK)
        driver.awaitText(driver.str(R.string.title_hub))
    }
}
