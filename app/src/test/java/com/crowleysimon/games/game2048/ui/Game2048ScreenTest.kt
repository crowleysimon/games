package com.crowleysimon.games.game2048.ui

import androidx.compose.ui.input.key.Key
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.datastore.core.DataStore
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Repository
import com.crowleysimon.games.testing.MainDispatcherRule
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Game2048ScreenTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = createComposeRule()

    private val viewModels = mutableListOf<Game2048ViewModel>()

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
    }

    private class MemoryStore<T>(initial: T) : DataStore<T> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<T> = state
        override suspend fun updateData(transform: suspend (t: T) -> T): T {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    private fun show(
        saved: Saved2048? = null,
        startNew: Boolean = false,
        onMore: () -> Unit = {},
    ): Game2048ViewModel {
        val repo = Game2048Repository(MemoryStore<Saved2048?>(saved))
        val stats = Stats2048Repository(MemoryStore(Stats2048()))
        val vm = Game2048ViewModel(repo, stats, Random(5)).also { viewModels += it }
        composeRule.setContent { Game2048Screen(viewModel = vm, startNew = startNew, onMore = onMore) }
        composeRule.waitForIdle()
        return vm
    }

    private fun awaitStarted(vm: Game2048ViewModel) {
        composeRule.waitUntil(timeoutMillis = 5_000) { vm.state.value.started }
    }

    private val locked = listOf(
        2, 4, 2, 4,
        4, 2, 4, 2,
        2, 4, 2, 4,
        4, 2, 4, 2,
    )

    private val nearWin = listOf(
        1024, 1024, 2, 4,
        2, 4, 2, 4,
        4, 2, 4, 2,
        2, 4, 2, 4,
    )

    @Test
    fun rendersTheBoardAndScores() {
        show()
        composeRule.onAllNodesWithText("2048").fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        composeRule.onNodeWithText("Score").assertExists()
        composeRule.onNodeWithText("Best").assertExists()
        composeRule.onAllNodesWithTag("tile").assertCountEquals(16)
    }

    @Test
    fun rightSlidesTheTile() {
        val vm = show(saved = Saved2048(cells = List(16) { if (it == 0) 2 else 0 }))
        awaitStarted(vm)

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }

        composeRule.runOnIdle {
            assertEquals(2, vm.state.value.cells[3])
            assertEquals(0, vm.state.value.cells[0])
        }
    }

    @Test
    fun poundUndoesTheLastMove() {
        val vm = show(saved = Saved2048(cells = List(16) { if (it == 0) 2 else 0 }))
        awaitStarted(vm)
        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }

        composeRule.onRoot().performKeyInput { pressKey(Key.Pound) }

        composeRule.runOnIdle {
            assertEquals(2, vm.state.value.cells[0])
            assertEquals(0, vm.state.value.cells[3])
        }
    }

    @Test
    fun callConfirmsWhenAGameIsLive() {
        val vm = show(saved = Saved2048(cells = List(16) { if (it == 0) 2 else 0 }))
        awaitStarted(vm)

        composeRule.onRoot().performKeyInput { pressKey(Key.Call) }

        composeRule.onNodeWithText("New game?").assertExists()
    }

    @Test
    fun callStartsImmediatelyWhenNothingHasBeenPlayed() {
        show()

        composeRule.onRoot().performKeyInput { pressKey(Key.Call) }

        composeRule.onAllNodesWithText("New game?").assertCountEquals(0)
    }

    @Test
    fun gameOverShowsAndOkStartsFresh() {
        val vm = show(saved = Saved2048(cells = locked, score = 50))
        composeRule.waitUntil(timeoutMillis = 5_000) { vm.state.value.gameOver }

        composeRule.onNodeWithText("Game over").assertExists()
        composeRule.onNodeWithText("Score: 50").assertExists()

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.runOnIdle { assertFalse(vm.state.value.gameOver) }
    }

    @Test
    fun winBannerDismissesWithOk() {
        val vm = show(saved = Saved2048(cells = nearWin, score = 100))
        awaitStarted(vm)

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        composeRule.waitUntil(timeoutMillis = 5_000) { vm.state.value.showWin }

        composeRule.onNodeWithText("You made 2048! Press OK to keep going.").assertExists()
        // This board both wins and locks: the win must be shown first.
        composeRule.runOnIdle { assertTrue(vm.state.value.gameOver) }
        composeRule.onNodeWithText("Game over").assertDoesNotExist()

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.runOnIdle { assertFalse(vm.state.value.showWin) }
        composeRule.onNodeWithText("Game over").assertExists()
    }

    @Test
    fun starOpensMore() {
        var more = false
        show(onMore = { more = true })

        composeRule.onRoot().performKeyInput { pressKey(Key.Multiply) }

        composeRule.runOnIdle { assertTrue(more) }
    }
}
