package com.crowleysimon.games.game2048.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.crowleysimon.family.ui.components.DpadList
import com.crowleysimon.family.ui.components.EmptyState
import com.crowleysimon.family.ui.components.FocusableRow
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.input.numberedSemantics
import com.crowleysimon.family.ui.input.shortcutNumberFor
import com.crowleysimon.games.R
import com.crowleysimon.games.game2048.data.Stats2048

@Composable
fun Stats2048Screen(
    viewModel: Stats2048ViewModel,
    modifier: Modifier = Modifier,
) {
    val stats by viewModel.stats.collectAsState()
    val empty = stats == Stats2048()

    val rows = listOf(
        StatRow("best", stringResource(R.string.game_2048_stats_row, stringResource(R.string.game_2048_stats_best), stats.bestScore.toString())),
        StatRow("played", stringResource(R.string.game_2048_stats_row, stringResource(R.string.game_2048_stats_played), stats.gamesPlayed.toString())),
        StatRow("wins", stringResource(R.string.game_2048_stats_row, stringResource(R.string.game_2048_stats_wins), stats.wins.toString())),
        StatRow("tile", stringResource(R.string.game_2048_stats_row, stringResource(R.string.game_2048_stats_tile), stats.bestTile.toString())),
    )

    var selected by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(rows.size) {
        selected = selected.coerceIn(0, maxOf(0, rows.lastIndex))
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.title_2048_stats))
        Box(modifier = Modifier.weight(1f)) {
            if (empty) {
                EmptyState(
                    title = stringResource(R.string.game_2048_stats_empty),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val indexed = rows.mapIndexed { index, row -> index to row }
                DpadList(
                    items = indexed,
                    keyOf = { (_, row) -> row.key },
                    selectedIndex = selected.coerceIn(0, indexed.lastIndex),
                    onSelectedIndexChange = { selected = it },
                    onConfirm = {},
                    numberedItems = indexed.size.coerceAtMost(9),
                ) { (index, item), focused ->
                    FocusableRow(
                        focused = focused,
                        shortcutNumber = shortcutNumberFor(index),
                        hideShortcutSemantics = true,
                    ) {
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.numberedSemantics(index, item.text),
                        )
                    }
                }
            }
        }
        HintBar(hints = emptyList())
    }
}

private data class StatRow(val key: String, val text: String)
