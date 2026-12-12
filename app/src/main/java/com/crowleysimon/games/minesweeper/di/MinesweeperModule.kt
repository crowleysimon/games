package com.crowleysimon.games.minesweeper.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.minesweeper.data.SavedMinesweeper
import com.crowleysimon.games.minesweeper.data.SavedMinesweeperSerializer
import com.crowleysimon.games.minesweeper.data.StatsMinesweeper
import com.crowleysimon.games.minesweeper.data.StatsMinesweeperSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MinesweeperModule {

    @Provides
    @Singleton
    fun provideSavedMinesweeper(@ApplicationContext context: Context): DataStore<SavedMinesweeper?> =
        DataStoreFactory.create(
            serializer = SavedMinesweeperSerializer,
            produceFile = { File(context.filesDir, "minesweeper_saved_game.json") },
        )

    @Provides
    @Singleton
    fun provideStatsMinesweeper(@ApplicationContext context: Context): DataStore<StatsMinesweeper> =
        DataStoreFactory.create(
            serializer = StatsMinesweeperSerializer,
            produceFile = { File(context.filesDir, "minesweeper_stats.json") },
        )
}
