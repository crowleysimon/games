package com.crowleysimon.games.sudoku.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.data.GameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class SudokuHomeViewModel @Inject constructor(gameRepository: GameRepository) : ViewModel() {
    /** Null means undecided: replacement must not be silently permitted yet. */
    val savedGameState: StateFlow<Boolean?> = gameRepository.hasSavedGame
        .map { it as Boolean? }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val hasSavedGame: StateFlow<Boolean> = savedGameState
        .map { it == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
}
