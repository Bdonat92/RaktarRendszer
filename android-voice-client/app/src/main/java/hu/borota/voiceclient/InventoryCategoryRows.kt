package hu.borota.voiceclient

/** Kategória fa → sík lista behúzással (desktop JTree port). */
object InventoryCategoryRows {

    data class Row(val category: InventoryCategory, val depth: Int)

    fun buildFlat(categories: List<InventoryCategory>): List<Row> {
        if (categories.isEmpty()) return emptyList()
        val byParent = categories.groupBy { it.parentId }
        val out = mutableListOf<Row>()
        fun walk(parentId: Int, depth: Int) {
            val children = byParent[parentId].orEmpty().sortedWith(
                compareBy<InventoryCategory> { it.position }.thenBy { it.name }
            )
            for (child in children) {
                out.add(Row(child, depth))
                walk(child.id, depth + 1)
            }
        }
        val root = categories.find { it.id == 0 }
        if (root != null) {
            out.add(Row(root, 0))
            walk(0, 1)
        } else {
            walk(0, 0)
        }
        return out
    }
}
