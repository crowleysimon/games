package com.crowleysimon.games.towerdefence.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.crowleysimon.family.ui.components.ConfirmDialog
import com.crowleysimon.family.ui.components.Hint
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.input.isInitialPress
import com.crowleysimon.games.R
import com.crowleysimon.games.towerdefence.engine.Enemy
import com.crowleysimon.games.towerdefence.engine.EnemyType
import com.crowleysimon.games.towerdefence.engine.Tower
import com.crowleysimon.games.towerdefence.engine.TowerDefenceBoard
import com.crowleysimon.games.towerdefence.engine.TowerDefenceRules
import com.crowleysimon.games.towerdefence.engine.TowerType
import com.crowleysimon.games.towerdefence.engine.WavePhase

@Composable
fun TowerDefenceScreen(
    viewModel: TowerDefenceViewModel,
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

    val focusedTower = state.board.towers[state.cursor]
    val cursorOnPath = TowerDefenceRules.isPathCell(state.cursor)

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
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.activateCursor()
                        true
                    }
                    Key.One, Key.NumPad1 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.buildAtCursor(TowerType.ARCHER)
                        true
                    }
                    Key.Two, Key.NumPad2 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.buildAtCursor(TowerType.FROST)
                        true
                    }
                    Key.Three, Key.NumPad3 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.buildAtCursor(TowerType.CANNON)
                        true
                    }
                    Key.Zero, Key.NumPad0 -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.sellAtCursor()
                        true
                    }
                    Key.Pound -> {
                        if (!isInitialPress(event.nativeKeyEvent.repeatCount)) return@onPreviewKeyEvent true
                        viewModel.sendWaveOrToggleSpeed()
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
        ScreenHeader(title = stringResource(R.string.title_towerdefence))

        // Compact HUD row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.td_hud_wave, state.board.wave, TowerDefenceRules.MAX_WAVES),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.td_hud_lives, state.board.lives),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (state.board.lives <= 3) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.td_hud_gold, state.board.gold),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            val phaseLabel = when {
                state.board.phase == WavePhase.PREP -> stringResource(R.string.td_phase_prep)
                !state.running -> stringResource(R.string.td_phase_paused)
                state.fastForward -> stringResource(R.string.td_speed_2x)
                else -> stringResource(R.string.td_speed_1x)
            }
            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }

        // Square 9x9 board
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val boardSize = minOf(maxWidth, maxHeight)
                TowerDefenceBoardGrid(
                    board = state.board,
                    cursor = state.cursor,
                    selectedTowerType = state.selectedTowerType,
                    onSelectCell = { viewModel.selectCell(it) },
                    modifier = Modifier
                        .size(boardSize)
                        .testTag("board"),
                )
            }
        }

        // Contextual status line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val statusText = statusMessage(state, focusedTower, cursorOnPath)
            val isAlert = state.notice != null || state.board.gameOver
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isAlert) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        HintBar(
            hints = buildList {
                if (state.board.gameOver) {
                    add(
                        Hint(
                            stringResource(R.string.complete_hint_key_ok),
                            stringResource(R.string.game_2048_new_game_confirm),
                        ) { viewModel.newGame() },
                    )
                } else {
                    val okLabel = when {
                        focusedTower != null -> stringResource(R.string.td_hint_upgrade)
                        !cursorOnPath -> stringResource(R.string.td_hint_build)
                        state.board.phase == WavePhase.PREP -> stringResource(R.string.td_hint_wave)
                        state.running -> stringResource(R.string.snake_hint_pause)
                        else -> stringResource(R.string.td_hint_resume)
                    }
                    add(
                        Hint(stringResource(R.string.complete_hint_key_ok), okLabel) {
                            viewModel.activateCursor()
                        },
                    )
                    val poundLabel = when {
                        state.board.phase == WavePhase.PREP -> stringResource(R.string.td_hint_wave)
                        !state.running -> stringResource(R.string.td_hint_resume)
                        state.fastForward -> stringResource(R.string.td_speed_1x)
                        else -> stringResource(R.string.td_speed_2x)
                    }
                    add(
                        Hint(stringResource(R.string.game_hint_key_pound), poundLabel) {
                            viewModel.sendWaveOrToggleSpeed()
                        },
                    )
                }
                add(
                    Hint(
                        stringResource(R.string.game_hint_key_star),
                        stringResource(R.string.game_hint_label_more),
                    ) {
                        viewModel.pause()
                        onMore()
                    },
                )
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
private fun statusMessage(
    state: TowerDefenceUiState,
    focusedTower: Tower?,
    cursorOnPath: Boolean,
): String {
    if (state.board.won) {
        return stringResource(R.string.td_status_won, state.board.score)
    }
    if (state.board.gameOver) {
        return stringResource(R.string.td_status_lost, state.board.wave, state.board.score)
    }
    when (state.notice) {
        TowerDefenceNotice.NOT_ENOUGH_GOLD -> return stringResource(R.string.td_notice_no_gold)
        TowerDefenceNotice.PATH_BLOCKED -> return stringResource(R.string.td_notice_path_blocked)
        TowerDefenceNotice.MAX_LEVEL -> return stringResource(R.string.td_notice_max_level)
        null -> Unit
    }
    if (focusedTower != null) {
        val name = when (focusedTower.type) {
            TowerType.ARCHER -> stringResource(R.string.td_tower_archer)
            TowerType.FROST -> stringResource(R.string.td_tower_frost)
            TowerType.CANNON -> stringResource(R.string.td_tower_cannon)
        }
        val upgradeCost = focusedTower.upgradeCost()
        return if (upgradeCost != null) {
            stringResource(
                R.string.td_status_tower_upgrade,
                name,
                focusedTower.level,
                upgradeCost,
                focusedTower.sellValue(),
            )
        } else {
            stringResource(
                R.string.td_status_tower_max,
                name,
                focusedTower.level,
                focusedTower.sellValue(),
            )
        }
    }
    if (cursorOnPath) {
        return when {
            state.board.phase == WavePhase.PREP ->
                stringResource(R.string.td_status_path_prep, state.board.wave + 1)
            !state.running ->
                stringResource(R.string.td_status_path_paused)
            else ->
                stringResource(R.string.td_status_path_wave)
        }
    }
    return stringResource(R.string.td_status_build)
}

@Composable
private fun TowerDefenceBoardGrid(
    board: TowerDefenceBoard,
    cursor: Int,
    selectedTowerType: TowerType,
    onSelectCell: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rangePreview = remember(cursor, board.towers, selectedTowerType) {
        val tower = board.towers[cursor]
        when {
            tower != null -> TowerDefenceRules.cellsInRange(cursor, tower.range())
            !TowerDefenceRules.isPathCell(cursor) -> TowerDefenceRules.cellsInRange(cursor, selectedTowerType.range)
            else -> emptySet()
        }
    }

    val enemiesByCell = remember(board.enemies) {
        board.enemies.groupBy { TowerDefenceRules.PATH[it.pathIndex] }
    }

    val archerColor = MaterialTheme.colorScheme.primary
    val frostColor = MaterialTheme.colorScheme.tertiary
    val cannonColor = MaterialTheme.colorScheme.secondary
    val enemyColor = MaterialTheme.colorScheme.error

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(6.dp))
            .padding(2.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0 until TowerDefenceRules.SIZE) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0 until TowerDefenceRules.SIZE) {
                        val cell = row * TowerDefenceRules.SIZE + col
                        val isCursor = cell == cursor
                        val isPath = cell in TowerDefenceRules.PATH_SET
                        val inRange = cell in rangePreview
                        val tower = board.towers[cell]
                        val cellEnemies = enemiesByCell[cell].orEmpty()

                        val baseColor = when {
                            tower != null -> when (tower.type) {
                                TowerType.ARCHER -> archerColor
                                TowerType.FROST -> frostColor
                                TowerType.CANNON -> cannonColor
                            }
                            cell == TowerDefenceRules.START_CELL -> MaterialTheme.colorScheme.primaryContainer
                            cell == TowerDefenceRules.BASE_CELL -> MaterialTheme.colorScheme.errorContainer
                            isPath -> MaterialTheme.colorScheme.surfaceContainerHighest
                            else -> MaterialTheme.colorScheme.surfaceContainerLowest
                        }

                        val cellColor = if (inRange && tower == null) {
                            Color(
                                red = baseColor.red * 0.86f + archerColor.red * 0.14f,
                                green = baseColor.green * 0.86f + archerColor.green * 0.14f,
                                blue = baseColor.blue * 0.86f + archerColor.blue * 0.14f,
                                alpha = 1f,
                            )
                        } else {
                            baseColor
                        }

                        val borderModifier = if (isCursor) {
                            Modifier.border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(3.dp),
                            )
                        } else {
                            Modifier
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(0.5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(cellColor)
                                .then(borderModifier)
                                .clickable { onSelectCell(cell) },
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                tower != null -> TowerCellContent(tower = tower)
                                cellEnemies.isNotEmpty() -> EnemyCellContent(
                                    enemies = cellEnemies,
                                    enemyColor = enemyColor,
                                    slowColor = frostColor,
                                )
                                cell == TowerDefenceRules.START_CELL -> Text(
                                    text = "S",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                cell == TowerDefenceRules.BASE_CELL -> Text(
                                    text = "♥",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Shot beams overlay
        if (board.lastShots.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / TowerDefenceRules.SIZE
                val cellH = size.height / TowerDefenceRules.SIZE
                for (shot in board.lastShots) {
                    val startX = (shot.fromCell % TowerDefenceRules.SIZE + 0.5f) * cellW
                    val startY = (shot.fromCell / TowerDefenceRules.SIZE + 0.5f) * cellH
                    val endX = (shot.toCell % TowerDefenceRules.SIZE + 0.5f) * cellW
                    val endY = (shot.toCell / TowerDefenceRules.SIZE + 0.5f) * cellH
                    val color = when (shot.type) {
                        TowerType.ARCHER -> archerColor
                        TowerType.FROST -> frostColor
                        TowerType.CANNON -> cannonColor
                    }
                    drawLine(
                        color = color.copy(alpha = 0.85f),
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = if (shot.type == TowerType.CANNON) 3.5f else 2f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun TowerCellContent(tower: Tower) {
    val contentColor = when (tower.type) {
        TowerType.ARCHER -> MaterialTheme.colorScheme.onPrimary
        TowerType.FROST -> MaterialTheme.colorScheme.onTertiary
        TowerType.CANNON -> MaterialTheme.colorScheme.onSecondary
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = tower.type.shortLabel,
            fontSize = 10.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
            repeat(tower.level) {
                Box(
                    modifier = Modifier
                        .size(2.5.dp)
                        .background(contentColor, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun EnemyCellContent(
    enemies: List<Enemy>,
    enemyColor: Color,
    slowColor: Color,
) {
    val lead = enemies.maxBy { it.pathIndex }
    val hpFraction = (lead.hp.toFloat() / lead.maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val markerSize = when (lead.type) {
        EnemyType.RUNNER -> 8.dp
        EnemyType.WALKER -> 10.dp
        EnemyType.TANK -> 12.dp
        EnemyType.BOSS -> 14.dp
    }
    val shape = when (lead.type) {
        EnemyType.TANK, EnemyType.BOSS -> RoundedCornerShape(3.dp)
        else -> CircleShape
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(1.5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(markerSize)
                    .background(enemyColor, shape)
                    .then(
                        if (lead.slowTicks > 0) {
                            Modifier.border(1.5.dp, slowColor, shape)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (lead.type == EnemyType.BOSS) {
                    Text(
                        text = "B",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onError,
                    )
                } else if (enemies.size > 1) {
                    Text(
                        text = enemies.size.coerceAtMost(9).toString(),
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onError,
                    )
                }
            }
        }
        // Slim HP bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(1.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(hpFraction)
                    .fillMaxHeight()
                    .background(enemyColor, RoundedCornerShape(1.dp)),
            )
        }
    }
}
