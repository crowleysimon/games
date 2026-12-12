package com.crowleysimon.games.memory.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.memory.data.MemoryRepository
import com.crowleysimon.games.memory.data.SavedMemory
import com.crowleysimon.games.memory.data.StatsMemoryRepository
import com.crowleysimon.games.memory.engine.MemoryBoard
import com.crowleysimon.games.memory.engine.MemoryRules
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MemoryUiState(
    val board: MemoryBoard = MemoryRules.newBoard(),
    val cursorIndex: Int = 0,
    val moves: Int = 0,
    val started: Boolean = false,
)

@HiltViewModel
class MemoryViewModel @Inject constructor(
    private val repository: MemoryRepository,
    private val statsRepository: StatsMemoryRepository,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(MemoryUiState(board = MemoryRules.newBoard(random)))
    val state: StateFlow<MemoryUiState> = _state.asStateFlow()

    private var resumed = false
    private var startedRecorded = false
    private var hideJob: Job? = null

    fun ensureResumed(startNew: Boolean) {
        if (resumed && !startNew) return
        resumed = true
        viewModelScope.launch {
            if (startNew) {
                startFreshGame()
                return@launch
            }
            val saved = repository.saved.first()
            if (saved != null && saved.values.size == MemoryRules.CELL_COUNT) {
                startedRecorded = saved.moves > 0
                _state.value = MemoryUiState(
                    board = MemoryBoard(values = saved.values, matched = saved.matched),
                    cursorIndex = 0,
                    moves = saved.moves,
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

    fun moveCursor(dRow: Int, dCol: Int) {
        _state.update { current ->
            val row = Math.floorMod(current.cursorIndex / MemoryRules.SIZE + dRow, MemoryRules.SIZE)
            val col = Math.floorMod(current.cursorIndex % MemoryRules.SIZE + dCol, MemoryRules.SIZE)
            current.copy(cursorIndex = row * MemoryRules.SIZE + col)
        }
    }

    fun selectAndFlip(index: Int) {
        _state.update { it.copy(cursorIndex = index) }
        flipAtCursor()
    }

    fun flipAtCursor() {
        hideJob?.cancel()
        val current = _state.value
        val result = MemoryRules.flip(current.board, current.cursorIndex)
        if (result.board == current.board) return

        val nextMoves = if (result.countedMove) current.moves + 1 else current.moves
        val started = current.started || result.board.revealed.isNotEmpty() || nextMoves > 0
        _state.value = current.copy(
            board = result.board,
            moves = nextMoves,
            started = started,
        )

        if (result.board.revealed.size == 2) {
            hideJob = viewModelScope.launch {
                delay(750L)
                _state.update { it.copy(board = MemoryRules.hideMismatched(it.board)) }
            }
        }

        if (result.countedMove) {
            persist()
        }

        viewModelScope.launch {
            if (started && !startedRecorded) {
                startedRecorded = true
                statsRepository.recordStarted()
            }
            if (result.board.won && !current.board.won) {
                statsRepository.recordWin(nextMoves)
            }
        }
    }

    private suspend fun startFreshGame() {
        hideJob?.cancel()
        startedRecorded = false
        _state.value = MemoryUiState(board = MemoryRules.newBoard(random))
        repository.clear()
    }

    private fun persist() {
        val current = _state.value
        if (!current.started) return
        viewModelScope.launch {
            repository.save(
                SavedMemory(
                    values = current.board.values,
                    matched = current.board.matched,
                    moves = current.moves,
                    won = current.board.won,
                ),
            )
        }
    }
}
