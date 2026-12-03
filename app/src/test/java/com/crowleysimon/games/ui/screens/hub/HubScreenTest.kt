package com.crowleysimon.games.ui.screens.hub

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.crowleysimon.games.R
import com.crowleysimon.games.games.GameId
import com.crowleysimon.games.games.GameInfo
import com.crowleysimon.games.testing.MainDispatcherRule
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
    val composeRule = createComposeRule()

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
        composeRule.setContent {
            HubScreen(
                viewModel = viewModel(saved, include2048),
                onOpen = onOpen,
                onNewGame = onNewGame,
                onSettings = onSettings,
                onStats = onStats,
            )
        }
        composeRule.waitForIdle()
    }

    @Test
    fun rendersTheRegisteredGame() {
        show()
        composeRule.onNodeWithText("Games").assertExists()
        composeRule.onNodeWithText("Sudoku").assertExists()
        composeRule.onNodeWithText("9×9 · Easy–Expert").assertExists()
    }

    @Test
    fun showsAnInProgressMarker() {
        show(saved = true)
        composeRule.onAllNodesWithText("In progress").fetchSemanticsNodes().let {
            assertTrue(it.isNotEmpty())
        }
    }

    @Test
    fun okOpensTheSelectedGame() {
        var opened: GameId? = null
        show(onOpen = { opened = it })
        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.runOnIdle { assertEquals(GameId.SUDOKU, opened) }
    }

    @Test
    fun callStartsANewGameForTheSelectedRow() {
        var started: GameId? = null
        show(onNewGame = { started = it })
        composeRule.onRoot().performKeyInput { pressKey(Key.Call) }
        composeRule.runOnIdle { assertEquals(GameId.SUDOKU, started) }
    }

    @Test
    fun starOpensSettingsAndPoundOpensTheSelectedStats() {
        var settings = false
        var stats: GameId? = null
        show(onSettings = { settings = true }, onStats = { stats = it })

        composeRule.onRoot().performKeyInput { pressKey(Key.Multiply) }
        composeRule.runOnIdle { assertTrue(settings) }

        composeRule.onRoot().performKeyInput { pressKey(Key.Pound) }
        composeRule.runOnIdle { assertEquals(GameId.SUDOKU, stats) }
    }

    @Test
    fun rendersBothGames() {
        show(include2048 = true)
        composeRule.onNodeWithText("Sudoku").assertExists()
        composeRule.onNodeWithText("2048").assertExists()
        composeRule.onNodeWithText("4×4 · slide to merge").assertExists()
    }
}
