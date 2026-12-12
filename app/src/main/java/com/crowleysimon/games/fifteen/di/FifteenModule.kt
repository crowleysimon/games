package com.crowleysimon.games.fifteen.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.fifteen.data.SavedFifteen
import com.crowleysimon.games.fifteen.data.SavedFifteenSerializer
import com.crowleysimon.games.fifteen.data.StatsFifteen
import com.crowleysimon.games.fifteen.data.StatsFifteenSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FifteenModule {

    @Provides
    @Singleton
    fun provideSavedFifteen(@ApplicationContext context: Context): DataStore<SavedFifteen?> =
        DataStoreFactory.create(
            serializer = SavedFifteenSerializer,
            produceFile = { File(context.filesDir, "fifteen_saved_game.json") },
        )

    @Provides
    @Singleton
    fun provideStatsFifteen(@ApplicationContext context: Context): DataStore<StatsFifteen> =
        DataStoreFactory.create(
            serializer = StatsFifteenSerializer,
            produceFile = { File(context.filesDir, "fifteen_stats.json") },
        )
}
