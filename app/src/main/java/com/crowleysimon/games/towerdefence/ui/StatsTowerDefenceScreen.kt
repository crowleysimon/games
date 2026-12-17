package com.crowleysimon.games.towerdefence.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.crowleysimon.games.R
import com.crowleysimon.games.towerdefence.data.StatsTowerDefence
import com.crowleysimon.games.ui.components.SimpleStatItem
import com.crowleysimon.games.ui.components.SimpleStatsScreen

@Composable
fun StatsTowerDefenceScreen(
    viewModel: StatsTowerDefenceViewModel,
    modifier: Modifier = Modifier,
) {
    val stats by viewModel.stats.collectAsState()
    SimpleStatsScreen(
        title = stringResource(R.string.title_towerdefence_stats),
        emptyMessage = stringResource(R.string.td_stats_empty),
        isEmpty = stats == StatsTowerDefence(),
        rows = listOf(
            SimpleStatItem("best_wave", stringResource(R.string.game_2048_stats_row, stringResource(R.string.td_stats_best_wave), stats.bestWave.toString())),
            SimpleStatItem("best_score", stringResource(R.string.game_2048_stats_row, stringResource(R.string.td_stats_best_score), stats.highScore.toString())),
            SimpleStatItem("played", stringResource(R.string.game_2048_stats_row, stringResource(R.string.td_stats_played), stats.gamesPlayed.toString())),
            SimpleStatItem("kills", stringResource(R.string.game_2048_stats_row, stringResource(R.string.td_stats_kills), stats.totalKills.toString())),
        ),
        modifier = modifier,
    )
}
