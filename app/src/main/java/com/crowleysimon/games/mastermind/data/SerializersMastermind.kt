package com.crowleysimon.games.mastermind.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

object SavedMastermindSerializer : Serializer<SavedMastermind?> {
    override val defaultValue: SavedMastermind? = null

    override suspend fun readFrom(input: InputStream): SavedMastermind? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return Json.decodeFromString(SavedMastermind.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: SavedMastermind?, output: OutputStream) {
        if (t == null) return
        output.write(Json.encodeToString(SavedMastermind.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}

object StatsMastermindSerializer : Serializer<StatsMastermind> {
    override val defaultValue: StatsMastermind = StatsMastermind()

    override suspend fun readFrom(input: InputStream): StatsMastermind {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return StatsMastermind()
        return Json.decodeFromString(StatsMastermind.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: StatsMastermind, output: OutputStream) {
        output.write(Json.encodeToString(StatsMastermind.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}
