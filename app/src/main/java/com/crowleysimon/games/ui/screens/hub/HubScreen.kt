package com.crowleysimon.games.ui.screens.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crowleysimon.family.ui.components.ConfirmDialog
import com.crowleysimon.family.ui.components.DpadList
import com.crowleysimon.family.ui.components.EmptyState
import com.crowleysimon.family.ui.components.FocusableRow
import com.crowleysimon.family.ui.components.MutedText
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.components.Softkey
import com.crowleysimon.family.ui.components.SoftkeyBar
import com.crowleysimon.family.ui.input.isInitialPress
import com.crowleysimon.family.ui.input.shortcutNumberFor
import com.crowleysimon.games.R
import com.crowleysimon.games.games.GameId

/**
 * The Games hub: one numbered row per registered game.
 *
 * OK opens the selected game, Call starts a new game of it, `*` opens Settings
 * and `#` opens Stats. This is the app's root, so Back exits rather than pops.
 * The height contract matches the family: full-size Column, list in a weighted
 * box, HintBar last.
 */
@Composable
fun HubScreen(
    modifier: Modifier = Modifier,
    viewModel: HubViewModel? = null,
    onOpen: (GameId) -> Unit = {},
    onNewGame: (GameId) -> Unit = {},
    onSettings: () -> Unit = {},
    onStats: (GameId) -> Unit = {},
) {
    val games by (viewModel?.games)?.collectAsState()
        ?: remember { mutableStateOf(emptyList<HubGameRow>()) }

    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(games.size) {
        if (games.isNotEmpty()) selectedIndex = selectedIndex.coerceIn(0, games.lastIndex)
    }
    val selected = games.getOrNull(selectedIndex.coerceIn(0, maxOf(0, games.lastIndex)))
    var confirmNewGameFor by remember { mutableStateOf<GameId?>(null) }
    val requestNewGame: (HubGameRow) -> Unit = { row ->
        if (row.id != GameId.SUDOKU && row.inProgress) {
            confirmNewGameFor = row.id
        } else {
            onNewGame(row.id)
        }
    }

    val numbered = games.mapIndexed { index, row -> index to row }

    Column(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Call -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        selected?.let(requestNewGame)
                        true
                    }

                    Key.Multiply -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        onSettings()
                        true
                    }

                    Key.Pound -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        selected?.let { onStats(it.id) }
                        true
                    }

                    else -> false
                }
            },
    ) {
        ScreenHeader(title = stringResource(R.string.title_hub))

        Box(modifier = Modifier.weight(1f)) {
            if (numbered.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.hub_empty),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                DpadList(
                    items = numbered,
                    keyOf = { (_, row) -> row.id.name },
                    selectedIndex = selectedIndex.coerceIn(0, numbered.lastIndex),
                    onSelectedIndexChange = { selectedIndex = it },
                    onConfirm = { (_, row) -> onOpen(row.id) },
                    numberedItems = numbered.size.coerceAtMost(9),
                ) { (index, item), focused ->
                    HubRow(
                        item = item,
                        index = index,
                        focused = focused && confirmNewGameFor == null,
                        onOpen = { onOpen(item.id) },
                    )
                }
            }
        }

        SoftkeyBar(
            left = Softkey(stringResource(R.string.game_hint_key_call), stringResource(R.string.home_hint_new_game)) {
                selected?.let(requestNewGame)
            },
            center = Softkey(stringResource(R.string.game_hint_key_star), stringResource(R.string.home_hint_settings)) { onSettings() },
            right = Softkey(stringResource(R.string.game_hint_key_pound), stringResource(R.string.home_hint_stats)) {
                selected?.let { onStats(it.id) }
            },
        )
    }

    val pendingNewGame = confirmNewGameFor
    if (pendingNewGame != null) {
        ConfirmDialog(
            title = stringResource(R.string.game_2048_new_game_title),
            message = stringResource(R.string.game_2048_new_game_message),
            confirmLabel = stringResource(R.string.game_2048_new_game_confirm),
            cancelLabel = stringResource(R.string.common_cancel),
            onConfirm = {
                confirmNewGameFor = null
                onNewGame(pendingNewGame)
            },
            onDismiss = { confirmNewGameFor = null },
        )
    }
}

@Composable
private fun HubRow(
    item: HubGameRow,
    index: Int,
    focused: Boolean,
    onOpen: () -> Unit,
) {
    val title = stringResource(item.titleRes)
    FocusableRow(
        focused = focused,
        shortcutNumber = shortcutNumberFor(index),
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                MutedText(
                    text = stringResource(item.subtitleRes),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (item.inProgress) {
                MutedText(text = stringResource(R.string.hub_in_progress))
            }
        }
    }
}
