package com.crowleysimon.games.sudoku.ui.screens.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsRepository
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.Generator
import com.crowleysimon.games.sudoku.game.HintEngine
import com.crowleysimon.games.sudoku.game.NoteMask
import com.crowleysimon.games.sudoku.game.Notes
import com.crowleysimon.games.sudoku.game.Solver
import com.crowleysimon.games.sudoku.game.SudokuRules
import com.crowleysimon.games.settings.Settings
import com.crowleysimon.games.settings.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
@HiltViewModel
class GameViewModel private constructor(
    private val repo: GameRepository,
    private val statsRepo: StatsRepository,
    private val settingsStore: SettingsStore?,
    private val settingsValue: Settings?,
    private val clock: Clock,
    private val savedGame: SavedGame?,
) : ViewModel() {

    constructor(repo: GameRepository, statsRepo: StatsRepository, settings: SettingsStore, clock: Clock, savedGame: SavedGame? = null) :
        this(repo, statsRepo, settings, null, clock, savedGame)

    @javax.inject.Inject
    constructor(repo: GameRepository, statsRepo: StatsRepository, settings: SettingsStore, clock: Clock) :
        this(repo, statsRepo, settings, null, clock, null)

    constructor(repo: GameRepository, statsRepo: StatsRepository, settings: Settings, clock: Clock, savedGame: SavedGame? = null) :
        this(repo, statsRepo, null, settings, clock, savedGame)

    constructor(repo: GameRepository, statsRepo: StatsRepository, clock: Clock, savedGame: SavedGame? = null) :
        this(repo, statsRepo, null, null, clock, savedGame)

    /**
     * The live app settings. Backed by [settingsStore] when one was injected,
     * otherwise pinned to the constructor's [Settings]. The initial value is the
     * constructor's settings (or app defaults) so the first game can start before
     * the store's first emission.
     */
    val settings: StateFlow<Settings> = settingsStore?.settings
        ?.stateIn(viewModelScope, SharingStarted.Eagerly, settingsValue ?: Settings())
        ?: MutableStateFlow(settingsValue ?: Settings()).asStateFlow()

    private val defaultDifficulty: Difficulty
        get() = settings.value.defaultDifficulty

    private val _state = MutableStateFlow<GameState>(initialState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    /**
     * Latest stats seen from [statsRepo], kept so completion can tell whether
     * the elapsed time is a new best *before* it records the completion. The
     * best time is only ever lowered by [StatsRepository.recordCompletion], so
     * reading this snapshot before recording is the honest comparison.
     */
    private var cachedStats: Stats = Stats()

    /**
     * True when the stats store has failed to read. A failed read must not
     * report a "new best": the previous best is unknown, not absent. A store
     * that is merely still loading is fine — a first completion is a best.
     */
    private var statsFailed = false

    /**
     * The latest stats snapshot observed by the collector. Exposed so tests can
     * await it deterministically before asserting completion behaviour.
     */
    internal val observedStats: Stats get() = cachedStats

    private var timerJob: Job? = null
    private var autoSaveJob: Job? = null

    /**
     * True once the player has expressed any intent (moved, placed, paused…).
     * A stored default difficulty must never clobber a game the player has
     * already touched.
     */
    private var userActed = false

    /**
     * True once [startNew] has been called explicitly (e.g. from the difficulty
     * picker). Distinct from [userActed]: choosing a difficulty is not "acting"
     * on the current board, but it still means the seeded first game must not
     * replace the chosen one.
     */
    private var explicitlyStarted = false

    /**
     * True once a persisted in-progress game has been swapped into [state].
     * Prevents the default-difficulty seed from replacing the resumed game.
     * Initialised from the constructor's [savedGame] so a synchronously supplied
     * game is treated as already restored.
     */
    private var restored = savedGame != null

    /**
     * True once the persisted game has been read and the initial board decided.
     * The autosave collector is not started until then, so a transient seed can
     * never be written over the game on disk.
     */
    private var restoredResolved = false

    /**
     * True once the Game screen has actually been composed. The seeded default
     * game exists as soon as the view model is created (for example when the
     * Difficulty screen constructs it via Hilt), but it must not be persisted
     * until the player has actually seen the board — otherwise backing out of
     * Difficulty would leave a phantom "Continue" on Home.
     */
    private var gameShown = false

    init {
        viewModelScope.launch {
            statsRepo.stats
                .catch { statsFailed = true }
                .collect { cachedStats = it }
        }

        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                _state.update { s ->
                    if (s.paused || s.completed) s else s.copy(elapsedMs = clock.millis() - s.startedAtMs)
                }
            }
        }

        resolveInitialGame()

        checkCompletion()
    }

    /**
     * Resolves the first board exactly once, in order of precedence:
     *
     * 1. a persisted in-progress game (unless the player already started or
     *    touched a game), otherwise
     * 2. a fresh game seeded from the stored default difficulty.
     *
     * The autosave collector only starts after this decision, so no state write
     * can reach disk before the saved game has been resolved — the previous
     * seeding plus immediately-started autosave could overwrite the persisted
     * game on a slow read. A completed saved game is cleared once, never
     * resumed, and replaced by a fresh seed.
     */
    private fun resolveInitialGame() {
        viewModelScope.launch {
            val saved = runCatching { repo.savedGame.first() }.getOrNull()

            if (savedGame == null && saved != null && !saved.completed && !explicitlyStarted && !userActed) {
                _state.value = restore(saved)
                restored = true
            } else {
                if (saved?.completed == true) {
                    runCatching { repo.clear() }
                }
                // Only seed when nothing was restored, started, or touched.
                if (savedGame == null && !restored && !explicitlyStarted && !userActed) {
                    _state.value = newGame(storedDefaultDifficulty())
                }
            }

            restoredResolved = true
            startAutoSave()
        }
    }

    /**
     * The persisted default difficulty, falling back to the constructor's
     * [settingsValue] and then MEDIUM when no store is present.
     */
    private suspend fun storedDefaultDifficulty(): Difficulty {
        val stored = settingsStore?.let { store ->
            runCatching { store.settings.first() }.getOrNull()
        } ?: settingsValue
        return stored?.defaultDifficulty ?: Difficulty.MEDIUM
    }

    /**
     * Starts the debounced autosave collector, at most once. It only arms after
     * the initial board has been resolved *and* there is a reason to persist
     * it: the game was restored, the Game screen was shown, or the player
     * explicitly started / acted on the game. The seeded default game alone is
     * never enough, so constructing the view model on the Difficulty screen and
     * backing out does not create a saved game the player never saw.
     */
    private fun startAutoSave() {
        if (autoSaveJob != null) return
        if (!restoredResolved) return
        if (!restored && !gameShown && !explicitlyStarted && !userActed) return
        autoSaveJob = viewModelScope.launch {
            _state.debounce(300).collect { s ->
                if (s.completed) {
                    runCatching { repo.clear() }
                } else {
                    runCatching {
                        repo.save(
                            s.difficulty,
                            s.puzzle,
                            s.entries,
                            s.notes.toIntArray(),
                            s.elapsedMs,
                            s.startedAtMs,
                            s.completed,
                            s.selected,
                        )
                    }
                }
            }
        }
    }

    private fun initialState(): GameState {
        val saved = savedGame
        return if (saved != null) restore(saved) else newGame(defaultDifficulty)
    }

    private fun restore(saved: SavedGame): GameState {
        val puzzle = saved.puzzle.toIntArray().ensureSize(81)
        val entries = saved.entries.toIntArray().ensureSize(81)
        val notesList = saved.notes
        val notes = Array(81) { i -> notesList.getOrElse(i) { 0 } }
        val solution = Solver.solve(puzzle) ?: puzzle.copyOf()
        return GameState(
            difficulty = saved.difficulty,
            puzzle = puzzle,
            entries = entries,
            notes = notes,
            solution = solution,
            selected = saved.selected.coerceIn(0, 80),
            notesMode = false,
            elapsedMs = saved.elapsedMs,
            // Anchor the active segment to the restore instant so the timer
            // resumes from the saved elapsed time. Using the persisted
            // startedAtMs would count the wall-clock time the app was closed as
            // play time. A paused (or completed) game keeps elapsedMs as the
            // authoritative value and resume() re-anchors startedAtMs anyway.
            startedAtMs = clock.millis() - saved.elapsedMs,
            // Stay paused until GameScreen is actually shown (GameScreen calls resume()).
            paused = true,
            undoStack = emptyList(),
            completed = saved.completed,
        )
    }

    private fun newGame(difficulty: Difficulty): GameState {
        val (puzzle, solution) = Generator.generate(difficulty)
        return GameState(
            difficulty = difficulty,
            puzzle = puzzle,
            entries = IntArray(81),
            notes = Array(81) { 0 },
            solution = solution,
            selected = puzzle.indexOfFirst { it == 0 }.coerceAtLeast(0),
            notesMode = false,
            elapsedMs = 0L,
            startedAtMs = clock.millis(),
            paused = false,
            undoStack = emptyList(),
            completed = false,
        )
    }

    fun startNew(difficulty: Difficulty) {
        explicitlyStarted = true
        _state.value = newGame(difficulty)
        startAutoSave()
    }

    /**
     * Called when the Game screen is actually composed. Arms autosave so the
     * board the player is looking at is persisted, even before any interaction.
     */
    fun onGameShown() {
        gameShown = true
        startAutoSave()
    }

    private fun markUserActed() {
        userActed = true
        startAutoSave()
    }

    fun moveSelection(deltaRow: Int, deltaCol: Int) {
        markUserActed()
        val s = _state.value
        if (s.completed) return
        val row = s.selected / 9
        val col = s.selected % 9
        val newRow = ((row + deltaRow) % 9 + 9) % 9
        val newCol = ((col + deltaCol) % 9 + 9) % 9
        _state.value = s.copy(selected = newRow * 9 + newCol)
    }

    /**
     * Selects an absolute board cell by index (0..80). Touch input reports the
     * tapped cell's absolute index, unlike the D-pad's [moveSelection], which
     * takes deltas from the current selection.
     */
    fun selectCell(index: Int) {
        markUserActed()
        val s = _state.value
        if (s.completed) return
        if (index !in 0 until 81) return
        _state.value = s.copy(selected = index)
    }

    private fun pushSnapshot(s: GameState): GameStateSnapshot =
        GameStateSnapshot(
            entries = s.entries.copyOf(),
            notes = s.notes.copyOf(),
            selected = s.selected,
            notesMode = s.notesMode,
        )

    fun placeDigit(digit: Int) {
        markUserActed()
        if (digit !in 1..9) return
        val s = _state.value
        if (s.completed) return
        val idx = s.selected
        if (idx !in 0 until 81) return
        if (s.puzzle.getOrElse(idx) { 0 } != 0) return // given cell ignored
        val snapshot = pushSnapshot(s)
        val newEntries = s.entries.copyOf()
        val newNotes = s.notes.copyOf()
        if (s.notesMode) {
            newNotes[idx] = Notes.toggle(newNotes[idx], digit)
        } else {
            newEntries[idx] = digit
            newNotes[idx] = 0
            val cleaned = Notes.autoClean(newNotes, idx, digit)
            for (i in 0 until 81) newNotes[i] = cleaned[i]
        }
        _state.value = s.copy(
            entries = newEntries,
            notes = newNotes,
            undoStack = s.undoStack + snapshot,
        )
        checkCompletion()
    }

    fun clearCell() {
        markUserActed()
        val s = _state.value
        if (s.completed) return
        val idx = s.selected
        if (idx !in 0 until 81) return
        if (s.puzzle.getOrElse(idx) { 0 } != 0) return // given ignored
        val snapshot = pushSnapshot(s)
        val newEntries = s.entries.copyOf()
        val newNotes = s.notes.copyOf()
        newEntries[idx] = 0
        newNotes[idx] = 0
        _state.value = s.copy(
            entries = newEntries,
            notes = newNotes,
            undoStack = s.undoStack + snapshot,
        )
        // completion cannot be achieved by clearing; no check needed
    }

    fun toggleNotesMode() {
        markUserActed()
        val s = _state.value
        if (s.completed) return
        val snapshot = pushSnapshot(s)
        _state.value = s.copy(
            notesMode = !s.notesMode,
            undoStack = s.undoStack + snapshot,
        )
    }

    fun undo() {
        markUserActed()
        val s = _state.value
        if (s.completed) return
        if (s.undoStack.isEmpty()) return
        val last = s.undoStack.last()
        val newStack = s.undoStack.dropLast(1)
        // Board state only: the timer's paused/elapsed/startedAtMs must keep
        // their current values so time spent off the board is not rewound.
        _state.value = s.copy(
            entries = last.entries.copyOf(),
            notes = last.notes.copyOf(),
            selected = last.selected,
            notesMode = last.notesMode,
            undoStack = newStack,
        )
    }

    fun hint() {
        markUserActed()
        val s = _state.value
        if (s.completed) return
        val target = HintEngine.nextHint(s.puzzle, s.entries, s.solution, preferred = s.selected) ?: return
        val digit = s.solution.getOrElse(target) { 0 }
        if (digit !in 1..9) return
        val snapshot = pushSnapshot(s)
        val newEntries = s.entries.copyOf()
        val newNotes = s.notes.copyOf()
        newEntries[target] = digit
        newNotes[target] = 0
        val cleaned = Notes.autoClean(newNotes, target, digit)
        for (i in 0 until 81) newNotes[i] = cleaned[i]
        _state.value = s.copy(
            entries = newEntries,
            notes = newNotes,
            selected = target,
            undoStack = s.undoStack + snapshot,
        )
        checkCompletion()
    }

    fun pause() {
        val s = _state.value
        if (s.paused || s.completed) return
        // Before the persisted game has been resolved the board is only a
        // transient seed: backgrounding the app must not write it over the
        // saved game. An explicit start or a user action means the board is
        // already the player's, so pausing is safe even mid-resolution.
        if (!restoredResolved && !explicitlyStarted && !userActed) return
        val now = clock.millis()
        val elapsed = now - s.startedAtMs
        _state.value = s.copy(paused = true, elapsedMs = elapsed)
        viewModelScope.launch {
            runCatching {
                repo.save(
                    _state.value.difficulty,
                    _state.value.puzzle,
                    _state.value.entries,
                    _state.value.notes.toIntArray(),
                    _state.value.elapsedMs,
                    _state.value.startedAtMs,
                    _state.value.completed,
                    _state.value.selected,
                )
            }
        }
    }

    fun resume() {
        val s = _state.value
        if (!s.paused || s.completed) return
        // Lifecycle-driven: resuming is not a board interaction, so it must not
        // mark the game as user-acted (that would block a pending restore on the
        // Continue path).
        val now = clock.millis()
        _state.value = s.copy(paused = false, startedAtMs = now - s.elapsedMs)
    }

    fun restart() {
        markUserActed()
        val s = _state.value
        _state.value = s.copy(
            entries = IntArray(81),
            notes = Array(81) { 0 },
            selected = s.puzzle.indexOfFirst { it == 0 }.coerceAtLeast(0),
            notesMode = false,
            elapsedMs = 0L,
            startedAtMs = clock.millis(),
            paused = false,
            undoStack = emptyList(),
            completed = false,
            isNewBest = false,
        )
    }

    private fun checkCompletion() {
        val s = _state.value
        if (s.completed) return
        // `entries` holds player digits only: given cells are immutable and stay
        // 0 there, so completion must be judged over the merged grid.
        val grid = IntArray(81) { i -> if (s.puzzle[i] != 0) s.puzzle[i] else s.entries[i] }
        if (!SudokuRules.isSolved(grid, s.solution)) return
        val now = clock.millis()
        val elapsed = if (s.paused) s.elapsedMs else now - s.startedAtMs
        val previousBest = cachedStats.bestMs[s.difficulty.name]
        val isNewBest = !statsFailed && (previousBest == null || elapsed < previousBest)
        _state.value = s.copy(completed = true, paused = true, elapsedMs = elapsed, isNewBest = isNewBest)
        viewModelScope.launch {
            runCatching { statsRepo.recordCompletion(s.difficulty, elapsed) }
        }
        viewModelScope.launch {
            runCatching { repo.clear() }
        }
    }

    private fun IntArray.ensureSize(size: Int): IntArray {
        if (this.size == size) return this
        val result = IntArray(size)
        for (i in 0 until minOf(this.size, size)) result[i] = this[i]
        return result
    }
}

// Extension for Array<NoteMask> -> IntArray
private fun Array<NoteMask>.toIntArray(): IntArray {
    val result = IntArray(size)
    for (i in indices) result[i] = this[i]
    return result
}
