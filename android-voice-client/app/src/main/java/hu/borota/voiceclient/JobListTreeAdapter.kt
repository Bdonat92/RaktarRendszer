package hu.borota.voiceclient

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class JobListTreeAdapter(
    private val onJobClick: (JobItem) -> Unit
) : RecyclerView.Adapter<JobListTreeAdapter.Holder>() {

    private var roots: List<JobFolderTree.TreeNode> = emptyList()
    private val collapsedFolderKeys = mutableSetOf<String>()
    private var rows: List<JobFolderTree.FlatRow> = emptyList()
    private var flatSearchJobs: List<JobItem>? = null

    fun setTree(roots: List<JobFolderTree.TreeNode>) {
        flatSearchJobs = null
        this.roots = roots
        collapsedFolderKeys.clear()
        refreshRows()
    }

    fun setFlatSearchResults(jobs: List<JobItem>) {
        flatSearchJobs = jobs
        roots = emptyList()
        notifyDataSetChanged()
    }

    fun expandAll() {
        collapsedFolderKeys.clear()
        refreshRows()
    }

    fun collapseAll() {
        collapsedFolderKeys.clear()
        collapsedFolderKeys.addAll(JobFolderTree.collectExpandableFolderKeys(roots))
        refreshRows()
    }

    private fun refreshRows() {
        rows = JobFolderTree.flattenVisible(roots, collapsedFolderKeys)
        notifyDataSetChanged()
    }

    private fun toggleExpand(expandKey: String) {
        if (expandKey.isEmpty()) return
        if (collapsedFolderKeys.contains(expandKey)) collapsedFolderKeys.remove(expandKey)
        else collapsedFolderKeys.add(expandKey)
        refreshRows()
    }

    override fun getItemCount(): Int =
        flatSearchJobs?.size ?: rows.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_job_tree_row, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val flat = flatSearchJobs
        if (flat != null) {
            bindJob(holder, flat[position], depth = 0)
            return
        }
        val row = rows[position]
        val node = row.node
        val density = holder.itemView.resources.displayMetrics.density
        val indentPx = ((8 + row.depth * 22) * density).toInt()
        holder.itemView.setPaddingRelative(
            indentPx,
            holder.itemView.paddingTop,
            holder.itemView.paddingEnd,
            holder.itemView.paddingBottom
        )

        val hasChildren = node.isFolder && node.children.isNotEmpty()
        if (hasChildren) {
            holder.expandBtn.visibility = View.VISIBLE
            val expanded = !collapsedFolderKeys.contains(node.expandKey)
            holder.expandBtn.rotation = if (expanded) 90f else 0f
        } else {
            holder.expandBtn.visibility = View.INVISIBLE
        }

        if (node.isFolder) {
            holder.icon.setImageResource(
                if (node.id == JobFolderTree.GROUP_RECENT_ID) R.drawable.ic_job_recent
                else R.drawable.ic_plan_layer_folder
            )
            val childCount = countJobs(node)
            holder.title.text = if (childCount > 0) "${node.label} ($childCount)" else node.label
            holder.title.setTypeface(null, Typeface.BOLD)
            holder.subtitle.visibility = View.GONE
            holder.itemView.setOnClickListener {
                if (hasChildren) toggleExpand(node.expandKey)
            }
            holder.expandBtn.setOnClickListener {
                if (hasChildren) toggleExpand(node.expandKey)
            }
        } else {
            val job = node.job ?: return
            bindJob(holder, job, row.depth)
        }
    }

    private fun bindJob(holder: Holder, job: JobItem, depth: Int) {
        if (flatSearchJobs == null) {
            val density = holder.itemView.resources.displayMetrics.density
            holder.itemView.setPaddingRelative(
                ((8 + depth * 22) * density).toInt(),
                holder.itemView.paddingTop,
                holder.itemView.paddingEnd,
                holder.itemView.paddingBottom
            )
        }
        holder.expandBtn.visibility = View.INVISIBLE
        holder.icon.setImageResource(R.drawable.ic_job_work)
        holder.title.text = job.name
        holder.title.setTypeface(null, Typeface.NORMAL)
        holder.subtitle.visibility = View.VISIBLE
        holder.subtitle.text = buildString {
            append(job.address.ifBlank { "—" })
            append(" · dok. ")
            append(job.documentCount)
            append(" · rajz ")
            append(job.planCount)
        }
        val open = View.OnClickListener { onJobClick(job) }
        holder.itemView.setOnClickListener(open)
        holder.expandBtn.setOnClickListener(null)
    }

    private fun countJobs(node: JobFolderTree.TreeNode): Int {
        if (!node.isFolder) return 1
        return node.children.sumOf { countJobs(it) }
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val expandBtn: ImageButton = view.findViewById(R.id.jobExpandBtn)
        val icon: ImageView = view.findViewById(R.id.jobRowIcon)
        val title: TextView = view.findViewById(R.id.jobRowTitle)
        val subtitle: TextView = view.findViewById(R.id.jobRowSubtitle)
    }
}
