package com.crowleysimon.games.mastermind.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.crowleysimon.games.mastermind.engine.MastermindGuess
import com.crowleysimon.games.mastermind.engine.MastermindRules

@Composable
fun MastermindScreen(
    viewModel: MastermindViewModel,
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
                    Key.One, Key.NumPad1 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.appendDigit(1)
                        true
                    }
                    Key.Two, Key.NumPad2 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.appendDigit(2)
                        true
                    }
                    Key.Three, Key.NumPad3 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.appendDigit(3)
                        true
                    }
                    Key.Four, Key.NumPad4 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.appendDigit(4)
                        true
                    }
                    Key.Five, Key.NumPad5 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.appendDigit(5)
                        true
                    }
                    Key.Six, Key.NumPad6 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.appendDigit(6)
                        true
                    }
                    Key.Zero, Key.NumPad0, Key.Backspace -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.backspace()
                        true
                    }
                    Key.DirectionCenter, Key.Enter -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        if (state.gameOver) {
                            viewModel.newGame()
                        } else {
                            viewModel.submitGuess()
                        }
                        true
                    }
                    Key.Call -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        if (state.gameOver || !state.started) {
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
        ScreenHeader(title = stringResource(R.string.title_mastermind))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.mastermind_guesses, state.guesses.size, MastermindRules.MAX_GUESSES),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "● exact  ○ near",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .testTag("board"),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            for (row in 0 until MastermindRules.MAX_GUESSES) {
                val guess = state.guesses.getOrNull(row)
                val isActive = !state.gameOver && row == state.guesses.size
                GuessRow(
                    digits = guess?.digits ?: if (isActive) state.currentInput else emptyList(),
                    guess = guess,
                    isActive = isActive,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }

        if (state.gameOver) {
            Text(
                text = if (state.won) {
                    stringResource(R.string.mastermind_won, state.guesses.size)
                } else {
                    stringResource(R.string.mastermind_lost, state.secret.joinToString(""))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            )
        } else {
            DigitPad(
                onDigit = { viewModel.appendDigit(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        HintBar(
            hints = buildList {
                if (state.gameOver) {
                    add(Hint(stringResource(R.string.complete_hint_key_ok), stringResource(R.string.game_2048_new_game_confirm)) {
                        viewModel.newGame()
                    })
                } else if (state.canSubmit) {
                    add(Hint(stringResource(R.string.complete_hint_key_ok), stringResource(R.string.mastermind_hint_submit)) {
                        viewModel.submitGuess()
                    })
                } else {
                    add(Hint(stringResource(R.string.mastermind_hint_key_digits), stringResource(R.string.mastermind_hint_digit)))
                }
                if (!state.gameOver && state.currentInput.isNotEmpty()) {
                    add(Hint(stringResource(R.string.game_hint_key_zero), stringResource(R.string.game_hint_label_clear)) {
                        viewModel.backspace()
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
private fun GuessRow(
    digits: List<Int>,
    guess: MastermindGuess?,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (i in 0 until MastermindRules.CODE_LENGTH) {
            val digit = digits.getOrNull(i)
            val bg = when {
                digit != null -> MaterialTheme.colorScheme.surfaceContainerHigh
                isActive -> MaterialTheme.colorScheme.surfaceContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLowest
            }
            val borderMod = if (isActive && i == digits.size) {
                Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .background(bg, RoundedCornerShape(4.dp))
                    .then(borderMod),
                contentAlignment = Alignment.Center,
            ) {
                if (digit != null) {
                    Text(
                        text = digit.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Box(
            modifier = Modifier.weight(1.4f),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (guess != null) {
                Text(
                    text = "●${guess.exact} ○${guess.misplaced}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (guess.exact == MastermindRules.CODE_LENGTH) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DigitPad(
    onDigit: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (d in MastermindRules.MIN_DIGIT..MastermindRules.MAX_DIGIT) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(5.dp))
                    .clickable { onDigit(d) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = d.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}
