package hu.borota.voiceclient.ui

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.card.MaterialCardView
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.DocumentItem
import hu.borota.voiceclient.DocumentViewerActivity
import hu.borota.voiceclient.DrivePathHelper
import hu.borota.voiceclient.R
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentJobFilesBinding
import hu.borota.voiceclient.drive.GoogleDriveSession
import hu.borota.voiceclient.drive.JobDriveMergeHelper
import java.util.concurrent.Executors

class JobFilesFragment : Fragment() {
    private var _binding: FragmentJobFilesBinding? = null
    private val binding get() = _binding!!
    private val executor = Executors.newSingleThreadExecutor()
    private val jobId: Int by lazy { requireArguments().getInt("jobId") }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentJobFilesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val session = SessionStore(requireContext())
        val api = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { session.token.ifBlank { null } }
        binding.filesRefreshBtn.setOnClickListener { load(api, session) }
        load(api, session)
    }

    private fun load(api: ApiClient, session: SessionStore) {
        val ctx = requireContext().applicationContext
        executor.execute {
            try {
                val job = api.getJob(jobId)
                val serverDocs = api.getJobDocuments(jobId)
                val driveFolder = job?.drivePlansFolder
                val docs = JobDriveMergeHelper.mergeDocuments(ctx, serverDocs, driveFolder)
                requireActivity().runOnUiThread {
                    render(docs, session, driveFolder, GoogleDriveSession.isSignedIn(ctx))
                }
            } catch (_: Exception) {
                requireActivity().runOnUiThread {
                    binding.filesFolderInfoText.visibility = View.GONE
                    binding.documentsListContainer.removeAllViews()
                    binding.documentsListContainer.addView(TextView(requireContext()).apply {
                        text = getString(R.string.job_files_load_error)
                        setTextColor(requireContext().getColor(R.color.on_surface_variant))
                    })
                }
            }
        }
    }

    private fun render(
        items: List<DocumentItem>,
        session: SessionStore,
        driveFolder: String?,
        driveSignedIn: Boolean
    ) {
        binding.filesFolderInfoText.apply {
            if (driveFolder.isNullOrBlank()) {
                visibility = View.GONE
            } else {
                visibility = View.VISIBLE
                val safRel = DrivePathHelper.forSafTree(driveFolder)
                val safLine = if (safRel.isNotBlank() && safRel != driveFolder.trim().trim('/')) {
                    "\n\nSAF gyökér (${AppConfig.DRIVE_SAF_STRIP_PREFIX}): $safRel"
                } else {
                    ""
                }
                val driveHint = if (driveSignedIn) {
                    getString(R.string.job_drive_listing_api_on)
                } else {
                    getString(R.string.job_drive_listing_api_off)
                }
                text = getString(R.string.job_drive_folder_label, driveFolder) + safLine + "\n\n" + driveHint
            }
        }
        binding.documentsListContainer.removeAllViews()
        if (items.isEmpty()) {
            binding.documentsListContainer.addView(TextView(requireContext()).apply {
                text = if (driveSignedIn && !driveFolder.isNullOrBlank()) {
                    getString(R.string.job_files_empty_drive)
                } else {
                    getString(R.string.job_files_empty_server)
                }
                setTextColor(requireContext().getColor(R.color.on_surface_variant))
            })
            return
        }
        val pad = (12 * resources.displayMetrics.density).toInt()
        items.forEach { doc ->
            val card = MaterialCardView(requireContext()).apply {
                radius = 18f
                cardElevation = 2f
                useCompatPadding = true
                setOnClickListener {
                    startActivity(
                        Intent(requireContext(), DocumentViewerActivity::class.java).apply {
                            putExtra("token", session.token)
                            putExtra("document_id", doc.id)
                            putExtra("document_name", doc.name)
                            putExtra("mime_type", doc.mimeType)
                            putExtra("drive_logical_path", doc.driveLogicalPath)
                        }
                    )
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = pad }
            }
            val box = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(pad + 6, pad + 6, pad + 6, pad + 6)
            }
            box.addView(TextView(requireContext()).apply {
                text = doc.name
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(requireContext().getColor(R.color.on_surface))
            })
            val source = if (doc.id.startsWith("drive:")) "Google Drive" else "Szerver"
            box.addView(TextView(requireContext()).apply {
                text = "$source · ${doc.typeLabel} · ${doc.modifiedAt}"
                textSize = 13f
                setTextColor(requireContext().getColor(R.color.on_surface_variant))
            })
            card.addView(box)
            binding.documentsListContainer.addView(card)
        }
    }

    override fun onDestroyView() {
        executor.shutdownNow()
        _binding = null
        super.onDestroyView()
    }
}
