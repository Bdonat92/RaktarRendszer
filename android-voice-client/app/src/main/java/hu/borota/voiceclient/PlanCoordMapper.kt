package hu.borota.voiceclient

import android.graphics.Bitmap
import kotlin.math.abs

/**
 * Desktop alaprajz koordináta-rendszer:
 *  - A `rajzelem.x1/y1/x2/y2` az EREDETI képpontban van tárolva, NEM osztva `Oszto`-val.
 *  - Az "eredeti" méret = `rajzok.kep_szelesseg × kep_magassag`
 *    (Tervező `EredetiW × EredetiH` = a betöltött ikon eredeti pixelmérete,
 *     PDF esetén 250 DPI-vel renderelve).
 *  - A mobil szerver-előnézet (plan_previews/{id}.png) is pontosan ezen a felbontáson készül.
 *
 * Ezért a referenciának MINDIG `kep_szelesseg × kep_magassag` kell lennie (vagy a kép saját
 * mérete, ha az nincs DB-ben). A `coord_ref_width/height` az API-ból csak az elemek bounding
 * box-a (max x1/x2 stb.) – NEM koordináta-tér, ezért tervrajz-pozicionálásra TILOS használni.
 */
object PlanCoordMapper {

    data class Ref(
        val width: Float,
        val height: Float,
        val label: String
    )

    fun resolve(
        bitmap: Bitmap,
        elemsResult: PlanElementsLoadResult?,
        loadedFromServerPreview: Boolean
    ): Ref {
        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val dbW = elemsResult?.planImageWidth ?: 0
        val dbH = elemsResult?.planImageHeight ?: 0
        val previewPxW = elemsResult?.previewPixelWidth ?: 0
        val previewPxH = elemsResult?.previewPixelHeight ?: 0
        val apiRefW = elemsResult?.coordRefWidth ?: 0f
        val apiRefH = elemsResult?.coordRefHeight ?: 0f

        android.util.Log.d(
            "PlanCoordMapper",
            "Resolve: bmp=${bw}x${bh}, db=${dbW}x${dbH}, previewPx=${previewPxW}x${previewPxH}, " +
                "apiBbox=${apiRefW}x${apiRefH}, fromServerPreview=$loadedFromServerPreview"
        )

        // 1) Ha a szerver-előnézetből töltöttünk, a bitmap maga az eredeti felbontás
        //    (a desktop pontosan EredetiW×EredetiH-n tölti fel). 1:1 leképezés.
        if (loadedFromServerPreview) {
            return Ref(bw, bh, "szerver előnézet (1:1)")
        }

        // 2) Adatbázis kép_szélesség/magasság (EredetiW×EredetiH) – ez a koord. tér.
        if (dbW > 0 && dbH > 0) {
            return Ref(dbW.toFloat(), dbH.toFloat(), "adatbázis kep_szel/mag")
        }

        // 3) Szerveren lévő preview PNG fizikai mérete – ez is = EredetiW×EredetiH.
        if (previewPxW > 0 && previewPxH > 0) {
            return Ref(previewPxW.toFloat(), previewPxH.toFloat(), "szerver PNG méret")
        }

        // 4) Drive-ról betöltött bitmap – ha a PDF-et 250 DPI-n renderelték
        //    (desktop és Android is), a bitmap mérete = EredetiW×EredetiH.
        //    A `coord_ref_*` bbox csak akkor érdekes, ha a bitmap aspect ratio
        //    élesen eltér: ilyenkor inkább a bitmap méretét használjuk, és bízzuk
        //    rá, hogy a desktop ugyanolyan felbontásban dolgozott.
        return Ref(bw, bh, "kép saját mérete")
    }

    fun toBitmapX(logicalX: Float, refW: Float, bitmapWidth: Int): Float =
        logicalX / refW.coerceAtLeast(1f) * bitmapWidth

    fun toBitmapY(logicalY: Float, refH: Float, bitmapHeight: Int): Float =
        logicalY / refH.coerceAtLeast(1f) * bitmapHeight

    /** Két aspect ratio (W/H) közelítő egyenlősége, megengedve némi PDF render zajt. */
    fun ratiosClose(ratio1: Float, ratio2: Float, tolerance: Float = 0.03f): Boolean {
        if (ratio1 <= 0f || ratio2 <= 0f) return false
        return abs(ratio1 - ratio2) <= ratio2 * tolerance
    }
}
