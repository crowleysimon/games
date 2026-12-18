package com.crowleysimon.games.sudoku.ui.screens.difficulty

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crowleysimon.games.R
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.family.ui.components.ConfirmDialog
import com.crowleysimon.family.ui.components.DpadList
import com.crowleysimon.family.ui.components.FocusableRow
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.Keycap
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel

@Composable
fun DifficultyScreen(
    modifier: Modifier = Modifier,
    hasSavedGame: Boolean = false,
    defaultDifficulty: Difficulty = Difficulty.EASY,
    onStart: (Difficulty) -> Unit = {},
    onBack: () -> Unit = {},
    gameViewModel: GameViewModel? = null,
) {
    val difficulties = Difficulty.entries
    var selectedIndex by rememberSaveable(defaultDifficulty) {
        mutableIntStateOf(difficulties.indexOf(defaultDifficulty).coerceAtLeast(0))
    }
    var pendingDifficulty by remember { mutableStateOf<Difficulty?>(null) }

    val startNow: (Difficulty) -> Unit = { difficulty ->
        gameViewModel?.startNew(difficulty)
        onStart(difficulty)
    }

    val confirm: (Difficulty) -> Unit = { difficulty ->
        if (hasSavedGame) {
            pendingDifficulty = difficulty
        } else {
            startNow(difficulty)
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        ScreenHeader(title = stringResource(R.string.title_difficulty))

        Box(modifier = Modifier.weight(1f)) {
            DpadList(
                items = difficulties,
                keyOf = { it },
                selectedIndex = selectedIndex.coerceIn(0, difficulties.lastIndex),
                onSelectedIndexChange = { selectedIndex = it },
                onConfirm = { confirm(it) },
                numberedItems = difficulties.size.coerceAtMost(9),
            ) { difficulty, focused ->
                FocusableRow(
                    focused = focused && pendingDifficulty == null,
                    onClick = { confirm(difficulty) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Keycap(label = "${difficulty.ordinal + 1}")
                        Text(
                            text = stringResource(difficulty.labelRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        HintBar(hints = emptyList())
    }

    val pending = pendingDifficulty
    if (pending != null) {
        ConfirmDialog(
            title = stringResource(R.string.more_new_game_title),
            message = stringResource(R.string.more_new_game_message),
            confirmLabel = stringResource(R.string.more_new_game_confirm),
            cancelLabel = stringResource(R.string.common_cancel),
            onConfirm = {
                pendingDifficulty = null
                startNow(pending)
            },
            onDismiss = { pendingDifficulty = null },
        )
    }
}
