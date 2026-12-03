package com.crowleysimon.games.sudoku.game

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerFormatTest {

    @Test
    fun format_zero() {
        assertEquals("0:00", TimerFormat.format(0L))
    }

    @Test
    fun format_59_seconds() {
        assertEquals("0:59", TimerFormat.format(59000L))
    }

    @Test
    fun format_one_hour() {
        assertEquals("1:00:00", TimerFormat.format(3600000L))
    }

    @Test
    fun format_seconds_padding() {
        assertEquals("1:05", TimerFormat.format(65000L))
        assertEquals("0:09", TimerFormat.format(9000L))
    }

    @Test
    fun format_hour_minutes_seconds() {
        assertEquals("1:01:01", TimerFormat.format(3661000L))
    }

    @Test
    fun elapsed_basic() {
        assertEquals(1000L, TimerFormat.elapsed(0L, 1000L, 0L))
    }

    @Test
    fun elapsed_with_pause() {
        assertEquals(3000L, TimerFormat.elapsed(0L, 5000L, 2000L))
    }
}
