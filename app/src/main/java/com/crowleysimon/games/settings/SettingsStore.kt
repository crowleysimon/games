package com.crowleysimon.games.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.crowleysimon.family.ui.prefs.FamilyPreferences
import com.crowleysimon.family.ui.prefs.FamilyPreferencesClient
import com.crowleysimon.games.sudoku.game.Difficulty
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Singleton
class SettingsStore(
    private val dataStore: DataStore<Preferences>,
    private val familyPreferences: Flow<FamilyPreferences?> = flowOf(null),
) {
    @Inject
    constructor(
        dataStore: DataStore<Preferences>,
        @ApplicationContext context: Context,
    ) : this(dataStore, FamilyPreferencesClient.observe(context))

    private companion object {
        val HINT_BAR_STYLE_KEY = stringPreferencesKey("hint_bar_style")
        val DEFAULT_DIFFICULTY_KEY = stringPreferencesKey("default_difficulty")
        val SHOW_TIMER_KEY = booleanPreferencesKey("show_timer")
        val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
    }

    val isFamilyPreferencesAvailable: Flow<Boolean> = familyPreferences
        .map { it != null }
        .distinctUntilChanged()

    private val storedPreferences: Flow<Preferences> = dataStore.data.catch { throwable ->
        if (throwable is IOException) emit(emptyPreferences()) else throw throwable
    }

    val themeModeOverride: Flow<ThemeMode?> = storedPreferences.map { prefs ->
        prefs[THEME_MODE_KEY]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
    }.distinctUntilChanged()

    val hintBarStyleOverride: Flow<HintBarStyle?> = storedPreferences.map { prefs ->
        prefs[HINT_BAR_STYLE_KEY]?.let { runCatching { HintBarStyle.valueOf(it) }.getOrNull() }
    }.distinctUntilChanged()

    val hasAppearanceOverride: Flow<Boolean> = combine(
        themeModeOverride,
        hintBarStyleOverride,
    ) { theme, hint ->
        theme != null || hint != null
    }.distinctUntilChanged()

    val settings: Flow<Settings> = combine(storedPreferences, familyPreferences) { prefs, family ->
        Settings(
            hintBarStyle = prefs[HINT_BAR_STYLE_KEY]
                ?.let { runCatching { HintBarStyle.valueOf(it) }.getOrNull() }
                ?: family?.hintBarStyle?.toLocal()
                ?: HintBarStyle.DEFAULT,
            defaultDifficulty = prefs[DEFAULT_DIFFICULTY_KEY]
                ?.let { runCatching { Difficulty.valueOf(it) }.getOrNull() }
                ?: Difficulty.MEDIUM,
            showTimer = prefs[SHOW_TIMER_KEY] ?: true,
            themeMode = prefs[THEME_MODE_KEY]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: family?.themeMode?.toLocal()
                ?: ThemeMode.SYSTEM,
        )
    }.distinctUntilChanged()

    val settingsFlow: Flow<Settings> get() = settings

    suspend fun setHintBarStyle(value: HintBarStyle) {
        dataStore.edit { prefs -> prefs[HINT_BAR_STYLE_KEY] = value.name }
    }

    suspend fun setThemeMode(value: ThemeMode) {
        dataStore.edit { prefs -> prefs[THEME_MODE_KEY] = value.name }
    }

    suspend fun clearAppearanceOverrides() {
        dataStore.edit { prefs ->
            prefs.remove(THEME_MODE_KEY)
            prefs.remove(HINT_BAR_STYLE_KEY)
        }
    }

    suspend fun setDefaultDifficulty(value: Difficulty) {
        dataStore.edit { prefs -> prefs[DEFAULT_DIFFICULTY_KEY] = value.name }
    }

    suspend fun setShowTimer(value: Boolean) {
        dataStore.edit { prefs -> prefs[SHOW_TIMER_KEY] = value }
    }

    // Aliases for compatibility with alternate naming.
    suspend fun updateHintBarStyle(value: HintBarStyle) = setHintBarStyle(value)
    suspend fun updateDefaultDifficulty(value: Difficulty) = setDefaultDifficulty(value)
    suspend fun updateShowTimer(value: Boolean) = setShowTimer(value)

    suspend fun setHintBar(value: HintBarStyle) = setHintBarStyle(value)
    suspend fun setDefaultDiff(value: Difficulty) = setDefaultDifficulty(value)
    suspend fun setTimerVisible(value: Boolean) = setShowTimer(value)
}
