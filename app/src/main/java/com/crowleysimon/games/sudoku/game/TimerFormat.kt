package com.crowleysimon.games.sudoku.game

import java.util.Locale

object TimerFormat {

    fun format(elapsedMs: Long): String {
        val totalSeconds = (if (elapsedMs < 0) 0L else elapsedMs) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
        }
    }

    fun elapsed(startedAtMs: Long, nowMs: Long, pausedAccruedMs: Long): Long {
        return nowMs - startedAtMs - pausedAccruedMs
    }
}
