package com.crowleysimon.games.sudoku.data

import com.crowleysimon.games.sudoku.game.Difficulty
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Serialisation-compatibility contract for persisted games.
 *
 * Saves written before `selected` existed must still load, defaulting the new
 * field, or an upgrade would wipe the player's in-progress puzzle.
 */
class SavedGameSerializationTest {

    private val puzzle = List(81) { 0 }.toMutableList().apply {
        this[0] = 5
        this[1] = 3
    }

    @Test
    fun decodesLegacyPayloadWithoutSelected() {
        val legacy = """
            {"difficulty":"HARD","puzzle":${puzzle},"entries":${List(81) { 0 }},"notes":${List(81) { 0 }},
             "elapsedMs":12345,"startedAtMs":1000,"completed":false}
        """.trimIndent().replace("\n", "")

        val decoded = Json.decodeFromString(SavedGame.serializer(), legacy)

        assertEquals(Difficulty.HARD, decoded.difficulty)
        assertEquals(12_345L, decoded.elapsedMs)
        assertEquals(1_000L, decoded.startedAtMs)
        assertEquals(0, decoded.selected)
        assertTrue(decoded.puzzle.take(2).containsAll(listOf(5, 3)))
    }

    @Test
    fun roundTripsSelected() {
        val original = SavedGame(
            difficulty = Difficulty.EXPERT,
            puzzle = puzzle,
            entries = List(81) { 0 },
            notes = List(81) { 0 },
            elapsedMs = 999L,
            startedAtMs = 42L,
            completed = false,
            selected = 40,
        )

        val decoded = Json.decodeFromString(SavedGame.serializer(), Json.encodeToString(SavedGame.serializer(), original))

        assertEquals(original, decoded)
        assertEquals(40, decoded.selected)
    }
}
