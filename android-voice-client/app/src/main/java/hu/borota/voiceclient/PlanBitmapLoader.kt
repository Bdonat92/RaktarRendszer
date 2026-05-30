package hu.borota.voiceclient

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import hu.borota.voiceclient.drive.GoogleDriveDownloader
import java.net.HttpURLConnection
import java.net.URL

object PlanBitmapLoader {

    fun decodePng(bytes: ByteArray): Bitmap? {
        if (bytes.isEmpty()) return null
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    fun fetchFromUrl(url: String): Bitmap? {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 20_000
            conn.readTimeout = 45_000
            conn.connect()
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                return null
            }
            conn.inputStream.use { stream ->
                decodePng(stream.readBytes())
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Drive háttér útvonalak.
     * @param originalFirst true = alaprajz koordinátákhoz az eredeti fájl előbb (ne a vágott _szerk).
     */
    fun driveBackgroundPathCandidates(
        basePath: String,
        szerkPath: String?,
        originalFirst: Boolean = false
    ): List<String> {
        val base = basePath.trim()
        val szerkExplicit = szerkPath?.trim()?.takeIf { it.isNotEmpty() }
        val derivedSzerk = mutableListOf<String>()
        if (base.isNotEmpty()) {
            val dot = base.lastIndexOf('.')
            if (dot > 0) {
                val stem = base.substring(0, dot)
                val ext = base.substring(dot)
                derivedSzerk.add("${stem}_szerk$ext")
                derivedSzerk.add("${stem}_szerk.png")
            }
        }
        val out = LinkedHashSet<String>()
        if (originalFirst) {
            if (base.isNotEmpty()) out.add(base)
            szerkExplicit?.let { out.add(it) }
            derivedSzerk.forEach { out.add(it) }
        } else {
            szerkExplicit?.let { out.add(it) }
            derivedSzerk.forEach { out.add(it) }
            if (base.isNotEmpty()) out.add(base)
        }
        return out.toList()
    }

    fun loadFromDrive(context: Context, paths: List<String>, isPdf: Boolean): Bitmap? {
        for (path in paths) {
            if (path.isBlank()) continue
            val bytes = GoogleDriveDownloader.tryDownloadByLogicalPath(context, path)
            if (bytes != null && bytes.isNotEmpty() && !isPdf) {
                decodePng(bytes)?.let { return it }
            }
        }
        return null
    }

    fun loadFromSaf(context: Context, treeUri: String, paths: List<String>, isPdf: Boolean): Bitmap? {
        if (treeUri.isBlank()) return null
        for (path in paths) {
            if (path.isBlank()) continue
            val uri = DrivePathHelper.resolveSafDocumentUri(context, treeUri, path) ?: continue
            if (isPdf) continue
            context.contentResolver.openInputStream(uri)?.use { input ->
                decodePng(input.readBytes())?.let { return it }
            }
        }
        return null
    }
}
