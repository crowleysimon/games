package com.crowleysimon.games.snake.ui

import androidx.compose.foundation.background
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
import com.crowleysimon.games.snake.engine.SnakeBoard
import com.crowleysimon.games.snake.engine.SnakeDirection
import com.crowleysimon.games.snake.engine.SnakeRules

@Composable
fun SnakeScreen(
    viewModel: SnakeViewModel,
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
            if (event == Lifecycle.Event.ON_PAUSE) viewModel.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.pause()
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
                        viewModel.steer(SnakeDirection.LEFT)
                        true
                    }
                    Key.DirectionRight -> {
                        viewModel.steer(SnakeDirection.RIGHT)
                        true
                    }
                    Key.DirectionUp -> {
                        viewModel.steer(SnakeDirection.UP)
                        true
                    }
                    Key.DirectionDown -> {
                        viewModel.steer(SnakeDirection.DOWN)
                        true
                    }
                    Key.DirectionCenter -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.togglePause()
                        true
                    }
                    Key.Call -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        if (state.board.gameOver || !state.started) {
                            viewModel.newGame()
                        } else {
                            viewModel.pause()
                            confirmNewGame = true
                        }
                        true
                    }
                    Key.Multiply -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.pause()
                        onMore()
                        true
                    }
                    else -> false
                }
            },
    ) {
        ScreenHeader(title = stringResource(R.string.title_snake))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${stringResource(R.string.snake_score)}: ${state.board.score}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = "${stringResource(R.string.snake_best)}: ${state.bestScore}",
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
                SnakeBoardGrid(
                    board = state.board,
                    modifier = Modifier.size(boardSize).testTag("board"),
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val statusText = when {
                state.board.gameOver -> stringResource(R.string.snake_game_over, state.board.score)
                state.running -> stringResource(R.string.game_snake_subtitle)
                state.started -> stringResource(R.string.snake_paused)
                else -> stringResource(R.string.snake_ready)
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.board.gameOver || !state.running) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    val label = if (state.running) stringResource(R.string.snake_hint_pause) else stringResource(R.string.snake_hint_resume)
                    add(Hint(stringResource(R.string.complete_hint_key_ok), label) {
                        viewModel.togglePause()
                    })
                }
                add(Hint(stringResource(R.string.game_hint_key_star), stringResource(R.string.game_hint_label_more)) {
                    viewModel.pause()
                    onMore()
                })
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
private fun SnakeBoardGrid(
    board: SnakeBoard,
    modifier: Modifier = Modifier,
) {
    val head = board.snake.firstOrNull()
    val body = remember(board.snake) { board.snake.toHashSet() }
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(6.dp))
            .padding(2.dp),
    ) {
        for (row in 0 until SnakeRules.SIZE) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0 until SnakeRules.SIZE) {
                    val index = row * SnakeRules.SIZE + col
                    val color = when {
                        index == head -> MaterialTheme.colorScheme.primary
                        index in body -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                        index == board.food -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.surfaceContainerLowest
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(0.5.dp)
                            .background(color, RoundedCornerShape(2.dp)),
                    )
                }
            }
        }
    }
}
