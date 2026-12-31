package com.crowleysimon.games.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

/**
 * The Stats screen's state.
 *
 * The screen is read-only, so there are no intents: it mirrors
 * [StatsRepository.stats] into a [StateFlow] seeded with an empty [Stats] so the
 * first frame already renders the empty state instead of flashing a loading
 * placeholder. Collection happens in [viewModelScope], so it is cancelled with
 * the ViewModel and no collector outlives the screen.
 */
@HiltViewModel
class StatsViewModel @Inject constructor(
    statsRepository: StatsRepository,
) : ViewModel() {

    /** A failed read is not evidence of zero completions. */
    val readFailed = MutableStateFlow(false)

    val stats: StateFlow<Stats> = statsRepository.stats
        .onEach { readFailed.value = false }
        .catch { readFailed.value = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Stats())
}
