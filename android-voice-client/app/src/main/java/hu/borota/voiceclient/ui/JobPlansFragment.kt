package hu.borota.voiceclient.ui

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.card.MaterialCardView
import hu.borota.voiceclient.ApiClient
import hu.borota.voiceclient.AppConfig
import hu.borota.voiceclient.DrivePathHelper
import hu.borota.voiceclient.JobPlansLoadResult
import hu.borota.voiceclient.PlanViewerActivity
import hu.borota.voiceclient.R
import hu.borota.voiceclient.SessionStore
import hu.borota.voiceclient.databinding.FragmentJobPlansBinding
import hu.borota.voiceclient.drive.GoogleDriveSession
import hu.borota.voiceclient.drive.JobDriveMergeHelper
import java.util.concurrent.Executors

class JobPlansFragment : Fragment() {
    private var _binding: FragmentJobPlansBinding? = null
    private val binding get() = _binding!!
    private val executor = Executors.newSingleThreadExecutor()
    private val jobId: Int by lazy { requireArguments().getInt("jobId") }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentJobPlansBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val session = SessionStore(requireContext())
        val api = ApiClient(AppConfig.PUBLIC_API_BASE_URL) { session.token.ifBlank { null } }
        binding.plansRefreshBtn.setOnClickListener { load(api, session) }
        load(api, session)
    }

    private fun load(api: ApiClient, session: SessionStore) {
        val ctx = requireContext().applicationContext
        executor.execute {
            var apiWarning: String? = null
            val job = try {
                api.getJob(jobId)
            } catch (e: Exception) {
                apiWarning = e.message
                Log.w(TAG, "getJob hiba", e)
                null
            }
            var driveFolder = job?.drivePlansFolder
            var serverPlans = emptyList<hu.borota.voiceclient.PlanItem>()
            try {
                val apiResult = api.getJobPlans(jobId)
                serverPlans = apiResult.items
                if (driveFolder.isNullOrBlank()) {
                    driveFolder = apiResult.drivePlansFolder
                }
            } catch (e: Exception) {
                apiWarning = e.message ?: apiWarning
                Log.w(TAG, "getJobPlans hiba", e)
            }
            val plans = try {
                JobDriveMergeHelper.mergePlans(ctx, serverPlans, driveFolder, jobId)
            } catch (e: Exception) {
                apiWarning = e.message ?: apiWarning
                Log.w(TAG, "mergePlans hiba", e)
                serverPlans
            }
            val result = JobPlansLoadResult(drivePlansFolder = driveFolder, items = plans)
            val signedIn = GoogleDriveSession.isSignedIn(ctx)
            activity?.runOnUiThread {
                if (!isAdded || _binding == null) return@runOnUiThread
                if (plans.isEmpty() && driveFolder.isNullOrBlank() && apiWarning != null) {
                    showLoadError(apiWarning)
                } else {
                    render(result, session, signedIn, apiWarning)
                }
            }
        }
    }

    private fun showLoadError(message: String?) {
        binding.plansFolderInfoText.visibility = View.GONE
        binding.plansListContainer.removeAllViews()
        binding.plansListContainer.addView(TextView(requireContext()).apply {
            text = getString(R.string.job_plans_load_error) +
                if (!message.isNullOrBlank()) "\n($message)" else ""
            setTextColor(requireContext().getColor(R.color.on_surface_variant))
        })
    }

    private fun render(
        result: JobPlansLoadResult,
        session: SessionStore,
        driveSignedIn: Boolean,
        apiWarning: String?
    ) {
        val plans = result.items
        binding.plansFolderInfoText.apply {
            val full = result.drivePlansFolder
            if (full.isNullOrBlank()) {
                visibility = View.GONE
            } else {
                visibility = View.VISIBLE
                val safRel = DrivePathHelper.forSafTree(full)
                val safLine = if (safRel.isNotBlank() && safRel != full.trim().trim('/')) {
                    "\n\nSAF gyökér (${AppConfig.DRIVE_SAF_STRIP_PREFIX}): $safRel"
                } else {
                    ""
                }
                val driveHint = if (driveSignedIn) {
                    getString(R.string.job_drive_listing_api_on)
                } else {
                    getString(R.string.job_drive_listing_api_off)
                }
                text = buildString {
                    append("Keresési mappa (Saját meghajtó gyökér):\n")
                    append(full)
                    append(safLine)
                    append("\n\n")
                    append(driveHint)
                    if (!apiWarning.isNullOrBlank()) {
                        append("\n\nFigyelmeztetés: ")
                        append(apiWarning)
                    }
                }
            }
        }
        binding.plansListContainer.removeAllViews()
        if (plans.isEmpty()) {
            binding.plansListContainer.addView(TextView(requireContext()).apply {
                text = when {
                    driveSignedIn && !result.drivePlansFolder.isNullOrBlank() ->
                        getString(R.string.job_plans_empty_drive)
                    !apiWarning.isNullOrBlank() ->
                        getString(R.string.job_plans_empty_db) + "\n($apiWarning)"
                    else -> getString(R.string.job_plans_empty_db)
                }
                setTextColor(requireContext().getColor(R.color.on_surface_variant))
            })
            return
        }
        val pad = (12 * resources.displayMetrics.density).toInt()
        plans.forEach { plan ->
            val card = MaterialCardView(requireContext()).apply {
                radius = 18f
                cardElevation = 2f
                useCompatPadding = true
                setOnClickListener {
                    startActivity(
                        Intent(requireContext(), PlanViewerActivity::class.java).apply {
                            putExtra("token", session.token)
                            putExtra("rajz_id", plan.id)
                            putExtra("plan_name", plan.name)
                            putExtra("mime_type", plan.mimeType)
                            putExtra("drive_logical_path", plan.driveLogicalPath.orEmpty())
                            putExtra("drive_logical_path_szerk", plan.driveLogicalPathSzerk.orEmpty())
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
                text = plan.name
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(requireContext().getColor(R.color.on_surface))
            })
            val source = if (plan.id < 0) "Google Drive" else "Adatbázis"
            box.addView(TextView(requireContext()).apply {
                text = buildString {
                    append(source)
                    append(" · ")
                    if (plan.driveLogicalPath.isNullOrBlank()) {
                        append("Drive útvonal hiányzik")
                    } else {
                        append(plan.driveLogicalPath)
                    }
                }
                textSize = 13f
                setTextColor(requireContext().getColor(R.color.on_surface_variant))
            })
            card.addView(box)
            binding.plansListContainer.addView(card)
        }
    }

    override fun onDestroyView() {
        executor.shutdownNow()
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val TAG = "JobPlansFragment"
    }
}
