package com.crowleysimon.games.lightsout.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crowleysimon.family.ui.components.ConfirmDialog
import com.crowleysimon.family.ui.components.Hint
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.input.isInitialPress
import com.crowleysimon.games.R
import com.crowleysimon.games.lightsout.engine.LightsOutRules

@Composable
fun LightsOutScreen(
    viewModel: LightsOutViewModel,
    startNew: Boolean = false,
    onMore: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    var confirmNewGame by remember { mutableStateOf(false) }
    var startNewConsumed by rememberSaveable { mutableStateOf(!startNew) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (startNew && !startNewConsumed) {
            startNewConsumed = true
            viewModel.newGame()
        }
        viewModel.ensureResumed(startNew = false)
        runCatching { focusRequester.requestFocus() }
    }
    LaunchedEffect(confirmNewGame) {
        if (!confirmNewGame) runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        viewModel.moveCursor(0, -1)
                        true
                    }
                    Key.DirectionRight -> {
                        viewModel.moveCursor(0, 1)
                        true
                    }
                    Key.DirectionUp -> {
                        viewModel.moveCursor(-1, 0)
                        true
                    }
                    Key.DirectionDown -> {
                        viewModel.moveCursor(1, 0)
                        true
                    }
                    Key.DirectionCenter -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        if (state.won) viewModel.newGame() else viewModel.toggleAtCursor()
                        true
                    }
                    Key.Call -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        if (state.won || !state.started) {
                            viewModel.newGame()
                        } else {
                            confirmNewGame = true
                        }
                        true
                    }
                    Key.Multiply -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        onMore()
                        true
                    }
                    Key.Pound -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.undo()
                        true
                    }
                    else -> false
                }
            },
    ) {
        ScreenHeader(title = stringResource(R.string.title_lightsout))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${stringResource(R.string.lightsout_moves)}: ${state.moves}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = "${stringResource(R.string.lightsout_lit)}: ${state.litCount}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val boardSize = minOf(maxWidth, maxHeight)
                LightsOutBoard(
                    cells = state.cells,
                    cursorIndex = state.cursorIndex,
                    onCellClick = { viewModel.selectAndToggle(it) },
                    modifier = Modifier.size(boardSize).testTag("board"),
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (state.won) {
                    stringResource(R.string.lightsout_won, state.moves)
                } else {
                    stringResource(R.string.game_lightsout_subtitle)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (state.won) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        HintBar(
            hints = buildList {
                if (state.won) {
                    add(Hint(stringResource(R.string.complete_hint_key_ok), stringResource(R.string.game_2048_new_game_confirm)) {
                        viewModel.newGame()
                    })
                } else {
                    add(Hint(stringResource(R.string.complete_hint_key_ok), stringResource(R.string.lightsout_hint_toggle)) {
                        viewModel.toggleAtCursor()
                    })
                }
                add(Hint(stringResource(R.string.game_hint_key_star), stringResource(R.string.game_hint_label_more)) { onMore() })
                if (!state.won && state.canUndo) {
                    add(Hint(stringResource(R.string.game_hint_key_pound), stringResource(R.string.more_action_undo)) { viewModel.undo() })
                }
            },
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
                viewModel.newGame()
            },
            onDismiss = { confirmNewGame = false },
        )
    }
}

@Composable
private fun LightsOutBoard(
    cells: List<Boolean>,
    cursorIndex: Int,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        for (row in 0 until LightsOutRules.SIZE) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0 until LightsOutRules.SIZE) {
                    val index = row * LightsOutRules.SIZE + col
                    val lit = cells.getOrElse(index) { false }
                    val selected = index == cursorIndex
                    val bg = if (lit) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val borderMod = if (selected) {
                        Modifier.border(
                            width = 2.5.dp,
                            color = if (lit) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp),
                        )
                    } else {
                        Modifier
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(3.dp)
                            .background(bg, RoundedCornerShape(6.dp))
                            .then(borderMod)
                            .clickable { onCellClick(index) },
                    )
                }
            }
        }
    }
}
