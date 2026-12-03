package com.crowleysimon.games.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.sudoku.data.Stats
import com.crowleysimon.games.sudoku.data.StatsSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StatsModule {
    @Provides
    @Singleton
    fun provideStatsDataStore(@ApplicationContext context: Context): DataStore<Stats> =
        DataStoreFactory.create(
            serializer = StatsSerializer,
            produceFile = { File(context.filesDir, "stats.json") },
        )
}
