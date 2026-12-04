package com.crowleysimon.games.ui.nav

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList

class Navigator(initialBackStack: List<Screen> = listOf(Screen.Hub)) {
    private val stack: SnapshotStateList<Screen> = mutableStateListOf<Screen>().apply {
        addAll(initialBackStack.ifEmpty { listOf(Screen.Hub) })
    }

    var onPop: ((Screen) -> Unit)? = null

    val current: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1
    val backStack: List<Screen> get() = stack.toList()

    fun push(screen: Screen) {
        stack.add(screen)
    }

    fun pop(): Boolean {
        if (stack.size <= 1) return false
        val popped = stack.removeAt(stack.lastIndex)
        onPop?.invoke(popped)
        return true
    }

    fun replaceTop(screen: Screen) {
        stack[stack.lastIndex] = screen
    }

    fun popToRoot() {
        while (stack.size > 1) {
            val popped = stack.removeAt(stack.lastIndex)
            onPop?.invoke(popped)
        }
    }

    companion object {
        /**
         * Persists the whole back stack through [Screen.saveKey], so a
         * configuration change or process death returns the player to the
         * screen they were on instead of the hub.
         */
        val Saver: Saver<Navigator, Any> = listSaver(
            save = { navigator -> navigator.backStack.map { it.saveKey() } },
            restore = { keys -> Navigator(keys.mapNotNull(::screenFromSaveKey)) },
        )
    }
}
