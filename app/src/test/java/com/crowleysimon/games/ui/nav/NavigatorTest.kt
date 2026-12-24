package com.crowleysimon.games.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigatorTest {

    @Test
    fun startsAtTheHub() {
        assertEquals(listOf<Screen>(Screen.Hub), Navigator().backStack)
    }

    @Test
    fun popToRootPopsEveryEntryAndNotifies() {
        val navigator = Navigator()
        val popped = mutableListOf<Screen>()
        navigator.onPop = { popped += it }

        navigator.push(Screen.SudokuHome)
        navigator.push(Screen.Difficulty)
        navigator.push(Screen.Game)
        navigator.push(Screen.Complete(elapsedMs = 60_000L))

        navigator.popToRoot()

        assertEquals(listOf<Screen>(Screen.Hub), navigator.backStack)
        assertEquals(
            listOf(
                Screen.Complete(60_000L),
                Screen.Game,
                Screen.Difficulty,
                Screen.SudokuHome,
            ),
            popped,
        )
        assertFalse(navigator.canGoBack)
    }

    @Test
    fun popStopsAtTheHub() {
        val navigator = Navigator()

        assertFalse(navigator.pop())
        assertEquals(listOf<Screen>(Screen.Hub), navigator.backStack)
    }

    @Test
    fun completeSaveKeyRoundTripsNewBest() {
        val screen = Screen.Complete(
            elapsedMs = 60_000L,
            difficulty = com.crowleysimon.games.sudoku.game.Difficulty.HARD,
            isNewBest = true,
        )
        assertEquals(screen, screenFromSaveKey(screen.saveKey()))
        assertEquals(null, screenFromSaveKey("complete-HARD-1000-invalid"))
    }

    @Test
    fun completeSaveKeyDistinguishesResults() {
        assertTrue(Screen.Complete(1_000L).saveKey() != Screen.Complete(2_000L).saveKey())
    }

    @Test
    fun hubAndSudokuHomeHaveDistinctSaveKeys() {
        assertTrue(Screen.Hub.saveKey() != Screen.SudokuHome.saveKey())
    }

    @Test
    fun game2048ScreensHaveDistinctSaveKeys() {
        val keys = setOf(
            Screen.Game2048().saveKey(),
            Screen.More2048.saveKey(),
            Screen.Stats2048.saveKey(),
        )
        assertEquals(3, keys.size)
    }
}
