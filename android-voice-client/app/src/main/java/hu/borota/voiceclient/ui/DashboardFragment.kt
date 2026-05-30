package hu.borota.voiceclient.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.AppViewModel
import hu.borota.voiceclient.R
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentDashboardBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DashboardFragment : Fragment() {
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val appViewModel: AppViewModel by activityViewModels()
    private lateinit var sessionStore: SessionStore
    private var refreshGeneration = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sessionStore = SessionStore(requireContext())
        binding.dashboardRefreshBtn.setOnClickListener { refresh() }
        binding.dashboardInventoryBtn.setOnClickListener {
            findNavController().navigate(R.id.nav_inventory)
        }
        appViewModel.selectedJob.observe(viewLifecycleOwner) {
            if (_binding == null) return@observe
            binding.dashboardDocsCountLabel.text =
                "Kiválasztott munka dokumentumai: ${it?.documentCount ?: "-"} (nyisd meg a Munkák fülön)"
        }
        refresh()
    }

    private fun api(): ApiClient = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { sessionStore.token.ifBlank { null } }

    private fun refresh() {
        val gen = ++refreshGeneration
        viewLifecycleOwner.lifecycleScope.launch {
            if (_binding == null) return@launch
            if (sessionStore.token.isBlank()) {
                showLoggedOut()
                return@launch
            }
            binding.dashboardUserLabel.text = "Bejelentkezve: ${sessionStore.userName}"
            try {
                val jobs = withContext(Dispatchers.IO) { api().getJobs("") }
                val pending = withContext(Dispatchers.IO) { api().getPendingVoiceItems() }
                if (!isAdded || _binding == null || gen != refreshGeneration) return@launch
                val sel = appViewModel.selectedJob.value
                binding.dashboardJobsCountLabel.text = "Aktív munkák a listában: ${jobs.size}"
                binding.dashboardDocsCountLabel.text =
                    "Kiválasztott munka dokumentumai: ${sel?.documentCount ?: "—"}"
                binding.dashboardPendingCountLabel.text = "Függő jóváhagyás: ${pending.size}"
                binding.statusLabel.text = "Adatok frissítve."
            } catch (e: Exception) {
                if (!isAdded || _binding == null || gen != refreshGeneration) return@launch
                binding.statusLabel.text = "Hiba: ${e.message ?: "ismeretlen"}"
            }
        }
    }

    private fun showLoggedOut() {
        if (_binding == null) return
        binding.dashboardUserLabel.text = "Nincs bejelentkezve"
        binding.dashboardJobsCountLabel.text = "Aktív munkák: —"
        binding.dashboardPendingCountLabel.text = "Függő jóváhagyás: —"
        binding.statusLabel.text = "A belépéshez menj a Beállítások lapra."
    }

    override fun onDestroyView() {
        refreshGeneration++
        _binding = null
        super.onDestroyView()
    }
}
