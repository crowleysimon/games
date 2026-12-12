package com.crowleysimon.games.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.crowleysimon.games.fifteen.data.SavedFifteen
import com.crowleysimon.games.fifteen.data.SavedFifteenSerializer
import com.crowleysimon.games.fifteen.data.StatsFifteen
import com.crowleysimon.games.fifteen.data.StatsFifteenSerializer
import com.crowleysimon.games.fifteen.di.FifteenModule
import com.crowleysimon.games.game2048.di.Game2048Module
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.game2048.data.Saved2048Serializer
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Serializer
import com.crowleysimon.games.lightsout.data.SavedLightsOut
import com.crowleysimon.games.lightsout.data.SavedLightsOutSerializer
import com.crowleysimon.games.lightsout.data.StatsLightsOut
import com.crowleysimon.games.lightsout.data.StatsLightsOutSerializer
import com.crowleysimon.games.lightsout.di.LightsOutModule
import com.crowleysimon.games.mastermind.data.SavedMastermind
import com.crowleysimon.games.mastermind.data.SavedMastermindSerializer
import com.crowleysimon.games.mastermind.data.StatsMastermind
import com.crowleysimon.games.mastermind.data.StatsMastermindSerializer
import com.crowleysimon.games.mastermind.di.MastermindModule
import com.crowleysimon.games.memory.data.SavedMemory
import com.crowleysimon.games.memory.data.SavedMemorySerializer
import com.crowleysimon.games.memory.data.StatsMemory
import com.crowleysimon.games.memory.data.StatsMemorySerializer
import com.crowleysimon.games.memory.di.MemoryModule
import com.crowleysimon.games.minesweeper.data.SavedMinesweeper
import com.crowleysimon.games.minesweeper.data.SavedMinesweeperSerializer
import com.crowleysimon.games.minesweeper.data.StatsMinesweeper
import com.crowleysimon.games.minesweeper.data.StatsMinesweeperSerializer
import com.crowleysimon.games.minesweeper.di.MinesweeperModule
import com.crowleysimon.games.snake.data.SavedSnake
import com.crowleysimon.games.snake.data.SavedSnakeSerializer
import com.crowleysimon.games.snake.data.StatsSnake
import com.crowleysimon.games.snake.data.StatsSnakeSerializer
import com.crowleysimon.games.snake.di.SnakeModule
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.SavedGameSerializer
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsSerializer
import com.crowleysimon.games.towerdefence.data.SavedTowerDefence
import com.crowleysimon.games.towerdefence.data.SavedTowerDefenceSerializer
import com.crowleysimon.games.towerdefence.data.StatsTowerDefence
import com.crowleysimon.games.towerdefence.data.StatsTowerDefenceSerializer
import com.crowleysimon.games.towerdefence.di.TowerDefenceModule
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

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [MinesweeperModule::class])
object TestMinesweeperStoreModule {
    @Provides
    @Singleton
    fun savedMinesweeper(@ApplicationContext context: Context): DataStore<SavedMinesweeper?> =
        DataStoreFactory.create(
            serializer = SavedMinesweeperSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-minesweeper-saved-${UUID.randomUUID()}.json") },
        )

    @Provides
    @Singleton
    fun statsMinesweeper(@ApplicationContext context: Context): DataStore<StatsMinesweeper> =
        DataStoreFactory.create(
            serializer = StatsMinesweeperSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-minesweeper-stats-${UUID.randomUUID()}.json") },
        )
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [SnakeModule::class])
object TestSnakeStoreModule {
    @Provides
    @Singleton
    fun savedSnake(@ApplicationContext context: Context): DataStore<SavedSnake?> =
        DataStoreFactory.create(
            serializer = SavedSnakeSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-snake-saved-${UUID.randomUUID()}.json") },
        )

    @Provides
    @Singleton
    fun statsSnake(@ApplicationContext context: Context): DataStore<StatsSnake> =
        DataStoreFactory.create(
            serializer = StatsSnakeSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-snake-stats-${UUID.randomUUID()}.json") },
        )
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [FifteenModule::class])
object TestFifteenStoreModule {
    @Provides
    @Singleton
    fun savedFifteen(@ApplicationContext context: Context): DataStore<SavedFifteen?> =
        DataStoreFactory.create(
            serializer = SavedFifteenSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-fifteen-saved-${UUID.randomUUID()}.json") },
        )

    @Provides
    @Singleton
    fun statsFifteen(@ApplicationContext context: Context): DataStore<StatsFifteen> =
        DataStoreFactory.create(
            serializer = StatsFifteenSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-fifteen-stats-${UUID.randomUUID()}.json") },
        )
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [LightsOutModule::class])
object TestLightsOutStoreModule {
    @Provides
    @Singleton
    fun savedLightsOut(@ApplicationContext context: Context): DataStore<SavedLightsOut?> =
        DataStoreFactory.create(
            serializer = SavedLightsOutSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-lightsout-saved-${UUID.randomUUID()}.json") },
        )

    @Provides
    @Singleton
    fun statsLightsOut(@ApplicationContext context: Context): DataStore<StatsLightsOut> =
        DataStoreFactory.create(
            serializer = StatsLightsOutSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-lightsout-stats-${UUID.randomUUID()}.json") },
        )
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [MastermindModule::class])
object TestMastermindStoreModule {
    @Provides
    @Singleton
    fun savedMastermind(@ApplicationContext context: Context): DataStore<SavedMastermind?> =
        DataStoreFactory.create(
            serializer = SavedMastermindSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-mastermind-saved-${UUID.randomUUID()}.json") },
        )

    @Provides
    @Singleton
    fun statsMastermind(@ApplicationContext context: Context): DataStore<StatsMastermind> =
        DataStoreFactory.create(
            serializer = StatsMastermindSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-mastermind-stats-${UUID.randomUUID()}.json") },
        )
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [MemoryModule::class])
object TestMemoryStoreModule {
    @Provides
    @Singleton
    fun savedMemory(@ApplicationContext context: Context): DataStore<SavedMemory?> =
        DataStoreFactory.create(
            serializer = SavedMemorySerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-memory-saved-${UUID.randomUUID()}.json") },
        )

    @Provides
    @Singleton
    fun statsMemory(@ApplicationContext context: Context): DataStore<StatsMemory> =
        DataStoreFactory.create(
            serializer = StatsMemorySerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-memory-stats-${UUID.randomUUID()}.json") },
        )
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [TowerDefenceModule::class])
object TestTowerDefenceStoreModule {
    @Provides
    @Singleton
    fun savedTowerDefence(@ApplicationContext context: Context): DataStore<SavedTowerDefence?> =
        DataStoreFactory.create(
            serializer = SavedTowerDefenceSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-towerdefence-saved-${UUID.randomUUID()}.json") },
        )

    @Provides
    @Singleton
    fun statsTowerDefence(@ApplicationContext context: Context): DataStore<StatsTowerDefence> =
        DataStoreFactory.create(
            serializer = StatsTowerDefenceSerializer,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(context.cacheDir, "test-towerdefence-stats-${UUID.randomUUID()}.json") },
        )
}
