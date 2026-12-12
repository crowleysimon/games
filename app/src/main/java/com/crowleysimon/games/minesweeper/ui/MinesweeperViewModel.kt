package com.crowleysimon.games.minesweeper.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.minesweeper.data.MinesweeperRepository
import com.crowleysimon.games.minesweeper.data.SavedMinesweeper
import com.crowleysimon.games.minesweeper.data.StatsMinesweeperRepository
import com.crowleysimon.games.minesweeper.engine.MinesweeperBoard
import com.crowleysimon.games.minesweeper.engine.MinesweeperRules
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

data class MinesweeperUiState(
    val board: MinesweeperBoard = MinesweeperRules.newBoard(),
    val cursorIndex: Int = CENTER_CELL,
    val elapsedMs: Long = 0L,
    val started: Boolean = false,
) {
    companion object {
        const val CENTER_CELL = 40
    }
}

@HiltViewModel
class MinesweeperViewModel @Inject constructor(
    private val repository: MinesweeperRepository,
    private val statsRepository: StatsMinesweeperRepository,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(MinesweeperUiState())
    val state: StateFlow<MinesweeperUiState> = _state.asStateFlow()

    private var resumed = false
    private var paused = false
    private var timerJob: Job? = null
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
            if (saved != null && saved.mines.size == MinesweeperRules.CELL_COUNT) {
                val board = MinesweeperBoard(
                    mines = saved.mines,
                    revealed = saved.revealed,
                    flagged = saved.flagged,
                    adjacent = saved.adjacent,
                    generated = saved.generated,
                    won = saved.won,
                    lost = saved.lost,
                )
                startedRecorded = board.generated
                _state.value = MinesweeperUiState(
                    board = board,
                    cursorIndex = MinesweeperUiState.CENTER_CELL,
                    elapsedMs = saved.elapsedMs,
                    started = board.generated,
                )
                updateTimer()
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
            val row = Math.floorMod(current.cursorIndex / MinesweeperRules.SIZE + dRow, MinesweeperRules.SIZE)
            val col = Math.floorMod(current.cursorIndex % MinesweeperRules.SIZE + dCol, MinesweeperRules.SIZE)
            current.copy(cursorIndex = row * MinesweeperRules.SIZE + col)
        }
    }

    fun selectAndReveal(index: Int) {
        _state.update { it.copy(cursorIndex = index) }
        revealAtCursor()
    }

    fun revealAtCursor() {
        val current = _state.value
        val nextBoard = MinesweeperRules.reveal(current.board, current.cursorIndex, random)
        if (nextBoard == current.board) return

        val firstReveal = !current.started && nextBoard.generated
        _state.value = current.copy(board = nextBoard, started = nextBoard.generated)
        updateTimer()
        persist()

        viewModelScope.launch {
            if (firstReveal && !startedRecorded) {
                startedRecorded = true
                statsRepository.recordStarted()
            }
            if (nextBoard.won && !current.board.won) {
                statsRepository.recordWin(_state.value.elapsedMs)
            }
        }
    }

    fun toggleFlagAtCursor() {
        val current = _state.value
        val nextBoard = MinesweeperRules.toggleFlag(current.board, current.cursorIndex)
        if (nextBoard == current.board) return
        _state.value = current.copy(board = nextBoard)
        persist()
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
        updateTimer()
        if (isPaused) persist()
    }

    private suspend fun startFreshGame() {
        startedRecorded = false
        _state.value = MinesweeperUiState(board = MinesweeperRules.newBoard())
        timerJob?.cancel()
        repository.clear()
    }

    private fun updateTimer() {
        val current = _state.value
        val shouldRun = current.started && !current.board.gameOver && !paused
        if (!shouldRun) {
            timerJob?.cancel()
            timerJob = null
            return
        }
        if (timerJob?.isActive == true) return
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                _state.update { it.copy(elapsedMs = it.elapsedMs + 1_000L) }
                persist()
            }
        }
    }

    private fun persist() {
        val current = _state.value
        if (!current.started && current.board.flagged.none { it }) return
        viewModelScope.launch {
            repository.save(
                SavedMinesweeper(
                    mines = current.board.mines,
                    revealed = current.board.revealed,
                    flagged = current.board.flagged,
                    adjacent = current.board.adjacent,
                    generated = current.board.generated,
                    won = current.board.won,
                    lost = current.board.lost,
                    elapsedMs = current.elapsedMs,
                ),
            )
        }
    }
}
