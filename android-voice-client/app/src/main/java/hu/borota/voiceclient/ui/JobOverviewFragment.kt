package hu.borota.voiceclient.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.DrivePathHelper
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentJobOverviewBinding
import java.util.concurrent.Executors

class JobOverviewFragment : Fragment() {
    private var _binding: FragmentJobOverviewBinding? = null
    private val binding get() = _binding!!
    private val executor = Executors.newSingleThreadExecutor()

    private val jobId: Int by lazy { requireArguments().getInt("jobId") }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentJobOverviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val session = SessionStore(requireContext())
        val api = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { session.token.ifBlank { null } }
        executor.execute {
            try {
                val d = api.getJob(jobId) ?: return@execute
                requireActivity().runOnUiThread {
                    binding.jobOverviewTitle.text = d.name
                    binding.jobOverviewAddress.text = d.address
                    binding.jobOverviewMeta.text = buildString {
                        appendLine("Állapot: ${d.status}")
                        appendLine("Mappa: ${d.folderName}")
                        appendLine("Generál: ${d.generalName} (${d.generalFolder})")
                        appendLine("Épület: ${d.buildingName}")
                        appendLine("Dokumentumok: ${d.documentCount}  |  Rajzok: ${d.planCount}")
                        appendLine()
                        appendLine("Rajzok — Google Drive (Saját meghajtó gyökér):")
                        val folder = d.drivePlansFolder
                        if (folder.isNullOrBlank()) {
                            append("(Nincs megadva: üres lehet a generál vagy a munka mappa_nev az adatbázisban.)")
                        } else {
                            appendLine(folder)
                            val saf = DrivePathHelper.forSafTree(folder)
                            if (saf.isNotBlank() && saf != folder.trim().trim('/')) {
                                appendLine()
                                append("Ha a mobilon a Drive fában a „${AppConfig.DRIVE_SAF_STRIP_PREFIX}” mappát választottad gyökérnek, relatív út: ")
                                append(saf)
                            }
                        }
                    }
                }
            } catch (_: Exception) { }
        }
    }

    override fun onDestroyView() {
        executor.shutdownNow()
        _binding = null
        super.onDestroyView()
    }
}
