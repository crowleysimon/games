package com.crowleysimon.games.sudoku.ui.screens.more

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crowleysimon.games.R
import com.crowleysimon.family.ui.components.ConfirmDialog
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.games.ui.components.MoreAction
import com.crowleysimon.games.ui.components.MoreActionList
import com.crowleysimon.games.sudoku.ui.screens.game.GameState
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel

@Composable
fun MoreScreen(
    modifier: Modifier = Modifier,
    gameViewModel: GameViewModel? = null,
    viewModel: GameViewModel? = gameViewModel,
    onNewGame: () -> Unit = {},
    onSettings: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    val vm = viewModel ?: gameViewModel
    val state by (vm?.state?.collectAsState() ?: remember { mutableStateOf<GameState?>(null) })
    val canUndo = state?.let { it.undoStack.isNotEmpty() && !it.completed } ?: false
    val inProgress = state?.let { s ->
        !s.completed && (s.entries.any { it != 0 } || s.notes.any { it != 0 } || s.undoStack.isNotEmpty())
    } ?: true

    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var showRestart by remember { mutableStateOf(false) }
    var showNewGame by remember { mutableStateOf(false) }

    val undoLabel = stringResource(R.string.more_action_undo)
    val eraseLabel = stringResource(R.string.more_action_erase)
    val restartLabel = stringResource(R.string.more_action_restart)
    val newGameLabel = stringResource(R.string.more_action_new_game)
    val settingsLabel = stringResource(R.string.more_action_settings)

    val actions = remember(
        vm, canUndo, undoLabel, eraseLabel, restartLabel, newGameLabel, settingsLabel, inProgress, onBack,
    ) {
        buildList {
            if (canUndo) {
                add(
                    MoreAction(
                        key = "undo",
                        label = undoLabel,
                        action = {
                            vm?.undo()
                            onBack()
                        },
                    ),
                )
            }
            add(
                MoreAction(
                    key = "erase",
                    label = eraseLabel,
                    action = {
                        vm?.clearCell()
                        onBack()
                    },
                ),
            )
            add(
                MoreAction(
                    key = "restart",
                    label = restartLabel,
                    action = { showRestart = true },
                    error = true,
                ),
            )
            add(
                MoreAction(
                    key = "new_game",
                    label = newGameLabel,
                    action = { onNewGame() },
                ),
            )
            add(
                MoreAction(
                    key = "settings",
                    label = settingsLabel,
                    action = { onSettings() },
                ),
            )
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        ScreenHeader(title = stringResource(R.string.title_more))

        Box(modifier = Modifier.weight(1f)) {
            MoreActionList(
                actions = actions,
                selectedIndex = selectedIndex.coerceIn(0, actions.lastIndex),
                onSelectedIndexChange = { selectedIndex = it },
                selectionVisible = !showRestart && !showNewGame,
            )
        }

        HintBar(hints = emptyList())
    }

    if (showRestart) {
        ConfirmDialog(
            title = stringResource(R.string.more_restart_title),
            message = stringResource(R.string.more_restart_message),
            confirmLabel = stringResource(R.string.more_restart_confirm),
            cancelLabel = stringResource(R.string.common_cancel),
            onConfirm = {
                vm?.restart()
                showRestart = false
                onBack()
            },
            onDismiss = { showRestart = false },
        )
    }

    if (showNewGame) {
        ConfirmDialog(
            title = stringResource(R.string.more_new_game_title),
            message = stringResource(R.string.more_new_game_message),
            confirmLabel = stringResource(R.string.more_new_game_confirm),
            cancelLabel = stringResource(R.string.common_cancel),
            onConfirm = {
                onNewGame()
                showNewGame = false
            },
            onDismiss = { showNewGame = false },
        )
    }
}
