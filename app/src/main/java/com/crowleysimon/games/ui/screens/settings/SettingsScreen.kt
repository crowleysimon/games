package com.crowleysimon.games.ui.screens.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crowleysimon.games.R
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.settings.HintBarStyle
import com.crowleysimon.games.settings.ThemeMode
import com.crowleysimon.family.ui.components.DpadList
import com.crowleysimon.family.ui.components.FocusableRow
import com.crowleysimon.family.ui.components.Hint
import com.crowleysimon.family.ui.components.HintBar
import com.crowleysimon.family.ui.components.ScreenHeader
import com.crowleysimon.family.ui.input.numberedSemantics
import com.crowleysimon.family.ui.input.shortcutNumberFor

/**
 * Settings screen: the family live-state row pattern.
 *
 * Three rows — hint-bar style, default difficulty, show timer — each render the
 * current value and adjust with Left/Right; OK cycles a row forward (the show
 * timer row toggles). One [DpadList] owns focus and the [HintBar] stays last,
 * below the weight(1f) list, so the screen keeps the app's height contract.
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel? = null,
    onBack: () -> Unit = {},
) {
    val hintBarStyle by (viewModel?.hintBarStyle)?.collectAsState()
        ?: remember { mutableStateOf(HintBarStyle.DEFAULT) }
    val defaultDifficulty by (viewModel?.defaultDifficulty)?.collectAsState()
        ?: remember { mutableStateOf(Difficulty.MEDIUM) }
    val showTimer by (viewModel?.showTimer)?.collectAsState()
        ?: remember { mutableStateOf(true) }
    val themeMode by (viewModel?.themeMode)?.collectAsState()
        ?: remember { mutableStateOf(ThemeMode.SYSTEM) }
    val canFollowFamily by (viewModel?.canFollowFamily)?.collectAsState()
        ?: remember { mutableStateOf(false) }

    val hintStyleLabel = when (hintBarStyle) {
        HintBarStyle.DEFAULT -> stringResource(R.string.settings_hint_style_default)
        HintBarStyle.COMPACT -> stringResource(R.string.settings_hint_style_compact)
        HintBarStyle.OFF -> stringResource(R.string.settings_hint_style_off)
    }
    val themeLabel = when (themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
    }
    val timerLabel = stringResource(if (showTimer) R.string.common_on else R.string.common_off)

    val rows = buildList {
        add(
            SettingsRow(
                key = "hintbar",
                text = stringResource(R.string.settings_hint_bar, hintStyleLabel),
                action = { viewModel?.cycleHintBarStyle(1) },
                adjust = { direction -> viewModel?.cycleHintBarStyle(direction) },
            ),
        )
        add(
            SettingsRow(
                key = "difficulty",
                text = stringResource(
                    R.string.settings_default_difficulty,
                    stringResource(defaultDifficulty.labelRes),
                ),
                action = { viewModel?.cycleDefaultDifficulty(1) },
                adjust = { direction -> viewModel?.cycleDefaultDifficulty(direction) },
            ),
        )
        add(
            SettingsRow(
                key = "timer",
                text = stringResource(R.string.settings_show_timer, timerLabel),
                action = { viewModel?.setShowTimer(!showTimer) },
                adjust = { direction -> viewModel?.setShowTimer(direction > 0) },
            ),
        )
        add(
            SettingsRow(
                key = "theme",
                text = stringResource(R.string.settings_theme, themeLabel),
                action = { viewModel?.cycleThemeMode(1) },
                adjust = { direction -> viewModel?.cycleThemeMode(direction) },
            ),
        )
        if (canFollowFamily) {
            add(
                SettingsRow(
                    key = "follow_family",
                    text = stringResource(R.string.settings_follow_family),
                    action = { viewModel?.clearAppearanceOverrides() },
                ),
            )
        }
    }
    val numbered = rows.mapIndexed { index, row -> index to row }

    var selected by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(numbered.size) {
        if (numbered.isNotEmpty()) selected = selected.coerceIn(0, numbered.lastIndex)
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.title_settings))

        Box(modifier = Modifier.weight(1f)) {
            DpadList(
                items = numbered,
                keyOf = { (_, row) -> row.key },
                selectedIndex = selected.coerceIn(0, numbered.lastIndex),
                onSelectedIndexChange = { selected = it },
                onConfirm = { (_, row) -> row.action?.invoke() },
                numberedItems = numbered.size.coerceAtMost(9),
                onHorizontal = { direction ->
                    val adjust = numbered.getOrNull(selected)?.second?.adjust
                    if (adjust != null) {
                        adjust(direction)
                        true
                    } else {
                        false
                    }
                },
            ) { (index, item), focused ->
                FocusableRow(
                    focused = focused,
                    onClick = {
                        selected = index
                        item.action?.invoke()
                    },
                    shortcutNumber = shortcutNumberFor(index),
                    hideShortcutSemantics = true,
                ) {
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.numberedSemantics(index, item.text),
                    )
                }
            }
        }

        val focusedAdjust = numbered.getOrNull(selected.coerceIn(0, numbered.lastIndex))?.second?.adjust
        HintBar(
            hints = if (focusedAdjust != null) {
                listOf(
                    Hint(
                        stringResource(R.string.settings_hint_key_adjust),
                        stringResource(R.string.settings_hint_label_adjust),
                    ) { focusedAdjust(1) },
                )
            } else {
                emptyList()
            },
        )
    }
}

/** A settings row as this screen builds it: label text plus its OK action and Left/Right adjust. */
private data class SettingsRow(
    val key: String,
    val text: String,
    val action: (() -> Unit)? = null,
    val adjust: ((direction: Int) -> Unit)? = null,
)
