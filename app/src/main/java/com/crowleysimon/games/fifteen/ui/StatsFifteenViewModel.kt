package com.crowleysimon.games.fifteen.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.fifteen.data.StatsFifteen
import com.crowleysimon.games.fifteen.data.StatsFifteenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StatsFifteenViewModel @Inject constructor(
    repository: StatsFifteenRepository,
) : ViewModel() {
    val stats: StateFlow<StatsFifteen> = repository.stats.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StatsFifteen(),
    )
}
