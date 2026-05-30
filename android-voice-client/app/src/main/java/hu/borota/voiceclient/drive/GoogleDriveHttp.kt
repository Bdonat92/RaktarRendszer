package hu.borota.voiceclient.drive

import android.net.Uri
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal object GoogleDriveHttp {

    fun escapeQueryLiteral(value: String): String =
        value.replace("\\", "\\\\").replace("'", "\\'")

    fun httpGetBytes(url: String, token: String, acceptJson: Boolean): Pair<Int, ByteArray> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $token")
            connectTimeout = 20000
            readTimeout = 120_000
            if (acceptJson) {
                setRequestProperty("Accept", "application/json")
            }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.use { s ->
            ByteArrayOutputStream().also { bos -> s.copyTo(bos) }.toByteArray()
        } ?: ByteArray(0)
        conn.disconnect()
        return code to body
    }

    fun httpGetJson(url: String, token: String): JSONObject {
        val (code, body) = httpGetBytes(url, token, acceptJson = true)
        val text = String(body, Charsets.UTF_8)
        if (code !in 200..299) {
            throw IOException("Drive API HTTP $code: ${text.take(500)}")
        }
        return JSONObject(text)
    }

    fun listChildren(token: String, parentId: String): List<JSONObject> {
        val escapedParent = escapeQueryLiteral(parentId)
        val q = "'$escapedParent' in parents and trashed = false"
        val out = ArrayList<JSONObject>()
        var pageToken: String? = null
        do {
            val b = Uri.parse("https://www.googleapis.com/drive/v3/files").buildUpon()
                .appendQueryParameter("supportsAllDrives", "false")
                .appendQueryParameter("includeItemsFromAllDrives", "false")
                .appendQueryParameter("fields", "nextPageToken,files(id,name,mimeType)")
                .appendQueryParameter("q", q)
                .appendQueryParameter("pageSize", "1000")
            if (!pageToken.isNullOrBlank()) {
                b.appendQueryParameter("pageToken", pageToken)
            }
            val json = httpGetJson(b.build().toString(), token)
            val files = json.optJSONArray("files") ?: break
            for (i in 0 until files.length()) {
                out.add(files.getJSONObject(i))
            }
            pageToken = json.optString("nextPageToken").takeIf { it.isNotBlank() }
        } while (!pageToken.isNullOrBlank())
        return out
    }

    fun downloadMedia(token: String, fileId: String, maxBytes: Int): ByteArray {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        val (code, body) = httpGetBytes(url, token, acceptJson = false)
        if (code !in 200..299) {
            val msg = String(body, Charsets.UTF_8).take(500)
            throw IOException("Drive letöltés HTTP $code: $msg")
        }
        if (body.size > maxBytes) {
            throw IOException("A fájl túl nagy a mobil megjelenítéshez.")
        }
        return body
    }
}
