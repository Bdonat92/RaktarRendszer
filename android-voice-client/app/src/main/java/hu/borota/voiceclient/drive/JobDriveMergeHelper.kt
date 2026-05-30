package hu.borota.voiceclient.drive

import android.content.Context
import hu.borota.voiceclient.DocumentItem
import hu.borota.voiceclient.PlanItem

/** Szerver + Google Drive API lista összefésülése egy munka mappájához. */
object JobDriveMergeHelper {

    fun mergeDocuments(
        context: Context,
        serverDocs: List<DocumentItem>,
        driveFolder: String?
    ): List<DocumentItem> {
        val merged = ArrayList(serverDocs)
        val names = serverDocs.map { it.name.lowercase() }.toMutableSet()
        if (driveFolder.isNullOrBlank() || !GoogleDriveSession.isSignedIn(context)) {
            return merged
        }
        for (f in GoogleDriveBrowser.listFilesInFolder(context, driveFolder)) {
            val key = f.name.lowercase()
            if (key in names) continue
            names.add(key)
            merged.add(
                DocumentItem(
                    id = "drive:${f.id}",
                    name = f.name,
                    relativePath = f.name,
                    driveLogicalPath = f.logicalPath,
                    typeLabel = inferDocumentType(f.name),
                    mimeType = f.mimeType,
                    isPlan = isPlanLikeFile(f.name, f.mimeType),
                    modifiedAt = "Google Drive"
                )
            )
        }
        return merged.sortedBy { it.name.lowercase() }
    }

    fun mergePlans(
        context: Context,
        serverPlans: List<PlanItem>,
        driveFolder: String?,
        jobId: Int = serverPlans.firstOrNull()?.jobId ?: 0
    ): List<PlanItem> {
        val merged = ArrayList(serverPlans)
        val names = serverPlans.map { it.name.lowercase() }.toMutableSet()
        if (driveFolder.isNullOrBlank() || !GoogleDriveSession.isSignedIn(context)) {
            return merged
        }
        return try {
        val dbByName = serverPlans.associateBy { it.name.lowercase() }
        var syntheticId = -1
        for (f in GoogleDriveBrowser.listFilesInFolder(context, driveFolder)) {
            if (!isPlanLikeFile(f.name, f.mimeType)) continue
            val key = f.name.lowercase()
            if (key in names) continue
            names.add(key)
            val dbMatch = dbByName[key]
            merged.add(
                PlanItem(
                    id = dbMatch?.id ?: syntheticId--,
                    jobId = jobId,
                    name = f.name,
                    driveLogicalPath = dbMatch?.driveLogicalPath ?: f.logicalPath,
                    mimeType = f.mimeType
                )
            )
        }
            merged.sortedBy { it.name.lowercase() }
        } catch (_: Exception) {
            merged
        }
    }

    private fun isPlanLikeFile(name: String, mimeType: String): Boolean {
        val lower = name.lowercase()
        if (mimeType.contains("pdf", ignoreCase = true) || mimeType.startsWith("image/")) {
            return true
        }
        return lower.endsWith(".pdf") ||
            lower.endsWith(".png") ||
            lower.endsWith(".jpg") ||
            lower.endsWith(".jpeg") ||
            lower.endsWith(".webp") ||
            lower.endsWith(".gif")
    }

    private fun inferDocumentType(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.endsWith(".pdf") -> "PDF"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") -> "Kép"
            lower.endsWith(".doc") || lower.endsWith(".docx") -> "Word"
            lower.endsWith(".xls") || lower.endsWith(".xlsx") -> "Excel"
            else -> "Fájl"
        }
    }
}
