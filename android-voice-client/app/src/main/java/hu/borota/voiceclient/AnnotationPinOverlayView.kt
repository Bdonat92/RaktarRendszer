package hu.borota.voiceclient

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class AnnotationPinOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Pin(val nx: Double, val ny: Double, val label: String)

    var pins: List<Pin> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    var pending: Pair<Double, Double>? = null
        set(value) {
            field = value
            invalidate()
        }

    private val pendingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E88E5")
        style = Paint.Style.FILL
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E53935")
        style = Paint.Style.FILL
    }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        for (p in pins) {
            val cx = (p.nx * w).toFloat().coerceIn(0f, w)
            val cy = (p.ny * h).toFloat().coerceIn(0f, h)
            canvas.drawCircle(cx, cy, 14f, paint)
            canvas.drawCircle(cx, cy, 14f, ring)
        }
        pending?.let { (nx, ny) ->
            val cx = (nx * w).toFloat().coerceIn(0f, w)
            val cy = (ny * h).toFloat().coerceIn(0f, h)
            canvas.drawCircle(cx, cy, 16f, pendingPaint)
            canvas.drawCircle(cx, cy, 16f, ring)
        }
    }
}
