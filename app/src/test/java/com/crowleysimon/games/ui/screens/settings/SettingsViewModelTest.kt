package com.crowleysimon.games.ui.screens.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.viewModelScope
import com.crowleysimon.family.ui.components.FamilyHintBarStyle
import com.crowleysimon.family.ui.prefs.FamilyPreferences
import com.crowleysimon.family.ui.prefs.FamilyThemeMode
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.settings.HintBarStyle
import com.crowleysimon.games.settings.SettingsStore
import com.crowleysimon.games.settings.ThemeMode
import com.crowleysimon.games.testing.MainDispatcherRule
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = mutableListOf<SettingsViewModel>()

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
    }

    private fun newStore(
        familyPreferences: Flow<FamilyPreferences?> = flowOf(null),
    ): SettingsStore = SettingsStore(InMemoryPreferencesDataStore(), familyPreferences)

    private fun newViewModel(store: SettingsStore): SettingsViewModel =
        SettingsViewModel(store).also { viewModels += it }

    @Test
    fun `right cycles the hint bar style and left walks it back`() = runTest {
        val store = newStore()
        val vm = newViewModel(store)

        vm.cycleHintBarStyle(1)
        vm.hintBarStyle.first { it == HintBarStyle.COMPACT }
        assertEquals(
            HintBarStyle.COMPACT,
            store.settings.first { it.hintBarStyle == HintBarStyle.COMPACT }.hintBarStyle,
        )

        vm.cycleHintBarStyle(1)
        vm.hintBarStyle.first { it == HintBarStyle.OFF }
        assertEquals(
            HintBarStyle.OFF,
            store.settings.first { it.hintBarStyle == HintBarStyle.OFF }.hintBarStyle,
        )

        vm.cycleHintBarStyle(-1)
        vm.hintBarStyle.first { it == HintBarStyle.COMPACT }
        assertEquals(
            HintBarStyle.COMPACT,
            store.settings.first { it.hintBarStyle == HintBarStyle.COMPACT }.hintBarStyle,
        )
    }

    @Test
    fun `the default difficulty cycle wraps in both directions`() = runTest {
        val store = newStore()
        val vm = newViewModel(store)

        // MEDIUM -> EASY -> (wrap) EXPERT -> EASY.
        vm.cycleDefaultDifficulty(-1)
        vm.defaultDifficulty.first { it == Difficulty.EASY }
        assertEquals(
            Difficulty.EASY,
            store.settings.first { it.defaultDifficulty == Difficulty.EASY }.defaultDifficulty,
        )

        vm.cycleDefaultDifficulty(-1)
        vm.defaultDifficulty.first { it == Difficulty.EXPERT }
        assertEquals(
            Difficulty.EXPERT,
            store.settings.first { it.defaultDifficulty == Difficulty.EXPERT }.defaultDifficulty,
        )

        vm.cycleDefaultDifficulty(1)
        vm.defaultDifficulty.first { it == Difficulty.EASY }
        assertEquals(
            Difficulty.EASY,
            store.settings.first { it.defaultDifficulty == Difficulty.EASY }.defaultDifficulty,
        )
    }

    @Test
    fun `show timer is a directional toggle`() = runTest {
        val store = newStore()
        val vm = newViewModel(store)

        vm.setShowTimer(false)
        assertEquals(false, store.settings.first { !it.showTimer }.showTimer)

        vm.setShowTimer(true)
        assertEquals(true, store.settings.first { it.showTimer }.showTimer)
    }

    @Test
    fun `the theme mode cycle wraps in both directions`() = runTest {
        val store = newStore()
        val vm = newViewModel(store)

        vm.cycleThemeMode(1)
        vm.themeMode.first { it == ThemeMode.LIGHT }
        assertEquals(ThemeMode.LIGHT, store.themeModeOverride.first())

        vm.cycleThemeMode(1)
        vm.themeMode.first { it == ThemeMode.DARK }

        vm.cycleThemeMode(1)
        vm.themeMode.first { it == ThemeMode.SYSTEM }

        vm.cycleThemeMode(-1)
        vm.themeMode.first { it == ThemeMode.DARK }
    }

    @Test
    fun `follow family is not offered when the family provider is unavailable`() = runTest {
        val store = newStore(familyPreferences = flowOf(null))
        val vm = newViewModel(store)

        vm.cycleThemeMode(1)
        vm.themeMode.first { it == ThemeMode.LIGHT }
        assertTrue(store.hasAppearanceOverride.first())
        assertFalse(vm.canFollowFamily.value)
    }

    @Test
    fun `follow family is offered only while a local override shadows the provider`() = runTest {
        val store = newStore(
            familyPreferences = flowOf(
                FamilyPreferences(FamilyThemeMode.DARK, FamilyHintBarStyle.COMPACT),
            ),
        )
        val vm = newViewModel(store)

        vm.themeMode.first { it == ThemeMode.DARK }
        assertFalse(vm.canFollowFamily.value)

        // DARK wraps forward to SYSTEM, which is a local override of the
        // provider's DARK default.
        vm.cycleThemeMode(1)
        vm.themeMode.first { it == ThemeMode.SYSTEM }
        assertTrue(vm.canFollowFamily.first { it })

        vm.clearAppearanceOverrides()
        vm.themeMode.first { it == ThemeMode.DARK }
        assertFalse(vm.canFollowFamily.first { !it })
    }
}

/**
 * A synchronous, in-memory stand-in for the preferences file. Updates land
 * before [DataStore.updateData] returns, so a row's write is observable
 * immediately and cannot be lost to IO scheduling.
 */
private class InMemoryPreferencesDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())

    override val data: Flow<Preferences> = state

    override suspend fun updateData(
        transform: suspend (t: Preferences) -> Preferences,
    ): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}
