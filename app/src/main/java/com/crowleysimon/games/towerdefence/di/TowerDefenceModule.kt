package com.crowleysimon.games.towerdefence.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.crowleysimon.games.towerdefence.data.SavedTowerDefence
import com.crowleysimon.games.towerdefence.data.SavedTowerDefenceSerializer
import com.crowleysimon.games.towerdefence.data.StatsTowerDefence
import com.crowleysimon.games.towerdefence.data.StatsTowerDefenceSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TowerDefenceModule {

    @Provides
    @Singleton
    fun provideSavedTowerDefence(@ApplicationContext context: Context): DataStore<SavedTowerDefence?> =
        DataStoreFactory.create(
            serializer = SavedTowerDefenceSerializer,
            produceFile = { File(context.filesDir, "towerdefence_saved_game.json") },
        )

    @Provides
    @Singleton
    fun provideStatsTowerDefence(@ApplicationContext context: Context): DataStore<StatsTowerDefence> =
        DataStoreFactory.create(
            serializer = StatsTowerDefenceSerializer,
            produceFile = { File(context.filesDir, "towerdefence_stats.json") },
        )
}
