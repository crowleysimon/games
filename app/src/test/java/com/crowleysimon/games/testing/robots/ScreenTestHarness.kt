package com.crowleysimon.games.testing.robots

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.DpRect
import androidx.test.core.app.ApplicationProvider
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/** All Compose-test mechanics for isolated screens live behind this owner. */
open class ComposeRobot<R : ComposeContentTestRule>(
    protected val composeRule: R,
) : TestRule, ScreenInteractions {
    final override fun apply(base: Statement, description: Description): Statement =
        composeRule.apply(base, description)

    override fun setContent(content: @Composable () -> Unit) = composeRule.setContent(content)
    override fun waitForIdle() = composeRule.waitForIdle()
    override fun waitUntil(timeoutMillis: Long, condition: () -> Boolean) =
        composeRule.waitUntil(timeoutMillis = timeoutMillis, condition = condition)
    override fun <T> runOnIdle(action: () -> T): T = composeRule.runOnIdle(action)
    override fun <T> runOnUiThread(action: () -> T): T = composeRule.runOnUiThread(action)
    override fun string(id: Int, vararg args: Any): String =
        if (args.isEmpty()) ApplicationProvider.getApplicationContext<Context>().getString(id)
        else ApplicationProvider.getApplicationContext<Context>().getString(id, *args)
    override fun awaitText(text: String, substring: Boolean, timeoutMillis: Long) {
        waitUntil(timeoutMillis) { textExists(text, substring) }
    }
    override fun awaitGone(text: String, substring: Boolean, timeoutMillis: Long) {
        waitUntil(timeoutMillis) { !textExists(text, substring) }
    }
    override fun textExists(text: String, substring: Boolean): Boolean =
        composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
    override fun textCount(text: String, substring: Boolean): Int =
        composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().size
    override fun tagCount(tag: String): Int = composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().size
    override fun descriptionCount(description: String): Int =
        composeRule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size
    override fun assertTextExists(text: String, substring: Boolean) {
        composeRule.onNodeWithText(text, substring = substring).assertExists()
    }
    override fun assertTextDisplayed(text: String, substring: Boolean) {
        composeRule.onNodeWithText(text, substring = substring).assertIsDisplayed()
    }
    override fun assertTextAbsent(text: String, substring: Boolean) {
        composeRule.onNodeWithText(text, substring = substring).assertDoesNotExist()
    }
    override fun assertTagExists(tag: String) {
        composeRule.onNodeWithTag(tag).assertExists()
    }
    override fun assertTagAbsent(tag: String) {
        composeRule.onNodeWithTag(tag).assertDoesNotExist()
    }
    override fun assertTagDisplayed(tag: String) {
        composeRule.onNodeWithTag(tag).assertIsDisplayed()
    }
    override fun assertTagFocused(tag: String) {
        composeRule.onNodeWithTag(tag).assertIsFocused()
    }
    override fun assertTagSelected(tag: String) {
        composeRule.onNodeWithTag(tag).assertIsSelected()
    }
    override fun clickText(text: String, substring: Boolean) {
        composeRule.onNodeWithText(text, substring = substring).performClick()
    }
    override fun clickTag(tag: String) {
        composeRule.onNodeWithTag(tag).performClick()
    }
    override fun clickDescription(description: String, index: Int) {
        composeRule.onAllNodesWithContentDescription(description)[index].performClick()
    }
    override fun clickCandidate(digit: String) {
        composeRule.onAllNodes(hasTestTag("candidate") and hasText(digit))[0].performClick()
    }
    override fun pressKey(key: Key) {
        composeRule.onRoot().performKeyInput { pressKey(key) }
    }
    override fun pressFocusedKey(key: Key) {
        composeRule.onNode(isFocused()).performKeyInput { pressKey(key) }
    }
    override fun pressKeys(keys: List<Key>) {
        composeRule.onRoot().performKeyInput {
            keys.forEach { pressKey(it) }
        }
    }
    override fun pressKeyOnTag(tag: String, key: Key) {
        composeRule.onNodeWithTag(tag).performKeyInput { pressKey(key) }
    }
    override fun selectedNodeCount(): Int =
        composeRule.onAllNodes(isSelected(), useUnmergedTree = true).fetchSemanticsNodes().size
    override fun tagBounds(tag: String): DpRect =
        composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
    override fun descriptionBounds(description: String, useUnmergedTree: Boolean): List<Rect> =
        composeRule.onAllNodes(hasContentDescription(description), useUnmergedTree = useUnmergedTree)
            .fetchSemanticsNodes().map { it.boundsInRoot }
}

/** Every isolated test gets the same underlying v1 content rule, not an activity. */
class ScreenTestHarness : ComposeRobot<ComposeContentTestRule>(createComposeRule())

/** Default arguments belong to this facade, not interface-delegated members. */
open class ScreenRobot<I : ScreenInteractions>(protected val driver: I) {
    fun setContent(content: @Composable () -> Unit) = driver.setContent(content)
    fun waitForIdle() = driver.waitForIdle()
    fun waitUntil(timeoutMillis: Long = 5_000, condition: () -> Boolean) =
        driver.waitUntil(timeoutMillis, condition)
    fun <T> runOnIdle(action: () -> T): T = driver.runOnIdle(action)
    fun <T> runOnUiThread(action: () -> T): T = driver.runOnUiThread(action)
    fun string(id: Int, vararg args: Any): String = driver.string(id, *args)
    fun awaitText(text: String, substring: Boolean = false, timeoutMillis: Long = 5_000) =
        driver.awaitText(text, substring, timeoutMillis)
    fun awaitGone(text: String, substring: Boolean = false, timeoutMillis: Long = 5_000) =
        driver.awaitGone(text, substring, timeoutMillis)
    fun textExists(text: String, substring: Boolean = false) = driver.textExists(text, substring)
    fun textCount(text: String, substring: Boolean = false) = driver.textCount(text, substring)
    fun tagCount(tag: String) = driver.tagCount(tag)
    fun descriptionCount(description: String) = driver.descriptionCount(description)
    fun assertTextExists(text: String, substring: Boolean = false) = driver.assertTextExists(text, substring)
    fun assertTextDisplayed(text: String, substring: Boolean = false) = driver.assertTextDisplayed(text, substring)
    fun assertTextAbsent(text: String, substring: Boolean = false) = driver.assertTextAbsent(text, substring)
    fun assertTagExists(tag: String) = driver.assertTagExists(tag)
    fun assertTagAbsent(tag: String) = driver.assertTagAbsent(tag)
    fun assertTagDisplayed(tag: String) = driver.assertTagDisplayed(tag)
    fun assertTagFocused(tag: String) = driver.assertTagFocused(tag)
    fun assertTagSelected(tag: String) = driver.assertTagSelected(tag)
    fun clickText(text: String, substring: Boolean = false) = driver.clickText(text, substring)
    fun clickTag(tag: String) = driver.clickTag(tag)
    fun clickDescription(description: String, index: Int) = driver.clickDescription(description, index)
    fun clickCandidate(digit: String) = driver.clickCandidate(digit)
    fun pressKey(key: Key) = driver.pressKey(key)
    fun pressFocusedKey(key: Key) = driver.pressFocusedKey(key)
    fun pressKeys(keys: List<Key>) = driver.pressKeys(keys)
    fun pressKeyOnTag(tag: String, key: Key) = driver.pressKeyOnTag(tag, key)
    fun selectedNodeCount(): Int = driver.selectedNodeCount()
    fun tagBounds(tag: String) = driver.tagBounds(tag)
    fun descriptionBounds(description: String, useUnmergedTree: Boolean = false) =
        driver.descriptionBounds(description, useUnmergedTree)
}
