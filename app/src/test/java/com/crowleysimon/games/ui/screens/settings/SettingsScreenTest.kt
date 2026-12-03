package com.crowleysimon.games.ui.screens.settings

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.viewModelScope
import com.crowleysimon.games.settings.SettingsStore
import com.crowleysimon.games.settings.ThemeMode
import com.crowleysimon.games.testing.MainDispatcherRule
import java.io.File
import kotlinx.coroutines.cancel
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
    val composeRule = createComposeRule()

    private val viewModels = mutableListOf<SettingsViewModel>()

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
    }

    private fun newStore(): SettingsStore {
        val file = File.createTempFile("settings", ".preferences_pb").apply { delete() }
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create { file }
        return SettingsStore(dataStore)
    }

    private fun show(store: SettingsStore = newStore()): SettingsViewModel {
        val vm = SettingsViewModel(store).also { viewModels += it }
        composeRule.setContent { SettingsScreen(viewModel = vm, onBack = {}) }
        composeRule.waitForIdle()
        return vm
    }

    private fun awaitText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun rendersTheSettingsRows() {
        show()
        composeRule.onNodeWithText("1 Hint bar: Default").assertExists()
        composeRule.onNodeWithText("2 Default difficulty: MEDIUM").assertExists()
        composeRule.onNodeWithText("3 Show timer: On").assertExists()
        composeRule.onNodeWithText("4 Theme: System").assertExists()
    }

    @Test
    fun rightCyclesTheThemeMode() {
        show()

        repeat(3) { composeRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) } }
        awaitText("4 Theme: System")

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        awaitText("4 Theme: Light")
    }

    @Test
    fun followFamilyIsHiddenWhenNoFamilyProviderIsInstalled() {
        val store = newStore()
        runBlocking { store.setThemeMode(ThemeMode.DARK) }
        show(store)

        composeRule.onAllNodesWithText("5 Follow family").assertCountEquals(0)
    }

    @Test
    fun rightCyclesTheHintBarStyleAndLeftWalksItBack() {
        show()

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        awaitText("1 Hint bar: Compact")

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        awaitText("1 Hint bar: Off")

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        awaitText("1 Hint bar: Compact")
    }

    @Test
    fun leftTurnsTheShowTimerRowOff() {
        show()

        repeat(2) { composeRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) } }
        awaitText("3 Show timer: On")

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        awaitText("3 Show timer: Off")
    }

    @Test
    fun okAdvancesTheDefaultDifficulty() {
        show()

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        awaitText("2 Default difficulty: MEDIUM")

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        awaitText("2 Default difficulty: HARD")
    }

    @Test
    fun okTogglesTheShowTimerRow() {
        show()

        repeat(2) { composeRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) } }
        awaitText("3 Show timer: On")

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        awaitText("3 Show timer: Off")

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        awaitText("3 Show timer: On")
    }
}
