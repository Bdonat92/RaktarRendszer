package hu.borota.voiceclient

import kotlin.math.max
import kotlin.math.roundToInt

data class FalElemMeret(
    val pozicioOldal: String,
    val pozicioPeremCm: Double,
    val magassagPadloCm: Double,
    val meretFelirat: String
)

/** Falnézet CAD méretek – desktop {@code FalMeretSzamitas} port. */
object FalMeretSzamitas {
    const val OLDAL_BAL = "BAL"
    const val OLDAL_JOBB = "JOBB"

    fun szamolJobbAlsoSarok(
        xLog: Double,
        yPadloAlja: Double,
        elemW: Double,
        falHosszCm: Double,
        falMagassagCm: Double,
        marany: Double
    ): FalElemMeret {
        if (marany <= 0.0 || falHosszCm <= 0.0 || falMagassagCm <= 0.0) {
            return FalElemMeret(OLDAL_BAL, 0.0, 0.0, "")
        }
        val jobbXLog = xLog + max(0.0, elemW)
        val balCm = PlanCmMath.logicalToCm(xLog, marany)
        val jobbCm = max(0.0, falHosszCm - PlanCmMath.logicalToCm(jobbXLog, marany))
        val padloCm = max(0.0, PlanCmMath.logicalToCm(yPadloAlja, marany))
        val (oldal, peremCm) = if (balCm <= jobbCm) OLDAL_BAL to balCm else OLDAL_JOBB to jobbCm
        return FalElemMeret(oldal, peremCm, padloCm, formatMeretFelirat(oldal, peremCm, padloCm))
    }

    fun formatMeretFelirat(oldal: String, peremCm: Double, padloCm: Double): String {
        val v = if (oldal == OLDAL_JOBB) "J" else "B"
        return v + peremCm.roundToInt() + " · " + padloCm.roundToInt()
    }

    fun vonalHosszCm(e: PlanElement, marany: Double): Double =
        PlanCmMath.logicalLengthCm(
            e.x1.toDouble(), e.y1.toDouble(),
            e.x2.toDouble(), e.y2.toDouble(),
            marany
        )

    fun szamol(e: PlanElement, falHosszCm: Double, falMagassagCm: Double, marany: Double): FalElemMeret {
        if (marany <= 0.0 || falHosszCm <= 0.0 || falMagassagCm <= 0.0) {
            return FalElemMeret(OLDAL_BAL, 0.0, 0.0, "")
        }
        if (e.tipus == 4) {
            val ew = if (e.x2 > 0) e.x2.toDouble() else 25.0
            val eh = if (e.y2 > 0) e.y2.toDouble() else 25.0
            val cx = e.x1 + ew / 2.0
            val cy = e.y1 + eh / 2.0
            return szamolKozep(cx, cy, falHosszCm, falMagassagCm, marany)
        }
        val cx = (e.x1 + e.x2) / 2.0
        val cy = if (e.tipus == 4) {
            e.y1 + e.y2 / 2.0
        } else {
            (e.y1 + e.y2) / 2.0
        }
        return szamolKozep(cx, cy, falHosszCm, falMagassagCm, marany)
    }

    fun szamolKozep(
        cxLog: Double,
        cyPadlo: Double,
        falHosszCm: Double,
        falMagassagCm: Double,
        marany: Double
    ): FalElemMeret {
        if (marany <= 0.0 || falHosszCm <= 0.0 || falMagassagCm <= 0.0) {
            return FalElemMeret(OLDAL_BAL, 0.0, 0.0, "")
        }
        val balCm = PlanCmMath.logicalToCm(cxLog, marany)
        val jobbCm = max(0.0, falHosszCm - PlanCmMath.logicalToCm(cxLog, marany))
        val padloCm = max(0.0, PlanCmMath.logicalToCm(cyPadlo, marany))
        val (oldal, peremCm) = if (balCm <= jobbCm) OLDAL_BAL to balCm else OLDAL_JOBB to jobbCm
        return FalElemMeret(oldal, peremCm, padloCm, formatMeretFelirat(oldal, peremCm, padloCm))
    }

    /** Pozíció alapú lerakás: perem cm + padló cm → logikai koordináták. */
    fun logCoordsFromPosition(
        pozicioOldal: String,
        pozicioPeremCm: Double,
        magassagPadloCm: Double,
        falHosszCm: Double,
        falMagassagCm: Double,
        marany: Double,
        iconWLog: Int,
        iconHLog: Int
    ): Pair<Int, Int> {
        if (marany <= 0.0) return 0 to 0
        val alongCm = if (pozicioOldal == OLDAL_JOBB) {
            max(0.0, falHosszCm - pozicioPeremCm)
        } else {
            pozicioPeremCm
        }
        val w = iconWLog.coerceAtLeast(1)
        val h = iconHLog.coerceAtLeast(1)
        val cxLog = (alongCm / marany).roundToInt().coerceAtLeast(0)
        val cyPadloLog = (magassagPadloCm / marany).roundToInt().coerceAtLeast(0)
        val x1 = (cxLog - w / 2).coerceAtLeast(0)
        val y1 = (cyPadloLog - h / 2).coerceAtLeast(0)
        return x1 to y1
    }
}
