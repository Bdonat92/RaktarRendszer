package hu.borota.voiceclient

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Base64
import android.util.LruCache
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Dinamikus ikonok: szerver plan_icons (desktop feltöltés után), helyi cache, eszkozok.ikon feloldás.
 */
object PlanIconLoader {

    private val rawCache = LruCache<String, Bitmap>(64)
    private val tintedCache = LruCache<String, Bitmap>(96)

    fun preload(
        context: Context,
        elements: List<PlanElement>,
        apiClient: ApiClient?,
        defaultMeret: Int = 25,
        authToken: String? = null
    ): Int {
        var loaded = 0
        for (e in elements) {
            if (e.tipus != 4) continue
            val w = iconSizeW(e, defaultMeret).coerceAtLeast(16)
            val h = iconSizeH(e, defaultMeret).coerceAtLeast(16)
            val color = parseColorRgb(e.szin)
            if (loadIconForElement(context, e, color, w, h, apiClient, authToken) != null) {
                loaded++
            }
        }
        return loaded
    }

    fun loadIconForElement(
        context: Context,
        e: PlanElement,
        color: Int,
        w: Int,
        h: Int,
        apiClient: ApiClient?,
        authToken: String?
    ): Bitmap? {
        decodeEmbeddedPng(e)?.let { raw ->
            return tintSized(context, "b64:${e.id}", raw, color, w, h)
        }
        e.iconUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { url ->
            fetchFromUrl(context, url)?.let { raw ->
                return tintSized(context, "url|$url", raw, color, w, h)
            }
        }
        for (ref in iconRefCandidates(e)) {
            getTinted(context, ref, color, w, h, apiClient, authToken)?.let { return it }
        }
        return null
    }

    private fun decodeEmbeddedPng(e: PlanElement): Bitmap? {
        val b64 = e.iconPngBase64?.trim().orEmpty()
        if (b64.isEmpty()) return null
        return try {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            if (bytes.isEmpty()) null else BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun tintSized(
        context: Context,
        cacheKey: String,
        raw: Bitmap,
        color: Int,
        w: Int,
        h: Int
    ): Bitmap {
        val key = "$cacheKey|$w|$h|$color"
        tintedCache.get(key)?.let { return it }
        val scaled = Bitmap.createScaledBitmap(raw, w.coerceIn(8, 512), h.coerceIn(8, 512), true)
        if (scaled !== raw) raw.recycle()
        val tinted = tintLikeDesktop(scaled, color)
        tintedCache.put(key, tinted)
        return tinted
    }

    @Deprecated("Használd az ApiClient-es preload-ot", ReplaceWith("preload(context, elements, apiClient)"))
    fun preloadWithToken(context: Context, elements: List<PlanElement>, token: String?) {
        if (token.isNullOrBlank()) {
            preload(context, elements, null)
            return
        }
        warmCacheFromServerIndex(context, token)
        for (e in elements) {
            if (e.tipus != 4) continue
            val color = parseColorRgb(e.szin)
            for (ref in iconRefCandidates(e)) {
                if (getTinted(context, ref, color, 48, 48, null as ApiClient?) != null) break
                fetchFromApi(context, ref, token)
            }
        }
    }

    fun getTinted(
        context: Context,
        ref: String,
        color: Int,
        width: Int,
        height: Int,
        apiClient: ApiClient? = null,
        authToken: String? = null
    ): Bitmap? {
        val w = width.coerceIn(8, 512)
        val h = height.coerceIn(8, 512)
        val loadW = maxOf(w, 48)
        val loadH = maxOf(h, 48)
        val key = "$ref|$w|$h|$color"
        tintedCache.get(key)?.let { return it }
        val raw = loadRaw(context, ref, apiClient, authToken) ?: return null
        val scaled = Bitmap.createScaledBitmap(raw, loadW, loadH, true)
        if (scaled !== raw) raw.recycle()
        val tinted = tintLikeDesktop(scaled, color)
        if (loadW != w || loadH != h) {
            val out = Bitmap.createScaledBitmap(tinted, w, h, true)
            tinted.recycle()
            scaled.recycle()
            tintedCache.put(key, out)
            return out
        }
        tintedCache.put(key, tinted)
        return tinted
    }

    fun getTinted(
        context: Context,
        ref: String,
        color: Int,
        width: Int,
        height: Int,
        token: String?
    ): Bitmap? = getTinted(context, ref, color, width, height, null as ApiClient?)

    fun iconRef(e: PlanElement): String? = iconRefCandidates(e).firstOrNull()

    fun iconRefCandidates(e: PlanElement): List<String> {
        val out = LinkedHashSet<String>()
        e.iconIkon?.trim()?.takeIf { it.isNotEmpty() }?.let { addIconKeys(out, it) }
        addIconKeys(out, e.tipusNev.trim())
        addIconKeys(out, e.nev.trim())
        return out.toList()
    }

    private fun addIconKeys(target: LinkedHashSet<String>, raw: String) {
        if (raw.isEmpty()) return
        var s = raw
        if (s.startsWith("[Feltöltött]", ignoreCase = true)) {
            s = s.removePrefix("[Feltöltött]").trim()
        }
        target.add(s)
        if (s.startsWith("file:", ignoreCase = true)) {
            addIconKeys(target, s.substring(5))
            return
        }
        if (s.contains('/') || s.contains('\\')) {
            val name = File(s).name
            if (name.isNotEmpty()) target.add(name)
            val stem = name.replace(Regex("\\.(png|PNG|jpg|jpeg|gif)$", RegexOption.IGNORE_CASE), "")
            if (stem.isNotEmpty()) target.add(stem)
        }
        val stem = s.replace(Regex("\\.(png|PNG|jpg|jpeg|gif)$", RegexOption.IGNORE_CASE), "")
        if (stem.isNotEmpty() && stem != s) target.add(stem)
        val safe = stem.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        if (safe.isNotEmpty()) target.add(safe)
    }

    fun iconSizeW(e: PlanElement, defaultMeret: Int = 25): Int =
        if (e.tipus == 4 && e.x2 > 0) e.x2 else defaultMeret

    fun iconSizeH(e: PlanElement, defaultMeret: Int = 25): Int =
        if (e.tipus == 4 && e.y2 > 0) e.y2 else defaultMeret

    private fun cacheDir(context: Context): File {
        val dir = File(context.cacheDir, "plan_icons")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun diskCacheFile(context: Context, safeKey: String): File =
        File(cacheDir(context), "$safeKey.png")

    private fun loadRaw(
        context: Context,
        ref: String,
        apiClient: ApiClient?,
        authToken: String?
    ): Bitmap? {
        val baseKey = ref.lowercase()
        rawCache.get(baseKey)?.let { return it }

        val fileName = ref.removeSuffix(".png").removeSuffix(".PNG")
        val safeKey = fileName.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        if (safeKey.isEmpty()) return null

        diskCacheFile(context, safeKey).takeIf { it.isFile && it.length() > 0 }?.let { cached ->
            BitmapFactory.decodeFile(cached.absolutePath)?.let {
                rawCache.put(baseKey, it)
                return it
            }
        }

        fetchFromPublicStatic(context, safeKey)?.let {
            rawCache.put(baseKey, it)
            return it
        }

        try {
            context.assets.open("plan_icons/$safeKey.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.let {
                    saveToDiskCache(context, safeKey, it)
                    rawCache.put(baseKey, it)
                    return it
                }
            }
        } catch (_: Exception) {
        }

        if (ref.contains('/') || ref.contains('\\')) {
            val f = File(ref)
            if (f.isFile && f.canRead()) {
                BitmapFactory.decodeFile(f.absolutePath)?.let {
                    rawCache.put(baseKey, it)
                    return it
                }
            }
        }

        val namesToTry = linkedSetOf(safeKey, fileName).filter { it.isNotEmpty() }
        for (name in namesToTry) {
            if (apiClient != null) {
                val bytes = apiClient.downloadPlanIconPng(name)
                if (bytes != null && bytes.isNotEmpty()) {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { bmp ->
                        saveToDiskCache(context, safeKey, bmp)
                        rawCache.put(baseKey, bmp)
                        return bmp
                    }
                }
            }
            val fromHttp = fetchFromApi(context, name, authToken) ?: continue
            rawCache.put(baseKey, fromHttp)
            return fromHttp
        }

        return null
    }

    /** FTP: public_html/raktar-api/plan_icons/{key}.png – auth nélkül, közvetlenül elérhető. */
    private fun fetchFromPublicStatic(context: Context, safeKey: String): Bitmap? {
        val url = "${AppConfig.PUBLIC_API_BASE_URL}/plan_icons/$safeKey.png"
        return fetchFromUrl(context, url)
    }

    private fun fetchFromUrl(context: Context, url: String): Bitmap? {
        return try {
            val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.connect()
            if (conn.responseCode != java.net.HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                return null
            }
            conn.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)?.also { bmp ->
                    val safe = url.substringAfterLast('/').removeSuffix(".png")
                        .replace(Regex("[^a-zA-Z0-9_\\-]"), "")
                    if (safe.isNotEmpty()) saveToDiskCache(context, safe, bmp)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchFromApi(context: Context, name: String, token: String?): Bitmap? {
        val safe = name.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        if (safe.isEmpty()) return null
        return try {
            val encoded = java.net.URLEncoder.encode("$safe.png", "UTF-8")
            val url = java.net.URL("${AppConfig.PUBLIC_API_BASE_URL}/api/mobile/icons/$encoded")
            val conn = url.openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            if (!token.isNullOrBlank()) {
                conn.setRequestProperty("Authorization", "Bearer $token")
            }
            val cached = diskCacheFile(context, safe)
            if (cached.isFile) {
                conn.setRequestProperty("If-Modified-Since", httpDate(cached.lastModified()))
            }
            conn.connect()
            when (conn.responseCode) {
                java.net.HttpURLConnection.HTTP_NOT_MODIFIED -> {
                    conn.disconnect()
                    BitmapFactory.decodeFile(cached.absolutePath)
                }
                java.net.HttpURLConnection.HTTP_OK -> {
                    conn.inputStream.use { stream ->
                        val bytes = stream.readBytes()
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                            saveToDiskCache(context, safe, bmp)
                        }
                    }
                }
                else -> {
                    if (conn.responseCode == java.net.HttpURLConnection.HTTP_NOT_FOUND && cached.isFile) {
                        cached.delete()
                    }
                    conn.disconnect()
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun saveToDiskCache(context: Context, safeKey: String, bitmap: Bitmap) {
        try {
            FileOutputStream(diskCacheFile(context, safeKey)).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (_: Exception) {
        }
    }

    fun warmCacheFromServerIndex(context: Context, apiClient: ApiClient?) {
        if (apiClient == null) return
        for (key in apiClient.fetchPlanIconIndexKeys()) {
            loadRaw(context, key, apiClient, null)
        }
    }

    fun warmCacheFromServerIndex(context: Context, token: String?) {
        if (token.isNullOrBlank()) return
        try {
            val url = java.net.URL("${AppConfig.PUBLIC_API_BASE_URL}/api/mobile/icons/index")
            val conn = url.openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 12_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.connect()
            if (conn.responseCode != java.net.HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                return
            }
            val body = conn.inputStream.bufferedReader().readText()
            conn.disconnect()
            val items = JSONObject(body).optJSONArray("items") ?: return
            for (i in 0 until items.length()) {
                val key = items.optJSONObject(i)?.optString("key").orEmpty()
                if (key.isNotEmpty()) {
                    fetchFromPublicStatic(context, key)
                        ?: fetchFromApi(context, key, token)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun httpDate(millis: Long): String =
        java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("GMT")
        }.format(java.util.Date(millis))

    private fun tintLikeDesktop(source: Bitmap, color: Int): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val pixels = IntArray(out.width * out.height)
        out.getPixels(pixels, 0, out.width, 0, 0, out.width, out.height)
        for (i in pixels.indices) {
            val a = pixels[i] ushr 24 and 0xff
            if (a > 0) {
                val pr = pixels[i] shr 16 and 0xff
                val pg = pixels[i] shr 8 and 0xff
                val pb = pixels[i] and 0xff
                pixels[i] = (a shl 24) or
                    (pr * r / 255 shl 16) or
                    (pg * g / 255 shl 8) or
                    (pb * b / 255)
            }
        }
        out.setPixels(pixels, 0, out.width, 0, 0, out.width, out.height)
        return out
    }

    fun parseColorRgb(s: String): Int {
        val parts = s.split(',').mapNotNull { it.trim().toIntOrNull() }
        if (parts.size >= 3) {
            return Color.rgb(
                parts[0].coerceIn(0, 255),
                parts[1].coerceIn(0, 255),
                parts[2].coerceIn(0, 255)
            )
        }
        return Color.RED
    }

    fun clearCaches(context: Context? = null) {
        rawCache.evictAll()
        tintedCache.evictAll()
        context?.let { dir ->
            cacheDir(dir).listFiles()?.forEach { it.delete() }
        }
    }
}
