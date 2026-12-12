package com.crowleysimon.games.mastermind.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.crowleysimon.games.R
import com.crowleysimon.games.mastermind.data.StatsMastermind
import com.crowleysimon.games.ui.components.SimpleStatItem
import com.crowleysimon.games.ui.components.SimpleStatsScreen

@Composable
fun StatsMastermindScreen(
    viewModel: StatsMastermindViewModel,
    modifier: Modifier = Modifier,
) {
    val stats by viewModel.stats.collectAsState()
    val bestText = stats.bestGuesses?.toString() ?: stringResource(R.string.stats_no_best_time)
    SimpleStatsScreen(
        title = stringResource(R.string.title_mastermind_stats),
        emptyMessage = stringResource(R.string.mastermind_stats_empty),
        isEmpty = stats == StatsMastermind(),
        rows = listOf(
            SimpleStatItem("played", stringResource(R.string.game_2048_stats_row, stringResource(R.string.mastermind_stats_played), stats.gamesPlayed.toString())),
            SimpleStatItem("wins", stringResource(R.string.game_2048_stats_row, stringResource(R.string.mastermind_stats_wins), stats.wins.toString())),
            SimpleStatItem("best", stringResource(R.string.game_2048_stats_row, stringResource(R.string.mastermind_stats_best_guesses), bestText)),
        ),
        modifier = modifier,
    )
}
