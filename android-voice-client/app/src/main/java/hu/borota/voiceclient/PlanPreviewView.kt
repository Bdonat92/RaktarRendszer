package hu.borota.voiceclient

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Rajz háttér + rajzelemek (desktop koordináta-rendszer: eredeti képpont, Oszto nélkül tárolva).
 * Csípés: nagyítás a pinch középpontja körül, húzás: görgetés.
 */
class PlanPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var bitmapBacking: Bitmap? = null
    var baseBitmap: Bitmap?
        get() = bitmapBacking
        set(value) {
            bitmapBacking = value
            resetViewTransform()
            invalidate()
        }

    var elements: List<PlanElement> = emptyList()
        private set

    var syncMarkers: List<PlanSyncMarker> = emptyList()
        private set

    var coordRefWidth: Float = 1f
    var coordRefHeight: Float = 1f

    val hiddenIds: MutableSet<Int> = mutableSetOf()
    private val hiddenToolGroupKeys: MutableSet<String> = mutableSetOf()

    var hatterMappaId: Int = -1
        private set

    var iconAuthToken: String? = null

    var defaultIconSize: Int = 25

    var planApiClient: ApiClient? = null

    var editorMode: PlanEditorMode = PlanEditorMode.VIEW
    var selectedTool: SelectedPlanTool? = null
    var onEditorAction: ((String) -> Unit)? = null

    var hideFaliSzerelesLines: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private var drawStartLogical: Pair<Float, Float>? = null
    private var movingElementId: Int = -1
    private var moveLastLogical: Pair<Float, Float>? = null

    /** Falnézet: padlótól mért Y, desktop FalNezetKoordinata. */
    var falNezetMode: Boolean = false
        private set
    private var falMarany: Double = 1.0
    private var falHosszCm: Double = 0.0
    private var falMagassagCm: Double = 270.0
    private var falLayout: FalNezetPlanLayout.Layout? = null
    private var falWallMeta: PlanWallRules.FalOldalMeta = PlanWallRules.FalOldalMeta()

    var onWallLongPress: ((viewX: Float, viewY: Float) -> Unit)? = null
    var onRequestReload: (() -> Unit)? = null
    var onRequestCreateElement: ((org.json.JSONObject) -> Unit)? = null
    var onRequestUpdateElement: ((Int, org.json.JSONObject) -> Unit)? = null

    data class ToolGroup(
        val key: String,
        val label: String,
        val count: Int
    )

    private val baseMatrix = Matrix()
    private val userMatrix = Matrix()
    private val drawMatrix = Matrix()
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        // Desktop (TervRajz.paintComponent): BasicStroke(3) → strokeWidth=3, default Cap=SQUARE.
        // Az Android Cap.ROUND a vonal két végén ~strokeWidth/2-vel kilóg → falak látszólag hosszabbak.
        // Cap.SQUARE pontosan ugyanannyit nyúlik, mint a desktop SQUARE.
        strokeWidth = 3f
        strokeCap = Paint.Cap.SQUARE
        strokeJoin = Paint.Join.MITER
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 28f
        isFakeBoldText = true
    }
    private val placeholderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        alpha = 48
    }
    private val falWallFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.rgb(248, 248, 252)
    }
    private val falWallBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.rgb(120, 120, 130)
    }
    private val cadDimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = Color.rgb(52, 73, 94)
        pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
    }
    private val cadSolidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = Color.rgb(52, 73, 94)
    }
    private val cadLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 22f
        color = Color.rgb(44, 62, 80)
    }
    private val cadMeretPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 20f
        isFakeBoldText = true
        color = Color.rgb(192, 57, 43)
    }
    private val cadVonalMeretPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 22f
        isFakeBoldText = true
        color = Color.rgb(192, 57, 43)
    }
    private val syncMarkerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(230, 230, 126, 34)
    }
    private val syncMarkerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.rgb(192, 57, 43)
    }
    private val syncMarkerLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = Color.rgb(41, 128, 185)
        pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
    }
    private val syncMarkerLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 22f
        isFakeBoldText = true
        color = Color.rgb(44, 62, 80)
    }

    private val scaleDetector = ScaleGestureDetector(context, ScaleListener())
    private val gestureDetector = GestureDetector(context, GestureListener())

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private var touchDownX = 0f
    private var touchDownY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var panning = false
    private var baseMatrixValid = false
    private var scalePivotX = 0f
    private var scalePivotY = 0f

    fun setPlanData(
        bitmap: Bitmap?,
        elems: List<PlanElement>,
        refW: Float,
        refH: Float,
        markers: List<PlanSyncMarker> = emptyList()
    ) {
        bitmapBacking = bitmap
        elements = elems
        syncMarkers = markers
        coordRefWidth = refW.coerceAtLeast(1f)
        coordRefHeight = refH.coerceAtLeast(1f)
        hiddenIds.clear()
        hiddenIds.addAll(elems.filter { !it.megjelenit }.map { it.id }.toSet())
        val validToolKeys = collectToolGroups(elems, markers).map { it.key }.toSet()
        hiddenToolGroupKeys.retainAll(validToolKeys)
        hatterMappaId = PlanLayerTree.build(elems).hatterMappaId
        resetViewTransform()
        invalidate()
    }

    fun getToolGroups(): List<ToolGroup> = collectToolGroups(elements, syncMarkers)

    fun isToolGroupVisible(key: String): Boolean = !hiddenToolGroupKeys.contains(key.trim().lowercase())

    fun setToolGroupVisible(key: String, visible: Boolean) {
        val k = key.trim().lowercase()
        if (k.isEmpty()) return
        if (visible) hiddenToolGroupKeys.remove(k) else hiddenToolGroupKeys.add(k)
        invalidate()
    }

    fun setAllToolGroupsVisible(visible: Boolean) {
        if (visible) {
            hiddenToolGroupKeys.clear()
        } else {
            hiddenToolGroupKeys.clear()
            hiddenToolGroupKeys.addAll(getToolGroups().map { it.key })
        }
        invalidate()
    }

    fun configureFalNezet(
        marany: Double,
        falHosszCm: Double,
        falMagassagCm: Double,
        wallMeta: PlanWallRules.FalOldalMeta = PlanWallRules.FalOldalMeta()
    ) {
        falNezetMode = true
        falMarany = marany.coerceAtLeast(0.01)
        this.falHosszCm = falHosszCm.coerceAtLeast(1.0)
        this.falMagassagCm = falMagassagCm.coerceAtLeast(1.0)
        falWallMeta = wallMeta
        falLayout = null
    }

    fun clearFalNezetMode() {
        falNezetMode = false
        falLayout = null
        falWallMeta = PlanWallRules.FalOldalMeta()
    }

    /** Alaprajzon fali szerelés fal (tipus 2) keresése view koordinátában. */
    fun findWallAt(viewX: Float, viewY: Float): PlanElement? {
        if (falNezetMode) return null
        val (lx, ly) = viewToLogical(viewX, viewY) ?: return null
        val bmp = baseBitmap ?: return null
        val threshold = max(36f / max(bmp.width / coordRefWidth, bmp.height / coordRefHeight), 20f)
        return PlanWallRules.findFaliSzerelésWallAt(elements.filter { isElementVisible(it) }, lx, ly, threshold)
    }

    fun viewToLogical(viewX: Float, viewY: Float): Pair<Float, Float>? {
        if (falNezetMode) {
            val lay = falLayout ?: FalNezetPlanLayout.compute(
                width, height, falHosszCm, falMarany, falMagassagCm
            )
            val inverse = Matrix()
            if (!userMatrix.invert(inverse)) return null
            val pts = floatArrayOf(viewX, viewY)
            inverse.mapPoints(pts)
            return FalNezetPlanLayout.screenToLog(pts[0], pts[1], lay)
        }
        val bmp = baseBitmap ?: return null
        if (!baseMatrixValid) updateBaseMatrix()
        val inverse = Matrix()
        if (!drawMatrixForHitTest().invert(inverse)) return null
        val pts = floatArrayOf(viewX, viewY)
        inverse.mapPoints(pts)
        val refW = coordRefWidth.coerceAtLeast(1f)
        val refH = coordRefHeight.coerceAtLeast(1f)
        return pts[0] / bmp.width * refW to pts[1] / bmp.height * refH
    }

    fun findElementAt(viewX: Float, viewY: Float): PlanElement? {
        val (lx, ly) = viewToLogical(viewX, viewY) ?: return null
        val bmp = baseBitmap ?: return null
        val threshold = max(40f / max(bmp.width / coordRefWidth, bmp.height / coordRefHeight), 24f)
        var best: PlanElement? = null
        var bestDist = threshold
        for (e in elements) {
            if (!PlanElementVisibility.isDrawable(e.tipus) || !isElementVisible(e) || isElementHiddenByToolGroup(e)) continue
            val d = when (e.tipus) {
                4 -> {
                    val ew = PlanIconLoader.iconSizeW(e, defaultIconSize).toFloat()
                    val eh = PlanIconLoader.iconSizeH(e, defaultIconSize).toFloat()
                    val cx = e.x1 + ew / 2f
                    val cy = e.y1 + eh / 2f
                    hypot(lx - cx, ly - cy)
                }
                else -> distanceToSegment(
                    lx, ly, e.x1.toFloat(), e.y1.toFloat(), e.x2.toFloat(), e.y2.toFloat()
                )
            }
            if (d < bestDist) {
                bestDist = d
                best = e
            }
        }
        return best
    }

    private fun drawMatrixForHitTest(): Matrix {
        val m = Matrix()
        m.set(baseMatrix)
        m.preConcat(userMatrix)
        return m
    }

    private fun distanceToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6f) return hypot(px - x1, py - y1)
        var t = ((px - x1) * dx + (py - y1) * dy) / lenSq
        t = t.coerceIn(0f, 1f)
        val qx = x1 + t * dx
        val qy = y1 + t * dy
        return hypot(px - qx, py - qy)
    }

    fun updateBitmapOnly(bitmap: Bitmap?) {
        bitmapBacking = bitmap
        updateBaseMatrix()
        invalidate()
    }

    fun isElementVisible(e: PlanElement): Boolean =
        PlanElementVisibility.isVisible(e, elements, hiddenIds, hatterMappaId)

    fun setAllLayersVisible(visible: Boolean) {
        if (visible) {
            hiddenIds.clear()
        } else {
            hiddenIds.clear()
            hiddenIds.add(PlanLayerTree.VIRTUAL_HAZ_ELEMEK_ID)
            if (hatterMappaId > 0) hiddenIds.add(hatterMappaId)
        }
        invalidate()
    }

    fun isNodeVisible(node: PlanLayerTree.TreeNode): Boolean {
        if (node.isFolder) return !hiddenIds.contains(node.id)
        val elem = elements.firstOrNull { it.id == node.id } ?: return !hiddenIds.contains(node.id)
        return isElementVisible(elem)
    }

    fun setNodeVisible(node: PlanLayerTree.TreeNode, visible: Boolean) {
        if (visible) hiddenIds.remove(node.id) else hiddenIds.add(node.id)
        invalidate()
    }

    fun resetViewTransform() {
        userMatrix.reset()
        invalidate()
    }

    fun zoomIn() {
        applyScaleAt(width / 2f, height / 2f, 1.25f)
    }

    fun zoomOut() {
        applyScaleAt(width / 2f, height / 2f, 1f / 1.25f)
    }

    fun fitToView() = resetViewTransform()

    private fun applyScaleAt(focusX: Float, focusY: Float, scaleFactor: Float) {
        userMatrix.postScale(scaleFactor, scaleFactor, focusX, focusY)
        clampUserScale(focusX, focusY)
        invalidate()
    }

    private fun clampUserScale(pivotX: Float, pivotY: Float) {
        val values = FloatArray(9)
        userMatrix.getValues(values)
        var scale = values[Matrix.MSCALE_X]
        if (scale.isNaN() || scale <= 0f) {
            userMatrix.reset()
            return
        }
        when {
            scale < 0.35f -> {
                val fix = 0.35f / scale
                userMatrix.postScale(fix, fix, pivotX, pivotY)
            }
            scale > 8f -> {
                val fix = 8f / scale
                userMatrix.postScale(fix, fix, pivotX, pivotY)
            }
        }
    }

    private fun updateBaseMatrix() {
        val bmp = baseBitmap ?: return
        if (width <= 0 || height <= 0) return
        val fit = min(width.toFloat() / bmp.width, height.toFloat() / bmp.height)
        val dw = bmp.width * fit
        val dh = bmp.height * fit
        val ox = (width - dw) / 2f
        val oy = (height - dh) / 2f
        baseMatrix.reset()
        baseMatrix.postScale(fit, fit)
        baseMatrix.postTranslate(ox, oy)
        baseMatrixValid = true
    }

    private fun composeDrawMatrix() {
        drawMatrix.set(baseMatrix)
        drawMatrix.preConcat(userMatrix)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateBaseMatrix()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        if (falNezetMode) {
            drawFalNezet(canvas)
            return
        }
        val bmp = baseBitmap ?: return
        if (!baseMatrixValid) updateBaseMatrix()

        composeDrawMatrix()

        canvas.save()
        canvas.concat(drawMatrix)
        canvas.drawBitmap(bmp, 0f, 0f, null)

        val values = FloatArray(9)
        userMatrix.getValues(values)
        val userScale = values[Matrix.MSCALE_X].coerceAtLeast(0.35f)

        val refW = coordRefWidth.coerceAtLeast(1f)
        val refH = coordRefHeight.coerceAtLeast(1f)
        // Desktop: BasicStroke(3) → 3 képpont. Csak a user-zoomot kompenzáljuk,
        // a base scale (fit) természetesen vékonyítja, hasonlóan a desktop nézethez.
        linePaint.strokeWidth = max(1.5f, 3f / userScale)

        val drawables = elements.filter {
            PlanElementVisibility.isDrawable(it.tipus) &&
                isElementVisible(it) &&
                !isElementHiddenByToolGroup(it) &&
                !shouldHideElementLine(it)
        }
        val iconsLast = drawables.sortedBy { if (it.tipus == 4) 1 else 0 }
        for (e in iconsLast) {
            drawElement(canvas, e, refW, refH, userScale)
        }
        if (syncMarkers.isNotEmpty()) {
            drawSyncMarkers(canvas, refW, refH, userScale)
        }
        if (!hideFaliSzerelesLines) {
            drawFaliSzerelésWallLabels(canvas, refW, refH, userScale)
        }
        canvas.restore()
    }

    private fun drawFalNezet(canvas: Canvas) {
        val lay = FalNezetPlanLayout.compute(width, height, falHosszCm, falMarany, falMagassagCm)
        falLayout = lay
        canvas.save()
        canvas.concat(userMatrix)

        canvas.drawRect(
            lay.belsoBal.toFloat(),
            lay.belsoFelso.toFloat(),
            (lay.belsoBal + lay.belsoSzelesseg).toFloat(),
            lay.belsoPadloY.toFloat(),
            falWallFill
        )
        if (!hideFaliSzerelesLines) {
            canvas.drawRect(
                lay.belsoBal.toFloat(),
                lay.belsoFelso.toFloat(),
                (lay.belsoBal + lay.belsoSzelesseg).toFloat(),
                lay.belsoPadloY.toFloat(),
                falWallBorder
            )
            linePaint.strokeWidth = 3f
            linePaint.color = Color.rgb(80, 80, 90)
            canvas.drawLine(
                lay.belsoBal.toFloat(),
                lay.belsoPadloY.toFloat(),
                (lay.belsoBal + lay.belsoSzelesseg).toFloat(),
                lay.belsoPadloY.toFloat(),
                linePaint
            )
        }

        val drawables = elements.filter {
            PlanElementVisibility.isDrawable(it.tipus) &&
                isElementVisible(it) &&
                !isElementHiddenByToolGroup(it) &&
                !shouldHideElementLine(it)
        }
        val iconsLast = drawables.sortedBy { if (it.tipus == 4) 1 else 0 }
        for (e in iconsLast) {
            drawFalElement(canvas, e, lay)
        }
        if (!hideFaliSzerelesLines) {
            drawFalNezetCadMeretek(canvas, lay)
        }
        if (!hideFaliSzerelesLines) {
            drawFalNezetCornerLabels(canvas, lay)
        }
        canvas.restore()
    }

    /** Desktop TervRajz falnézet: J0 / 0 sarok + BAL/JOBB a fal alsó sarkainál. */
    private fun drawFalNezetCornerLabels(canvas: Canvas, lay: FalNezetPlanLayout.Layout) {
        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            color = Color.rgb(192, 57, 43)
        }
        val jobbX = (lay.belsoBal + lay.belsoSzelesseg).toFloat()
        canvas.drawText("J0", jobbX - 28f, lay.belsoPadloY + 28f, cornerPaint)
        canvas.drawText("0", jobbX - 16f, lay.belsoFelso + 18f, cornerPaint)
        cornerPaint.textSize = 20f
        cornerPaint.isFakeBoldText = true
        canvas.drawText(
            PlanWallRules.FAL_NEZET_BAL_CIMKE,
            lay.belsoBal + 4f,
            lay.belsoPadloY - 6f,
            cornerPaint
        )
        canvas.drawText(
            PlanWallRules.FAL_NEZET_JOBB_CIMKE,
            jobbX - 36f,
            lay.belsoPadloY - 6f,
            cornerPaint
        )
    }

    private fun drawSyncMarkers(canvas: Canvas, refW: Float, refH: Float, userScale: Float) {
        val bmp = baseBitmap ?: return
        for (m in syncMarkers) {
            if (hiddenIds.contains(m.falElemId)) continue
            if (hiddenIds.contains(PlanLayerTree.syncMarkerNodeId(m))) continue
            if (isMarkerHiddenByToolGroup(m)) continue
            val px = PlanCoordMapper.toBitmapX(m.x, refW, bmp.width)
            val py = PlanCoordMapper.toBitmapY(m.y, refH, bmp.height)
            if (m.elemTipus == 4 || syncMarkerHasIconPayload(m)) {
                val ew = defaultIconSize.toFloat()
                // Méret a rajz koordinátáiban (mint a falvonalak): a userMatrix együtt skálázza – ne kompenzáljuk külön.
                val iw = (ew * bmp.width / refW).coerceAtLeast(8f)
                val ih = (ew * bmp.height / refH).coerceAtLeast(8f)
                val stub = PlanElement(
                    id = -(m.falNezetElemId.takeIf { it > 0 } ?: m.falElemId),
                    tipus = 4,
                    nev = m.label,
                    tipusNev = m.iconIkon.orEmpty(),
                    ertek = m.iconIkon.orEmpty(),
                    iconIkon = m.iconIkon,
                    iconUrl = m.iconUrl,
                    iconPngBase64 = m.iconPngBase64,
                    x1 = 0, y1 = 0, x2 = defaultIconSize, y2 = defaultIconSize,
                    mappa = 0, belmagassag = 0.0, szin = "52,152,219", megjelenit = true
                )
                drawIconElement(
                    canvas, stub,
                    px - iw / 2f, py - ih / 2f, iw, ih,
                    PlanIconLoader.parseColorRgb(stub.szin)
                )
                if (m.label.isNotBlank()) {
                    syncMarkerLabel.textSize = max(9f, 11f / userScale)
                    canvas.drawText(m.label, px + iw / 2f + 4f, py - 2f, syncMarkerLabel)
                }
            } else {
                val r = max(5f, 5f / userScale)
                canvas.drawLine(px, py - 14f, px, py + 14f, syncMarkerLine)
                canvas.drawCircle(px, py, r, syncMarkerFill)
                canvas.drawCircle(px, py, r, syncMarkerStroke)
                if (m.label.isNotBlank()) {
                    syncMarkerLabel.textSize = max(9f, 11f / userScale)
                    canvas.drawText(m.label, px + r + 4f, py - r - 2f, syncMarkerLabel)
                }
            }
        }
    }

    private fun drawFaliSzerelésWallLabels(canvas: Canvas, refW: Float, refH: Float, userScale: Float) {
        if (falNezetMode) return
        val bmp = baseBitmap ?: return
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = max(10f, 12f / userScale)
            color = Color.rgb(192, 57, 43)
            isFakeBoldText = true
        }
        val offset = max(18f, 24f / userScale)
        for (e in elements) {
            if (!PlanWallRules.isWallLine(e) || !isElementVisible(e)) continue
            val meta = if (e.ertek.startsWith(PlanWallRules.FAL_META_PREFIX, ignoreCase = true)) {
                PlanWallRules.parseFalMeta(e.ertek)
            } else {
                PlanWallRules.FalOldalMeta()
            }
            val x1 = PlanCoordMapper.toBitmapX(e.x1.toFloat(), refW, bmp.width)
            val y1 = PlanCoordMapper.toBitmapY(e.y1.toFloat(), refH, bmp.height)
            val x2 = PlanCoordMapper.toBitmapX(e.x2.toFloat(), refW, bmp.width)
            val y2 = PlanCoordMapper.toBitmapY(e.y2.toFloat(), refH, bmp.height)
            val (balPos, jobbPos) = PlanWallRules.wallFacingEndpointLabels(x1, y1, x2, y2, offset)
            canvas.drawText(
                PlanWallRules.facingStartLetter(meta),
                balPos.first - 4f, balPos.second + 4f, labelPaint
            )
            canvas.drawText(
                PlanWallRules.facingEndLetter(meta),
                jobbPos.first - 4f, jobbPos.second + 4f, labelPaint
            )
        }
    }

    private fun drawFalNezetCadMeretek(canvas: Canvas, lay: FalNezetPlanLayout.Layout) {
        if (falMarany <= 0 || falHosszCm <= 0 || falMagassagCm <= 0) return
        val syncTipus = setOf(1, 2, 4, 5, 6)
        for (e in elements) {
            if (!isElementVisible(e) || e.tipus !in syncTipus) continue
            when (e.tipus) {
                1, 2 -> drawFalVonalMeret(canvas, e, lay)
                4 -> {
                    val ew = if (e.x2 > 0) e.x2.toFloat() else defaultIconSize.toFloat()
                    val eh = if (e.y2 > 0) e.y2.toFloat() else defaultIconSize.toFloat()
                    drawFalCadMeret(canvas, e.x1.toFloat(), e.y1.toFloat(), ew, eh, lay)
                }
                5, 6 -> {
                    val ew = maxOf(18f, if (e.x2 > 0) e.x2.toFloat() else 18f)
                    val eh = maxOf(18f, if (e.y2 > 0) e.y2.toFloat() else 18f)
                    drawFalCadMeret(canvas, e.x1.toFloat(), e.y1.toFloat(), ew, eh, lay)
                }
            }
        }
    }

    private fun drawFalVonalMeret(canvas: Canvas, e: PlanElement, lay: FalNezetPlanLayout.Layout) {
        val hosszCm = FalMeretSzamitas.vonalHosszCm(e, falMarany)
        val x1 = FalNezetPlanLayout.logXToScreen(e.x1.toFloat(), lay)
        val y1 = FalNezetPlanLayout.logYPadloToScreen(e.y1.toFloat(), lay)
        val x2 = FalNezetPlanLayout.logXToScreen(e.x2.toFloat(), lay)
        val y2 = FalNezetPlanLayout.logYPadloToScreen(e.y2.toFloat(), lay)
        canvas.drawText("${hosszCm.roundToInt()} cm", (x1 + x2) / 2f + 8f, (y1 + y2) / 2f - 6f, cadVonalMeretPaint)
    }

    private fun drawFalCadMeret(
        canvas: Canvas,
        xLog: Float,
        yPadlo: Float,
        w: Float,
        h: Float,
        lay: FalNezetPlanLayout.Layout
    ) {
        val cxLog = xLog + w / 2f
        val cyPadloLog = yPadlo + h / 2f
        val meret = FalMeretSzamitas.szamolKozep(
            cxLog.toDouble(), cyPadloLog.toDouble(),
            falHosszCm, falMagassagCm, falMarany
        )
        if (meret.meretFelirat.isBlank()) return
        val cx = FalNezetPlanLayout.logXToScreen(cxLog, lay)
        val cy = FalNezetPlanLayout.logYPadloToScreen(cyPadloLog, lay)
        val balX = lay.belsoBal.toFloat()
        val jobbX = balX + lay.belsoSzelesseg
        val padloY = lay.belsoPadloY.toFloat()
        val peremX = if (meret.pozicioOldal == FalMeretSzamitas.OLDAL_JOBB) jobbX else balX
        var dimY = cy + 14f
        if (dimY > padloY - 20f) dimY = cy - 22f
        canvas.drawLine(peremX, dimY, cx, dimY, cadDimPaint)
        canvas.drawLine(cx, dimY, cx, cy, cadDimPaint)
        canvas.drawLine(peremX, dimY - 4f, peremX, dimY + 4f, cadSolidPaint)
        canvas.drawLine(cx, dimY - 4f, cx, dimY + 4f, cadSolidPaint)
        val hSzoveg = "${meret.pozicioPeremCm.roundToInt()} cm"
        val hTx = min(peremX, cx) + abs(cx - peremX) / 2f - 28f
        canvas.drawText(hSzoveg, hTx, dimY - 5f, cadLabelPaint)
        var dimX = cx - 28f
        if (dimX < balX + 20f) dimX = cx + 20f
        canvas.drawLine(dimX, padloY, dimX, cy, cadDimPaint)
        canvas.drawLine(dimX - 4f, padloY, dimX + 4f, padloY, cadSolidPaint)
        canvas.drawLine(dimX - 4f, cy, dimX + 4f, cy, cadSolidPaint)
        val vSzoveg = "${meret.magassagPadloCm.roundToInt()} cm"
        canvas.drawText(vSzoveg, dimX + 6f, (padloY + cy) / 2f + 4f, cadLabelPaint)
        canvas.drawText(meret.meretFelirat, cx + 8f, cy - 6f, cadMeretPaint)
    }

    private fun drawFalElement(canvas: Canvas, e: PlanElement, lay: FalNezetPlanLayout.Layout) {
        val color = PlanIconLoader.parseColorRgb(e.szin)
        linePaint.color = color
        fillPaint.color = color
        textPaint.color = color
        val o = lay.oszto

        when (e.tipus) {
            4 -> {
                val ew = if (e.x2 > 0) e.x2 else defaultIconSize
                val eh = if (e.y2 > 0) e.y2 else defaultIconSize
                val xScr = FalNezetPlanLayout.logXToScreen(e.x1.toFloat(), lay)
                val yScr = FalNezetPlanLayout.logYPadloToScreenTop(e.y1.toFloat(), eh.toFloat(), lay)
                drawIconElement(canvas, e, xScr, yScr, (ew * o).coerceAtLeast(12f), (eh * o).coerceAtLeast(12f), color)
            }
            1, 2, 30 -> {
                val x1 = FalNezetPlanLayout.logXToScreen(e.x1.toFloat(), lay)
                val y1 = FalNezetPlanLayout.logYPadloToScreen(e.y1.toFloat(), lay)
                val x2 = FalNezetPlanLayout.logXToScreen(e.x2.toFloat(), lay)
                val y2 = FalNezetPlanLayout.logYPadloToScreen(e.y2.toFloat(), lay)
                canvas.drawLine(x1, y1, x2, y2, linePaint)
            }
            3, 31 -> {
                val x1 = FalNezetPlanLayout.logXToScreen(min(e.x1, e.x2).toFloat(), lay)
                val x2 = FalNezetPlanLayout.logXToScreen(max(e.x1, e.x2).toFloat(), lay)
                val yTop = FalNezetPlanLayout.logYPadloToScreen(max(e.y1, e.y2).toFloat(), lay)
                val yBot = FalNezetPlanLayout.logYPadloToScreen(min(e.y1, e.y2).toFloat(), lay)
                canvas.drawRect(x1, yTop, x2, yBot, fillPaint)
            }
            5, 6 -> {
                val xScr = FalNezetPlanLayout.logXToScreen(e.x1.toFloat(), lay)
                val yScr = FalNezetPlanLayout.logYPadloToScreenTop(e.y1.toFloat(), 18f, lay)
                val rw = maxOf(18f * o, 12f)
                val rh = maxOf(18f * o, 12f)
                canvas.drawOval(xScr, yScr, xScr + rw, yScr + rh, fillPaint.apply { style = Paint.Style.FILL })
                canvas.drawOval(xScr, yScr, xScr + rw, yScr + rh, linePaint.apply { style = Paint.Style.STROKE })
            }
            else -> {
                val x1 = FalNezetPlanLayout.logXToScreen(e.x1.toFloat(), lay)
                val y1 = FalNezetPlanLayout.logYPadloToScreen(e.y1.toFloat(), lay)
                val x2 = FalNezetPlanLayout.logXToScreen(e.x2.toFloat(), lay)
                val y2 = FalNezetPlanLayout.logYPadloToScreen(e.y2.toFloat(), lay)
                if (hypot((x1 - x2).toDouble(), (y1 - y2).toDouble()) < 6.0) {
                    canvas.drawCircle(x1, y1, 8f, linePaint)
                } else {
                    canvas.drawLine(x1, y1, x2, y2, linePaint)
                }
            }
        }
    }

    private fun shouldHideElementLine(e: PlanElement): Boolean {
        if (!hideFaliSzerelesLines) return false
        return if (falNezetMode) {
            e.tipus != 4
        } else {
            PlanWallRules.isFaliSzerelésWall(e) ||
                (e.tipus in PlanWallRules.WALL_LINE_TIPUSOK && syncMarkers.any { it.falElemId == e.id })
        }
    }

    private fun isElementHiddenByToolGroup(e: PlanElement): Boolean {
        if (e.tipus != 4) return false
        val key = toolKeyForElement(e) ?: return false
        return hiddenToolGroupKeys.contains(key)
    }

    private fun isMarkerHiddenByToolGroup(marker: PlanSyncMarker): Boolean {
        val key = toolKeyForMarker(marker) ?: return false
        return hiddenToolGroupKeys.contains(key)
    }

    private fun collectToolGroups(elems: List<PlanElement>, markers: List<PlanSyncMarker>): List<ToolGroup> {
        val counts = LinkedHashMap<String, Int>()
        val labels = LinkedHashMap<String, String>()
        for (e in elems) {
            if (e.tipus != 4) continue
            val key = toolKeyForElement(e) ?: continue
            val label = toolLabelForElement(e)
            counts[key] = (counts[key] ?: 0) + 1
            if ((labels[key].isNullOrBlank()) || labels[key] == key) labels[key] = label
        }
        for (m in markers) {
            val key = toolKeyForMarker(m) ?: continue
            val label = toolLabelForMarker(m)
            counts[key] = (counts[key] ?: 0) + 1
            if ((labels[key].isNullOrBlank()) || labels[key] == key) labels[key] = label
        }
        return counts.entries
            .map { ToolGroup(it.key, labels[it.key] ?: it.key, it.value) }
            .sortedBy { it.label.lowercase() }
    }

    private fun toolKeyForElement(e: PlanElement): String? {
        val raw = firstNonBlank(e.iconIkon, e.ertek, e.tipusNev, e.nev) ?: return null
        return normalizeToolKey(raw)
    }

    private fun toolLabelForElement(e: PlanElement): String {
        val key = normalizeToolKey(firstNonBlank(e.iconIkon, e.ertek).orEmpty()).orEmpty()
        val name = firstNonBlank(e.nev, e.tipusNev).orEmpty()
        return when {
            key.isNotBlank() && name.isNotBlank() && !name.equals(key, ignoreCase = true) -> "$key $name"
            key.isNotBlank() -> key
            name.isNotBlank() -> name
            else -> "Ismeretlen eszköz"
        }
    }

    private fun toolKeyForMarker(marker: PlanSyncMarker): String? {
        if (!(marker.elemTipus == 4 || syncMarkerHasIconPayload(marker))) return null
        val raw = firstNonBlank(marker.iconIkon, marker.elemName, marker.label) ?: return null
        return normalizeToolKey(raw)
    }

    private fun toolLabelForMarker(marker: PlanSyncMarker): String {
        val key = normalizeToolKey(marker.iconIkon.orEmpty()).orEmpty()
        val name = firstNonBlank(marker.elemName, marker.label).orEmpty()
        return when {
            key.isNotBlank() && name.isNotBlank() && !name.equals(key, ignoreCase = true) -> "$key $name"
            key.isNotBlank() -> key
            name.isNotBlank() -> name
            else -> "Falnézet eszköz"
        }
    }

    private fun drawElement(canvas: Canvas, e: PlanElement, refW: Float, refH: Float, userScale: Float) {
        val color = PlanIconLoader.parseColorRgb(e.szin)
        linePaint.color = color
        fillPaint.color = color
        textPaint.color = color

        val bmp = baseBitmap ?: return
        val x1 = PlanCoordMapper.toBitmapX(e.x1.toFloat(), refW, bmp.width)
        val y1 = PlanCoordMapper.toBitmapY(e.y1.toFloat(), refH, bmp.height)
        val sx = bmp.width / refW
        val sy = bmp.height / refH

        when (e.tipus) {
            30 -> {
                if (PlanWallRules.isSegédvonal(e)) {
                    val x2 = PlanCoordMapper.toBitmapX(e.x2.toFloat(), refW, bmp.width)
                    val y2 = PlanCoordMapper.toBitmapY(e.y2.toFloat(), refH, bmp.height)
                    linePaint.pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
                    linePaint.color = Color.rgb(120, 130, 150)
                    linePaint.strokeWidth = max(1.5f, 2f / userScale)
                    canvas.drawLine(x1, y1, x2, y2, linePaint)
                    linePaint.pathEffect = null
                    return
                }
            }
            1, 2, 30 -> {
                val x2 = PlanCoordMapper.toBitmapX(e.x2.toFloat(), refW, bmp.width)
                val y2 = PlanCoordMapper.toBitmapY(e.y2.toFloat(), refH, bmp.height)
                canvas.drawLine(x1, y1, x2, y2, linePaint)
            }
            3, 31 -> {
                val x2 = PlanCoordMapper.toBitmapX(e.x2.toFloat(), refW, bmp.width)
                val y2 = PlanCoordMapper.toBitmapY(e.y2.toFloat(), refH, bmp.height)
                canvas.drawRect(
                    min(x1, x2), min(y1, y2), max(x1, x2), max(y1, y2), fillPaint
                )
            }
            32 -> {
                val x2 = PlanCoordMapper.toBitmapX(e.x2.toFloat(), refW, bmp.width)
                val y2 = PlanCoordMapper.toBitmapY(e.y2.toFloat(), refH, bmp.height)
                val rx = min(x1, x2)
                val ry = min(y1, y2)
                val rw = kotlin.math.abs(x2 - x1)
                val rh = kotlin.math.abs(y2 - y1)
                canvas.drawOval(RectF(rx, ry, rx + rw, ry + rh), fillPaint)
            }
            4 -> {
                val ew = PlanIconLoader.iconSizeW(e, defaultIconSize)
                val eh = PlanIconLoader.iconSizeH(e, defaultIconSize)
                // Ikon pozíció = x1,y1 sarok; méret logikai px → bitmap px, zoommal együtt skálázódik (desktop Oszto).
                val iw = (ew * sx).coerceAtLeast(4f)
                val ih = (eh * sy).coerceAtLeast(4f)
                drawIconElement(canvas, e, x1, y1, iw, ih, color)
            }
            5, 6 -> {
                val ew = if (e.x2 > 0) e.x2 * sx else 18f
                val eh = if (e.y2 > 0) e.y2 * sy else 18f
                val rw = maxOf(ew, 12f)
                val rh = maxOf(eh, 12f)
                canvas.drawOval(x1, y1, x1 + rw, y1 + rh, fillPaint.apply { style = Paint.Style.FILL })
                linePaint.style = Paint.Style.STROKE
                canvas.drawOval(x1, y1, x1 + rw, y1 + rh, linePaint)
                val label = e.nev.ifBlank { e.tipusNev }
                if (label.isNotBlank()) {
                    canvas.drawText(label, x1 + rw + 6f, y1 + rh / 2f, textPaint)
                }
            }
            33 -> {
                val label = e.nev.ifBlank { e.tipusNev }
                if (label.isNotBlank()) {
                    canvas.drawText(label, x1, y1, textPaint)
                }
            }
            else -> {
                val x2 = e.x2 * sx
                val y2 = e.y2 * sy
                if (kotlin.math.abs(x1 - x2) < 4f && kotlin.math.abs(y1 - y2) < 4f) {
                    canvas.drawCircle(x1, y1, 8f, linePaint)
                } else {
                    canvas.drawLine(x1, y1, x2, y2, linePaint)
                }
            }
        }
    }

    private fun drawIconElement(
        canvas: Canvas,
        e: PlanElement,
        x1: Float,
        y1: Float,
        width: Float,
        height: Float,
        color: Int
    ) {
        val iw = width.toInt()
        val ih = height.toInt()
        var bitmap: Bitmap? = null
        bitmap = PlanIconLoader.loadIconForElement(
            context, e, color, iw, ih, planApiClient, iconAuthToken
        )
        if (bitmap != null) {
            canvas.drawBitmap(bitmap, x1, y1, iconPaint)
            return
        }
        placeholderFill.color = color
        canvas.drawRoundRect(x1, y1, x1 + width, y1 + height, 6f, 6f, placeholderFill)
        linePaint.style = Paint.Style.STROKE
        canvas.drawRoundRect(x1, y1, x1 + width, y1 + height, 6f, 6f, linePaint)
        linePaint.style = Paint.Style.STROKE
        val label = e.nev.ifBlank { PlanIconLoader.iconRef(e).orEmpty() }
        if (label.isNotBlank()) {
            textPaint.textSize = min(width / 3f, 22f).coerceAtLeast(10f)
            canvas.drawText(
                label.take(8),
                x1 + 4f,
                y1 + height / 2f + textPaint.textSize / 3f,
                textPaint
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(event)
        scaleDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                touchDownX = event.x
                touchDownY = event.y
                lastTouchX = event.x
                lastTouchY = event.y
                panning = false
                if (editorMode != PlanEditorMode.VIEW && !scaleDetector.isInProgress) {
                    handleEditorDown(event.x, event.y)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> panning = false
            MotionEvent.ACTION_MOVE -> {
                if (editorMode != PlanEditorMode.VIEW) {
                    return true
                }
                if (!panning && !scaleDetector.isInProgress && event.pointerCount == 1) {
                    val dist = hypot(event.x - touchDownX, event.y - touchDownY)
                    if (dist > touchSlop) {
                        panning = true
                        lastTouchX = event.x
                        lastTouchY = event.y
                    }
                }
                if (panning && !scaleDetector.isInProgress && event.pointerCount == 1) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    userMatrix.postTranslate(dx, dy)
                    lastTouchX = event.x
                    lastTouchY = event.y
                    invalidate()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                panning = false
                val upIndex = event.actionIndex
                val activeIndex = if (upIndex == 0) 1 else 0
                if (event.pointerCount > 1 && activeIndex < event.pointerCount) {
                    lastTouchX = event.getX(activeIndex)
                    lastTouchY = event.getY(activeIndex)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (editorMode != PlanEditorMode.VIEW) {
                    handleEditorUp(event.x, event.y)
                }
                panning = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            panning = false
            scalePivotX = detector.focusX
            scalePivotY = detector.focusY
            parent?.requestDisallowInterceptTouchEvent(true)
            return true
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scalePivotX = detector.focusX
            scalePivotY = detector.focusY
            userMatrix.postScale(
                detector.scaleFactor,
                detector.scaleFactor,
                scalePivotX,
                scalePivotY
            )
            clampUserScale(scalePivotX, scalePivotY)
            invalidate()
            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            clampUserScale(scalePivotX, scalePivotY)
            invalidate()
        }
    }

    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onLongPress(e: MotionEvent) {
            if (!falNezetMode) {
                onWallLongPress?.invoke(e.x, e.y)
            }
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (!falNezetMode && findWallAt(e.x, e.y) != null) {
                onWallLongPress?.invoke(e.x, e.y)
                return true
            }
            resetViewTransform()
            invalidate()
            return true
        }
    }

    private fun handleEditorDown(viewX: Float, viewY: Float) {
        val logical = viewToLogical(viewX, viewY) ?: return
        when (editorMode) {
            PlanEditorMode.MOVE_ELEMENT -> {
                val hit = findElementAt(viewX, viewY)
                if (hit != null && hit.id > 0) {
                    movingElementId = hit.id
                    moveLastLogical = logical
                }
            }
            PlanEditorMode.DRAW_FALI_SZERELES, PlanEditorMode.DRAW_SEGEDVONAL,
            PlanEditorMode.PLACE_ICON, PlanEditorMode.PLACE_FAL_POSITION -> {
                drawStartLogical = logical
            }
            else -> Unit
        }
    }

    private fun handleEditorUp(viewX: Float, viewY: Float) {
        val end = viewToLogical(viewX, viewY) ?: return
        when (editorMode) {
            PlanEditorMode.MOVE_ELEMENT -> {
                if (movingElementId > 0 && moveLastLogical != null) {
                    val dx = end.first - moveLastLogical!!.first
                    val dy = end.second - moveLastLogical!!.second
                    val el = elements.firstOrNull { it.id == movingElementId }
                    if (el != null && (kotlin.math.abs(dx) > 0.5f || kotlin.math.abs(dy) > 0.5f)) {
                        val newX1 = el.x1 + dx.roundToInt()
                        val newY1 = el.y1 + dy.roundToInt()
                        val payload = org.json.JSONObject()
                            .put("x1", newX1)
                            .put("y1", newY1)
                        if (usesSizeFields(el.tipus)) {
                            payload
                                .put("x2", el.x2)
                                .put("y2", el.y2)
                        } else {
                            payload
                                .put("x2", el.x2 + dx.roundToInt())
                                .put("y2", el.y2 + dy.roundToInt())
                        }
                        onRequestUpdateElement?.invoke(movingElementId, payload)
                    }
                }
                movingElementId = -1
                moveLastLogical = null
            }
            PlanEditorMode.DRAW_FALI_SZERELES -> {
                val start = drawStartLogical ?: return
                val payload = org.json.JSONObject()
                    .put("tipus", 2)
                    .put("nev", selectedTool?.name ?: "fali szerelés")
                    .put("ertek", PlanWallRules.formatFalMeta(PlanWallRules.FalOldalMeta()))
                    .put("x1", start.first.roundToInt())
                    .put("y1", start.second.roundToInt())
                    .put("x2", end.first.roundToInt())
                    .put("y2", end.second.roundToInt())
                    .put("mappa", 0)
                onRequestCreateElement?.invoke(payload)
                drawStartLogical = null
            }
            PlanEditorMode.DRAW_SEGEDVONAL -> {
                val start = drawStartLogical ?: return
                val payload = org.json.JSONObject()
                    .put("tipus", 30)
                    .put("nev", "segédvonal")
                    .put("ertek", PlanWallRules.SEGEDVONAL_ERTEK)
                    .put("x1", start.first.roundToInt())
                    .put("y1", start.second.roundToInt())
                    .put("x2", end.first.roundToInt())
                    .put("y2", end.second.roundToInt())
                    .put("mappa", 0)
                    .put("szin", "100,100,110")
                onRequestCreateElement?.invoke(payload)
                drawStartLogical = null
            }
            PlanEditorMode.PLACE_ICON -> {
                val tool = selectedTool ?: return
                if (falNezetMode) {
                    placeFalIconAt(tool, end.first, end.second)
                } else {
                    val guides = elements.filter { PlanWallRules.isSegédvonal(it) }
                    val snapDist = max(24f, 32f / (coordRefWidth / (baseBitmap?.width ?: 1)))
                    val snapped = PlanWallRules.snapToGuideLine(guides, end.first, end.second, snapDist)
                    val place = snapped ?: end
                    val payload = org.json.JSONObject()
                        .put("tipus", 4)
                        .put("nev", tool.name)
                        .put("ertek", tool.iconKey.ifBlank { tool.name })
                        .put("x1", (place.first - defaultIconSize / 2f).roundToInt())
                        .put("y1", (place.second - defaultIconSize / 2f).roundToInt())
                        .put("x2", defaultIconSize)
                        .put("y2", defaultIconSize)
                        .put("mappa", 0)
                    onRequestCreateElement?.invoke(payload)
                }
                drawStartLogical = null
            }
            PlanEditorMode.PLACE_FAL_POSITION -> {
                val tool = selectedTool ?: return
                placeFalIconAt(tool, end.first, end.second)
                drawStartLogical = null
            }
            else -> Unit
        }
    }

    /** Falnézet: ikon lerakása logikai koordinátán (padlótól mért Y). */
    fun placeFalIconAt(tool: SelectedPlanTool, logX: Float, logYPadlo: Float) {
        val iw = defaultIconSize
        val ih = defaultIconSize
        val x1 = (logX - iw / 2f).roundToInt().coerceAtLeast(0)
        val y1 = (logYPadlo - ih / 2f).roundToInt().coerceAtLeast(0)
        val payload = org.json.JSONObject()
            .put("tipus", 4)
            .put("nev", tool.name)
            .put("ertek", tool.iconKey.ifBlank { tool.name })
            .put("x1", x1)
            .put("y1", y1)
            .put("x2", iw)
            .put("y2", ih)
            .put("mappa", 0)
        onRequestCreateElement?.invoke(payload)
    }

    /** Falnézet: BAL/JOBB perem + padló cm alapján lerakás (desktop magassagpanel). */
    fun placeFalIconByPosition(
        tool: SelectedPlanTool,
        pozicioOldal: String,
        pozicioPeremCm: Double,
        magassagPadloCm: Double
    ) {
        val (x1, y1) = FalMeretSzamitas.logCoordsFromPosition(
            pozicioOldal, pozicioPeremCm, magassagPadloCm,
            falHosszCm, falMagassagCm, falMarany,
            defaultIconSize, defaultIconSize
        )
        val payload = org.json.JSONObject()
            .put("tipus", 4)
            .put("nev", tool.name)
            .put("ertek", tool.iconKey.ifBlank { tool.name })
            .put("x1", x1)
            .put("y1", y1)
            .put("x2", defaultIconSize)
            .put("y2", defaultIconSize)
            .put("mappa", 0)
        onRequestCreateElement?.invoke(payload)
    }

    companion object {
        private val WALL_TIPUSOK = setOf(1, 2)

        private fun syncMarkerHasIconPayload(marker: PlanSyncMarker): Boolean =
            !marker.iconIkon.isNullOrBlank() ||
                !marker.iconUrl.isNullOrBlank() ||
                !marker.iconPngBase64.isNullOrBlank()

        private fun usesSizeFields(tipus: Int): Boolean =
            tipus == 4 || tipus == 5 || tipus == 6

        private fun firstNonBlank(vararg values: String?): String? =
            values.firstOrNull { !it.isNullOrBlank() }?.trim()

        private fun normalizeToolKey(raw: String): String {
            val cleaned = raw.trim()
                .removePrefix("[Feltöltött]")
                .trim()
                .replace(Regex("\\.(png|jpg|jpeg|gif)$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("[\\\\/]"), "_")
                .replace(Regex("\\s+"), " ")
            return cleaned.lowercase().trim()
        }
    }
}
