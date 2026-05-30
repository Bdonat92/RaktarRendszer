package hu.borota.voiceclient

/** Alaprajz: falnézetből szinkronizált jelölő – felülnézeten ikonként (desktop {@code FalSzinkronJelolo}). */
data class PlanSyncMarker(
    val x: Float,
    val y: Float,
    val label: String,
    val elemName: String = "",
    val falElemId: Int = 0,
    val falNezetElemId: Int = 0,
    val elemTipus: Int = 0,
    val iconIkon: String? = null,
    val iconUrl: String? = null,
    val iconPngBase64: String? = null,
    val pozicioOldal: String = ""
)
