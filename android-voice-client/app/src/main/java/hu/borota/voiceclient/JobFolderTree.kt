package hu.borota.voiceclient

/**
 * Desktop {@code Funkciok.MunkaListaLeker} fa: Munkák → Generál kivitelezők / Egyéni / Generál kivitelezés.
 */
object JobFolderTree {

    private const val GENERAL_NEM = "Nem generál munka"
    private const val GENERAL_GK = "Generál kivitelezés"

    const val GROUP_RECENT_ID = -100
    const val GROUP_GENERALS_ID = -101
    const val GROUP_EGYENI_ID = -102
    const val GROUP_GK_ID = -103

    data class TreeNode(
        /** Megjelenítés / ikonok (munka: valódi job id). */
        val id: Int,
        /** Egyedi kulcs kinyitás/zárás állapothoz – soha ne generalId legyen, az ütközhet. */
        val expandKey: String,
        val label: String,
        val isFolder: Boolean,
        val job: JobItem? = null,
        val children: List<TreeNode> = emptyList()
    )

    data class FlatRow(val node: TreeNode, val depth: Int)

    fun build(jobs: List<JobItem>, recentJobs: List<JobItem>): List<TreeNode> {
        val roots = ArrayList<TreeNode>()
        if (recentJobs.isNotEmpty()) {
            roots.add(
                TreeNode(
                    id = GROUP_RECENT_ID,
                    expandKey = "folder:recent",
                    label = "Utoljára megnyitott",
                    isFolder = true,
                    children = recentJobs.map { jobNode(it) }
                )
            )
        }

        val byGeneral = jobs.groupBy { it.generalName.ifBlank { "—" } }
        val generalContractors = ArrayList<TreeNode>()
        var gkNode: TreeNode? = null
        val egyeniJobs = ArrayList<JobItem>()

        for ((generalName, groupJobs) in byGeneral.entries.sortedBy { it.key.lowercase() }) {
            val sorted = groupJobs.sortedByDescending { it.id }
            when {
                generalName.equals(GENERAL_NEM, ignoreCase = true) ->
                    egyeniJobs.addAll(sorted)
                generalName.equals(GENERAL_GK, ignoreCase = true) ->
                    gkNode = TreeNode(
                        id = GROUP_GK_ID,
                        expandKey = "folder:gk",
                        label = GENERAL_GK,
                        isFolder = true,
                        children = sorted.map { jobNode(it) }
                    )
                else -> {
                    val gid = sorted.firstOrNull()?.generalId ?: 0
                    val contractor = TreeNode(
                        id = syntheticFolderId("contractor", gid, generalName),
                        expandKey = contractorExpandKey(gid, generalName),
                        label = generalName,
                        isFolder = true,
                        children = sorted.map { jobNode(it) }
                    )
                    generalContractors.add(contractor)
                }
            }
        }

        gkNode?.let { if (it.children.isNotEmpty()) roots.add(it) }

        if (generalContractors.isNotEmpty()) {
            roots.add(
                TreeNode(
                    id = GROUP_GENERALS_ID,
                    expandKey = "folder:generals",
                    label = "Generál kivitelezők",
                    isFolder = true,
                    children = generalContractors.filter { it.children.isNotEmpty() }
                )
            )
        }

        if (egyeniJobs.isNotEmpty()) {
            roots.add(
                TreeNode(
                    id = GROUP_EGYENI_ID,
                    expandKey = "folder:egyeni",
                    label = "Egyéni megrendelők",
                    isFolder = true,
                    children = egyeniJobs.map { jobNode(it) }
                )
            )
        }

        return roots
    }

    private fun contractorExpandKey(generalId: Int, generalName: String): String =
        "folder:contractor:$generalId:${generalName.trim().lowercase()}"

    private fun syntheticFolderId(kind: String, generalId: Int, generalName: String): Int {
        val key = "$kind|$generalId|${generalName.trim().lowercase()}"
        var h = key.hashCode()
        if (h >= 0) h = -h - 1
        return h
    }

    fun flattenVisible(roots: List<TreeNode>, collapsedFolderKeys: Set<String>): List<FlatRow> {
        val out = ArrayList<FlatRow>()
        fun walk(nodes: List<TreeNode>, depth: Int) {
            for (n in nodes) {
                out.add(FlatRow(n, depth))
                if (n.isFolder && n.children.isNotEmpty() && !collapsedFolderKeys.contains(n.expandKey)) {
                    walk(n.children, depth + 1)
                }
            }
        }
        walk(roots, 0)
        return out
    }

    fun collectExpandableFolderKeys(roots: List<TreeNode>): Set<String> {
        val keys = mutableSetOf<String>()
        fun walk(nodes: List<TreeNode>) {
            for (n in nodes) {
                if (n.isFolder && n.children.isNotEmpty()) {
                    keys.add(n.expandKey)
                    walk(n.children)
                }
            }
        }
        walk(roots)
        return keys
    }

    private fun jobNode(job: JobItem) = TreeNode(
        id = job.id,
        expandKey = "",
        label = job.name,
        isFolder = false,
        job = job
    )
}
