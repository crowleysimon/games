package com.crowleysimon.games.minesweeper.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.crowleysimon.games.R
import com.crowleysimon.games.minesweeper.data.StatsMinesweeper
import com.crowleysimon.games.sudoku.game.TimerFormat
import com.crowleysimon.games.ui.components.SimpleStatItem
import com.crowleysimon.games.ui.components.SimpleStatsScreen

@Composable
fun StatsMinesweeperScreen(
    viewModel: StatsMinesweeperViewModel,
    modifier: Modifier = Modifier,
) {
    val stats by viewModel.stats.collectAsState()
    val bestText = stats.bestTimeMs?.let(TimerFormat::format) ?: stringResource(R.string.stats_no_best_time)
    SimpleStatsScreen(
        title = stringResource(R.string.title_minesweeper_stats),
        emptyMessage = stringResource(R.string.minesweeper_stats_empty),
        isEmpty = stats == StatsMinesweeper(),
        rows = listOf(
            SimpleStatItem("played", stringResource(R.string.game_2048_stats_row, stringResource(R.string.minesweeper_stats_played), stats.gamesPlayed.toString())),
            SimpleStatItem("wins", stringResource(R.string.game_2048_stats_row, stringResource(R.string.minesweeper_stats_wins), stats.wins.toString())),
            SimpleStatItem("best", stringResource(R.string.game_2048_stats_row, stringResource(R.string.minesweeper_stats_best_time), bestText)),
        ),
        modifier = modifier,
    )
}
