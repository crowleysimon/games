package com.crowleysimon.games.testing.robots.layouts

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.Key
import com.crowleysimon.games.fifteen.ui.FifteenScreen
import com.crowleysimon.games.fifteen.ui.FifteenViewModel
import com.crowleysimon.games.lightsout.ui.LightsOutScreen
import com.crowleysimon.games.lightsout.ui.LightsOutViewModel
import com.crowleysimon.games.mastermind.ui.MastermindScreen
import com.crowleysimon.games.mastermind.ui.MastermindViewModel
import com.crowleysimon.games.memory.ui.MemoryScreen
import com.crowleysimon.games.memory.ui.MemoryViewModel
import com.crowleysimon.games.minesweeper.ui.MinesweeperScreen
import com.crowleysimon.games.minesweeper.ui.MinesweeperViewModel
import com.crowleysimon.games.snake.ui.SnakeScreen
import com.crowleysimon.games.snake.ui.SnakeViewModel
import com.crowleysimon.games.testing.robots.ScreenRobot
import com.crowleysimon.games.testing.robots.ScreenTestHarness
import com.crowleysimon.games.towerdefence.ui.TowerDefenceScreen
import com.crowleysimon.games.towerdefence.ui.TowerDefenceViewModel
import org.junit.Assert.assertEquals

open class GameLayoutRobot(harness: ScreenTestHarness) : ScreenRobot<ScreenTestHarness>(harness) {
    fun render(content: @Composable () -> Unit) {
        setContent(content)
        waitForIdle()
    }

    fun assertSquareBoard() {
        val bounds = tagBounds("board")
        assertEquals((bounds.right - bounds.left).value, (bounds.bottom - bounds.top).value, 1.5f)
    }

    fun assertTitle(title: String) = assertTextDisplayed(title)

    protected fun keySequence(keys: List<Key>) {
        pressKeys(keys)
    }
}

class MinesweeperLayoutRobot(harness: ScreenTestHarness) : GameLayoutRobot(harness) {
    fun show(vm: MinesweeperViewModel) = render { MinesweeperScreen(viewModel = vm) }
    fun revealToTheRight() = keySequence(listOf(Key.DirectionRight, Key.DirectionCenter))
}

class SnakeLayoutRobot(harness: ScreenTestHarness) : GameLayoutRobot(harness) {
    fun show(vm: SnakeViewModel) = render { SnakeScreen(viewModel = vm) }
    fun moveUp() = keySequence(listOf(Key.DirectionUp))
}

class FifteenLayoutRobot(harness: ScreenTestHarness) : GameLayoutRobot(harness) {
    fun show(vm: FifteenViewModel) = render { FifteenScreen(viewModel = vm) }
    fun tryEveryDirection() = keySequence(
        listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight),
    )
}

class LightsOutLayoutRobot(harness: ScreenTestHarness) : GameLayoutRobot(harness) {
    fun show(vm: LightsOutViewModel) = render { LightsOutScreen(viewModel = vm) }
    fun toggle() = keySequence(listOf(Key.DirectionCenter))
}

class MastermindLayoutRobot(harness: ScreenTestHarness) : GameLayoutRobot(harness) {
    fun show(vm: MastermindViewModel) = render { MastermindScreen(viewModel = vm) }
    fun assertBoardDisplayed() = assertTagDisplayed("board")
    fun submitOneTwoThreeFour() = keySequence(
        listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.DirectionCenter),
    )
}

class MemoryLayoutRobot(harness: ScreenTestHarness) : GameLayoutRobot(harness) {
    fun show(vm: MemoryViewModel) = render { MemoryScreen(viewModel = vm) }
    fun reveal() = keySequence(listOf(Key.DirectionCenter))
}

class TowerDefenceLayoutRobot(harness: ScreenTestHarness) : GameLayoutRobot(harness) {
    fun show(vm: TowerDefenceViewModel) = render { TowerDefenceScreen(viewModel = vm) }
    fun buildUpgradeAndStartWave() = keySequence(listOf(Key.One, Key.DirectionCenter, Key.Pound))
}
