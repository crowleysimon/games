package com.crowleysimon.games.games

import com.crowleysimon.games.R
import com.crowleysimon.games.fifteen.data.FifteenRepository
import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.lightsout.data.LightsOutRepository
import com.crowleysimon.games.mastermind.data.MastermindRepository
import com.crowleysimon.games.memory.data.MemoryRepository
import com.crowleysimon.games.minesweeper.data.MinesweeperRepository
import com.crowleysimon.games.snake.data.SnakeRepository
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.towerdefence.data.TowerDefenceRepository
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

    @Provides
    @IntoSet
    fun minesweeperGameInfo(repository: MinesweeperRepository): GameInfo = GameInfo(
        id = GameId.MINESWEEPER,
        titleRes = R.string.game_minesweeper_title,
        subtitleRes = R.string.game_minesweeper_subtitle,
        hasSavedGame = repository.hasSavedGame,
    )

    @Provides
    @IntoSet
    fun snakeGameInfo(repository: SnakeRepository): GameInfo = GameInfo(
        id = GameId.SNAKE,
        titleRes = R.string.game_snake_title,
        subtitleRes = R.string.game_snake_subtitle,
        hasSavedGame = repository.hasSavedGame,
    )

    @Provides
    @IntoSet
    fun fifteenGameInfo(repository: FifteenRepository): GameInfo = GameInfo(
        id = GameId.FIFTEEN,
        titleRes = R.string.game_fifteen_title,
        subtitleRes = R.string.game_fifteen_subtitle,
        hasSavedGame = repository.hasSavedGame,
    )

    @Provides
    @IntoSet
    fun lightsOutGameInfo(repository: LightsOutRepository): GameInfo = GameInfo(
        id = GameId.LIGHTS_OUT,
        titleRes = R.string.game_lightsout_title,
        subtitleRes = R.string.game_lightsout_subtitle,
        hasSavedGame = repository.hasSavedGame,
    )

    @Provides
    @IntoSet
    fun mastermindGameInfo(repository: MastermindRepository): GameInfo = GameInfo(
        id = GameId.MASTERMIND,
        titleRes = R.string.game_mastermind_title,
        subtitleRes = R.string.game_mastermind_subtitle,
        hasSavedGame = repository.hasSavedGame,
    )

    @Provides
    @IntoSet
    fun memoryGameInfo(repository: MemoryRepository): GameInfo = GameInfo(
        id = GameId.MEMORY,
        titleRes = R.string.game_memory_title,
        subtitleRes = R.string.game_memory_subtitle,
        hasSavedGame = repository.hasSavedGame,
    )

    @Provides
    @IntoSet
    fun towerDefenceGameInfo(repository: TowerDefenceRepository): GameInfo = GameInfo(
        id = GameId.TOWER_DEFENCE,
        titleRes = R.string.game_towerdefence_title,
        subtitleRes = R.string.game_towerdefence_subtitle,
        hasSavedGame = repository.hasSavedGame,
    )
}
