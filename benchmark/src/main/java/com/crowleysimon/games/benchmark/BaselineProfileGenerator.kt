package com.crowleysimon.games.benchmark

import android.view.KeyEvent
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    // Startup-profile rules: only the app's entry path, so R8/D8 can lay out the
    // primary dex around what actually runs at cold start on the F25.
    @Test
    fun startupProfile() {
        rule.collect(
            packageName = "com.crowleysimon.games",
            includeInStartupProfile = true,
        ) {
            startActivityAndWait()
        }
    }

    // Baseline-profile rules: walk the Hub, Sudoku menu, Difficulty, Board, Stats
    // and Settings so family-ui primitives (Keycap, FocusableRow, HintBar,
    // EmptyState, FamilyIcons) and the 9x9 board are AOT-compiled.
    @Test
    fun baselineProfile() {
        rule.collect(packageName = "com.crowleysimon.games") {
            startActivityAndWait()
            device.waitForIdle()
            // Hub -> Sudoku menu -> New game -> Easy -> move across the board.
            device.pressKeyCode(KeyEvent.KEYCODE_DPAD_CENTER)
            device.waitForIdle()
            device.pressKeyCode(KeyEvent.KEYCODE_DPAD_CENTER)
            device.waitForIdle()
            device.pressKeyCode(KeyEvent.KEYCODE_DPAD_CENTER)
            device.waitForIdle()
            repeat(3) { device.pressKeyCode(KeyEvent.KEYCODE_DPAD_RIGHT) }
            repeat(3) { device.pressKeyCode(KeyEvent.KEYCODE_DPAD_DOWN) }
            // Board -> Sudoku menu -> Hub.
            device.pressKeyCode(KeyEvent.KEYCODE_BACK)
            device.waitForIdle()
            device.pressKeyCode(KeyEvent.KEYCODE_BACK)
            device.waitForIdle()
            // Open Stats (#) and Settings (*) from the hub.
            device.pressKeyCode(KeyEvent.KEYCODE_POUND)
            device.waitForIdle()
            device.pressKeyCode(KeyEvent.KEYCODE_BACK)
            device.waitForIdle()
            device.pressKeyCode(KeyEvent.KEYCODE_STAR)
            device.waitForIdle()
            repeat(4) { device.pressKeyCode(KeyEvent.KEYCODE_DPAD_DOWN) }
            device.pressKeyCode(KeyEvent.KEYCODE_BACK)
        }
    }
}
