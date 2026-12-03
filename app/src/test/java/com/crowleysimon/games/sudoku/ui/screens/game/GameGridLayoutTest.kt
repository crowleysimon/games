package com.crowleysimon.games.sudoku.ui.screens.game

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.crowleysimon.games.ui.theme.GamesTheme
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
    val composeRule = createComposeRule()

    @Test
    fun cellsTileWithoutOverlappingWhenWidthDoesNotDivideByNine() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2.75f)) {
                GamesTheme(darkTheme = false) {
                    GameGrid(
                        puzzle = IntArray(81),
                        entries = IntArray(81),
                        notes = Array(81) { 0 },
                        selected = -1,
                        modifier = Modifier.size(270.dp).testTag("grid"),
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val bounds = composeRule.onAllNodes(
            hasContentDescription("Cell"),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().map { it.boundsInRoot }

        assertEquals(81, bounds.size)
        val grid = composeRule.onNodeWithTag("grid").getUnclippedBoundsInRoot()
        assertTrue(
            "grid should render at a non-zero size",
            grid.right > grid.left && grid.bottom > grid.top,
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
