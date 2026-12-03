package com.crowleysimon.games.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.crowleysimon.games.sudoku.game.Difficulty
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsStoreTest {
    private fun newStore(): Pair<SettingsStore, File> {
        val file = File.createTempFile("settings", ".preferences_pb")
        file.delete()
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create { file }
        return SettingsStore(dataStore) to file
    }

    @Test
    fun defaults() = runTest {
        val (store, _) = newStore()
        assertEquals(Settings(HintBarStyle.DEFAULT, Difficulty.MEDIUM, true), store.settings.first())
    }

    @Test
    fun roundTripHintBarStyle() = runTest {
        val (store, _) = newStore()
        store.setHintBarStyle(HintBarStyle.COMPACT)
        assertEquals(HintBarStyle.COMPACT, store.settings.first().hintBarStyle)
    }

    @Test
    fun roundTripDefaultDifficulty() = runTest {
        val (store, _) = newStore()
        store.setDefaultDifficulty(Difficulty.HARD)
        assertEquals(Difficulty.HARD, store.settings.first().defaultDifficulty)
    }

    @Test
    fun roundTripShowTimer() = runTest {
        val (store, _) = newStore()
        store.setShowTimer(false)
        assertTrue(!store.settings.first().showTimer)
    }

    @Test
    fun roundTripThemeMode() = runTest {
        val (store, _) = newStore()
        store.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, store.settings.first().themeMode)
        assertEquals(ThemeMode.DARK, store.themeModeOverride.first())
        assertTrue(store.hasAppearanceOverride.first())
    }

    @Test
    fun `a read failure falls back to defaults instead of crashing`() = runTest {
        val store = SettingsStore(ThrowingDataStore())

        assertEquals(Settings(), store.settings.first())
        assertNull(store.themeModeOverride.first())
        assertNull(store.hintBarStyleOverride.first())
        assertFalse(store.hasAppearanceOverride.first())
    }

    /** Fails every read, standing in for a corrupt or unreadable preferences file. */
    private class ThrowingDataStore : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("corrupt") }

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences = throw IOException("corrupt")
    }
}
