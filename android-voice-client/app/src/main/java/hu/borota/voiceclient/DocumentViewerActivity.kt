package hu.borota.voiceclient

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import hu.borota.voiceclient.databinding.ActivityDocumentViewerBinding
import hu.borota.voiceclient.drive.GoogleDriveDownloader
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors

class DocumentViewerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDocumentViewerBinding
    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var sessionStore: SessionStore
    private lateinit var apiClient: ApiClient
    private lateinit var documentId: String
    private lateinit var documentName: String
    private lateinit var mimeType: String
    private var driveLogicalPath: String = ""

    private var cachedFile: File? = null
    private var pdfDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var currentPageIndex = 0

    private var pendingAnchorX: Double? = null
    private var pendingAnchorY: Double? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDocumentViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionStore = SessionStore(this)
        val token = intent.getStringExtra("token").orEmpty()
        documentId = intent.getStringExtra("document_id").orEmpty()
        documentName = intent.getStringExtra("document_name").orEmpty()
        mimeType = intent.getStringExtra("mime_type").orEmpty()
        driveLogicalPath = intent.getStringExtra("drive_logical_path").orEmpty()
        apiClient = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { token }

        binding.documentTitleLabel.text = documentName
        binding.documentToolbar.title = documentName
        binding.documentToolbar.setNavigationIcon(android.R.drawable.ic_menu_close_clear_cancel)
        binding.documentToolbar.setNavigationOnClickListener { finish() }

        binding.pdfPrevBtn.setOnClickListener { showPdfPage(currentPageIndex - 1) }
        binding.pdfNextBtn.setOnClickListener { showPdfPage(currentPageIndex + 1) }
        binding.addAnnotationBtn.setOnClickListener { addAnnotation() }

        binding.documentImageView.setOnTouchListener { v, e ->
            if (!binding.pinPlacementSwitch.isChecked) return@setOnTouchListener false
            if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                val w = v.width.toFloat().coerceAtLeast(1f)
                val h = v.height.toFloat().coerceAtLeast(1f)
                pendingAnchorX = (e.x / w).toDouble().coerceIn(0.0, 1.0)
                pendingAnchorY = (e.y / h).toDouble().coerceIn(0.0, 1.0)
                binding.pinOverlay.pending = pendingAnchorX!! to pendingAnchorY!!
                updateState("Pozíció rögzítve. Írd be a megjegyzést, majd ments.")
                true
            } else {
                false
            }
        }

        loadDocument()
        loadAnnotations()
    }

    private fun loadDocument() {
        updateState("Dokumentum betöltése...")
        executor.execute {
            try {
                if (tryOpenFromGoogleDriveApi()) {
                    return@execute
                }
                if (tryOpenFromLocalDrive()) {
                    return@execute
                }
                updateState("Letöltés a szerverről...")
                val bytes = apiClient.downloadDocument(documentId)
                val extension = when {
                    mimeType.contains("pdf", ignoreCase = true) || documentName.lowercase().endsWith(".pdf") -> ".pdf"
                    documentName.lowercase().endsWith(".png") -> ".png"
                    documentName.lowercase().endsWith(".jpg") || documentName.lowercase().endsWith(".jpeg") -> ".jpg"
                    else -> ".bin"
                }
                val file = File(cacheDir, "doc_${documentId.hashCode()}$extension")
                FileOutputStream(file).use { it.write(bytes) }
                cachedFile = file
                if (extension == ".pdf") {
                    openPdf(file)
                } else {
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    runOnUiThread {
                        binding.pdfControlsRow.visibility = View.GONE
                        binding.documentImageView.setImageBitmap(bitmap)
                        binding.pinOverlay.pins = emptyList()
                        binding.pinOverlay.pending = null
                        updateState("Dokumentum megnyitva (szerver).")
                    }
                }
            } catch (ex: Exception) {
                updateState("A dokumentum nem nyitható meg: ${ex.message}")
            }
        }
    }

    /**
     * Google Drive v3 API (felhő) — ha be van jelentkezve Google-fiókkal a Beállításokban.
     */
    private fun tryOpenFromGoogleDriveApi(): Boolean {
        val path = driveLogicalPath
        if (path.isBlank()) return false
        val bytes = GoogleDriveDownloader.tryDownloadByLogicalPath(this, path) ?: return false
        val isPdf = path.lowercase().endsWith(".pdf") || mimeType.contains("pdf", ignoreCase = true)
        return try {
            if (isPdf) {
                val file = File(cacheDir, "gdrive_doc_${documentId.hashCode()}.pdf")
                FileOutputStream(file).use { it.write(bytes) }
                cachedFile = file
                openPdf(file)
                runOnUiThread { updateState("PDF betöltve (Google Drive API).") }
            } else {
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
                closePdf()
                runOnUiThread {
                    binding.pdfControlsRow.visibility = View.GONE
                    binding.documentImageView.setImageBitmap(bitmap)
                    binding.pinOverlay.pins = emptyList()
                    binding.pinOverlay.pending = null
                    updateState("Kép betöltve (Google Drive API).")
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Ha be van állítva a Drive fa és van [drive_logical_path], a helyi Drive szinkronból nyitunk (nem FTP/API).
     */
    private fun tryOpenFromLocalDrive(): Boolean {
        val tree = sessionStore.driveAccessTreeUri
        val path = driveLogicalPath
        if (tree.isBlank() || path.isBlank()) {
            return false
        }
        val docUri = DrivePathHelper.resolveSafDocumentUri(this, tree, path) ?: return false
        val isPdf = path.lowercase().endsWith(".pdf") || mimeType.contains("pdf", ignoreCase = true)
        return if (isPdf) {
            openPdfFromContentUri(docUri)
        } else {
            openImageFromContentUri(docUri)
        }
    }

    private fun openPdfFromContentUri(uri: Uri): Boolean {
        return try {
            closePdf()
            val pfd = contentResolver.openFileDescriptor(uri, "r") ?: return false
            pdfDescriptor = pfd
            pdfRenderer = PdfRenderer(pfd)
            cachedFile = null
            runOnUiThread {
                binding.pdfControlsRow.visibility = View.VISIBLE
                showPdfPage(0)
                updateState("PDF betöltve (Google Drive).")
            }
            true
        } catch (_: Exception) {
            closePdf()
            false
        }
    }

    private fun openImageFromContentUri(uri: Uri): Boolean {
        return try {
            val bitmap = contentResolver.openInputStream(uri).use { input ->
                input?.let { BitmapFactory.decodeStream(it) }
            } ?: return false
            closePdf()
            runOnUiThread {
                binding.pdfControlsRow.visibility = View.GONE
                binding.documentImageView.setImageBitmap(bitmap)
                binding.pinOverlay.pins = emptyList()
                binding.pinOverlay.pending = null
                updateState("Kép betöltve (Google Drive).")
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun openPdf(file: File) {
        closePdf()
        pdfDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        pdfRenderer = PdfRenderer(pdfDescriptor!!)
        runOnUiThread {
            binding.pdfControlsRow.visibility = View.VISIBLE
            showPdfPage(0)
            updateState("PDF betöltve (szerver).")
        }
    }

    private fun showPdfPage(index: Int) {
        val renderer = pdfRenderer ?: return
        if (index !in 0 until renderer.pageCount) return
        currentPageIndex = index
        val page = renderer.openPage(index)
        val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        page.close()
        binding.documentImageView.setImageBitmap(bitmap)
        binding.pdfPageLabel.text = "${index + 1} / ${renderer.pageCount}"
        if (binding.annotationPageInput.text.isNullOrBlank()) {
            binding.annotationPageInput.setText((index + 1).toString())
        }
    }

    private fun loadAnnotations() {
        executor.execute {
            try {
                val annotations = apiClient.getAnnotations(documentId)
                runOnUiThread { renderAnnotations(annotations) }
            } catch (ex: Exception) {
                updateState("Megjegyzések betöltési hiba: ${ex.message}")
            }
        }
    }

    private fun addAnnotation() {
        val note = binding.annotationNoteInput.text.toString().trim()
        if (note.isBlank()) {
            updateState("A megjegyzés nem lehet üres.")
            return
        }
        val pageNumber = binding.annotationPageInput.text.toString().trim().toIntOrNull()
        executor.execute {
            try {
                val ok = apiClient.addAnnotation(
                    documentId,
                    pageNumber,
                    pendingAnchorX,
                    pendingAnchorY,
                    note
                )
                runOnUiThread {
                    if (ok) {
                        binding.annotationNoteInput.setText("")
                        pendingAnchorX = null
                        pendingAnchorY = null
                        binding.pinOverlay.pending = null
                        updateState("Megjegyzés mentve.")
                        loadAnnotations()
                    } else {
                        updateState("A megjegyzés mentése nem sikerült.")
                    }
                }
            } catch (ex: Exception) {
                updateState("Megjegyzés mentési hiba: ${ex.message}")
            }
        }
    }

    private fun renderAnnotations(items: List<AnnotationItem>) {
        binding.annotationListContainer.removeAllViews()
        if (items.isEmpty()) {
            binding.annotationListContainer.addView(TextView(this).apply {
                text = "Még nincs megjegyzés ehhez a dokumentumhoz."
                setTextColor(0xFF5C667A.toInt())
                setPadding(8.dp(), 10.dp(), 8.dp(), 10.dp())
            })
            binding.pinOverlay.pins = emptyList()
            binding.pinOverlay.pending = if (pendingAnchorX != null && pendingAnchorY != null) {
                pendingAnchorX!! to pendingAnchorY!!
            } else {
                null
            }
            return
        }
        items.forEach { item ->
            binding.annotationListContainer.addView(
                MaterialCardView(this).apply {
                    radius = 18f
                    cardElevation = 2f
                    useCompatPadding = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = 10.dp()
                    }
                    addView(LinearLayout(this@DocumentViewerActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(16.dp(), 16.dp(), 16.dp(), 16.dp())
                        addView(TextView(this@DocumentViewerActivity).apply {
                            text = item.note
                            textSize = 15f
                            setTextColor(0xFF162033.toInt())
                        })
                        addView(TextView(this@DocumentViewerActivity).apply {
                            text = buildString {
                                append(item.createdBy)
                                item.pageNumber?.let { append(" | oldal $it") }
                                if (item.anchorX != null && item.anchorY != null) {
                                    append(" | hely: ")
                                    append(String.format(java.util.Locale.US, "%.0f%%", item.anchorX!! * 100))
                                    append(" × ")
                                    append(String.format(java.util.Locale.US, "%.0f%%", item.anchorY!! * 100))
                                }
                                if (item.createdAt.isNotBlank()) append(" | ${item.createdAt}")
                            }
                            textSize = 12f
                            setTextColor(0xFF5C667A.toInt())
                            setPadding(0, 8.dp(), 0, 0)
                        })
                    })
                }
            )
        }
        binding.pinOverlay.pins = items.mapNotNull { a ->
            val x = a.anchorX ?: return@mapNotNull null
            val y = a.anchorY ?: return@mapNotNull null
            AnnotationPinOverlayView.Pin(x, y, a.note)
        }
        binding.pinOverlay.pending = if (pendingAnchorX != null && pendingAnchorY != null) {
            pendingAnchorX!! to pendingAnchorY!!
        } else {
            null
        }
    }

    private fun updateState(message: String) {
        runOnUiThread { binding.documentStateLabel.text = message }
    }

    private fun closePdf() {
        pdfRenderer?.close()
        pdfRenderer = null
        pdfDescriptor?.close()
        pdfDescriptor = null
    }

    override fun onDestroy() {
        closePdf()
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
}
