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
    lightPrimary = Color(0xFF4552CF),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightPrimaryContainer = Color(0xFFECEEFE),
    lightOnPrimaryContainer = Color(0xFF121A5E),
    darkPrimary = Color(0xFF8E9DFF),
    darkOnPrimary = Color(0xFF090E29),
    darkPrimaryContainer = Color(0xFF171D3A),
    darkOnPrimaryContainer = Color(0xFFD5DCFF),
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
