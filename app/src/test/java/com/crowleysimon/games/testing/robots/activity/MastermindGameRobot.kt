package com.crowleysimon.games.testing.robots.activity

import android.view.KeyEvent
import com.crowleysimon.games.R
import com.crowleysimon.games.mastermind.ui.MastermindViewModel
import com.crowleysimon.games.testing.robots.GamesAppRobot

/** Mastermind digit entry, backspace/submit, and held-key repeat guards. */
class MastermindGameRobot(app: GamesAppRobot) : ActivityScreenRobot(app) {
    fun viewModel(): MastermindViewModel = app.viewModel()

    fun awaitGuesses(count: Int) {
        driver.awaitText(driver.str(R.string.mastermind_guesses, count, 8))
    }

    fun enterDigits(vararg digits: Int) {
        digits.forEach(::enterDigit)
    }

    fun enterDigit(digit: Int) {
        require(digit in 1..6) { "Mastermind digits are 1 through 6" }
        driver.press(KeyEvent.KEYCODE_0 + digit)
    }

    fun backspace() {
        driver.press(KeyEvent.KEYCODE_0)
    }

    fun submitGuess() {
        driver.press(KeyEvent.KEYCODE_DPAD_CENTER)
    }

    fun holdBackspace(repeats: Int) {
        driver.held(KeyEvent.KEYCODE_0, repeats = repeats)
    }

    fun holdDigit(digit: Int, repeats: Int) {
        require(digit in 1..6) { "Mastermind digits are 1 through 6" }
        driver.held(KeyEvent.KEYCODE_0 + digit, repeats = repeats)
    }

    fun backToHub() {
        driver.pressBack()
    }

    fun awaitStats() {
        driver.awaitText(driver.str(R.string.title_mastermind_stats))
    }
}
