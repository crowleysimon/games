package com.crowleysimon.games.ui.screens.hub

import com.crowleysimon.games.R
import com.crowleysimon.games.games.GameId
import com.crowleysimon.games.games.GameInfo
import com.crowleysimon.games.testing.MainDispatcherRule
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.testing.robots.commonui.HubRobot
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HubScreenTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = ScreenTestHarness()

    private val hub = HubRobot(composeRule)

    private fun viewModel(saved: Boolean = false, include2048: Boolean = false) = HubViewModel(
        buildSet {
            add(
                GameInfo(
                    id = GameId.SUDOKU,
                    titleRes = R.string.game_sudoku_title,
                    subtitleRes = R.string.game_sudoku_subtitle,
                    hasSavedGame = MutableStateFlow(saved),
                ),
            )
            if (include2048) {
                add(
                    GameInfo(
                        id = GameId.GAME_2048,
                        titleRes = R.string.game_2048_title,
                        subtitleRes = R.string.game_2048_subtitle,
                        hasSavedGame = MutableStateFlow(false),
                    ),
                )
            }
        },
    )

    private fun show(
        saved: Boolean = false,
        include2048: Boolean = false,
        onOpen: (GameId) -> Unit = {},
        onNewGame: (GameId) -> Unit = {},
        onSettings: () -> Unit = {},
        onStats: (GameId) -> Unit = {},
    ) {
        hub.show(
            viewModel = viewModel(saved, include2048),
            onOpen = onOpen,
            onNewGame = onNewGame,
            onSettings = onSettings,
            onStats = onStats,
        )
    }

    @Test
    fun rendersTheRegisteredGame() {
        show()
        hub.assertSudokuRegistrationExists()
    }

    @Test
    fun showsAnInProgressMarker() {
        show(saved = true)
        hub.assertInProgressMarkerPresent()
    }

    @Test
    fun okOpensTheSelectedGame() {
        var opened: GameId? = null
        show(onOpen = { opened = it })
        hub.pressOk()
        hub.runOnIdle { assertEquals(GameId.SUDOKU, opened) }
    }

    @Test
    fun callStartsANewGameForTheSelectedRow() {
        var started: GameId? = null
        show(onNewGame = { started = it })
        hub.pressNewGame()
        hub.runOnIdle { assertEquals(GameId.SUDOKU, started) }
    }

    @Test
    fun starOpensSettingsAndPoundOpensTheSelectedStats() {
        var settings = false
        var stats: GameId? = null
        show(onSettings = { settings = true }, onStats = { stats = it })

        hub.pressSettings()
        hub.runOnIdle { assertTrue(settings) }

        hub.pressStats()
        hub.runOnIdle { assertEquals(GameId.SUDOKU, stats) }
    }

    @Test
    fun rendersBothGames() {
        show(include2048 = true)
        hub.assertBothGameRegistrationsExist()
    }
}
