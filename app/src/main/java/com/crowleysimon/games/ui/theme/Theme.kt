package com.crowleysimon.games.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.crowleysimon.family.ui.theme.FamilyAccent
import com.crowleysimon.family.ui.theme.FamilyTheme

val SudokuAccent = FamilyAccent(
    lightPrimary = Color(0xFF4958D6),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightPrimaryContainer = Color(0xFFDFE3FF),
    lightOnPrimaryContainer = Color(0xFF131B5E),
    darkPrimary = Color(0xFF93A7FF),
    darkOnPrimary = Color(0xFF0D1547),
    darkPrimaryContainer = Color(0xFF232D6B),
    darkOnPrimaryContainer = Color(0xFFD1DAFF),
)

@Immutable
data class SudokuAccents(val success: Color)

internal val SudokuDarkAccents = SudokuAccents(success = Color(0xFF7DDBA0))
internal val SudokuLightAccents = SudokuAccents(success = Color(0xFF1E6B3A))

val LocalSudokuAccents = staticCompositionLocalOf { SudokuDarkAccents }

/** Alias matching the brief's naming for the app's accent composition local. */
val LocalSudoku = LocalSudokuAccents

fun sudokuAccents(darkTheme: Boolean): SudokuAccents =
    if (darkTheme) SudokuDarkAccents else SudokuLightAccents

@Composable
fun GamesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSudokuAccents provides sudokuAccents(darkTheme)) {
        FamilyTheme(
            accent = SudokuAccent,
            darkTheme = darkTheme,
            content = content,
        )
    }
}
