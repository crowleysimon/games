package com.crowleysimon.games.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.activity.ComponentActivity
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dagger.hilt.internal.GeneratedComponentManager
import com.crowleysimon.games.R
import com.crowleysimon.games.game2048.ui.Game2048Screen
import com.crowleysimon.games.game2048.ui.Game2048ViewModel
import com.crowleysimon.games.game2048.ui.More2048Screen
import com.crowleysimon.games.game2048.ui.Stats2048Screen
import com.crowleysimon.games.game2048.ui.Stats2048ViewModel
import com.crowleysimon.games.games.GameId
import com.crowleysimon.games.ui.nav.AppController
import com.crowleysimon.games.ui.nav.Navigator
import com.crowleysimon.games.ui.nav.Screen
import com.crowleysimon.games.ui.nav.saveKey
import com.crowleysimon.games.ui.screens.hub.HubScreen
import com.crowleysimon.games.ui.screens.hub.HubViewModel
import com.crowleysimon.games.sudoku.ui.screens.complete.CompleteScreen
import com.crowleysimon.games.sudoku.ui.screens.difficulty.DifficultyScreen
import com.crowleysimon.games.sudoku.ui.screens.game.GameScreen
import com.crowleysimon.games.sudoku.ui.screens.home.SudokuHomeScreen
import com.crowleysimon.games.sudoku.ui.screens.more.MoreScreen
import com.crowleysimon.games.ui.screens.settings.SettingsScreen
import com.crowleysimon.games.ui.screens.stats.StatsScreen
import com.crowleysimon.games.ui.screens.stats.StatsViewModel

val LocalAppController = staticCompositionLocalOf<AppController> { error("No app controller") }
val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No navigator") }

@Composable
fun GamesRoot(navigator: Navigator, controller: AppController) {
    val stateHolder = rememberSaveableStateHolder()

    LaunchedEffect(stateHolder, navigator) {
        navigator.onPop = { stateHolder.removeState(it.saveKey()) }
    }

    BackHandler(enabled = navigator.canGoBack) {
        navigator.pop()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                ),
        ) {
            CompositionLocalProvider(LocalNavigator provides navigator, LocalAppController provides controller) {
                when (val screen = navigator.current) {
                    Screen.Hub -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val hubViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<HubViewModel>()
                        } else null
                        HubScreen(
                            viewModel = hubViewModel,
                            onOpen = { gameId ->
                                when (gameId) {
                                    GameId.SUDOKU -> navigator.push(Screen.SudokuHome)
                                    GameId.GAME_2048 -> navigator.push(Screen.Game2048())
                                }
                            },
                            onNewGame = { gameId ->
                                when (gameId) {
                                    GameId.SUDOKU -> navigator.push(Screen.Difficulty)
                                    GameId.GAME_2048 -> navigator.push(Screen.Game2048(startNew = true))
                                }
                            },
                            onSettings = { navigator.push(Screen.Settings) },
                            onStats = { gameId ->
                                when (gameId) {
                                    GameId.SUDOKU -> navigator.push(Screen.Stats)
                                    GameId.GAME_2048 -> navigator.push(Screen.Stats2048)
                                }
                            },
                        )
                    }

                    is Screen.Game2048 -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<Game2048ViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            Game2048Screen(
                                viewModel = gameViewModel,
                                startNew = screen.startNew,
                                onMore = { navigator.push(Screen.More2048) },
                            )
                        } else {
                            Text(stringResource(R.string.title_2048))
                        }
                    }

                    Screen.More2048 -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<Game2048ViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            val gameState by gameViewModel.state.collectAsState()
                            More2048Screen(
                                canUndo = gameState.canUndo,
                                gameOver = gameState.gameOver,
                                started = gameState.started,
                                onUndo = { gameViewModel.undo() },
                                onNewGame = {
                                    gameViewModel.newGame()
                                    navigator.pop()
                                },
                                onStats = { navigator.push(Screen.Stats2048) },
                                onSettings = { navigator.push(Screen.Settings) },
                            )
                        } else {
                            Text(stringResource(R.string.title_more))
                        }
                    }

                    Screen.Stats2048 -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val statsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<Stats2048ViewModel>()
                        } else null
                        if (statsViewModel != null) {
                            Stats2048Screen(viewModel = statsViewModel)
                        } else {
                            Text(stringResource(R.string.title_2048_stats))
                        }
                    }

                    Screen.SudokuHome -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val homeViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<com.crowleysimon.games.sudoku.ui.screens.home.SudokuHomeViewModel>()
                        } else null
                        SudokuHomeScreen(
                            viewModel = homeViewModel,
                            onNewGame = { navigator.push(Screen.Difficulty) },
                            onContinue = { navigator.push(Screen.Game) },
                            onStats = { navigator.push(Screen.Stats) },
                            onSettings = { navigator.push(Screen.Settings) },
                        )
                    }

                    Screen.Game -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            GameScreen(
                                viewModel = gameViewModel,
                                onMore = { navigator.push(Screen.More) },
                                onComplete = {
                                    // Completion has already recorded the stats
                                    // and cleared the saved game; replace the
                                    // finished Game with Complete so Back/OK
                                    // returns the hub rather than the dead board.
                                    val finished = gameViewModel.state.value
                                    navigator.popToRoot()
                                    navigator.push(
                                        Screen.Complete(
                                            elapsedMs = finished.elapsedMs,
                                            difficulty = finished.difficulty,
                                            isNewBest = finished.isNewBest,
                                        ),
                                    )
                                },
                            )
                        } else {
                            Text(stringResource(R.string.title_game))
                        }
                    }

                    Screen.Difficulty -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel>(viewModelStoreOwner = context)
                        } else null
                        val homeViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<com.crowleysimon.games.sudoku.ui.screens.home.SudokuHomeViewModel>()
                        } else null
                        val hasSavedGame = homeViewModel?.hasSavedGame?.collectAsState()?.value ?: false
                        DifficultyScreen(
                            hasSavedGame = hasSavedGame,
                            gameViewModel = gameViewModel,
                            onStart = {
                                // Rebuild as Hub -> Sudoku -> Game so Back from a
                                // fresh board returns to the Sudoku menu.
                                navigator.popToRoot()
                                navigator.push(Screen.SudokuHome)
                                navigator.push(Screen.Game)
                            },
                            onBack = { navigator.pop() },
                        )
                    }

                    Screen.More -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<com.crowleysimon.games.sudoku.ui.screens.game.GameViewModel>(viewModelStoreOwner = context)
                        } else null
                        MoreScreen(
                            gameViewModel = gameViewModel,
                            onNewGame = { navigator.push(Screen.Difficulty) },
                            onSettings = { navigator.push(Screen.Settings) },
                            onBack = { navigator.pop() },
                        )
                    }

                    Screen.Settings -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val settingsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<com.crowleysimon.games.ui.screens.settings.SettingsViewModel>()
                        } else null
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navigator.pop() },
                        )
                    }

                    Screen.Stats -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val statsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<StatsViewModel>()
                        } else null
                        StatsScreen(
                            viewModel = statsViewModel,
                            onBack = { navigator.pop() },
                        )
                    }

                    is Screen.Complete -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        CompleteScreen(
                            elapsedMs = screen.elapsedMs,
                            difficulty = screen.difficulty,
                            isNewBest = screen.isNewBest,
                            onDone = { navigator.popToRoot() },
                        )
                    }
                }
            }
        }
    }
}
