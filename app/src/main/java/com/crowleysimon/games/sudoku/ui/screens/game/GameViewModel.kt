package com.crowleysimon.games.sudoku.ui.screens.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.di.SudokuWorkerDispatcher
import com.crowleysimon.games.sudoku.data.CompletionOutcome
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.SavedGameValidator
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.data.UndoDelta
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.Generator
import com.crowleysimon.games.sudoku.game.HintEngine
import com.crowleysimon.games.sudoku.game.MonotonicClock
import com.crowleysimon.games.sudoku.game.Notes
import com.crowleysimon.games.sudoku.game.Solver
import com.crowleysimon.games.sudoku.game.SudokuRules
import com.crowleysimon.games.settings.Settings
import com.crowleysimon.games.settings.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@HiltViewModel
class GameViewModel private constructor(
    private val repo: GameRepository,
    private val statsRepo: StatsRepository,
    private val settingsStore: SettingsStore?,
    private val settingsValue: Settings?,
    private val ticker: MonotonicClock,
    private val suppliedSave: SavedGame?,
    private val workerDispatcher: CoroutineDispatcher,
    private val engine: (Difficulty, Solver.WorkBudget) -> Pair<IntArray, IntArray>,
) : ViewModel() {
    private enum class InitialCommand { NONE, DEFAULT_GENERATION, START_NEW }

    @javax.inject.Inject
    constructor(
        repo: GameRepository, statsRepo: StatsRepository, settings: SettingsStore,
        monotonicClock: MonotonicClock, @SudokuWorkerDispatcher workerDispatcher: CoroutineDispatcher,
    ) : this(repo, statsRepo, settings, null, monotonicClock, null, workerDispatcher, ::generate)

    constructor(
        repo: GameRepository, statsRepo: StatsRepository, settings: SettingsStore,
        clock: Clock, savedGame: SavedGame? = null, monotonicClock: MonotonicClock? = null,
        workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
        engine: (Difficulty, Solver.WorkBudget) -> Pair<IntArray, IntArray> = ::generate,
    ) : this(repo, statsRepo, settings, null, monotonicClock ?: MonotonicClock(clock::millis),
        savedGame, workerDispatcher, engine)

    constructor(
        repo: GameRepository, statsRepo: StatsRepository, settings: Settings,
        clock: Clock, savedGame: SavedGame? = null, monotonicClock: MonotonicClock? = null,
        workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
        engine: (Difficulty, Solver.WorkBudget) -> Pair<IntArray, IntArray> = ::generate,
    ) : this(repo, statsRepo, null, settings, monotonicClock ?: MonotonicClock(clock::millis),
        savedGame, workerDispatcher, engine)

    constructor(
        repo: GameRepository, statsRepo: StatsRepository, clock: Clock, savedGame: SavedGame? = null,
        monotonicClock: MonotonicClock? = null, workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
        engine: (Difficulty, Solver.WorkBudget) -> Pair<IntArray, IntArray> = ::generate,
    ) : this(repo, statsRepo, null, null, monotonicClock ?: MonotonicClock(clock::millis),
        savedGame, workerDispatcher, engine)

    val settings: StateFlow<Settings> = settingsStore?.settings
        ?.stateIn(viewModelScope, SharingStarted.Eagerly, settingsValue ?: Settings())
        ?: MutableStateFlow(settingsValue ?: Settings()).asStateFlow()

    private val defaultDifficulty: Difficulty get() = settings.value.defaultDifficulty
    private val _state = MutableStateFlow(loadingState(defaultDifficulty))
    val state: StateFlow<GameState> = _state.asStateFlow()
    private var cachedStats = Stats()
    internal val observedStats: Stats get() = cachedStats

    private var restoreJob: Job? = null
    private var generationJob: Job? = null
    private var timerJob: Job? = null
    private var saveJob: Job? = null
    private var generationToken = 0L
    private var explicitlyStarted = false
    private var initialDecision = false
    private var gameShown = false
    private var initialCommand = InitialCommand.NONE

    private var segmentStartedMs: Long? = null
    private var segmentBaseElapsedMs = 0L
    private var pendingCompletion: PendingCompletion? = null
    /** Solved saves retain their own recovery copy while a replacement game is generating. */
    private var archivedCompletion: SavedGame? = null
    private var pendingSave: GameState? = null
    private var dirty = false
    private var dirtyRevision = 0L
    private var persistedRevision = 0L
    private val persistenceMutex = Mutex()

    private data class PendingCompletion(val gameId: String, val difficulty: Difficulty, val elapsedMs: Long)

    init {
        viewModelScope.launch {
            statsRepo.stats
                .catch { _state.value = _state.value.copy(persistenceStatus = PersistenceStatus.Unsaved) }
                .collect { cachedStats = it }
        }
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                val s = _state.value
                val started = segmentStartedMs
                if (s.isInteractive && !s.paused && started != null) {
                    val now = ticker.nowMs()
                    if (now < started) {
                        // A source reset starts a new segment without discarding already-published residual ms.
                        segmentStartedMs = now
                        segmentBaseElapsedMs = s.elapsedMs
                    }
                    val elapsed = elapsedAt(s, segmentStartedMs ?: now, now)
                    _state.value = s.copy(elapsedMs = elapsed, startedAtMs = segmentStartedMs ?: now)
                }
            }
        }
        resolveInitialGame()
    }

    /** Invalid saves never yield a board, and no input can act on a provisional game. */
    private fun resolveInitialGame() {
        restoreJob = viewModelScope.launch {
            val diskResult = runCatching { if (suppliedSave != null) suppliedSave else repo.savedGame.first() }
            val disk = diskResult.getOrNull()
            if (diskResult.isFailure && !explicitlyStarted) {
                _state.value = loadingState(defaultDifficulty).copy(
                    loadStatus = GameLoadStatus.GenerationFailed, recoveredInvalidSave = true,
                    persistenceStatus = PersistenceStatus.Unsaved,
                )
            }
            var ready: GameState? = null
            if (disk != null) {
                val validation = runCatching {
                    withContext(workerDispatcher) {
                        val worker = currentCoroutineContext()
                        val budget = Solver.WorkBudget(timeBudgetMs = ENGINE_TIME_BUDGET_MS,
                            nowMs = ticker::nowMs) { worker.ensureActive() }
                        val validated = SavedGameValidator.validateWithSolution(disk, budget)
                        validated.saved to validated.solution
                    }
                }
                validation.onSuccess { (saved, solution) ->
                    if (disk.gameId.isBlank() && !explicitlyStarted) runCatching { repo.save(saved) }
                    if (saved.completed) {
                        archivedCompletion = saved.copy(gameId = saved.gameId.ifBlank { UUID.randomUUID().toString() })
                        pendingCompletion = PendingCompletion(archivedCompletion!!.gameId, saved.difficulty, saved.elapsedMs)
                        dirty = true
                    }
                    if (!explicitlyStarted) ready = restore(saved, solution)
                }.onFailure {
                    if (it is CancellationException) throw it
                    if (!explicitlyStarted) {
                        runCatching { repo.clear() } // quarantine by removal, never replay bad cells
                        _state.value = loadingState(disk.difficulty).copy(
                            loadStatus = GameLoadStatus.GenerationFailed,
                            recoveredInvalidSave = true,
                        )
                    }
                }
            }
            ready?.let {
                if (!explicitlyStarted) {
                    _state.value = it
                    initialDecision = true
                    startTickerIfVisible()
                }
            }
            initialDecision = true
            if (dirty) scheduleSave(immediate = true)
            if (!explicitlyStarted && _state.value.loadStatus == GameLoadStatus.Loading) {
                val difficulty = storedDefaultDifficulty()
                // Reading settings may suspend while a user starts a game. Never let the
                // stale implicit decision replace that explicit choice when it resumes.
                if (!explicitlyStarted && _state.value.loadStatus == GameLoadStatus.Loading) {
                    startGeneration(difficulty, explicit = false)
                }
            }
        }
    }

    private suspend fun storedDefaultDifficulty(): Difficulty =
        (settingsStore?.let { runCatching { it.settings.first() }.getOrNull() } ?: settingsValue)
            ?.defaultDifficulty ?: Difficulty.MEDIUM

    private fun loadingState(difficulty: Difficulty, recoveredInvalidSave: Boolean = false) = GameState(
        difficulty = difficulty, puzzle = IntArray(81), entries = IntArray(81),
        notes = Array(81) { 0 }, solution = IntArray(81), paused = true,
        loadStatus = GameLoadStatus.Loading, recoveredInvalidSave = recoveredInvalidSave,
    )

    private fun restore(saved: SavedGame, solution: IntArray): GameState = GameState(
        difficulty = saved.difficulty, puzzle = saved.puzzle.toIntArray(),
        entries = saved.entries.toIntArray(), notes = saved.notes.toTypedArray(),
        solution = solution.copyOf(),
        selected = saved.selected, notesMode = saved.notesMode, elapsedMs = saved.elapsedMs,
        paused = true, undoStack = saved.undoHistory, completed = saved.completed, gameId = saved.gameId,
        loadStatus = GameLoadStatus.Ready,
    )

    fun startNew(difficulty: Difficulty) {
        initialCommand = InitialCommand.START_NEW
        explicitlyStarted = true
        generationToken++ // invalidates any initial default generation
        // An explicit start always owns the screen. Let the old save resolve only so an
        // already-solved outbox can be committed before replacement data overwrites it.
        startGeneration(difficulty, explicit = true)
        if (pendingCompletion != null && initialDecision) scheduleSave(immediate = true)
    }

    private fun startGeneration(difficulty: Difficulty, explicit: Boolean) {
        generationJob?.cancel()
        if (initialCommand == InitialCommand.DEFAULT_GENERATION) {
            // A delayed initial default must not turn a real Start into a no-op.
            generationJob = null
            initialDecision = true
        }
        initialCommand = InitialCommand.DEFAULT_GENERATION
        val token = ++generationToken
        _state.value = loadingState(difficulty)
        segmentStartedMs = null
        generationJob = viewModelScope.launch {
            val generated = runCatching {
                withContext(workerDispatcher) {
                    val worker = currentCoroutineContext()
                    engine(difficulty, Solver.WorkBudget(timeBudgetMs = ENGINE_TIME_BUDGET_MS,
                        nowMs = ticker::nowMs) { worker.ensureActive() })
                }
            }
            if (token != generationToken || !isActive) return@launch
            generated.onSuccess { (puzzle, solution) ->
                if (token != generationToken || !SudokuRules.isComplete(solution) ||
                    puzzle.size != 81 || SudokuRules.conflicts(puzzle).isNotEmpty()
                ) {
                    failGeneration(token, "Generated puzzle failed validation")
                    return@onSuccess
                }
                _state.value = GameState(
                    difficulty = difficulty, puzzle = puzzle.copyOf(), entries = IntArray(81),
                    notes = Array(81) { 0 }, solution = solution.copyOf(),
                    selected = puzzle.indexOfFirst { it == 0 }.coerceAtLeast(0),
                    paused = !gameShown && !explicit, startedAtMs = ticker.nowMs(), gameId = UUID.randomUUID().toString(),
                )
                initialDecision = true
                startTickerIfVisible()
                if (explicit || gameShown) scheduleSave()
            }.onFailure {
                if (it is CancellationException) throw it
                failGeneration(token, it.message ?: "Puzzle generation timed out")
            }
        }
    }

    private fun failGeneration(token: Long, message: String) {
        if (token == generationToken) {
            _state.value = loadingState(_state.value.difficulty).copy(
                loadStatus = GameLoadStatus.GenerationFailed,
                recoveredInvalidSave = message.isNotBlank() && _state.value.recoveredInvalidSave,
            )
        }
    }

    fun retryGeneration() = startNew(_state.value.difficulty)

    private fun mainTouchedGame(): Boolean = initialDecision && _state.value.isInteractive

    fun hasInProgressGame(): Boolean =
        if (mainTouchedGame()) true else explicitlyStarted || _state.value.hasInProgressGame

    fun onGameShown() {
        initialCommand = InitialCommand.NONE
        gameShown = true
        resume()
        if (initialDecision && _state.value.loadStatus == GameLoadStatus.Ready) scheduleSave()
    }

    private fun editable(): GameState? = _state.value.takeIf { it.isInteractive }

    private fun changed(next: GameState) {
        _state.value = next
        if (initialDecision && (gameShown || explicitlyStarted)) scheduleSave()
    }

    fun moveSelection(deltaRow: Int, deltaCol: Int) {
        val s = editable() ?: return
        val selected = (((s.selected / 9 + deltaRow) % 9 + 9) % 9) * 9 +
            (((s.selected % 9 + deltaCol) % 9 + 9) % 9)
        if (selected != s.selected) changed(s.copy(selected = selected))
    }

    fun selectCell(index: Int) {
        val s = editable() ?: return
        if (index in 0..80 && index != s.selected) changed(s.copy(selected = index))
    }

    private fun delta(s: GameState, idx: Int, entries: IntArray, notes: Array<Int>,
        selected: Int = s.selected, mode: Boolean = s.notesMode): UndoDelta = UndoDelta(
        index = idx, previousValue = s.entries[idx], value = entries[idx],
        previousNotes = s.notes.toList(), notes = notes.toList(),
        previousSelected = s.selected, selected = selected,
        previousNotesMode = s.notesMode, notesMode = mode,
        modeOnly = entries.contentEquals(s.entries) && notes.contentEquals(s.notes),
    )

    fun placeDigit(digit: Int) {
        val s = editable() ?: return
        if (digit !in 1..9) return
        val idx = s.selected
        if (s.puzzle[idx] != 0) return
        val entries = s.entries.copyOf()
        val notes = s.notes.copyOf()
        if (s.notesMode) notes[idx] = Notes.toggle(notes[idx], digit) else {
            entries[idx] = digit
            notes[idx] = 0
            val cleaned = Notes.autoClean(notes, idx, digit)
            cleaned.copyInto(notes)
        }
        if (entries.contentEquals(s.entries) && notes.contentEquals(s.notes)) return
        changed(s.copy(entries = entries, notes = notes,
            undoStack = (s.undoStack + delta(s, idx, entries, notes)).takeLast(SavedGameValidator.MAX_UNDO_DELTAS)))
        checkCompletion()
    }

    fun clearCell() {
        val s = editable() ?: return
        val idx = s.selected
        if (s.puzzle[idx] != 0 || s.entries[idx] == 0) return
        val entries = s.entries.copyOf().also { it[idx] = 0 }
        val notes = s.notes.copyOf().also { it[idx] = 0 }
        changed(s.copy(entries = entries, notes = notes,
            undoStack = (s.undoStack + delta(s, idx, entries, notes)).takeLast(SavedGameValidator.MAX_UNDO_DELTAS)))
    }

    fun toggleNotesMode() {
        val s = editable() ?: return
        val mode = !s.notesMode
        changed(s.copy(notesMode = mode,
            undoStack = (s.undoStack + delta(s, 0, s.entries, s.notes, mode = mode)).takeLast(SavedGameValidator.MAX_UNDO_DELTAS)))
    }

    fun undo() {
        val s = editable() ?: return
        val d = s.undoStack.lastOrNull() ?: return
        val entries = s.entries.copyOf()
        entries[d.index] = d.previousValue
        changed(s.copy(entries = entries, notes = d.previousNotes.toTypedArray(),
            selected = d.previousSelected, notesMode = d.previousNotesMode, undoStack = s.undoStack.dropLast(1)))
    }

    fun hint() {
        val s = editable() ?: return
        val target = HintEngine.nextHint(s.puzzle, s.entries, s.solution, preferred = s.selected) ?: return
        val digit = s.solution[target]
        if (digit !in 1..9) return
        val entries = s.entries.copyOf().also { it[target] = digit }
        val notes = s.notes.copyOf().also { it[target] = 0 }
        Notes.autoClean(notes, target, digit).copyInto(notes)
        if (entries.contentEquals(s.entries) && notes.contentEquals(s.notes) && target == s.selected) return
        changed(s.copy(entries = entries, notes = notes, selected = target,
            undoStack = (s.undoStack + delta(s, target, entries, notes, selected = target)).takeLast(SavedGameValidator.MAX_UNDO_DELTAS)))
        checkCompletion()
    }

    private fun elapsedAt(s: GameState, started: Long?, now: Long): Long {
        if (started == null) return s.elapsedMs
        // Bill only this active segment. A lower monotonic value cannot reduce saved play time.
        return segmentBaseElapsedMs + (now - started).coerceAtLeast(0)
    }

    fun pause() {
        val s = editable() ?: return
        if (s.paused || s.completed) return
        val elapsed = elapsedAt(s, segmentStartedMs, ticker.nowMs())
        segmentStartedMs = null
        segmentBaseElapsedMs = elapsed
        _state.value = s.copy(paused = true, elapsedMs = elapsed)
        if (initialDecision && (gameShown || explicitlyStarted)) scheduleSave(immediate = true)
    }

    fun resume() {
        val s = editable() ?: return
        if (!s.paused && segmentStartedMs != null) return
        val started = ticker.nowMs()
        segmentBaseElapsedMs = s.elapsedMs
        segmentStartedMs = started
        _state.value = s.copy(paused = false, startedAtMs = started)
    }

    private fun startTickerIfVisible() { if (gameShown) resume() }

    fun restart() {
        val s = _state.value.takeIf { it.loadStatus == GameLoadStatus.Ready } ?: return
        _state.value = s.copy(entries = IntArray(81), notes = Array(81) { 0 },
            selected = s.puzzle.indexOfFirst { it == 0 }.coerceAtLeast(0), notesMode = false,
            elapsedMs = 0L, paused = false, undoStack = emptyList(), completed = false,
            isNewBest = false, completionCommitted = false, gameId = UUID.randomUUID().toString())
        segmentBaseElapsedMs = 0L
        segmentStartedMs = ticker.nowMs()
        scheduleSave(immediate = true)
    }

    private fun checkCompletion() {
        val s = _state.value
        if (!s.isInteractive) return
        val grid = IntArray(81) { if (s.puzzle[it] != 0) s.puzzle[it] else s.entries[it] }
        if (!SudokuRules.isSolved(grid, s.solution)) return
        val elapsed = elapsedAt(s, segmentStartedMs, ticker.nowMs())
        segmentStartedMs = null
        segmentBaseElapsedMs = elapsed
        val completed = s.copy(completed = true, paused = true, elapsedMs = elapsed, isNewBest = false)
        pendingCompletion = PendingCompletion(s.gameId, s.difficulty, elapsed)
        archivedCompletion = toSaved(completed)
        dirty = true
        _state.value = completed
        scheduleSave(immediate = true)
    }

    fun retryPersistence() {
        if (initialDecision && (gameShown || explicitlyStarted || pendingCompletion != null)) {
            scheduleSave(immediate = true)
        }
    }

    /** A single retrying writer consumes completion before save deletion then the latest game revision. */
    private fun scheduleSave(immediate: Boolean = false) {
        if (!initialDecision) return
        pendingSave = _state.value
        dirtyRevision++
        dirty = true
        saveJob?.cancel()
        val targetRevision = dirtyRevision
        saveJob = viewModelScope.launch {
            if (!immediate) delay(300)
            var failure = false
            repeat(3) { attempt ->
                try {
                    persistenceMutex.withLock {
                        pendingCompletion?.let { pending ->
                            val disk = repo.savedGame.first()
                            val replacement = _state.value.gameId != pending.gameId
                            if (replacement) {
                                val recovery = archivedCompletion
                                    ?: error("Missing recovery copy for completed game ${pending.gameId}")
                                if (disk?.gameId != pending.gameId) repo.save(recovery)
                            } else if (disk?.gameId != pending.gameId || disk.completed != true) {
                                repo.save(toSaved(_state.value.copy(completed = true, paused = true)))
                            }
                            val result = statsRepo.recordCompletion(pending.gameId, pending.difficulty, pending.elapsedMs)
                            publishCompletion(result)
                            repo.clearFor(pending.gameId)
                            pendingCompletion = null
                            archivedCompletion = null
                        }
                        val save = pendingSave
                        if (save != null && save.loadStatus == GameLoadStatus.Ready &&
                            (!save.completed || pendingCompletion != null)
                        ) {
                            repo.save(toSaved(save))
                            pendingSave = null
                        }
                        persistedRevision = maxOf(persistedRevision, targetRevision)
                        dirty = dirtyRevision > persistedRevision
                        _state.value = _state.value.copy(
                            persistenceStatus = if (dirty) PersistenceStatus.Retrying else PersistenceStatus.Clean,
                        )
                    }
                    return@launch
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    persistenceMutex.withLock {
                        failure = true
                        _state.value = _state.value.copy(persistenceStatus = PersistenceStatus.Retrying)
                    }
                    delay(250L * (attempt + 1))
                }
            }
            if (failure) persistenceMutex.withLock {
                _state.value = _state.value.copy(persistenceStatus = PersistenceStatus.Unsaved)
            }
        }
    }

    private fun publishCompletion(result: CompletionOutcome) {
        if (_state.value.gameId == result.completionId) {
            _state.value = _state.value.copy(isNewBest = result.isNewBest, completionCommitted = true)
        }
    }

    private fun toSaved(s: GameState) = SavedGame(
        difficulty = s.difficulty, puzzle = s.puzzle.toList(), entries = s.entries.toList(),
        notes = s.notes.toList(), elapsedMs = s.elapsedMs, completed = s.completed,
        selected = s.selected, gameId = s.gameId, notesMode = s.notesMode, undoHistory = s.undoStack,
    )

    private companion object {
        const val ENGINE_TIME_BUDGET_MS = 10_000L

        fun generate(difficulty: Difficulty, budget: Solver.WorkBudget): Pair<IntArray, IntArray> =
            Generator.generate(difficulty, budget = budget)
    }

    private val lifecycleScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCleared() = flushForLifecycle()

    internal fun flushForLifecycle() {
        // Bounded asynchronous flush, independent of ViewModel cancellation. Lingering pending completion stays saved.
        lifecycleScope.launch {
            kotlinx.coroutines.withTimeoutOrNull(2_000) {
                runCatching {
                    persistenceMutex.withLock {
                        val completion = pendingCompletion
                        if (completion != null && archivedCompletion != null) {
                            repo.save(archivedCompletion!!)
                            statsRepo.recordCompletion(completion.gameId, completion.difficulty, completion.elapsedMs)
                            repo.clearFor(completion.gameId)
                        }
                        pendingSave?.takeIf { !it.completed && it.loadStatus == GameLoadStatus.Ready }?.let {
                            repo.save(toSaved(it))
                        }
                    }
                }
            }
        }
        viewModelScope.cancel()
        super.onCleared()
    }
}
