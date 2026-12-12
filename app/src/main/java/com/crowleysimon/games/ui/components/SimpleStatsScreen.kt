package com.crowleysimon.games.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.crowleysimon.family.ui.components.DpadList
import com.crowleysimon.family.ui.components.EmptyState
import com.crowleysimon.family.ui.components.FocusableRow
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.input.numberedSemantics
import com.crowleysimon.family.ui.input.shortcutNumberFor

data class SimpleStatItem(val key: String, val text: String)

/**
 * Shared D-pad navigable stats list used by the compact puzzle games.
 */
@Composable
fun SimpleStatsScreen(
    title: String,
    emptyMessage: String,
    isEmpty: Boolean,
    rows: List<SimpleStatItem>,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(rows.size) {
        selected = selected.coerceIn(0, maxOf(0, rows.lastIndex))
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = title)
        Box(modifier = Modifier.weight(1f)) {
            if (isEmpty) {
                EmptyState(
                    title = emptyMessage,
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
