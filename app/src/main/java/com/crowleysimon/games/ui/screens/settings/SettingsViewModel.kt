package com.crowleysimon.games.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.settings.HintBarStyle
import com.crowleysimon.games.settings.SettingsStore
import com.crowleysimon.games.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The Settings screen's state and intents.
 *
 * Each row is a "live-state" row: it renders the current value from
 * [SettingsStore] and Left/Right adjusts it. The adjustments wrap around so a
 * held direction can never strand the user at the end of a cycle.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
) : ViewModel() {

    val hintBarStyle: StateFlow<HintBarStyle> = settingsStore.settings
        .map { it.hintBarStyle }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HintBarStyle.DEFAULT)

    val defaultDifficulty: StateFlow<Difficulty> = settingsStore.settings
        .map { it.defaultDifficulty }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Difficulty.MEDIUM)

    val showTimer: StateFlow<Boolean> = settingsStore.settings
        .map { it.showTimer }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val themeMode: StateFlow<ThemeMode> = settingsStore.settings
        .map { it.themeMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val canFollowFamily: StateFlow<Boolean> = combine(
        settingsStore.isFamilyPreferencesAvailable,
        settingsStore.hasAppearanceOverride,
    ) { available, hasOverride ->
        available && hasOverride
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun cycleHintBarStyle(direction: Int = 1) {
        viewModelScope.launch {
            settingsStore.setHintBarStyle(cycle(HintBarStyle.entries, hintBarStyle.value, direction))
        }
    }

    fun cycleThemeMode(direction: Int = 1) {
        viewModelScope.launch {
            settingsStore.setThemeMode(cycle(ThemeMode.entries, themeMode.value, direction))
        }
    }

    fun clearAppearanceOverrides() {
        viewModelScope.launch {
            settingsStore.clearAppearanceOverrides()
        }
    }

    fun cycleDefaultDifficulty(direction: Int = 1) {
        viewModelScope.launch {
            settingsStore.setDefaultDifficulty(cycle(Difficulty.entries, defaultDifficulty.value, direction))
        }
    }

    fun setShowTimer(show: Boolean) {
        if (show == showTimer.value) return
        viewModelScope.launch { settingsStore.setShowTimer(show) }
    }

    /** The neighbour of [current] in [values], stepping by the sign of [direction] and wrapping. */
    private fun <T> cycle(values: List<T>, current: T, direction: Int): T {
        val index = values.indexOf(current).coerceAtLeast(0)
        val step = if (direction < 0) -1 else 1
        return values[(index + step + values.size) % values.size]
    }
}
