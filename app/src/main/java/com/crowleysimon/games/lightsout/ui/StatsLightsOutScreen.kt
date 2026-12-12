package com.crowleysimon.games.lightsout.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.crowleysimon.games.R
import com.crowleysimon.games.lightsout.data.StatsLightsOut
import com.crowleysimon.games.ui.components.SimpleStatItem
import com.crowleysimon.games.ui.components.SimpleStatsScreen

@Composable
fun StatsLightsOutScreen(
    viewModel: StatsLightsOutViewModel,
    modifier: Modifier = Modifier,
) {
    val stats by viewModel.stats.collectAsState()
    val bestText = stats.bestMoves?.toString() ?: stringResource(R.string.stats_no_best_time)
    SimpleStatsScreen(
        title = stringResource(R.string.title_lightsout_stats),
        emptyMessage = stringResource(R.string.lightsout_stats_empty),
        isEmpty = stats == StatsLightsOut(),
        rows = listOf(
            SimpleStatItem("played", stringResource(R.string.game_2048_stats_row, stringResource(R.string.lightsout_stats_played), stats.gamesPlayed.toString())),
            SimpleStatItem("wins", stringResource(R.string.game_2048_stats_row, stringResource(R.string.lightsout_stats_wins), stats.wins.toString())),
            SimpleStatItem("best", stringResource(R.string.game_2048_stats_row, stringResource(R.string.lightsout_stats_best_moves), bestText)),
        ),
        modifier = modifier,
    )
}
