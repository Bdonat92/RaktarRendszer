package hu.borota.voiceclient

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/**
 * A kiválasztott [treeUri] (OPEN_DOCUMENT_TREE) alól kikeresi a [logicalPath] útvonalat,
 * pl. "Munkák/KivitelezőX/MunkaY/almappa/fájl.pdf" – ugyanaz a logika, mint a desktop Drive mappa szerkezet.
 */
object DriveDocumentResolver {

    fun resolveDocumentUri(context: Context, treeUriString: String, logicalPath: String): Uri? {
        val tree = treeUriString.trim()
        val path = logicalPath.trim().trim('/')
        if (tree.isEmpty() || path.isEmpty()) return null
        val treeUri = Uri.parse(tree)
        var dir = DocumentFile.fromTreeUri(context, treeUri) ?: return null
        val segments = path.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (segments.isEmpty()) return null
        for ((index, name) in segments.withIndex()) {
            val next = childNamed(dir, name) ?: return null
            if (index == segments.lastIndex) {
                return if (next.isFile) next.uri else null
            }
            if (!next.isDirectory) return null
            dir = next
        }
        return null
    }

    private fun childNamed(dir: DocumentFile, name: String): DocumentFile? {
        dir.findFile(name)?.let { return it }
        return dir.listFiles().orEmpty().firstOrNull { candidate ->
            val n = candidate.name ?: return@firstOrNull false
            DriveNameUtils.namesMatch(n, name)
        }
    }
}
