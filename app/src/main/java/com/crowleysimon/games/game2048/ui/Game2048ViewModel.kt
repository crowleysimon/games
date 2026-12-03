package com.crowleysimon.games.game2048.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.game2048.data.Stats2048Repository
import com.crowleysimon.games.game2048.engine.Direction
import com.crowleysimon.games.game2048.engine.Game2048Rules
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Game2048State(
    val cells: List<Int> = List(Game2048Rules.CELLS) { 0 },
    val score: Int = 0,
    val best: Int = 0,
    val started: Boolean = false,
    /** True once the 2048 win has been recorded for this game. */
    val won: Boolean = false,
    /** True while the one-shot win banner is showing. Never persisted. */
    val showWin: Boolean = false,
    val gameOver: Boolean = false,
    val canUndo: Boolean = false,
    /** False until the one-time saved-game lookup has resolved; input waits. */
    val ready: Boolean = false,
)

@HiltViewModel
class Game2048ViewModel @Inject constructor(
    private val repository: Game2048Repository,
    private val statsRepository: Stats2048Repository,
    private val random: Random,
) : ViewModel() {

    private val _state = MutableStateFlow(
        Game2048State(cells = Game2048Rules.start(random)),
    )
    val state: StateFlow<Game2048State> = _state.asStateFlow()

    private data class Snapshot(val cells: List<Int>, val score: Int)

    private val undoStack = ArrayDeque<Snapshot>()

    private var resolved = false
    private var pendingNewGame = false
    private var entered = false

    // A single conflated writer keeps the save in step with the latest state:
    // concurrent per-intent coroutines could otherwise land out of order and
    // resurrect a stale board (or a dead one) after a newer move.
    private val persistRequests = Channel<Unit>(Channel.CONFLATED)

    init {
        viewModelScope.launch {
            val saved = runCatching { repository.saved.first() }.getOrNull()
            if (saved != null && !resolved) {
                restore(saved)
            }
            resolved = true
            if (pendingNewGame) {
                pendingNewGame = false
                startFresh()
                persistRequests.trySend(Unit)
            }
            _state.update { it.copy(ready = true) }
        }
        viewModelScope.launch {
            for (ignored in persistRequests) persistCurrent()
        }
        viewModelScope.launch {
            statsRepository.stats.collect { stats ->
                _state.update { it.copy(best = stats.bestScore) }
            }
        }
    }

    /**
     * Called when the board screen enters. A hub "new game" starts fresh; a dead
     * in-memory board is replaced; a live in-memory board is left alone.
     */
    fun ensureResumed(startNew: Boolean) {
        if (startNew) {
            if (!resolved) {
                pendingNewGame = true
            } else {
                newGame()
            }
            entered = true
            return
        }
        // Only a re-entry onto a dead in-memory board starts a fresh game; the
        // first entry must keep whatever restore resolved.
        if (entered && _state.value.gameOver) startFresh()
        entered = true
    }

    fun move(direction: Direction) {
        if (!resolved) return
        val current = _state.value
        if (current.gameOver) return

        val result = Game2048Rules.move(current.cells, direction)
        if (!result.moved) return

        val spawned = Game2048Rules.spawn(result.cells, random)
        val score = current.score + result.gained
        val won = current.won || Game2048Rules.maxTile(spawned) >= 2048
        val winNow = !current.won && won
        val gameOver = !Game2048Rules.canMove(spawned)

        undoStack.addLast(Snapshot(current.cells, current.score))
        _state.value = current.copy(
            cells = spawned,
            score = score,
            won = won,
            // One move hides an outstanding win banner; the win itself stays
            // recorded. A win and a dead board on the same move still shows the
            // banner first (the screen renders it before the game-over card).
            showWin = winNow,
            started = true,
            gameOver = gameOver,
            canUndo = true,
        )
        persistRequests.trySend(Unit)

        viewModelScope.launch {
            runCatching { if (!current.started) statsRepository.recordStarted() }
            runCatching { statsRepository.recordProgress(score, Game2048Rules.maxTile(spawned)) }
            if (winNow) runCatching { statsRepository.recordWin() }
        }
    }

    fun undo() {
        val current = _state.value
        if (current.gameOver) return
        val snapshot = undoStack.removeLastOrNull() ?: return

        _state.value = current.copy(
            cells = snapshot.cells,
            score = snapshot.score,
            showWin = false,
            canUndo = undoStack.isNotEmpty(),
        )
        persistRequests.trySend(Unit)
    }

    fun newGame() {
        undoStack.clear()
        if (!resolved) {
            pendingNewGame = true
            return
        }
        startFresh()
        persistRequests.trySend(Unit)
    }

    fun dismissWin() {
        _state.update { it.copy(showWin = false) }
    }

    private fun restore(saved: Saved2048) {
        val gameOver = !Game2048Rules.canMove(saved.cells)
        _state.value = _state.value.copy(
            cells = saved.cells,
            score = saved.score,
            won = saved.won,
            started = true,
            showWin = false,
            gameOver = gameOver,
            canUndo = false,
        )
        undoStack.clear()
        if (gameOver) persistRequests.trySend(Unit)
    }

    private suspend fun persistCurrent() {
        val current = _state.value
        runCatching {
            if (current.started && !current.gameOver) {
                repository.save(
                    Saved2048(
                        cells = current.cells,
                        score = current.score,
                        won = current.won,
                    ),
                )
            } else {
                repository.clear()
            }
        }
    }

    private fun startFresh() {
        undoStack.clear()
        _state.value = Game2048State(
            cells = Game2048Rules.start(random),
            best = _state.value.best,
            ready = true,
        )
    }
}
