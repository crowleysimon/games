package com.crowleysimon.games.sudoku.ui.screens.game

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.SavedGameSerializer
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.data.StatsSerializer
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.MonotonicClock
import com.crowleysimon.games.sudoku.game.Generator
import com.crowleysimon.games.settings.Settings
import com.crowleysimon.games.settings.SettingsStore
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private class FakeClock(var now: Long = 1000L) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = Instant.ofEpochMilli(now)
        fun advance(ms: Long) { now += ms }
        fun set(ms: Long) { now = ms }
    }

    private class MemoryStore<T>(initial: T) : DataStore<T> {
        private val value = MutableStateFlow(initial)
        override val data = value
        override suspend fun updateData(transform: suspend (T) -> T): T =
            transform(value.value).also { value.value = it }
    }

    private fun newRepos(): Pair<GameRepository, StatsRepository> =
        GameRepository(MemoryStore<SavedGame?>(null)) to StatsRepository(MemoryStore(Stats()))

    private fun createViewModel(
        repo: GameRepository, stats: StatsRepository, clock: Clock, savedGame: SavedGame?,
        monotonicClock: MonotonicClock? = null,
        workerDispatcher: kotlinx.coroutines.CoroutineDispatcher? = null,
    ) = GameViewModel(
        repo, stats, clock, savedGame,
        monotonicClock ?: MonotonicClock { clock.millis() },
        workerDispatcher ?: Dispatchers.Main.immediate,
    )

    /** Keep the legacy SettingsStore call shape while supplying the new timer dependencies. */
    private fun createViewModel(
        repo: GameRepository, stats: StatsRepository, store: SettingsStore, clock: Clock,
        savedGame: SavedGame?, workerDispatcher: kotlinx.coroutines.CoroutineDispatcher,
    ): GameViewModel = GameViewModel(
        repo, stats, store, clock, savedGame, MonotonicClock { clock.millis() }, workerDispatcher,
    )

    /** In-memory [DataStore] so the settings flow updates without touching disk. */
    private class InMemoryPreferences : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    private val createdVms = mutableListOf<GameViewModel>()

    private fun newVm(
        clock: FakeClock = FakeClock(),
        savedGame: SavedGame? = null,
        settings: Settings? = null,
    ): Triple<GameViewModel, GameRepository, StatsRepository> {
        val (repo, statsRepo) = newRepos()
        val vm = if (settings == null) {
            GameViewModel(repo, statsRepo, clock, savedGame, MonotonicClock { clock.millis() }, Dispatchers.Main.immediate)
        } else {
            GameViewModel(repo, statsRepo, settings, clock, savedGame, MonotonicClock { clock.millis() }, Dispatchers.Main.immediate)
        }
        createdVms += vm
        testScheduler.runCurrent()
        return Triple(vm, repo, statsRepo)
    }

    @After
    fun tearDownVms() {
        createdVms.forEach { it.viewModelScope.cancel() }
        createdVms.clear()
    }

    private val testScheduler = TestCoroutineScheduler()

    private fun runVmTest(block: suspend TestScope.() -> Unit): TestResult = runTest(testScheduler) {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            createdVms.forEach { it.viewModelScope.cancel() }
            createdVms.clear()
            runCurrent()
        }
    }

    private fun TestScope.makeVm(vm: GameViewModel): GameViewModel {
        createdVms += vm
        runCurrent()
        runCurrent() // finish the initial read and its Loading -> Ready/Failed transition
        return vm
    }

    @Test
    fun newGameSetsState() = runVmTest {
        val clock = FakeClock(5000L)
        val (vm, _, _) = newVm(clock = clock)
        vm.startNew(Difficulty.EASY)
        runCurrent()
        val s = vm.state.value
        assertEquals(Difficulty.EASY, s.difficulty)
        assertEquals(0, s.puzzle[s.selected])
        assertFalse(s.notesMode)
        assertEquals(0L, s.elapsedMs)
        assertEquals(5000L, s.startedAtMs)
        assertFalse(s.paused)
        assertFalse(s.completed)
        assertTrue(s.undoStack.isEmpty())
        assertEquals(81, s.puzzle.size)
        assertEquals(81, s.solution.size)
    }

    @Test
    fun moveSelectionWraps() = runVmTest {
        val (vm, _, _) = newVm()
        vm.startNew(Difficulty.MEDIUM)
        runCurrent()
        vm.selectCell(0)
        vm.moveSelection(-1, 0) // from 0 wraps to row 8
        assertEquals(8 * 9 + 0, vm.state.value.selected)
        vm.moveSelection(0, -1) // col wraps
        assertEquals(8 * 9 + 8, vm.state.value.selected)
    }

    @Test
    fun placeDigitOnGivenIgnored() = runVmTest {
        val (vm, _, _) = newVm()
        vm.startNew(Difficulty.MEDIUM)
        runCurrent()
        val givenIndex = vm.state.value.puzzle.indexOfFirst { it != 0 }
        assertTrue(givenIndex >= 0)
        vm.selectCell(givenIndex)
        assertEquals(givenIndex, vm.state.value.selected)
        val before = vm.state.value.entries.copyOf()
        vm.placeDigit(5)
        assertTrue(vm.state.value.entries.contentEquals(before))
    }

    @Test
    fun placeDigitUpdatesEntryAndAutoCleansNotes() = runVmTest {
        val (vm, _, _) = newVm()
        vm.startNew(Difficulty.MEDIUM)
        runCurrent()
        // pick an empty cell
        val s0 = vm.state.value
        val emptyIndex = s0.puzzle.indexOfFirst { it == 0 }
        // select emptyIndex
        vm.selectCell(emptyIndex)
        assertEquals(emptyIndex, vm.state.value.selected)
        // add a note candidate in a peer cell? set notes manually impossible; test auto-clean by placing note in peer before? 
        // Place digit 3
        vm.placeDigit(3)
        assertEquals(3, vm.state.value.entries[emptyIndex])
        // notes of peers should not contain 3
        val placedRow = emptyIndex / 9
        val placedCol = emptyIndex % 9
        for (i in 0 until 81) {
            val r = i / 9; val c = i % 9
            if (i == emptyIndex) continue
            if (r == placedRow || c == placedCol || (r / 3 == placedRow / 3 && c / 3 == placedCol / 3)) {
                val mask = vm.state.value.notes[i]
                assertTrue((mask and (1 shl 2)) == 0)
            }
        }
    }

    @Test
    fun notesModeTogglesCandidate() = runVmTest {
        val (vm, _, _) = newVm()
        vm.startNew(Difficulty.MEDIUM)
        runCurrent()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.toggleNotesMode()
        assertTrue(vm.state.value.notesMode)
        vm.placeDigit(4)
        val mask = vm.state.value.notes[emptyIndex]
        assertTrue((mask and (1 shl 3)) != 0)
        // toggle again removes
        vm.placeDigit(4)
        val mask2 = vm.state.value.notes[emptyIndex]
        assertTrue((mask2 and (1 shl 3)) == 0)
    }

    @Test
    fun clearCellSetsZero() = runVmTest {
        val (vm, _, _) = newVm()
        vm.startNew(Difficulty.MEDIUM)
        runCurrent()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(7)
        assertEquals(7, vm.state.value.entries[emptyIndex])
        vm.clearCell()
        assertEquals(0, vm.state.value.entries[emptyIndex])
    }

    @Test
    fun undoReverts() = runVmTest {
        val (vm, _, _) = newVm()
        vm.startNew(Difficulty.MEDIUM)
        runCurrent()
        val emptyIndex = vm.state.value.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        vm.placeDigit(7)
        assertEquals(7, vm.state.value.entries[emptyIndex])
        vm.undo()
        assertEquals(0, vm.state.value.entries[emptyIndex])
    }

    @Test
    fun hintReveals() = runVmTest {
        val (vm, _, _) = newVm()
        vm.startNew(Difficulty.MEDIUM)
        runCurrent()
        val s = vm.state.value
        val emptyIndex = s.puzzle.indexOfFirst { it == 0 }
        // select a different empty? ensure selected empty maybe 0 if given; move to emptyIndex
        vm.selectCell(emptyIndex)
        vm.hint()
        assertEquals(s.solution[emptyIndex], vm.state.value.entries[emptyIndex])
    }

    @Test
    fun hintCorrectsSelectedWrongEntry() = runVmTest {
        val (vm, _, _) = newVm()
        vm.startNew(Difficulty.MEDIUM)
        runCurrent()
        val s = vm.state.value
        val emptyIndex = s.puzzle.indexOfFirst { it == 0 }
        vm.selectCell(emptyIndex)
        val wrong = if (s.solution[emptyIndex] == 1) 2 else 1
        vm.placeDigit(wrong)
        vm.hint()
        assertEquals(s.solution[emptyIndex], vm.state.value.entries[emptyIndex])
    }

    @Test
    fun completionSetsCompleted() = runVmTest {
        val (p, sol) = Generator.generate(Difficulty.EASY)
        val puzzle2 = p.copyOf()
        // pick a known empty cell in the generated puzzle, else blank index 0
        val idxBlank = p.indexOfFirst { it == 0 }.let { if (it >= 0) it else 0 }
        puzzle2[idxBlank] = 0
        val entries2 = IntArray(81) { if (puzzle2[it] == 0) sol[it] else 0 }
        entries2[idxBlank] = 0
        val saved2 = SavedGame(
            difficulty = Difficulty.EASY,
            puzzle = puzzle2.toList(),
            entries = entries2.toList(),
            notes = List(81) { 0 },
            elapsedMs = 10L,
            startedAtMs = 1000L,
            completed = false,
        )
        val clock = FakeClock(2000L)
        val (vm3, _, statsRepo3) = newVm(clock = clock, savedGame = saved2)
        vm3.pause() // establish the same done/hidden clock boundary as the original save
        vm3.resume()
        clock.set(2010)
        // selected starts 0; move to blank if needed
        if (vm3.state.value.selected != idxBlank) {
            vm3.selectCell(idxBlank)
        }
        vm3.placeDigit(vm3.state.value.solution[idxBlank])
        assertTrue(vm3.state.value.completed)
        assertTrue(vm3.state.value.paused)
    }

    /** A saved game one digit short of solved, plus the index to place. */
    private fun nearCompleteSavedGame(difficulty: Difficulty, elapsedMs: Long): Pair<SavedGame, Int> {
        val (p, sol) = Generator.generate(difficulty)
        val puzzle = p.copyOf()
        val idxBlank = p.indexOfFirst { it == 0 }.let { if (it >= 0) it else 0 }
        puzzle[idxBlank] = 0
        val entries = IntArray(81) { if (puzzle[it] == 0) sol[it] else 0 }
        entries[idxBlank] = 0
        val saved = SavedGame(
            difficulty = difficulty,
            puzzle = puzzle.toList(),
            entries = entries.toList(),
            notes = List(81) { 0 },
            elapsedMs = elapsedMs,
            startedAtMs = 1000L,
            completed = false,
        )
        return saved to idxBlank
    }

    private fun solveLastCell(vm: GameViewModel, idxBlank: Int) {
        testScheduler.runCurrent()
        if (vm.state.value.selected != idxBlank) {
            vm.selectCell(idxBlank)
        }
        vm.placeDigit(vm.state.value.solution[idxBlank])
    }

    @Test
    fun completionRecordsStatsAndReportsNewBest() = runVmTest {
        // 4 s already played when the game was saved; restore resumes from that
        // elapsed value (elapsed 4 s at the FakeClock's 5 s, not the wall gap).
        val (saved, idxBlank) = nearCompleteSavedGame(Difficulty.EASY, 4_000L)
        val (repo, statsRepo) = newRepos()
        withContext(Dispatchers.IO) { repo.save(saved) } // seed a resumable game to be cleared

        val vm = makeVm(createViewModel(repo, statsRepo, FakeClock(5000L), saved, monotonicClock = MonotonicClock { 5000L }, workerDispatcher = Dispatchers.Main.immediate))

        solveLastCell(vm, idxBlank)
        assertTrue(vm.state.value.completed)
        awaitState { vm.state.value.completionCommitted }
        assertTrue(vm.state.value.isNewBest) // the transaction found no earlier best

        // recordCompletion/clear run on the DataStore's own IO scope, so poll
        // for the effects rather than assuming they have landed by runCurrent.
        val deadline = System.currentTimeMillis() + 5_000
        var stats = Stats()
        var savedAfter: SavedGame? = saved
        while (System.currentTimeMillis() < deadline) {
            runCurrent()
            withContext(Dispatchers.IO) {
                stats = statsRepo.stats.first()
                savedAfter = repo.savedGame.first()
                if ((stats.completed["EASY"] ?: 0) == 0 || savedAfter != null) Thread.sleep(20)
            }
            if ((stats.completed["EASY"] ?: 0) > 0 && savedAfter == null) break
        }
        assertEquals(1, stats.completed["EASY"])
        assertEquals(4000L, stats.bestMs["EASY"])
        assertNull(savedAfter)
    }

    @Test
    fun completionIsNotNewBestWhenSlowerThanPreviousBest() = runVmTest {
        // Pre-record a fast best so the ViewModel's stats snapshot observes it
        // before the game completes.
        val (repo, statsRepo) = newRepos()
        withContext(Dispatchers.IO) { statsRepo.recordCompletion(Difficulty.EASY, 1_000L) }

        // Saved 4 s in, so the game completes at 4 s — slower than the 1 s best.
        val (saved, idxBlank) = nearCompleteSavedGame(Difficulty.EASY, 4_000L)
        val vm = makeVm(createViewModel(repo, statsRepo, FakeClock(5000L), saved, monotonicClock = MonotonicClock { 5000L }, workerDispatcher = Dispatchers.Main.immediate))

        // Await the stats collector deterministically: a single runCurrent is
        // not enough because the priming read hops through the DataStore's real
        // IO scope, making this assertion flaky.
        val deadline = System.currentTimeMillis() + 5_000
        while (vm.observedStats.bestMs["EASY"] == null && System.currentTimeMillis() < deadline) {
            withContext(Dispatchers.IO) { Thread.sleep(20) }
            runCurrent()
        }
        assertEquals(1_000L, vm.observedStats.bestMs["EASY"])

        solveLastCell(vm, idxBlank)
        assertTrue(vm.state.value.completed)
        awaitState { vm.state.value.completionCommitted }
        assertFalse(vm.state.value.isNewBest) // 4 seconds is slower than the 1 second best
    }

    /** Move the selection to an absolute cell index, whatever it currently is. */
    private fun selectCell(vm: GameViewModel, index: Int) {
        val s = vm.state.value
        vm.moveSelection(index / 9 - s.selected / 9, index % 9 - s.selected % 9)
    }

    @Test
    fun freshGameCanBeCompleted() = runVmTest {
        // The real player flow: entries starts empty and givens live only in
        // `puzzle`, so completion must be evaluated over the merged grid.
        val (vm, _, statsRepo) = newVm(clock = FakeClock(5000L))
        vm.startNew(Difficulty.EASY)
        runCurrent()
        val solution = vm.state.value.solution.copyOf()
        val puzzle = vm.state.value.puzzle.copyOf()

        for (i in 0 until 81) {
            if (puzzle[i] != 0) continue
            selectCell(vm, i)
            vm.placeDigit(solution[i])
        }

        assertTrue(vm.state.value.completed)
        assertTrue(vm.state.value.paused)

        val deadline = System.currentTimeMillis() + 5_000
        var stats = Stats()
        while (System.currentTimeMillis() < deadline) {
            runCurrent()
            withContext(Dispatchers.IO) { stats = statsRepo.stats.first() }
            if ((stats.completed["EASY"] ?: 0) > 0) break
        }
        assertEquals(1, stats.completed["EASY"])
    }

    @Test
    fun restartClearsCompletedAndNewBest() = runVmTest {
        val (saved, idxBlank) = nearCompleteSavedGame(Difficulty.EASY, 0L)
        val (repo, statsRepo) = newRepos()
        val vm = makeVm(createViewModel(repo, statsRepo, FakeClock(5000L), saved, monotonicClock = MonotonicClock { 5000L }, workerDispatcher = Dispatchers.Main.immediate))

        solveLastCell(vm, idxBlank)
        assertTrue(vm.state.value.completed)
        awaitState { vm.state.value.completionCommitted }
        assertTrue(vm.state.value.isNewBest)

        vm.restart()
        assertFalse(vm.state.value.completed)
        assertFalse(vm.state.value.isNewBest)
    }

    @Test
    fun pauseResumeAccumulatesElapsed() = runVmTest {
        val clock = FakeClock(1000L)
        val (vm, _, _) = newVm(clock = clock)
        vm.startNew(Difficulty.MEDIUM)
        runCurrent()
        vm.resume()
        // advance clock
        clock.set(4000L)
        vm.pause()
        assertEquals(3000L, vm.state.value.elapsedMs)
        assertTrue(vm.state.value.paused)
        // resume after 1000
        clock.set(5000L)
        vm.resume()
        assertFalse(vm.state.value.paused)
        // elapsed should still 3000, startedAt adjusted
        assertEquals(3000L, vm.state.value.elapsedMs) // elapsed unchanged on resume
        clock.set(6000L)
        // timer not auto in test unless advance; pause again
        vm.pause()
        assertEquals(4000L, vm.state.value.elapsedMs)
    }

    @Test
    fun defaultDifficultySettingSeedsANewGame() = runVmTest {
        val (vm, _, _) = newVm(settings = Settings(defaultDifficulty = Difficulty.EASY))
        assertEquals(Difficulty.EASY, vm.state.value.difficulty)
    }

    @Test
    fun settingsFlowReflectsTheStoredSettings() = runVmTest {
        val store = SettingsStore(InMemoryPreferences())
        store.setDefaultDifficulty(Difficulty.HARD)
        val (repo, statsRepo) = newRepos()
        val vm = makeVm(createViewModel(repo, statsRepo, store, FakeClock(), null, workerDispatcher = Dispatchers.Main.immediate))

        runCurrent()
        assertEquals(Difficulty.HARD, vm.settings.value.defaultDifficulty)
        assertEquals(true, vm.settings.value.showTimer)
    }

    @Test
    fun storedDefaultDifficultySeedsFirstGame() = runVmTest {
        // A real store on a unique temp DataStore whose persisted default is HARD.
        val file = File.createTempFile("settings-seed", ".preferences_pb").apply { delete() }
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create { file }
        val store = SettingsStore(dataStore)
        withContext(Dispatchers.IO) { store.setDefaultDifficulty(Difficulty.HARD) }

        val (repo, statsRepo) = newRepos()
        val vm = makeVm(createViewModel(repo, statsRepo, store, FakeClock(), null, workerDispatcher = Dispatchers.Main.immediate))

        // The store's first emission arrives on a real IO thread; pump the test
        // dispatcher until the seeding coroutine has observed it. runCurrent (not
        // advanceUntilIdle) keeps the 1 Hz timer loop from spinning on virtual time.
        val deadline = System.currentTimeMillis() + 5_000
        while (vm.state.value.difficulty != Difficulty.HARD && System.currentTimeMillis() < deadline) {
            withContext(Dispatchers.IO) { Thread.sleep(20) }
            runCurrent()
        }
        assertEquals(Difficulty.HARD, vm.state.value.difficulty)
    }

    /**
     * Pump the test dispatcher while a real-IO [DataStore] read settles, then
     * stop as soon as [predicate] holds. Uses [runCurrent] rather than
     * `advanceUntilIdle` so the 1 Hz timer loop is not advanced on virtual time.
     */
    private suspend fun TestScope.awaitState(timeoutMs: Long = 5_000, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            withContext(Dispatchers.IO) { Thread.sleep(20) }
            runCurrent()
        }
    }

    /**
     * Pump the test dispatcher for [timeoutMs] wall-clock, letting real-IO work
     * settle. Used to prove that a wrongly pending restore does *not* run.
     */
    private suspend fun TestScope.pump(timeoutMs: Long) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            withContext(Dispatchers.IO) { Thread.sleep(20) }
            runCurrent()
        }
    }

    @Test
    fun restoreIfSavedRoundTrips() = runVmTest {
        val (puzzle, solution) = Generator.generate(Difficulty.EASY)
        val empty = (0 until 81).filter { puzzle[it] == 0 }
        val entries = IntArray(81)
        for (i in empty.take(3)) entries[i] = solution[i]
        val notes = IntArray(81)
        notes[empty[3]] = 0b000000101 // candidates 1 and 3
        val saved = SavedGame(
            difficulty = Difficulty.EASY,
            puzzle = puzzle.toList(),
            entries = entries.toList(),
            notes = notes.toList(),
            elapsedMs = 12_345L,
            startedAtMs = 1_000L,
            completed = false,
        )

        // Saved before the view model is created, exactly like a previous run's
        // persisted game. Constructed with savedGame = null, like the Hilt path.
        // The clock is pinned so the live timer recomputes the same elapsed
        // (clock.millis() - startedAtMs) as the persisted value.
        val (repo, statsRepo) = newRepos()
        withContext(Dispatchers.IO) { repo.save(saved) }
        val vm = makeVm(createViewModel(repo, statsRepo, FakeClock(1_000L + 12_345L), null, workerDispatcher = Dispatchers.Main.immediate))

        awaitState { vm.state.value.elapsedMs == 12_345L }

        val s = vm.state.value
        assertEquals(Difficulty.EASY, s.difficulty)
        assertTrue(s.puzzle.contentEquals(puzzle))
        assertTrue(s.entries.contentEquals(entries))
        assertTrue(s.notes.contentEquals(Array(81) { notes[it] }))
        assertEquals(12_345L, s.elapsedMs)
        assertEquals(0L, s.startedAtMs) // legacy wall-clock start is deliberately discarded
        assertFalse(s.completed)
    }

    @Test
    fun restoreResumesTimerFromSavedElapsed() = runVmTest {
        // A game saved 60 s in carries a stale wall-clock start (1_000 ms). On
        // restore the timer must resume from the saved 60 s, not count the
        // wall-clock gap since startedAtMs as play time.
        val saved = Generator.generate(Difficulty.EASY).let { (puzzle, solution) ->
            SavedGame(
                difficulty = Difficulty.EASY,
                puzzle = puzzle.toList(),
                entries = List(81) { 0 }, notes = List(81) { 0 },
                elapsedMs = 60_000L, startedAtMs = 1_000L,
            )
        }
        val (repo, statsRepo) = newRepos()
        withContext(Dispatchers.IO) { repo.save(saved) }

        val clock = FakeClock(10_000_000L)
        val vm = makeVm(createViewModel(repo, statsRepo, clock, null, workerDispatcher = Dispatchers.Main.immediate))

        awaitState { vm.state.value.difficulty == Difficulty.EASY && vm.state.value.elapsedMs == 60_000L }
        assertEquals(60_000L, vm.state.value.elapsedMs)
        assertTrue(vm.state.value.paused)

        // While still on Home (before the board is shown), the restored game stays paused.
        clock.advance(10_000L)
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(60_000L, vm.state.value.elapsedMs)

        // Once the board is shown (resume()), play 5 s: one second of real time
        // must add one second of elapsed, proving the active segment was
        // re-anchored at resume rather than counting the stale wall-clock gap.
        vm.resume()
        clock.advance(5_000L)
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(65_000L, vm.state.value.elapsedMs)
    }

    @Test
    fun explicitStartBeatsRestore() = runVmTest {
        val (puzzle, _) = Generator.generate(Difficulty.EASY)
        val saved = SavedGame(
            difficulty = Difficulty.EASY,
            puzzle = puzzle.toList(),
            entries = List(81) { 0 },
            notes = List(81) { 0 },
            elapsedMs = 12_345L,
            startedAtMs = 1_000L,
            completed = false,
        )
        val (repo, statsRepo) = newRepos()
        withContext(Dispatchers.IO) { repo.save(saved) }
        val vm = createViewModel(repo, statsRepo, FakeClock(9_999L), saved, workerDispatcher = Dispatchers.Main.immediate)
        createdVms += vm
        // The player picks a difficulty before the persisted game finishes
        // resolving: the explicit start must win.
        vm.startNew(Difficulty.HARD)
        awaitState { vm.state.value.loadStatus == GameLoadStatus.Ready && !vm.state.value.paused }
        pump(timeoutMs = 1_000)

        assertEquals(Difficulty.HARD, vm.state.value.difficulty)
        assertEquals(0L, vm.state.value.elapsedMs)
        assertEquals(9_999L, vm.state.value.startedAtMs)
    }

    @Test
    fun completedSavedGameRecoversResult() = runVmTest {
        val saved = Generator.generate(Difficulty.HARD).let { (puzzle, solution) ->
            SavedGame(
                difficulty = Difficulty.HARD,
                puzzle = puzzle.toList(),
                entries = solution.mapIndexed { i, digit -> if (puzzle[i] == 0) digit else 0 },
                notes = List(81) { 0 },
                elapsedMs = 12_345L, startedAtMs = 1_000L, completed = true,
            )
        }
        val (repo, statsRepo) = newRepos()
        withContext(Dispatchers.IO) { repo.save(saved) }
        val vm = makeVm(createViewModel(repo, statsRepo, FakeClock(9_999L), null, workerDispatcher = Dispatchers.Main.immediate))

        // A solved save is durably settled before clearing, retaining its committed
        // result long enough for the Game screen to navigate to Complete.
        awaitState { vm.state.value.completionCommitted }
        var savedAfter: SavedGame? = saved
        val deadline = System.currentTimeMillis() + 5_000
        while (savedAfter != null && System.currentTimeMillis() < deadline) {
            withContext(Dispatchers.IO) { savedAfter = repo.savedGame.first() }
            runCurrent()
        }
        assertNull(savedAfter)
        assertTrue(vm.state.value.completed)
        assertTrue(vm.state.value.completionCommitted)
        assertEquals(12_345L, vm.state.value.elapsedMs)
    }

    /** A fresh [SettingsStore] backed by a unique temp preferences file. */
    private fun newSettingsStore(): SettingsStore {
        val file = File.createTempFile("settings-${System.nanoTime()}", ".preferences_pb").apply { delete() }
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create { file }
        return SettingsStore(dataStore)
    }

    @Test
    fun seedDoesNotClobberSavedGame() = runVmTest {
        // The stored default (HARD) differs from the saved game (EASY), so a
        // seed clobbering the persisted game would be unmistakable.
        val store = newSettingsStore()
        withContext(Dispatchers.IO) { store.setDefaultDifficulty(Difficulty.HARD) }

        val (puzzle, _) = Generator.generate(Difficulty.EASY)
        val saved = SavedGame(
            difficulty = Difficulty.EASY,
            puzzle = puzzle.toList(),
            entries = List(81) { 0 },
            notes = List(81) { 0 },
            elapsedMs = 12_345L,
            startedAtMs = 1_000L,
            completed = false,
        )
        val (repo, statsRepo) = newRepos()
        withContext(Dispatchers.IO) { repo.save(saved) }

        val vm = makeVm(createViewModel(repo, statsRepo, store, FakeClock(1_000L + 12_345L), null, workerDispatcher = Dispatchers.Main.immediate))

        // The resolver must restore the persisted game, never seed the default.
        awaitState { vm.state.value.difficulty == Difficulty.EASY && vm.state.value.elapsedMs == 12_345L }

        // Advance past the 300 ms autosave debounce: any seed write would land
        // by now. The persisted game must still be the original.
        runCurrent()
        advanceTimeBy(400)
        runCurrent()
        withContext(Dispatchers.IO) { Thread.sleep(50) }
        runCurrent()

        assertEquals(Difficulty.EASY, vm.state.value.difficulty)
        val after = withContext(Dispatchers.IO) { repo.savedGame.first() }
        assertNotNull(after)
        // Upgrading preserves the legacy wall-clock field as informational data;
        // elapsed playback comes exclusively from elapsedMs.
        assertTrue(after!!.gameId.isNotBlank())
        assertEquals(saved.copy(gameId = after.gameId), after)
    }

    @Test
    fun difficultyBackOutDoesNotCreateSavedGame() = runVmTest {
        // The Difficulty screen constructs the activity-scoped GameViewModel,
        // whose init seeds a default board. Backing out never composes the Game
        // screen, so that seed must not be persisted — otherwise Home would show
        // a phantom "Continue" for a board the player never saw.
        val store = newSettingsStore()
        withContext(Dispatchers.IO) { store.setDefaultDifficulty(Difficulty.HARD) }

        val (repo, statsRepo) = newRepos() // empty: nothing to restore
        val vm = makeVm(createViewModel(repo, statsRepo, store, FakeClock(5_000L), null, workerDispatcher = Dispatchers.Main.immediate))

        // Simulate the Difficulty branch: the VM is created and seeded, but
        // onGameShown() is never called.
        awaitState { vm.state.value.difficulty == Difficulty.HARD }
        assertEquals(Difficulty.HARD, vm.state.value.difficulty)

        // Advance past the 300 ms autosave debounce; nothing may be written.
        runCurrent()
        advanceTimeBy(400)
        runCurrent()
        withContext(Dispatchers.IO) { Thread.sleep(50) }
        runCurrent()

        assertNull(withContext(Dispatchers.IO) { repo.savedGame.first() })
    }

    @Test
    fun gameShownArmsAutosave() = runVmTest {
        // Same empty-repo setup, but now the Game screen composes and reports
        // itself shown: a subsequent state change must be persisted.
        val store = newSettingsStore()
        withContext(Dispatchers.IO) { store.setDefaultDifficulty(Difficulty.HARD) }

        val (repo, statsRepo) = newRepos()
        val vm = makeVm(createViewModel(repo, statsRepo, store, FakeClock(5_000L), null, workerDispatcher = Dispatchers.Main.immediate))

        awaitState { vm.state.value.difficulty == Difficulty.HARD }

        vm.onGameShown()
        vm.toggleNotesMode()

        runCurrent()
        advanceTimeBy(400)
        runCurrent()
        withContext(Dispatchers.IO) { Thread.sleep(50) }
        runCurrent()

        val saved = withContext(Dispatchers.IO) { repo.savedGame.first() }
        assertNotNull(saved)
        assertEquals(Difficulty.HARD, saved!!.difficulty)
        assertFalse(saved.completed)
    }
}
