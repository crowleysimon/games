package com.crowleysimon.games.snake.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

object SavedSnakeSerializer : Serializer<SavedSnake?> {
    override val defaultValue: SavedSnake? = null

    override suspend fun readFrom(input: InputStream): SavedSnake? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return Json.decodeFromString(SavedSnake.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: SavedSnake?, output: OutputStream) {
        if (t == null) return
        output.write(Json.encodeToString(SavedSnake.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}

object StatsSnakeSerializer : Serializer<StatsSnake> {
    override val defaultValue: StatsSnake = StatsSnake()

    override suspend fun readFrom(input: InputStream): StatsSnake {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return StatsSnake()
        return Json.decodeFromString(StatsSnake.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: StatsSnake, output: OutputStream) {
        output.write(Json.encodeToString(StatsSnake.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}
