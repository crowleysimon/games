package com.crowleysimon.games.snake.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.snake.data.SavedSnake
import com.crowleysimon.games.snake.data.SavedSnakeSerializer
import com.crowleysimon.games.snake.data.StatsSnake
import com.crowleysimon.games.snake.data.StatsSnakeSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SnakeModule {

    @Provides
    @Singleton
    fun provideSavedSnake(@ApplicationContext context: Context): DataStore<SavedSnake?> =
        DataStoreFactory.create(
            serializer = SavedSnakeSerializer,
            produceFile = { File(context.filesDir, "snake_saved_game.json") },
        )

    @Provides
    @Singleton
    fun provideStatsSnake(@ApplicationContext context: Context): DataStore<StatsSnake> =
        DataStoreFactory.create(
            serializer = StatsSnakeSerializer,
            produceFile = { File(context.filesDir, "snake_stats.json") },
        )
}
