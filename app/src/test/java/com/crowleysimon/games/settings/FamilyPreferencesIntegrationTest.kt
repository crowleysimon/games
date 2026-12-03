package com.crowleysimon.games.settings

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Looper
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.crowleysimon.family.ui.prefs.FamilyPreferencesClient
import com.crowleysimon.family.ui.prefs.FamilyPreferencesContract
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class FamilyPreferencesIntegrationTest {

    private fun newStore(context: Context, scope: CoroutineScope): SettingsStore =
        SettingsStore(
            dataStore = PreferenceDataStoreFactory.create(scope = scope) {
                context.cacheDir.resolve("family-prefs-${UUID.randomUUID()}.preferences_pb")
            },
            familyPreferences = FamilyPreferencesClient.observe(context),
        )

    @Test
    fun `falls back to system theme and default hint bar when Settings provider is absent`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val store = newStore(context, scope)
            val current = store.settings.first()
            assertEquals(ThemeMode.SYSTEM, current.themeMode)
            assertEquals(HintBarStyle.DEFAULT, current.hintBarStyle)
            assertNull(store.themeModeOverride.first())
            assertNull(store.hintBarStyleOverride.first())
            assertFalse(store.isFamilyPreferencesAvailable.first())
            assertFalse(store.hasAppearanceOverride.first())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `reflects family provider defaults and gives local overrides precedence until cleared`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Robolectric.buildContentProvider(FakeFamilyPrefsProvider::class.java)
            .create(FamilyPreferencesContract.AUTHORITY)
        FakeFamilyPrefsProvider.theme = "DARK"
        FakeFamilyPrefsProvider.hint = "COMPACT"

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val store = newStore(context, scope)

            // Follows family provider when no local override is saved.
            val initial = store.settings.first()
            assertTrue(store.isFamilyPreferencesAvailable.first())
            assertEquals(ThemeMode.DARK, initial.themeMode)
            assertEquals(HintBarStyle.COMPACT, initial.hintBarStyle)
            assertFalse(store.hasAppearanceOverride.first())

            // Local overrides take precedence over family values.
            store.setThemeMode(ThemeMode.LIGHT)
            store.setHintBarStyle(HintBarStyle.OFF)
            val overridden = store.settings.first { it.themeMode == ThemeMode.LIGHT && it.hintBarStyle == HintBarStyle.OFF }
            assertEquals(ThemeMode.LIGHT, overridden.themeMode)
            assertEquals(HintBarStyle.OFF, overridden.hintBarStyle)
            assertEquals(ThemeMode.LIGHT, store.themeModeOverride.first())
            assertEquals(HintBarStyle.OFF, store.hintBarStyleOverride.first())
            assertTrue(store.hasAppearanceOverride.first())

            // Clearing overrides ("Follow family") returns to family provider values.
            store.clearAppearanceOverrides()
            shadowOf(Looper.getMainLooper()).idle()
            withTimeout(5_000) {
                val restored = store.settings.first { it.themeMode == ThemeMode.DARK && it.hintBarStyle == HintBarStyle.COMPACT }
                assertEquals(ThemeMode.DARK, restored.themeMode)
                assertEquals(HintBarStyle.COMPACT, restored.hintBarStyle)
            }
            assertNull(store.themeModeOverride.first())
            assertNull(store.hintBarStyleOverride.first())
            assertFalse(store.hasAppearanceOverride.first())
        } finally {
            scope.cancel()
        }
    }

    class FakeFamilyPrefsProvider : ContentProvider() {
        companion object {
            var theme: String = "SYSTEM"
            var hint: String = "DEFAULT"
        }

        override fun onCreate(): Boolean = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor = MatrixCursor(FamilyPreferencesContract.PROJECTION).apply {
            addRow(arrayOf(theme, hint))
        }

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
    }
}
