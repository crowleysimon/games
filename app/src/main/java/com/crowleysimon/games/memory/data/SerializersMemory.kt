package com.crowleysimon.games.memory.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

object SavedMemorySerializer : Serializer<SavedMemory?> {
    override val defaultValue: SavedMemory? = null

    override suspend fun readFrom(input: InputStream): SavedMemory? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return Json.decodeFromString(SavedMemory.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: SavedMemory?, output: OutputStream) {
        if (t == null) return
        output.write(Json.encodeToString(SavedMemory.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}

object StatsMemorySerializer : Serializer<StatsMemory> {
    override val defaultValue: StatsMemory = StatsMemory()

    override suspend fun readFrom(input: InputStream): StatsMemory {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return StatsMemory()
        return Json.decodeFromString(StatsMemory.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: StatsMemory, output: OutputStream) {
        output.write(Json.encodeToString(StatsMemory.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}
