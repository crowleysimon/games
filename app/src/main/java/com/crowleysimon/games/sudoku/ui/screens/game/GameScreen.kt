package com.crowleysimon.games.sudoku.ui.screens.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.crowleysimon.games.R
import com.crowleysimon.games.sudoku.game.NoteMask
import com.crowleysimon.games.sudoku.game.Notes
import com.crowleysimon.games.sudoku.game.SudokuRules
import com.crowleysimon.games.sudoku.game.TimerFormat
import com.crowleysimon.family.ui.components.Softkey
import com.crowleysimon.family.ui.components.SoftkeyBar
import com.crowleysimon.family.ui.input.isInitialPress
import com.crowleysimon.family.ui.input.numberShortcut
import com.crowleysimon.family.ui.theme.FamilyTheme

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onMore: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val settings by viewModel.settings.collectAsState()

    // The timer must not run while the app is not in the foreground, nor while
    // the player has navigated away from the Game screen (e.g. Back to Home).
    // The lifecycle observer covers backgrounding; leaving the composition
    // covers in-app navigation, which leaves the activity STARTED. The
    // in-progress game is persisted immediately on the way out.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.pause()
                Lifecycle.Event.ON_START -> viewModel.resume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            // Back (or More/Settings) removes the board from composition without
            // stopping the activity, so ON_STOP never fires. Pause here so the
            // timer does not count time spent off the board.
            viewModel.pause()
        }
    }

    // Report that the board is actually on screen. This is what arms autosave,
    // so merely constructing the view model (e.g. on the Difficulty screen)
    // never persists a board the player has not seen. Resuming here pairs with
    // the pause in onDispose: re-entering the Game screen restarts the timer
    // from the paused elapsed time. resume() is a no-op for a completed game.
    LaunchedEffect(Unit) {
        viewModel.onGameShown()
        viewModel.resume()
    }

    val conflicts = remember(state) {
        val grid = IntArray(81) { i ->
            if (state.puzzle.getOrElse(i) { 0 } != 0) state.puzzle[i] else state.entries.getOrElse(i) { 0 }
        }
        SudokuRules.conflicts(grid)
    }

    LaunchedEffect(state.completed, state.completionCommitted) {
        if (state.completed && state.completionCommitted) onComplete()
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                handleGameKey(event, viewModel, onMore)
            },
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(state.difficulty.labelRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(modifier = Modifier.weight(1f))
            if (settings.showTimer) {
                Text(
                    text = TimerFormat.format(state.elapsedMs),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (state.loadStatus == GameLoadStatus.Ready) {
            GameGrid(
                state = state,
                conflicts = conflicts,
                onCellClick = viewModel::selectCell,
                onCandidateClick = { index, digit ->
                    viewModel.selectCell(index)
                    if (viewModel.state.value.notesMode) viewModel.placeDigit(digit)
                },
                modifier = Modifier.fillMaxWidth().weight(1f).padding(8.dp),
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(
                        if (state.recoveredInvalidSave) R.string.game_invalid_save
                        else if (state.loadStatus == GameLoadStatus.GenerationFailed) R.string.game_generation_failed
                        else R.string.game_loading,
                    ),
                    textAlign = TextAlign.Center,
                )
                if (state.loadStatus == GameLoadStatus.GenerationFailed) {
                    Button(onClick = viewModel::retryGeneration) {
                        Text(stringResource(R.string.game_start_new))
                    }
                }
            }
        }

        // Status line
        Text(
            text = when {
                state.persistenceStatus == PersistenceStatus.Unsaved -> stringResource(R.string.game_save_failed)
                state.persistenceStatus == PersistenceStatus.Retrying -> stringResource(R.string.game_save_retrying)
                state.notesMode -> stringResource(R.string.game_status_notes)
                else -> ""
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clickable(enabled = state.persistenceStatus == PersistenceStatus.Unsaved) {
                    viewModel.retryPersistence()
                },
        )

        SoftkeyBar(
            left = Softkey(stringResource(R.string.game_hint_key_call), stringResource(R.string.game_hint_label_hint)) { viewModel.hint() },
            center = Softkey(stringResource(R.string.game_hint_key_star), stringResource(R.string.game_hint_label_more)) { onMore() },
            right = Softkey(stringResource(R.string.game_hint_key_pound), stringResource(R.string.game_hint_label_notes)) { viewModel.toggleNotesMode() },
        )
    }
}

private fun handleGameKey(
    event: androidx.compose.ui.input.key.KeyEvent,
    viewModel: GameViewModel,
    onMore: () -> Unit,
): Boolean {
    val number = event.key.numberShortcut()
    if (number != null) {
        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return true
        viewModel.placeDigit(number)
        return true
    }
    return when (event.key) {
        Key.DirectionCenter -> {
            if (isInitialPress(event.nativeKeyEvent.repeatCount)) {
                if (viewModel.state.value.loadStatus == GameLoadStatus.GenerationFailed) viewModel.retryGeneration()
                else viewModel.toggleNotesMode()
            }
            true
        }
        Key.Zero -> {
            if (isInitialPress(event.nativeKeyEvent.repeatCount)) viewModel.clearCell()
            true
        }
        Key.DirectionUp -> {
            viewModel.moveSelection(-1, 0)
            true
        }
        Key.DirectionDown -> {
            viewModel.moveSelection(1, 0)
            true
        }
        Key.DirectionLeft -> {
            viewModel.moveSelection(0, -1)
            true
        }
        Key.DirectionRight -> {
            viewModel.moveSelection(0, 1)
            true
        }
        Key.Call -> {
            if (isInitialPress(event.nativeKeyEvent.repeatCount)) viewModel.hint()
            true
        }
        Key.Multiply -> {
            if (isInitialPress(event.nativeKeyEvent.repeatCount)) onMore()
            true
        }
        Key.Pound -> {
            if (isInitialPress(event.nativeKeyEvent.repeatCount)) viewModel.toggleNotesMode()
            true
        }
        else -> false
    }
}

@Composable
fun GameGrid(
    state: GameState,
    modifier: Modifier = Modifier,
    conflicts: Set<Int> = emptySet(),
    onCellClick: (Int) -> Unit = {},
    onCandidateClick: (Int, Int) -> Unit = { _, _ -> },
) {
    val conflictSet = if (conflicts.isEmpty()) {
        val grid = IntArray(81) { i ->
            if (state.puzzle.getOrElse(i) { 0 } != 0) state.puzzle[i] else state.entries.getOrElse(i) { 0 }
        }
        SudokuRules.conflicts(grid)
    } else conflicts
    GameGrid(
        puzzle = state.puzzle,
        entries = state.entries,
        notes = state.notes,
        selected = state.selected,
        modifier = modifier,
        conflicts = conflictSet,
        onCellClick = onCellClick,
        onCandidateClick = onCandidateClick,
    )
}

@Composable
fun GameGrid(
    puzzle: IntArray,
    entries: IntArray,
    notes: Array<NoteMask>,
    selected: Int,
    modifier: Modifier = Modifier,
    conflicts: Set<Int> = emptySet(),
    onCellClick: (Int) -> Unit = {},
    onCandidateClick: (Int, Int) -> Unit = { _, _ -> },
) {
    val conflictSet = if (conflicts.isEmpty()) {
        val grid = IntArray(81) { i ->
            if (puzzle.getOrElse(i) { 0 } != 0) puzzle[i] else entries.getOrElse(i) { 0 }
        }
        SudokuRules.conflicts(grid)
    } else conflicts
    Column(
        modifier = modifier.aspectRatio(1f),
    ) {
        for (r in 0 until 9) {
            Row(modifier = Modifier.weight(1f)) {
                for (c in 0 until 9) {
                    val index = r * 9 + c
                    SudokuCell(
                        index = index,
                        row = r,
                        col = c,
                        puzzle = puzzle,
                        entries = entries,
                        notes = notes,
                        selected = selected,
                        isConflict = index in conflictSet,
                        onClick = { onCellClick(index) },
                        onCandidateClick = { digit -> onCandidateClick(index, digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SudokuCell(
    index: Int,
    row: Int,
    col: Int,
    puzzle: IntArray,
    entries: IntArray,
    notes: Array<NoteMask>,
    selected: Int,
    isConflict: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onCandidateClick: (Int) -> Unit = {},
) {
    val given = puzzle.getOrElse(index) { 0 } != 0
    val entry = if (given) puzzle.getOrElse(index) { 0 } else entries.getOrElse(index) { 0 }
    val noteMask = notes.getOrElse(index) { 0 }
    val cellDescription = stringResource(R.string.game_cell_content_description)
    val isSelected = index == selected
    val selRow = selected / 9
    val selCol = selected % 9
    val selectedValue = if (puzzle.getOrElse(selected) { 0 } != 0) {
        puzzle.getOrElse(selected) { 0 }
    } else {
        entries.getOrElse(selected) { 0 }
    }
    val isPeer = !isSelected && (row == selRow || col == selCol)
    val isSameDigit = !isSelected && entry != 0 && entry == selectedValue
    val colors = FamilyTheme.colors
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isConflict -> MaterialTheme.colorScheme.errorContainer
        isSameDigit -> colors.accent.copy(alpha = 0.22f)
        isPeer -> colors.focusFill
        else -> MaterialTheme.colorScheme.surface
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                contentDescription = cellDescription
                testTag = "cell"
            }
            .clickable { onClick() }
            .background(bgColor)
            .drawCellBorders(
                row = row,
                col = col,
                thinColor = colors.divider,
                thickColor = colors.textSecondary.copy(alpha = 0.65f),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (entry != 0) {
            Text(
                text = entry.toString(),
                fontSize = 18.sp,
                fontWeight = if (given) FontWeight.Bold else FontWeight.Normal,
                color = if (isConflict) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            // candidates
            val cands = Notes.candidates(noteMask)
            if (cands.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(1.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    for (gr in 0 until 3) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            for (gc in 0 until 3) {
                                val digit = gr * 3 + gc + 1
                                val present = digit in cands
                                // Compose's input layer expands small touch targets beyond the visible slot,
                                // so no minimumInteractiveComponentSize() is applied here (it would overflow ~13dp slots).
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics { testTag = "candidate" }
                                        .clickable(enabled = present) {
                                            if (present) onCandidateClick(digit)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (present) {
                                        Text(
                                            text = digit.toString(),
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.drawCellBorders(
    row: Int,
    col: Int,
    thinColor: androidx.compose.ui.graphics.Color,
    thickColor: androidx.compose.ui.graphics.Color,
): Modifier = this.then(
    Modifier.drawBehind {
        val thin = 1.dp.toPx()
        val thick = 2.dp.toPx()
        val w = size.width
        val h = size.height
        // right border: cage boundaries (every third column, including the
        // outer right edge) are heavier and higher contrast than cell dividers.
        val rightIsCage = col % 3 == 2
        drawLine(
            color = if (rightIsCage) thickColor else thinColor,
            start = Offset(w, 0f),
            end = Offset(w, h),
            strokeWidth = if (rightIsCage) thick else thin,
        )
        // bottom border
        val bottomIsCage = row % 3 == 2
        drawLine(
            color = if (bottomIsCage) thickColor else thinColor,
            start = Offset(0f, h),
            end = Offset(w, h),
            strokeWidth = if (bottomIsCage) thick else thin,
        )
        // left outer
        if (col == 0) {
            drawLine(thickColor, start = Offset(0f, 0f), end = Offset(0f, h), strokeWidth = thick)
        }
        // top outer
        if (row == 0) {
            drawLine(thickColor, start = Offset(0f, 0f), end = Offset(w, 0f), strokeWidth = thick)
        }
    },
)
