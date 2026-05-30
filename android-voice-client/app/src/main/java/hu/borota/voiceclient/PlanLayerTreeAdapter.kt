package hu.borota.voiceclient

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * Összecsukható mappafa: nyíl → almappák/elemek, jelölőnégyzet → láthatóság.
 */
class PlanLayerTreeAdapter(
    private val preview: PlanPreviewView,
    roots: List<PlanLayerTree.TreeNode>
) : RecyclerView.Adapter<PlanLayerTreeAdapter.Holder>() {

    private var roots: List<PlanLayerTree.TreeNode> = roots
    private val collapsedFolderIds = mutableSetOf<Int>()
    private var rows: List<PlanLayerTree.FlatRow> = PlanLayerTree.flattenVisible(roots, collapsedFolderIds)

    fun setRoots(newRoots: List<PlanLayerTree.TreeNode>) {
        roots = newRoots
        refreshRows()
    }

    fun expandAll() {
        collapsedFolderIds.clear()
        refreshRows()
    }

    fun collapseAll() {
        collapsedFolderIds.clear()
        collapsedFolderIds.addAll(collectExpandableFolderIds(roots))
        refreshRows()
    }

    fun refreshCheckStates() {
        notifyDataSetChanged()
    }

    private fun refreshRows() {
        rows = PlanLayerTree.flattenVisible(roots, collapsedFolderIds)
        notifyDataSetChanged()
    }

    private fun toggleExpand(folderId: Int) {
        if (collapsedFolderIds.contains(folderId)) {
            collapsedFolderIds.remove(folderId)
        } else {
            collapsedFolderIds.add(folderId)
        }
        refreshRows()
    }

    override fun getItemCount(): Int = rows.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_plan_layer_row, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val row = rows[position]
        val node = row.node
        val density = holder.itemView.resources.displayMetrics.density
        val indentPx = ((8 + row.depth * 22) * density).toInt()
        holder.itemView.setPaddingRelative(indentPx, holder.itemView.paddingTop, holder.itemView.paddingEnd, holder.itemView.paddingBottom)

        val hasChildren = node.isFolder && node.children.isNotEmpty()
        if (hasChildren) {
            holder.expandBtn.visibility = View.VISIBLE
            val expanded = !collapsedFolderIds.contains(node.id)
            holder.expandBtn.rotation = if (expanded) 90f else 0f
            holder.expandBtn.contentDescription = if (expanded) {
                holder.itemView.context.getString(R.string.plan_layer_collapse)
            } else {
                holder.itemView.context.getString(R.string.plan_layer_expand)
            }
        } else {
            holder.expandBtn.visibility = View.INVISIBLE
            holder.expandBtn.rotation = 0f
        }

        holder.icon.setImageResource(
            if (node.isFolder) R.drawable.ic_plan_layer_folder else R.drawable.ic_plan_layer_item
        )

        val displayName = if (hasChildren) {
            val n = countLeafElements(node)
            "${node.label} ($n)"
        } else {
            node.label
        }
        holder.name.text = displayName
        holder.name.setTypeface(null, if (node.isFolder) Typeface.BOLD else Typeface.NORMAL)

        holder.visibleCheck.setOnCheckedChangeListener(null)
        holder.visibleCheck.isChecked = preview.isNodeVisible(node)
        holder.visibleCheck.setOnCheckedChangeListener { _, checked ->
            preview.setNodeVisible(node, checked)
            notifyDataSetChanged()
        }

        val expandClick = View.OnClickListener {
            if (hasChildren) toggleExpand(node.id)
        }
        holder.expandBtn.setOnClickListener(expandClick)
        holder.itemView.setOnClickListener {
            if (hasChildren) {
                expandClick.onClick(holder.itemView)
            }
        }
    }

    private fun countLeafElements(node: PlanLayerTree.TreeNode): Int {
        if (!node.isFolder) return 1
        var n = 0
        for (c in node.children) {
            n += countLeafElements(c)
        }
        return n
    }

    private fun collectExpandableFolderIds(nodes: List<PlanLayerTree.TreeNode>): Set<Int> {
        val ids = mutableSetOf<Int>()
        fun walk(list: List<PlanLayerTree.TreeNode>) {
            for (n in list) {
                if (n.isFolder && n.children.isNotEmpty()) {
                    ids.add(n.id)
                    walk(n.children)
                }
            }
        }
        walk(nodes)
        return ids
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val expandBtn: ImageButton = view.findViewById(R.id.layerExpandBtn)
        val icon: ImageView = view.findViewById(R.id.layerIcon)
        val name: TextView = view.findViewById(R.id.layerName)
        val visibleCheck: CheckBox = view.findViewById(R.id.layerVisibleCheck)
    }
}
