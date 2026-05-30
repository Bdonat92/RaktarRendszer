package hu.borota.voiceclient

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract

/**
 * Mappa fa ([Intent.ACTION_OPEN_DOCUMENT_TREE]).
 * A gyártó „app-választó” gyakran csak egy kezelőt lát, ezért a listát mi építjük fel
 * ([listTreeHandlers]) és explicit [ComponentName]-mel indítjuk a választott Activity-t.
 */
object DriveTreePickerIntents {

    private const val PICK_ACTIVITY = "com.android.documentsui.picker.PickActivity"

    private val documentsUiPackages = listOf(
        "com.google.android.documentsui",
        "com.android.documentsui"
    )

    private const val DRIVE_STORAGE_AUTHORITY = "com.google.android.apps.docs.storage"

    const val GOOGLE_FILES_PACKAGE = "com.google.android.apps.nbu.files"

    data class TreeHandler(
        val packageName: String,
        val className: String,
        val label: CharSequence
    )

    /**
     * Közvetlen [PickActivity], ha a készüléken létezik a komponens.
     */
    fun createExplicitPickActivityIntent(context: Context): Intent? {
        val pm = context.packageManager
        for (pkg in documentsUiPackages) {
            val cn = ComponentName(pkg, PICK_ACTIVITY)
            if (!activityExists(pm, cn)) continue
            return baseOpenTreeIntent().apply {
                component = cn
                addDriveInitialUriExtra(this)
            }
        }
        return null
    }

    /**
     * Minden regisztrált [OPEN_DOCUMENT_TREE] kezelő + szintetikus DocumentsUI [PickActivity],
     * ha az nem szerepel a lekérdezésben (pl. package visibility).
     */
    fun listTreeHandlers(context: Context): List<TreeHandler> {
        val pm = context.packageManager
        val seen = linkedSetOf<String>()
        val out = ArrayList<TreeHandler>()

        fun add(pkg: String, cls: String, label: CharSequence) {
            val key = "$pkg/$cls"
            if (!seen.add(key)) return
            out.add(TreeHandler(pkg, cls, label))
        }

        for (pkg in documentsUiPackages) {
            val cn = ComponentName(pkg, PICK_ACTIVITY)
            if (!activityExists(pm, cn)) continue
            val label = activityLabel(pm, cn) ?: "DocumentsUI ($pkg)"
            add(pkg, PICK_ACTIVITY, label)
        }

        val probe = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        val resolves = queryOpenTreeActivities(pm, probe)
        for (ri in resolves) {
            val ai = ri.activityInfo ?: continue
            val a = ri.loadLabel(pm).toString().trim()
            val b = ai.loadLabel(pm).toString().trim()
            val label = a.ifEmpty { b }.ifEmpty { "${ai.packageName}\n${ai.name}" }
            add(ai.packageName, ai.name, label)
        }

        out.sortWith(
            compareBy<TreeHandler>(::handlerSortRank)
                .thenBy { it.label.toString().lowercase() }
        )
        return out
    }

    fun createOpenTreeIntent(handler: TreeHandler): Intent =
        baseOpenTreeIntent().apply {
            component = ComponentName(handler.packageName, handler.className)
            addDriveInitialUriExtra(this)
        }

    fun createDefaultTreeIntent(): Intent = baseOpenTreeIntent()

    fun createGoogleFilesPlayIntent(): Intent =
        Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$GOOGLE_FILES_PACKAGE")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun createGoogleFilesPlayWebIntent(): Intent =
        Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$GOOGLE_FILES_PACKAGE")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    private fun baseOpenTreeIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        addFlags(Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
    }

    private fun queryOpenTreeActivities(pm: PackageManager, probe: Intent): List<ResolveInfo> {
        @Suppress("DEPRECATION")
        val legacyFlags = PackageManager.MATCH_DEFAULT_ONLY or PackageManager.MATCH_ALL
        return if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(
                probe,
                PackageManager.ResolveInfoFlags.of(legacyFlags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(probe, legacyFlags)
        }
    }

    private fun handlerSortRank(h: TreeHandler): Int {
        val pkg = h.packageName.lowercase()
        val cls = h.className.lowercase()
        return when {
            cls.contains("documentsui.picker.pickactivity") -> 0
            pkg.contains("documentsui") -> 1
            pkg == GOOGLE_FILES_PACKAGE -> 2
            pkg.contains("google.android.apps.docs") && !pkg.contains("storage") -> 3
            else -> 10
        }
    }

    private fun activityLabel(pm: PackageManager, cn: ComponentName): CharSequence? =
        try {
            val ai = if (Build.VERSION.SDK_INT >= 33) {
                pm.getActivityInfo(cn, PackageManager.ComponentInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getActivityInfo(cn, 0)
            }
            ai.loadLabel(pm)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

    private fun activityExists(pm: PackageManager, cn: ComponentName): Boolean =
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.getActivityInfo(cn, PackageManager.ComponentInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getActivityInfo(cn, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    private fun addDriveInitialUriExtra(intent: Intent) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val candidates = buildList {
            try {
                add(DocumentsContract.buildDocumentUri(DRIVE_STORAGE_AUTHORITY, "root"))
            } catch (_: Exception) { }
            try {
                add(Uri.parse("content://$DRIVE_STORAGE_AUTHORITY/root"))
            } catch (_: Exception) { }
        }
        for (uri in candidates) {
            try {
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, uri)
                return
            } catch (_: Exception) { }
        }
    }
}
