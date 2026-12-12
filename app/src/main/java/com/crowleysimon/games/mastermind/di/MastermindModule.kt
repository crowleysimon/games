package com.crowleysimon.games.mastermind.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.mastermind.data.SavedMastermind
import com.crowleysimon.games.mastermind.data.SavedMastermindSerializer
import com.crowleysimon.games.mastermind.data.StatsMastermind
import com.crowleysimon.games.mastermind.data.StatsMastermindSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MastermindModule {

    @Provides
    @Singleton
    fun provideSavedMastermind(@ApplicationContext context: Context): DataStore<SavedMastermind?> =
        DataStoreFactory.create(
            serializer = SavedMastermindSerializer,
            produceFile = { File(context.filesDir, "mastermind_saved_game.json") },
        )

    @Provides
    @Singleton
    fun provideStatsMastermind(@ApplicationContext context: Context): DataStore<StatsMastermind> =
        DataStoreFactory.create(
            serializer = StatsMastermindSerializer,
            produceFile = { File(context.filesDir, "mastermind_stats.json") },
        )
}
