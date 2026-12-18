package com.crowleysimon.games.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.crowleysimon.family.ui.components.DpadList
import com.crowleysimon.family.ui.components.FocusableRow
import com.crowleysimon.family.ui.input.numberedSemantics
import com.crowleysimon.family.ui.input.shortcutNumberFor

data class MoreAction(
    val key: String,
    val label: String,
    val action: () -> Unit,
    val error: Boolean = false,
)

@Composable
fun MoreActionList(
    actions: List<MoreAction>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectionVisible: Boolean = true,
) {
    val indexed = actions.mapIndexed { index, action -> index to action }
    DpadList(
        items = indexed,
        keyOf = { (_, action) -> action.key },
        selectedIndex = selectedIndex,
        onSelectedIndexChange = onSelectedIndexChange,
        onConfirm = { (_, action) -> action.action() },
        modifier = modifier,
        numberedItems = indexed.size.coerceAtMost(9),
    ) { (index, item), focused ->
        FocusableRow(
            focused = focused && selectionVisible,
            shortcutNumber = shortcutNumberFor(index),
            hideShortcutSemantics = true,
            onClick = item.action,
        ) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (item.error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.numberedSemantics(index, item.label),
            )
        }
    }
}
