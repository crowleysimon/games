package com.crowleysimon.games

import com.crowleysimon.games.game2048.data.Game2048Repository
import com.crowleysimon.games.sudoku.data.GameRepository
import com.crowleysimon.games.testing.FlowTestDriver
import com.crowleysimon.games.testing.robots.GamesAppRobot
import com.crowleysimon.games.testing.robots.activity.Game2048ActivityRobot
import com.crowleysimon.games.testing.robots.activity.GamesHubRobot
import com.crowleysimon.games.testing.robots.activity.More2048ActivityRobot
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end MainActivity flow tests for Games Hub, 2048 gameplay & More menu,
 * Settings, Stats, and destructive new-game confirmations.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h800dp")
class GamesHubAnd2048FlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val robot = GamesAppRobot()

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    lateinit var game2048Repository: Game2048Repository

    private lateinit var driver: FlowTestDriver
    private lateinit var hub: GamesHubRobot
    private lateinit var game2048: Game2048ActivityRobot
    private lateinit var more2048: More2048ActivityRobot

    @Before
    fun setUp() {
        hiltRule.inject()
        driver = robot.driver
        hub = GamesHubRobot(robot)
        game2048 = Game2048ActivityRobot(robot)
        more2048 = More2048ActivityRobot(robot)
    }

    private fun make2048MoveAndAwaitSave() {
        assertTrue("2048 is ready", driver.pumpUntil { game2048.viewModel().state.value.ready })
        val slides = listOf(
            game2048::slideLeft,
            game2048::slideDown,
            game2048::slideRight,
            game2048::slideUp,
        )
        for (slide in slides) {
            slide()
            if (driver.pumpUntil(timeoutMillis = 1_500) {
                    runBlocking { game2048Repository.saved.first() } != null
                }
            ) {
                return
            }
        }
        assertTrue("2048 saved board persisted", runBlocking { game2048Repository.saved.first() } != null)
    }

    @Test
    fun hubOpens2048SlidesTilesOpensMoreAndConfirmsNewGame() {
        hub.awaitReady()
        hub.open2048()
        game2048.awaitBoard()

        make2048MoveAndAwaitSave()

        // * opens More2048 menu.
        game2048.openMore()

        // New game shows ConfirmDialog with Cancel before wiping.
        more2048.requestNewGame()
        more2048.awaitNewGameConfirmation()
    }

    @Test
    fun hubCallOnInProgress2048RequiresConfirmationBeforeWiping() {
        hub.awaitReady()
        // Start and make a move in 2048 so it is in progress on disk.
        hub.open2048()
        game2048.awaitBoard()
        make2048MoveAndAwaitSave()

        // Return to Hub (which keeps selection on 2048), wait for "In progress", and press Call -> ConfirmDialog.
        game2048.hardwareBackToHub()
        assertTrue("2048 marked in progress", driver.pumpUntil { hub.hasInProgressMarker() })
        hub.requestNewGameForSelectedGame()
        hub.await2048NewGameConfirmation()

        // Cancel preserves the saved board and stays on Hub.
        hub.cancel2048NewGame()
        assertNotNull(runBlocking { game2048Repository.saved.first() })
        hub.awaitReady()
    }

    @Test
    fun hubStarOpensSettingsAndPoundOpensStatsForBothGames() {
        hub.awaitReady()

        // * opens Settings
        hub.openSettings()
        hub.hardwareBackToHub()

        // # on row 1 (Sudoku) opens Sudoku Stats
        hub.openSelectedGameStats()
        hub.awaitSudokuStats()
        hub.hardwareBackToHub()

        // Down to row 2 (2048) and # opens 2048 Stats
        hub.selectNextGame()
        hub.openSelectedGameStats()
        hub.await2048Stats()
    }
}
