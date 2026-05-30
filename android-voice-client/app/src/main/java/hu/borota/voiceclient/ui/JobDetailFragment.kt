package hu.borota.voiceclient.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.tabs.TabLayoutMediator
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.AppViewModel
import hu.borota.voiceclient.JobItem
import hu.borota.voiceclient.R
import hu.borota.voiceclient.RecentJobsStore
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentJobDetailBinding
import java.util.concurrent.Executors

class JobDetailFragment : Fragment() {
    private var _binding: FragmentJobDetailBinding? = null
    private val binding get() = _binding!!

    private val appViewModel: AppViewModel by activityViewModels()
    private lateinit var sessionStore: SessionStore
    private lateinit var recentJobsStore: RecentJobsStore
    private val executor = Executors.newSingleThreadExecutor()

    private val jobId: Int by lazy { requireArguments().getInt("jobId") }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentJobDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sessionStore = SessionStore(requireContext())
        recentJobsStore = RecentJobsStore(requireContext())
        binding.jobViewPager.adapter = JobDetailPagerAdapter(this, jobId)
        TabLayoutMediator(binding.jobTabLayout, binding.jobViewPager) { tab, pos ->
            tab.text = when (pos) {
                0 -> getString(R.string.tab_job_overview)
                1 -> getString(R.string.tab_job_files)
                2 -> getString(R.string.tab_job_plans)
                else -> getString(R.string.tab_job_photos)
            }
        }.attach()

        loadTitle()
    }

    private fun api(): ApiClient = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { sessionStore.token.ifBlank { null } }

    private fun loadTitle() {
        executor.execute {
            try {
                val detail = api().getJob(jobId) ?: return@execute
                val jobItem = JobItem(
                    id = detail.id,
                    name = detail.name,
                    address = detail.address,
                    status = detail.status,
                    documentCount = detail.documentCount,
                    planCount = detail.planCount,
                    generalId = 0,
                    generalName = detail.generalName
                )
                recentJobsStore.recordOpened(jobId)
                requireActivity().runOnUiThread {
                    appViewModel.selectJob(jobItem)
                    (requireActivity() as AppCompatActivity)
                        .findViewById<MaterialToolbar>(R.id.topToolbar)?.title = detail.name
                }
            } catch (_: Exception) { }
        }
    }

    override fun onDestroyView() {
        executor.shutdownNow()
        _binding = null
        super.onDestroyView()
    }

    private class JobDetailPagerAdapter(fragment: Fragment, private val jobId: Int) : FragmentStateAdapter(fragment) {
        override fun getItemCount(): Int = 4

        override fun createFragment(position: Int): Fragment {
            val args = Bundle().apply { putInt("jobId", jobId) }
            return when (position) {
                0 -> JobOverviewFragment().apply { arguments = args }
                1 -> JobFilesFragment().apply { arguments = args }
                2 -> JobPlansFragment().apply { arguments = args }
                else -> JobPhotosFragment().apply { arguments = args }
            }
        }
    }
}
