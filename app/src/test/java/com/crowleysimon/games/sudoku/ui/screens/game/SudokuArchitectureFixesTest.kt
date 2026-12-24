package com.crowleysimon.games.sudoku.ui.screens.game

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.SavedGameSerializer
import com.crowleysimon.games.sudoku.data.SavedGameValidator
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.data.StatsSerializer
import com.crowleysimon.games.sudoku.data.UndoDelta
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.Generator
import com.crowleysimon.games.sudoku.game.MonotonicClock
import com.crowleysimon.games.sudoku.game.SudokuRules
import com.crowleysimon.games.sudoku.game.Solver
import com.crowleysimon.games.settings.SettingsStore
import java.io.File
import java.time.Clock
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SudokuArchitectureFixesTest {
    private class MemoryStore<T>(initial: T) : DataStore<T> {
        private val value = kotlinx.coroutines.flow.MutableStateFlow(initial)
        override val data = value
        override suspend fun updateData(transform: suspend (T) -> T): T = transform(value.value).also { value.value = it }
    }

    private val scheduler = kotlinx.coroutines.test.TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    private val viewModels = mutableListOf<GameViewModel>()
    private lateinit var generated: Pair<IntArray, IntArray>

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        generated = Generator.generate(Difficulty.EASY, Random(19))
    }

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        viewModels.clear()
    }

    private fun runVmTest(body: suspend TestScope.() -> Unit): TestResult = runTest(scheduler) {
        try { body() } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
            viewModels.clear()
            runCurrent()
        }
    }

    private fun repos(): Pair<GameRepository, StatsRepository> =
        GameRepository(MemoryStore<SavedGame?>(null)) to StatsRepository(MemoryStore(Stats()))

    private fun TestScope.vm(
        repo: GameRepository, stats: StatsRepository, saved: SavedGame? = null,
        now: MonotonicClock = MonotonicClock { 1000 },
        wallClock: Clock = Clock.systemUTC(),
        engine: (Difficulty, Solver.WorkBudget) -> Pair<IntArray, IntArray> = { _, _ ->
            generated.first.copyOf() to generated.second.copyOf()
        },
        workerDispatcher: kotlinx.coroutines.CoroutineDispatcher = dispatcher,
        exposeGame: Boolean = false,
    ): GameViewModel = GameViewModel(
        repo, stats, wallClock, saved, monotonicClock = now,
        workerDispatcher = workerDispatcher, engine = engine,
    ).also { viewModel ->
        viewModels.add(viewModel)
        if (exposeGame) viewModel.onGameShown()
    }

    /** Allow real workers to run while draining Main without advancing virtual deadlines. */
    private fun TestScope.awaitCondition(description: () -> String, condition: () -> Boolean) {
        try {
            runBlocking {
                withTimeout(10_000) {
                    while (!condition()) {
                        runCurrent()
                        yield()
                    }
                }
            }
        } catch (timeout: kotlinx.coroutines.TimeoutCancellationException) {
            throw AssertionError("Timed out: ${description()}", timeout)
        }
        runCurrent()
        check(condition()) { "Main dispatch did not settle: ${description()}" }
    }

    private fun TestScope.saveFor(repo: GameRepository, completed: Boolean = false): SavedGame =
        SavedGame(
            difficulty = Difficulty.HARD, puzzle = generated.first.toList(),
            entries = if (completed) generated.second.mapIndexed { i, d -> if (generated.first[i] == 0) d else 0 } else List(81) { 0 },
            notes = List(81) { 0 }, selected = generated.first.indexOfFirst { it == 0 },
            gameId = "stable-game", completed = completed,
        ).also { kotlinx.coroutines.runBlocking { repo.save(it) } }

    @Test
    fun h1M3_loadingGatesInputAndWorkerGenerationIsOffMain() = runVmTest {
        val (repo, stats) = repos()
        val worker = CompletableDeferred<String>()
        val vm = GameViewModel(repo, stats, Clock.systemUTC(), monotonicClock = MonotonicClock { 1000 },
            workerDispatcher = Dispatchers.Default,
            engine = { _, _ ->
                worker.complete(Thread.currentThread().name)
                generated.first.copyOf() to generated.second.copyOf()
            }).also(viewModels::add)
        assertEquals(GameLoadStatus.Loading, vm.state.value.loadStatus)
        vm.selectCell(80)
        vm.placeDigit(1)
        assertEquals(0, vm.state.value.selected)
        runCurrent()
        awaitCondition({ "off-Main generation" }) { worker.isCompleted && vm.state.value.loadStatus == GameLoadStatus.Ready }
        assertFalse(worker.getCompleted().startsWith("TestMain"))
        assertTrue(repo.hasSavedGame.first() == false) // an unseen board is not a phantom save
    }

    private fun conflicts(s: GameState): Set<Int> = SudokuRules.conflicts(IntArray(81) {
        if (s.puzzle[it] != 0) s.puzzle[it] else s.entries[it]
    })

    @Test
    fun m2_wrongAndConflictingPlayerGuessesPersistReloadAndRemainCompletable() = runVmTest {
        val (repo, stats) = repos()
        val vm = vm(repo, stats)
        vm.startNew(Difficulty.EASY)
        runCurrent()
        val row = vm.state.value.puzzle.indices.groupBy { it / 9 }.values.first { cells ->
            cells.count { vm.state.value.puzzle[it] == 0 } >= 2
        }
        val first = row.first { vm.state.value.puzzle[it] == 0 }
        val second = row.first { it != first && vm.state.value.puzzle[it] == 0 }
        val digit = (1..9).first { it != vm.state.value.solution[first] && it != vm.state.value.solution[second] }
        vm.selectCell(first)
        vm.placeDigit(digit)
        vm.selectCell(second)
        vm.placeDigit(digit)
        assertTrue(conflicts(vm.state.value).containsAll(setOf(first, second)))
        assertFalse(vm.state.value.completed)
        vm.pause()
        runCurrent()
        val saved = repo.savedGame.first()!!
        val originalGivens = saved.puzzle.toIntArray()
        assertEquals(digit, saved.entries[first])
        assertEquals(digit, saved.entries[second])
        assertFalse(saved.completed)

        val restored = vm(repo, stats, saved)
        runCurrent()
        assertEquals(GameLoadStatus.Ready, restored.state.value.loadStatus)
        assertFalse(restored.state.value.recoveredInvalidSave)
        assertTrue(conflicts(restored.state.value).containsAll(setOf(first, second)))
        assertArrayEquals(originalGivens, restored.state.value.puzzle)
        assertArrayEquals(saved.entries.toIntArray(), restored.state.value.entries)
        assertArrayEquals(saved.entries.toIntArray(), repo.savedGame.first()!!.entries.toIntArray())
        assertTrue(repo.hasSavedGame.first())

        for (index in 0 until 81) {
            if (restored.state.value.puzzle[index] != 0) continue
            restored.selectCell(index)
            restored.placeDigit(restored.state.value.solution[index])
        }
        runCurrent()
        assertTrue(restored.state.value.completed)
        assertTrue(restored.state.value.completionCommitted)
        assertEquals(1, stats.stats.first().completed[Difficulty.EASY.name])
        assertEquals(null, repo.savedGame.first())
    }

    @Test
    fun m2_oneEmptyCellWithAConflictingGuessIsNotCompletion() = runVmTest {
        val (repo, stats) = repos()
        val almostSolved = saveFor(repo, completed = true)
        val empty = generated.first.indexOfFirst { it == 0 }
        val given = (0 until 81).first { it / 9 == empty / 9 && generated.first[it] != 0 }
        val wrongCell = (0 until 81).first { it != empty && it / 9 == given / 9 && generated.first[it] == 0 }
        val entries = almostSolved.entries.toMutableList()
        entries[empty] = 0
        entries[wrongCell] = generated.first[given]
        val unfinished = almostSolved.copy(entries = entries, completed = false)
        repo.save(unfinished)
        val vm = vm(repo, stats, unfinished)
        runCurrent()
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
        assertFalse(vm.state.value.completed)
        assertTrue(given in conflicts(vm.state.value) && wrongCell in conflicts(vm.state.value))
        assertFalse(repo.savedGame.first()!!.completed)
        assertEquals(0, stats.stats.first().completed.values.sum())
    }

    @Test
    fun m2_wrongCompletionAndInvalidGivensNeverInstallAFallbackBoard() = runVmTest {
        val (first, second) = generated.first.indices.groupBy { it / 9 }.values.first { cells ->
            cells.count { generated.first[it] == 0 } >= 2
        }.filter { generated.first[it] == 0 }
        val duplicatedGivens = saveFor(repos().first).let {
            it.copy(puzzle = it.puzzle.toMutableList().also { puzzle ->
                puzzle[first] = generated.second[first]
                puzzle[second] = generated.second[first]
            })
        }
        val wrongGiven = saveFor(repos().first).let { saved ->
            val index = generated.first.indices.first { cell ->
                generated.first[cell] == 0 && (1..9).any { candidate ->
                    candidate != generated.second[cell] && SudokuRules.isValid(generated.first, cell, candidate)
                }
            }
            saved.copy(puzzle = generated.first.toMutableList().also { puzzle ->
                puzzle[index] = (1..9).first { candidate ->
                    candidate != generated.second[index] && SudokuRules.isValid(generated.first, index, candidate)
                }
            })
        }
        val invalid = listOf(
            Triple(saveFor(repos().first, completed = true).copy(
                entries = generated.second.mapIndexed { index, digit ->
                    if (generated.first[index] == 0) {
                        if (index == first) (digit % 9) + 1 else digit
                    } else 0
                },
            ), true, "wrong completion"),
            Triple(duplicatedGivens, false, "conflicting immutable givens"),
            Triple(wrongGiven, true, "given which conflicts with the unique solution"),
        )
        invalid.forEachIndexed { index, (saved, expectedShapeValid, description) ->
            val (repo, stats) = repos()
            val vm = vm(repo, stats, saved)
            runCurrent()
            assertEquals("fixture $index ($description): shape validity",
                expectedShapeValid, SavedGameValidator.isShapeValid(saved))
            assertEquals("fixture $index must not install a fallback", GameLoadStatus.GenerationFailed,
                vm.state.value.loadStatus)
            assertTrue(vm.state.value.recoveredInvalidSave)
            assertEquals(0, vm.state.value.puzzle.count { it != 0 })
            assertEquals(null, repo.savedGame.first())
            assertEquals(0, stats.stats.first().completed.values.sum())
        }
    }

    @Test
    fun h1_explicitStartDuringInitialSettingsReadKeepsUserDifficulty() = runVmTest {
        val (repo, stats) = repos()
        val settingsRequested = CompletableDeferred<Unit>()
        val releaseSettings = CompletableDeferred<Unit>()
        val preferences = object : DataStore<Preferences> {
            override val data = flow {
                settingsRequested.complete(Unit)
                releaseSettings.await()
                emit(emptyPreferences())
            }
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                error("not used")
        }
        val starts = mutableListOf<Difficulty>()
        val vm = GameViewModel(
            repo, stats, SettingsStore(preferences), Clock.systemUTC(),
            monotonicClock = MonotonicClock { 1000 }, workerDispatcher = dispatcher,
            engine = { difficulty, _ ->
                starts += difficulty
                generated.first.copyOf() to generated.second.copyOf()
            },
        ).also(viewModels::add)

        runCurrent()
        assertTrue(settingsRequested.isCompleted)
        vm.startNew(Difficulty.EASY)
        runCurrent()
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
        assertEquals(Difficulty.EASY, vm.state.value.difficulty)

        releaseSettings.complete(Unit)
        runCurrent()
        assertEquals(listOf(Difficulty.EASY), starts)
        assertEquals(Difficulty.EASY, vm.state.value.difficulty)
        advanceTimeBy(301)
        runCurrent()
        assertEquals(Difficulty.EASY, repo.savedGame.first()?.difficulty)
    }

    @Test
    fun h1_supersededGenerationCannotInstallAndTimeoutHasExplicitState() = runVmTest {
        val (repo, stats) = repos()
        val first = CompletableDeferred<Unit>()
        val calls = AtomicInteger()
        val vm = vm(repo, stats, saved = saveFor(repo), workerDispatcher = Dispatchers.Default, engine = { _, budget ->
            val call = calls.incrementAndGet()
            if (call == 1) {
                try {
                    while (!first.isCompleted) budget.ensureActive()
                } finally {
                    first.complete(Unit)
                }
            }
            if (call == 2) throw Solver.BudgetExceeded()
            generated.first.copyOf() to generated.second.copyOf()
        })
        vm.startNew(Difficulty.HARD)
        awaitCondition({ "superseded worker start calls=${calls.get()} status=${vm.state.value.loadStatus}" }) { calls.get() > 0 }
        vm.startNew(Difficulty.EASY)
        awaitCondition({ "budget failure calls=${calls.get()} status=${vm.state.value.loadStatus}" }) { vm.state.value.loadStatus == GameLoadStatus.GenerationFailed }
        assertEquals(0, vm.state.value.puzzle.count { it != 0 })
        vm.retryGeneration()
        awaitCondition({ "retry calls=${calls.get()} status=${vm.state.value.loadStatus}" }) { vm.state.value.loadStatus == GameLoadStatus.Ready }
        assertArrayEquals(generated.first, vm.state.value.puzzle)
        assertEquals(3, calls.get())
    }

    @Test
    fun m2_invalidSaveIsQuarantinedWithoutPlayback() = runVmTest {
        val (repo, stats) = repos()
        val invalid = saveFor(repo).copy(
            puzzle = generated.first.toMutableList().also { it[0] = 9; it[1] = 9 },
            entries = List(80) { 0 }, notes = List(81) { 0x200 }, elapsedMs = -1,
        )
        val vm = vm(repo, stats, invalid)
        runCurrent()
        assertEquals(GameLoadStatus.GenerationFailed, vm.state.value.loadStatus)
        assertTrue(vm.state.value.recoveredInvalidSave)
        assertEquals(null, repo.savedGame.first())
        vm.retryGeneration()
        runCurrent()
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
    }

    @Test
    fun m5_ledgerIsIdempotentAndReturnsActualPriorBest() = runVmTest {
        val (_, stats) = repos()
        stats.recordCompletion("older", Difficulty.HARD, 1_000)
        val first = stats.recordCompletion("same", Difficulty.HARD, 2_000)
        val replay = stats.recordCompletion("same", Difficulty.HARD, 2_000)
        assertFalse(first.isNewBest)
        assertFalse(replay.isNewBest)
        assertTrue(replay.alreadyRecorded)
        assertEquals(2, stats.stats.first().completed[Difficulty.HARD.name])
        assertEquals(setOf("older", "same"), stats.stats.first().completedGameIds)
    }

    @Test
    fun m4M5_completedSaveRecoversExactlyOnceAndClears() = runVmTest {
        val (repo, stats) = repos()
        val saved = saveFor(repo, completed = true)
        val recovered = vm(repo, stats, saved)
        repeat(4) { advanceTimeBy(400); runCurrent() }
        assertEquals(1, stats.stats.first().completed[Difficulty.HARD.name])
        assertEquals(null, repo.savedGame.first())
        assertTrue("solved save stays visible until its committed result navigates", recovered.state.value.completed)
        assertTrue(recovered.state.value.completionCommitted)
        assertEquals(GameLoadStatus.Ready, vm(repo, stats).also { runCurrent() }.state.value.loadStatus)
        vm(repo, stats, saved)
        repeat(4) { advanceTimeBy(400); runCurrent() }
        assertEquals(1, stats.stats.first().completed[Difficulty.HARD.name])
    }

    @Test
    fun l8_directMillisecondsSurvivePauseOffBoardRestoreAndExplicitReset() = runVmTest {
        val (repo, stats) = repos()
        var now = 10_000L
        val vm = vm(repo, stats, saveFor(repo).copy(elapsedMs = 511_111L),
            now = MonotonicClock { now }, exposeGame = true)
        runCurrent()
        assertEquals(511_111L, vm.state.value.elapsedMs)
        now += 600
        advanceTimeBy(1001); runCurrent()
        assertEquals(511_711L, vm.state.value.elapsedMs)
        vm.pause()
        assertEquals(511_711L, vm.state.value.elapsedMs)
        now += 90_000
        vm.resume()
        runCurrent()
        assertEquals("off-board time is excluded", 511_711L, vm.state.value.elapsedMs)
        now += 600
        advanceTimeBy(1001); runCurrent()
        assertEquals("600 ms active + pause + 600 ms active", 512_311L, vm.state.value.elapsedMs)
        vm.pause()
        runCurrent()
        val persisted = repo.savedGame.first()!!
        assertEquals(512_311L, persisted.elapsedMs)

        val restored = vm(repo, stats, persisted, now = MonotonicClock { now }, exposeGame = true)
        runCurrent()
        assertEquals("restore replaces the clock anchor, never double-counts the saved base", 512_311L,
            restored.state.value.elapsedMs)
        now += 888
        advanceTimeBy(1001); runCurrent()
        assertEquals(513_199L, restored.state.value.elapsedMs)
        restored.startNew(Difficulty.EASY)
        runCurrent()
        assertEquals(0L, restored.state.value.elapsedMs)
        now = 777
        advanceTimeBy(1001); runCurrent()
        assertEquals("explicit new game resets the segment anchor", 0L, restored.state.value.elapsedMs)
        now += 600
        advanceTimeBy(1001); runCurrent()
        assertEquals(600L, restored.state.value.elapsedMs)
    }

    @Test
    fun l8_lowMonotonicValueKeepsObservedResidualAndContinuesUplift() = runVmTest {
        val (repo, stats) = repos()
        var now = 1_000L
        val vm = vm(repo, stats, now = MonotonicClock { now }, exposeGame = true)
        vm.startNew(Difficulty.EASY)
        runCurrent()
        now = 1_699
        advanceTimeBy(1001); runCurrent()
        assertEquals("coarse observations retain sub-second residuals", 699L, vm.state.value.elapsedMs)
        now = 10 // A source reset can be much lower than this segment's wall-clock-sized delta.
        advanceTimeBy(1001); runCurrent()
        assertEquals(699L, vm.state.value.elapsedMs)
        now = 610
        advanceTimeBy(1001); runCurrent()
        assertEquals("the next positive delta adds from the residual, not a truncated observation", 1_299L,
            vm.state.value.elapsedMs)
    }

    @Test
    fun l8_elapsedLongPersistenceIsIndependentOfClientTimeZone() = runVmTest {
        val (repo, stats) = repos()
        val clientZone = java.time.ZoneId.of("Australia/Brisbane")
        val wallClock = Clock.fixed(java.time.Instant.EPOCH, clientZone)
        var now = 8_000L
        val vm = vm(repo, stats, now = MonotonicClock { now }, wallClock = wallClock, exposeGame = true)
        vm.startNew(Difficulty.EASY)
        runCurrent()
        now += 1_999
        vm.pause()
        runCurrent()
        val saved = repo.savedGame.first()!!
        assertEquals(1_999L, saved.elapsedMs)
        assertEquals(clientZone, wallClock.zone)
        val restored = vm(repo, stats, saved, now = MonotonicClock { now }, wallClock = wallClock, exposeGame = true)
        runCurrent()
        assertEquals(1_999L, restored.state.value.elapsedMs)
    }

    @Test
    fun l9_onlyActualChangesAreRecordedAndHistoryRoundTrips() = runVmTest {
        val (repo, stats) = repos()
        val vm = vm(repo, stats)
        vm.startNew(Difficulty.EASY); runCurrent()
        vm.clearCell()
        assertEquals(0, vm.state.value.undoStack.size)
        val index = vm.state.value.selected
        vm.placeDigit(2)
        vm.placeDigit(2)
        assertEquals(1, vm.state.value.undoStack.size)
        val history = vm.state.value.undoStack
        repeat(600) { vm.toggleNotesMode() }
        assertEquals(SavedGameValidator.MAX_UNDO_DELTAS, vm.state.value.undoStack.size)
        val saved = saveFor(repo).copy(notesMode = true, undoHistory = history)
        val restored = vm(repo, stats, saved)
        runCurrent()
        assertEquals(true, restored.state.value.notesMode)
        assertEquals(history, restored.state.value.undoStack)
        restored.undo()
        assertArrayEquals(history.last().previousNotes.toIntArray(), restored.state.value.notes.toIntArray())
    }

    @Test
    fun replacementCannotLosePendingCompletion() = runVmTest {
        val store = MemoryStore(Stats())
        val failing = object : DataStore<Stats> by store {
            var failures = 1
            override suspend fun updateData(transform: suspend (Stats) -> Stats): Stats {
                if (failures-- > 0) throw java.io.IOException("stats unavailable")
                return store.updateData(transform)
            }
        }
        val (repo, _) = repos()
        val stats = StatsRepository(failing)
        val saved = saveFor(repo, completed = true)
        val vm = vm(repo, stats, saved)
        runCurrent()
        vm.startNew(Difficulty.EASY)
        runCurrent()
        advanceTimeBy(400)
        runCurrent()
        withTimeout(5_000) {
            while (repo.savedGame.first()?.difficulty != Difficulty.EASY) {
                runCurrent()
                withContext(Dispatchers.Default) { yield() }
            }
        }
        assertEquals(1, stats.stats.first().completed[Difficulty.HARD.name])
        assertEquals(Difficulty.EASY, repo.savedGame.first()?.difficulty)
    }

    @Test
    fun explicitStartDuringRestoreStillRecoversCompletedSave() = runVmTest {
        val memory = MemoryStore<SavedGame?>(null)
        val saved = saveFor(GameRepository(memory), completed = true)
        val restoreRead = CompletableDeferred<Unit>()
        val delayed = object : DataStore<SavedGame?> by memory {
            override val data = flow {
                restoreRead.await()
                emit(memory.data.first())
            }
        }
        val (_, stats) = repos()
        val vm = vm(GameRepository(delayed), stats)
        runCurrent()
        vm.startNew(Difficulty.EASY)
        runCurrent()
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
        val newGameId = vm.state.value.gameId
        restoreRead.complete(Unit)
        advanceTimeBy(400)
        runCurrent()
        withTimeout(5_000) {
            while (repoCount(stats) == 0 || GameRepository(memory).savedGame.first() == null) {
                runCurrent()
                withContext(Dispatchers.Default) { yield() }
            }
        }
        assertEquals(1, repoCount(stats))
        assertEquals(newGameId, GameRepository(memory).savedGame.first()?.gameId)
        assertFalse(GameRepository(memory).savedGame.first()!!.completed)
    }

    @Test
    fun explicitStartSurvivesDelayedRestoreFailure() = runVmTest {
        val memory = MemoryStore<SavedGame?>(null)
        val releaseRead = CompletableDeferred<Unit>()
        val failingRead = object : DataStore<SavedGame?> by memory {
            override val data = flow<SavedGame?> {
                releaseRead.await()
                throw java.io.IOException("delayed read failure")
            }
        }
        val (_, stats) = repos()
        val vm = vm(GameRepository(failingRead), stats)
        runCurrent()
        vm.startNew(Difficulty.EASY)
        runCurrent()
        val newGameId = vm.state.value.gameId
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
        releaseRead.complete(Unit)
        advanceTimeBy(400)
        runCurrent()
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
        assertEquals(newGameId, vm.state.value.gameId)
        assertEquals(newGameId, GameRepository(memory).savedGame.first()?.gameId)
    }

    @Test
    fun explicitStartDuringRestoreFailureDoesNotReplaceVisibleGame() = runVmTest {
        val memory = MemoryStore<SavedGame?>(null)
        val releaseRead = CompletableDeferred<Unit>()
        val failingRead = object : DataStore<SavedGame?> by memory {
            override val data = flow<SavedGame?> {
                releaseRead.await()
                throw java.io.IOException("delayed read failure")
            }
        }
        val (_, stats) = repos()
        val vm = vm(GameRepository(failingRead), stats, exposeGame = true)
        runCurrent()
        vm.startNew(Difficulty.EASY)
        runCurrent()
        val expected = vm.state.value
        assertEquals(GameLoadStatus.Ready, expected.loadStatus)
        releaseRead.complete(Unit)
        advanceTimeBy(400)
        runCurrent()
        assertEquals(expected, vm.state.value)
        assertEquals(expected.gameId, GameRepository(memory).savedGame.first()?.gameId)
    }

    private suspend fun repoCount(stats: StatsRepository): Int = stats.stats.first().completed[Difficulty.HARD.name] ?: 0

    @Test
    fun h1_realWorkerThreadAndCooperativeBounds() = runVmTest {
        val (repo, stats) = repos()
        val started = CompletableDeferred<Unit>()
        val releaseWorker = CompletableDeferred<Unit>()
        val workerThread = CompletableDeferred<String>()
        val vm = vm(repo, stats, workerDispatcher = Dispatchers.Default, engine = { _, budget ->
            workerThread.complete(Thread.currentThread().name)
            started.complete(Unit)
            kotlinx.coroutines.runBlocking { releaseWorker.await() }
            budget.ensureActive()
            generated
        })
        vm.startNew(Difficulty.HARD)
        runCurrent()
        assertEquals(GameLoadStatus.Loading, vm.state.value.loadStatus)
        withTimeout(10_000) { started.await() }
        assertTrue(workerThread.await().startsWith("DefaultDispatcher-worker"))
        releaseWorker.complete(Unit)
        // The engine runs on a real worker; continually draining the virtual
        // scheduler can expire virtual time before that worker gets to resume.
        withContext(Dispatchers.Default.limitedParallelism(1)) {
            withTimeout(5_000) {
                while (vm.state.value.loadStatus == GameLoadStatus.Loading) yield()
            }
        }
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
        var ticks = 0
        val budget = Solver.WorkBudget(maxNodes = 2, nowMs = { 0L })
        assertTrue(runCatching {
            repeat(3) { budget.tick(); ticks++ }
        }.exceptionOrNull() is Solver.BudgetExceeded)
        assertEquals(2, ticks)
    }

    @Test
    fun m6_retriesRecoverWithoutClaimingAndTerminalFailureWarns() = runVmTest {
        val memory = MemoryStore<SavedGame?>(null)
        val flaky = object : DataStore<SavedGame?> {
            var failures = 1
            var writes = 0
            override val data = memory.data
            override suspend fun updateData(transform: suspend (SavedGame?) -> SavedGame?): SavedGame? {
                writes++
                if (failures-- > 0) throw java.io.IOException("injected write failure")
                return memory.updateData(transform)
            }
        }
        val stats = MemoryStore(Stats())
        val vm = GameViewModel(GameRepository(flaky), StatsRepository(stats), Clock.fixed(java.time.Instant.EPOCH, java.time.ZoneOffset.UTC),
            workerDispatcher = dispatcher).also(viewModels::add)
        vm.startNew(Difficulty.EASY)
        runCurrent()
        advanceTimeBy(5_000); runCurrent()
        assertEquals(PersistenceStatus.Clean, vm.state.value.persistenceStatus)
        assertEquals(vm.state.value.gameId, GameRepository(flaky).savedGame.first()?.gameId)
        flaky.failures = 4
        vm.moveSelection(1, 0)
        advanceTimeBy(5_000); runCurrent()
        assertEquals(PersistenceStatus.Unsaved, vm.state.value.persistenceStatus)
        flaky.failures = 0
        vm.moveSelection(0, 1)
        val expected = vm.state.value.selected
        vm.retryPersistence()
        runCurrent()
        assertEquals(PersistenceStatus.Clean, vm.state.value.persistenceStatus)
        assertEquals(expected, GameRepository(flaky).savedGame.first()?.selected)
    }

    @Test
    fun m6_clearFlushesLatestRevisionAndCancellationCanLeaveRetry() = runVmTest {
        val (repo, stats) = repos()
        val vm = vm(repo, stats)
        vm.startNew(Difficulty.EASY); runCurrent()
        val index = vm.state.value.selected
        vm.placeDigit(3)
        val gameId = vm.state.value.gameId
        vm.flushForLifecycle()
        withContext(Dispatchers.Default.limitedParallelism(1)) {
            withTimeout(5_000) {
                while (repo.savedGame.first()?.entries?.get(index) != 3) yield()
            }
        }
        assertEquals(gameId, repo.savedGame.first()?.gameId)
    }

    @Test
    fun m4a_expiredDeadlineIsDistinctFromUnsolvable() {
        val budget = Solver.WorkBudget(timeBudgetMs = 0, nowMs = { 10L })
        assertTrue(runCatching { Solver.solve(IntArray(81), Random(0), budget) }
            .exceptionOrNull() is Solver.BudgetExceeded)
        assertFalse(Solver.hasUniqueSolution(IntArray(10)))
    }

    @Test
    fun validationRejectsEveryHostileShapeDimension() {
        val valid = SavedGame(Difficulty.EASY, generated.first.toList(), List(81) { 0 }, List(81) { 0 })
        assertFalse(com.crowleysimon.games.sudoku.data.SavedGameValidator.isShapeValid(valid.copy(puzzle = List(80) { 0 })))
        assertFalse(com.crowleysimon.games.sudoku.data.SavedGameValidator.isShapeValid(valid.copy(entries = List(81) { 10 })))
        assertFalse(com.crowleysimon.games.sudoku.data.SavedGameValidator.isShapeValid(valid.copy(selected = 81)))
        assertFalse(com.crowleysimon.games.sudoku.data.SavedGameValidator.isShapeValid(valid.copy(elapsedMs = Long.MAX_VALUE)))
        val huge = UndoDelta(0, 1 shl 9, 2, List(81) { 0 }, List(81) { 0 })
        assertFalse(com.crowleysimon.games.sudoku.data.SavedGameValidator.isShapeValid(
            valid.copy(undoHistory = listOf(UndoDelta(0, 0, 1, previousSelected = 81))),
        ))
        assertFalse(com.crowleysimon.games.sudoku.data.SavedGameValidator.isShapeValid(valid.copy(undoHistory = List(513) { huge })))
    }
}
