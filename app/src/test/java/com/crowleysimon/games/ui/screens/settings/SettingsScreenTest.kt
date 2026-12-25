package com.crowleysimon.games.ui.screens.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.viewModelScope
import com.crowleysimon.family.ui.components.FamilyHintBarStyle
import com.crowleysimon.family.ui.prefs.FamilyPreferences
import com.crowleysimon.family.ui.prefs.FamilyThemeMode
import com.crowleysimon.games.settings.HintBarStyle
import com.crowleysimon.games.settings.SettingsStore
import com.crowleysimon.games.settings.ThemeMode
import com.crowleysimon.games.sudoku.game.Difficulty
import com.crowleysimon.games.testing.MainDispatcherRule
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.commonui.SettingsRobot
import java.io.File
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsScreenTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = ScreenTestHarness()

    private val settings = SettingsRobot(composeRule)

    private val viewModels = mutableListOf<SettingsViewModel>()

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
    }

    private fun newStore(
        familyPreferences: Flow<FamilyPreferences?> = flowOf(null),
    ): SettingsStore {
        val file = File.createTempFile("settings", ".preferences_pb").apply { delete() }
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create { file }
        return SettingsStore(dataStore, familyPreferences)
    }

    private fun show(store: SettingsStore = newStore()): SettingsViewModel {
        val vm = SettingsViewModel(store).also { viewModels += it }
        settings.show(vm, onBack = {})
        return vm
    }

    @Test
    fun rendersTheSettingsRows() {
        show()
        settings.assertDefaultRowsExist()
    }

    @Test
    fun rightCyclesTheThemeMode() {
        show()

        settings.moveDown(times = 3)
        settings.awaitTheme(ThemeMode.SYSTEM)

        settings.adjustRight()
        settings.awaitTheme(ThemeMode.LIGHT)
    }

    @Test
    fun followFamilyIsHiddenWhenNoFamilyProviderIsInstalled() {
        val store = newStore()
        runBlocking { store.setThemeMode(ThemeMode.DARK) }
        show(store)

        settings.assertFollowFamilyRowAbsent()
    }

    @Test
    fun rightCyclesTheHintBarStyleAndLeftWalksItBack() {
        show()

        settings.adjustRight()
        settings.awaitHintBarStyle(HintBarStyle.COMPACT)

        settings.adjustRight()
        settings.awaitHintBarStyle(HintBarStyle.OFF)

        settings.adjustLeft()
        settings.awaitHintBarStyle(HintBarStyle.COMPACT)
    }

    @Test
    fun leftTurnsTheShowTimerRowOff() {
        show()

        settings.moveDown(times = 2)
        settings.awaitShowTimer(shown = true)

        settings.adjustLeft()
        settings.awaitShowTimer(shown = false)
    }

    @Test
    fun okAdvancesTheDefaultDifficulty() {
        show()

        settings.moveDown()
        settings.awaitDefaultDifficulty(Difficulty.MEDIUM)

        settings.confirm()
        settings.awaitDefaultDifficulty(Difficulty.HARD)
    }

    @Test
    fun okTogglesTheShowTimerRow() {
        show()

        settings.moveDown(times = 2)
        settings.awaitShowTimer(shown = true)

        settings.confirm()
        settings.awaitShowTimer(shown = false)

        settings.confirm()
        settings.awaitShowTimer(shown = true)
    }

    @Test
    fun tappingHintBarRowCyclesStyle() {
        show()

        settings.clickDefaultHintBarRow()
        settings.awaitHintBarStyle(HintBarStyle.COMPACT)
    }

    @Test
    fun followFamilyRowHidesTheAdjustHint() {
        val store = newStore(
            familyPreferences = flowOf(
                FamilyPreferences(FamilyThemeMode.DARK, FamilyHintBarStyle.DEFAULT),
            ),
        )
        runBlocking { store.setThemeMode(ThemeMode.LIGHT) }
        show(store)

        settings.awaitFollowFamilyRow()
        settings.assertAdjustHintExists()

        settings.moveDown(times = 4)
        settings.waitForIdle()

        settings.assertAdjustHintAbsent()
    }
}
