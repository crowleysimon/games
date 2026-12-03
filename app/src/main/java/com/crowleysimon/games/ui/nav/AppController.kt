package com.crowleysimon.games.ui.nav

class AppController(
    private val navigator: Navigator,
) {
    var hardwareShortcutsEnabled: Boolean = true
    private var keyOverrideOwner: Any? = null
    private var keyOverride: ((HardwareKey) -> Boolean)? = null

    fun setKeyOverride(owner: Any, handler: (HardwareKey) -> Boolean) {
        keyOverrideOwner = owner
        keyOverride = handler
    }

    fun clearKeyOverride(owner: Any) {
        if (keyOverrideOwner === owner) {
            keyOverrideOwner = null
            keyOverride = null
        }
    }

    fun handleKey(key: HardwareKey): Boolean {
        if (!hardwareShortcutsEnabled) return false
        if (keyOverride?.invoke(key) == true) return true

        return when (val screen = navigator.current) {
            is Screen.Game -> when (key) {
                HardwareKey.Star -> {
                    navigator.push(Screen.More)
                    true
                }

                else -> false
            }

            Screen.More, Screen.Settings, Screen.Stats -> when (key) {
                else -> false
            }

            else -> false
        }
    }
}
