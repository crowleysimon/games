package com.crowleysimon.games.sudoku.data

import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import androidx.datastore.core.Serializer

object SavedGameSerializer : Serializer<SavedGame?> {
    override val defaultValue: SavedGame? = null

    override suspend fun readFrom(input: InputStream): SavedGame? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return Json.decodeFromString(SavedGame.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: SavedGame?, output: OutputStream) {
        if (t == null) return
        output.write(Json.encodeToString(SavedGame.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}

object StatsSerializer : Serializer<Stats> {
    override val defaultValue: Stats = Stats()

    override suspend fun readFrom(input: InputStream): Stats {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return Stats()
        return Json.decodeFromString(Stats.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: Stats, output: OutputStream) {
        output.write(Json.encodeToString(Stats.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}
