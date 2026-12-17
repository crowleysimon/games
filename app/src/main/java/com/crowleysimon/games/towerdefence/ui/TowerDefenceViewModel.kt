package com.crowleysimon.games.towerdefence.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.towerdefence.data.SavedTowerDefence
import com.crowleysimon.games.towerdefence.data.StatsTowerDefenceRepository
import com.crowleysimon.games.towerdefence.data.TowerDefenceRepository
import com.crowleysimon.games.towerdefence.engine.TowerDefenceBoard
import com.crowleysimon.games.towerdefence.engine.TowerDefenceRules
import com.crowleysimon.games.towerdefence.engine.TowerType
import com.crowleysimon.games.towerdefence.engine.WavePhase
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

enum class TowerDefenceNotice {
    NOT_ENOUGH_GOLD,
    PATH_BLOCKED,
    MAX_LEVEL,
}

data class TowerDefenceUiState(
    val board: TowerDefenceBoard = TowerDefenceRules.newBoard(),
    val cursor: Int = TowerDefenceRules.layoutById(0).defaultCursor,
    val selectedTowerType: TowerType = TowerType.ARCHER,
    val fastForward: Boolean = false,
    val running: Boolean = false,
    val started: Boolean = false,
    val bestWave: Int = 0,
    val bestScore: Int = 0,
    val notice: TowerDefenceNotice? = null,
)

@HiltViewModel
class TowerDefenceViewModel @Inject constructor(
    private val repository: TowerDefenceRepository,
    private val statsRepository: StatsTowerDefenceRepository,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(TowerDefenceUiState())
    val state: StateFlow<TowerDefenceUiState> = _state.asStateFlow()

    private var resumed = false
    private var loopJob: Job? = null
    private var startedRecorded = false
    private var recordedKills = 0

    init {
        viewModelScope.launch {
            statsRepository.stats.collect { stats ->
                _state.update {
                    it.copy(
                        bestScore = maxOf(it.bestScore, stats.highScore),
                        bestWave = maxOf(it.bestWave, stats.bestWave),
                    )
                }
            }
        }
    }

    fun ensureResumed(startNew: Boolean) {
        if (resumed && !startNew) return
        resumed = true
        viewModelScope.launch {
            if (startNew) {
                startFreshGame(excludeLayoutId = _state.value.board.layoutId)
                return@launch
            }
            val saved = repository.saved.first()
            if (saved != null && !saved.gameOver) {
                startedRecorded = true
                recordedKills = saved.kills
                val layout = TowerDefenceRules.layoutById(saved.layoutId)
                _state.update {
                    it.copy(
                        board = TowerDefenceBoard(
                            layoutId = layout.id,
                            wave = saved.wave,
                            phase = saved.phase,
                            gold = saved.gold,
                            lives = saved.lives,
                            score = saved.score,
                            kills = saved.kills,
                            towers = saved.towers.associateBy { t -> t.cell },
                            enemies = saved.enemies,
                            spawnQueue = saved.spawnQueue,
                            spawnCooldown = saved.spawnCooldown,
                            nextEnemyId = saved.nextEnemyId,
                            gameOver = saved.gameOver,
                        ),
                        cursor = saved.cursor.coerceIn(0, TowerDefenceRules.CELLS - 1),
                        selectedTowerType = saved.selectedTowerType,
                        fastForward = saved.fastForward,
                        running = false,
                        started = true,
                        notice = null,
                    )
                }
            } else {
                startFreshGame(excludeLayoutId = null)
            }
        }
    }

    fun newGame() {
        resumed = true
        val previousLayoutId = _state.value.board.layoutId
        viewModelScope.launch { startFreshGame(excludeLayoutId = previousLayoutId) }
    }

    fun moveCursor(dRow: Int, dCol: Int) {
        _state.update { current ->
            val row = (current.cursor / TowerDefenceRules.SIZE + dRow + TowerDefenceRules.SIZE) % TowerDefenceRules.SIZE
            val col = (current.cursor % TowerDefenceRules.SIZE + dCol + TowerDefenceRules.SIZE) % TowerDefenceRules.SIZE
            current.copy(cursor = row * TowerDefenceRules.SIZE + col, notice = null)
        }
    }

    fun selectCell(cell: Int) {
        if (cell !in 0 until TowerDefenceRules.CELLS) return
        val current = _state.value
        if (current.cursor == cell) {
            activateCursor()
        } else {
            _state.update { it.copy(cursor = cell, notice = null) }
        }
    }

    fun buildAtCursor(type: TowerType) {
        val current = _state.value
        if (current.board.gameOver) return
        val cell = current.cursor
        if (TowerDefenceRules.isPathCell(current.board, cell)) {
            _state.update { it.copy(selectedTowerType = type, notice = TowerDefenceNotice.PATH_BLOCKED) }
            return
        }
        val existing = current.board.towers[cell]
        if (existing != null) {
            _state.update { it.copy(selectedTowerType = type) }
            upgradeAtCursor()
            return
        }
        val nextBoard = TowerDefenceRules.buildTower(current.board, cell, type)
        if (nextBoard == null) {
            _state.update { it.copy(selectedTowerType = type, notice = TowerDefenceNotice.NOT_ENOUGH_GOLD) }
            return
        }
        markStartedIfNeeded()
        _state.update {
            it.copy(
                board = nextBoard,
                selectedTowerType = type,
                started = true,
                notice = null,
            )
        }
        persist()
    }

    fun upgradeAtCursor() {
        val current = _state.value
        if (current.board.gameOver) return
        val tower = current.board.towers[current.cursor] ?: return
        if (tower.upgradeCost() == null) {
            _state.update { it.copy(notice = TowerDefenceNotice.MAX_LEVEL) }
            return
        }
        val nextBoard = TowerDefenceRules.upgradeTower(current.board, current.cursor)
        if (nextBoard == null) {
            _state.update { it.copy(notice = TowerDefenceNotice.NOT_ENOUGH_GOLD) }
            return
        }
        markStartedIfNeeded()
        _state.update { it.copy(board = nextBoard, started = true, notice = null) }
        persist()
    }

    fun sellAtCursor() {
        val current = _state.value
        if (current.board.gameOver) return
        val nextBoard = TowerDefenceRules.sellTower(current.board, current.cursor) ?: return
        _state.update { it.copy(board = nextBoard, notice = null) }
        persist()
    }

    fun activateCursor() {
        val current = _state.value
        if (current.board.gameOver) {
            newGame()
            return
        }
        val cell = current.cursor
        when {
            cell in current.board.towers -> upgradeAtCursor()
            TowerDefenceRules.isBuildable(current.board, cell) -> buildAtCursor(current.selectedTowerType)
            current.board.phase == WavePhase.PREP -> sendNextWave()
            else -> togglePause()
        }
    }

    fun sendWaveOrToggleSpeed() {
        val current = _state.value
        if (current.board.gameOver) {
            newGame()
            return
        }
        if (current.board.phase == WavePhase.PREP) {
            sendNextWave()
        } else if (!current.running) {
            setRunning(true)
        } else {
            _state.update { it.copy(fastForward = !it.fastForward, notice = null) }
            persist()
        }
    }

    fun sendNextWave() {
        val current = _state.value
        if (current.board.gameOver || current.board.phase != WavePhase.PREP) return
        val nextBoard = TowerDefenceRules.startNextWave(current.board)
        if (nextBoard == current.board) return
        markStartedIfNeeded()
        _state.update {
            it.copy(
                board = nextBoard,
                started = true,
                notice = null,
            )
        }
        setRunning(true)
    }

    fun togglePause() {
        val current = _state.value
        if (current.board.gameOver) {
            newGame()
            return
        }
        if (current.board.phase == WavePhase.PREP) {
            sendNextWave()
            return
        }
        setRunning(!current.running)
    }

    fun pause() {
        setRunning(false)
    }

    fun stepOnce() {
        val current = _state.value
        if (current.board.gameOver || current.board.phase != WavePhase.WAVE) return
        val nextBoard = TowerDefenceRules.step(current.board)
        val waveCleared = current.board.phase == WavePhase.WAVE && nextBoard.phase == WavePhase.PREP
        val finished = nextBoard.gameOver
        val shouldKeepRunning = current.running && nextBoard.phase == WavePhase.WAVE && !finished
        val completedWave = if (waveCleared) nextBoard.wave else (nextBoard.wave - 1).coerceAtLeast(0)
        val bestScore = maxOf(current.bestScore, nextBoard.score)
        val bestWave = maxOf(current.bestWave, completedWave)

        _state.value = current.copy(
            board = nextBoard,
            bestScore = bestScore,
            bestWave = bestWave,
            running = shouldKeepRunning,
            started = true,
        )

        if (!shouldKeepRunning) {
            loopJob?.cancel()
            loopJob = null
        }

        if (waveCleared || finished) {
            persist()
            val killsDelta = (nextBoard.kills - recordedKills).coerceAtLeast(0)
            recordedKills = nextBoard.kills
            viewModelScope.launch {
                statsRepository.recordProgress(
                    score = nextBoard.score,
                    wave = completedWave,
                    killsDelta = killsDelta,
                )
            }
        }
    }

    private fun setRunning(running: Boolean) {
        val current = _state.value
        if (running && (current.board.gameOver || current.board.phase != WavePhase.WAVE)) return
        _state.update { it.copy(running = running, notice = null) }
        if (running) {
            startLoop()
        } else {
            loopJob?.cancel()
            loopJob = null
            persist()
        }
    }

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = viewModelScope.launch {
            while (true) {
                val tickMs = if (_state.value.fastForward) 130L else 260L
                delay(tickMs)
                val s = _state.value
                if (!s.running || s.board.gameOver || s.board.phase != WavePhase.WAVE) break
                stepOnce()
            }
        }
    }

    private fun markStartedIfNeeded() {
        if (startedRecorded) return
        startedRecorded = true
        viewModelScope.launch {
            statsRepository.recordStarted()
        }
    }

    private suspend fun startFreshGame(excludeLayoutId: Int?) {
        loopJob?.cancel()
        loopJob = null
        startedRecorded = false
        recordedKills = 0
        val board = TowerDefenceRules.newRandomBoard(random, excludeLayoutId)
        _state.update {
            it.copy(
                board = board,
                cursor = board.layout.defaultCursor,
                selectedTowerType = TowerType.ARCHER,
                fastForward = false,
                running = false,
                started = false,
                notice = null,
            )
        }
        repository.clear()
    }

    private fun persist() {
        val current = _state.value
        if (!current.started) return
        viewModelScope.launch {
            repository.save(
                SavedTowerDefence(
                    layoutId = current.board.layoutId,
                    wave = current.board.wave,
                    phase = current.board.phase,
                    gold = current.board.gold,
                    lives = current.board.lives,
                    score = current.board.score,
                    kills = current.board.kills,
                    towers = current.board.towers.values.toList(),
                    enemies = current.board.enemies,
                    spawnQueue = current.board.spawnQueue,
                    spawnCooldown = current.board.spawnCooldown,
                    nextEnemyId = current.board.nextEnemyId,
                    cursor = current.cursor,
                    selectedTowerType = current.selectedTowerType,
                    fastForward = current.fastForward,
                    gameOver = current.board.gameOver,
                ),
            )
        }
    }
}
