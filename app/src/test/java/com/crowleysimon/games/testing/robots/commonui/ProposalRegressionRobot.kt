package com.crowleysimon.games.testing.robots.commonui

import com.crowleysimon.games.game2048.ui.More2048Screen
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.ui.screens.difficulty.DifficultyScreen
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.ui.theme.GamesTheme

/** Screen interactions covered by the proposal regressions. */
class ProposalRegressionRobot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    fun showMore2048(canUndo: Boolean, gameOver: Boolean) {
        setContent {
            GamesTheme {
                More2048Screen(canUndo = canUndo, gameOver = gameOver)
            }
        }
    }

    fun assertUndoAbsent() {
        assertTextAbsent("Undo")
    }

    fun showDifficulty(hasSavedGame: Boolean, onStart: (Difficulty) -> Unit) {
        setContent {
            GamesTheme {
                DifficultyScreen(hasSavedGame = hasSavedGame, onStart = onStart)
            }
        }
    }

    fun chooseEasyDifficulty() {
        clickText("EASY", substring = true)
        waitForIdle()
    }

    fun assertNewGameConfirmationDisplayed() {
        assertTextDisplayed("New game?")
    }

    fun confirmNewGame() {
        clickText("New game")
        waitForIdle()
    }
}
