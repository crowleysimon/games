package com.crowleysimon.games

import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.Notes
import com.crowleysimon.games.settings.SettingsStore
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Proves the game view model's init actually restores a persisted game from the
 * real on-disk DataStore — not from state retained in memory by the activity's
 * activity-scoped [GameViewModel].
 *
 * `GameFlowTest.saveResumeFlow` recreates the activity, but the `@HiltViewModel`
 * is activity-scoped and survives the recreation, so its post-recreate
 * assertions could pass on the retained instance even if restore were broken.
 * This class sidesteps that: it reads the real graph's repositories through a
 * Hilt `@EntryPoint`, seeds a [SavedGame] directly, then constructs a brand-new
 * [GameViewModel] and checks the board it resolves matches what was written.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34])
class GameRestoreFromDiskTest {

    /**
     * Exposes the real singleton graph so the test can seed the production
     * repositories directly, without a stand-in store.
     */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface TestEntryPoint {
        fun gameRepository(): GameRepository
        fun statsRepository(): StatsRepository
        fun settingsStore(): SettingsStore
        fun clock(): Clock
    }

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    private lateinit var deps: TestEntryPoint

    private val createdVms = mutableListOf<GameViewModel>()

    @Before
    fun setUp() {
        hiltRule.inject()
        deps = EntryPointAccessors.fromApplication(
            ApplicationProvider.getApplicationContext<android.app.Application>(),
            TestEntryPoint::class.java,
        )
    }

    @After
    fun tearDown() {
        // The game's 1 Hz timer loop runs on Dispatchers.Main and keeps posting
        // to the looper, so its scope must be cancelled or later tests hang.
        createdVms.forEach { it.viewModelScope.cancel() }
        createdVms.clear()
    }

    /** Polls a condition, draining the Robolectric main looper between spins. */
    private fun pumpUntil(timeoutMillis: Long = 30_000, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (!condition() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(50, TimeUnit.MILLISECONDS)
            Thread.sleep(5)
        }
        return condition()
    }

    @Test
    fun freshViewModelRestoresSavedGameFromDisk() {
        val solution = intArrayOf(
            5, 3, 4, 6, 7, 8, 9, 1, 2,
            6, 7, 2, 1, 9, 5, 3, 4, 8,
            1, 9, 8, 3, 4, 2, 5, 6, 7,
            8, 5, 9, 7, 6, 1, 4, 2, 3,
            4, 2, 6, 8, 5, 3, 7, 9, 1,
            7, 1, 3, 9, 2, 4, 8, 5, 6,
            9, 6, 1, 5, 3, 7, 2, 8, 4,
            2, 8, 7, 4, 1, 9, 6, 3, 5,
            3, 4, 5, 2, 8, 6, 1, 7, 9,
        )
        // Blank two cells: index 0 carries a placed digit, index 1 a note mask.
        val puzzle = solution.copyOf()
        puzzle[0] = 0
        puzzle[1] = 0
        val placedIndex = 0
        val noteIndex = 1
        val selectedIndex = 40
        val noteMask = Notes.toggle(Notes.toggle(0, 1), 2) // digits 1 and 2
        val saved = SavedGame(
            difficulty = Difficulty.HARD,
            puzzle = puzzle.toList(),
            entries = List(81) { if (it == placedIndex) solution[it] else 0 },
            notes = List(81) { if (it == noteIndex) noteMask else 0 },
            elapsedMs = 60_000L,
            startedAtMs = 1_000L,
            completed = false,
            selected = selectedIndex,
        )

        // If restore were broken the fresh view model would seed the stored
        // default (which we pin to EASY): only the persisted game is HARD.
        runBlocking { deps.settingsStore().setDefaultDifficulty(Difficulty.EASY) }
        runBlocking { deps.gameRepository().save(saved) }
        assertEquals(saved, runBlocking { deps.gameRepository().savedGame.first() })

        val vm = GameViewModel(
            deps.gameRepository(),
            deps.statsRepository(),
            deps.settingsStore(),
            deps.clock(),
        )
        createdVms += vm

        assertTrue(
            "the fresh view model resolved the persisted HARD game",
            pumpUntil { vm.state.value.difficulty == Difficulty.HARD },
        )

        val state = vm.state.value
        assertEquals(
            "restored entries match the saved game",
            saved.entries,
            state.entries.toList(),
        )
        assertEquals(
            "restored notes match the saved game",
            saved.notes,
            state.notes.toList(),
        )
        assertEquals(solution[placedIndex], state.entries[placedIndex])
        assertEquals(noteMask, state.notes[noteIndex])
        assertEquals(
            "restored selection matches the saved game",
            saved.selected,
            state.selected,
        )
        // The timer anchors to the restore instant, so elapsed can creep up by
        // the few wall-clock milliseconds this test runs before the assertion.
        assertTrue(
            "restored elapsed resumes from the saved 60s (was ${state.elapsedMs})",
            state.elapsedMs in 60_000L..65_000L,
        )
    }
}
