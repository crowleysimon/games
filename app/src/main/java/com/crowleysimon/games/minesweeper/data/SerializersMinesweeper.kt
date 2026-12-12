package com.crowleysimon.games.minesweeper.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

object SavedMinesweeperSerializer : Serializer<SavedMinesweeper?> {
    override val defaultValue: SavedMinesweeper? = null

    override suspend fun readFrom(input: InputStream): SavedMinesweeper? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return Json.decodeFromString(SavedMinesweeper.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: SavedMinesweeper?, output: OutputStream) {
        if (t == null) return
        output.write(Json.encodeToString(SavedMinesweeper.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}

object StatsMinesweeperSerializer : Serializer<StatsMinesweeper> {
    override val defaultValue: StatsMinesweeper = StatsMinesweeper()

    override suspend fun readFrom(input: InputStream): StatsMinesweeper {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return StatsMinesweeper()
        return Json.decodeFromString(StatsMinesweeper.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: StatsMinesweeper, output: OutputStream) {
        output.write(Json.encodeToString(StatsMinesweeper.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}
