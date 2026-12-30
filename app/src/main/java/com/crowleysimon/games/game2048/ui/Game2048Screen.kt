package com.crowleysimon.games.game2048.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.components.Softkey
import com.crowleysimon.family.ui.components.SoftkeyBar
import com.crowleysimon.family.ui.input.isInitialPress
import com.crowleysimon.family.ui.theme.FamilyTheme
import com.crowleysimon.games.R
import com.crowleysimon.games.game2048.engine.Direction
import com.crowleysimon.games.game2048.engine.Game2048Rules

/**
 * The 2048 board. Arrows slide, `#` undoes, `*` opens More, Call starts a new
 * game (confirmed when one has been played), and OK dismisses the win banner or
 * starts a new game after game over.
 */
@Composable
fun Game2048Screen(
    viewModel: Game2048ViewModel,
    startNew: Boolean = false,
    onMore: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    var confirmNewGame by remember { mutableStateOf(false) }
    // Hub Call is a one-shot: re-entering the board from More/Settings/Stats
    // must not wipe the game the player is in the middle of.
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
                        viewModel.move(Direction.LEFT)
                        true
                    }

                    Key.DirectionRight -> {
                        viewModel.move(Direction.RIGHT)
                        true
                    }

                    Key.DirectionUp -> {
                        viewModel.move(Direction.UP)
                        true
                    }

                    Key.DirectionDown -> {
                        viewModel.move(Direction.DOWN)
                        true
                    }

                    Key.DirectionCenter -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        when {
                            state.showWin -> viewModel.dismissWin()
                            state.gameOver -> viewModel.newGame()
                        }
                        true
                    }

                    Key.Call -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        when {
                            state.gameOver -> viewModel.newGame()
                            state.started -> confirmNewGame = true
                            else -> viewModel.newGame()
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
        ScreenHeader(title = stringResource(R.string.title_2048))

        ScoreRow(score = state.score, best = state.best)

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                // Size the board to the smaller of the two axes so it stays a
                // square on the 270 dp-wide Doov instead of overflowing.
                val boardSize = minOf(maxWidth, maxHeight)
                Board(
                    cells = state.cells,
                    muted = state.gameOver,
                    modifier = Modifier.size(boardSize).testTag("board"),
                )
            }
        }

        StatusSlot(
            showWin = state.showWin,
            gameOver = state.gameOver,
            score = state.score,
        )

        SoftkeyBar(
            left = if (state.gameOver) {
                Softkey(stringResource(R.string.complete_hint_key_ok), stringResource(R.string.game_2048_new_game_confirm)) {
                    viewModel.newGame()
                }
            } else {
                Softkey(stringResource(R.string.game_hint_key_call), stringResource(R.string.home_hint_new_game)) {
                    if (state.started) confirmNewGame = true else viewModel.newGame()
                }
            },
            center = Softkey(stringResource(R.string.game_hint_key_star), stringResource(R.string.game_hint_label_more)) { onMore() },
            right = if (!state.gameOver && state.canUndo) {
                Softkey(stringResource(R.string.game_hint_key_pound), stringResource(R.string.more_action_undo)) { viewModel.undo() }
            } else null,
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
private fun ScoreRow(score: Int, best: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScoreCell(label = stringResource(R.string.game_2048_score), value = score, modifier = Modifier.weight(1f))
        ScoreCell(label = stringResource(R.string.game_2048_best), value = best, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ScoreCell(label: String, value: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun Board(cells: List<Int>, muted: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(FamilyTheme.colors.surfaceSubtle, RoundedCornerShape(10.dp))
            .padding(4.dp),
    ) {
        for (row in 0 until Game2048Rules.SIZE) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (column in 0 until Game2048Rules.SIZE) {
                    val value = cells.getOrElse(row * Game2048Rules.SIZE + column) { 0 }
                    Tile(
                        value = value,
                        muted = muted,
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Tile(value: Int, muted: Boolean, modifier: Modifier = Modifier) {
    val colors = FamilyTheme.colors
    val background = when {
        value == 0 -> colors.surfaceMuted
        value == 2 -> if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF232A36) else androidx.compose.ui.graphics.Color(0xFFEDE8DF)
        value == 4 -> if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF2C3442) else androidx.compose.ui.graphics.Color(0xFFE7DFCF)
        value == 8 -> androidx.compose.ui.graphics.Color(0xFFD9844E)
        value == 16 -> androidx.compose.ui.graphics.Color(0xFFD36B3B)
        value == 32 -> androidx.compose.ui.graphics.Color(0xFFC95335)
        value == 64 -> androidx.compose.ui.graphics.Color(0xFFBA3C2C)
        value >= 2048 -> colors.accent
        else -> androidx.compose.ui.graphics.Color(0xFFB89235)
    }
    val foreground = when {
        value == 0 -> colors.textSecondary
        value <= 4 -> colors.textPrimary
        value >= 2048 -> colors.onAccent
        else -> androidx.compose.ui.graphics.Color.White
    }
    Box(
        modifier = modifier
            .background(background, RoundedCornerShape(6.dp))
            .testTag("tile"),
        contentAlignment = Alignment.Center,
    ) {
        if (value != 0) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = foreground.copy(alpha = if (muted) 0.45f else 1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}


@Composable
private fun StatusSlot(showWin: Boolean, gameOver: Boolean, score: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            // A win that also fills the board still gets its moment; the
            // game-over card follows once the banner is dismissed.
            showWin -> Text(
                text = stringResource(R.string.game_2048_win),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            gameOver -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.game_2048_game_over),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.game_2048_final_score, score),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            else -> Text(
                text = stringResource(R.string.game_2048_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
