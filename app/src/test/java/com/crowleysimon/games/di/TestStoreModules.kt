package com.crowleysimon.games.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.crowleysimon.games.game2048.di.Game2048Module
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.game2048.data.Saved2048Serializer
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Serializer
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.SavedGameSerializer
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.io.File
import java.util.UUID
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Layer-4 flow tests run the production graph, so the three real DataStores
 * must be swapped for per-graph throwaway files. Robolectric shares the app data
 * directory across test classes in a run, so a fixed name would leak state
 * between tests; a fresh UUID per graph keeps every test independent.
 *
 * These replace the production module of the same binding rather than adding a
 * second provider, so the whole graph (repositories, view models, the activity)
 * is still the real one.
 *
 * The UUID is drawn inside `produceFile`, which DataStore invokes exactly once
 * per store, so all reads/writes of a store agree on one file. If it were ever
 * re-invoked, each call would mint a fresh UUID and silently split the store
 * across files — hence the single-resolution assumption this comment pins down.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [GameModule::class])
object TestGameStoreModule {
    @Provides
    @Singleton
    fun savedGameDataStore(@ApplicationContext context: Context): DataStore<SavedGame?> =
        DataStoreFactory.create(
            serializer = SavedGameSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-saved-game-${UUID.randomUUID()}.json") },
        )
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [StatsModule::class])
object TestStatsStoreModule {
    @Provides
    @Singleton
    fun statsDataStore(@ApplicationContext context: Context): DataStore<Stats> =
        DataStoreFactory.create(
            serializer = StatsSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-stats-${UUID.randomUUID()}.json") },
        )
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [SettingsModule::class])
object TestSettingsStoreModule {
    @Provides
    @Singleton
    fun settingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = {
                File(context.cacheDir, "test-settings-${UUID.randomUUID()}.preferences_pb")
            },
        )
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [Game2048Module::class])
object TestGame2048StoreModule {
    @Provides
    @Singleton
    fun saved2048(@ApplicationContext context: Context): DataStore<Saved2048?> =
        DataStoreFactory.create(
            serializer = Saved2048Serializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-2048-saved-${UUID.randomUUID()}.json") },
        )

    @Provides
    @Singleton
    fun stats2048(@ApplicationContext context: Context): DataStore<Stats2048> =
        DataStoreFactory.create(
            serializer = Stats2048Serializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-2048-stats-${UUID.randomUUID()}.json") },
        )

    @Provides
    fun random(): kotlin.random.Random = kotlin.random.Random.Default
}
