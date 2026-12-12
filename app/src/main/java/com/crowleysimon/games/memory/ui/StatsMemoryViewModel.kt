package com.crowleysimon.games.memory.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.memory.data.StatsMemory
import com.crowleysimon.games.memory.data.StatsMemoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StatsMemoryViewModel @Inject constructor(
    repository: StatsMemoryRepository,
) : ViewModel() {
    val stats: StateFlow<StatsMemory> = repository.stats.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StatsMemory(),
    )
}
