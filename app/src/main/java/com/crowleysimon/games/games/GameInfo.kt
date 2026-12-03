package com.crowleysimon.games.games

import androidx.annotation.StringRes
import kotlinx.coroutines.flow.Flow

/**
 * Everything the shell needs to list a game.
 *
 * Deliberately small: game-specific settings, scoring and stats stay with the
 * game until a second game forces a shared shape. `hasSavedGame` is the only
 * live state the hub renders.
 */
data class GameInfo(
    val id: GameId,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val hasSavedGame: Flow<Boolean>,
)
