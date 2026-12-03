package com.crowleysimon.games.game2048.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Repository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class Stats2048ViewModel @Inject constructor(
    repository: Stats2048Repository,
) : ViewModel() {
    val stats: StateFlow<Stats2048> = repository.stats
        .stateIn(viewModelScope, SharingStarted.Eagerly, Stats2048())
}
