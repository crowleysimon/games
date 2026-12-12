package com.crowleysimon.games.fifteen.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.fifteen.data.FifteenRepository
import com.crowleysimon.games.fifteen.data.SavedFifteen
import com.crowleysimon.games.fifteen.data.StatsFifteenRepository
import com.crowleysimon.games.fifteen.engine.FifteenDirection
import com.crowleysimon.games.fifteen.engine.FifteenRules
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FifteenUiState(
    val cells: List<Int> = FifteenRules.SOLVED,
    val moves: Int = 0,
    val bestMoves: Int? = null,
    val won: Boolean = false,
    val canUndo: Boolean = false,
    val started: Boolean = false,
)

@HiltViewModel
class FifteenViewModel @Inject constructor(
    private val repository: FifteenRepository,
    private val statsRepository: StatsFifteenRepository,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(FifteenUiState())
    val state: StateFlow<FifteenUiState> = _state.asStateFlow()

    private var initialCells: List<Int> = FifteenRules.SOLVED
    private val undoStack = ArrayDeque<Pair<List<Int>, Int>>()
    private var resumed = false
    private var startedRecorded = false

    init {
        viewModelScope.launch {
            statsRepository.stats.collect { stats ->
                _state.update { it.copy(bestMoves = stats.bestMoves) }
            }
        }
    }

    fun ensureResumed(startNew: Boolean) {
        if (resumed && !startNew) return
        resumed = true
        viewModelScope.launch {
            if (startNew) {
                startFreshGame()
                return@launch
            }
            val saved = repository.saved.first()
            if (saved != null && saved.cells.size == FifteenRules.CELL_COUNT) {
                initialCells = saved.initialCells.takeIf { it.size == FifteenRules.CELL_COUNT } ?: saved.cells
                undoStack.clear()
                startedRecorded = saved.moves > 0
                _state.update {
                    it.copy(
                        cells = saved.cells,
                        moves = saved.moves,
                        won = saved.won,
                        canUndo = false,
                        started = saved.moves > 0,
                    )
                }
            } else {
                startFreshGame()
            }
        }
    }

    fun newGame() {
        resumed = true
        viewModelScope.launch { startFreshGame() }
    }

    fun restart() {
        val current = _state.value
        if (current.won) return
        undoStack.clear()
        _state.value = current.copy(
            cells = initialCells,
            moves = 0,
            won = false,
            canUndo = false,
            started = false,
        )
        persist()
    }

    fun slide(direction: FifteenDirection) {
        val current = _state.value
        if (current.won) return
        val nextCells = FifteenRules.slide(current.cells, direction)
        applyMove(current, nextCells)
    }

    fun slideTile(index: Int) {
        val current = _state.value
        if (current.won) return
        val nextCells = FifteenRules.slideTileAt(current.cells, index)
        applyMove(current, nextCells)
    }

    fun undo() {
        val current = _state.value
        if (current.won || undoStack.isEmpty()) return
        val (prevCells, prevMoves) = undoStack.removeLast()
        _state.value = current.copy(
            cells = prevCells,
            moves = prevMoves,
            canUndo = undoStack.isNotEmpty(),
        )
        persist()
    }

    private fun applyMove(current: FifteenUiState, nextCells: List<Int>) {
        if (nextCells == current.cells) return
        undoStack.addLast(current.cells to current.moves)
        val nextMoves = current.moves + 1
        val won = FifteenRules.isSolved(nextCells)
        val best = if (won) {
            current.bestMoves?.let { minOf(it, nextMoves) } ?: nextMoves
        } else {
            current.bestMoves
        }
        _state.value = current.copy(
            cells = nextCells,
            moves = nextMoves,
            bestMoves = best,
            won = won,
            canUndo = true,
            started = true,
        )
        persist()
        viewModelScope.launch {
            if (!startedRecorded) {
                startedRecorded = true
                statsRepository.recordStarted()
            }
            if (won) {
                statsRepository.recordWin(nextMoves)
            }
        }
    }

    private suspend fun startFreshGame() {
        val board = FifteenRules.newBoard(random)
        initialCells = board
        undoStack.clear()
        startedRecorded = false
        _state.update {
            it.copy(
                cells = board,
                moves = 0,
                won = false,
                canUndo = false,
                started = false,
            )
        }
        repository.clear()
    }

    private fun persist() {
        val current = _state.value
        if (!current.started) return
        viewModelScope.launch {
            repository.save(
                SavedFifteen(
                    cells = current.cells,
                    initialCells = initialCells,
                    moves = current.moves,
                    won = current.won,
                ),
            )
        }
    }
}
