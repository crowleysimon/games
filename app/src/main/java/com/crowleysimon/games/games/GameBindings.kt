package com.crowleysimon.games.games

import com.crowleysimon.games.R
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.sudoku.data.GameRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Registers each game with the shell. Adding a game adds one `@IntoSet` binding. */
@Module
@InstallIn(SingletonComponent::class)
object GameBindings {
    @Provides
    @IntoSet
    fun sudokuGameInfo(repository: GameRepository): GameInfo = GameInfo(
        id = GameId.SUDOKU,
        titleRes = R.string.game_sudoku_title,
        subtitleRes = R.string.game_sudoku_subtitle,
        hasSavedGame = repository.hasSavedGame,
    )

    @Provides
    @IntoSet
    fun game2048Info(repository: Game2048Repository): GameInfo = GameInfo(
        id = GameId.GAME_2048,
        titleRes = R.string.game_2048_title,
        subtitleRes = R.string.game_2048_subtitle,
        hasSavedGame = repository.hasSavedGame,
    )
}
