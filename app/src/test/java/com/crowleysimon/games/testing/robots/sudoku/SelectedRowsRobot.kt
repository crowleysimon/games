package com.crowleysimon.games.testing.robots.sudoku

import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import org.junit.Assert.assertEquals

/** Counts visibly selected menu rows, including rows hidden by confirmation dialogs. */
class SelectedRowsRobot(
    harness: ScreenTestHarness,
) : ScreenRobot<ScreenTestHarness>(harness) {
    fun assertSelectedRowCount(expected: Int) {
        assertEquals(expected, selectedNodeCount())
    }
}
