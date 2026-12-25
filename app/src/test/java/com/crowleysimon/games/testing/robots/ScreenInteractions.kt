package com.crowleysimon.games.testing.robots

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.DpRect

/** The mechanical contract for isolated screen robots; no activity assumptions. */
interface ScreenInteractions {
    fun setContent(content: @Composable () -> Unit)
    fun waitForIdle()
    fun waitUntil(timeoutMillis: Long, condition: () -> Boolean)
    fun <T> runOnIdle(action: () -> T): T
    fun <T> runOnUiThread(action: () -> T): T
    fun string(id: Int, vararg args: Any): String
    fun awaitText(text: String, substring: Boolean, timeoutMillis: Long)
    fun awaitGone(text: String, substring: Boolean, timeoutMillis: Long)
    fun textExists(text: String, substring: Boolean): Boolean
    fun textCount(text: String, substring: Boolean): Int
    fun tagCount(tag: String): Int
    fun descriptionCount(description: String): Int
    fun assertTextExists(text: String, substring: Boolean)
    fun assertTextDisplayed(text: String, substring: Boolean)
    fun assertTextAbsent(text: String, substring: Boolean)
    fun assertTagExists(tag: String)
    fun assertTagAbsent(tag: String)
    fun assertTagDisplayed(tag: String)
    fun assertTagFocused(tag: String)
    fun assertTagSelected(tag: String)
    fun selectedNodeCount(): Int
    fun clickText(text: String, substring: Boolean)
    fun clickTag(tag: String)
    fun clickDescription(description: String, index: Int)
    fun clickCandidate(digit: String)
    fun pressKey(key: Key)
    fun pressFocusedKey(key: Key)
    fun pressKeys(keys: List<Key>)
    fun pressKeyOnTag(tag: String, key: Key)
    fun tagBounds(tag: String): DpRect
    fun descriptionBounds(description: String, useUnmergedTree: Boolean): List<Rect>
}
