package com.crowleysimon.games.snake.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.snake.data.SavedSnake
import com.crowleysimon.games.snake.data.SnakeRepository
import com.crowleysimon.games.snake.data.StatsSnakeRepository
import com.crowleysimon.games.snake.engine.SnakeBoard
import com.crowleysimon.games.snake.engine.SnakeDirection
import com.crowleysimon.games.snake.engine.SnakeRules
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

data class SnakeUiState(
    val board: SnakeBoard = SnakeRules.newBoard(),
    val bestScore: Int = 0,
    val running: Boolean = false,
    val started: Boolean = false,
)

@HiltViewModel
class SnakeViewModel @Inject constructor(
    private val repository: SnakeRepository,
    private val statsRepository: StatsSnakeRepository,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(SnakeUiState(board = SnakeRules.newBoard(random)))
    val state: StateFlow<SnakeUiState> = _state.asStateFlow()

    private val directionQueue = ArrayDeque<SnakeDirection>()
    private var resumed = false
    private var loopJob: Job? = null
    private var startedRecorded = false

    init {
        viewModelScope.launch {
            statsRepository.stats.collect { stats ->
                _state.update { it.copy(bestScore = maxOf(it.bestScore, stats.highScore)) }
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
            if (saved != null && saved.snake.isNotEmpty() && !saved.gameOver) {
                startedRecorded = true
                _state.update {
                    it.copy(
                        board = SnakeBoard(
                            snake = saved.snake,
                            direction = saved.direction,
                            food = saved.food,
                            score = saved.score,
                            gameOver = saved.gameOver,
                        ),
                        running = false,
                        started = true,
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

    fun steer(direction: SnakeDirection) {
        val current = _state.value
        if (current.board.gameOver) return
        val lastPlanned = directionQueue.lastOrNull() ?: current.board.direction
        if (!direction.isOpposite(lastPlanned) && direction != lastPlanned && directionQueue.size < 2) {
            directionQueue.addLast(direction)
        }
        if (!current.running) {
            setRunning(true)
        }
    }

    fun togglePause() {
        val current = _state.value
        if (current.board.gameOver) {
            newGame()
            return
        }
        setRunning(!current.running)
    }

    fun pause() {
        setRunning(false)
    }

    private fun setRunning(running: Boolean) {
        val current = _state.value
        if (current.board.gameOver && running) return
        _state.update { it.copy(running = running, started = it.started || running) }
        if (running) {
            if (!startedRecorded) {
                startedRecorded = true
                viewModelScope.launch {
                    statsRepository.recordStarted()
                    statsRepository.recordProgress(current.board.score, current.board.snake.size)
                }
            }
            startLoop()
        } else {
            loopJob?.cancel()
            loopJob = null
            persist()
        }
    }

    fun stepOnce() {
        val current = _state.value
        if (current.board.gameOver) return
        val nextDir = if (directionQueue.isNotEmpty()) directionQueue.removeFirst() else null
        val nextBoard = SnakeRules.step(current.board, nextDir, random)
        val ate = nextBoard.score > current.board.score
        val best = maxOf(current.bestScore, nextBoard.score)
        _state.value = current.copy(
            board = nextBoard,
            bestScore = best,
            running = if (nextBoard.gameOver) false else current.running,
            started = true,
        )
        if (nextBoard.gameOver) {
            loopJob?.cancel()
            loopJob = null
        }
        if (ate || nextBoard.gameOver) {
            persist()
            viewModelScope.launch {
                statsRepository.recordProgress(nextBoard.score, nextBoard.snake.size)
            }
        }
    }

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = viewModelScope.launch {
            while (true) {
                val speedMs = maxOf(105L, 180L - (_state.value.board.score / 20) * 5L)
                delay(speedMs)
                if (!_state.value.running || _state.value.board.gameOver) break
                stepOnce()
            }
        }
    }

    private suspend fun startFreshGame() {
        loopJob?.cancel()
        loopJob = null
        directionQueue.clear()
        startedRecorded = false
        val board = SnakeRules.newBoard(random)
        _state.update { it.copy(board = board, running = false, started = false) }
        repository.clear()
    }

    private fun persist() {
        val current = _state.value
        if (!current.started) return
        viewModelScope.launch {
            repository.save(
                SavedSnake(
                    snake = current.board.snake,
                    direction = current.board.direction,
                    food = current.board.food,
                    score = current.board.score,
                    gameOver = current.board.gameOver,
                ),
            )
        }
    }
}
