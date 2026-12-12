package com.crowleysimon.games.lightsout.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.lightsout.data.LightsOutRepository
import com.crowleysimon.games.lightsout.data.SavedLightsOut
import com.crowleysimon.games.lightsout.data.StatsLightsOutRepository
import com.crowleysimon.games.lightsout.engine.LightsOutRules
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LightsOutUiState(
    val cells: List<Boolean> = List(LightsOutRules.CELL_COUNT) { false },
    val cursorIndex: Int = CENTER_CELL,
    val moves: Int = 0,
    val won: Boolean = false,
    val canUndo: Boolean = false,
    val started: Boolean = false,
) {
    val litCount: Int get() = LightsOutRules.litCount(cells)

    companion object {
        const val CENTER_CELL = 12
    }
}

@HiltViewModel
class LightsOutViewModel @Inject constructor(
    private val repository: LightsOutRepository,
    private val statsRepository: StatsLightsOutRepository,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(LightsOutUiState())
    val state: StateFlow<LightsOutUiState> = _state.asStateFlow()

    private var initialCells: List<Boolean> = List(LightsOutRules.CELL_COUNT) { false }
    private val undoStack = ArrayDeque<Pair<List<Boolean>, Int>>()
    private var resumed = false
    private var startedRecorded = false

    fun ensureResumed(startNew: Boolean) {
        if (resumed && !startNew) return
        resumed = true
        viewModelScope.launch {
            if (startNew) {
                startFreshGame()
                return@launch
            }
            val saved = repository.saved.first()
            if (saved != null && saved.cells.size == LightsOutRules.CELL_COUNT) {
                initialCells = saved.initialCells.takeIf { it.size == LightsOutRules.CELL_COUNT } ?: saved.cells
                undoStack.clear()
                startedRecorded = saved.moves > 0
                _state.value = LightsOutUiState(
                    cells = saved.cells,
                    cursorIndex = LightsOutUiState.CENTER_CELL,
                    moves = saved.moves,
                    won = saved.won,
                    canUndo = false,
                    started = saved.moves > 0,
                )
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

    fun moveCursor(dRow: Int, dCol: Int) {
        _state.update { current ->
            val row = Math.floorMod(current.cursorIndex / LightsOutRules.SIZE + dRow, LightsOutRules.SIZE)
            val col = Math.floorMod(current.cursorIndex % LightsOutRules.SIZE + dCol, LightsOutRules.SIZE)
            current.copy(cursorIndex = row * LightsOutRules.SIZE + col)
        }
    }

    fun selectAndToggle(index: Int) {
        _state.update { it.copy(cursorIndex = index) }
        toggleAtCursor()
    }

    fun toggleAtCursor() {
        val current = _state.value
        if (current.won) return
        val nextCells = LightsOutRules.toggle(current.cells, current.cursorIndex)
        undoStack.addLast(current.cells to current.moves)
        val nextMoves = current.moves + 1
        val won = LightsOutRules.isSolved(nextCells)
        _state.value = current.copy(
            cells = nextCells,
            moves = nextMoves,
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

    private suspend fun startFreshGame() {
        val board = LightsOutRules.newBoard(random)
        initialCells = board
        undoStack.clear()
        startedRecorded = false
        _state.value = LightsOutUiState(
            cells = board,
            cursorIndex = LightsOutUiState.CENTER_CELL,
            moves = 0,
            won = false,
            canUndo = false,
            started = false,
        )
        repository.clear()
    }

    private fun persist() {
        val current = _state.value
        if (!current.started) return
        viewModelScope.launch {
            repository.save(
                SavedLightsOut(
                    cells = current.cells,
                    initialCells = initialCells,
                    moves = current.moves,
                    won = current.won,
                ),
            )
        }
    }
}
