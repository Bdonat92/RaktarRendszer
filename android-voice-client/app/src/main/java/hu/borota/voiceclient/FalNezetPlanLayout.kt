package hu.borota.voiceclient

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Falnézet rajz koordináták (desktop FalNezetKoordinata port).
 * X balról, Y padlótól felfelé; jobb alsó sarok = (falHossz, 0).
 */
object FalNezetPlanLayout {

    data class Layout(
        val oszto: Float,
        val belsoBal: Int,
        val belsoFelso: Int,
        val belsoPadloY: Int,
        val belsoSzelesseg: Int,
        val belsoMagassag: Int,
        val vaszonLogW: Int,
        val vaszonLogH: Int
    )

    fun vaszonLogW(falHosszCm: Double, marany: Double): Int =
        if (falHosszCm <= 0 || marany <= 0) 1 else (falHosszCm / marany).roundToInt().coerceAtLeast(1)

    fun vaszonLogH(falMagassagCm: Double, marany: Double): Int =
        if (falMagassagCm <= 0 || marany <= 0) 1 else (falMagassagCm / marany).roundToInt().coerceAtLeast(1)

    fun compute(viewW: Int, viewH: Int, falHosszCm: Double, marany: Double, falMagassagCm: Double): Layout {
        val vlw = vaszonLogW(falHosszCm, marany)
        val vlh = vaszonLogH(falMagassagCm, marany)
        val cw = max(1, viewW)
        val ch = max(1, viewH)
        val cimSav = 8 + 22
        val availW = max(60, cw - 16)
        val availH = max(60, ch - cimSav - 8)
        val oW = availW / vlw.toFloat()
        val oH = availH / vlh.toFloat()
        val oszto = max(0.05f, min(oW, oH))
        val innerW = (vlw * oszto).roundToInt()
        val innerH = (vlh * oszto).roundToInt()
        val belsoBal = max(8, (cw - innerW) / 2)
        val belsoPadloY = ch - 8
        var belsoFelso = belsoPadloY - innerH
        val minFelso = cimSav
        if (belsoFelso < minFelso) {
            belsoFelso = minFelso
        }
        return Layout(oszto, belsoBal, belsoFelso, belsoPadloY, innerW, innerH, vlw, vlh)
    }

    fun logXToScreen(xLog: Float, lay: Layout): Float = lay.belsoBal + xLog * lay.oszto

    fun logYPadloToScreenTop(yPadlo: Float, elemH: Float, lay: Layout): Float =
        lay.belsoPadloY - (yPadlo + elemH) * lay.oszto

    fun logYPadloToScreen(yPadlo: Float, lay: Layout): Float =
        lay.belsoPadloY - yPadlo * lay.oszto

    /** Képernyő → logikai X (balról). */
    fun screenToLogX(screenX: Float, lay: Layout): Float =
        (screenX - lay.belsoBal) / lay.oszto.coerceAtLeast(0.05f)

    /** Képernyő Y (ikon alsó széle) → logikai Y padlótól. */
    fun screenBottomToLogYPadlo(screenBottom: Float, lay: Layout): Float =
        (lay.belsoPadloY - screenBottom) / lay.oszto.coerceAtLeast(0.05f)

    /** Képernyő pont → logikai (x, yPadlo) a fal vászon belsejében. */
    fun screenToLog(screenX: Float, screenY: Float, lay: Layout): Pair<Float, Float> =
        screenToLogX(screenX, lay) to screenBottomToLogYPadlo(screenY, lay)
}
