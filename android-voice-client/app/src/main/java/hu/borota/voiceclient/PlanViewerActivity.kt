package hu.borota.voiceclient

import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.View
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import hu.borota.voiceclient.databinding.ActivityPlanViewerBinding
import hu.borota.voiceclient.PlanElement
import hu.borota.voiceclient.drive.GoogleDriveDownloader
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.max

class PlanViewerActivity : AppCompatActivity() {

    companion object {
        /** Desktop MunkaAdatlap.PDFKeppe() – 250 DPI. */
        private const val PDF_RENDER_DPI = 250f
    }

    private lateinit var binding: ActivityPlanViewerBinding
    private lateinit var sessionStore: SessionStore
    private lateinit var apiClient: ApiClient
    private val executor = Executors.newSingleThreadExecutor()

    private var rajzId: Int = 0
    private var planName: String = ""
    private var mimeType: String = ""
    private var driveLogicalPath: String = ""
    private var driveLogicalPathSzerk: String = ""
    private var backgroundSource: String = ""
    private var loadedFromServerPreview: Boolean = false

    private var pdfDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var pdfFile: File? = null
    private var pdfPageIndex = 0
    private var pdfPageCount = 0

    private var fullscreen = false
    private var authToken: String = ""
    private var loadedSzemlelet: String = "ALAPRAJZ"
    private var falAlaprajzId: Int = 0
    private var falParentElemId: Int = 0
    private var planTools: List<PlanToolItem> = emptyList()
    private var editModeEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlanViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR

        sessionStore = SessionStore(this)
        authToken = intent.getStringExtra("token").orEmpty()
        rajzId = intent.getIntExtra("rajz_id", 0)
        planName = intent.getStringExtra("plan_name").orEmpty()
        mimeType = intent.getStringExtra("mime_type").orEmpty()
        driveLogicalPath = intent.getStringExtra("drive_logical_path").orEmpty()
        driveLogicalPathSzerk = intent.getStringExtra("drive_logical_path_szerk").orEmpty()
        apiClient = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { authToken }

        binding.planToolbar.title = planName
        binding.planToolbar.setNavigationOnClickListener { finish() }

        binding.planZoomInBtn.setOnClickListener { binding.planPreview.zoomIn() }
        binding.planZoomOutBtn.setOnClickListener { binding.planPreview.zoomOut() }
        binding.planFitBtn.setOnClickListener { binding.planPreview.fitToView() }
        binding.planFullscreenBtn.setOnClickListener { toggleFullscreen() }
        binding.planLayersBtn.setOnClickListener { showLayerSheet() }
        binding.planToolsBtn.setOnClickListener { showToolGroupSheet() }
        binding.planFullscreenLayersFab.setOnClickListener { showLayerSheet() }
        binding.planPrevPageBtn.setOnClickListener { changePdfPage(-1) }
        binding.planNextPageBtn.setOnClickListener { changePdfPage(1) }

        binding.planPreview.onWallLongPress = { viewX, viewY ->
            onWallLongPressed(viewX, viewY)
        }
        binding.planPreview.onRequestCreateElement = { payload -> mutateElement { apiClient.createPlanElement(rajzId, payload) } }
        binding.planPreview.onRequestUpdateElement = { id, payload ->
            mutateElement { apiClient.updatePlanElement(rajzId, id, payload) }
        }
        binding.planPreview.onRequestReload = { reloadPlanElementsOnly() }

        setupEditorToolbar()
        executor.execute {
            try {
                planTools = apiClient.getPlanTools()
            } catch (_: Exception) {
                planTools = emptyList()
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.planRoot) { _, insets ->
            updateFullscreenLayersFabVisibility(insets)
            insets
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (fullscreen) {
                    exitFullscreen()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        loadAll()
    }

    private fun loadAll() {
        binding.planStateLabel.text = "Betöltés…"
        executor.execute {
            var elemWarning: String? = null
            val elemsResult = if (rajzId > 0) {
                try {
                    apiClient.getPlanElements(rajzId)
                } catch (e: Exception) {
                    elemWarning = e.message
                    null
                }
            } else {
                elemWarning = "Nincs adatbázis rajz azonosító — csak a kép, rajzelemek nélkül."
                null
            }
            val elems = elemsResult?.items.orEmpty()
            val isFalNezet = elemsResult?.szemleletTipus.equals("FALNEZET", ignoreCase = true)
            val bmpResult = if (isFalNezet && elemsResult != null) {
                createFalNezetBitmap(elemsResult) to null
            } else {
                loadBitmap(elemsResult)
            }
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                val bmp = bmpResult.first
                if (bmp != null) {
                    loadedSzemlelet = elemsResult?.szemleletTipus ?: "ALAPRAJZ"
                    binding.planPreview.iconAuthToken = authToken.ifBlank { null }
                    binding.planPreview.planApiClient = apiClient
                    binding.planPreview.defaultIconSize = elemsResult?.iconMeret ?: 25
                    if (isFalNezet && elemsResult != null) {
                        falAlaprajzId = elemsResult.alaprajzId
                        falParentElemId = elemsResult.falElemId
                        val marany = elemsResult.marany.coerceAtLeast(0.01)
                        val falH = elemsResult.falHosszCm.coerceAtLeast(1.0)
                        val falM = elemsResult.falMagassagCm.coerceAtLeast(1.0)
                        val wallMeta = elemsResult.falWallMeta?.let {
                            PlanWallRules.FalOldalMeta(it.leftLabel, it.rightLabel)
                        } ?: PlanWallRules.FalOldalMeta()
                        binding.planPreview.configureFalNezet(marany, falH, falM, wallMeta)
                        val vlw = FalNezetPlanLayout.vaszonLogW(falH, marany)
                        val vlh = FalNezetPlanLayout.vaszonLogH(falM, marany)
                        binding.planPreview.setPlanData(bmp, elems, vlw.toFloat(), vlh.toFloat())
                        updateFalNezetEditorUi(true)
                    } else {
                        updateFalNezetEditorUi(false)
                        binding.planPreview.clearFalNezetMode()
                        val coordRef = PlanCoordMapper.resolve(bmp, elemsResult, loadedFromServerPreview)
                        binding.planPreview.setPlanData(
                            bmp, elems, coordRef.width, coordRef.height, elemsResult?.syncMarkers.orEmpty()
                        )
                    }
                    preloadPlanIcons(elems)
                    updatePdfPageUi()
                    binding.planStateLabel.text = buildStateLabel(bmp, elems, elemsResult, elemWarning)
                } else {
                    binding.planStateLabel.text = bmpResult.second
                        ?: "Nem sikerült a rajz betöltése."
                }
            }
        }
    }

    private fun createFalNezetBitmap(elemsResult: PlanElementsLoadResult): Bitmap {
        val marany = elemsResult.marany.coerceAtLeast(0.01)
        val falH = elemsResult.falHosszCm.coerceAtLeast(1.0)
        val falM = elemsResult.falMagassagCm.coerceAtLeast(1.0)
        val vlw = FalNezetPlanLayout.vaszonLogW(falH, marany)
        val vlh = FalNezetPlanLayout.vaszonLogH(falM, marany)
        val w = (vlw + 16).coerceAtLeast(100)
        val h = (vlh + 38).coerceAtLeast(100)
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(248, 248, 252))
        }
    }

    private fun buildStateLabel(
        bmp: Bitmap,
        elems: List<PlanElement>,
        elemsResult: PlanElementsLoadResult?,
        elemWarning: String?
    ): String {
        val isFalNezet = elemsResult?.szemleletTipus.equals("FALNEZET", ignoreCase = true)
        val iconCount = elems.count { it.tipus == 4 }
        val iconsWithPng = elems.count { it.tipus == 4 && !it.iconPngBase64.isNullOrBlank() }
        return buildString {
            append("${elems.size} rajzelem")
            if (!isFalNezet && elemsResult != null && elemsResult.syncMarkers.isNotEmpty()) {
                append(" · ${elemsResult.syncMarkers.size} jelölő")
            }
            if (isFalNezet) append(" · falnézet")
            if (iconCount > 0) {
                append(" · $iconCount ikon")
                if (iconsWithPng > 0) append(" ($iconsWithPng kép az API-ból)")
            }
            if (!isFalNezet) {
                val coordRef = PlanCoordMapper.resolve(bmp, elemsResult, loadedFromServerPreview)
                append(" · kép ${bmp.width}×${bmp.height}, ref ${coordRef.width.toInt()}×${coordRef.height.toInt()} (${coordRef.label})")
                if (backgroundSource.isNotBlank()) {
                    append(" · háttér: $backgroundSource")
                }
                if (pdfPageCount > 1) append(" · PDF ${pdfPageIndex + 1}/$pdfPageCount")
                append(" · hosszú nyomás fali szerelés falra: falnézet · Szerkesztés gombbal rajzolás")
            }
                if (isFalNezet) {
                    append(" · szerkesztés: Pozíció / Eszköz, BAL/JOBB + cm, Lerak vagy koppintás")
                }
                append(" · csípés: nagyítás, húzás: mozgatás, dupla koppintás: illesztés")
            if (!elemWarning.isNullOrBlank()) {
                append("\nFigyelmeztetés: ")
                append(elemWarning)
            }
        }
    }

    private fun onWallLongPressed(viewX: Float, viewY: Float) {
        if (rajzId <= 0 || loadedSzemlelet.equals("FALNEZET", ignoreCase = true)) return
        val wall = binding.planPreview.findWallAt(viewX, viewY)
        if (wall == null) {
            binding.planStateLabel.text = "Itt nincs fali szerelés fal – előbb rajzold ki az eszköztárból."
            return
        }
        openFalNezetForWall(wall)
    }

    private fun setupEditorToolbar() {
        binding.planEditModeBtn.setOnClickListener {
            editModeEnabled = !editModeEnabled
            if (!editModeEnabled) {
                binding.planPreview.editorMode = PlanEditorMode.VIEW
            }
            binding.planEditModeBtn.text = if (editModeEnabled) "Kész" else "Szerkesztés"
            binding.planStateLabel.text = if (editModeEnabled) {
                "Szerkesztő mód: válassz eszközt (fali szerelés / segédvonal / ikon / mozgat)."
            } else {
                "Nézet mód."
            }
        }
        binding.planToolFaliBtn.setOnClickListener {
            editModeEnabled = true
            binding.planEditModeBtn.text = "Kész"
            binding.planPreview.editorMode = PlanEditorMode.DRAW_FALI_SZERELES
            val faliTool = planTools.firstOrNull {
                it.toolType.equals("Egyenes", ignoreCase = true) &&
                    it.name.contains("fali", ignoreCase = true)
            }
            binding.planPreview.selectedTool = if (faliTool != null) {
                SelectedPlanTool(faliTool.name, faliTool.category, faliTool.toolType, faliTool.iconKey)
            } else {
                SelectedPlanTool("fali szerelés", "Villanyszerelés", "Egyenes")
            }
            binding.planStateLabel.text = "Húzd a fali szerelés fal szakaszát (két pont)."
        }
        binding.planToolSegedBtn.setOnClickListener {
            editModeEnabled = true
            binding.planPreview.editorMode = PlanEditorMode.DRAW_SEGEDVONAL
            binding.planStateLabel.text = "Segédvonal: húzz egy egyenest."
        }
        binding.planToolIconBtn.setOnClickListener {
            val isFal = loadedSzemlelet.equals("FALNEZET", ignoreCase = true)
            showToolPicker(forIcon = true, falPositionMode = isFal)
        }
        binding.planToolMoveBtn.setOnClickListener {
            editModeEnabled = true
            binding.planPreview.editorMode = PlanEditorMode.MOVE_ELEMENT
            binding.planStateLabel.text = "Mozgatás: érintsd meg az elemet, húzd az új helyre."
        }
        binding.planMirrorBtn.setOnClickListener {
            mirrorSelectedFalWall()
        }
        binding.planWallLinesToggleBtn.setOnClickListener {
            binding.planPreview.hideFaliSzerelesLines = !binding.planPreview.hideFaliSzerelesLines
            updateWallLineToggleText()
            binding.planStateLabel.text = if (binding.planPreview.hideFaliSzerelesLines) {
                "Fali szerelés vonalak elrejtve – csak az ikonok/jelölések maradnak láthatóak."
            } else {
                "Fali szerelés vonalak újra láthatóak."
            }
        }
        binding.planToolPosBtn.setOnClickListener {
            showToolPicker(forIcon = true, falPositionMode = true)
        }
        binding.planFalPlaceBtn.setOnClickListener {
            placeFalIconFromPanel()
        }
        updateWallLineToggleText()
    }

    private fun updateFalNezetEditorUi(isFalNezet: Boolean) {
        val falVis = if (isFalNezet) View.VISIBLE else View.GONE
        val alapVis = if (isFalNezet) View.GONE else View.VISIBLE
        binding.planFalPosPanel.visibility = falVis
        binding.planToolPosBtn.visibility = falVis
        binding.planToolFaliBtn.visibility = alapVis
        binding.planToolSegedBtn.visibility = alapVis
        binding.planMirrorBtn.visibility = alapVis
    }

    private fun updateWallLineToggleText() {
        binding.planWallLinesToggleBtn.text = if (binding.planPreview.hideFaliSzerelesLines) {
            "Falvonalak"
        } else {
            "Csak ikonok"
        }
    }

    private fun placeFalIconFromPanel() {
        val tool = binding.planPreview.selectedTool
        if (tool == null) {
            binding.planStateLabel.text = "Előbb válassz ikont (Pozíció / Eszköz)."
            return
        }
        val padlo = binding.planFalPadloCm.text?.toString()?.toDoubleOrNull() ?: 0.0
        val perem = binding.planFalPeremCm.text?.toString()?.toDoubleOrNull() ?: 0.0
        val oldal = if (binding.planFalOldalJobb.isChecked) {
            FalMeretSzamitas.OLDAL_JOBB
        } else {
            FalMeretSzamitas.OLDAL_BAL
        }
        binding.planPreview.placeFalIconByPosition(tool, oldal, perem, padlo)
        binding.planStateLabel.text = "Lerakás: $oldal ${perem.toInt()} cm · padló ${padlo.toInt()} cm"
    }

    private fun showToolPicker(forIcon: Boolean, falPositionMode: Boolean = false) {
        val items = planTools.filter {
            if (forIcon) it.toolType.equals("Ikon", ignoreCase = true)
            else it.toolType.equals("Egyenes", ignoreCase = true) || it.toolType.contains("Téglalap", ignoreCase = true)
        }.map { "${it.category} › ${it.name}" }.toTypedArray()
        if (items.isEmpty()) {
            binding.planStateLabel.text = "Eszköztár nem töltődött (API / hálózat)."
            return
        }
        val filtered = planTools.filter {
            if (forIcon) it.toolType.equals("Ikon", ignoreCase = true)
            else it.toolType.equals("Egyenes", ignoreCase = true) || it.toolType.contains("Téglalap", ignoreCase = true)
        }
        AlertDialog.Builder(this)
            .setTitle(if (forIcon) "Villanyszerelés – ikon" else "Eszköz")
            .setItems(items) { _, which ->
                val tool = filtered[which]
                binding.planPreview.selectedTool = SelectedPlanTool(
                    tool.name, tool.category, tool.toolType, tool.iconKey
                )
                editModeEnabled = true
                binding.planEditModeBtn.text = "Kész"
                val isFal = loadedSzemlelet.equals("FALNEZET", ignoreCase = true)
                binding.planPreview.editorMode = when {
                    falPositionMode && isFal -> PlanEditorMode.PLACE_FAL_POSITION
                    forIcon && isFal -> PlanEditorMode.PLACE_FAL_POSITION
                    forIcon -> PlanEditorMode.PLACE_ICON
                    else -> PlanEditorMode.DRAW_FALI_SZERELES
                }
                binding.planStateLabel.text = when {
                    falPositionMode || (forIcon && isFal) ->
                        "Falnézet: állítsd BAL/JOBB + cm-et, majd koppints a falra vagy „Lerak”."
                    forIcon ->
                        "Koppints / húzz a helyre (segédvonalhoz igazítva)."
                    else -> "Eszköz: ${tool.name}"
                }
            }
            .show()
    }

    private fun mirrorSelectedFalWall() {
        if (rajzId <= 0 || loadedSzemlelet.equals("FALNEZET", ignoreCase = true)) return
        val walls = binding.planPreview.elements.filter { PlanWallRules.isFaliSzerelésWall(it) }
        if (walls.isEmpty()) {
            binding.planStateLabel.text = "Nincs fali szerelés fal a tükrözéshez."
            return
        }
        val labels = walls.map { "${it.nev} (#${it.id})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Fal tükrözése")
            .setItems(labels) { _, idx ->
                val wall = walls[idx]
                binding.planStateLabel.text = "Tükrözés…"
                executor.execute {
                    try {
                        apiClient.mirrorFalWall(rajzId, wall.id, alsoFalNezet = true)
                        runOnUiThread {
                            binding.planStateLabel.text = "Fal tükrözve (alaprajz + falnézet oldalak)."
                            reloadPlanElementsOnly()
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            binding.planStateLabel.text = "Tükrözés: ${e.message ?: "hiba"}"
                        }
                    }
                }
            }
            .show()
    }

    private fun mutateElement(block: () -> PlanElementMutationResult) {
        if (rajzId <= 0) return
        val syncAfter = loadedSzemlelet.equals("FALNEZET", ignoreCase = true)
        binding.planStateLabel.text = "Mentés…"
        executor.execute {
            try {
                val result = block()
                if (syncAfter && result.element.id > 0) {
                    try {
                        apiClient.syncFalElementKapcsolat(rajzId, result.element.id)
                    } catch (_: Exception) {
                        // PATCH/create már szinkronizál a szerveren; ez csak tartalék.
                    }
                }
                runOnUiThread {
                    binding.planStateLabel.text = "Mentve."
                    reloadPlanElementsOnly()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.planStateLabel.text = "Mentés hiba: ${e.message ?: "ismeretlen"}"
                }
            }
        }
    }

    private fun reloadPlanElementsOnly() {
        if (rajzId <= 0) return
        executor.execute {
            try {
                val elemsResult = apiClient.getPlanElements(rajzId)
                val elems = elemsResult.items
                val isFalNezet = elemsResult.szemleletTipus.equals("FALNEZET", ignoreCase = true)
                val bmp = binding.planPreview.baseBitmap
                runOnUiThread {
                    if (isFinishing || bmp == null) return@runOnUiThread
                    if (isFalNezet) {
                        falAlaprajzId = elemsResult.alaprajzId
                        falParentElemId = elemsResult.falElemId
                        val marany = elemsResult.marany.coerceAtLeast(0.01)
                        val falH = elemsResult.falHosszCm.coerceAtLeast(1.0)
                        val falM = elemsResult.falMagassagCm.coerceAtLeast(1.0)
                        val wallMeta = elemsResult.falWallMeta?.let {
                            PlanWallRules.FalOldalMeta(it.leftLabel, it.rightLabel)
                        } ?: PlanWallRules.FalOldalMeta()
                        binding.planPreview.configureFalNezet(marany, falH, falM, wallMeta)
                        val vlw = FalNezetPlanLayout.vaszonLogW(falH, marany)
                        val vlh = FalNezetPlanLayout.vaszonLogH(falM, marany)
                        binding.planPreview.setPlanData(bmp, elems, vlw.toFloat(), vlh.toFloat())
                    } else {
                        val coordRef = PlanCoordMapper.resolve(bmp, elemsResult, loadedFromServerPreview)
                        binding.planPreview.setPlanData(
                            bmp, elems, coordRef.width, coordRef.height, elemsResult.syncMarkers
                        )
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing) {
                        binding.planStateLabel.text = "Frissítés: ${e.message}"
                    }
                }
            }
        }
    }

    private fun openFalNezetForWall(wall: PlanElement) {
        binding.planStateLabel.text = "Falnézet betöltése…"
        executor.execute {
            try {
                val resolved = apiClient.resolveFalNezet(rajzId, wall.id)
                if (resolved.falNezetRajzId <= 0) {
                    throw IllegalStateException("Falnézet nem hozható létre (méretarány?)")
                }
                runOnUiThread {
                    if (isFinishing) return@runOnUiThread
                    val msg = if (resolved.created) " · új falnézet létrehozva" else ""
                    binding.planStateLabel.text = "Falnézet megnyitása…$msg"
                    startActivity(
                        Intent(this, PlanViewerActivity::class.java).apply {
                            putExtra("token", authToken)
                            putExtra("rajz_id", resolved.falNezetRajzId)
                            putExtra("plan_name", resolved.name.ifBlank { "Falnézet" })
                        }
                    )
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing) {
                        binding.planStateLabel.text =
                            "Falnézet: ${e.message ?: "hiba"} (API frissítés / méretarány szükséges)"
                    }
                }
            }
        }
    }

    private fun loadBitmap(elemsResult: PlanElementsLoadResult?): Pair<Bitmap?, String?> {
        backgroundSource = ""
        loadedFromServerPreview = false
        val isPdf = driveLogicalPath.lowercase().endsWith(".pdf") ||
            mimeType.contains("pdf", ignoreCase = true)

        fun markServerPreview(bmp: Bitmap): Pair<Bitmap?, String?> {
            backgroundSource = "szerver előnézet"
            loadedFromServerPreview = true
            return bmp to null
        }

        elemsResult?.previewUrl?.let { url ->
            PlanBitmapLoader.fetchFromUrl(url)?.let { return markServerPreview(it) }
        }
        if (rajzId > 0) {
            apiClient.downloadPlanPreviewPng(rajzId)?.let { bytes ->
                PlanBitmapLoader.decodePng(bytes)?.let { return markServerPreview(it) }
            }
        }

        val paths = PlanBitmapLoader.driveBackgroundPathCandidates(
            driveLogicalPath,
            driveLogicalPathSzerk,
            originalFirst = rajzId > 0
        )
        PlanBitmapLoader.loadFromDrive(this, paths, isPdf)?.let { bmp ->
            backgroundSource = when {
                paths.firstOrNull()?.contains("_szerk", ignoreCase = true) == true -> "Drive (_szerk)"
                else -> "Drive"
            }
            return bmp to null
        }

        val tree = sessionStore.driveAccessTreeUri
        if (tree.isNotBlank()) {
            for (path in paths) {
                if (path.isBlank()) continue
                val uri = DrivePathHelper.resolveSafDocumentUri(this, tree, path) ?: continue
                if (path.lowercase().endsWith(".pdf") || isPdf) {
                    renderPdfFromUri(uri)?.let {
                        backgroundSource = "Drive PDF"
                        return it to null
                    }
                } else {
                    contentResolver.openInputStream(uri)?.use { input ->
                        PlanBitmapLoader.decodePng(input.readBytes())?.let { bmp ->
                            backgroundSource = if (path.contains("_szerk", ignoreCase = true)) {
                                "Drive (_szerk)"
                            } else {
                                "Drive"
                            }
                            return bmp to null
                        }
                    }
                }
            }
        }

        if (isPdf && driveLogicalPath.isNotBlank()) {
            GoogleDriveDownloader.tryDownloadByLogicalPath(this, driveLogicalPath)?.let { bytes ->
                renderPdfFromBytes(bytes)?.let {
                    backgroundSource = "Drive PDF"
                    return it to null
                }
            }
        }
        return null to "Drive vagy fájl nem elérhető."
    }

    private fun renderPdfFromBytes(bytes: ByteArray): Bitmap? {
        return try {
            val f = File(cacheDir, "plan_${rajzId}_${planName.hashCode()}.pdf")
            FileOutputStream(f).use { it.write(bytes) }
            openPdfFile(f)
            renderCurrentPdfPage()
        } catch (_: Exception) {
            closePdf()
            null
        }
    }

    private fun renderPdfFromUri(uri: Uri): Bitmap? {
        return try {
            closePdf()
            val pfd = contentResolver.openFileDescriptor(uri, "r") ?: return null
            pdfDescriptor = pfd
            pdfRenderer = PdfRenderer(pfd)
            pdfPageCount = pdfRenderer!!.pageCount
            pdfPageIndex = 0
            renderCurrentPdfPage()
        } catch (_: Exception) {
            closePdf()
            null
        }
    }

    private fun openPdfFile(file: File) {
        closePdf()
        pdfFile = file
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        pdfDescriptor = pfd
        pdfRenderer = PdfRenderer(pfd)
        pdfPageCount = pdfRenderer!!.pageCount
        pdfPageIndex = 0
    }

    private fun renderCurrentPdfPage(): Bitmap? {
        val renderer = pdfRenderer ?: return null
        if (pdfPageCount <= 0) return null
        pdfPageIndex = pdfPageIndex.coerceIn(0, pdfPageCount - 1)
        val page = renderer.openPage(pdfPageIndex)
        val scale = PDF_RENDER_DPI / 72f
        val widthPx = (page.width * scale).toInt().coerceAtLeast(1)
        val heightPx = (page.height * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val matrix = Matrix().apply { setScale(scale, scale) }
        page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        page.close()
        return bmp
    }

    private fun changePdfPage(delta: Int) {
        if (pdfPageCount <= 1) return
        pdfPageIndex = (pdfPageIndex + delta).coerceIn(0, pdfPageCount - 1)
        executor.execute {
            val bmp = renderCurrentPdfPage()
            runOnUiThread {
                if (bmp != null) {
                    binding.planPreview.updateBitmapOnly(bmp)
                }
                updatePdfPageUi()
            }
        }
    }

    private fun updatePdfPageUi() {
        val multi = pdfPageCount > 1
        binding.planPrevPageBtn.visibility = if (multi) View.VISIBLE else View.GONE
        binding.planNextPageBtn.visibility = if (multi) View.VISIBLE else View.GONE
    }

    private fun toggleFullscreen() {
        if (fullscreen) exitFullscreen() else enterFullscreen()
    }

    private fun enterFullscreen() {
        fullscreen = true
        val controller = WindowInsetsControllerCompat(window, binding.root)
        binding.planToolbar.visibility = View.GONE
        binding.planBottomBar.visibility = View.GONE
        WindowCompat.setDecorFitsSystemWindows(window, false)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding.planFullscreenBtn.text = "Kilépés"
        binding.planFullscreenLayersFab.visibility = View.VISIBLE
        binding.planFullscreenLayersFab.alpha = 0.72f
        ViewCompat.requestApplyInsets(binding.planRoot)
    }

    private fun exitFullscreen() {
        if (!fullscreen) return
        fullscreen = false
        val controller = WindowInsetsControllerCompat(window, binding.root)
        binding.planToolbar.visibility = View.VISIBLE
        binding.planBottomBar.visibility = View.VISIBLE
        binding.planFullscreenLayersFab.visibility = View.GONE
        WindowCompat.setDecorFitsSystemWindows(window, true)
        controller.show(WindowInsetsCompat.Type.systemBars())
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        binding.planFullscreenBtn.text = "Teljes"
    }

    private fun updateFullscreenLayersFabVisibility(insets: WindowInsetsCompat) {
        if (!fullscreen) return
        val barsVisible = insets.isVisible(WindowInsetsCompat.Type.systemBars())
        binding.planFullscreenLayersFab.visibility = View.VISIBLE
        binding.planFullscreenLayersFab.alpha = if (barsVisible) 1f else 0.55f
        binding.planFullscreenLayersFab.translationY = if (barsVisible) 0f else 8f
    }

    private fun preloadPlanIcons(elems: List<PlanElement>) {
        if (elems.none { it.tipus == 4 }) return
        val token = authToken.ifBlank { null }
        executor.execute {
            PlanIconLoader.warmCacheFromServerIndex(this, apiClient)
            val loaded = PlanIconLoader.preload(
                this, elems, apiClient, binding.planPreview.defaultIconSize, token
            )
            runOnUiThread {
                if (!isFinishing) {
                    binding.planPreview.invalidate()
                    val iconCount = elems.count { it.tipus == 4 }
                    if (iconCount > 0) {
                        val firstIcon = elems.firstOrNull { it.tipus == 4 }
                        binding.planStateLabel.append(
                            buildString {
                                append("\nIkon: $loaded/$iconCount betöltve")
                                firstIcon?.iconIkon?.let { append(" · kulcs: $it") }
                                if (loaded < iconCount) {
                                    append(" (szerver: plan_icons/ vagy asztali szinkron)")
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun showLayerSheet() {
        val preview = binding.planPreview
        val elems = preview.elements
        if (elems.isEmpty()) {
            AlertDialog.Builder(this).setMessage("Nincs betöltött rajzelem.").setPositiveButton("Rendben", null).show()
            return
        }
        val tree = PlanLayerTree.build(elems, preview.syncMarkers)
        val sheetView = layoutInflater.inflate(R.layout.dialog_plan_layers, null)
        val sheet = BottomSheetDialog(this)
        sheet.setContentView(sheetView)

        val recycler = sheetView.findViewById<RecyclerView>(R.id.layersRecycler)
        val listHeight = (resources.displayMetrics.heightPixels * 0.52).toInt()
        recycler.layoutParams = recycler.layoutParams.apply { height = listHeight }
        recycler.layoutManager = LinearLayoutManager(this)
        val adapter = PlanLayerTreeAdapter(preview, tree.roots)
        recycler.adapter = adapter

        sheetView.findViewById<MaterialButton>(R.id.layersAllOnBtn).setOnClickListener {
            preview.setAllLayersVisible(true)
            adapter.refreshCheckStates()
        }
        sheetView.findViewById<MaterialButton>(R.id.layersAllOffBtn).setOnClickListener {
            preview.setAllLayersVisible(false)
            adapter.refreshCheckStates()
        }
        sheetView.findViewById<MaterialButton>(R.id.layersExpandAllBtn).setOnClickListener {
            adapter.expandAll()
        }
        sheetView.findViewById<MaterialButton>(R.id.layersCollapseAllBtn).setOnClickListener {
            adapter.collapseAll()
        }

        sheet.behavior.skipCollapsed = true
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.show()
    }

    private fun showToolGroupSheet() {
        val preview = binding.planPreview
        val groups = preview.getToolGroups()
        if (groups.isEmpty()) {
            AlertDialog.Builder(this)
                .setMessage("Nincs szűrhető eszközcsoport a rajzon.")
                .setPositiveButton("Rendben", null)
                .show()
            return
        }
        val labels = groups.map { "${it.label} (${it.count})" }.toTypedArray()
        val checked = BooleanArray(groups.size) { idx ->
            preview.isToolGroupVisible(groups[idx].key)
        }
        AlertDialog.Builder(this)
            .setTitle("Eszközcsoportok")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                preview.setToolGroupVisible(groups[which].key, isChecked)
            }
            .setNeutralButton("Mind be") { _, _ ->
                preview.setAllToolGroupsVisible(true)
            }
            .setNegativeButton("Mind ki") { _, _ ->
                preview.setAllToolGroupsVisible(false)
            }
            .setPositiveButton("Kész", null)
            .show()
    }

    private fun closePdf() {
        pdfRenderer?.close()
        pdfRenderer = null
        pdfDescriptor?.close()
        pdfDescriptor = null
        pdfPageCount = 0
        pdfPageIndex = 0
    }

    override fun onDestroy() {
        closePdf()
        executor.shutdownNow()
        super.onDestroy()
    }
}
