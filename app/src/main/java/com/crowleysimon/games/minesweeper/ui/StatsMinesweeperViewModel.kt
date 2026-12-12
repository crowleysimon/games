package com.crowleysimon.games.minesweeper.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.minesweeper.data.StatsMinesweeper
import com.crowleysimon.games.minesweeper.data.StatsMinesweeperRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StatsMinesweeperViewModel @Inject constructor(
    repository: StatsMinesweeperRepository,
) : ViewModel() {
    val stats: StateFlow<StatsMinesweeper> = repository.stats.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StatsMinesweeper(),
    )
}
