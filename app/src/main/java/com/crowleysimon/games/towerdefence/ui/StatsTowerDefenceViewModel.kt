package com.crowleysimon.games.towerdefence.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.towerdefence.data.StatsTowerDefence
import com.crowleysimon.games.towerdefence.data.StatsTowerDefenceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StatsTowerDefenceViewModel @Inject constructor(
    statsRepository: StatsTowerDefenceRepository,
) : ViewModel() {
    val stats: StateFlow<StatsTowerDefence> = statsRepository.stats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsTowerDefence(),
    )
}
