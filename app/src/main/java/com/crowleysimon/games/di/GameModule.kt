package com.crowleysimon.games.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.sudoku.data.SavedGame
import com.crowleysimon.games.sudoku.data.SavedGameSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object GameModule {
    @Provides
    @Singleton
    fun provideSavedGameDataStore(@ApplicationContext context: Context): DataStore<SavedGame?> =
        DataStoreFactory.create(
            serializer = SavedGameSerializer,
            produceFile = { File(context.filesDir, "saved_game.json") },
        )
}
