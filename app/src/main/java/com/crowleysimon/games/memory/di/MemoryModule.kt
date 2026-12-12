package com.crowleysimon.games.memory.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.memory.data.SavedMemory
import com.crowleysimon.games.memory.data.SavedMemorySerializer
import com.crowleysimon.games.memory.data.StatsMemory
import com.crowleysimon.games.memory.data.StatsMemorySerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MemoryModule {

    @Provides
    @Singleton
    fun provideSavedMemory(@ApplicationContext context: Context): DataStore<SavedMemory?> =
        DataStoreFactory.create(
            serializer = SavedMemorySerializer,
            produceFile = { File(context.filesDir, "memory_saved_game.json") },
        )

    @Provides
    @Singleton
    fun provideStatsMemory(@ApplicationContext context: Context): DataStore<StatsMemory> =
        DataStoreFactory.create(
            serializer = StatsMemorySerializer,
            produceFile = { File(context.filesDir, "memory_stats.json") },
        )
}
