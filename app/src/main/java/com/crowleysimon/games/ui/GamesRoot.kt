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
import com.crowleysimon.games.fifteen.ui.FifteenScreen
import com.crowleysimon.games.fifteen.ui.FifteenViewModel
import com.crowleysimon.games.fifteen.ui.MoreFifteenScreen
import com.crowleysimon.games.fifteen.ui.StatsFifteenScreen
import com.crowleysimon.games.fifteen.ui.StatsFifteenViewModel
import com.crowleysimon.games.game2048.ui.Game2048Screen
import com.crowleysimon.games.game2048.ui.Game2048ViewModel
import com.crowleysimon.games.game2048.ui.More2048Screen
import com.crowleysimon.games.game2048.ui.Stats2048Screen
import com.crowleysimon.games.game2048.ui.Stats2048ViewModel
import com.crowleysimon.games.games.GameId
import com.crowleysimon.games.lightsout.ui.LightsOutScreen
import com.crowleysimon.games.lightsout.ui.LightsOutViewModel
import com.crowleysimon.games.lightsout.ui.MoreLightsOutScreen
import com.crowleysimon.games.lightsout.ui.StatsLightsOutScreen
import com.crowleysimon.games.lightsout.ui.StatsLightsOutViewModel
import com.crowleysimon.games.mastermind.ui.MastermindScreen
import com.crowleysimon.games.mastermind.ui.MastermindViewModel
import com.crowleysimon.games.mastermind.ui.MoreMastermindScreen
import com.crowleysimon.games.mastermind.ui.StatsMastermindScreen
import com.crowleysimon.games.mastermind.ui.StatsMastermindViewModel
import com.crowleysimon.games.memory.ui.MemoryScreen
import com.crowleysimon.games.memory.ui.MemoryViewModel
import com.crowleysimon.games.memory.ui.MoreMemoryScreen
import com.crowleysimon.games.memory.ui.StatsMemoryScreen
import com.crowleysimon.games.memory.ui.StatsMemoryViewModel
import com.crowleysimon.games.minesweeper.ui.MinesweeperScreen
import com.crowleysimon.games.minesweeper.ui.MinesweeperViewModel
import com.crowleysimon.games.minesweeper.ui.MoreMinesweeperScreen
import com.crowleysimon.games.minesweeper.ui.StatsMinesweeperScreen
import com.crowleysimon.games.minesweeper.ui.StatsMinesweeperViewModel
import com.crowleysimon.games.snake.ui.MoreSnakeScreen
import com.crowleysimon.games.snake.ui.SnakeScreen
import com.crowleysimon.games.snake.ui.SnakeViewModel
import com.crowleysimon.games.snake.ui.StatsSnakeScreen
import com.crowleysimon.games.snake.ui.StatsSnakeViewModel
import com.crowleysimon.games.towerdefence.engine.WavePhase
import com.crowleysimon.games.towerdefence.ui.MoreTowerDefenceScreen
import com.crowleysimon.games.towerdefence.ui.StatsTowerDefenceScreen
import com.crowleysimon.games.towerdefence.ui.StatsTowerDefenceViewModel
import com.crowleysimon.games.towerdefence.ui.TowerDefenceScreen
import com.crowleysimon.games.towerdefence.ui.TowerDefenceViewModel
import com.crowleysimon.games.ui.nav.AppController
import com.crowleysimon.games.ui.nav.Navigator
import com.crowleysimon.games.ui.nav.Screen
import com.crowleysimon.games.ui.nav.saveKey
import com.crowleysimon.games.ui.screens.hub.HubScreen
import com.crowleysimon.games.ui.screens.hub.HubViewModel
import com.crowleysimon.games.sudoku.game.Difficulty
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
                                    GameId.MINESWEEPER -> navigator.push(Screen.Minesweeper())
                                    GameId.SNAKE -> navigator.push(Screen.Snake())
                                    GameId.FIFTEEN -> navigator.push(Screen.Fifteen())
                                    GameId.LIGHTS_OUT -> navigator.push(Screen.LightsOut())
                                    GameId.MASTERMIND -> navigator.push(Screen.Mastermind())
                                    GameId.MEMORY -> navigator.push(Screen.Memory())
                                    GameId.TOWER_DEFENCE -> navigator.push(Screen.TowerDefence())
                                }
                            },
                            onNewGame = { gameId ->
                                when (gameId) {
                                    GameId.SUDOKU -> navigator.push(Screen.Difficulty)
                                    GameId.GAME_2048 -> navigator.push(Screen.Game2048(startNew = true))
                                    GameId.MINESWEEPER -> navigator.push(Screen.Minesweeper(startNew = true))
                                    GameId.SNAKE -> navigator.push(Screen.Snake(startNew = true))
                                    GameId.FIFTEEN -> navigator.push(Screen.Fifteen(startNew = true))
                                    GameId.LIGHTS_OUT -> navigator.push(Screen.LightsOut(startNew = true))
                                    GameId.MASTERMIND -> navigator.push(Screen.Mastermind(startNew = true))
                                    GameId.MEMORY -> navigator.push(Screen.Memory(startNew = true))
                                    GameId.TOWER_DEFENCE -> navigator.push(Screen.TowerDefence(startNew = true))
                                }
                            },
                            onSettings = { navigator.push(Screen.Settings) },
                            onStats = { gameId ->
                                when (gameId) {
                                    GameId.SUDOKU -> navigator.push(Screen.Stats)
                                    GameId.GAME_2048 -> navigator.push(Screen.Stats2048)
                                    GameId.MINESWEEPER -> navigator.push(Screen.StatsMinesweeper)
                                    GameId.SNAKE -> navigator.push(Screen.StatsSnake)
                                    GameId.FIFTEEN -> navigator.push(Screen.StatsFifteen)
                                    GameId.LIGHTS_OUT -> navigator.push(Screen.StatsLightsOut)
                                    GameId.MASTERMIND -> navigator.push(Screen.StatsMastermind)
                                    GameId.MEMORY -> navigator.push(Screen.StatsMemory)
                                    GameId.TOWER_DEFENCE -> navigator.push(Screen.StatsTowerDefence)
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
                                onUndo = {
                                    gameViewModel.undo()
                                    navigator.pop()
                                },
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

                    is Screen.Minesweeper -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<MinesweeperViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            MinesweeperScreen(
                                viewModel = gameViewModel,
                                startNew = screen.startNew,
                                onMore = { navigator.push(Screen.MoreMinesweeper) },
                            )
                        } else {
                            Text(stringResource(R.string.title_minesweeper))
                        }
                    }

                    Screen.MoreMinesweeper -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<MinesweeperViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            val gameState by gameViewModel.state.collectAsState()
                            MoreMinesweeperScreen(
                                started = gameState.started,
                                gameOver = gameState.board.gameOver,
                                onNewGame = {
                                    gameViewModel.newGame()
                                    navigator.pop()
                                },
                                onStats = { navigator.push(Screen.StatsMinesweeper) },
                                onSettings = { navigator.push(Screen.Settings) },
                            )
                        } else {
                            Text(stringResource(R.string.title_more))
                        }
                    }

                    Screen.StatsMinesweeper -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val statsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<StatsMinesweeperViewModel>()
                        } else null
                        if (statsViewModel != null) {
                            StatsMinesweeperScreen(viewModel = statsViewModel)
                        } else {
                            Text(stringResource(R.string.title_minesweeper_stats))
                        }
                    }

                    is Screen.Snake -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<SnakeViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            SnakeScreen(
                                viewModel = gameViewModel,
                                startNew = screen.startNew,
                                onMore = { navigator.push(Screen.MoreSnake) },
                            )
                        } else {
                            Text(stringResource(R.string.title_snake))
                        }
                    }

                    Screen.MoreSnake -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<SnakeViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            val gameState by gameViewModel.state.collectAsState()
                            MoreSnakeScreen(
                                started = gameState.started,
                                gameOver = gameState.board.gameOver,
                                onResume = {
                                    navigator.pop()
                                    gameViewModel.togglePause()
                                },
                                onNewGame = {
                                    gameViewModel.newGame()
                                    navigator.pop()
                                },
                                onStats = { navigator.push(Screen.StatsSnake) },
                                onSettings = { navigator.push(Screen.Settings) },
                            )
                        } else {
                            Text(stringResource(R.string.title_more))
                        }
                    }

                    Screen.StatsSnake -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val statsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<StatsSnakeViewModel>()
                        } else null
                        if (statsViewModel != null) {
                            StatsSnakeScreen(viewModel = statsViewModel)
                        } else {
                            Text(stringResource(R.string.title_snake_stats))
                        }
                    }

                    is Screen.Fifteen -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<FifteenViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            FifteenScreen(
                                viewModel = gameViewModel,
                                startNew = screen.startNew,
                                onMore = { navigator.push(Screen.MoreFifteen) },
                            )
                        } else {
                            Text(stringResource(R.string.title_fifteen))
                        }
                    }

                    Screen.MoreFifteen -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<FifteenViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            val gameState by gameViewModel.state.collectAsState()
                            MoreFifteenScreen(
                                canUndo = gameState.canUndo,
                                won = gameState.won,
                                started = gameState.started,
                                onUndo = {
                                    gameViewModel.undo()
                                    navigator.pop()
                                },
                                onRestart = {
                                    gameViewModel.restart()
                                    navigator.pop()
                                },
                                onNewGame = {
                                    gameViewModel.newGame()
                                    navigator.pop()
                                },
                                onStats = { navigator.push(Screen.StatsFifteen) },
                                onSettings = { navigator.push(Screen.Settings) },
                            )
                        } else {
                            Text(stringResource(R.string.title_more))
                        }
                    }

                    Screen.StatsFifteen -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val statsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<StatsFifteenViewModel>()
                        } else null
                        if (statsViewModel != null) {
                            StatsFifteenScreen(viewModel = statsViewModel)
                        } else {
                            Text(stringResource(R.string.title_fifteen_stats))
                        }
                    }

                    is Screen.LightsOut -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<LightsOutViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            LightsOutScreen(
                                viewModel = gameViewModel,
                                startNew = screen.startNew,
                                onMore = { navigator.push(Screen.MoreLightsOut) },
                            )
                        } else {
                            Text(stringResource(R.string.title_lightsout))
                        }
                    }

                    Screen.MoreLightsOut -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<LightsOutViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            val gameState by gameViewModel.state.collectAsState()
                            MoreLightsOutScreen(
                                canUndo = gameState.canUndo,
                                won = gameState.won,
                                started = gameState.started,
                                onUndo = {
                                    gameViewModel.undo()
                                    navigator.pop()
                                },
                                onRestart = {
                                    gameViewModel.restart()
                                    navigator.pop()
                                },
                                onNewGame = {
                                    gameViewModel.newGame()
                                    navigator.pop()
                                },
                                onStats = { navigator.push(Screen.StatsLightsOut) },
                                onSettings = { navigator.push(Screen.Settings) },
                            )
                        } else {
                            Text(stringResource(R.string.title_more))
                        }
                    }

                    Screen.StatsLightsOut -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val statsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<StatsLightsOutViewModel>()
                        } else null
                        if (statsViewModel != null) {
                            StatsLightsOutScreen(viewModel = statsViewModel)
                        } else {
                            Text(stringResource(R.string.title_lightsout_stats))
                        }
                    }

                    is Screen.Mastermind -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<MastermindViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            MastermindScreen(
                                viewModel = gameViewModel,
                                startNew = screen.startNew,
                                onMore = { navigator.push(Screen.MoreMastermind) },
                            )
                        } else {
                            Text(stringResource(R.string.title_mastermind))
                        }
                    }

                    Screen.MoreMastermind -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<MastermindViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            val gameState by gameViewModel.state.collectAsState()
                            MoreMastermindScreen(
                                started = gameState.started,
                                gameOver = gameState.gameOver,
                                onNewGame = {
                                    gameViewModel.newGame()
                                    navigator.pop()
                                },
                                onStats = { navigator.push(Screen.StatsMastermind) },
                                onSettings = { navigator.push(Screen.Settings) },
                            )
                        } else {
                            Text(stringResource(R.string.title_more))
                        }
                    }

                    Screen.StatsMastermind -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val statsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<StatsMastermindViewModel>()
                        } else null
                        if (statsViewModel != null) {
                            StatsMastermindScreen(viewModel = statsViewModel)
                        } else {
                            Text(stringResource(R.string.title_mastermind_stats))
                        }
                    }

                    is Screen.Memory -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<MemoryViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            MemoryScreen(
                                viewModel = gameViewModel,
                                startNew = screen.startNew,
                                onMore = { navigator.push(Screen.MoreMemory) },
                            )
                        } else {
                            Text(stringResource(R.string.title_memory))
                        }
                    }

                    Screen.MoreMemory -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<MemoryViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            val gameState by gameViewModel.state.collectAsState()
                            MoreMemoryScreen(
                                started = gameState.started,
                                won = gameState.board.won,
                                onNewGame = {
                                    gameViewModel.newGame()
                                    navigator.pop()
                                },
                                onStats = { navigator.push(Screen.StatsMemory) },
                                onSettings = { navigator.push(Screen.Settings) },
                            )
                        } else {
                            Text(stringResource(R.string.title_more))
                        }
                    }

                    Screen.StatsMemory -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val statsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<StatsMemoryViewModel>()
                        } else null
                        if (statsViewModel != null) {
                            StatsMemoryScreen(viewModel = statsViewModel)
                        } else {
                            Text(stringResource(R.string.title_memory_stats))
                        }
                    }

                    is Screen.TowerDefence -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<TowerDefenceViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            TowerDefenceScreen(
                                viewModel = gameViewModel,
                                startNew = screen.startNew,
                                onMore = { navigator.push(Screen.MoreTowerDefence) },
                            )
                        } else {
                            Text(stringResource(R.string.title_towerdefence))
                        }
                    }

                    Screen.MoreTowerDefence -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val gameViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<TowerDefenceViewModel>(viewModelStoreOwner = context)
                        } else null
                        if (gameViewModel != null) {
                            val gameState by gameViewModel.state.collectAsState()
                            MoreTowerDefenceScreen(
                                started = gameState.started,
                                gameOver = gameState.board.gameOver,
                                inWave = gameState.board.phase == WavePhase.WAVE,
                                onResume = {
                                    navigator.pop()
                                    gameViewModel.togglePause()
                                },
                                onNewGame = {
                                    gameViewModel.newGame()
                                    navigator.pop()
                                },
                                onStats = { navigator.push(Screen.StatsTowerDefence) },
                                onSettings = { navigator.push(Screen.Settings) },
                            )
                        } else {
                            Text(stringResource(R.string.title_more))
                        }
                    }

                    Screen.StatsTowerDefence -> stateHolder.SaveableStateProvider(screen.saveKey()) {
                        val context = LocalContext.current
                        val statsViewModel = if (context is ComponentActivity && context is GeneratedComponentManager<*>) {
                            hiltViewModel<StatsTowerDefenceViewModel>()
                        } else null
                        if (statsViewModel != null) {
                            StatsTowerDefenceScreen(viewModel = statsViewModel)
                        } else {
                            Text(stringResource(R.string.title_towerdefence_stats))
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
                        val savedState = homeViewModel?.savedGameState?.collectAsState()?.value
                        val hasSavedGame = savedState != false || gameViewModel?.hasInProgressGame() == true
                        val defaultDifficulty = gameViewModel?.settings?.collectAsState()?.value?.defaultDifficulty
                            ?: Difficulty.EASY
                        DifficultyScreen(
                            hasSavedGame = hasSavedGame,
                            defaultDifficulty = defaultDifficulty,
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
