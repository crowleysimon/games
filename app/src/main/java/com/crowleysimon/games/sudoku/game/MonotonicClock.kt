package com.crowleysimon.games.sudoku.game

import android.os.SystemClock

fun interface MonotonicClock {
    fun nowMs(): Long
}

/** Includes device sleep but excludes time while the app is paused, as play time requires. */
object AndroidMonotonicClock : MonotonicClock {
    override fun nowMs(): Long = SystemClock.elapsedRealtime()
}
