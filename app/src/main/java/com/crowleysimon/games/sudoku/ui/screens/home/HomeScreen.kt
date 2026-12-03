package com.crowleysimon.games.sudoku.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.crowleysimon.games.R
import com.crowleysimon.family.ui.components.DpadList
import com.crowleysimon.family.ui.components.FocusableRow
import com.crowleysimon.family.ui.components.Hint
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.Keycap
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.input.isInitialPress

private data class HomeAction(
    val number: Int,
    val label: String,
    val onClick: () -> Unit,
)

@Composable
fun SudokuHomeScreen(
    modifier: Modifier = Modifier,
    viewModel: SudokuHomeViewModel? = null,
    onNewGame: () -> Unit = {},
    onStats: () -> Unit = {},
    onSettings: () -> Unit = {},
    onContinue: () -> Unit = {},
) {
    val hasSaved by (viewModel?.hasSavedGame)?.collectAsState() ?: remember { mutableStateOf(false) }

    val continueLabel = stringResource(R.string.home_action_continue)
    val newGameLabel = stringResource(R.string.home_action_new_game)
    val statsLabel = stringResource(R.string.home_action_stats)
    val settingsLabel = stringResource(R.string.home_action_settings)

    val actions = remember(hasSaved, onNewGame, onContinue, onStats, onSettings, continueLabel, newGameLabel, statsLabel, settingsLabel) {
        buildList {
            if (hasSaved) add(continueLabel to onContinue)
            add(newGameLabel to onNewGame)
            add(statsLabel to onStats)
            add(settingsLabel to onSettings)
        }.mapIndexed { index, (label, onClick) ->
            HomeAction(number = index + 1, label = label, onClick = onClick)
        }
    }

    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(actions.size) {
        if (actions.isNotEmpty()) {
            selectedIndex = selectedIndex.coerceIn(0, actions.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Call -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        onNewGame()
                        true
                    }

                    Key.Multiply -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        onSettings()
                        true
                    }

                    Key.Pound -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        onStats()
                        true
                    }

                    else -> false
                }
            },
    ) {
        ScreenHeader(title = stringResource(R.string.title_sudoku))

        if (!hasSaved) {
            Text(
                text = stringResource(R.string.home_no_saved_game),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (actions.isNotEmpty()) {
                DpadList(
                    items = actions,
                    keyOf = { it.label },
                    selectedIndex = selectedIndex.coerceIn(0, actions.lastIndex),
                    onSelectedIndexChange = { selectedIndex = it },
                    onConfirm = { it.onClick() },
                    numberedItems = actions.size.coerceAtMost(9),
                ) { item, focused ->
                    FocusableRow(focused = focused, onClick = item.onClick) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Keycap(label = "${item.number}")
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        HintBar(
            hints = listOf(
                Hint(stringResource(R.string.game_hint_key_call), stringResource(R.string.home_hint_new_game)) { onNewGame() },
                Hint(stringResource(R.string.game_hint_key_star), stringResource(R.string.home_hint_settings)) { onSettings() },
                Hint(stringResource(R.string.game_hint_key_pound), stringResource(R.string.home_hint_stats)) { onStats() },
            ),
        )
    }
}
