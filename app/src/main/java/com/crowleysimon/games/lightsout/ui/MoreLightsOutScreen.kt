package com.crowleysimon.games.lightsout.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.crowleysimon.family.ui.components.ConfirmDialog
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.games.R
import com.crowleysimon.games.ui.components.MoreAction
import com.crowleysimon.games.ui.components.MoreActionList

@Composable
fun MoreLightsOutScreen(
    canUndo: Boolean,
    won: Boolean,
    started: Boolean,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onNewGame: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var confirmNewGame by remember { mutableStateOf(false) }
    var confirmRestart by remember { mutableStateOf(false) }

    val undoLabel = stringResource(R.string.more_action_undo)
    val restartLabel = stringResource(R.string.more_action_restart)
    val newGameLabel = stringResource(R.string.more_action_new_game)
    val statsLabel = stringResource(R.string.home_action_stats)
    val settingsLabel = stringResource(R.string.more_action_settings)

    val actions = remember(canUndo, won, started, undoLabel, restartLabel, newGameLabel, statsLabel, settingsLabel) {
        buildList {
            if (canUndo && !won) {
                add(MoreAction(key = "undo", label = undoLabel, action = onUndo))
            }
            if (started && !won) {
                add(MoreAction(key = "restart", label = restartLabel, action = { confirmRestart = true }))
            }
            add(
                MoreAction(
                    key = "new_game",
                    label = newGameLabel,
                    action = { if (started && !won) confirmNewGame = true else onNewGame() },
                ),
            )
            add(MoreAction(key = "stats", label = statsLabel, action = onStats))
            add(MoreAction(key = "settings", label = settingsLabel, action = onSettings))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.title_more))
        Box(modifier = Modifier.weight(1f)) {
            MoreActionList(
                actions = actions,
                selectedIndex = selectedIndex.coerceIn(0, maxOf(0, actions.lastIndex)),
                onSelectedIndexChange = { selectedIndex = it },
                selectionVisible = !confirmNewGame && !confirmRestart,
            )
        }
        HintBar(hints = emptyList())
    }

    if (confirmRestart) {
        ConfirmDialog(
            title = stringResource(R.string.more_restart_title),
            message = stringResource(R.string.more_restart_message),
            confirmLabel = stringResource(R.string.more_restart_confirm),
            cancelLabel = stringResource(R.string.common_cancel),
            onConfirm = {
                confirmRestart = false
                onRestart()
            },
            onDismiss = { confirmRestart = false },
        )
    }

    if (confirmNewGame) {
        ConfirmDialog(
            title = stringResource(R.string.game_2048_new_game_title),
            message = stringResource(R.string.game_2048_new_game_message),
            confirmLabel = stringResource(R.string.game_2048_new_game_confirm),
            cancelLabel = stringResource(R.string.common_cancel),
            onConfirm = {
                confirmNewGame = false
                onNewGame()
            },
            onDismiss = { confirmNewGame = false },
        )
    }
}
