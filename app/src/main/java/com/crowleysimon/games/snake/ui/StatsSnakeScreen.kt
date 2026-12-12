package com.crowleysimon.games.snake.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.crowleysimon.games.R
import com.crowleysimon.games.snake.data.StatsSnake
import com.crowleysimon.games.ui.components.SimpleStatItem
import com.crowleysimon.games.ui.components.SimpleStatsScreen

@Composable
fun StatsSnakeScreen(
    viewModel: StatsSnakeViewModel,
    modifier: Modifier = Modifier,
) {
    val stats by viewModel.stats.collectAsState()
    SimpleStatsScreen(
        title = stringResource(R.string.title_snake_stats),
        emptyMessage = stringResource(R.string.snake_stats_empty),
        isEmpty = stats == StatsSnake(),
        rows = listOf(
            SimpleStatItem("best", stringResource(R.string.game_2048_stats_row, stringResource(R.string.snake_stats_best_score), stats.highScore.toString())),
            SimpleStatItem("played", stringResource(R.string.game_2048_stats_row, stringResource(R.string.snake_stats_played), stats.gamesPlayed.toString())),
            SimpleStatItem("length", stringResource(R.string.game_2048_stats_row, stringResource(R.string.snake_stats_best_length), stats.bestLength.toString())),
        ),
        modifier = modifier,
    )
}
