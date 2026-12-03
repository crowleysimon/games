package com.crowleysimon.games.game2048.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.datastore.core.DataStore
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Repository
import com.crowleysimon.games.testing.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Stats2048ScreenTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = createComposeRule()

    private class MemoryStore(initial: Stats2048) : DataStore<Stats2048> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<Stats2048> = state
        override suspend fun updateData(transform: suspend (t: Stats2048) -> Stats2048): Stats2048 {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    private fun show(stats: Stats2048) {
        val vm = Stats2048ViewModel(Stats2048Repository(MemoryStore(stats)))
        composeRule.setContent { Stats2048Screen(viewModel = vm) }
        composeRule.waitForIdle()
    }

    @Test
    fun rendersTheFourRecords() {
        show(Stats2048(bestScore = 1234, gamesPlayed = 5, wins = 1, bestTile = 2048))

        composeRule.onNodeWithText("1 Best score · 1234").assertExists()
        composeRule.onNodeWithText("2 Games played · 5").assertExists()
        composeRule.onNodeWithText("3 Wins · 1").assertExists()
        composeRule.onNodeWithText("4 Best tile · 2048").assertExists()
    }

    @Test
    fun emptyStateWhenNothingWasPlayed() {
        show(Stats2048())

        composeRule.onNodeWithText("No games played yet").assertExists()
    }
}
