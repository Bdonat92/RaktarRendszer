package hu.borota.voiceclient

import kotlin.math.hypot

/**
 * Fal / fali szerelés szabályok – desktop EszkozTar + Tervezo (tipus 2 „Egyenes” = fali szerelés vonal).
 */
object PlanWallRules {

    const val SEGEDVONAL_ERTEK = "segedvonal"
    const val FAL_META_PREFIX = "falmeta:"

    val WALL_LINE_TIPUSOK = setOf(1, 2)
    private val FALI_SZEREL_PATTERN = Regex("fali\\s*szerel", RegexOption.IGNORE_CASE)

    fun isFaliSzerelésWall(e: PlanElement): Boolean =
        e.tipus in WALL_LINE_TIPUSOK && (e.ertek.startsWith(FAL_META_PREFIX, ignoreCase = true) ||
            FALI_SZEREL_PATTERN.containsMatchIn(e.nev) ||
            FALI_SZEREL_PATTERN.containsMatchIn(e.tipusNev) ||
            FALI_SZEREL_PATTERN.containsMatchIn(e.ertek))

    fun isSegédvonal(e: PlanElement): Boolean =
        e.tipus == 30 && e.ertek.equals(SEGEDVONAL_ERTEK, ignoreCase = true)

    fun isWallLine(e: PlanElement): Boolean = e.tipus in WALL_LINE_TIPUSOK

    data class FalOldalMeta(
        val leftLabel: String = "BAL",
        val rightLabel: String = "JOBB",
        val mirrored: Boolean = false
    )

    fun parseFalMeta(ertek: String): FalOldalMeta {
        if (!ertek.startsWith(FAL_META_PREFIX, ignoreCase = true)) {
            return FalOldalMeta()
        }
        var left = "BAL"
        var right = "JOBB"
        var mirrored = false
        val body = ertek.substring(FAL_META_PREFIX.length)
        for (part in body.split(';')) {
            val kv = part.split('=', limit = 2)
            if (kv.size != 2) continue
            when (kv[0].trim().lowercase()) {
                "left" -> left = kv[1].trim().uppercase().ifBlank { "BAL" }
                "right" -> right = kv[1].trim().uppercase().ifBlank { "JOBB" }
                "mirrored" -> mirrored = kv[1].trim() == "1" || kv[1].trim().equals("true", true)
            }
        }
        return FalOldalMeta(left, right, mirrored)
    }

    fun formatFalMeta(meta: FalOldalMeta): String =
        "${FAL_META_PREFIX}left=${meta.leftLabel};right=${meta.rightLabel};mirrored=${if (meta.mirrored) 1 else 0}"

    fun mirroredMeta(meta: FalOldalMeta): FalOldalMeta =
        FalOldalMeta(leftLabel = meta.leftLabel, rightLabel = meta.rightLabel, mirrored = false)

    const val FAL_NEZET_BAL_CIMKE = "B"
    const val FAL_NEZET_JOBB_CIMKE = "J"

    fun facingStartLetter(meta: FalOldalMeta): String = sideLetter(meta.leftLabel)

    fun facingEndLetter(meta: FalOldalMeta): String = sideLetter(meta.rightLabel)

    /** Szembe a fallal (x1,y1 → x2,y2): bal címke a kezdővégén, jobb a másik végén. */
    fun wallFacingEndpointLabels(
        x1: Float, y1: Float, x2: Float, y2: Float,
        offset: Float
    ): Pair<Pair<Float, Float>, Pair<Float, Float>> {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = -(y2 - y1) / len
        val ny = (x2 - x1) / len
        val alongInset = minOf(offset * 0.35f, len * 0.06f)
        val ax1 = x1 + dx / len * alongInset
        val ay1 = y1 + dy / len * alongInset
        val ax2 = x2 - dx / len * alongInset
        val ay2 = y2 - dy / len * alongInset
        return (ax1 + nx * offset to ay1 + ny * offset) to (ax2 - nx * offset to ay2 - ny * offset)
    }

    fun sideLetter(label: String): String =
        if (label.uppercase().startsWith("J")) "J" else "B"

    fun findFaliSzerelésWallAt(
        elements: List<PlanElement>,
        logicalX: Float,
        logicalY: Float,
        threshold: Float
    ): PlanElement? {
        var best: PlanElement? = null
        var bestDist = threshold
        for (e in elements) {
            if (!isFaliSzerelésWall(e)) continue
            val d = distanceToSegment(logicalX, logicalY, e.x1.toFloat(), e.y1.toFloat(), e.x2.toFloat(), e.y2.toFloat())
            if (d < bestDist) {
                bestDist = d
                best = e
            }
        }
        return best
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

    /** Segédvonalhoz legközelebbi pont + tengelyirány (egyenes). */
    fun snapToGuideLine(
        guides: List<PlanElement>,
        logicalX: Float,
        logicalY: Float,
        snapDist: Float
    ): Pair<Float, Float>? {
        var best: Triple<Float, Float, Float>? = null
        for (g in guides) {
            if (!isSegédvonal(g)) continue
            val x1 = g.x1.toFloat()
            val y1 = g.y1.toFloat()
            val x2 = g.x2.toFloat()
            val y2 = g.y2.toFloat()
            val dx = x2 - x1
            val dy = y2 - y1
            val lenSq = dx * dx + dy * dy
            if (lenSq < 1e-6f) continue
            var t = ((logicalX - x1) * dx + (logicalY - y1) * dy) / lenSq
            t = t.coerceIn(0f, 1f)
            val qx = x1 + t * dx
            val qy = y1 + t * dy
            val d = hypot(logicalX - qx, logicalY - qy)
            if (d <= snapDist && (best == null || d < best!!.third)) {
                best = Triple(qx, qy, d)
            }
        }
        return best?.let { it.first to it.second }
    }
}
