package hu.borota.voiceclient

/** Desktop Tervezo.kellGeometriaiKonstruktor – rajzolható elemek (nem mappa csomópont). */
object PlanElementVisibility {

    fun isDrawable(tipus: Int): Boolean =
        tipus == 1 || tipus == 2 || tipus == 3 || tipus == 4 || tipus == 5 || tipus == 6 ||
            (tipus in 30..33)

    fun isUnderHatter(element: PlanElement, hatterMappaId: Int, byId: Map<Int, PlanElement>): Boolean {
        if (hatterMappaId <= 0) return false
        if (element.id == hatterMappaId) return true
        var parentId = element.mappa
        while (parentId != 0) {
            if (parentId == hatterMappaId) return true
            parentId = byId[parentId]?.mappa ?: 0
        }
        return false
    }

    fun isVisible(
        element: PlanElement,
        all: List<PlanElement>,
        hiddenIds: Set<Int>,
        hatterMappaId: Int = -1
    ): Boolean {
        if (hiddenIds.contains(element.id)) return false

        val byId = all.associateBy { it.id }

        if (hatterMappaId > 0 && hiddenIds.contains(hatterMappaId) &&
            isUnderHatter(element, hatterMappaId, byId)
        ) {
            return false
        }

        if (hiddenIds.contains(PlanLayerTree.VIRTUAL_HAZ_ELEMEK_ID) &&
            !isUnderHatter(element, hatterMappaId, byId) &&
            element.id != hatterMappaId
        ) {
            return false
        }

        var parentId = element.mappa
        while (parentId != 0) {
            if (hiddenIds.contains(parentId)) return false
            parentId = byId[parentId]?.mappa ?: 0
        }
        return true
    }
}
