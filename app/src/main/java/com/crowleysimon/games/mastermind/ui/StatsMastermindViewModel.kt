package com.crowleysimon.games.mastermind.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.mastermind.data.StatsMastermind
import com.crowleysimon.games.mastermind.data.StatsMastermindRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StatsMastermindViewModel @Inject constructor(
    repository: StatsMastermindRepository,
) : ViewModel() {
    val stats: StateFlow<StatsMastermind> = repository.stats.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StatsMastermind(),
    )
}
