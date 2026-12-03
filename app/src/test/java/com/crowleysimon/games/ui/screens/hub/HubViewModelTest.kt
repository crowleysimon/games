package com.crowleysimon.games.ui.screens.hub

import com.crowleysimon.games.R
import com.crowleysimon.games.games.GameId
import com.crowleysimon.games.games.GameInfo
import com.crowleysimon.games.testing.MainDispatcherRule
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HubViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun info(saved: MutableStateFlow<Boolean>, id: GameId = GameId.SUDOKU) = GameInfo(
        id = id,
        titleRes = if (id == GameId.SUDOKU) R.string.game_sudoku_title else R.string.game_2048_title,
        subtitleRes = if (id == GameId.SUDOKU) R.string.game_sudoku_subtitle else R.string.game_2048_subtitle,
        hasSavedGame = saved,
    )

    @Test
    fun `seeds rows as not in progress`() = runTest {
        val vm = HubViewModel(setOf(info(MutableStateFlow(false))))

        assertEquals(listOf(GameId.SUDOKU), vm.games.value.map { it.id })
        assertFalse(vm.games.value.single().inProgress)
    }

    @Test
    fun `saved state updates the row`() = runTest {
        val saved = MutableStateFlow(false)
        val vm = HubViewModel(setOf(info(saved)))
        assertFalse(vm.games.value.single().inProgress)

        saved.value = true

        assertTrue(vm.games.first { it.single().inProgress }.single().inProgress)
    }

    @Test
    fun `rows are ordered by game id regardless of set order`() = runTest {
        val vm = HubViewModel(
            setOf(
                info(MutableStateFlow(false), GameId.GAME_2048),
                info(MutableStateFlow(false), GameId.SUDOKU),
            ),
        )

        assertEquals(listOf(GameId.SUDOKU, GameId.GAME_2048), vm.games.value.map { it.id })
    }

    @Test
    fun `no games yields an empty list`() = runTest {
        assertTrue(HubViewModel(emptySet()).games.value.isEmpty())
    }

    @Test
    fun `a failing saved-state flow is treated as idle, not a crash`() = runTest {
        val failing = GameInfo(
            id = GameId.SUDOKU,
            titleRes = R.string.game_sudoku_title,
            subtitleRes = R.string.game_sudoku_subtitle,
            hasSavedGame = flow { throw IOException("corrupt") },
        )

        val vm = HubViewModel(setOf(failing))

        assertFalse(vm.games.first { it.isNotEmpty() }.single().inProgress)
    }
}
