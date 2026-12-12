package com.crowleysimon.games.minesweeper.ui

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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.crowleysimon.family.ui.components.ConfirmDialog
import com.crowleysimon.family.ui.components.Hint
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.input.isInitialPress
import com.crowleysimon.games.R
import com.crowleysimon.games.minesweeper.engine.MinesweeperBoard
import com.crowleysimon.games.minesweeper.engine.MinesweeperRules
import com.crowleysimon.games.sudoku.game.TimerFormat

@Composable
fun MinesweeperScreen(
    viewModel: MinesweeperViewModel,
    startNew: Boolean = false,
    onMore: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    var confirmNewGame by remember { mutableStateOf(false) }
    var startNewConsumed by rememberSaveable { mutableStateOf(!startNew) }
    val focusRequester = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current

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

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.setPaused(true)
                Lifecycle.Event.ON_RESUME -> viewModel.setPaused(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.setPaused(true)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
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
                        if (state.board.gameOver) {
                            viewModel.newGame()
                        } else {
                            viewModel.revealAtCursor()
                        }
                        true
                    }
                    Key.Pound, Key.Zero -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.toggleFlagAtCursor()
                        true
                    }
                    Key.Call -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        if (state.board.gameOver || !state.started) {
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
                    else -> false
                }
            },
    ) {
        ScreenHeader(title = stringResource(R.string.title_minesweeper))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.minesweeper_mines_left, state.board.flagsRemaining),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = TimerFormat.format(state.elapsedMs),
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
                MinesweeperGrid(
                    board = state.board,
                    cursorIndex = state.cursorIndex,
                    onCellClick = { viewModel.selectAndReveal(it) },
                    modifier = Modifier.size(boardSize).testTag("board"),
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val statusText = when {
                state.board.won -> stringResource(R.string.minesweeper_won, TimerFormat.format(state.elapsedMs))
                state.board.lost -> stringResource(R.string.minesweeper_lost)
                else -> stringResource(R.string.game_minesweeper_subtitle)
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.board.gameOver) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        HintBar(
            hints = buildList {
                if (state.board.gameOver) {
                    add(Hint(stringResource(R.string.complete_hint_key_ok), stringResource(R.string.game_2048_new_game_confirm)) {
                        viewModel.newGame()
                    })
                } else {
                    add(Hint(stringResource(R.string.complete_hint_key_ok), stringResource(R.string.minesweeper_hint_reveal)) {
                        viewModel.revealAtCursor()
                    })
                    add(Hint(stringResource(R.string.game_hint_key_pound), stringResource(R.string.minesweeper_hint_flag)) {
                        viewModel.toggleFlagAtCursor()
                    })
                }
                add(Hint(stringResource(R.string.game_hint_key_star), stringResource(R.string.game_hint_label_more)) { onMore() })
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
private fun MinesweeperGrid(
    board: MinesweeperBoard,
    cursorIndex: Int,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        for (row in 0 until MinesweeperRules.SIZE) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0 until MinesweeperRules.SIZE) {
                    val index = row * MinesweeperRules.SIZE + col
                    MinesweeperCell(
                        revealed = board.revealed[index],
                        flagged = board.flagged[index],
                        isMine = board.mines[index],
                        adjacent = board.adjacent[index],
                        selected = index == cursorIndex,
                        onClick = { onCellClick(index) },
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MinesweeperCell(
    revealed: Boolean,
    flagged: Boolean,
    isMine: Boolean,
    adjacent: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        revealed && isMine -> MaterialTheme.colorScheme.errorContainer
        revealed -> MaterialTheme.colorScheme.surfaceContainerLowest
        flagged -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderMod = if (selected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
    } else {
        Modifier
    }
    val label = when {
        revealed && isMine -> "*"
        revealed && adjacent > 0 -> adjacent.toString()
        !revealed && flagged -> "F"
        else -> ""
    }
    val textColor = when {
        revealed && isMine -> MaterialTheme.colorScheme.onErrorContainer
        !revealed && flagged -> MaterialTheme.colorScheme.onSecondaryContainer
        adjacent == 1 -> Color(0xFF1976D2)
        adjacent == 2 -> Color(0xFF388E3C)
        adjacent == 3 -> Color(0xFFD32F2F)
        adjacent >= 4 -> Color(0xFF7B1FA2)
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .background(bg, RoundedCornerShape(3.dp))
            .then(borderMod)
            .clickable(onClick = onClick)
            .testTag("ms_cell"),
        contentAlignment = Alignment.Center,
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor,
                maxLines = 1,
            )
        }
    }
}
