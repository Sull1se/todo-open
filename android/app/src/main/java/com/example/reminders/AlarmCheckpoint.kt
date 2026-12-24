package com.example.reminders

import com.example.data.AppDatabase
import com.example.data.SyncPart
import org.json.JSONObject

internal fun obj(vararg pairs: Pair<String, Any>): JSONObject =
    JSONObject().apply { for ((key, value) in pairs) put(key, value) }

internal class AlarmCheckpoint(db: AppDatabase) {
    private val dao = db.syncDao()

    suspend fun read(name: String): JSONObject? =
        dao.parts(name).takeIf { it.isNotEmpty() }?.joinToString("")?.let(::JSONObject)

    // All checkpoint writes run in the same Room transaction as application of the data.
    suspend fun write(name: String, json: JSONObject?) {
        dao.clear(name)
        if (json == null) return
        val value = json.toString()
        val parts = mutableListOf<SyncPart>()
        var start = 0
        while (start < value.length) {
            var end = minOf(start + 128 * 1024, value.length)
            if (value[end - 1].isHighSurrogate() && end < value.length) end--
            parts.add(SyncPart(name, parts.size, value.substring(start, end)))
            start = end
        }
        dao.insert(parts)
    }
}
