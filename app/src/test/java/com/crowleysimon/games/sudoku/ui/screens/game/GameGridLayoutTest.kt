package com.crowleysimon.games.sudoku.ui.screens.game

import androidx.compose.ui.unit.dp
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.sudoku.GameGridRobot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pixel widths such as 743 px do not divide evenly into nine columns. The grid
 * must still tile without gaps or overlaps, otherwise a row's background paints
 * over the previous row's borders and grid lines appear to vanish.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1000dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GameGridLayoutTest {

    @get:Rule
    val composeRule = ScreenTestHarness()

    private val grid = GameGridRobot(composeRule)

    @Test
    fun cellsTileWithoutOverlappingWhenWidthDoesNotDivideByNine() {
        grid.render(
            puzzle = IntArray(81),
            entries = IntArray(81),
            notes = Array(81) { 0 },
            selected = -1,
            gridSize = 270.dp,
            density = 2.75f,
        )

        val bounds = grid.cellBounds()

        assertEquals(81, bounds.size)
        val gridBounds = grid.gridBounds()
        assertTrue(
            "grid should render at a non-zero size",
            gridBounds.right > gridBounds.left && gridBounds.bottom > gridBounds.top,
        )
        for (row in 0 until 8) {
            val rowHeight = bounds[row * 9].height
            assertTrue("row $row should have a non-zero height", rowHeight > 0f)
            for (col in 0 until 9) {
                val cell = bounds[row * 9 + col]
                assertEquals(
                    "all cells in row $row should share its height",
                    rowHeight,
                    cell.height,
                    0.01f,
                )
                assertEquals(
                    "row $row cell $col overlaps row ${row + 1}",
                    cell.bottom,
                    bounds[(row + 1) * 9 + col].top,
                    0.01f,
                )
                if (col < 8) {
                    assertEquals(
                        "row $row cell $col should meet cell ${col + 1}",
                        cell.right,
                        bounds[row * 9 + col + 1].left,
                        0.01f,
                    )
                }
            }
        }
    }
}
