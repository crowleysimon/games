package com.crowleysimon.games.sudoku.game

typealias NoteMask = Int

object Notes {

    fun toggle(mask: NoteMask, digit: Int): NoteMask {
        if (digit !in 1..9) return mask
        val bit = 1 shl (digit - 1)
        return mask xor bit
    }

    fun remove(mask: NoteMask, digit: Int): NoteMask {
        if (digit !in 1..9) return mask
        val bit = 1 shl (digit - 1)
        return mask and bit.inv()
    }

    fun candidates(mask: NoteMask): List<Int> {
        val result = mutableListOf<Int>()
        for (d in 1..9) {
            if (mask and (1 shl (d - 1)) != 0) result.add(d)
        }
        return result
    }

    fun autoClean(notes: Array<NoteMask>, placedIndex: Int, digit: Int): Array<NoteMask> {
        if (placedIndex !in 0 until 81) return notes.copyOf()
        if (digit !in 1..9) return notes.copyOf()
        val result = notes.copyOf()
        val row = placedIndex / 9
        val col = placedIndex % 9
        for (i in 0 until 81) {
            if (i == placedIndex) continue
            val r = i / 9
            val c = i % 9
            val sameRow = r == row
            val sameCol = c == col
            val sameBox = (r / 3) == (row / 3) && (c / 3) == (col / 3)
            if (sameRow || sameCol || sameBox) {
                result[i] = remove(result[i], digit)
            }
        }
        return result
    }
}
