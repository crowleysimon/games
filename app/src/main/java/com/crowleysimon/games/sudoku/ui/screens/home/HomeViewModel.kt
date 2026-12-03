package com.crowleysimon.games.sudoku.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.data.GameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class SudokuHomeViewModel @Inject constructor(
    gameRepository: GameRepository,
) : ViewModel() {

    val hasSavedGame: StateFlow<Boolean> = gameRepository.hasSavedGame
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
}
