package hu.borota.voiceclient.drive

import android.content.Context
import android.util.Log
import com.google.android.gms.auth.GoogleAuthException
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import hu.borota.voiceclient.DriveNameUtils
import org.json.JSONObject
import java.io.IOException

/** Drive v3: mappa bejárás, útvonal-feloldás (több variánssal). */
object GoogleDriveBrowser {

    private const val TAG = "GoogleDriveBrowser"
    private const val MIME_FOLDER = "application/vnd.google-apps.folder"

    data class DriveListedFile(
        val id: String,
        val name: String,
        val mimeType: String,
        val logicalPath: String
    )

    fun listFilesInFolder(context: Context, folderLogicalPath: String): List<DriveListedFile> {
        val folder = folderLogicalPath.trim().trim('/')
        if (folder.isEmpty() || !GoogleDriveSession.isSignedIn(context)) return emptyList()
        return try {
            val token = accessToken(context)
            val folderId = resolveFolderId(token, folder) ?: run {
                Log.w(TAG, "Mappa nem található: $folder")
                return emptyList()
            }
            GoogleDriveHttp.listChildren(token, folderId)
                .filter { it.optString("mimeType") != MIME_FOLDER }
                .mapNotNull { jo ->
                    val name = jo.optString("name")
                    val id = jo.optString("id")
                    if (name.isBlank() || id.isBlank()) return@mapNotNull null
                    DriveListedFile(
                        id = id,
                        name = name,
                        mimeType = jo.optString("mimeType"),
                        logicalPath = "$folder/$name"
                    )
                }
                .sortedBy { it.name.lowercase() }
        } catch (e: Exception) {
            Log.w(TAG, "listFilesInFolder hiba: $folder", e)
            emptyList()
        }
    }

    fun resolveFileId(context: Context, logicalPath: String): String? {
        if (!GoogleDriveSession.isSignedIn(context)) return null
        return try {
            resolveFileId(accessToken(context), logicalPath.trim().trim('/'))
        } catch (_: Exception) {
            null
        }
    }

    @Throws(IOException::class, GoogleAuthException::class)
    fun accessToken(context: Context): String {
        val appCtx = context.applicationContext
        val email = GoogleSignIn.getLastSignedInAccount(appCtx)?.email
            ?: throw IOException("Nincs Google-fiók kiválasztva.")
        return GoogleAuthUtil.getToken(appCtx, email, GoogleDriveSession.oauthScopeParam())
    }

    fun pathCandidates(serverPath: String): List<String> {
        val normalized = serverPath.trim().trim('/')
        if (normalized.isEmpty()) return emptyList()
        val out = linkedSetOf<String>()
        out.add(normalized)
        val prefix = "Borota KFT"
        val middle = "Documents/Munkák"
        if (normalized.startsWith("$prefix/", ignoreCase = true) &&
            !normalized.contains(middle, ignoreCase = true)
        ) {
            out.add(
                normalized.replaceFirst(
                    Regex("^$prefix/", RegexOption.IGNORE_CASE),
                    "$prefix/$middle/"
                )
            )
        }
        val middleSlash = "/$middle/"
        if (normalized.contains(middleSlash, ignoreCase = true)) {
            out.add(normalized.replace(middleSlash, "/", ignoreCase = true))
        }
        if (!normalized.startsWith("$prefix/", ignoreCase = true)) {
            out.add("$prefix/$normalized")
            out.add("$prefix/$middle/$normalized")
        }
        return out.toList()
    }

    fun resolveFileId(token: String, logicalPath: String): String? {
        for (candidate in pathCandidates(logicalPath)) {
            resolvePathToFileId(token, candidate)?.let { return it }
        }
        return null
    }

    fun resolveFolderId(token: String, folderPath: String): String? {
        for (candidate in pathCandidates(folderPath)) {
            resolvePathToFolderId(token, candidate)?.let { return it }
        }
        return null
    }

    private fun resolvePathToFolderId(token: String, path: String): String? {
        val segments = path.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (segments.isEmpty()) return null
        var parentId = "root"
        for (name in segments) {
            val children = GoogleDriveHttp.listChildren(token, parentId)
            val folder = children.firstOrNull { jo ->
                jo.optString("mimeType") == MIME_FOLDER &&
                    DriveNameUtils.namesMatch(jo.optString("name"), name)
            } ?: return null
            parentId = folder.optString("id")
            if (parentId.isBlank()) return null
        }
        return parentId
    }

    private fun resolvePathToFileId(token: String, path: String): String? {
        val segments = path.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (segments.isEmpty()) return null
        var parentId = "root"
        for (i in 0 until segments.lastIndex) {
            val name = segments[i]
            val children = GoogleDriveHttp.listChildren(token, parentId)
            val folder = children.firstOrNull { jo ->
                jo.optString("mimeType") == MIME_FOLDER &&
                    DriveNameUtils.namesMatch(jo.optString("name"), name)
            } ?: return null
            parentId = folder.optString("id")
            if (parentId.isBlank()) return null
        }
        val fileName = segments.last()
        val children = GoogleDriveHttp.listChildren(token, parentId)
        val nonFolder = children.firstOrNull { jo ->
            DriveNameUtils.namesMatch(jo.optString("name"), fileName) &&
                jo.optString("mimeType") != MIME_FOLDER
        }
        if (nonFolder != null) return nonFolder.optString("id")
        return children.firstOrNull { jo ->
            DriveNameUtils.namesMatch(jo.optString("name"), fileName)
        }?.optString("id")
    }
}
