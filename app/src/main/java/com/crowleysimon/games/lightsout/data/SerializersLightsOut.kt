package com.crowleysimon.games.lightsout.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

object SavedLightsOutSerializer : Serializer<SavedLightsOut?> {
    override val defaultValue: SavedLightsOut? = null

    override suspend fun readFrom(input: InputStream): SavedLightsOut? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return Json.decodeFromString(SavedLightsOut.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: SavedLightsOut?, output: OutputStream) {
        if (t == null) return
        output.write(Json.encodeToString(SavedLightsOut.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}

object StatsLightsOutSerializer : Serializer<StatsLightsOut> {
    override val defaultValue: StatsLightsOut = StatsLightsOut()

    override suspend fun readFrom(input: InputStream): StatsLightsOut {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return StatsLightsOut()
        return Json.decodeFromString(StatsLightsOut.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: StatsLightsOut, output: OutputStream) {
        output.write(Json.encodeToString(StatsLightsOut.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}
