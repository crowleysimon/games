package com.crowleysimon.games.sudoku.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesTest {

    @Test
    fun toggle_setsBit() {
        assertEquals(1 shl 0, Notes.toggle(0, 1))
        assertEquals(1 shl 4, Notes.toggle(0, 5))
    }

    @Test
    fun toggle_twiceClears() {
        val m = Notes.toggle(0, 3)
        assertEquals(0, Notes.toggle(m, 3))
    }

    @Test
    fun remove_clearsBit() {
        val m = (1 shl 0) or (1 shl 2)
        assertEquals(1 shl 2, Notes.remove(m, 1))
    }

    @Test
    fun candidates_returnsSortedDigits() {
        val m = (1 shl 0) or (1 shl 2) or (1 shl 8)
        assertEquals(listOf(1, 3, 9), Notes.candidates(m))
    }

    @Test
    fun candidates_emptyMask_empty() {
        assertTrue(Notes.candidates(0).isEmpty())
    }

    @Test
    fun autoClean_clearsDigitFromPeers() {
        val notes = Array(81) { 0 }
        // place candidate 5 in several peers of index 0
        notes[1] = 1 shl 4   // same row
        notes[9] = 1 shl 4   // same col
        notes[10] = 1 shl 4  // same box
        notes[30] = 1 shl 4  // unrelated
        val out = Notes.autoClean(notes, 0, 5)
        assertEquals(0, out[1])
        assertEquals(0, out[9])
        assertEquals(0, out[10])
        assertEquals(1 shl 4, out[30])
    }

    @Test
    fun autoClean_doesNotMutateInput() {
        val notes = Array(81) { 0 }
        notes[1] = 1 shl 4
        val copy = notes.copyOf()
        Notes.autoClean(notes, 0, 5)
        assertTrue(notes.contentEquals(copy))
    }

    @Test
    fun autoClean_invalidIndex_returnsCopy() {
        val notes = Array(81) { 1 }
        val out = Notes.autoClean(notes, 100, 5)
        assertTrue(out.contentEquals(notes))
        assertTrue(out !== notes)
    }
}
