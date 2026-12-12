package com.crowleysimon.games.fifteen.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

object SavedFifteenSerializer : Serializer<SavedFifteen?> {
    override val defaultValue: SavedFifteen? = null

    override suspend fun readFrom(input: InputStream): SavedFifteen? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return Json.decodeFromString(SavedFifteen.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: SavedFifteen?, output: OutputStream) {
        if (t == null) return
        output.write(Json.encodeToString(SavedFifteen.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}

object StatsFifteenSerializer : Serializer<StatsFifteen> {
    override val defaultValue: StatsFifteen = StatsFifteen()

    override suspend fun readFrom(input: InputStream): StatsFifteen {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return StatsFifteen()
        return Json.decodeFromString(StatsFifteen.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: StatsFifteen, output: OutputStream) {
        output.write(Json.encodeToString(StatsFifteen.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}
