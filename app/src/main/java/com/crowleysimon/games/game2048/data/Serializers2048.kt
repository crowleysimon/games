package com.crowleysimon.games.game2048.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

object Saved2048Serializer : Serializer<Saved2048?> {
    override val defaultValue: Saved2048? = null

    override suspend fun readFrom(input: InputStream): Saved2048? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return Json.decodeFromString(Saved2048.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: Saved2048?, output: OutputStream) {
        if (t == null) return
        output.write(Json.encodeToString(Saved2048.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}

object Stats2048Serializer : Serializer<Stats2048> {
    override val defaultValue: Stats2048 = Stats2048()

    override suspend fun readFrom(input: InputStream): Stats2048 {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return Stats2048()
        return Json.decodeFromString(Stats2048.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: Stats2048, output: OutputStream) {
        output.write(Json.encodeToString(Stats2048.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}
