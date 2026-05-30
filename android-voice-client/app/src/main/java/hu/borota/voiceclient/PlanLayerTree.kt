package hu.borota.voiceclient

/**
 * Rétegfa: desktop Tervezo.RajzElemekGyors szerint (Háttérkép, majd Ház elemek és almappák).
 */
object PlanLayerTree {

    const val VIRTUAL_HAZ_ELEMEK_ID = -1

    data class BuildResult(
        val hatterMappaId: Int,
        val roots: List<TreeNode>
    )

    data class TreeNode(
        val id: Int,
        val label: String,
        val isFolder: Boolean,
        val children: List<TreeNode> = emptyList()
    )

    fun syncMarkerNodeId(marker: PlanSyncMarker): Int {
        val sourceId = if (marker.falNezetElemId > 0) marker.falNezetElemId else marker.falElemId
        return -1_000_000 - sourceId.coerceAtLeast(1)
    }

    fun build(elements: List<PlanElement>, syncMarkers: List<PlanSyncMarker> = emptyList()): BuildResult {
        if (elements.isEmpty()) return BuildResult(-1, emptyList())

        val hatterId = elements.firstOrNull {
            it.tipus == 0 && it.nev.equals("Háttérkép", ignoreCase = true)
        }?.id ?: -1

        val markersByWallId = syncMarkers
            .filter { it.falElemId > 0 }
            .groupBy { it.falElemId }

        val childrenMap = HashMap<Int, MutableList<PlanElement>>()
        for (e in elements) {
            childrenMap.getOrPut(e.mappa) { ArrayList() }.add(e)
        }

        fun folderLabel(e: PlanElement): String =
            e.nev.ifBlank { e.tipusNev.ifBlank { "Mappa" } }

        fun elementLabel(e: PlanElement): String =
            e.nev.ifBlank { e.tipusNev.ifBlank { "Elem" } }

        fun markerLabel(marker: PlanSyncMarker): String {
            val name = marker.elemName.ifBlank { marker.label.ifBlank { "Falnézet elem" } }
            return if (marker.label.isNotBlank() && marker.label != name) {
                "$name · ${marker.label}"
            } else {
                name
            }
        }

        fun markerNodesFor(elementId: Int): List<TreeNode> =
            markersByWallId[elementId].orEmpty()
                .sortedWith(compareBy<PlanSyncMarker> { it.elemName.lowercase() }.thenBy { it.label.lowercase() })
                .map { marker ->
                    TreeNode(syncMarkerNodeId(marker), markerLabel(marker), isFolder = false)
                }

        fun elementNode(e: PlanElement): TreeNode {
            val linkedMarkers = markerNodesFor(e.id)
            return if (linkedMarkers.isNotEmpty()) {
                TreeNode(e.id, elementLabel(e), isFolder = true, children = linkedMarkers)
            } else {
                TreeNode(e.id, elementLabel(e), isFolder = false)
            }
        }

        fun buildSubtree(folder: PlanElement): TreeNode {
            val kids = childrenMap[folder.id].orEmpty().sortedBy { it.nev.lowercase() }
            val childNodes = kids.map { c ->
                if (PlanElementVisibility.isDrawable(c.tipus)) {
                    elementNode(c)
                } else {
                    buildSubtree(c)
                }
            }
            return TreeNode(folder.id, folderLabel(folder), isFolder = true, childNodes)
        }

        fun buildHouseChildren(roots: List<PlanElement>): List<TreeNode> =
            roots.map { r ->
                if (PlanElementVisibility.isDrawable(r.tipus)) {
                    elementNode(r)
                } else {
                    buildSubtree(r)
                }
            }

        val resultRoots = ArrayList<TreeNode>()

        if (hatterId > 0) {
            elements.firstOrNull { it.id == hatterId }?.let { resultRoots.add(buildSubtree(it)) }
        }

        val houseRoots = childrenMap[0].orEmpty()
            .filter { it.id != hatterId }
            .sortedBy { it.nev.lowercase() }

        if (houseRoots.isNotEmpty()) {
            resultRoots.add(
                TreeNode(
                    id = VIRTUAL_HAZ_ELEMEK_ID,
                    label = "Ház elemek",
                    isFolder = true,
                    children = buildHouseChildren(houseRoots)
                )
            )
        }

        return BuildResult(hatterId, resultRoots)
    }

    fun flattenVisible(roots: List<TreeNode>, collapsedFolderIds: Set<Int>): List<FlatRow> {
        val out = ArrayList<FlatRow>()
        fun walk(nodes: List<TreeNode>, depth: Int) {
            for (n in nodes) {
                out.add(FlatRow(n, depth))
                if (n.isFolder && n.children.isNotEmpty() && !collapsedFolderIds.contains(n.id)) {
                    walk(n.children, depth + 1)
                }
            }
        }
        walk(roots, 0)
        return out
    }

    data class FlatRow(val node: TreeNode, val depth: Int)
}
