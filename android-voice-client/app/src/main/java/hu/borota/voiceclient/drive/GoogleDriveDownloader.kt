package hu.borota.voiceclient.drive

import android.content.Context
import android.util.Log
import com.google.android.gms.auth.GoogleAuthException
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import java.io.IOException

/**
 * Drive v3 REST: útvonal feloldása (Saját meghajtó gyökere alól) + `alt=media` letöltés.
 */
object GoogleDriveDownloader {

    private const val TAG = "GoogleDriveDownloader"
    private const val MAX_DOWNLOAD_BYTES = 80 * 1024 * 1024

    fun tryDownloadByLogicalPath(context: Context, logicalPath: String): ByteArray? {
        val path = logicalPath.trim().trim('/')
        if (path.isEmpty()) return null
        if (!GoogleDriveSession.isSignedIn(context)) return null
        return try {
            downloadByLogicalPath(context, path)
        } catch (e: UserRecoverableAuthException) {
            Log.w(TAG, "Drive auth needs user interaction", e)
            null
        } catch (e: GoogleAuthException) {
            Log.w(TAG, "Drive auth error", e)
            null
        } catch (e: IOException) {
            Log.w(TAG, "Drive IO error", e)
            null
        }
    }

    @Throws(IOException::class, GoogleAuthException::class)
    fun downloadByLogicalPath(context: Context, logicalPath: String): ByteArray {
        val appCtx = context.applicationContext
        val token = GoogleDriveBrowser.accessToken(context)
        try {
            val fileId = GoogleDriveBrowser.resolveFileId(token, logicalPath)
                ?: throw IOException("A Drive-on nem található a fájl (próbált útvonalak: ${
                    GoogleDriveBrowser.pathCandidates(logicalPath).joinToString("; ")
                })")
            return GoogleDriveHttp.downloadMedia(token, fileId, MAX_DOWNLOAD_BYTES)
        } catch (e: IOException) {
            try {
                GoogleAuthUtil.clearToken(appCtx, token)
            } catch (_: Exception) { }
            throw e
        }
    }
}
