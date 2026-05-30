package hu.borota.voiceclient

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class SessionData(
    val token: String,
    val userId: Int,
    val userName: String,
    val deviceId: String
)

data class JobItem(
    val id: Int,
    val name: String,
    val address: String,
    val status: String,
    val documentCount: Int,
    val planCount: Int,
    val generalId: Int = 0,
    val generalName: String = ""
)

data class DocumentItem(
    val id: String,
    val name: String,
    val relativePath: String,
    val driveLogicalPath: String,
    val typeLabel: String,
    val mimeType: String,
    val isPlan: Boolean,
    val modifiedAt: String
)

data class CandidateItem(
    val id: Int,
    val title: String,
    val subtitle: String
)

data class VoiceQueueItem(
    val id: Int,
    val rawText: String,
    val movementType: String,
    val qty: Double,
    val unit: String,
    val extractedProductPhrase: String,
    val extractedProjectPhrase: String,
    val matchedProductId: Int?,
    val matchedProductName: String,
    val matchedJobId: Int?,
    val matchedJobName: String
)

data class VoiceSubmitResult(
    val mode: String,
    val summary: String
)

data class VoiceConversationRecognized(
    val movementType: String,
    val productPhrase: String,
    val productId: Int?,
    val productName: String,
    val qty: Double?,
    val unit: String,
    val projectPhrase: String,
    val jobId: Int?,
    val jobName: String
)

data class VoiceConversationState(
    val conversationId: Int,
    val status: String,
    val assistantText: String,
    val recognized: VoiceConversationRecognized,
    val missingFields: List<String>,
    val pendingField: String,
    val allowedUnits: List<String>,
    val productChoices: List<CandidateItem>,
    val jobChoices: List<CandidateItem>,
    val readyForConfirmation: Boolean,
    val createdVoiceItemId: Int?
)

data class JobDetail(
    val id: Int,
    val name: String,
    val address: String,
    val status: String,
    val documentCount: Int,
    val planCount: Int,
    val generalName: String,
    val generalFolder: String,
    val folderName: String,
    val buildingName: String,
    /** Saját meghajtó gyökérétől: mappa, ahol a rajz fájlokat keressük (API). */
    val drivePlansFolder: String?
)

data class PlanItem(
    val id: Int,
    val jobId: Int,
    val name: String,
    val driveLogicalPath: String?,
    /** Ecsettel szerkesztett változat (pl. üres_alaprajz_szerk.png), ha létezik a Drive-on. */
    val driveLogicalPathSzerk: String? = null,
    val mimeType: String
)

data class JobPlansLoadResult(
    val drivePlansFolder: String?,
    val items: List<PlanItem>
)

data class PlanElement(
    val id: Int,
    val tipus: Int,
    val nev: String,
    val tipusNev: String,
    /** DB ertek – falmeta, ikon kulcs, segedvonal jelölés. */
    val ertek: String = "",
    /** eszkozok.ikon – ha az ertek nem fájlnév (pl. eszköznév). */
    val iconIkon: String? = null,
    /** Közvetlen URL a szerver plan_icons mappából (auth nélkül). */
    val iconUrl: String? = null,
    /** PNG a válaszban (base64), ha a szerveren megvan a fájl – nem kell külön letöltés. */
    val iconPngBase64: String? = null,
    val x1: Int,
    val y1: Int,
    val x2: Int,
    val y2: Int,
    val mappa: Int,
    val belmagassag: Double,
    val szin: String,
    val megjelenit: Boolean
)

data class FalWallMeta(
    val leftLabel: String = "BAL",
    val rightLabel: String = "JOBB"
)

data class PlanElementsLoadResult(
    val items: List<PlanElement>,
    val coordRefWidth: Float,
    val coordRefHeight: Float,
    /** Desktop Tervező: rajzok.kep_szelesseg / kep_magassag (eredeti képpont). */
    val planImageWidth: Int = 0,
    val planImageHeight: Int = 0,
    val previewPixelWidth: Int = 0,
    val previewPixelHeight: Int = 0,
    val previewUrl: String? = null,
    val iconMeret: Int = 25,
    val szemleletTipus: String = "ALAPRAJZ",
    val marany: Double = 0.0,
    val falHosszCm: Double = 0.0,
    val falMagassagCm: Double = 0.0,
    val alaprajzId: Int = 0,
    val falElemId: Int = 0,
    val falWallMeta: FalWallMeta? = null,
    val syncMarkers: List<PlanSyncMarker> = emptyList()
)

data class FalNezetResolveResult(
    val falNezetRajzId: Int,
    val name: String,
    val falHosszCm: Double,
    val falMagassagCm: Double,
    val created: Boolean = false
)

data class PlanToolItem(
    val name: String,
    val category: String,
    val toolType: String,
    val iconKey: String = ""
)

data class PlanElementMutationResult(
    val element: PlanElement
)

data class JobPhotoItem(
    val id: Int,
    val caption: String,
    val createdAt: String,
    val createdBy: String,
    val imageUrl: String,
    val mimeType: String
)

data class InventoryCategory(
    val id: Int,
    val name: String,
    val parentId: Int,
    val position: Int
)

data class InventoryProduct(
    val id: Int,
    val name: String,
    val unit: String,
    val unit2: String,
    val supplier: String,
    val netPrice: Double,
    val grossPrice: Double,
    val quantity: Double,
    val lineNetTotal: Double,
    val lineGrossTotal: Double
)

data class InventoryLoadResult(
    val mode: String,
    val totalNetto: Double,
    val items: List<InventoryProduct>
)

data class AnnotationItem(
    val id: Int,
    val note: String,
    val createdBy: String,
    val pageNumber: Int?,
    val anchorX: Double?,
    val anchorY: Double?,
    val createdAt: String
)

class ApiClient(
    private val baseUrl: String,
    private val tokenProvider: () -> String?
) {
    fun healthCheck(): JSONObject {
        return requestJson("GET", "/api/mobile/health", withAuth = false)
    }

    fun login(userName: String, deviceId: String): SessionData {
        val payload = JSONObject()
            .put("user_name", userName)
            .put("device_id", deviceId)
        val json = requestJson("POST", "/api/mobile/auth/login", payload, withAuth = false)
        val user = json.getJSONObject("user")
        return SessionData(
            token = json.getString("token"),
            userId = user.optInt("id"),
            userName = user.optString("nev"),
            deviceId = json.optString("device_id", deviceId)
        )
    }

    fun getJobs(query: String): List<JobItem> {
        val path = if (query.isBlank()) {
            "/api/mobile/jobs"
        } else {
            "/api/mobile/jobs?q=${Uri.encode(query)}"
        }
        val items = requestJson("GET", path).optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                add(
                    JobItem(
                        id = item.optInt("id"),
                        name = item.optString("munkanev"),
                        address = item.optString("munkacime"),
                        status = item.optString("allapot"),
                        documentCount = item.optInt("dokumentum_db"),
                        planCount = item.optInt("rajz_db"),
                        generalId = item.optInt("general_id"),
                        generalName = item.optString("general_nev")
                    )
                )
            }
        }
    }

    fun getJobDocuments(jobId: Int): List<DocumentItem> {
        val items = requestJson("GET", "/api/mobile/jobs/$jobId/documents").optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                add(
                    DocumentItem(
                        id = item.optString("id"),
                        name = item.optString("name"),
                        relativePath = item.optString("relative_path"),
                        driveLogicalPath = item.optString("drive_logical_path"),
                        typeLabel = item.optString("document_type"),
                        mimeType = item.optString("mime_type"),
                        isPlan = item.optBoolean("is_plan"),
                        modifiedAt = item.optString("modified_at")
                    )
                )
            }
        }
    }

    fun getJob(jobId: Int): JobDetail? {
        val json = requestJson("GET", "/api/mobile/jobs/$jobId")
        val item = json.optJSONObject("item") ?: return null
        return JobDetail(
            id = item.optInt("id"),
            name = item.optString("munkanev"),
            address = item.optString("munkacime"),
            status = item.optString("allapot"),
            documentCount = item.optInt("dokumentum_db"),
            planCount = item.optInt("rajz_db"),
            generalName = item.optString("general_nev"),
            generalFolder = item.optString("general_mappa"),
            folderName = item.optString("mappa_nev"),
            buildingName = item.optString("epulet_nev"),
            drivePlansFolder = item.optString("drive_plans_folder").takeIf { it.isNotBlank() }
        )
    }

    fun getJobPlans(jobId: Int): JobPlansLoadResult {
        val json = requestJson("GET", "/api/mobile/jobs/$jobId/plans")
        if (json.has("ok") && !json.optBoolean("ok", true)) {
            throw IllegalStateException(json.optString("error", "Rajzok API hiba"))
        }
        val folder = json.optNullableString("drive_plans_folder")
        val items = json.optJSONArray("items") ?: JSONArray()
        val list = buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val name = item.optString("name")
                if (name.isBlank()) continue
                add(
                    PlanItem(
                        id = item.optInt("id"),
                        jobId = item.optInt("munka_id", jobId).takeIf { it > 0 } ?: jobId,
                        name = name,
                        driveLogicalPath = item.optNullableString("drive_logical_path"),
                        driveLogicalPathSzerk = item.optNullableString("drive_logical_path_szerk"),
                        mimeType = item.optString("mime_type").ifBlank { "application/octet-stream" }
                    )
                )
            }
        }
        return JobPlansLoadResult(drivePlansFolder = folder, items = list)
    }

    fun getPlanElements(rajzId: Int): PlanElementsLoadResult {
        val json = requestJson("GET", "/api/mobile/plans/$rajzId/elements")
        if (json.has("ok") && !json.optBoolean("ok", true)) {
            throw IllegalStateException(json.optString("error", "Rajzelemek API hiba"))
        }
        val refW = json.optDouble("coord_ref_width", 0.0).toFloat()
        val refH = json.optDouble("coord_ref_height", 0.0).toFloat()
        val items = json.optJSONArray("items") ?: JSONArray()
        val list = buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                add(
                    PlanElement(
                        id = item.optInt("id"),
                        tipus = item.optInt("tipus"),
                        nev = item.optString("nev"),
                        tipusNev = item.optString("tipus_nev"),
                        ertek = item.optString("ertek"),
                        iconIkon = item.optString("icon_ikon").takeIf { it.isNotBlank() },
                        iconUrl = item.optString("icon_url").takeIf { it.isNotBlank() },
                        iconPngBase64 = item.optString("icon_png_base64").takeIf { it.isNotBlank() },
                        x1 = item.optInt("x1"),
                        y1 = item.optInt("y1"),
                        x2 = item.optInt("x2"),
                        y2 = item.optInt("y2"),
                        mappa = item.optInt("mappa"),
                        belmagassag = item.optDouble("belmagassag", 0.0),
                        szin = item.optString("szin"),
                        megjelenit = item.optBoolean("megjelenit", true)
                    )
                )
            }
        }
        val computed = computeCoordRefFromElements(list)
        val iconMeret = json.optInt("ikon_meret", 25).coerceIn(8, 256)
        val planW = json.optInt("plan_image_width", 0)
        val planH = json.optInt("plan_image_height", 0)
        val previewPxW = json.optInt("preview_pixel_width", 0)
        val previewPxH = json.optInt("preview_pixel_height", 0)
        val syncArr = json.optJSONArray("sync_markers")
        val syncMarkers = buildList {
            if (syncArr != null) {
                for (i in 0 until syncArr.length()) {
                    val m = syncArr.optJSONObject(i) ?: continue
                    add(
                        PlanSyncMarker(
                            x = m.optDouble("x", 0.0).toFloat(),
                            y = m.optDouble("y", 0.0).toFloat(),
                            label = m.optString("meret_felirat").ifBlank {
                                m.optString("label")
                            },
                            elemName = m.optString("elem_nev").ifBlank {
                                m.optString("label")
                            },
                            falElemId = m.optInt("fal_elem_id"),
                            falNezetElemId = m.optInt("fal_nezet_elem_id"),
                            elemTipus = m.optInt("elem_tipus"),
                            iconIkon = m.optString("icon_ikon").takeIf { it.isNotBlank() },
                            iconUrl = m.optString("icon_url").takeIf { it.isNotBlank() },
                            iconPngBase64 = m.optString("icon_png_base64").takeIf { it.isNotBlank() },
                            pozicioOldal = m.optString("pozicio_oldal")
                        )
                    )
                }
            }
        }
        val falMetaObj = json.optJSONObject("fal_wall_meta")
        val falWallMeta = if (falMetaObj != null) {
            FalWallMeta(
                leftLabel = falMetaObj.optString("left_label", "BAL"),
                rightLabel = falMetaObj.optString("right_label", "JOBB")
            )
        } else {
            null
        }
        return PlanElementsLoadResult(
            items = list,
            coordRefWidth = refW,
            coordRefHeight = refH,
            planImageWidth = planW,
            planImageHeight = planH,
            previewPixelWidth = previewPxW,
            previewPixelHeight = previewPxH,
            previewUrl = json.optString("preview_url").takeIf { it.isNotBlank() },
            iconMeret = iconMeret,
            szemleletTipus = json.optString("szemlelet_tipus", "ALAPRAJZ"),
            marany = json.optDouble("marany", 0.0),
            falHosszCm = json.optDouble("fal_hossz_cm", 0.0),
            falMagassagCm = json.optDouble("fal_magassag_cm", 0.0),
            alaprajzId = json.optInt("alaprajz_id", 0),
            falElemId = json.optInt("fal_elem_id", 0),
            falWallMeta = falWallMeta,
            syncMarkers = syncMarkers
        )
    }

    /** Falnézet elem mozgatás / lerakás után alaprajz jelölő szinkron (rajz_elem_kapcsolat). */
    fun syncFalElementKapcsolat(falNezetRajzId: Int, elemId: Int) {
        val json = requestJson(
            "POST",
            "/api/mobile/plans/$falNezetRajzId/elements/$elemId/sync-kapcsolat"
        )
        if (json.has("ok") && !json.optBoolean("ok", true)) {
            throw IllegalStateException(json.optString("error", "Kapcsolat szinkron hiba"))
        }
    }

    fun getJobPhotos(jobId: Int): List<JobPhotoItem> {
        val json = requestJson("GET", "/api/mobile/jobs/$jobId/photos")
        val items = json.optJSONArray("items") ?: JSONArray()
        return parseJobPhotos(items)
    }

    fun uploadJobPhoto(jobId: Int, imageBytes: ByteArray, caption: String, mimeType: String = "image/jpeg"): JobPhotoItem {
        val b64 = android.util.Base64.encodeToString(imageBytes, android.util.Base64.NO_WRAP)
        val payload = JSONObject()
            .put("image_base64", b64)
            .put("mime_type", mimeType)
            .put("caption", caption)
        val json = requestJson("POST", "/api/mobile/jobs/$jobId/photos", payload, readTimeoutMs = 120_000)
        if (json.has("ok") && !json.optBoolean("ok", true)) {
            throw IllegalStateException(json.optString("error", "Kép feltöltése sikertelen"))
        }
        return parseJobPhoto(json.getJSONObject("item"))
    }

    fun updateJobPhotoCaption(jobId: Int, photoId: Int, caption: String): JobPhotoItem {
        val payload = JSONObject().put("caption", caption)
        val json = requestJson("POST", "/api/mobile/jobs/$jobId/photos/$photoId", payload)
        if (json.has("ok") && !json.optBoolean("ok", true)) {
            throw IllegalStateException(json.optString("error", "Szöveg mentése sikertelen"))
        }
        return parseJobPhoto(json.getJSONObject("item"))
    }

    fun downloadJobPhotoImage(jobId: Int, photoId: Int): ByteArray =
        requestBytes("/api/mobile/jobs/$jobId/photos/$photoId/image")

    fun getInventoryCategories(): List<InventoryCategory> {
        val json = requestJson("GET", "/api/mobile/inventory/categories")
        val items = json.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                add(
                    InventoryCategory(
                        id = item.optInt("id"),
                        name = item.optString("nev"),
                        parentId = item.optInt("fomappa", -1),
                        position = item.optInt("pozicio")
                    )
                )
            }
        }
    }

    fun getInventoryProducts(categoryId: Int, query: String, mode: String = "priced"): InventoryLoadResult {
        val q = Uri.encode(query.trim())
        val path = buildString {
            append("/api/mobile/inventory/products?category_id=$categoryId&mode=$mode")
            if (q.isNotEmpty()) append("&q=$q")
        }
        val json = requestJson("GET", path)
        val items = json.optJSONArray("items") ?: JSONArray()
        return InventoryLoadResult(
            mode = json.optString("mode", mode),
            totalNetto = json.optDouble("total_netto", 0.0),
            items = buildList {
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    add(
                        InventoryProduct(
                            id = item.optInt("id"),
                            name = item.optString("nev"),
                            unit = item.optString("egyseg"),
                            unit2 = item.optString("egyseg2"),
                            supplier = item.optString("beszallito"),
                            netPrice = item.optDouble("netto_ar", 0.0),
                            grossPrice = item.optDouble("brutto_ar", 0.0),
                            quantity = item.optDouble("mennyiseg", 0.0),
                            lineNetTotal = item.optDouble("ossz_netto", 0.0),
                            lineGrossTotal = item.optDouble("ossz_brutto", 0.0)
                        )
                    )
                }
            }
        )
    }

    private fun parseJobPhotos(items: JSONArray): List<JobPhotoItem> = buildList {
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            add(parseJobPhoto(item))
        }
    }

    private fun parseJobPhoto(item: JSONObject): JobPhotoItem = JobPhotoItem(
        id = item.optInt("id"),
        caption = item.optString("caption"),
        createdAt = item.optString("created_at"),
        createdBy = item.optString("created_by"),
        imageUrl = item.optString("image_url"),
        mimeType = item.optString("mime_type", "image/jpeg")
    )

    fun resolveFalNezet(alaprajzId: Int, falElemId: Int): FalNezetResolveResult {
        val json = requestJson(
            "GET",
            "/api/mobile/plans/$alaprajzId/fal-nezet/resolve?fal_elem_id=$falElemId"
        )
        if (json.has("ok") && !json.optBoolean("ok", true)) {
            throw IllegalStateException(json.optString("error", "Falnézet nem található"))
        }
        return FalNezetResolveResult(
            falNezetRajzId = json.optInt("fal_nezet_rajz_id"),
            name = json.optString("name"),
            falHosszCm = json.optDouble("fal_hossz_cm", 0.0),
            falMagassagCm = json.optDouble("fal_magassag_cm", 270.0),
            created = json.optBoolean("created", false)
        )
    }

    fun getPlanTools(): List<PlanToolItem> {
        val json = requestJson("GET", "/api/mobile/plan-tools")
        val arr = json.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    PlanToolItem(
                        name = o.optString("name"),
                        category = o.optString("category"),
                        toolType = o.optString("tool_type"),
                        iconKey = o.optString("icon_key")
                    )
                )
            }
        }
    }

    fun createPlanElement(rajzId: Int, payload: JSONObject): PlanElementMutationResult {
        val json = requestJson("POST", "/api/mobile/plans/$rajzId/elements", payload)
        if (!json.optBoolean("ok", false)) {
            throw IllegalStateException(json.optString("error", "Elem mentése sikertelen"))
        }
        return PlanElementMutationResult(parsePlanElement(json.getJSONObject("item")))
    }

    fun updatePlanElement(rajzId: Int, elemId: Int, payload: JSONObject): PlanElementMutationResult {
        val json = requestJson("PATCH", "/api/mobile/plans/$rajzId/elements/$elemId", payload)
        if (!json.optBoolean("ok", false)) {
            throw IllegalStateException(json.optString("error", "Elem frissítése sikertelen"))
        }
        return PlanElementMutationResult(parsePlanElement(json.getJSONObject("item")))
    }

    fun deletePlanElement(rajzId: Int, elemId: Int) {
        val json = requestJson("DELETE", "/api/mobile/plans/$rajzId/elements/$elemId")
        if (!json.optBoolean("ok", false)) {
            throw IllegalStateException(json.optString("error", "Elem törlése sikertelen"))
        }
    }

    fun mirrorFalWall(alaprajzId: Int, falElemId: Int, alsoFalNezet: Boolean = true): PlanElementMutationResult {
        val body = JSONObject().put("fal_elem_id", falElemId).put("also_fal_nezet", alsoFalNezet)
        val json = requestJson("POST", "/api/mobile/plans/$alaprajzId/mirror-wall", body)
        if (!json.optBoolean("ok", false)) {
            throw IllegalStateException(json.optString("error", "Tükrözés sikertelen"))
        }
        return PlanElementMutationResult(parsePlanElement(json.getJSONObject("item")))
    }

    private fun parsePlanElement(item: JSONObject): PlanElement = PlanElement(
        id = item.optInt("id"),
        tipus = item.optInt("tipus"),
        nev = item.optString("nev"),
        tipusNev = item.optString("tipus_nev"),
        ertek = item.optString("ertek"),
        iconIkon = item.optString("icon_ikon").takeIf { it.isNotBlank() },
        iconUrl = item.optString("icon_url").takeIf { it.isNotBlank() },
        iconPngBase64 = item.optString("icon_png_base64").takeIf { it.isNotBlank() },
        x1 = item.optInt("x1"),
        y1 = item.optInt("y1"),
        x2 = item.optInt("x2"),
        y2 = item.optInt("y2"),
        mappa = item.optInt("mappa"),
        belmagassag = item.optDouble("belmagassag", 0.0),
        szin = item.optString("szin"),
        megjelenit = item.optBoolean("megjelenit", true)
    )

    fun downloadPlanPreviewPng(rajzId: Int): ByteArray? {
        if (rajzId <= 0) return null
        return try {
            requestBytesPublic("/api/mobile/plans/$rajzId/preview.png")
        } catch (_: Exception) {
            null
        }
    }

    fun downloadPlanIconPng(iconKey: String): ByteArray? {
        val safe = iconKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        if (safe.isEmpty()) return null
        return try {
            val encoded = java.net.URLEncoder.encode("$safe.png", "UTF-8")
            requestBytes("/api/mobile/icons/$encoded")
        } catch (_: Exception) {
            null
        }
    }

    fun fetchPlanIconIndexKeys(): List<String> {
        return try {
            val json = requestJson("GET", "/api/mobile/icons/index")
            val items = json.optJSONArray("items") ?: return emptyList()
            buildList {
                for (i in 0 until items.length()) {
                    val key = items.optJSONObject(i)?.optString("key").orEmpty()
                    if (key.isNotEmpty()) add(key)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun computeCoordRefFromElements(elems: List<PlanElement>): Pair<Float, Float> {
        var maxX = 1f
        var maxY = 1f
        for (e in elems) {
            if (e.tipus == 4) {
                maxX = maxOf(maxX, e.x1.toFloat() + e.x2.coerceAtLeast(0))
                maxY = maxOf(maxY, e.y1.toFloat() + e.y2.coerceAtLeast(0))
            } else {
                maxX = maxOf(maxX, e.x1.toFloat(), e.x2.toFloat())
                maxY = maxOf(maxY, e.y1.toFloat(), e.y2.toFloat())
            }
        }
        return maxX to maxY
    }

    fun submitVoiceRecognition(
        mode: String,
        rawText: String,
        movementType: String,
        qty: Double?,
        unit: String?,
        projectHint: String,
        deviceId: String,
        speechAlternatives: List<String>,
        speechConfidence: Float?
    ): VoiceSubmitResult {
        val payload = JSONObject()
            .put("mode", mode)
            .put("raw_text", rawText)
            .put("movement_type", movementType)
            .put("project_hint", projectHint)
            .put("device_id", deviceId)
            .put("speech_alternatives", JSONArray(speechAlternatives))
        if (qty != null) {
            payload.put("qty", qty)
        }
        if (!unit.isNullOrBlank()) {
            payload.put("unit", unit)
        }
        if (speechConfidence != null) {
            payload.put("speech_confidence", speechConfidence.toDouble())
        }
        val json = requestJson("POST", "/api/mobile/voice/recognitions", payload)
        val summary = buildString {
            append("Mód: ${json.optString("mode", mode)}")
            if (json.has("id")) {
                append(" | Tétel ID: ${json.optInt("id")}")
            }
            if (json.has("batch_id")) {
                append(" | Batch ID: ${json.optInt("batch_id")}")
            }
            val item = json.optJSONObject("item")
            if (item != null) {
                val product = item.optString("matched_termek_nev")
                val project = item.optString("matched_munkanev")
                if (product.isNotBlank()) {
                    append("\nTermék: $product")
                }
                if (project.isNotBlank()) {
                    append("\nMunka: $project")
                }
            }
            val items = json.optJSONArray("items")
            if (items != null) {
                append("\nSorok: ${items.length()}")
            }
        }
        return VoiceSubmitResult(json.optString("mode", mode), summary)
    }

    fun startVoiceConversation(
        movementType: String?,
        selectedJobId: Int?,
        projectHint: String,
        deviceId: String
    ): VoiceConversationState {
        val payload = JSONObject().put("device_id", deviceId)
        if (!movementType.isNullOrBlank()) {
            payload.put("movement_type", movementType)
        }
        if (selectedJobId != null) {
            payload.put("selected_job_id", selectedJobId)
        }
        if (projectHint.isNotBlank()) {
            payload.put("project_hint", projectHint)
        }
        return parseConversationState(
            requestJson("POST", "/api/mobile/voice/conversations/start", payload)
        )
    }

    fun sendVoiceConversationTurn(
        conversationId: Int,
        rawText: String,
        deviceId: String,
        speechAlternatives: List<String>,
        speechConfidence: Float?,
        explicitChoiceType: String? = null,
        explicitChoiceId: Int? = null,
        explicitChoiceLabel: String? = null
    ): VoiceConversationState {
        val payload = JSONObject()
            .put("raw_text", rawText)
            .put("device_id", deviceId)
            .put("speech_alternatives", JSONArray(speechAlternatives))
        if (speechConfidence != null) {
            payload.put("speech_confidence", speechConfidence.toDouble())
        }
        if (!explicitChoiceType.isNullOrBlank() && explicitChoiceId != null) {
            payload.put("explicit_choice_type", explicitChoiceType)
            payload.put("explicit_choice_id", explicitChoiceId)
            if (!explicitChoiceLabel.isNullOrBlank()) {
                payload.put("explicit_choice_label", explicitChoiceLabel)
            }
        }
        return parseConversationState(
            requestJson("POST", "/api/mobile/voice/conversations/$conversationId/turn", payload)
        )
    }

    fun confirmVoiceConversation(conversationId: Int): VoiceConversationState {
        return parseConversationState(
            requestJson("POST", "/api/mobile/voice/conversations/$conversationId/confirm", JSONObject())
        )
    }

    fun cancelVoiceConversation(conversationId: Int): VoiceConversationState {
        return parseConversationState(
            requestJson("POST", "/api/mobile/voice/conversations/$conversationId/cancel", JSONObject())
        )
    }

    fun getPendingVoiceItems(): List<VoiceQueueItem> {
        val items = requestJson("GET", "/api/mobile/voice/pending").optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                add(
                    VoiceQueueItem(
                        id = item.optInt("id"),
                        rawText = item.optString("raw_text"),
                        movementType = item.optString("movement_type"),
                        qty = item.optDouble("qty", 0.0),
                        unit = item.optString("unit", "db"),
                        extractedProductPhrase = item.optString("extracted_product_phrase"),
                        extractedProjectPhrase = item.optString("extracted_project_phrase"),
                        matchedProductId = item.optNullableInt("matched_termek_id"),
                        matchedProductName = item.optString("matched_termek_nev"),
                        matchedJobId = item.optNullableInt("matched_munka_id"),
                        matchedJobName = item.optString("matched_munkanev")
                    )
                )
            }
        }
    }

    fun searchProducts(query: String): List<CandidateItem> {
        val items = requestJson("GET", "/api/mobile/candidates/products?q=${Uri.encode(query)}").optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                add(
                    CandidateItem(
                        id = item.optInt("id"),
                        title = item.optString("nev"),
                        subtitle = "Egység: ${item.optString("egyseg")} | Conf: ${item.optDouble("confidence", 0.0)}"
                    )
                )
            }
        }
    }

    fun searchJobs(query: String): List<CandidateItem> {
        val items = requestJson("GET", "/api/mobile/candidates/jobs?q=${Uri.encode(query)}").optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                add(
                    CandidateItem(
                        id = item.optInt("id"),
                        title = item.optString("munkanev"),
                        subtitle = item.optString("munkacime")
                    )
                )
            }
        }
    }

    fun approveVoiceItem(
        itemId: Int,
        reviewProductId: Int?,
        reviewJobId: Int?,
        reviewQty: Double?,
        reviewUnit: String,
        note: String
    ): Boolean {
        val payload = JSONObject()
        if (reviewProductId != null) payload.put("review_termek_id", reviewProductId)
        if (reviewJobId != null) payload.put("review_munka_id", reviewJobId)
        if (reviewQty != null) payload.put("review_qty", reviewQty)
        if (reviewUnit.isNotBlank()) payload.put("review_unit", reviewUnit)
        payload.put("note", note)
        return requestJson("POST", "/api/mobile/voice/$itemId/approve", payload).optBoolean("ok", false)
    }

    fun rejectVoiceItem(itemId: Int, note: String): Boolean {
        val payload = JSONObject().put("note", note)
        return requestJson("POST", "/api/mobile/voice/$itemId/reject", payload).optBoolean("ok", false)
    }

    fun downloadDocument(documentId: String): ByteArray {
        return requestBytes("/api/mobile/documents/${Uri.encode(documentId)}/content")
    }

    fun getAnnotations(documentId: String): List<AnnotationItem> {
        val items = requestJson("GET", "/api/mobile/documents/${Uri.encode(documentId)}/annotations")
            .optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                add(
                    AnnotationItem(
                        id = item.optInt("id"),
                        note = item.optString("note"),
                        createdBy = item.optString("created_by"),
                        pageNumber = item.optNullableInt("page_number"),
                        anchorX = item.optNullableDouble("anchor_x"),
                        anchorY = item.optNullableDouble("anchor_y"),
                        createdAt = item.optString("created_at")
                    )
                )
            }
        }
    }

    fun addAnnotation(
        documentId: String,
        pageNumber: Int?,
        anchorX: Double?,
        anchorY: Double?,
        note: String
    ): Boolean {
        val payload = JSONObject().put("note", note)
        if (pageNumber != null) {
            payload.put("page_number", pageNumber)
        }
        if (anchorX != null) {
            payload.put("anchor_x", anchorX)
        }
        if (anchorY != null) {
            payload.put("anchor_y", anchorY)
        }
        return requestJson("POST", "/api/mobile/documents/${Uri.encode(documentId)}/annotations", payload)
            .optBoolean("ok", false)
    }

    private fun requestJson(
        method: String,
        path: String,
        body: JSONObject? = null,
        withAuth: Boolean = true,
        readTimeoutMs: Int = 20_000
    ): JSONObject {
        val connection = openConnection(method, path, withAuth, readTimeoutMs)
        if (body != null) {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        connection.disconnect()
        val json = if (text.isBlank()) JSONObject() else JSONObject(text)
        if (code !in 200..299) {
            throw IllegalStateException(json.optString("error", "HTTP $code"))
        }
        return json
    }

    private fun requestBytesPublic(path: String): ByteArray {
        val connection = openConnection("GET", path, withAuth = false)
        val code = connection.responseCode
        if (code !in 200..299) {
            connection.disconnect()
            throw IllegalStateException("HTTP $code")
        }
        val output = ByteArrayOutputStream()
        connection.inputStream.use { input -> input.copyTo(output) }
        connection.disconnect()
        return output.toByteArray()
    }

    private fun requestBytes(path: String): ByteArray {
        val connection = openConnection("GET", path, withAuth = true)
        val code = connection.responseCode
        if (code !in 200..299) {
            val text = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            connection.disconnect()
            throw IllegalStateException(if (text.isBlank()) "HTTP $code" else text)
        }
        val output = ByteArrayOutputStream()
        connection.inputStream.use { input -> input.copyTo(output) }
        connection.disconnect()
        return output.toByteArray()
    }

    private fun parseConversationState(json: JSONObject): VoiceConversationState {
        val recognizedJson = json.optJSONObject("recognized") ?: JSONObject()
        val choicesJson = json.optJSONObject("choices") ?: JSONObject()
        return VoiceConversationState(
            conversationId = json.optInt("conversation_id"),
            status = json.optString("status"),
            assistantText = json.optString("assistant_text"),
            recognized = VoiceConversationRecognized(
                movementType = recognizedJson.optString("movement_type"),
                productPhrase = recognizedJson.optString("product_phrase"),
                productId = recognizedJson.optNullableInt("termek_id"),
                productName = recognizedJson.optString("termek_name"),
                qty = recognizedJson.optNullableDouble("qty"),
                unit = recognizedJson.optString("unit"),
                projectPhrase = recognizedJson.optString("project_phrase"),
                jobId = recognizedJson.optNullableInt("munka_id"),
                jobName = recognizedJson.optString("munkanev")
            ),
            missingFields = json.optStringList("missing_fields"),
            pendingField = json.optString("pending_field"),
            allowedUnits = json.optJSONArray("allowed_units")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        add(arr.optString(i))
                    }
                }
            } ?: emptyList(),
            productChoices = parseProductCandidates(choicesJson.optJSONArray("products")),
            jobChoices = parseJobCandidates(choicesJson.optJSONArray("jobs")),
            readyForConfirmation = json.optBoolean("ready_for_confirmation", false),
            createdVoiceItemId = json.optNullableInt("created_voice_item_id")
        )
    }

    private fun parseProductCandidates(items: JSONArray?): List<CandidateItem> {
        if (items == null) return emptyList()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                add(
                    CandidateItem(
                        id = item.optInt("id"),
                        title = item.optString("nev"),
                        subtitle = "Egység: ${item.optString("egyseg")} | Conf: ${item.optDouble("confidence", 0.0)}"
                    )
                )
            }
        }
    }

    private fun parseJobCandidates(items: JSONArray?): List<CandidateItem> {
        if (items == null) return emptyList()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.getJSONObject(index)
                add(
                    CandidateItem(
                        id = item.optInt("id"),
                        title = item.optString("munkanev"),
                        subtitle = item.optString("munkacime")
                    )
                )
            }
        }
    }

    private fun openConnection(
        method: String,
        path: String,
        withAuth: Boolean,
        readTimeoutMs: Int = 20_000
    ): HttpURLConnection {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        val url = URL("$normalizedBase$path")
        return (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8000
            readTimeout = readTimeoutMs
            doInput = true
            setRequestProperty("Accept", "application/json")
            if (withAuth) {
                tokenProvider()?.takeIf { it.isNotBlank() }?.let {
                    setRequestProperty("Authorization", "Bearer $it")
                }
            }
            if (method != "GET") {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
    }
}

private fun JSONObject.optNullableString(name: String): String? {
    if (!has(name) || isNull(name)) {
        return null
    }
    val value = optString(name)
    return value.takeIf { it.isNotBlank() && !value.equals("null", ignoreCase = true) }
}

private fun JSONObject.optNullableInt(name: String): Int? {
    if (!has(name) || isNull(name)) {
        return null
    }
    return optInt(name)
}

private fun JSONObject.optNullableDouble(name: String): Double? {
    if (!has(name) || isNull(name)) {
        return null
    }
    return optDouble(name)
}

private fun JSONObject.optStringList(name: String): List<String> {
    val array = optJSONArray(name) ?: return emptyList()
    return buildList {
        for (index in 0 until array.length()) {
            add(array.optString(index))
        }
    }
}
