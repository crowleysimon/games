package com.crowleysimon.games.game2048.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.game2048.data.Saved2048
import com.crowleysimon.games.game2048.data.Saved2048Serializer
import com.crowleysimon.games.game2048.data.Stats2048
import com.crowleysimon.games.game2048.data.Stats2048Serializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton
import kotlin.random.Random

@Module
@InstallIn(SingletonComponent::class)
object Game2048Module {

    @Provides
    @Singleton
    fun provideSaved2048(@ApplicationContext context: Context): DataStore<Saved2048?> =
        DataStoreFactory.create(
            serializer = Saved2048Serializer,
            produceFile = { File(context.filesDir, "2048_saved_game.json") },
        )

    @Provides
    @Singleton
    fun provideStats2048(@ApplicationContext context: Context): DataStore<Stats2048> =
        DataStoreFactory.create(
            serializer = Stats2048Serializer,
            produceFile = { File(context.filesDir, "2048_stats.json") },
        )

    @Provides
    fun random(): Random = Random.Default
}
