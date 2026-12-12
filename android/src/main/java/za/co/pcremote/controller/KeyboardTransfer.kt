package za.co.pcremote.controller

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONObject
import java.io.File

/** Only Serame archives are listed. The PC's existing transfer API handles storage. */
internal class KeyboardTransfer(
    private val client: OkHttpClient,
    private val request: (String) -> Request.Builder
) {
    private val pattern = Regex("Serame-[0-9]{13}[.]skb")
    private fun json(builder: Request.Builder): JSONObject =
        client.newCall(builder.build()).execute().use { response ->
            check(response.isSuccessful) { "Hub transfer failed (${response.code})." }
            val body = requireNotNull(response.body)
            check(!body.source().request(8L * 1024 * 1024 + 1))
            JSONObject(body.string())
        }

    fun upload(file: File): String {
        val name = "Serame-${System.currentTimeMillis()}.skb"
        val meta = JSONObject().put("name",name).put("size",file.length())
        val start = json(request("/api/files/uploads").post(meta.toString().toRequestBody("application/json".toMediaType())))
        val id = start.getString("id")
        check(id.matches(Regex("[0-9a-f]{32}")))
        val buffer = ByteArray(start.getInt("chunkBytes").coerceIn(1,1024*1024))
        var offset = 0L
        var complete = false
        file.inputStream().use { source ->
            while (true) {
                val count = source.read(buffer)
                if(count < 0)break
                val part = buffer.toRequestBody("application/octet-stream".toMediaType(),0,count)
                val answer = json(request("/api/files/uploads/$id?offset=$offset").put(part))
                offset += count
                check(answer.getLong("received")==offset)
                complete = answer.optBoolean("complete")
            }
        }
        check(complete && offset == file.length())
        return name
    }

    fun latest(): String {
        val entries = json(request("/api/files")).getJSONArray("files")
        return (0 until entries.length()).map { entries.getJSONObject(it).getString("name") }
            .filter(pattern::matches).maxOrNull() ?: error("No Serame backup found on this PC.")
    }

    fun download(name: String, file: File) {
        require(pattern.matches(name))
        client.newCall(request("/api/files/download?name=$name").build()).execute().use { response ->
            check(response.isSuccessful)
            val body = requireNotNull(response.body)
            check(body.contentLength() in 1..2200000000L)
            file.outputStream().use { target ->
                check(body.byteStream().copyTo(target)==body.contentLength())
            }
        }
    }
}
