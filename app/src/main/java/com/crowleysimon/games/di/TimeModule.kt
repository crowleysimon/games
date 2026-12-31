package com.crowleysimon.games.di

import com.crowleysimon.games.sudoku.game.AndroidMonotonicClock
import com.crowleysimon.games.sudoku.game.MonotonicClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SudokuWorkerDispatcher

@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    @Provides
    fun clock(): Clock = Clock.systemDefaultZone()

    @Provides
    @Singleton
    fun monotonicClock(): MonotonicClock = AndroidMonotonicClock

    @Provides
    @SudokuWorkerDispatcher
    fun sudokuWorkerDispatcher(): CoroutineDispatcher = Dispatchers.Default
}
