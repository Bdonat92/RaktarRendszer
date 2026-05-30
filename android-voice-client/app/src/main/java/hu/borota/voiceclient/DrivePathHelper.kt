package hu.borota.voiceclient

import android.content.Context
import android.net.Uri

/**
 * A szerver [drive_logical_path] a Saját meghajtó gyökérétől értendő (pl. Borota KFT / … / fájl).
 * A SAF fa gyökere gyakran maga a [AppConfig.DRIVE_SAF_STRIP_PREFIX] mappa — ott a relatív út enélkül kell.
 */
object DrivePathHelper {

    fun forSafTree(logicalPath: String): String {
        val p = logicalPath.trim().trim('/')
        if (p.isEmpty()) return p
        val prefix = AppConfig.DRIVE_SAF_STRIP_PREFIX.trim().trim('/')
        if (prefix.isEmpty()) return p
        if (p.equals(prefix, ignoreCase = true)) return ""
        val prefixSlashed = "$prefix/"
        if (!p.startsWith(prefixSlashed, ignoreCase = true)) return p
        return p.substring(prefixSlashed.length).trim().trim('/')
    }

    /**
     * Először a teljes útvonal (ha a fa gyökere a Saját meghajtó), majd a [forSafTree] eredménye
     * (ha a fa gyökere pl. maga a Borota KFT mappa).
     */
    fun resolveSafDocumentUri(context: Context, treeUriString: String, logicalPath: String): Uri? {
        val p = logicalPath.trim().trim('/')
        if (p.isEmpty()) return null
        DriveDocumentResolver.resolveDocumentUri(context, treeUriString, p)?.let { return it }
        val stripped = forSafTree(p)
        if (stripped.isNotBlank() && stripped != p) {
            DriveDocumentResolver.resolveDocumentUri(context, treeUriString, stripped)?.let { return it }
        }
        return null
    }
}
