package com.crowleysimon.games.game2048.ui

import androidx.datastore.core.DataStore
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Repository
import com.crowleysimon.games.testing.MainDispatcherRule
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.game2048.Game2048Robot
import kotlin.random.Random
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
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
    val composeRule = ScreenTestHarness()

    private val game = Game2048Robot(composeRule)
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
        game.show(viewModel = vm, startNew = startNew, onMore = onMore)
        return vm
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
        game.assertBoardAndScoresShown()
    }

    @Test
    fun rightSlidesTheTile() {
        val vm = show(saved = Saved2048(cells = List(16) { if (it == 0) 2 else 0 }))
        game.awaitStarted(vm)

        game.slideRight()

        game.runOnIdle {
            assertEquals(2, vm.state.value.cells[3])
            assertEquals(0, vm.state.value.cells[0])
        }
    }

    @Test
    fun poundUndoesTheLastMove() {
        val vm = show(saved = Saved2048(cells = List(16) { if (it == 0) 2 else 0 }))
        game.awaitStarted(vm)
        game.slideRight()

        game.undo()

        game.runOnIdle {
            assertEquals(2, vm.state.value.cells[0])
            assertEquals(0, vm.state.value.cells[3])
        }
    }

    @Test
    fun callConfirmsWhenAGameIsLive() {
        val vm = show(saved = Saved2048(cells = List(16) { if (it == 0) 2 else 0 }))
        game.awaitStarted(vm)

        game.requestNewGame()

        game.assertNewGameConfirmationShown()
    }

    @Test
    fun callStartsImmediatelyWhenNothingHasBeenPlayed() {
        show()

        game.requestNewGame()

        game.assertNewGameConfirmationAbsent()
    }

    @Test
    fun gameOverShowsAndOkStartsFresh() {
        val vm = show(saved = Saved2048(cells = locked, score = 50))
        game.awaitGameOver(vm)

        game.assertGameOverShown(score = 50)

        game.pressOk()

        game.runOnIdle { assertFalse(vm.state.value.gameOver) }
    }

    @Test
    fun winBannerDismissesWithOk() {
        val vm = show(saved = Saved2048(cells = nearWin, score = 100))
        game.awaitStarted(vm)

        game.slideLeft()
        game.awaitWin(vm)

        game.assertWinBannerShown()
        // This board both wins and locks: the win must be shown first.
        game.runOnIdle { assertTrue(vm.state.value.gameOver) }
        game.assertGameOverHidden()

        game.pressOk()

        game.runOnIdle { assertFalse(vm.state.value.showWin) }
        game.assertGameOverTitleShown()
    }

    @Test
    fun starOpensMore() {
        var more = false
        show(onMore = { more = true })

        game.openMore()

        game.runOnIdle { assertTrue(more) }
    }
}
