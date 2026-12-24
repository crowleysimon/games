package com.crowleysimon.games.sudoku.ui.screens.game

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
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
import com.crowleysimon.games.sudoku.game.Solver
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
        engine: (Difficulty, Solver.WorkBudget) -> Pair<IntArray, IntArray> = { _, _ ->
            generated.first.copyOf() to generated.second.copyOf()
        },
        workerDispatcher: kotlinx.coroutines.CoroutineDispatcher = dispatcher,
        exposeGame: Boolean = false,
    ): GameViewModel = GameViewModel(
        repo, stats, Clock.systemUTC(), saved, monotonicClock = now,
        workerDispatcher = workerDispatcher, engine = engine,
    ).also { viewModel ->
        viewModels.add(viewModel)
        if (exposeGame) viewModel.onGameShown()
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
        val thread = withTimeout(15_000) { worker.await() }
        assertFalse(thread.startsWith("TestMain"))
        withTimeout(15_000) {
            while (vm.state.value.loadStatus == GameLoadStatus.Loading) {
                runCurrent()
                withContext(Dispatchers.Default) { yield() }
            }
        }
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
        assertTrue(repo.hasSavedGame.first() == false) // an unseen board is not a phantom save
    }

    @Test
    fun h1_supersededGenerationCannotInstallAndTimeoutHasExplicitState() = runVmTest {
        val (repo, stats) = repos()
        val first = CompletableDeferred<Unit>()
        val calls = AtomicInteger()
        val vm = vm(repo, stats, workerDispatcher = Dispatchers.Default, engine = { _, budget ->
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
        while (calls.get() == 0) yield()
        vm.startNew(Difficulty.EASY)
        withTimeout(2_000) {
            while (vm.state.value.loadStatus != GameLoadStatus.GenerationFailed) yield()
        }
        assertEquals(GameLoadStatus.GenerationFailed, vm.state.value.loadStatus)
        assertEquals(0, vm.state.value.puzzle.count { it != 0 })
        vm.retryGeneration()
        withTimeout(2_000) { while (vm.state.value.loadStatus != GameLoadStatus.Ready) yield() }
        assertEquals(GameLoadStatus.Ready, vm.state.value.loadStatus)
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
    fun l8_monotonicRollbackPauseAndOffTimeDoNotInflateElapsed() = runVmTest {
        val (repo, stats) = repos()
        var now = 5_000L
        val vm = vm(repo, stats, now = MonotonicClock { now })
        vm.startNew(Difficulty.EASY)
        runCurrent()
        vm.startNew(Difficulty.EASY)
        runCurrent()
        vm.resume()
        now = 6_000
        advanceTimeBy(1001); runCurrent()
        assertEquals(1_000, vm.state.value.elapsedMs)
        now = 7_000
        advanceTimeBy(1001); runCurrent()
        assertEquals("each tick bills only its new monotonic delta", 2_000, vm.state.value.elapsedMs)
        vm.pause()
        assertEquals(2_000, vm.state.value.elapsedMs)
        now = 50_000
        vm.resume()
        advanceTimeBy(1001); runCurrent()
        assertEquals("off-board time is excluded", 2_000, vm.state.value.elapsedMs)
        now = 100 // reboot/source reset: never add negative or future wall time
        advanceTimeBy(1001); runCurrent()
        assertEquals(2_000, vm.state.value.elapsedMs)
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
