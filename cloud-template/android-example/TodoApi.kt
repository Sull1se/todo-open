package example.todo.client

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal class SyncFailure(val status: Int, val body: JSONObject) : IOException("Todo HTTP $status")

internal interface Remote {
    suspend fun snapshot(base: JSONObject? = null): JSONObject?
    suspend fun trash(): JSONObject
    suspend fun submit(request: JSONObject): JSONObject
}

internal class TodoApi(
    private val origin: String,
    private val token: String = ""
) : Remote {
    init {
        val target = java.net.URI(origin)
        require(target.scheme == "https" && target.host != null && target.userInfo == null)
        require(target.rawPath.isEmpty() && target.rawQuery == null && target.rawFragment == null)
    }

    suspend fun pair(code: String): String =
        checkNotNull(send("pair", JSONObject().put("code", code))).getString("token")

    suspend fun schedule(receipt: JSONObject) {
        send("schedule", receipt)
    }

    suspend fun revoke() {
        send("logout", JSONObject())
    }

    override suspend fun snapshot(base: JSONObject?): JSONObject? {
        val suffix = if (base == null) "" else {
            val store = URLEncoder.encode(base.getString("store"), "UTF-8")
            "?store=$store&since=${base.getLong("revision")}"
        }
        return send("snapshot$suffix")
    }

    override suspend fun trash(): JSONObject = checkNotNull(send("trash"))

    override suspend fun submit(request: JSONObject): JSONObject = checkNotNull(send("sync", request))

    private suspend fun send(path: String, body: JSONObject? = null): JSONObject? = withContext(Dispatchers.IO) {
        val connection = URL("$origin/api/v1/$path").openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = 5000
            connection.readTimeout = 10000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Todo-Priority", "1")
            if (token.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                val bytes = body.toString().toByteArray()
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(bytes) }
            }
            val status = connection.responseCode
            if (status == 204) return@withContext null
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val bytes = ByteArrayOutputStream()
            stream?.use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val length = input.read(buffer)
                    if (length < 0) break
                    if (bytes.size() + length > 16 * 1024 * 1024) throw IOException("Todo response too large")
                    bytes.write(buffer, 0, length)
                }
            }
            val json = if (bytes.size() == 0) JSONObject() else JSONObject(bytes.toString("UTF-8"))
            if (status !in 200..299) throw SyncFailure(status, json)
            json
        } finally {
            connection.disconnect()
        }
    }
}
