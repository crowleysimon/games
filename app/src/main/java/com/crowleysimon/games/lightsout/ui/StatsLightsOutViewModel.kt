package com.crowleysimon.games.lightsout.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.lightsout.data.StatsLightsOut
import com.crowleysimon.games.lightsout.data.StatsLightsOutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StatsLightsOutViewModel @Inject constructor(
    repository: StatsLightsOutRepository,
) : ViewModel() {
    val stats: StateFlow<StatsLightsOut> = repository.stats.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StatsLightsOut(),
    )
}
