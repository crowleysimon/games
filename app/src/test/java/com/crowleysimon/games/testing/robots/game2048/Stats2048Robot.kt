package com.crowleysimon.games.testing.robots.game2048

import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.ui.Stats2048Screen
import com.crowleysimon.games.game2048.ui.Stats2048ViewModel
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness

/** The four 2048 records and their empty state. */
class Stats2048Robot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    fun show(viewModel: Stats2048ViewModel) {
        setContent { Stats2048Screen(viewModel = viewModel) }
        waitForIdle()
    }

    fun assertRecordsShown(stats: Stats2048) {
        assertTextExists("1 Best score · ${stats.bestScore}")
        assertTextExists("2 Games played · ${stats.gamesPlayed}")
        assertTextExists("3 Wins · ${stats.wins}")
        assertTextExists("4 Best tile · ${stats.bestTile}")
    }

    fun assertEmptyStateShown() {
        assertTextExists("No games played yet")
    }
}
