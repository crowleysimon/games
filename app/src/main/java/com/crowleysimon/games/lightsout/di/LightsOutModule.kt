package com.crowleysimon.games.lightsout.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.lightsout.data.SavedLightsOut
import com.crowleysimon.games.lightsout.data.SavedLightsOutSerializer
import com.crowleysimon.games.lightsout.data.StatsLightsOut
import com.crowleysimon.games.lightsout.data.StatsLightsOutSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LightsOutModule {

    @Provides
    @Singleton
    fun provideSavedLightsOut(@ApplicationContext context: Context): DataStore<SavedLightsOut?> =
        DataStoreFactory.create(
            serializer = SavedLightsOutSerializer,
            produceFile = { File(context.filesDir, "lightsout_saved_game.json") },
        )

    @Provides
    @Singleton
    fun provideStatsLightsOut(@ApplicationContext context: Context): DataStore<StatsLightsOut> =
        DataStoreFactory.create(
            serializer = StatsLightsOutSerializer,
            produceFile = { File(context.filesDir, "lightsout_stats.json") },
        )
}
