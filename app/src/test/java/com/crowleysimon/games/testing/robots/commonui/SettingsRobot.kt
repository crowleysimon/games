package com.crowleysimon.games.testing.robots.commonui

import androidx.compose.ui.input.key.Key
import com.crowleysimon.games.settings.HintBarStyle
import com.crowleysimon.games.settings.ThemeMode
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.ui.screens.settings.SettingsScreen
import com.crowleysimon.games.ui.screens.settings.SettingsViewModel
import org.junit.Assert.assertEquals

/** The isolated settings rows, their exact values, and their root-key controls. */
class SettingsRobot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    fun show(viewModel: SettingsViewModel, onBack: () -> Unit) {
        setContent { SettingsScreen(viewModel = viewModel, onBack = onBack) }
        waitForIdle()
    }

    fun assertDefaultRowsExist() {
        assertTextExists(hintBarRow(HintBarStyle.DEFAULT))
        assertTextExists(difficultyRow(Difficulty.MEDIUM))
        assertTextExists(timerRow(true))
        assertTextExists(themeRow(ThemeMode.SYSTEM))
    }

    fun moveDown(times: Int = 1) {
        repeat(times) { pressKey(Key.DirectionDown) }
    }

    fun adjustRight() {
        pressKey(Key.DirectionRight)
    }

    fun adjustLeft() {
        pressKey(Key.DirectionLeft)
    }

    fun confirm() {
        pressKey(Key.DirectionCenter)
    }

    fun awaitTheme(mode: ThemeMode) {
        awaitText(themeRow(mode))
    }

    fun awaitHintBarStyle(style: HintBarStyle) {
        awaitText(hintBarRow(style))
    }

    fun awaitDefaultDifficulty(difficulty: Difficulty) {
        awaitText(difficultyRow(difficulty))
    }

    fun awaitShowTimer(shown: Boolean) {
        awaitText(timerRow(shown))
    }

    fun clickDefaultHintBarRow() {
        clickText(hintBarRow(HintBarStyle.DEFAULT))
    }

    fun assertFollowFamilyRowAbsent() {
        assertEquals(0, textCount(FOLLOW_FAMILY_ROW))
    }

    fun awaitFollowFamilyRow() {
        awaitText(FOLLOW_FAMILY_ROW)
    }

    fun assertAdjustHintExists() {
        assertTextExists("Adjust")
    }

    fun assertAdjustHintAbsent() {
        assertEquals(0, textCount("Adjust"))
    }

    private fun hintBarRow(style: HintBarStyle): String {
        val label = when (style) {
            HintBarStyle.DEFAULT -> "Default"
            HintBarStyle.COMPACT -> "Compact"
            HintBarStyle.OFF -> "Off"
        }
        return "1 Hint bar: $label"
    }

    private fun difficultyRow(difficulty: Difficulty): String {
        val label = when (difficulty) {
            Difficulty.EASY -> "EASY"
            Difficulty.MEDIUM -> "MEDIUM"
            Difficulty.HARD -> "HARD"
            Difficulty.EXPERT -> "EXPERT"
        }
        return "2 Default difficulty: $label"
    }

    private fun timerRow(shown: Boolean): String = "3 Show timer: ${if (shown) "On" else "Off"}"

    private fun themeRow(mode: ThemeMode): String {
        val label = when (mode) {
            ThemeMode.SYSTEM -> "System"
            ThemeMode.LIGHT -> "Light"
            ThemeMode.DARK -> "Dark"
        }
        return "4 Theme: $label"
    }

    private companion object {
        const val FOLLOW_FAMILY_ROW = "5 Follow family"
    }
}
