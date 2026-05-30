package hu.borota.voiceclient

import kotlin.math.hypot

/** Desktop {@code RajzCmSzamitas} – logikai képpont × marany. */
object PlanCmMath {
    fun logicalToCm(logical: Double, marany: Double): Double =
        if (marany <= 0.0) 0.0 else logical * marany

    fun logicalLengthCm(
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        marany: Double
    ): Double {
        if (marany <= 0.0) return 0.0
        val dx = x2 - x1
        val dy = y2 - y1
        return hypot(dx, dy) * marany
    }
}
