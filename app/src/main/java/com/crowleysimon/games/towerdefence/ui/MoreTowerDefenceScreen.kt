package com.crowleysimon.games.towerdefence.ui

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
fun MoreTowerDefenceScreen(
    started: Boolean,
    gameOver: Boolean,
    inWave: Boolean,
    onResume: () -> Unit,
    onNewGame: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var confirmNewGame by remember { mutableStateOf(false) }

    val resumeLabel = stringResource(R.string.td_hint_resume)
    val newGameLabel = stringResource(R.string.more_action_new_game)
    val statsLabel = stringResource(R.string.home_action_stats)
    val settingsLabel = stringResource(R.string.more_action_settings)

    val actions = remember(started, gameOver, inWave, resumeLabel, newGameLabel, statsLabel, settingsLabel) {
        buildList {
            if (started && !gameOver && inWave) {
                add(MoreAction(key = "resume", label = resumeLabel, action = onResume))
            }
            add(
                MoreAction(
                    key = "new_game",
                    label = newGameLabel,
                    action = { if (started && !gameOver) confirmNewGame = true else onNewGame() },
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
                selectionVisible = !confirmNewGame,
            )
        }
        HintBar(hints = emptyList())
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
