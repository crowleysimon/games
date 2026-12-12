package com.crowleysimon.games.mastermind.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.mastermind.data.MastermindRepository
import com.crowleysimon.games.mastermind.data.SavedMastermind
import com.crowleysimon.games.mastermind.data.StatsMastermindRepository
import com.crowleysimon.games.mastermind.engine.MastermindGuess
import com.crowleysimon.games.mastermind.engine.MastermindRules
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MastermindUiState(
    val secret: List<Int> = emptyList(),
    val guesses: List<MastermindGuess> = emptyList(),
    val currentInput: List<Int> = emptyList(),
    val won: Boolean = false,
    val lost: Boolean = false,
) {
    val gameOver: Boolean get() = won || lost
    val started: Boolean get() = guesses.isNotEmpty()
    val canSubmit: Boolean get() = !gameOver && currentInput.size == MastermindRules.CODE_LENGTH
}

@HiltViewModel
class MastermindViewModel @Inject constructor(
    private val repository: MastermindRepository,
    private val statsRepository: StatsMastermindRepository,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(MastermindUiState(secret = MastermindRules.newSecret(random)))
    val state: StateFlow<MastermindUiState> = _state.asStateFlow()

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
            if (saved != null && saved.secret.size == MastermindRules.CODE_LENGTH) {
                startedRecorded = saved.guesses.isNotEmpty()
                _state.value = MastermindUiState(
                    secret = saved.secret,
                    guesses = saved.guesses,
                    won = saved.won,
                    lost = saved.lost,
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

    fun appendDigit(digit: Int) {
        if (digit !in MastermindRules.MIN_DIGIT..MastermindRules.MAX_DIGIT) return
        _state.update { current ->
            if (current.gameOver || current.currentInput.size >= MastermindRules.CODE_LENGTH) return@update current
            current.copy(currentInput = current.currentInput + digit)
        }
    }

    fun backspace() {
        _state.update { current ->
            if (current.gameOver || current.currentInput.isEmpty()) return@update current
            current.copy(currentInput = current.currentInput.dropLast(1))
        }
    }

    fun submitGuess() {
        val current = _state.value
        if (!current.canSubmit) return
        val result = MastermindRules.evaluate(current.secret, current.currentInput)
        val nextGuesses = current.guesses + result
        val won = result.exact == MastermindRules.CODE_LENGTH
        val lost = !won && nextGuesses.size >= MastermindRules.MAX_GUESSES
        _state.value = current.copy(
            guesses = nextGuesses,
            currentInput = emptyList(),
            won = won,
            lost = lost,
        )
        persist()
        viewModelScope.launch {
            if (!startedRecorded) {
                startedRecorded = true
                statsRepository.recordStarted()
            }
            if (won) {
                statsRepository.recordWin(nextGuesses.size)
            }
        }
    }

    private suspend fun startFreshGame() {
        startedRecorded = false
        _state.value = MastermindUiState(secret = MastermindRules.newSecret(random))
        repository.clear()
    }

    private fun persist() {
        val current = _state.value
        if (!current.started) return
        viewModelScope.launch {
            repository.save(
                SavedMastermind(
                    secret = current.secret,
                    guesses = current.guesses,
                    won = current.won,
                    lost = current.lost,
                ),
            )
        }
    }
}
