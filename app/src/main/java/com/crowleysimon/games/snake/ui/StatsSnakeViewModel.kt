package com.crowleysimon.games.snake.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.snake.data.StatsSnake
import com.crowleysimon.games.snake.data.StatsSnakeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class StatsSnakeViewModel @Inject constructor(
    repository: StatsSnakeRepository,
) : ViewModel() {
    val stats: StateFlow<StatsSnake> = repository.stats.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StatsSnake(),
    )
}
