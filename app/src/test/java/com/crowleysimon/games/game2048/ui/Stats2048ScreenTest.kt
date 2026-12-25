package com.crowleysimon.games.game2048.ui

import androidx.datastore.core.DataStore
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Repository
import com.crowleysimon.games.testing.MainDispatcherRule
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.game2048.Stats2048Robot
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
    val composeRule = ScreenTestHarness()

    private val statsScreen = Stats2048Robot(composeRule)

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
        statsScreen.show(viewModel = vm)
    }

    @Test
    fun rendersTheFourRecords() {
        val stats = Stats2048(bestScore = 1234, gamesPlayed = 5, wins = 1, bestTile = 2048)
        show(stats)

        statsScreen.assertRecordsShown(stats)
    }

    @Test
    fun emptyStateWhenNothingWasPlayed() {
        show(Stats2048())

        statsScreen.assertEmptyStateShown()
    }
}
