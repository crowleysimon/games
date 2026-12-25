package com.crowleysimon.games.game2048.ui

import androidx.datastore.core.DataStore
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Repository
import com.crowleysimon.games.testing.MainDispatcherRule
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.game2048.Game2048LayoutRobot
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The primary device: Doov R77 Pro, ~270×360 dp usable. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w270dp-h360dp")
class Game2048LayoutTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = ScreenTestHarness()

    private val game = Game2048LayoutRobot(composeRule)

    private class MemoryStore<T>(initial: T) : DataStore<T> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<T> = state
        override suspend fun updateData(transform: suspend (t: T) -> T): T {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    private fun show(saved: Saved2048): Game2048ViewModel {
        val vm = Game2048ViewModel(
            Game2048Repository(MemoryStore<Saved2048?>(saved)),
            Stats2048Repository(MemoryStore(Stats2048())),
            Random(5),
        )
        game.show(viewModel = vm)
        return vm
    }

    @Test
    fun boardStaysSquareAndGameOverIsVisible() {
        val vm = show(
            Saved2048(
                cells = listOf(
                    2, 4, 2, 4,
                    4, 2, 4, 2,
                    2, 4, 2, 4,
                    4, 2, 4, 2,
                ),
                score = 50,
            ),
        )
        game.awaitGameOver(vm)

        game.assertSquareBoard()
        game.assertGameOverDisplayed(score = 50)
    }

    @Test
    fun winBannerIsVisible() {
        val vm = show(
            Saved2048(
                cells = listOf(
                    1024, 1024, 2, 4,
                    2, 4, 2, 4,
                    4, 2, 4, 2,
                    2, 4, 2, 4,
                ),
                score = 100,
            ),
        )
        game.awaitStarted(vm)

        game.slideLeft()
        game.awaitWin(vm)

        game.assertSquareBoard()
        game.assertWinBannerDisplayed()
    }
}
