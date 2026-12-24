package com.crowleysimon.games.ui.screens.stats

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crowleysimon.games.R
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.sudoku.game.TimerFormat
import com.crowleysimon.family.ui.components.DpadList
import com.crowleysimon.family.ui.components.EmptyState
import com.crowleysimon.family.ui.components.FocusableRow
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.input.numberedSemantics
import com.crowleysimon.family.ui.input.shortcutNumberFor

/**
 * Stats screen: a read-only view of the player's per-difficulty record.
 *
 * One numbered row per [Difficulty] — best time (via [TimerFormat]) and the
 * number of puzzles completed — so the list stays D-pad reachable without a
 * touch-only row. With nothing recorded yet the list is replaced by the empty
 * state. The height contract is the family's: a `fillMaxSize` Column, the list
 * inside a `weight(1f)` box, and the [HintBar] last.
 */
@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel? = null,
    onBack: () -> Unit = {},
) {
    val stats by (viewModel?.stats)?.collectAsState()
        ?: remember { mutableStateOf(Stats()) }
    val readFailed by (viewModel?.readFailed)?.collectAsState()
        ?: remember { mutableStateOf(false) }

    val emptyBestTime = stringResource(R.string.stats_no_best_time)
    val rows = Difficulty.entries.map { difficulty ->
        val best = stats.bestMs[difficulty.name]
        StatsRow(
            key = difficulty.name,
            text = stringResource(
                R.string.stats_row,
                stringResource(difficulty.labelRes),
                best?.let { TimerFormat.format(it) } ?: emptyBestTime,
                stats.completed[difficulty.name] ?: 0,
            ),
        )
    }
    val numbered = rows.mapIndexed { index, row -> index to row }
    val hasStats = stats.bestMs.isNotEmpty() || stats.completed.isNotEmpty()

    var selected by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(numbered.size) {
        if (numbered.isNotEmpty()) selected = selected.coerceIn(0, numbered.lastIndex)
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.title_stats))
        if (readFailed) {
            Text(stringResource(R.string.stats_read_failed),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().padding(16.dp))
        }

        Box(modifier = Modifier.weight(1f)) {
            if (readFailed) {
                EmptyState(title = stringResource(R.string.stats_unavailable), modifier = Modifier.fillMaxSize())
            } else if (!hasStats) {
                EmptyState(
                    title = stringResource(R.string.stats_empty),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                DpadList(
                    items = numbered,
                    keyOf = { (_, row) -> row.key },
                    selectedIndex = selected.coerceIn(0, numbered.lastIndex),
                    onSelectedIndexChange = { selected = it },
                    onConfirm = {},
                    numberedItems = numbered.size.coerceAtMost(9),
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

/** A stats row as this screen builds it: the stable key and its rendered text. */
private data class StatsRow(
    val key: String,
    val text: String,
)
