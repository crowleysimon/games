package com.crowleysimon.games.settings

import com.crowleysimon.family.ui.prefs.FamilyThemeMode

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

fun FamilyThemeMode.toLocal(): ThemeMode = when (this) {
    FamilyThemeMode.SYSTEM -> ThemeMode.SYSTEM
    FamilyThemeMode.LIGHT -> ThemeMode.LIGHT
    FamilyThemeMode.DARK -> ThemeMode.DARK
}
