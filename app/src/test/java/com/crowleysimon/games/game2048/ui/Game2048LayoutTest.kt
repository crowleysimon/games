package com.crowleysimon.games.game2048.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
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
    val composeRule = createComposeRule()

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
        composeRule.setContent { Game2048Screen(viewModel = vm) }
        composeRule.waitForIdle()
        return vm
    }

    private fun assertSquareBoard() {
        val bounds = composeRule.onNodeWithTag("board").getUnclippedBoundsInRoot()
        assertEquals((bounds.right - bounds.left).value, (bounds.bottom - bounds.top).value, 1.5f)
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
        composeRule.waitUntil(timeoutMillis = 5_000) { vm.state.value.gameOver }

        assertSquareBoard()
        composeRule.onNodeWithText("Game over").assertIsDisplayed()
        composeRule.onNodeWithText("Score: 50").assertIsDisplayed()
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
        composeRule.waitUntil(timeoutMillis = 5_000) { vm.state.value.started }

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        composeRule.waitUntil(timeoutMillis = 5_000) { vm.state.value.showWin }

        assertSquareBoard()
        composeRule.onNodeWithText("You made 2048! Press OK to keep going.").assertIsDisplayed()
    }
}
