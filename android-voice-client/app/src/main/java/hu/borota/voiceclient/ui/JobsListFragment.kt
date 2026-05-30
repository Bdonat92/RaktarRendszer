package hu.borota.voiceclient.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.recyclerview.widget.LinearLayoutManager
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.AppViewModel
import hu.borota.voiceclient.JobFolderTree
import hu.borota.voiceclient.JobItem
import hu.borota.voiceclient.JobListTreeAdapter
import hu.borota.voiceclient.R
import hu.borota.voiceclient.RecentJobsStore
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentJobsListBinding

class JobsListFragment : Fragment() {
    private var _binding: FragmentJobsListBinding? = null
    private val binding get() = _binding!!
    private val appViewModel: AppViewModel by activityViewModels()
    private lateinit var sessionStore: SessionStore
    private lateinit var recentJobsStore: RecentJobsStore
    private lateinit var treeAdapter: JobListTreeAdapter
    private var cachedJobs: List<JobItem> = emptyList()
    private var loadGeneration = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentJobsListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sessionStore = SessionStore(requireContext())
        recentJobsStore = RecentJobsStore(requireContext())

        treeAdapter = JobListTreeAdapter { job -> openJob(job) }
        binding.jobsRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.jobsRecycler.adapter = treeAdapter

        binding.jobsRefreshBtn.setOnClickListener { loadJobs() }
        binding.jobsExpandAllBtn.setOnClickListener { treeAdapter.expandAll() }

        if (sessionStore.token.isNotBlank()) {
            loadJobs()
        }
    }

    private fun api(): ApiClient = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { sessionStore.token.ifBlank { null } }

    private fun openJob(job: JobItem) {
        recentJobsStore.recordOpened(job.id)
        appViewModel.selectJob(job)
        findNavController().navigate(
            R.id.action_jobsList_to_jobDetail,
            bundleOf("jobId" to job.id)
        )
    }

    private fun loadJobs() {
        if (sessionStore.token.isBlank()) return
        val gen = ++loadGeneration
        val query = binding.jobsSearchInput.text?.toString()?.trim().orEmpty()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val list = withContext(Dispatchers.IO) { api().getJobs(query) }
                if (!isAdded || _binding == null || gen != loadGeneration) return@launch
                render(list, query)
            } catch (_: Exception) {
                if (!isAdded || _binding == null || gen != loadGeneration) return@launch
                cachedJobs = emptyList()
                treeAdapter.setTree(emptyList())
                binding.jobsEmptyLabel.visibility = View.VISIBLE
                binding.jobsEmptyLabel.text = getString(R.string.jobs_load_error)
                binding.jobsRecycler.visibility = View.GONE
            }
        }
    }

    private fun render(items: List<JobItem>, query: String) {
        if (_binding == null) return
        cachedJobs = items
        binding.jobsEmptyLabel.visibility = View.GONE
        binding.jobsRecycler.visibility = View.VISIBLE

        if (items.isEmpty()) {
            treeAdapter.setTree(emptyList())
            binding.jobsEmptyLabel.visibility = View.VISIBLE
            binding.jobsEmptyLabel.text = getString(R.string.jobs_empty)
            binding.jobsRecycler.visibility = View.GONE
            return
        }

        if (query.isNotBlank()) {
            treeAdapter.setFlatSearchResults(items)
        } else {
            val recent = recentJobsStore.pickRecentJobs(items)
            val roots = JobFolderTree.build(items, recent)
            treeAdapter.setTree(roots)
        }
    }

    override fun onResume() {
        super.onResume()
        if (sessionStore.token.isNotBlank() && cachedJobs.isNotEmpty()) {
            val q = binding.jobsSearchInput.text?.toString()?.trim().orEmpty()
            render(cachedJobs, q)
        }
    }

    override fun onDestroyView() {
        loadGeneration++
        _binding = null
        super.onDestroyView()
    }
}
