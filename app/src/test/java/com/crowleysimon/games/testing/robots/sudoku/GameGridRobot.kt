package com.crowleysimon.games.testing.robots.sudoku

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import com.crowleysimon.games.sudoku.ui.screens.game.GameGrid
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.ui.theme.GamesTheme

/** Owns the deliberately non-integral-density grid fixture and its geometry queries. */
class GameGridRobot(
    harness: ScreenTestHarness,
) : ScreenRobot<ScreenTestHarness>(harness) {

    fun render(
        puzzle: IntArray,
        entries: IntArray,
        notes: Array<Int>,
        selected: Int,
        gridSize: Dp,
        density: Float,
    ) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(density)) {
                GamesTheme(darkTheme = false) {
                    GameGrid(
                        puzzle = puzzle,
                        entries = entries,
                        notes = notes,
                        selected = selected,
                        modifier = Modifier.size(gridSize).testTag(GRID_TAG),
                    )
                }
            }
        }
        waitForIdle()
    }

    fun cellBounds(): List<Rect> = descriptionBounds(CELL_DESCRIPTION, useUnmergedTree = true)

    fun gridBounds(): DpRect = tagBounds(GRID_TAG)

    private companion object {
        const val GRID_TAG = "grid"
        const val CELL_DESCRIPTION = "Cell"
    }
}
